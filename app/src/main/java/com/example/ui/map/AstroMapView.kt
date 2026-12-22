package com.example.ui.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.*
import com.example.data.model.UserList
import com.example.data.model.UserProfile
import com.example.data.remote.GeocodingService
import com.example.ui.moodboard.LocationMoodBoardSheet
import com.example.ui.theme.*
import com.example.ui.timeline.LocationTransitTimelineSheet
import com.example.util.rememberDeviceGpsRequester
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AstroMapView(
    userProfile: UserProfile?,
    userLists: List<UserList>,
    requestedTransportLocation: CityLocation? = null,
    initialPlanetFilter: PlanetType? = null,
    requestedCycloDayOffset: Double? = null,
    onCycloOffsetConsumed: () -> Unit = {},
    onSaveInquiry: (name: String, lat: Double, lon: Double, listIds: List<String>, reading: LocationReading, notes: String) -> Unit,
    onNavigateToAiWithLocation: (String, Double, Double, String) -> Unit,
    onTransportCompleted: () -> Unit = {},
    onOpenChartOverlay: (CityLocation) -> Unit = {},
    onOpenLocationProfile: (LocationReading) -> Unit = {},
    onOpenFriendCompatibility: (LocationReading) -> Unit = {},
    onOpenAuspiciousDates: (LocationReading) -> Unit = {},
    onOpenAlmanac: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val chartOffset = remember(userProfile) {
        AstrocartographyEngine.computeChartOffset(
            birthDate = userProfile?.birthDate,
            birthTime = userProfile?.birthTime,
            birthLon = userProfile?.birthLongitude
        )
    }

    val allLines = remember(chartOffset) {
        AstrocartographyEngine.calculateAllLines(chartOffset)
    }

    var selectedPlanetFilter by remember { mutableStateOf<PlanetType?>(null) }
    var visiblePlanets by remember { mutableStateOf(PlanetType.entries.toSet()) }
    var showTransportSheet by remember { mutableStateOf(false) }

    fun targetAlphaFor(planet: PlanetType): Float {
        val visibleInLegend = planet in visiblePlanets
        val matchesFocus = selectedPlanetFilter == null || selectedPlanetFilter == planet
        return if (visibleInLegend && matchesFocus) 1f else 0f
    }

    // Animated opacity for each planet's lines with fluid transition
    val sunAlpha by animateFloatAsState(
        targetValue = targetAlphaFor(PlanetType.SUN),
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "sun_alpha"
    )
    val moonAlpha by animateFloatAsState(
        targetValue = targetAlphaFor(PlanetType.MOON),
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "moon_alpha"
    )
    val mercuryAlpha by animateFloatAsState(
        targetValue = targetAlphaFor(PlanetType.MERCURY),
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "mercury_alpha"
    )
    val venusAlpha by animateFloatAsState(
        targetValue = targetAlphaFor(PlanetType.VENUS),
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "venus_alpha"
    )
    val marsAlpha by animateFloatAsState(
        targetValue = targetAlphaFor(PlanetType.MARS),
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "mars_alpha"
    )
    val jupiterAlpha by animateFloatAsState(
        targetValue = targetAlphaFor(PlanetType.JUPITER),
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "jupiter_alpha"
    )
    val saturnAlpha by animateFloatAsState(
        targetValue = targetAlphaFor(PlanetType.SATURN),
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "saturn_alpha"
    )
    val uranusAlpha by animateFloatAsState(
        targetValue = targetAlphaFor(PlanetType.URANUS),
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "uranus_alpha"
    )
    val neptuneAlpha by animateFloatAsState(
        targetValue = targetAlphaFor(PlanetType.NEPTUNE),
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "neptune_alpha"
    )
    val plutoAlpha by animateFloatAsState(
        targetValue = targetAlphaFor(PlanetType.PLUTO),
        animationSpec = tween(350, easing = FastOutSlowInEasing),
        label = "pluto_alpha"
    )

    fun getPlanetAlpha(planet: PlanetType): Float = when (planet) {
        PlanetType.SUN -> sunAlpha
        PlanetType.MOON -> moonAlpha
        PlanetType.MERCURY -> mercuryAlpha
        PlanetType.VENUS -> venusAlpha
        PlanetType.MARS -> marsAlpha
        PlanetType.JUPITER -> jupiterAlpha
        PlanetType.SATURN -> saturnAlpha
        PlanetType.URANUS -> uranusAlpha
        PlanetType.NEPTUNE -> neptuneAlpha
        PlanetType.PLUTO -> plutoAlpha
    }

    val focusGlow by animateFloatAsState(
        targetValue = if (selectedPlanetFilter != null) 1f else 0f,
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "focus_glow"
    )

    // Subtle celestial breathing pulse
    val infiniteTransition = rememberInfiniteTransition(label = "celestial_motion")
    val pulseBreathing by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_breathing"
    )

    val pinRadarRadius by infiniteTransition.animateFloat(
        initialValue = 8f,
        targetValue = 26f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pin_radar_radius"
    )
    val pinRadarAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pin_radar_alpha"
    )
    var selectedLocation by remember { mutableStateOf<CityLocation?>(AstrocartographyEngine.popularCities.first()) }
    var customPinLat by remember { mutableDoubleStateOf(35.0116) }
    var customPinLon by remember { mutableDoubleStateOf(135.7681) }
    var searchQuery by remember { mutableStateOf("") }
    var showReadingSheet by remember { mutableStateOf(false) }
    var showListAssignDialog by remember { mutableStateOf(false) }
    var showFloatingLegend by remember { mutableStateOf(false) }
    var showHeatmapLayer by remember { mutableStateOf(true) }
    var selectedHeatmapGoal by remember { mutableStateOf(HeatmapGoal.ALL_CROSSINGS) }
    var showTimelineSheet by remember { mutableStateOf(false) }
    var showMoodBoardSheet by remember { mutableStateOf(false) }
    var gpsStatusBanner by remember { mutableStateOf<String?>(null) }

    // Advanced Spatial & Temporal Map Layers
    var showNatalLines by remember { mutableStateOf(true) }
    var showTownsAndSuburbs by remember { mutableStateOf(true) }
    var showCyclocartography by remember { mutableStateOf(false) }
    var showLocalSpace by remember { mutableStateOf(false) }
    var localSpaceFromPin by remember { mutableStateOf(false) }
    var showGeodetic by remember { mutableStateOf(false) }

    var cycloDayOffset by remember { mutableDoubleStateOf(0.0) }
    var isCycloPlaying by remember { mutableStateOf(false) }
    var cycloSpeedDaysPerSec by remember { mutableDoubleStateOf(12.0) }

    LaunchedEffect(isCycloPlaying) {
        while (isCycloPlaying) {
            delay(50)
            var next = cycloDayOffset + cycloSpeedDaysPerSec * 0.05
            if (next > 365.0) next = -180.0
            cycloDayOffset = next
        }
    }

    LaunchedEffect(requestedCycloDayOffset) {
        if (requestedCycloDayOffset != null) {
            showCyclocartography = true
            isCycloPlaying = false
            cycloDayOffset = requestedCycloDayOffset.coerceIn(-180.0, 365.0)
            onCycloOffsetConsumed()
        }
    }

    val cycloSnapshot = remember(cycloDayOffset, showCyclocartography) {
        SpatialAndCycleMapEngine.computeCyclocartography(dayOffset = cycloDayOffset)
    }

    val localSpaceAnchorLat = if (localSpaceFromPin) customPinLat else (userProfile?.birthLatitude ?: 40.7128)
    val localSpaceAnchorLon = if (localSpaceFromPin) customPinLon else (userProfile?.birthLongitude ?: -74.0060)
    val localSpaceRays = remember(localSpaceAnchorLat, localSpaceAnchorLon, userProfile, showLocalSpace) {
        if (!showLocalSpace) emptyList()
        else SpatialAndCycleMapEngine.computeLocalSpaceLines(
            originLat = localSpaceAnchorLat,
            originLon = localSpaceAnchorLon,
            birthDate = userProfile?.birthDate,
            birthTime = userProfile?.birthTime,
            birthCity = userProfile?.birthCity
        )
    }

    val geodeticLines = remember(userProfile, showGeodetic) {
        if (!showGeodetic) emptyList()
        else SpatialAndCycleMapEngine.computeGeodeticLines(
            birthDate = userProfile?.birthDate,
            birthTime = userProfile?.birthTime,
            birthCity = userProfile?.birthCity
        )
    }

    // Geographic camera state enabling smooth circular click-to-turn globe rotation
    var canvasSize by remember { mutableStateOf(IntSize(1080, 1400)) }
    val cameraLonAnim = remember { Animatable(135.7681f) }
    val cameraLatAnim = remember { Animatable(24f) }
    val cameraZoomAnim = remember { Animatable(1.18f) }

    fun turnMapTo(
        targetLat: Double,
        targetLon: Double,
        cityMatch: CityLocation? = AstrocartographyEngine.findNearestCity(targetLat, targetLon),
        desiredZoom: Float = max(cameraZoomAnim.value, 1.55f),
        openReadingAfterTurn: Boolean = false
    ) {
        selectedLocation = cityMatch
        customPinLat = targetLat
        customPinLon = targetLon

        coroutineScope.launch {
            val currentLon = cameraLonAnim.value.toDouble()
            val shortestDelta = (((targetLon - currentLon) % 360.0 + 540.0) % 360.0) - 180.0
            val destLon = (currentLon + shortestDelta).toFloat()
            val destLat = targetLat.toFloat().coerceIn(-58f, 65f)
            val destZoom = desiredZoom.coerceIn(0.95f, 4.8f)

            launch {
                cameraLonAnim.animateTo(
                    destLon,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            }
            launch {
                cameraLatAnim.animateTo(
                    destLat,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            }
            launch {
                cameraZoomAnim.animateTo(
                    destZoom,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            }
            if (openReadingAfterTurn) {
                delay(520)
                showReadingSheet = true
            }
        }
    }

    val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        val w = canvasSize.width.coerceAtLeast(1).toFloat()
        val h = canvasSize.height.coerceAtLeast(1).toFloat()
        val newZoom = (cameraZoomAnim.value * zoomChange).coerceIn(0.95f, 5.0f)
        val deltaLon = -(panChange.x / (w * newZoom)) * 360f
        val deltaLat = (panChange.y / (h * newZoom)) * 180f
        coroutineScope.launch {
            cameraZoomAnim.snapTo(newZoom)
            cameraLonAnim.snapTo(cameraLonAnim.value + deltaLon)
            cameraLatAnim.snapTo((cameraLatAnim.value + deltaLat).coerceIn(-62f, 68f))
        }
    }

    LaunchedEffect(requestedTransportLocation) {
        if (requestedTransportLocation != null) {
            turnMapTo(
                targetLat = requestedTransportLocation.latitude,
                targetLon = requestedTransportLocation.longitude,
                cityMatch = requestedTransportLocation,
                desiredZoom = 1.65f,
                openReadingAfterTurn = true
            )
            onTransportCompleted()
        }
    }

    LaunchedEffect(initialPlanetFilter) {
        if (initialPlanetFilter != null) {
            selectedPlanetFilter = initialPlanetFilter
            visiblePlanets = visiblePlanets + initialPlanetFilter
        }
    }

    // Live Daily Transits & Top Auspicious Cities Today for quick map navigation
    val dailyBriefing = remember(userProfile) {
        SynastryAndTimingEngine.buildDailyTransitBriefing(
            userProfile = userProfile,
            focusCityName = selectedLocation?.name
        )
    }
    val auspiciousCityNames = remember(dailyBriefing) {
        dailyBriefing.topCities.take(3).map { it.city.name }.toSet()
    }

    // Planetary line crossing points for intensity heatmap
    val crossingPoints = remember(chartOffset, selectedHeatmapGoal) {
        AstrocartographyEngine.computeCrossingPoints(chartOffset, selectedHeatmapGoal)
    }

    // Active reading for current selected coordinates
    val currentReading = remember(customPinLat, customPinLon, chartOffset, userProfile) {
        AstrocartographyEngine.analyzeLocation(
            lat = customPinLat,
            lon = customPinLon,
            locationName = selectedLocation?.name,
            chartOffsetDeg = chartOffset,
            hdType = userProfile?.humanDesignType,
            hdAuthority = userProfile?.humanDesignAuthority,
            hdEnvironment = userProfile?.humanDesignEnvironment
        )
    }

    val gpsRequester = rememberDeviceGpsRequester(
        onResult = { gps ->
            gpsStatusBanner = null
            searchQuery = ""
            showTownsAndSuburbs = true
            val precisionNote = gps.accuracyMeters?.let { "±${it.toInt()}m GPS" }
                ?: if (gps.isPrecise) "Precise GPS" else "Approximate GPS"
            val gpsCity = CityLocation(
                name = gps.geocodedLocation.shortLabel,
                country = gps.geocodedLocation.countryCode ?: gps.geocodedLocation.adminRegion ?: "GPS",
                latitude = gps.latitude,
                longitude = gps.longitude,
                environmentType = "Phone GPS",
                description = "${gps.geocodedLocation.displayName} (${gps.formattedCoordinates} • $precisionNote)",
                tier = SettlementTier.SMALL_TOWN,
                metroArea = precisionNote
            )
            turnMapTo(
                targetLat = gps.latitude,
                targetLon = gps.longitude,
                cityMatch = gpsCity,
                desiredZoom = 2.05f,
                openReadingAfterTurn = true
            )
        },
        onError = { err ->
            gpsStatusBanner = err
        }
    )

    var remoteSearchHits by remember { mutableStateOf<List<CityLocation>>(emptyList()) }
    var isSearchingRemote by remember { mutableStateOf(false) }
    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            remoteSearchHits = emptyList()
            isSearchingRemote = false
            return@LaunchedEffect
        }
        isSearchingRemote = true
        delay(320L)
        val places = GeocodingService.searchPlaces(q, context = context, limit = 6)
        if (searchQuery.trim() == q) {
            remoteSearchHits = places.map { geo ->
                CityLocation(
                    name = geo.shortLabel,
                    country = geo.countryCode ?: geo.adminRegion ?: "",
                    latitude = geo.latitude,
                    longitude = geo.longitude,
                    environmentType = "Geocoded",
                    description = geo.displayName,
                    tier = SettlementTier.SMALL_TOWN,
                    metroArea = geo.source.label
                )
            }
            isSearchingRemote = false
        }
    }

    val filteredCities = remember(searchQuery, remoteSearchHits) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            val localHits = AstrocartographyEngine.searchLocations(searchQuery, includeTownsAndSuburbs = true)
            val merged = localHits.toMutableList()
            for (remote in remoteSearchHits) {
                val alreadyClose = merged.any { existing ->
                    kotlin.math.abs(existing.latitude - remote.latitude) < 0.08 &&
                        kotlin.math.abs(existing.longitude - remote.longitude) < 0.08
                }
                if (!alreadyClose) {
                    merged.add(remote)
                }
            }
            merged
        }
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CosmicDarkSurface)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Search Input + Adjacent Phone GPS Button (kept separate so right-edge typing/cursor taps never trigger GPS prompts)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search country, city, or region...", fontSize = 14.sp) },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = "Search", tint = GoldPrimary)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear", tint = TextMuted)
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                val q = searchQuery.trim()
                                if (q.length >= 2) {
                                    coroutineScope.launch {
                                        isSearchingRemote = true
                                        val places = GeocodingService.searchPlaces(q, context = context, limit = 6)
                                        remoteSearchHits = places.map { geo ->
                                            CityLocation(
                                                name = geo.shortLabel,
                                                country = geo.countryCode ?: geo.adminRegion ?: "",
                                                latitude = geo.latitude,
                                                longitude = geo.longitude,
                                                environmentType = "Geocoded",
                                                description = geo.displayName,
                                                tier = SettlementTier.SMALL_TOWN,
                                                metroArea = geo.source.label
                                            )
                                        }
                                        isSearchingRemote = false
                                    }
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = CosmicBorder,
                            focusedContainerColor = CosmicDarkSurfaceVariant,
                            unfocusedContainerColor = CosmicDarkSurfaceVariant
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("map_search_input")
                    )

                    FilledTonalIconButton(
                        onClick = {
                            focusManager.clearFocus()
                            gpsRequester.requestGps()
                        },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = EmeraldEarth.copy(alpha = 0.20f),
                            contentColor = EmeraldEarth
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("map_search_gps_button")
                    ) {
                        if (gpsRequester.isLocating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = EmeraldEarth
                            )
                        } else {
                            Icon(
                                Icons.Filled.MyLocation,
                                contentDescription = "Use Phone GPS Coordinates",
                                tint = EmeraldEarth
                            )
                        }
                    }
                }

                gpsStatusBanner?.let { banner ->
                    Surface(
                        color = RoseVenus.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, RoseVenus.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = banner,
                                color = TextWhite,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { gpsStatusBanner = null },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text("OK", color = GoldLight, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Search Results Dropdown + GPS Fallback
                if (filteredCities.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Column {
                            filteredCities.take(6).forEach { city ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            searchQuery = ""
                                            val zoomTarget = when (city.tier) {
                                                SettlementTier.SUBURB -> 2.35f
                                                SettlementTier.SMALL_TOWN -> 1.95f
                                                SettlementTier.MAJOR_CITY -> 1.65f
                                            }
                                            if (city.tier != SettlementTier.MAJOR_CITY) {
                                                showTownsAndSuburbs = true
                                            }
                                            turnMapTo(
                                                targetLat = city.latitude,
                                                targetLon = city.longitude,
                                                cityMatch = city,
                                                desiredZoom = zoomTarget,
                                                openReadingAfterTurn = true
                                            )
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = if (city.tier == SettlementTier.MAJOR_CITY) GoldPrimary else EmeraldEarth,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (city.country.isNotBlank()) "${city.name}, ${city.country}" else city.name,
                                            color = TextWhite,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (city.metroArea != null) {
                                            Text(
                                                text = "${city.metroArea} • ${"%.3f".format(city.latitude)}°, ${"%.3f".format(city.longitude)}°",
                                                color = AzureMercury,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else if (city.tier != SettlementTier.MAJOR_CITY) {
                                            Text(
                                                text = city.tier.displayName,
                                                color = EmeraldEarth,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = city.environmentType,
                                        color = MysticViolet,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                            HorizontalDivider(color = CosmicBorder.copy(alpha = 0.5f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { gpsRequester.requestGps() }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    tint = EmeraldEarth,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Not listed? Use my phone's GPS coordinates",
                                    color = GoldLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else if (searchQuery.trim().length >= 2) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isSearchingRemote) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = GoldPrimary)
                                    Text(
                                        text = "Searching countries & cities for \"${searchQuery.trim()}\"...",
                                        color = TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                Text(
                                    text = "Couldn't find \"${searchQuery.trim()}\". Try adding country (e.g. Lagos, Nigeria) or use your phone's GPS coordinates:",
                                    color = TextMuted,
                                    fontSize = 12.sp
                                )
                                OutlinedButton(
                                    onClick = { gpsRequester.requestGps() },
                                    border = BorderStroke(1.dp, EmeraldEarth),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.MyLocation, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Use Phone GPS Detail Coordinates", color = TextWhite, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Map Layer Toggle Strip (Natal / Towns & Suburbs / Cyclocartography / Local Space / Geodetic / Almanac)
                MapLayerControlStrip(
                    showNatalLines = showNatalLines,
                    onToggleNatalLines = { showNatalLines = !showNatalLines },
                    showTownsAndSuburbs = showTownsAndSuburbs,
                    onToggleTownsAndSuburbs = { showTownsAndSuburbs = !showTownsAndSuburbs },
                    showCyclocartography = showCyclocartography,
                    onToggleCyclocartography = {
                        showCyclocartography = !showCyclocartography
                        if (!showCyclocartography) isCycloPlaying = false
                    },
                    showLocalSpace = showLocalSpace,
                    onToggleLocalSpace = { showLocalSpace = !showLocalSpace },
                    localSpaceFromPin = localSpaceFromPin,
                    onToggleLocalSpaceOrigin = { localSpaceFromPin = !localSpaceFromPin },
                    showGeodetic = showGeodetic,
                    onToggleGeodetic = { showGeodetic = !showGeodetic },
                    onOpenAlmanac = onOpenAlmanac
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Planet Filter Chips Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedPlanetFilter == null && visiblePlanets.size == PlanetType.entries.size,
                        onClick = {
                            selectedPlanetFilter = null
                            visiblePlanets = PlanetType.entries.toSet()
                        },
                        label = { Text("All Lines (${visiblePlanets.size}/10)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = CosmicDarkBackground
                        )
                    )

                    PlanetType.entries.forEach { planet ->
                        val isFocused = selectedPlanetFilter == planet
                        val isVisible = planet in visiblePlanets
                        FilterChip(
                            selected = isFocused,
                            onClick = {
                                if (isFocused) {
                                    selectedPlanetFilter = null
                                } else {
                                    visiblePlanets = visiblePlanets + planet
                                    selectedPlanetFilter = planet
                                }
                            },
                            label = {
                                Text(
                                    text = "${planet.symbol} ${planet.displayName}",
                                    color = if (!isVisible && !isFocused) TextMuted.copy(alpha = 0.55f) else Color.Unspecified
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(planet.colorHex),
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }

                // Smooth Animated Banner when a specific planetary energy is isolated
                AnimatedVisibility(
                    visible = selectedPlanetFilter != null,
                    enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                    exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
                ) {
                    selectedPlanetFilter?.let { planet ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(planet.colorHex).copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, Color(planet.colorHex).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = planet.symbol,
                                        fontSize = 18.sp,
                                        color = Color(planet.colorHex),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "${planet.displayName} Energy Isolated",
                                            color = TextWhite,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = planet.keywords,
                                            color = TextMuted,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { selectedPlanetFilter = null },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Reset",
                                        color = GoldLight,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val labelStyle = TextStyle(color = TextWhite, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        val auspiciousLabelStyle = TextStyle(color = GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        val gridLabelStyle = TextStyle(color = Color(0xFF64748B), fontSize = 9.sp, fontWeight = FontWeight.Medium)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(CosmicDarkBackground)
        ) {
            // Interactive Celestial World Atlas Canvas with Smooth Click-to-Turn Rotation
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .transformable(state = transformableState)
                    .pointerInput(Unit) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val camLon = cameraLonAnim.value.toDouble()
                            val camLat = cameraLatAnim.value.toDouble()
                            val camZoom = cameraZoomAnim.value

                            // Inverse projection from screen tap to world coordinates
                            val tappedLon = AstrocartographyEngine.normalizeLongitude(
                                camLon + ((tapOffset.x - w / 2f) / (w * camZoom)) * 360.0
                            )
                            val tappedLat = (camLat - ((tapOffset.y - h / 2f) / (h * camZoom)) * 180.0)
                                .coerceIn(-85.0, 85.0)

                            // Check if user tapped close to any visible settlement pin (~28dp radius)
                            val hitThresholdPx = with(density) { 28.dp.toPx() }
                            val tapCandidates = if (showTownsAndSuburbs) AstrocartographyEngine.allLocations else AstrocartographyEngine.popularCities
                            val hitCity = tapCandidates.minByOrNull { city ->
                                val relLon = (((city.longitude - camLon) % 360.0 + 540.0) % 360.0) - 180.0
                                val cx = w / 2f + (relLon / 360.0).toFloat() * w * camZoom
                                val cy = h / 2f + ((camLat - city.latitude) / 180.0).toFloat() * h * camZoom
                                hypot((tapOffset.x - cx).toDouble(), (tapOffset.y - cy).toDouble())
                            }?.takeIf { city ->
                                val relLon = (((city.longitude - camLon) % 360.0 + 540.0) % 360.0) - 180.0
                                val cx = w / 2f + (relLon / 360.0).toFloat() * w * camZoom
                                val cy = h / 2f + ((camLat - city.latitude) / 180.0).toFloat() * h * camZoom
                                hypot((tapOffset.x - cx).toDouble(), (tapOffset.y - cy).toDouble()) <= hitThresholdPx
                            }

                            if (hitCity != null) {
                                turnMapTo(
                                    targetLat = hitCity.latitude,
                                    targetLon = hitCity.longitude,
                                    cityMatch = hitCity,
                                    desiredZoom = max(camZoom, 1.6f),
                                    openReadingAfterTurn = false
                                )
                            } else {
                                val nearest = AstrocartographyEngine.findNearestCity(tappedLat, tappedLon, showTownsAndSuburbs)
                                turnMapTo(
                                    targetLat = tappedLat,
                                    targetLon = tappedLon,
                                    cityMatch = nearest,
                                    desiredZoom = max(camZoom, 1.45f),
                                    openReadingAfterTurn = false
                                )
                            }
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val camLon = cameraLonAnim.value.toDouble()
                val camLat = cameraLatAnim.value.toDouble()
                val camZoom = cameraZoomAnim.value

                fun relLon(lon: Double): Double = (((lon - camLon) % 360.0 + 540.0) % 360.0) - 180.0
                fun latToY(lat: Double): Float = h / 2f + ((camLat - lat) / 180.0).toFloat() * h * camZoom
                fun lonToX(lon: Double, shiftDeg: Double = 0.0): Float =
                    w / 2f + ((relLon(lon) + shiftDeg) / 360.0).toFloat() * w * camZoom

                fun drawBoundedLabel(
                    text: String,
                    topLeft: Offset,
                    style: TextStyle
                ) {
                    if (w <= 8f || h <= 8f || text.isEmpty()) return
                    val layout = textMeasurer.measure(text = text, style = style)
                    val lw = layout.size.width.toFloat()
                    val lh = layout.size.height.toFloat()
                    if (topLeft.x + lw < 0f || topLeft.x >= w || topLeft.y + lh < 0f || topLeft.y >= h) {
                        return
                    }
                    val safeX = topLeft.x.coerceIn(0f, (w - 1f).coerceAtLeast(0f))
                    val safeY = topLeft.y.coerceIn(0f, (h - 1f).coerceAtLeast(0f))
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(safeX, safeY)
                    )
                }

                // 1. Deep Celestial Ocean Background Gradient
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0E1733), Color(0xFF080E21), Color(0xFF050814)),
                        center = Offset(w / 2f, h * 0.45f),
                        radius = max(w, h) * 0.85f
                    )
                )

                // Subtle Celestial Starfield Backdrop
                for (i in 0 until 45) {
                    val starLon = ((i * 73.13) % 360.0) - 180.0
                    val starLat = ((i * 41.77) % 160.0) - 80.0
                    val sx = lonToX(starLon)
                    val sy = latToY(starLat)
                    if (sx in 0f..w && sy in 0f..h) {
                        drawCircle(
                            color = Color.White.copy(alpha = if (i % 3 == 0) 0.25f else 0.12f),
                            radius = if (i % 4 == 0) 1.5.dp.toPx() else 0.9.dp.toPx(),
                            center = Offset(sx, sy)
                        )
                    }
                }

                // 2. Clean 30° Latitude & Longitude Graticule Lines
                val subtleGridColor = Color(0xFF283554).copy(alpha = 0.45f)
                val accentGridColor = GoldPrimary.copy(alpha = 0.22f)

                for (latTick in -60..60 step 30) {
                    val y = latToY(latTick.toDouble())
                    if (y in -20f..(h + 20f)) {
                        drawLine(
                            color = if (latTick == 0) accentGridColor else subtleGridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = if (latTick == 0) 1.2.dp.toPx() else 0.7.dp.toPx()
                        )
                    }
                }
                for (lonTick in -150..180 step 30) {
                    for (shift in listOf(-360.0, 0.0, 360.0)) {
                        val x = lonToX(lonTick.toDouble(), shift)
                        if (x in -20f..(w + 20f)) {
                            drawLine(
                                color = if (lonTick == 0) accentGridColor else subtleGridColor,
                                start = Offset(x, 0f),
                                end = Offset(x, h),
                                strokeWidth = if (lonTick == 0) 1.2.dp.toPx() else 0.7.dp.toPx()
                            )
                            if (lonTick % 60 == 0 && h > 200f) {
                                val label = when {
                                    lonTick == 0 -> "0°"
                                    lonTick == 180 || lonTick == -180 -> "180°"
                                    lonTick > 0 -> "${lonTick}°E"
                                    else -> "${abs(lonTick)}°W"
                                }
                                drawBoundedLabel(
                                    text = label,
                                    topLeft = Offset(x + 4.dp.toPx(), h - 22.dp.toPx()),
                                    style = gridLabelStyle
                                )
                            }
                        }
                    }
                }

                // 3. Draw Clean Landmass Atlas (3-tile wrapped for seamless turning)
                drawContinentalOutlines(w, h, camLon, camLat, camZoom)

                // 4. Render Planetary Lines across wrapped horizontal tiles
                val worldShifts = if (camZoom < 1.3f) listOf(-360.0, 0.0, 360.0) else listOf(0.0)
                if (showNatalLines) {
                    for (line in allLines) {
                        val pAlpha = getPlanetAlpha(line.planet)
                        if (pAlpha <= 0.01f) continue

                        val isFocused = selectedPlanetFilter == line.planet
                        val baseColor = Color(line.planet.colorHex)
                        val effectiveAlpha = if (selectedPlanetFilter == null) {
                            0.72f * pAlpha
                        } else {
                            (0.94f * pAlpha).coerceIn(0f, 1f)
                        }

                        val lineColor = baseColor.copy(alpha = effectiveAlpha)
                        val strokeW = if (isFocused) 3.2.dp.toPx() else 1.8.dp.toPx()

                        for (shift in worldShifts) {
                            when (line.angle) {
                                AngleType.MC, AngleType.IC -> {
                                    val canvasX = lonToX(line.longitudeAtEquator, shift)
                                    if (canvasX in -40f..(w + 40f)) {
                                        if (isFocused && focusGlow > 0.05f) {
                                            drawLine(
                                                color = baseColor.copy(alpha = 0.28f * focusGlow * pulseBreathing),
                                                start = Offset(canvasX, 0f),
                                                end = Offset(canvasX, h),
                                                strokeWidth = 8.dp.toPx() * pulseBreathing,
                                                cap = StrokeCap.Round
                                            )
                                        }
                                        drawLine(
                                            color = lineColor,
                                            start = Offset(canvasX, 0f),
                                            end = Offset(canvasX, h),
                                            strokeWidth = strokeW,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                                AngleType.AC, AngleType.DC -> {
                                    val path = Path()
                                    var prevX: Float? = null
                                    for (latDeg in -80..80 step 4) {
                                        val lat = latDeg.toDouble()
                                        val targetLon = if (line.angle == AngleType.AC) {
                                            AstrocartographyEngine.normalizeLongitude(line.longitudeAtEquator + 35.0 * sin(Math.toRadians(lat)))
                                        } else {
                                            AstrocartographyEngine.normalizeLongitude(line.longitudeAtEquator - 35.0 * sin(Math.toRadians(lat)))
                                        }

                                        val cx = lonToX(targetLon, shift)
                                        val cy = latToY(lat)

                                        if (prevX == null || abs(cx - prevX) > w * 0.45f * camZoom) {
                                            path.moveTo(cx, cy)
                                        } else {
                                            path.lineTo(cx, cy)
                                        }
                                        prevX = cx
                                    }

                                    if (isFocused && focusGlow > 0.05f) {
                                        drawPath(
                                            path = path,
                                            color = baseColor.copy(alpha = 0.26f * focusGlow * pulseBreathing),
                                            style = Stroke(
                                                width = 8.dp.toPx() * pulseBreathing,
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                        )
                                    }

                                    drawPath(
                                        path = path,
                                        color = lineColor,
                                        style = Stroke(
                                            width = strokeW,
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 4b. Render Cyclocartography Animated Transit Lines (Dashed glowing transiting lines)
                if (showCyclocartography) {
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    for (tLine in cycloSnapshot.transitLines) {
                        val pAlpha = getPlanetAlpha(tLine.planet)
                        if (pAlpha <= 0.01f) continue
                        val tColor = Color(tLine.planet.colorHex).copy(alpha = 0.88f * pAlpha)

                        for (shift in worldShifts) {
                            when (tLine.angle) {
                                AngleType.MC, AngleType.IC -> {
                                    val cx = lonToX(tLine.longitudeAtEquator, shift)
                                    if (cx in -40f..(w + 40f)) {
                                        drawLine(
                                            color = tColor,
                                            start = Offset(cx, 0f),
                                            end = Offset(cx, h),
                                            strokeWidth = 2.2.dp.toPx(),
                                            pathEffect = dashEffect
                                        )
                                    }
                                }
                                AngleType.AC, AngleType.DC -> {
                                    val path = Path()
                                    var prevX: Float? = null
                                    for (latDeg in -76..76 step 6) {
                                        val lat = latDeg.toDouble()
                                        val targetLon = if (tLine.angle == AngleType.AC) {
                                            AstrocartographyEngine.normalizeLongitude(tLine.longitudeAtEquator + 35.0 * sin(Math.toRadians(lat)))
                                        } else {
                                            AstrocartographyEngine.normalizeLongitude(tLine.longitudeAtEquator - 35.0 * sin(Math.toRadians(lat)))
                                        }
                                        val cx = lonToX(targetLon, shift)
                                        val cy = latToY(lat)
                                        if (prevX == null || abs(cx - prevX) > w * 0.45f * camZoom) {
                                            path.moveTo(cx, cy)
                                        } else {
                                            path.lineTo(cx, cy)
                                        }
                                        prevX = cx
                                    }
                                    drawPath(
                                        path = path,
                                        color = tColor,
                                        style = Stroke(width = 1.9.dp.toPx(), pathEffect = dashEffect)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4c. Render Local Space Great-Circle Compass Azimuth Rays
                if (showLocalSpace && localSpaceRays.isNotEmpty()) {
                    val ax = lonToX(localSpaceAnchorLon, 0.0)
                    val ay = latToY(localSpaceAnchorLat)
                    drawCircle(
                        color = RoseVenus.copy(alpha = 0.35f),
                        radius = 22.dp.toPx(),
                        center = Offset(ax, ay),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    for (ray in localSpaceRays) {
                        val pAlpha = getPlanetAlpha(ray.planet)
                        if (pAlpha <= 0.01f) continue
                        val rayColor = Color(ray.planet.colorHex).copy(alpha = 0.78f * pAlpha)
                        val rayPath = Path()
                        var prevX: Float? = null
                        for ((pLat, pLon) in ray.points) {
                            val rx = lonToX(pLon, 0.0)
                            val ry = latToY(pLat)
                            if (prevX == null || abs(rx - prevX) > w * 0.45f * camZoom) {
                                rayPath.moveTo(rx, ry)
                            } else {
                                rayPath.lineTo(rx, ry)
                            }
                            prevX = rx
                        }
                        drawPath(
                            path = rayPath,
                            color = rayColor,
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                        )
                        // Bearing badge mid-ray
                        val midPt = ray.points.getOrNull(ray.points.size / 3)
                        if (midPt != null && w > 80f && h > 60f) {
                            val mx = lonToX(midPt.second, 0.0)
                            val my = latToY(midPt.first)
                            if (mx in 10f..(w - 50f) && my in 10f..(h - 30f)) {
                                drawBoundedLabel(
                                    text = "${ray.planet.symbol}${ray.compassDirection}",
                                    topLeft = Offset(mx, my),
                                    style = TextStyle(color = Color(ray.planet.colorHex), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }

                // 4d. Render Geodetic World Grid Lines (0° Aries = Greenwich 0° Lon)
                if (showGeodetic && geodeticLines.isNotEmpty()) {
                    val geoDash = PathEffect.dashPathEffect(floatArrayOf(5f, 8f), 0f)
                    for (gLine in geodeticLines) {
                        val pAlpha = getPlanetAlpha(gLine.planet)
                        if (pAlpha <= 0.01f) continue
                        val gColor = MysticViolet.copy(alpha = 0.85f * pAlpha)
                        for (shift in worldShifts) {
                            val gx = lonToX(gLine.geodeticMcLon, shift)
                            if (gx in -30f..(w + 30f)) {
                                drawLine(
                                    color = gColor,
                                    start = Offset(gx, 0f),
                                    end = Offset(gx, h),
                                    strokeWidth = 1.6.dp.toPx(),
                                    pathEffect = geoDash
                                )
                                if (shift == 0.0 && h > 160f && gx in 0f..(w - 40f)) {
                                    drawBoundedLabel(
                                        text = "GEO ${gLine.planet.symbol}",
                                        topLeft = Offset(gx + 3.dp.toPx(), 16.dp.toPx()),
                                        style = TextStyle(color = MysticViolet, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Render Planetary Line Crossing Intensity Heatmap Layer
                if (showHeatmapLayer) {
                    for (crossing in crossingPoints) {
                        for (shift in worldShifts) {
                            val crossX = lonToX(crossing.longitude, shift)
                            val crossY = latToY(crossing.latitude)
                            if (crossX in -80f..(w + 80f) && crossY in -80f..(h + 80f)) {
                                val heatColor = when (crossing.primaryCategory) {
                                    "Career" -> Color(0xFFF59E0B)
                                    "Love" -> Color(0xFFEC4899)
                                    "Sanctuary" -> Color(0xFF38BDF8)
                                    "Spiritual" -> Color(0xFFA855F7)
                                    else -> Color(0xFF10B981)
                                }

                                drawCircle(
                                    color = heatColor.copy(alpha = 0.14f * crossing.intensity * pulseBreathing),
                                    radius = 24.dp.toPx() * camZoom.coerceIn(0.9f, 1.8f),
                                    center = Offset(crossX, crossY)
                                )
                                drawCircle(
                                    color = heatColor.copy(alpha = 0.28f * crossing.intensity),
                                    radius = 12.dp.toPx() * camZoom.coerceIn(0.9f, 1.8f),
                                    center = Offset(crossX, crossY)
                                )
                                drawCircle(
                                    color = GoldLight.copy(alpha = 0.7f * crossing.intensity),
                                    radius = 3.5.dp.toPx() * camZoom.coerceIn(0.9f, 1.8f),
                                    center = Offset(crossX, crossY)
                                )
                            }
                        }
                    }
                }

                // 6. Render Major Cities + Small Towns & Suburbs Markers + Labels
                val renderLocations = if (showTownsAndSuburbs) AstrocartographyEngine.allLocations else AstrocartographyEngine.popularCities
                val townLabelStyle = TextStyle(color = EmeraldEarth.copy(alpha = 0.92f), fontSize = 9.sp, fontWeight = FontWeight.Medium)
                val suburbLabelStyle = TextStyle(color = AzureMercury.copy(alpha = 0.90f), fontSize = 8.sp, fontWeight = FontWeight.Normal)

                for (city in renderLocations) {
                    val isAuspicious = city.name in auspiciousCityNames
                    val isSelected = selectedLocation?.name == city.name
                    val showMarkerByZoom = when (city.tier) {
                        SettlementTier.MAJOR_CITY -> true
                        SettlementTier.SMALL_TOWN -> showTownsAndSuburbs || camZoom >= 1.25f
                        SettlementTier.SUBURB -> showTownsAndSuburbs && camZoom >= 1.25f || camZoom >= 1.75f
                    }
                    if (!showMarkerByZoom && !isSelected) continue

                    for (shift in worldShifts) {
                        val cx = lonToX(city.longitude, shift)
                        val cy = latToY(city.latitude)
                        if (cx in -40f..(w + 40f) && cy in -40f..(h + 40f)) {
                            if (isAuspicious && !isSelected) {
                                drawCircle(
                                    color = EmeraldEarth.copy(alpha = 0.25f * pulseBreathing),
                                    radius = 11.dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                            }
                            val markerColor = when {
                                isAuspicious -> EmeraldEarth
                                city.tier == SettlementTier.MAJOR_CITY -> GoldLight.copy(alpha = 0.80f)
                                city.tier == SettlementTier.SMALL_TOWN -> EmeraldEarth.copy(alpha = 0.78f)
                                else -> AzureMercury.copy(alpha = 0.75f)
                            }
                            val markerRadius = when {
                                isAuspicious -> 4.2.dp.toPx()
                                city.tier == SettlementTier.MAJOR_CITY -> 2.9.dp.toPx()
                                city.tier == SettlementTier.SMALL_TOWN -> 2.1.dp.toPx()
                                else -> 1.7.dp.toPx()
                            }
                            drawCircle(
                                color = markerColor,
                                radius = markerRadius,
                                center = Offset(cx, cy)
                            )

                            val shouldDrawLabel = !isSelected && shift == 0.0 && when (city.tier) {
                                SettlementTier.MAJOR_CITY -> camZoom >= 1.38f || isAuspicious
                                SettlementTier.SMALL_TOWN -> camZoom >= 1.50f || (showTownsAndSuburbs && camZoom >= 1.15f)
                                SettlementTier.SUBURB -> camZoom >= 1.95f
                            }
                            if (shouldDrawLabel) {
                                val styleToUse = when {
                                    isAuspicious -> auspiciousLabelStyle
                                    city.tier == SettlementTier.SMALL_TOWN -> townLabelStyle
                                    city.tier == SettlementTier.SUBURB -> suburbLabelStyle
                                    else -> labelStyle
                                }
                                val layout = textMeasurer.measure(
                                    text = if (isAuspicious) "★ ${city.name}" else city.name,
                                    style = styleToUse
                                )
                                val labelX = cx + 6.dp.toPx()
                                val labelY = cy - layout.size.height / 2f
                                if (labelX >= 0f && labelX < w - 8f && labelY >= 0f && labelY < h - 8f) {
                                    drawText(
                                        textLayoutResult = layout,
                                        topLeft = Offset(labelX, labelY)
                                    )
                                }
                            }
                        }
                    }
                }

                // 7. Render Active Selected Target Pin with Compass Reticle + Pulsing Radar Ring
                val pinX = lonToX(customPinLon, 0.0)
                val pinY = latToY(customPinLat)

                drawCircle(
                    color = GoldPrimary.copy(alpha = pinRadarAlpha),
                    radius = pinRadarRadius.dp.toPx(),
                    center = Offset(pinX, pinY)
                )
                drawCircle(
                    color = GoldPrimary.copy(alpha = 0.65f),
                    radius = 15.dp.toPx(),
                    center = Offset(pinX, pinY),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                // Compass Crosshair Ticks
                val tickInner = 11.dp.toPx()
                val tickOuter = 20.dp.toPx()
                drawLine(GoldPrimary, Offset(pinX - tickOuter, pinY), Offset(pinX - tickInner, pinY), strokeWidth = 1.5.dp.toPx())
                drawLine(GoldPrimary, Offset(pinX + tickInner, pinY), Offset(pinX + tickOuter, pinY), strokeWidth = 1.5.dp.toPx())
                drawLine(GoldPrimary, Offset(pinX, pinY - tickOuter), Offset(pinX, pinY - tickInner), strokeWidth = 1.5.dp.toPx())
                drawLine(GoldPrimary, Offset(pinX, pinY + tickInner), Offset(pinX, pinY + tickOuter), strokeWidth = 1.5.dp.toPx())

                drawCircle(
                    color = GoldPrimary.copy(alpha = 0.35f),
                    radius = 10.dp.toPx(),
                    center = Offset(pinX, pinY)
                )
                drawCircle(
                    color = GoldPrimary,
                    radius = 5.dp.toPx(),
                    center = Offset(pinX, pinY)
                )
                val activeLabel = textMeasurer.measure(
                    text = currentReading.locationName,
                    style = TextStyle(color = GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
                val desiredPinLabelX = if (pinX + 18.dp.toPx() + activeLabel.size.width > w - 8f) {
                    (pinX - 18.dp.toPx() - activeLabel.size.width).coerceAtLeast(4f)
                } else {
                    (pinX + 18.dp.toPx()).coerceIn(0f, (w - 8f).coerceAtLeast(0f))
                }
                val desiredPinLabelY = (pinY - activeLabel.size.height / 2f).coerceIn(0f, (h - activeLabel.size.height - 4f).coerceAtLeast(0f))
                if (w > 40f && h > 40f && pinX in -30f..(w + 30f) && pinY in -30f..(h + 30f)) {
                    drawText(
                        textLayoutResult = activeLabel,
                        topLeft = Offset(desiredPinLabelX, desiredPinLabelY)
                    )
                }
            }

            // Floating Controls: Zoom reset, Heatmap Toggles, and Interactive Legend
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(
                        top = if (showHeatmapLayer) 64.dp else 12.dp,
                        end = 12.dp,
                        bottom = 148.dp
                    )
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                // Zoom & Compass Recenter Button
                SmallFloatingActionButton(
                    onClick = {
                        turnMapTo(
                            targetLat = customPinLat,
                            targetLon = customPinLon,
                            cityMatch = selectedLocation,
                            desiredZoom = 1.18f,
                            openReadingAfterTurn = false
                        )
                    },
                    containerColor = CosmicDarkSurfaceVariant,
                    contentColor = TextWhite
                ) {
                    Icon(Icons.Filled.ZoomOutMap, contentDescription = "Recenter & Reset Zoom")
                }

                // Phone GPS Current Location FAB
                SmallFloatingActionButton(
                    onClick = { gpsRequester.requestGps() },
                    containerColor = EmeraldEarth.copy(alpha = 0.22f),
                    contentColor = EmeraldEarth,
                    modifier = Modifier.testTag("map_gps_fab")
                ) {
                    if (gpsRequester.isLocating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = EmeraldEarth
                        )
                    } else {
                        Icon(Icons.Filled.MyLocation, contentDescription = "Use Phone GPS Coordinates")
                    }
                }

                // Heatmap Crossing Layer Toggle Button
                SmallFloatingActionButton(
                    onClick = { showHeatmapLayer = !showHeatmapLayer },
                    containerColor = if (showHeatmapLayer) GoldPrimary else CosmicDarkSurfaceVariant,
                    contentColor = if (showHeatmapLayer) CosmicDarkBackground else TextWhite,
                    modifier = Modifier.testTag("toggle_heatmap_fab")
                ) {
                    Icon(Icons.Filled.LocalFireDepartment, contentDescription = "Toggle Crossing Heatmap")
                }

                // Transport to Place of Interest Button
                SmallFloatingActionButton(
                    onClick = { showTransportSheet = true },
                    containerColor = GoldPrimary,
                    contentColor = CosmicDarkBackground,
                    modifier = Modifier.testTag("transport_to_place_fab")
                ) {
                    Icon(Icons.Filled.FlightTakeoff, contentDescription = "Transport to Place of Interest")
                }

                // Interactive Floating Legend Toggle Button
                Box {
                    SmallFloatingActionButton(
                        onClick = { showFloatingLegend = !showFloatingLegend },
                        containerColor = if (showFloatingLegend) MysticViolet else CosmicDarkSurfaceVariant,
                        contentColor = if (showFloatingLegend) Color.White else TextWhite,
                        modifier = Modifier.testTag("toggle_legend_fab")
                    ) {
                        Icon(Icons.Filled.Layers, contentDescription = "Toggle Clickable Planetary Legend")
                    }
                    if (visiblePlanets.size < PlanetType.entries.size) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${visiblePlanets.size}",
                                color = CosmicDarkBackground,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Interactive Clickable Floating Astrocartography Legend Card
            AnimatedVisibility(
                visible = showFloatingLegend,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(200)) + shrinkVertically(tween(200)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(
                        start = 12.dp,
                        top = if (showHeatmapLayer) 64.dp else 12.dp,
                        end = 68.dp,
                        bottom = 148.dp
                    )
                    .widthIn(max = 340.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface.copy(alpha = 0.96f)),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("floating_astro_legend_card")
                ) {
                    Column(
                        modifier = Modifier
                            .padding(14.dp)
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Explore, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("Planetary Line Legend", color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${visiblePlanets.size}/10 lines visible • Tap to toggle",
                                        color = GoldLight,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showFloatingLegend = false },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("close_legend_button")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close legend", tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Quick Preset Visibility Controls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = visiblePlanets.size == PlanetType.entries.size && selectedPlanetFilter == null,
                                onClick = {
                                    selectedPlanetFilter = null
                                    visiblePlanets = PlanetType.entries.toSet()
                                },
                                label = { Text("Show All", fontSize = 11.sp) },
                                modifier = Modifier.testTag("legend_show_all_button")
                            )
                            FilterChip(
                                selected = visiblePlanets.isEmpty(),
                                onClick = {
                                    selectedPlanetFilter = null
                                    visiblePlanets = emptySet()
                                },
                                label = { Text("Hide All", fontSize = 11.sp) },
                                modifier = Modifier.testTag("legend_hide_all_button")
                            )
                            val loveLuckSet = setOf(PlanetType.SUN, PlanetType.MOON, PlanetType.VENUS, PlanetType.JUPITER)
                            FilterChip(
                                selected = visiblePlanets == loveLuckSet && selectedPlanetFilter == null,
                                onClick = {
                                    selectedPlanetFilter = null
                                    visiblePlanets = loveLuckSet
                                },
                                label = { Text("Love & Luck", fontSize = 11.sp) },
                                modifier = Modifier.testTag("legend_love_luck_button")
                            )
                            val careerDriveSet = setOf(PlanetType.SUN, PlanetType.MARS, PlanetType.JUPITER, PlanetType.SATURN)
                            FilterChip(
                                selected = visiblePlanets == careerDriveSet && selectedPlanetFilter == null,
                                onClick = {
                                    selectedPlanetFilter = null
                                    visiblePlanets = careerDriveSet
                                },
                                label = { Text("Career", fontSize = 11.sp) },
                                modifier = Modifier.testTag("legend_career_button")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("TAP A PLANET TO SHOW / HIDE ITS LINES", color = GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))

                        PlanetType.entries.forEach { planet ->
                            val isLineVisible = planet in visiblePlanets && (selectedPlanetFilter == null || selectedPlanetFilter == planet)
                            val planetColor = Color(planet.colorHex)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(vertical = 2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isLineVisible) planetColor.copy(alpha = 0.12f)
                                        else CosmicDarkSurfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .clickable {
                                        if (selectedPlanetFilter != null) {
                                            val currentActive = selectedPlanetFilter!!
                                            selectedPlanetFilter = null
                                            visiblePlanets = if (planet == currentActive) {
                                                visiblePlanets - planet
                                            } else {
                                                visiblePlanets + planet
                                            }
                                        } else {
                                            visiblePlanets = if (planet in visiblePlanets) {
                                                visiblePlanets - planet
                                            } else {
                                                visiblePlanets + planet
                                            }
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("legend_toggle_${planet.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (isLineVisible) planetColor else TextMuted.copy(alpha = 0.3f))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = planet.symbol,
                                    color = if (isLineVisible) planetColor else TextMuted.copy(alpha = 0.45f),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = planet.displayName,
                                        color = if (isLineVisible) TextWhite else TextMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = planet.keywords,
                                        color = TextMuted.copy(alpha = if (isLineVisible) 0.9f else 0.5f),
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = if (isLineVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = if (isLineVisible) "Hide ${planet.displayName} lines" else "Show ${planet.displayName} lines",
                                    tint = if (isLineVisible) planetColor else TextMuted.copy(alpha = 0.55f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("FOUR SACRED ANGLES", color = GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        LegendAngleItem("MC (Midheaven)", "Career culmination, fame, ambition, public standing", GoldPrimary)
                        LegendAngleItem("IC (Imum Coeli)", "Home sanctuary, roots, family intimacy, inner peace", AzureMercury)
                        LegendAngleItem("AC (Ascendant)", "Vital identity, self-discovery, energetic presence", EmeraldEarth)
                        LegendAngleItem("DC (Descendant)", "Love, marriage, attracting soulmates, business partners", RoseVenus)
                    }
                }
            }

            // Heatmap Goal Filter Floating Bar (when heatmap layer is active)
            AnimatedVisibility(
                visible = showHeatmapLayer,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            ) {
                Surface(
                    color = CosmicDarkSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, CosmicBorder),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        HeatmapGoal.entries.forEach { goal ->
                            val isSelected = selectedHeatmapGoal == goal
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedHeatmapGoal = goal },
                                label = { Text(goal.label, fontSize = 11.sp, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(goal.colorHex),
                                    selectedLabelColor = Color.Black
                                ),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }
                }
            }

            // Floating Quick Info Pill + Cyclocartography Playback + Today's Auspicious Hubs Strip at Bottom
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CyclocartographyPlaybackHud(
                    visible = showCyclocartography,
                    snapshot = cycloSnapshot,
                    dayOffset = cycloDayOffset,
                    isPlaying = isCycloPlaying,
                    speedDaysPerSec = cycloSpeedDaysPerSec,
                    onTogglePlay = { isCycloPlaying = !isCycloPlaying },
                    onCycleSpeed = {
                        cycloSpeedDaysPerSec = when (cycloSpeedDaysPerSec.toInt()) {
                            12 -> 30.0
                            30 -> 60.0
                            else -> 12.0
                        }
                    },
                    onScrubDayOffset = {
                        isCycloPlaying = false
                        cycloDayOffset = it
                    },
                    onResetToday = {
                        isCycloPlaying = false
                        cycloDayOffset = 0.0
                    }
                )

                // Compact "Today's Transits & Auspicious Cities" quick-turn strip
                Surface(
                    color = CosmicDarkSurface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_transits_quick_bar")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAuspiciousDates(currentReading) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Filled.NotificationsActive,
                                    contentDescription = "Today's Transits",
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = dailyBriefing.topAspect?.let { asp ->
                                        "Today: ${asp.transitingPlanet.symbol} ${asp.transitingPlanet.displayName} ${asp.aspect.displayName} Natal ${asp.natalPlanet.displayName}"
                                    } ?: "Today's Auspicious Cities (${dailyBriefing.dateLabel})",
                                    color = GoldLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Transits ›",
                                color = EmeraldEarth,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            dailyBriefing.topCities.take(3).forEachIndexed { idx, entry ->
                                val isSelectedCity = selectedLocation?.name == entry.city.name
                                FilterChip(
                                    selected = isSelectedCity,
                                    onClick = {
                                        turnMapTo(
                                            targetLat = entry.city.latitude,
                                            targetLon = entry.city.longitude,
                                            cityMatch = entry.city,
                                            desiredZoom = 1.68f,
                                            openReadingAfterTurn = false
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "#${idx + 1} ${entry.city.name} ${entry.dailyScore}%",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldEarth,
                                        selectedLabelColor = CosmicDarkBackground
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("map_auspicious_chip_${entry.city.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Floating Quick Info Pill for Selected / Tapped Location
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface.copy(alpha = 0.96f)),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showReadingSheet = true }
                        .testTag("location_quick_card")
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stackActions = maxWidth < 340.dp
                        if (stackActions) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(GoldPrimary.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${currentReading.overallResonanceScore}",
                                            color = GoldPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currentReading.locationName,
                                            color = TextWhite,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = currentReading.dominantLines.firstOrNull()?.line?.label ?: "Open Cosmic Sky",
                                            color = MysticViolet,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onOpenLocationProfile(currentReading) },
                                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("quick_card_profile_button")
                                    ) {
                                        Text("Profile", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                                    }

                                    Button(
                                        onClick = { showReadingSheet = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GoldPrimary,
                                            contentColor = CosmicDarkBackground
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text("Reading", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(GoldPrimary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${currentReading.overallResonanceScore}",
                                        color = GoldPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentReading.locationName,
                                        color = TextWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = currentReading.dominantLines.firstOrNull()?.line?.label ?: "Open Cosmic Sky",
                                        color = MysticViolet,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OutlinedButton(
                                        onClick = { onOpenLocationProfile(currentReading) },
                                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("quick_card_profile_button")
                                    ) {
                                        Text("Profile", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }

                                    Button(
                                        onClick = { showReadingSheet = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = GoldPrimary,
                                            contentColor = CosmicDarkBackground
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text("Reading", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Detailed Reading Modal Bottom Sheet
    if (showReadingSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReadingSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CosmicDarkSurface,
            scrimColor = Color.Black.copy(alpha = 0.6f)
        ) {
            DetailedReadingSheetContent(
                reading = currentReading,
                userLists = userLists,
                onSave = { selectedListIds, notes ->
                    onSaveInquiry(
                        currentReading.locationName,
                        customPinLat,
                        customPinLon,
                        selectedListIds,
                        currentReading,
                        notes
                    )
                    showReadingSheet = false
                },
                onAskAi = {
                    showReadingSheet = false
                    onNavigateToAiWithLocation(
                        currentReading.locationName,
                        customPinLat,
                        customPinLon,
                        currentReading.dominantLines.firstOrNull()?.line?.label ?: "Planetary Lines"
                    )
                },
                onOpenMoodBoard = {
                    showReadingSheet = false
                    showMoodBoardSheet = true
                },
                onOpenTimeline = {
                    showReadingSheet = false
                    showTimelineSheet = true
                },
                onOpenChartOverlay = {
                    showReadingSheet = false
                    val city = selectedLocation ?: CityLocation(
                        name = currentReading.locationName,
                        country = "Destination",
                        latitude = customPinLat,
                        longitude = customPinLon,
                        environmentType = "Shores",
                        description = "Location reading destination"
                    )
                    onOpenChartOverlay(city)
                },
                onOpenLocationProfile = {
                    showReadingSheet = false
                    onOpenLocationProfile(currentReading)
                },
                onOpenFriendCompatibility = {
                    showReadingSheet = false
                    onOpenFriendCompatibility(currentReading)
                },
                onOpenAuspiciousDates = {
                    showReadingSheet = false
                    onOpenAuspiciousDates(currentReading)
                }
            )
        }
    }

    // Location Transit Timeline Sheet
    if (showTimelineSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTimelineSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CosmicDarkSurface,
            scrimColor = Color.Black.copy(alpha = 0.6f)
        ) {
            LocationTransitTimelineSheet(
                reading = currentReading,
                onDismiss = { showTimelineSheet = false }
            )
        }
    }

    // Location Cosmic Mood Board & Social Field Sheet
    if (showMoodBoardSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoodBoardSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CosmicDarkSurface,
            scrimColor = Color.Black.copy(alpha = 0.6f)
        ) {
            LocationMoodBoardSheet(
                reading = currentReading,
                userProfile = userProfile,
                onConsultAiSocial = { prompt ->
                    showMoodBoardSheet = false
                    onNavigateToAiWithLocation(
                        currentReading.locationName,
                        customPinLat,
                        customPinLon,
                        prompt
                    )
                },
                onDismiss = { showMoodBoardSheet = false }
            )
        }
    }

    // Transport to Place of Interest Sheet Modal
    if (showTransportSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTransportSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CosmicDarkSurface,
            scrimColor = Color.Black.copy(alpha = 0.6f)
        ) {
            TransportToPlaceSheet(
                onSelectCity = { city ->
                    showTransportSheet = false
                    turnMapTo(
                        targetLat = city.latitude,
                        targetLon = city.longitude,
                        cityMatch = city,
                        desiredZoom = 1.65f,
                        openReadingAfterTurn = true
                    )
                },
                onUsePhoneGps = {
                    showTransportSheet = false
                    gpsRequester.requestGps()
                },
                onDismiss = { showTransportSheet = false }
            )
        }
    }
}

/**
 * Draws clean, seam-free vector landmasses & coastlines across 3 horizontal world tiles
 * so turning the globe clockwise/counter-clockwise never tears polygons at the anti-meridian.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawContinentalOutlines(
    w: Float,
    h: Float,
    camLon: Double,
    camLat: Double,
    camZoom: Float
) {
    val landColor = Color(0xFF17223B).copy(alpha = 0.88f)
    val coastStrokeColor = Color(0xFF475569).copy(alpha = 0.65f)
    val coastStrokeWidth = 1.1.dp.toPx()
    val shifts = if (camZoom < 1.35f) listOf(-360.0, 0.0, 360.0) else listOf(0.0)

    fun relCenter(centerLon: Double): Double = (((centerLon - camLon) % 360.0 + 540.0) % 360.0) - 180.0

    fun drawLandPolygon(coords: List<Pair<Double, Double>>) {
        if (coords.size < 3) return
        val anchorLon = coords.map { it.first }.average()
        val baseRel = relCenter(anchorLon)

        for (shift in shifts) {
            val shiftedAnchor = baseRel + shift
            if (shiftedAnchor < -270.0 || shiftedAnchor > 270.0) continue

            val path = Path()
            coords.forEachIndexed { idx, (ptLon, ptLat) ->
                val x = w / 2f + ((shiftedAnchor + (ptLon - anchorLon)) / 360.0).toFloat() * w * camZoom
                val y = h / 2f + ((camLat - ptLat) / 180.0).toFloat() * h * camZoom
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = landColor)
            drawPath(
                path = path,
                color = coastStrokeColor,
                style = Stroke(width = coastStrokeWidth, join = StrokeJoin.Round)
            )
        }
    }

    // North America & Central America
    drawLandPolygon(
        listOf(
            -166.0 to 65.0, -142.0 to 70.0, -96.0 to 71.0, -78.0 to 62.0, -64.0 to 58.0,
            -55.0 to 48.0, -67.0 to 44.0, -75.0 to 35.0, -81.0 to 25.0, -84.0 to 30.0,
            -90.0 to 29.0, -97.0 to 26.0, -90.0 to 21.0, -83.0 to 10.0, -79.0 to 9.0,
            -92.0 to 15.0, -105.0 to 20.0, -112.0 to 28.0, -122.0 to 38.0,
            -125.0 to 49.0, -138.0 to 58.0, -161.0 to 56.0
        )
    )
    // Greenland
    drawLandPolygon(
        listOf(-55.0 to 60.0, -43.0 to 60.0, -20.0 to 72.0, -24.0 to 82.0, -56.0 to 81.0, -68.0 to 76.0)
    )
    // South America
    drawLandPolygon(
        listOf(
            -78.0 to 9.0, -62.0 to 10.0, -49.0 to 0.0, -35.0 to -6.0, -39.0 to -18.0,
            -48.0 to -28.0, -57.0 to -38.0, -67.0 to -54.0, -74.0 to -52.0,
            -72.0 to -35.0, -71.0 to -18.0, -81.0 to -5.0
        )
    )
    // United Kingdom & Ireland
    drawLandPolygon(
        listOf(-10.0 to 52.0, -6.0 to 55.0, -3.0 to 58.5, 1.5 to 52.5, -5.0 to 50.0)
    )
    // Europe, Middle East & Asia (Refined Coastline)
    drawLandPolygon(
        listOf(
            -9.5 to 37.0, -9.0 to 43.0, -2.0 to 44.0, -4.0 to 48.0, 4.0 to 53.0,
            10.0 to 58.0, 5.0 to 61.0, 20.0 to 70.0, 45.0 to 68.0, 75.0 to 73.0,
            110.0 to 74.0, 145.0 to 71.0, 175.0 to 66.0, 162.0 to 56.0, 142.0 to 52.0,
            132.0 to 42.0, 128.0 to 35.0, 122.0 to 38.0, 121.0 to 30.0, 114.0 to 22.0,
            106.0 to 20.0, 108.0 to 12.0, 103.0 to 2.0, 99.0 to 10.0, 96.0 to 16.0,
            88.0 to 22.0, 80.0 to 13.0, 77.0 to 8.0, 72.0 to 20.0, 62.0 to 25.0,
            55.0 to 25.0, 59.0 to 22.0, 45.0 to 13.0, 35.0 to 28.0, 32.0 to 32.0,
            35.0 to 37.0, 26.0 to 41.0, 22.0 to 37.0, 16.0 to 38.0, 12.0 to 44.0,
            5.0 to 43.0, -2.0 to 37.0
        )
    )
    // Africa
    drawLandPolygon(
        listOf(
            -6.0 to 35.5, 10.0 to 37.0, 32.0 to 31.5, 43.0 to 12.0, 51.0 to 12.0,
            41.0 to -2.0, 35.0 to -20.0, 28.0 to -33.0, 18.4 to -34.4,
            14.0 to -22.0, 9.0 to 4.0, -8.0 to 5.0, -17.5 to 14.5, -13.0 to 28.0
        )
    )
    // Madagascar
    drawLandPolygon(
        listOf(44.0 to -25.0, 47.0 to -25.0, 50.0 to -12.0, 46.0 to -16.0)
    )
    // Japan Archipelago
    drawLandPolygon(
        listOf(130.0 to 31.5, 136.0 to 34.0, 141.0 to 38.0, 145.0 to 44.0, 140.0 to 41.0, 135.0 to 36.0)
    )
    // Indonesia / Maritime SE Asia
    drawLandPolygon(
        listOf(96.0 to 5.0, 106.0 to -6.0, 118.0 to -8.0, 116.0 to 4.0, 104.0 to -1.0)
    )
    // Australia
    drawLandPolygon(
        listOf(
            114.0 to -22.0, 129.0 to -14.0, 137.0 to -12.0, 143.0 to -11.0,
            153.5 to -27.0, 150.0 to -37.5, 138.0 to -35.5, 128.0 to -32.0, 115.0 to -34.0
        )
    )
    // New Zealand
    drawLandPolygon(
        listOf(167.0 to -46.0, 173.0 to -41.0, 178.0 to -37.5, 174.0 to -35.0, 171.0 to -42.0)
    )
}

@Composable
fun DetailedReadingSheetContent(
    reading: LocationReading,
    userLists: List<UserList>,
    onSave: (selectedListIds: List<String>, notes: String) -> Unit,
    onAskAi: () -> Unit,
    onOpenMoodBoard: () -> Unit = {},
    onOpenTimeline: () -> Unit = {},
    onOpenChartOverlay: () -> Unit = {},
    onOpenLocationProfile: () -> Unit = {},
    onOpenFriendCompatibility: () -> Unit = {},
    onOpenAuspiciousDates: () -> Unit = {}
) {
    val selectedListIds = remember { mutableStateListOf<String>() }
    var notesText by remember { mutableStateOf("") }
    var isSavedConfirmation by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reading.locationName,
                        color = TextWhite,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${"%.3f".format(reading.latitude)}°, ${"%.3f".format(reading.longitude)}°",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(GoldPrimary.copy(alpha = 0.2f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${reading.overallResonanceScore}/100",
                        color = GoldPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Summary Banner
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "THE REAL VIBE",
                        color = GoldPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = reading.readingSummary,
                        color = TextWhite,
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    )
                }
            }
        }

        // Thematic Scores Row
        item {
            Text(
                text = "Resonance by Life Domain",
                color = GoldLight,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DomainScoreCard("Career", reading.careerScore, Icons.Filled.Work, GoldPrimary, Modifier.weight(1f))
                DomainScoreCard("Love", reading.loveScore, Icons.Filled.Favorite, RoseVenus, Modifier.weight(1f))
                DomainScoreCard("Home", reading.relocationScore, Icons.Filled.Home, AzureMercury, Modifier.weight(1f))
                DomainScoreCard("Travel", reading.travelScore, Icons.Filled.FlightTakeoff, MysticViolet, Modifier.weight(1f))
                DomainScoreCard("Spirit", reading.spiritualScore, Icons.Filled.SelfImprovement, EmeraldEarth, Modifier.weight(1f))
            }
        }

        // Dominant Planetary Lines
        item {
            Text(
                text = "Closest Planet Lines",
                color = GoldLight,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reading.dominantLines.forEach { inf ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = inf.line.planet.symbol,
                                color = Color(inf.line.planet.colorHex),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = inf.line.label,
                                    color = TextWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = inf.influenceDescription,
                                    color = TextMuted,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            Text(
                                text = "${"%.0f".format(inf.distanceKm)} km",
                                color = GoldPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Human Design Alignment Section
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1E1B4B)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Psychology,
                            contentDescription = null,
                            tint = MysticViolet,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Human Design Locational Field",
                            color = TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${reading.humanDesignScore}/100 Match",
                            color = MysticViolet,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = reading.humanDesignAnalysis,
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        }

        // Opportunities & Challenges
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // The Glow-Up (Pros)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF064E3B).copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("🔥 The Lift (What Actually Lights Up)", color = EmeraldEarth, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        reading.opportunities.forEach { op ->
                            Row(modifier = Modifier.padding(vertical = 3.dp)) {
                                Text("✨ ", fontSize = 12.sp)
                                Text(op, color = TextWhite, fontSize = 13.sp, lineHeight = 18.sp)
                            }
                        }
                    }
                }

                // The Grit (Honest Friction & Watch-Outs)
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF451A03).copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFF97316).copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("🪨 The Grit (Honest Friction & Watch-Outs)", color = Color(0xFFF97316), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        reading.challenges.forEach { ch ->
                            Row(modifier = Modifier.padding(vertical = 3.dp)) {
                                Text("⚡️ ", fontSize = 12.sp)
                                Text(ch, color = Color(0xFFFED7AA), fontSize = 13.sp, lineHeight = 18.sp)
                            }
                        }
                    }
                }
            }
        }

        // Assign to Lists Selection
        if (userLists.isNotEmpty()) {
            item {
                Text(
                    text = "Assign to Travel / Relocation Lists",
                    color = GoldLight,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    userLists.forEach { list ->
                        val isSelected = selectedListIds.contains(list.id)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) selectedListIds.remove(list.id) else selectedListIds.add(list.id)
                            },
                            label = { Text(list.name) },
                            leadingIcon = {
                                if (isSelected) Icon(Icons.Filled.Check, contentDescription = null)
                            }
                        )
                    }
                }
            }
        }

        // User notes input
        item {
            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Personal Notes & Travel Goals") },
                placeholder = { Text("e.g. Dream sabbatical in 2027, looking for art residency...") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldPrimary,
                    unfocusedBorderColor = CosmicBorder
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Exploration Buttons: Mood Board & Timeline Visualizer
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenMoodBoard,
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
                    Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mood Board", fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }

                FilledTonalButton(
                    onClick = onOpenTimeline,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = GoldPrimary.copy(alpha = 0.25f),
                        contentColor = GoldLight
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Filled.Timeline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Peak Timeline", fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onOpenLocationProfile,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MysticViolet,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("open_full_location_profile_button")
            ) {
                Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Full Location Profile (History & Vibe Checks)", fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenFriendCompatibility,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = RoseVenus.copy(alpha = 0.22f),
                        contentColor = RoseVenus
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("sheet_friend_match_button")
                ) {
                    Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Compare Friend", fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }

                FilledTonalButton(
                    onClick = onOpenAuspiciousDates,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = GoldPrimary.copy(alpha = 0.22f),
                        contentColor = GoldLight
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("sheet_best_dates_button")
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Best Dates", fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = onOpenChartOverlay,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF1E1B4B),
                    contentColor = TextWhite
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("open_chart_overlay_button")
            ) {
                Icon(Icons.Filled.Layers, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Side-by-Side Chart Overlay", fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }

        // Action Buttons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onAskAi,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticViolet),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask AI", fontSize = 14.sp, textAlign = TextAlign.Center)
                }

                Button(
                    onClick = {
                        onSave(selectedListIds.toList(), notesText)
                        isSavedConfirmation = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = CosmicDarkBackground
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSavedConfirmation) "Saved!" else "Save Location", fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun DomainScoreCard(
    title: String,
    score: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "$score", color = TextWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(text = title, color = TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun LegendAngleItem(code: String, meaning: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .padding(top = 4.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(code, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(meaning, color = TextMuted, fontSize = 10.sp, lineHeight = 13.sp)
        }
    }
}

