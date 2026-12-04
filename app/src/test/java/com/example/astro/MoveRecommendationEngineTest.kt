package com.example.astro

import com.example.data.model.FriendProfile
import com.example.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MoveRecommendationEngineTest {

    private val sampleUser = UserProfile(
        userId = "u1",
        displayName = "Maya",
        birthDate = "1993-04-12",
        birthTime = "09:15",
        birthCity = "Chicago, USA",
        birthLatitude = 41.8781,
        birthLongitude = -87.6298,
        humanDesignType = "Projector",
        humanDesignAuthority = "Splenic",
        humanDesignProfile = "4/6",
        humanDesignEnvironment = "Caves"
    )

    private val partner = FriendProfile(
        id = "f1",
        name = "Jordan",
        birthDate = "1991-11-03",
        birthTime = "17:45",
        birthCity = "Austin, USA",
        birthLatitude = 30.2672,
        birthLongitude = -97.7431,
        humanDesignType = "Generator",
        sunSign = "Scorpio",
        risingSign = "Taurus"
    )

    private val child = FriendProfile(
        id = "f2",
        name = "Leo",
        birthDate = "2018-06-22",
        birthTime = "08:05",
        birthCity = "Denver, USA",
        birthLatitude = 39.7392,
        birthLongitude = -104.9903,
        humanDesignType = "Manifesting Generator",
        sunSign = "Cancer",
        risingSign = "Leo"
    )

    @Test
    fun `caves environment generates prioritized caves recommendations`() {
        val recs = MoveRecommendationEngine.generateRecommendations(
            userProfile = sampleUser,
            targetEnvironment = "Caves",
            moveContext = MoveContext.SOLO,
            priorityFactor = MovePriorityFactor.BALANCED,
            settlementFilter = SettlementFilter.ALL
        )

        assertTrue("Expected recommendations for Caves", recs.isNotEmpty())
        assertTrue("Top Caves picks should lead the list", recs.take(5).all { it.isExactEnvMatch })
        assertTrue(
            "Top picks should include Caves cities like Edinburgh, Matera, Savannah, or Salzburg",
            recs.any { it.city.name in setOf("Edinburgh", "Matera", "Savannah", "Salzburg", "Zurich", "Kyoto") }
        )
        assertTrue(recs.all { it.whyItFitsEnvironment.isNotBlank() && it.moveLift.isNotBlank() && it.moveGrit.isNotBlank() })
    }

    @Test
    fun `kitchens environment generates prioritized kitchens recommendations`() {
        val recs = MoveRecommendationEngine.generateRecommendations(
            userProfile = sampleUser.copy(humanDesignEnvironment = "Kitchens"),
            targetEnvironment = "Kitchens",
            moveContext = MoveContext.SOLO,
            priorityFactor = MovePriorityFactor.CREATIVE,
            settlementFilter = SettlementFilter.ALL
        )

        assertTrue("Expected recommendations for Kitchens", recs.isNotEmpty())
        assertTrue("Top Kitchens picks should lead the list", recs.take(5).all { it.isExactEnvMatch })
        assertTrue(
            "Kitchens list should include curated Kitchens hubs",
            recs.any { it.city.name in setOf("Bologna", "Oaxaca", "Portland", "Florence", "Montreal", "Austin", "Mexico City") }
        )
    }

    @Test
    fun `family move includes per-person tolerance for user and every household member`() {
        val soloRecs = MoveRecommendationEngine.generateRecommendations(
            userProfile = sampleUser,
            targetEnvironment = "Caves",
            moveContext = MoveContext.SOLO,
            householdMembers = emptyList()
        )
        val familyRecs = MoveRecommendationEngine.generateRecommendations(
            userProfile = sampleUser,
            targetEnvironment = "Caves",
            moveContext = MoveContext.FAMILY,
            householdMembers = listOf(partner, child)
        )

        assertEquals(1, soloRecs.first().personTolerances.size)
        val firstFamily = familyRecs.first()
        assertEquals(3, firstFamily.personTolerances.size)
        assertEquals(listOf("Maya", "Jordan", "Leo"), firstFamily.personTolerances.map { it.personName })
        assertTrue(firstFamily.personTolerances.all { it.toleranceScore in 40..99 && it.howTheyHandleIt.isNotBlank() })
        assertTrue(firstFamily.householdToleranceScore in 40..99)
    }

    @Test
    fun `towns and suburbs filter excludes major cities`() {
        val townRecs = MoveRecommendationEngine.generateRecommendations(
            userProfile = sampleUser,
            targetEnvironment = "Caves",
            moveContext = MoveContext.FAMILY,
            settlementFilter = SettlementFilter.TOWNS_AND_SUBURBS
        )

        assertTrue(townRecs.isNotEmpty())
        assertTrue(townRecs.none { it.city.tier == SettlementTier.MAJOR_CITY })
    }
}
