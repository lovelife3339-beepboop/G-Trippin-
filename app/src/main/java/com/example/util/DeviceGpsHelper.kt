package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.data.remote.GeocodedLocation
import com.example.data.remote.GeocodingService
import com.example.ui.theme.CosmicDarkBackground
import com.example.ui.theme.CosmicDarkSurface
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class DeviceGpsResult(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    val isPrecise: Boolean,
    val providerName: String,
    val geocodedLocation: GeocodedLocation
) {
    val formattedCoordinates: String
        get() = "${"%.5f".format(Locale.US, latitude)}°, ${"%.5f".format(Locale.US, longitude)}°"
}

sealed class DeviceGpsOutcome {
    data class Success(val result: DeviceGpsResult) : DeviceGpsOutcome()
    data object PermissionRequired : DeviceGpsOutcome()
    data class LocationServicesDisabled(val message: String) : DeviceGpsOutcome()
    data class Unavailable(val message: String) : DeviceGpsOutcome()
}

object DeviceGpsHelper {

    val LOCATION_PERMISSIONS = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    fun hasAnyLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasFineLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    suspend fun fetchCurrentLocation(context: Context): DeviceGpsOutcome {
        if (!hasAnyLocationPermission(context)) {
            return DeviceGpsOutcome.PermissionRequired
        }
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return DeviceGpsOutcome.Unavailable("Location service is unavailable on this device.")

        val hasFine = hasFineLocationPermission(context)

        // Check freshest cached location first in case GPS hardware just had a lock (< 90 seconds old)
        val cachedBest = findBestLastKnownLocation(locationManager)
        val nowMs = System.currentTimeMillis()
        if (cachedBest != null && (nowMs - cachedBest.time) in 0..90_000L) {
            val geocoded = GeocodingService.reverseGeocode(
                lat = cachedBest.latitude,
                lon = cachedBest.longitude,
                context = context
            )
            return DeviceGpsOutcome.Success(
                DeviceGpsResult(
                    latitude = cachedBest.latitude,
                    longitude = cachedBest.longitude,
                    accuracyMeters = if (cachedBest.hasAccuracy()) cachedBest.accuracy else null,
                    isPrecise = hasFine && (cachedBest.provider == LocationManager.GPS_PROVIDER || (cachedBest.hasAccuracy() && cachedBest.accuracy <= 120f)),
                    providerName = cachedBest.provider ?: "gps",
                    geocodedLocation = geocoded
                )
            )
        }

        if (!isLocationEnabled(context)) {
            return if (cachedBest != null) {
                val geocoded = GeocodingService.reverseGeocode(cachedBest.latitude, cachedBest.longitude, context)
                DeviceGpsOutcome.Success(
                    DeviceGpsResult(
                        latitude = cachedBest.latitude,
                        longitude = cachedBest.longitude,
                        accuracyMeters = if (cachedBest.hasAccuracy()) cachedBest.accuracy else null,
                        isPrecise = hasFine,
                        providerName = cachedBest.provider ?: "cached",
                        geocodedLocation = geocoded
                    )
                )
            } else {
                DeviceGpsOutcome.LocationServicesDisabled(
                    "Phone GPS / Location is turned off in device settings."
                )
            }
        }

        // Request an active fix from the best enabled provider
        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (runCatching { locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)) {
                    add(LocationManager.FUSED_PROVIDER)
                }
            }
            if (hasFine && runCatching { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (runCatching { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }

        var freshLocation: Location? = null
        for (provider in candidateProviders) {
            freshLocation = requestSingleFix(context, locationManager, provider, timeoutMs = 6_000L)
            if (freshLocation != null) break
        }

        val finalLocation = freshLocation ?: findBestLastKnownLocation(locationManager)
            ?: return DeviceGpsOutcome.Unavailable(
                "Could not lock onto a GPS fix yet. Try stepping near a window or entering lat/lon directly."
            )

        val geocoded = GeocodingService.reverseGeocode(
            lat = finalLocation.latitude,
            lon = finalLocation.longitude,
            context = context
        )
        return DeviceGpsOutcome.Success(
            DeviceGpsResult(
                latitude = finalLocation.latitude,
                longitude = finalLocation.longitude,
                accuracyMeters = if (finalLocation.hasAccuracy()) finalLocation.accuracy else null,
                isPrecise = hasFine && (finalLocation.provider == LocationManager.GPS_PROVIDER ||
                    (finalLocation.hasAccuracy() && finalLocation.accuracy <= 120f)),
                providerName = finalLocation.provider ?: "gps",
                geocodedLocation = geocoded
            )
        )
    }

    @SuppressLint("MissingPermission")
    private fun findBestLastKnownLocation(locationManager: LocationManager): Location? {
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        var best: Location? = null
        for (provider in providers) {
            val candidate = runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || candidate.time > best.time) {
                best = candidate
            }
        }
        return best
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private suspend fun requestSingleFix(
        context: Context,
        locationManager: LocationManager,
        provider: String,
        timeoutMs: Long
    ): Location? = withContext(Dispatchers.Main) {
        withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { cont ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val cancelSignal = CancellationSignal()
                    cont.invokeOnCancellation { cancelSignal.cancel() }
                    try {
                        locationManager.getCurrentLocation(
                            provider,
                            cancelSignal,
                            ContextCompat.getMainExecutor(context)
                        ) { loc ->
                            if (cont.isActive) cont.resume(loc)
                        }
                    } catch (_: SecurityException) {
                        if (cont.isActive) cont.resume(null)
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                } else {
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            runCatching { locationManager.removeUpdates(this) }
                            if (cont.isActive) cont.resume(location)
                        }

                        @Deprecated("Deprecated in API 29")
                        override fun onStatusChanged(p: String?, status: Int, extras: Bundle?) {}
                        override fun onProviderEnabled(p: String) {}
                        override fun onProviderDisabled(p: String) {}
                    }
                    cont.invokeOnCancellation {
                        runCatching { locationManager.removeUpdates(listener) }
                    }
                    try {
                        locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    } catch (_: SecurityException) {
                        if (cont.isActive) cont.resume(null)
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        }
    }

    fun openAppLocationSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openDeviceLocationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Stable
class DeviceGpsRequester(
    val isLocating: Boolean,
    val lastError: String?,
    val requestGps: () -> Unit
)

@Composable
fun rememberDeviceGpsRequester(
    onResult: (DeviceGpsResult) -> Unit,
    onError: ((String) -> Unit)? = null
): DeviceGpsRequester {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val latestOnResult by rememberUpdatedState(onResult)
    val latestOnError by rememberUpdatedState(onError)

    var isLocating by remember { mutableStateOf(false) }
    var lastError by remember { mutableStateOf<String?>(null) }
    var showRationaleDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showGpsDisabledDialog by remember { mutableStateOf(false) }

    fun runLocationFetch() {
        coroutineScope.launch {
            isLocating = true
            lastError = null
            when (val outcome = DeviceGpsHelper.fetchCurrentLocation(context)) {
                is DeviceGpsOutcome.Success -> {
                    latestOnResult(outcome.result)
                }
                DeviceGpsOutcome.PermissionRequired -> {
                    showRationaleDialog = true
                }
                is DeviceGpsOutcome.LocationServicesDisabled -> {
                    lastError = outcome.message
                    showGpsDisabledDialog = true
                    latestOnError?.invoke(outcome.message)
                }
                is DeviceGpsOutcome.Unavailable -> {
                    lastError = outcome.message
                    latestOnError?.invoke(outcome.message)
                }
            }
            isLocating = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            runLocationFetch()
        } else {
            val activity = context.findActivity()
            val canAskAgain = activity != null && (
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity, Manifest.permission.ACCESS_FINE_LOCATION
                ) || ActivityCompat.shouldShowRequestPermissionRationale(
                    activity, Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
            if (canAskAgain) {
                showRationaleDialog = true
            } else {
                showSettingsDialog = true
            }
        }
    }

    if (showRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showRationaleDialog = false },
            containerColor = CosmicDarkSurface,
            title = { Text("Enable GPS Location Permission", color = GoldLight) },
            text = {
                Text(
                    "Allow G Trippin' to access your phone's GPS coordinates while you use the app so you can pull exact latitude & longitude (and detect your town or country) even when search can't find your spot.",
                    color = TextWhite
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRationaleDialog = false
                        permissionLauncher.launch(DeviceGpsHelper.LOCATION_PERMISSIONS)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = CosmicDarkBackground
                    )
                ) {
                    Text("Allow GPS")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRationaleDialog = false }) {
                    Text("Not Now", color = TextMuted)
                }
            }
        )
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = CosmicDarkSurface,
            title = { Text("Location Permission Turned Off", color = GoldLight) },
            text = {
                Text(
                    "Location permission was denied for G Trippin'. Open App Settings -> Permissions -> Location and choose Precise (or Approximate) while using the app to get your GPS coordinates.",
                    color = TextWhite
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSettingsDialog = false
                        DeviceGpsHelper.openAppLocationSettings(context)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = CosmicDarkBackground
                    )
                ) {
                    Text("Open App Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }

    if (showGpsDisabledDialog) {
        AlertDialog(
            onDismissRequest = { showGpsDisabledDialog = false },
            containerColor = CosmicDarkSurface,
            title = { Text("Turn On Phone GPS", color = GoldLight) },
            text = {
                Text(
                    "Your phone's Location / GPS switch is currently off. Turn it on in Location Settings so we can pull your exact coordinates.",
                    color = TextWhite
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGpsDisabledDialog = false
                        DeviceGpsHelper.openDeviceLocationSettings(context)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = CosmicDarkBackground
                    )
                ) {
                    Text("Location Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGpsDisabledDialog = false }) {
                    Text("Close", color = TextMuted)
                }
            }
        )
    }

    return remember(isLocating, lastError) {
        DeviceGpsRequester(
            isLocating = isLocating,
            lastError = lastError,
            requestGps = {
                if (DeviceGpsHelper.hasAnyLocationPermission(context)) {
                    runLocationFetch()
                } else {
                    permissionLauncher.launch(DeviceGpsHelper.LOCATION_PERMISSIONS)
                }
            }
        )
    }
}
