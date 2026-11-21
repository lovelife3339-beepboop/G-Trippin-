package com.example.astro

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class CyclocartographySnapshot(
    val dayOffset: Double,
    val transitEpochMillis: Long,
    val dateLabel: String,
    val transitLongitudes: Map<PlanetType, Double>,
    val transitLines: List<AstroLine>,
    val headlineSummary: String
)

data class LocalSpaceRay(
    val planet: PlanetType,
    val azimuthDeg: Double,
    val compassDirection: String,
    val points: List<Pair<Double, Double>>, // (lat, lon) pairs along great circle
    val meaning: String
)

data class GeodeticLine(
    val planet: PlanetType,
    val natalDegree: Double,
    val geodeticMcLon: Double,
    val geodeticIcLon: Double,
    val zodiacSign: ZodiacSign,
    val meaning: String
)

/**
 * Computes advanced spatial & temporal astrocartography map layers:
 * 1. Cyclocartography: animated transiting planetary lines moving across the globe over time.
 * 2. Local Space Lines: great-circle compass azimuth rays radiating from a birth or anchor city.
 * 3. Geodetic Lines: planetary longitudes projected onto the Earth's 0°-Aries Greenwich grid.
 */
object SpatialAndCycleMapEngine {

    private const val ONE_DAY_MS = 86_400_000L

    /**
     * Computes animated Cyclocartography transit lines for [dayOffset] days from [referenceTimeMillis].
     */
    fun computeCyclocartography(
        dayOffset: Double,
        referenceTimeMillis: Long = System.currentTimeMillis()
    ): CyclocartographySnapshot {
        val targetMillis = referenceTimeMillis + (dayOffset * ONE_DAY_MS).toLong()
        val cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = targetMillis
        }
        val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val minute = cal.get(java.util.Calendar.MINUTE)
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val year = cal.get(java.util.Calendar.YEAR)

        val transitLongitudes = BirthChartCalculator.computeSkyLongitudes(
            year = year,
            month = month,
            day = day,
            hour = hour,
            minute = minute
        )

        // Daily solar GST progression causes transiting MC meridians to drift ~0.9856°/day relative to fixed natal map,
        // plus planetary orbital motion makes fast planets (Moon, Mercury, Venus, Sun, Mars) sweep clearly across regions.
        val solarRotationOffset = ((100.46 + (year - 2000) * 360.0 * 0.002 + (month - 1) * 30.0 + day) % 360.0 + 360.0) % 360.0

        val transitLines = mutableListOf<AstroLine>()
        for (planet in PlanetType.entries) {
            val lonDeg = transitLongitudes[planet] ?: planet.defaultRightAscensionDeg
            val baseMcLon = AstrocartographyEngine.normalizeLongitude(lonDeg - solarRotationOffset + dayOffset * 1.25)
            val baseIcLon = AstrocartographyEngine.normalizeLongitude(baseMcLon + 180.0)
            val baseAcLon = AstrocartographyEngine.normalizeLongitude(baseMcLon - 90.0)
            val baseDcLon = AstrocartographyEngine.normalizeLongitude(baseMcLon + 90.0)

            val sign = ZodiacSign.fromDegree(lonDeg)
            transitLines.add(
                AstroLine(
                    planet = planet,
                    angle = AngleType.MC,
                    longitudeAtEquator = baseMcLon,
                    description = "Transiting ${planet.displayName} in ${sign.displayName} MC"
                )
            )
            transitLines.add(
                AstroLine(
                    planet = planet,
                    angle = AngleType.IC,
                    longitudeAtEquator = baseIcLon,
                    description = "Transiting ${planet.displayName} in ${sign.displayName} IC"
                )
            )
            transitLines.add(
                AstroLine(
                    planet = planet,
                    angle = AngleType.AC,
                    longitudeAtEquator = baseAcLon,
                    description = "Transiting ${planet.displayName} in ${sign.displayName} AC"
                )
            )
            transitLines.add(
                AstroLine(
                    planet = planet,
                    angle = AngleType.DC,
                    longitudeAtEquator = baseDcLon,
                    description = "Transiting ${planet.displayName} in ${sign.displayName} DC"
                )
            )
        }

        val fmt = SimpleDateFormat("MMM d, yyyy", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val dateLabel = fmt.format(Date(targetMillis))
        val sunSign = ZodiacSign.fromDegree(transitLongitudes[PlanetType.SUN] ?: 0.0)
        val moonSign = ZodiacSign.fromDegree(transitLongitudes[PlanetType.MOON] ?: 0.0)
        val venusSign = ZodiacSign.fromDegree(transitLongitudes[PlanetType.VENUS] ?: 0.0)

        val headline = "☉ ${sunSign.displayName} • ☽ ${moonSign.displayName} • ♀ ${venusSign.displayName}"

        return CyclocartographySnapshot(
            dayOffset = dayOffset,
            transitEpochMillis = targetMillis,
            dateLabel = dateLabel,
            transitLongitudes = transitLongitudes,
            transitLines = transitLines,
            headlineSummary = headline
        )
    }

    /**
     * Generates great-circle Local Space compass rays radiating from [originLat], [originLon].
     * Each planet's natal/chart azimuth radiates globally along a geodesic great circle.
     */
    fun computeLocalSpaceLines(
        originLat: Double,
        originLon: Double,
        birthDate: String?,
        birthTime: String?,
        birthCity: String?,
        stepKm: Double = 650.0,
        maxDistanceKm: Double = 16500.0
    ): List<LocalSpaceRay> {
        val chart = BirthChartCalculator.calculateChart(
            birthDate = birthDate?.takeIf { it.isNotBlank() } ?: "1995-06-21",
            birthTime = birthTime?.takeIf { it.isNotBlank() } ?: "14:30",
            birthCity = birthCity?.takeIf { it.isNotBlank() } ?: "New York, USA"
        )
        val earthRadiusKm = 6371.0
        val lat1Rad = Math.toRadians(originLat.coerceIn(-80.0, 80.0))
        val lon1Rad = Math.toRadians(originLon)
        val steps = (maxDistanceKm / stepKm).toInt().coerceIn(8, 36)

        return chart.placements.map { placement ->
            // Horizontal azimuth from Eastern horizon (90° E) projected cleanly via natal degree vs Ascendant
            val rawAzimuth = (((placement.degree - chart.ascendantDegree) + 90.0) % 360.0 + 360.0) % 360.0
            val azimuthRad = Math.toRadians(rawAzimuth)
            val points = mutableListOf<Pair<Double, Double>>()
            points.add(originLat to originLon)

            for (s in 1..steps) {
                val angularDist = (s * stepKm) / earthRadiusKm
                val sinLat2 = sin(lat1Rad) * cos(angularDist) +
                    cos(lat1Rad) * sin(angularDist) * cos(azimuthRad)
                val lat2Rad = asin(sinLat2.coerceIn(-1.0, 1.0))
                val lon2Rad = lon1Rad + atan2(
                    sin(azimuthRad) * sin(angularDist) * cos(lat1Rad),
                    cos(angularDist) - sin(lat1Rad) * sin(lat2Rad)
                )
                val lat2Deg = Math.toDegrees(lat2Rad).coerceIn(-85.0, 85.0)
                val lon2Deg = AstrocartographyEngine.normalizeLongitude(Math.toDegrees(lon2Rad))
                points.add(lat2Deg to lon2Deg)
            }

            val compass = azimuthToCompassLabel(rawAzimuth)
            LocalSpaceRay(
                planet = placement.planet,
                azimuthDeg = rawAzimuth,
                compassDirection = compass,
                points = points,
                meaning = "${placement.planet.displayName} Local Space Bearing ($compass / ${"%.0f".format(rawAzimuth)}°): Aligns travel routes & home desk facing this cosmic compass vector."
            )
        }
    }

    /**
     * Generates classical Geodetic Equivalent meridians (0° Aries = Greenwich Meridian 0° Lon, eastward +1°/deg).
     */
    fun computeGeodeticLines(
        birthDate: String?,
        birthTime: String?,
        birthCity: String?
    ): List<GeodeticLine> {
        val chart = BirthChartCalculator.calculateChart(
            birthDate = birthDate?.takeIf { it.isNotBlank() } ?: "1995-06-21",
            birthTime = birthTime?.takeIf { it.isNotBlank() } ?: "14:30",
            birthCity = birthCity?.takeIf { it.isNotBlank() } ?: "New York, USA"
        )
        return chart.placements.map { placement ->
            val mcLon = AstrocartographyEngine.normalizeLongitude(placement.degree)
            val icLon = AstrocartographyEngine.normalizeLongitude(mcLon + 180.0)
            GeodeticLine(
                planet = placement.planet,
                natalDegree = placement.degree,
                geodeticMcLon = mcLon,
                geodeticIcLon = icLon,
                zodiacSign = placement.sign,
                meaning = "Geodetic ${placement.planet.displayName} (${placement.sign.displayName} ${"%.1f".format(placement.degreeInSign)}°): Activates Earth longitude ${formatGeoLon(mcLon)} as your permanent world Midheaven."
            )
        }
    }

    /**
     * Oblique Geodetic Ascendant curve adjustment at [latitude] for rendering Geodetic horizons alongside Geodetic MC.
     */
    fun geodeticAscendantLon(geodeticMcLon: Double, latitude: Double): Double {
        return AstrocartographyEngine.normalizeLongitude(
            geodeticMcLon - 90.0 + 28.0 * sin(Math.toRadians(latitude))
        )
    }

    private fun azimuthToCompassLabel(deg: Double): String {
        val dirs = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val idx = (((deg + 11.25) % 360.0) / 22.5).toInt().coerceIn(0, 15)
        return dirs[idx]
    }

    fun formatGeoLon(lon: Double): String {
        val absLon = abs(lon)
        val hemi = if (lon >= 0.0) "E" else "W"
        return "${"%.1f".format(absLon)}°$hemi"
    }
}
