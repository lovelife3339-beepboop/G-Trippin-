package com.example.ui.chart

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.astro.*
import com.example.data.local.UserPreferencesStore
import com.example.data.model.UserProfile
import com.example.data.remote.GeocodedLocation
import com.example.data.remote.GeocodingService
import com.example.ui.theme.*
import com.example.util.rememberDeviceGpsRequester
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Birth Chart & Planetary Placements Screen with Placidus vs Whole Sign house switching,
 * dynamic interactive Canvas wheel, Human Design deep-dive breakdown, and location comparisons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthChartScreen(
    userProfile: UserProfile?,
    onSaveProfileBirthData: (date: String, time: String, city: String, lat: Double, lon: Double, hdType: String, hdAuth: String, hdProfile: String, hdEnv: String) -> Unit,
    onNavigateToMapWithPlanet: (PlanetType) -> Unit,
    onAskAiForPlacement: (String) -> Unit,
    onOpenOverlayComparison: ((CityLocation?) -> Unit)? = null,
    onOpenAlmanac: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val prefsStore = remember(context) { UserPreferencesStore(context) }
    val storedHouseName by prefsStore.preferredHouseSystemName.collectAsStateWithLifecycle(initialValue = "PLACIDUS")
    val activeHouseSystem = remember(storedHouseName) { HouseSystem.fromStoredName(storedHouseName) }

    var hasUserEdited by rememberSaveable { mutableStateOf(false) }
    var lastSeededKey by rememberSaveable { mutableStateOf<String?>(null) }

    var birthDateInput by rememberSaveable { mutableStateOf(userProfile?.birthDate ?: "1995-06-21") }
    var birthTimeInput by rememberSaveable { mutableStateOf(userProfile?.birthTime ?: "14:30") }
    var birthCityInput by rememberSaveable { mutableStateOf(userProfile?.birthCity ?: "New York, USA") }

    var selectedHdType by rememberSaveable { mutableStateOf(userProfile?.humanDesignType ?: "") }
    var selectedHdAuthority by rememberSaveable { mutableStateOf(userProfile?.humanDesignAuthority ?: "") }
    var selectedHdProfile by rememberSaveable { mutableStateOf(userProfile?.humanDesignProfile ?: "") }
    var selectedHdEnvironment by rememberSaveable { mutableStateOf(userProfile?.humanDesignEnvironment ?: "") }

    LaunchedEffect(userProfile) {
        val profile = userProfile ?: return@LaunchedEffect
        val key = "${profile.userId}|${profile.birthDate}|${profile.birthTime}|${profile.birthCity}|${profile.humanDesignType}|${profile.humanDesignAuthority}|${profile.humanDesignProfile}|${profile.humanDesignEnvironment}"
        if (!hasUserEdited && lastSeededKey != key) {
            lastSeededKey = key
            birthDateInput = profile.birthDate ?: "1995-06-21"
            birthTimeInput = profile.birthTime ?: "14:30"
            birthCityInput = profile.birthCity ?: "New York, USA"
            selectedHdType = profile.humanDesignType ?: ""
            selectedHdAuthority = profile.humanDesignAuthority ?: ""
            selectedHdProfile = profile.humanDesignProfile ?: ""
            selectedHdEnvironment = profile.humanDesignEnvironment ?: ""
        }
    }

    var geocodedLocation by remember(birthCityInput) {
        mutableStateOf(GeocodingService.getCachedLocationOrNull(birthCityInput))
    }
    var isGeocoding by remember { mutableStateOf(false) }
    var gpsStatusMessage by remember { mutableStateOf<String?>(null) }

    val gpsRequester = rememberDeviceGpsRequester(
        onResult = { gps ->
            gpsStatusMessage = null
            hasUserEdited = true
            birthCityInput = gps.geocodedLocation.displayName
            geocodedLocation = gps.geocodedLocation
        },
        onError = { err ->
            gpsStatusMessage = err
        }
    )

    LaunchedEffect(birthCityInput) {
        val query = birthCityInput.trim()
        if (query.length < 2) {
            isGeocoding = false
            return@LaunchedEffect
        }
        isGeocoding = true
        delay(450L)
        val resolved = GeocodingService.geocode(query, context = context)
        if (birthCityInput.trim() == query) {
            geocodedLocation = resolved
            isGeocoding = false
        }
    }

    val liveCoords by remember(birthCityInput, geocodedLocation) {
        derivedStateOf {
            geocodedLocation?.let { Pair(it.latitude, it.longitude) }
                ?: BirthChartCalculator.resolveCoordinates(birthCityInput)
        }
    }

    val liveHdResult by remember(birthDateInput, birthTimeInput, birthCityInput, liveCoords) {
        derivedStateOf {
            BirthChartCalculator.calculateHumanDesign(
                birthDate = birthDateInput,
                birthTime = birthTimeInput,
                birthCity = birthCityInput,
                birthLat = liveCoords.first,
                birthLon = liveCoords.second
            )
        }
    }

    val calculatedChart by remember(
        birthDateInput,
        birthTimeInput,
        birthCityInput,
        liveCoords,
        geocodedLocation,
        activeHouseSystem,
        selectedHdType,
        selectedHdAuthority,
        selectedHdProfile,
        selectedHdEnvironment
    ) {
        derivedStateOf {
            BirthChartCalculator.calculateChart(
                birthDate = birthDateInput,
                birthTime = birthTimeInput,
                birthCity = birthCityInput,
                houseSystem = activeHouseSystem,
                overrideHdType = selectedHdType.takeIf { it.isNotBlank() },
                overrideHdAuthority = selectedHdAuthority.takeIf { it.isNotBlank() },
                overrideHdProfile = selectedHdProfile.takeIf { it.isNotBlank() },
                overrideHdEnvironment = selectedHdEnvironment.takeIf { it.isNotBlank() },
                birthLat = liveCoords.first,
                birthLon = liveCoords.second,
                timeZoneIdOverride = geocodedLocation?.timeZoneId
            )
        }
    }

    var selectedPlanet by remember { mutableStateOf<PlanetType?>(PlanetType.SUN) }
    var showFormEditor by remember { mutableStateOf(false) }
    var showObscureChartsSheet by remember { mutableStateOf(false) }

    // Location comparison state
    var compareCityA by remember { mutableStateOf("Kyoto, Japan") }
    var compareCityB by remember { mutableStateOf("Florence, Italy") }

    val popularCitySuggestions = listOf(
        "New York, USA", "Los Angeles, USA", "San Francisco, USA",
        "London, UK", "Paris, France", "Tokyo, Japan",
        "Florence, Italy", "Lisbon, Portugal", "Sydney, Australia"
    )

    fun recalculateAndSave() {
        focusManager.clearFocus()
        coroutineScope.launch {
            isGeocoding = true
            val resolved = GeocodingService.geocode(birthCityInput, context = context)
            geocodedLocation = resolved
            isGeocoding = false
            val updated = BirthChartCalculator.calculateChart(
                birthDate = birthDateInput,
                birthTime = birthTimeInput,
                birthCity = birthCityInput,
                houseSystem = activeHouseSystem,
                birthLat = resolved.latitude,
                birthLon = resolved.longitude,
                timeZoneIdOverride = resolved.timeZoneId
            )
            hasUserEdited = false
            selectedHdType = updated.humanDesignType
            selectedHdAuthority = updated.humanDesignAuthority
            selectedHdProfile = updated.humanDesignProfile
            selectedHdEnvironment = updated.humanDesignEnvironment
            onSaveProfileBirthData(
                updated.birthDate,
                updated.birthTime,
                updated.birthCity,
                updated.birthLatitude,
                updated.birthLongitude,
                updated.humanDesignType,
                updated.humanDesignAuthority,
                updated.humanDesignProfile,
                updated.humanDesignEnvironment
            )
            showFormEditor = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicDarkBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("birth_chart_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Screen Header in Brunch Tone
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1E1B4B).copy(alpha = 0.9f)
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(GoldPrimary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("☕️", fontSize = 22.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Your Birth Chart & Energy Guide",
                                    color = TextWhite,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Plain English • Zero Astrology Jargon Needed",
                                    color = GoldLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = { showFormEditor = !showFormEditor },
                            modifier = Modifier.testTag("toggle_birth_form_button")
                        ) {
                            Icon(
                                imageVector = if (showFormEditor) Icons.Filled.ExpandLess else Icons.Filled.EditCalendar,
                                contentDescription = "Edit Birth Data",
                                tint = GoldPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No confusing chart-speak here: see what every planet in your chart actually means in everyday life, how your Human Design battery works, and which cities fit you best.",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Current Birth Info Pill Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CosmicDarkSurfaceVariant.copy(alpha = 0.7f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = GoldLight, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${calculatedChart.birthCity} • ${calculatedChart.birthDate} @ ${calculatedChart.birthTime} (${calculatedChart.timeZoneId})",
                                color = TextWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = if (showFormEditor) "Close" else "Edit",
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showFormEditor = !showFormEditor }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Birth Details Input Form (Replaced manual lat/lon with clean date, time & city!)
            AnimatedVisibility(visible = showFormEditor) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Flare, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Calibrate Your Birth Time & Location", color = GoldLight, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }

                        Text(
                            text = "Drop in your birth date, exact time, and city. We automatically look up your city's map coordinates and time zone to line up your sky snapshot—no math needed.",
                            color = TextMuted,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        // Birth Date & Time Fields
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = birthDateInput,
                                onValueChange = { hasUserEdited = true; birthDateInput = it },
                                label = { Text("Birth Date (YYYY-MM-DD)") },
                                modifier = Modifier.weight(1.2f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    autoCorrectEnabled = false,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Right) }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GoldPrimary,
                                    unfocusedBorderColor = CosmicBorder
                                )
                            )

                            OutlinedTextField(
                                value = birthTimeInput,
                                onValueChange = { hasUserEdited = true; birthTimeInput = it },
                                label = { Text("Exact Time (HH:MM)") },
                                placeholder = { Text("14:30") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    autoCorrectEnabled = false,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GoldPrimary,
                                    unfocusedBorderColor = CosmicBorder
                                )
                            )
                        }

                        // Quick Time Preset Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("08:00 (Morning)", "12:00 (Noon)", "14:30 (Afternoon)", "20:00 (Evening)").forEach { preset ->
                                val timeVal = preset.take(5)
                                FilterChip(
                                    selected = birthTimeInput == timeVal,
                                    onClick = { hasUserEdited = true; birthTimeInput = timeVal },
                                    label = { Text(preset.substringBefore(" "), fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GoldPrimary.copy(alpha = 0.25f),
                                        selectedLabelColor = GoldLight
                                    )
                                )
                            }
                        }

                        // Birth City Input
                        OutlinedTextField(
                            value = birthCityInput,
                            onValueChange = { hasUserEdited = true; birthCityInput = it },
                            label = { Text("Birth City, State & Country") },
                            placeholder = { Text("e.g. Jackson, Mississippi or Paris, France") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                keyboardType = KeyboardType.Text,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            ),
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
                                            focusManager.clearFocus()
                                            coroutineScope.launch {
                                                isGeocoding = true
                                                geocodedLocation = GeocodingService.geocode(
                                                    birthCityInput,
                                                    context = context,
                                                    forceRefresh = true
                                                )
                                                isGeocoding = false
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Filled.TravelExplore,
                                            contentDescription = "Verify location coordinates",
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
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = GoldLight, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = if (isGeocoding) {
                                        "Geocoding \"$birthCityInput\"..."
                                    } else {
                                        "${"%.4f".format(liveCoords.first)}° Lat, ${"%.4f".format(liveCoords.second)}° Lon"
                                    },
                                    color = GoldLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                geocodedLocation?.let { loc ->
                                    Text(
                                        text = "${loc.shortLabel} • ${loc.source.label}",
                                        color = TextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { gpsRequester.requestGps() },
                            border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("chart_use_gps_button")
                        ) {
                            if (gpsRequester.isLocating) {
                                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = EmeraldEarth)
                            } else {
                                Icon(Icons.Filled.MyLocation, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (gpsRequester.isLocating) "Locking Phone GPS Coordinates..." else "Can't find city? Use Phone GPS Coordinates",
                                color = EmeraldEarth,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }

                        gpsStatusMessage?.let { msg ->
                            Text(text = msg, color = RoseVenus, fontSize = 11.sp)
                        }

                        // Popular City Suggestion Chips
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(popularCitySuggestions) { city ->
                                SuggestionChip(
                                    onClick = { birthCityInput = city },
                                    label = { Text(city.substringBefore(","), fontSize = 11.sp) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = CosmicDarkSurfaceVariant
                                    )
                                )
                            }
                        }

                        // Live Integrated Human Design Preview
                        Surface(
                            color = Color(0xFF1E1B4B),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "HUMAN DESIGN SNAPSHOT",
                                        color = MysticViolet,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Sun Gate #${liveHdResult.consciousSunGate} • Style ${liveHdResult.profile}",
                                        color = GoldLight,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "${liveHdResult.type} • ${liveHdResult.authority} decisions • ${liveHdResult.environment}",
                                    color = TextWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Button(
                            onClick = { recalculateAndSave() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = CosmicDarkBackground
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("calculate_birth_chart_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Recalculate & Sync Chart + Human Design",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Big 3 Highlights Banner (Sun, Moon, Rising)
            val sunPlacement = calculatedChart.placements.first { it.planet == PlanetType.SUN }
            val moonPlacement = calculatedChart.placements.first { it.planet == PlanetType.MOON }

            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CosmicBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "YOUR BIG THREE (THE BASICS)",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Your core personality (Sun), how you feel inside (Moon), and the first impression you give (Rising).",
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BigThreePill(
                            title = "Core You (${"%.1f".format(sunPlacement.degreeInSign)}°)",
                            sign = sunPlacement.sign.displayName,
                            symbol = "☉ Sun",
                            color = Color(0xFFFFD700),
                            modifier = Modifier.weight(1f),
                            onClick = { selectedPlanet = PlanetType.SUN }
                        )
                        BigThreePill(
                            title = "Inner Feelings (${"%.1f".format(moonPlacement.degreeInSign)}°)",
                            sign = moonPlacement.sign.displayName,
                            symbol = "☽ Moon",
                            color = Color(0xFFD1D5DB),
                            modifier = Modifier.weight(1f),
                            onClick = { selectedPlanet = PlanetType.MOON }
                        )
                        BigThreePill(
                            title = "First Vibe (${"%.1f".format(calculatedChart.ascendantDegree % 30.0)}°)",
                            sign = calculatedChart.risingSign.displayName,
                            symbol = "✨ Rising",
                            color = Color(0xFFA855F7),
                            modifier = Modifier.weight(1f),
                            onClick = { selectedPlanet = PlanetType.SUN }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Career & Public Vibe (Midheaven): ${calculatedChart.midheavenSign.displayName} (${"%.1f".format(calculatedChart.midheavenDegree % 30.0)}°) • Timezone: ${calculatedChart.timeZoneId}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            // Interactive Dynamic Astrological Wheel Card
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PieChart, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Your Birth Chart Wheel",
                                color = TextWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "Tap any planet",
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Think of the 12 slices ('Houses') as 12 chapters of life—like money, home, dating, and career. AC = First Impression, MC = Career Path.",
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // House System Switcher: Placidus vs Whole Sign
                    Surface(
                        color = Color(0xFF0F172A),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CosmicBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "SLICE STYLE",
                                    color = GoldLight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                HouseSystem.entries.forEach { sys ->
                                    val isChosen = activeHouseSystem == sys
                                    FilterChip(
                                        selected = isChosen,
                                        onClick = {
                                            coroutineScope.launch {
                                                prefsStore.setHouseSystemName(sys.name)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = sys.displayName,
                                                fontSize = 12.sp,
                                                fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GoldPrimary.copy(alpha = 0.25f),
                                            selectedLabelColor = GoldLight
                                        ),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("house_system_${sys.name.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = activeHouseSystem.description,
                                color = TextMuted,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // The Canvas Wheel Component
                    BirthChartWheelCanvas(
                        chart = calculatedChart,
                        selectedPlanet = selectedPlanet,
                        onSelectPlanet = { planet -> selectedPlanet = planet },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 380.dp)
                            .padding(8.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Horizontal quick selector for planets
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(calculatedChart.placements) { placement ->
                            val isSel = placement.planet == selectedPlanet
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedPlanet = placement.planet },
                                label = {
                                    Text(
                                        "${placement.planet.symbol} ${placement.planet.displayName}",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(placement.planet.colorHex).copy(alpha = 0.25f),
                                    selectedLabelColor = Color(placement.planet.colorHex)
                                )
                            )
                        }
                    }
                }
            }

            // Selected Placement Detail Card (Casual Brunch Breakdown)
            if (selectedPlanet != null) {
                val currentPlacement = calculatedChart.placements.first { it.planet == selectedPlanet }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, Color(currentPlacement.planet.colorHex).copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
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
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(currentPlacement.planet.colorHex).copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currentPlacement.planet.symbol,
                                        color = Color(currentPlacement.planet.colorHex),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${currentPlacement.planet.displayName} in ${currentPlacement.sign.displayName}",
                                        color = TextWhite,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "House ${currentPlacement.house} (${plainHouseTopic(currentPlacement.house)}) • ${"%.1f".format(currentPlacement.degreeInSign)}°${if (currentPlacement.isRetrograde) " • Reflective (Retrograde)" else ""}",
                                        color = Color(currentPlacement.planet.colorHex),
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            AssistChip(
                                onClick = { onNavigateToMapWithPlanet(currentPlacement.planet) },
                                label = { Text("Show on Map", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) },
                                leadingIcon = {
                                    Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = GoldPrimary,
                                    labelColor = CosmicDarkBackground
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = currentPlacement.brunchTitle,
                            color = GoldLight,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentPlacement.brunchExplanation,
                            color = Color(0xFFE2E8F0),
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                        if (currentPlacement.isRetrograde) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "↺ Retrograde note: This planet was moving in a slow loop when you were born—meaning you process this part of life privately and thoughtfully before sharing it.",
                                color = AzureMercury,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = CosmicBorder)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Astrocartography Connection
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.FlightTakeoff, contentDescription = null, tint = MysticViolet, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Map Lines Connected to This Planet:",
                                color = MysticViolet,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${currentPlacement.astrocartographyLine} — visiting these map lines turns up this trait in real life.",
                            color = TextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "How Places Feel Here: ${currentPlacement.recommendedTravelVibe}",
                            color = TextMuted,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Cities Where This Shines: ${currentPlacement.topDestinations.joinToString(", ")}",
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onAskAiForPlacement(
                                    "Provide a casual, friendly consultation about my ${currentPlacement.planet.displayName} in ${currentPlacement.sign.displayName} (House ${currentPlacement.house}) and how traveling to its lines affects my love life, career, and travel."
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MysticViolet,
                                contentColor = TextWhite
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ask AI Advisor About This Placement", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // House-Weighted Astrological Aspects Card
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chart_aspects_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Hub, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "How Your Planets Team Up (${activeHouseSystem.displayName})",
                                color = GoldLight,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${calculatedChart.aspects.size} links",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = "Aspects just show which parts of your personality work together smoothly vs. challenge you to grow. Smaller ° numbers mean a stronger pull.",
                        color = TextMuted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    calculatedChart.aspects.take(8).forEach { asp ->
                        Surface(
                            color = Color(0xFF0F172A),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(asp.aspect.colorHex).copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPlanet = asp.planet1 }
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${asp.planet1.symbol} ${asp.planet1.displayName} (House ${asp.house1}) + ${asp.planet2.symbol} ${asp.planet2.displayName} (House ${asp.house2})",
                                        color = TextWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val orb = kotlin.math.abs(asp.exactDiffDeg - asp.aspect.angleDeg)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${"%.1f".format(orb)}° match",
                                        color = Color(asp.aspect.colorHex),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "${asp.aspect.displayName} • ${asp.houseContextSummary}",
                                    color = Color(asp.aspect.colorHex),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = asp.brunchDescription,
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }

                    if (calculatedChart.angleAspects.isNotEmpty()) {
                        HorizontalDivider(color = CosmicBorder.copy(alpha = 0.5f))
                        Text(
                            text = "PLANETS TIED TO YOUR FIRST IMPRESSION & CAREER",
                            color = MysticViolet,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        calculatedChart.angleAspects.take(4).forEach { ang ->
                            Surface(
                                color = Color(0xFF141132),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(ang.aspect.colorHex).copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedPlanet = ang.planet }
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${ang.planet.symbol} ${ang.planet.displayName} + ${ang.angleName}",
                                            color = TextWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${"%.1f".format(ang.orbDeg)}° close",
                                            color = Color(ang.aspect.colorHex),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = ang.description,
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Human Design Deep Dive Card (Type & Authority, Big 3 x Profile, Open Centers Playbook)
            HumanDesignDeepDiveCard(
                chart = calculatedChart,
                selectedType = calculatedChart.humanDesignType,
                selectedAuthority = calculatedChart.humanDesignAuthority,
                selectedProfile = calculatedChart.humanDesignProfile,
                selectedEnvironment = calculatedChart.humanDesignEnvironment,
                onUpdateHdSelection = { newType, newAuth, newProf, newEnv ->
                    selectedHdType = newType
                    selectedHdAuthority = newAuth
                    selectedHdProfile = newProf
                    selectedHdEnvironment = newEnv
                    onSaveProfileBirthData(
                        calculatedChart.birthDate,
                        calculatedChart.birthTime,
                        calculatedChart.birthCity,
                        calculatedChart.birthLatitude,
                        calculatedChart.birthLongitude,
                        newType,
                        newAuth,
                        newProf,
                        newEnv
                    )
                },
                onAskAiDeepDive = onAskAiForPlacement
            )

            // Side-by-Side Chart ⇄ Destination Map Overlay Feature Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenOverlayComparison?.invoke(null) }
                    .testTag("open_side_by_side_overlay_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Layers, contentDescription = null, tint = GoldLight, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Side-by-Side Chart Overlay",
                                color = TextWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = GoldPrimary.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text("NEW", color = GoldLight, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Overlay your birth chart wheel onto a map of any destination to highlight planetary line resonances in real time.",
                            color = Color(0xFFC7D2FE),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = GoldLight)
                }
            }

            // Obscure & Specialized Chart Calculators Card (Pre-Natal, Harmonics, Primary Directions, Asteroid Returns)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF142430)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AzureMercury.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showObscureChartsSheet = true }
                    .testTag("open_obscure_charts_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(AzureMercury.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.AutoGraph, contentDescription = null, tint = AzureMercury, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Deep-Dive & Bonus Charts", color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Pre-birth snapshots, yearly life-chapter timing & bonus asteroid cycles explained simply.",
                            color = Color(0xFFBAE6FD),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = AzureMercury)
                }
            }

            // Encyclopedic Reference, Ephemeris Generator & Electional Search Engine Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF152922)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAlmanac() }
                    .testTag("open_almanac_from_chart_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(EmeraldEarth.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Astrology Glossary, Sky Tables & Timing", color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Look up sign meanings, bright stars, daily planet calendars & best dates to launch plans.",
                            color = Color(0xFFA7F3D0),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = EmeraldEarth)
                }
            }

            // Location Comparison & Matching Tool ("Compare to Proper Locations")
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant.copy(alpha = 0.95f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CosmicBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CompareArrows, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Compare Two Cities for Your Chart",
                            color = GoldLight,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "See in plain English how two different destinations match your personality and energy style so you pick the right trip or move.",
                        color = TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    // Destination Selectors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DestinationPickerBox(
                            label = "Location A",
                            selectedCity = compareCityA,
                            onSelect = { compareCityA = it },
                            modifier = Modifier.weight(1f)
                        )
                        DestinationPickerBox(
                            label = "Location B",
                            selectedCity = compareCityB,
                            onSelect = { compareCityB = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Dynamic Real-Deal Lift & Grit Comparison Breakdown
                    val chartOffsetForCompare = remember(birthDateInput, birthTimeInput, liveCoords) {
                        AstrocartographyEngine.computeChartOffset(birthDateInput, birthTimeInput, liveCoords.second)
                    }
                    val effectiveProfileForCompare = remember(
                        userProfile,
                        calculatedChart,
                        birthDateInput,
                        birthTimeInput,
                        birthCityInput,
                        liveCoords
                    ) {
                        (userProfile ?: UserProfile()).copy(
                            birthDate = birthDateInput,
                            birthTime = birthTimeInput,
                            birthCity = birthCityInput,
                            birthLatitude = liveCoords.first,
                            birthLongitude = liveCoords.second,
                            humanDesignType = calculatedChart.humanDesignType,
                            humanDesignAuthority = calculatedChart.humanDesignAuthority,
                            humanDesignProfile = calculatedChart.humanDesignProfile,
                            humanDesignEnvironment = calculatedChart.humanDesignEnvironment
                        )
                    }
                    val comparison = remember(compareCityA, compareCityB, chartOffsetForCompare, effectiveProfileForCompare) {
                        AstrocartographyEngine.compareCitiesRealDeal(
                            cityAInput = compareCityA,
                            cityBInput = compareCityB,
                            chartOffsetDeg = chartOffsetForCompare,
                            userProfile = effectiveProfileForCompare
                        )
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF13102B)),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "REAL-DEAL BREAKDOWN: ${comparison.cityA.cityName.uppercase()} VS ${comparison.cityB.cityName.uppercase()}",
                                color = GoldPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = comparison.realDealHeadline,
                                color = TextWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp
                            )

                            CityGritLiftMiniCard(side = comparison.cityA, accentColor = GoldPrimary)
                            CityGritLiftMiniCard(side = comparison.cityB, accentColor = MysticViolet)

                            Surface(
                                color = GoldPrimary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "BOTTOM LINE FOR YOUR CHART",
                                        color = GoldLight,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = comparison.bottomLineVerdict,
                                        color = Color(0xFFF8FAFC),
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onAskAiForPlacement(
                                "Give me the real-deal comparison between $compareCityA (${comparison.cityA.topLineLabel}, ${comparison.cityA.reading.overallResonanceScore}/100) and $compareCityB (${comparison.cityB.topLineLabel}, ${comparison.cityB.reading.overallResonanceScore}/100) for my ${sunPlacement.sign.displayName} Sun, ${calculatedChart.risingSign.displayName} Rising, and ${calculatedChart.humanDesignType} Human Design. Hand me The Lift (real upside & best moves) and The Grit (honest friction, traps, and pace reality) for each city, then give a straight bottom-line call."
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Get Unfiltered AI Head-to-Head", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showObscureChartsSheet) {
        ObscureChartsSheet(
            calculatedChart = calculatedChart,
            onAskAiDeepDive = { prompt ->
                showObscureChartsSheet = false
                onAskAiForPlacement(prompt)
            },
            onDismiss = { showObscureChartsSheet = false }
        )
    }
}

@Composable
private fun BigThreePill(
    title: String,
    sign: String,
    symbol: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = symbol,
                color = color,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = sign,
                color = TextWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = title,
                color = TextMuted,
                fontSize = 9.sp,
                maxLines = 2,
                lineHeight = 12.sp,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DestinationPickerBox(
    label: String,
    selectedCity: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(
        "Kyoto, Japan", "Florence, Italy", "Lisbon, Portugal",
        "Paris, France", "Tokyo, Japan", "New York, USA",
        "Sedona, USA", "Bali, Indonesia", "Reykjavik, Iceland", "Sydney, Australia"
    )

    Column(modifier = modifier) {
        Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            color = CosmicDarkSurface,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, CosmicBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedCity.substringBefore(","),
                    color = TextWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = GoldLight)
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(CosmicDarkSurface)
            ) {
                options.forEach { city ->
                    DropdownMenuItem(
                        text = { Text(city, color = TextWhite, fontSize = 13.sp) },
                        onClick = {
                            onSelect(city)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

private fun plainHouseTopic(house: Int): String = when (house) {
    1 -> "Self & Fresh Starts"
    2 -> "Money & Comfort"
    3 -> "Chats & Short Trips"
    4 -> "Home & Roots"
    5 -> "Love & Hobbies"
    6 -> "Health & Daily Routine"
    7 -> "Partners & Close Bonds"
    8 -> "Deep Trust & Resets"
    9 -> "Big Travel & Learning"
    10 -> "Career & Reputation"
    11 -> "Friends & Community"
    else -> "Rest & Intuition"
}

@Composable
private fun CityGritLiftMiniCard(
    side: CitySideTake,
    accentColor: Color
) {
    Surface(
        color = CosmicDarkSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = side.cityName,
                        color = TextWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${side.topLineLabel} • ${side.bestForLabel}",
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${side.reading.overallResonanceScore}/100",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "THE LIFT: ${side.liftSummary}",
                color = Color(0xFFA7F3D0),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Text(
                text = "THE GRIT: ${side.gritSummary}",
                color = Color(0xFFFED7AA),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

