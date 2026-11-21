package com.example.astro

import com.example.data.model.FriendProfile
import com.example.data.model.UserProfile
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

data class SharedLineMatch(
    val headline: String,
    val userLine: String,
    val friendLine: String,
    val harmonyRating: Int,
    val brunchSummary: String
)

data class FriendCompatibilityReport(
    val friendName: String,
    val locationName: String,
    val combinedScore: Int,
    val userScore: Int,
    val friendScore: Int,
    val userSummaryTag: String,
    val friendSummaryTag: String,
    val hdDynamicTitle: String,
    val hdDynamicExplanation: String,
    val sharedLines: List<SharedLineMatch>,
    val greenFlags: List<String>,
    val travelFriction: List<String>,
    val brunchVerdict: String
)

data class AuspiciousTravelWindow(
    val dateRangeLabel: String,
    val startDateIso: String,
    val peakScore: Int,
    val activatingPlanet: PlanetType,
    val angle: AngleType,
    val windowTitle: String,
    val cosmicWhy: String,
    val bestFor: String
)

data class DailyTransitAspect(
    val transitingPlanet: PlanetType,
    val transitingSign: ZodiacSign,
    val transitingDegreeInSign: Double,
    val natalPlanet: PlanetType,
    val natalSign: ZodiacSign,
    val natalHouse: Int,
    val aspect: ChartAspect,
    val orbDeg: Double,
    val harmonyScore: Int,
    val summary: String
)

data class DailyAuspiciousCity(
    val city: CityLocation,
    val dailyScore: Int,
    val baseResonanceScore: Int,
    val activatedLineLabel: String,
    val transitBoostReason: String
)

data class DailyTransitBriefing(
    val dateLabel: String,
    val topAspect: DailyTransitAspect?,
    val transitAspects: List<DailyTransitAspect>,
    val topCities: List<DailyAuspiciousCity>,
    val headlineTitle: String,
    val headlineBody: String
)

object SynastryAndTimingEngine {

    fun computeFriendCompatibility(
        userProfile: UserProfile?,
        friend: FriendProfile,
        lat: Double,
        lon: Double,
        locationName: String
    ): FriendCompatibilityReport {
        val userOffset = AstrocartographyEngine.computeChartOffset(
            birthDate = userProfile?.birthDate ?: "1995-06-21",
            birthTime = userProfile?.birthTime ?: "14:30",
            birthLon = userProfile?.birthLongitude ?: -74.0060
        )
        val friendOffset = AstrocartographyEngine.computeChartOffset(
            birthDate = friend.birthDate,
            birthTime = friend.birthTime,
            birthLon = friend.birthLongitude
        )

        val userReading = AstrocartographyEngine.analyzeLocation(
            lat = lat,
            lon = lon,
            locationName = locationName,
            chartOffsetDeg = userOffset,
            hdType = userProfile?.humanDesignType,
            hdAuthority = userProfile?.humanDesignAuthority,
            hdEnvironment = userProfile?.humanDesignEnvironment
        )

        val friendHd = BirthChartCalculator.calculateHumanDesign(
            birthDate = friend.birthDate,
            birthTime = friend.birthTime,
            birthCity = friend.birthCity,
            birthLat = friend.birthLatitude,
            birthLon = friend.birthLongitude
        )
        val friendChart = BirthChartCalculator.calculateChart(
            birthDate = friend.birthDate,
            birthTime = friend.birthTime,
            birthCity = friend.birthCity
        )
        val userChart = BirthChartCalculator.calculateChart(
            birthDate = userProfile?.birthDate ?: "1995-06-21",
            birthTime = userProfile?.birthTime ?: "14:30",
            birthCity = userProfile?.birthCity ?: "New York"
        )

        val friendReading = AstrocartographyEngine.analyzeLocation(
            lat = lat,
            lon = lon,
            locationName = locationName,
            chartOffsetDeg = friendOffset,
            hdType = friend.humanDesignType ?: friendHd.type,
            hdAuthority = friendHd.authority,
            hdEnvironment = friendHd.environment
        )

        val userSun = userChart.placements.firstOrNull { it.planet == PlanetType.SUN }?.sign?.displayName ?: "Sun"
        val friendSun = friend.sunSign ?: friendChart.placements.firstOrNull { it.planet == PlanetType.SUN }?.sign?.displayName ?: "Sun"
        val userHdType = userProfile?.humanDesignType ?: userChart.humanDesignType
        val friendHdType = friend.humanDesignType ?: friendHd.type

        val userTopLines = userReading.dominantLines.take(3)
        val friendTopLines = friendReading.dominantLines.take(3)
        val sharedLines = mutableListOf<SharedLineMatch>()

        for (uInf in userTopLines) {
            for (fInf in friendTopLines) {
                if (sharedLines.size >= 3) break
                val beneficialPair = (uInf.line.planet in setOf(PlanetType.VENUS, PlanetType.JUPITER, PlanetType.SUN, PlanetType.MOON) ||
                    fInf.line.planet in setOf(PlanetType.VENUS, PlanetType.JUPITER, PlanetType.SUN, PlanetType.MOON))
                if (beneficialPair || sharedLines.isEmpty()) {
                    val orbAvg = ((uInf.distanceKm + fInf.distanceKm) / 2.0)
                    val harmony = (96 - (orbAvg / 25.0)).toInt().coerceIn(66, 98)
                    sharedLines.add(
                        SharedLineMatch(
                            headline = "${uInf.line.planet.displayName} ${uInf.line.angle.code} × ${fInf.line.planet.displayName} ${fInf.line.angle.code}",
                            userLine = uInf.line.label,
                            friendLine = fInf.line.label,
                            harmonyRating = harmony,
                            brunchSummary = "Your ${uInf.line.label} energy teams up with ${friend.name}'s ${fInf.line.label}—turning $locationName into a shared playground for ${uInf.line.planet.keywords.substringBefore(",")} and ${fInf.line.planet.keywords.substringBefore(",")}."
                        )
                    )
                }
            }
        }

        val (hdTitle, hdText) = buildHumanDesignPairDynamic(userHdType, friendHdType, friend.name)

        val greenFlags = mutableListOf<String>()
        val friction = mutableListOf<String>()

        greenFlags.add(
            "Double chart boost: You score ${userReading.overallResonanceScore}/100 and ${friend.name} scores ${friendReading.overallResonanceScore}/100 in $locationName."
        )
        sharedLines.firstOrNull()?.let {
            greenFlags.add("Crossed meridian magic: ${it.userLine} + ${it.friendLine} makes shared dinners, sightseeing, and group photos feel effortless.")
        }
        greenFlags.add("Brunch chemistry: $userSun Sun traveling with $friendSun Sun keeps conversation lively without awkward silences.")

        val userMarsOrSaturn = userTopLines.firstOrNull { it.line.planet == PlanetType.MARS || it.line.planet == PlanetType.SATURN }
        val friendMarsOrUranus = friendTopLines.firstOrNull { it.line.planet == PlanetType.MARS || it.line.planet == PlanetType.URANUS }
        if (userMarsOrSaturn != null) {
            friction.add("Your ${userMarsOrSaturn.line.label} can make you want a structured itinerary—agree on flex downtime before landing.")
        }
        if (friendMarsOrUranus != null) {
            friction.add("${friend.name}'s ${friendMarsOrUranus.line.label} may spark sudden spontaneous detours—build wiggle room in reservations.")
        }
        if (friction.isEmpty()) {
            friction.add("Keep morning coffee solo time sacred if one of you wakes up energized while the other needs slow mornings.")
        }

        val bonusBoost = if (sharedLines.any { it.harmonyRating >= 85 }) 4 else 0
        val combinedScore = (((userReading.overallResonanceScore + friendReading.overallResonanceScore) / 2.0) + bonusBoost)
            .roundToInt()
            .coerceIn(52, 99)

        val verdict = when {
            combinedScore >= 88 -> "Book the flights immediately! $locationName lights up both your charts ($combinedScore/100)—pure main-character buddy-trip energy."
            combinedScore >= 76 -> "Strong group-trip winner ($combinedScore/100)! Balanced fun during the day and great debriefs over dinner."
            else -> "Cool adventure with complementary pacing ($combinedScore/100)—just align on wake-up times and chill solo blocks first."
        }

        return FriendCompatibilityReport(
            friendName = friend.name,
            locationName = locationName,
            combinedScore = combinedScore,
            userScore = userReading.overallResonanceScore,
            friendScore = friendReading.overallResonanceScore,
            userSummaryTag = "$userSun Sun • $userHdType",
            friendSummaryTag = "$friendSun Sun • $friendHdType",
            hdDynamicTitle = hdTitle,
            hdDynamicExplanation = hdText,
            sharedLines = sharedLines.distinctBy { it.headline },
            greenFlags = greenFlags,
            travelFriction = friction,
            brunchVerdict = verdict
        )
    }

    private fun buildHumanDesignPairDynamic(userType: String, friendType: String, friendName: String): Pair<String, String> {
        val pairSet = setOf(userType.lowercase(), friendType.lowercase())
        return when {
            pairSet.any { it.contains("generator") } && pairSet.any { it.contains("projector") } ->
                "Generator + Projector Dream Duo" to
                    "One of you brings steady physical stamina for full walking tours while the other curates the absolute best museums, cafes, and timing strategy."
            pairSet.any { it.contains("manifestor") } ->
                "Bold Catalyst & Momentum Pair" to
                    "Plans move fast! Just give each other a quick text before booking surprises or switching neighborhoods so nobody feels blindsided."
            pairSet.count { it.contains("generator") } >= 1 ->
                "High-Battery Explorer Vibes" to
                    "You both feed off genuine excitement—follow the 'fuck yes' gut instinct on neighborhoods instead of forcing rigid tourist checklists."
            else ->
                "$userType × $friendType Balance" to
                    "Let $friendName's $friendType rhythm balance your $userType cadence—alternate structured reservations with open wander afternoons."
        }
    }

    fun computeAuspiciousDates(
        userProfile: UserProfile?,
        lat: Double,
        lon: Double,
        locationName: String,
        windowsCount: Int = 6,
        referenceTimeMillis: Long = System.currentTimeMillis()
    ): List<AuspiciousTravelWindow> {
        val chartOffset = AstrocartographyEngine.computeChartOffset(
            birthDate = userProfile?.birthDate ?: "1995-06-21",
            birthTime = userProfile?.birthTime ?: "14:30",
            birthLon = userProfile?.birthLongitude ?: -74.0060
        )
        val reading = AstrocartographyEngine.analyzeLocation(
            lat = lat,
            lon = lon,
            locationName = locationName,
            chartOffsetDeg = chartOffset,
            hdType = userProfile?.humanDesignType,
            hdAuthority = userProfile?.humanDesignAuthority,
            hdEnvironment = userProfile?.humanDesignEnvironment
        )

        val primaryLines = reading.dominantLines.ifEmpty {
            AstrocartographyEngine.calculateAllLines(chartOffset).take(4).map {
                ProximityInfluence(it, 350.0, "Strong Orb", it.description)
            }
        }

        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val rangeFmt = SimpleDateFormat("MMM d", Locale.US)
        val cal = Calendar.getInstance().apply {
            timeInMillis = referenceTimeMillis
            add(Calendar.DAY_OF_YEAR, 4)
        }

        val windows = mutableListOf<AuspiciousTravelWindow>()
        for (i in 0 until windowsCount) {
            val startCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i * 16) }
            val endCal = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
            val dayOfYear = startCal.get(Calendar.DAY_OF_YEAR)
            val inf = primaryLines[i % primaryLines.size]

            // Harmonic solar/Venus transit wave across calendar position and longitude
            val harmonicWave = cos(Math.toRadians((dayOfYear * 3.1 + lon - chartOffset) % 360.0))
            val score = (reading.overallResonanceScore + (harmonicWave * 9.0).roundToInt() + if (inf.line.planet in setOf(PlanetType.VENUS, PlanetType.JUPITER, PlanetType.SUN)) 4 else 0)
                .coerceIn(68, 99)

            val (title, bestFor) = when (inf.line.planet) {
                PlanetType.VENUS -> "Golden Hour Romance & Art Week" to "Boutique stays, sunset dinners, gallery hops & dating"
                PlanetType.JUPITER -> "Cosmic Upgrade & Luck Window" to "Flight upgrades, lucky meetings, big leaps & abundance"
                PlanetType.SUN -> "Main-Character Visibility Week" to "Leadership retreats, photoshoots, joyful confidence"
                PlanetType.MOON -> "Sunday-Reset Sanctuary Window" to "Slow mornings, coastal naps, comfort food & healing"
                PlanetType.MERCURY -> "Idea Sprint & Social Buzz Week" to "Cafe coworking, networking, language & podcasts"
                PlanetType.MARS -> "Bold Adventure & Motion Window" to "Hiking, surf trips, bold career launches"
                PlanetType.URANUS -> "Plot-Twist Discovery Week" to "Spontaneous getaways & creative reinvention"
                PlanetType.NEPTUNE -> "Creative Dream & Music Week" to "Artistic retreats, photography, spiritual rest"
                PlanetType.SATURN -> "Grounded Milestone Week" to "Long-term scouting, leases & focused craft"
                PlanetType.PLUTO -> "Deep Reset & Power Week" to "Solo transformation retreats & milestone clarity"
            }

            val dateLabel = "${rangeFmt.format(startCal.time)} – ${rangeFmt.format(endCal.time)}"
            val cosmicWhy = "Transiting harmonics light up your ${inf.line.label} axis near $locationName (${"%.0f".format(inf.distanceKm)} km orb), lifting your ${reading.dominantTheme.lowercase()} vibe to $score%."

            windows.add(
                AuspiciousTravelWindow(
                    dateRangeLabel = dateLabel,
                    startDateIso = isoFmt.format(startCal.time),
                    peakScore = score,
                    activatingPlanet = inf.line.planet,
                    angle = inf.line.angle,
                    windowTitle = title,
                    cosmicWhy = cosmicWhy,
                    bestFor = bestFor
                )
            )
        }

        return windows.sortedByDescending { it.peakScore }
    }

    fun buildDailyTransitBriefing(
        userProfile: UserProfile?,
        focusCityName: String? = null,
        houseSystem: HouseSystem = HouseSystem.PLACIDUS,
        referenceTimeMillis: Long = System.currentTimeMillis()
    ): DailyTransitBriefing {
        val dateLabel = SimpleDateFormat("EEE, MMM d", Locale.US).format(java.util.Date(referenceTimeMillis))
        val birthDate = userProfile?.birthDate?.takeIf { it.isNotBlank() } ?: "1995-06-21"
        val birthTime = userProfile?.birthTime?.takeIf { it.isNotBlank() } ?: "14:30"
        val birthCity = userProfile?.birthCity?.takeIf { it.isNotBlank() } ?: "New York, USA"
        val birthCoords = BirthChartCalculator.resolveKnownCoordinatesOrNull(birthCity)
            ?: if (userProfile?.birthLatitude != null && userProfile.birthLongitude != null) {
                Pair(userProfile.birthLatitude, userProfile.birthLongitude)
            } else {
                BirthChartCalculator.resolveCoordinates(birthCity)
            }

        val natalChart = BirthChartCalculator.calculateChart(
            birthDate = birthDate,
            birthTime = birthTime,
            birthCity = birthCity,
            houseSystem = houseSystem,
            overrideHdType = userProfile?.humanDesignType,
            overrideHdAuthority = userProfile?.humanDesignAuthority,
            overrideHdProfile = userProfile?.humanDesignProfile,
            overrideHdEnvironment = userProfile?.humanDesignEnvironment,
            birthLat = birthCoords.first,
            birthLon = birthCoords.second
        )

        val skyLongitudes = BirthChartCalculator.computeSkyLongitudesAt(referenceTimeMillis)
        val rawAspects = mutableListOf<DailyTransitAspect>()
        val transitPlanetsPriority = listOf(
            PlanetType.SUN, PlanetType.MOON, PlanetType.VENUS, PlanetType.JUPITER,
            PlanetType.MERCURY, PlanetType.MARS, PlanetType.SATURN, PlanetType.URANUS,
            PlanetType.NEPTUNE, PlanetType.PLUTO
        )

        fun collectAspects(maxOrbDeg: Double) {
            rawAspects.clear()
            for (tPlanet in transitPlanetsPriority) {
                val tDeg = skyLongitudes[tPlanet] ?: continue
                val tSign = ZodiacSign.fromDegree(tDeg)
                val tDegInSign = tDeg % 30.0
                for (natal in natalChart.placements) {
                    var diff = abs(tDeg - natal.degree)
                    if (diff > 180.0) diff = 360.0 - diff

                    val matchedAspect = ChartAspect.entries
                        .map { asp -> asp to abs(diff - asp.angleDeg) }
                        .filter { (asp, orb) -> orb <= minOf(asp.orbDeg, maxOrbDeg) }
                        .minByOrNull { it.second }

                    if (matchedAspect != null) {
                        val (asp, orb) = matchedAspect
                        val aspectHarmonic = when (asp) {
                            ChartAspect.TRINE -> 14
                            ChartAspect.CONJUNCTION -> 12
                            ChartAspect.SEXTILE -> 10
                            ChartAspect.OPPOSITION -> 6
                            ChartAspect.SQUARE -> 4
                        }
                        val planetHarmonic = when (tPlanet) {
                            PlanetType.JUPITER, PlanetType.VENUS -> 10
                            PlanetType.SUN, PlanetType.MOON -> 8
                            PlanetType.MERCURY, PlanetType.MARS -> 6
                            else -> 4
                        }
                        val orbBonus = ((maxOrbDeg - orb) / maxOrbDeg * 14.0).roundToInt().coerceIn(1, 14)
                        val harmonyScore = (66 + aspectHarmonic + planetHarmonic + orbBonus).coerceIn(62, 99)

                        val summary = "Transiting ${tPlanet.displayName} (${"%.1f".format(tDegInSign)}° ${tSign.displayName}) " +
                            "forms a ${asp.displayName} (${"%.1f".format(orb)}° orb) to your Natal ${natal.planet.displayName} " +
                            "in ${natal.sign.displayName} (House ${natal.house}). ${asp.brunchMeaning}"

                        rawAspects.add(
                            DailyTransitAspect(
                                transitingPlanet = tPlanet,
                                transitingSign = tSign,
                                transitingDegreeInSign = tDegInSign,
                                natalPlanet = natal.planet,
                                natalSign = natal.sign,
                                natalHouse = natal.house,
                                aspect = asp,
                                orbDeg = orb,
                                harmonyScore = harmonyScore,
                                summary = summary
                            )
                        )
                    }
                }
            }
        }

        collectAspects(6.5)
        if (rawAspects.isEmpty()) {
            collectAspects(12.0)
        }

        val topAspects = rawAspects
            .distinctBy { it.transitingPlanet to it.natalPlanet }
            .sortedWith(
                compareByDescending<DailyTransitAspect> { it.harmonyScore }
                    .thenBy { it.orbDeg }
            )
            .take(5)

        val topAspect = topAspects.firstOrNull()
        val chartOffset = AstrocartographyEngine.computeChartOffset(birthDate, birthTime, birthCoords.second)

        // Daily sky meridian influence for each city across the globe
        val dayCal = Calendar.getInstance().apply { timeInMillis = referenceTimeMillis }
        val dayOfYear = dayCal.get(Calendar.DAY_OF_YEAR)
        val skyShiftDeg = AstrocartographyEngine.computeChartOffset(
            birthDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(dayCal.time),
            birthTime = "12:00",
            birthLon = 0.0
        )

        val boostedPlanetBonus = topAspects.associate { asp ->
            val bonus = when {
                asp.harmonyScore >= 90 -> 9
                asp.harmonyScore >= 82 -> 6
                else -> 3
            }
            asp.natalPlanet to bonus
        }

        val rankedCities = AstrocartographyEngine.popularCities.map { city ->
            val reading = AstrocartographyEngine.analyzeLocation(
                lat = city.latitude,
                lon = city.longitude,
                locationName = city.name,
                chartOffsetDeg = chartOffset,
                hdType = userProfile?.humanDesignType ?: natalChart.humanDesignType,
                hdAuthority = userProfile?.humanDesignAuthority ?: natalChart.humanDesignAuthority,
                hdEnvironment = userProfile?.humanDesignEnvironment ?: natalChart.humanDesignEnvironment
            )

            val topLine = reading.dominantLines.firstOrNull()
            val transitMatchesCityPlanet = topAspects.firstOrNull { asp ->
                reading.dominantLines.any { it.line.planet == asp.natalPlanet || it.line.planet == asp.transitingPlanet }
            }

            // Daily live sky harmonic based on today's sun/Jupiter/Venus longitudes vs city meridian
            val beneficTransitDeg = ((skyLongitudes[PlanetType.JUPITER] ?: 0.0) +
                (skyLongitudes[PlanetType.VENUS] ?: 0.0) * 0.5 + dayOfYear * 0.9856) % 360.0
            val meridianWave = cos(Math.toRadians(city.longitude - beneficTransitDeg + skyShiftDeg))
            val natalTransitBoost = topLine?.line?.planet?.let { boostedPlanetBonus[it] } ?: 0
            val matchBonus = if (transitMatchesCityPlanet != null) 4 else 0

            val dailyScore = (
                reading.overallResonanceScore +
                    (meridianWave * 6.0).roundToInt() +
                    natalTransitBoost +
                    matchBonus
                ).coerceIn(60, 99)

            val boostReason = if (transitMatchesCityPlanet != null) {
                "Today's ${transitMatchesCityPlanet.transitingPlanet.displayName} ${transitMatchesCityPlanet.aspect.displayName} sparks your ${topLine?.line?.label ?: "birth lines"} here ($dailyScore% today)."
            } else {
                "Today's benefic sky wave lifts your ${topLine?.line?.label ?: reading.dominantTheme} vibe from ${reading.overallResonanceScore}% to $dailyScore%."
            }

            DailyAuspiciousCity(
                city = city,
                dailyScore = dailyScore,
                baseResonanceScore = reading.overallResonanceScore,
                activatedLineLabel = topLine?.line?.label ?: reading.dominantTheme,
                transitBoostReason = boostReason
            )
        }.sortedWith(
            compareByDescending<DailyAuspiciousCity> { it.dailyScore }
                .thenByDescending { it.baseResonanceScore }
        ).take(5)

        val focusMatch = focusCityName?.trim()?.takeIf { it.isNotBlank() }?.let { query ->
            val token = query.substringBefore(",").trim()
            rankedCities.firstOrNull {
                it.city.name.equals(token, ignoreCase = true) || query.contains(it.city.name, ignoreCase = true)
            } ?: AstrocartographyEngine.popularCities.firstOrNull {
                it.name.equals(token, ignoreCase = true) || query.contains(it.name, ignoreCase = true)
            }?.let { city ->
                val reading = AstrocartographyEngine.analyzeLocation(
                    lat = city.latitude,
                    lon = city.longitude,
                    locationName = city.name,
                    chartOffsetDeg = chartOffset,
                    hdType = userProfile?.humanDesignType ?: natalChart.humanDesignType,
                    hdAuthority = userProfile?.humanDesignAuthority ?: natalChart.humanDesignAuthority,
                    hdEnvironment = userProfile?.humanDesignEnvironment ?: natalChart.humanDesignEnvironment
                )
                DailyAuspiciousCity(
                    city = city,
                    dailyScore = reading.overallResonanceScore,
                    baseResonanceScore = reading.overallResonanceScore,
                    activatedLineLabel = reading.dominantLines.firstOrNull()?.line?.label ?: reading.dominantTheme,
                    transitBoostReason = "Focused destination ${city.name}: ${reading.overallResonanceScore}% resonance today."
                )
            }
        }

        val bestToday = rankedCities.firstOrNull()
        val secondToday = rankedCities.getOrNull(1)

        val headlineTitle = buildString {
            append("✨ ")
            if (bestToday != null) {
                append("Today's Top Hub: ${bestToday.city.name} (${bestToday.dailyScore}%)")
            } else {
                append("Daily Cosmic Transit Check")
            }
            if (focusMatch != null && focusMatch.city.name != bestToday?.city?.name) {
                append(" • ${focusMatch.city.name} ${focusMatch.dailyScore}%")
            }
        }

        val headlineBody = buildString {
            if (topAspect != null) {
                append("Sky Alert ($dateLabel): Transiting ${topAspect.transitingPlanet.displayName} in ${topAspect.transitingSign.displayName} ")
                append("${topAspect.aspect.displayName}s your Natal ${topAspect.natalPlanet.displayName} (${topAspect.natalSign.displayName}, H${topAspect.natalHouse}). ")
            }
            if (bestToday != null) {
                append("Most auspicious today: #1 ${bestToday.city.name} (${bestToday.dailyScore}% — ${bestToday.activatedLineLabel})")
                if (secondToday != null) {
                    append(", #2 ${secondToday.city.name} (${secondToday.dailyScore}%)")
                }
                append(". Tap to turn the map straight there!")
            } else {
                append("Tap to explore today's strongest planetary lines on your G Trippin' map.")
            }
        }

        return DailyTransitBriefing(
            dateLabel = dateLabel,
            topAspect = topAspect,
            transitAspects = topAspects,
            topCities = rankedCities,
            headlineTitle = headlineTitle,
            headlineBody = headlineBody
        )
    }

    fun buildDailyTransitHeadline(userProfile: UserProfile?, cityName: String): Pair<String, String> {
        val cleanQuery = cityName.trim()
        val baseCityToken = cleanQuery.substringBefore(",").trim()
        val city = AstrocartographyEngine.popularCities.firstOrNull {
            it.name.equals(cleanQuery, ignoreCase = true) ||
                it.name.equals(baseCityToken, ignoreCase = true) ||
                "${it.name}, ${it.country}".equals(cleanQuery, ignoreCase = true) ||
                cleanQuery.contains(it.name, ignoreCase = true)
        } ?: AstrocartographyEngine.popularCities.first()

        val briefing = buildDailyTransitBriefing(userProfile = userProfile, focusCityName = city.name)
        val topWindow = computeAuspiciousDates(
            userProfile = userProfile,
            lat = city.latitude,
            lon = city.longitude,
            locationName = city.name,
            windowsCount = 3
        ).firstOrNull()

        val title = if (topWindow != null) {
            "✨ ${city.name}: ${topWindow.activatingPlanet.displayName} ${topWindow.angle.code} (${topWindow.peakScore}% Vibe)"
        } else {
            briefing.headlineTitle
        }
        val body = briefing.headlineBody

        return abs(city.name.hashCode()).let { title to body }
    }
}
