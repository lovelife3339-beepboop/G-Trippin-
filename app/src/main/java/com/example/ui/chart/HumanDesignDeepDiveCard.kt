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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.*
import com.example.ui.theme.*

private enum class HdDeepDiveTab(val label: String) {
    TYPE_AUTH("Energy & Choices"),
    BIG_THREE("Big 3 + Style"),
    OPEN_CENTERS("Energy Drains")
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
                            text = "Human Design & Big 3 Guide",
                            color = TextWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Plain-English guide to your energy, decisions & style",
                            color = EmeraldEarth,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalButton(
                    onClick = { showCustomizePicker = !showCustomizePicker },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = GoldPrimary.copy(alpha = 0.16f),
                        contentColor = GoldLight
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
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
                        text = if (showCustomizePicker) "Done" else "Adjust",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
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
                            text = "Already know your Human Design results? Pick them below to customize your guide:",
                            color = GoldLight,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        Text("ENERGY TYPE (HOW YOUR BATTERY RUNS)", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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

                        Text("DECISION STYLE (INNER AUTHORITY)", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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

                        Text("PERSONALITY STYLE (PROFILE NUMBERS)", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                HdMetricChip("BATTERY TYPE", selectedType, Modifier.weight(1f))
                HdMetricChip("DECISION STYLE", selectedAuthority, Modifier.weight(1f))
                HdMetricChip("STYLE PAIR", selectedProfile, Modifier.weight(0.72f))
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
                        "Explain in friendly, everyday language what being a $selectedType with $selectedAuthority decision style ($selectedProfile profile) and $sun Sun / $moon Moon / $rising Rising (${chart.houseSystem.displayName} houses) means for my energy, relationships, and travel."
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
                Text("Ask AI Advisor in Plain English", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TypeAndAuthorityContent(guidance: FullHumanDesignGuidance) {
    val ta = guidance.typeAuthority
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Quick translation: 'Type' is how your daily energy works best. 'Authority' is simply the best gut-check method to trust before saying yes.",
            color = TextMuted,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )

        InsightBlockCard(
            title = "How Your ${ta.energyType} Energy Works",
            accent = GoldLight,
            body = "Best Approach: ${ta.strategySummary}\n\nYour Vibe in a Room: ${ta.auraMechanics}"
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = EmeraldEarth.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("WHEN YOU'RE IN FLOW", color = EmeraldEarth, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                    Text("BURNOUT WARNING SIGN", color = Color(0xFFFCA5A5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(ta.notSelfWarning, color = TextWhite, fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
        }

        InsightBlockCard(
            title = "How You Best Make Decisions (${ta.authority})",
            accent = MysticViolet,
            body = "${ta.authorityMechanics}\n\n• Green Light (YES): ${ta.yesSignal}\n• Red Flag (NO): ${ta.noSignal}"
        )

        InsightBlockCard(
            title = "Putting Your Energy & Decisions Together",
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
                Text("YOUR 9 ENERGY CENTERS (BUILT-IN VS. SPONGE MODE)", color = GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Steady & Built-In (Consistent traits): ${if (guidance.definedCenters.isEmpty()) "None — you reflect your surroundings like a mirror" else guidance.definedCenters.joinToString(" • ")}",
                    color = EmeraldEarth,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Text(
                    text = "Sponge Mode (Where you pick up others' moods & energy): ${guidance.openCenters.joinToString(" • ")}",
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
    val firstNum = inter.profileCode.substringBefore("/")
    val secondNum = inter.profileCode.substringAfter("/", "")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = Color(0xFF1E1B4B),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("YOUR PERSONALITY STYLE + ZODIAC BIG 3", color = MysticViolet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(inter.profileTitle, color = GoldLight, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                if (secondNum.isNotBlank()) {
                    Text(
                        text = "What the numbers mean: $firstNum is how you feel yourself operating; $secondNum is the natural vibe others notice in you.",
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
                Text(inter.elementHarmonyNote, color = Color(0xFFE2E8F0), fontSize = 12.sp, lineHeight = 17.sp)
            }
        }

        InsightBlockCard(
            title = "☀️ Core Personality (Sun Sign + Everyday Style)",
            accent = Color(0xFFFFD700),
            body = inter.sunIntersection
        )
        InsightBlockCard(
            title = "🌙 Inner Comfort (Moon Sign + How You Unwind)",
            accent = Color(0xFFD1D5DB),
            body = inter.moonIntersection
        )
        InsightBlockCard(
            title = "⬆️ First Impression (Rising Sign + ${guidance.typeAuthority.energyType} Vibe)",
            accent = Color(0xFFA855F7),
            body = inter.risingIntersection
        )
        InsightBlockCard(
            title = "🏠 Life Chapters (${chart.houseSystem.displayName} vs Whole/Placidus)",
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
        Text(
            text = "Any center in 'Sponge Mode' absorbs stress, rush, or moods from people nearby. Tap a card below to see warning signs and quick resets.",
            color = TextMuted,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )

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
                    Text("Wiped Out by Crowds? ($environment Recharge)", color = Color(0xFFFDE68A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
                                text = "⚠️ Watch Out For: ${item.fatigueWarningSign}",
                                color = Color(0xFFFCA5A5),
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                            Text(
                                text = "✅ Easy Reset: ${item.practicalResetHabit}",
                                color = Color(0xFFA7F3D0),
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                            Text(
                                text = "✈️ Travel Tip: ${item.travelBoundaryTip}",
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
            Text(
                text = label,
                color = TextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                color = GoldLight,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                lineHeight = 15.sp,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
