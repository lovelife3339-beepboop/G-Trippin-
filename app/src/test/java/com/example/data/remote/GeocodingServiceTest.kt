package com.example.data.remote

import com.example.astro.BirthChartCalculator
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GeocodingServiceTest {

    @Before
    fun setUp() {
        BirthChartCalculator.clearDynamicGeocodingCache()
        GeocodingService.resetToProductionDefaults()
    }

    @After
    fun tearDown() {
        BirthChartCalculator.clearDynamicGeocodingCache()
        GeocodingService.resetToProductionDefaults()
    }

    @Test
    fun geocode_nominatimAndOpenMeteo_accuratelyResolvesJacksonMississippiAndCachesIntoCalculator() = runTest {
        val mockClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val url = chain.request().url
                val host = url.host
                val jsonMedia = "application/json; charset=utf-8".toMediaType()

                if (host.contains("nominatim.openstreetmap.org")) {
                    val userAgent = chain.request().header("User-Agent").orEmpty()
                    assertTrue("Nominatim requests must include User-Agent", userAgent.isNotBlank())
                    val body = """
                        [
                          {
                            "lat": "42.245869",
                            "lon": "-84.401346",
                            "display_name": "Jackson, Jackson County, Michigan, United States",
                            "name": "Jackson",
                            "type": "city",
                            "addresstype": "city",
                            "importance": 0.62,
                            "address": {
                              "city": "Jackson",
                              "state": "Michigan",
                              "country": "United States",
                              "country_code": "us"
                            }
                          },
                          {
                            "lat": "32.2990021",
                            "lon": "-90.1847691",
                            "display_name": "Jackson, Hinds County, Mississippi, United States",
                            "name": "Jackson",
                            "type": "city",
                            "addresstype": "city",
                            "importance": 0.74,
                            "address": {
                              "city": "Jackson",
                              "county": "Hinds County",
                              "state": "Mississippi",
                              "country": "United States",
                              "country_code": "us"
                            }
                          }
                        ]
                    """.trimIndent()
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(body.toResponseBody(jsonMedia))
                        .build()
                } else {
                    val body = """
                        {
                          "results": [
                            {
                              "id": 4431410,
                              "name": "Jackson",
                              "latitude": 32.29876,
                              "longitude": -90.18481,
                              "country": "United States",
                              "country_code": "US",
                              "admin1": "Mississippi",
                              "timezone": "America/Chicago",
                              "population": 170674
                            }
                          ]
                        }
                    """.trimIndent()
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(body.toResponseBody(jsonMedia))
                        .build()
                }
            })
            .build()

        GeocodingService.configureForTesting(okHttpClient = mockClient)

        val result = GeocodingService.geocode("Jackson, MS")
        assertEquals(GeocodingSource.NOMINATIM_API, result.source)
        assertEquals(32.2990021, result.latitude, 0.0005)
        assertEquals(-90.1847691, result.longitude, 0.0005)
        assertEquals("America/Chicago", result.timeZoneId)
        assertEquals("Mississippi", result.adminRegion)

        val syncCoords = BirthChartCalculator.resolveCoordinates("Jackson, MS")
        assertEquals(result.latitude, syncCoords.first, 0.0001)
        assertEquals(result.longitude, syncCoords.second, 0.0001)
    }

    @Test
    fun geocode_fallsBackToOpenMeteoWhenNominatimUnavailable_andUpdatesBirthChartCalculator() = runTest {
        val mockClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val host = chain.request().url.host
                val jsonMedia = "application/json; charset=utf-8".toMediaType()
                if (host.contains("nominatim.openstreetmap.org")) {
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(503)
                        .message("Service Unavailable")
                        .body("{}".toResponseBody(jsonMedia))
                        .build()
                } else {
                    val body = """
                        {
                          "results": [
                            {
                              "id": 4434625,
                              "name": "Madison",
                              "latitude": 43.07305,
                              "longitude": -89.40123,
                              "country": "United States",
                              "country_code": "US",
                              "admin1": "Wisconsin",
                              "timezone": "America/Chicago",
                              "population": 269840
                            },
                            {
                              "id": 4434618,
                              "name": "Madison",
                              "latitude": 32.46181,
                              "longitude": -90.11536,
                              "country": "United States",
                              "country_code": "US",
                              "admin1": "Mississippi",
                              "timezone": "America/Chicago",
                              "population": 27747
                            }
                          ]
                        }
                    """.trimIndent()
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(body.toResponseBody(jsonMedia))
                        .build()
                }
            })
            .build()

        GeocodingService.configureForTesting(okHttpClient = mockClient)

        // Note: Madison, MS is NOT in the hardcoded knownCities dictionary, so previously
        // it would have landed at the state capital fallback or hash. Now Open-Meteo resolves it exactly!
        val result = GeocodingService.geocode("Madison, Mississippi")
        assertEquals(GeocodingSource.OPEN_METEO_API, result.source)
        assertEquals(32.46181, result.latitude, 0.0005)
        assertEquals(-90.11536, result.longitude, 0.0005)
        assertEquals("America/Chicago", result.timeZoneId)

        val chart = BirthChartCalculator.calculateChart(
            birthDate = "1995-06-21",
            birthTime = "14:30",
            birthCity = "Madison, Mississippi"
        )
        assertEquals(32.46181, chart.birthLatitude, 0.0005)
        assertEquals(-90.11536, chart.birthLongitude, 0.0005)
        assertEquals("America/Chicago", chart.timeZoneId)
    }

    @Test
    fun geocode_parsesExplicitCoordinatesDirectly() = runTest {
        val result = GeocodingService.geocode("32.2988° N, 90.1848° W")
        assertEquals(GeocodingSource.EXPLICIT_COORDINATES, result.source)
        assertEquals(32.2988, result.latitude, 0.0001)
        assertEquals(-90.1848, result.longitude, 0.0001)
    }

    @Test
    fun reverseGeocode_resolvesCityCountryAndTimezoneForGpsCoordinates() = runTest {
        val mockClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val path = chain.request().url.encodedPath
                val jsonMedia = "application/json; charset=utf-8".toMediaType()
                if (path.contains("reverse")) {
                    val body = """
                        {
                          "lat": "30.2672",
                          "lon": "-97.7431",
                          "display_name": "Austin, Travis County, Texas, United States",
                          "name": "Austin",
                          "address": {
                            "city": "Austin",
                            "state": "Texas",
                            "country": "United States",
                            "country_code": "us"
                          }
                        }
                    """.trimIndent()
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(body.toResponseBody(jsonMedia))
                        .build()
                } else {
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(404)
                        .message("Not Found")
                        .body("{}".toResponseBody(jsonMedia))
                        .build()
                }
            })
            .build()

        GeocodingService.configureForTesting(okHttpClient = mockClient)

        val reversed = GeocodingService.reverseGeocode(30.2672, -97.7431)
        assertEquals(GeocodingSource.DEVICE_GPS, reversed.source)
        assertEquals("Austin, Texas", reversed.shortLabel)
        assertEquals("Austin, Texas, United States", reversed.displayName)
        assertEquals(30.2672, reversed.latitude, 0.0001)
        assertEquals(-97.7431, reversed.longitude, 0.0001)
    }

    @Test
    fun searchPlacesAndEngineSearch_matchCountriesAndCommaSeparatedCityQueries() = runTest {
        val offlineClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val jsonMedia = "application/json; charset=utf-8".toMediaType()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(503)
                    .message("Offline")
                    .body("{}".toResponseBody(jsonMedia))
                    .build()
            })
            .build()

        GeocodingService.configureForTesting(okHttpClient = offlineClient)

        // Even offline, searching a country resolves a verified gazetteer hit
        val countryHits = GeocodingService.searchPlaces("Nigeria")
        assertTrue("Expected offline country search hit for Nigeria", countryHits.isNotEmpty())
        assertEquals(GeocodingSource.LOCAL_GAZETTEER, countryHits.first().source)

        // Local search matches country aliases and "City, Country" queries
        val usHits = com.example.astro.AstrocartographyEngine.searchLocations("United States")
        assertTrue("Expected United States alias to match USA cities", usHits.any { it.country == "USA" })

        val commaHits = com.example.astro.AstrocartographyEngine.searchLocations("Kyoto, Japan")
        assertTrue("Expected comma query 'Kyoto, Japan' to match Kyoto", commaHits.any { it.name == "Kyoto" })
    }
}
