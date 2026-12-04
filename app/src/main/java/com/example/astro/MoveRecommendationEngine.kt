package com.example.astro

import com.example.data.model.FriendProfile
import com.example.data.model.UserProfile
import kotlin.math.roundToInt

enum class MoveContext(val label: String, val shortHint: String) {
    SOLO("Solo Move", "Autonomy, momentum, social ease & daily spark"),
    FAMILY("Family Move", "Roots, breathing room, daily stability & household tolerance")
}

enum class MovePriorityFactor(val label: String) {
    BALANCED("Balanced Fit"),
    CAREER("Career & Growth"),
    SANCTUARY("Slow & Grounded"),
    CREATIVE("Creative & Social")
}

enum class SettlementFilter(val label: String) {
    ALL("All Sizes"),
    MAJOR("Big Cities"),
    TOWNS_AND_SUBURBS("Towns & Suburbs")
}

data class PersonMoveTolerance(
    val personName: String,
    val roleLabel: String,
    val hdType: String,
    val hdEnvironment: String,
    val topLineLabel: String,
    val toleranceScore: Int,
    val verdictBadge: String,
    val envMatch: Boolean,
    val howTheyHandleIt: String
)

data class MoveRecommendationItem(
    val city: CityLocation,
    val reading: LocationReading,
    val moveFitScore: Int,
    val householdToleranceScore: Int,
    val isExactEnvMatch: Boolean,
    val whyItFitsEnvironment: String,
    val moveLift: String,
    val moveGrit: String,
    val personTolerances: List<PersonMoveTolerance>
)

object MoveRecommendationEngine {

    fun environmentPlainSummary(envName: String): String = when (envName.lowercase()) {
        "caves" -> "Caves people recharge in tucked-away spots with their back protected — cozy corners, quiet courtyard alleys, and low background noise so your nervous system doesn't get fried."
        "kitchens" -> "Kitchens people light up around hands-on making and mixing — lively neighborhood food halls, indie studios, creative markets, and spots where ideas turn into real things."
        "markets" -> "Markets people thrive in energetic crossroads — walkable downtowns, diverse shops, bustling plazas, and easy access to fresh opportunities and people."
        "mountains" -> "Mountains people think clearest up high with wide horizons — hillside towns, crisp air, rooftop views, and literal distance above the street-level noise."
        "valleys" -> "Valleys people settle fastest in lush, grounded neighborhood basins — leafy streets, river walks, community plazas, and steady day-to-day warmth."
        else -> "Shores people reset near water edges — beaches, harbors, rivers, and breezy coastlines where the light shifts and transitions feel natural."
    }

    fun generateRecommendations(
        userProfile: UserProfile?,
        targetEnvironment: String,
        moveContext: MoveContext,
        priorityFactor: MovePriorityFactor = MovePriorityFactor.BALANCED,
        settlementFilter: SettlementFilter = SettlementFilter.ALL,
        householdMembers: List<FriendProfile> = emptyList(),
        maxResults: Int = 12
    ): List<MoveRecommendationItem> {
        val cleanEnv = targetEnvironment.trim().ifBlank { "Shores" }
        val userBirthDate = userProfile?.birthDate?.takeIf { it.isNotBlank() } ?: "1995-06-21"
        val userBirthTime = userProfile?.birthTime?.takeIf { it.isNotBlank() } ?: "14:30"
        val userBirthCity = userProfile?.birthCity?.takeIf { it.isNotBlank() } ?: "New York, USA"
        val userBirthLon = userProfile?.birthLongitude ?: BirthChartCalculator.resolveCoordinates(userBirthCity).second

        val userChart = BirthChartCalculator.calculateChart(
            birthDate = userBirthDate,
            birthTime = userBirthTime,
            birthCity = userBirthCity,
            overrideHdType = userProfile?.humanDesignType,
            overrideHdAuthority = userProfile?.humanDesignAuthority,
            overrideHdProfile = userProfile?.humanDesignProfile,
            overrideHdEnvironment = userProfile?.humanDesignEnvironment
        )
        val userOffset = AstrocartographyEngine.computeChartOffset(userBirthDate, userBirthTime, userBirthLon)
        val userHdType = userProfile?.humanDesignType ?: userChart.humanDesignType
        val userHdAuth = userProfile?.humanDesignAuthority ?: userChart.humanDesignAuthority
        val userHdEnv = userProfile?.humanDesignEnvironment ?: userChart.humanDesignEnvironment

        val candidateLocations = AstrocartographyEngine.allLocations.filter { city ->
            when (settlementFilter) {
                SettlementFilter.ALL -> true
                SettlementFilter.MAJOR -> city.tier == SettlementTier.MAJOR_CITY
                SettlementFilter.TOWNS_AND_SUBURBS -> city.tier != SettlementTier.MAJOR_CITY
            }
        }

        // Precompute household member chart offsets & Human Design profiles once
        val memberProfiles = householdMembers.map { member ->
            val memberHd = BirthChartCalculator.calculateHumanDesign(
                birthDate = member.birthDate,
                birthTime = member.birthTime,
                birthCity = member.birthCity,
                birthLat = member.birthLatitude,
                birthLon = member.birthLongitude
            )
            val memberOffset = AstrocartographyEngine.computeChartOffset(
                birthDate = member.birthDate,
                birthTime = member.birthTime,
                birthLon = member.birthLongitude
            )
            Triple(member, memberHd, memberOffset)
        }

        val scoredItems = candidateLocations.map { city ->
            val reading = AstrocartographyEngine.analyzeLocation(
                lat = city.latitude,
                lon = city.longitude,
                locationName = city.name,
                chartOffsetDeg = userOffset,
                hdType = userHdType,
                hdAuthority = userHdAuth,
                hdEnvironment = cleanEnv
            )

            val isExactEnvMatch = city.environmentType.equals(cleanEnv, ignoreCase = true)
            val cityReality = CityVibeRealityEngine.cityRealityFor(city.name, city.environmentType)

            // Base score from user's astrocartography & chosen move factors
            var score = reading.overallResonanceScore.toDouble()
            if (isExactEnvMatch) {
                score += 18.0
            } else if (isComplementaryEnvironment(cleanEnv, city.environmentType)) {
                score += 5.0
            } else {
                score -= 10.0
            }

            // Move context adjustments (Solo vs Family)
            val topPlanet = reading.dominantLines.firstOrNull()?.line?.planet
            val topAngle = reading.dominantLines.firstOrNull()?.line?.angle

            when (moveContext) {
                MoveContext.FAMILY -> {
                    score += (reading.relocationScore - 65) * 0.35
                    if (city.tier == SettlementTier.SUBURB || city.tier == SettlementTier.SMALL_TOWN) score += 6.0
                    if (city.environmentType in setOf("Valleys", "Shores", "Caves", "Mountains")) score += 3.0
                    if (topAngle == AngleType.IC) score += 6.0
                    if (topPlanet in setOf(PlanetType.MOON, PlanetType.VENUS, PlanetType.JUPITER)) score += 4.0
                    if (topPlanet in setOf(PlanetType.URANUS, PlanetType.PLUTO)) score -= 5.0
                }
                MoveContext.SOLO -> {
                    score += (reading.travelScore - 65) * 0.25 + (reading.careerScore - 65) * 0.2
                    if (topAngle == AngleType.AC || topAngle == AngleType.MC || topAngle == AngleType.DC) score += 5.0
                    if (topPlanet in setOf(PlanetType.VENUS, PlanetType.JUPITER, PlanetType.MERCURY, PlanetType.SUN)) score += 4.0
                    if (city.tier == SettlementTier.MAJOR_CITY || city.environmentType in setOf("Kitchens", "Markets", "Shores")) score += 3.0
                }
            }

            // Secondary factor weighting
            when (priorityFactor) {
                MovePriorityFactor.BALANCED -> Unit
                MovePriorityFactor.CAREER -> score += (reading.careerScore - 65) * 0.4
                MovePriorityFactor.SANCTUARY -> {
                    score += (reading.relocationScore - 65) * 0.35 + (reading.spiritualScore - 65) * 0.2
                    if (city.tier != SettlementTier.MAJOR_CITY) score += 4.0
                }
                MovePriorityFactor.CREATIVE -> {
                    score += (reading.loveScore - 65) * 0.25 + (reading.travelScore - 65) * 0.25
                    if (city.environmentType in setOf("Kitchens", "Caves", "Markets")) score += 4.0
                }
            }

            // Evaluate tolerance for User + every Household/Family Member
            val tolerances = mutableListOf<PersonMoveTolerance>()
            val userTolerance = evaluatePersonTolerance(
                personName = userProfile?.displayName?.takeIf { it.isNotBlank() } ?: "You",
                roleLabel = "You (Lead)",
                hdType = userHdType,
                hdEnvironment = userHdEnv,
                city = city,
                reading = reading,
                moveContext = moveContext
            )
            tolerances.add(userTolerance)

            memberProfiles.forEach { (member, memberHd, memberOffset) ->
                val memberType = member.humanDesignType?.takeIf { it.isNotBlank() } ?: memberHd.type
                val memberEnv = memberHd.environment
                val memberReading = AstrocartographyEngine.analyzeLocation(
                    lat = city.latitude,
                    lon = city.longitude,
                    locationName = city.name,
                    chartOffsetDeg = memberOffset,
                    hdType = memberType,
                    hdAuthority = memberHd.authority,
                    hdEnvironment = memberEnv
                )
                tolerances.add(
                    evaluatePersonTolerance(
                        personName = member.name,
                        roleLabel = "Household / Crew",
                        hdType = memberType,
                        hdEnvironment = memberEnv,
                        city = city,
                        reading = memberReading,
                        moveContext = moveContext
                    )
                )
            }

            val householdToleranceScore = tolerances.map { it.toleranceScore }.average().roundToInt().coerceIn(40, 99)

            // Household tolerance pulls family move score up or down realistically
            if (moveContext == MoveContext.FAMILY && householdMembers.isNotEmpty()) {
                score = (score * 0.65) + (householdToleranceScore * 0.35)
            } else if (householdMembers.isNotEmpty()) {
                score = (score * 0.8) + (householdToleranceScore * 0.2)
            }

            val finalMoveScore = score.roundToInt().coerceIn(45, 99)

            val whyEnvFits = buildEnvironmentFitCopy(cleanEnv, city, isExactEnvMatch)
            val (moveLift, moveGrit) = buildMoveLiftAndGrit(
                city = city,
                reading = reading,
                cityReality = cityReality,
                moveContext = moveContext,
                userHdType = userHdType,
                tolerances = tolerances
            )

            MoveRecommendationItem(
                city = city,
                reading = reading,
                moveFitScore = finalMoveScore,
                householdToleranceScore = householdToleranceScore,
                isExactEnvMatch = isExactEnvMatch,
                whyItFitsEnvironment = whyEnvFits,
                moveLift = moveLift,
                moveGrit = moveGrit,
                personTolerances = tolerances
            )
        }

        // Prioritize exact HD environment matches first, sorted by moveFitScore
        return scoredItems
            .sortedWith(
                compareByDescending<MoveRecommendationItem> { it.isExactEnvMatch }
                    .thenByDescending { it.moveFitScore }
                    .thenByDescending { it.householdToleranceScore }
            )
            .take(maxResults)
    }

    private fun evaluatePersonTolerance(
        personName: String,
        roleLabel: String,
        hdType: String,
        hdEnvironment: String,
        city: CityLocation,
        reading: LocationReading,
        moveContext: MoveContext
    ): PersonMoveTolerance {
        val envMatch = hdEnvironment.equals(city.environmentType, ignoreCase = true)
        val complementary = isComplementaryEnvironment(hdEnvironment, city.environmentType)
        val topInf = reading.dominantLines.firstOrNull()
        val topPlanet = topInf?.line?.planet

        var tolerance = when (moveContext) {
            MoveContext.FAMILY -> (reading.relocationScore * 0.45 + reading.overallResonanceScore * 0.55)
            MoveContext.SOLO -> (reading.travelScore * 0.3 + reading.careerScore * 0.25 + reading.overallResonanceScore * 0.45)
        }

        if (envMatch) tolerance += 12.0 else if (complementary) tolerance += 4.0 else tolerance -= 6.0

        // Planetary friction check on daily tolerance
        if (topInf != null && topInf.distanceKm <= 450.0) {
            when (topPlanet) {
                PlanetType.MOON, PlanetType.VENUS, PlanetType.JUPITER -> tolerance += 6.0
                PlanetType.SATURN -> tolerance -= if (moveContext == MoveContext.FAMILY) 4.0 else 2.0
                PlanetType.URANUS, PlanetType.PLUTO -> tolerance -= if (moveContext == MoveContext.FAMILY) 7.0 else 3.0
                PlanetType.MARS -> tolerance -= if (hdType.contains("Projector", true) || hdType.contains("Reflector", true)) 5.0 else 1.0
                else -> Unit
            }
        }

        // Non-sacral types need quiet decompression in busy Markets/Kitchens cities
        if ((hdType.contains("Projector", true) || hdType.contains("Reflector", true)) &&
            city.tier == SettlementTier.MAJOR_CITY &&
            city.environmentType in setOf("Markets", "Kitchens")
        ) {
            tolerance -= 4.0
        }

        val finalScore = tolerance.roundToInt().coerceIn(42, 99)
        val badge = when {
            finalScore >= 85 -> "Thrives Easily"
            finalScore >= 73 -> "Adapts Smoothly"
            finalScore >= 60 -> "Needs Pacing"
            else -> "Feels the Grind"
        }

        val lineLabel = topInf?.line?.label ?: "Open Sky"
        val envClause = when {
            envMatch -> "${city.name}'s ${city.environmentType} layout matches their natural $hdEnvironment space."
            complementary -> "${city.name} leans ${city.environmentType}, which pairs easily enough with their $hdEnvironment preference."
            else -> "heads-up: they recharge in $hdEnvironment spaces, while ${city.name} feels much more ${city.environmentType}."
        }

        val planetClause = when (topPlanet) {
            PlanetType.VENUS, PlanetType.MOON, PlanetType.JUPITER ->
                "Their $lineLabel softens daily errands and makes settling in feel natural."
            PlanetType.SATURN, PlanetType.PLUTO ->
                "Their $lineLabel asks for patience early on — expect heavier adjustment weeks before routines stick."
            PlanetType.MARS, PlanetType.URANUS ->
                "Their $lineLabel keeps energy high and restless, so they'll need outlets for movement and wiggle room."
            else ->
                "Their $lineLabel sets an active backdrop without pushing too hard."
        }

        val typeTip = when {
            hdType.contains("Projector", true) -> "Protect quiet mornings so city noise doesn't drain them."
            hdType.contains("Reflector", true) -> "Neighborhood vibe matters huge — test the exact street before signing a lease."
            hdType.contains("Manifestor", true) -> "Give them freedom to roam solo when plans feel tight."
            else -> "Follow real gut excitement on local spots instead of forcing checklists."
        }

        return PersonMoveTolerance(
            personName = personName,
            roleLabel = roleLabel,
            hdType = hdType,
            hdEnvironment = hdEnvironment,
            topLineLabel = lineLabel,
            toleranceScore = finalScore,
            verdictBadge = badge,
            envMatch = envMatch,
            howTheyHandleIt = "$envClause $planetClause $typeTip"
        )
    }

    private fun buildEnvironmentFitCopy(targetEnv: String, city: CityLocation, isExact: Boolean): String {
        val desc = city.description
        return if (isExact) {
            when (targetEnv.lowercase()) {
                "caves" -> "${city.name} fits Caves energy naturally: $desc — offering sheltered pockets, cozy side streets, and real protection from loud sensory sprawl."
                "kitchens" -> "${city.name} hits the Kitchens sweet spot: $desc — active neighborhood makers, food culture, and rooms where creative ideas actually get built."
                "markets" -> "${city.name} matches Markets energy: $desc — busy crossroads, walkable variety, and constant fresh faces."
                "mountains" -> "${city.name} aligns with Mountains energy: $desc — elevated views, crisp air, and perspective above the noise."
                "valleys" -> "${city.name} fits Valleys energy: $desc — grounded street-level warmth, green corridors, and easy daily rhythm."
                else -> "${city.name} delivers true Shores energy: $desc — open waterlines and natural reset points built into daily life."
            }
        } else {
            "${city.name} leans ${city.environmentType} ($desc), though its ${city.tier.displayName.lowercase()} pacing still offers strong pockets for your $targetEnv style."
        }
    }

    private fun buildMoveLiftAndGrit(
        city: CityLocation,
        reading: LocationReading,
        cityReality: CityVibeRealityEngine.CityRealityProfile,
        moveContext: MoveContext,
        userHdType: String,
        tolerances: List<PersonMoveTolerance>
    ): Pair<String, String> {
        val topLine = reading.dominantLines.firstOrNull()?.line?.label ?: "Open Sky"
        val weakestMember = tolerances.drop(1).minByOrNull { it.toleranceScore }

        val lift = when (moveContext) {
            MoveContext.SOLO ->
                "Solo Lift (${topLine}): ${cityReality.realLift} Easy to steer your own schedule without compromise as a $userHdType."
            MoveContext.FAMILY ->
                "Family Lift (${city.relocationTierHint()}): ${cityReality.realLift} Your ${reading.relocationScore}/100 home-roots score supports steadier weekly rhythms."
        }

        val grit = when (moveContext) {
            MoveContext.SOLO ->
                "Solo Grit: ${cityReality.realGrit} Nobody forces structure for you here — build a real local anchor early."
            MoveContext.FAMILY -> buildString {
                append("Family Grit: ${cityReality.realGrit}")
                if (weakestMember != null && weakestMember.toleranceScore < 72) {
                    append(" Watch out for ${weakestMember.personName} (${weakestMember.toleranceScore}% tolerance) — their ${weakestMember.hdEnvironment} nature may push back against ${city.name}'s pace at first.")
                } else {
                    append(" Plan housing around quiet buffers so nobody burns out during transition months.")
                }
            }
        }

        return lift to grit
    }

    private fun CityLocation.relocationTierHint(): String = when (tier) {
        SettlementTier.MAJOR_CITY -> "Major hub access"
        SettlementTier.SUBURB -> "Suburban neighborhood buffer"
        SettlementTier.SMALL_TOWN -> "Small-town breathing room"
    }

    private fun isComplementaryEnvironment(a: String, b: String): Boolean {
        val set = setOf(a.lowercase(), b.lowercase())
        return set == setOf("caves", "mountains") ||
            set == setOf("caves", "valleys") ||
            set == setOf("kitchens", "markets") ||
            set == setOf("kitchens", "valleys") ||
            set == setOf("shores", "valleys")
    }
}
