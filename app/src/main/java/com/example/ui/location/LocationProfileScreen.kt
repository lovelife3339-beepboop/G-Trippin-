package com.example.ui.location

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.*
import com.example.data.model.LocationInquiry
import com.example.data.model.UserProfile
import com.example.data.model.VibeCheckItem
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LocationProfileSection(val title: String) {
    ALL("Overview"),
    HISTORY("Historical Lines"),
    INFLUENCES("The Lift & The Grit"),
    VIBES("Notes & Vibe Checks")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationProfileScreen(
    locationName: String,
    latitude: Double,
    longitude: Double,
    userProfile: UserProfile?,
    savedInquiry: LocationInquiry?,
    isOfflinePackSaved: Boolean = false,
    onToggleOfflinePack: ((DetailedLocationProfile, String, List<String>) -> Unit)? = null,
    onExportPdfDossier: ((DetailedLocationProfile, String, List<String>) -> Unit)? = null,
    onShareTripCard: ((LocationReading) -> Unit)? = null,
    onOpenFriendCompatibility: ((LocationReading) -> Unit)? = null,
    onOpenAuspiciousDates: ((LocationReading) -> Unit)? = null,
    onClose: () -> Unit,
    onSaveNotesAndVibeChecks: (
        reading: LocationReading,
        notes: String,
        vibeChecks: List<String>
    ) -> Unit,
    onOpenOnMap: (CityLocation) -> Unit,
    onOpenChartOverlay: (CityLocation) -> Unit,
    onAskAi: (LocationReading) -> Unit
) {
    BackHandler { onClose() }

    val profileData = remember(locationName, latitude, longitude, userProfile) {
        AstrocartographyEngine.buildDetailedLocationProfile(
            lat = latitude,
            lon = longitude,
            locationName = locationName,
            birthDate = userProfile?.birthDate,
            birthTime = userProfile?.birthTime,
            birthCity = userProfile?.birthCity,
            birthLat = userProfile?.birthLatitude,
            birthLon = userProfile?.birthLongitude,
            hdType = userProfile?.humanDesignType,
            hdAuthority = userProfile?.humanDesignAuthority,
            hdEnvironment = userProfile?.humanDesignEnvironment
        )
    }

    val reading = profileData.reading
    val cityForActions = remember(locationName, latitude, longitude, profileData) {
        profileData.cityInfo ?: CityLocation(
            name = reading.locationName,
            country = "Destination",
            latitude = latitude,
            longitude = longitude,
            environmentType = userProfile?.humanDesignEnvironment ?: "Shores",
            description = reading.dominantTheme
        )
    }

    val focusManager = LocalFocusManager.current
    var activeSection by remember { mutableStateOf(LocationProfileSection.ALL) }
    var onlyPeakHistory by remember { mutableStateOf(false) }

    // User notes & saved vibe checks synced with savedInquiry without resetting mid-typing
    val inquiryStateKey = "${locationName}_${savedInquiry?.id ?: "new"}"
    var hasEditedNotes by rememberSaveable(inquiryStateKey) { mutableStateOf(false) }
    var notesDraft by rememberSaveable(inquiryStateKey) {
        mutableStateOf(savedInquiry?.userNotes ?: "")
    }
    LaunchedEffect(savedInquiry?.id, savedInquiry?.userNotes) {
        if (!hasEditedNotes) {
            notesDraft = savedInquiry?.userNotes ?: ""
        }
    }
    var vibeChecksList by remember(savedInquiry?.id, savedInquiry?.vibeChecks) {
        mutableStateOf(savedInquiry?.vibeChecks ?: emptyList())
    }

    // New Vibe Check composer state
    val moodOptions = listOf(
        "Electric ✨",
        "Peaceful Sanctuary 🌿",
        "Romantic 💕",
        "Creative Flow 🎨",
        "Grounded 🏔️",
        "Intense ⚡"
    )
    var selectedMood by remember { mutableStateOf(moodOptions.first()) }
    var vibeRating by remember { mutableIntStateOf(5) }
    var vibeNoteInput by rememberSaveable(inquiryStateKey) { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val sunPlacement = profileData.chart.placements.firstOrNull { it.planet == PlanetType.SUN }
    val moonPlacement = profileData.chart.placements.firstOrNull { it.planet == PlanetType.MOON }

    val displayedHistory = remember(profileData, onlyPeakHistory) {
        if (onlyPeakHistory) {
            profileData.historicalPlanetaryLines.filter { it.intensity >= 85 }
        } else {
            profileData.historicalPlanetaryLines
        }
    }

    Surface(
        color = CosmicDarkBackground,
        modifier = Modifier
            .fillMaxSize()
            .testTag("location_profile_screen")
    ) {
        Scaffold(
            containerColor = CosmicDarkBackground,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = reading.locationName,
                                color = TextWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (savedInquiry != null) "Saved Location Profile" else "Cosmic Location Profile",
                                color = GoldLight,
                                fontSize = 11.sp
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("location_profile_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextWhite
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { onOpenOnMap(cityForActions) },
                            modifier = Modifier.testTag("location_profile_map_action")
                        ) {
                            Icon(Icons.Filled.Explore, contentDescription = "View on Map", tint = GoldPrimary)
                        }
                        IconButton(
                            onClick = { onAskAi(reading) },
                            modifier = Modifier.testTag("location_profile_ai_action")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Ask AI", tint = MysticViolet)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CosmicDarkSurface)
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .imePadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
            ) {
                // Hero Location Snapshot Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF1E1B4B).copy(alpha = 0.6f),
                                            CosmicDarkSurface
                                        )
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${profileData.cityInfo?.country ?: "Global Coordinate"} • ${"%.2f".format(latitude)}°, ${"%.2f".format(longitude)}°",
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = reading.dominantLines.firstOrNull()?.line?.label ?: reading.dominantTheme,
                                        color = GoldPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(GoldPrimary.copy(alpha = 0.2f))
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "${reading.overallResonanceScore}/100",
                                            color = GoldPrimary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "HD: ${reading.humanDesignScore}/100",
                                        color = MysticViolet,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = profileData.brunchVerdict,
                                color = TextWhite,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            if (isOfflinePackSaved) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EmeraldEarth.copy(alpha = 0.2f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                        .testTag("offline_pack_ready_badge")
                                ) {
                                    Icon(Icons.Filled.OfflinePin, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Saved for Flight • Available Offline",
                                        color = EmeraldEarth,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onOpenChartOverlay(cityForActions) },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MysticViolet.copy(alpha = 0.25f),
                                        contentColor = Color(0xFFDDD6FE)
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Chart Overlay", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                                }

                                OutlinedButton(
                                    onClick = { onOpenOnMap(cityForActions) },
                                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Map", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Friend Compatibility, Best Dates, Share Card, Offline Pack & PDF Export Actions
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (onOpenFriendCompatibility != null) {
                                    FilledTonalButton(
                                        onClick = { onOpenFriendCompatibility(reading) },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = RoseVenus.copy(alpha = 0.2f),
                                            contentColor = RoseVenus
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("profile_friend_match_button")
                                    ) {
                                        Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Compare Friend", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (onOpenAuspiciousDates != null) {
                                    FilledTonalButton(
                                        onClick = { onOpenAuspiciousDates(reading) },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = GoldPrimary.copy(alpha = 0.2f),
                                            contentColor = GoldLight
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("profile_best_dates_button")
                                    ) {
                                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Best Dates", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (onToggleOfflinePack != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onToggleOfflinePack(profileData, notesDraft.trim(), vibeChecksList)
                                            statusBanner = if (isOfflinePackSaved) {
                                                "Removed ${reading.locationName} from offline packs."
                                            } else {
                                                "Saved ${reading.locationName} for airplane / offline reading!"
                                            }
                                        },
                                        border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldEarth),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("profile_offline_pack_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isOfflinePackSaved) Icons.Filled.CloudDone else Icons.Filled.DownloadForOffline,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isOfflinePackSaved) "Offline Ready" else "Download Pack",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (onExportPdfDossier != null) {
                                    OutlinedButton(
                                        onClick = {
                                            onExportPdfDossier(profileData, notesDraft.trim(), vibeChecksList)
                                        },
                                        border = BorderStroke(1.dp, AzureMercury.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AzureMercury),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("profile_export_pdf_button")
                                    ) {
                                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Export PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (onShareTripCard != null) {
                                    OutlinedButton(
                                        onClick = { onShareTripCard(reading) },
                                        border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDDD6FE)),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("profile_share_card_button")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share Card", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Section Quick Jump Filter Chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LocationProfileSection.entries.forEach { section ->
                            val isSelected = activeSection == section
                            FilterChip(
                                selected = isSelected,
                                onClick = { activeSection = section },
                                label = {
                                    val label = if (section == LocationProfileSection.VIBES && vibeChecksList.isNotEmpty()) {
                                        "${section.title} (${vibeChecksList.size})"
                                    } else {
                                        section.title
                                    }
                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldPrimary,
                                    selectedLabelColor = CosmicDarkBackground
                                ),
                                modifier = Modifier.testTag("profile_section_${section.name.lowercase()}")
                            )
                        }
                    }
                }

                // Confirmation Banner
                if (statusBanner != null) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = EmeraldEarth.copy(alpha = 0.18f)),
                            border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(statusBanner!!, color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                                IconButton(
                                    onClick = { statusBanner = null },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = TextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // SECTION 1: HISTORICAL PLANETARY LINES
                if (activeSection == LocationProfileSection.ALL || activeSection == LocationProfileSection.HISTORY) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Historical Planetary Lines",
                                    color = GoldLight,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Past & cyclical activations across this meridian for your chart",
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilterChip(
                                selected = onlyPeakHistory,
                                onClick = { onlyPeakHistory = !onlyPeakHistory },
                                label = { Text("Peaks 85%+", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MysticViolet,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    items(displayedHistory) { item ->
                        HistoricalLineCard(item = item)
                    }
                }

                // SECTION 2: POTENTIAL INFLUENCES FOR YOUR BIRTH CHART (POSITIVE & NEGATIVE)
                if (activeSection == LocationProfileSection.ALL || activeSection == LocationProfileSection.INFLUENCES) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "The Lift & The Grit for Your Chart",
                                color = GoldLight,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = CosmicDarkSurfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CosmicBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Calibrated for: ${sunPlacement?.sign?.displayName ?: "Natal"} Sun • ${moonPlacement?.sign?.displayName ?: "Natal"} Moon • ${profileData.chart.risingSign.displayName} Rising • HD ${profileData.chart.humanDesignType}",
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "The Lift — Where This City Pushes You Forward (${profileData.positiveInfluences.size})",
                                color = EmeraldEarth,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    items(profileData.positiveInfluences) { inf ->
                        InfluenceProfileCard(influence = inf)
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "The Grit — Friction & Watch-Outs to Plan Around (${profileData.negativeInfluences.size})",
                                color = Color(0xFFF97316),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    items(profileData.negativeInfluences) { inf ->
                        InfluenceProfileCard(influence = inf)
                    }
                }

                // SECTION 3: USER NOTES & SAVED 'VIBE CHECKS'
                if (activeSection == LocationProfileSection.ALL || activeSection == LocationProfileSection.VIBES) {
                    item {
                        Text(
                            text = "User Notes & Saved 'Vibe Checks'",
                            color = GoldLight,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Personal Notes Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                            border = BorderStroke(1.dp, CosmicBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.EditNote, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Personal Travel & Relocation Notes",
                                        color = TextWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = notesDraft,
                                    onValueChange = {
                                        hasEditedNotes = true
                                        notesDraft = it
                                    },
                                    placeholder = { Text("Jot down neighborhood ideas, trip dates, or brunch spots to try...", fontSize = 13.sp) },
                                    minLines = 3,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = GoldPrimary,
                                        unfocusedBorderColor = CosmicBorder,
                                        focusedContainerColor = CosmicDarkSurfaceVariant,
                                        unfocusedContainerColor = CosmicDarkSurfaceVariant
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_notes_input")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        focusManager.clearFocus()
                                        hasEditedNotes = false
                                        onSaveNotesAndVibeChecks(reading, notesDraft.trim(), vibeChecksList)
                                        statusBanner = "Saved personal notes for ${reading.locationName}!"
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldPrimary,
                                        contentColor = CosmicDarkBackground
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("profile_save_notes_button")
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Save Location Notes", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Log a Vibe Check Composer Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                            border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Mood, contentDescription = null, tint = RoseVenus, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Log a New 'Vibe Check'",
                                        color = TextWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Capture how this place actually felt to your energy field or intuition.",
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Mood Chips
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    moodOptions.forEach { mood ->
                                        FilterChip(
                                            selected = selectedMood == mood,
                                            onClick = { selectedMood = mood },
                                            label = { Text(mood, fontSize = 12.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RoseVenus,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // 1-5 Energy Star Rating
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                    val stackRating = maxWidth < 340.dp
                                    if (stackRating) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("Energy Rating:", color = GoldLight, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                (1..5).forEach { star ->
                                                    IconButton(
                                                        onClick = { vibeRating = star },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .testTag("vibe_star_$star")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (star <= vibeRating) Icons.Filled.Star else Icons.Filled.StarBorder,
                                                            contentDescription = "Rate $star stars",
                                                            tint = if (star <= vibeRating) GoldPrimary else TextMuted,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Energy Rating:",
                                                color = GoldLight,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                (1..5).forEach { star ->
                                                    IconButton(
                                                        onClick = { vibeRating = star },
                                                        modifier = Modifier
                                                            .size(48.dp)
                                                            .testTag("vibe_star_$star")
                                                    ) {
                                                        Icon(
                                                            imageVector = if (star <= vibeRating) Icons.Filled.Star else Icons.Filled.StarBorder,
                                                            contentDescription = "Rate $star stars",
                                                            tint = if (star <= vibeRating) GoldPrimary else TextMuted,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = vibeNoteInput,
                                    onValueChange = { vibeNoteInput = it },
                                    placeholder = { Text("e.g. Grabbed coffee near the plaza and immediately felt creative...", fontSize = 13.sp) },
                                    minLines = 2,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = RoseVenus,
                                        unfocusedBorderColor = CosmicBorder,
                                        focusedContainerColor = CosmicDarkSurfaceVariant,
                                        unfocusedContainerColor = CosmicDarkSurfaceVariant
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("vibe_check_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = {
                                        val noteBody = vibeNoteInput.trim().ifBlank {
                                            "Checked in under ${reading.dominantLines.firstOrNull()?.line?.label ?: "local stars"}."
                                        }
                                        val dateStr = SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date())
                                        val formatted = VibeCheckItem.format(
                                            rating = vibeRating,
                                            moodTag = selectedMood,
                                            dateLabel = dateStr,
                                            note = noteBody
                                        )
                                        val updatedList = (listOf(formatted) + vibeChecksList).take(30)
                                        vibeChecksList = updatedList
                                        vibeNoteInput = ""
                                        onSaveNotesAndVibeChecks(reading, notesDraft.trim(), updatedList)
                                        statusBanner = "Vibe check saved to ${reading.locationName}!"
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MysticViolet,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("save_vibe_check_button")
                                ) {
                                    Icon(Icons.Filled.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Save Vibe Check", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Saved Vibe Checks Feed
                    item {
                        Text(
                            text = "Saved Vibe Checks (${vibeChecksList.size})",
                            color = TextWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (vibeChecksList.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No vibe checks saved for ${reading.locationName} yet. Log your first impression above!",
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(vibeChecksList) { rawVibe ->
                            val parsed = remember(rawVibe) { VibeCheckItem.parse(rawVibe) }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                                border = BorderStroke(1.dp, RoseVenus.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(RoseVenus.copy(alpha = 0.2f))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = parsed.moodTag,
                                                    color = RoseVenus,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(
                                                text = "★".repeat(parsed.rating),
                                                color = GoldPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = parsed.dateLabel,
                                                color = TextMuted,
                                                fontSize = 11.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = parsed.note,
                                            color = TextWhite,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            val updated = vibeChecksList.filterNot { it == rawVibe }
                                            vibeChecksList = updated
                                            onSaveNotesAndVibeChecks(reading, notesDraft.trim(), updated)
                                            statusBanner = "Removed vibe check."
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete vibe check",
                                            tint = TextMuted,
                                            modifier = Modifier.size(20.dp)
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
private fun HistoricalLineCard(item: HistoricalPlanetaryLine) {
    val planetColor = Color(item.planet.colorHex)
    Card(
        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
        border = BorderStroke(1.dp, planetColor.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(planetColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.planet.symbol,
                            color = planetColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = item.eraLabel,
                            color = TextWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${item.yearRange} • ${item.planet.displayName} ${item.angle.code} (${"%.0f".format(item.orbKmAtLocation)} km away)",
                            color = planetColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(CosmicDarkSurfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${item.intensity}%",
                        color = GoldPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.headline,
                color = GoldLight,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.storySummary,
                color = Color(0xFFE2E8F0),
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun InfluenceProfileCard(influence: BirthChartLocationInfluence) {
    val accent = if (influence.isPositive) EmeraldEarth else Color(0xFFF97316)
    val bgTint = if (influence.isPositive) {
        Color(0xFF064E3B).copy(alpha = 0.42f)
    } else {
        Color(0xFF451A03).copy(alpha = 0.45f)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = bgTint),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = influence.title,
                    color = accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Impact ${influence.impactScore}/10",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${influence.natalReference} × ${influence.locationalLine}",
                color = GoldLight,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = influence.explanation,
                color = if (influence.isPositive) TextWhite else Color(0xFFFED7AA),
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
        }
    }
}
