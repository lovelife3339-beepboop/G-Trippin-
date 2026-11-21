package com.example.ui.chart

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.astro.*
import com.example.data.local.UserPreferencesStore
import com.example.data.model.UserProfile
import com.example.data.remote.GeocodedLocation
import com.example.data.remote.GeocodingService
import com.example.ui.theme.*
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
    val coroutineScope = rememberCoroutineScope()
    val prefsStore = remember(context) { UserPreferencesStore(context) }
    val storedHouseName by prefsStore.preferredHouseSystemName.collectAsStateWithLifecycle(initialValue = "PLACIDUS")
    val activeHouseSystem = remember(storedHouseName) { HouseSystem.fromStoredName(storedHouseName) }

    var birthDateInput by remember(userProfile) { mutableStateOf(userProfile?.birthDate ?: "1995-06-21") }
    var birthTimeInput by remember(userProfile) { mutableStateOf(userProfile?.birthTime ?: "14:30") }
    var birthCityInput by remember(userProfile) { mutableStateOf(userProfile?.birthCity ?: "New York, USA") }

    var selectedHdType by remember(userProfile) { mutableStateOf(userProfile?.humanDesignType ?: "") }
    var selectedHdAuthority by remember(userProfile) { mutableStateOf(userProfile?.humanDesignAuthority ?: "") }
    var selectedHdProfile by remember(userProfile) { mutableStateOf(userProfile?.humanDesignProfile ?: "") }
    var selectedHdEnvironment by remember(userProfile) { mutableStateOf(userProfile?.humanDesignEnvironment ?: "") }

    var geocodedLocation by remember(birthCityInput) {
        mutableStateOf(GeocodingService.getCachedLocationOrNull(birthCityInput))
    }
    var isGeocoding by remember { mutableStateOf(false) }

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
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                            Column {
                                Text(
                                    text = "Your Cosmic Blueprint",
                                    color = TextWhite,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Brunch Edition • Plain English & No Jargon",
                                    color = GoldLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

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
                        text = "Think of your chart like chatting over mimosas with your besties: here's how your planets actually behave, your Human Design superpowers, and which cities match your highest vibe.",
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

                        Text(
                            text = if (showFormEditor) "Close" else "Edit",
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { showFormEditor = !showFormEditor }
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
                            text = "Enter your exact birth time (hours & minutes) and city. We automatically calculate the planetary alignments and Greenwich Sidereal Time (no longitude math required!).",
                            color = TextMuted,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        // Birth Date & Time Fields
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = birthDateInput,
                                onValueChange = { birthDateInput = it },
                                label = { Text("Birth Date (YYYY-MM-DD)") },
                                modifier = Modifier.weight(1.2f),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GoldPrimary,
                                    unfocusedBorderColor = CosmicBorder
                                )
                            )

                            OutlinedTextField(
                                value = birthTimeInput,
                                onValueChange = { birthTimeInput = it },
                                label = { Text("Exact Time (HH:MM)") },
                                placeholder = { Text("14:30") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GoldPrimary,
                                    unfocusedBorderColor = CosmicBorder
                                )
                            )
                        }

                        // Quick Time Preset Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("08:00 (Morning)", "12:00 (Noon)", "14:30 (Afternoon)", "20:00 (Evening)").forEach { preset ->
                                val timeVal = preset.take(5)
                                FilterChip(
                                    selected = birthTimeInput == timeVal,
                                    onClick = { birthTimeInput = timeVal },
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
                            onValueChange = { birthCityInput = it },
                            label = { Text("Birth City, State & Country") },
                            placeholder = { Text("e.g. Jackson, Mississippi or Paris, France") },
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
                                    Text("INTEGRATED HUMAN DESIGN CALCULATION", color = MysticViolet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text("Gate ${liveHdResult.consciousSunGate}.${liveHdResult.consciousSunLine}", color = GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "${liveHdResult.type} • ${liveHdResult.authority} • ${liveHdResult.profile} • ${liveHdResult.environment}",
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("calculate_birth_chart_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Recalculate & Sync Chart + Human Design", fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
                        text = "THE BIG THREE AT BRUNCH",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BigThreePill(
                            title = "SUN (${"%.1f".format(sunPlacement.degreeInSign)}°)",
                            sign = sunPlacement.sign.displayName,
                            symbol = "☉",
                            color = Color(0xFFFFD700),
                            modifier = Modifier.weight(1f),
                            onClick = { selectedPlanet = PlanetType.SUN }
                        )
                        BigThreePill(
                            title = "MOON (${"%.1f".format(moonPlacement.degreeInSign)}°)",
                            sign = moonPlacement.sign.displayName,
                            symbol = "☽",
                            color = Color(0xFFD1D5DB),
                            modifier = Modifier.weight(1f),
                            onClick = { selectedPlanet = PlanetType.MOON }
                        )
                        BigThreePill(
                            title = "RISING (${"%.1f".format(calculatedChart.ascendantDegree % 30.0)}°)",
                            sign = calculatedChart.risingSign.displayName,
                            symbol = "AC",
                            color = Color(0xFFA855F7),
                            modifier = Modifier.weight(1f),
                            onClick = { selectedPlanet = PlanetType.SUN }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "MC Midheaven: ${calculatedChart.midheavenSign.displayName} (${"%.1f".format(calculatedChart.midheavenDegree % 30.0)}°) • Timezone: ${calculatedChart.timeZoneId}",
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.PieChart, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Interactive Natal Chart Wheel",
                                color = TextWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "Tap to inspect",
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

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
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "HOUSE SYSTEM",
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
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
                                Column {
                                    Text(
                                        text = "${currentPlacement.planet.displayName} in ${currentPlacement.sign.displayName}",
                                        color = TextWhite,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "House ${currentPlacement.house} • ${"%.1f".format(currentPlacement.degreeInSign)}° ${currentPlacement.sign.symbol}",
                                        color = Color(currentPlacement.planet.colorHex),
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            AssistChip(
                                onClick = { onNavigateToMapWithPlanet(currentPlacement.planet) },
                                label = { Text("View On Map", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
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

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = CosmicBorder)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Astrocartography Connection
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.FlightTakeoff, contentDescription = null, tint = MysticViolet, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Astrocartography Lines Activated:",
                                color = MysticViolet,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = currentPlacement.astrocartographyLine,
                            color = TextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Travel Vibe: ${currentPlacement.recommendedTravelVibe}",
                            color = TextMuted,
                            fontSize = 12.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Top Global Resonance Spots: ${currentPlacement.topDestinations.joinToString(", ")}",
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Hub, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Astrological Aspects (${activeHouseSystem.displayName})",
                                color = GoldLight,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${calculatedChart.aspects.size} aspects",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = "Aspect house placements automatically recalculate when switching between Placidus and Whole Sign.",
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
                                        text = "${asp.planet1.symbol} ${asp.planet1.displayName} (H${asp.house1}) ${asp.aspect.displayName} ${asp.planet2.symbol} ${asp.planet2.displayName} (H${asp.house2})",
                                        color = TextWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    val orb = kotlin.math.abs(asp.exactDiffDeg - asp.aspect.angleDeg)
                                    Text(
                                        text = "${"%.1f".format(orb)}° orb",
                                        color = Color(asp.aspect.colorHex),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = asp.houseContextSummary,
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
                            text = "ASCENDANT & MIDHEAVEN ANGLE ASPECTS",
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
                                            text = "${ang.planet.symbol} ${ang.planet.displayName} ${ang.aspect.displayName} ${ang.angleName}",
                                            color = TextWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${"%.1f".format(ang.orbDeg)}° orb",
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
                            Text("Side-by-Side Chart Overlay", color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
                        Text("Obscure & Advanced Charts", color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Pre-Natal Syzygy & Conception Epoch, Harmonics (H4–H24), Primary Directions & Asteroid Returns.",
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
                        Text("Cosmic Almanac, Ephemeris & Search", color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Essential dignities, Fixed Stars, Lunar Mansions, configurable Ephemeris tables & Electional Search.",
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
                            text = "Compare Your Chart to Global Locations",
                            color = GoldLight,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "See how two different destinations treat your specific birth chart placements in plain English, so you choose the right trip or relocation haven.",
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

                    // Side-by-Side Brunch Comparison Breakdown
                    val comparisonVerdict = getBrunchLocationComparison(
                        cityA = compareCityA,
                        cityB = compareCityB,
                        sunSign = sunPlacement.sign.displayName,
                        hdType = calculatedChart.humanDesignType,
                        hdEnv = calculatedChart.humanDesignEnvironment
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF13102B)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "BRUNCH VERDICT: ${compareCityA.substringBefore(",")} VS ${compareCityB.substringBefore(",")}",
                                color = GoldPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = comparisonVerdict,
                                color = Color(0xFFE2E8F0),
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onAskAiForPlacement(
                                "Compare $compareCityA versus $compareCityB for someone with a ${sunPlacement.sign.displayName} Sun, ${calculatedChart.risingSign.displayName} Rising, and ${calculatedChart.humanDesignType} in casual brunch style with practical travel advice."
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ask AI Consultant to Settle the Debate", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
            Text(text = symbol, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = sign, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(text = title, color = TextMuted, fontSize = 9.sp)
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
                    fontWeight = FontWeight.Bold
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

private fun getBrunchLocationComparison(
    cityA: String,
    cityB: String,
    sunSign: String,
    hdType: String,
    hdEnv: String
): String {
    val cleanA = cityA.substringBefore(",")
    val cleanB = cityB.substringBefore(",")

    return """
        ☕️ Here's the tea between $cleanA and $cleanB:
        • $cleanA brings high-frequency expansion and deep cultural immersion. If you need clarity on your next chapter or a spiritual sabbatical, this is your sanctuary.
        • $cleanB is pure aesthetic magnetism, romance, and good food. You'll feel inspired to create art, dress up for dinner, and meet fascinating people effortlessly.
        • As a $hdType who thrives in $hdEnv, $cleanB gently cradles your nervous system, while $cleanA fires up your ambitious goals.
        • Bottom line: Book $cleanA to build your empire, and book $cleanB to fall back in love with life!
    """.trimIndent()
}
