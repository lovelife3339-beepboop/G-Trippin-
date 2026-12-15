package com.example.ui.compare

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.astro.*
import com.example.data.local.UserPreferencesStore
import com.example.data.model.LocationInquiry
import com.example.data.model.UserProfile
import com.example.data.remote.GeocodedLocation
import com.example.data.remote.GeocodingService
import com.example.ui.chart.BirthChartWheelCanvas
import com.example.ui.theme.*
import com.example.util.rememberDeviceGpsRequester
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

enum class OverlayViewMode(val title: String) {
    SPLIT("Side-by-Side"),
    CHART("Birth Chart"),
    MAP("Destination Map")
}

/**
 * Side-by-Side Comparison Screen that overlays the user's astrological birth chart
 * onto a map of their chosen travel destination to highlight specific planetary line resonances.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartDestinationOverlayScreen(
    userProfile: UserProfile?,
    initialDestination: CityLocation? = null,
    savedInquiries: List<LocationInquiry> = emptyList(),
    onClose: () -> Unit,
    onNavigateToMainMapWithDestination: (CityLocation, PlanetType?) -> Unit,
    onSaveInquiry: (name: String, lat: Double, lon: Double, reading: LocationReading) -> Unit,
    onAskAiForDestination: (CityLocation, PlanetType?, LocationReading) -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val prefsStore = remember(context) { UserPreferencesStore(context) }
    val storedHouseName by prefsStore.preferredHouseSystemName.collectAsStateWithLifecycle(initialValue = "PLACIDUS")
    val activeHouseSystem = remember(storedHouseName) { HouseSystem.fromStoredName(storedHouseName) }

    // 1. User's Natal Chart calculation
    val birthDate = userProfile?.birthDate ?: "1995-06-21"
    val birthTime = userProfile?.birthTime ?: "14:30"
    val birthCity = userProfile?.birthCity ?: "New York, USA"

    val birthChart = remember(birthDate, birthTime, birthCity, activeHouseSystem, userProfile) {
        BirthChartCalculator.calculateChart(
            birthDate = birthDate,
            birthTime = birthTime,
            birthCity = birthCity,
            houseSystem = activeHouseSystem,
            overrideHdType = userProfile?.humanDesignType,
            overrideHdAuthority = userProfile?.humanDesignAuthority,
            overrideHdProfile = userProfile?.humanDesignProfile,
            overrideHdEnvironment = userProfile?.humanDesignEnvironment
        )
    }

    // 2. Chart offset for astrocartography world lines
    val chartOffset = remember(userProfile) {
        AstrocartographyEngine.computeChartOffset(
            birthDate = userProfile?.birthDate,
            birthTime = userProfile?.birthTime,
            birthLon = userProfile?.birthLongitude
        )
    }

    val allAstroLines = remember(chartOffset) {
        AstrocartographyEngine.calculateAllLines(chartOffset)
    }

    // 3. Chosen destination state
    var chosenDestination by remember {
        mutableStateOf(
            initialDestination ?: AstrocartographyEngine.popularCities.firstOrNull { it.name == "Kyoto" }
            ?: AstrocartographyEngine.popularCities.first()
        )
    }

    // Destination search / custom picker state
    var showCityPickerSheet by remember { mutableStateOf(false) }
    var customSearchInput by remember { mutableStateOf("") }
    var viewMode by remember { mutableStateOf(OverlayViewMode.SPLIT) }

    // 4. Calculate reading & resonances for the chosen destination
    val reading = remember(chosenDestination, chartOffset, userProfile) {
        AstrocartographyEngine.analyzeLocation(
            lat = chosenDestination.latitude,
            lon = chosenDestination.longitude,
            locationName = chosenDestination.name,
            chartOffsetDeg = chartOffset,
            hdType = userProfile?.humanDesignType,
            hdAuthority = userProfile?.humanDesignAuthority,
            hdEnvironment = userProfile?.humanDesignEnvironment
        )
    }

    // Determine resonant planetary lines ordered by proximity
    val destinationInfluences = remember(reading) {
        reading.dominantLines
    }

    // Currently focused planet for synchronized highlight on both Chart & Map
    var selectedResonancePlanet by remember(chosenDestination) {
        mutableStateOf<PlanetType?>(destinationInfluences.firstOrNull()?.line?.planet ?: PlanetType.VENUS)
    }

    val selectedInfluence = remember(selectedResonancePlanet, destinationInfluences) {
        destinationInfluences.firstOrNull { it.line.planet == selectedResonancePlanet }
            ?: destinationInfluences.firstOrNull()
    }

    val natalPlacement = remember(selectedResonancePlanet, birthChart) {
        birthChart.placements.firstOrNull { it.planet == selectedResonancePlanet }
            ?: birthChart.placements.first { it.planet == PlanetType.SUN }
    }

    var showSaveConfirmSnackbar by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = CosmicDarkBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Chart ⇄ Destination Overlay",
                                color = TextWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = GoldPrimary.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "Brunch Edition",
                                    color = GoldLight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Overlaid with ${chosenDestination.name}, ${chosenDestination.country}",
                            color = TextMuted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("overlay_screen_close_button")) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = TextWhite)
                    }
                },
                actions = {
                    IconButton(onClick = { showCityPickerSheet = true }, modifier = Modifier.testTag("overlay_change_city_button")) {
                        Icon(Icons.Filled.LocationCity, contentDescription = "Change Destination", tint = GoldPrimary)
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
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Destination Selector & Overview Banner
            DestinationHeaderCard(
                destination = chosenDestination,
                birthCity = birthCity,
                overallScore = reading.overallResonanceScore,
                dominantTheme = reading.dominantTheme,
                onChangeDestinationClick = { showCityPickerSheet = true }
            )

            // Segmented View Mode Controller (Split, Chart, Map)
            SingleChoiceSegmentedModeBar(
                selectedMode = viewMode,
                onModeSelected = { viewMode = it }
            )

            // Dynamic Side-by-Side Dual Pane or Single-Pane View
            when (viewMode) {
                OverlayViewMode.SPLIT -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val sideBySide = maxWidth >= 460.dp
                        val paneChart: @Composable (Modifier) -> Unit = { paneModifier ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CosmicBorder),
                                modifier = paneModifier.testTag("side_by_side_chart_pane")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("☉", color = GoldPrimary, fontSize = 14.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Natal Chart", color = GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${natalPlacement.planet.displayName} in ${natalPlacement.sign.displayName} (H${natalPlacement.house} • ${activeHouseSystem.displayName})",
                                        color = TextMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    BirthChartWheelCanvas(
                                        chart = birthChart,
                                        selectedPlanet = selectedResonancePlanet,
                                        onSelectPlanet = { selectedResonancePlanet = it },
                                        modifier = Modifier
                                            .widthIn(max = if (sideBySide) 210.dp else 250.dp)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                    )
                                }
                            }
                        }
                        val paneMap: @Composable (Modifier) -> Unit = { paneModifier ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                                modifier = paneModifier.testTag("side_by_side_map_pane")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Filled.Explore, contentDescription = null, tint = MysticViolet, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${chosenDestination.name} Map",
                                            color = MysticViolet,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = selectedInfluence?.let { "${it.line.label} • ${it.distanceKm.toInt()}km" } ?: "Relocated Lines",
                                        color = TextMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    DestinationAstroMapCanvas(
                                        destination = chosenDestination,
                                        astroLines = allAstroLines,
                                        selectedPlanet = selectedResonancePlanet,
                                        modifier = Modifier
                                            .widthIn(max = if (sideBySide) 210.dp else 250.dp)
                                            .aspectRatio(1f)
                                            .padding(2.dp)
                                    )
                                }
                            }
                        }

                        if (sideBySide) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                paneChart(Modifier.weight(1f))
                                paneMap(Modifier.weight(1f))
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                paneChart(Modifier.fillMaxWidth())
                                paneMap(Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                OverlayViewMode.CHART -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, CosmicBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Your Natal Birth Chart Wheel", color = GoldLight, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Planets resonating at ${chosenDestination.name} are glowing", color = TextMuted, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(12.dp))

                            BirthChartWheelCanvas(
                                chart = birthChart,
                                selectedPlanet = selectedResonancePlanet,
                                onSelectPlanet = { selectedResonancePlanet = it },
                                modifier = Modifier
                                    .size(280.dp)
                                    .padding(8.dp)
                            )
                        }
                    }
                }
                OverlayViewMode.MAP -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Astrocartography Lines Traversing ${chosenDestination.name}", color = MysticViolet, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("${chosenDestination.latitude}° N, ${chosenDestination.longitude}° E • Regional View", color = TextMuted, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(12.dp))

                            DestinationAstroMapCanvas(
                                destination = chosenDestination,
                                astroLines = allAstroLines,
                                selectedPlanet = selectedResonancePlanet,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .padding(4.dp)
                            )
                        }
                    }
                }
            }

            // Planetary Line Resonances Selector (Interactive Chips)
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CosmicBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Planetary Lines Active at ${chosenDestination.name}",
                                color = TextWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${destinationInfluences.size} nearby lines", color = TextMuted, fontSize = 11.sp, maxLines = 1, softWrap = false)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PlanetType.entries) { planet ->
                            val inf = destinationInfluences.firstOrNull { it.line.planet == planet }
                            val isSelected = selectedResonancePlanet == planet
                            val hasNearbyLine = inf != null

                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedResonancePlanet = planet },
                                label = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(planet.symbol, fontSize = 13.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(planet.displayName, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                        if (inf != null) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("• ${inf.line.angle.code}", fontSize = 10.sp, color = if (isSelected) GoldPrimary else TextMuted)
                                        }
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldPrimary.copy(alpha = 0.25f),
                                    selectedLabelColor = GoldLight,
                                    containerColor = if (hasNearbyLine) CosmicDarkSurfaceVariant else Color.Transparent
                                ),
                                border = if (isSelected) BorderStroke(1.dp, GoldPrimary) else if (hasNearbyLine) BorderStroke(1.dp, CosmicBorder) else null
                            )
                        }
                    }
                }
            }

            // Side-by-Side Astrological Synthesis Card
            selectedResonancePlanet?.let { planet ->
                NatalVsRelocatedSynthesisCard(
                    planet = planet,
                    natalPlacement = natalPlacement,
                    destination = chosenDestination,
                    influence = selectedInfluence,
                    onAskAiClick = {
                        onAskAiForDestination(chosenDestination, planet, reading)
                    }
                )
            }

            // Quick Actions: Transport to Map & Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onSaveInquiry(
                            chosenDestination.name,
                            chosenDestination.latitude,
                            chosenDestination.longitude,
                            reading
                        )
                        showSaveConfirmSnackbar = true
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("overlay_save_inquiry_button")
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Destination", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = {
                        onNavigateToMainMapWithDestination(chosenDestination, selectedResonancePlanet)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("overlay_transport_map_button")
                ) {
                    Icon(Icons.Filled.FlightTakeoff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Transport on Map", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (showSaveConfirmSnackbar) {
                Text(
                    text = "🌟 Saved ${chosenDestination.name} to your inquiries!",
                    color = EmeraldEarth,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }

    // Modal Sheet to choose any global destination or search custom city
    if (showCityPickerSheet) {
        val overlayGpsRequester = rememberDeviceGpsRequester(
            onResult = { gps ->
                chosenDestination = CityLocation(
                    name = gps.geocodedLocation.shortLabel,
                    country = gps.geocodedLocation.countryCode ?: gps.geocodedLocation.adminRegion ?: "GPS",
                    latitude = gps.latitude,
                    longitude = gps.longitude,
                    environmentType = "Phone GPS",
                    description = "${gps.geocodedLocation.displayName} (${gps.formattedCoordinates})",
                    tier = SettlementTier.SMALL_TOWN
                )
                showCityPickerSheet = false
            }
        )

        val sheetFocusManager = LocalFocusManager.current

        val pickerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { showCityPickerSheet = false },
            sheetState = pickerSheetState,
            containerColor = CosmicDarkSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Choose Travel Destination for Overlay",
                    color = TextWhite,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                // Search field with live coordinate resolution (GPS trigger kept in dedicated button below)
                OutlinedTextField(
                    value = customSearchInput,
                    onValueChange = { customSearchInput = it },
                    label = { Text("Search Any City, Country, or Region") },
                    placeholder = { Text("e.g. Florence, Nigeria, Bali, Lisbon...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = GoldPrimary) },
                    trailingIcon = {
                        if (customSearchInput.isNotEmpty()) {
                            IconButton(onClick = { customSearchInput = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = TextMuted)
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { sheetFocusManager.clearFocus() }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = CosmicBorder),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        sheetFocusManager.clearFocus()
                        overlayGpsRequester.requestGps()
                    },
                    border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("overlay_use_gps_button")
                ) {
                    if (overlayGpsRequester.isLocating) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldEarth)
                    } else {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (overlayGpsRequester.isLocating) "Locking Phone GPS Coordinates..." else "Use Phone GPS Detail Coordinates",
                        color = EmeraldEarth,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (customSearchInput.isNotBlank()) {
                    var geocodedHits by remember { mutableStateOf<List<GeocodedLocation>>(emptyList()) }
                    var isSearchingPlaces by remember { mutableStateOf(false) }
                    LaunchedEffect(customSearchInput) {
                        val q = customSearchInput.trim()
                        val cached = GeocodingService.getCachedLocationOrNull(q)
                        if (cached != null) {
                            geocodedHits = listOf(cached)
                        }
                        if (q.length >= 2) {
                            isSearchingPlaces = true
                            delay(350L)
                            val places = GeocodingService.searchPlaces(q, context = context, limit = 5)
                            if (customSearchInput.trim() == q) {
                                geocodedHits = places
                                isSearchingPlaces = false
                            }
                        } else {
                            geocodedHits = emptyList()
                            isSearchingPlaces = false
                        }
                    }

                    if (isSearchingPlaces) {
                        Text("Searching countries & cities worldwide...", color = TextMuted, fontSize = 11.sp)
                    }

                    geocodedHits.forEach { geo ->
                        Surface(
                            color = GoldPrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    chosenDestination = CityLocation(
                                        name = geo.shortLabel,
                                        country = geo.countryCode ?: geo.adminRegion ?: "Destination",
                                        latitude = geo.latitude,
                                        longitude = geo.longitude,
                                        environmentType = "Geocoded",
                                        description = geo.displayName
                                    )
                                    showCityPickerSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(geo.displayName, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${"%.4f".format(geo.latitude)}°, ${"%.4f".format(geo.longitude)}° • ${geo.source.label}",
                                        color = GoldLight,
                                        fontSize = 11.sp
                                    )
                                }
                                Icon(Icons.Filled.ArrowForward, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    val firstGeo = geocodedHits.firstOrNull()
                    val resolvedCoords = firstGeo?.let { Pair(it.latitude, it.longitude) }
                        ?: BirthChartCalculator.resolveCoordinates(customSearchInput)
                    Button(
                        onClick = {
                            val newCity = CityLocation(
                                name = firstGeo?.shortLabel ?: customSearchInput.trim(),
                                country = firstGeo?.countryCode ?: "Destination",
                                latitude = resolvedCoords.first,
                                longitude = resolvedCoords.second,
                                environmentType = "Shores",
                                description = firstGeo?.displayName ?: "Custom destination overlay with geocoded coordinates"
                            )
                            chosenDestination = newCity
                            showCityPickerSheet = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = "Overlay \"${firstGeo?.shortLabel ?: customSearchInput.trim()}\" (${"%.4f".format(resolvedCoords.first)}°, ${"%.4f".format(resolvedCoords.second)}°)",
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Curated & Searchable Cosmic Destinations List
                val catalogMatches = remember(customSearchInput) {
                    if (customSearchInput.isBlank()) {
                        AstrocartographyEngine.popularCities
                    } else {
                        AstrocartographyEngine.searchLocations(customSearchInput, includeTownsAndSuburbs = true).take(12)
                    }
                }
                Text(
                    if (customSearchInput.isBlank()) "Curated Cosmic Destinations" else "Matching Destinations",
                    color = GoldLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                catalogMatches.forEach { city ->
                    Surface(
                        color = if (city.name == chosenDestination.name) GoldPrimary.copy(alpha = 0.15f) else CosmicDarkSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = if (city.name == chosenDestination.name) BorderStroke(1.dp, GoldPrimary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                chosenDestination = city
                                showCityPickerSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(city.name, color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("${city.country} • ${city.environmentType}", color = TextMuted, fontSize = 11.sp)
                            }
                            if (city.name == chosenDestination.name) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = GoldPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Top card summarizing the chosen travel destination and its astrocartographic resonance score.
 */
@Composable
private fun DestinationHeaderCard(
    destination: CityLocation,
    birthCity: String,
    overallScore: Int,
    dominantTheme: String,
    onChangeDestinationClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Place, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = destination.name,
                            color = TextWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = destination.country,
                            color = Color(0xFFC7D2FE),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = when {
                        overallScore >= 80 -> EmeraldEarth.copy(alpha = 0.2f)
                        overallScore >= 65 -> GoldPrimary.copy(alpha = 0.2f)
                        else -> TextMuted.copy(alpha = 0.2f)
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "$overallScore/100 Resonance",
                        color = when {
                            overallScore >= 80 -> EmeraldEarth
                            overallScore >= 65 -> GoldLight
                            else -> TextWhite
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Coordinates: ${"%.2f".format(destination.latitude)}° N, ${"%.2f".format(destination.longitude)}° E • Vibe: $dominantTheme",
                    color = TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = onChangeDestinationClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Text("Change", color = GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Segmented controller to switch between Split dual-pane, Chart focused, and Map focused views.
 */
@Composable
private fun SingleChoiceSegmentedModeBar(
    selectedMode: OverlayViewMode,
    onModeSelected: (OverlayViewMode) -> Unit
) {
    Surface(
        color = CosmicDarkSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OverlayViewMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                Surface(
                    color = if (isSelected) GoldPrimary else Color.Transparent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onModeSelected(mode) }
                ) {
                    Text(
                        text = mode.title,
                        color = if (isSelected) CosmicDarkBackground else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/**
 * Dedicated destination map drawing the local geography, destination radar pin,
 * and the astrocartography lines intersecting the chosen region.
 */
@Composable
fun DestinationAstroMapCanvas(
    destination: CityLocation,
    astroLines: List<AstroLine>,
    selectedPlanet: PlanetType?,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dest_pulse")
    val radarRadius by infiniteTransition.animateFloat(
        initialValue = 8f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(animation = tween(1600, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "radar_radius"
    )
    val radarAlpha by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(1600, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "radar_alpha"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Dark celestial ocean background
        drawRect(Color(0xFF0A0F1D))

        // Center view on destination coordinates
        val centerLat = destination.latitude
        val centerLon = destination.longitude

        // Visible span: +/- 45 degrees of longitude, +/- 30 degrees of latitude
        val lonSpan = 90.0
        val latSpan = 60.0

        fun projectX(lon: Double): Float {
            var diff = (lon - centerLon)
            while (diff > 180.0) diff -= 360.0
            while (diff < -180.0) diff += 360.0
            val normalized = (diff + (lonSpan / 2.0)) / lonSpan
            return (normalized * w).toFloat()
        }

        fun projectY(lat: Double): Float {
            val diff = (centerLat - lat) // higher latitude is higher on screen
            val normalized = (diff + (latSpan / 2.0)) / latSpan
            return (normalized * h).toFloat()
        }

        // Draw background grid lines (every 15 degrees)
        for (gridLon in -180..180 step 15) {
            val x = projectX(gridLon.toDouble())
            if (x in 0f..w) {
                drawLine(
                    color = Color(0xFF1E293B).copy(alpha = 0.5f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1f
                )
            }
        }
        for (gridLat in -60..60 step 15) {
            val y = projectY(gridLat.toDouble())
            if (y in 0f..h) {
                drawLine(
                    color = Color(0xFF1E293B).copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
            }
        }

        // Draw distance concentric rings around destination (100km, 250km, 500km)
        val destX = projectX(centerLon)
        val destY = projectY(centerLat)

        val kmPerDegree = 111.0
        val r100 = ((100.0 / kmPerDegree) / lonSpan * w).toFloat()
        val r250 = ((250.0 / kmPerDegree) / lonSpan * w).toFloat()
        val r500 = ((500.0 / kmPerDegree) / lonSpan * w).toFloat()

        drawCircle(color = Color(0xFF334155).copy(alpha = 0.4f), radius = r500, center = Offset(destX, destY), style = Stroke(1f))
        drawCircle(color = Color(0xFF334155).copy(alpha = 0.6f), radius = r250, center = Offset(destX, destY), style = Stroke(1f))
        drawCircle(color = GoldPrimary.copy(alpha = 0.25f), radius = r100, center = Offset(destX, destY), style = Stroke(1.2f))

        // Draw Regional Astrocartography Lines
        for (line in astroLines) {
            val isCurrentSelectedPlanet = line.planet == selectedPlanet
            val lineColor = Color(line.planet.colorHex)
            val strokeWidth = if (isCurrentSelectedPlanet) 3.5f else 1.2f
            val alpha = if (isCurrentSelectedPlanet) 0.95f else 0.35f

            when (line.angle) {
                AngleType.MC, AngleType.IC -> {
                    // Vertical meridian line
                    val x = projectX(line.longitudeAtEquator)
                    if (x in -50f..(w + 50f)) {
                        drawLine(
                            color = lineColor.copy(alpha = alpha),
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = strokeWidth
                        )
                    }
                }
                AngleType.AC, AngleType.DC -> {
                    // Curved rising/setting sinusoidal line
                    val path = Path()
                    var started = false
                    val sign = if (line.angle == AngleType.AC) 1.0 else -1.0

                    for (latStep in -70..70 step 2) {
                        val curveLon = line.longitudeAtEquator + sign * 35.0 * sin(Math.toRadians(latStep.toDouble()))
                        val px = projectX(curveLon)
                        val py = projectY(latStep.toDouble())

                        if (px in -50f..(w + 50f) && py in -50f..(h + 50f)) {
                            if (!started) {
                                path.moveTo(px, py)
                                started = true
                            } else {
                                path.lineTo(px, py)
                            }
                        }
                    }
                    if (started) {
                        drawPath(
                            path = path,
                            color = lineColor.copy(alpha = alpha),
                            style = Stroke(width = strokeWidth)
                        )
                    }
                }
            }
        }

        // Draw Radar Pulsing Rings around Destination Pin
        drawCircle(
            color = GoldPrimary.copy(alpha = radarAlpha),
            radius = radarRadius,
            center = Offset(destX, destY),
            style = Stroke(1.5f)
        )

        // Draw Destination Pin Node
        drawCircle(
            color = GoldPrimary,
            radius = 6f,
            center = Offset(destX, destY)
        )
        drawCircle(
            color = CosmicDarkBackground,
            radius = 3f,
            center = Offset(destX, destY)
        )
    }
}

/**
 * Side-by-side synthesis card translating how the user's natal planet
 * is energized by the relocated astrocartography line at their chosen destination.
 */
@Composable
private fun NatalVsRelocatedSynthesisCard(
    planet: PlanetType,
    natalPlacement: PlanetaryPlacement,
    destination: CityLocation,
    influence: ProximityInfluence?,
    onAskAiClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header: Selected Planet & Angle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(planet.colorHex).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(planet.symbol, color = Color(planet.colorHex), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${planet.displayName} Line Resonance",
                            color = TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = influence?.let { "${it.line.angle.displayName} (${it.line.angle.code}) • ${it.distanceKm.toInt()} km" }
                                ?: "Regional Ambient Energy",
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = Color(planet.colorHex).copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = influence?.orbRating?.substringBefore("(") ?: "Ambient",
                        color = Color(planet.colorHex),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Side-by-side comparison boxes: Natal Placement vs. Relocated Line
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Left: Natal Placement
                Surface(
                    color = CosmicDarkSurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("AT HOME (NATAL SOUL)", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${natalPlacement.sign.displayName} (House ${natalPlacement.house})",
                            color = GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = natalPlacement.brunchTitle,
                            color = TextWhite,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                // Right: Relocated Resonance at Destination
                Surface(
                    color = Color(0xFF1E1B4B),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("IN ${destination.name.uppercase()}", color = MysticViolet, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = influence?.line?.angle?.let { "${it.displayName} (${it.code})" } ?: "General Field",
                            color = MysticViolet,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = influence?.line?.angle?.meaning ?: "Amplifies your self-expression",
                            color = Color(0xFFC7D2FE),
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // Real-Deal City + Planet Synthesis
            val cityReality = CityVibeRealityEngine.cityRealityFor(destination.name, destination.environmentType)
            val angleTag = influence?.line?.angle?.let {
                when (it) {
                    AngleType.MC -> "work & public spotlight"
                    AngleType.IC -> "home base & inner quiet"
                    AngleType.AC -> "how you walk into every room"
                    AngleType.DC -> "love, dating & key partners"
                }
            } ?: "your day-to-day mood"

            val (planetLift, planetGrit) = when (planet) {
                PlanetType.VENUS -> "In ${destination.name}, Venus turns on magnetic ease around $angleTag — better chemistry, warmer rooms, and creative flow." to
                    "Easy to blow the budget chasing aesthetics or miss early red flags when everything feels pretty. ${cityReality.realGrit}"
                PlanetType.JUPITER -> "${destination.name} hands your Jupiter line real luck around $angleTag — chance intros, upgrades, and big-picture breathing room." to
                    "Big hype leads to overpromising or biting off too much at once. ${cityReality.realGrit}"
                PlanetType.SUN -> "${destination.name} puts $angleTag under bright daylight — your confidence reads clean and people remember you fast." to
                    "You can't really coast invisibly on a Sun line; guard downtime before performing wears you down. ${cityReality.realGrit}"
                PlanetType.MERCURY -> "Your brain clicks at double speed in ${destination.name} — killer banter, fast writing sprints, and sharp circles around $angleTag." to
                    "Too many tabs open past midnight; constant chatter scatters focus if you don't unplug. ${cityReality.realGrit}"
                PlanetType.MOON -> "Your shoulders drop fast in ${destination.name} — $angleTag feels oddly familiar, restorative, and grounded." to
                    "You absorb everyone else's mood quickly; pick calm rooms and protect quiet evenings. ${cityReality.realGrit}"
                PlanetType.MARS -> "Pure fuel in ${destination.name} — $angleTag gets bold momentum, early mornings, and decisive action." to
                    "Short fuse with delays or flaky crowds; burn the extra edge in workouts or hard creative output. ${cityReality.realGrit}"
                PlanetType.SATURN -> "Zero-fluff builder mode in ${destination.name} — great for locking in respect, savings, and solid equity around $angleTag." to
                    "No shortcuts work here; early weeks feel stricter and lonelier until your routine locks in. ${cityReality.realGrit}"
                PlanetType.URANUS -> "${destination.name} shakes stale habits loose around $angleTag — sudden pivots, quirky friends, and fresh autonomy." to
                    "Predictable schedules snap last minute; better for breakthroughs than sleepy routine. ${cityReality.realGrit}"
                PlanetType.NEPTUNE -> "High creative & intuitive reception in ${destination.name} around $angleTag — art, music, and gut calls hit deeper." to
                    "Foggy logistics and loose boundaries; read leases and agreements twice. ${cityReality.realGrit}"
                PlanetType.PLUTO -> "Shed-the-fake-skin intensity in ${destination.name} around $angleTag — you walk away sharper, tougher, and completely honest." to
                    "Hidden friction surfaces fast with zero small-talk buffer. ${cityReality.realGrit}"
            }

            Text(
                text = "${cityReality.atmosphere} $planetLift",
                color = Color(0xFFE2E8F0),
                fontSize = 12.sp,
                lineHeight = 18.sp
            )

            // The Lift vs The Grit
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = EmeraldEarth.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("🔥 THE LIFT", color = EmeraldEarth, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("${cityReality.realLift} (${natalPlacement.recommendedTravelVibe})", color = TextWhite, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                }
                Surface(
                    color = Color(0xFFEF4444).copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("🪨 THE GRIT", color = Color(0xFFF87171), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(planetGrit, color = TextWhite, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                }
            }

            TextButton(
                onClick = onAskAiClick,
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GoldLight, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Ask AI Advisor About ${destination.name} ${planet.displayName}", color = GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
