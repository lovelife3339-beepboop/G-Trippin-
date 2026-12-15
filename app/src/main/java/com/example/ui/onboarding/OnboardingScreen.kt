package com.example.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AngleType
import com.example.astro.AstrocartographyEngine
import com.example.astro.BirthChartCalculator
import com.example.astro.PlanetType
import com.example.data.model.UserProfile
import com.example.data.remote.GeocodedLocation
import com.example.data.remote.GeocodingService
import com.example.ui.theme.*
import com.example.util.rememberDeviceGpsRequester
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

@Composable
fun OnboardingScreen(
    userProfile: UserProfile?,
    canDismiss: Boolean = false,
    onDismiss: () -> Unit = {},
    onCompleteOnboarding: (
        displayName: String,
        birthDate: String,
        birthTime: String,
        birthCity: String,
        birthLat: Double,
        birthLon: Double,
        hdType: String,
        hdAuthority: String,
        hdProfile: String,
        hdEnvironment: String
    ) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var step by rememberSaveable { mutableIntStateOf(0) }

    BackHandler(enabled = step > 0 || canDismiss) {
        if (step > 0) step-- else if (canDismiss) onDismiss()
    }

    var hasUserEdited by rememberSaveable { mutableStateOf(false) }
    var lastSeededUserId by rememberSaveable { mutableStateOf<String?>(null) }

    var displayName by rememberSaveable {
        mutableStateOf(userProfile?.displayName?.takeIf { it.isNotBlank() } ?: "Cosmic Explorer")
    }
    var birthDate by rememberSaveable {
        mutableStateOf(userProfile?.birthDate?.takeIf { it.isNotBlank() } ?: "1995-06-21")
    }
    var birthTime by rememberSaveable {
        mutableStateOf(userProfile?.birthTime?.takeIf { it.isNotBlank() } ?: "14:30")
    }
    var birthCity by rememberSaveable {
        mutableStateOf(userProfile?.birthCity?.takeIf { it.isNotBlank() } ?: "New York, USA")
    }

    LaunchedEffect(userProfile?.userId, userProfile?.displayName, userProfile?.birthDate, userProfile?.birthTime, userProfile?.birthCity) {
        val profile = userProfile ?: return@LaunchedEffect
        val key = "${profile.userId}|${profile.displayName}|${profile.birthDate}|${profile.birthTime}|${profile.birthCity}"
        if (!hasUserEdited && lastSeededUserId != key) {
            lastSeededUserId = key
            profile.displayName.takeIf { it.isNotBlank() }?.let { displayName = it }
            profile.birthDate?.takeIf { it.isNotBlank() }?.let { birthDate = it }
            profile.birthTime?.takeIf { it.isNotBlank() }?.let { birthTime = it }
            profile.birthCity?.takeIf { it.isNotBlank() }?.let { birthCity = it }
        }
    }

    var geocodedLocation by remember(birthCity) {
        mutableStateOf(GeocodingService.getCachedLocationOrNull(birthCity))
    }
    var isGeocoding by remember { mutableStateOf(false) }
    var gpsStatusMessage by remember { mutableStateOf<String?>(null) }

    val gpsRequester = rememberDeviceGpsRequester(
        onResult = { gps ->
            gpsStatusMessage = null
            birthCity = gps.geocodedLocation.displayName
            geocodedLocation = gps.geocodedLocation
        },
        onError = { err ->
            gpsStatusMessage = err
        }
    )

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

    val autoCoords by remember(birthCity, geocodedLocation) {
        derivedStateOf {
            geocodedLocation?.let { Pair(it.latitude, it.longitude) }
                ?: BirthChartCalculator.resolveCoordinates(birthCity)
        }
    }
    val hdResult by remember(birthDate, birthTime, birthCity, autoCoords) {
        derivedStateOf {
            BirthChartCalculator.calculateHumanDesign(
                birthDate = birthDate,
                birthTime = birthTime,
                birthCity = birthCity,
                birthLat = autoCoords.first,
                birthLon = autoCoords.second
            )
        }
    }

    var demoVisiblePlanets by remember {
        mutableStateOf(setOf(PlanetType.SUN, PlanetType.VENUS, PlanetType.JUPITER, PlanetType.MARS))
    }

    Surface(
        color = CosmicDarkBackground,
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_screen")
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(CosmicDarkBackground, Color(0xFF151238), CosmicDarkSurface)
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Progress & Header
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "G TRIPPIN' WALKTHROUGH",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (canDismiss) {
                            TextButton(
                                onClick = onDismiss,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .testTag("onboarding_close_button")
                            ) {
                                Text("Close", color = TextMuted)
                            }
                        } else {
                            Text(
                                text = "Step ${step + 1} of 4",
                                color = GoldPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        (0..3).forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (idx <= step) GoldPrimary else CosmicBorder)
                            )
                        }
                    }
                }

                // Animated Center Content
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                        label = "onboarding_step"
                    ) { currentStep ->
                        when (currentStep) {
                            0 -> OnboardingStepOnePrimer()
                            1 -> OnboardingStepTwoCalibration(
                                displayName = displayName,
                                onNameChange = { hasUserEdited = true; displayName = it },
                                birthDate = birthDate,
                                onDateChange = { hasUserEdited = true; birthDate = it },
                                birthTime = birthTime,
                                onTimeChange = { hasUserEdited = true; birthTime = it },
                                birthCity = birthCity,
                                onCityChange = { hasUserEdited = true; birthCity = it },
                                coords = autoCoords,
                                geocodedLocation = geocodedLocation,
                                isGeocoding = isGeocoding,
                                isLocatingGps = gpsRequester.isLocating,
                                gpsStatusMessage = gpsStatusMessage,
                                onRequestPhoneGps = {
                                    hasUserEdited = true
                                    gpsRequester.requestGps()
                                }
                            )
                            2 -> OnboardingStepThreeSandbox(
                                demoVisiblePlanets = demoVisiblePlanets,
                                onTogglePlanet = { planet ->
                                    demoVisiblePlanets = if (planet in demoVisiblePlanets) {
                                        demoVisiblePlanets - planet
                                    } else {
                                        demoVisiblePlanets + planet
                                    }
                                }
                            )
                            else -> OnboardingStepFourHumanDesign(
                                birthCity = birthCity,
                                coords = autoCoords,
                                hdType = hdResult.type,
                                hdAuthority = hdResult.authority,
                                hdProfile = hdResult.profile,
                                hdEnvironment = hdResult.environment,
                                brunchBreakdown = hdResult.brunchBreakdown
                            )
                        }
                    }
                }

                // Bottom Stepper Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step-- },
                            border = BorderStroke(1.dp, CosmicBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(0.85f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("onboarding_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Back",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (step < 3) {
                                step++
                            } else {
                                val finalName = displayName.trim().ifBlank { "Cosmic Traveler" }
                                val finalDate = birthDate.trim().ifBlank { "1995-06-21" }
                                val finalTime = birthTime.trim().ifBlank { "14:30" }
                                val finalCity = birthCity.trim().ifBlank { "New York, USA" }
                                coroutineScope.launch {
                                    val resolved = GeocodingService.geocode(finalCity, context = context)
                                    val hd = BirthChartCalculator.calculateHumanDesign(
                                        birthDate = finalDate,
                                        birthTime = finalTime,
                                        birthCity = finalCity,
                                        birthLat = resolved.latitude,
                                        birthLon = resolved.longitude
                                    )
                                    onCompleteOnboarding(
                                        finalName,
                                        finalDate,
                                        finalTime,
                                        finalCity,
                                        resolved.latitude,
                                        resolved.longitude,
                                        hd.type,
                                        hd.authority,
                                        hd.profile,
                                        hd.environment
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = CosmicDarkBackground
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.45f)
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag(if (step < 3) "onboarding_next_button" else "onboarding_finish_button")
                    ) {
                        Text(
                            text = if (step < 3) "Next Step" else "Launch Map",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = if (step < 3) Icons.AutoMirrored.Filled.ArrowForward else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepOnePrimer() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Astrocartography, Explained Over Brunch",
            style = MaterialTheme.typography.headlineLarge,
            color = GoldLight
        )
        Text(
            text = "Ever land in a random city and immediately feel like the main character—or weirdly exhausted for no reason? That's your planetary lines talking.",
            color = TextWhite,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )

        val angleCards = listOf(
            Triple("MC (Midheaven)", "Your Career Spotlight", "Where bosses remember your name, creative launches pop off, and promotions find you.") to GoldPrimary,
            Triple("IC (Imum Coeli)", "Your Cozy Home Base", "Where apartments feel like warm linen, your nervous system relaxes, and Sunday resets hit deepest.") to AzureMercury,
            Triple("AC (Ascendant)", "Your First Impression", "How people read your energy the second you walk into a cafe—an instant confidence boost.") to EmeraldEarth,
            Triple("DC (Descendant)", "Your Relationship Magnet", "Where close friends, romance, and great creative partners seem to find you effortlessly.") to RoseVenus
        )

        angleCards.forEach { (info, accent) ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("${info.first} — ${info.second}", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(info.third, color = Color(0xFFE2E8F0), fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepTwoCalibration(
    displayName: String,
    onNameChange: (String) -> Unit,
    birthDate: String,
    onDateChange: (String) -> Unit,
    birthTime: String,
    onTimeChange: (String) -> Unit,
    birthCity: String,
    onCityChange: (String) -> Unit,
    coords: Pair<Double, Double>,
    geocodedLocation: GeocodedLocation? = null,
    isGeocoding: Boolean = false,
    isLocatingGps: Boolean = false,
    gpsStatusMessage: String? = null,
    onRequestPhoneGps: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Add Your Birth Details",
            style = MaterialTheme.typography.headlineLarge,
            color = GoldLight
        )
        Text(
            text = "Enter your birth date, exact time, and birthplace. We automatically pinpoint your coordinates and draw your personal lines across the globe.",
            color = TextMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        OutlinedTextField(
            value = displayName,
            onValueChange = onNameChange,
            label = { Text("Your Name") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = CosmicBorder),
            modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = birthDate,
                onValueChange = onDateChange,
                label = { Text("Birth Date (YYYY-MM-DD)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Right) }
                ),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = CosmicBorder),
                modifier = Modifier.weight(1.15f).testTag("onboarding_date_input")
            )
            OutlinedTextField(
                value = birthTime,
                onValueChange = onTimeChange,
                label = { Text("Time (HH:MM)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = CosmicBorder),
                modifier = Modifier.weight(0.85f).testTag("onboarding_time_input")
            )
        }

        OutlinedTextField(
            value = birthCity,
            onValueChange = onCityChange,
            label = { Text("Birth City, State & Country") },
            placeholder = { Text("e.g. Jackson, Mississippi or Lagos, Nigeria") },
            leadingIcon = { Icon(Icons.Filled.LocationCity, contentDescription = null, tint = GoldPrimary) },
            trailingIcon = {
                if (birthCity.isNotEmpty()) {
                    IconButton(onClick = { onCityChange("") }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Clear city",
                            tint = TextMuted
                        )
                    }
                }
            },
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
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GoldPrimary, unfocusedBorderColor = CosmicBorder),
            modifier = Modifier.fillMaxWidth().testTag("onboarding_city_input")
        )

        OutlinedButton(
            onClick = {
                focusManager.clearFocus()
                onRequestPhoneGps()
            },
            border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("onboarding_use_gps_button")
        ) {
            if (isLocatingGps) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldEarth)
            } else {
                Icon(Icons.Filled.MyLocation, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isLocatingGps) "Getting Phone GPS Coordinates..." else "Can't find country/city? Use Phone GPS",
                color = EmeraldEarth,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }

        gpsStatusMessage?.let { msg ->
            Text(text = msg, color = RoseVenus, fontSize = 11.sp)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("New York, USA", "Los Angeles, USA", "London, UK", "Tokyo, Japan", "Paris, France").forEach { city ->
                FilterChip(
                    selected = birthCity.equals(city, ignoreCase = true),
                    onClick = { onCityChange(city) },
                    label = { Text(city.substringBefore(","), fontSize = 12.sp) }
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = GoldPrimary.copy(alpha = 0.14f)),
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isGeocoding) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = GoldPrimary)
                } else {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, tint = GoldPrimary)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGeocoding) "GEOCODING LOCATION..." else "GEOCODED COORDINATES",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldLight
                    )
                    Text(
                        text = "${"%.4f".format(coords.first)}° Lat, ${"%.4f".format(coords.second)}° Lon",
                        color = TextWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    geocodedLocation?.let { loc ->
                        Text(
                            text = "${loc.shortLabel} • ${loc.source.label}",
                            color = TextMuted,
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepThreeSandbox(
    demoVisiblePlanets: Set<PlanetType>,
    onTogglePlanet: (PlanetType) -> Unit
) {
    val demoPlanets = listOf(PlanetType.SUN, PlanetType.VENUS, PlanetType.JUPITER, PlanetType.MARS)
    val demoLines = remember { AstrocartographyEngine.calculateAllLines(42.0) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "De-Clutter Your Cosmic Map",
            style = MaterialTheme.typography.headlineLarge,
            color = GoldLight
        )
        Text(
            text = "40 planetary lines at once can look like cosmic spaghetti. Tap the planet chips below to toggle lines on or off anytime.",
            color = TextMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
            border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "INTERACTIVE SANDBOX (${demoVisiblePlanets.size}/4 ACTIVE)",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldLight
                )
                Spacer(modifier = Modifier.height(10.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CosmicDarkBackground)
                ) {
                    val w = size.width
                    val h = size.height
                    drawLine(CosmicBorder.copy(alpha = 0.4f), Offset(0f, h / 2f), Offset(w, h / 2f), 1.dp.toPx())
                    drawLine(CosmicBorder.copy(alpha = 0.4f), Offset(w / 2f, 0f), Offset(w / 2f, h), 1.dp.toPx())

                    demoLines.filter { it.planet in demoVisiblePlanets }.forEach { line ->
                        val color = Color(line.planet.colorHex).copy(alpha = 0.88f)
                        when (line.angle) {
                            AngleType.MC, AngleType.IC -> {
                                val x = ((line.longitudeAtEquator + 180.0) / 360.0).toFloat() * w
                                drawLine(color, Offset(x, 0f), Offset(x, h), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            }
                            AngleType.AC, AngleType.DC -> {
                                val path = Path()
                                var first = true
                                for (latDeg in -75..75 step 10) {
                                    val lat = latDeg.toDouble()
                                    val lon = if (line.angle == AngleType.AC) {
                                        AstrocartographyEngine.normalizeLongitude(line.longitudeAtEquator + 35.0 * sin(Math.toRadians(lat)))
                                    } else {
                                        AstrocartographyEngine.normalizeLongitude(line.longitudeAtEquator - 35.0 * sin(Math.toRadians(lat)))
                                    }
                                    val cx = ((lon + 180.0) / 360.0).toFloat() * w
                                    val cy = ((90.0 - lat) / 180.0).toFloat() * h
                                    if (first) {
                                        path.moveTo(cx, cy)
                                        first = false
                                    } else {
                                        path.lineTo(cx, cy)
                                    }
                                }
                                drawPath(path, color = color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    demoPlanets.forEach { planet ->
                        val active = planet in demoVisiblePlanets
                        FilterChip(
                            selected = active,
                            onClick = { onTogglePlanet(planet) },
                            label = { Text("${planet.symbol} ${planet.displayName}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(planet.colorHex),
                                selectedLabelColor = Color.Black
                            ),
                            modifier = Modifier.testTag("onboarding_toggle_${planet.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepFourHumanDesign(
    birthCity: String,
    coords: Pair<Double, Double>,
    hdType: String,
    hdAuthority: String,
    hdProfile: String,
    hdEnvironment: String,
    brunchBreakdown: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Your Human Design Cheat Sheet",
            style = MaterialTheme.typography.headlineLarge,
            color = GoldLight
        )
        Text(
            text = "Using your birth details in $birthCity (${"%.2f".format(coords.first)}°, ${"%.2f".format(coords.second)}°), here is how you're wired in plain English:",
            color = TextMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
            border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = CosmicDarkSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("BATTERY TYPE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(hdType, color = GoldPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("How your energy flows", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Surface(
                        color = CosmicDarkSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("DECISION STYLE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(hdAuthority, color = MysticViolet, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("How you know what fits", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = CosmicDarkSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("PERSONALITY STYLE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(hdProfile, color = EmeraldEarth, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Your social & solo rhythm", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Surface(
                        color = CosmicDarkSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("BEST SPACES", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(hdEnvironment, color = AzureMercury, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("Where you recharge fast", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                }

                HorizontalDivider(color = CosmicBorder)

                Text(
                    text = brunchBreakdown,
                    color = TextWhite,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}
