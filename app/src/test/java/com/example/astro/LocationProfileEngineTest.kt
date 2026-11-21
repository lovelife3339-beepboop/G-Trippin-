package com.example.astro

import com.example.data.model.VibeCheckItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationProfileEngineTest {

    @Test
    fun buildDetailedLocationProfile_generatesHistoryAndBalancedInfluences() {
        val profile = AstrocartographyEngine.buildDetailedLocationProfile(
            lat = 35.0116,
            lon = 135.7681,
            locationName = "Kyoto",
            birthDate = "1994-05-18",
            birthTime = "14:30",
            birthCity = "San Francisco",
            birthLat = 37.7749,
            birthLon = -122.4194,
            hdType = "Manifesting Generator",
            hdAuthority = "Sacral",
            hdEnvironment = "Kitchens"
        )

        assertEquals("Kyoto", profile.reading.locationName)
        assertTrue(profile.historicalPlanetaryLines.size >= 4)
        assertTrue(profile.positiveInfluences.isNotEmpty())
        assertTrue(profile.negativeInfluences.isNotEmpty())
        assertTrue(profile.positiveInfluences.all { it.isPositive })
        assertTrue(profile.negativeInfluences.all { !it.isPositive })
        assertFalse(profile.brunchVerdict.isBlank())
    }

    @Test
    fun vibeCheckItem_roundTripFormatAndParse() {
        val formatted = VibeCheckItem.format(
            rating = 4,
            moodTag = "Creative Flow",
            dateLabel = "Nov 14",
            note = "Loved the cafe acoustics | sunny plaza"
        )
        val parsed = VibeCheckItem.parse(formatted)

        assertEquals(4, parsed.rating)
        assertEquals("Creative Flow", parsed.moodTag)
        assertEquals("Nov 14", parsed.dateLabel)
        assertEquals("Loved the cafe acoustics | sunny plaza", parsed.note)
    }
}
