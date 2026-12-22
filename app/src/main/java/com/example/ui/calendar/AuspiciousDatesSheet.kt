package com.example.ui.calendar

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.astro.AuspiciousTravelWindow
import com.example.astro.CityLocation
import com.example.astro.HouseSystem
import com.example.astro.LocationReading
import com.example.astro.SynastryAndTimingEngine
import com.example.data.local.TransitAlertSettings
import com.example.data.local.UserPreferencesStore
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import com.example.util.DailyTransitWorker
import kotlinx.coroutines.launch

@Composable
fun AuspiciousDatesSheet(
    userProfile: UserProfile?,
    reading: LocationReading,
    onPinDateToNotes: ((AuspiciousTravelWindow) -> Unit)? = null,
    onTurnMapToCity: ((CityLocation) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { UserPreferencesStore(context) }
    val alertSettings by prefsStore.transitAlertSettings.collectAsStateWithLifecycle(
        initialValue = TransitAlertSettings()
    )
    val preferredHouseSystemName by prefsStore.preferredHouseSystemName.collectAsStateWithLifecycle(
        initialValue = HouseSystem.PLACIDUS.name
    )
    val houseSystem = remember(preferredHouseSystemName) {
        runCatching { HouseSystem.valueOf(preferredHouseSystemName) }.getOrDefault(HouseSystem.PLACIDUS)
    }

    var alertFeedback by remember { mutableStateOf<String?>(null) }
    var pendingTestPush by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch {
            if (granted) {
                if (pendingTestPush) {
                    pendingTestPush = false
                    DailyTransitWorker.sendTestAlertNow(context)
                    alertFeedback = "Queued instant WorkManager transit alert for your chart!"
                } else {
                    prefsStore.setDailyAlerts(true, alertSettings.alertHour, reading.locationName)
                    DailyTransitWorker.schedule(context, alertSettings.alertHour)
                    alertFeedback = "Daily cosmic alerts turned on for ${alertSettings.alertHour}:00!"
                }
            } else {
                pendingTestPush = false
                prefsStore.setDailyAlerts(false, alertSettings.alertHour)
                alertFeedback = "Notification permission denied—you can still browse today's transits below."
            }
        }
    }

    val dailyBriefing = remember(userProfile, reading.locationName, houseSystem) {
        SynastryAndTimingEngine.buildDailyTransitBriefing(
            userProfile = userProfile,
            focusCityName = reading.locationName,
            houseSystem = houseSystem
        )
    }

    val windows = remember(userProfile, reading) {
        SynastryAndTimingEngine.computeAuspiciousDates(
            userProfile = userProfile,
            lat = reading.latitude,
            lon = reading.longitude,
            locationName = reading.locationName
        )
    }

    val alertHours = listOf(8 to "8:00 AM", 9 to "9:00 AM", 12 to "12:00 PM", 18 to "6:00 PM")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("auspicious_dates_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Daily Transits & Timing • ${reading.locationName}",
            style = MaterialTheme.typography.headlineMedium,
            color = GoldLight
        )
        Text(
            text = "Live planetary aspects hitting your chart today (${dailyBriefing.dateLabel}) plus today's top auspicious destinations.",
            color = TextMuted,
            fontSize = 12.sp
        )

        // Daily Transit Alert WorkManager Control Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
            border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = GoldPrimary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Daily Transit Alert Service",
                                color = TextWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "WorkManager daily push at ${alertSettings.alertHour}:00 with your chart's top aspect & best cities",
                                color = Color(0xFFC7D2FE),
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = alertSettings.dailyAlertsEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        scope.launch {
                                            prefsStore.setDailyAlerts(true, alertSettings.alertHour, reading.locationName)
                                            DailyTransitWorker.schedule(context, alertSettings.alertHour)
                                            alertFeedback = "Daily WorkManager transit alerts active for ${alertSettings.alertHour}:00!"
                                        }
                                    } else {
                                        pendingTestPush = false
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    scope.launch {
                                        prefsStore.setDailyAlerts(true, alertSettings.alertHour, reading.locationName)
                                        DailyTransitWorker.schedule(context, alertSettings.alertHour)
                                        alertFeedback = "Daily WorkManager transit alerts active for ${alertSettings.alertHour}:00!"
                                    }
                                }
                            } else {
                                scope.launch {
                                    prefsStore.setDailyAlerts(false, alertSettings.alertHour)
                                    DailyTransitWorker.cancel(context)
                                    alertFeedback = "Daily transit alerts paused."
                                }
                            }
                        },
                        modifier = Modifier.testTag("daily_transit_alerts_switch")
                    )
                }

                // Alert Hour Picker Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daily Time:", color = GoldLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    alertHours.forEach { (hour, label) ->
                        FilterChip(
                            selected = alertSettings.alertHour == hour,
                            onClick = {
                                scope.launch {
                                    prefsStore.setDailyAlerts(alertSettings.dailyAlertsEnabled, hour, reading.locationName)
                                    if (alertSettings.dailyAlertsEnabled) {
                                        DailyTransitWorker.schedule(context, hour)
                                    }
                                    alertFeedback = "Preferred transit alert hour updated to $label."
                                }
                            },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                // Instant WorkManager Preview Push Button
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                DailyTransitWorker.sendTestAlertNow(context)
                                alertFeedback = "Pushed today's cosmic transit alert via WorkManager!"
                            } else {
                                pendingTestPush = true
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            DailyTransitWorker.sendTestAlertNow(context)
                            alertFeedback = "Pushed today's cosmic transit alert via WorkManager!"
                        }
                    },
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("send_test_transit_alert_button")
                ) {
                    Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Push Daily Alert Now (WorkManager)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (alertFeedback != null) {
            Text(
                text = alertFeedback!!,
                color = EmeraldEarth,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Section 1: Today's Planetary Transits Aspecting User's Birth Chart
        Text(
            text = "Today's Transits on Your Chart",
            color = GoldLight,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        dailyBriefing.transitAspects.take(3).forEach { asp ->
            val tColor = Color(asp.transitingPlanet.colorHex)
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                border = BorderStroke(1.dp, tColor.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${asp.transitingPlanet.symbol} ${asp.transitingPlanet.displayName} ${asp.aspect.displayName} Natal ${asp.natalPlanet.displayName}",
                            color = TextWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = tColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${"%.1f".format(asp.orbDeg)}° • ${asp.harmonyScore}%",
                                color = tColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = asp.summary,
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        // Section 2: Today's Most Auspicious Cities Globally
        Text(
            text = "Most Auspicious Cities Today",
            color = GoldLight,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        dailyBriefing.topCities.take(3).forEachIndexed { idx, cityEntry ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = if (idx == 0) 0.7f else 0.35f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = onTurnMapToCity != null) {
                        onTurnMapToCity?.invoke(cityEntry.city)
                    }
                    .testTag("auspicious_today_city_${cityEntry.city.name.lowercase()}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                color = GoldPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${cityEntry.city.name}, ${cityEntry.city.country}",
                                color = TextWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = cityEntry.activatedLineLabel,
                                color = MysticViolet,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${cityEntry.dailyScore}% Today",
                            color = EmeraldEarth,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = cityEntry.transitBoostReason,
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    if (onTurnMapToCity != null) {
                        FilledTonalButton(
                            onClick = { onTurnMapToCity(cityEntry.city) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = GoldPrimary.copy(alpha = 0.2f),
                                contentColor = GoldLight
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Turn Map to ${cityEntry.city.name}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Section 3: Forward-looking Auspicious Windows for Focused City
        Text(
            text = "Upcoming Travel Windows • ${reading.locationName}",
            color = GoldLight,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        windows.forEach { win ->
            val pColor = Color(win.activatingPlanet.colorHex)
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                border = BorderStroke(1.dp, pColor.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(win.dateRangeLabel, color = GoldPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(win.windowTitle, color = TextWhite, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(pColor.copy(alpha = 0.2f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${win.peakScore}% Vibe",
                                color = pColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "${win.activatingPlanet.symbol} ${win.activatingPlanet.displayName} ${win.angle.code} • Best for: ${win.bestFor}",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = win.cosmicWhy,
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )

                    if (onPinDateToNotes != null) {
                        OutlinedButton(
                            onClick = { onPinDateToNotes(win) },
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("pin_date_${win.startDateIso}")
                        ) {
                            Icon(Icons.Filled.EventAvailable, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pin Window to Location Notes",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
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
            Text("Close Calendar", color = TextMuted)
        }
    }
}
