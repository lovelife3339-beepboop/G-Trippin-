package com.example.astro

import com.example.data.model.UserProfile
import kotlin.math.abs

/**
 * Provides grounded, street-level city character ("the Lift and the Grit")
 * combined with calculated astrocartography lines and Human Design alignment.
 */
object CityVibeRealityEngine {

    data class CityRealityProfile(
        val atmosphere: String,
        val realLift: String,
        val realGrit: String
    )

    private val cityRealities: Map<String, CityRealityProfile> = mapOf(
        "kyoto" to CityRealityProfile(
            atmosphere = "Quiet craft, cedar alleys, temple bells, and deep focus.",
            realLift = "Mornings feel sacred—bamboo paths, killer pour-over coffee, and space to hear yourself think.",
            realGrit = "Overtourism clogs major shrines by 10 AM, etiquette walls can feel chilly long-term, and nightlife shuts down early."
        ),
        "lisbon" to CityRealityProfile(
            atmosphere = "Sun-drenched hills, tiled streets, Atlantic light, and easy late dinners.",
            realLift = "Effortless golden-hour energy, approachable locals, walkable viewpoints, and instant creative warmth.",
            realGrit = "Steep cobblestones wreck your calves, rent inflation and remote-worker crowds are real, and winter apartments get damp."
        ),
        "tokyo" to CityRealityProfile(
            atmosphere = "Razor-sharp precision, neon overdrive, world-class food on every block.",
            realLift = "Zero friction in daily life—trains run to the second, solo dining rules, and ambition feels electric.",
            realGrit = "Sensory overload hits hard, unspoken social rules can feel isolating, and tiny rooms + hustle pace drain extroverted batteries."
        ),
        "paris" to CityRealityProfile(
            atmosphere = "Sidewalk cafes, cinema light, sharp taste, and unapologetic standards.",
            realLift = "Daily life looks like a film—museum culture, serious food, and sparks for art, writing, or romance.",
            realGrit = "Customer service won't coddle you, apartment hunting and admin take thick skin, and gray winters test your mood."
        ),
        "new york" to CityRealityProfile(
            atmosphere = "Relentless momentum, sidewalk ambition, 24/7 opportunity, zero hand-holding.",
            realLift = "One random conversation at a bar or coffee shop can change your career or creative life overnight.",
            realGrit = "Brutal cost of living, subway grime, constant noise, and the pressure to treat every hour like a side hustle."
        ),
        "bali" to CityRealityProfile(
            atmosphere = "Jungle heat, incense, creative nomads, and slow tropical mornings.",
            realLift = "Cheap wellness, lush greens, open-minded builders and artists, and easy nervous-system resets.",
            realGrit = "Scooter gridlock, 'Bali belly', damp humidity, and a transient expat bubble where friendships rotate fast."
        ),
        "honolulu" to CityRealityProfile(
            atmosphere = "Trade winds, salt water before breakfast, and genuine island pacing.",
            realLift = "Instant ocean therapy, sunny optimism, and strong community warmth when you show respect.",
            realGrit = "Eye-watering grocery and rent prices, traffic bottlenecks, and real 'island fever' if you crave fast big-city churn."
        ),
        "cape town" to CityRealityProfile(
            atmosphere = "Dramatic ocean cliffs, mountain hikes at lunch, creative hustle.",
            realLift = "Jaw-dropping scenery per dollar, bold outdoor lifestyle, and warm entrepreneurial energy.",
            realGrit = "Wild Cape Doctor winds, grid/safety logistics you have to stay street-smart about, and stark economic contrasts."
        ),
        "london" to CityRealityProfile(
            atmosphere = "Bookstores, pubs, global deals, sharp wit, and gray drizzle.",
            realLift = "World-class theatre, publishing, finance, and neighborhoods that feel like separate villages.",
            realGrit = "Expensive everything, long Underground commutes, and five-month overcast stretches that test solar energy."
        ),
        "buenos aires" to CityRealityProfile(
            atmosphere = "Midnight steak dinners, European bones, indie bookshops, deep passion.",
            realLift = "Thriving art and late-night social culture, expressive people, and huge value per dollar.",
            realGrit = "Cash/inflation juggling, unpredictable schedules, and late dining hours if you're an early bird."
        ),
        "sydney" to CityRealityProfile(
            atmosphere = "Harbor ferries, 6 AM run clubs, surf breaks, and polished lifestyle.",
            realLift = "Sunshine, clean air, ocean swims before work, and healthy outdoor habits on autopilot.",
            realGrit = "Steep housing costs, early-to-bed neighborhoods, and long-haul flights to almost everywhere else."
        ),
        "reykjavik" to CityRealityProfile(
            atmosphere = "Volcanic steam, crisp North Atlantic air, fierce quiet, northern lights.",
            realLift = "Zero crowd chaos, geothermal pools after work, and deep clarity for solitary creative sprints.",
            realGrit = "Sideways freezing wind, pricey dining, and brutal winter darkness if sunlight drives your mood."
        ),
        "vancouver" to CityRealityProfile(
            atmosphere = "Evergreen mountains kissing salt water, clean air, cozy cafes.",
            realLift = "Trail runs and ocean views in the same afternoon; healthy pacing without East Coast aggression.",
            realGrit = "Months of misty drizzle ('Raincouver'), steep rents, and a notoriously polite-but-cliquey social scene."
        ),
        "barcelona" to CityRealityProfile(
            atmosphere = "Mediterranean beach walks, late plazas, bold architecture, playful spirit.",
            realLift = "Easy sunlight, lively street life, creative flair, and built-in work-life balance.",
            realGrit = "Pickpocket vigilance in tourist zones, humid August heat, and anti-crowding tension in central barrios."
        ),
        "dubai" to CityRealityProfile(
            atmosphere = "Hyper-ambitious skyline, tax-free hustle, luxury polish, desert heat.",
            realLift = "Fast business deals, spotless safety, global networking, and big-money mindset.",
            realGrit = "Scorching outdoor summers, car-dependent sprawl, and polished networking that can feel transactional."
        ),
        "singapore" to CityRealityProfile(
            atmosphere = "Tropical garden towers, hawker stalls, elite order, serious commerce.",
            realLift = "Effortless safety, clean transit, insane food diversity, and rocket-fuel career credibility.",
            realGrit = "Dense rules and fines, relentless equatorial humidity, and high-pressure perfectionism."
        ),
        "san francisco" to CityRealityProfile(
            atmosphere = "Steep foggy hills, frontier tech bets, coastal redwoods nearby.",
            realLift = "Big weird ideas get funded fast; Pacific cliffs and trails sit twenty minutes from downtown.",
            realGrit = "Microclimate fog chill, rough downtown pockets, and echo-chamber tech talk at every dinner."
        ),
        "zurich" to CityRealityProfile(
            atmosphere = "Crystal lakes, Alpine trains on the dot, quiet wealth, spotless calm.",
            realLift = "Deep reliability, clean water and air, high pay, and peaceful focus without daily chaos.",
            realGrit = "Sticker shock on a simple lunch, strict quiet hours, and stiff formality when breaking into circles."
        ),
        "seoul" to CityRealityProfile(
            atmosphere = "All-night cafes, mountain trails inside the city, rapid-fire culture.",
            realLift = "Insane convenience, killer aesthetics, 24/7 study/build energy, and deep creative pride.",
            realGrit = "Fast 'ppalli-ppalli' urgency, steep competition, and humid summer monsoons."
        ),
        "florence" to CityRealityProfile(
            atmosphere = "Terracotta rooftops, Renaissance craft, leather workshops, golden wine hours.",
            realLift = "Daily beauty without trying—human-scale streets, bold art history, and sensory pleasure.",
            realGrit = "Packed summer tour groups around the Duomo, narrow sidewalks, and sleepy small-town bureaucracy."
        ),
        "mexico city" to CityRealityProfile(
            atmosphere = "Jacaranda trees, world-top tacos, layered history, humming art studios.",
            realLift = "Wildly creative neighborhoods, rich culture on every corner, and warm, expressive energy.",
            realGrit = "High-altitude smog, bumper-to-bumper traffic, water headaches, and noise that never quite sleeps."
        ),
        "sedona" to CityRealityProfile(
            atmosphere = "Red-rock silence, desert stars, canyon trails, spiritual seekers.",
            realLift = "Deep nervous-system reset—clear skies, quiet trails, and instant perspective outside the rat race.",
            realGrit = "Weekend traffic down the canyon, pricey retreats, and small-town limits if you need big-city nightlife."
        ),
        "berlin" to CityRealityProfile(
            atmosphere = "Raw concrete, late warehouses, park hangs, zero dress code.",
            realLift = "Total creative permission—do your weird thing without judgment and build at your own rhythm.",
            realGrit = "Bleak gray winters, stiff apartment queues, and endless late nights that swallow whole weeks."
        ),
        "miami" to CityRealityProfile(
            atmosphere = "Salt heat, neon Art Deco, Latin beats, fast deals.",
            realLift = "Sun-baked confidence, bold nightlife, bilingual energy, and fearless hustle.",
            realGrit = "Flashy status pressure, sticky summer humidity, and brutal causeway traffic."
        ),
        "chiang mai" to CityRealityProfile(
            atmosphere = "Misty foothills, temple bells, quiet cafes, easy nomad routine.",
            realLift = "Deep breathing room for your budget and calendar—great food and zero pretentiousness.",
            realGrit = "Smoky burning season in spring, sleepy career networking, and scooter/heat friction."
        ),
        "edinburgh" to CityRealityProfile(
            atmosphere = "Dark stone closes, cozy pubs, dramatic crags, literary quiet.",
            realLift = "Deep focus in tucked-away libraries and old-town corners that shield your energy.",
            realGrit = "Horizontal rain, steep damp winters, and August festival crowds packing every lane."
        ),
        "montreal" to CityRealityProfile(
            atmosphere = "Brick walk-ups, warm bakeries, music basements, bilingual creative pulse.",
            realLift = "Real maker culture—affordable indie studios, killer food scenes, and unpretentious neighborhood warmth.",
            realGrit = "Brutal icy winters and street construction detours that test your patience."
        ),
        "matera" to CityRealityProfile(
            atmosphere = "Carved limestone steps, sheltered courtyards, golden dusk silence.",
            realLift = "Deep calm inside ancient stone architecture where noisy distraction drops to zero.",
            realGrit = "Steep stair climbs, limited transit out of town, and quiet off-seasons if you want fast buzz."
        ),
        "savannah" to CityRealityProfile(
            atmosphere = "Spanish moss squares, shaded brick porches, unhurried Southern rhythm.",
            realLift = "Built-in sanctuaries on every block—easy creative calm, friendly neighbors, and gentle pace.",
            realGrit = "Thick summer humidity, mosquito evenings, and a smaller job market if you need big corporate speed."
        ),
        "salzburg" to CityRealityProfile(
            atmosphere = "Sheltered Baroque alleys tucked against steep alpine rock.",
            realLift = "Clean order, quiet focus, music history, and mountains ten minutes from your front door.",
            realGrit = "Old-town tour buses by midday and conservative social circles that warm up slowly."
        ),
        "oaxaca" to CityRealityProfile(
            atmosphere = "Smoky hearth kitchens, terracotta courtyards, busy artisan markets.",
            realLift = "Raw creative fuel—hands-on craft, unreal food culture, and warm community energy.",
            realGrit = "Water logistics, dusty dry-season heat, and loud street celebrations late into the night."
        ),
        "bologna" to CityRealityProfile(
            atmosphere = "Red brick porticoes, pasta ateliers, lively student debates, market stalls.",
            realLift = "Sheltered walkable streets rain or shine, serious culinary soul, and grounded everyday joy.",
            realGrit = "Humid summer heat trapped under brick arches and tight student-season housing."
        ),
        "portland" to CityRealityProfile(
            atmosphere = "Roasteries, indie bookshops, misty evergreens, DIY kitchens and studios.",
            realLift = "Zero dress-code pretension—easy space for makers, families, and low-key creative builds.",
            realGrit = "Long gray drizzle stretches from November to April and quiet social reserve until you find your circle."
        )
    )

    fun resolveCityAndCoords(
        cityInput: String,
        fallbackLat: Double? = null,
        fallbackLon: Double? = null
    ): Pair<CityLocation?, Pair<Double, Double>> {
        val raw = cityInput.trim()
        val token = raw.substringBefore(",").trim()

        val matchedCity = AstrocartographyEngine.allLocations.firstOrNull { city ->
            city.name.equals(raw, ignoreCase = true) ||
                city.name.equals(token, ignoreCase = true) ||
                "${city.name}, ${city.country}".equals(raw, ignoreCase = true) ||
                (token.length >= 3 && city.name.startsWith(token, ignoreCase = true))
        }

        val coords = when {
            fallbackLat != null && fallbackLon != null -> Pair(fallbackLat, fallbackLon)
            matchedCity != null -> Pair(matchedCity.latitude, matchedCity.longitude)
            else -> BirthChartCalculator.resolveCoordinates(raw)
        }

        return matchedCity to coords
    }

    fun cityRealityFor(locationName: String, environmentHint: String? = null): CityRealityProfile {
        val clean = locationName.substringBefore(",").substringBefore("(").trim().lowercase()
        cityRealities.entries.firstOrNull { (key, _) ->
            clean == key || clean.contains(key) || key.contains(clean)
        }?.let { return it.value }

        val matched = AstrocartographyEngine.allLocations.firstOrNull {
            it.name.equals(locationName.substringBefore(",").trim(), ignoreCase = true)
        }
        val env = environmentHint ?: matched?.environmentType ?: "Valleys"
        val desc = matched?.description

        return when (env.lowercase()) {
            "markets" -> CityRealityProfile(
                atmosphere = desc ?: "Fast streets, crowded calendars, nonstop people energy.",
                realLift = "Great velocity for deals, side-by-side collaboration, and bumping into sharp people fast.",
                realGrit = "Constant noise, higher living friction, and zero free stillness unless you guard your mornings."
            )
            "shores" -> CityRealityProfile(
                atmosphere = desc ?: "Waterline air, shifting tides, room to exhale.",
                realLift = "Your nervous system resets quicker near water—easier perspective, movement, and fresh starts.",
                realGrit = "Coastal weather swings and tourist seasonality can mess with focus if you drift too long."
            )
            "mountains" -> CityRealityProfile(
                atmosphere = desc ?: "High vistas, crisp air, clear horizons above the static.",
                realLift = "Big-picture clarity comes natural here—easy to step back from petty noise and think long-term.",
                realGrit = "Steeper hills, slower social warm-ups, and isolation if you wait for the crowd to come to you."
            )
            "kitchens" -> CityRealityProfile(
                atmosphere = desc ?: "Hands-on makers, lively food scenes, constant cultural mixing.",
                realLift = "Ideas actually turn into real projects here—buzzing cafes, workshops, and sensory inspiration.",
                realGrit = "Busy schedules and crowded rooms can tire you out fast if you never step away from the stove."
            )
            "caves" -> CityRealityProfile(
                atmosphere = desc ?: "Tucked-away corners, historic stone, cozy focus.",
                realLift = "Deep privacy and quiet focus—you get real work and inner healing done without performative noise.",
                realGrit = "Can feel insular or moody fast if you stay indoors too long without sunlight and social air."
            )
            else -> CityRealityProfile(
                atmosphere = desc ?: "Grounded neighborhood rhythm right in the flow of daily life.",
                realLift = "Easy daily cadence—friendly street energy, steady routines, and solid creative grounding.",
                realGrit = "Lack of built-in edge means you have to push yourself on bold goals instead of cruising on comfort."
            )
        }
    }

    fun buildCitySideTake(
        cityInput: String,
        chartOffsetDeg: Double,
        userProfile: UserProfile?,
        explicitLat: Double? = null,
        explicitLon: Double? = null
    ): CitySideTake {
        val (matchedCity, coords) = resolveCityAndCoords(cityInput, explicitLat, explicitLon)
        val cleanName = cityInput.substringBefore(",").trim().ifBlank { matchedCity?.name ?: "Destination" }
        val reading = AstrocartographyEngine.analyzeLocation(
            lat = coords.first,
            lon = coords.second,
            locationName = cleanName,
            chartOffsetDeg = chartOffsetDeg,
            hdType = userProfile?.humanDesignType,
            hdAuthority = userProfile?.humanDesignAuthority,
            hdEnvironment = userProfile?.humanDesignEnvironment
        )

        val cityReality = cityRealityFor(cleanName, matchedCity?.environmentType)
        val domLine = reading.dominantLines.firstOrNull()
        val hdType = userProfile?.humanDesignType?.takeIf { it.isNotBlank() }
        val hdEnv = userProfile?.humanDesignEnvironment?.takeIf { it.isNotBlank() }

        val topDomain = listOf(
            "Career & Moves" to reading.careerScore,
            "Dating & Chemistry" to reading.loveScore,
            "Putting Down Roots" to reading.relocationScore,
            "Travel & Adventure" to reading.travelScore,
            "Inner Reset" to reading.spiritualScore
        ).maxByOrNull { it.second } ?: ("Overall Fit" to reading.overallResonanceScore)

        val lineHook = if (domLine != null && domLine.distanceKm <= 650.0) {
            "Your ${domLine.line.label} sits ${"%.0f".format(domLine.distanceKm)} km away"
        } else {
            "No loud planetary line forces the wheel here"
        }

        val envMatchNote = if (hdEnv != null && matchedCity != null) {
            if (hdEnv.equals(matchedCity.environmentType, ignoreCase = true)) {
                " Plus, its ${matchedCity.environmentType} layout matches your Human Design space cleanly."
            } else {
                " Watch pacing though—you thrive in $hdEnv spaces, and this town leans ${matchedCity.environmentType}."
            }
        } else ""

        val chartLift = reading.opportunities.firstOrNull().orEmpty()
        val chartGrit = reading.challenges.firstOrNull().orEmpty()

        val liftSummary = buildString {
            append("$lineHook, making ${topDomain.first.lowercase()} (${topDomain.second}/100) pop. ")
            if (chartLift.isNotBlank()) append(chartLift).append(" ")
            append(cityReality.realLift)
        }.trim()

        val gritSummary = buildString {
            if (chartGrit.isNotBlank()) append(chartGrit).append(" ")
            append(cityReality.realGrit)
            if (hdType != null && domLine != null && domLine.line.planet in setOf(PlanetType.MARS, PlanetType.SATURN, PlanetType.PLUTO)) {
                append(" As a $hdType, respect your battery before locking yourself into non-stop commitments.")
            }
            append(envMatchNote)
        }.trim()

        return CitySideTake(
            cityName = cleanName,
            reading = reading,
            topLineLabel = domLine?.line?.label ?: "Open Sky",
            cityVibeLine = cityReality.atmosphere,
            liftSummary = liftSummary,
            gritSummary = gritSummary,
            bestForLabel = "${topDomain.first} (${topDomain.second}/100)"
        )
    }

    fun compareCitiesRealDeal(
        cityAInput: String,
        cityBInput: String,
        chartOffsetDeg: Double,
        userProfile: UserProfile?,
        latA: Double? = null,
        lonA: Double? = null,
        latB: Double? = null,
        lonB: Double? = null
    ): CityComparisonBreakdown {
        val sideA = buildCitySideTake(cityAInput, chartOffsetDeg, userProfile, latA, lonA)
        val sideB = buildCitySideTake(cityBInput, chartOffsetDeg, userProfile, latB, lonB)

        val rA = sideA.reading
        val rB = sideB.reading

        val careerDiff = rA.careerScore - rB.careerScore
        val loveDiff = rA.loveScore - rB.loveScore
        val homeDiff = rA.relocationScore - rB.relocationScore
        val travelDiff = rA.travelScore - rB.travelScore
        val overallDiff = rA.overallResonanceScore - rB.overallResonanceScore

        val headline = when {
            sideA.cityName.equals(sideB.cityName, ignoreCase = true) ->
                "Pick two different spots to see how their Lift and Grit stack up."
            abs(overallDiff) >= 6 -> {
                val leader = if (overallDiff > 0) sideA else sideB
                val underdog = if (overallDiff > 0) sideB else sideA
                "${leader.cityName} hits stronger overall (${leader.reading.overallResonanceScore} vs ${underdog.reading.overallResonanceScore}), while ${underdog.cityName} offers a completely different pace."
            }
            else ->
                "Dead heat on score (${rA.overallResonanceScore} vs ${rB.overallResonanceScore})—your call comes down to what kind of friction you'd rather handle."
        }

        val careerPick = if (careerDiff >= 0) sideA.cityName else sideB.cityName
        val comfortPick = if (homeDiff >= loveDiff && homeDiff >= 0 || loveDiff < 0 && homeDiff > 0) sideA.cityName else sideB.cityName
        val lovePick = if (loveDiff >= 0) sideA.cityName else sideB.cityName
        val adventurePick = if (travelDiff >= 0) sideA.cityName else sideB.cityName

        val hdLine = if (!userProfile?.humanDesignType.isNullOrBlank()) {
            " For your ${userProfile?.humanDesignType} energy, pick the spot where the grit feels worth the juice."
        } else ""

        val bottomLine = if (sideA.cityName.equals(sideB.cityName, ignoreCase = true)) {
            "Switch Location B to another city so we can pit their lines, pace, and real trade-offs head-to-head."
        } else {
            buildString {
                append("Pick $careerPick if you're chasing career momentum and big swings. ")
                if (!lovePick.equals(careerPick, ignoreCase = true)) {
                    append("Pick $lovePick for dating, chemistry, and warmer social nights. ")
                } else if (!comfortPick.equals(careerPick, ignoreCase = true)) {
                    append("Pick $comfortPick when you want calmer roots and nervous-system breathing room. ")
                } else {
                    append("Pick $adventurePick when you want fresh air and movement over structure. ")
                }
                append(hdLine.trim())
            }.trim()
        }

        return CityComparisonBreakdown(
            cityA = sideA,
            cityB = sideB,
            realDealHeadline = headline,
            bottomLineVerdict = bottomLine
        )
    }
}
