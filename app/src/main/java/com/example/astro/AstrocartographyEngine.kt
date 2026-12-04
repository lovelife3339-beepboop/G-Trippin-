package com.example.astro

import kotlin.math.*

object AstrocartographyEngine {

    val popularCities = listOf(
        CityLocation("Kyoto", "Japan", 35.0116, 135.7681, "Valleys", "Ancient temples, serene gardens, refined artistry"),
        CityLocation("Lisbon", "Portugal", 38.7223, -9.1393, "Shores", "Coastal radiance, sunlit tiled facades, historic seven hills"),
        CityLocation("Tokyo", "Japan", 35.6762, 139.6503, "Markets", "High-frequency innovation, electric urban neon, Michelin dining"),
        CityLocation("Paris", "France", 48.8566, 2.3522, "Valleys", "Artistic romance, philosophy, grand boulevards, literary cafes"),
        CityLocation("New York", "USA", 40.7128, -74.0060, "Markets", "Unrelenting ambition, financial crossroads, cultural powerhouse"),
        CityLocation("Bali (Ubud)", "Indonesia", -8.5069, 115.2625, "Valleys", "Spiritual retreats, lush terraced rice fields, sacred holistic living"),
        CityLocation("Honolulu", "USA", 21.3069, -157.8583, "Shores", "Pacific tropical haven, trade winds, healing oceanic rhythm"),
        CityLocation("Cape Town", "South Africa", -33.9249, 18.4241, "Shores", "Atlantic surf meets dramatic Table Mountain peaks, wine valleys"),
        CityLocation("London", "UK", 51.5074, -0.1278, "Markets", "Historic global nexus, publishing, theatre, royal heritage"),
        CityLocation("Buenos Aires", "Argentina", -34.6037, -58.3816, "Markets", "Tango cadence, late-night cafes, European architecture, deep passion"),
        CityLocation("Sydney", "Australia", -33.8688, 151.2093, "Shores", "Iconic harbor, coastal walks, sun-drenched beach lifestyle"),
        CityLocation("Reykjavik", "Iceland", 64.1466, -21.9426, "Shores", "Nordic geothermal frontier, volcanic poetry, aurora skies"),
        CityLocation("Vancouver", "Canada", 49.2827, -123.1207, "Mountains", "Temperate rainforest meets Pacific ocean, mountain recreation"),
        CityLocation("Cairo", "Egypt", 30.0444, 31.2357, "Valleys", "Timeless Nile history, ancient pyramids, magnetic desert energy"),
        CityLocation("Barcelona", "Spain", 41.3851, 2.1734, "Shores", "Catalan modernism, Mediterranean beaches, creative bohemian flair"),
        CityLocation("Dubai", "UAE", 25.2048, 55.2708, "Markets", "Futuristic desert metropolis, global wealth, architectural audacity"),
        CityLocation("Singapore", "Singapore", 1.3521, 103.8198, "Kitchens", "Botanical garden city, global finance, culinary crossroads"),
        CityLocation("San Francisco", "USA", 37.7749, -122.4194, "Shores", "Silicon Valley frontier, ocean mist, Victorian hills, progressive ideas"),
        CityLocation("Zurich", "Switzerland", 47.3769, 8.5417, "Mountains", "Alpine pristine lakes, banking precision, luxury and clean living"),
        CityLocation("Rio de Janeiro", "Brazil", -22.9068, -43.1729, "Shores", "Lush jungle monoliths framing white sand beaches, celebratory spirit"),
        CityLocation("Seoul", "South Korea", 37.5665, 126.9780, "Markets", "Hyper-modern K-culture, palace sanctuaries, 24/7 mountain-framed pulse"),
        CityLocation("Florence", "Italy", 43.7696, 11.2558, "Kitchens", "Renaissance art cradle, Tuscan rolling hills, handcrafted luxury"),
        CityLocation("Mexico City", "Mexico", 19.4326, -99.1332, "Valleys", "Vibrant culinary capital, art deco tree-lined avenues, ancient roots"),
        CityLocation("Athens", "Greece", 37.9838, 23.7275, "Shores", "Birthplace of democracy, Parthenon vistas, Aegean breezes"),
        CityLocation("Auckland", "New Zealand", -36.8485, 174.7633, "Shores", "City of sails, dormant volcanic cones, gateway to nature"),
        CityLocation("Montreal", "Canada", 45.5017, -73.5673, "Kitchens", "Bilingual culture, world-class jazz, cobblestone historic quarters"),
        CityLocation("Vienna", "Austria", 48.2082, 16.3738, "Valleys", "Imperial classical music, majestic palaces, refined coffeehouse culture"),
        CityLocation("Chiang Mai", "Thailand", 18.7883, 98.9853, "Mountains", "Misty northern mountains, golden Buddhist wats, digital nomad sanctuary"),
        CityLocation("Cusco", "Peru", -13.5319, -71.9675, "Mountains", "Andean high altitude, Incan stone masonry, spiritual portal"),
        CityLocation("Edinburgh", "UK", 55.9533, -3.1883, "Caves", "Gothic volcanic castle, stormy romantic skies, literary mystery"),
        CityLocation("Amsterdam", "Netherlands", 52.3676, 4.9041, "Shores", "Canal ring labyrinths, cycling freedom, open-minded innovation"),
        CityLocation("Medellin", "Colombia", 6.2442, -75.5812, "Valleys", "City of eternal spring, lush Andean valley, vibrant community warmth"),
        CityLocation("Marrakech", "Morocco", 31.6295, -7.9811, "Markets", "Ochre medina labyrinths, spice souks, Atlas mountain horizon"),
        CityLocation("Stockholm", "Sweden", 59.3293, 18.0686, "Shores", "Baltic archipelago, Scandinavian design, clean waters and forests"),
        CityLocation("Berlin", "Germany", 52.5200, 13.4050, "Kitchens", "Underground club culture, raw creativity, historical rebirth"),
        CityLocation("Prague", "Czech Republic", 50.0755, 14.4378, "Valleys", "City of a hundred spires, alchemy history, romantic castle bridges"),
        CityLocation("Santiago", "Chile", -33.4489, -70.6693, "Mountains", "Surrounded by snow-capped Andean peaks, booming modern energy"),
        CityLocation("Mumbai", "India", 19.0760, 72.8777, "Markets", "Arabian sea metropolis, Bollywood dreams, relentless vitality")
    )

    val allLocations: List<CityLocation> by lazy {
        popularCities + WorldSettlementsCatalog.townsAndSuburbs
    }

    private fun matchesCountryAlias(country: String, token: String): Boolean {
        if (country.contains(token, ignoreCase = true)) return true
        val normCountry = country.trim().lowercase()
        val normToken = token.trim().lowercase()
        return when (normCountry) {
            "usa" -> normToken in setOf("us", "u.s.", "u.s.a.", "united states", "united states of america", "america")
            "uk" -> normToken in setOf("u.k.", "united kingdom", "great britain", "england", "scotland", "wales", "britain")
            "uae" -> normToken in setOf("u.a.e.", "united arab emirates", "emirates")
            else -> false
        }
    }

    fun searchLocations(query: String, includeTownsAndSuburbs: Boolean = true): List<CityLocation> {
        val pool = if (includeTownsAndSuburbs) allLocations else popularCities
        if (query.isBlank()) return pool
        val clean = query.trim()
        val segments = clean.split(",").map { it.trim() }.filter { it.isNotBlank() }
        return pool.filter { city ->
            val directMatch = city.name.contains(clean, ignoreCase = true) ||
                matchesCountryAlias(city.country, clean) ||
                (city.metroArea?.contains(clean, ignoreCase = true) == true)
            if (directMatch) return@filter true

            if (segments.size >= 2) {
                segments.all { seg ->
                    city.name.contains(seg, ignoreCase = true) ||
                        matchesCountryAlias(city.country, seg) ||
                        (city.metroArea?.contains(seg, ignoreCase = true) == true)
                }
            } else {
                false
            }
        }
    }

    /**
     * Computes the base longitude shift based on user's birth details.
     */
    fun computeChartOffset(birthDate: String?, birthTime: String?, birthLon: Double?): Double {
        if (birthDate.isNullOrBlank() || birthTime.isNullOrBlank()) return 0.0
        val parts = birthDate.split("-").mapNotNull { it.toIntOrNull() }
        val timeParts = birthTime.split(":").mapNotNull { it.toIntOrNull() }
        val day = if (parts.size >= 3) parts[2] else 15
        val month = if (parts.size >= 2) parts[1] else 6
        val hour = if (timeParts.isNotEmpty()) timeParts[0] else 12
        val minute = if (timeParts.size >= 2) timeParts[1] else 0
        val lonOffset = birthLon ?: 0.0

        // Approximate Greenwich Sidereal Time rotation
        val fractionalDay = (hour + minute / 60.0) / 24.0
        val dayOfYear = (month - 1) * 30 + day
        val gstDeg = (100.0 + dayOfYear * 0.9856 + fractionalDay * 360.0 + lonOffset) % 360.0
        return gstDeg
    }

    /**
     * Generates all 40 astrocartography planetary lines (10 planets * 4 angles).
     */
    fun calculateAllLines(chartOffsetDeg: Double = 0.0): List<AstroLine> {
        val lines = mutableListOf<AstroLine>()
        for (planet in PlanetType.entries) {
            val baseMcLon = normalizeLongitude(planet.defaultRightAscensionDeg - chartOffsetDeg)
            val baseIcLon = normalizeLongitude(baseMcLon + 180.0)
            val baseAcLon = normalizeLongitude(baseMcLon - 90.0)
            val baseDcLon = normalizeLongitude(baseMcLon + 90.0)

            lines.add(AstroLine(planet, AngleType.MC, baseMcLon, "${planet.displayName} Career Line (MC): Ambition, public spotlight & career growth"))
            lines.add(AstroLine(planet, AngleType.IC, baseIcLon, "${planet.displayName} Home Line (IC): Emotional comfort, home peace & family roots"))
            lines.add(AstroLine(planet, AngleType.AC, baseAcLon, "${planet.displayName} First-Impression Line (AC): Personal energy, confidence & how others read you"))
            lines.add(AstroLine(planet, AngleType.DC, baseDcLon, "${planet.displayName} Relationship Line (DC): Dating, partnerships & the people you attract"))
        }
        return lines
    }

    /**
     * Computes the distance in km from a coordinate (lat, lon) to a planetary line.
     */
    fun distanceToLineKm(lat: Double, lon: Double, line: AstroLine): Double {
        val targetLon = when (line.angle) {
            AngleType.MC, AngleType.IC -> line.longitudeAtEquator
            AngleType.AC -> {
                // Rising curve: latitude creates a seasonal oblique angle
                normalizeLongitude(line.longitudeAtEquator + 35.0 * sin(Math.toRadians(lat)))
            }
            AngleType.DC -> {
                // Setting curve
                normalizeLongitude(line.longitudeAtEquator - 35.0 * sin(Math.toRadians(lat)))
            }
        }

        // Spherical longitude distance at current latitude
        var diffLon = abs(lon - targetLon)
        if (diffLon > 180.0) diffLon = 360.0 - diffLon

        val radLat = Math.toRadians(lat)
        val kmPerDegLon = 111.32 * cos(radLat)
        val distanceKm = diffLon * kmPerDegLon
        return distanceKm
    }

    fun normalizeLongitude(lon: Double): Double {
        var l = lon % 360.0
        if (l > 180.0) l -= 360.0
        if (l < -180.0) l += 360.0
        return l
    }

    /**
     * Produces a real-time comprehensive astrocartography & Human Design reading for a location.
     */
    fun analyzeLocation(
        lat: Double,
        lon: Double,
        locationName: String? = null,
        chartOffsetDeg: Double = 0.0,
        hdType: String? = null,
        hdAuthority: String? = null,
        hdEnvironment: String? = null
    ): LocationReading {
        val resolvedName = locationName ?: findNearestCity(lat, lon)?.name ?: "Coordinates (${"%.2f".format(lat)}, ${"%.2f".format(lon)})"
        val allLines = calculateAllLines(chartOffsetDeg)

        val influences = allLines.map { line ->
            val dist = distanceToLineKm(lat, lon, line)
            val orbRating = when {
                dist <= 250.0 -> "Right on the Line (0–250 km)"
                dist <= 500.0 -> "Strong Pull (250–500 km)"
                dist <= 850.0 -> "Noticeable Pull (500–850 km)"
                else -> "Light Background (>850 km)"
            }
            val influenceDesc = describeInfluence(line, dist)
            ProximityInfluence(line, dist, orbRating, influenceDesc)
        }.sortedBy { it.distanceKm }

        val activeInfluences = influences.filter { it.distanceKm <= 850.0 }
        val dominantLines = if (activeInfluences.isNotEmpty()) activeInfluences.take(4) else influences.take(2)

        // Calculate thematic scores based on planetary proximity
        var careerScore = 55
        var loveScore = 55
        var relocationScore = 55
        var travelScore = 55
        var spiritualScore = 55

        for (inf in activeInfluences) {
            val weight = ((850.0 - inf.distanceKm) / 850.0).coerceIn(0.0, 1.0)
            val boost = (weight * 35).toInt()
            when (inf.line.planet) {
                PlanetType.SUN -> {
                    careerScore += boost
                    travelScore += boost / 2
                }
                PlanetType.MOON -> {
                    relocationScore += boost
                    loveScore += boost / 2
                }
                PlanetType.MERCURY -> {
                    travelScore += boost
                    careerScore += boost / 3
                }
                PlanetType.VENUS -> {
                    loveScore += boost + 5
                    relocationScore += boost / 2
                }
                PlanetType.MARS -> {
                    careerScore += (boost * 0.8).toInt()
                    travelScore += boost / 2
                }
                PlanetType.JUPITER -> {
                    careerScore += boost
                    travelScore += boost
                    relocationScore += boost / 2
                }
                PlanetType.SATURN -> {
                    careerScore += (boost * 0.6).toInt()
                    relocationScore -= (boost * 0.2).toInt()
                }
                PlanetType.URANUS -> {
                    travelScore += boost
                    relocationScore -= (boost * 0.3).toInt()
                }
                PlanetType.NEPTUNE -> {
                    spiritualScore += boost
                    loveScore += boost / 3
                }
                PlanetType.PLUTO -> {
                    spiritualScore += boost
                    careerScore += boost / 3
                }
            }

            if (inf.line.angle == AngleType.MC) careerScore += (weight * 15).toInt()
            if (inf.line.angle == AngleType.IC) relocationScore += (weight * 18).toInt()
            if (inf.line.angle == AngleType.DC) loveScore += (weight * 18).toInt()
            if (inf.line.angle == AngleType.AC) {
                careerScore += (weight * 10).toInt()
                travelScore += (weight * 10).toInt()
            }
        }

        careerScore = careerScore.coerceIn(35, 99)
        loveScore = loveScore.coerceIn(35, 99)
        relocationScore = relocationScore.coerceIn(35, 99)
        travelScore = travelScore.coerceIn(35, 99)
        spiritualScore = spiritualScore.coerceIn(35, 99)

        val overallResonance = ((careerScore + loveScore + relocationScore + travelScore + spiritualScore) / 5)

        val scores = mapOf(
            "Career & Ambition" to careerScore,
            "Love & Attraction" to loveScore,
            "Relocation & Sanctuary" to relocationScore,
            "Travel & Discovery" to travelScore,
            "Spiritual Transcendence" to spiritualScore
        )
        val dominantTheme = scores.maxByOrNull { it.value }?.key ?: "Balanced Integration"

        val opportunities = mutableListOf<String>()
        val challenges = mutableListOf<String>()
        val nearestForVibe = findNearestCity(lat, lon)?.takeIf {
            abs(it.latitude - lat) < 1.5 && abs(it.longitude - lon) < 1.5
        }
        val cityReality = CityVibeRealityEngine.cityRealityFor(resolvedName, nearestForVibe?.environmentType)

        val topInf = dominantLines.firstOrNull()
        val angleVibe = when (topInf?.line?.angle) {
            AngleType.MC -> "work, status, and who sees your name"
            AngleType.IC -> "how grounded you feel at home and behind closed doors"
            AngleType.AC -> "how fast people read your aura the second you walk in"
            AngleType.DC -> "who you attract in love, friendships, and collabs"
            null -> "your daily habits and self-direction"
        }

        if (topInf != null && topInf.distanceKm <= 600.0) {
            when (topInf.line.planet) {
                PlanetType.SUN -> {
                    opportunities.add("You can't hide in $resolvedName — people clock your presence fast, giving your confidence and career pitches instant spotlight.")
                    opportunities.add("Natural vitality wakes up here; stepping up to lead feels easy instead of awkward.")
                    challenges.add("Always being 'on' fries your battery quick. Guard quiet mornings so ego noise or burnout doesn't sneak up.")
                }
                PlanetType.MOON -> {
                    opportunities.add("Your shoulders drop within two days. Neighborhoods, late-night spots, and daily errands feel weirdly familiar right off the plane.")
                    opportunities.add("Easy soil for real friendships, warm food spots, and trusting your gut without overthinking.")
                    challenges.add("You soak up the room's mood like a sponge — heavy crowds, bad weather, or moody company hit harder here.")
                }
                PlanetType.VENUS -> {
                    opportunities.add("$resolvedName feels sweeter right out the gate: better chemistry, warmer strangers, killer aesthetics, and natural charm.")
                    opportunities.add("Creative flow, romantic energy, and effortless social wins come cheap without forcing it.")
                    challenges.add("The tab runs up fast when everything looks this good. Watch impulse spending and don't excuse red flags just for the vibe.")
                }
                PlanetType.JUPITER -> {
                    opportunities.add("Real-world serendipity clicks here — random coffee-line intros, surprise upgrades, mentors, and bold leaps paying off.")
                    opportunities.add("Big-picture optimism comes back fast; small worries shrink down to size.")
                    challenges.add("Jupiter scales up bad habits too. Don't overbook your calendar or sign pricey leases on pure hype.")
                }
                PlanetType.MARS -> {
                    opportunities.add("Straight espresso in your bloodstream — you wake up ready to ship work, hit hard workouts, and take bold swings you'd stall on at home.")
                    challenges.add("Zero patience for slow walkers, flaky crowds, or red tape. Burn that edge in motion or it turns into petty friction.")
                }
                PlanetType.MERCURY -> {
                    opportunities.add("Your brain runs at 2x speed in $resolvedName — sharp banter, killer writing sprints, fast deals, and smart circles.")
                    challenges.add("20-browser-tab brain past midnight. Noise and nonstop chatter will scatter your focus if you don't unplug on purpose.")
                }
                PlanetType.SATURN -> {
                    opportunities.add("Zero fluff, real equity. $resolvedName rewards consistent grind — prime ground for career respect, savings, and long-game roots.")
                    challenges.add("This town makes you earn every inch. Bureaucracy drags, mornings feel heavier, and lonely spells test you early on.")
                }
                PlanetType.URANUS -> {
                    opportunities.add("Stale routines snap fast here — wild plot twists, offbeat friends, sudden pivots, and freedom to be your weirdest self.")
                    challenges.add("Forget neat predictability. Last-minute plan flips and wired nerves make quiet domestic routine tough.")
                }
                PlanetType.NEPTUNE -> {
                    opportunities.add("High creative and intuitive Wi-Fi — art, music, film, and gut instincts hit deeper in $resolvedName than most cities.")
                    challenges.add("Foggy logistics and blurry boundaries. Double-check leases, bills, and people's follow-through.")
                }
                PlanetType.PLUTO -> {
                    opportunities.add("Total shed-your-old-skin energy. Fake small talk dies on impact here and you walk away sharper and clear-eyed.")
                    challenges.add("Nothing stays swept under the rug — deep triggers and power dynamics surface fast whether you asked for them or not.")
                }
            }
        } else {
            opportunities.add("Clean slate in $resolvedName — no heavy planetary line bossing you around, so you hear your own mind clearly.")
            opportunities.add("Room to set your own pace for work or rest without external chaos pulling you off course.")
            challenges.add("Nobody hands you free adrenaline here; you have to supply your own spark and structure.")
        }

        // Weave in the street-level city reality alongside the planetary line
        opportunities.add("On the ground: ${cityReality.realLift}")
        challenges.add("The real grind: ${cityReality.realGrit}")

        // Human Design analysis
        val (hdScore, hdText) = evaluateHumanDesign(lat, lon, hdType, hdAuthority, hdEnvironment)

        val summary = buildString {
            append("$resolvedName ($overallResonance/100): ${cityReality.atmosphere} ")
            if (topInf != null && topInf.distanceKm <= 500.0) {
                append("Your ${topInf.line.label} cuts right near town (${"%.0f".format(topInf.distanceKm)} km out), turning the dial up on $angleVibe. ")
            } else if (topInf != null && topInf.distanceKm <= 850.0) {
                append("Your ${topInf.line.label} hums in the background (${"%.0f".format(topInf.distanceKm)} km out), nudging $angleVibe without overwhelming you. ")
            } else {
                append("No loud line dominates here, leaving the street-level vibe in the driver's seat. ")
            }
            append("Strongest lane: $dominantTheme.")
        }

        return LocationReading(
            locationName = resolvedName,
            latitude = lat,
            longitude = lon,
            dominantLines = dominantLines,
            careerScore = careerScore,
            loveScore = loveScore,
            relocationScore = relocationScore,
            travelScore = travelScore,
            spiritualScore = spiritualScore,
            overallResonanceScore = overallResonance,
            dominantTheme = dominantTheme,
            readingSummary = summary,
            opportunities = opportunities,
            challenges = challenges,
            humanDesignAnalysis = hdText,
            humanDesignScore = hdScore
        )
    }

    private fun describeInfluence(line: AstroLine, distKm: Double): String {
        val angleDetail = when (line.angle) {
            AngleType.MC -> "puts your work & reputation on blast (Career/MC) — people notice your moves fast"
            AngleType.IC -> "hits your home-base nerve (Home/IC) — makes roots feel comforting or stirs deep family stuff"
            AngleType.AC -> "amps up your aura the second you walk in (First-Impression/AC) — pure personal presence"
            AngleType.DC -> "acts like a magnet for dating, partners & mirror-effect people (Relationships/DC)"
        }
        return "${line.planet.displayName} $angleDetail (${"%.0f".format(distKm)} km out)."
    }

    fun findNearestCity(lat: Double, lon: Double): CityLocation? {
        return findNearestCity(lat, lon, includeTownsAndSuburbs = true)
    }

    fun findNearestCity(lat: Double, lon: Double, includeTownsAndSuburbs: Boolean): CityLocation? {
        val pool = if (includeTownsAndSuburbs) allLocations else popularCities
        return pool.minByOrNull { city ->
            val dLat = lat - city.latitude
            val dLon = lon - city.longitude
            dLat * dLat + dLon * dLon
        }
    }

    private fun evaluateHumanDesign(
        lat: Double,
        lon: Double,
        hdType: String?,
        hdAuthority: String?,
        hdEnvironment: String?
    ): Pair<Int, String> {
        val nearestCity = findNearestCity(lat, lon)
        val cityEnv = nearestCity?.environmentType ?: "Shores"

        var baseScore = 78
        val analysis = StringBuilder()

        if (!hdType.isNullOrBlank()) {
            analysis.append("**Your Battery Type ($hdType)**: ")
            when (hdType) {
                "Projector" -> {
                    analysis.append("Protect your battery here. Look for places and people that recognize your strengths and invite you in instead of forcing non-stop hustle. ")
                    baseScore += 5
                }
                "Generator", "Manifesting Generator" -> {
                    analysis.append("Pay attention to your gut excitement here. When a neighborhood or project sparks a real 'yes!', your energy flows—if it drains you, don't force it. ")
                    baseScore += 8
                }
                "Manifestor" -> {
                    analysis.append("Great room to start bold ideas on your own terms—just give people a quick heads-up before switching plans so nobody gets caught off guard. ")
                    baseScore += 6
                }
                "Reflector" -> {
                    analysis.append("You naturally pick up the mood of whatever crowd you're around. Hang out in local parks and cafes to see how the neighborhood actually feels before committing. ")
                    baseScore += 4
                }
            }
        }

        if (!hdAuthority.isNullOrBlank()) {
            analysis.append("\n**How You Best Decide ($hdAuthority)**: ")
            when (hdAuthority) {
                "Emotional (Solar Plexus)" -> analysis.append("Don't sign big leases or commit on the spot when you're super hyped or super stressed. Sleep on it through a few mood shifts until it feels calmly settled.")
                "Sacral" -> analysis.append("Listen to your instant gut check ('uh-huh!' vs 'nope') as you walk around local streets.")
                "Splenic" -> analysis.append("Trust your quiet first-second instinct the moment you land or step into a building.")
                "Environmental / Mental" -> analysis.append("How a space feels matters most for your clarity—test different rooms and cafes to see where your mind feels sharpest.")
                else -> analysis.append("Give yourself your usual breathing room before saying yes to major travel or moving plans.")
            }
        }

        if (!hdEnvironment.isNullOrBlank()) {
            val envMatch = hdEnvironment.equals(cityEnv, ignoreCase = true)
            analysis.append("\n**Space & Vibe Match**: You recharge best around **$hdEnvironment**, and this region feels a lot like **$cityEnv**.")
            if (envMatch) {
                analysis.append(" ✨ **Natural environment match!** This backdrop should help your nervous system settle in faster.")
                baseScore += 12
            } else {
                analysis.append(" Look for local pockets that bring in your $hdEnvironment vibe (like cozy side streets, quiet rooms, or water views).")
            }
        } else {
            analysis.append("\n**Regional Vibe**: Naturally leans toward **$cityEnv** energy (${nearestCity?.description ?: "easygoing local scenery"}).")
        }

        return Pair(baseScore.coerceIn(50, 98), analysis.toString().trim())
    }

    /**
     * Calculates planetary line crossing intersections (parans) for heatmap visualization.
     */
    fun computeCrossingPoints(chartOffsetDeg: Double = 0.0, filterGoal: HeatmapGoal = HeatmapGoal.ALL_CROSSINGS): List<CrossingPoint> {
        val lines = calculateAllLines(chartOffsetDeg)
        val crossings = mutableListOf<CrossingPoint>()

        // Crossing occurs where MC/IC lines (vertical meridians) intersect AC/DC curves (sinusoidal curves)
        val mcIcLines = lines.filter { it.angle == AngleType.MC || it.angle == AngleType.IC }
        val acDcLines = lines.filter { it.angle == AngleType.AC || it.angle == AngleType.DC }

        for (vLine in mcIcLines) {
            for (cLine in acDcLines) {
                // Determine latitude where AC/DC curve intersects the MC/IC longitude
                // cLine.longitude(lat) = cLine.lonEquator +/- 35.0 * sin(lat)
                // vLine.lonEquator = cLine.lonEquator +/- 35.0 * sin(lat)
                // sin(lat) = (vLine.lonEquator - cLine.lonEquator) / (+/- 35.0)
                var diff = normalizeLongitude(vLine.longitudeAtEquator - cLine.longitudeAtEquator)
                val sign = if (cLine.angle == AngleType.AC) 1.0 else -1.0
                val sinVal = (diff / (35.0 * sign))

                if (abs(sinVal) <= 1.0) {
                    val latRad = Math.asin(sinVal)
                    val latDeg = Math.toDegrees(latRad)

                    if (latDeg in -75.0..75.0) {
                        val lonDeg = vLine.longitudeAtEquator

                        // Categorize crossing
                        val category = when {
                            (vLine.planet == PlanetType.SUN || vLine.planet == PlanetType.JUPITER || cLine.planet == PlanetType.SUN || cLine.planet == PlanetType.JUPITER) && (vLine.angle == AngleType.MC || cLine.angle == AngleType.MC) -> "Career"
                            (vLine.planet == PlanetType.VENUS || vLine.planet == PlanetType.MOON || cLine.planet == PlanetType.VENUS) && (vLine.angle == AngleType.DC || cLine.angle == AngleType.DC) -> "Love"
                            (vLine.planet == PlanetType.MOON || vLine.planet == PlanetType.JUPITER) && (vLine.angle == AngleType.IC || cLine.angle == AngleType.IC) -> "Sanctuary"
                            (vLine.planet == PlanetType.NEPTUNE || vLine.planet == PlanetType.PLUTO || cLine.planet == PlanetType.NEPTUNE) -> "Spiritual"
                            else -> "Travel"
                        }

                        // Filter by goal if requested
                        val matchesGoal = when (filterGoal) {
                            HeatmapGoal.ALL_CROSSINGS -> true
                            HeatmapGoal.CAREER -> category == "Career"
                            HeatmapGoal.LOVE -> category == "Love"
                            HeatmapGoal.SANCTUARY -> category == "Sanctuary"
                            HeatmapGoal.SPIRITUAL -> category == "Spiritual"
                        }

                        if (matchesGoal) {
                            val intensity = when (category) {
                                "Career", "Love" -> 0.95f
                                "Sanctuary" -> 0.85f
                                "Spiritual" -> 0.90f
                                else -> 0.75f
                            }
                            crossings.add(
                                CrossingPoint(
                                    latitude = latDeg,
                                    longitude = lonDeg,
                                    line1 = vLine,
                                    line2 = cLine,
                                    crossingName = "${vLine.planet.symbol}${vLine.angle.code} ✕ ${cLine.planet.symbol}${cLine.angle.code}",
                                    intensity = intensity,
                                    primaryCategory = category
                                )
                            )
                        }
                    }
                }
            }
        }
        return crossings
    }

    /**
     * Generates a realistic historical and future planetary transit timeline for a given location.
     */
    fun computeTransitTimeline(reading: LocationReading): List<PlanetaryTransitEvent> {
        val dominantPlanet = reading.dominantLines.firstOrNull()?.line?.planet ?: PlanetType.SUN
        val dominantAngle = reading.dominantLines.firstOrNull()?.line?.angle ?: AngleType.MC
        val secondPlanet = reading.dominantLines.getOrNull(1)?.line?.planet ?: PlanetType.JUPITER

        return listOf(
            PlanetaryTransitEvent(
                yearMonth = "2021-06",
                dateLabel = "Jun 2021",
                planet = dominantPlanet,
                angle = dominantAngle,
                resonanceIntensity = 74,
                phaseType = "Harmonic Sextile",
                theme = "Initial Catalyst & Seed Calling",
                historicalOrFuture = "Historical",
                guidance = "Past transit that first awakened curiosity or synchronicities connecting you to this region."
            ),
            PlanetaryTransitEvent(
                yearMonth = "2023-09",
                dateLabel = "Sep 2023",
                planet = secondPlanet,
                angle = AngleType.AC,
                resonanceIntensity = 82,
                phaseType = "Trine Integration",
                theme = "Identity Alignment & Expansion",
                historicalOrFuture = "Historical",
                guidance = "Period where career lessons or relational shifts prepared you to receive this location's frequency."
            ),
            PlanetaryTransitEvent(
                yearMonth = "2025-04",
                dateLabel = "Apr 2025",
                planet = dominantPlanet,
                angle = dominantAngle,
                resonanceIntensity = 89,
                phaseType = "Conjunction Transit",
                theme = "Recent Direct Alignment",
                historicalOrFuture = "Historical",
                guidance = "A peak doorway opening unexpected professional contacts, travel invitations, or creative clarity."
            ),
            PlanetaryTransitEvent(
                yearMonth = "2026-12",
                dateLabel = "Dec 2026",
                planet = dominantPlanet,
                angle = dominantAngle,
                resonanceIntensity = 96,
                phaseType = "Peak Culmination",
                theme = "Maximum Astrological Culmination",
                historicalOrFuture = "Upcoming",
                guidance = "Prime optimal window! Golden opportunity for relocation moves, sabbatical stays, or product launches."
            ),
            PlanetaryTransitEvent(
                yearMonth = "2027-08",
                dateLabel = "Aug 2027",
                planet = secondPlanet,
                angle = AngleType.DC,
                resonanceIntensity = 91,
                phaseType = "Venus-Jupiter Trine",
                theme = "Social Harmony & Partnership Portal",
                historicalOrFuture = "Upcoming",
                guidance = "Magnetic timeframe for forging lifelong collaborative bonds, romantic milestones, or community integration."
            ),
            PlanetaryTransitEvent(
                yearMonth = "2028-03",
                dateLabel = "Mar 2028",
                planet = PlanetType.SATURN,
                angle = AngleType.IC,
                resonanceIntensity = 78,
                phaseType = "Grounding Foundation",
                theme = "Long-Term Roots & Asset Mastery",
                historicalOrFuture = "Upcoming",
                guidance = "Ideal phase for signing long-term property leases, establishing residency, and stabilizing domestic roots."
            )
        )
    }

    /**
     * Builds a comprehensive Detailed Location Profile including historical planetary lines
     * and birth-chart-calibrated positive & negative potential influences in casual brunch-style English.
     */
    fun buildDetailedLocationProfile(
        lat: Double,
        lon: Double,
        locationName: String? = null,
        birthDate: String?,
        birthTime: String?,
        birthCity: String?,
        birthLat: Double?,
        birthLon: Double?,
        hdType: String?,
        hdAuthority: String?,
        hdEnvironment: String?
    ): DetailedLocationProfile {
        val safeDate = birthDate?.takeIf { it.isNotBlank() } ?: "1995-06-21"
        val safeTime = birthTime?.takeIf { it.isNotBlank() } ?: "14:30"
        val safeCity = birthCity?.takeIf { it.isNotBlank() } ?: "New York, USA"

        val chart = BirthChartCalculator.calculateChart(
            birthDate = safeDate,
            birthTime = safeTime,
            birthCity = safeCity
        )
        val effectiveBirthLon = birthLon ?: chart.birthLongitude
        val chartOffset = computeChartOffset(safeDate, safeTime, effectiveBirthLon)

        val reading = analyzeLocation(
            lat = lat,
            lon = lon,
            locationName = locationName,
            chartOffsetDeg = chartOffset,
            hdType = hdType ?: chart.humanDesignType,
            hdAuthority = hdAuthority ?: chart.humanDesignAuthority,
            hdEnvironment = hdEnvironment ?: chart.humanDesignEnvironment
        )

        val nearestCity = findNearestCity(lat, lon)?.takeIf { city ->
            val dLat = abs(city.latitude - lat)
            val dLon = abs(city.longitude - lon)
            dLat < 1.5 && dLon < 1.5
        }

        val birthYear = safeDate.split("-").firstOrNull()?.toIntOrNull() ?: 1995
        val dom1 = reading.dominantLines.getOrNull(0)
        val dom2 = reading.dominantLines.getOrNull(1)
        val dom3 = reading.dominantLines.getOrNull(2)

        val allLines = calculateAllLines(chartOffset)
        val linesWithDist = allLines.map { line ->
            line to distanceToLineKm(lat, lon, line)
        }.sortedBy { it.second }

        // Historical Planetary Lines anchored to user's birth chart cycles & progressed arcs at this coordinate
        val jupiterLine = linesWithDist.firstOrNull { it.first.planet == PlanetType.JUPITER } ?: (allLines.first() to 420.0)
        val saturnLine = linesWithDist.firstOrNull { it.first.planet == PlanetType.SATURN } ?: (allLines.first() to 510.0)
        val venusLine = linesWithDist.firstOrNull { it.first.planet == PlanetType.VENUS } ?: (allLines.first() to 380.0)
        val outerLine = linesWithDist.firstOrNull {
            it.first.planet == PlanetType.URANUS || it.first.planet == PlanetType.NEPTUNE || it.first.planet == PlanetType.PLUTO
        } ?: (allLines.last() to 450.0)

        val p1 = dom1?.line?.planet ?: PlanetType.SUN
        val a1 = dom1?.line?.angle ?: AngleType.MC
        val p1Dist = dom1?.distanceKm ?: 260.0

        val jupiterYear = birthYear + 24
        val saturnYear = birthYear + 29
        val historicalLines = listOf(
            HistoricalPlanetaryLine(
                eraLabel = "Day-One Birth Baseline",
                yearRange = "$birthYear • Since Birth",
                planet = p1,
                angle = a1,
                orbKmAtLocation = p1Dist,
                intensity = (100 - (p1Dist / 12.0)).toInt().coerceIn(64, 98),
                headline = "${p1.displayName} ${a1.code} Baseline Line",
                storySummary = "Since day one, your ${p1.displayName} line has run right near ${reading.locationName} (${"%.0f".format(p1Dist)} km away). Whenever this area caught your eye in movies or random daydreams, that was your ${p1.displayName} ${a1.displayName} connection waving hello."
            ),
            HistoricalPlanetaryLine(
                eraLabel = "Big Growth & Luck Cycle",
                yearRange = "$jupiterYear–${jupiterYear + 1}",
                planet = jupiterLine.first.planet,
                angle = jupiterLine.first.angle,
                orbKmAtLocation = jupiterLine.second,
                intensity = 89,
                headline = "Expansion & Lucky Doorway Chapter",
                storySummary = "Around age 24, Jupiter completed a full trip back to where it was when you were born—lighting up your ${jupiterLine.first.label} line here and sparking wanderlust, mentors, or lucky breaks tied to this part of the map."
            ),
            HistoricalPlanetaryLine(
                eraLabel = "Heart & Taste Shift",
                yearRange = "2021–2022",
                planet = venusLine.first.planet,
                angle = venusLine.first.angle,
                orbKmAtLocation = venusLine.second,
                intensity = 84,
                headline = "Taste, Aesthetics & Relationship Glow",
                storySummary = "Slow-moving sky cycles synced up with your ${venusLine.first.label} line (${"%.0f".format(venusLine.second)} km away), quietly shaping what kind of aesthetic, lifestyle, and relationships feel magnetic to you here."
            ),
            HistoricalPlanetaryLine(
                eraLabel = "Grown-Up Reality Check",
                yearRange = "$saturnYear–${saturnYear + 1}",
                planet = saturnLine.first.planet,
                angle = saturnLine.first.angle,
                orbKmAtLocation = saturnLine.second,
                intensity = 78,
                headline = "Roots, Boundaries & Long-Term Fit",
                storySummary = "Saturn's reality-check cycle near your ${saturnLine.first.label} line asks the practical questions: 'Does this place actually fit my budget, routine, and peace of mind?' It clears out distractions."
            ),
            HistoricalPlanetaryLine(
                eraLabel = "Big Recent Vibe Shift",
                yearRange = "2024–2025",
                planet = outerLine.first.planet,
                angle = outerLine.first.angle,
                orbKmAtLocation = outerLine.second,
                intensity = 92,
                headline = "${outerLine.first.planet.displayName} Fresh Chapter Energy",
                storySummary = "Over the last couple years, slow outer planets woke up your ${outerLine.first.label} line here—turning ${reading.locationName} from a cool pin on the map into a place you actually feel called to explore."
            )
        )

        // Build Positive & Negative Influences cross-referenced with user's CalculatedBirthChart
        val positiveInfluences = mutableListOf<BirthChartLocationInfluence>()
        val negativeInfluences = mutableListOf<BirthChartLocationInfluence>()

        val sunPlacement = chart.placements.firstOrNull { it.planet == PlanetType.SUN }
        val moonPlacement = chart.placements.firstOrNull { it.planet == PlanetType.MOON }
        val venusPlacement = chart.placements.firstOrNull { it.planet == PlanetType.VENUS }
        val saturnPlacement = chart.placements.firstOrNull { it.planet == PlanetType.SATURN }
        val marsPlacement = chart.placements.firstOrNull { it.planet == PlanetType.MARS }

        reading.dominantLines.take(3).forEach { inf ->
            val natalP = chart.placements.firstOrNull { it.planet == inf.line.planet } ?: sunPlacement
            val natalRef = if (natalP != null) {
                "Your natal ${natalP.planet.displayName} in ${natalP.sign.displayName} (House ${natalP.house})"
            } else {
                "Your ${chart.risingSign.displayName} Rising signature"
            }

            val posTitle: String
            val posText: String
            val negTitle: String
            val negText: String
            when (inf.line.planet) {
                PlanetType.SUN -> {
                    posTitle = "Main-Character Confidence & Career Glow"
                    posText = "With ${inf.line.label} just ${"%.0f".format(inf.distanceKm)} km away, your ${natalP?.sign?.displayName ?: "natal"} confidence switches into high-beam mode. People remember your name after one coffee chat, and leadership opportunities feel way less awkward."
                    negTitle = "Spotlight Fatigue & Ego Overheating"
                    negText = "Being constantly 'on' here can drain your battery if you say yes to every brunch invite. Schedule solo mornings so your ambition doesn't tip into burnout."
                }
                PlanetType.MOON -> {
                    posTitle = "Sunday-Reset Comfort & Emotional Safety"
                    posText = "${inf.line.label} wraps your ${natalP?.sign?.displayName ?: "Moon"} in warm linen. Neighborhoods here feel oddly familiar right off the plane—ideal for nesting, deep sleep, and finding your people."
                    negTitle = "Mood-Sponge Sensitivity"
                    negText = "You absorb the emotional weather of everyone at the table faster here. Guard your peace around dramatic friends or gloomy winter stretches."
                }
                PlanetType.VENUS -> {
                    posTitle = "Effortless Romance, Taste & Pretty Privileges"
                    posText = "At ${"%.0f".format(inf.distanceKm)} km from ${inf.line.label}, your ${venusPlacement?.sign?.displayName ?: "Venus"} charm multiplies. Expect flirtier banter, killer creative inspiration, and stumbling into the best aesthetic cafes without trying."
                    negTitle = "Treat-Yourself Overspending & Rose-Tinted Glasses"
                    negText = "Everything looks so pretty here that budgeting takes discipline. Also double-check red flags in new flings instead of romanticizing the backdrop."
                }
                PlanetType.JUPITER -> {
                    posTitle = "Cosmic Cheat Code for Luck & Big Upgrades"
                    posText = "${inf.line.label} inflates your good fortune like free bottomless mimosas. Mentors, travel upgrades, and wild 'wait, how did I land this?' wins happen naturally for your chart."
                    negTitle = "Overcommitting Your Calendar"
                    negText = "Your optimism runs high here, making it tempting to promise three huge projects at once. Keep one foot grounded before signing expensive leases."
                }
                PlanetType.MERCURY -> {
                    posTitle = "Quick-Witted Networking & Writing Flow"
                    posText = "Your brain sparks at 2x speed under ${inf.line.label}. Great for podcasts, pitches, learning the local language, and turning casual cafe chats into real collabs."
                    negTitle = "20-Browser-Tab Overthinking"
                    negText = "Mental chatter can stay loud past midnight. Swap late-night scrolling for walks near water so your nervous system actually powers down."
                }
                PlanetType.MARS -> {
                    posTitle = "Unstoppable Momentum & Bold Moves"
                    posText = "${inf.line.label} hands your ${marsPlacement?.sign?.displayName ?: "Mars"} extra espresso shots. Deadlines get crushed, workouts feel electric, and you stop hesitating on scary leaps."
                    negTitle = "Spicy Patience & Transit Drama"
                    negText = "Minor delays or pushy strangers can trigger snap reactions faster than normal. Channel the heat into fitness or ambitious projects rather than petty arguments."
                }
                PlanetType.SATURN -> {
                    posTitle = "Adulting Superpower & Long-Game Respect"
                    posText = "${inf.line.label} turns dreams into real equity, credentials, and savings. Mentors take you seriously when you show up prepared under your ${saturnPlacement?.sign?.displayName ?: "Saturn"} discipline."
                    negTitle = "Heavy To-Do List Vibes & Imposter Syndrome"
                    negText = "This place doesn't reward shortcuts—Bureaucracy can feel slow and lonely at first until you build your core routine."
                }
                PlanetType.URANUS -> {
                    posTitle = "Plot-Twist Breakthroughs & Authentic Freedom"
                    posText = "${inf.line.label} breaks stale routines wide open. Expect eccentric friends, sudden career pivots, and finally dressing or creating without worrying who approves."
                    negTitle = "Unpredictable Logistics & Restless Sleep"
                    negText = "Plans shift last-minute under Uranus lines. Better for exhilarating chapters and reinvention than predictable 9-to-5 domestic boredom."
                }
                PlanetType.NEPTUNE -> {
                    posTitle = "Dreamy Intuition & Artistic Transcendence"
                    posText = "Under ${inf.line.label}, your intuition reads rooms before words are spoken. Musicians, designers, and spiritual seekers hit uncanny creative flow here."
                    negTitle = "Blurry Boundaries & Spacey Logistics"
                    negText = "Read contracts twice and keep clear time boundaries. It's easy to lose track of errands when you're floating in creative daydreams."
                }
                PlanetType.PLUTO -> {
                    posTitle = "Total Phoenix Glow-Up & Magnetic Presence"
                    posText = "${inf.line.label} strips away fake small talk and hands you real personal power. You leave this destination unrecognizable in the best, strongest way."
                    negTitle = "Intense Shadow Work & Power Clashes"
                    negText = "Hidden habits come to the surface fast—no sweeping feelings under the rug here. Amazing for therapy, transformation, and fierce honesty; tough for casual escapism."
                }
            }

            positiveInfluences.add(
                BirthChartLocationInfluence(
                    title = posTitle,
                    natalReference = natalRef,
                    locationalLine = "${inf.line.label} (${"%.0f".format(inf.distanceKm)} km)",
                    isPositive = true,
                    impactScore = (9 - (inf.distanceKm / 180.0).toInt()).coerceIn(6, 10),
                    explanation = posText
                )
            )
            negativeInfluences.add(
                BirthChartLocationInfluence(
                    title = negTitle,
                    natalReference = natalRef,
                    locationalLine = "${inf.line.label} (${"%.0f".format(inf.distanceKm)} km)",
                    isPositive = false,
                    impactScore = (8 - (inf.distanceKm / 220.0).toInt()).coerceIn(4, 9),
                    explanation = negText
                )
            )
        }

        // Cross-reference Human Design & Natal Aspects for an extra personalized pro and con
        val trineOrSextile = chart.aspects.firstOrNull {
            it.aspect == ChartAspect.TRINE || it.aspect == ChartAspect.SEXTILE
        }
        if (trineOrSextile != null) {
            positiveInfluences.add(
                BirthChartLocationInfluence(
                    title = "Natal Aspect Harmony Amplifier",
                    natalReference = "${trineOrSextile.planet1.displayName} ${trineOrSextile.aspect.displayName} ${trineOrSextile.planet2.displayName}",
                    locationalLine = "Human Design ${chart.humanDesignEnvironment} Alignment",
                    isPositive = true,
                    impactScore = 9,
                    explanation = "Because your chart already has a natural ${trineOrSextile.aspect.displayName} between ${trineOrSextile.planet1.displayName} and ${trineOrSextile.planet2.displayName}, ${reading.locationName}'s ${nearestCity?.environmentType ?: "local"} pacing lets your ${chart.humanDesignType} strategy click without forcing things."
                )
            )
        }

        val squareOrOpp = chart.aspects.firstOrNull {
            it.aspect == ChartAspect.SQUARE || it.aspect == ChartAspect.OPPOSITION
        }
        if (squareOrOpp != null) {
            negativeInfluences.add(
                BirthChartLocationInfluence(
                    title = "Natal Tension Trigger to Watch",
                    natalReference = "${squareOrOpp.planet1.displayName} ${squareOrOpp.aspect.displayName} ${squareOrOpp.planet2.displayName}",
                    locationalLine = "${dom2?.line?.label ?: "Ambient Field"} Cross-Current",
                    isPositive = false,
                    impactScore = 7,
                    explanation = "Your natal ${squareOrOpp.planet1.displayName}-${squareOrOpp.planet2.displayName} ${squareOrOpp.aspect.displayName} can get poked when busy travel triggers hustle vs rest. Lean on your ${chart.humanDesignAuthority} authority before saying yes to big commitments here."
                )
            )
        } else if (moonPlacement != null) {
            negativeInfluences.add(
                BirthChartLocationInfluence(
                    title = "Nervous System Recharge Check",
                    natalReference = "Moon in ${moonPlacement.sign.displayName} (House ${moonPlacement.house})",
                    locationalLine = "${nearestCity?.environmentType ?: "Local"} Pacing",
                    isPositive = false,
                    impactScore = 6,
                    explanation = "Keep your ${moonPlacement.sign.displayName} Moon nourished with familiar rituals—if local pacing clashes with your ${chart.humanDesignEnvironment} need, carve out quiet corner cafes."
                )
            )
        }

        val cityReality = CityVibeRealityEngine.cityRealityFor(reading.locationName, nearestCity?.environmentType)
        val brunchVerdict = buildString {
            append("The real deal on ${reading.locationName} (${reading.overallResonanceScore}/100) for your ${chart.placements.first().sign.displayName} Sun & ${chart.risingSign.displayName} Rising: ")
            if (dom1 != null) {
                append("Your ${dom1.line.label} (${"%.0f".format(dom1.distanceKm)} km) sets the mood — ")
            }
            append("The Lift: ${cityReality.realLift} ")
            append("The Grit: ${cityReality.realGrit} ")
            append("As a ${chart.humanDesignType}, lean into ${reading.dominantTheme.lowercase()} and pace your battery.")
        }

        return DetailedLocationProfile(
            reading = reading,
            cityInfo = nearestCity,
            chart = chart,
            historicalPlanetaryLines = historicalLines,
            positiveInfluences = positiveInfluences,
            negativeInfluences = negativeInfluences,
            brunchVerdict = brunchVerdict
        )
    }

    fun compareCitiesRealDeal(
        cityAInput: String,
        cityBInput: String,
        chartOffsetDeg: Double,
        userProfile: com.example.data.model.UserProfile?,
        latA: Double? = null,
        lonA: Double? = null,
        latB: Double? = null,
        lonB: Double? = null
    ): CityComparisonBreakdown {
        return CityVibeRealityEngine.compareCitiesRealDeal(
            cityAInput = cityAInput,
            cityBInput = cityBInput,
            chartOffsetDeg = chartOffsetDeg,
            userProfile = userProfile,
            latA = latA,
            lonA = lonA,
            latB = latB,
            lonB = lonB
        )
    }
}
