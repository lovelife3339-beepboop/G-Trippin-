package com.example.ui.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.CyclocartographySnapshot
import com.example.ui.theme.*
import kotlin.math.roundToInt

/**
 * Scrollable layer toggle strip shown on top of the interactive atlas.
 */
@Composable
fun MapLayerControlStrip(
    showNatalLines: Boolean,
    onToggleNatalLines: () -> Unit,
    showTownsAndSuburbs: Boolean,
    onToggleTownsAndSuburbs: () -> Unit,
    showCyclocartography: Boolean,
    onToggleCyclocartography: () -> Unit,
    showLocalSpace: Boolean,
    onToggleLocalSpace: () -> Unit,
    localSpaceFromPin: Boolean,
    onToggleLocalSpaceOrigin: () -> Unit,
    showGeodetic: Boolean,
    onToggleGeodetic: () -> Unit,
    onOpenAlmanac: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = showNatalLines,
            onClick = onToggleNatalLines,
            label = { Text("Natal", fontSize = 11.sp) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = GoldPrimary,
                selectedLabelColor = CosmicDarkBackground
            ),
            modifier = Modifier.testTag("layer_chip_natal")
        )
        FilterChip(
            selected = showTownsAndSuburbs,
            onClick = onToggleTownsAndSuburbs,
            leadingIcon = {
                Icon(Icons.Filled.HomeWork, contentDescription = null, modifier = Modifier.size(14.dp))
            },
            label = { Text("Towns & Suburbs", fontSize = 11.sp) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = EmeraldEarth,
                selectedLabelColor = CosmicDarkBackground
            ),
            modifier = Modifier.testTag("layer_chip_towns")
        )
        FilterChip(
            selected = showCyclocartography,
            onClick = onToggleCyclocartography,
            leadingIcon = {
                Icon(Icons.Filled.Timelapse, contentDescription = null, modifier = Modifier.size(14.dp))
            },
            label = { Text("Cyclocartography", fontSize = 11.sp) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = AzureMercury,
                selectedLabelColor = CosmicDarkBackground
            ),
            modifier = Modifier.testTag("layer_chip_cyclo")
        )
        FilterChip(
            selected = showLocalSpace,
            onClick = onToggleLocalSpace,
            leadingIcon = {
                Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(14.dp))
            },
            label = { Text("Local Space", fontSize = 11.sp) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = RoseVenus,
                selectedLabelColor = CosmicDarkBackground
            ),
            modifier = Modifier.testTag("layer_chip_local_space")
        )
        if (showLocalSpace) {
            AssistChip(
                onClick = onToggleLocalSpaceOrigin,
                label = {
                    Text(
                        text = if (localSpaceFromPin) "Origin: Pin" else "Origin: Birth",
                        fontSize = 11.sp,
                        color = GoldLight
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = CosmicDarkSurfaceVariant
                ),
                border = BorderStroke(1.dp, RoseVenus.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("local_space_origin_toggle")
            )
        }
        FilterChip(
            selected = showGeodetic,
            onClick = onToggleGeodetic,
            leadingIcon = {
                Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(14.dp))
            },
            label = { Text("Geodetic 0°♈", fontSize = 11.sp) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MysticViolet,
                selectedLabelColor = TextWhite
            ),
            modifier = Modifier.testTag("layer_chip_geodetic")
        )
        AssistChip(
            onClick = onOpenAlmanac,
            leadingIcon = {
                Icon(Icons.Filled.MenuBook, contentDescription = "Open Almanac", tint = GoldPrimary, modifier = Modifier.size(15.dp))
            },
            label = {
                Text(
                    text = "Almanac & Search",
                    fontSize = 11.sp,
                    color = GoldLight,
                    fontWeight = FontWeight.SemiBold
                )
            },
            colors = AssistChipDefaults.assistChipColors(containerColor = Color(0xFF1A1538)),
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
            modifier = Modifier.testTag("open_almanac_map_chip")
        )
    }
}

/**
 * Animated Cyclocartography transit playback HUD with Play/Pause, +/-365d scrubber, and current sky summary.
 */
@Composable
fun CyclocartographyPlaybackHud(
    visible: Boolean,
    snapshot: CyclocartographySnapshot,
    dayOffset: Double,
    isPlaying: Boolean,
    speedDaysPerSec: Double,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit,
    onScrubDayOffset: (Double) -> Unit,
    onResetToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = CosmicDarkSurface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, AzureMercury.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cyclocartography_hud")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("cyclo_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.PauseCircle else Icons.Filled.PlayCircle,
                                contentDescription = if (isPlaying) "Pause transit motion" else "Animate transits",
                                tint = AzureMercury,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cyclocartography • ${snapshot.dateLabel}",
                                color = TextWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${snapshot.headlineSummary} (${if (dayOffset >= 0) "+" else ""}${dayOffset.roundToInt()}d)",
                                color = AzureMercury,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(
                            onClick = onCycleSpeed,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("cyclo_speed_button")
                        ) {
                            Text(
                                text = "${speedDaysPerSec.roundToInt()}d/s",
                                color = GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(
                            onClick = onResetToday,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("cyclo_reset_button")
                        ) {
                            Text("Today", color = EmeraldEarth, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Slider(
                    value = dayOffset.toFloat().coerceIn(-180f, 365f),
                    onValueChange = { onScrubDayOffset(it.toDouble()) },
                    valueRange = -180f..365f,
                    colors = SliderDefaults.colors(
                        thumbColor = AzureMercury,
                        activeTrackColor = AzureMercury,
                        inactiveTrackColor = CosmicBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cyclo_day_slider")
                )
            }
        }
    }
}
