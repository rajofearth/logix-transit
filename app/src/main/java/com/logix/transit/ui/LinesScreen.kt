package com.logix.transit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.logix.transit.domain.AppLanguage
import com.logix.transit.domain.Stop
import com.logix.transit.domain.TransitDataset
import com.logix.transit.domain.TransitRoute
import com.logix.transit.domain.formatMinutesOfDay
import com.logix.transit.ui.theme.TransitColors

private data class BusCorridor(
    val routeNumber: String,
    val outbound: TransitRoute,
    val inbound: TransitRoute?,
    val orderedStops: List<Stop>,
    val minHeadway: Int,
    val maxHeadway: Int,
    val firstBusMinutes: Int,
    val lastBusMinutes: Int
)

@Composable
fun LinesScreen(
    dataset: TransitDataset?,
    language: AppLanguage,
    onPlanRoute: (originStopId: String, destStopId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val mr = language == AppLanguage.MR
    var query by rememberSaveable { mutableStateOf("") }
    var expandedRouteNumber by rememberSaveable { mutableStateOf<String?>(null) }

    val corridors = remember(dataset) {
        buildCorridors(dataset)
    }

    val filteredCorridors = remember(corridors, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            corridors
        } else {
            corridors.filter { corridor ->
                corridor.routeNumber.lowercase().contains(q) ||
                    "bus ${corridor.routeNumber}".lowercase().contains(q) ||
                    corridor.outbound.nameEn.lowercase().contains(q) ||
                    corridor.outbound.nameMr.lowercase().contains(q) ||
                    corridor.orderedStops.any { stop ->
                        stop.nameEn.lowercase().contains(q) ||
                            stop.nameMr.lowercase().contains(q) ||
                            stop.aliases.any { it.lowercase().contains(q) }
                    }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(TransitColors.Canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "lines_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (mr) "शहर बस मार्ग" else "City Bus Lines",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TransitColors.Ink
                        )
                        Spacer(Modifier.height(2.dp))
                        val countLabel = if (mr) {
                            "${corridors.size} प्रमुख मार्ग · छत्रपती संभाजीनगर"
                        } else {
                            "${corridors.size} corridors · Chhatrapati Sambhajinagar"
                        }
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = TransitColors.Muted
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TransitColors.TealTint,
                        border = BorderStroke(1.dp, TransitColors.TealContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = TransitIcons.Bus,
                                contentDescription = null,
                                tint = TransitColors.TealDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ASCDCL",
                                style = MaterialTheme.typography.labelSmall,
                                color = TransitColors.TealDark
                            )
                        }
                    }
                }

                CorridorFilterField(
                    query = query,
                    onQueryChange = { query = it },
                    language = language
                )
            }
        }

        if (dataset == null) {
            item(key = "lines_loading") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = TransitColors.Card,
                    border = BorderStroke(1.dp, TransitColors.Border)
                ) {
                    Text(
                        text = if (mr) "बस मार्ग लोड होत आहेत…" else "Loading bus corridors…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TransitColors.Muted,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else if (filteredCorridors.isEmpty()) {
            item(key = "lines_empty") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = TransitColors.Card,
                    border = BorderStroke(1.dp, TransitColors.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (mr) "जुळणारे बस मार्ग सापडले नाहीत" else "No matching bus lines",
                            style = MaterialTheme.typography.titleMedium,
                            color = TransitColors.Ink
                        )
                        Text(
                            text = if (mr) {
                                "मार्ग क्रमांक (उदा. 19) किंवा थांब्याचे नाव (उदा. CIDCO, Waluj) शोधा."
                            } else {
                                "Try a route number (e.g. 19) or stop name (e.g. CIDCO, Waluj)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TransitColors.Muted
                        )
                    }
                }
            }
        } else {
            items(filteredCorridors, key = { it.routeNumber }) { corridor ->
                val expanded = expandedRouteNumber == corridor.routeNumber
                CorridorCard(
                    corridor = corridor,
                    language = language,
                    expanded = expanded,
                    onToggle = {
                        expandedRouteNumber = if (expanded) null else corridor.routeNumber
                    },
                    onPlanRoute = onPlanRoute
                )
            }
        }

        item(key = "lines_footer") {
            Text(
                text = if (mr) {
                    "मार्ग रचना आणि वारंवारता नमुना अंदाज आहेत; कृपया Chalo किंवा चालकाकडून खात्री करा."
                } else {
                    "Corridor alignments and frequencies are prototype estimates; verify with Chalo or the operator."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TransitColors.Subtle,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun CorridorFilterField(
    query: String,
    onQueryChange: (String) -> Unit,
    language: AppLanguage
) {
    val mr = language == AppLanguage.MR
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        shape = RoundedCornerShape(12.dp),
        color = TransitColors.Card,
        border = BorderStroke(
            width = 1.dp,
            color = if (query.isNotEmpty()) TransitColors.Teal else TransitColors.Border
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = TransitColors.Subtle,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = if (mr) {
                            "मार्ग क्रमांक किंवा थांबा शोधा…"
                        } else {
                            "Filter by route number or stop name…"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TransitColors.Subtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TransitColors.Ink),
                    cursorBrush = SolidColor(TransitColors.Teal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = if (mr) "शोध साफ करा" else "Clear filter",
                        tint = TransitColors.Muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(10.dp))
            }
        }
    }
}

@Composable
private fun CorridorCard(
    corridor: BusCorridor,
    language: AppLanguage,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPlanRoute: (originStopId: String, destStopId: String) -> Unit
) {
    val mr = language == AppLanguage.MR
    val firstStop = corridor.orderedStops.firstOrNull()
    val lastStop = corridor.orderedStops.lastOrNull()

    val corridorTitle = if (firstStop != null && lastStop != null && firstStop.id != lastStop.id) {
        "${firstStop.displayName(language)} ↔ ${lastStop.displayName(language)}"
    } else {
        corridor.outbound.displayName(language)
    }

    val headwayText = if (corridor.minHeadway == corridor.maxHeadway) {
        if (mr) "दर ~${corridor.minHeadway} मि. अंदाजे" else "Every ~${corridor.minHeadway} min est."
    } else {
        if (mr) {
            "दर ~${corridor.minHeadway}–${corridor.maxHeadway} मि. अंदाजे"
        } else {
            "Every ~${corridor.minHeadway}–${corridor.maxHeadway} min est."
        }
    }
    val stopCount = corridor.orderedStops.size.takeIf { it > 0 } ?: corridor.outbound.orderedStopIds.size
    val stopCountText = if (mr) "$stopCount थांबे" else "$stopCount stops"
    val metadataLine = "$headwayText · $stopCountText"

    val expandSpec = remember {
        spring<IntSize>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }
    val fadeSpec = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = TransitColors.Card,
        border = BorderStroke(
            width = if (expanded) 1.5.dp else 1.dp,
            color = if (expanded) TransitColors.Teal else TransitColors.Border
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 68.dp)
                    .clickable(role = Role.Button, onClick = onToggle)
                    .semantics {
                        contentDescription = "$corridorTitle, $metadataLine"
                    }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Crisp #0F766E rectangular bus signage pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TransitColors.Teal
                ) {
                    Text(
                        text = if (mr) "बस ${corridor.routeNumber}" else "Bus ${corridor.routeNumber}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = corridorTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TransitColors.Ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = metadataLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = TransitColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expanded) {
                        if (mr) "लपवा" else "Collapse"
                    } else {
                        if (mr) "थांबे पहा" else "Expand stops"
                    },
                    tint = TransitColors.Muted,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = expandSpec) + fadeIn(animationSpec = fadeSpec),
                exit = shrinkVertically(animationSpec = expandSpec) + fadeOut(animationSpec = fadeSpec)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = TransitColors.Border)

                    // Quiet service window strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (mr) "मार्ग थांबे" else "Ordered stops",
                            style = MaterialTheme.typography.labelMedium,
                            color = TransitColors.Muted
                        )
                        Text(
                            text = "${formatMinutesOfDay(corridor.firstBusMinutes)} – ${formatMinutesOfDay(corridor.lastBusMinutes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TransitColors.Subtle
                        )
                    }

                    // Ordered stops with crisp vertical mini-spine
                    Column(modifier = Modifier.fillMaxWidth()) {
                        corridor.orderedStops.forEachIndexed { index, stop ->
                            val isFirst = index == 0
                            val isLast = index == corridor.orderedStops.lastIndex
                            StopSpineRow(
                                stopName = stop.displayName(language),
                                isFirst = isFirst,
                                isLast = isLast
                            )
                        }
                    }

                    // Two 48dp action buttons: Plan outbound / Plan return
                    val firstId = firstStop?.id ?: corridor.outbound.orderedStopIds.firstOrNull()
                    val lastId = lastStop?.id ?: corridor.outbound.orderedStopIds.lastOrNull()
                    if (!firstId.isNullOrBlank() && !lastId.isNullOrBlank() && firstId != lastId) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onPlanRoute(firstId, lastId) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TransitColors.Teal,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (mr) "जाण्याचा मार्ग" else "Plan outbound",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            OutlinedButton(
                                onClick = { onPlanRoute(lastId, firstId) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, TransitColors.Teal),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = TransitColors.TealDark
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (mr) "परतीचा मार्ग" else "Plan return",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StopSpineRow(
    stopName: String,
    isFirst: Boolean,
    isLast: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(20.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            // Top connector segment
            if (!isFirst) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight(0.5f)
                        .align(Alignment.TopCenter)
                        .background(TransitColors.Teal.copy(alpha = 0.35f))
                )
            }
            // Bottom connector segment
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight(0.5f)
                        .align(Alignment.BottomCenter)
                        .background(TransitColors.Teal.copy(alpha = 0.35f))
                )
            }
            // Stop node dot
            val dotColor = when {
                isFirst -> TransitColors.Origin
                isLast -> TransitColors.Dest
                else -> TransitColors.Card
            }
            val dotSize = if (isFirst || isLast) 10.dp else 8.dp
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(dotColor)
                    .then(
                        if (!isFirst && !isLast) {
                            Modifier.border(2.dp, TransitColors.Teal, CircleShape)
                        } else {
                            Modifier
                        }
                    )
            )
        }

        Spacer(Modifier.width(10.dp))

        Text(
            text = stopName,
            style = if (isFirst || isLast) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = if (isFirst || isLast) TransitColors.Ink else TransitColors.Muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(vertical = 5.dp)
        )
    }
}

private fun buildCorridors(dataset: TransitDataset?): List<BusCorridor> {
    if (dataset == null) return emptyList()
    return dataset.routes
        .groupBy { it.routeNumber.trim() }
        .map { (routeNumber, routes) ->
            val outbound = routes.firstOrNull {
                it.direction.equals("UP", ignoreCase = true) ||
                    it.direction.equals("OUTBOUND", ignoreCase = true)
            } ?: routes.first()
            val inbound = routes.firstOrNull { it.routeId != outbound.routeId }
            val stops = outbound.orderedStopIds.mapNotNull { dataset.stopsById[it] }
            val headways = routes.map { it.headwayMinutes }.filter { it > 0 }
            val minHeadway = headways.minOrNull() ?: outbound.headwayMinutes
            val maxHeadway = headways.maxOrNull() ?: outbound.headwayMinutes
            val firstBus = routes.minOf { it.firstBusMinutes }
            val lastBus = routes.maxOf { it.lastBusMinutes }
            BusCorridor(
                routeNumber = routeNumber,
                outbound = outbound,
                inbound = inbound,
                orderedStops = stops,
                minHeadway = minHeadway,
                maxHeadway = maxHeadway,
                firstBusMinutes = firstBus,
                lastBusMinutes = lastBus
            )
        }
        .sortedWith(
            compareBy<BusCorridor>(
                { it.routeNumber.takeWhile(Char::isDigit).toIntOrNull() ?: Int.MAX_VALUE },
                { it.routeNumber }
            )
        )
}
