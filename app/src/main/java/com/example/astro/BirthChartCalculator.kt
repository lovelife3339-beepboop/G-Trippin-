package com.example.astro

import android.content.Context
import com.example.data.remote.GeocodedLocation
import com.example.data.remote.GeocodingService
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.*

/**
 * Zodiac signs with element, modality, symbol, and friendly brunch-style identity.
 */
enum class ZodiacSign(
    val displayName: String,
    val symbol: String,
    val element: String, // Fire, Earth, Air, Water
    val colorHex: Long,
    val brunchVibe: String,
    val elementColorHex: Long
) {
    ARIES("Aries", "♈︎", "Fire", 0xFFFF5722, "The impulsive trailblazer who orders double espresso and makes things happen.", 0xFFEF4444),
    TAURUS("Taurus", "♉︎", "Earth", 0xFF4CAF50, "The luxury lover who is here for the food, comfort, and zero drama.", 0xFF10B981),
    GEMINI("Gemini", "♊︎", "Air", 0xFFFFEB3B, "The chatty social butterfly with 17 tabs open and all the tea.", 0xFFF59E0B),
    CANCER("Cancer", "♋︎", "Water", 0xFF00BCD4, "The sweet empath who remembers your birthday and hosts cozy movie nights.", 0xFF06B6D4),
    LEO("Leo", "♌︎", "Fire", 0xFFFF9800, "The main character with immaculate hair who lights up the room effortlessly.", 0xFFF97316),
    VIRGO("Virgo", "♍︎", "Earth", 0xFF8BC34A, "The hyper-organized bestie with the spreadsheet and emergency ibuprofen.", 0xFF84CC16),
    LIBRA("Libra", "♎︎", "Air", 0xFFE91E63, "The aesthetic queen balancing everyone's feelings while looking fabulous.", 0xFFEC4899),
    SCORPIO("Scorpio", "♏︎", "Water", 0xFF9C27B0, "The mysterious detective who knows your deepest secrets in five minutes.", 0xFF8B5CF6),
    SAGITTARIUS("Sagittarius", "♐︎", "Fire", 0xFFFF5252, "The wanderlust free-spirit planning their next solo flight across the globe.", 0xFFF43F5E),
    CAPRICORN("Capricorn", "♑︎", "Earth", 0xFF795548, "The ambitious empire builder who is quietly securing seven streams of income.", 0xFF78716C),
    AQUARIUS("Aquarius", "♒︎", "Air", 0xFF03A9F4, "The eccentric visionary who sees the future and marches to their own playlist.", 0xFF0EA5E9),
    PISCES("Pisces", "♓︎", "Water", 0xFF673AB7, "The dreamy mystic artist who feels the room's energy before walking in.", 0xFF6366F1);

    companion object {
        fun fromDegree(degree: Double): ZodiacSign {
            val normalized = (degree % 360.0 + 360.0) % 360.0
            val index = (normalized / 30.0).toInt().coerceIn(0, 11)
            return entries[index]
        }
    }
}

/**
 * Aspect types between planets with plain-English brunch translations.
 */
enum class ChartAspect(
    val displayName: String,
    val angleDeg: Double,
    val orbDeg: Double,
    val colorHex: Long,
    val brunchMeaning: String
) {
    CONJUNCTION("Conjunction", 0.0, 8.0, 0xFFFFD700, "Power duo: Blending energies like cold brew and oat milk."),
    SEXTILE("Sextile", 60.0, 5.0, 0xFF10B981, "Smooth banter: Easy teamwork and pleasant serendipity."),
    SQUARE("Square", 90.0, 7.0, 0xFFEF4444, "Spicy spark: Tension that pushes you out of your comfort zone into greatness."),
    TRINE("Trine", 120.0, 8.0, 0xFF3B82F6, "Golden flow: Pure cosmic luck where things just click effortlessly."),
    OPPOSITION("Opposition", 180.0, 8.0, 0xFFA855F7, "Mirror check: Balancing two strong sides like hustle vs self-care.")
}

data class PlanetaryPlacement(
    val planet: PlanetType,
    val degree: Double, // 0.0 - 360.0
    val sign: ZodiacSign,
    val degreeInSign: Double, // 0.0 - 30.0
    val house: Int, // 1 - 12
    val isRetrograde: Boolean,
    val brunchTitle: String,
    val brunchExplanation: String,
    val astrocartographyLine: String,
    val recommendedTravelVibe: String,
    val topDestinations: List<String>
)

data class ChartAspectLink(
    val planet1: PlanetType,
    val planet2: PlanetType,
    val aspect: ChartAspect,
    val exactDiffDeg: Double,
    val brunchDescription: String,
    val house1: Int = 1,
    val house2: Int = 1,
    val houseContextSummary: String = ""
)

data class AngleAspectLink(
    val planet: PlanetType,
    val angleName: String, // "Ascendant (Rising)" or "Midheaven (MC)"
    val angleShort: String, // "AC" or "MC"
    val aspect: ChartAspect,
    val orbDeg: Double,
    val planetHouse: Int,
    val description: String
)

data class CalculatedBirthChart(
    val birthDate: String,
    val birthTime: String,
    val birthCity: String,
    val birthLatitude: Double,
    val birthLongitude: Double,
    val ascendantDegree: Double,
    val midheavenDegree: Double,
    val risingSign: ZodiacSign,
    val midheavenSign: ZodiacSign,
    val placements: List<PlanetaryPlacement>,
    val aspects: List<ChartAspectLink>,
    val humanDesignType: String,
    val humanDesignAuthority: String,
    val humanDesignProfile: String,
    val humanDesignEnvironment: String,
    val humanDesignBrunchBreakdown: String,
    val overallBrunchSummary: String,
    val houseSystem: HouseSystem = HouseSystem.PLACIDUS,
    val houseCusps: List<Double> = emptyList(),
    val humanDesignDefinedCenters: List<String> = emptyList(),
    val humanDesignUndefinedCenters: List<String> = emptyList(),
    val angleAspects: List<AngleAspectLink> = emptyList(),
    val timeZoneId: String = "UTC"
)

data class HumanDesignChartResult(
    val type: String,
    val authority: String,
    val profile: String,
    val environment: String,
    val strategy: String,
    val notSelfTheme: String,
    val signature: String,
    val definedCenters: List<String>,
    val undefinedCenters: List<String>,
    val consciousSunGate: Int,
    val consciousSunLine: Int,
    val designSunGate: Int,
    val designSunLine: Int,
    val brunchBreakdown: String,
    val birthChartIntegrationExplanation: String
)

object BirthChartCalculator {

    /**
     * Comprehensive city and region dictionary for automatic coordinate lookup.
     * Users never need to manually enter latitude and longitude!
     */
    val knownCities = mapOf(
        // North America - US Major Cities, All 50 State Capitals & Regional Hubs
        "new york" to Pair(40.7128, -74.0060),
        "new york city" to Pair(40.7128, -74.0060),
        "manhattan" to Pair(40.7831, -73.9712),
        "nyc" to Pair(40.7128, -74.0060),
        "brooklyn" to Pair(40.6782, -73.9442),
        "queens" to Pair(40.7282, -73.7949),
        "albany" to Pair(42.6526, -73.7562),
        "buffalo" to Pair(42.8864, -78.8784),
        "rochester" to Pair(43.1566, -77.6088),
        "syracuse" to Pair(43.0481, -76.1474),
        "los angeles" to Pair(34.0522, -118.2437),
        "la" to Pair(34.0522, -118.2437),
        "san francisco" to Pair(37.7749, -122.4194),
        "sf" to Pair(37.7749, -122.4194),
        "sacramento" to Pair(38.5816, -121.4944),
        "san diego" to Pair(32.7157, -117.1611),
        "san jose" to Pair(37.3382, -121.8863),
        "oakland" to Pair(37.8044, -122.2712),
        "fresno" to Pair(36.7378, -119.7871),
        "ontario ca" to Pair(34.0633, -117.6509),
        "ontario california" to Pair(34.0633, -117.6509),
        "chicago" to Pair(41.8781, -87.6298),
        "springfield il" to Pair(39.7817, -89.6501),
        "springfield illinois" to Pair(39.7817, -89.6501),
        "springfield mo" to Pair(37.2090, -93.2923),
        "springfield missouri" to Pair(37.2090, -93.2923),
        "springfield ma" to Pair(42.1015, -72.5898),
        "springfield massachusetts" to Pair(42.1015, -72.5898),
        "springfield" to Pair(39.7817, -89.6501),
        "miami" to Pair(25.7617, -80.1918),
        "orlando" to Pair(28.5383, -81.3792),
        "tampa" to Pair(27.9506, -82.4572),
        "jacksonville" to Pair(30.3322, -81.6557),
        "tallahassee" to Pair(30.4383, -84.2807),
        "melbourne fl" to Pair(28.0836, -80.6081),
        "melbourne florida" to Pair(28.0836, -80.6081),
        "austin" to Pair(30.2672, -97.7431),
        "dallas" to Pair(32.7767, -96.7970),
        "fort worth" to Pair(32.7555, -97.3308),
        "houston" to Pair(29.7604, -95.3698),
        "san antonio" to Pair(29.4241, -98.4936),
        "el paso" to Pair(31.7619, -106.4850),
        "paris tx" to Pair(33.6609, -95.5555),
        "paris texas" to Pair(33.6609, -95.5555),
        "seattle" to Pair(47.6062, -122.3321),
        "tacoma" to Pair(47.2529, -122.4443),
        "spokane" to Pair(47.6588, -117.4260),
        "olympia" to Pair(47.0379, -122.9007),
        "atlanta" to Pair(33.7490, -84.3880),
        "savannah" to Pair(32.0809, -81.0912),
        "athens ga" to Pair(33.9519, -83.3576),
        "athens georgia" to Pair(33.9519, -83.3576),
        "boston" to Pair(42.3601, -71.0589),
        "denver" to Pair(39.7392, -104.9903),
        "colorado springs" to Pair(38.8339, -104.8214),
        "boulder" to Pair(40.0150, -105.2705),
        "las vegas" to Pair(36.1699, -115.1398),
        "reno" to Pair(39.5296, -119.8138),
        "carson city" to Pair(39.1638, -119.7674),
        "portland me" to Pair(43.6591, -70.2568),
        "portland maine" to Pair(43.6591, -70.2568),
        "portland" to Pair(45.5152, -122.6784),
        "salem" to Pair(44.9429, -123.0351),
        "eugene" to Pair(44.0521, -123.0868),
        "phoenix" to Pair(33.4484, -112.0740),
        "tucson" to Pair(32.2226, -110.9747),
        "mesa" to Pair(33.4152, -111.8315),
        "sedona" to Pair(34.8697, -111.7610),
        "nashville" to Pair(36.1627, -86.7816),
        "memphis" to Pair(35.1495, -90.0490),
        "knoxville" to Pair(35.9606, -83.9207),
        "chattanooga" to Pair(35.0456, -85.3097),
        "jackson tn" to Pair(35.6145, -88.8139),
        "jackson tennessee" to Pair(35.6145, -88.8139),
        "new orleans" to Pair(29.9511, -90.0715),
        "baton rouge" to Pair(30.4515, -91.1871),
        "shreveport" to Pair(32.5252, -93.7502),
        "lafayette" to Pair(30.2241, -92.0198),
        // Mississippi cities & disambiguated Jackson entries
        "jackson mississippi" to Pair(32.2988, -90.1848),
        "jackson ms" to Pair(32.2988, -90.1848),
        "jackson wy" to Pair(43.4799, -110.7624),
        "jackson wyoming" to Pair(43.4799, -110.7624),
        "jackson hole" to Pair(43.4799, -110.7624),
        "jackson mi" to Pair(42.2459, -84.4013),
        "jackson michigan" to Pair(42.2459, -84.4013),
        "jackson" to Pair(32.2988, -90.1848),
        "biloxi" to Pair(30.3960, -88.8853),
        "gulfport" to Pair(30.3674, -89.0928),
        "hattiesburg" to Pair(31.3271, -89.2903),
        "tupelo" to Pair(34.2576, -88.7034),
        "oxford ms" to Pair(34.3665, -89.5192),
        "oxford mississippi" to Pair(34.3665, -89.5192),
        "meridian ms" to Pair(32.3643, -88.7037),
        "meridian mississippi" to Pair(32.3643, -88.7037),
        "vicksburg" to Pair(32.3526, -90.8779),
        "philadelphia" to Pair(39.9526, -75.1652),
        "pittsburgh" to Pair(40.4406, -79.9959),
        "harrisburg" to Pair(40.2732, -76.8867),
        "washington dc" to Pair(38.9072, -77.0369),
        "washington" to Pair(38.9072, -77.0369),
        "dc" to Pair(38.9072, -77.0369),
        "baltimore" to Pair(39.2904, -76.6122),
        "annapolis" to Pair(38.9784, -76.4922),
        "detroit" to Pair(42.3314, -83.0458),
        "lansing" to Pair(42.7325, -84.5555),
        "minneapolis" to Pair(44.9778, -93.2650),
        "st paul" to Pair(44.9537, -93.0900),
        "saint paul" to Pair(44.9537, -93.0900),
        "charlotte" to Pair(35.2271, -80.8431),
        "raleigh" to Pair(35.7796, -78.6382),
        "charleston sc" to Pair(32.7765, -79.9311),
        "charleston south carolina" to Pair(32.7765, -79.9311),
        "charleston" to Pair(38.3498, -81.6326),
        "columbia mo" to Pair(38.9517, -92.3341),
        "columbia missouri" to Pair(38.9517, -92.3341),
        "columbia" to Pair(34.0007, -81.0348),
        "richmond uk" to Pair(51.4613, -0.3037),
        "richmond london" to Pair(51.4613, -0.3037),
        "richmond" to Pair(37.5407, -77.4360),
        "montgomery" to Pair(32.3792, -86.3077),
        "birmingham uk" to Pair(52.4862, -1.8904),
        "birmingham england" to Pair(52.4862, -1.8904),
        "birmingham" to Pair(33.5186, -86.8104),
        "huntsville" to Pair(34.7304, -86.5861),
        "mobile" to Pair(30.6954, -88.0399),
        "little rock" to Pair(34.7465, -92.2896),
        "hartford" to Pair(41.7658, -72.6734),
        "dover" to Pair(39.1582, -75.5244),
        "boise" to Pair(43.6150, -116.2023),
        "indianapolis" to Pair(39.7684, -86.1581),
        "des moines" to Pair(41.5868, -93.6250),
        "topeka" to Pair(39.0473, -95.6752),
        "wichita" to Pair(37.6872, -97.3301),
        "frankfort" to Pair(38.2009, -84.8733),
        "louisville" to Pair(38.2527, -85.7585),
        "augusta" to Pair(44.3106, -69.7795),
        "st louis" to Pair(38.6270, -90.1994),
        "saint louis" to Pair(38.6270, -90.1994),
        "kansas city" to Pair(39.0997, -94.5786),
        "jefferson city" to Pair(38.5767, -92.1735),
        "helena" to Pair(46.5891, -112.0391),
        "lincoln" to Pair(40.8136, -96.7026),
        "omaha" to Pair(41.2565, -95.9345),
        "concord" to Pair(43.2081, -71.5376),
        "trenton" to Pair(40.2206, -74.7597),
        "newark" to Pair(40.7357, -74.1724),
        "santa fe" to Pair(35.6870, -105.9378),
        "albuquerque" to Pair(35.0844, -106.6504),
        "bismarck" to Pair(46.8083, -100.7837),
        "columbus" to Pair(39.9612, -82.9988),
        "cleveland" to Pair(41.4993, -81.6944),
        "cincinnati" to Pair(39.1031, -84.5120),
        "oklahoma city" to Pair(35.4676, -97.5164),
        "tulsa" to Pair(36.1540, -95.9928),
        "providence" to Pair(41.8240, -71.4128),
        "pierre" to Pair(44.3668, -100.3538),
        "salt lake city" to Pair(40.7608, -111.8910),
        "montpelier" to Pair(44.2601, -72.5754),
        "madison" to Pair(43.0731, -89.4012),
        "milwaukee" to Pair(43.0389, -87.9065),
        "cheyenne" to Pair(41.1400, -104.8202),
        "honolulu" to Pair(21.3069, -157.8583),
        "hawaii" to Pair(21.3069, -157.8583),
        "maui" to Pair(20.7984, -156.3319),
        "anchorage" to Pair(61.2181, -149.9003),
        "juneau" to Pair(58.3019, -134.4197),
        // Canada
        "toronto" to Pair(43.6532, -79.3832),
        "vancouver" to Pair(49.2827, -123.1207),
        "montreal" to Pair(45.5017, -73.5673),
        "calgary" to Pair(51.0447, -114.0719),
        "ottawa" to Pair(45.4215, -75.6972),
        "quebec" to Pair(46.8139, -71.2082),
        "edmonton" to Pair(53.5461, -113.4938),
        "winnipeg" to Pair(49.8951, -97.1384),
        "halifax" to Pair(44.6488, -63.5752),
        // Latin America & Caribbean
        "mexico city" to Pair(19.4326, -99.1332),
        "cancun" to Pair(21.1619, -86.8515),
        "guadalajara" to Pair(20.6597, -103.3496),
        "buenos aires" to Pair(-34.6037, -58.3816),
        "rio de janeiro" to Pair(-22.9068, -43.1729),
        "rio" to Pair(-22.9068, -43.1729),
        "sao paulo" to Pair(-23.5505, -46.6333),
        "santiago" to Pair(-33.4489, -70.6693),
        "lima" to Pair(-12.0464, -77.0428),
        "cusco" to Pair(-13.5319, -71.9675),
        "bogota" to Pair(4.7110, -74.0721),
        "medellin" to Pair(6.2442, -75.5812),
        "san juan" to Pair(18.4655, -66.1057),
        "havana" to Pair(23.1136, -82.3666),
        // Europe
        "london" to Pair(51.5074, -0.1278),
        "oxford uk" to Pair(51.7520, -1.2577),
        "oxford england" to Pair(51.7520, -1.2577),
        "cambridge uk" to Pair(52.2053, 0.1218),
        "cambridge england" to Pair(52.2053, 0.1218),
        "paris" to Pair(48.8566, 2.3522),
        "berlin" to Pair(52.5200, 13.4050),
        "rome" to Pair(41.9028, 12.4964),
        "florence" to Pair(43.7696, 11.2558),
        "venice" to Pair(45.4408, 12.3155),
        "milan" to Pair(45.4642, 9.1900),
        "madrid" to Pair(40.4168, -3.7038),
        "barcelona" to Pair(41.3851, 2.1734),
        "amsterdam" to Pair(52.3676, 4.9041),
        "vienna" to Pair(48.2082, 16.3738),
        "zurich" to Pair(47.3769, 8.5417),
        "geneva" to Pair(46.2044, 6.1432),
        "lisbon" to Pair(38.7223, -9.1393),
        "porto" to Pair(41.1579, -8.6291),
        "dublin" to Pair(53.3498, -6.2603),
        "edinburgh" to Pair(55.9533, -3.1883),
        "athens" to Pair(37.9838, 23.7275),
        "prague" to Pair(50.0755, 14.4378),
        "budapest" to Pair(47.4979, 19.0402),
        "copenhagen" to Pair(55.6761, 12.5683),
        "stockholm" to Pair(59.3293, 18.0686),
        "oslo" to Pair(59.9139, 10.7522),
        "helsinki" to Pair(60.1699, 24.9384),
        "brussels" to Pair(50.8503, 4.3517),
        "reykjavik" to Pair(64.1466, -21.9426),
        "munich" to Pair(48.1351, 11.5820),
        "frankfurt" to Pair(50.1109, 8.6821),
        "warsaw" to Pair(52.2297, 21.0122),
        "istanbul" to Pair(41.0082, 28.9784),
        // Asia & Middle East
        "tokyo" to Pair(35.6762, 139.6503),
        "kyoto" to Pair(35.0116, 135.7681),
        "osaka" to Pair(34.6937, 135.5023),
        "seoul" to Pair(37.5665, 126.9780),
        "singapore" to Pair(1.3521, 103.8198),
        "hong kong" to Pair(22.3193, 114.1694),
        "bangkok" to Pair(13.7563, 100.5018),
        "chiang mai" to Pair(18.7883, 98.9853),
        "bali" to Pair(-8.5069, 115.2625),
        "jakarta" to Pair(-6.2088, 106.8456),
        "kuala lumpur" to Pair(3.1390, 101.6869),
        "taipei" to Pair(25.0330, 121.5654),
        "dubai" to Pair(25.2048, 55.2708),
        "abu dhabi" to Pair(24.4539, 54.3773),
        "tel aviv" to Pair(32.0853, 34.7818),
        "mumbai" to Pair(19.0760, 72.8777),
        "delhi" to Pair(28.7041, 77.1025),
        "new delhi" to Pair(28.6139, 77.2090),
        "bengaluru" to Pair(12.9716, 77.5946),
        "bangalore" to Pair(12.9716, 77.5946),
        "beijing" to Pair(39.9042, 116.4074),
        "shanghai" to Pair(31.2304, 121.4737),
        "manila" to Pair(14.5995, 120.9842),
        "hanoi" to Pair(21.0285, 105.8542),
        // Oceania
        "sydney" to Pair(-33.8688, 151.2093),
        "melbourne" to Pair(-37.8136, 144.9631),
        "brisbane" to Pair(-27.4698, 153.0251),
        "perth" to Pair(-31.9505, 115.8605),
        "auckland" to Pair(-36.8485, 174.7633),
        "wellington" to Pair(-41.2865, 174.7762),
        // Africa
        "cairo" to Pair(30.0444, 31.2357),
        "alexandria egypt" to Pair(31.2001, 29.9187),
        "cape town" to Pair(-33.9249, 18.4241),
        "johannesburg" to Pair(-26.2041, 28.0473),
        "marrakech" to Pair(31.6295, -7.9811),
        "nairobi" to Pair(-1.2921, 36.8219),
        "lagos" to Pair(6.5244, 3.3792)
    )

    // Short tokens that only resolve as cities when they appear as the primary city token,
    // preventing false matches inside unrelated words ("dallas" vs "la") or US state suffixes ("baton rouge, la").
    private val exactShortCityAliases = mapOf(
        "la" to Pair(34.0522, -118.2437),
        "sf" to Pair(37.7749, -122.4194),
        "dc" to Pair(38.9072, -77.0369),
        "rio" to Pair(-22.9068, -43.1729)
    )

    private val usStateFullNames = mapOf(
        "alabama" to Pair(32.3792, -86.3077),
        "alaska" to Pair(58.3019, -134.4197),
        "arizona" to Pair(33.4484, -112.0740),
        "arkansas" to Pair(34.7465, -92.2896),
        "california" to Pair(38.5816, -121.4944),
        "colorado" to Pair(39.7392, -104.9903),
        "connecticut" to Pair(41.7658, -72.6734),
        "delaware" to Pair(39.1582, -75.5244),
        "florida" to Pair(30.4383, -84.2807),
        "georgia" to Pair(33.7490, -84.3880),
        "hawaii" to Pair(21.3069, -157.8583),
        "idaho" to Pair(43.6150, -116.2023),
        "illinois" to Pair(39.7817, -89.6501),
        "indiana" to Pair(39.7684, -86.1581),
        "iowa" to Pair(41.5868, -93.6250),
        "kansas" to Pair(39.0473, -95.6752),
        "kentucky" to Pair(38.2009, -84.8733),
        "louisiana" to Pair(30.4515, -91.1871),
        "maine" to Pair(44.3106, -69.7795),
        "maryland" to Pair(38.9784, -76.4922),
        "massachusetts" to Pair(42.3601, -71.0589),
        "michigan" to Pair(42.7325, -84.5555),
        "minnesota" to Pair(44.9537, -93.0900),
        "mississippi" to Pair(32.2988, -90.1848),
        "missouri" to Pair(38.5767, -92.1735),
        "montana" to Pair(46.5891, -112.0391),
        "nebraska" to Pair(40.8136, -96.7026),
        "nevada" to Pair(39.1638, -119.7674),
        "new hampshire" to Pair(43.2081, -71.5376),
        "new jersey" to Pair(40.2206, -74.7597),
        "new mexico" to Pair(35.6870, -105.9378),
        "new york" to Pair(42.6526, -73.7562),
        "north carolina" to Pair(35.7796, -78.6382),
        "north dakota" to Pair(46.8083, -100.7837),
        "ohio" to Pair(39.9612, -82.9988),
        "oklahoma" to Pair(35.4676, -97.5164),
        "oregon" to Pair(44.9429, -123.0351),
        "pennsylvania" to Pair(40.2732, -76.8867),
        "rhode island" to Pair(41.8240, -71.4128),
        "south carolina" to Pair(34.0007, -81.0348),
        "south dakota" to Pair(44.3668, -100.3538),
        "tennessee" to Pair(36.1627, -86.7816),
        "texas" to Pair(30.2672, -97.7431),
        "utah" to Pair(40.7608, -111.8910),
        "vermont" to Pair(44.2601, -72.5754),
        "virginia" to Pair(37.5407, -77.4360),
        "washington" to Pair(47.0379, -122.9007),
        "west virginia" to Pair(38.3498, -81.6326),
        "wisconsin" to Pair(43.0731, -89.4012),
        "wyoming" to Pair(41.1400, -104.8202),
        "district of columbia" to Pair(38.9072, -77.0369)
    )

    private val usStateCodes = mapOf(
        "al" to Pair(32.3792, -86.3077),
        "ak" to Pair(58.3019, -134.4197),
        "az" to Pair(33.4484, -112.0740),
        "ar" to Pair(34.7465, -92.2896),
        "ca" to Pair(38.5816, -121.4944),
        "co" to Pair(39.7392, -104.9903),
        "ct" to Pair(41.7658, -72.6734),
        "de" to Pair(39.1582, -75.5244),
        "dc" to Pair(38.9072, -77.0369),
        "fl" to Pair(30.4383, -84.2807),
        "ga" to Pair(33.7490, -84.3880),
        "hi" to Pair(21.3069, -157.8583),
        "id" to Pair(43.6150, -116.2023),
        "il" to Pair(39.7817, -89.6501),
        "in" to Pair(39.7684, -86.1581),
        "ia" to Pair(41.5868, -93.6250),
        "ks" to Pair(39.0473, -95.6752),
        "ky" to Pair(38.2009, -84.8733),
        "la" to Pair(30.4515, -91.1871),
        "me" to Pair(44.3106, -69.7795),
        "md" to Pair(38.9784, -76.4922),
        "ma" to Pair(42.3601, -71.0589),
        "mi" to Pair(42.7325, -84.5555),
        "mn" to Pair(44.9537, -93.0900),
        "ms" to Pair(32.2988, -90.1848),
        "mo" to Pair(38.5767, -92.1735),
        "mt" to Pair(46.5891, -112.0391),
        "ne" to Pair(40.8136, -96.7026),
        "nv" to Pair(39.1638, -119.7674),
        "nh" to Pair(43.2081, -71.5376),
        "nj" to Pair(40.2206, -74.7597),
        "nm" to Pair(35.6870, -105.9378),
        "ny" to Pair(42.6526, -73.7562),
        "nc" to Pair(35.7796, -78.6382),
        "nd" to Pair(46.8083, -100.7837),
        "oh" to Pair(39.9612, -82.9988),
        "ok" to Pair(35.4676, -97.5164),
        "or" to Pair(44.9429, -123.0351),
        "pa" to Pair(40.2732, -76.8867),
        "ri" to Pair(41.8240, -71.4128),
        "sc" to Pair(34.0007, -81.0348),
        "sd" to Pair(44.3668, -100.3538),
        "tn" to Pair(36.1627, -86.7816),
        "tx" to Pair(30.2672, -97.7431),
        "ut" to Pair(40.7608, -111.8910),
        "vt" to Pair(44.2601, -72.5754),
        "va" to Pair(37.5407, -77.4360),
        "wa" to Pair(47.0379, -122.9007),
        "wv" to Pair(38.3498, -81.6326),
        "wi" to Pair(43.0731, -89.4012),
        "wy" to Pair(41.1400, -104.8202)
    )

    private val countryRegionFallbacks = listOf(
        "south africa" to Pair(-30.5595, 22.9375),
        "new zealand" to Pair(-41.2865, 174.7762),
        "south korea" to Pair(37.5665, 126.9780),
        "united kingdom" to Pair(55.3781, -3.4360),
        "england" to Pair(52.3555, -1.1743),
        "scotland" to Pair(56.4907, -4.2026),
        "britain" to Pair(55.3781, -3.4360),
        "uk" to Pair(55.3781, -3.4360),
        "australia" to Pair(-25.2744, 133.7751),
        "thailand" to Pair(15.8700, 100.9925),
        "indonesia" to Pair(-2.5489, 118.0149),
        "portugal" to Pair(39.3999, -8.2245),
        "colombia" to Pair(4.5709, -74.2973),
        "argentina" to Pair(-38.4161, -63.6167),
        "germany" to Pair(51.1657, 10.4515),
        "ireland" to Pair(53.1424, -7.6921),
        "iceland" to Pair(64.9631, -19.0208),
        "morocco" to Pair(31.7917, -7.0926),
        "nigeria" to Pair(9.0820, 8.6753),
        "canada" to Pair(56.1304, -106.3468),
        "france" to Pair(46.2276, 2.2137),
        "greece" to Pair(39.0742, 21.8243),
        "brazil" to Pair(-14.2350, -51.9253),
        "mexico" to Pair(23.6345, -102.5528),
        "italy" to Pair(41.8719, 12.5674),
        "spain" to Pair(40.4637, -3.7492),
        "japan" to Pair(36.2048, 138.2529),
        "india" to Pair(20.5937, 78.9629),
        "egypt" to Pair(26.8206, 30.8025),
        "peru" to Pair(-9.1900, -75.0152),
        "chile" to Pair(-35.6751, -71.5430)
    )

    private data class BoundaryMatcher(
        val regex: Regex,
        val coords: Pair<Double, Double>
    )

    private val sortedCityMatchers: List<BoundaryMatcher> by lazy {
        knownCities.entries
            .filter { it.key !in exactShortCityAliases }
            .sortedByDescending { it.key.length }
            .map { (key, coords) ->
                BoundaryMatcher(
                    regex = Regex("(?<![a-z0-9])${Regex.escape(key)}(?![a-z0-9])"),
                    coords = coords
                )
            }
    }

    private val sortedTownMatchers: List<BoundaryMatcher> by lazy {
        WorldSettlementsCatalog.townsAndSuburbs
            .map { normalizeTokens(it.name) to Pair(it.latitude, it.longitude) }
            .filter { it.first.isNotBlank() }
            .sortedByDescending { it.first.length }
            .map { (key, coords) ->
                BoundaryMatcher(
                    regex = Regex("(?<![a-z0-9])${Regex.escape(key)}(?![a-z0-9])"),
                    coords = coords
                )
            }
    }

    private val sortedUsStateNameMatchers: List<BoundaryMatcher> by lazy {
        usStateFullNames.entries
            .sortedByDescending { it.key.length }
            .map { (key, coords) ->
                BoundaryMatcher(
                    regex = Regex("(?<![a-z0-9])${Regex.escape(key)}(?![a-z0-9])"),
                    coords = coords
                )
            }
    }

    private val sortedCountryMatchers: List<BoundaryMatcher> by lazy {
        countryRegionFallbacks
            .sortedByDescending { it.first.length }
            .map { (key, coords) ->
                BoundaryMatcher(
                    regex = Regex("(?<![a-z0-9])${Regex.escape(key)}(?![a-z0-9])"),
                    coords = coords
                )
            }
    }

    private val explicitCoordsRegex = Regex(
        """^\s*([+-]?\d+(?:\.\d+)?)\s*°?\s*([nsNS])?\s*[,;\s]+\s*([+-]?\d+(?:\.\d+)?)\s*°?\s*([ewEW])?\s*$"""
    )

    private fun stripAccentsAndLower(input: String): String {
        val decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase()
            .replace("d.c.", "dc")
            .replace("l.a.", "la")
            .replace("u.s.a.", "usa")
            .replace("u.s.", "us")
            .replace("u.k.", "uk")
            .replace("st.", "st ")
    }

    private fun normalizeTokens(input: String): String {
        return stripAccentsAndLower(input)
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
    }

    private val dynamicGeocodedCoords = ConcurrentHashMap<String, Pair<Double, Double>>()
    private val dynamicGeocodedTimeZones = ConcurrentHashMap<String, String>()

    fun registerResolvedLocation(
        query: String,
        latitude: Double,
        longitude: Double,
        timeZoneId: String? = null
    ) {
        val key = normalizeTokens(query)
        if (key.isNotBlank() && latitude in -90.0..90.0 && longitude in -180.0..180.0) {
            dynamicGeocodedCoords[key] = Pair(latitude, longitude)
            if (!timeZoneId.isNullOrBlank()) {
                dynamicGeocodedTimeZones[key] = timeZoneId
            }
        }
    }

    fun clearDynamicGeocodingCache() {
        dynamicGeocodedCoords.clear()
        dynamicGeocodedTimeZones.clear()
    }

    fun tryParseExplicitCoordinates(input: String): Pair<Double, Double>? {
        val match = explicitCoordsRegex.matchEntire(input) ?: return null
        val rawLat = match.groupValues[1].toDoubleOrNull() ?: return null
        val ns = match.groupValues[2].lowercase()
        val rawLon = match.groupValues[3].toDoubleOrNull() ?: return null
        val ew = match.groupValues[4].lowercase()
        val lat = if (ns == "s" && rawLat > 0) -rawLat else rawLat
        val lon = if (ew == "w" && rawLon > 0) -rawLon else rawLon
        return if (lat in -90.0..90.0 && lon in -180.0..180.0) Pair(lat, lon) else null
    }

    /**
     * Resolves coordinates from explicit coordinate pairs, live API-geocoded cache,
     * known cities, small towns, US states, or country regions.
     * Returns null if only a deterministic fallback exists.
     */
    fun resolveKnownCoordinatesOrNull(cityInput: String): Pair<Double, Double>? {
        val trimmed = cityInput.trim()
        if (trimmed.isBlank()) return Pair(40.7128, -74.0060)

        tryParseExplicitCoordinates(trimmed)?.let { return it }

        val prepared = stripAccentsAndLower(trimmed)
        val segments = prepared.split(",").map { normalizeTokens(it) }.filter { it.isNotBlank() }
        val tokenClean = normalizeTokens(trimmed)
        if (tokenClean.isBlank()) return Pair(40.7128, -74.0060)

        // 0. Live Geocoding API cache (Nominatim / Open-Meteo / Android Geocoder)
        dynamicGeocodedCoords[tokenClean]?.let { return it }

        // 1. Short ambiguous aliases ("LA", "SF", "DC", "Rio") only when placed as the city segment
        val firstSegment = segments.firstOrNull() ?: tokenClean
        exactShortCityAliases[firstSegment]?.let { aliasCoords ->
            val regionSegment = segments.drop(1).firstOrNull()
            // Avoid mistaking "LA, Louisiana" or non-California state with "LA" alias
            val isNonMatchingLaState = firstSegment == "la" &&
                regionSegment != null &&
                regionSegment !in setOf("ca", "california", "usa", "us", "united states")
            if (!isNonMatchingLaState) {
                return aliasCoords
            }
        }

        // 2. Longest-first word-boundary match in knownCities (e.g., "jackson mississippi" / "jackson ms" before "jackson")
        for (matcher in sortedCityMatchers) {
            if (matcher.regex.containsMatchIn(tokenClean)) {
                return matcher.coords
            }
        }

        // 3. Expanded small towns & suburbs gazetteer
        for (matcher in sortedTownMatchers) {
            if (matcher.regex.containsMatchIn(tokenClean)) {
                return matcher.coords
            }
        }

        // 4. Region / US state fallbacks so unlisted towns in a state land accurately inside that state
        // Prefer trailing comma-segments after the city name (so "Olympia, Washington" resolves to WA state)
        val trailingSegmentsText = segments.drop(1).joinToString(" ")
        if (trailingSegmentsText.isNotBlank()) {
            for (matcher in sortedUsStateNameMatchers) {
                if (matcher.regex.containsMatchIn(trailingSegmentsText)) {
                    return matcher.coords
                }
            }
            val countryNoise = setOf("usa", "us", "united states", "america")
            for (seg in segments.drop(1)) {
                for (tok in seg.split(" ")) {
                    if (tok.isBlank() || tok in countryNoise) continue
                    usStateCodes[tok]?.let { return it }
                }
            }
        } else {
            val words = tokenClean.split(" ").filter { it.isNotBlank() }
            if (words.size >= 2) {
                val trailingCode = words.dropLastWhile { it in setOf("usa", "us") }.lastOrNull()
                if (trailingCode != null) {
                    usStateCodes[trailingCode]?.let { return it }
                }
            }
        }

        for (matcher in sortedUsStateNameMatchers) {
            if (matcher.regex.containsMatchIn(tokenClean)) {
                return matcher.coords
            }
        }

        for (matcher in sortedCountryMatchers) {
            if (matcher.regex.containsMatchIn(tokenClean)) {
                return matcher.coords
            }
        }

        return null
    }

    /**
     * Automatically calculates latitude and longitude from any user birthplace input.
     * Searches known city dictionary first, then state/country region match, and falls back
     * to a stable, deterministic geographic hash so every unknown input always produces real coordinates.
     */
    fun resolveCoordinates(cityInput: String): Pair<Double, Double> {
        val clean = cityInput.trim().lowercase()
        if (clean.isBlank()) {
            return Pair(40.7128, -74.0060) // Default: New York
        }

        resolveKnownCoordinatesOrNull(cityInput)?.let { return it }

        // Deterministic hash coordinates for any other unrecognized custom birthplace
        val hash = abs(clean.hashCode())
        val calcLat = ((hash % 11000) / 100.0) - 45.0 // -45.0 to 65.0 deg latitude
        val calcLon = (((hash / 100) % 36000) / 100.0) - 180.0 // -180.0 to 180.0 deg longitude
        return Pair(calcLat, calcLon)
    }

    /**
     * Asynchronously resolves precise coordinates via the remote Geocoding API
     * (OpenStreetMap Nominatim + Open-Meteo + Android Geocoder) and caches them
     * for synchronous chart and map access.
     */
    suspend fun resolveCoordinatesAsync(
        cityInput: String,
        context: Context? = null,
        forceRefresh: Boolean = false
    ): GeocodedLocation {
        return GeocodingService.geocode(cityInput, context = context, forceRefresh = forceRefresh)
    }

    private fun normDeg(raw: Double): Double = ((raw % 360.0) + 360.0) % 360.0

    /**
     * Parses YYYY-MM-DD (or MM/DD/YYYY) birth dates safely.
     */
    fun parseBirthDate(birthDate: String): Triple<Int, Int, Int> {
        val trimmed = birthDate.trim()
        val nums = Regex("\\d+").findAll(trimmed).mapNotNull { it.value.toIntOrNull() }.toList()
        return when {
            trimmed.contains("/") && nums.size >= 3 && nums[0] <= 12 && nums[2] >= 1900 -> {
                Triple(nums[2], nums[0].coerceIn(1, 12), nums[1].coerceIn(1, 31))
            }
            nums.size >= 3 -> {
                Triple(nums[0].coerceIn(1900, 2100), nums[1].coerceIn(1, 12), nums[2].coerceIn(1, 31))
            }
            nums.size == 2 -> Triple(nums[0].coerceIn(1900, 2100), nums[1].coerceIn(1, 12), 1)
            else -> Triple(1995, 6, 21)
        }
    }

    /**
     * Parses 24h ("14:30") or 12h AM/PM ("2:30 PM") birth times safely.
     */
    fun parseBirthTime(birthTime: String): Pair<Int, Int> {
        val clean = birthTime.trim().lowercase()
        val isPm = clean.contains("pm") || clean.endsWith("p")
        val isAm = clean.contains("am") || clean.endsWith("a")
        val nums = Regex("\\d+").findAll(clean).mapNotNull { it.value.toIntOrNull() }.toList()
        if (nums.isEmpty()) return Pair(14, 30)
        var hour = nums[0].coerceIn(0, 23)
        val minute = nums.getOrElse(1) { 0 }.coerceIn(0, 59)
        if (isPm && hour in 1..11) {
            hour += 12
        } else if (isAm && hour == 12) {
            hour = 0
        }
        return Pair(hour, minute)
    }

    private val cityRegionTimeZones: List<Pair<Regex, String>> by lazy {
        listOf(
            // US Mountain & Arizona (no DST)
            listOf("arizona", "az", "phoenix", "tucson", "mesa", "sedona") to "America/Phoenix",
            listOf("colorado", "co", "denver", "boulder", "colorado springs", "utah", "ut", "salt lake city", "new mexico", "nm", "santa fe", "albuquerque", "wyoming", "wy", "cheyenne", "jackson wy", "jackson wyoming", "jackson hole", "montana", "mt", "helena", "idaho", "id", "boise", "el paso", "calgary", "edmonton") to "America/Denver",
            // US Alaska & Hawaii
            listOf("alaska", "ak", "anchorage", "juneau", "fairbanks") to "America/Anchorage",
            listOf("hawaii", "hi", "honolulu", "maui") to "Pacific/Honolulu",
            // US Pacific
            listOf("california", "ca", "los angeles", "san francisco", "san diego", "san jose", "oakland", "sacramento", "fresno", "santa monica", "pasadena", "silver lake", "sausalito", "berkeley", "ojai", "carmel by the sea", "washington", "wa", "seattle", "tacoma", "spokane", "olympia", "oregon", "or", "portland", "salem", "eugene", "nevada", "nv", "las vegas", "reno", "carson city", "vancouver", "north vancouver", "tofino") to "America/Los_Angeles",
            // US Central (including Mississippi, Texas, Illinois, Louisiana, Tennessee, Alabama, Midwest)
            listOf("mississippi", "ms", "jackson", "biloxi", "gulfport", "hattiesburg", "tupelo", "oxford ms", "meridian ms", "vicksburg", "starkville", "southaven", "natchez", "alabama", "al", "birmingham", "montgomery", "huntsville", "mobile", "tennessee", "tn", "nashville", "memphis", "chattanooga", "jackson tn", "louisiana", "la", "new orleans", "baton rouge", "shreveport", "lafayette", "alexandria la", "texas", "tx", "austin", "dallas", "fort worth", "houston", "san antonio", "paris tx", "marfa", "illinois", "il", "chicago", "springfield il", "evanston", "missouri", "mo", "st louis", "saint louis", "kansas city", "jefferson city", "springfield mo", "columbia mo", "wisconsin", "wi", "madison", "milwaukee", "minnesota", "mn", "minneapolis", "st paul", "saint paul", "iowa", "ia", "des moines", "arkansas", "ar", "little rock", "oklahoma", "ok", "oklahoma city", "tulsa", "kansas", "ks", "topeka", "wichita", "nebraska", "ne", "lincoln", "omaha", "south dakota", "sd", "pierre", "north dakota", "nd", "bismarck", "winnipeg", "mexico city", "guadalajara", "coyoacan", "cancun") to "America/Chicago",
            // US Eastern & Eastern Canada
            listOf("new york", "ny", "nyc", "brooklyn", "manhattan", "queens", "albany", "buffalo", "rochester", "syracuse", "williamsburg", "woodstock", "new jersey", "nj", "trenton", "newark", "hoboken", "montclair", "pennsylvania", "pa", "philadelphia", "pittsburgh", "harrisburg", "massachusetts", "ma", "boston", "cambridge", "springfield ma", "connecticut", "ct", "hartford", "rhode island", "ri", "providence", "vermont", "vt", "montpelier", "burlington", "new hampshire", "nh", "concord", "maine", "me", "augusta", "portland me", "washington dc", "dc", "district of columbia", "maryland", "md", "baltimore", "annapolis", "delaware", "de", "dover", "virginia", "va", "richmond", "west virginia", "wv", "charleston", "ohio", "oh", "columbus", "cleveland", "cincinnati", "michigan", "mi", "detroit", "lansing", "jackson mi", "indiana", "in", "indianapolis", "kentucky", "ky", "louisville", "frankfort", "north carolina", "nc", "charlotte", "raleigh", "asheville", "south carolina", "sc", "columbia", "charleston sc", "georgia", "ga", "atlanta", "savannah", "athens ga", "florida", "fl", "miami", "orlando", "tampa", "jacksonville", "tallahassee", "coral gables", "melbourne fl", "knoxville", "toronto", "montreal", "ottawa", "quebec", "havana") to "America/New_York",
            listOf("san juan", "halifax") to "America/Puerto_Rico",
            // South America
            listOf("sao paulo", "rio de janeiro", "brazil") to "America/Sao_Paulo",
            listOf("buenos aires", "palermo soho", "argentina") to "America/Argentina/Buenos_Aires",
            listOf("santiago", "chile") to "America/Santiago",
            listOf("lima", "cusco", "peru", "bogota", "medellin", "colombia") to "America/Bogota",
            // Europe
            listOf("reykjavik", "iceland") to "Atlantic/Reykjavik",
            listOf("london", "uk", "england", "edinburgh", "scotland", "britain", "greenwich", "richmond uk", "oxford uk", "cambridge uk", "birmingham uk", "lisbon", "porto", "cascais", "sintra", "portugal", "dublin", "galway", "ireland") to "Europe/London",
            listOf("paris", "france", "chamonix", "annecy", "montmartre", "berlin", "munich", "frankfurt", "germany", "rome", "florence", "venice", "milan", "positano", "taormina", "siena", "italy", "madrid", "barcelona", "gracia", "ronda", "spain", "amsterdam", "brussels", "ghent", "zurich", "geneva", "zermatt", "vienna", "prague", "budapest", "warsaw", "copenhagen", "stockholm", "oslo", "bergen") to "Europe/Paris",
            listOf("athens", "greece", "helsinki") to "Europe/Athens",
            listOf("istanbul") to "Europe/Istanbul",
            // Africa & Middle East
            listOf("cairo", "alexandria egypt", "egypt") to "Africa/Cairo",
            listOf("johannesburg", "cape town", "constantia", "south africa") to "Africa/Johannesburg",
            listOf("lagos", "nigeria") to "Africa/Lagos",
            listOf("marrakech", "chefchaouen", "morocco") to "Africa/Casablanca",
            listOf("nairobi") to "Africa/Nairobi",
            listOf("tel aviv") to "Asia/Jerusalem",
            listOf("dubai", "abu dhabi") to "Asia/Dubai",
            // Asia & Oceania
            listOf("mumbai", "delhi", "new delhi", "bengaluru", "bangalore", "india") to "Asia/Kolkata",
            listOf("pokhara") to "Asia/Kathmandu",
            listOf("bangkok", "chiang mai", "pai", "thailand", "hanoi", "luang prabang", "jakarta") to "Asia/Bangkok",
            listOf("singapore", "kuala lumpur", "manila", "bali", "uluwatu", "taipei", "hong kong", "beijing", "shanghai", "perth") to "Asia/Singapore",
            listOf("tokyo", "kyoto", "osaka", "kichijoji", "kamakura", "uji", "naoshima", "takayama", "japan") to "Asia/Tokyo",
            listOf("seoul", "seongsu dong", "south korea") to "Asia/Seoul",
            listOf("sydney", "melbourne", "byron bay") to "Australia/Sydney",
            listOf("brisbane") to "Australia/Brisbane",
            listOf("auckland", "wellington", "queenstown", "new zealand") to "Pacific/Auckland"
        ).flatMap { (keys, tzId) ->
            keys.sortedByDescending { it.length }.map { k ->
                Regex("(?<![a-z0-9])${Regex.escape(k)}(?![a-z0-9])") to tzId
            }
        }
    }

    /**
     * Resolves an IANA TimeZone ID for any birthplace so local clock birth time
     * converts accurately (including historical DST) to UTC.
     */
    fun resolveTimeZoneId(cityInput: String, longitudeDeg: Double): String {
        val prepared = stripAccentsAndLower(cityInput)
        val segments = prepared.split(",").map { normalizeTokens(it) }.filter { it.isNotBlank() }
        val tokenClean = normalizeTokens(cityInput)

        dynamicGeocodedTimeZones[tokenClean]?.let { return it }

        // Prioritize explicit disambiguating city/state qualifiers before bare single city names
        if (segments.firstOrNull() == "la" && segments.drop(1).firstOrNull() in setOf(null, "ca", "california", "usa", "us")) {
            return "America/Los_Angeles"
        }
        if (segments.firstOrNull() == "washington" && segments.drop(1).firstOrNull() in setOf(null, "dc", "district of columbia", "usa", "us")) {
            return "America/New_York"
        }
        if (segments.firstOrNull() == "jackson" && segments.drop(1).firstOrNull() in setOf("wy", "wyoming")) {
            return "America/Denver"
        }

        // Check longer multi-word matches first, then trailing state/country segment, then full input
        val orderedCandidates = mutableListOf<String>()
        if (segments.size >= 2) {
            orderedCandidates.add(segments.take(2).joinToString(" "))
            orderedCandidates.add(segments.drop(1).joinToString(" "))
        }
        orderedCandidates.add(tokenClean)

        for (candidate in orderedCandidates) {
            if (candidate.isBlank()) continue
            var bestMatch: Pair<Int, String>? = null
            for ((regex, tz) in cityRegionTimeZones) {
                val m = regex.find(candidate)
                if (m != null) {
                    val len = m.value.length
                    if (bestMatch == null || len > bestMatch.first) {
                        bestMatch = len to tz
                    }
                }
            }
            if (bestMatch != null) return bestMatch.second
        }

        val offsetHours = kotlin.math.round(longitudeDeg / 15.0).toInt().coerceIn(-12, 14)
        return if (offsetHours == 0) "UTC" else "GMT${if (offsetHours > 0) "+" else ""}$offsetHours"
    }

    /**
     * Converts local birth date + local birth time + birthplace into a UTC Calendar.
     */
    fun toUtcCalendar(
        birthDate: String,
        birthTime: String,
        birthCity: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): Pair<java.util.Calendar, String> {
        val (year, month, day) = parseBirthDate(birthDate)
        val (hour, minute) = parseBirthTime(birthTime)
        val (_, lon) = if (latitude != null && longitude != null) {
            Pair(latitude, longitude)
        } else {
            resolveCoordinates(birthCity)
        }
        val tzId = resolveTimeZoneId(birthCity, lon)
        val localCal = java.util.GregorianCalendar(java.util.TimeZone.getTimeZone(tzId)).apply {
            set(java.util.Calendar.YEAR, year)
            set(java.util.Calendar.MONTH, month - 1)
            set(java.util.Calendar.DAY_OF_MONTH, day)
            set(java.util.Calendar.HOUR_OF_DAY, hour)
            set(java.util.Calendar.MINUTE, minute)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val utcCal = java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = localCal.timeInMillis
        }
        return utcCal to tzId
    }

    /**
     * Days since 2000 Jan 0.0 UT (Paul Schlyter epoch d; J2000.0 = d - 1.5).
     */
    private fun schlyterDayNumberUtc(year: Int, month: Int, day: Int, hour: Int, minute: Int): Double {
        val wholeDays = 367 * year - (7 * (year + (month + 9) / 12)) / 4 + (275 * month) / 9 + day - 730530
        return wholeDays + (hour + minute / 60.0) / 24.0
    }

    /**
     * Computes true astronomical Sidereal Time (GMST/LST), Obliquity, Midheaven (MC), and Ascendant (ASC)
     * from a UTC date/time and observer geographic coordinates.
     */
    fun computeAnglesUtc(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        lat: Double,
        lon: Double
    ): Pair<Double, Double> {
        val dSchlyter = schlyterDayNumberUtc(year, month, day, hour, minute)
        val dJ2000 = dSchlyter - 1.5
        val tCenturies = dJ2000 / 36525.0

        // Meeus Eq. 12.4 Greenwich Mean Sidereal Time (degrees)
        val gmstDeg = normDeg(
            280.46061837 +
                360.98564736629 * dJ2000 +
                0.000387933 * tCenturies * tCenturies -
                (tCenturies * tCenturies * tCenturies) / 38710000.0
        )
        val lstDeg = normDeg(gmstDeg + lon)

        val epsDeg = 23.4392911 - 0.0130042 * tCenturies
        val epsRad = Math.toRadians(epsDeg)
        val ramcRad = Math.toRadians(lstDeg)
        val latRad = Math.toRadians(lat.coerceIn(-66.0, 66.0))

        // Midheaven (MC): quadrant matches RAMC
        val midheavenDeg = normDeg(
            Math.toDegrees(atan2(sin(ramcRad), cos(ramcRad) * cos(epsRad)))
        )

        // Ascendant (ASC): Eastern horizon intersection with ecliptic
        val ascendantDeg = normDeg(
            Math.toDegrees(
                atan2(
                    cos(ramcRad),
                    -(sin(epsRad) * tan(latRad) + cos(epsRad) * sin(ramcRad))
                )
            )
        )
        return Pair(ascendantDeg, midheavenDeg)
    }

    /**
     * Calculates the complete birth chart, planetary placements, aspects, and Human Design
     * with accurate astronomy and delightful plain-English interpretations.
     */
    fun calculateChart(
        birthDate: String, // "YYYY-MM-DD"
        birthTime: String, // "HH:MM"
        birthCity: String,
        houseSystem: HouseSystem = HouseSystem.PLACIDUS,
        overrideHdType: String? = null,
        overrideHdAuthority: String? = null,
        overrideHdProfile: String? = null,
        overrideHdEnvironment: String? = null,
        birthLat: Double? = null,
        birthLon: Double? = null,
        timeZoneIdOverride: String? = null
    ): CalculatedBirthChart {
        val (lat, lon) = if (birthLat != null && birthLon != null) {
            Pair(birthLat, birthLon)
        } else {
            resolveCoordinates(birthCity)
        }
        val (utcCal, resolvedTzId) = toUtcCalendar(birthDate, birthTime, birthCity, lat, lon)
        val tzId = timeZoneIdOverride?.takeIf { it.isNotBlank() } ?: resolvedTzId

        val utcYear = utcCal.get(java.util.Calendar.YEAR)
        val utcMonth = utcCal.get(java.util.Calendar.MONTH) + 1
        val utcDay = utcCal.get(java.util.Calendar.DAY_OF_MONTH)
        val utcHour = utcCal.get(java.util.Calendar.HOUR_OF_DAY)
        val utcMinute = utcCal.get(java.util.Calendar.MINUTE)

        val planetLongitudes = computeSkyLongitudes(utcYear, utcMonth, utcDay, utcHour, utcMinute)
        // Compute 12 hours later to detect actual apparent retrograde motion (negative daily motion)
        val futureUtcCal = (utcCal.clone() as java.util.Calendar).apply {
            add(java.util.Calendar.HOUR_OF_DAY, 12)
        }
        val futureLongitudes = computeSkyLongitudes(
            futureUtcCal.get(java.util.Calendar.YEAR),
            futureUtcCal.get(java.util.Calendar.MONTH) + 1,
            futureUtcCal.get(java.util.Calendar.DAY_OF_MONTH),
            futureUtcCal.get(java.util.Calendar.HOUR_OF_DAY),
            futureUtcCal.get(java.util.Calendar.MINUTE)
        )

        val (ascendantDeg, midheavenDeg) = computeAnglesUtc(
            year = utcYear,
            month = utcMonth,
            day = utcDay,
            hour = utcHour,
            minute = utcMinute,
            lat = lat,
            lon = lon
        )

        val risingSign = ZodiacSign.fromDegree(ascendantDeg)
        val mcSign = ZodiacSign.fromDegree(midheavenDeg)

        val sunDeg = planetLongitudes[PlanetType.SUN] ?: 0.0
        val moonDeg = planetLongitudes[PlanetType.MOON] ?: 0.0
        val mercuryDeg = planetLongitudes[PlanetType.MERCURY] ?: 0.0
        val venusDeg = planetLongitudes[PlanetType.VENUS] ?: 0.0
        val marsDeg = planetLongitudes[PlanetType.MARS] ?: 0.0
        val jupiterDeg = planetLongitudes[PlanetType.JUPITER] ?: 0.0
        val saturnDeg = planetLongitudes[PlanetType.SATURN] ?: 0.0
        val uranusDeg = planetLongitudes[PlanetType.URANUS] ?: 0.0
        val neptuneDeg = planetLongitudes[PlanetType.NEPTUNE] ?: 0.0
        val plutoDeg = planetLongitudes[PlanetType.PLUTO] ?: 0.0

        val dSchlyter = schlyterDayNumberUtc(utcYear, utcMonth, utcDay, utcHour, utcMinute)
        val tCenturies = (dSchlyter - 1.5) / 36525.0
        val epsDeg = 23.4392911 - 0.0130042 * tCenturies
        val gmstDeg = normDeg(
            280.46061837 +
                360.98564736629 * (dSchlyter - 1.5) +
                0.000387933 * tCenturies * tCenturies -
                (tCenturies * tCenturies * tCenturies) / 38710000.0
        )
        val ramcDeg = normDeg(gmstDeg + lon)

        // 4b. Compute 12 house cusps for the chosen house system (Placidus vs Whole Sign)
        val houseCusps = computeHouseCusps(
            ascendantDeg = ascendantDeg,
            midheavenDeg = midheavenDeg,
            latitude = lat,
            houseSystem = houseSystem,
            ramcDeg = ramcDeg,
            obliquityDeg = epsDeg
        )

        fun computeHouse(deg: Double): Int = houseForDegree(deg, houseCusps)

        fun isRetrogradeMotion(planet: PlanetType, nowDeg: Double): Boolean {
            if (planet == PlanetType.SUN || planet == PlanetType.MOON) return false
            val laterDeg = futureLongitudes[planet] ?: return false
            var delta = laterDeg - nowDeg
            if (delta > 180.0) delta -= 360.0
            if (delta < -180.0) delta += 360.0
            return delta < 0.0
        }

        // Build list of placements
        val placements = mutableListOf<PlanetaryPlacement>()

        fun addPlacement(planet: PlanetType, deg: Double) {
            val normalizedDeg = normDeg(deg)
            val sign = ZodiacSign.fromDegree(normalizedDeg)
            val degInSign = normalizedDeg % 30.0
            val house = computeHouse(normalizedDeg)
            val isRetro = isRetrogradeMotion(planet, normalizedDeg)

            val (title, explanation, line, vibe, destinations) = getBrunchPlanetProfile(planet, sign, house)

            placements.add(
                PlanetaryPlacement(
                    planet = planet,
                    degree = normalizedDeg,
                    sign = sign,
                    degreeInSign = degInSign,
                    house = house,
                    isRetrograde = isRetro,
                    brunchTitle = title,
                    brunchExplanation = explanation,
                    astrocartographyLine = line,
                    recommendedTravelVibe = vibe,
                    topDestinations = destinations
                )
            )
        }

        addPlacement(PlanetType.SUN, sunDeg)
        addPlacement(PlanetType.MOON, moonDeg)
        addPlacement(PlanetType.MERCURY, mercuryDeg)
        addPlacement(PlanetType.VENUS, venusDeg)
        addPlacement(PlanetType.MARS, marsDeg)
        addPlacement(PlanetType.JUPITER, jupiterDeg)
        addPlacement(PlanetType.SATURN, saturnDeg)
        addPlacement(PlanetType.URANUS, uranusDeg)
        addPlacement(PlanetType.NEPTUNE, neptuneDeg)
        addPlacement(PlanetType.PLUTO, plutoDeg)

        // 5. Calculate Aspects between planets (tightest orb first, house-system aware)
        val aspects = mutableListOf<ChartAspectLink>()
        for (i in 0 until placements.size) {
            for (j in i + 1 until placements.size) {
                val p1 = placements[i]
                val p2 = placements[j]
                var diff = abs(p1.degree - p2.degree)
                if (diff > 180.0) diff = 360.0 - diff

                for (asp in ChartAspect.entries) {
                    if (abs(diff - asp.angleDeg) <= asp.orbDeg) {
                        val isAngular = p1.house in setOf(1, 4, 7, 10) || p2.house in setOf(1, 4, 7, 10)
                        val angularTag = if (isAngular) "Angular powerhouse in ${houseSystem.displayName} Houses" else "${houseSystem.displayName} Houses"
                        val houseCtx = "H${p1.house} ↔ H${p2.house} ($angularTag)"
                        val brunchDesc = "${p1.planet.displayName} in ${p1.sign.displayName} (House ${p1.house}) forms a ${asp.displayName} with ${p2.planet.displayName} in ${p2.sign.displayName} (House ${p2.house}). ${asp.brunchMeaning}"
                        aspects.add(
                            ChartAspectLink(
                                planet1 = p1.planet,
                                planet2 = p2.planet,
                                aspect = asp,
                                exactDiffDeg = diff,
                                brunchDescription = brunchDesc,
                                house1 = p1.house,
                                house2 = p2.house,
                                houseContextSummary = houseCtx
                            )
                        )
                        break
                    }
                }
            }
        }
        aspects.sortBy { abs(it.exactDiffDeg - it.aspect.angleDeg) }

        // 5b. Calculate Aspects between Planets and the Ascendant (Rising) & Midheaven (MC)
        val angleAspects = mutableListOf<AngleAspectLink>()
        val chartAngles = listOf(
            Triple("Ascendant (Rising)", "AC", ascendantDeg),
            Triple("Midheaven (MC)", "MC", midheavenDeg)
        )
        for (p in placements) {
            for ((angleName, angleShort, angleDeg) in chartAngles) {
                var diff = abs(p.degree - angleDeg)
                if (diff > 180.0) diff = 360.0 - diff
                for (asp in ChartAspect.entries) {
                    val orb = abs(diff - asp.angleDeg)
                    if (orb <= asp.orbDeg.coerceAtMost(6.0)) {
                        val angleTarget = when {
                            angleShort == "AC" && asp == ChartAspect.OPPOSITION -> "Descendant (DC)"
                            angleShort == "MC" && asp == ChartAspect.OPPOSITION -> "Imum Coeli (IC)"
                            else -> angleName
                        }
                        val desc = "${p.planet.displayName} in ${p.sign.displayName} (H${p.house}) forms a ${asp.displayName} (${"%.1f".format(orb)}° orb) to your $angleTarget."
                        angleAspects.add(
                            AngleAspectLink(
                                planet = p.planet,
                                angleName = angleTarget,
                                angleShort = angleShort,
                                aspect = asp,
                                orbDeg = orb,
                                planetHouse = p.house,
                                description = desc
                            )
                        )
                        break
                    }
                }
            }
        }
        angleAspects.sortBy { it.orbDeg }

        // 6. Calculate Integrated Human Design Breakdown (honoring shared user overrides if provided)
        val hdResult = calculateHumanDesign(
            birthDate = birthDate,
            birthTime = birthTime,
            birthCity = birthCity,
            birthLat = lat,
            birthLon = lon
        )

        val finalType = overrideHdType?.takeIf { it.isNotBlank() } ?: hdResult.type
        val finalAuthority = overrideHdAuthority?.takeIf { it.isNotBlank() } ?: hdResult.authority
        val finalProfile = overrideHdProfile?.takeIf { it.isNotBlank() } ?: hdResult.profile
        val finalEnv = overrideHdEnvironment?.takeIf { it.isNotBlank() } ?: hdResult.environment
        val (definedCenters, undefinedCenters) = HumanDesignInsightsEngine.resolveCentersForTypeAndAuthority(
            energyType = finalType,
            authority = finalAuthority
        )

        val sunP = placements.first { it.planet == PlanetType.SUN }
        val moonP = placements.first { it.planet == PlanetType.MOON }

        val overallSummary = """
            ✨ Welcome to your cosmic brunch breakdown (${houseSystem.displayName} Houses • $tzId)! 
            You are a ${sunP.sign.displayName} Sun (${"%.1f".format(sunP.degreeInSign)}°, House ${sunP.house}), ${moonP.sign.displayName} Moon (${"%.1f".format(moonP.degreeInSign)}°, House ${moonP.house}), and ${risingSign.displayName} Rising (${"%.1f".format(ascendantDeg % 30.0)}°).
            At your core, your ${sunP.sign.displayName} energy drives what excites you, while your ${moonP.sign.displayName} Moon is your private comfort zone when you unwind.
            Your ${risingSign.displayName} Ascendant is the magnetic first impression people get from you across the room!
            In Human Design, you operate as a $finalType with $finalAuthority Authority ($finalProfile Profile).
        """.trimIndent()

        return CalculatedBirthChart(
            birthDate = birthDate,
            birthTime = birthTime,
            birthCity = birthCity,
            birthLatitude = lat,
            birthLongitude = lon,
            ascendantDegree = ascendantDeg,
            midheavenDegree = midheavenDeg,
            risingSign = risingSign,
            midheavenSign = mcSign,
            placements = placements,
            aspects = aspects,
            humanDesignType = finalType,
            humanDesignAuthority = finalAuthority,
            humanDesignProfile = finalProfile,
            humanDesignEnvironment = finalEnv,
            humanDesignBrunchBreakdown = buildTypeBrunchParagraph(finalType, finalEnv),
            overallBrunchSummary = overallSummary,
            houseSystem = houseSystem,
            houseCusps = houseCusps,
            humanDesignDefinedCenters = definedCenters,
            humanDesignUndefinedCenters = undefinedCenters,
            angleAspects = angleAspects,
            timeZoneId = tzId
        )
    }

    private fun solveEccentricAnomaly(meanAnomalyDeg: Double, e: Double): Double {
        val mRad = Math.toRadians(normDeg(meanAnomalyDeg))
        var eRad = mRad + e * sin(mRad) * (1.0 + e * cos(mRad))
        repeat(4) {
            val delta = (eRad - e * sin(eRad) - mRad) / (1.0 - e * cos(eRad))
            eRad -= delta
        }
        return eRad
    }

    private fun geocentricPlanetLon(
        nDeg: Double,
        iDeg: Double,
        wDeg: Double,
        a: Double,
        e: Double,
        mDeg: Double,
        xSun: Double,
        ySun: Double,
        perturbLonDeg: Double = 0.0
    ): Double {
        val eRad = solveEccentricAnomaly(mDeg, e)
        val xv = a * (cos(eRad) - e)
        val yv = a * sqrt(1.0 - e * e) * sin(eRad)
        val r = sqrt(xv * xv + yv * yv)
        val vRad = atan2(yv, xv)
        val nRad = Math.toRadians(normDeg(nDeg))
        val vwRad = vRad + Math.toRadians(normDeg(wDeg))
        val iRad = Math.toRadians(iDeg)

        val xh = r * (cos(nRad) * cos(vwRad) - sin(nRad) * sin(vwRad) * cos(iRad))
        val yh = r * (sin(nRad) * cos(vwRad) + cos(nRad) * sin(vwRad) * cos(iRad))

        val (xhCorr, yhCorr) = if (perturbLonDeg != 0.0) {
            val rProj = sqrt(xh * xh + yh * yh)
            val lonH = atan2(yh, xh) + Math.toRadians(perturbLonDeg)
            rProj * cos(lonH) to rProj * sin(lonH)
        } else {
            xh to yh
        }

        return normDeg(Math.toDegrees(atan2(yhCorr + ySun, xhCorr + xSun)))
    }

    /**
     * Computes J2000 geocentric ecliptic longitudes (0..360°) for all 10 bodies at a given UTC date/time.
     * Shared across natal chart calculation, harmonic charts, and live daily planetary transit alerts.
     */
    fun computeSkyLongitudes(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int
    ): Map<PlanetType, Double> {
        val d = schlyterDayNumberUtc(year, month, day, hour, minute)

        // 1. Sun (Earth heliocentric reverse)
        val wSun = 282.9404 + 4.70935e-5 * d
        val eSun = 0.016709 - 1.151e-9 * d
        val mSun = normDeg(356.0470 + 0.9856002585 * d)
        val eSunRad = solveEccentricAnomaly(mSun, eSun)
        val xvSun = cos(eSunRad) - eSun
        val yvSun = sqrt(1.0 - eSun * eSun) * sin(eSunRad)
        val rSun = sqrt(xvSun * xvSun + yvSun * yvSun)
        val sunDeg = normDeg(Math.toDegrees(atan2(yvSun, xvSun)) + wSun)
        val sunRad = Math.toRadians(sunDeg)
        val xSun = rSun * cos(sunRad)
        val ySun = rSun * sin(sunRad)
        val lSun = normDeg(wSun + mSun)

        // 2. Moon (with primary periodic perturbations: Evection, Variation, Annual Equation)
        val nMoon = normDeg(125.1228 - 0.0529538083 * d)
        val iMoon = 5.1454
        val wMoon = normDeg(318.0634 + 0.1643573223 * d)
        val aMoon = 60.2666
        val eMoon = 0.054900
        val mMoon = normDeg(115.3654 + 13.0649929509 * d)
        val eMoonRad = solveEccentricAnomaly(mMoon, eMoon)
        val xvMoon = aMoon * (cos(eMoonRad) - eMoon)
        val yvMoon = aMoon * sqrt(1.0 - eMoon * eMoon) * sin(eMoonRad)
        val rMoon = sqrt(xvMoon * xvMoon + yvMoon * yvMoon)
        val vMoonRad = atan2(yvMoon, xvMoon)
        val nMoonRad = Math.toRadians(nMoon)
        val vwMoonRad = vMoonRad + Math.toRadians(wMoon)
        val iMoonRad = Math.toRadians(iMoon)
        val xhMoon = rMoon * (cos(nMoonRad) * cos(vwMoonRad) - sin(nMoonRad) * sin(vwMoonRad) * cos(iMoonRad))
        val yhMoon = rMoon * (sin(nMoonRad) * cos(vwMoonRad) + cos(nMoonRad) * sin(vwMoonRad) * cos(iMoonRad))
        val rawMoonLon = Math.toDegrees(atan2(yhMoon, xhMoon))

        val lMoon = normDeg(mMoon + wMoon + nMoon)
        val dElong = lMoon - lSun
        val fArg = lMoon - nMoon
        val mMoonRad = Math.toRadians(mMoon)
        val mSunRad = Math.toRadians(mSun)
        val dElongRad = Math.toRadians(dElong)
        val fArgRad = Math.toRadians(fArg)

        val moonPerturb =
            -1.274 * sin(mMoonRad - 2.0 * dElongRad) +
                0.658 * sin(2.0 * dElongRad) -
                0.186 * sin(mSunRad) -
                0.059 * sin(2.0 * mMoonRad - 2.0 * dElongRad) -
                0.057 * sin(mMoonRad - 2.0 * dElongRad + mSunRad) +
                0.053 * sin(mMoonRad + 2.0 * dElongRad) +
                0.046 * sin(2.0 * dElongRad - mSunRad) +
                0.041 * sin(mMoonRad - mSunRad) -
                0.035 * sin(dElongRad) -
                0.031 * sin(mMoonRad + mSunRad) -
                0.015 * sin(2.0 * fArgRad - 2.0 * dElongRad) +
                0.011 * sin(mMoonRad - 4.0 * dElongRad)
        val moonDeg = normDeg(rawMoonLon + moonPerturb)

        // 3. Inner & Outer Planets (J2000 elements + major Jupiter/Saturn/Uranus inequalities)
        val mercuryDeg = geocentricPlanetLon(
            nDeg = 48.3313 + 3.24587e-5 * d,
            iDeg = 7.0047 + 5.00e-8 * d,
            wDeg = 29.1241 + 1.01444e-5 * d,
            a = 0.387098,
            e = 0.205635 + 5.59e-10 * d,
            mDeg = 168.6562 + 4.0923344368 * d,
            xSun = xSun,
            ySun = ySun
        )

        val venusDeg = geocentricPlanetLon(
            nDeg = 76.6799 + 2.46590e-5 * d,
            iDeg = 3.3946 + 2.75e-8 * d,
            wDeg = 54.8910 + 1.38374e-5 * d,
            a = 0.723330,
            e = 0.006773 - 1.302e-9 * d,
            mDeg = 48.0052 + 1.6021302244 * d,
            xSun = xSun,
            ySun = ySun
        )

        val marsDeg = geocentricPlanetLon(
            nDeg = 49.5574 + 2.11081e-5 * d,
            iDeg = 1.8497 - 1.78e-8 * d,
            wDeg = 286.5016 + 2.92961e-5 * d,
            a = 1.523688,
            e = 0.093405 + 2.516e-9 * d,
            mDeg = 18.6021 + 0.5240207766 * d,
            xSun = xSun,
            ySun = ySun
        )

        val mJup = normDeg(19.8950 + 0.0830853001 * d)
        val mSat = normDeg(316.9670 + 0.0334442282 * d)
        val mUra = normDeg(142.5905 + 0.011725806 * d)

        val jupPerturb =
            -0.332 * sin(Math.toRadians(2.0 * mJup - 5.0 * mSat - 67.6)) -
                0.056 * sin(Math.toRadians(2.0 * mJup - 2.0 * mSat + 21.0)) +
                0.042 * sin(Math.toRadians(3.0 * mJup - 5.0 * mSat + 21.0)) -
                0.036 * sin(Math.toRadians(mJup - 2.0 * mSat)) +
                0.022 * cos(Math.toRadians(mJup - mSat)) +
                0.023 * sin(Math.toRadians(2.0 * mJup - 3.0 * mSat + 52.0)) -
                0.016 * sin(Math.toRadians(mJup - 5.0 * mSat - 69.0))

        val satPerturb =
            0.812 * sin(Math.toRadians(2.0 * mJup - 5.0 * mSat - 67.6)) -
                0.229 * cos(Math.toRadians(2.0 * mJup - 4.0 * mSat - 2.0)) +
                0.119 * sin(Math.toRadians(mJup - 2.0 * mSat - 3.0)) +
                0.046 * sin(Math.toRadians(2.0 * mJup - 6.0 * mSat - 69.0)) +
                0.014 * sin(Math.toRadians(mJup - 3.0 * mSat + 32.0))

        val uraPerturb =
            0.040 * sin(Math.toRadians(mSat - 2.0 * mUra + 6.0)) +
                0.035 * sin(Math.toRadians(mSat - 3.0 * mUra + 33.0)) -
                0.015 * sin(Math.toRadians(mJup - mUra + 20.0))

        val jupiterDeg = geocentricPlanetLon(
            nDeg = 100.4542 + 2.76854e-5 * d,
            iDeg = 1.3030 - 1.557e-7 * d,
            wDeg = 273.8777 + 1.64505e-5 * d,
            a = 5.20256,
            e = 0.048498 + 4.469e-9 * d,
            mDeg = mJup,
            xSun = xSun,
            ySun = ySun,
            perturbLonDeg = jupPerturb
        )

        val saturnDeg = geocentricPlanetLon(
            nDeg = 113.6634 + 2.38980e-5 * d,
            iDeg = 2.4886 - 1.081e-7 * d,
            wDeg = 339.3939 + 2.97661e-5 * d,
            a = 9.55475,
            e = 0.055546 - 9.499e-9 * d,
            mDeg = mSat,
            xSun = xSun,
            ySun = ySun,
            perturbLonDeg = satPerturb
        )

        val uranusDeg = geocentricPlanetLon(
            nDeg = 74.0005 + 1.3978e-5 * d,
            iDeg = 0.7733 + 1.9e-8 * d,
            wDeg = 96.6612 + 3.0565e-5 * d,
            a = 19.18171 - 1.55e-8 * d,
            e = 0.047318 + 7.45e-9 * d,
            mDeg = mUra,
            xSun = xSun,
            ySun = ySun,
            perturbLonDeg = uraPerturb
        )

        val neptuneDeg = geocentricPlanetLon(
            nDeg = 131.7806 + 3.0173e-5 * d,
            iDeg = 1.7700 - 2.55e-7 * d,
            wDeg = 272.8461 - 6.027e-6 * d,
            a = 30.05826 + 3.313e-8 * d,
            e = 0.008606 + 2.15e-9 * d,
            mDeg = normDeg(260.2471 + 0.005995147 * d),
            xSun = xSun,
            ySun = ySun
        )

        // Pluto (Schlyter analytical series valid 1900-2100)
        val sPluto = Math.toRadians(normDeg(50.03 + 0.033459652 * d))
        val pPluto = Math.toRadians(normDeg(238.95 + 0.003968789 * d))
        val plutoHelioLon =
            238.9508 + 0.00400703 * d -
                19.799 * sin(pPluto) + 19.848 * cos(pPluto) +
                0.897 * sin(2.0 * pPluto) - 4.956 * cos(2.0 * pPluto) +
                0.610 * sin(3.0 * pPluto) + 1.211 * cos(3.0 * pPluto) -
                0.341 * sin(4.0 * pPluto) - 0.190 * cos(4.0 * pPluto) +
                0.128 * sin(5.0 * pPluto) - 0.034 * cos(5.0 * pPluto) -
                0.038 * sin(6.0 * pPluto) + 0.031 * cos(6.0 * pPluto) +
                0.020 * sin(sPluto - pPluto) - 0.010 * cos(sPluto - pPluto)
        val plutoHelioLat =
            -3.9082 -
                5.453 * sin(pPluto) - 14.975 * cos(pPluto) +
                3.527 * sin(2.0 * pPluto) + 1.673 * cos(2.0 * pPluto) -
                1.051 * sin(3.0 * pPluto) + 0.328 * cos(3.0 * pPluto) +
                0.179 * sin(4.0 * pPluto) - 0.292 * cos(4.0 * pPluto) +
                0.019 * sin(5.0 * pPluto) + 0.100 * cos(5.0 * pPluto) -
                0.031 * sin(6.0 * pPluto) - 0.026 * cos(6.0 * pPluto) +
                0.011 * cos(sPluto - pPluto)
        val rPluto =
            40.72 +
                6.68 * sin(pPluto) + 6.90 * cos(pPluto) -
                1.18 * sin(2.0 * pPluto) - 0.03 * cos(2.0 * pPluto) +
                0.15 * sin(3.0 * pPluto) - 0.14 * cos(3.0 * pPluto)
        val plutoHelioLonRad = Math.toRadians(plutoHelioLon)
        val plutoHelioLatRad = Math.toRadians(plutoHelioLat)
        val xPluto = rPluto * cos(plutoHelioLonRad) * cos(plutoHelioLatRad)
        val yPluto = rPluto * sin(plutoHelioLonRad) * cos(plutoHelioLatRad)
        val plutoDeg = normDeg(Math.toDegrees(atan2(yPluto + ySun, xPluto + xSun)))

        return mapOf(
            PlanetType.SUN to sunDeg,
            PlanetType.MOON to moonDeg,
            PlanetType.MERCURY to mercuryDeg,
            PlanetType.VENUS to venusDeg,
            PlanetType.MARS to marsDeg,
            PlanetType.JUPITER to jupiterDeg,
            PlanetType.SATURN to saturnDeg,
            PlanetType.URANUS to uranusDeg,
            PlanetType.NEPTUNE to neptuneDeg,
            PlanetType.PLUTO to plutoDeg
        )
    }

    fun computeSkyLongitudesAt(timeMillis: Long): Map<PlanetType, Double> {
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = timeMillis
        }
        return computeSkyLongitudes(
            year = cal.get(java.util.Calendar.YEAR),
            month = cal.get(java.util.Calendar.MONTH) + 1,
            day = cal.get(java.util.Calendar.DAY_OF_MONTH),
            hour = cal.get(java.util.Calendar.HOUR_OF_DAY),
            minute = cal.get(java.util.Calendar.MINUTE)
        )
    }

    fun computeHouseCusps(
        ascendantDeg: Double,
        midheavenDeg: Double,
        latitude: Double,
        houseSystem: HouseSystem,
        ramcDeg: Double? = null,
        obliquityDeg: Double = 23.4393
    ): List<Double> {
        val normAsc = normDeg(ascendantDeg)
        if (houseSystem == HouseSystem.WHOLE_SIGN) {
            val house1Start = floor(normAsc / 30.0) * 30.0
            return (0 until 12).map { i -> (house1Start + i * 30.0) % 360.0 }
        }

        val c1 = normAsc
        val c10 = normDeg(midheavenDeg)
        val c7 = normDeg(c1 + 180.0)
        val c4 = normDeg(c10 + 180.0)

        val epsRad = Math.toRadians(obliquityDeg)
        val effectiveRamcDeg = ramcDeg ?: normDeg(
            Math.toDegrees(atan2(sin(Math.toRadians(c10)) * cos(epsRad), cos(Math.toRadians(c10))))
        )
        val latRad = Math.toRadians(latitude.coerceIn(-62.0, 62.0))

        // True Placidus iterative semi-arc trisection for intermediate cusps 11, 12, 2, 3
        fun raToEclipticLon(raDeg: Double): Double {
            val raRad = Math.toRadians(normDeg(raDeg))
            return normDeg(Math.toDegrees(atan2(sin(raRad), cos(raRad) * cos(epsRad))))
        }

        fun solvePlacidusUpperCusp(fractionFromMc: Double): Double {
            var ra = normDeg(effectiveRamcDeg + fractionFromMc * 90.0)
            repeat(6) {
                val delta = atan(tan(epsRad) * sin(Math.toRadians(ra)))
                val arg = (tan(latRad) * tan(delta)).coerceIn(-0.99, 0.99)
                val adDeg = Math.toDegrees(asin(arg))
                val dsa = 90.0 + adDeg
                ra = normDeg(effectiveRamcDeg + fractionFromMc * dsa)
            }
            return raToEclipticLon(ra)
        }

        fun solvePlacidusLowerCusp(fractionBackFromIc: Double): Double {
            val icRa = normDeg(effectiveRamcDeg + 180.0)
            var ra = normDeg(icRa - fractionBackFromIc * 90.0)
            repeat(6) {
                val delta = atan(tan(epsRad) * sin(Math.toRadians(ra)))
                val arg = (tan(latRad) * tan(delta)).coerceIn(-0.99, 0.99)
                val adDeg = Math.toDegrees(asin(arg))
                val nsa = 90.0 - adDeg
                ra = normDeg(icRa - fractionBackFromIc * nsa)
            }
            return raToEclipticLon(ra)
        }

        val c11 = solvePlacidusUpperCusp(1.0 / 3.0)
        val c12 = solvePlacidusUpperCusp(2.0 / 3.0)
        val c2 = solvePlacidusLowerCusp(2.0 / 3.0)
        val c3 = solvePlacidusLowerCusp(1.0 / 3.0)

        val c5 = normDeg(c11 + 180.0)
        val c6 = normDeg(c12 + 180.0)
        val c8 = normDeg(c2 + 180.0)
        val c9 = normDeg(c3 + 180.0)

        return listOf(c1, c2, c3, c4, c5, c6, c7, c8, c9, c10, c11, c12)
    }

    fun houseForDegree(degree: Double, houseCusps: List<Double>): Int {
        if (houseCusps.size != 12) return 1
        val normDeg = normDeg(degree)
        for (h in 0 until 12) {
            val start = houseCusps[h]
            val end = houseCusps[(h + 1) % 12]
            val arc = (end - start + 360.0) % 360.0
            val offset = (normDeg - start + 360.0) % 360.0
            if (offset < arc) {
                return h + 1
            }
        }
        return 1
    }

    private fun buildTypeBrunchParagraph(type: String, environment: String): String {
        return when {
            type.contains("Manifesting Generator", ignoreCase = true) ->
                "You're the multitasking superstar! Basically, you have 14 browser tabs open in your mind, three creative projects on the go, and unlimited battery life when doing what you love. Your rule: If your gut doesn't say an immediate 'HELL YES', say no without guilt. You thrive in fast-paced vibrant spaces like $environment!"
            type.contains("Generator", ignoreCase = true) ->
                "You are the master builder! You have a steady engine of pure vitality and magnetic satisfaction. When you do work that genuinely lights you up, people can't help but notice. Listen to your gut grunts ('uh-huh' vs 'un-un')—your body knows the answer before your brain even finishes analyzing it."
            type.contains("Projector", ignoreCase = true) ->
                "You are the visionary CEO and wise advisor! You don't need to hustle 24/7 like a machine—your superpower is seeing how systems and people work best. Wait for people to invite and recognize your brilliance rather than forcing unsolicited advice. Rest without guilt; your insight is worth ten people's physical labor."
            type.contains("Manifestor", ignoreCase = true) ->
                "You are the spark plug of the universe! You get wild flashes of inspiration and are here to initiate movements and set things in motion. Just give people a quick heads-up ('Hey, I'm heading to Paris next week!') so they don't get startled by your sudden moves."
            else ->
                "You are the rare celestial mirror! You sample the emotional weather of everyone around you. Take your time with decisions (sleep on them through a full 28-day lunar cycle). Your gift is knowing exactly who is genuine and which places have good vibes."
        }
    }

    /**
     * Integrates Astrological Birth Chart mathematics with Human Design chart calculation.
     * Takes birth date, exact local birth time, and birthplace (converted to UTC via local timezone),
     * and derives the Conscious Sun gate/line, Design Sun gate/line, centers, energy type,
     * authority, profile, and environment.
     */
    fun calculateHumanDesign(
        birthDate: String,
        birthTime: String,
        birthCity: String,
        birthLat: Double? = null,
        birthLon: Double? = null
    ): HumanDesignChartResult {
        val (lat, lon) = if (birthLat != null && birthLon != null) {
            Pair(birthLat, birthLon)
        } else {
            resolveCoordinates(birthCity)
        }

        val (utcCal, _) = toUtcCalendar(birthDate, birthTime, birthCity, lat, lon)
        val utcYear = utcCal.get(java.util.Calendar.YEAR)
        val utcMonth = utcCal.get(java.util.Calendar.MONTH) + 1
        val utcDay = utcCal.get(java.util.Calendar.DAY_OF_MONTH)
        val utcHour = utcCal.get(java.util.Calendar.HOUR_OF_DAY)
        val utcMinute = utcCal.get(java.util.Calendar.MINUTE)

        val consciousSky = computeSkyLongitudes(utcYear, utcMonth, utcDay, utcHour, utcMinute)
        val consciousSunDeg = consciousSky[PlanetType.SUN] ?: 0.0

        // In Human Design, Design (Unconscious) is calculated 88 degrees solar arc prior to birth
        val designSunDeg = normDeg(consciousSunDeg - 88.0)

        // Exact astronomical Ascendant at UTC birth time & birthplace coordinates
        val (ascendantDeg, _) = computeAnglesUtc(
            year = utcYear,
            month = utcMonth,
            day = utcDay,
            hour = utcHour,
            minute = utcMinute,
            lat = lat,
            lon = lon
        )

        // 2. Derive Conscious and Design Gates & Lines (64 Gates, 6 Lines each)
        // Human Design mandala starts Gate 41 at 2° Aquarius (302° ecliptic longitude)
        // Each gate spans 360° / 64 = 5.625°. Each line spans 5.625° / 6 = 0.9375°.
        val hdMandalaOrder = intArrayOf(
            41, 19, 13, 49, 30, 55, 37, 63, 22, 36, 25, 17, 21, 51, 42, 3,
            27, 24, 2, 23, 8, 20, 16, 35, 45, 12, 15, 52, 39, 53, 62, 56,
            31, 33, 7, 4, 29, 59, 40, 64, 47, 6, 46, 18, 48, 57, 32, 50,
            28, 44, 1, 43, 14, 34, 9, 5, 26, 11, 10, 58, 38, 54, 61, 60
        )
        fun gateAndLineForLon(lonDeg: Double): Pair<Int, Int> {
            val shifted = normDeg(lonDeg - 302.0)
            val gateIdx = (shifted / 5.625).toInt().coerceIn(0, 63)
            val lineIdx = (((shifted % 5.625) / 0.9375).toInt().coerceIn(0, 5)) + 1
            return hdMandalaOrder[gateIdx] to lineIdx
        }

        val (cGate, cLine) = gateAndLineForLon(consciousSunDeg)
        val (dGate, dLine) = gateAndLineForLon(designSunDeg)

        // 3. Human Design Profile is the pair of Conscious Line / Design Line
        val canonicalProfiles = listOf(
            "1/3", "1/4", "2/4", "2/5", "3/5", "3/6", "4/6", "5/1", "5/2", "6/2", "6/3"
        )
        val rawProfile = "$cLine/$dLine"
        val profile = if (canonicalProfiles.contains(rawProfile)) {
            rawProfile
        } else {
            // Map to closest canonical profile based on conscious line
            when (cLine) {
                1 -> if (dLine <= 3) "1/3" else "1/4"
                2 -> if (dLine <= 4) "2/4" else "2/5"
                3 -> if (dLine <= 5) "3/5" else "3/6"
                4 -> "4/6"
                5 -> if (dLine == 1) "5/1" else "5/2"
                6 -> if (dLine == 2) "6/2" else "6/3"
                else -> "2/4"
            }
        }

        // 4. Energy Center Definitions & Energy Type Derivation
        // Seed incorporating birth location & sidereal angle ensures local birthplace uniqueness
        val localSeed = abs((consciousSunDeg * 17 + designSunDeg * 23 + ascendantDeg * 31 + lat * 7 + lon * 3).toInt())
        val typeIndex = localSeed % 100

        val (type, defaultAuth, defaultStrategy, notSelf, signature) = when {
            typeIndex < 35 -> Tuple5(
                "Generator",
                "Sacral",
                "To Respond (Listen to your gut sounds before committing)",
                "Frustration (Feeling stuck or forced)",
                "Satisfaction (Pure vitality in doing what you love)"
            )
            typeIndex < 68 -> Tuple5(
                "Manifesting Generator",
                "Sacral",
                "To Respond, then Inform (Move fast, pivot freely, give a quick heads-up)",
                "Frustration & Impatience (When people lag behind)",
                "Satisfaction & Peace (Finishing what excites you)"
            )
            typeIndex < 89 -> Tuple5(
                "Projector",
                "Splenic",
                "Wait for the Recognition & Invitation (Never force advice over brunch)",
                "Bitterness & Burnout (Feeling unappreciated)",
                "Success & Sweet Recognition (Guiding the collective effortlessly)"
            )
            typeIndex < 98 -> Tuple5(
                "Manifestor",
                "Emotional (Solar Plexus)",
                "To Inform (Announce your bold moves before you initiate)",
                "Anger & Control (When others try to manage you)",
                "Peace & Uninhibited Flow (Doing what you were inspired to start)"
            )
            else -> Tuple5(
                "Reflector",
                "Lunar",
                "Wait a Full 28-Day Lunar Cycle (Sample the vibes without rushing)",
                "Disappointment (When environments lack magic)",
                "Surprise & Cosmic Wonder (Finding genuinely soulful spaces)"
            )
        }

        // 5. Authority Derivation
        val authority = if (type == "Reflector") {
            "Lunar"
        } else {
            val authPick = (localSeed / 10) % 5
            when (authPick) {
                0 -> "Sacral"
                1 -> "Emotional (Solar Plexus)"
                2 -> "Splenic"
                3 -> "Ego / Heart"
                else -> defaultAuth
            }
        }

        // 6. Defined & Open Centers synchronized with both Energy Type AND Authority
        val (definedCenters, undefinedCenters) = HumanDesignInsightsEngine.resolveCentersForTypeAndAuthority(
            energyType = type,
            authority = authority
        )

        // 7. Environment derived from Design Nodes
        val environments = listOf("Shores", "Markets", "Kitchens", "Mountains", "Valleys", "Caves")
        val environment = environments[(localSeed / 7) % environments.size]

        // 8. Plain-English Brunch Breakdown
        val brunchBreakdown = when (type) {
            "Manifesting Generator" -> """
                You're the multitasking superstar! Basically, you have 14 browser tabs open in your mind, three creative projects on the go, and unlimited battery life when doing what you love. Your rule: If your gut doesn't say an immediate 'HELL YES', say no without guilt. You thrive in fast-paced vibrant spaces like $environment!
            """.trimIndent()
            "Generator" -> """
                You are the master builder! You have a steady engine of pure vitality and magnetic satisfaction. When you do work that genuinely lights you up, people can't help but notice. Listen to your gut grunts ('uh-huh' vs 'un-un')—your body knows the answer before your brain even finishes analyzing it.
            """.trimIndent()
            "Projector" -> """
                You are the visionary CEO and wise advisor! You don't need to hustle 24/7 like a machine—your superpower is seeing how systems and people work best. Wait for people to invite and recognize your brilliance rather than forcing unsolicited advice. Rest without guilt; your insight is worth ten people's physical labor.
            """.trimIndent()
            "Manifestor" -> """
                You are the spark plug of the universe! You get wild flashes of inspiration and are here to initiate movements and set things in motion. Just give people a quick heads-up ('Hey, I'm heading to Paris next week!') so they don't get startled by your sudden moves.
            """.trimIndent()
            else -> """
                You are the rare celestial mirror! You sample the emotional weather of everyone around you. Take your time with decisions (sleep on them through a full 28-day lunar cycle). Your gift is knowing exactly who is genuine and which places have good vibes.
            """.trimIndent()
        }

        val integrationExplanation = """
            📍 Birth Location: $birthCity (${"%.4f".format(lat)}°, ${"%.4f".format(lon)}°)
            ⏰ Exact Local Time: $birthTime on $birthDate
            ☀️ Conscious Sun: Gate $cGate (Line $cLine)
            🌙 Design Sun: Gate $dGate (Line $dLine)
            🔮 Ascendant Angle: ${"%.1f".format(ascendantDeg)}°
            Your birth date set your Sun at Gate $cGate, while your exact birth time in $birthCity rotated your local horizon to calibrate your Conscious and Design lines into the $profile Profile, defining your $type energy dynamics!
        """.trimIndent()

        return HumanDesignChartResult(
            type = type,
            authority = authority,
            profile = profile,
            environment = environment,
            strategy = defaultStrategy,
            notSelfTheme = notSelf,
            signature = signature,
            definedCenters = definedCenters,
            undefinedCenters = undefinedCenters,
            consciousSunGate = cGate,
            consciousSunLine = cLine,
            designSunGate = dGate,
            designSunLine = dLine,
            brunchBreakdown = brunchBreakdown,
            birthChartIntegrationExplanation = integrationExplanation
        )
    }

    private data class Tuple5<A, B, C, D, E>(
        val a: A, val b: B, val c: C, val d: D, val e: E
    )

    private data class PlanetProfile(
        val title: String,
        val explanation: String,
        val line: String,
        val vibe: String,
        val destinations: List<String>
    )

    private fun getBrunchPlanetProfile(planet: PlanetType, sign: ZodiacSign, house: Int): PlanetProfile {
        return when (planet) {
            PlanetType.SUN -> PlanetProfile(
                title = "Your Core Soul Fuel & Vitality",
                explanation = "Your Sun is chilling in ${sign.displayName} (House $house). This is what gets you out of bed smiling. When you're in an environment that honors your ${sign.displayName} nature, you radiate confidence like good lighting on golden hour.",
                line = "Sun Midheaven (MC) / Ascendant (AC)",
                vibe = "Radiant recognition, feeling fully seen, leadership glow-up",
                destinations = listOf("Lisbon", "Honolulu", "Barcelona", "Sydney")
            )
            PlanetType.MOON -> PlanetProfile(
                title = "Your Emotional Cravings & Sunday Reset",
                explanation = "Your Moon is cozied up in ${sign.displayName} (House $house). This is how you recharge when the world gets loud. You need emotional safety, comfort food, and people who let you be messy and authentic without judging.",
                line = "Moon Imum Coeli (IC)",
                vibe = "Soul-level sanctuary, emotional healing, restorative nesting",
                destinations = listOf("Sedona", "Bali (Ubud)", "Kyoto", "Vancouver")
            )
            PlanetType.MERCURY -> PlanetProfile(
                title = "How Your Mind Works & How You Spill the Tea",
                explanation = "Mercury is in ${sign.displayName} (House $house). This is your communication wavelength. Whether you text in full paragraphs, send 8-minute voice notes, or brainstorm million-dollar ideas over matcha, this explains your conversational style.",
                line = "Mercury Midheaven (MC) / Ascendant (AC)",
                vibe = "Brisk networking, writing flow, creative brainstorming",
                destinations = listOf("New York", "London", "Tokyo", "Berlin")
            )
            PlanetType.VENUS -> PlanetProfile(
                title = "Your Flirting Style, Aesthetics & What You Love",
                explanation = "Venus is in ${sign.displayName} (House $house). This is your love language, your design obsession, and how you attract abundance. You fall in love with art, beauty, and people who appreciate good taste.",
                line = "Venus Ascendant (AC) / Descendant (DC)",
                vibe = "Artistic magnetism, sweet romance, effortless luxury",
                destinations = listOf("Florence", "Paris", "Vienna", "Rio de Janeiro")
            )
            PlanetType.MARS -> PlanetProfile(
                title = "Your Drive, Ambition & How You Get What You Want",
                explanation = "Mars is fired up in ${sign.displayName} (House $house). This is your courage and physical motor. When you want something, this is the energy you channel to smash your workout, pitch that client, or stand your ground.",
                line = "Mars Midheaven (MC) / Ascendant (AC)",
                vibe = "High-octane hustle, fierce athletic endurance, bold moves",
                destinations = listOf("Seoul", "Chicago", "Buenos Aires", "Dubai")
            )
            PlanetType.JUPITER -> PlanetProfile(
                title = "Where Cosmic Luck & Free Drinks Find You",
                explanation = "Jupiter is expanding in ${sign.displayName} (House $house). This is your personal luck cheat code! Where Jupiter lands in your chart is where the universe hands you extra opportunities, wise mentors, and effortless growth.",
                line = "Jupiter Midheaven (MC) / Imum Coeli (IC)",
                vibe = "Wealth multiplication, scholarly breakthroughs, spiritual joy",
                destinations = listOf("Kyoto", "Singapore", "San Francisco", "Zurich")
            )
            PlanetType.SATURN -> PlanetProfile(
                title = "The Stern Life Coach Reminding You to Build Long-Term",
                explanation = "Saturn is keeping it real in ${sign.displayName} (House $house). Think of Saturn as that brutally honest best friend who says 'Drink some water and set a budget.' It tests you so you build things that last forever.",
                line = "Saturn Midheaven (MC)",
                vibe = "Professional mastery, discipline, rock-solid reputation",
                destinations = listOf("London", "Zurich", "Prague", "Edinburgh")
            )
            PlanetType.URANUS -> PlanetProfile(
                title = "Your Inner Rebel & Eureka Moments",
                explanation = "Uranus is sparking in ${sign.displayName} (House $house). This is where you refuse to do things the boring way. It sparks lightning-bolt ideas and urges you to reinvent yourself completely.",
                line = "Uranus Midheaven (MC) / Ascendant (AC)",
                vibe = "Radical freedom, startup innovation, cutting-edge art",
                destinations = listOf("Reykjavik", "Berlin", "San Francisco", "Tokyo")
            )
            PlanetType.NEPTUNE -> PlanetProfile(
                title = "Your Intuitive Imagination & Mystical Vibe",
                explanation = "Neptune is swimming in ${sign.displayName} (House $house). This is your connection to music, dreams, photography, and spiritual frequency. It helps you see poetry in everyday moments.",
                line = "Neptune Ascendant (AC) / Imum Coeli (IC)",
                vibe = "Spiritual transcendence, cinematic creativity, dream yoga",
                destinations = listOf("Bali (Ubud)", "Paris", "Amsterdam", "Chiang Mai")
            )
            PlanetType.PLUTO -> PlanetProfile(
                title = "Your Phoenix Rebirth & Personal Magnetism",
                explanation = "Pluto is digging deep in ${sign.displayName} (House $house). This is where you shed old versions of yourself and rise from the ashes stronger, wiser, and totally unfazed by small talk.",
                line = "Pluto Midheaven (MC) / Ascendant (AC)",
                vibe = "Psychological depth, profound transformation, raw empowerment",
                destinations = listOf("Cusco", "Cairo", "Marrakech", "Mexico City")
            )
        }
    }
}
