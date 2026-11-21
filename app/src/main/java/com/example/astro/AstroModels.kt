package com.example.astro

enum class PlanetType(
    val displayName: String,
    val symbol: String,
    val colorHex: Long,
    val keywords: String,
    val defaultRightAscensionDeg: Double
) {
    SUN("Sun", "☉", 0xFFFFD700, "Vitality, Confidence, Recognition, Life Purpose", 45.0),
    MOON("Moon", "☽", 0xFFD1D5DB, "Emotional Roots, Home, Family, Intuition", 120.0),
    MERCURY("Mercury", "☿", 0xFF60A5FA, "Communication, Intellect, Networking, Writing", 75.0),
    VENUS("Venus", "♀", 0xFFF472B6, "Love, Romance, Beauty, Artistic Harmony, Pleasure", 15.0),
    MARS("Mars", "♂", 0xFFEF4444, "Ambition, Physical Energy, Passion, Courage", 165.0),
    JUPITER("Jupiter", "♃", 0xFFA855F7, "Abundance, Good Fortune, Expansion, Wisdom", 210.0),
    SATURN("Saturn", "♄", 0xFF6366F1, "Discipline, Career Structure, Mastery, Maturity", 285.0),
    URANUS("Uranus", "♅", 0xFF14B8A6, "Innovation, Radical Freedom, Breakthroughs, Originality", 330.0),
    NEPTUNE("Neptune", "♆", 0xFF06B6D4, "Spiritual Awakening, Mysticism, Music, Visionary Art", 95.0),
    PLUTO("Pluto", "♇", 0xFF9333EA, "Transformation, Rebirth, Personal Power, Depth", 255.0)
}

enum class AngleType(val code: String, val displayName: String, val meaning: String) {
    MC("MC", "Midheaven", "Career, Public Standing, Fame, Ambition"),
    IC("IC", "Imum Coeli", "Home Sanctuary, Roots, Inner Peace, Family"),
    AC("AC", "Ascendant", "Identity, Vitality, Self-Expression, First Impressions"),
    DC("DC", "Descendant", "Relationships, Partnerships, Love, Attracting Others")
}

data class AstroLine(
    val planet: PlanetType,
    val angle: AngleType,
    val longitudeAtEquator: Double,
    val description: String
) {
    val id: String get() = "${planet.name}_${angle.code}"
    val label: String get() = "${planet.symbol} ${planet.displayName} ${angle.code}"
}

data class ProximityInfluence(
    val line: AstroLine,
    val distanceKm: Double,
    val orbRating: String, // "Exact (0-200 km)", "Strong (200-500 km)", "Moderate (500-800 km)"
    val influenceDescription: String
)

enum class SettlementTier(val displayName: String) {
    MAJOR_CITY("Major City"),
    SMALL_TOWN("Small Town"),
    SUBURB("Suburb")
}

data class CityLocation(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val environmentType: String, // "Shores", "Mountains", "Markets", "Valleys", "Caves", "Kitchens"
    val description: String,
    val tier: SettlementTier = SettlementTier.MAJOR_CITY,
    val metroArea: String? = null
)

data class LocationReading(
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val dominantLines: List<ProximityInfluence>,
    val careerScore: Int,
    val loveScore: Int,
    val relocationScore: Int,
    val travelScore: Int,
    val spiritualScore: Int,
    val overallResonanceScore: Int,
    val dominantTheme: String,
    val readingSummary: String,
    val opportunities: List<String>,
    val challenges: List<String>,
    val humanDesignAnalysis: String,
    val humanDesignScore: Int
)

enum class HumanDesignType(val displayName: String, val strategy: String, val signature: String, val notSelf: String) {
    GENERATOR("Generator", "To Respond", "Satisfaction", "Frustration"),
    MANIFESTING_GENERATOR("Manifesting Generator", "To Respond then Inform", "Satisfaction & Peace", "Frustration & Anger"),
    PROJECTOR("Projector", "Wait for Recognition & Invitation", "Success", "Bitterness"),
    MANIFESTOR("Manifestor", "To Inform Before Acting", "Peace", "Anger"),
    REFLECTOR("Reflector", "Wait a Lunar Cycle (28 Days)", "Surprise & Delight", "Disappointment")
}

enum class HumanDesignAuthority(val displayName: String, val decisionMethod: String) {
    EMOTIONAL("Emotional (Solar Plexus)", "Sleep on big decisions; no truth in the now; wait for the emotional wave to settle"),
    SACRAL("Sacral", "Instant guttural sounds (uh-huh for yes, un-unh for no); bodily response in the moment"),
    SPLENIC("Splenic", "Immediate instinctive intuition and body warning bell; subtle, only whispers once"),
    EGO("Ego / Heart", "What does your heart truly want? Do you have the willpower and energy to commit?"),
    SELF_PROJECTED("Self-Projected", "Talk through choices with a sounding board to hear what your own voice says"),
    ENVIRONMENTAL("Environmental / Mental", "Evaluate how different physical spaces feel; let the environment provide clarity"),
    LUNAR("Lunar", "Sample the location over a full 28-day Moon transit to experience all energies")
}

enum class HumanDesignEnvironment(val displayName: String, val idealSetting: String, val cityVibe: String) {
    CAVES("Caves", "Protected, secure spaces with controlled entry, cozy enclaves, private sanctuaries", "Historic quiet quarters, private courtyards, cozy lofts"),
    MARKETS("Markets", "Bustling commerce hubs, lively bazaars, continuous trade and diverse encounters", "Major financial centers, vibrant trade capitals, lively pedestrian districts"),
    KITCHENS("Kitchens", "Workshops, transformation labs, creative cooking/design spaces where raw ingredients turn into craft", "Makerspaces, artisan districts, tech hubs, culinary cities"),
    MOUNTAINS("Mountains", "High elevation, expansive vistas, crisp thin air, vantage points above the fray", "Alpine towns, hillside retreats, high plateaus, rooftop living"),
    VALLEYS("Valleys", "Sunken green topography, lush river basins, acoustic warmth, ground-level buzz", "River valley capitals, enclosed basin cities, lush garden towns"),
    SHORES("Shores", "Coastlines, beaches, ocean frontiers, lakefronts, dynamic boundary between land and water", "Harbor ports, coastal beach havens, island capitals, oceanfront promenades")
}

data class PlanetaryTransitEvent(
    val yearMonth: String,
    val dateLabel: String,
    val planet: PlanetType,
    val angle: AngleType,
    val resonanceIntensity: Int, // 0 - 100
    val phaseType: String, // "Peak Culmination", "Harmonic Sextile", "Retrograde Integration", "Conjunction Transit"
    val theme: String,
    val historicalOrFuture: String, // "Historical" or "Upcoming"
    val guidance: String
)

data class CrossingPoint(
    val latitude: Double,
    val longitude: Double,
    val line1: AstroLine,
    val line2: AstroLine,
    val crossingName: String,
    val intensity: Float, // 0.0 - 1.0
    val primaryCategory: String // "Career", "Love", "Sanctuary", "Travel", "Spiritual"
)

enum class HeatmapGoal(val label: String, val description: String, val colorHex: Long) {
    ALL_CROSSINGS("All Crossings", "Overall planetary focal points", 0xFFFFD700),
    CAREER("Career & Fame", "Sun & Jupiter Midheaven intersections", 0xFFF59E0B),
    LOVE("Love & Union", "Venus & Moon Descendant intersections", 0xFFF472B6),
    SANCTUARY("Home Sanctuary", "Moon & Jupiter Imum Coeli intersections", 0xFF60A5FA),
    SPIRITUAL("Spiritual Growth", "Neptune & Pluto Ascendant intersections", 0xFFA855F7)
}

data class HistoricalPlanetaryLine(
    val eraLabel: String,
    val yearRange: String,
    val planet: PlanetType,
    val angle: AngleType,
    val orbKmAtLocation: Double,
    val intensity: Int,
    val headline: String,
    val storySummary: String
)

data class BirthChartLocationInfluence(
    val title: String,
    val natalReference: String,
    val locationalLine: String,
    val isPositive: Boolean,
    val impactScore: Int,
    val explanation: String
)

data class DetailedLocationProfile(
    val reading: LocationReading,
    val cityInfo: CityLocation?,
    val chart: CalculatedBirthChart,
    val historicalPlanetaryLines: List<HistoricalPlanetaryLine>,
    val positiveInfluences: List<BirthChartLocationInfluence>,
    val negativeInfluences: List<BirthChartLocationInfluence>,
    val brunchVerdict: String
)
