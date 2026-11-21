package com.example.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.HumanDesignAuthority
import com.example.astro.HumanDesignEnvironment
import com.example.astro.HumanDesignType
import com.example.data.model.UserProfile
import com.example.data.remote.GeocodingService
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    onSaveProfile: (
        displayName: String,
        email: String,
        birthDate: String?,
        birthTime: String?,
        birthCity: String?,
        birthLat: Double?,
        birthLon: Double?,
        hdType: String?,
        hdAuthority: String?,
        hdProfile: String?,
        hdEnvironment: String?
    ) -> Unit,
    onOpenReviews: () -> Unit = {},
    onOpenBirthChart: () -> Unit = {},
    onOpenFriendCompatibility: () -> Unit = {},
    onOpenAuspiciousDates: () -> Unit = {},
    onReplayOnboarding: () -> Unit = {},
    friendsCount: Int = 0,
    offlinePacksCount: Int = 0,
    isLocalMode: Boolean = false,
    onSwitchToGoogleSignIn: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var displayName by remember(userProfile) { mutableStateOf(userProfile?.displayName ?: "") }
    var email by remember(userProfile) { mutableStateOf(userProfile?.email ?: "") }
    var birthDate by remember(userProfile) { mutableStateOf(userProfile?.birthDate ?: "1995-06-21") }
    var birthTime by remember(userProfile) { mutableStateOf(userProfile?.birthTime ?: "14:30") }
    var birthCity by remember(userProfile) { mutableStateOf(userProfile?.birthCity ?: "New York, USA") }

    var selectedHdType by remember(userProfile) { mutableStateOf(userProfile?.humanDesignType ?: "Generator") }
    var selectedHdAuthority by remember(userProfile) { mutableStateOf(userProfile?.humanDesignAuthority ?: "Sacral") }
    var selectedHdProfile by remember(userProfile) { mutableStateOf(userProfile?.humanDesignProfile ?: "2/4") }
    var selectedHdEnvironment by remember(userProfile) { mutableStateOf(userProfile?.humanDesignEnvironment ?: "Shores") }

    var geocodedLocation by remember(birthCity) {
        mutableStateOf(GeocodingService.getCachedLocationOrNull(birthCity))
    }
    var isGeocoding by remember { mutableStateOf(false) }

    LaunchedEffect(birthCity) {
        val query = birthCity.trim()
        if (query.length < 2) {
            isGeocoding = false
            return@LaunchedEffect
        }
        isGeocoding = true
        delay(450L)
        val resolved = GeocodingService.geocode(query, context = context)
        if (birthCity.trim() == query) {
            geocodedLocation = resolved
            isGeocoding = false
        }
    }

    val autoCoordinates by remember(birthCity, geocodedLocation) {
        derivedStateOf {
            geocodedLocation?.let { Pair(it.latitude, it.longitude) }
                ?: com.example.astro.BirthChartCalculator.resolveCoordinates(birthCity)
        }
    }

    val autoHdResult by remember(birthDate, birthTime, birthCity, autoCoordinates) {
        derivedStateOf {
            com.example.astro.BirthChartCalculator.calculateHumanDesign(
                birthDate = birthDate,
                birthTime = birthTime,
                birthCity = birthCity,
                birthLat = autoCoordinates.first,
                birthLon = autoCoordinates.second
            )
        }
    }

    var showSaveToast by remember { mutableStateOf(false) }

    val hdTypes = HumanDesignType.entries.map { it.displayName }
    val hdAuthorities = HumanDesignAuthority.entries.map { it.displayName }
    val hdProfiles = listOf("1/3", "1/4", "2/4", "2/5", "3/5", "3/6", "4/6", "5/1", "5/2", "6/2", "6/3")
    val hdEnvironments = HumanDesignEnvironment.entries.map { it.displayName }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicDarkBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(GoldPrimary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.AccountCircle,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = displayName.ifBlank { "Astrological Profile" },
                        color = TextWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = email.ifBlank {
                            if (isLocalMode) "Local Device Storage (Offline Mode)" else "Google Authenticated User"
                        },
                        color = if (isLocalMode) EmeraldEarth else TextMuted,
                        fontSize = 13.sp
                    )
                }
            }

            if (isLocalMode) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF064E3B).copy(alpha = 0.35f)),
                    border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Local Mode Active", color = EmeraldEarth, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Your birth chart, saved inquiries, lists, vibe checks, and friend trips are saved directly on this device with zero cloud lock-in.",
                            color = TextWhite.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                        FilledTonalButton(
                            onClick = onSwitchToGoogleSignIn,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = GoldPrimary.copy(alpha = 0.22f),
                                contentColor = GoldLight
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("connect_google_sync_button")
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign In with Google for Cloud Sync", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Birth Natal Chart Data Section
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Flare, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Natal Chart Calibration", color = GoldLight, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        text = "Your birth date, time, and birthplace determine the Greenwich Sidereal Time (GST) rotation of all planetary lines across the world map.",
                        color = TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = birthDate,
                            onValueChange = { birthDate = it },
                            label = { Text("Birth Date (YYYY-MM-DD)") },
                            modifier = Modifier.weight(1.2f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = CosmicBorder
                            )
                        )
                        OutlinedTextField(
                            value = birthTime,
                            onValueChange = { birthTime = it },
                            label = { Text("Time (HH:MM)") },
                            modifier = Modifier.weight(0.8f),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = CosmicBorder
                            )
                        )
                    }

                    OutlinedTextField(
                        value = birthCity,
                        onValueChange = { birthCity = it },
                        label = { Text("Birth City, State & Country") },
                        placeholder = { Text("e.g. Jackson, Mississippi or Tokyo, Japan") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Filled.LocationCity, contentDescription = null, tint = GoldPrimary)
                        },
                        trailingIcon = {
                            if (isGeocoding) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = GoldPrimary
                                )
                            } else {
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            isGeocoding = true
                                            geocodedLocation = GeocodingService.geocode(
                                                birthCity,
                                                context = context,
                                                forceRefresh = true
                                            )
                                            isGeocoding = false
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Filled.TravelExplore,
                                        contentDescription = "Verify coordinates via Geocoding API",
                                        tint = GoldLight
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = CosmicBorder
                        )
                    )

                    // Live Geocoded Coordinates Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(GoldPrimary.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isGeocoding) {
                                    "Geocoding \"$birthCity\"..."
                                } else {
                                    "Geocoded Coordinates${geocodedLocation?.let { " • ${it.source.label}" } ?: ""}:"
                                },
                                color = GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${"%.4f".format(autoCoordinates.first)}° Lat, ${"%.4f".format(autoCoordinates.second)}° Lon (${geocodedLocation?.shortLabel ?: birthCity})",
                                color = TextWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("New York, USA", "Los Angeles, USA", "Dallas, USA", "London, UK", "Paris, France", "Tokyo, Japan", "Florence, Italy", "Lisbon, Portugal").forEach { city ->
                            FilterChip(
                                selected = birthCity.equals(city, ignoreCase = true),
                                onClick = { birthCity = city },
                                label = { Text(city.substringBefore(","), fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldPrimary.copy(alpha = 0.25f),
                                    selectedLabelColor = GoldLight
                                )
                            )
                        }
                    }
                }
            }

            // Dynamic Interactive Birth Chart Card Trigger
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBirthChart() }
                    .testTag("open_birth_chart_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("☕️", fontSize = 22.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Interactive Birth Chart Wheel",
                            color = TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Dynamic 12-house wheel, planetary placements, and casual brunch explanations",
                            color = Color(0xFFC7D2FE),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = GoldLight)
                }
            }

            // Human Design Configuration Section with Integrated Birth Chart Calculation
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Psychology, contentDescription = null, tint = MysticViolet, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Human Design Integration", color = MysticViolet, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                selectedHdType = autoHdResult.type
                                selectedHdAuthority = autoHdResult.authority
                                selectedHdProfile = autoHdResult.profile
                                selectedHdEnvironment = autoHdResult.environment
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp).testTag("sync_hd_from_chart_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Auto-Sync", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text(
                        text = "Your Human Design chart is mathematically derived from your birth date, exact time ($birthTime), and birthplace (${autoCoordinates.first.let { "%.2f".format(it) }}°, ${autoCoordinates.second.let { "%.2f".format(it) }}°).",
                        color = TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    // Auto-Calculated Blueprint Preview Pills
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = CosmicDarkSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("ENERGY TYPE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(autoHdResult.type, color = GoldLight, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        Surface(
                            color = CosmicDarkSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("INNER AUTHORITY", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(autoHdResult.authority, color = MysticViolet, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = CosmicDarkSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("PROFILE", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(autoHdResult.profile, color = EmeraldEarth, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            color = CosmicDarkSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("IDEAL ENVIRONMENT", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(autoHdResult.environment, color = AzureMercury, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Strategy & Brunch Wisdom
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B).copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "✨ Strategy: ${autoHdResult.strategy}",
                                color = GoldLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = autoHdResult.brunchBreakdown,
                                color = Color(0xFFE2E8F0),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    Text("Custom Overrides (Optional)", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                    // Energy Type Dropdown
                    DropdownSelector(
                        label = "Energy Type",
                        options = hdTypes,
                        selected = selectedHdType,
                        onSelect = { selectedHdType = it }
                    )

                    // Authority Dropdown
                    DropdownSelector(
                        label = "Inner Authority",
                        options = hdAuthorities,
                        selected = selectedHdAuthority,
                        onSelect = { selectedHdAuthority = it }
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            DropdownSelector(
                                label = "Profile",
                                options = hdProfiles,
                                selected = selectedHdProfile,
                                onSelect = { selectedHdProfile = it }
                            )
                        }

                        Box(modifier = Modifier.weight(1.2f)) {
                            DropdownSelector(
                                label = "Environment",
                                options = hdEnvironments,
                                selected = selectedHdEnvironment,
                                onSelect = { selectedHdEnvironment = it }
                            )
                        }
                    }
                }
            }

            // Save Button
            Button(
                onClick = {
                    coroutineScope.launch {
                        isGeocoding = true
                        val resolved = GeocodingService.geocode(birthCity.trim(), context = context)
                        geocodedLocation = resolved
                        isGeocoding = false
                        onSaveProfile(
                            displayName.trim(),
                            email.trim(),
                            birthDate.trim(),
                            birthTime.trim(),
                            birthCity.trim(),
                            resolved.latitude,
                            resolved.longitude,
                            selectedHdType,
                            selectedHdAuthority,
                            selectedHdProfile,
                            selectedHdEnvironment
                        )
                        showSaveToast = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_profile_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Profile & Calibrate Lines", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            if (showSaveToast) {
                Text(
                    text = "✨ Profile and natal chart calibration saved successfully!",
                    color = EmeraldEarth,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            // Spiritual Advisory & Live Website Reviews Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                border = androidx.compose.foundation.BorderStroke(1.dp, MysticViolet.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MysticViolet.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MysticViolet, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Firebase Cloud Reviews",
                                color = TextWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Real-time sync to Firebase Console",
                                color = GoldLight,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Leave verified reviews on the app for travelers and clients to see live. Stored securely in your Firebase Console /reviews collection.",
                        color = Color(0xFFC7D2FE),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenReviews,
                        colors = ButtonDefaults.buttonColors(containerColor = MysticViolet, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Icon(Icons.Filled.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("View & Leave Live Reviews", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Crew Compatibility, Transit Dates & Cosmic Walkthrough Card
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Crew, Travel Timing & Walkthrough",
                        color = GoldLight,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$friendsCount saved friend chart${if (friendsCount == 1) "" else "s"} • $offlinePacksCount offline flight pack${if (offlinePacksCount == 1) "" else "s"} cached",
                        color = TextMuted,
                        fontSize = 12.sp
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onOpenFriendCompatibility,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = RoseVenus.copy(alpha = 0.2f),
                                contentColor = RoseVenus
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("profile_crew_compatibility_button")
                        ) {
                            Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Crew Match", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        FilledTonalButton(
                            onClick = onOpenAuspiciousDates,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = GoldPrimary.copy(alpha = 0.2f),
                                contentColor = GoldLight
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("profile_transit_dates_button")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Transit Alerts", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = onReplayOnboarding,
                        border = BorderStroke(1.dp, CosmicBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("replay_onboarding_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Replay Cosmic Onboarding Walkthrough", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Sign Out / Exit Local Mode
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isLocalMode) "Open Sign-In Options" else "Sign Out",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelector(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoldPrimary,
                unfocusedBorderColor = CosmicBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(CosmicDarkSurface)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, color = TextWhite) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
