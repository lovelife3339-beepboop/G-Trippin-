package com.example.astro

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * Pre-Natal Epoch & Syzygy Ante Nativitatem result.
 */
data class PreNatalEpochSnapshot(
    val title: String,
    val subtitle: String,
    val epochDateLabel: String,
    val sunSign: ZodiacSign,
    val moonSign: ZodiacSign,
    val ascendantSign: ZodiacSign,
    val lunationDegree: Double,
    val placementsSummary: List<String>,
    val interpretation: String
)

data class PreNatalReport(
    val syzygy: PreNatalEpochSnapshot,
    val conceptionEpoch: PreNatalEpochSnapshot,
    val synthesisOverview: String
)

/**
 * Harmonic Transform (Hn) and Solar Arc Direction entry.
 */
data class HarmonicPlacement(
    val planet: PlanetType,
    val natalDegree: Double,
    val harmonicDegree: Double,
    val harmonicSign: ZodiacSign,
    val harmonicDegreeInSign: Double,
    val solarArcDegree: Double,
    val solarArcSign: ZodiacSign
)

data class HarmonicAspect(
    val planet1: PlanetType,
    val planet2: PlanetType,
    val aspect: ChartAspect,
    val orbDeg: Double
)

data class HarmonicChartResult(
    val harmonicNumber: Int,
    val harmonicName: String,
    val harmonicFocus: String,
    val solarArcAge: Double,
    val solarArcOffsetDeg: Double,
    val placements: List<HarmonicPlacement>,
    val aspects: List<HarmonicAspect>,
    val interpretation: String
)

/**
 * Primary Direction hit computed with the Naibod Rate (0.985647° / year).
 */
data class PrimaryDirectionHit(
    val promittor: PlanetType,
    val significatorLabel: String,
    val motion: String, // "Direct" or "Converse"
    val aspectName: String,
    val arcDegrees: Double,
    val exactAgeYears: Double,
    val exactYear: Int,
    val isActiveWindow: Boolean,
    val interpretation: String
)

/**
 * Custom Asteroid / Minor Body definitions & return calculator.
 */
enum class CustomAsteroid(
    val displayName: String,
    val symbol: String,
    val category: String,
    val orbitalPeriodYears: Double,
    val epoch2000LonDeg: Double,
    val dailyMotionDeg: Double,
    val archetype: String
) {
    CHIRON("Chiron", "⚷", "Centaur Healer", 50.76, 252.4, 0.01942, "The Wounded Healer: transforming core vulnerability into mentorship"),
    CERES("Ceres", "⚳", "Dwarf Planet", 4.60, 148.2, 0.2141, "Nurturing, abundance cycles, earth harvests & caregiving rhythm"),
    PALLAS("Pallas Athena", "⚴", "Main Belt", 4.62, 118.6, 0.2134, "Pattern recognition, creative strategy, justice & intuitive intelligence"),
    JUNO("Juno", "⚵", "Main Belt", 4.36, 196.1, 0.2260, "Sacred partnership vows, equality, loyalty & power dynamics"),
    VESTA("Vesta", "⚶", "Main Belt", 3.63, 74.5, 0.2715, "Inner devotion, sacred creative flame, focus & sanctuary"),
    PSYCHE("Psyche", "Ψ", "Metal-Core Asteroid", 4.99, 312.8, 0.1975, "Soul intimacy, emotional sensitivity, artistic refinement & psychic bond"),
    EROS("Eros", "♥", "Near-Earth Amor", 1.76, 28.4, 0.5600, "Erotic vitality, creative magnetism, ardent desire & obsession"),
    LILITH("Black Moon Lilith", "⚸", "Lunar Apogee", 8.85, 267.3, 0.1114, "Untamed sovereignty, taboo truth, shadow liberation & fierce autonomy")
}

data class AsteroidReturnResult(
    val asteroid: CustomAsteroid,
    val natalDegree: Double,
    val natalSign: ZodiacSign,
    val natalHouse: Int,
    val previousReturnYear: Int,
    val nextReturnYear: Int,
    val nextReturnDateLabel: String,
    val yearsUntilNextReturn: Double,
    val halfReturnYear: Int,
    val interpretation: String
)

/**
 * Calculates obscure & classical astrological techniques:
 * - Pre-Natal Syzygy (Ante Nativitatem) & Trutine of Hermes Conception Epoch
 * - Harmonic Arc Transforms (H4, H5, H7, H9, H12, H16, H24, custom n) & Solar Arc Directions
 * - Primary Directions (Naibod rate 0.985647°/year) Direct & Converse
 * - Custom Asteroid & Lunar Apogee Returns (Chiron, Ceres, Pallas, Juno, Vesta, Psyche, Eros, Lilith)
 */
object ObscureChartsEngine {

    private const val ONE_DAY_MS = 86_400_000L
    private const val NAIBOD_RATE_DEG_PER_YEAR = 0.985647

    fun calculatePreNatalReport(
        birthDate: String,
        birthTime: String,
        birthCity: String
    ): PreNatalReport {
        val (lat, lon) = BirthChartCalculator.resolveCoordinates(birthCity)
        val (birthCal, _) = BirthChartCalculator.toUtcCalendar(birthDate, birthTime, birthCity, lat, lon)
        val birthMillis = birthCal.timeInMillis
        val utcFmt = SimpleDateFormat("MMM d, yyyy • HH:mm 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        // 1. Solve Pre-Natal Syzygy (most recent New Moon 0° or Full Moon 180° before birth)
        var bestSyzygyMillis = birthMillis - 7 * ONE_DAY_MS
        var bestSyzygyType = "New Moon Syzygy"
        var bestDiff = Double.MAX_VALUE

        for (stepHours in 6..(16 * 24) step 3) {
            val candidateMillis = birthMillis - stepHours * 3_600_000L
            val sky = BirthChartCalculator.computeSkyLongitudesAt(candidateMillis)
            val sun = sky[PlanetType.SUN] ?: 0.0
            val moon = sky[PlanetType.MOON] ?: 0.0
            val elongation = ((moon - sun) % 360.0 + 360.0) % 360.0
            val newMoonDist = minOf(elongation, 360.0 - elongation)
            val fullMoonDist = abs(elongation - 180.0)
            val d = minOf(newMoonDist, fullMoonDist)
            if (d < bestDiff) {
                bestDiff = d
                bestSyzygyMillis = candidateMillis
                bestSyzygyType = if (newMoonDist <= fullMoonDist) {
                    "Pre-Natal New Moon (Conjunctio)"
                } else {
                    "Pre-Natal Full Moon (Praeventio)"
                }
            }
        }

        val syzygySky = BirthChartCalculator.computeSkyLongitudesAt(bestSyzygyMillis)
        val syzygySun = syzygySky[PlanetType.SUN] ?: 0.0
        val syzygyMoon = syzygySky[PlanetType.MOON] ?: 0.0
        val syzygyAsc = computeAscendantAt(bestSyzygyMillis, lat, lon)

        val syzygySnapshot = PreNatalEpochSnapshot(
            title = "Syzygy Ante Nativitatem",
            subtitle = bestSyzygyType,
            epochDateLabel = utcFmt.format(Date(bestSyzygyMillis)),
            sunSign = ZodiacSign.fromDegree(syzygySun),
            moonSign = ZodiacSign.fromDegree(syzygyMoon),
            ascendantSign = ZodiacSign.fromDegree(syzygyAsc),
            lunationDegree = syzygyMoon,
            placementsSummary = listOf(
                "Pre-Natal Moon Spot: ${ZodiacSign.fromDegree(syzygyMoon).displayName} ${"%.1f".format(syzygyMoon % 30.0)}°",
                "Backstory Rising Sign: ${ZodiacSign.fromDegree(syzygyAsc).displayName}",
                "Venus: ${ZodiacSign.fromDegree(syzygySky[PlanetType.VENUS] ?: 0.0).displayName}",
                "Saturn: ${ZodiacSign.fromDegree(syzygySky[PlanetType.SATURN] ?: 0.0).displayName}"
            ),
            interpretation = "The last big Moon phase before you were born happened at ${"%.1f".format(syzygyMoon % 30.0)}° ${ZodiacSign.fromDegree(syzygyMoon).displayName}, shaping the quiet emotional mood you grew up with. Places with strong ${ZodiacSign.fromDegree(syzygyAsc).displayName} vibes often feel instantly familiar."
        )

        // 2. Solve Trutine of Hermes Conception Epoch (~273 days prior to birth when prenatal Moon resonates with natal Ascendant/Descendant axis)
        val approxConception = birthMillis - (273L * ONE_DAY_MS)
        val natalChart = BirthChartCalculator.calculateChart(birthDate, birthTime, birthCity)
        var bestEpochMillis = approxConception
        var bestTrutineErr = Double.MAX_VALUE
        for (dayOffset in -10..10) {
            val candMillis = approxConception + dayOffset * ONE_DAY_MS
            val candSky = BirthChartCalculator.computeSkyLongitudesAt(candMillis)
            val candMoon = candSky[PlanetType.MOON] ?: 0.0
            val errAsc = angularDistDeg(candMoon, natalChart.ascendantDegree)
            val errDesc = angularDistDeg(candMoon, (natalChart.ascendantDegree + 180.0) % 360.0)
            val err = minOf(errAsc, errDesc)
            if (err < bestTrutineErr) {
                bestTrutineErr = err
                bestEpochMillis = candMillis
            }
        }
        val epochSky = BirthChartCalculator.computeSkyLongitudesAt(bestEpochMillis)
        val epochSun = epochSky[PlanetType.SUN] ?: 0.0
        val epochMoon = epochSky[PlanetType.MOON] ?: 0.0
        val epochAsc = computeAscendantAt(bestEpochMillis, lat, lon)

        val conceptionSnapshot = PreNatalEpochSnapshot(
            title = "9-Month Backstory Snapshot",
            subtitle = "Starting Point (~273 Days Before Birth)",
            epochDateLabel = utcFmt.format(Date(bestEpochMillis)),
            sunSign = ZodiacSign.fromDegree(epochSun),
            moonSign = ZodiacSign.fromDegree(epochMoon),
            ascendantSign = ZodiacSign.fromDegree(epochAsc),
            lunationDegree = epochMoon,
            placementsSummary = listOf(
                "Early Sun: ${ZodiacSign.fromDegree(epochSun).displayName} ${"%.1f".format(epochSun % 30.0)}°",
                "Early Moon: ${ZodiacSign.fromDegree(epochMoon).displayName} ${"%.1f".format(epochMoon % 30.0)}°",
                "Early Rising: ${ZodiacSign.fromDegree(epochAsc).displayName}",
                "Jupiter: ${ZodiacSign.fromDegree(epochSky[PlanetType.JUPITER] ?: 0.0).displayName}"
            ),
            interpretation = "About nine months before birth, the Moon was in ${ZodiacSign.fromDegree(epochMoon).displayName}, setting up your ${natalChart.risingSign.displayName} Rising vibe. Cities with ${ZodiacSign.fromDegree(epochSun).displayName} energy can help you recharge and feel grounded."
        )

        return PreNatalReport(
            syzygy = syzygySnapshot,
            conceptionEpoch = conceptionSnapshot,
            synthesisOverview = "Together, your ${syzygySnapshot.moonSign.displayName} pre-birth Moon and ${conceptionSnapshot.sunSign.displayName} early-chapter Sun point to the kinds of places that feel comforting before you even know why."
        )
    }

    fun calculateHarmonicChart(
        chart: CalculatedBirthChart,
        harmonicNumber: Int,
        solarArcAge: Double = 28.0
    ): HarmonicChartResult {
        val h = harmonicNumber.coerceIn(1, 36)
        val arcDeg = (solarArcAge.coerceAtLeast(0.0) * NAIBOD_RATE_DEG_PER_YEAR) % 360.0

        val harmonicPlacements = chart.placements.map { p ->
            val hDeg = ((p.degree * h) % 360.0 + 360.0) % 360.0
            val saDeg = ((p.degree + arcDeg) % 360.0 + 360.0) % 360.0
            HarmonicPlacement(
                planet = p.planet,
                natalDegree = p.degree,
                harmonicDegree = hDeg,
                harmonicSign = ZodiacSign.fromDegree(hDeg),
                harmonicDegreeInSign = hDeg % 30.0,
                solarArcDegree = saDeg,
                solarArcSign = ZodiacSign.fromDegree(saDeg)
            )
        }

        val harmonicAspects = mutableListOf<HarmonicAspect>()
        for (i in 0 until harmonicPlacements.size) {
            for (j in i + 1 until harmonicPlacements.size) {
                val p1 = harmonicPlacements[i]
                val p2 = harmonicPlacements[j]
                val dist = angularDistDeg(p1.harmonicDegree, p2.harmonicDegree)
                for (asp in listOf(ChartAspect.CONJUNCTION, ChartAspect.TRINE, ChartAspect.SQUARE, ChartAspect.OPPOSITION)) {
                    val orb = abs(dist - asp.angleDeg)
                    if (orb <= 6.5) {
                        harmonicAspects.add(HarmonicAspect(p1.planet, p2.planet, asp, orb))
                        break
                    }
                }
            }
        }

        val (name, focus) = when (h) {
            4 -> "4th Harmonic (Quarters / Stress & Matter)" to "Manifestation, career breakthroughs under pressure, turning grit into concrete success."
            5 -> "5th Harmonic (Quintile / Genius)" to "Unique artistic style, stylistic inventiveness, pattern mastery & creative flair."
            7 -> "7th Harmonic (Septile / Mysticism)" to "Inspired intuition, spiritual destiny, poetic timing & surreal synchronicity."
            9 -> "9th Harmonic (Navamsa / Joy & Vocation)" to "Peace, fulfillment, deep relational happiness & spiritual maturation."
            12 -> "12th Harmonic (Dodecatemoria / Lineage)" to "Deep karmic nuance, hidden subconscious motifs & ancestral storytelling."
            16 -> "16th Harmonic (Micro-Quarter Awakening)" to "Hyper-sensitive threshold turns, sudden catalysts & bold course corrections."
            24 -> "24th Harmonic (Chandra / Mystic Craft)" to "Subtle aesthetic bliss, musical ear & refined sanctuary design."
            else -> "${h}th Harmonic Transform" to "Magnifies hidden $h-fold resonance triangles and conjunction clusters inside your natal wheel."
        }

        val sunH = harmonicPlacements.firstOrNull { it.planet == PlanetType.SUN }
        val venusH = harmonicPlacements.firstOrNull { it.planet == PlanetType.VENUS }
        val topConj = harmonicAspects.firstOrNull { it.aspect == ChartAspect.CONJUNCTION }

        val summary = buildString {
            append("Through this H$h lens, your Sun shifts into ${sunH?.harmonicSign?.displayName} and Venus shifts into ${venusH?.harmonicSign?.displayName}. ")
            if (topConj != null) {
                append("Your ${topConj.planet1.displayName} and ${topConj.planet2.displayName} team up closely here (${"%.1f".format(topConj.orbDeg)}° apart)—pointing to a natural talent that lights up in the right city. ")
            }
            append("Also, at age ${"%.1f".format(solarArcAge)}, your chart shifts forward by +${"%.1f".format(arcDeg)}° (putting your Sun in ${sunH?.solarArcSign?.displayName} vibes right now).")
        }

        return HarmonicChartResult(
            harmonicNumber = h,
            harmonicName = name,
            harmonicFocus = focus,
            solarArcAge = solarArcAge,
            solarArcOffsetDeg = arcDeg,
            placements = harmonicPlacements,
            aspects = harmonicAspects,
            interpretation = summary
        )
    }

    fun calculatePrimaryDirections(
        chart: CalculatedBirthChart,
        currentAge: Double = 28.0
    ): List<PrimaryDirectionHit> {
        val birthYear = chart.birthDate.split("-").firstOrNull()?.toIntOrNull() ?: 1995
        val hits = mutableListOf<PrimaryDirectionHit>()

        val significators = listOf(
            "Midheaven (MC)" to chart.midheavenDegree,
            "Ascendant (ASC)" to chart.ascendantDegree,
            "Natal Sun" to (chart.placements.firstOrNull { it.planet == PlanetType.SUN }?.degree ?: 0.0),
            "Natal Moon" to (chart.placements.firstOrNull { it.planet == PlanetType.MOON }?.degree ?: 0.0)
        )

        val aspectTargets = listOf(0.0 to "Conjunction", 60.0 to "Sextile", 90.0 to "Square", 120.0 to "Trine")

        for (placement in chart.placements) {
            if (placement.planet == PlanetType.NEPTUNE || placement.planet == PlanetType.PLUTO) continue
            for ((sigName, sigDeg) in significators) {
                for ((aspDeg, aspName) in aspectTargets) {
                    val targetLon = (sigDeg + aspDeg) % 360.0
                    val directArc = ((targetLon - placement.degree) % 360.0 + 360.0) % 360.0
                    val converseArc = ((placement.degree - targetLon) % 360.0 + 360.0) % 360.0

                    listOf("Direct" to directArc, "Converse" to converseArc).forEach { (motion, arc) ->
                        val age = arc / NAIBOD_RATE_DEG_PER_YEAR
                        if (age in 12.0..85.0 && arc in 8.0..84.0) {
                            val hitYear = birthYear + age.toInt()
                            val isActive = abs(age - currentAge) <= 2.5
                            hits.add(
                                PrimaryDirectionHit(
                                    promittor = placement.planet,
                                    significatorLabel = sigName,
                                    motion = motion,
                                    aspectName = aspName,
                                    arcDegrees = arc,
                                    exactAgeYears = age,
                                    exactYear = hitYear,
                                    isActiveWindow = isActive,
                                    interpretation = "At age ${"%.1f".format(age)} ($hitYear), your ${placement.planet.displayName} lines up cleanly ($aspName) with your $sigName—usually bringing a real milestone around ${placement.planet.keywords.substringBefore(",")}. ($motion angle shift: ${"%.2f".format(arc)}°)"
                                )
                            )
                        }
                    }
                }
            }
        }

        return hits
            .distinctBy { "${it.promittor.name}_${it.significatorLabel}_${it.motion}_${it.exactYear}" }
            .sortedBy { abs(it.exactAgeYears - currentAge) }
            .take(18)
    }

    fun calculateAllAsteroidReturns(
        chart: CalculatedBirthChart,
        referenceYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): List<AsteroidReturnResult> {
        val dateParts = chart.birthDate.split("-").mapNotNull { it.toIntOrNull() }
        val bYear = dateParts.getOrElse(0) { 1995 }
        val bMonth = dateParts.getOrElse(1) { 6 }
        val bDay = dateParts.getOrElse(2) { 21 }
        val totalDaysFromJ2000 = (bYear - 2000) * 365.25 + (bMonth - 1) * 30.4375 + bDay

        val birthCal = parseBirthCalendar(chart.birthDate, chart.birthTime)
        val birthDecimalYear = bYear + (birthCal.get(Calendar.DAY_OF_YEAR) / 365.25)

        return CustomAsteroid.entries.map { asteroid ->
            val rawLon = asteroid.epoch2000LonDeg + totalDaysFromJ2000 * asteroid.dailyMotionDeg
            val natalDeg = ((rawLon % 360.0) + 360.0) % 360.0
            val sign = ZodiacSign.fromDegree(natalDeg)
            val house = if (chart.houseCusps.size == 12) {
                BirthChartCalculator.houseForDegree(natalDeg, chart.houseCusps)
            } else 1

            val period = asteroid.orbitalPeriodYears
            var cycleIndex = 1
            while (birthDecimalYear + cycleIndex * period < referenceYear) {
                cycleIndex++
            }
            val nextReturnDecYear = birthDecimalYear + cycleIndex * period
            val prevReturnDecYear = birthDecimalYear + (cycleIndex - 1) * period
            val nextYear = nextReturnDecYear.toInt()
            val prevYear = prevReturnDecYear.toInt()
            val halfReturnYear = (nextReturnDecYear - period / 2.0).toInt()
            val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            val nextMonthIdx = (((nextReturnDecYear - nextYear) * 12.0).toInt()).coerceIn(0, 11)
            val nextLabel = "${monthNames[nextMonthIdx]} $nextYear"

            AsteroidReturnResult(
                asteroid = asteroid,
                natalDegree = natalDeg,
                natalSign = sign,
                natalHouse = house,
                previousReturnYear = prevYear,
                nextReturnYear = nextYear,
                nextReturnDateLabel = nextLabel,
                yearsUntilNextReturn = (nextReturnDecYear - referenceYear).coerceAtLeast(0.0),
                halfReturnYear = halfReturnYear,
                interpretation = "${asteroid.displayName} in ${sign.displayName} (Life Area #$house): ${asteroid.archetype}. Every ${"%.1f".format(period)} years it circles back—next reset is $nextLabel, bringing a fresh wave of ${sign.displayName} growth in this area of life."
            )
        }
    }

    private fun parseBirthCalendar(birthDate: String, birthTime: String): Calendar {
        return BirthChartCalculator.toUtcCalendar(birthDate, birthTime, "").first
    }

    private fun computeAscendantAt(timeMillis: Long, lat: Double, lon: Double): Double {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = timeMillis }
        return BirthChartCalculator.computeAnglesUtc(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            hour = cal.get(Calendar.HOUR_OF_DAY),
            minute = cal.get(Calendar.MINUTE),
            lat = lat,
            lon = lon
        ).first
    }

    private fun angularDistDeg(a: Double, b: Double): Double {
        var diff = abs(a - b) % 360.0
        if (diff > 180.0) diff = 360.0 - diff
        return diff
    }
}
