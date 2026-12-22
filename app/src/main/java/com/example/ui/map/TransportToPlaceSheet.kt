package com.example.ui.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AstrocartographyEngine
import com.example.astro.CityLocation
import com.example.astro.SettlementTier
import com.example.data.remote.GeocodingService
import com.example.ui.theme.*
import com.example.util.rememberDeviceGpsRequester
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Interactive "Transport to Place of Interest" Sheet.
 * Searches curated major cities, towns/suburbs, live global Geocoding API results
 * (for any country/city worldwide), and phone GPS detail coordinates.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransportToPlaceSheet(
    onSelectCity: (CityLocation) -> Unit,
    onUsePhoneGps: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var remoteHits by remember { mutableStateOf<List<CityLocation>>(emptyList()) }
    var isSearchingRemote by remember { mutableStateOf(false) }

    val fallbackGpsRequester = rememberDeviceGpsRequester(
        onResult = { gps ->
            val gpsCity = CityLocation(
                name = gps.geocodedLocation.shortLabel,
                country = gps.geocodedLocation.countryCode ?: gps.geocodedLocation.adminRegion ?: "GPS",
                latitude = gps.latitude,
                longitude = gps.longitude,
                environmentType = "Phone GPS",
                description = "${gps.geocodedLocation.displayName} (${gps.formattedCoordinates})",
                tier = SettlementTier.SMALL_TOWN
            )
            onSelectCity(gpsCity)
        }
    )

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            remoteHits = emptyList()
            isSearchingRemote = false
            return@LaunchedEffect
        }
        isSearchingRemote = true
        delay(320L)
        val places = GeocodingService.searchPlaces(q, context = context, limit = 6)
        if (searchQuery.trim() == q) {
            remoteHits = places.map { geo ->
                CityLocation(
                    name = geo.shortLabel,
                    country = geo.countryCode ?: geo.adminRegion ?: "",
                    latitude = geo.latitude,
                    longitude = geo.longitude,
                    environmentType = "Geocoded",
                    description = "${geo.displayName} (${"%.4f".format(geo.latitude)}°, ${"%.4f".format(geo.longitude)}°)",
                    tier = SettlementTier.SMALL_TOWN,
                    metroArea = geo.source.label
                )
            }
            isSearchingRemote = false
        }
    }

    val categories = listOf("All", "Career & Fame 👑", "Love & Romance 💖", "Sanctuary & Rest 🧘", "Creative & Wild ⚡️")

    val allCities = AstrocartographyEngine.allLocations

    val filteredList = remember(searchQuery, selectedCategoryFilter, remoteHits) {
        val localFiltered = if (searchQuery.isNotBlank()) {
            AstrocartographyEngine.searchLocations(searchQuery, includeTownsAndSuburbs = true)
        } else {
            allCities
        }.filter { city ->
            val matchesCat = when (selectedCategoryFilter) {
                "Career & Fame 👑" -> city.environmentType == "Markets" || listOf("Kyoto", "Tokyo", "London", "New York", "Zurich").contains(city.name)
                "Love & Romance 💖" -> listOf("Florence", "Paris", "Vienna", "Rio de Janeiro", "Barcelona").contains(city.name)
                "Sanctuary & Rest 🧘" -> city.environmentType == "Shores" || city.environmentType == "Valleys" || listOf("Sedona", "Bali (Ubud)", "Honolulu").contains(city.name)
                "Creative & Wild ⚡️" -> city.environmentType == "Kitchens" || listOf("Reykjavik", "Berlin", "San Francisco").contains(city.name)
                else -> true
            }
            matchesCat
        }

        if (searchQuery.isBlank()) {
            localFiltered
        } else {
            val merged = localFiltered.toMutableList()
            for (remote in remoteHits) {
                val close = merged.any {
                    abs(it.latitude - remote.latitude) < 0.08 && abs(it.longitude - remote.longitude) < 0.08
                }
                if (!close) merged.add(remote)
            }
            merged
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("transport_to_place_sheet")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(GoldPrimary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🚀", fontSize = 22.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Transport to Place of Interest",
                        color = TextWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Search any country/city or lock onto phone GPS",
                        color = GoldLight,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextWhite)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search any country, city, or town...", fontSize = 14.sp) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = GoldPrimary)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = TextMuted)
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = { focusManager.clearFocus() }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoldPrimary,
                unfocusedBorderColor = CosmicBorder,
                focusedContainerColor = CosmicDarkSurfaceVariant,
                unfocusedContainerColor = CosmicDarkSurfaceVariant
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // One-tap Phone GPS Coordinate Option
        OutlinedButton(
            onClick = {
                focusManager.clearFocus()
                if (onUsePhoneGps != null) {
                    onUsePhoneGps()
                } else {
                    fallbackGpsRequester.requestGps()
                }
            },
            border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.7f)),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("transport_use_gps_button")
        ) {
            if (fallbackGpsRequester.isLocating) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldEarth)
            } else {
                Icon(Icons.Filled.MyLocation, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Use Phone GPS for Exact Coordinates",
                color = EmeraldEarth,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Category Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categories) { cat ->
                val isSel = selectedCategoryFilter == cat
                FilterChip(
                    selected = isSel,
                    onClick = { selectedCategoryFilter = cat },
                    label = { Text(cat, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldPrimary.copy(alpha = 0.25f),
                        selectedLabelColor = GoldLight
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isSearchingRemote && filteredList.isEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = GoldPrimary)
                Text("Searching countries & cities worldwide...", color = TextMuted, fontSize = 12.sp)
            }
        }

        // Cities List
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 400.dp)
        ) {
            items(
                filteredList,
                key = { "${it.name}_${it.country}_${"%.3f".format(it.latitude)}_${"%.3f".format(it.longitude)}" }
            ) { city ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                    border = BorderStroke(1.dp, CosmicBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCity(city) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MysticViolet.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.FlightTakeoff, contentDescription = null, tint = MysticViolet, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (city.country.isNotBlank()) "${city.name}, ${city.country}" else city.name,
                                color = TextWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = city.description,
                                color = TextMuted,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onSelectCity(city) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = CosmicDarkBackground
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Transport", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
