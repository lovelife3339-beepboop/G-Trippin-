package com.example.ui.compare

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.astro.AstrocartographyEngine
import com.example.astro.LocationReading
import com.example.data.model.LocationInquiry
import com.example.data.model.UserProfile
import com.example.ui.theme.*

/**
 * Interactive Side-by-Side Location & Comparison Notes Screen.
 * Allows travelers and relocators to compare two saved locations,
 * assess their astrological and Human Design differences, and record
 * dedicated comparative decision notes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationComparisonDialog(
    inquiries: List<LocationInquiry>,
    userProfile: UserProfile?,
    initialLocationA: LocationInquiry? = null,
    initialLocationB: LocationInquiry? = null,
    onSaveNotesForInquiry: (LocationInquiry) -> Unit,
    onAskAiComparison: (locA: LocationInquiry, locB: LocationInquiry, compNotes: String) -> Unit,
    onDismiss: () -> Unit
) {
    if (inquiries.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CosmicDarkSurface,
            title = { Text("No Locations to Compare", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = { Text("Save at least one location from the interactive map to compare astrocartography readings and make relocation notes.", color = TextMuted) },
            confirmButton = {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground)
                ) {
                    Text("Got It")
                }
            }
        )
        return
    }

    var selectedInquiryA by remember {
        mutableStateOf(initialLocationA ?: inquiries.first())
    }
    var selectedInquiryB by remember {
        mutableStateOf(
            initialLocationB ?: inquiries.firstOrNull { it.id != selectedInquiryA.id } ?: inquiries.first()
        )
    }

    var showPickerA by remember { mutableStateOf(false) }
    var showPickerB by remember { mutableStateOf(false) }

    // Quick editing state for Location A notes
    var editingNotesA by remember { mutableStateOf(false) }
    var notesTextA by remember(selectedInquiryA.id) { mutableStateOf(selectedInquiryA.userNotes ?: "") }

    // Quick editing state for Location B notes
    var editingNotesB by remember { mutableStateOf(false) }
    var notesTextB by remember(selectedInquiryB.id) { mutableStateOf(selectedInquiryB.userNotes ?: "") }

    // Shared comparison synthesis notes
    var comparisonScratchpad by remember(selectedInquiryA.id, selectedInquiryB.id) {
        mutableStateOf("")
    }

    val chartOffsetDeg = remember(userProfile) {
        AstrocartographyEngine.computeChartOffset(
            birthDate = userProfile?.birthDate,
            birthTime = userProfile?.birthTime,
            birthLon = userProfile?.birthLongitude
        )
    }

    // Dynamic full astrological reading & Lift/Grit breakdown
    val comparison = remember(selectedInquiryA, selectedInquiryB, chartOffsetDeg, userProfile) {
        AstrocartographyEngine.compareCitiesRealDeal(
            cityAInput = selectedInquiryA.locationName,
            cityBInput = selectedInquiryB.locationName,
            chartOffsetDeg = chartOffsetDeg,
            userProfile = userProfile,
            latA = selectedInquiryA.latitude,
            lonA = selectedInquiryA.longitude,
            latB = selectedInquiryB.latitude,
            lonB = selectedInquiryB.longitude
        )
    }
    val readingA = comparison.cityA.reading
    val readingB = comparison.cityB.reading

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CompareArrows, contentDescription = null, tint = GoldPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "City Showdown & Notes",
                            color = TextWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextWhite)
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            onAskAiComparison(selectedInquiryA, selectedInquiryB, comparisonScratchpad)
                        }
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Compare", tint = MysticViolet)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CosmicDarkSurface)
            )
        },
        containerColor = CosmicDarkBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Description
            Text(
                text = "No sugarcoating—see what actually lifts you up, what grinds on your energy, and how each spot scores side-by-side.",
                color = TextMuted,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            // Selectors Row (Cards for Loc A & Loc B)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Location A Selector Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showPickerA = true }
                        .testTag("compare_select_location_a")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("LOCATION A", color = GoldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = GoldPrimary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = selectedInquiryA.locationName,
                            color = TextWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = selectedInquiryA.topLine,
                            color = GoldLight,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Score: ${selectedInquiryA.resonanceScore}/100",
                            color = MysticViolet,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Location B Selector Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                    border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showPickerB = true }
                        .testTag("compare_select_location_b")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("LOCATION B", color = MysticViolet, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MysticViolet)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = selectedInquiryB.locationName,
                            color = TextWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = selectedInquiryB.topLine,
                            color = Color(0xFFC7D2FE),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Score: ${selectedInquiryB.resonanceScore}/100",
                            color = GoldPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Real-Deal Lift & Grit Comparison Card
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF13102B)),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "The Lift & The Grit",
                        color = GoldLight,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = comparison.realDealHeadline,
                        color = TextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp
                    )

                    listOf(
                        comparison.cityA to GoldPrimary,
                        comparison.cityB to MysticViolet
                    ).forEach { (side, accent) ->
                        Surface(
                            color = CosmicDarkSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = side.cityName,
                                        color = accent,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = side.bestForLabel,
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Text(
                                    text = "THE LIFT: ${side.liftSummary}",
                                    color = Color(0xFFA7F3D0),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                                Text(
                                    text = "THE GRIT: ${side.gritSummary}",
                                    color = Color(0xFFFED7AA),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }

                    Surface(
                        color = GoldPrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "BOTTOM LINE",
                                color = GoldPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = comparison.bottomLineVerdict,
                                color = TextWhite,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }

            // Life Domain Scores Comparison Table
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Life Domain Resonance Comparison",
                        color = GoldLight,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    DomainComparisonRow("Overall Resonance", readingA.overallResonanceScore, readingB.overallResonanceScore)
                    Divider(color = CosmicBorder, modifier = Modifier.padding(vertical = 8.dp))
                    DomainComparisonRow("Career & Public Life", readingA.careerScore, readingB.careerScore)
                    Divider(color = CosmicBorder, modifier = Modifier.padding(vertical = 8.dp))
                    DomainComparisonRow("Love & Partnerships", readingA.loveScore, readingB.loveScore)
                    Divider(color = CosmicBorder, modifier = Modifier.padding(vertical = 8.dp))
                    DomainComparisonRow("Home & Roots Sanctuary", readingA.relocationScore, readingB.relocationScore)
                    Divider(color = CosmicBorder, modifier = Modifier.padding(vertical = 8.dp))
                    DomainComparisonRow("Travel & Adventure", readingA.travelScore, readingB.travelScore)
                    Divider(color = CosmicBorder, modifier = Modifier.padding(vertical = 8.dp))
                    DomainComparisonRow("Spiritual Growth", readingA.spiritualScore, readingB.spiritualScore)
                    Divider(color = CosmicBorder, modifier = Modifier.padding(vertical = 8.dp))
                    DomainComparisonRow("Human Design Match", readingA.humanDesignScore, readingB.humanDesignScore)
                }
            }

            // Dominant Planetary Energy Summary
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Active Planetary Influences",
                        color = GoldLight,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedInquiryA.locationName,
                                color = GoldPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            readingA.dominantLines.take(3).forEach { inf ->
                                Text(
                                    text = "• ${inf.line.label} (${"%.0f".format(inf.distanceKm)} km)",
                                    color = TextWhite,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedInquiryB.locationName,
                                color = MysticViolet,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            readingB.dominantLines.take(3).forEach { inf ->
                                Text(
                                    text = "• ${inf.line.label} (${"%.0f".format(inf.distanceKm)} km)",
                                    color = TextWhite,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }

            // Side-by-Side Location Specific Notes
            Text(
                text = "Location Notes",
                color = GoldLight,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            // Location A Notes Box
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Notes, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Notes for ${selectedInquiryA.locationName}",
                                color = TextWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = { editingNotesA = !editingNotesA }) {
                            Text(if (editingNotesA) "Done" else "Edit", color = GoldLight, fontSize = 12.sp)
                        }
                    }

                    if (editingNotesA) {
                        OutlinedTextField(
                            value = notesTextA,
                            onValueChange = { notesTextA = it },
                            placeholder = { Text("Log observations, season goals, living costs, or vibe...", fontSize = 13.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = CosmicBorder
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val updated = selectedInquiryA.copy(userNotes = notesTextA.trim())
                                selectedInquiryA = updated
                                onSaveNotesForInquiry(updated)
                                editingNotesA = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Save Note", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            text = if (notesTextA.isBlank()) "No notes yet for ${selectedInquiryA.locationName}. Tap 'Edit' to add your travel or relocation thoughts." else notesTextA,
                            color = if (notesTextA.isBlank()) TextMuted else TextWhite,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Location B Notes Box
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Notes, contentDescription = null, tint = MysticViolet, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Notes for ${selectedInquiryB.locationName}",
                                color = TextWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = { editingNotesB = !editingNotesB }) {
                            Text(if (editingNotesB) "Done" else "Edit", color = MysticViolet, fontSize = 12.sp)
                        }
                    }

                    if (editingNotesB) {
                        OutlinedTextField(
                            value = notesTextB,
                            onValueChange = { notesTextB = it },
                            placeholder = { Text("Log observations, season goals, living costs, or vibe...", fontSize = 13.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MysticViolet,
                                unfocusedBorderColor = CosmicBorder
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val updated = selectedInquiryB.copy(userNotes = notesTextB.trim())
                                selectedInquiryB = updated
                                onSaveNotesForInquiry(updated)
                                editingNotesB = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MysticViolet, contentColor = Color.White),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Save Note", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            text = if (notesTextB.isBlank()) "No notes yet for ${selectedInquiryB.locationName}. Tap 'Edit' to add your travel or relocation thoughts." else notesTextB,
                            color = if (notesTextB.isBlank()) TextMuted else TextWhite,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Head-to-Head Comparison Scratchpad
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Balance, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Your Call & Trade-Off Notes",
                            color = TextWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Jot down your gut call (e.g. Lisbon for career swing vs Kyoto to recharge) or ask the AI for an unfiltered showdown.",
                        color = Color(0xFFC7D2FE),
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = comparisonScratchpad,
                        onValueChange = { comparisonScratchpad = it },
                        placeholder = { Text("e.g. Lisbon feels more active with Jupiter MC, Kyoto has Moon IC which is better for writing my book...", fontSize = 13.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = CosmicBorder,
                            focusedContainerColor = CosmicDarkSurfaceVariant,
                            unfocusedContainerColor = CosmicDarkSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                onAskAiComparison(selectedInquiryA, selectedInquiryB, comparisonScratchpad)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MysticViolet, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Ask AI to Compare Both Cities",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Modal Sheet or Dialog for Picking Location A
    if (showPickerA) {
        LocationPickerModal(
            title = "Select Location A",
            inquiries = inquiries,
            selectedId = selectedInquiryA.id,
            onSelect = { inq ->
                selectedInquiryA = inq
                showPickerA = false
            },
            onDismiss = { showPickerA = false }
        )
    }

    // Modal Sheet or Dialog for Picking Location B
    if (showPickerB) {
        LocationPickerModal(
            title = "Select Location B",
            inquiries = inquiries,
            selectedId = selectedInquiryB.id,
            onSelect = { inq ->
                selectedInquiryB = inq
                showPickerB = false
            },
            onDismiss = { showPickerB = false }
        )
    }
}

@Composable
private fun DomainComparisonRow(
    domainName: String,
    scoreA: Int,
    scoreB: Int
) {
    val higherA = scoreA > scoreB
    val higherB = scoreB > scoreA

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = domainName,
            color = TextMuted,
            fontSize = 13.sp,
            modifier = Modifier.weight(1.5f)
        )

        // Score A
        Text(
            text = "$scoreA",
            color = if (higherA) GoldPrimary else TextWhite,
            fontWeight = if (higherA) FontWeight.Bold else FontWeight.Normal,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )

        // Visual indicator arrow
        Text(
            text = when {
                higherA -> "◀"
                higherB -> "▶"
                else -> "="
            },
            color = when {
                higherA -> GoldPrimary
                higherB -> MysticViolet
                else -> TextMuted
            },
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(24.dp)
        )

        // Score B
        Text(
            text = "$scoreB",
            color = if (higherB) MysticViolet else TextWhite,
            fontWeight = if (higherB) FontWeight.Bold else FontWeight.Normal,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocationPickerModal(
    title: String,
    inquiries: List<LocationInquiry>,
    selectedId: String,
    onSelect: (LocationInquiry) -> Unit,
    onDismiss: () -> Unit
) {
    val pickerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = pickerSheetState,
        containerColor = CosmicDarkSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = title,
                color = TextWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp)
            ) {
                items(inquiries, key = { it.id }) { inq ->
                    val isCurrent = inq.id == selectedId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrent) GoldPrimary.copy(alpha = 0.2f) else CosmicDarkSurfaceVariant,
                        border = if (isCurrent) BorderStroke(1.dp, GoldPrimary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(inq) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = inq.locationName,
                                    color = TextWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${inq.topLine} • Score: ${inq.resonanceScore}/100",
                                    color = GoldLight,
                                    fontSize = 12.sp
                                )
                                if (!inq.userNotes.isNullOrBlank()) {
                                    Text(
                                        text = "Note: ${inq.userNotes}",
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (isCurrent) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GoldPrimary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
