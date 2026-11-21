package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.LocationInquiry
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.UUID

class AstroRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun saveUserProfile_authenticatedUser_succeedsAndObserves() = runBlocking {
        signInTestUser("alice_${UUID.randomUUID()}@test.com")
        val repo = AstroRepository(firestore)

        withTimeout(5000L) {
            repo.saveUserProfile(
                displayName = "Alice Explorer",
                email = "alice@example.com",
                birthDate = "1992-04-12",
                birthTime = "08:15",
                birthCity = "San Francisco, USA",
                birthLat = 37.7749,
                birthLon = -122.4194,
                hdType = "Generator",
                hdAuthority = "Sacral",
                hdProfile = "2/4",
                hdEnvironment = "Shores",
                onboardingCompleted = true
            )
        }

        val profile = withTimeout(5000L) {
            repo.observeUserProfile().first { it != null }
        }
        assertNotNull(profile)
        assertEquals("Alice Explorer", profile?.displayName)
        assertEquals("Generator", profile?.humanDesignType)
        assertEquals(true, profile?.onboardingCompleted)
    }

    @Test
    fun customList_crud_succeedsForOwner() = runBlocking {
        signInTestUser("bob_${UUID.randomUUID()}@test.com")
        val repo = AstroRepository(firestore)

        val listId = withTimeout(5000L) {
            repo.addUserList(
                name = "Dream Destinations",
                description = "Coastal European cities with strong Sun and Venus lines",
                colorTag = "#F472B6"
            )
        }
        assertTrue(listId.isNotEmpty())

        val lists = withTimeout(5000L) {
            repo.observeUserLists().first { it.any { list -> list.id == listId } }
        }
        val created = lists.first { it.id == listId }
        assertEquals("Dream Destinations", created.name)

        withTimeout(5000L) {
            repo.deleteUserList(listId)
        }
    }

    @Test
    fun locationInquiry_crud_succeedsForOwner() = runBlocking {
        signInTestUser("charlie_${UUID.randomUUID()}@test.com")
        val repo = AstroRepository(firestore)

        val inqId = withTimeout(5000L) {
            repo.saveInquiry(
                locationName = "Kyoto, Japan",
                latitude = 35.0116,
                longitude = 135.7681,
                listIds = listOf("list_a"),
                topLine = "Venus MC - Artistic Career & Harmony",
                summary = "Culmination of aesthetic grace and peaceful recognition.",
                resonanceScore = 92,
                category = "Career",
                humanDesignInsights = "Quiet temple enclaves provide natural sacral decompression.",
                humanDesignScore = 88,
                userNotes = "Visit in autumn",
                vibeChecks = listOf("[5★ | Peaceful Sanctuary | Nov 14] Temple gardens grounded my focus.")
            )
        }
        assertTrue(inqId.isNotEmpty())

        val inqs = withTimeout(5000L) {
            repo.observeInquiries().first { it.any { inq -> inq.id == inqId } }
        }
        val saved = inqs.first { it.id == inqId }
        assertEquals("Kyoto, Japan", saved.locationName)
        assertEquals(92, saved.resonanceScore)
        assertEquals(1, saved.vibeChecks.size)

        withTimeout(5000L) {
            repo.updateInquiry(
                saved.copy(
                    userNotes = "Visit in late autumn",
                    vibeChecks = saved.vibeChecks + "[4★ | Creative Flow | Nov 15] Tea house writing session."
                )
            )
        }

        val updatedInqs = withTimeout(5000L) {
            repo.observeInquiries().first { list ->
                list.firstOrNull { it.id == inqId }?.vibeChecks?.size == 2
            }
        }
        assertEquals("Visit in late autumn", updatedInqs.first { it.id == inqId }.userNotes)
    }

    @Test
    fun friendProfile_crud_succeedsForOwner() = runBlocking {
        signInTestUser("dana_${UUID.randomUUID()}@test.com")
        val repo = AstroRepository(firestore)

        val friendId = withTimeout(5000L) {
            repo.saveFriend(
                name = "Maya",
                birthDate = "1994-08-14",
                birthTime = "11:20",
                birthCity = "Los Angeles, USA",
                birthLat = 34.0522,
                birthLon = -118.2437,
                hdType = "Projector",
                sunSign = "Leo",
                risingSign = "Libra"
            )
        }
        assertTrue(friendId.isNotEmpty())

        val friends = withTimeout(5000L) {
            repo.observeFriends().first { it.any { f -> f.id == friendId } }
        }
        val created = friends.first { it.id == friendId }
        assertEquals("Maya", created.name)
        assertEquals("Projector", created.humanDesignType)

        withTimeout(5000L) {
            repo.deleteFriend(friendId)
        }
    }

    @Test
    fun unauthenticatedAccess_fails() = runBlocking {
        auth.signOut()
        val repo = AstroRepository(firestore)

        try {
            repo.observeInquiries().first()
            fail("Expected IllegalStateException or permission denial when unauthenticated")
        } catch (e: IllegalStateException) {
            assertTrue(e.message?.contains("User must be signed in") == true)
        } catch (e: Exception) {
            val firestoreEx = e.unwrapFirestoreException()
            if (firestoreEx != null) {
                assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreEx.code)
            }
        }
    }
}
