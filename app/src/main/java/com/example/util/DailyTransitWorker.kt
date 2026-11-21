package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.MainActivity
import com.example.R
import com.example.astro.HouseSystem
import com.example.astro.SynastryAndTimingEngine
import com.example.data.local.AppDatabase
import com.example.data.local.LocalAppRepository
import com.example.data.local.UserPreferencesStore
import com.example.data.remote.GeocodingService
import kotlinx.coroutines.flow.firstOrNull
import java.util.Calendar
import java.util.concurrent.TimeUnit

class DailyTransitWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val isTestPreview = inputData.getBoolean(KEY_IS_TEST_PREVIEW, false)
        return deliverDailyTransitNotification(applicationContext, isTestPreview)
    }

    companion object {
        private const val WORK_NAME = "gtrippin_daily_transit_alerts"
        private const val CHANNEL_ID = "daily_transit_channel"
        private const val NOTIFICATION_ID = 4041
        const val KEY_IS_TEST_PREVIEW = "is_test_preview"
        const val EXTRA_TRANSIT_CITY = "extra_transit_city"

        internal suspend fun deliverDailyTransitNotification(
            context: Context,
            isTestPreview: Boolean
        ): Result {
            val store = UserPreferencesStore(context)
            val prefs = store.getSnapshot()
            if (!prefs.dailyAlertsEnabled && !isTestPreview) {
                return Result.success()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return Result.success()
            }

            // Load user's saved chart profile (cached in DataStore first, fallback to local Room DB)
            val userProfile = store.getCachedUserProfile() ?: runCatching {
                val dao = AppDatabase.getInstance(context).localWorkspaceDao()
                LocalAppRepository(dao).observeUserProfile().firstOrNull()
            }.getOrNull()

            val houseSystem = runCatching {
                HouseSystem.valueOf(store.getHouseSystemName())
            }.getOrDefault(HouseSystem.PLACIDUS)

            // Warm persisted Geocoding API cache so background briefings have exact coordinates & timezone
            GeocodingService.warmCache(context)
            userProfile?.birthCity?.takeIf { it.isNotBlank() }?.let { birthCity ->
                if (GeocodingService.getCachedLocationOrNull(birthCity) == null) {
                    runCatching { GeocodingService.geocode(birthCity, context = context) }
                }
            }

            ensureChannel(context)
            val briefing = SynastryAndTimingEngine.buildDailyTransitBriefing(
                userProfile = userProfile,
                focusCityName = prefs.focusCity,
                houseSystem = houseSystem
            )

            val destinationCity = briefing.topCities.firstOrNull()?.city?.name ?: prefs.focusCity
            val title = briefing.headlineTitle
            val body = briefing.headlineBody

            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_TRANSIT_CITY, destinationCity)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                1001,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_cosmic_star)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            return Result.success()
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Daily Cosmic Transit Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Daily transit aspects to your birth chart & most auspicious cities today."
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun schedule(context: Context, targetHour: Int) {
            ensureChannel(context)
            val now = Calendar.getInstance()
            val nextRun = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, targetHour.coerceIn(6, 21))
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                if (!after(now)) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            val initialDelayMinutes = ((nextRun.timeInMillis - now.timeInMillis) / 60_000L).coerceAtLeast(15L)

            val request = PeriodicWorkRequestBuilder<DailyTransitWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun sendTestAlertNow(context: Context) {
            ensureChannel(context)
            val request = OneTimeWorkRequestBuilder<DailyTransitWorker>()
                .setInputData(workDataOf(KEY_IS_TEST_PREVIEW to true))
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
