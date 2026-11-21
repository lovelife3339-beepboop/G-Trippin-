package com.example.astro

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.LocalAppRepository
import com.example.data.local.OfflinePackRepository
import com.example.data.model.FriendProfile
import com.example.data.model.UserProfile
import com.example.util.TripExportEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NextPhaseFeaturesTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var offlineRepo: OfflinePackRepository
    private lateinit var localRepo: LocalAppRepository

    private val sampleUser = UserProfile(
        userId = "u_1",
        displayName = "Aria",
        email = "aria@example.com",
        birthDate = "1995-06-21",
        birthTime = "14:30",
        birthCity = "New York, USA",
        birthLatitude = 40.7128,
        birthLongitude = -74.0060,
        humanDesignType = "Generator",
        humanDesignAuthority = "Sacral",
        humanDesignProfile = "2/4",
        humanDesignEnvironment = "Shores",
        onboardingCompleted = true
    )

    private val sampleFriend = FriendProfile(
        id = "f_1",
        userId = "u_1",
        name = "Maya",
        birthDate = "1994-08-14",
        birthTime = "11:20",
        birthCity = "Los Angeles, USA",
        birthLatitude = 34.0522,
        birthLongitude = -118.2437,
        humanDesignType = "Projector",
        sunSign = "Leo",
        risingSign = "Libra"
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        offlineRepo = OfflinePackRepository(db.offlinePackDao())
        localRepo = LocalAppRepository(db.localWorkspaceDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun synastryEngine_computesFriendCompatibilityWithSharedLines() {
        val report = SynastryAndTimingEngine.computeFriendCompatibility(
            userProfile = sampleUser,
            friend = sampleFriend,
            lat = 35.0116,
            lon = 135.7681,
            locationName = "Kyoto, Japan"
        )

        assertTrue(report.combinedScore in 52..99)
        assertEquals("Maya", report.friendName)
        assertTrue(report.sharedLines.isNotEmpty())
        assertTrue(report.greenFlags.isNotEmpty())
        assertTrue(report.travelFriction.isNotEmpty())
        assertTrue(report.hdDynamicTitle.contains("Generator + Projector"))
    }

    @Test
    fun timingEngine_computesSortedAuspiciousTravelWindowsAndHeadline() {
        val windows = SynastryAndTimingEngine.computeAuspiciousDates(
            userProfile = sampleUser,
            lat = 38.7223,
            lon = -9.1393,
            locationName = "Lisbon, Portugal",
            windowsCount = 6,
            referenceTimeMillis = 1763164800000L
        )

        assertEquals(6, windows.size)
        for (i in 0 until windows.size - 1) {
            assertTrue(windows[i].peakScore >= windows[i + 1].peakScore)
        }
        val (title, body) = SynastryAndTimingEngine.buildDailyTransitHeadline(sampleUser, "Lisbon, Portugal")
        assertTrue(title.contains("Lisbon"))
        assertTrue(body.isNotBlank())
    }

    @Test
    fun offlinePackRepository_cachesReadsParsesAndDeletesRoomPack() = runBlocking {
        val detail = AstrocartographyEngine.buildDetailedLocationProfile(
            lat = 35.0116,
            lon = 135.7681,
            locationName = "Kyoto, Japan",
            birthDate = sampleUser.birthDate,
            birthTime = sampleUser.birthTime,
            birthCity = sampleUser.birthCity,
            birthLat = sampleUser.birthLatitude,
            birthLon = sampleUser.birthLongitude,
            hdType = sampleUser.humanDesignType,
            hdAuthority = sampleUser.humanDesignAuthority,
            hdEnvironment = sampleUser.humanDesignEnvironment
        )

        val savedPack = offlineRepo.cacheLocationProfile(
            profile = detail,
            userNotes = "Book ryokan near Arashiyama",
            vibeChecks = listOf("[5★ | Peaceful Sanctuary | Nov 14] Calm bamboo morning.")
        )
        assertEquals("Kyoto, Japan", savedPack.locationName)

        val fetched = offlineRepo.getPack("Kyoto, Japan", 35.0116, 135.7681)
        assertNotNull(fetched)
        val parsed = offlineRepo.parseSnapshot(fetched!!)
        assertNotNull(parsed)
        assertEquals("Book ryokan near Arashiyama", parsed?.userNotes)
        assertEquals(1, parsed?.vibeChecks?.size)

        offlineRepo.removePack("Kyoto, Japan", 35.0116, 135.7681)
        assertNull(offlineRepo.getPack("Kyoto, Japan", 35.0116, 135.7681))
    }

    @Test
    fun localAppRepository_persistsProfileInquiriesListsAndFriendsOffline() = runBlocking {
        localRepo.saveUserProfile(
            displayName = "Skip-Login Traveler",
            email = "",
            birthDate = "1993-03-15",
            birthTime = "09:10",
            birthCity = "Austin, USA",
            birthLat = 30.2672,
            birthLon = -97.7431,
            hdType = "Projector",
            hdAuthority = "Splenic",
            hdProfile = "4/6",
            hdEnvironment = "Mountains",
            onboardingCompleted = true
        )
        val prof = localRepo.observeUserProfile().first { it != null }
        assertEquals("Skip-Login Traveler", prof?.displayName)
        assertEquals(true, prof?.onboardingCompleted)

        val listId = localRepo.addUserList("Bucket List", "Sunny hubs", "#FBBF24")
        val inqId = localRepo.saveInquiry(
            locationName = "Lisbon, Portugal",
            latitude = 38.7223,
            longitude = -9.1393,
            listIds = listOf(listId),
            topLine = "Venus MC",
            summary = "Creative glow",
            resonanceScore = 91,
            category = "Career",
            humanDesignInsights = "Calm coastal rhythm",
            humanDesignScore = 88,
            userNotes = "Try Miradouros",
            vibeChecks = listOf("[5★ | Creative Flow | Nov 14] Sunny tiles everywhere.")
        )
        val friendId = localRepo.saveFriend(
            name = "Leo",
            birthDate = "1995-07-04",
            birthTime = "16:00",
            birthCity = "Denver, USA",
            birthLat = 39.7392,
            birthLon = -104.9903,
            hdType = "Generator",
            sunSign = "Cancer",
            risingSign = "Scorpio"
        )

        assertTrue(localRepo.observeUserLists().first().any { it.id == listId })
        assertTrue(localRepo.observeInquiries().first().any { it.id == inqId && it.vibeChecks.size == 1 })
        assertTrue(localRepo.observeFriends().first().any { it.id == friendId && it.name == "Leo" })
    }

    @Test
    fun tripExportEngine_writesNonEmptyPngCardAndPdfDossierFiles() {
        val detail = AstrocartographyEngine.buildDetailedLocationProfile(
            lat = 35.6762,
            lon = 139.6503,
            locationName = "Tokyo, Japan",
            birthDate = sampleUser.birthDate,
            birthTime = sampleUser.birthTime,
            birthCity = sampleUser.birthCity,
            birthLat = sampleUser.birthLatitude,
            birthLon = sampleUser.birthLongitude,
            hdType = sampleUser.humanDesignType,
            hdAuthority = sampleUser.humanDesignAuthority,
            hdEnvironment = sampleUser.humanDesignEnvironment
        )
        val friendReport = SynastryAndTimingEngine.computeFriendCompatibility(
            userProfile = sampleUser,
            friend = sampleFriend,
            lat = 35.6762,
            lon = 139.6503,
            locationName = "Tokyo, Japan"
        )
        val windows = SynastryAndTimingEngine.computeAuspiciousDates(
            userProfile = sampleUser,
            lat = 35.6762,
            lon = 139.6503,
            locationName = "Tokyo, Japan"
        )

        val pngFile = TripExportEngine.writeTripCardFile(
            context = context,
            userName = sampleUser.displayName,
            reading = detail.reading,
            friendReport = friendReport
        )
        assertTrue(pngFile.exists())
        assertTrue(pngFile.length() > 1024L)

        val pdfFile = TripExportEngine.writeLocationPdfDossierFile(
            context = context,
            profileData = detail,
            userNotes = "Try Shibuya coffee bar",
            vibeChecks = listOf("[5★ | Electric & Inspired | Nov 14] Golden hour skyline."),
            auspiciousWindows = windows
        )
        assertTrue(pdfFile.exists())
        assertTrue(pdfFile.length() > 500L)
        val header = pdfFile.readBytes().take(4).toByteArray().decodeToString()
        assertEquals("%PDF", header)
    }
}
