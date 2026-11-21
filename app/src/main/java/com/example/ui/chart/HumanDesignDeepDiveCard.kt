package com.example.ui.chart

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.*
import com.example.ui.theme.*

private enum class HdDeepDiveTab(val label: String) {
    TYPE_AUTH("Type & Authority"),
    BIG_THREE("Big 3 × Profile"),
    OPEN_CENTERS("Open Centers")
}

@Composable
fun HumanDesignDeepDiveCard(
    chart: CalculatedBirthChart,
    selectedType: String,
    selectedAuthority: String,
    selectedProfile: String,
    selectedEnvironment: String,
    onUpdateHdSelection: (type: String, authority: String, profile: String, environment: String) -> Unit,
    onAskAiDeepDive: (String) -> Unit
) {
    var activeTab by remember { mutableStateOf(HdDeepDiveTab.TYPE_AUTH) }
    var showCustomizePicker by remember { mutableStateOf(false) }

    val guidance = remember(chart, selectedType, selectedAuthority, selectedProfile, selectedEnvironment) {
        HumanDesignInsightsEngine.buildFullGuidance(
            energyType = selectedType,
            authority = selectedAuthority,
            profile = selectedProfile,
            environment = selectedEnvironment,
            chart = chart
        )
    }

    val typeOptions = HumanDesignType.entries.map { it.displayName }
    val authorityOptions = listOf(
        "Sacral",
        "Emotional (Solar Plexus)",
        "Splenic",
        "Ego / Heart",
        "Self-Projected",
        "Lunar"
    )
    val profileOptions = listOf("1/3", "1/4", "2/4", "2/5", "3/5", "3/6", "4/6", "5/1", "5/2", "6/2", "6/3")

    Card(
        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("human_design_deep_dive_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(EmeraldEarth.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Psychology, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Human Design & Big 3 Breakdown",
                            color = TextWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${chart.houseSystem.displayName} Houses • $selectedType ($selectedProfile)",
                            color = EmeraldEarth,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                FilledTonalButton(
                    onClick = { showCustomizePicker = !showCustomizePicker },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = GoldPrimary.copy(alpha = 0.16f),
                        contentColor = GoldLight
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("customize_hd_type_button")
                ) {
                    Icon(
                        imageVector = if (showCustomizePicker) Icons.Filled.ExpandLess else Icons.Filled.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (showCustomizePicker) "Done" else "Share Type",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Share / Select Specific Energy Type, Authority & Profile Drawer
            AnimatedVisibility(visible = showCustomizePicker) {
                Surface(
                    color = Color(0xFF0F172A),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Already know your Energy Type, Authority, or Profile? Tap below to tailor every breakdown & sync:",
                            color = GoldLight,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        Text("ENERGY TYPE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            typeOptions.forEach { tOpt ->
                                FilterChip(
                                    selected = selectedType.equals(tOpt, ignoreCase = true),
                                    onClick = {
                                        val nextAuth = if (tOpt.equals("Reflector", ignoreCase = true)) {
                                            "Lunar"
                                        } else if (selectedAuthority.equals("Lunar", ignoreCase = true)) {
                                            "Sacral"
                                        } else {
                                            selectedAuthority
                                        }
                                        onUpdateHdSelection(tOpt, nextAuth, selectedProfile, selectedEnvironment)
                                    },
                                    label = { Text(tOpt, fontSize = 11.sp) },
                                    modifier = Modifier.testTag("hd_type_option_${tOpt.lowercase().replace(" ", "_")}")
                                )
                            }
                        }

                        Text("INNER AUTHORITY", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            authorityOptions.forEach { aOpt ->
                                FilterChip(
                                    selected = selectedAuthority.equals(aOpt, ignoreCase = true),
                                    onClick = {
                                        onUpdateHdSelection(selectedType, aOpt, selectedProfile, selectedEnvironment)
                                    },
                                    label = { Text(aOpt, fontSize = 11.sp) },
                                    modifier = Modifier.testTag("hd_auth_option_${aOpt.lowercase().replace(" ", "_").replace("/", "_")}")
                                )
                            }
                        }

                        Text("PROFILE LINE PAIR", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            profileOptions.forEach { pOpt ->
                                FilterChip(
                                    selected = selectedProfile == pOpt,
                                    onClick = {
                                        onUpdateHdSelection(selectedType, selectedAuthority, pOpt, selectedEnvironment)
                                    },
                                    label = { Text(pOpt, fontSize = 11.sp) },
                                    modifier = Modifier.testTag("hd_profile_option_${pOpt.replace("/", "_")}")
                                )
                            }
                        }
                    }
                }
            }

            // Core HD Summary Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HdMetricChip("TYPE", selectedType, Modifier.weight(1f))
                HdMetricChip("AUTHORITY", selectedAuthority, Modifier.weight(1f))
                HdMetricChip("PROFILE", selectedProfile, Modifier.weight(0.72f))
            }

            // Section Sub-Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HdDeepDiveTab.entries.forEach { tab ->
                    val isSelected = activeTab == tab
                    FilterChip(
                        selected = isSelected,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                text = if (tab == HdDeepDiveTab.OPEN_CENTERS) {
                                    "${tab.label} (${guidance.openCenters.size})"
                                } else {
                                    tab.label
                                },
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldEarth.copy(alpha = 0.25f),
                            selectedLabelColor = EmeraldEarth
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("hd_tab_${tab.name.lowercase()}")
                    )
                }
            }

            AnimatedContent(
                targetState = activeTab,
                label = "hd_deep_dive_tab_content"
            ) { currentTab ->
                when (currentTab) {
                    HdDeepDiveTab.TYPE_AUTH -> TypeAndAuthorityContent(guidance)
                    HdDeepDiveTab.BIG_THREE -> BigThreeProfileIntersectionContent(chart, guidance)
                    HdDeepDiveTab.OPEN_CENTERS -> OpenCentersPlaybookContent(guidance, selectedEnvironment)
                }
            }

            Button(
                onClick = {
                    val sun = chart.placements.first { it.planet == PlanetType.SUN }.sign.displayName
                    val moon = chart.placements.first { it.planet == PlanetType.MOON }.sign.displayName
                    val rising = chart.risingSign.displayName
                    onAskAiDeepDive(
                        "Give me a personalized coaching plan for my $selectedType with $selectedAuthority Authority ($selectedProfile Profile), $sun Sun / $moon Moon / $rising Rising (${chart.houseSystem.displayName} Houses), and practical tips for protecting my ${guidance.openCenters.size} open centers (${guidance.openCenters.joinToString(", ")}) when traveling."
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldEarth.copy(alpha = 0.22f),
                    contentColor = Color(0xFFA7F3D0)
                ),
                border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("ask_ai_hd_deep_dive_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ask AI Advisor About My Type & Open Centers", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TypeAndAuthorityContent(guidance: FullHumanDesignGuidance) {
    val ta = guidance.typeAuthority
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        InsightBlockCard(
            title = "${ta.energyType} Aura & Strategy",
            accent = GoldLight,
            body = "Strategy: ${ta.strategySummary}\n\nAura Feel: ${ta.auraMechanics}"
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = EmeraldEarth.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("ALIGNED SIGNATURE", color = EmeraldEarth, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(ta.signatureState, color = TextWhite, fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
            Surface(
                color = Color(0xFFEF4444).copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("NOT-SELF WARNING", color = Color(0xFFFCA5A5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(ta.notSelfWarning, color = TextWhite, fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
        }

        InsightBlockCard(
            title = "${ta.authority} Decision Compass",
            accent = MysticViolet,
            body = "${ta.authorityMechanics}\n\n• Clean YES: ${ta.yesSignal}\n• Clean NO: ${ta.noSignal}"
        )

        InsightBlockCard(
            title = "How Your Type + Authority Work Together",
            accent = EmeraldEarth,
            body = ta.typeAuthoritySynergy
        )

        // Defined vs Open Centers summary strip
        Surface(
            color = Color(0xFF0F172A),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CosmicBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ENERGY CENTERS SNAPSHOT", color = GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Defined (Consistent Broadcast): ${if (guidance.definedCenters.isEmpty()) "None (Pure Lunar Mirror)" else guidance.definedCenters.joinToString(" • ")}",
                    color = EmeraldEarth,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Text(
                    text = "Open / Undefined (Empathic Antennas): ${guidance.openCenters.joinToString(" • ")}",
                    color = Color(0xFFFDE68A),
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun BigThreeProfileIntersectionContent(
    chart: CalculatedBirthChart,
    guidance: FullHumanDesignGuidance
) {
    val inter = guidance.bigThreeIntersection
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = Color(0xFF1E1B4B),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("PROFILE × ASTROLOGY ARCHETYPE", color = MysticViolet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(inter.profileTitle, color = GoldLight, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(inter.elementHarmonyNote, color = Color(0xFFE2E8F0), fontSize = 12.sp, lineHeight = 17.sp)
            }
        }

        InsightBlockCard(
            title = "☀️ Sun Sign × Conscious Profile Line",
            accent = Color(0xFFFFD700),
            body = inter.sunIntersection
        )
        InsightBlockCard(
            title = "🌙 Moon Sign × Unconscious Body Line",
            accent = Color(0xFFD1D5DB),
            body = inter.moonIntersection
        )
        InsightBlockCard(
            title = "⬆️ Rising Sign × ${guidance.typeAuthority.energyType} Aura",
            accent = Color(0xFFA855F7),
            body = inter.risingIntersection
        )
        InsightBlockCard(
            title = "🏠 ${chart.houseSystem.displayName} vs Alternate House System Shift",
            accent = EmeraldEarth,
            body = inter.houseSystemNote
        )
    }
}

@Composable
private fun OpenCentersPlaybookContent(
    guidance: FullHumanDesignGuidance,
    environment: String
) {
    var expandedCenter by remember { mutableStateOf(guidance.openCenterPlaybook.firstOrNull()?.centerName) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = Color(0xFF451A03).copy(alpha = 0.4f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Drained by Your Environment? ($environment Reset)", color = Color(0xFFFDE68A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = guidance.environmentDecompressionProtocol,
                    color = Color(0xFFE2E8F0),
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        guidance.openCenterPlaybook.forEach { item ->
            val isExpanded = expandedCenter == item.centerName
            Surface(
                color = Color(0xFF0F172A),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (isExpanded) GoldPrimary.copy(alpha = 0.65f) else CosmicBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedCenter = if (isExpanded) null else item.centerName }
                    .testTag("open_center_card_${item.centerName.take(12).lowercase().replace(" ", "_")}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.centerName,
                            color = GoldLight,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            tint = GoldPrimary
                        )
                    }

                    Text(
                        text = item.absorptionTrigger,
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )

                    AnimatedVisibility(visible = isExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = CosmicBorder)
                            Text(
                                text = "⚠️ Early Warning: ${item.fatigueWarningSign}",
                                color = Color(0xFFFCA5A5),
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                            Text(
                                text = "✅ Practical Reset: ${item.practicalResetHabit}",
                                color = Color(0xFFA7F3D0),
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                            Text(
                                text = "✈️ Travel / Venue Tip: ${item.travelBoundaryTip}",
                                color = Color(0xFFC7D2FE),
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightBlockCard(
    title: String,
    accent: Color,
    body: String
) {
    Surface(
        color = Color(0xFF0F172A),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(body, color = Color(0xFFE2E8F0), fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun HdMetricChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0xFF0F172A),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, CosmicBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(text = label, color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, color = GoldLight, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
