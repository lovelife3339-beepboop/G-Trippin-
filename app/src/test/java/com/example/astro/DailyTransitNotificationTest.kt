package com.example.astro

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UserPreferencesStore
import com.example.data.model.UserProfile
import com.example.util.DailyTransitWorker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DailyTransitNotificationTest {

    private val testUser = UserProfile(
        userId = "u_transit",
        displayName = "Nova",
        email = "nova@example.com",
        birthDate = "1992-11-08",
        birthTime = "08:15",
        birthCity = "Paris, France",
        birthLatitude = 48.8566,
        birthLongitude = 2.3522,
        humanDesignType = "Projector",
        humanDesignAuthority = "Splenic",
        humanDesignProfile = "4/6",
        humanDesignEnvironment = "Mountains",
        onboardingCompleted = true
    )

    @Test
    fun dailyTransitBriefing_computesChartAspectsAndRanksAuspiciousCities() {
        val briefing = SynastryAndTimingEngine.buildDailyTransitBriefing(
            userProfile = testUser,
            focusCityName = "Kyoto",
            houseSystem = HouseSystem.WHOLE_SIGN,
            referenceTimeMillis = 1763200000000L
        )

        assertNotNull(briefing.topAspect)
        assertTrue(briefing.transitAspects.isNotEmpty())
        assertTrue(briefing.topCities.isNotEmpty())
        assertTrue(briefing.headlineTitle.isNotBlank())
        assertTrue(briefing.headlineBody.contains("Transiting"))

        for (i in 0 until briefing.topCities.size - 1) {
            assertTrue(
                "Cities should be sorted descending by dailyScore",
                briefing.topCities[i].dailyScore >= briefing.topCities[i + 1].dailyScore
            )
        }
    }

    @Test
    fun dailyTransitBriefing_differsMeaningfullyBetweenDifferentCharts() {
        val otherUser = testUser.copy(
            birthDate = "1998-03-29",
            birthTime = "22:40",
            birthCity = "Tokyo, Japan",
            birthLatitude = 35.6762,
            birthLongitude = 139.6503
        )
        val ts = 1763200000000L
        val b1 = SynastryAndTimingEngine.buildDailyTransitBriefing(testUser, "Kyoto", referenceTimeMillis = ts)
        val b2 = SynastryAndTimingEngine.buildDailyTransitBriefing(otherUser, "Kyoto", referenceTimeMillis = ts)

        assertTrue(b1.headlineBody != b2.headlineBody || b1.topCities.first().city.name != b2.topCities.first().city.name)
    }

    @Test
    fun userPreferencesStore_cachesAndRestoresNatalProfileForWorker() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = UserPreferencesStore(context)

        store.saveCachedUserProfile(testUser)
        val restored = store.getCachedUserProfile()

        assertNotNull(restored)
        assertEquals("1992-11-08", restored?.birthDate)
        assertEquals("08:15", restored?.birthTime)
        assertEquals("Paris, France", restored?.birthCity)
        assertEquals("Projector", restored?.humanDesignType)
        assertEquals("Splenic", restored?.humanDesignAuthority)
    }

    @Test
    fun dailyTransitWorker_postsPersonalizedNotification() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        val store = UserPreferencesStore(app)
        store.saveCachedUserProfile(testUser)
        store.setDailyAlerts(enabled = true, hour = 9, focusCity = "Lisbon")

        val result = DailyTransitWorker.deliverDailyTransitNotification(app, isTestPreview = true)
        assertEquals(androidx.work.ListenableWorker.Result.success(), result)

        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNm = shadowOf(nm)
        val notifications = shadowNm.allNotifications
        assertTrue("Expected DailyTransitWorker to post a transit notification", notifications.isNotEmpty())

        val posted = notifications.first()
        val extras = posted.extras
        val title = extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(android.app.Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString().orEmpty()

        assertTrue("Title should highlight top auspicious hub: $title", title.contains("Top Hub"))
        assertTrue("Body should highlight transiting planetary aspect: $text", text.contains("Transiting"))
        assertNotNull(posted.contentIntent)

        val shadowPi = shadowOf(posted.contentIntent)
        val savedIntent = shadowPi.savedIntent
        assertTrue(savedIntent.hasExtra(DailyTransitWorker.EXTRA_TRANSIT_CITY))
    }
}
