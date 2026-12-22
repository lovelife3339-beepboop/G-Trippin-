package com.example.ui.moodboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.astro.LocationReading
import com.example.astro.PlanetType
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Mood Board Visualization & Social Alignment Matrix.
 * Displays astrocartography atmospheric aesthetics, social connection dynamics,
 * and high-benefit collective network opportunities for the user.
 */
@Composable
fun LocationMoodBoardSheet(
    reading: LocationReading,
    userProfile: UserProfile?,
    onConsultAiSocial: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isRegeneratingMood by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) } // 0: Mood Visualizer, 1: Social Connections & Highest Benefit

    // Select suitable visual asset based on location name or dominant planet
    val moodDrawable = remember(reading.locationName) {
        val nameLower = reading.locationName.lowercase()
        when {
            nameLower.contains("kyoto") || nameLower.contains("tokyo") || nameLower.contains("japan") ->
                R.drawable.img_mood_kyoto_1794258299406
            nameLower.contains("lisbon") || nameLower.contains("madrid") || nameLower.contains("rome") || nameLower.contains("barcelona") ->
                R.drawable.img_mood_lisbon_1794258312400
            else ->
                R.drawable.img_mood_celestial_1794258324274
        }
    }

    val dominantLine = reading.dominantLines.firstOrNull()?.line
    val dominantPlanet = dominantLine?.planet ?: PlanetType.SUN
    val planetColor = Color(dominantPlanet.colorHex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("location_mood_board_sheet")
    ) {
        // Header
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
                        .background(MysticViolet.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MysticViolet, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Cosmic Mood Board & Social Field",
                        color = TextWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${reading.locationName} • Astrocartographic Atmosphere",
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

        Spacer(modifier = Modifier.height(12.dp))

        // Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CosmicDarkSurfaceVariant,
            contentColor = GoldPrimary,
            modifier = Modifier.clip(RoundedCornerShape(10.dp))
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        text = "Aesthetic Mood Board",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        text = "Social Connections & Benefit",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 480.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (selectedTab == 0) {
                // Visual Mood Board Image
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                        border = BorderStroke(1.dp, planetColor.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = moodDrawable),
                                    contentDescription = "Cosmic mood board for ${reading.locationName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Gradient overlay
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, CosmicDarkSurface.copy(alpha = 0.85f))
                                            )
                                        )
                                )

                                // Planetary Tag Overlay
                                Surface(
                                    color = CosmicDarkBackground.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = dominantPlanet.symbol,
                                            color = planetColor,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${dominantPlanet.displayName} Resonance",
                                            color = TextWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                if (isRegeneratingMood) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(CosmicDarkBackground.copy(alpha = 0.75f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(color = GoldPrimary, modifier = Modifier.size(28.dp))
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text("Recalibrating Astrocartographic Vibe...", color = GoldLight, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Regional Aesthetic Atmosphere",
                                    color = GoldLight,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Under the ${dominantLine?.label ?: "planetary sky"}, ${reading.locationName} radiates colors of ${when (dominantPlanet) {
                                        PlanetType.SUN -> "Warm Terracotta, Radiant Gold, and Amber Citrus"
                                        PlanetType.MOON -> "Soft Pearl, Luminous Lavender, and Deep Twilight Indigo"
                                        PlanetType.VENUS -> "Rose Quartz, Sage Velvet, and Champagne Silk"
                                        PlanetType.MERCURY -> "Crisp Cyan, Electric Cobalt, and Architectural Glass"
                                        PlanetType.JUPITER -> "Royal Amethyst, Imperial Ochre, and Expansive Sea Blue"
                                        else -> "Mystic Starlight, Ancient Cedar, and Smoky Obsidian"
                                    }}.",
                                    color = TextWhite,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                // Sensory Palette Elements
                item {
                    Text(
                        text = "Sensory Palettes & Elemental Feel",
                        color = GoldLight,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val useScrollableCards = maxWidth < 360.dp
                        Row(
                            modifier = if (useScrollableCards) {
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            } else {
                                Modifier.fillMaxWidth()
                            },
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val cardModifier = if (useScrollableCards) Modifier.width(124.dp) else Modifier.weight(1f)
                            PaletteCard("Aroma & Air", "Incense, petrichor, sea mist, wild eucalyptus", Icons.Filled.Air, planetColor, cardModifier)
                            PaletteCard("Soundscape", "Temple bells, ocean surf, vibrant street murmur", Icons.Filled.SpatialAudioOff, MysticViolet, cardModifier)
                            PaletteCard("Pacing", "Intentional slowness, creative morning flow", Icons.Filled.Speed, GoldPrimary, cardModifier)
                        }
                    }
                }
            } else {
                // Social Connections & Highest Benefit Section
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.PeopleAlt, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Highest-Benefit Social Alignments",
                                    color = TextWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            SocialAlignmentItem(
                                title = "Collaborative Tribe & Benefactors",
                                description = "Due to the ${dominantLine?.label ?: "planetary"} aura, you naturally attract mentors, patrons, and co-creators who admire your authentic craft.",
                                icon = Icons.Filled.Handshake,
                                color = GoldPrimary
                            )

                            Divider(color = CosmicBorder, modifier = Modifier.padding(vertical = 10.dp))

                            SocialAlignmentItem(
                                title = "Mirror Dynamics & Intimacy",
                                description = "Social interactions act as deep mirrors. You are invited to express vulnerability without fear of judgment; ideal for finding kindred spirits.",
                                icon = Icons.Filled.FavoriteBorder,
                                color = RoseVenus
                            )

                            Divider(color = CosmicBorder, modifier = Modifier.padding(vertical = 10.dp))

                            SocialAlignmentItem(
                                title = "Boundary Mastery",
                                description = "You maintain high natural authority. Protect your schedule from casual drain by engaging in organized salons or focused masterminds.",
                                icon = Icons.Filled.Shield,
                                color = MysticViolet
                            )
                        }
                    }
                }

                // Human Design Social Conditioning
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                        border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Human Design Social Conditioning (${userProfile?.humanDesignType ?: "Personal Energy Type"})",
                                color = GoldLight,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "In ${reading.locationName}, your aura interacts with the local collective frequency. ${when (userProfile?.humanDesignType) {
                                    "Projector" -> "You are invited into circles where your sharp guidance is recognized. Avoid pitching yourself uninvited."
                                    "Generator", "Manifesting Generator" -> "Local encounters will trigger clear sacral 'uh-huh' responses. Follow genuine excitement."
                                    "Manifestor" -> "People here respect clear visionaries; inform your close network of your intentions to dissolve friction."
                                    "Reflector" -> "You will sample diverse subcultures. Let the local lunar transit guide your social decisions."
                                    else -> "Stay anchored in your natural strategy to filter for soul-aligned friendships."
                                }}",
                                color = Color(0xFFE2E8F0),
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    coroutineScope.launch {
                        isRegeneratingMood = true
                        delay(1200)
                        isRegeneratingMood = false
                    }
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Refresh Vibe", fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }

            Button(
                onClick = {
                    onConsultAiSocial("Analyze the social connections, highest benefit opportunities, and aesthetic mood board for ${reading.locationName} (${dominantLine?.label ?: "Planetary lines"}).")
                },
                colors = ButtonDefaults.buttonColors(containerColor = MysticViolet, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1.3f)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Social Consult", fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PaletteCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(description, color = TextMuted, fontSize = 10.sp, lineHeight = 14.sp)
        }
    }
}

@Composable
private fun SocialAlignmentItem(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(title, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(description, color = TextMuted, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}
