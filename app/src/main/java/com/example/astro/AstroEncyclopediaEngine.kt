package com.example.astro

import com.example.data.model.UserProfile
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

enum class EncyclopediaCategory(val title: String, val subtitle: String) {
    ZODIAC_DIGNITIES("Essential Dignities", "Rulership, Exaltation, Detriment, Fall & Elements"),
    PLANETS_ASTEROIDS("Bodies & Orbits", "Orbital periods, daily motion, exaltations & keywords"),
    FIXED_STARS("Fixed Stars Catalog", "Royal Stars & Behenian longitudes (J2000) and orbs"),
    LUNAR_MANSIONS("Lunar Mansions", "Classical 28 Nakshatra / Manazil celestial sectors"),
    HARMONIC_RATIOS("Harmonic Geometry", "Divisional geometry H1–H24, orbs & vocational meanings"),
    GEODETIC_GRID("Geodetic World Grid", "Greenwich 0° Aries longitude mapping by major hubs")
}

data class EncyclopediaEntry(
    val title: String,
    val badge: String,
    val primaryMetrics: String,
    val secondaryMetrics: String,
    val description: String
)

data class EphemerisBodyPosition(
    val name: String,
    val symbol: String,
    val degree: Double,
    val sign: ZodiacSign,
    val degreeInSign: Double,
    val isRetrograde: Boolean
) {
    fun formatCompact(): String {
        val degInt = degreeInSign.toInt()
        val rx = if (isRetrograde) "℞" else ""
        return "${sign.symbol}${degInt}°$rx"
    }
}

data class EphemerisRow(
    val dateLabel: String,
    val gstLabel: String,
    val lunarPhaseLabel: String,
    val illuminationPct: Int,
    val bodies: List<EphemerisBodyPosition>,
    val eventCallout: String? = null
)

enum class ElectionalPreset(val displayName: String, val description: String) {
    CUSTOM("Custom Constraints", "Configure every astronomical constraint manually"),
    BUSINESS_LAUNCH("Business Launch", "Waxing Moon, zero Mercury Rx, strong Jupiter/Sun resonance"),
    RELOCATION_MOVE("Relocation & Sanctuary", "Taurus/Cancer/Pisces Moon, Venus & Moon dignity, zero Mars Rx"),
    MARRIAGE_UNION("Partnership & Vows", "Venusian Moon (Taurus/Libra), zero Venus/Mercury Rx, benefic trines"),
    CREATIVE_DEBUT("Creative Debut", "Leo/Libra/Sagittarius Moon, first-quarter/full illumination, Solar harmony")
}

enum class MoonPhaseConstraint(val label: String) {
    ANY("Any Lunar Phase"),
    WAXING("Waxing (New → Full)"),
    WANING("Waning (Full → New)"),
    FIRST_QUARTER("First Quarter Growth"),
    FULL_WINDOW("Full Moon Peak")
}

data class ElectionalSearchQuery(
    val preset: ElectionalPreset = ElectionalPreset.BUSINESS_LAUNCH,
    val startEpochMillis: Long = System.currentTimeMillis(),
    val searchDays: Int = 90,
    val allowedMoonSigns: Set<ZodiacSign> = emptySet(),
    val moonPhaseConstraint: MoonPhaseConstraint = MoonPhaseConstraint.WAXING,
    val excludeMercuryRx: Boolean = true,
    val excludeVenusRx: Boolean = true,
    val excludeMarsRx: Boolean = false,
    val requireBeneficAspectToNatalSunOrMoon: Boolean = true,
    val minimumDignityScore: Int = 55,
    val targetCity: CityLocation? = null
)

data class ElectionalResult(
    val dateLabel: String,
    val dayOffsetFromToday: Double,
    val epochMillis: Long,
    val overallScore: Int,
    val moonSign: ZodiacSign,
    val moonPhaseLabel: String,
    val bestLocalWindow: String,
    val matchedRules: List<String>,
    val cautionNotes: List<String>,
    val summary: String
)

/**
 * Encyclopedic Astrological Data Tables, Configurable Ephemeris Generator,
 * and Multi-Constraint Electional Search Engine.
 */
object AstroEncyclopediaEngine {

    private const val ONE_DAY_MS = 86_400_000L

    fun getEntriesForCategory(category: EncyclopediaCategory, query: String = ""): List<EncyclopediaEntry> {
        val raw = when (category) {
            EncyclopediaCategory.ZODIAC_DIGNITIES -> zodiacDignityRows()
            EncyclopediaCategory.PLANETS_ASTEROIDS -> planetAndAsteroidRows()
            EncyclopediaCategory.FIXED_STARS -> fixedStarRows()
            EncyclopediaCategory.LUNAR_MANSIONS -> lunarMansionRows()
            EncyclopediaCategory.HARMONIC_RATIOS -> harmonicRatioRows()
            EncyclopediaCategory.GEODETIC_GRID -> geodeticGridRows()
        }
        val clean = query.trim()
        if (clean.isBlank()) return raw
        return raw.filter {
            it.title.contains(clean, ignoreCase = true) ||
                it.badge.contains(clean, ignoreCase = true) ||
                it.primaryMetrics.contains(clean, ignoreCase = true) ||
                it.secondaryMetrics.contains(clean, ignoreCase = true) ||
                it.description.contains(clean, ignoreCase = true)
        }
    }

    fun generateEphemeris(
        year: Int,
        month: Int, // 1..12
        daysCount: Int = 15,
        stepDays: Int = 1
    ): List<EphemerisRow> {
        val safeStep = stepDays.coerceIn(1, 14)
        val safeDays = daysCount.coerceIn(1, 62)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(year.coerceIn(1900, 2100), (month - 1).coerceIn(0, 11), 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val fmt = SimpleDateFormat("MMM dd, yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        val rows = mutableListOf<EphemerisRow>()
        var prevSunSign: ZodiacSign? = null
        var prevMoonSign: ZodiacSign? = null

        for (stepIdx in 0 until safeDays) {
            val epoch = cal.timeInMillis
            val tomorrowEpoch = epoch + ONE_DAY_MS
            val skyToday = BirthChartCalculator.computeSkyLongitudesAt(epoch)
            val skyTomorrow = BirthChartCalculator.computeSkyLongitudesAt(tomorrowEpoch)

            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            val totalDays = (y - 2000) * 365.25 + (m - 1) * 30.4375 + d
            val gstDeg = ((100.46 + 0.985647 * totalDays) % 360.0 + 360.0) % 360.0
            val gstHours = (gstDeg / 15.0).toInt()
            val gstMins = (((gstDeg / 15.0) - gstHours) * 60.0).toInt()
            val gstLabel = "%02d:%02d UT".format(gstHours, gstMins)

            val bodies = mutableListOf<EphemerisBodyPosition>()
            for (p in PlanetType.entries) {
                val deg = skyToday[p] ?: 0.0
                val degNext = skyTomorrow[p] ?: deg
                val delta = (((degNext - deg) + 540.0) % 360.0) - 180.0
                val isRx = (p != PlanetType.SUN && p != PlanetType.MOON) && delta < 0.0
                bodies.add(
                    EphemerisBodyPosition(
                        name = p.displayName,
                        symbol = p.symbol,
                        degree = deg,
                        sign = ZodiacSign.fromDegree(deg),
                        degreeInSign = deg % 30.0,
                        isRetrograde = isRx
                    )
                )
            }

            // True North Node (mean retrograde 0.05295°/day) + Chiron
            val nodeDeg = (((125.04 - 0.052954 * totalDays) % 360.0) + 360.0) % 360.0
            bodies.add(
                EphemerisBodyPosition(
                    name = "North Node",
                    symbol = "☊",
                    degree = nodeDeg,
                    sign = ZodiacSign.fromDegree(nodeDeg),
                    degreeInSign = nodeDeg % 30.0,
                    isRetrograde = true
                )
            )
            val chironDeg = (((CustomAsteroid.CHIRON.epoch2000LonDeg + CustomAsteroid.CHIRON.dailyMotionDeg * totalDays) % 360.0) + 360.0) % 360.0
            bodies.add(
                EphemerisBodyPosition(
                    name = "Chiron",
                    symbol = "⚷",
                    degree = chironDeg,
                    sign = ZodiacSign.fromDegree(chironDeg),
                    degreeInSign = chironDeg % 30.0,
                    isRetrograde = false
                )
            )

            val sunDeg = skyToday[PlanetType.SUN] ?: 0.0
            val moonDeg = skyToday[PlanetType.MOON] ?: 0.0
            val elong = ((moonDeg - sunDeg) % 360.0 + 360.0) % 360.0
            val illumPct = ((1.0 - kotlin.math.cos(Math.toRadians(elong))) * 50.0).toInt().coerceIn(0, 100)
            val phaseName = when {
                elong < 25.0 || elong > 335.0 -> "New Moon"
                elong in 25.0..75.0 -> "Waxing Crescent"
                elong in 75.0..110.0 -> "First Quarter"
                elong in 110.0..160.0 -> "Waxing Gibbous"
                elong in 160.0..200.0 -> "Full Moon"
                elong in 200.0..255.0 -> "Waning Gibbous"
                elong in 255.0..295.0 -> "Last Quarter"
                else -> "Waning Crescent"
            }

            val sunSign = ZodiacSign.fromDegree(sunDeg)
            val moonSign = ZodiacSign.fromDegree(moonDeg)
            val callout = when {
                prevSunSign != null && prevSunSign != sunSign -> "☉ Sun enters ${sunSign.displayName}"
                phaseName == "New Moon" || phaseName == "Full Moon" -> "$phaseName in ${moonSign.displayName}"
                prevMoonSign != null && prevMoonSign != moonSign -> "☽ Moon enters ${moonSign.displayName}"
                else -> null
            }
            prevSunSign = sunSign
            prevMoonSign = moonSign

            rows.add(
                EphemerisRow(
                    dateLabel = fmt.format(Date(epoch)),
                    gstLabel = gstLabel,
                    lunarPhaseLabel = phaseName,
                    illuminationPct = illumPct,
                    bodies = bodies,
                    eventCallout = callout
                )
            )
            cal.add(Calendar.DAY_OF_MONTH, safeStep)
        }

        return rows
    }

    fun presetDefaults(preset: ElectionalPreset): ElectionalSearchQuery {
        return when (preset) {
            ElectionalPreset.BUSINESS_LAUNCH -> ElectionalSearchQuery(
                preset = preset,
                allowedMoonSigns = setOf(ZodiacSign.TAURUS, ZodiacSign.LEO, ZodiacSign.VIRGO, ZodiacSign.SAGITTARIUS, ZodiacSign.CAPRICORN),
                moonPhaseConstraint = MoonPhaseConstraint.WAXING,
                excludeMercuryRx = true,
                excludeVenusRx = false,
                excludeMarsRx = true,
                requireBeneficAspectToNatalSunOrMoon = true,
                minimumDignityScore = 62
            )
            ElectionalPreset.RELOCATION_MOVE -> ElectionalSearchQuery(
                preset = preset,
                allowedMoonSigns = setOf(ZodiacSign.TAURUS, ZodiacSign.CANCER, ZodiacSign.LIBRA, ZodiacSign.PISCES),
                moonPhaseConstraint = MoonPhaseConstraint.WAXING,
                excludeMercuryRx = true,
                excludeVenusRx = true,
                excludeMarsRx = false,
                requireBeneficAspectToNatalSunOrMoon = true,
                minimumDignityScore = 60
            )
            ElectionalPreset.MARRIAGE_UNION -> ElectionalSearchQuery(
                preset = preset,
                allowedMoonSigns = setOf(ZodiacSign.TAURUS, ZodiacSign.CANCER, ZodiacSign.LIBRA, ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES),
                moonPhaseConstraint = MoonPhaseConstraint.WAXING,
                excludeMercuryRx = true,
                excludeVenusRx = true,
                excludeMarsRx = true,
                requireBeneficAspectToNatalSunOrMoon = true,
                minimumDignityScore = 65
            )
            ElectionalPreset.CREATIVE_DEBUT -> ElectionalSearchQuery(
                preset = preset,
                allowedMoonSigns = setOf(ZodiacSign.LEO, ZodiacSign.LIBRA, ZodiacSign.AQUARIUS, ZodiacSign.PISCES),
                moonPhaseConstraint = MoonPhaseConstraint.FIRST_QUARTER,
                excludeMercuryRx = false,
                excludeVenusRx = true,
                excludeMarsRx = false,
                requireBeneficAspectToNatalSunOrMoon = true,
                minimumDignityScore = 58
            )
            ElectionalPreset.CUSTOM -> ElectionalSearchQuery(preset = preset)
        }
    }

    fun searchElectionalWindows(
        query: ElectionalSearchQuery,
        userProfile: UserProfile?
    ): List<ElectionalResult> {
        val natalChart = BirthChartCalculator.calculateChart(
            birthDate = userProfile?.birthDate?.takeIf { it.isNotBlank() } ?: "1995-06-21",
            birthTime = userProfile?.birthTime?.takeIf { it.isNotBlank() } ?: "14:30",
            birthCity = userProfile?.birthCity?.takeIf { it.isNotBlank() } ?: "New York, USA"
        )
        val natalSun = natalChart.placements.firstOrNull { it.planet == PlanetType.SUN }?.degree ?: 90.0
        val natalMoon = natalChart.placements.firstOrNull { it.planet == PlanetType.MOON }?.degree ?: 180.0
        val natalJupiter = natalChart.placements.firstOrNull { it.planet == PlanetType.JUPITER }?.degree ?: 240.0

        val fmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val nowMillis = System.currentTimeMillis()
        val span = query.searchDays.coerceIn(7, 365)
        val results = mutableListOf<ElectionalResult>()

        val cityBonus = if (query.targetCity != null) {
            val offset = AstrocartographyEngine.computeChartOffset(userProfile?.birthDate, userProfile?.birthTime, userProfile?.birthLongitude)
            val locScore = AstrocartographyEngine.analyzeLocation(query.targetCity.latitude, query.targetCity.longitude, query.targetCity.name, offset).overallResonanceScore
            ((locScore - 60) / 3).coerceIn(0, 12)
        } else 0

        for (dayIdx in 0..span) {
            val epoch = query.startEpochMillis + dayIdx * ONE_DAY_MS
            val sky = BirthChartCalculator.computeSkyLongitudesAt(epoch)
            val skyNext = BirthChartCalculator.computeSkyLongitudesAt(epoch + ONE_DAY_MS)

            val sun = sky[PlanetType.SUN] ?: 0.0
            val moon = sky[PlanetType.MOON] ?: 0.0
            val mercury = sky[PlanetType.MERCURY] ?: 0.0
            val venus = sky[PlanetType.VENUS] ?: 0.0
            val mars = sky[PlanetType.MARS] ?: 0.0
            val jupiter = sky[PlanetType.JUPITER] ?: 0.0

            val moonSign = ZodiacSign.fromDegree(moon)
            val elong = ((moon - sun) % 360.0 + 360.0) % 360.0
            val phaseLabel = when {
                elong < 30.0 || elong > 330.0 -> "New Moon"
                elong < 170.0 -> "Waxing"
                elong in 170.0..205.0 -> "Full Moon"
                else -> "Waning"
            }

            fun isRetro(p: PlanetType): Boolean {
                val d = ((((skyNext[p] ?: 0.0) - (sky[p] ?: 0.0)) + 540.0) % 360.0) - 180.0
                return d < 0.0
            }

            val mercRx = isRetro(PlanetType.MERCURY)
            val venRx = isRetro(PlanetType.VENUS)
            val marsRx = isRetro(PlanetType.MARS)

            var score = 50 + cityBonus
            val matched = mutableListOf<String>()
            val cautions = mutableListOf<String>()

            if (query.allowedMoonSigns.isEmpty() || moonSign in query.allowedMoonSigns) {
                score += 14
                matched.add("☽ Moon in favorable ${moonSign.displayName}")
            } else {
                score -= 10
                cautions.add("☽ Moon in ${moonSign.displayName} outside selected sign filter")
            }

            val phaseOk = when (query.moonPhaseConstraint) {
                MoonPhaseConstraint.ANY -> true
                MoonPhaseConstraint.WAXING -> elong in 5.0..178.0
                MoonPhaseConstraint.WANING -> elong in 182.0..355.0
                MoonPhaseConstraint.FIRST_QUARTER -> elong in 65.0..125.0
                MoonPhaseConstraint.FULL_WINDOW -> elong in 155.0..205.0
            }
            if (phaseOk) {
                score += 10
                matched.add("${query.moonPhaseConstraint.label} satisfied ($phaseLabel)")
            } else {
                score -= 12
                cautions.add("Phase ($phaseLabel) misses ${query.moonPhaseConstraint.label}")
            }

            if (query.excludeMercuryRx && mercRx) {
                score -= 18
                cautions.add("☿ Mercury Retrograde caution")
            } else if (!mercRx) {
                score += 5
                matched.add("☿ Mercury Direct")
            }

            if (query.excludeVenusRx && venRx) {
                score -= 18
                cautions.add("♀ Venus Retrograde caution")
            } else if (!venRx) {
                score += 4
                matched.add("♀ Venus Direct")
            }

            if (query.excludeMarsRx && marsRx) {
                score -= 15
                cautions.add("♂ Mars Retrograde slowdown")
            }

            // Essential Dignity Bonus for Sun, Moon, Venus, Jupiter
            val dignityBonus = essentialDignityPoints(PlanetType.MOON, moonSign) +
                essentialDignityPoints(PlanetType.VENUS, ZodiacSign.fromDegree(venus)) +
                essentialDignityPoints(PlanetType.JUPITER, ZodiacSign.fromDegree(jupiter))
            score += dignityBonus
            if (dignityBonus >= 6) matched.add("Strong Essential Dignity (+$dignityBonus)")

            // Sky/Natal benefic harmony
            val benefics = listOf("♀" to venus, "♃" to jupiter, "☉" to sun)
            val targets = listOf("Natal ☉" to natalSun, "Natal ☽" to natalMoon, "Natal ♃" to natalJupiter)
            var foundHarmony = false
            for ((bSym, bDeg) in benefics) {
                for ((tSym, tDeg) in targets) {
                    val dist = angularDist(bDeg, tDeg)
                    if (abs(dist - 120.0) <= 6.0 || abs(dist - 60.0) <= 5.0 || dist <= 6.0) {
                        score += 10
                        val aspLabel = if (dist <= 6.0) "Conjunct" else if (abs(dist - 60.0) <= 5.0) "Sextile" else "Trine"
                        matched.add("$bSym $aspLabel $tSym")
                        foundHarmony = true
                        break
                    }
                }
                if (foundHarmony) break
            }
            if (query.requireBeneficAspectToNatalSunOrMoon && !foundHarmony) {
                score -= 8
                cautions.add("No tight benefic sky-to-natal Trine/Sextile")
            }

            val clamped = score.coerceIn(25, 99)
            if (clamped >= query.minimumDignityScore) {
                val cityTag = query.targetCity?.name ?: "Local Horizon"
                val bestHour = when (moonSign.element) {
                    "Fire", "Air" -> "09:15 – 10:45 AM (Jupiter / Sun Hour at $cityTag)"
                    else -> "02:30 – 04:00 PM (Venus Hour at $cityTag)"
                }
                results.add(
                    ElectionalResult(
                        dateLabel = fmt.format(Date(epoch)),
                        dayOffsetFromToday = ((epoch - nowMillis).toDouble() / ONE_DAY_MS.toDouble()),
                        epochMillis = epoch,
                        overallScore = clamped,
                        moonSign = moonSign,
                        moonPhaseLabel = phaseLabel,
                        bestLocalWindow = bestHour,
                        matchedRules = matched.take(5),
                        cautionNotes = cautions,
                        summary = "${moonSign.displayName} $phaseLabel window ($clamped% score) for ${query.preset.displayName}."
                    )
                )
            }
        }

        return results.sortedByDescending { it.overallScore }.take(15)
    }

    private fun essentialDignityPoints(planet: PlanetType, sign: ZodiacSign): Int {
        return when (planet) {
            PlanetType.MOON -> when (sign) {
                ZodiacSign.CANCER, ZodiacSign.TAURUS -> 5
                ZodiacSign.CAPRICORN, ZodiacSign.SCORPIO -> -2
                else -> 1
            }
            PlanetType.VENUS -> when (sign) {
                ZodiacSign.TAURUS, ZodiacSign.LIBRA, ZodiacSign.PISCES -> 5
                ZodiacSign.ARIES, ZodiacSign.SCORPIO, ZodiacSign.VIRGO -> -2
                else -> 1
            }
            PlanetType.JUPITER -> when (sign) {
                ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES, ZodiacSign.CANCER -> 5
                ZodiacSign.GEMINI, ZodiacSign.VIRGO, ZodiacSign.CAPRICORN -> -2
                else -> 1
            }
            else -> 0
        }
    }

    private fun angularDist(a: Double, b: Double): Double {
        var d = abs(a - b) % 360.0
        if (d > 180.0) d = 360.0 - d
        return d
    }

    private fun zodiacDignityRows(): List<EncyclopediaEntry> = listOf(
        EncyclopediaEntry("Aries (♈︎ 0°–30°)", "Fire • Cardinal", "Domicile: Mars ♂ | Exalt: Sun ☉ (19°)", "Detriment: Venus ♀ | Fall: Saturn ♄ (21°)", "Initiation, pioneering solo courage, raw spark; decans ruled by Mars, Sun, Jupiter."),
        EncyclopediaEntry("Taurus (♉︎ 30°–60°)", "Earth • Fixed", "Domicile: Venus ♀ | Exalt: Moon ☽ (3°)", "Detriment: Mars ♂/Pluto ♇ | Fall: Uranus ♅", "Artisan craft, sensory luxury, enduring sanctuary & wealth conservation."),
        EncyclopediaEntry("Gemini (♊︎ 60°–90°)", "Air • Mutable", "Domicile: Mercury ☿ | North Node ☊ (3°)", "Detriment: Jupiter ♃ | South Node ☋", "Mercantile dexterity, multilingual wit, dual pathways & intellectual curiosity."),
        EncyclopediaEntry("Cancer (♋︎ 90°–120°)", "Water • Cardinal", "Domicile: Moon ☽ | Exalt: Jupiter ♃ (15°)", "Detriment: Saturn ♄ | Fall: Mars ♂ (28°)", "Ancestral hearth, tides, hospitality, emotional sanctuary & kinship."),
        EncyclopediaEntry("Leo (♌︎ 120°–150°)", "Fire • Fixed", "Domicile: Sun ☉ | Esoteric Exalt: Neptune ♆", "Detriment: Saturn ♄/Uranus ♅", "Royal patronage, stage charisma, radiant creativity & solar visibility."),
        EncyclopediaEntry("Virgo (♍︎ 150°–180°)", "Earth • Mutable", "Domicile & Exalt: Mercury ☿ (15°)", "Detriment: Jupiter ♃/Neptune ♆ | Fall: Venus ♀", "Botanical healing, archival systems, precision engineering & daily ritual."),
        EncyclopediaEntry("Libra (♎︎ 180°–210°)", "Air • Cardinal", "Domicile: Venus ♀ | Exalt: Saturn ♄ (21°)", "Detriment: Mars ♂ | Fall: Sun ☉ (19°)", "Civic law, bilateral harmony, architectural proportion & social salons."),
        EncyclopediaEntry("Scorpio (♏︎ 210°–240°)", "Water • Fixed", "Domicile: Mars ♂ / Pluto ♇", "Detriment: Venus ♀ | Fall: Moon ☽ (3°)", "Deep psychological alchemy, shared treasuries, secrecy & crisis mastery."),
        EncyclopediaEntry("Sagittarius (♐︎ 240°–270°)", "Fire • Mutable", "Domicile: Jupiter ♃ | South Node ☋ (3°)", "Detriment: Mercury ☿ | North Node ☊", "Long-distance pilgrimage, jurisprudence, publishing & philosophical vistas."),
        EncyclopediaEntry("Capricorn (♑︎ 270°–300°)", "Earth • Cardinal", "Domicile: Saturn ♄ | Exalt: Mars ♂ (28°)", "Detriment: Moon ☽ | Fall: Jupiter ♃ (15°)", "Institutional legacies, alpine austerity, stonework & long-horizon strategy."),
        EncyclopediaEntry("Aquarius (♒︎ 300°–330°)", "Air • Fixed", "Domicile: Saturn ♄ / Uranus ♅", "Detriment: Sun ☉", "Scientific networks, urban futurism, egalitarian collectives & wind energy."),
        EncyclopediaEntry("Pisces (♓︎ 330°–360°)", "Water • Mutable", "Domicile: Jupiter ♃ / Neptune ♆ | Exalt: Venus ♀", "Detriment: Mercury ☿ | Fall: Mercury ☿", "Oceanic transcendence, monastery serenity, cinema, music & compassionate retreat.")
    )

    private fun planetAndAsteroidRows(): List<EncyclopediaEntry> = listOf(
        EncyclopediaEntry("Sun (☉) & Moon (☽)", "Luminaries", "Sun: 365.24d (0.9856°/d) | Moon: 27.32d (13.18°/d)", "Sovereignty & Embodied Rhythm", "Primary lights governing vitality, timing windows, eclipses and Syzygy Ante Nativitatem."),
        EncyclopediaEntry("Mercury (☿) & Venus (♀)", "Inferior Planets", "Mercury: 87.97d | Venus: 224.70d", "Commerce & Aesthetic Union", "Synodic retrograde cycles (Merc ~116d, Venus ~584d) pivot communication and partnership timing."),
        EncyclopediaEntry("Mars (♂) & Jupiter (♃)", "Action & Expansion", "Mars: 687d (1.88y) | Jupiter: 11.86y", "Velocity & Fortune", "Mars cuts decisively when direct; Jupiter confers geographic abundance along MC/IC/AC curves."),
        EncyclopediaEntry("Saturn (♄) & Uranus (♅)", "Structure & Awakening", "Saturn: 29.46y | Uranus: 84.02y", "Legacies & Sudden Pivots", "Saturn tests endurance & equity returns; Uranus electrifies tech capitals & breakthroughs."),
        EncyclopediaEntry("Neptune (♆) & Pluto (♇)", "Outer Transcendents", "Neptune: 164.8y | Pluto: 247.9y", "Vision & Regeneration", "Generational backdrops altering collective mythology on slow-moving local MC/IC meridians."),
        EncyclopediaEntry("Chiron (⚷) & Black Moon Lilith (⚸)", "Minor / Lunar Points", "Chiron: 50.76y | Lilith Apogee: 8.85y", "Healing & Sovereignty", "Custom asteroid returns Pinpoint mentorship maturation (Chiron ~50y) and liberation cycles."),
        EncyclopediaEntry("Big Four Asteroids (⚳⚴⚵⚶)", "Main Belt Goddesses", "Ceres 4.60y • Pallas 4.62y • Juno 4.36y • Vesta 3.63y", "Care, Strategy, Vows, Focus", "Calibrate domestic abundance (Ceres), creative intellect (Pallas), marriage (Juno) and devotion (Vesta).")
    )

    private fun fixedStarRows(): List<EncyclopediaEntry> = listOf(
        EncyclopediaEntry("Regulus (α Leonis)", "Royal Star • 29°♌50′", "Magnitude 1.35 | Nature: Mars/Jupiter", "Orb: 1.5° • Geodetic: ~149.8°E (Tokyo/Kyoto corridor)", "Heart of the Lion; royal public eminence when rising or on MC, provided pride avoids revenge."),
        EncyclopediaEntry("Aldebaran (α Tauri)", "Royal Star • 09°♊47′", "Magnitude 0.85 | Nature: Mars", "Orb: 1.5° • Geodetic: ~69.8°E (South Asia corridor)", "Watcher of the East; commercial honor, eloquence and unshakeable integrity under pressure."),
        EncyclopediaEntry("Antares (α Scorpii)", "Royal Star • 09°♐46′", "Magnitude 0.96 | Nature: Mars/Jupiter", "Orb: 1.5° • Geodetic: ~110.2°W (Rocky Mountains)", "Watcher of the West; fierce strategic courage, intensity and obsessive clarity."),
        EncyclopediaEntry("Fomalhaut (α Piscis Austrini)", "Royal Star • 03°♓52′", "Magnitude 1.16 | Nature: Venus/Mercury", "Orb: 1.5° • Geodetic: ~26.1°W (Mid-Atlantic)", "Watcher of the South; poetic idealism, mystical charisma and lofty altruistic fame."),
        EncyclopediaEntry("Spica (α Virginis)", "Behenian • 23°♎50′", "Magnitude 0.97 | Nature: Venus/Mars", "Orb: 1.8° • Geodetic: ~156.2°W (Hawaii longitude)", "Most fortunate protective star for artists, scholars, diplomacy and graceful honors."),
        EncyclopediaEntry("Sirius (α Canis Majoris)", "Brightest • 14°♋05′", "Magnitude -1.46 | Nature: Jupiter/Mars", "Orb: 2.0° • Geodetic: ~104.1°E (SE Asia)", "Sacred Egyptian Sothis star of extraordinary brilliance, devotion and cultural renown."),
        EncyclopediaEntry("Pleiades / Alcyone (η Tauri)", "Cluster • 00°♊00′", "Magnitude 2.87 | Nature: Moon/Mars", "Orb: 1.0° • Geodetic: ~60.0°E", "High mystical sensitivity, visionary grief-to-grace alchemy and maritime navigation lore."),
        EncyclopediaEntry("Algol (β Persei)", "Behenian • 26°♉10′", "Magnitude 2.12 | Nature: Saturn/Jupiter", "Orb: 1.2° • Geodetic: ~56.2°E", "Head of Medusa; raw protective ferocity and focused mastery when channeled constructively.")
    )

    private fun lunarMansionRows(): List<EncyclopediaEntry> = listOf(
        EncyclopediaEntry("1. Al-Sharatain (0°♈00′–12°♈51′)", "Aries • Initiation", "Ruler: Ketu/Mars | Speed: Swift", "Travel & Bold Starts", "Auspicious for courageous departures, medical healing, athletic starts and swift messengers."),
        EncyclopediaEntry("4. Al-Dabaran (8°♉34′–21°♉25′)", "Taurus • Fertility", "Ruler: Moon/Aldebaran | Steady", "Real Estate & Wealth", "Promotes building permanent estates, planting gardens, vows and tangible craftsmanship."),
        EncyclopediaEntry("7. Al-Dhira (25°♊42′–8°♋34′)", "Gemini/Cancer • Friendship", "Ruler: Jupiter | Benevolent", "Commerce & Hospitality", "Highly fortunate for profitable trade, safe sea/air voyages and warm reconciliations."),
        EncyclopediaEntry("10. Al-Jabhah (25°♌42′–8°♍34′)", "Leo/Virgo • Crown", "Ruler: Sun/Ketu | Royal", "Authority & Unions", "Strengthens public leadership, artistic buildings and enduring relational loyalty."),
        EncyclopediaEntry("14. Al-Simak (21°♎25′–4°♏17′)", "Libra/Scorpio • Spica", "Ruler: Mars/Venus | Diplomatic", "Art & Diplomacy", "Ideal for romantic engagements, music festivals, diplomacy and serene sea journeys."),
        EncyclopediaEntry("19. Al-Shaulah (25°♐42′–8°♑34′)", "Sagittarius/Capricorn • Sting", "Ruler: Ketu/Saturn | Pioneering", "Exploration & Focus", "Favors rugged expeditions, deep research, strategic retreats and dismantling stale structures."),
        EncyclopediaEntry("22. Sa'd al-Dhabih (4°♒17′–17°♒08′)", "Aquarius • Escape", "Ruler: Saturn | Liberating", "Migration & Remedies", "Supports relocating swiftly out of stagnant situations and initiating restorative health cures."),
        EncyclopediaEntry("28. Batn al-Hut (17°♓08′–0°♈00′)", "Pisces • Fish's Belly", "Ruler: Mercury/Jupiter | Closing", "Weddings & Sanctuary", "Harmonious closing mansion for marriage celebrations, coastal travel and spiritual vows.")
    )

    private fun harmonicRatioRows(): List<EncyclopediaEntry> = listOf(
        EncyclopediaEntry("H1 — Radix (360°)", "Foundation", "Conj: 0° | Opp: 180°", "Conscious Self", "Literal lived baseline horoscope before micro-subdivision."),
        EncyclopediaEntry("H4 — Hard Drive (90°)", "Matter & Effort", "Divisor 4 • Tension -> Grit", "Real-world Execution", "Exposes squares/oppositions as focused horsepower that refuses complacency."),
        EncyclopediaEntry("H5 — Quintile (72°)", "Artistic Genius", "Divisor 5 • Golden Ratio φ", "Style & Invention", "Distinctive personal signature, visual proportions, playfulness & creative architecture."),
        EncyclopediaEntry("H7 — Septile (51.43°)", "Inspiration & Destiny", "Divisor 7 • Transcendent", "Symbolic Resonance", "Fated encounters, musical intuition, mystical poetry & surreal synchronicity."),
        EncyclopediaEntry("H9 — Navamsa (40°)", "Joy & Wholeness", "Divisor 9 • Vedic Root", "Fulfillment & Marriage", "Measures inner peace, spiritual maturity, compatibility and lasting joy."),
        EncyclopediaEntry("H12 — Dodecatemoria (30°)", "Lineage & Craft", "Divisor 12 • Zodiac Mirror", "Micro-Nuance", "Every sign divided into twelve micro-signs revealing ancestral heritage."),
        EncyclopediaEntry("H24 — Midnight Joy (15°)", "Subtle Ecstasy", "Divisor 24 • Hour Arc", "Flow State", "Reveals peak aesthetic delight and unconscious genius in music or design.")
    )

    private fun geodeticGridRows(): List<EncyclopediaEntry> = listOf(
        EncyclopediaEntry("0° Aries (0°E) — London / Greenwich", "Prime Meridian", "Geodetic MC: 0°♈ | Geodetic ASC: ~0°♋", "Earth Baseline", "Global Geodetic reference point; all tropical world longitudes begin counting eastward here."),
        EncyclopediaEntry("2°21′E — Paris, France", "Geodetic 2° Aries", "Geodetic MC: 2°♈21′ | Libra Opposite 2°♎", "Cultural Initiation", "Fiery cardinal civic visibility; pioneering art movements and revolutionary leadership."),
        EncyclopediaEntry("135°46′E — Kyoto, Japan", "Geodetic 15° Leo", "Geodetic MC: 15°♌46′ | Sun/Regulus Zone", "Artisan Heritage", "Aligned with royal Leo fixed craftsmanship, imperial gardens and timeless form."),
        EncyclopediaEntry("74°00′W (286°E) — New York, USA", "Geodetic 16° Capricorn", "Geodetic MC: 16°♑00′ | Cancer Horizon", "Civic Architecture", "Global financial skyscrapers, Capricorn institution-building and tireless commerce."),
        EncyclopediaEntry("122°25′W (237°35′E) — San Francisco", "Geodetic 27° Scorpio", "Geodetic MC: 27°♏35′ | Deep Reinvention", "Disruptive Frontier", "Alchemical tech reinvention, bohemian undergrounds and seismic creative leaps."),
        EncyclopediaEntry("151°12′E — Sydney, Australia", "Geodetic 1° Virgo", "Geodetic MC: 1°♍12′ | Harbor Craft", "Refined Coastal Order", "Precision architecture meeting vast southern waters and sunny athletic clarity.")
    )
}
