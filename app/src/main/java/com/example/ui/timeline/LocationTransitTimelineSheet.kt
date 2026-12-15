package com.example.ui.timeline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AngleType
import com.example.astro.AstrocartographyEngine
import com.example.astro.LocationReading
import com.example.astro.PlanetaryTransitEvent
import com.example.ui.theme.*

/**
 * Vertical Timeline Visualization displaying historical and future peak dates of
 * planetary resonance for a selected location (inspired by Recharts-style clean data storytelling).
 */
@Composable
fun LocationTransitTimelineSheet(
    reading: LocationReading,
    onDismiss: () -> Unit
) {
    val timelineEvents = remember(reading) {
        AstrocartographyEngine.computeTransitTimeline(reading)
    }

    var selectedFilter by remember { mutableStateOf("All") } // "All", "Historical", "Upcoming"
    var expandedEventIndex by remember { mutableStateOf<Int?>(3) } // default expand the peak 2026/2027 transit

    val filteredEvents = remember(timelineEvents, selectedFilter) {
        when (selectedFilter) {
            "Historical" -> timelineEvents.filter { it.historicalOrFuture == "Historical" }
            "Upcoming" -> timelineEvents.filter { it.historicalOrFuture == "Upcoming" }
            else -> timelineEvents
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("transit_timeline_sheet")
    ) {
        // Sheet Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(GoldPrimary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Timeline, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Transit Resonance Timeline",
                        color = TextWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${reading.locationName} • Historical & Future Peak Windows",
                        color = TextMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextWhite)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Recharts-style Trend Mini Bar
        Card(
            colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Planetary Intensity Trajectory",
                        color = GoldLight,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Max Peak: 96%",
                        color = EmeraldEarth,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Mini graph rendering
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val n = timelineEvents.size
                    val step = if (n > 1) w / (n - 1) else w

                    for (i in 0 until n - 1) {
                        val e1 = timelineEvents[i]
                        val e2 = timelineEvents[i + 1]

                        val x1 = i * step
                        val y1 = h - (e1.resonanceIntensity / 100f) * h
                        val x2 = (i + 1) * step
                        val y2 = h - (e2.resonanceIntensity / 100f) * h

                        val isFuture = e2.historicalOrFuture == "Upcoming"
                        val strokeColor = if (isFuture) GoldPrimary else MysticViolet

                        drawLine(
                            color = strokeColor,
                            start = Offset(x1, y1),
                            end = Offset(x2, y2),
                            strokeWidth = 3.dp.toPx(),
                            pathEffect = if (isFuture) null else PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f)
                        )

                        // Point node
                        drawCircle(
                            color = strokeColor,
                            radius = 4.dp.toPx(),
                            center = Offset(x1, y1)
                        )
                    }

                    // Last point node
                    val lastE = timelineEvents.last()
                    val lastX = (n - 1) * step
                    val lastY = h - (lastE.resonanceIntensity / 100f) * h
                    drawCircle(
                        color = GoldPrimary,
                        radius = 5.dp.toPx(),
                        center = Offset(lastX, lastY)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Timeframe Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Historical", "Upcoming").forEach { filter ->
                val isSelected = selectedFilter == filter
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (filter == "Upcoming") GoldPrimary else MysticViolet,
                        selectedLabelColor = Color.Black
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Vertical Timeline List
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            itemsIndexed(filteredEvents) { idx, event ->
                val isExpanded = expandedEventIndex == idx
                val isUpcoming = event.historicalOrFuture == "Upcoming"
                val planetColor = Color(event.planet.colorHex)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clickable { expandedEventIndex = if (isExpanded) null else idx }
                ) {
                    // Vertical Timeline Rail (Recharts Style)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(36.dp)
                            .fillMaxHeight()
                    ) {
                        // Node marker
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (isUpcoming) planetColor else CosmicDarkSurfaceVariant)
                                .border(
                                    BorderStroke(2.dp, if (isUpcoming) GoldPrimary else CosmicBorder),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = event.planet.symbol,
                                color = if (isUpcoming) Color.Black else TextWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Connecting vertical stem
                        if (idx < filteredEvents.size - 1) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .weight(1f)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                if (isUpcoming) GoldPrimary else MysticViolet,
                                                CosmicBorder
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Event Card
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUpcoming) CosmicDarkSurface else CosmicDarkSurfaceVariant.copy(alpha = 0.7f)
                        ),
                        border = if (isUpcoming && event.resonanceIntensity >= 95) {
                            BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.8f))
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = event.dateLabel,
                                        color = if (isUpcoming) GoldLight else TextMuted,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (isUpcoming) EmeraldEarth.copy(alpha = 0.2f) else MysticViolet.copy(alpha = 0.2f)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = event.historicalOrFuture,
                                            color = if (isUpcoming) EmeraldEarth else Color(0xFFDDD6FE),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
                                    text = "${event.resonanceIntensity}% Peak",
                                    color = if (event.resonanceIntensity >= 90) GoldPrimary else TextMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = event.theme,
                                color = TextWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                text = "${event.planet.displayName} ${event.angle.displayName} (${event.phaseType})",
                                color = planetColor,
                                fontSize = 12.sp
                            )

                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.padding(top = 8.dp)) {
                                    Divider(color = CosmicBorder)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = event.guidance,
                                        color = Color(0xFFE2E8F0),
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
