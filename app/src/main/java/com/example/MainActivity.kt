package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.astro.AstrocartographyEngine
import com.example.astro.CityLocation
import com.example.astro.LocationReading
import com.example.astro.PlanetType
import com.example.astro.SynastryAndTimingEngine
import com.example.data.local.AppDatabase
import com.example.data.local.LocalAppRepository
import com.example.data.local.OfflinePackRepository
import com.example.data.local.UserPreferencesStore
import com.example.data.model.AppFeedbackReview
import com.example.data.model.FriendProfile
import com.example.data.model.LocationInquiry
import com.example.data.model.UserList
import com.example.data.model.UserProfile
import com.example.data.remote.GeocodingService
import com.example.data.remote.GeocodingSource
import com.example.data.repository.AiAssistantRepository
import com.example.data.repository.AstroRepository
import com.example.ui.ai.AiAssistantScreen
import com.example.ui.almanac.CosmicAlmanacScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutUser
import com.example.ui.calendar.AuspiciousDatesSheet
import com.example.ui.chart.BirthChartScreen
import com.example.ui.compare.ChartDestinationOverlayScreen
import com.example.ui.friends.FriendCompatibilitySheet
import com.example.ui.inquiries.SavedInquiriesScreen
import com.example.ui.lists.ListsScreen
import com.example.ui.location.LocationProfileScreen
import com.example.ui.map.AstroMapView
import com.example.ui.moves.MoveRecommendationsScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.theme.AstrocartoTheme
import com.example.ui.theme.CosmicDarkSurface
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TextMuted
import com.example.util.DailyTransitWorker
import com.example.util.TripExportEngine
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

enum class AppTab(val title: String, val icon: ImageVector) {
    MAP("Explore", Icons.Filled.Explore),
    CHART("Chart", Icons.Filled.PieChart),
    MOVES("Moves", Icons.Filled.HomeWork),
    INQUIRIES("Saved", Icons.Filled.Bookmark),
    LISTS("Lists", Icons.Filled.FormatListBulleted),
    AI("AI", Icons.Filled.AutoAwesome),
    PROFILE("Profile", Icons.Filled.Person)
}

class MainActivity : ComponentActivity() {

    private var notificationCityState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // MANDATORY: Configure App Check before rendering Compose UI or Firebase calls
        configureAppCheck(this, intent)
        notificationCityState = intent?.getStringExtra(DailyTransitWorker.EXTRA_TRANSIT_CITY)

        setContent {
            AstrocartoTheme {
                AppContent(
                    requestedNotificationCity = notificationCityState,
                    onConsumeNotificationCity = { notificationCityState = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val city = intent.getStringExtra(DailyTransitWorker.EXTRA_TRANSIT_CITY)
        if (!city.isNullOrBlank()) {
            notificationCityState = city
        }
    }
}

@Composable
fun AppContent(
    requestedNotificationCity: String? = null,
    onConsumeNotificationCity: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val prefsStore = remember(context) { UserPreferencesStore(context) }
    val useLocalMode by prefsStore.useLocalMode.collectAsStateWithLifecycle(initialValue = false)
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    LaunchedEffect(Unit) {
        GeocodingService.warmCache(context)
    }

    // Listen for Firebase auth state changes
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    var hasAttemptedAutoSignIn by rememberSaveable { mutableStateOf(false) }

    // Attempt silent auto-sign in once on cold launch if not authenticated and not in explicit local mode
    LaunchedEffect(Unit) {
        if (!hasAttemptedAutoSignIn && currentUser == null && !useLocalMode) {
            hasAttemptedAutoSignIn = true
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = coroutineScope
            )
        }
    }

    val signedInUser = currentUser
    when {
        signedInUser != null -> {
            key(signedInUser.uid) {
                MainFeatureScreen(
                    currentUserId = signedInUser.uid,
                    isLocalMode = false,
                    requestedNotificationCity = requestedNotificationCity,
                    onConsumeNotificationCity = onConsumeNotificationCity,
                    onSignOut = {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = coroutineScope,
                            onSignOutComplete = {
                                currentUser = null
                            }
                        )
                    },
                    onConnectGoogleFromLocal = {}
                )
            }
        }
        useLocalMode -> {
            key("local_device_mode") {
                MainFeatureScreen(
                    currentUserId = null,
                    isLocalMode = true,
                    requestedNotificationCity = requestedNotificationCity,
                    onConsumeNotificationCity = onConsumeNotificationCity,
                    onSignOut = {
                        coroutineScope.launch {
                            prefsStore.setUseLocalMode(false)
                        }
                    },
                    onConnectGoogleFromLocal = {
                        coroutineScope.launch {
                            prefsStore.setUseLocalMode(false)
                        }
                    }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    coroutineScope.launch { prefsStore.setUseLocalMode(false) }
                    currentUser = Firebase.auth.currentUser
                },
                onSkipSignIn = {
                    coroutineScope.launch {
                        prefsStore.setUseLocalMode(true)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainFeatureScreen(
    currentUserId: String?,
    isLocalMode: Boolean = false,
    requestedNotificationCity: String? = null,
    onConsumeNotificationCity: () -> Unit = {},
    onSignOut: () -> Unit,
    onConnectGoogleFromLocal: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val prefsStore = remember(context) { UserPreferencesStore(context) }
    val db = remember(context) { AppDatabase.getInstance(context) }
    val remoteRepository = remember(currentUserId) {
        if (currentUserId != null) AstroRepository(context, currentUserId) else null
    }
    val localRepository = remember(db) { LocalAppRepository(db.localWorkspaceDao()) }
    val offlineRepo = remember(db) { OfflinePackRepository(db.offlinePackDao()) }

    val rawUserProfile by (if (isLocalMode || remoteRepository == null) {
        localRepository.observeUserProfile()
    } else {
        remoteRepository.observeUserProfile()
    }).collectAsStateWithLifecycle(initialValue = null)

    val userProfile by remember(rawUserProfile) {
        derivedStateOf {
            rawUserProfile?.let { profile ->
                val city = profile.birthCity?.takeIf { it.isNotBlank() }
                val corrected = city?.let { com.example.astro.BirthChartCalculator.resolveKnownCoordinatesOrNull(it) }
                if (corrected != null) {
                    profile.copy(birthLatitude = corrected.first, birthLongitude = corrected.second)
                } else {
                    profile
                }
            }
        }
    }

    val userLists by (if (isLocalMode || remoteRepository == null) {
        localRepository.observeUserLists()
    } else {
        remoteRepository.observeUserLists()
    }).collectAsStateWithLifecycle(initialValue = emptyList())

    val savedInquiries by (if (isLocalMode || remoteRepository == null) {
        localRepository.observeInquiries()
    } else {
        remoteRepository.observeInquiries()
    }).collectAsStateWithLifecycle(initialValue = emptyList())

    val savedFriends by (if (isLocalMode || remoteRepository == null) {
        localRepository.observeFriends()
    } else {
        remoteRepository.observeFriends()
    }).collectAsStateWithLifecycle(initialValue = emptyList())

    val communityReviews by (if (!isLocalMode && remoteRepository != null) {
        remoteRepository.observeReviews()
    } else {
        kotlinx.coroutines.flow.flowOf(emptyList())
    }).collectAsStateWithLifecycle(initialValue = emptyList())

    val offlinePacks by offlineRepo.allPacks.collectAsStateWithLifecycle(initialValue = emptyList())

    var currentTab by remember { mutableStateOf(AppTab.MAP) }
    var activeAiPrompt by remember { mutableStateOf<String?>(null) }
    var showReviewsSheet by remember { mutableStateOf(false) }
    var targetTransportLocation by remember { mutableStateOf<CityLocation?>(null) }
    var targetPlanetFilterForMap by remember { mutableStateOf<PlanetType?>(null) }
    var overlayDestinationForComparison by remember { mutableStateOf<CityLocation?>(null) }
    var showChartOverlayScreen by remember { mutableStateOf(false) }

    var activeLocationProfileName by remember { mutableStateOf<String?>(null) }
    var activeLocationProfileLat by remember { mutableDoubleStateOf(35.0116) }
    var activeLocationProfileLon by remember { mutableDoubleStateOf(135.7681) }
    var activeLocationProfileInquiryId by remember { mutableStateOf<String?>(null) }

    var activeFriendReading by remember { mutableStateOf<LocationReading?>(null) }
    var activeDatesReading by remember { mutableStateOf<LocationReading?>(null) }
    var isReplayingOnboarding by remember { mutableStateOf(false) }
    var showCosmicAlmanac by remember { mutableStateOf(false) }
    var targetCycloDayOffsetForMap by remember { mutableStateOf<Double?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    suspend fun saveActiveProfile(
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
        hdEnvironment: String?,
        onboardingCompleted: Boolean
    ) {
        if (isLocalMode || remoteRepository == null) {
            localRepository.saveUserProfile(
                displayName = displayName,
                email = email,
                birthDate = birthDate,
                birthTime = birthTime,
                birthCity = birthCity,
                birthLat = birthLat,
                birthLon = birthLon,
                hdType = hdType,
                hdAuthority = hdAuthority,
                hdProfile = hdProfile,
                hdEnvironment = hdEnvironment,
                onboardingCompleted = onboardingCompleted
            )
        } else {
            remoteRepository.saveUserProfile(
                displayName = displayName,
                email = email,
                birthDate = birthDate,
                birthTime = birthTime,
                birthCity = birthCity,
                birthLat = birthLat,
                birthLon = birthLon,
                hdType = hdType,
                hdAuthority = hdAuthority,
                hdProfile = hdProfile,
                hdEnvironment = hdEnvironment,
                onboardingCompleted = onboardingCompleted
            )
        }
        // Also cache natal chart settings locally for WorkManager DailyTransitWorker
        prefsStore.saveCachedUserProfile(
            UserProfile(
                id = currentUserId ?: "local_user",
                userId = currentUserId ?: "local_user",
                displayName = displayName,
                email = email,
                birthDate = birthDate,
                birthTime = birthTime,
                birthCity = birthCity,
                birthLatitude = birthLat,
                birthLongitude = birthLon,
                humanDesignType = hdType,
                humanDesignAuthority = hdAuthority,
                humanDesignProfile = hdProfile,
                humanDesignEnvironment = hdEnvironment,
                onboardingCompleted = onboardingCompleted
            )
        )
    }

    var lastAutoAlignedCityKey by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(
        rawUserProfile?.onboardingCompleted,
        rawUserProfile?.birthCity
    ) {
        val profile = rawUserProfile ?: return@LaunchedEffect
        if (!profile.onboardingCompleted) return@LaunchedEffect
        val city = profile.birthCity?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (lastAutoAlignedCityKey == city) return@LaunchedEffect
        lastAutoAlignedCityKey = city

        val localKnown = com.example.astro.BirthChartCalculator.resolveKnownCoordinatesOrNull(city)
        val geocoded = GeocodingService.geocode(city, context = context)
        val resolvedPair = when {
            geocoded.source != GeocodingSource.APPROXIMATE_FALLBACK ->
                Pair(geocoded.latitude, geocoded.longitude)
            localKnown != null -> localKnown
            else -> null
        } ?: return@LaunchedEffect

        val latDrift = profile.birthLatitude?.let { kotlin.math.abs(it - resolvedPair.first) } ?: Double.MAX_VALUE
        val lonDrift = profile.birthLongitude?.let { kotlin.math.abs(it - resolvedPair.second) } ?: Double.MAX_VALUE
        if (latDrift > 0.01 || lonDrift > 0.01) {
            runCatching {
                saveActiveProfile(
                    displayName = profile.displayName,
                    email = profile.email,
                    birthDate = profile.birthDate,
                    birthTime = profile.birthTime,
                    birthCity = city,
                    birthLat = resolvedPair.first,
                    birthLon = resolvedPair.second,
                    hdType = profile.humanDesignType,
                    hdAuthority = profile.humanDesignAuthority,
                    hdProfile = profile.humanDesignProfile,
                    hdEnvironment = profile.humanDesignEnvironment,
                    onboardingCompleted = profile.onboardingCompleted
                )
            }
        }
    }

    suspend fun saveActiveInquiry(
        locationName: String,
        latitude: Double,
        longitude: Double,
        listIds: List<String>,
        topLine: String,
        summary: String,
        resonanceScore: Int,
        category: String?,
        humanDesignInsights: String?,
        humanDesignScore: Int?,
        userNotes: String?,
        vibeChecks: List<String> = emptyList()
    ): String {
        return if (isLocalMode || remoteRepository == null) {
            localRepository.saveInquiry(
                locationName, latitude, longitude, listIds, topLine, summary,
                resonanceScore, category, humanDesignInsights, humanDesignScore, userNotes, vibeChecks
            )
        } else {
            remoteRepository.saveInquiry(
                locationName, latitude, longitude, listIds, topLine, summary,
                resonanceScore, category, humanDesignInsights, humanDesignScore, userNotes, vibeChecks
            )
        }
    }

    // Handle deep-link from DailyTransitWorker notification to turn map straight to today's auspicious destination
    LaunchedEffect(requestedNotificationCity) {
        val cityQuery = requestedNotificationCity?.trim()
        if (!cityQuery.isNullOrBlank()) {
            val matched = AstrocartographyEngine.popularCities.firstOrNull {
                it.name.equals(cityQuery, ignoreCase = true) || cityQuery.contains(it.name, ignoreCase = true)
            } ?: GeocodingService.geocode(cityQuery, context = context).let { geo ->
                CityLocation(
                    name = geo.shortLabel,
                    country = geo.countryCode ?: "",
                    latitude = geo.latitude,
                    longitude = geo.longitude,
                    environmentType = "Shores",
                    description = "Geocoded via ${geo.source.label}"
                )
            }
            currentTab = AppTab.MAP
            targetTransportLocation = matched
            onConsumeNotificationCity()
        }
    }

    var hasInitializedProfile by rememberSaveable(currentUserId, isLocalMode) { mutableStateOf(false) }

    // Ensure initial profile exists & stays cached in DataStore for background WorkManager transit alerts
    LaunchedEffect(userProfile, isLocalMode) {
        if (userProfile != null) {
            hasInitializedProfile = true
            prefsStore.saveCachedUserProfile(userProfile!!)
        } else if (!hasInitializedProfile) {
            hasInitializedProfile = true
            val user = if (!isLocalMode) Firebase.auth.currentUser else null
            try {
                saveActiveProfile(
                    displayName = user?.displayName ?: "Cosmic Explorer",
                    email = user?.email ?: "",
                    birthDate = "1995-06-21",
                    birthTime = "14:30",
                    birthCity = "New York, USA",
                    birthLat = 40.7128,
                    birthLon = -74.0060,
                    hdType = "Generator",
                    hdAuthority = "Sacral",
                    hdProfile = "2/4",
                    hdEnvironment = "Shores",
                    onboardingCompleted = false
                )
            } catch (_: Exception) {}
        }
    }

    val defaultReading = remember(userProfile) {
        val kyoto = AstrocartographyEngine.popularCities.first()
        val offset = AstrocartographyEngine.computeChartOffset(
            birthDate = userProfile?.birthDate,
            birthTime = userProfile?.birthTime,
            birthLon = userProfile?.birthLongitude
        )
        AstrocartographyEngine.analyzeLocation(
            lat = kyoto.latitude,
            lon = kyoto.longitude,
            locationName = kyoto.name,
            chartOffsetDeg = offset,
            hdType = userProfile?.humanDesignType,
            hdAuthority = userProfile?.humanDesignAuthority,
            hdEnvironment = userProfile?.humanDesignEnvironment
        )
    }

    val shouldShowOnboarding = (userProfile != null && !userProfile!!.onboardingCompleted) || isReplayingOnboarding

    if (!shouldShowOnboarding) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = CosmicDarkSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .testTag("main_navigation_bar")
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AppTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag("tab_${tab.name.lowercase()}"),
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                label = {
                                    Text(
                                        text = tab.title,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = GoldPrimary,
                                    selectedTextColor = GoldPrimary,
                                    indicatorColor = GoldPrimary.copy(alpha = 0.2f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useNavigationRail) {
                            Surface(
                                color = CosmicDarkSurface,
                                tonalElevation = 8.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("main_navigation_bar")
                            ) {
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                ) {
                                    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                                    val minTabWidth = (54f * fontScale).dp
                                    val needsHorizontalScroll = maxWidth < (minTabWidth * AppTab.entries.size)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (needsHorizontalScroll) {
                                                    Modifier.horizontalScroll(rememberScrollState())
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        horizontalArrangement = if (needsHorizontalScroll) Arrangement.spacedBy(2.dp) else Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AppTab.entries.forEach { tab ->
                                            val isSelected = currentTab == tab
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier
                                                    .then(
                                                        if (needsHorizontalScroll) {
                                                            Modifier.widthIn(min = minTabWidth)
                                                        } else {
                                                            Modifier.weight(1f)
                                                        }
                                                    )
                                                    .defaultMinSize(minHeight = 54.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable(role = Role.Tab) { currentTab = tab }
                                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                                    .testTag("tab_${tab.name.lowercase()}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(if (isSelected) GoldPrimary.copy(alpha = 0.2f) else Color.Transparent)
                                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = tab.icon,
                                                        contentDescription = tab.title,
                                                        tint = if (isSelected) GoldPrimary else TextMuted,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = tab.title,
                                                    color = if (isSelected) GoldPrimary else TextMuted,
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { paddingValues ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                    ) {
            when (currentTab) {
                AppTab.MAP -> {
                    AstroMapView(
                        userProfile = userProfile,
                        userLists = userLists,
                        requestedTransportLocation = targetTransportLocation,
                        initialPlanetFilter = targetPlanetFilterForMap,
                        requestedCycloDayOffset = targetCycloDayOffsetForMap,
                        onCycloOffsetConsumed = { targetCycloDayOffsetForMap = null },
                        onSaveInquiry = { name, lat, lon, listIds, reading, notes ->
                            coroutineScope.launch {
                                try {
                                    saveActiveInquiry(
                                        locationName = name,
                                        latitude = lat,
                                        longitude = lon,
                                        listIds = listIds,
                                        topLine = reading.dominantLines.firstOrNull()?.line?.label ?: "Open Cosmic Sky",
                                        summary = reading.readingSummary,
                                        resonanceScore = reading.overallResonanceScore,
                                        category = reading.dominantTheme,
                                        humanDesignInsights = reading.humanDesignAnalysis,
                                        humanDesignScore = reading.humanDesignScore,
                                        userNotes = notes
                                    )
                                    snackbarHostState.showSnackbar("Saved $name to your inquiries!")
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar("Failed to save: ${e.localizedMessage}")
                                }
                            }
                        },
                        onNavigateToAiWithLocation = { name, lat, lon, line ->
                            activeAiPrompt = "Give me the real-deal vibe for $name ($lat, $lon) on my $line line — lay out The Lift (what actually lights up) and The Grit (honest friction, pace, and watch-outs) for my chart and Human Design."
                            currentTab = AppTab.AI
                        },
                        onTransportCompleted = {
                            targetTransportLocation = null
                        },
                        onOpenChartOverlay = { dest ->
                            overlayDestinationForComparison = dest
                            showChartOverlayScreen = true
                        },
                        onOpenLocationProfile = { reading ->
                            val matching = savedInquiries.firstOrNull {
                                it.locationName.equals(reading.locationName, ignoreCase = true) ||
                                    (kotlin.math.abs(it.latitude - reading.latitude) < 0.3 &&
                                        kotlin.math.abs(it.longitude - reading.longitude) < 0.3)
                            }
                            activeLocationProfileName = reading.locationName
                            activeLocationProfileLat = reading.latitude
                            activeLocationProfileLon = reading.longitude
                            activeLocationProfileInquiryId = matching?.id
                        },
                        onOpenFriendCompatibility = { reading ->
                            activeFriendReading = reading
                        },
                        onOpenAuspiciousDates = { reading ->
                            activeDatesReading = reading
                        },
                        onOpenAlmanac = {
                            showCosmicAlmanac = true
                        }
                    )
                }
                AppTab.CHART -> {
                    BirthChartScreen(
                        userProfile = userProfile,
                        onSaveProfileBirthData = { date, time, city, lat, lon, hdType, hdAuth, hdProf, hdEnv ->
                            coroutineScope.launch {
                                try {
                                    val currentName = userProfile?.displayName ?: "Traveler"
                                    val currentEmail = userProfile?.email ?: ""
                                    saveActiveProfile(
                                        displayName = currentName,
                                        email = currentEmail,
                                        birthDate = date,
                                        birthTime = time,
                                        birthCity = city,
                                        birthLat = lat,
                                        birthLon = lon,
                                        hdType = hdType,
                                        hdAuthority = hdAuth,
                                        hdProfile = hdProf,
                                        hdEnvironment = hdEnv,
                                        onboardingCompleted = true
                                    )
                                    snackbarHostState.showSnackbar("Calibrated your birth chart & cosmic map lines!")
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar("Could not update: ${e.localizedMessage}")
                                }
                            }
                        },
                        onNavigateToMapWithPlanet = { planet ->
                            targetPlanetFilterForMap = planet
                            currentTab = AppTab.MAP
                        },
                        onAskAiForPlacement = { prompt ->
                            activeAiPrompt = prompt
                            currentTab = AppTab.AI
                        },
                        onOpenOverlayComparison = { dest ->
                            overlayDestinationForComparison = dest
                            showChartOverlayScreen = true
                        },
                        onOpenAlmanac = {
                            showCosmicAlmanac = true
                        }
                    )
                }
                AppTab.MOVES -> {
                    MoveRecommendationsScreen(
                        userProfile = userProfile,
                        savedFriends = savedFriends,
                        onAddMember = { name, bDate, bTime, bCity, lat, lon, hdType, sun, rising ->
                            coroutineScope.launch {
                                try {
                                    if (isLocalMode || remoteRepository == null) {
                                        localRepository.saveFriend(
                                            name, bDate, bTime, bCity, lat, lon, hdType, sun, rising
                                        )
                                    } else {
                                        remoteRepository.saveFriend(
                                            name, bDate, bTime, bCity, lat, lon, hdType, sun, rising
                                        )
                                    }
                                    snackbarHostState.showSnackbar("Added $name to your move tolerance roster!")
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar("Could not save person: ${e.localizedMessage}")
                                }
                            }
                        },
                        onDeleteMember = { memberId ->
                            coroutineScope.launch {
                                try {
                                    if (isLocalMode || remoteRepository == null) {
                                        localRepository.deleteFriend(memberId)
                                    } else {
                                        remoteRepository.deleteFriend(memberId)
                                    }
                                } catch (_: Exception) {}
                            }
                        },
                        onOpenOnMap = { city ->
                            targetTransportLocation = city
                            currentTab = AppTab.MAP
                        },
                        onOpenLocationProfile = { reading ->
                            val matching = savedInquiries.firstOrNull {
                                it.locationName.equals(reading.locationName, ignoreCase = true) ||
                                    (kotlin.math.abs(it.latitude - reading.latitude) < 0.3 &&
                                        kotlin.math.abs(it.longitude - reading.longitude) < 0.3)
                            }
                            activeLocationProfileName = reading.locationName
                            activeLocationProfileLat = reading.latitude
                            activeLocationProfileLon = reading.longitude
                            activeLocationProfileInquiryId = matching?.id
                        },
                        onSaveCity = { reading ->
                            coroutineScope.launch {
                                try {
                                    saveActiveInquiry(
                                        locationName = reading.locationName,
                                        latitude = reading.latitude,
                                        longitude = reading.longitude,
                                        listIds = emptyList(),
                                        topLine = reading.dominantLines.firstOrNull()?.line?.label ?: "Open Cosmic Sky",
                                        summary = reading.readingSummary,
                                        resonanceScore = reading.overallResonanceScore,
                                        category = reading.dominantTheme,
                                        humanDesignInsights = reading.humanDesignAnalysis,
                                        humanDesignScore = reading.humanDesignScore,
                                        userNotes = "Saved from Move Planner (${userProfile?.humanDesignEnvironment ?: "HD"} Picks)"
                                    )
                                    snackbarHostState.showSnackbar("Saved ${reading.locationName} to your inquiries!")
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar("Failed to save: ${e.localizedMessage}")
                                }
                            }
                        },
                        onAskAiForMove = { rec, ctx ->
                            val crewSummary = rec.personTolerances.joinToString("; ") {
                                "${it.personName} (${it.hdType}, ${it.hdEnvironment}): ${it.toleranceScore}% (${it.verdictBadge})"
                            }
                            activeAiPrompt = "Break down ${rec.city.name} (${rec.city.country}) for a ${ctx.label} with my ${rec.city.environmentType} Human Design focus. Overall household tolerance is ${rec.householdToleranceScore}% ($crewSummary). Give me the real-deal Lift & Grit for everyone moving there and what day-to-day adjustments make it work."
                            currentTab = AppTab.AI
                        }
                    )
                }
                AppTab.INQUIRIES -> {
                    SavedInquiriesScreen(
                        inquiries = savedInquiries,
                        userLists = userLists,
                        userProfile = userProfile,
                        offlinePacks = offlinePacks,
                        onUpdateInquiry = { inq ->
                            coroutineScope.launch {
                                try {
                                    if (isLocalMode || remoteRepository == null) {
                                        localRepository.updateInquiry(inq)
                                    } else {
                                        remoteRepository.updateInquiry(inq)
                                    }
                                    snackbarHostState.showSnackbar("Updated ${inq.locationName}")
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar("Error updating: ${e.localizedMessage}")
                                }
                            }
                        },
                        onDeleteInquiry = { id ->
                            coroutineScope.launch {
                                try {
                                    if (isLocalMode || remoteRepository == null) {
                                        localRepository.deleteInquiry(id)
                                    } else {
                                        remoteRepository.deleteInquiry(id)
                                    }
                                    snackbarHostState.showSnackbar("Inquiry deleted")
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar("Error deleting: ${e.localizedMessage}")
                                }
                            }
                        },
                        onAskAiForLocation = { inq ->
                            activeAiPrompt = "Give me the real-deal vibe on ${inq.locationName} (${inq.topLine}, Score ${inq.resonanceScore}/100) — what's The Lift (real highs) vs The Grit (honest friction) for travel or living there?"
                            currentTab = AppTab.AI
                        },
                        onAskAiComparison = { locA, locB, compNotes ->
                            activeAiPrompt = buildString {
                                append("Compare ${locA.locationName} (${locA.topLine}, Score ${locA.resonanceScore}/100) vs ${locB.locationName} (${locB.topLine}, Score ${locB.resonanceScore}/100) with zero fluff. ")
                                if (compNotes.isNotBlank()) {
                                    append("My notes & trade-offs: $compNotes. ")
                                }
                                append("Hand me The Lift (real upside) and The Grit (honest friction & pace warnings) for each city, then give a straight bottom-line pick.")
                            }
                            currentTab = AppTab.AI
                        },
                        onOpenLocationProfile = { inq ->
                            activeLocationProfileName = inq.locationName
                            activeLocationProfileLat = inq.latitude
                            activeLocationProfileLon = inq.longitude
                            activeLocationProfileInquiryId = inq.id
                        },
                        onOpenOfflinePack = { pack ->
                            activeLocationProfileName = pack.locationName
                            activeLocationProfileLat = pack.latitude
                            activeLocationProfileLon = pack.longitude
                            activeLocationProfileInquiryId = null
                        },
                        onNavigateToMap = {
                            currentTab = AppTab.MAP
                        }
                    )
                }
                AppTab.LISTS -> {
                    ListsScreen(
                        userLists = userLists,
                        savedInquiries = savedInquiries,
                        onCreateList = { name, desc, color ->
                            coroutineScope.launch {
                                try {
                                    if (isLocalMode || remoteRepository == null) {
                                        localRepository.addUserList(name, desc, color)
                                    } else {
                                        remoteRepository.addUserList(name, desc, color)
                                    }
                                    snackbarHostState.showSnackbar("Created list '$name'")
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar("Error creating list: ${e.localizedMessage}")
                                }
                            }
                        },
                        onUpdateList = { listId, name, desc, color ->
                            coroutineScope.launch {
                                try {
                                    if (isLocalMode || remoteRepository == null) {
                                        localRepository.updateUserList(listId, name, desc, color)
                                    } else {
                                        remoteRepository.updateUserList(listId, name, desc, color)
                                    }
                                    snackbarHostState.showSnackbar("Updated list '$name'")
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar("Error updating list: ${e.localizedMessage}")
                                }
                            }
                        },
                        onDeleteList = { listId ->
                            coroutineScope.launch {
                                try {
                                    if (isLocalMode || remoteRepository == null) {
                                        localRepository.deleteUserList(listId)
                                    } else {
                                        remoteRepository.deleteUserList(listId)
                                    }
                                    snackbarHostState.showSnackbar("List deleted")
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar("Error deleting list: ${e.localizedMessage}")
                                }
                            }
                        },
                        onSelectLocation = {
                            currentTab = AppTab.INQUIRIES
                        }
                    )
                }
                AppTab.AI -> {
                    AiAssistantScreen(
                        userProfile = userProfile,
                        savedInquiries = savedInquiries,
                        userLists = userLists,
                        initialPrompt = activeAiPrompt,
                        onConsumeInitialPrompt = { activeAiPrompt = null }
                    )
                }
                AppTab.PROFILE -> {
                    ProfileScreen(
                        userProfile = userProfile,
                        onSaveProfile = { name, email, bDate, bTime, bCity, bLat, bLon, hdType, hdAuth, hdProf, hdEnv ->
                            coroutineScope.launch {
                                try {
                                    saveActiveProfile(
                                        displayName = name,
                                        email = email,
                                        birthDate = bDate,
                                        birthTime = bTime,
                                        birthCity = bCity,
                                        birthLat = bLat,
                                        birthLon = bLon,
                                        hdType = hdType,
                                        hdAuthority = hdAuth,
                                        hdProfile = hdProf,
                                        hdEnvironment = hdEnv,
                                        onboardingCompleted = true
                                    )
                                    snackbarHostState.showSnackbar("Profile & chart calibration updated!")
                                } catch (e: Exception) {
                                    snackbarHostState.showSnackbar("Error saving profile: ${e.localizedMessage}")
                                }
                            }
                        },
                        onOpenReviews = {
                            if (isLocalMode || remoteRepository == null) {
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Sign in with Google to view or post community reviews.")
                                }
                            } else {
                                showReviewsSheet = true
                            }
                        },
                        onOpenBirthChart = {
                            currentTab = AppTab.CHART
                        },
                        onOpenFriendCompatibility = {
                            activeFriendReading = defaultReading
                        },
                        onOpenAuspiciousDates = {
                            activeDatesReading = defaultReading
                        },
                        onReplayOnboarding = {
                            isReplayingOnboarding = true
                        },
                        friendsCount = savedFriends.size,
                        offlinePacksCount = offlinePacks.size,
                        isLocalMode = isLocalMode,
                        onSwitchToGoogleSignIn = onConnectGoogleFromLocal,
                        onSignOut = onSignOut
                    )
                }
            }
                }
            }
        }
    }

    // Community Reviews Sheet Modal
    if (showReviewsSheet && !isLocalMode && remoteRepository != null) {
        ModalBottomSheet(
            onDismissRequest = { showReviewsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CosmicDarkSurface
        ) {
            com.example.ui.reviews.CommunityReviewsSheet(
                reviews = communityReviews,
                userProfile = userProfile,
                onSubmitReview = { userName, rating, text, location ->
                    remoteRepository.submitReview(userName, rating, text, location)
                    snackbarHostState.showSnackbar("Review submitted and visible in Firebase Console!")
                },
                onDismiss = { showReviewsSheet = false }
            )
        }
    }

    // Side-by-Side Chart ⇄ Destination Map Overlay Screen
    if (showChartOverlayScreen) {
        ChartDestinationOverlayScreen(
            userProfile = userProfile,
            initialDestination = overlayDestinationForComparison,
            savedInquiries = savedInquiries,
            onClose = { showChartOverlayScreen = false },
            onNavigateToMainMapWithDestination = { destination, planet ->
                targetTransportLocation = destination
                targetPlanetFilterForMap = planet
                showChartOverlayScreen = false
                currentTab = AppTab.MAP
            },
            onSaveInquiry = { name, lat, lon, reading ->
                coroutineScope.launch {
                    try {
                        saveActiveInquiry(
                            locationName = name,
                            latitude = lat,
                            longitude = lon,
                            listIds = emptyList(),
                            topLine = reading.dominantLines.firstOrNull()?.line?.label ?: "Open Cosmic Sky",
                            summary = reading.readingSummary,
                            resonanceScore = reading.overallResonanceScore,
                            category = reading.dominantTheme,
                            humanDesignInsights = reading.humanDesignAnalysis,
                            humanDesignScore = reading.humanDesignScore,
                            userNotes = "Saved from Side-by-Side Chart Overlay"
                        )
                        snackbarHostState.showSnackbar("Saved $name to your inquiries!")
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar("Failed to save: ${e.localizedMessage}")
                    }
                }
            },
            onAskAiForDestination = { destination, planet, reading ->
                activeAiPrompt = "Give me the real-deal vibe on ${destination.name} (${destination.country}) on my ${planet?.displayName ?: "dominant"} line (${reading.overallResonanceScore}/100) — what's The Lift and what's The Grit for my chart?"
                showChartOverlayScreen = false
                currentTab = AppTab.AI
            }
        )
    }

    // Detailed Location Profile Overlay
    activeLocationProfileName?.let { locName ->
        val matchedInquiry = savedInquiries.firstOrNull { inq ->
            (activeLocationProfileInquiryId != null && inq.id == activeLocationProfileInquiryId) ||
                inq.locationName.equals(locName, ignoreCase = true)
        }
        val locationKey = remember(locName, activeLocationProfileLat, activeLocationProfileLon) {
            OfflinePackRepository.buildLocationKey(locName, activeLocationProfileLat, activeLocationProfileLon)
        }
        val isOfflinePackSaved = offlinePacks.any { it.locationKey == locationKey }

        LocationProfileScreen(
            locationName = locName,
            latitude = activeLocationProfileLat,
            longitude = activeLocationProfileLon,
            userProfile = userProfile,
            savedInquiry = matchedInquiry,
            isOfflinePackSaved = isOfflinePackSaved,
            onToggleOfflinePack = { profileData, notes, vibeChecks ->
                coroutineScope.launch {
                    if (isOfflinePackSaved) {
                        offlineRepo.removePack(
                            profileData.reading.locationName,
                            profileData.reading.latitude,
                            profileData.reading.longitude
                        )
                    } else {
                        offlineRepo.cacheLocationProfile(profileData, notes, vibeChecks)
                    }
                }
            },
            onExportPdfDossier = { profileData, notes, vibeChecks ->
                val windows = SynastryAndTimingEngine.computeAuspiciousDates(
                    userProfile = userProfile,
                    lat = profileData.reading.latitude,
                    lon = profileData.reading.longitude,
                    locationName = profileData.reading.locationName
                )
                TripExportEngine.exportAndSharePdfDossier(
                    context = context,
                    profileData = profileData,
                    userNotes = notes,
                    vibeChecks = vibeChecks,
                    auspiciousWindows = windows
                )
            },
            onShareTripCard = { reading ->
                TripExportEngine.shareTripCardImage(
                    context = context,
                    userName = userProfile?.displayName ?: "Cosmic Traveler",
                    reading = reading
                )
            },
            onOpenFriendCompatibility = { reading ->
                activeFriendReading = reading
            },
            onOpenAuspiciousDates = { reading ->
                activeDatesReading = reading
            },
            onClose = {
                activeLocationProfileName = null
                activeLocationProfileInquiryId = null
            },
            onSaveNotesAndVibeChecks = { reading, notes, vibeChecks ->
                coroutineScope.launch {
                    try {
                        if (matchedInquiry != null) {
                            val updated = matchedInquiry.copy(
                                userNotes = notes,
                                vibeChecks = vibeChecks
                            )
                            if (isLocalMode || remoteRepository == null) {
                                localRepository.updateInquiry(updated)
                            } else {
                                remoteRepository.updateInquiry(updated)
                            }
                        } else {
                            val newId = saveActiveInquiry(
                                locationName = reading.locationName,
                                latitude = reading.latitude,
                                longitude = reading.longitude,
                                listIds = emptyList(),
                                topLine = reading.dominantLines.firstOrNull()?.line?.label ?: "Open Cosmic Sky",
                                summary = reading.readingSummary,
                                resonanceScore = reading.overallResonanceScore,
                                category = reading.dominantTheme,
                                humanDesignInsights = reading.humanDesignAnalysis,
                                humanDesignScore = reading.humanDesignScore,
                                userNotes = notes,
                                vibeChecks = vibeChecks
                            )
                            activeLocationProfileInquiryId = newId
                        }
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar("Could not save: ${e.localizedMessage}")
                    }
                }
            },
            onOpenOnMap = { city ->
                activeLocationProfileName = null
                activeLocationProfileInquiryId = null
                targetTransportLocation = city
                currentTab = AppTab.MAP
            },
            onOpenChartOverlay = { city ->
                activeLocationProfileName = null
                activeLocationProfileInquiryId = null
                overlayDestinationForComparison = city
                showChartOverlayScreen = true
            },
            onAskAi = { reading ->
                activeLocationProfileName = null
                activeLocationProfileInquiryId = null
                activeAiPrompt = "Give me the unfiltered Lift & Grit breakdown for ${reading.locationName} (Score ${reading.overallResonanceScore}/100, top line ${reading.dominantLines.firstOrNull()?.line?.label ?: "Open Sky"}) — real highs, real friction, and how my Human Design handles it."
                currentTab = AppTab.AI
            }
        )
    }

    // Friend Compatibility & Shareable Trip Card Modal Sheet
    activeFriendReading?.let { reading ->
        ModalBottomSheet(
            onDismissRequest = { activeFriendReading = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CosmicDarkSurface
        ) {
            FriendCompatibilitySheet(
                userProfile = userProfile,
                friends = savedFriends,
                reading = reading,
                onAddFriend = { name, bDate, bTime, bCity, lat, lon, hdType, sun, rising ->
                    coroutineScope.launch {
                        try {
                            if (isLocalMode || remoteRepository == null) {
                                localRepository.saveFriend(
                                    name, bDate, bTime, bCity, lat, lon, hdType, sun, rising
                                )
                            } else {
                                remoteRepository.saveFriend(
                                    name, bDate, bTime, bCity, lat, lon, hdType, sun, rising
                                )
                            }
                            snackbarHostState.showSnackbar("Saved $name to your cosmic travel crew!")
                        } catch (e: Exception) {
                            snackbarHostState.showSnackbar("Could not save friend: ${e.localizedMessage}")
                        }
                    }
                },
                onDeleteFriend = { friendId ->
                    coroutineScope.launch {
                        try {
                            if (isLocalMode || remoteRepository == null) {
                                localRepository.deleteFriend(friendId)
                            } else {
                                remoteRepository.deleteFriend(friendId)
                            }
                        } catch (_: Exception) {}
                    }
                },
                onDismiss = { activeFriendReading = null }
            )
        }
    }

    // Auspicious Travel Dates & Daily Transit Alerts Modal Sheet
    activeDatesReading?.let { reading ->
        ModalBottomSheet(
            onDismissRequest = { activeDatesReading = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CosmicDarkSurface
        ) {
            AuspiciousDatesSheet(
                userProfile = userProfile,
                reading = reading,
                onPinDateToNotes = { win ->
                    coroutineScope.launch {
                        val pinNote = "★ ${win.dateRangeLabel}: ${win.windowTitle} (${win.peakScore}% Vibe)"
                        val matching = savedInquiries.firstOrNull {
                            it.locationName.equals(reading.locationName, ignoreCase = true)
                        }
                        try {
                            if (matching != null) {
                                val updatedNotes = listOfNotNull(
                                    matching.userNotes?.takeIf { it.isNotBlank() },
                                    pinNote
                                ).joinToString("\n")
                                val updated = matching.copy(userNotes = updatedNotes)
                                if (isLocalMode || remoteRepository == null) {
                                    localRepository.updateInquiry(updated)
                                } else {
                                    remoteRepository.updateInquiry(updated)
                                }
                            } else {
                                saveActiveInquiry(
                                    locationName = reading.locationName,
                                    latitude = reading.latitude,
                                    longitude = reading.longitude,
                                    listIds = emptyList(),
                                    topLine = reading.dominantLines.firstOrNull()?.line?.label ?: "Open Cosmic Sky",
                                    summary = reading.readingSummary,
                                    resonanceScore = reading.overallResonanceScore,
                                    category = reading.dominantTheme,
                                    humanDesignInsights = reading.humanDesignAnalysis,
                                    humanDesignScore = reading.humanDesignScore,
                                    userNotes = pinNote
                                )
                            }
                            snackbarHostState.showSnackbar("Pinned ${win.dateRangeLabel} to ${reading.locationName} notes!")
                        } catch (e: Exception) {
                            snackbarHostState.showSnackbar("Could not pin dates: ${e.localizedMessage}")
                        }
                    }
                },
                onTurnMapToCity = { city ->
                    activeDatesReading = null
                    targetTransportLocation = city
                    currentTab = AppTab.MAP
                },
                onDismiss = { activeDatesReading = null }
            )
        }
    }

    } else {
        // Interactive Cosmic Onboarding & Tutorial Walkthrough (First Launch or Replay)
        OnboardingScreen(
            userProfile = userProfile,
            canDismiss = isReplayingOnboarding,
            onDismiss = { isReplayingOnboarding = false },
            onCompleteOnboarding = { name, bDate, bTime, bCity, lat, lon, hdType, hdAuth, hdProf, hdEnv ->
                isReplayingOnboarding = false
                coroutineScope.launch {
                    try {
                        saveActiveProfile(
                            displayName = name,
                            email = userProfile?.email ?: if (!isLocalMode) Firebase.auth.currentUser?.email ?: "" else "",
                            birthDate = bDate,
                            birthTime = bTime,
                            birthCity = bCity,
                            birthLat = lat,
                            birthLon = lon,
                            hdType = hdType,
                            hdAuthority = hdAuth,
                            hdProfile = hdProf,
                            hdEnvironment = hdEnv,
                            onboardingCompleted = true
                        )
                        snackbarHostState.showSnackbar("Cosmic chart calibrated! Welcome to G Trippin'.")
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar("Could not complete onboarding: ${e.localizedMessage}")
                    }
                }
            }
        )
    }

    // Cosmic Almanac: Encyclopedia Tables, Ephemeris Generator & Electional Search Engine
    if (showCosmicAlmanac) {
        CosmicAlmanacScreen(
            userProfile = userProfile,
            onPreviewDateOnCycloMap = { dayOffset, targetCity ->
                showCosmicAlmanac = false
                targetCycloDayOffsetForMap = dayOffset
                if (targetCity != null) {
                    targetTransportLocation = targetCity
                }
                currentTab = AppTab.MAP
            },
            onClose = { showCosmicAlmanac = false }
        )
    }
}
