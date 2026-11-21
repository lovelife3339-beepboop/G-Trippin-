package com.example.astro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BirthChartAndHumanDesignTest {

    @Test
    fun placidusAndWholeSign_produceDistinctHouseCuspsAndHouseWeightedAspects() {
        val placidusChart = BirthChartCalculator.calculateChart(
            birthDate = "1995-06-21",
            birthTime = "09:15",
            birthCity = "Reykjavik, Iceland",
            houseSystem = HouseSystem.PLACIDUS
        )
        val wholeSignChart = BirthChartCalculator.calculateChart(
            birthDate = "1995-06-21",
            birthTime = "09:15",
            birthCity = "Reykjavik, Iceland",
            houseSystem = HouseSystem.WHOLE_SIGN
        )

        assertEquals(HouseSystem.PLACIDUS, placidusChart.houseSystem)
        assertEquals(HouseSystem.WHOLE_SIGN, wholeSignChart.houseSystem)
        assertEquals(12, placidusChart.houseCusps.size)
        assertEquals(12, wholeSignChart.houseCusps.size)

        // Whole Sign House 1 cusp always begins on an exact 0° zodiac boundary (multiple of 30°)
        assertEquals(0.0, wholeSignChart.houseCusps[0] % 30.0, 0.0001)

        // Placidus House 1 cusp equals the exact Ascendant degree and House 10 equals Midheaven
        assertEquals(placidusChart.ascendantDegree, placidusChart.houseCusps[0], 0.0001)
        assertEquals(placidusChart.midheavenDegree, placidusChart.houseCusps[9], 0.0001)

        // House 2 cusp differs between Placidus and Whole Sign when Ascendant is not at 0°
        assertNotEquals(placidusChart.houseCusps[1], wholeSignChart.houseCusps[1], 0.1)

        // Aspects carry house context for the active house system
        assertTrue(placidusChart.aspects.isNotEmpty())
        assertTrue(placidusChart.aspects.first().houseContextSummary.contains("Placidus"))
        assertTrue(wholeSignChart.aspects.first().houseContextSummary.contains("Whole Sign"))
    }

    @Test
    fun humanDesignGuidance_tailorsTypeAuthorityBigThreeIntersectionAndOpenCentersPlaybook() {
        val chart = BirthChartCalculator.calculateChart(
            birthDate = "1992-10-14",
            birthTime = "18:45",
            birthCity = "Kyoto, Japan",
            houseSystem = HouseSystem.WHOLE_SIGN,
            overrideHdType = "Projector",
            overrideHdAuthority = "Emotional (Solar Plexus)",
            overrideHdProfile = "2/4",
            overrideHdEnvironment = "Shores"
        )

        assertEquals("Projector", chart.humanDesignType)
        assertEquals("Emotional (Solar Plexus)", chart.humanDesignAuthority)
        assertEquals("2/4", chart.humanDesignProfile)
        assertTrue(chart.humanDesignDefinedCenters.contains("Solar Plexus (Emotional)"))
        assertTrue(chart.humanDesignUndefinedCenters.contains("Sacral"))

        val guidance = HumanDesignInsightsEngine.buildFullGuidance(
            energyType = chart.humanDesignType,
            authority = chart.humanDesignAuthority,
            profile = chart.humanDesignProfile,
            environment = chart.humanDesignEnvironment,
            chart = chart
        )

        // Type & Authority breakdown
        assertTrue(guidance.typeAuthority.strategySummary.contains("Invitation"))
        assertTrue(guidance.typeAuthority.authorityMechanics.contains("24 hours"))
        assertTrue(guidance.typeAuthority.typeAuthoritySynergy.contains("24–48 hours"))

        // Sun/Moon/Rising x Profile intersection
        val sunSign = chart.placements.first { it.planet == PlanetType.SUN }.sign.displayName
        val moonSign = chart.placements.first { it.planet == PlanetType.MOON }.sign.displayName
        assertTrue(guidance.bigThreeIntersection.profileTitle.contains("2/4"))
        assertTrue(guidance.bigThreeIntersection.sunIntersection.contains(sunSign))
        assertTrue(guidance.bigThreeIntersection.moonIntersection.contains(moonSign))
        assertTrue(guidance.bigThreeIntersection.risingIntersection.contains(chart.risingSign.displayName))

        // Open centers drain playbook matches all open centers & includes Shores decompression
        assertEquals(guidance.openCenters.size, guidance.openCenterPlaybook.size)
        assertTrue(guidance.openCenterPlaybook.any { it.centerName.contains("Open Sacral") })
        assertTrue(guidance.environmentDecompressionProtocol.contains("Shores"))
    }

    @Test
    fun reflectorProfile_hasAllNineCentersOpenWithFullPlaybook() {
        val chart = BirthChartCalculator.calculateChart(
            birthDate = "1996-02-11",
            birthTime = "06:30",
            birthCity = "Paris, France",
            houseSystem = HouseSystem.PLACIDUS,
            overrideHdType = "Reflector",
            overrideHdAuthority = "Lunar",
            overrideHdProfile = "6/2",
            overrideHdEnvironment = "Valleys"
        )

        assertTrue(chart.humanDesignDefinedCenters.isEmpty())
        assertEquals(9, chart.humanDesignUndefinedCenters.size)
    }

    @Test
    fun resolveCoordinates_accuratelyResolvesJacksonMississippiAndAvoidsSubstringCollisions() {
        val jacksonVariants = listOf(
            "Jackson, Mississippi",
            "Jackson, MS",
            "jackson, mississippi, usa",
            "Jackson"
        )
        for (input in jacksonVariants) {
            val (lat, lon) = BirthChartCalculator.resolveCoordinates(input)
            assertEquals("Latitude mismatch for '$input'", 32.2988, lat, 0.0001)
            assertEquals("Longitude mismatch for '$input'", -90.1848, lon, 0.0001)
        }

        // Disambiguated other Jacksons & Jacksonville should not collapse to Jackson, MS
        val (jaxFlLat, jaxFlLon) = BirthChartCalculator.resolveCoordinates("Jacksonville, FL")
        assertEquals(30.3322, jaxFlLat, 0.0001)
        assertEquals(-81.6557, jaxFlLon, 0.0001)

        val (jaxWyLat, jaxWyLon) = BirthChartCalculator.resolveCoordinates("Jackson, WY")
        assertEquals(43.4799, jaxWyLat, 0.0001)
        assertEquals(-110.7624, jaxWyLon, 0.0001)

        // Ensure "la" / "rio" short aliases never hijack cities containing those substrings
        val (dallasLat, dallasLon) = BirthChartCalculator.resolveCoordinates("Dallas, TX")
        assertEquals(32.7767, dallasLat, 0.0001)
        assertEquals(-96.7970, dallasLon, 0.0001)

        val (orlandoLat, orlandoLon) = BirthChartCalculator.resolveCoordinates("Orlando, FL")
        assertEquals(28.5383, orlandoLat, 0.0001)
        assertEquals(-81.3792, orlandoLon, 0.0001)

        val (lagosLat, lagosLon) = BirthChartCalculator.resolveCoordinates("Lagos, Nigeria")
        assertEquals(6.5244, lagosLat, 0.0001)
        assertEquals(3.3792, lagosLon, 0.0001)

        val (manilaLat, manilaLon) = BirthChartCalculator.resolveCoordinates("Manila, Philippines")
        assertEquals(14.5995, manilaLat, 0.0001)
        assertEquals(120.9842, manilaLon, 0.0001)

        // Unlisted smaller town in Mississippi resolves inside Mississippi rather than random hash
        val (natchezLat, natchezLon) = BirthChartCalculator.resolveCoordinates("Natchez, Mississippi")
        assertEquals(32.2988, natchezLat, 0.0001)
        assertEquals(-90.1848, natchezLon, 0.0001)

        // Louisiana state suffix does not collide with Los Angeles ("LA") alias
        val (alexLaLat, alexLaLon) = BirthChartCalculator.resolveCoordinates("Alexandria, LA")
        assertEquals(30.4515, alexLaLat, 0.0001)
        assertEquals(-91.1871, alexLaLon, 0.0001)

        // Explicit coordinates string parses directly
        val (expLat, expLon) = BirthChartCalculator.resolveCoordinates("32.2988° N, 90.1848° W")
        assertEquals(32.2988, expLat, 0.0001)
        assertEquals(-90.1848, expLon, 0.0001)
    }

    @Test
    fun ephemerisAndBigThree_matchAstronomicalPositionsAndLocalTimezoneConversion() {
        // 1. 2000-03-20 07:35 UTC: Vernal Equinox -> Sun enters 0° Aries (~0.0° / 360.0°)
        val equinoxSky = BirthChartCalculator.computeSkyLongitudes(2000, 3, 20, 7, 35)
        val eqSun = equinoxSky[PlanetType.SUN]!!
        val eqSunDist = minOf(eqSun, 360.0 - eqSun)
        assertTrue("Sun at 2000 Vernal Equinox should be within 0.25° of 0° Aries, got $eqSun", eqSunDist < 0.25)

        // 2. 2000-01-06 18:14 UTC: Astronomical New Moon at ~15.8° Capricorn (285.8°), Moon & Sun conjunct
        val newMoonSky = BirthChartCalculator.computeSkyLongitudes(2000, 1, 6, 18, 14)
        val nmSun = newMoonSky[PlanetType.SUN]!!
        val nmMoon = newMoonSky[PlanetType.MOON]!!
        assertEquals(ZodiacSign.CAPRICORN, ZodiacSign.fromDegree(nmSun))
        assertEquals(ZodiacSign.CAPRICORN, ZodiacSign.fromDegree(nmMoon))
        assertTrue("Moon at 2000-01-06 18:14 UTC should be within 2° of Sun, diff=${kotlin.math.abs(nmMoon - nmSun)}", kotlin.math.abs(nmMoon - nmSun) < 2.0)

        // 3. 2000-01-01 12:00 UTC (J2000 epoch): verify outer planet signs against JPL/Swiss Ephemeris
        val j2kSky = BirthChartCalculator.computeSkyLongitudes(2000, 1, 1, 12, 0)
        assertEquals(ZodiacSign.CAPRICORN, ZodiacSign.fromDegree(j2kSky[PlanetType.SUN]!!))
        assertEquals(ZodiacSign.SCORPIO, ZodiacSign.fromDegree(j2kSky[PlanetType.MOON]!!))
        assertEquals(ZodiacSign.AQUARIUS, ZodiacSign.fromDegree(j2kSky[PlanetType.MARS]!!))
        assertEquals(ZodiacSign.ARIES, ZodiacSign.fromDegree(j2kSky[PlanetType.JUPITER]!!))
        assertEquals(ZodiacSign.TAURUS, ZodiacSign.fromDegree(j2kSky[PlanetType.SATURN]!!))
        assertEquals(ZodiacSign.AQUARIUS, ZodiacSign.fromDegree(j2kSky[PlanetType.URANUS]!!))
        assertEquals(ZodiacSign.AQUARIUS, ZodiacSign.fromDegree(j2kSky[PlanetType.NEPTUNE]!!))
        assertEquals(ZodiacSign.SAGITTARIUS, ZodiacSign.fromDegree(j2kSky[PlanetType.PLUTO]!!))

        // 4. Local Time -> UTC TimeZone resolution for Jackson, MS (America/Chicago) & sunrise Rising test
        val chartJackson = BirthChartCalculator.calculateChart(
            birthDate = "1995-06-21",
            birthTime = "06:00",
            birthCity = "Jackson, Mississippi",
            houseSystem = HouseSystem.PLACIDUS
        )
        assertEquals("America/Chicago", chartJackson.timeZoneId)
        val jacksonSun = chartJackson.placements.first { it.planet == PlanetType.SUN }
        // On 1995-06-21, Summer Solstice occurred at 21:34 UTC (4:34 PM CDT), so 06:00 AM CDT is ~29.5° Gemini
        assertEquals(ZodiacSign.GEMINI, jacksonSun.sign)
        assertTrue("Expected late Gemini Sun before 1995 solstice, got ${jacksonSun.degree}", jacksonSun.degree in 89.0..90.0)
        // Near local sunrise (~05:57 CDT on June 21 in Jackson), Ascendant is right near the Sun (~Gemini/Cancer)!
        assertTrue(
            "Near sunrise, Rising sign (${chartJackson.risingSign}) should be Gemini/Cancer, asc=${chartJackson.ascendantDegree}",
            chartJackson.risingSign == ZodiacSign.GEMINI || chartJackson.risingSign == ZodiacSign.CANCER
        )
        // By 18:00 CDT (23:00 UTC) on 1995-06-21, Sun has crossed into Cancer
        val chartJacksonEvening = BirthChartCalculator.calculateChart("1995-06-21", "18:00", "Jackson, Mississippi")
        assertEquals(ZodiacSign.CANCER, chartJacksonEvening.placements.first { it.planet == PlanetType.SUN }.sign)

        // 5. 12h AM/PM time parsing produces identical chart to 24h time
        val chart24 = BirthChartCalculator.calculateChart("1995-06-21", "14:30", "Jackson, MS")
        val chartPm = BirthChartCalculator.calculateChart("1995-06-21", "2:30 PM", "Jackson, MS")
        assertEquals(chart24.ascendantDegree, chartPm.ascendantDegree, 0.0001)
        assertEquals(chart24.placements.first().degree, chartPm.placements.first().degree, 0.0001)

        // 6. Aspects stay consistent and strictly within each ChartAspect's orb
        for (asp in chart24.aspects) {
            val orb = kotlin.math.abs(asp.exactDiffDeg - asp.aspect.angleDeg)
            assertTrue("Aspect orb $orb exceeded limit ${asp.aspect.orbDeg}", orb <= asp.aspect.orbDeg + 0.001)
        }
    }
}
