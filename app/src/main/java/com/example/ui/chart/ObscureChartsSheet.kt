package com.example.ui.chart

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

private enum class ObscureChartTab(val title: String) {
    PRENATAL("Pre-Natal"),
    HARMONICS("Harmonics & Arcs"),
    DIRECTIONS("Primary Directions"),
    ASTEROIDS("Asteroid Returns")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObscureChartsSheet(
    calculatedChart: CalculatedBirthChart,
    onAskAiDeepDive: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    var activeTab by remember { mutableStateOf(ObscureChartTab.PRENATAL) }
    var selectedHarmonic by remember { mutableIntStateOf(5) }
    var solarArcAge by remember { mutableFloatStateOf(29f) }
    var directionAge by remember { mutableFloatStateOf(30f) }

    val preNatalReport = remember(calculatedChart.birthDate, calculatedChart.birthTime, calculatedChart.birthCity) {
        ObscureChartsEngine.calculatePreNatalReport(
            birthDate = calculatedChart.birthDate,
            birthTime = calculatedChart.birthTime,
            birthCity = calculatedChart.birthCity
        )
    }

    val harmonicChart = remember(calculatedChart, selectedHarmonic, solarArcAge) {
        ObscureChartsEngine.calculateHarmonicChart(
            chart = calculatedChart,
            harmonicNumber = selectedHarmonic,
            solarArcAge = solarArcAge.toDouble()
        )
    }

    val primaryDirections = remember(calculatedChart, directionAge) {
        ObscureChartsEngine.calculatePrimaryDirections(
            chart = calculatedChart,
            currentAge = directionAge.toDouble()
        )
    }

    val asteroidReturns = remember(calculatedChart) {
        ObscureChartsEngine.calculateAllAsteroidReturns(calculatedChart)
    }

    Surface(
        color = CosmicDarkBackground,
        modifier = Modifier
            .fillMaxSize()
            .testTag("obscure_charts_overlay")
    ) {
        Scaffold(
            containerColor = CosmicDarkBackground,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Bonus & Deep-Dive Charts",
                                color = TextWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${calculatedChart.birthDate} • ${calculatedChart.birthCity}",
                                color = GoldLight,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_obscure_charts_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextWhite)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CosmicDarkSurface)
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CosmicDarkSurface)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ObscureChartTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = CosmicDarkBackground
                            ),
                            modifier = Modifier.testTag("obscure_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        ObscureChartTab.PRENATAL -> {
                            item {
                                PlainChartIntroCard(
                                    title = "Before You Were Born (Plain English)",
                                    body = "Think of this as your 'backstory' chart—looking at the Moon phase right before your birth and ~9 months earlier to spot the moods and places that instinctively feel familiar."
                                )
                            }
                            item {
                                Text(
                                    text = preNatalReport.synthesisOverview,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            }
                            item {
                                PreNatalCard(preNatalReport.syzygy, GoldPrimary)
                            }
                            item {
                                PreNatalCard(preNatalReport.conceptionEpoch, AzureMercury)
                            }
                            item {
                                OutlinedButton(
                                    onClick = {
                                        onAskAiDeepDive("Analyze my Pre-Natal Syzygy (${preNatalReport.syzygy.moonSign.displayName}) and Conception Epoch (${preNatalReport.conceptionEpoch.sunSign.displayName} Sun) for travel sanctuary affinity.")
                                    },
                                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Ask AI to Interpret Pre-Natal Lineages",
                                        color = GoldLight,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        ObscureChartTab.HARMONICS -> {
                            item {
                                PlainChartIntroCard(
                                    title = "Hidden Talents & Life Chapters",
                                    body = "Harmonics zoom in on hidden strengths in your birth chart (like creativity or spiritual flow). The age slider shows how your chart gently shifts year by year."
                                )
                            }
                            item {
                                Text("PICK A HIDDEN THEME LENS (H4 – H24)", color = GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(4, 5, 7, 9, 12, 16, 24).forEach { h ->
                                        FilterChip(
                                            selected = selectedHarmonic == h,
                                            onClick = { selectedHarmonic = h },
                                            label = { Text("H$h") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MysticViolet,
                                                selectedLabelColor = TextWhite
                                            ),
                                            modifier = Modifier.testTag("harmonic_chip_$h")
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Solar Arc Age: ${solarArcAge.roundToInt()} yrs (+${"%.1f".format(harmonicChart.solarArcOffsetDeg)}°)", color = AzureMercury, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Slider(
                                    value = solarArcAge,
                                    onValueChange = { solarArcAge = it },
                                    valueRange = 0f..90f,
                                    colors = SliderDefaults.colors(thumbColor = GoldPrimary, activeTrackColor = GoldPrimary)
                                )
                            }

                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1636)),
                                    border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(harmonicChart.harmonicName, color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text(harmonicChart.harmonicFocus, color = AzureMercury, fontSize = 12.sp)
                                        Text(harmonicChart.interpretation, color = TextWhite, fontSize = 13.sp, lineHeight = 19.sp)
                                    }
                                }
                            }

                            items(harmonicChart.placements) { hp ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Text(hp.planet.symbol, color = Color(hp.planet.colorHex), fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
                                            Column {
                                                Text(hp.planet.displayName, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text("Natal ${"%.1f".format(hp.natalDegree)}° → Solar Arc ${hp.solarArcSign.displayName}", color = TextMuted, fontSize = 11.sp)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = MysticViolet.copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "H$selectedHarmonic ${hp.harmonicSign.symbol} ${"%.1f".format(hp.harmonicDegreeInSign)}°",
                                                color = GoldLight,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        ObscureChartTab.DIRECTIONS -> {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = "Life Chapter Milestones (~1° per year)",
                                            color = GoldPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Slide to any age (${directionAge.roundToInt()} yrs) to see which big life chapters—like career shifts, moves, or identity glow-ups—highlight around that time.",
                                            color = TextMuted,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        )
                                        Slider(
                                            value = directionAge,
                                            onValueChange = { directionAge = it },
                                            valueRange = 14f..80f,
                                            colors = SliderDefaults.colors(thumbColor = EmeraldEarth, activeTrackColor = EmeraldEarth)
                                        )
                                    }
                                }
                            }

                            items(primaryDirections) { hit ->
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (hit.isActiveWindow) Color(0xFF15292E) else CosmicDarkSurfaceVariant
                                    ),
                                    border = if (hit.isActiveWindow) BorderStroke(1.dp, EmeraldEarth) else BorderStroke(1.dp, CosmicBorder),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${hit.promittor.symbol} ${hit.promittor.displayName} ${hit.aspectName} ${hit.significatorLabel}",
                                                color = TextWhite,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                color = if (hit.isActiveWindow) EmeraldEarth.copy(alpha = 0.25f) else GoldPrimary.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "Age ${"%.1f".format(hit.exactAgeYears)} (${hit.exactYear})",
                                                    color = if (hit.isActiveWindow) EmeraldEarth else GoldLight,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${hit.motion} Motion • Arc ${"%.2f".format(hit.arcDegrees)}°",
                                            color = AzureMercury,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = hit.interpretation,
                                            color = Color(0xFFD1D5DB),
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        )
                                    }
                                }
                            }
                        }

                        ObscureChartTab.ASTEROIDS -> {
                            item {
                                PlainChartIntroCard(
                                    title = "What Are Asteroids & Returns?",
                                    body = "Beyond the main planets, these smaller cosmic bodies highlight niche parts of life—like healing, nurturing, romance, or independence. A 'return' is simply when one circles back to where it was when you were born."
                                )
                            }
                            items(asteroidReturns) { ret ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.3f)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(ret.asteroid.symbol, color = GoldPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(ret.asteroid.displayName, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                                    Text("${ret.asteroid.category} • Cycle ${"%.2f".format(ret.asteroid.orbitalPeriodYears)}y", color = MysticViolet, fontSize = 11.sp)
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                color = EmeraldEarth.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "Next: ${ret.nextReturnDateLabel}",
                                                    color = EmeraldEarth,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Natal: ${ret.natalSign.symbol} ${ret.natalSign.displayName} ${"%.1f".format(ret.natalDegree % 30.0)}° (House ${ret.natalHouse}) • Prev Return: ${ret.previousReturnYear} • Opposition Half-Return: ${ret.halfReturnYear}",
                                            color = AzureMercury,
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            text = ret.interpretation,
                                            color = Color(0xFFE2E8F0),
                                            fontSize = 12.sp,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreNatalCard(snapshot: PreNatalEpochSnapshot, accentColor: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(snapshot.title, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("${snapshot.subtitle} • ${snapshot.epochDateLabel}", color = TextMuted, fontSize = 11.sp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(onClick = {}, label = { Text("☉ ${snapshot.sunSign.displayName}", fontSize = 11.sp, maxLines = 1) })
                AssistChip(onClick = {}, label = { Text("☽ ${snapshot.moonSign.displayName}", fontSize = 11.sp, maxLines = 1) })
                AssistChip(onClick = {}, label = { Text("AC ${snapshot.ascendantSign.displayName}", fontSize = 11.sp, maxLines = 1) })
            }
            snapshot.placementsSummary.forEach { line ->
                Text("• $line", color = GoldLight, fontSize = 12.sp)
            }
            Text(snapshot.interpretation, color = TextWhite, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun PlainChartIntroCard(title: String, body: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161333)),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(body, color = TextMuted, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

