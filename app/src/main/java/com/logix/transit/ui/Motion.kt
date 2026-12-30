package com.logix.transit.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logix.transit.ui.theme.TransitColors
import kotlinx.coroutines.flow.first

/** False while the splash covers the app, so entrances play when they can be seen. */
val LocalContentVisible = staticCompositionLocalOf { true }

private val Settle = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private const val ENTRANCE_MS = 460f
private const val ITEM_MS = 260f
private const val STAGGER_MS = 40f

/** One clock per screen: rows scrolled in or replanned later do not replay the entrance. */
@Composable
fun rememberEntrance(): State<Float> {
    val visible = LocalContentVisible.current
    val clock = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) clock.animateTo(ENTRANCE_MS, tween(ENTRANCE_MS.toInt(), easing = LinearEasing))
    }
    return clock.asState()
}

/** Fades and lifts an item into place. Draw-only, so layout and touch targets never move. */
fun Modifier.settleIn(clock: State<Float>, index: Int): Modifier = graphicsLayer {
    val start = index.coerceIn(0, 5) * STAGGER_MS
    val p = Settle.transform(((clock.value - start) / ITEM_MS).coerceIn(0f, 1f))
    alpha = p
    translationY = (1f - p) * 10.dp.toPx()
}

/** Slight press response. Observes touches without consuming them, so clicks are unaffected. */
fun Modifier.pressScale(): Modifier = composed {
    var down by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (down) 0.98f else 1f,
        animationSpec = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium),
        label = "pressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            down = true
            try {
                waitForUpOrCancellation()
            } finally {
                down = false
            }
        }
    }
}

/** Placeholder with the shape of the search sheet, shown while the timetable loads. */
@Composable
fun SheetSkeleton(label: String) {
    val pulse = rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 1f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "skeletonAlpha"
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .clearAndSetSemantics { contentDescription = label }
            .graphicsLayer { alpha = pulse.value },
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SkeletonBlock(Modifier.fillMaxWidth(0.5f).height(16.dp))
        SkeletonBlock(Modifier.fillMaxWidth().height(52.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(4) { SkeletonBlock(Modifier.weight(1f).height(84.dp)) }
        }
        repeat(2) { SkeletonBlock(Modifier.fillMaxWidth().height(48.dp)) }
    }
}

@Composable
private fun SkeletonBlock(modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(TransitColors.SurfaceSubtle))
}

private const val SPLASH_MS = 1000
private const val SPLASH_EXIT_MS = 240

private fun phase(ms: Float, from: Float, to: Float): Float =
    Settle.transform(((ms - from) / (to - from)).coerceIn(0f, 1f))

/**
 * Cold-start splash: a route draws from stop to destination, then the name settles below it.
 * [onDrawn] fires once the drawing is complete, so heavy screens can load behind a still frame.
 */
@Composable
fun RouteSplash(
    name: String,
    tagline: String,
    ready: Boolean,
    onDrawn: () -> Unit,
    onReveal: () -> Unit,
    onDone: () -> Unit
) {
    val isReady by rememberUpdatedState(ready)
    val clock = remember { Animatable(0f) }
    val exit = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        val animate = ValueAnimator.areAnimatorsEnabled()
        repeat(2) { withFrameNanos { } }
        if (animate) clock.animateTo(SPLASH_MS.toFloat(), tween(SPLASH_MS, easing = LinearEasing))
        else clock.snapTo(SPLASH_MS.toFloat())
        onDrawn()
        snapshotFlow { isReady }.first { it }
        repeat(3) { withFrameNanos { } }
        onReveal()
        if (animate) exit.animateTo(0f, tween(SPLASH_EXIT_MS, easing = FastOutSlowInEasing))
        onDone()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exit.value }
            .background(TransitColors.Canvas)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            }
            .clearAndSetSemantics { contentDescription = name },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val route = remember { Path() }
            val drawn = remember { Path() }
            val measure = remember { PathMeasure() }
            Canvas(Modifier.size(84.dp)) {
                val ms = clock.value
                val inset = 12.dp.toPx()
                val start = Offset(inset, inset)
                val end = Offset(size.width - inset, size.height - inset)
                val bend = 22.dp.toPx()
                route.reset()
                route.moveTo(start.x, start.y)
                route.lineTo(start.x, end.y - bend)
                route.quadraticTo(start.x, end.y, start.x + bend, end.y)
                route.lineTo(end.x, end.y)
                measure.setPath(route, false)
                drawn.reset()
                val line = phase(ms, 120f, 680f)
                measure.getSegment(0f, measure.length * line, drawn, true)
                val stroke = Stroke(8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(route, TransitColors.Border, alpha = phase(ms, 0f, 200f), style = stroke)
                if (line > 0f) drawPath(drawn, TransitColors.Teal, style = stroke)

                val origin = phase(ms, 0f, 220f)
                drawCircle(TransitColors.Obsidian, 9.dp.toPx() * origin, start)
                drawCircle(Color.White, 4.dp.toPx() * origin, start)
                val arrive = phase(ms, 580f, 800f)
                drawCircle(TransitColors.Teal, 10.dp.toPx() * arrive, end)
                drawCircle(Color.White, 4.dp.toPx() * arrive, end)
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ),
                color = TransitColors.Obsidian,
                modifier = Modifier.graphicsLayer {
                    val p = phase(clock.value, 480f, 800f)
                    alpha = p
                    translationY = (1f - p) * 10.dp.toPx()
                }
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = TransitColors.Muted,
                modifier = Modifier.graphicsLayer { alpha = phase(clock.value, 680f, 960f) }
            )
        }
    }
}
