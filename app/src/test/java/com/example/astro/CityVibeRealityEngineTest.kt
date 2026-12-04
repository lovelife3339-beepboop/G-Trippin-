package com.example.astro

import com.example.data.model.LocationInquiry
import com.example.data.model.UserProfile
import com.example.data.repository.AiAssistantRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CityVibeRealityEngineTest {

    private val profile = UserProfile(
        displayName = "Alex",
        birthDate = "1994-05-12",
        birthTime = "10:15",
        birthCity = "Jackson, Mississippi",
        birthLatitude = 32.2988,
        birthLongitude = -90.1848,
        humanDesignType = "Projector",
        humanDesignAuthority = "Splenic",
        humanDesignProfile = "2/4",
        humanDesignEnvironment = "Shores"
    )

    @Test
    fun `city comparisons generate genuinely distinct Lift and Grit takes per city pair`() {
        val offset = AstrocartographyEngine.computeChartOffset(
            profile.birthDate,
            profile.birthTime,
            profile.birthLongitude
        )

        val kyotoVsNy = AstrocartographyEngine.compareCitiesRealDeal(
            cityAInput = "Kyoto, Japan",
            cityBInput = "New York, USA",
            chartOffsetDeg = offset,
            userProfile = profile
        )
        val lisbonVsTokyo = AstrocartographyEngine.compareCitiesRealDeal(
            cityAInput = "Lisbon, Portugal",
            cityBInput = "Tokyo, Japan",
            chartOffsetDeg = offset,
            userProfile = profile
        )

        assertNotEquals(kyotoVsNy.cityA.liftSummary, kyotoVsNy.cityB.liftSummary)
        assertNotEquals(kyotoVsNy.cityA.gritSummary, kyotoVsNy.cityB.gritSummary)
        assertNotEquals(kyotoVsNy.bottomLineVerdict, lisbonVsTokyo.bottomLineVerdict)

        assertTrue(kyotoVsNy.cityA.liftSummary.isNotBlank())
        assertTrue(kyotoVsNy.cityA.gritSummary.isNotBlank())
        assertTrue(lisbonVsTokyo.cityA.liftSummary.contains("Shores", ignoreCase = true) || lisbonVsTokyo.cityB.gritSummary.isNotBlank())
    }

    @Test
    fun `location reading drops boilerplate and includes ground-level Lift and Grit`() {
        val offset = AstrocartographyEngine.computeChartOffset(
            profile.birthDate,
            profile.birthTime,
            profile.birthLongitude
        )
        val nyReading = AstrocartographyEngine.analyzeLocation(
            lat = 40.7128,
            lon = -74.0060,
            locationName = "New York",
            chartOffsetDeg = offset,
            hdType = profile.humanDesignType,
            hdAuthority = profile.humanDesignAuthority,
            hdEnvironment = profile.humanDesignEnvironment
        )

        assertFalse(nyReading.readingSummary.contains("Open cosmic terrain"))
        assertFalse(nyReading.readingSummary.contains("Primary vibration centers on"))
        assertTrue(nyReading.opportunities.any { it.contains("On the ground:") })
        assertTrue(nyReading.challenges.any { it.contains("The real grind:") })
    }

    @Test
    fun `ai consultation comparison prompt enforces Real Vibe plus Lift and Grit structure`() {
        val repo = AiAssistantRepository()
        val prompt = repo.buildConsultationPrompt(
            savedInquiries = listOf(
                LocationInquiry(locationName = "Kyoto", topLine = "Venus MC", resonanceScore = 88),
                LocationInquiry(locationName = "New York", topLine = "Mars AC", resonanceScore = 81)
            ),
            userLists = emptyList(),
            userProfile = profile,
            userGoal = "Compare Kyoto vs New York for my next move"
        )

        assertTrue(prompt.contains("The Real Vibe"))
        assertTrue(prompt.contains("The Lift"))
        assertTrue(prompt.contains("The Grit"))
        assertTrue(prompt.contains("Bottom Line Call"))
    }
}
