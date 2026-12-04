package com.example.data.remote

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.example.astro.BirthChartCalculator
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class GeocodingSource(val label: String) {
    DEVICE_GPS("Phone GPS"),
    EXPLICIT_COORDINATES("Direct Coordinates"),
    NOMINATIM_API("OpenStreetMap Geocoding API"),
    OPEN_METEO_API("Open-Meteo Geocoding API"),
    ANDROID_GEOCODER("Android Platform Geocoder"),
    LOCAL_GAZETTEER("Verified Gazetteer"),
    APPROXIMATE_FALLBACK("Approximate Fallback")
}

data class GeocodedLocation(
    val query: String,
    val displayName: String,
    val shortLabel: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String? = null,
    val countryCode: String? = null,
    val adminRegion: String? = null,
    val source: GeocodingSource
)

// ==================== Nominatim (OpenStreetMap) API ====================

@JsonClass(generateAdapter = true)
data class NominatimAddressDto(
    @Json(name = "city") val city: String? = null,
    @Json(name = "town") val town: String? = null,
    @Json(name = "village") val village: String? = null,
    @Json(name = "municipality") val municipality: String? = null,
    @Json(name = "hamlet") val hamlet: String? = null,
    @Json(name = "suburb") val suburb: String? = null,
    @Json(name = "county") val county: String? = null,
    @Json(name = "state") val state: String? = null,
    @Json(name = "region") val region: String? = null,
    @Json(name = "country") val country: String? = null,
    @Json(name = "country_code") val countryCode: String? = null
)

@JsonClass(generateAdapter = true)
data class NominatimPlaceDto(
    @Json(name = "lat") val lat: String = "",
    @Json(name = "lon") val lon: String = "",
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "addresstype") val addressType: String? = null,
    @Json(name = "importance") val importance: Double? = null,
    @Json(name = "address") val address: NominatimAddressDto? = null
)

interface NominatimGeocodingApi {
    @Headers(
        "User-Agent: CosmicCompassAstro/1.1 (Android; Astrocartography Geocoder)",
        "Accept: application/json"
    )
    @GET("search")
    suspend fun search(
        @Query("q") query: String,
        @Query("format") format: String = "jsonv2",
        @Query("addressdetails") addressDetails: Int = 1,
        @Query("limit") limit: Int = 8,
        @Query("accept-language") acceptLanguage: String = "en"
    ): List<NominatimPlaceDto>

    @Headers(
        "User-Agent: CosmicCompassAstro/1.1 (Android; Astrocartography Geocoder)",
        "Accept: application/json"
    )
    @GET("reverse")
    suspend fun reverse(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("format") format: String = "jsonv2",
        @Query("addressdetails") addressDetails: Int = 1,
        @Query("accept-language") acceptLanguage: String = "en"
    ): NominatimPlaceDto
}

// ==================== Open-Meteo Geocoding API ====================

@JsonClass(generateAdapter = true)
data class OpenMeteoPlaceDto(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "name") val name: String = "",
    @Json(name = "latitude") val latitude: Double = 0.0,
    @Json(name = "longitude") val longitude: Double = 0.0,
    @Json(name = "country") val country: String? = null,
    @Json(name = "country_code") val countryCode: String? = null,
    @Json(name = "admin1") val admin1: String? = null,
    @Json(name = "admin2") val admin2: String? = null,
    @Json(name = "timezone") val timezone: String? = null,
    @Json(name = "population") val population: Int? = null,
    @Json(name = "feature_code") val featureCode: String? = null
)

@JsonClass(generateAdapter = true)
data class OpenMeteoResponseDto(
    @Json(name = "results") val results: List<OpenMeteoPlaceDto>? = null
)

interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 10,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): OpenMeteoResponseDto
}

// ==================== Persistent Cache DTO ====================

@JsonClass(generateAdapter = true)
data class CachedGeocodeEntry(
    val queryKey: String,
    val displayName: String,
    val shortLabel: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String? = null,
    val countryCode: String? = null,
    val adminRegion: String? = null,
    val sourceName: String
)

/**
 * High-precision Geocoding Service backed by:
 * 1. Direct coordinate parser (e.g., "32.2988° N, 90.1848° W")
 * 2. OpenStreetMap Nominatim Geocoding API (Retrofit + Moshi)
 * 3. Open-Meteo Geocoding API (Retrofit + Moshi, also provides IANA timezone & population ranking)
 * 4. Android Platform Geocoder fallback
 * 5. Local verified gazetteer fallback for offline responsiveness
 *
 * All resolved locations are cached in-memory and in SharedPreferences and synced into
 * [BirthChartCalculator] so synchronous astrological & map calculations always use
 * exact geocoded latitude, longitude, and timezone.
 */
object GeocodingService {

    private const val PREFS_NAME = "astro_geocoding_cache_v1"
    private const val PREFS_KEY_ENTRIES = "geocoded_entries_json"
    private const val MAX_PERSISTED_ENTRIES = 250
    private const val USER_AGENT = "CosmicCompassAstro/1.1 (Android; Astrocartography Geocoder)"

    private val moshi: Moshi = Moshi.Builder().build()

    private fun buildDefaultOkHttpClient(): OkHttpClient {
        val headerInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            chain.proceed(request)
        }
        return OkHttpClient.Builder()
            .addInterceptor(headerInterceptor)
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .writeTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var nominatimApi: NominatimGeocodingApi = createNominatimApi(
        baseUrl = "https://nominatim.openstreetmap.org/",
        client = buildDefaultOkHttpClient()
    )

    @Volatile
    private var openMeteoApi: OpenMeteoGeocodingApi = createOpenMeteoApi(
        baseUrl = "https://geocoding-api.open-meteo.com/",
        client = buildDefaultOkHttpClient()
    )

    private val memoryCache = ConcurrentHashMap<String, GeocodedLocation>()
    private val searchCache = ConcurrentHashMap<String, List<GeocodedLocation>>()

    @Volatile
    private var cacheWarmed = false

    private fun createNominatimApi(baseUrl: String, client: OkHttpClient): NominatimGeocodingApi {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(NominatimGeocodingApi::class.java)
    }

    private fun createOpenMeteoApi(baseUrl: String, client: OkHttpClient): OpenMeteoGeocodingApi {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoGeocodingApi::class.java)
    }

    /**
     * Allows unit tests to inject deterministic OkHttp interceptors / test endpoints
     * while exercising the full Retrofit + Moshi + scoring pipeline.
     */
    fun configureForTesting(
        nominatimBaseUrl: String = "https://nominatim.openstreetmap.org/",
        openMeteoBaseUrl: String = "https://geocoding-api.open-meteo.com/",
        okHttpClient: OkHttpClient
    ) {
        nominatimApi = createNominatimApi(nominatimBaseUrl, okHttpClient)
        openMeteoApi = createOpenMeteoApi(openMeteoBaseUrl, okHttpClient)
        memoryCache.clear()
        searchCache.clear()
        cacheWarmed = false
    }

    fun resetToProductionDefaults() {
        val defaultClient = buildDefaultOkHttpClient()
        nominatimApi = createNominatimApi("https://nominatim.openstreetmap.org/", defaultClient)
        openMeteoApi = createOpenMeteoApi("https://geocoding-api.open-meteo.com/", defaultClient)
        memoryCache.clear()
        searchCache.clear()
        cacheWarmed = false
    }

    private fun normalizeKey(raw: String): String {
        val decomposed = Normalizer.normalize(raw.trim(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.US)
            .replace("d.c.", "dc")
            .replace("u.s.a.", "usa")
            .replace("u.s.", "us")
            .replace("u.k.", "uk")
            .replace("st.", "st ")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
    }

    private val usStateAbbrToName = mapOf(
        "al" to "alabama", "ak" to "alaska", "az" to "arizona", "ar" to "arkansas",
        "ca" to "california", "co" to "colorado", "ct" to "connecticut", "de" to "delaware",
        "dc" to "district of columbia", "fl" to "florida", "ga" to "georgia", "hi" to "hawaii",
        "id" to "idaho", "il" to "illinois", "in" to "indiana", "ia" to "iowa",
        "ks" to "kansas", "ky" to "kentucky", "la" to "louisiana", "me" to "maine",
        "md" to "maryland", "ma" to "massachusetts", "mi" to "michigan", "mn" to "minnesota",
        "ms" to "mississippi", "mo" to "missouri", "mt" to "montana", "ne" to "nebraska",
        "nv" to "nevada", "nh" to "new hampshire", "nj" to "new jersey", "nm" to "new mexico",
        "ny" to "new york", "nc" to "north carolina", "nd" to "north dakota", "oh" to "ohio",
        "ok" to "oklahoma", "or" to "oregon", "pa" to "pennsylvania", "ri" to "rhode island",
        "sc" to "south carolina", "sd" to "south dakota", "tn" to "tennessee", "tx" to "texas",
        "ut" to "utah", "vt" to "vermont", "va" to "virginia", "wa" to "washington",
        "wv" to "west virginia", "wi" to "wisconsin", "wy" to "wyoming"
    )

    private val usStateNameToAbbr = usStateAbbrToName.entries.associate { (k, v) -> v to k }

    /**
     * Loads persisted geocoded locations into memory & BirthChartCalculator synchronously.
     */
    fun warmCache(context: Context) {
        if (cacheWarmed) return
        synchronized(this) {
            if (cacheWarmed) return
            try {
                val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val json = prefs.getString(PREFS_KEY_ENTRIES, null)
                if (!json.isNullOrBlank()) {
                    val listType = Types.newParameterizedType(List::class.java, CachedGeocodeEntry::class.java)
                    val adapter = moshi.adapter<List<CachedGeocodeEntry>>(listType)
                    val entries = adapter.fromJson(json).orEmpty()
                    for (entry in entries) {
                        val source = runCatching { GeocodingSource.valueOf(entry.sourceName) }
                            .getOrDefault(GeocodingSource.NOMINATIM_API)
                        val loc = GeocodedLocation(
                            query = entry.queryKey,
                            displayName = entry.displayName,
                            shortLabel = entry.shortLabel,
                            latitude = entry.latitude,
                            longitude = entry.longitude,
                            timeZoneId = entry.timeZoneId,
                            countryCode = entry.countryCode,
                            adminRegion = entry.adminRegion,
                            source = source
                        )
                        memoryCache[entry.queryKey] = loc
                        BirthChartCalculator.registerResolvedLocation(
                            query = entry.queryKey,
                            latitude = entry.latitude,
                            longitude = entry.longitude,
                            timeZoneId = entry.timeZoneId
                        )
                    }
                }
            } catch (_: Exception) {
                // Ignore corrupted cache
            } finally {
                cacheWarmed = true
            }
        }
    }

    private fun persistLocation(context: Context?, queryKey: String, loc: GeocodedLocation) {
        if (context == null) return
        if (loc.source == GeocodingSource.APPROXIMATE_FALLBACK) return
        try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val listType = Types.newParameterizedType(List::class.java, CachedGeocodeEntry::class.java)
            val adapter = moshi.adapter<List<CachedGeocodeEntry>>(listType)
            val existing = prefs.getString(PREFS_KEY_ENTRIES, null)
                ?.let { runCatching { adapter.fromJson(it) }.getOrNull() }
                .orEmpty()
                .filterNot { it.queryKey == queryKey }
                .toMutableList()
            existing.add(
                0,
                CachedGeocodeEntry(
                    queryKey = queryKey,
                    displayName = loc.displayName,
                    shortLabel = loc.shortLabel,
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    timeZoneId = loc.timeZoneId,
                    countryCode = loc.countryCode,
                    adminRegion = loc.adminRegion,
                    sourceName = loc.source.name
                )
            )
            val trimmed = existing.take(MAX_PERSISTED_ENTRIES)
            prefs.edit().putString(PREFS_KEY_ENTRIES, adapter.toJson(trimmed)).apply()
        } catch (_: Exception) {
            // Best-effort local persistence
        }
    }

    /**
     * Resolves any city, suburb, small town, or coordinate string into precise coordinates
     * using remote Geocoding APIs (Nominatim + Open-Meteo), Android Geocoder, and local fallback.
     */
    suspend fun geocode(
        rawQuery: String,
        context: Context? = null,
        forceRefresh: Boolean = false
    ): GeocodedLocation {
        if (context != null) warmCache(context)
        val trimmed = rawQuery.trim()
        if (trimmed.isBlank()) {
            return GeocodedLocation(
                query = rawQuery,
                displayName = "New York, United States",
                shortLabel = "New York, NY",
                latitude = 40.7128,
                longitude = -74.0060,
                timeZoneId = "America/New_York",
                countryCode = "US",
                adminRegion = "New York",
                source = GeocodingSource.LOCAL_GAZETTEER
            )
        }

        // 1. Direct coordinate string ("32.2988° N, 90.1848° W")
        BirthChartCalculator.tryParseExplicitCoordinates(trimmed)?.let { (lat, lon) ->
            return GeocodedLocation(
                query = trimmed,
                displayName = "${"%.4f".format(Locale.US, lat)}°, ${"%.4f".format(Locale.US, lon)}°",
                shortLabel = trimmed,
                latitude = lat,
                longitude = lon,
                timeZoneId = null,
                source = GeocodingSource.EXPLICIT_COORDINATES
            )
        }

        val cacheKey = normalizeKey(trimmed)
        if (!forceRefresh) {
            memoryCache[cacheKey]?.let { cached ->
                BirthChartCalculator.registerResolvedLocation(
                    query = trimmed,
                    latitude = cached.latitude,
                    longitude = cached.longitude,
                    timeZoneId = cached.timeZoneId
                )
                return cached
            }
        }

        // 2. Query precise remote geocoding APIs in parallel on IO dispatcher
        val remoteBest = withContext(Dispatchers.IO) {
            resolveViaRemoteApis(trimmed)
        }
        if (remoteBest != null) {
            registerResolved(trimmed, cacheKey, remoteBest, context)
            return remoteBest
        }

        // 3. Fallback to Android platform Geocoder if available
        if (context != null) {
            val platformMatch = withContext(Dispatchers.IO) {
                resolveViaAndroidGeocoder(trimmed, context)
            }
            if (platformMatch != null) {
                registerResolved(trimmed, cacheKey, platformMatch, context)
                return platformMatch
            }
        }

        // 4. Fallback to offline verified gazetteer
        val localKnown = BirthChartCalculator.resolveKnownCoordinatesOrNull(trimmed)
        if (localKnown != null) {
            val tz = BirthChartCalculator.resolveTimeZoneId(trimmed, localKnown.second)
            val fallbackLoc = GeocodedLocation(
                query = trimmed,
                displayName = trimmed,
                shortLabel = trimmed,
                latitude = localKnown.first,
                longitude = localKnown.second,
                timeZoneId = tz,
                source = GeocodingSource.LOCAL_GAZETTEER
            )
            memoryCache[cacheKey] = fallbackLoc
            return fallbackLoc
        }

        val finalFallback = BirthChartCalculator.resolveCoordinates(trimmed)
        return GeocodedLocation(
            query = trimmed,
            displayName = trimmed,
            shortLabel = trimmed,
            latitude = finalFallback.first,
            longitude = finalFallback.second,
            timeZoneId = BirthChartCalculator.resolveTimeZoneId(trimmed, finalFallback.second),
            source = GeocodingSource.APPROXIMATE_FALLBACK
        )
    }

    /**
     * Searches for multiple candidate places using Nominatim + Open-Meteo Geocoding APIs,
     * returning ranked, deduplicated results for map search dropdowns.
     */
    suspend fun searchPlaces(
        rawQuery: String,
        context: Context? = null,
        limit: Int = 6
    ): List<GeocodedLocation> {
        if (context != null) warmCache(context)
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) return emptyList()

        BirthChartCalculator.tryParseExplicitCoordinates(trimmed)?.let { (lat, lon) ->
            return listOf(
                GeocodedLocation(
                    query = trimmed,
                    displayName = "Coordinates (${"%.4f".format(Locale.US, lat)}°, ${"%.4f".format(Locale.US, lon)}°)",
                    shortLabel = trimmed,
                    latitude = lat,
                    longitude = lon,
                    source = GeocodingSource.EXPLICIT_COORDINATES
                )
            )
        }

        val cacheKey = normalizeKey(trimmed)
        searchCache[cacheKey]?.let { return it.take(limit) }

        val candidates = withContext(Dispatchers.IO) {
            fetchRankedCandidates(trimmed).toMutableList()
        }

        // If remote APIs returned few/no hits (e.g. rate-limited, offline, or obscure village),
        // supplement with Android Platform Geocoder and verified offline gazetteer matches.
        if (candidates.isEmpty() && context != null) {
            val androidHits = withContext(Dispatchers.IO) {
                resolveMultiViaAndroidGeocoder(trimmed, context, limit)
            }
            candidates.addAll(androidHits)
        }
        if (candidates.isEmpty()) {
            BirthChartCalculator.resolveKnownCoordinatesOrNull(trimmed)?.let { (lat, lon) ->
                val tz = BirthChartCalculator.resolveTimeZoneId(trimmed, lon)
                candidates.add(
                    GeocodedLocation(
                        query = trimmed,
                        displayName = trimmed,
                        shortLabel = trimmed,
                        latitude = lat,
                        longitude = lon,
                        timeZoneId = tz,
                        source = GeocodingSource.LOCAL_GAZETTEER
                    )
                )
            }
        }

        val deduplicated = deduplicateLocations(candidates).take(limit)
        if (deduplicated.isNotEmpty()) {
            searchCache[cacheKey] = deduplicated
            val best = deduplicated.first()
            registerResolved(trimmed, cacheKey, best, context)
        }
        return deduplicated
    }

    /**
     * Reverse-geocodes exact phone GPS coordinates into a human-readable city/region/country label
     * and IANA timezone, falling back to Android Geocoder and coordinate formatting if offline.
     */
    suspend fun reverseGeocode(
        lat: Double,
        lon: Double,
        context: Context? = null
    ): GeocodedLocation {
        if (context != null) warmCache(context)
        val coordLabel = "${"%.4f".format(Locale.US, lat)}°, ${"%.4f".format(Locale.US, lon)}°"

        // 1. Try Nominatim reverse endpoint
        val remotePlace = withContext(Dispatchers.IO) {
            withTimeoutOrNull(4_500L) {
                runCatching { nominatimApi.reverse(lat = lat, lon = lon) }.getOrNull()
            }
        }
        if (remotePlace != null) {
            val addr = remotePlace.address
            val locality = addr?.city ?: addr?.town ?: addr?.village ?: addr?.municipality
                ?: addr?.suburb ?: addr?.hamlet ?: addr?.county ?: remotePlace.name
            val region = addr?.state ?: addr?.region
            val country = addr?.country
            val cc = addr?.countryCode?.uppercase(Locale.US)
            val shortLabel = listOfNotNull(
                locality?.takeIf { it.isNotBlank() },
                region?.takeIf { it.isNotBlank() } ?: country?.takeIf { it.isNotBlank() }
            ).distinct().joinToString(", ").ifBlank { coordLabel }
            val fullDisplay = listOfNotNull(
                locality?.takeIf { it.isNotBlank() },
                region?.takeIf { it.isNotBlank() },
                country?.takeIf { it.isNotBlank() }
            ).distinct().joinToString(", ").ifBlank { remotePlace.displayName ?: shortLabel }
            val tz = BirthChartCalculator.resolveTimeZoneId(fullDisplay, lon)
            val resolved = GeocodedLocation(
                query = coordLabel,
                displayName = fullDisplay,
                shortLabel = shortLabel,
                latitude = lat,
                longitude = lon,
                timeZoneId = tz,
                countryCode = cc,
                adminRegion = region,
                source = GeocodingSource.DEVICE_GPS
            )
            BirthChartCalculator.registerResolvedLocation(shortLabel, lat, lon, tz)
            BirthChartCalculator.registerResolvedLocation(fullDisplay, lat, lon, tz)
            return resolved
        }

        // 2. Try Android platform reverse Geocoder
        if (context != null) {
            val androidAddr = withContext(Dispatchers.IO) {
                reverseViaAndroidGeocoder(lat, lon, context)
            }
            if (androidAddr != null) {
                BirthChartCalculator.registerResolvedLocation(androidAddr.shortLabel, lat, lon, androidAddr.timeZoneId)
                BirthChartCalculator.registerResolvedLocation(androidAddr.displayName, lat, lon, androidAddr.timeZoneId)
                return androidAddr
            }
        }

        // 3. Offline coordinate + timezone fallback
        val tz = BirthChartCalculator.resolveTimeZoneId(coordLabel, lon)
        return GeocodedLocation(
            query = coordLabel,
            displayName = "GPS Coordinates ($coordLabel)",
            shortLabel = coordLabel,
            latitude = lat,
            longitude = lon,
            timeZoneId = tz,
            source = GeocodingSource.DEVICE_GPS
        )
    }

    /**
     * Synchronous check for any API-resolved location already cached in memory.
     */
    fun getCachedLocationOrNull(rawQuery: String): GeocodedLocation? {
        val key = normalizeKey(rawQuery)
        return memoryCache[key]
    }

    private fun registerResolved(
        rawQuery: String,
        cacheKey: String,
        location: GeocodedLocation,
        context: Context?
    ) {
        memoryCache[cacheKey] = location
        BirthChartCalculator.registerResolvedLocation(
            query = rawQuery,
            latitude = location.latitude,
            longitude = location.longitude,
            timeZoneId = location.timeZoneId
        )
        persistLocation(context, cacheKey, location)
    }

    private suspend fun resolveViaRemoteApis(query: String): GeocodedLocation? {
        val ranked = fetchRankedCandidates(query)
        return ranked.firstOrNull()
    }

    private suspend fun fetchRankedCandidates(rawQuery: String): List<GeocodedLocation> = coroutineScope {
        val hints = parseQueryHints(rawQuery)

        val nominatimDeferred = async {
            withTimeoutOrNull(5_500L) {
                try {
                    nominatimApi.search(query = expandUsStateInQuery(rawQuery), limit = 8)
                } catch (_: Exception) {
                    emptyList()
                }
            }.orEmpty()
        }

        val openMeteoDeferred = async {
            withTimeoutOrNull(4_500L) {
                try {
                    val primaryName = hints.cityPart.ifBlank { rawQuery.trim() }
                    val res = openMeteoApi.search(name = primaryName, count = 10).results.orEmpty()
                    if (res.isEmpty() && primaryName != rawQuery.trim()) {
                        openMeteoApi.search(name = rawQuery.trim(), count = 10).results.orEmpty()
                    } else {
                        res
                    }
                } catch (_: Exception) {
                    emptyList()
                }
            }.orEmpty()
        }

        val nominatimRaw = nominatimDeferred.await()
        val openMeteoRaw = openMeteoDeferred.await()

        val scored = mutableListOf<Pair<Double, GeocodedLocation>>()

        // Convert Open-Meteo results first so we can also match exact IANA timezones to Nominatim hits
        val openMeteoLocations = openMeteoRaw.mapNotNull { dto ->
            val lat = dto.latitude
            val lon = dto.longitude
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return@mapNotNull null
            val display = listOfNotNull(
                dto.name.takeIf { it.isNotBlank() },
                dto.admin1?.takeIf { it.isNotBlank() },
                dto.country?.takeIf { it.isNotBlank() }
            ).joinToString(", ")
            val short = listOfNotNull(
                dto.name.takeIf { it.isNotBlank() },
                dto.admin1?.takeIf { it.isNotBlank() } ?: dto.country?.takeIf { it.isNotBlank() }
            ).joinToString(", ")
            GeocodedLocation(
                query = rawQuery,
                displayName = display.ifBlank { rawQuery },
                shortLabel = short.ifBlank { dto.name },
                latitude = lat,
                longitude = lon,
                timeZoneId = dto.timezone,
                countryCode = dto.countryCode?.uppercase(Locale.US),
                adminRegion = dto.admin1,
                source = GeocodingSource.OPEN_METEO_API
            ) to dto
        }

        for (dto in nominatimRaw) {
            val lat = dto.lat.toDoubleOrNull() ?: continue
            val lon = dto.lon.toDoubleOrNull() ?: continue
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) continue

            val addr = dto.address
            val cityName = addr?.city ?: addr?.town ?: addr?.village ?: addr?.municipality
                ?: addr?.hamlet ?: addr?.suburb ?: dto.name ?: rawQuery.substringBefore(",").trim()
            val state = addr?.state ?: addr?.region
            val country = addr?.country
            val cc = addr?.countryCode?.uppercase(Locale.US)
            val shortLabel = listOfNotNull(
                cityName.takeIf { it.isNotBlank() },
                state?.takeIf { it.isNotBlank() } ?: country?.takeIf { it.isNotBlank() }
            ).joinToString(", ")

            // Enrich timezone from nearby Open-Meteo result (< 60 km) if available
            val nearbyTz = openMeteoLocations
                .firstOrNull { (omLoc, _) -> haversineKm(lat, lon, omLoc.latitude, omLoc.longitude) < 60.0 }
                ?.first?.timeZoneId

            val loc = GeocodedLocation(
                query = rawQuery,
                displayName = dto.displayName ?: shortLabel,
                shortLabel = shortLabel.ifBlank { cityName },
                latitude = lat,
                longitude = lon,
                timeZoneId = nearbyTz,
                countryCode = cc,
                adminRegion = state,
                source = GeocodingSource.NOMINATIM_API
            )
            val score = scoreNominatimCandidate(dto, loc, hints)
            scored.add(score to loc)
        }

        for ((loc, dto) in openMeteoLocations) {
            val score = scoreOpenMeteoCandidate(dto, loc, hints)
            scored.add(score to loc)
        }

        scored
            .sortedByDescending { it.first }
            .map { it.second }
    }

    private data class QueryHints(
        val fullNormalized: String,
        val cityPart: String,
        val regionTokens: Set<String>,
        val expandedStateNames: Set<String>
    )

    private fun parseQueryHints(rawQuery: String): QueryHints {
        val parts = rawQuery.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val cityPart = parts.firstOrNull() ?: rawQuery.trim()
        val trailing = if (parts.size > 1) parts.drop(1).joinToString(" ") else ""
        val allNorm = normalizeKey(rawQuery)
        val trailingTokens = normalizeKey(trailing).split(" ").filter { it.isNotBlank() }.toMutableSet()
        val allTokens = allNorm.split(" ").filter { it.isNotBlank() }
        if (trailingTokens.isEmpty() && allTokens.size >= 2) {
            trailingTokens.addAll(allTokens.drop(1))
        }

        val expandedStates = mutableSetOf<String>()
        for (tok in trailingTokens) {
            usStateAbbrToName[tok]?.let { expandedStates.add(it) }
            usStateNameToAbbr[tok]?.let { expandedStates.add(tok) }
        }
        val normTrailing = normalizeKey(trailing)
        for ((stateName, abbr) in usStateNameToAbbr) {
            if (normTrailing.contains(stateName)) {
                expandedStates.add(stateName)
                expandedStates.add(abbr)
            }
        }
        return QueryHints(
            fullNormalized = allNorm,
            cityPart = cityPart,
            regionTokens = trailingTokens,
            expandedStateNames = expandedStates
        )
    }

    private fun expandUsStateInQuery(rawQuery: String): String {
        val parts = rawQuery.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.size == 2) {
            val secondNorm = normalizeKey(parts[1])
            val expanded = usStateAbbrToName[secondNorm]
            if (expanded != null) {
                val proper = expanded.split(" ").joinToString(" ") { w ->
                    w.replaceFirstChar { it.uppercaseChar() }
                }
                return "${parts[0]}, $proper, USA"
            }
        }
        return rawQuery.trim()
    }

    private fun scoreNominatimCandidate(
        dto: NominatimPlaceDto,
        loc: GeocodedLocation,
        hints: QueryHints
    ): Double {
        var score = 100.0 + ((dto.importance ?: 0.3) * 40.0)
        val cityNorm = normalizeKey(hints.cityPart)
        val placeNorm = normalizeKey(
            dto.address?.city ?: dto.address?.town ?: dto.address?.village
                ?: dto.address?.municipality ?: dto.name ?: loc.shortLabel
        )
        val stateNorm = normalizeKey(loc.adminRegion.orEmpty())
        val displayNorm = normalizeKey(loc.displayName)
        val ccNorm = loc.countryCode?.lowercase(Locale.US).orEmpty()

        if (placeNorm == cityNorm) {
            score += 65.0
        } else if (placeNorm.startsWith(cityNorm) && cityNorm.length >= 3) {
            score += 25.0
        } else if (displayNorm.contains(cityNorm)) {
            score += 10.0
        }

        // Strongly reward matching requested state/region (e.g., "Mississippi" / "MS")
        if (hints.expandedStateNames.isNotEmpty()) {
            val stateMatched = hints.expandedStateNames.any { target ->
                stateNorm == target || stateNorm.contains(target) || displayNorm.contains(target)
            }
            score += if (stateMatched) 140.0 else -90.0
        } else {
            for (tok in hints.regionTokens) {
                if (tok.length >= 2 && (displayNorm.contains(tok) || ccNorm == tok)) {
                    score += 55.0
                }
            }
        }

        // Prefer cities/towns/villages over administrative boundaries or roads if tied
        when (dto.addressType ?: dto.type) {
            "city", "town", "village", "municipality", "administrative" -> score += 18.0
            "suburb", "neighbourhood", "hamlet" -> score += 12.0
        }
        return score
    }

    private fun scoreOpenMeteoCandidate(
        dto: OpenMeteoPlaceDto,
        loc: GeocodedLocation,
        hints: QueryHints
    ): Double {
        val pop = (dto.population ?: 0).coerceAtLeast(0)
        var score = 88.0 + kotlin.math.ln((pop + 100).toDouble()) * 3.0
        val cityNorm = normalizeKey(hints.cityPart)
        val nameNorm = normalizeKey(dto.name)
        val adminNorm = normalizeKey(dto.admin1.orEmpty())
        val countryNorm = normalizeKey(dto.country.orEmpty())
        val ccNorm = dto.countryCode?.lowercase(Locale.US).orEmpty()

        if (nameNorm == cityNorm) {
            score += 60.0
        } else if (nameNorm.startsWith(cityNorm) && cityNorm.length >= 3) {
            score += 20.0
        }

        if (hints.expandedStateNames.isNotEmpty()) {
            val stateMatched = hints.expandedStateNames.any { target ->
                adminNorm == target || adminNorm.contains(target)
            }
            score += if (stateMatched) 140.0 else -90.0
        } else {
            for (tok in hints.regionTokens) {
                if (tok.length >= 2 && (adminNorm.contains(tok) || countryNorm.contains(tok) || ccNorm == tok)) {
                    score += 55.0
                }
            }
        }

        return score
    }

    private fun deduplicateLocations(sorted: List<GeocodedLocation>): List<GeocodedLocation> {
        val result = mutableListOf<GeocodedLocation>()
        for (candidate in sorted) {
            val isDuplicate = result.any { existing ->
                haversineKm(existing.latitude, existing.longitude, candidate.latitude, candidate.longitude) < 8.0
            }
            if (!isDuplicate) {
                result.add(candidate)
            }
        }
        return result
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveViaAndroidGeocoder(query: String, context: Context): GeocodedLocation? {
        return resolveMultiViaAndroidGeocoder(query, context, maxResults = 1).firstOrNull()
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveMultiViaAndroidGeocoder(
        query: String,
        context: Context,
        maxResults: Int = 5
    ): List<GeocodedLocation> {
        return try {
            if (!Geocoder.isPresent()) return emptyList()
            val geocoder = Geocoder(context, Locale.US)
            val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine { cont ->
                        try {
                            geocoder.getFromLocationName(query, maxResults, object : Geocoder.GeocodeListener {
                                override fun onGeocode(results: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(results)
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(emptyList())
                                }
                            })
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    }
                }.orEmpty()
            } else {
                geocoder.getFromLocationName(query, maxResults).orEmpty()
            }

            addresses.mapNotNull { best ->
                if (!best.hasLatitude() || !best.hasLongitude() ||
                    abs(best.latitude) > 90.0 || abs(best.longitude) > 180.0
                ) {
                    return@mapNotNull null
                }
                addressToGeocodedLocation(best, query, GeocodingSource.ANDROID_GEOCODER)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseViaAndroidGeocoder(
        lat: Double,
        lon: Double,
        context: Context
    ): GeocodedLocation? {
        return try {
            if (!Geocoder.isPresent()) return null
            val geocoder = Geocoder(context, Locale.US)
            val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine { cont ->
                        try {
                            geocoder.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                                override fun onGeocode(results: MutableList<Address>) {
                                    if (cont.isActive) cont.resume(results)
                                }

                                override fun onError(errorMessage: String?) {
                                    if (cont.isActive) cont.resume(emptyList())
                                }
                            })
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    }
                }.orEmpty()
            } else {
                geocoder.getFromLocation(lat, lon, 1).orEmpty()
            }

            val best = addresses.firstOrNull() ?: return null
            val coordLabel = "${"%.4f".format(Locale.US, lat)}°, ${"%.4f".format(Locale.US, lon)}°"
            addressToGeocodedLocation(best, coordLabel, GeocodingSource.DEVICE_GPS, overrideLat = lat, overrideLon = lon)
        } catch (_: Exception) {
            null
        }
    }

    private fun addressToGeocodedLocation(
        best: Address,
        query: String,
        source: GeocodingSource,
        overrideLat: Double? = null,
        overrideLon: Double? = null
    ): GeocodedLocation {
        val lat = overrideLat ?: best.latitude
        val lon = overrideLon ?: best.longitude
        val locality = best.locality ?: best.subLocality ?: best.subAdminArea ?: best.adminArea ?: best.countryName ?: query
        val region = best.adminArea
        val country = best.countryName
        val display = listOfNotNull(locality, region, country).distinct().joinToString(", ")
        val short = listOfNotNull(locality, region ?: country).distinct().joinToString(", ")

        return GeocodedLocation(
            query = query,
            displayName = display.ifBlank { query },
            shortLabel = short.ifBlank { query },
            latitude = lat,
            longitude = lon,
            timeZoneId = BirthChartCalculator.resolveTimeZoneId(
                listOfNotNull(locality, region, country, query).joinToString(", "),
                lon
            ),
            countryCode = best.countryCode,
            adminRegion = region,
            source = source
        )
    }
}
