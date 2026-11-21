package com.example.ui.friends

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
    val coroutineScope = rememberCoroutineScope()
    var selectedFriendId by remember(friends) { mutableStateOf(friends.firstOrNull()?.id) }
    var showAddForm by remember(friends) { mutableStateOf(friends.isEmpty()) }

    var friendName by remember { mutableStateOf("") }
    var friendDate by remember { mutableStateOf("1994-08-14") }
    var friendTime by remember { mutableStateOf("11:20") }
    var friendCity by remember { mutableStateOf("Los Angeles, USA") }

    var friendGeocoded by remember(friendCity) {
        mutableStateOf(GeocodingService.getCachedLocationOrNull(friendCity))
    }
    var isGeocodingFriend by remember { mutableStateOf(false) }

    LaunchedEffect(friendCity) {
        val query = friendCity.trim()
        if (query.length < 2) {
            isGeocodingFriend = false
            return@LaunchedEffect
        }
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
                        modifier = Modifier.fillMaxWidth().testTag("friend_name_input")
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = friendDate,
                            onValueChange = { friendDate = it },
                            label = { Text("Birth Date") },
                            singleLine = true,
                            modifier = Modifier.weight(1.1f).testTag("friend_date_input")
                        )
                        OutlinedTextField(
                            value = friendTime,
                            onValueChange = { friendTime = it },
                            label = { Text("Time") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f).testTag("friend_time_input")
                        )
                    }

                    OutlinedTextField(
                        value = friendCity,
                        onValueChange = { friendCity = it },
                        label = { Text("Birth City (Auto Lat/Lon)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("friend_city_input")
                    )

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
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(match.headline, color = GoldPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("share_friend_trip_card_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Cosmic Trip Card", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        TextButton(
            onClick = onDismiss,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Done", color = TextMuted)
        }
    }
}
