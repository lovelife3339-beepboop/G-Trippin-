package com.example.astro

import com.example.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AdvancedAstroFeaturesTest {

    @Test
    fun `small towns and suburbs catalog exposes tiered settlements and search`() {
        val totalAll = AstrocartographyEngine.allLocations
        assertTrue(totalAll.size > AstrocartographyEngine.popularCities.size)

        val sedonaMatches = AstrocartographyEngine.searchLocations("Sedona", includeTownsAndSuburbs = true)
        assertTrue(sedonaMatches.any { it.name == "Sedona" && it.tier == SettlementTier.SMALL_TOWN })

        val suburbMatches = AstrocartographyEngine.searchLocations("Santa Monica", includeTownsAndSuburbs = true)
        assertTrue(suburbMatches.any { it.name == "Santa Monica" && it.tier == SettlementTier.SUBURB && it.metroArea == "Los Angeles" })

        val majorOnlySearch = AstrocartographyEngine.searchLocations("Santa Monica", includeTownsAndSuburbs = false)
        assertTrue(majorOnlySearch.isEmpty())
    }

    @Test
    fun `cyclocartography, local space rays, and geodetic meridians compute valid geometry`() {
        val baseRef = 1_750_000_000_000L
        val t0 = SpatialAndCycleMapEngine.computeCyclocartography(dayOffset = 0.0, referenceTimeMillis = baseRef)
        val t30 = SpatialAndCycleMapEngine.computeCyclocartography(dayOffset = 30.0, referenceTimeMillis = baseRef)

        assertEquals(40, t0.transitLines.size)
        val sunMc0 = t0.transitLines.first { it.planet == PlanetType.SUN && it.angle == AngleType.MC }.longitudeAtEquator
        val sunMc30 = t30.transitLines.first { it.planet == PlanetType.SUN && it.angle == AngleType.MC }.longitudeAtEquator
        assertTrue("Transiting Sun MC should move over 30 days", abs(sunMc30 - sunMc0) > 1.0)

        val rays = SpatialAndCycleMapEngine.computeLocalSpaceLines(
            originLat = 40.7128,
            originLon = -74.0060,
            birthDate = "1995-06-21",
            birthTime = "14:30",
            birthCity = "New York, USA"
        )
        assertEquals(10, rays.size)
        assertTrue(rays.all { it.points.size >= 10 && it.compassDirection.isNotBlank() })

        val geodetic = SpatialAndCycleMapEngine.computeGeodeticLines("1995-06-21", "14:30", "New York, USA")
        assertEquals(10, geodetic.size)
        assertTrue(geodetic.all { it.geodeticMcLon in -180.0..180.0 })
    }

    @Test
    fun `obscure chart engines calculate prenatal, harmonics, primary directions, and asteroid returns`() {
        val chart = BirthChartCalculator.calculateChart("1995-06-21", "14:30", "New York, USA")

        val preNatal = ObscureChartsEngine.calculatePreNatalReport("1995-06-21", "14:30", "New York, USA")
        assertTrue(preNatal.syzygy.placementsSummary.isNotEmpty())
        assertTrue(preNatal.conceptionEpoch.placementsSummary.isNotEmpty())

        val h5 = ObscureChartsEngine.calculateHarmonicChart(chart, harmonicNumber = 5, solarArcAge = 30.0)
        assertEquals(5, h5.harmonicNumber)
        assertEquals(10, h5.placements.size)
        assertTrue(abs(h5.solarArcOffsetDeg - 29.569) < 0.2)

        val directions = ObscureChartsEngine.calculatePrimaryDirections(chart, currentAge = 30.0)
        assertTrue(directions.isNotEmpty())
        assertTrue(directions.any { it.motion == "Direct" || it.motion == "Converse" })

        val asteroids = ObscureChartsEngine.calculateAllAsteroidReturns(chart, referenceYear = 2026)
        assertEquals(CustomAsteroid.entries.size, asteroids.size)
        val chiron = asteroids.first { it.asteroid == CustomAsteroid.CHIRON }
        assertTrue("Chiron return should be around ~50 years post-birth (2045-2047)", chiron.nextReturnYear in 2044..2048)
    }

    @Test
    fun `encyclopedia, ephemeris generator, and electional search engine operate deterministically`() {
        EncyclopediaCategory.entries.forEach { cat ->
            val rows = AstroEncyclopediaEngine.getEntriesForCategory(cat)
            assertTrue("Category ${cat.title} must contain entries", rows.isNotEmpty())
        }

        val eph = AstroEncyclopediaEngine.generateEphemeris(year = 2026, month = 6, daysCount = 15, stepDays = 2)
        assertEquals(15, eph.size)
        assertEquals(12, eph.first().bodies.size) // 10 planets + North Node + Chiron
        assertNotNull(eph.first().gstLabel)

        val profile = UserProfile(
            displayName = "Test",
            birthDate = "1995-06-21",
            birthTime = "14:30",
            birthCity = "New York, USA",
            birthLatitude = 40.7128,
            birthLongitude = -74.0060
        )
        val query = AstroEncyclopediaEngine.presetDefaults(ElectionalPreset.BUSINESS_LAUNCH).copy(
            searchDays = 90,
            minimumDignityScore = 45
        )
        val windows = AstroEncyclopediaEngine.searchElectionalWindows(query, profile)
        assertFalse("Electional search should return ranked dates", windows.isEmpty())
        assertTrue(windows.zipWithNext().all { (a, b) -> a.overallScore >= b.overallScore })
    }
}
