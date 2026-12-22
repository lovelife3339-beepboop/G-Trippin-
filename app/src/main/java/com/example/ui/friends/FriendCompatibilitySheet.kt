package com.example.ui.friends

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.BirthChartCalculator
import com.example.astro.LocationReading
import com.example.astro.PlanetType
import com.example.astro.SynastryAndTimingEngine
import com.example.data.model.FriendProfile
import com.example.data.model.UserProfile
import com.example.data.remote.GeocodingService
import com.example.ui.theme.*
import com.example.util.TripExportEngine
import com.example.util.rememberDeviceGpsRequester
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FriendCompatibilitySheet(
    userProfile: UserProfile?,
    friends: List<FriendProfile>,
    reading: LocationReading,
    onAddFriend: (
        name: String,
        birthDate: String,
        birthTime: String,
        birthCity: String,
        birthLat: Double,
        birthLon: Double,
        hdType: String,
        sunSign: String,
        risingSign: String
    ) -> Unit,
    onDeleteFriend: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    var selectedFriendId by rememberSaveable { mutableStateOf(friends.firstOrNull()?.id) }
    var showAddForm by rememberSaveable { mutableStateOf(friends.isEmpty()) }
    var hasSyncedInitialFriends by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(friends) {
        if (selectedFriendId == null || friends.none { it.id == selectedFriendId }) {
            selectedFriendId = friends.firstOrNull()?.id
        }
        if (!hasSyncedInitialFriends && friends.isEmpty()) {
            showAddForm = true
        }
        hasSyncedInitialFriends = true
    }

    var friendName by rememberSaveable { mutableStateOf("") }
    var friendDate by rememberSaveable { mutableStateOf("1994-08-14") }
    var friendTime by rememberSaveable { mutableStateOf("11:20") }
    var friendCity by rememberSaveable { mutableStateOf("Los Angeles, USA") }

    var friendGeocoded by remember {
        mutableStateOf(GeocodingService.getCachedLocationOrNull(friendCity))
    }
    var isGeocodingFriend by remember { mutableStateOf(false) }

    val friendGpsRequester = rememberDeviceGpsRequester(
        onResult = { gps ->
            friendCity = gps.geocodedLocation.displayName
            friendGeocoded = gps.geocodedLocation
        }
    )

    LaunchedEffect(friendCity) {
        val query = friendCity.trim()
        if (query.length < 2) {
            isGeocodingFriend = false
            return@LaunchedEffect
        }
        GeocodingService.getCachedLocationOrNull(query)?.let { friendGeocoded = it }
        isGeocodingFriend = true
        delay(450L)
        val resolved = GeocodingService.geocode(query, context = context)
        if (friendCity.trim() == query) {
            friendGeocoded = resolved
            isGeocodingFriend = false
        }
    }

    val friendCoords by remember(friendCity, friendGeocoded) {
        derivedStateOf {
            friendGeocoded?.let { Pair(it.latitude, it.longitude) }
                ?: BirthChartCalculator.resolveCoordinates(friendCity)
        }
    }

    val selectedFriend = friends.firstOrNull { it.id == selectedFriendId } ?: friends.firstOrNull()
    val report = remember(userProfile, selectedFriend, reading) {
        selectedFriend?.let {
            SynastryAndTimingEngine.computeFriendCompatibility(
                userProfile = userProfile,
                friend = it,
                lat = reading.latitude,
                lon = reading.longitude,
                locationName = reading.locationName
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("friend_compatibility_sheet"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Crew Compatibility • ${reading.locationName}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = GoldLight
                )
                Text(
                    text = "See how your chart & a friend's chart mix in the same city",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = { showAddForm = !showAddForm },
                modifier = Modifier.testTag("toggle_add_friend_button")
            ) {
                Icon(
                    imageVector = if (showAddForm) Icons.Filled.Close else Icons.Filled.PersonAdd,
                    contentDescription = if (showAddForm) "Close add friend form" else "Add a friend",
                    tint = GoldPrimary
                )
            }
        }

        // Friend Selector Chips
        if (friends.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                friends.forEach { friend ->
                    val isSelected = selectedFriend?.id == friend.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFriendId = friend.id },
                        label = { Text("${friend.name} (${friend.sunSign ?: "Chart"})") },
                        trailingIcon = {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "Delete ${friend.name}",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onDeleteFriend(friend.id) }
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MysticViolet,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("friend_chip_${friend.id}")
                    )
                }
            }
        }

        // Add Friend Form
        if (showAddForm) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add a Travel Bestie", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    OutlinedTextField(
                        value = friendName,
                        onValueChange = { friendName = it },
                        label = { Text("Friend's Name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("friend_name_input")
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = friendDate,
                            onValueChange = { friendDate = it },
                            label = { Text("Birth Date") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Right) }
                            ),
                            modifier = Modifier.weight(1.1f).testTag("friend_date_input")
                        )
                        OutlinedTextField(
                            value = friendTime,
                            onValueChange = { friendTime = it },
                            label = { Text("Time") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            modifier = Modifier.weight(0.9f).testTag("friend_time_input")
                        )
                    }

                    OutlinedTextField(
                        value = friendCity,
                        onValueChange = { friendCity = it },
                        label = { Text("Birth City (Auto Lat/Lon)") },
                        trailingIcon = {
                            if (friendCity.isNotEmpty()) {
                                IconButton(onClick = { friendCity = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear birth city", tint = TextMuted)
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("friend_city_input")
                    )

                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            friendGpsRequester.requestGps()
                        },
                        border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("friend_use_gps_button")
                    ) {
                        if (friendGpsRequester.isLocating) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldEarth)
                        } else {
                            Icon(Icons.Filled.MyLocation, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (friendGpsRequester.isLocating) "Detecting GPS Coordinates..." else "Use Phone GPS Coordinates",
                            color = EmeraldEarth,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = if (isGeocodingFriend) {
                            "Geocoding \"$friendCity\"..."
                        } else {
                            "Geocoded: ${"%.4f".format(friendCoords.first)}°, ${"%.4f".format(friendCoords.second)}°${friendGeocoded?.let { " • ${it.source.label}" } ?: ""}"
                        },
                        color = GoldLight,
                        fontSize = 11.sp
                    )

                    Button(
                        onClick = {
                            val cleanName = friendName.trim().ifBlank { "Travel Bestie" }
                            coroutineScope.launch {
                                isGeocodingFriend = true
                                val resolved = GeocodingService.geocode(friendCity, context = context)
                                friendGeocoded = resolved
                                isGeocodingFriend = false
                                val chart = BirthChartCalculator.calculateChart(
                                    birthDate = friendDate,
                                    birthTime = friendTime,
                                    birthCity = friendCity,
                                    birthLat = resolved.latitude,
                                    birthLon = resolved.longitude,
                                    timeZoneIdOverride = resolved.timeZoneId
                                )
                                val sun = chart.placements.firstOrNull { it.planet == PlanetType.SUN }?.sign?.displayName ?: "Sun"
                                onAddFriend(
                                    cleanName,
                                    friendDate,
                                    friendTime,
                                    friendCity,
                                    resolved.latitude,
                                    resolved.longitude,
                                    chart.humanDesignType,
                                    sun,
                                    chart.risingSign.displayName
                                )
                                friendName = ""
                                showAddForm = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("save_friend_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Calculate & Save Friend", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Synastry Matrix Report
        if (report != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SYNASTRY DESTINATION SCORE", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                            Text(
                                text = "You × ${report.friendName}",
                                color = TextWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${report.combinedScore}",
                                color = GoldPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = CosmicDarkSurface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("YOU (${report.userScore}/100)", color = GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(report.userSummaryTag, color = TextWhite, fontSize = 11.sp)
                            }
                        }
                        Surface(
                            color = CosmicDarkSurface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("${report.friendName.uppercase()} (${report.friendScore}/100)", color = RoseVenus, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(report.friendSummaryTag, color = TextWhite, fontSize = 11.sp)
                            }
                        }
                    }

                    Text(report.brunchVerdict, color = TextWhite, fontSize = 13.sp, lineHeight = 19.sp)

                    Surface(
                        color = CosmicDarkSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("🧘 ${report.hdDynamicTitle}", color = MysticViolet, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(report.hdDynamicExplanation, color = Color(0xFFDDD6FE), fontSize = 12.sp, lineHeight = 17.sp)
                        }
                    }

                    if (report.sharedLines.isNotEmpty()) {
                        Text("Shared Planetary Line Crossings", color = GoldLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        report.sharedLines.forEach { match ->
                            Surface(
                                color = CosmicDarkSurface,
                                border = BorderStroke(1.dp, CosmicBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = match.headline,
                                            color = GoldPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("${match.harmonyRating}%", color = EmeraldEarth, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(match.brunchSummary, color = Color(0xFFE2E8F0), fontSize = 11.sp, lineHeight = 16.sp)
                                }
                            }
                        }
                    }

                    Text("Green Flags ✨", color = EmeraldEarth, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    report.greenFlags.forEach { flag ->
                        Text("• $flag", color = Color(0xFFD1FAE5), fontSize = 12.sp, lineHeight = 17.sp)
                    }

                    Text("Travel Friction Watch-Outs ⚡", color = Color(0xFFF97316), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    report.travelFriction.forEach { warn ->
                        Text("• $warn", color = Color(0xFFFED7AA), fontSize = 12.sp, lineHeight = 17.sp)
                    }

                    Button(
                        onClick = {
                            TripExportEngine.shareTripCardImage(
                                context = context,
                                userName = userProfile?.displayName ?: "Explorer",
                                reading = reading,
                                friendReport = report
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoseVenus, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("share_friend_trip_card_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Cosmic Trip Card", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        TextButton(
            onClick = onDismiss,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .defaultMinSize(minHeight = 48.dp)
        ) {
            Text("Done", color = TextMuted)
        }
    }
}
