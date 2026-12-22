package com.example.ui.inquiries

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LocationInquiry
import com.example.data.model.UserList
import com.example.ui.theme.*

import com.example.data.local.OfflineLocationPack
import com.example.data.local.OfflinePackRepository
import com.example.data.model.UserProfile
import com.example.ui.compare.LocationComparisonDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedInquiriesScreen(
    inquiries: List<LocationInquiry>,
    userLists: List<UserList>,
    userProfile: UserProfile? = null,
    offlinePacks: List<OfflineLocationPack> = emptyList(),
    onUpdateInquiry: (LocationInquiry) -> Unit,
    onDeleteInquiry: (String) -> Unit,
    onAskAiForLocation: (LocationInquiry) -> Unit,
    onAskAiComparison: ((locA: LocationInquiry, locB: LocationInquiry, compNotes: String) -> Unit)? = null,
    onOpenLocationProfile: (LocationInquiry) -> Unit = {},
    onOpenOfflinePack: ((OfflineLocationPack) -> Unit)? = null,
    onNavigateToMap: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedListFilter by remember { mutableStateOf<String?>(null) }
    var onlyOfflineFilter by remember { mutableStateOf(false) }
    var inquiryToEditNotes by remember { mutableStateOf<LocationInquiry?>(null) }
    var expandedInquiryId by remember { mutableStateOf<String?>(null) }
    var showComparisonDialog by remember { mutableStateOf(false) }
    var comparisonStartingA by remember { mutableStateOf<LocationInquiry?>(null) }

    val offlineKeys = remember(offlinePacks) { offlinePacks.map { it.locationKey }.toSet() }

    val filteredInquiries = remember(inquiries, searchQuery, selectedListFilter, onlyOfflineFilter, offlineKeys) {
        inquiries.filter { inq ->
            val matchesSearch = searchQuery.isBlank() ||
                inq.locationName.contains(searchQuery, ignoreCase = true) ||
                inq.topLine.contains(searchQuery, ignoreCase = true) ||
                (inq.userNotes?.contains(searchQuery, ignoreCase = true) == true)

            val matchesList = selectedListFilter == null || inq.listIds.contains(selectedListFilter)
            val key = OfflinePackRepository.buildLocationKey(inq.locationName, inq.latitude, inq.longitude)
            val matchesOffline = !onlyOfflineFilter || key in offlineKeys

            matchesSearch && matchesList && matchesOffline
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicDarkBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Saved Inquiries & Readings",
                        color = GoldLight,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${inquiries.size} locations analyzed for travel & relocation resonance",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                }

                if (inquiries.size >= 2) {
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = {
                            comparisonStartingA = null
                            showComparisonDialog = true
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MysticViolet.copy(alpha = 0.25f),
                            contentColor = GoldLight
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("compare_button")
                    ) {
                        Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compare", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter saved locations or notes...", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = GoldPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = TextMuted)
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

            // List & Offline Pack Filter Chips
            if (userLists.isNotEmpty() || offlinePacks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedListFilter == null && !onlyOfflineFilter,
                        onClick = {
                            selectedListFilter = null
                            onlyOfflineFilter = false
                        },
                        label = { Text("All Lists") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = CosmicDarkBackground
                        )
                    )

                    if (offlinePacks.isNotEmpty()) {
                        FilterChip(
                            selected = onlyOfflineFilter,
                            onClick = { onlyOfflineFilter = !onlyOfflineFilter },
                            label = { Text("Offline Packs (${offlinePacks.size})") },
                            leadingIcon = { Icon(Icons.Filled.OfflinePin, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldEarth,
                                selectedLabelColor = CosmicDarkBackground
                            ),
                            modifier = Modifier.testTag("filter_offline_packs_chip")
                        )
                    }

                    userLists.forEach { list ->
                        FilterChip(
                            selected = selectedListFilter == list.id,
                            onClick = {
                                selectedListFilter = if (selectedListFilter == list.id) null else list.id
                            },
                            label = { Text(list.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MysticViolet,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            val matchingOfflinePacks = remember(offlinePacks, searchQuery) {
                offlinePacks.filter { pack ->
                    searchQuery.isBlank() ||
                        pack.locationName.contains(searchQuery, ignoreCase = true) ||
                        pack.topLine.contains(searchQuery, ignoreCase = true) ||
                        pack.brunchVerdict.contains(searchQuery, ignoreCase = true)
                }
            }

            if (onlyOfflineFilter && matchingOfflinePacks.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(matchingOfflinePacks, key = { it.locationKey }) { pack ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenOfflinePack?.invoke(pack) }
                                .testTag("offline_pack_card_${pack.locationKey}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pack.locationName,
                                            color = TextWhite,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = pack.topLine,
                                            color = EmeraldEarth,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(EmeraldEarth.copy(alpha = 0.2f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "✈ ${pack.overallScore}/100",
                                            color = EmeraldEarth,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (pack.brunchVerdict.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = pack.brunchVerdict,
                                        color = TextMuted,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Tap to open offline flight dossier",
                                    color = GoldLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            } else if (filteredInquiries.isEmpty()) {
                if (inquiries.isEmpty() && matchingOfflinePacks.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Offline Flight Packs Ready Without Wi-Fi",
                                color = EmeraldEarth,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(matchingOfflinePacks, key = { it.locationKey }) { pack ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenOfflinePack?.invoke(pack) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.OfflinePin, contentDescription = null, tint = EmeraldEarth)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pack.locationName, color = TextWhite, fontWeight = FontWeight.Bold)
                                        Text(pack.topLine, color = TextMuted, fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("${pack.overallScore}/100", color = EmeraldEarth, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                Icons.Filled.Explore,
                                contentDescription = null,
                                tint = GoldPrimary.copy(alpha = 0.5f),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (inquiries.isEmpty()) "No Saved Inquiries" else "No matching locations",
                                color = TextWhite,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (inquiries.isEmpty()) "Explore the interactive map and tap any city or coordinate to save your readings!" else "Try a different search term or list filter.",
                                color = TextMuted,
                                fontSize = 13.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            if (inquiries.isEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onNavigateToMap,
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Open Map & Check Locations", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredInquiries, key = { it.id }) { inq ->
                        val isExpanded = expandedInquiryId == inq.id
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedInquiryId = if (isExpanded) null else inq.id
                                }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = inq.locationName,
                                            color = TextWhite,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = inq.topLine,
                                            color = GoldPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(GoldPrimary.copy(alpha = 0.2f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "${inq.resonanceScore}/100",
                                            color = GoldPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    IconButton(onClick = { onDeleteInquiry(inq.id) }) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = TextMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                // List tag pills
                                val assignedListNames = userLists.filter { inq.listIds.contains(it.id) }.map { it.name }
                                if (assignedListNames.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        assignedListNames.forEach { name ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF312E81))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(name, color = Color(0xFFC7D2FE), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }

                                val isPackCached = OfflinePackRepository.buildLocationKey(
                                    inq.locationName,
                                    inq.latitude,
                                    inq.longitude
                                ) in offlineKeys

                                if (inq.vibeChecks.isNotEmpty() || isPackCached) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isPackCached) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(EmeraldEarth.copy(alpha = 0.2f))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = "✈ Available Offline",
                                                    color = EmeraldEarth,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        if (inq.vibeChecks.isNotEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(RoseVenus.copy(alpha = 0.18f))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = "✨ ${inq.vibeChecks.size} Vibe Check${if (inq.vibeChecks.size == 1) "" else "s"}",
                                                    color = RoseVenus,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (!inq.userNotes.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Notes: ${inq.userNotes}",
                                        color = TextMuted,
                                        fontSize = 13.sp,
                                        maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedButton(
                                    onClick = { onOpenLocationProfile(inq) },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("open_inquiry_profile_${inq.id}")
                                ) {
                                    Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Full Location Profile • History & Vibe Checks",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = CosmicBorder)
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = inq.summary,
                                        color = TextWhite,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    )

                                    if (!inq.humanDesignInsights.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Human Design Alignment:",
                                            color = MysticViolet,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = inq.humanDesignInsights,
                                            color = Color(0xFFDDD6FE),
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { inquiryToEditNotes = inq },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Notes", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                        }

                                        // Social Media Aspect Sharing
                                        val context = androidx.compose.ui.platform.LocalContext.current
                                        OutlinedButton(
                                            onClick = {
                                                val shareIntent = android.content.Intent().apply {
                                                    action = android.content.Intent.ACTION_SEND
                                                    type = "text/plain"
                                                    putExtra(
                                                        android.content.Intent.EXTRA_SUBJECT,
                                                        "My Astrocartography Resonance: ${inq.locationName}"
                                                    )
                                                    putExtra(
                                                        android.content.Intent.EXTRA_TEXT,
                                                        """
                                                        ✨ My Astrocartography Resonance in ${inq.locationName}!
                                                        🌌 Dominant Line: ${inq.topLine}
                                                        🔮 Overall Alignment: ${inq.resonanceScore}/100 (${inq.category ?: "Balanced"})
                                                        
                                                        ${inq.summary}
                                                        
                                                        ${if (!inq.humanDesignInsights.isNullOrBlank()) "🧘 Human Design Field: ${inq.humanDesignInsights}\n" else ""}
                                                        Calculated with Astrocarto Geonavigation & Human Design
                                                        #Astrocartography #Astrology #Travel #HumanDesign
                                                        """.trimIndent()
                                                    )
                                                }
                                                context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Astrocartography Aspects"))
                                            },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AzureMercury),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.Share, contentDescription = "Share on Social Media", modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Share", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                        }

                                        if (inquiries.size >= 2) {
                                            OutlinedButton(
                                                onClick = {
                                                    comparisonStartingA = inq
                                                    showComparisonDialog = true
                                                },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                            ) {
                                                Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Compare", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                            }
                                        }

                                        Button(
                                            onClick = { onAskAiForLocation(inq) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MysticViolet, contentColor = Color.White),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("AI Consult", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Comparison Modal Dialog
    if (showComparisonDialog) {
        LocationComparisonDialog(
            inquiries = inquiries,
            userProfile = userProfile,
            initialLocationA = comparisonStartingA,
            onSaveNotesForInquiry = { updatedInq ->
                onUpdateInquiry(updatedInq)
            },
            onAskAiComparison = { locA, locB, compNotes ->
                showComparisonDialog = false
                if (onAskAiComparison != null) {
                    onAskAiComparison(locA, locB, compNotes)
                } else {
                    onAskAiForLocation(locA)
                }
            },
            onDismiss = { showComparisonDialog = false }
        )
    }

    // Edit Notes & List Assignment Dialog
    if (inquiryToEditNotes != null) {
        val inq = inquiryToEditNotes!!
        var notes by remember { mutableStateOf(inq.userNotes ?: "") }
        val selectedLists = remember { mutableStateListOf(*inq.listIds.toTypedArray()) }

        AlertDialog(
            onDismissRequest = { inquiryToEditNotes = null },
            containerColor = CosmicDarkSurface,
            title = {
                Text("Edit Inquiry: ${inq.locationName}", color = TextWhite, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Personal Notes & Planning Goals") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = CosmicBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (userLists.isNotEmpty()) {
                        Text("Assign to Lists:", color = TextMuted, fontSize = 13.sp)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            userLists.forEach { list ->
                                val isChecked = selectedLists.contains(list.id)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (isChecked) selectedLists.remove(list.id) else selectedLists.add(list.id)
                                        }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            if (checked) selectedLists.add(list.id) else selectedLists.remove(list.id)
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(list.name, color = TextWhite, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateInquiry(
                            inq.copy(
                                userNotes = notes.trim(),
                                listIds = selectedLists.toList()
                            )
                        )
                        inquiryToEditNotes = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground)
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { inquiryToEditNotes = null }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }
}
