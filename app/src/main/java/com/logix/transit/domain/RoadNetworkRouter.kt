package com.logix.transit.domain

import java.util.PriorityQueue
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Local router over a compact OSM road graph. It has no network or Android dependencies. */
class RoadNetworkRouter(private val graph: RoadGraph?) {
    private data class Arc(val id: Int, val from: Int, val to: Int, val length: Double, val reverseOfOneWay: Boolean)
    private data class Projection(val edge: RoadEdge, val point: LatLon, val distance: Double, val t: Double)
    private data class QueueItem(val state: Int, val score: Double)

    private val arcs: List<Arc>
    private val outgoing: Array<List<Arc>>
    private data class PathKey(val from: LatLon, val to: LatLon, val walking: Boolean)
    private val paths = LinkedHashMap<PathKey, List<LatLon>>(128, 0.75f, true)

    init {
        val g = graph
        if (g == null) {
            arcs = emptyList()
            outgoing = emptyArray()
        } else {
            val built = ArrayList<Arc>(g.edges.size * 2)
            val out = Array(g.nodes.size) { ArrayList<Arc>() }
            fun add(from: Int, to: Int, reverseOfOneWay: Boolean = false) {
                if (from !in g.nodes.indices || to !in g.nodes.indices || from == to) return
                val arc = Arc(built.size, from, to,
                    GeoMath.haversineMeters(g.nodes[from], g.nodes[to]).toDouble().coerceAtLeast(0.1), reverseOfOneWay)
                built += arc
                out[from] += arc
            }
            g.edges.forEach { e ->
                add(e.from, e.to)
                add(e.to, e.from, reverseOfOneWay = e.oneWay != 0)
            }
            arcs = built
            outgoing = Array(out.size) { out[it].toList() }
        }
    }

    fun routePath(from: LatLon, to: LatLon, forWalking: Boolean = false): List<LatLon> {
        // Transfers and feeder legs recur across many candidate departures.
        val key = PathKey(from, to, forWalking)
        synchronized(paths) { paths[key]?.let { return it } }
        val path = findPath(from, to, forWalking)
        synchronized(paths) {
            paths[key] = path
            if (paths.size > 128) paths.remove(paths.keys.first())
        }
        return path
    }

    private fun findPath(from: LatLon, to: LatLon, forWalking: Boolean): List<LatLon> {
        val g = graph ?: return listOf(from, to)
        if (g.nodes.isEmpty() || GeoMath.haversineMeters(from, to) < 60.0) return listOf(from, to)
        val start = nearestProjection(from) ?: return listOf(from, to)
        val end = nearestProjection(to) ?: return listOf(from, to)
        if (start.distance > 250.0 || end.distance > 250.0) return listOf(from, to)
        // Going via a vertex would overshoot a destination on the same street.
        if (start.edge == end.edge && (forWalking || start.edge.oneWay == 0 || start.t <= end.t)) {
            return clean(listOf(from, start.point, end.point, to))
        }

        val starts = HashMap<Int, Double>() // arc state -> distance from projection to its arrival endpoint
        val startPrefixes = HashMap<Int, List<LatLon>>()
        for (arc in arcsForEdge(start.edge).filter { forWalking || !it.reverseOfOneWay }) {
            val endpoint = g.nodes[arc.to]
            val partial = GeoMath.haversineMeters(start.point, endpoint).toDouble()
            if (partial < (starts[arc.id] ?: Double.POSITIVE_INFINITY)) {
                starts[arc.id] = partial
                startPrefixes[arc.id] = listOf(from, start.point, endpoint)
            }
        }
        if (starts.isEmpty()) return listOf(from, to)

        val finishCost = HashMap<Int, Double>()
        val finishPoint = HashMap<Int, LatLon>()
        for (arc in arcsForEdge(end.edge).filter { forWalking || !it.reverseOfOneWay }) {
            // From this endpoint the arc must point toward the opposite endpoint to reach the projection.
            val cost = GeoMath.haversineMeters(g.nodes[arc.from], end.point).toDouble()
            if (cost < (finishCost[arc.from] ?: Double.POSITIVE_INFINITY)) {
                finishCost[arc.from] = cost
                finishPoint[arc.from] = end.point
            }
        }
        if (finishCost.isEmpty()) return listOf(from, to)

        val best = DoubleArray(arcs.size) { Double.POSITIVE_INFINITY }
        val parent = IntArray(arcs.size) { -1 }
        val pq = PriorityQueue<QueueItem>(compareBy { it.score })
        starts.forEach { (state, cost) ->
            best[state] = cost
            val current = g.nodes[arcs[state].to]
            pq += QueueItem(state, cost + GeoMath.haversineMeters(current, end.point))
        }
        var goalState = -1
        var goalTotal = Double.POSITIVE_INFINITY
        val turnScale = if (forWalking) 0.75 else 1.0
        while (pq.isNotEmpty()) {
            val item = pq.poll()
            val state = item.state
            val incoming = arcs[state]
            val cost = best[state]
            if (cost >= goalTotal) continue
            val terminal = finishCost[incoming.to]
            if (terminal != null && cost + terminal < goalTotal) {
                goalTotal = cost + terminal
                goalState = state
            }
            for (next in outgoing[incoming.to]) {
                if (!forWalking && next.reverseOfOneWay) continue
                if (next.to == incoming.from) continue
                val turn = turnPenalty(g.nodes[incoming.from], g.nodes[incoming.to], g.nodes[next.to], turnScale)
                val nextCost = cost + next.length + turn
                if (nextCost < best[next.id]) {
                    best[next.id] = nextCost
                    parent[next.id] = state
                    pq += QueueItem(next.id, nextCost + GeoMath.haversineMeters(g.nodes[next.to], end.point))
                }
            }
        }
        if (goalState < 0) return listOf(from, to)
        val states = ArrayList<Int>()
        var at = goalState
        while (at >= 0) {
            states += at
            at = parent[at]
        }
        states.reverse()
        val path = ArrayList<LatLon>()
        path += startPrefixes[states.first()] ?: listOf(from, start.point, g.nodes[arcs[states.first()].from])
        states.forEach { path += g.nodes[arcs[it].to] }
        path += finishPoint[arcs[goalState].to] ?: end.point
        path += to
        return clean(path)
    }

    private fun arcsForEdge(edge: RoadEdge): List<Arc> =
        outgoing[edge.from].filter { it.to == edge.to } + outgoing[edge.to].filter { it.to == edge.from }

    private fun nearestProjection(p: LatLon): Projection? {
        val g = graph ?: return null
        var best: Projection? = null
        val mLat = 111_195.0
        val mLon = mLat * cos(Math.toRadians(p.lat))
        for (edge in g.edges) {
            if (edge.from !in g.nodes.indices || edge.to !in g.nodes.indices) continue
            val a = g.nodes[edge.from]
            val b = g.nodes[edge.to]
            val ax = (a.lon - p.lon) * mLon
            val ay = (a.lat - p.lat) * mLat
            val bx = (b.lon - p.lon) * mLon
            val by = (b.lat - p.lat) * mLat
            val dx = bx - ax
            val dy = by - ay
            val den = dx * dx + dy * dy
            val t = if (den <= 1e-9) 0.0 else (-(ax * dx + ay * dy) / den).coerceIn(0.0, 1.0)
            val dist = hypot(ax + t * dx, ay + t * dy)
            if (best == null || dist < best.distance) {
                best = Projection(edge, LatLon(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t), dist, t)
            }
        }
        return best
    }

    private fun turnPenalty(a: LatLon, b: LatLon, c: LatLon, scale: Double): Double {
        val ux = (b.lon - a.lon) * cos(Math.toRadians(b.lat)); val uy = b.lat - a.lat
        val vx = (c.lon - b.lon) * cos(Math.toRadians(b.lat)); val vy = c.lat - b.lat
        val lu = hypot(ux, uy); val lv = hypot(vx, vy)
        if (lu < 1e-9 || lv < 1e-9) return 0.0
        val angle = Math.toDegrees(acos(((ux * vx + uy * vy) / (lu * lv)).coerceIn(-1.0, 1.0)))
        return when {
            angle > 155.0 -> (900.0 + (angle - 155.0) * 35.0) * scale
            angle > 135.0 -> (100.0 + (angle - 135.0) * 8.0) * scale
            else -> max(0.0, angle - 95.0) * 0.45 * scale
        }
    }

    private fun clean(points: List<LatLon>): List<LatLon> {
        if (points.size <= 2) return points.distinct()
        val compact = ArrayList<LatLon>()
        for (p in points) if (compact.isEmpty() || GeoMath.haversineMeters(compact.last(), p) >= 1.0) compact += p
        if (compact.size <= 2) return compact
        val keep = BooleanArray(compact.size)
        keep[0] = true; keep[compact.lastIndex] = true
        val stack = ArrayDeque<Pair<Int, Int>>()
        stack.add(0 to compact.lastIndex)
        while (stack.isNotEmpty()) {
            val (lo, hi) = stack.removeLast()
            var maxDistance = 10.0; var chosen = -1
            val a = compact[lo]; val b = compact[hi]
            for (i in lo + 1 until hi) {
                val p = compact[i]
                val mLon = 111_195.0 * cos(Math.toRadians(p.lat))
                val ax = (a.lon - p.lon) * mLon; val ay = (a.lat - p.lat) * 111_195.0
                val bx = (b.lon - p.lon) * mLon; val by = (b.lat - p.lat) * 111_195.0
                val dx = bx - ax; val dy = by - ay; val den = dx * dx + dy * dy
                val t = if (den == 0.0) 0.0 else (-(ax * dx + ay * dy) / den).coerceIn(0.0, 1.0)
                val d = hypot(ax + t * dx, ay + t * dy)
                if (d > maxDistance) { maxDistance = d; chosen = i }
            }
            if (chosen >= 0) { keep[chosen] = true; stack.add(lo to chosen); stack.add(chosen to hi) }
        }
        val simplified = compact.indices.filter { keep[it] }.map { compact[it] }.toMutableList()
        var changed = true
        while (changed && simplified.size > 2) {
            changed = false
            for (i in 1 until simplified.lastIndex) {
                val before = GeoMath.haversineMeters(simplified[i - 1], simplified[i])
                val after = GeoMath.haversineMeters(simplified[i], simplified[i + 1])
                if (min(before, after) < 120.0 && turnAngle(simplified[i - 1], simplified[i], simplified[i + 1]) > 150.0) {
                    simplified.removeAt(i)
                    changed = true
                    break
                }
            }
        }
        return simplified
    }

    private fun turnAngle(a: LatLon, b: LatLon, c: LatLon): Double {
        val ux = (b.lon - a.lon) * cos(Math.toRadians(b.lat)); val uy = b.lat - a.lat
        val vx = (c.lon - b.lon) * cos(Math.toRadians(b.lat)); val vy = c.lat - b.lat
        val lu = hypot(ux, uy); val lv = hypot(vx, vy)
        if (lu < 1e-9 || lv < 1e-9) return 0.0
        return Math.toDegrees(acos(((ux * vx + uy * vy) / (lu * lv)).coerceIn(-1.0, 1.0)))
    }
}
