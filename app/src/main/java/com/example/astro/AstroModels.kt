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
    EMOTIONAL("Emotional (Solar Plexus)", "Sleep on big decisions across good and low moods—never decide purely in the moment"),
    SACRAL("Sacral", "Trust your immediate gut reaction ('uh-huh' for yes, 'nope' for no) right in the moment"),
    SPLENIC("Splenic", "Trust your quiet first-second body instinct about what feels safe and right"),
    EGO("Ego / Heart", "Check what your heart genuinely wants and whether you truly have the drive to commit"),
    SELF_PROJECTED("Self-Projected", "Talk choices out loud with a friend to hear the excitement or hesitation in your own voice"),
    ENVIRONMENTAL("Environmental / Mental", "Notice how different rooms and spaces make your mind feel before choosing"),
    LUNAR("Lunar", "Give big life choices about a month (28 days) to feel them out from every angle")
}

enum class HumanDesignEnvironment(val displayName: String, val idealSetting: String, val cityVibe: String) {
    CAVES("Caves", "Cozy, tucked-away spots with your back protected and fewer distractions", "Quiet historic alleys, private courtyards, cozy nooks"),
    MARKETS("Markets", "Lively, social hubs full of variety, shops, and interesting people", "Bustling downtown districts, vibrant markets, walkable plazas"),
    KITCHENS("Kitchens", "Hands-on creative spaces where ideas and projects come to life", "Artisan studios, lively food halls, creative hubs"),
    MOUNTAINS("Mountains", "High-up spots with fresh air and wide open views above the noise", "Hillside towns, rooftop terraces, high-elevation retreats"),
    VALLEYS("Valleys", "Lush, grounded neighborhoods down in the heart of everyday life", "Tree-lined river towns, garden neighborhoods, warm plazas"),
    SHORES("Shores", "Spots near water—beaches, rivers, lakes, and breezy coastlines", "Coastal boardwalks, harbor towns, island escapes")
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

data class CitySideTake(
    val cityName: String,
    val reading: LocationReading,
    val topLineLabel: String,
    val cityVibeLine: String,
    val liftSummary: String,
    val gritSummary: String,
    val bestForLabel: String
)

data class CityComparisonBreakdown(
    val cityA: CitySideTake,
    val cityB: CitySideTake,
    val realDealHeadline: String,
    val bottomLineVerdict: String
)

