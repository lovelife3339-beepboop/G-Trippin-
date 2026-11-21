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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.AstrocartographyEngine
import com.example.astro.CityLocation
import com.example.ui.theme.*

/**
 * Interactive "Transport to Place of Interest" Sheet.
 * Allows users to choose any cosmic destination, immediately teleport the map,
 * and receive a full breakdown of the location's pros and cons in brunch language.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransportToPlaceSheet(
    onSelectCity: (CityLocation) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("All") }

    val categories = listOf("All", "Career & Fame 👑", "Love & Romance 💖", "Sanctuary & Rest 🧘", "Creative & Wild ⚡️")

    val allCities = AstrocartographyEngine.popularCities

    val filteredList = remember(searchQuery, selectedCategoryFilter) {
        allCities.filter { city ->
            val matchesQuery = searchQuery.isBlank() ||
                    city.name.contains(searchQuery, ignoreCase = true) ||
                    city.country.contains(searchQuery, ignoreCase = true) ||
                    city.description.contains(searchQuery, ignoreCase = true)

            val matchesCat = when (selectedCategoryFilter) {
                "Career & Fame 👑" -> city.environmentType == "Markets" || listOf("Kyoto", "Tokyo", "London", "New York", "Zurich").contains(city.name)
                "Love & Romance 💖" -> listOf("Florence", "Paris", "Vienna", "Rio de Janeiro", "Barcelona").contains(city.name)
                "Sanctuary & Rest 🧘" -> city.environmentType == "Shores" || city.environmentType == "Valleys" || listOf("Sedona", "Bali (Ubud)", "Honolulu").contains(city.name)
                "Creative & Wild ⚡️" -> city.environmentType == "Kitchens" || listOf("Reykjavik", "Berlin", "San Francisco").contains(city.name)
                else -> true
            }

            matchesQuery && matchesCat
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("transport_to_place_sheet")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                Column {
                    Text(
                        text = "Transport to Place of Interest",
                        color = TextWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Teleport the map & get a full pros & cons breakdown",
                        color = GoldLight,
                        fontSize = 12.sp
                    )
                }
            }

            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextWhite)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search destination (e.g. Kyoto, Lisbon, Paris...)", fontSize = 14.sp) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = GoldPrimary)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = TextMuted)
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GoldPrimary,
                unfocusedBorderColor = CosmicBorder,
                focusedContainerColor = CosmicDarkSurfaceVariant,
                unfocusedContainerColor = CosmicDarkSurfaceVariant
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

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

        Spacer(modifier = Modifier.height(14.dp))

        // Cities List
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 420.dp)
        ) {
            items(filteredList, key = { "${it.name}_${it.country}" }) { city ->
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
                                text = "${city.name}, ${city.country}",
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
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Transport", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
