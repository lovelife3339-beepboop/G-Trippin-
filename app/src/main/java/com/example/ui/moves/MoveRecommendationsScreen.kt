package com.example.ui.moves

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.*
import com.example.data.model.FriendProfile
import com.example.data.model.UserProfile
import com.example.data.remote.GeocodingService
import com.example.ui.theme.*
import com.example.util.rememberDeviceGpsRequester
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveRecommendationsScreen(
    userProfile: UserProfile?,
    savedFriends: List<FriendProfile>,
    onAddMember: (
        name: String,
        birthDate: String,
        birthTime: String,
        birthCity: String,
        birthLat: Double,
        birthLon: Double,
        hdType: String,
        sunSign: String,
        risingSign: String
    ) -> Unit,
    onDeleteMember: (String) -> Unit,
    onOpenOnMap: (CityLocation) -> Unit,
    onOpenLocationProfile: (LocationReading) -> Unit,
    onSaveCity: (LocationReading) -> Unit,
    onAskAiForMove: (MoveRecommendationItem, MoveContext) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()

    val userHdEnv = userProfile?.humanDesignEnvironment?.takeIf { it.isNotBlank() } ?: "Shores"
    var hasUserPickedEnvironment by rememberSaveable { mutableStateOf(false) }
    var selectedEnvironment by rememberSaveable { mutableStateOf(userHdEnv) }
    LaunchedEffect(userHdEnv) {
        if (!hasUserPickedEnvironment) {
            selectedEnvironment = userHdEnv
        }
    }
    var moveContext by remember { mutableStateOf(MoveContext.SOLO) }
    var priorityFactor by remember { mutableStateOf(MovePriorityFactor.BALANCED) }
    var settlementFilter by remember { mutableStateOf(SettlementFilter.ALL) }

    // Household member inclusion state (defaults to including all saved members in Family mode, or toggling individually)
    val excludedMemberIds = remember { mutableStateListOf<String>() }
    val includedMembers = remember(savedFriends, excludedMemberIds.toList(), moveContext) {
        if (moveContext == MoveContext.SOLO) {
            savedFriends.filter { it.id !in excludedMemberIds }
        } else {
            savedFriends.filter { it.id !in excludedMemberIds }
        }
    }

    // Track which cards are expanded
    val expandedCityKeys = remember { mutableStateMapOf<String, Boolean>() }

    // Quick inline add family / household member form
    var showAddMemberForm by rememberSaveable { mutableStateOf(false) }
    var memberName by rememberSaveable { mutableStateOf("") }
    var memberDate by rememberSaveable { mutableStateOf("1994-08-14") }
    var memberTime by rememberSaveable { mutableStateOf("11:20") }
    var memberCity by rememberSaveable { mutableStateOf("Los Angeles, USA") }
    var memberGeocoded by remember {
        mutableStateOf(GeocodingService.getCachedLocationOrNull(memberCity))
    }
    var isGeocodingMember by remember { mutableStateOf(false) }

    val memberGpsRequester = rememberDeviceGpsRequester(
        onResult = { gps ->
            memberCity = gps.geocodedLocation.displayName
            memberGeocoded = gps.geocodedLocation
        }
    )

    LaunchedEffect(memberCity, showAddMemberForm) {
        if (!showAddMemberForm) return@LaunchedEffect
        val q = memberCity.trim()
        if (q.length < 2) {
            isGeocodingMember = false
            return@LaunchedEffect
        }
        GeocodingService.getCachedLocationOrNull(q)?.let { memberGeocoded = it }
        isGeocodingMember = true
        delay(450L)
        val resolved = GeocodingService.geocode(q, context = context)
        if (memberCity.trim() == q) {
            memberGeocoded = resolved
            isGeocodingMember = false
        }
    }

    val recommendations by remember(
        userProfile,
        selectedEnvironment,
        moveContext,
        priorityFactor,
        settlementFilter,
        includedMembers
    ) {
        derivedStateOf {
            MoveRecommendationEngine.generateRecommendations(
                userProfile = userProfile,
                targetEnvironment = selectedEnvironment,
                moveContext = moveContext,
                priorityFactor = priorityFactor,
                settlementFilter = settlementFilter,
                householdMembers = includedMembers,
                maxResults = 12
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicDarkBackground)
            .testTag("move_recommendations_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "HD Location Picks & Move Tolerance",
                                color = GoldLight,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Auto-generated places for your Human Design space, Solo vs Family realities & how everyone handles it.",
                                color = TextMuted,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // 1. Human Design Location Selector (Caves, Kitchens, etc.)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                    border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Explore, contentDescription = null, tint = MysticViolet, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Human Design Location (Environment)",
                                color = TextWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HumanDesignEnvironment.entries.forEach { env ->
                                val isSelected = selectedEnvironment.equals(env.displayName, ignoreCase = true)
                                val isUsersOwn = userHdEnv.equals(env.displayName, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        hasUserPickedEnvironment = true
                                        selectedEnvironment = env.displayName
                                    },
                                    label = {
                                        Text(
                                            text = if (isUsersOwn) "${env.displayName} (Yours)" else env.displayName,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MysticViolet,
                                        selectedLabelColor = Color.White,
                                        containerColor = CosmicDarkSurfaceVariant,
                                        labelColor = TextWhite
                                    ),
                                    modifier = Modifier.testTag("hd_env_chip_${env.displayName.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = MoveRecommendationEngine.environmentPlainSummary(selectedEnvironment),
                            color = Color(0xFFDDD6FE),
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            // 2. Move Factors Card: Solo vs Family, Priority, Town Size, Household Members
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Move Factors & Tolerance Roster",
                            color = GoldLight,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        // Solo vs Family Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MoveContext.entries.forEach { ctx ->
                                val active = moveContext == ctx
                                Surface(
                                    color = if (active) GoldPrimary else CosmicDarkSurfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (active) GoldPrimary else CosmicBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { moveContext = ctx }
                                        .testTag("move_mode_${ctx.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (ctx == MoveContext.SOLO) Icons.Filled.Person else Icons.Filled.FamilyRestroom,
                                            contentDescription = null,
                                            tint = if (active) CosmicDarkBackground else GoldLight,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = ctx.label,
                                            color = if (active) CosmicDarkBackground else TextWhite,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = moveContext.shortHint,
                            color = TextMuted,
                            fontSize = 11.sp
                        )

                        // Priority Factor Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MovePriorityFactor.entries.forEach { factor ->
                                FilterChip(
                                    selected = priorityFactor == factor,
                                    onClick = { priorityFactor = factor },
                                    label = { Text(factor.label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GoldPrimary,
                                        selectedLabelColor = CosmicDarkBackground
                                    ),
                                    modifier = Modifier.testTag("move_priority_${factor.name.lowercase()}")
                                )
                            }
                        }

                        // Settlement Size Filter Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettlementFilter.entries.forEach { sizeFilter ->
                                FilterChip(
                                    selected = settlementFilter == sizeFilter,
                                    onClick = { settlementFilter = sizeFilter },
                                    label = { Text(sizeFilter.label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldEarth,
                                        selectedLabelColor = CosmicDarkBackground
                                    ),
                                    modifier = Modifier.testTag("move_size_${sizeFilter.name.lowercase()}")
                                )
                            }
                        }

                        HorizontalDivider(color = CosmicBorder)

                        // Who's Coming With You (Family / Crew Tolerance Roster)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Who's Coming (${1 + includedMembers.size} in check)",
                                    color = TextWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (savedFriends.isEmpty()) {
                                        "Add a partner, kid, or friend to score how everyone handles each city."
                                    } else {
                                        "Tap people to include or exclude from move tolerance scores."
                                    },
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { showAddMemberForm = !showAddMemberForm },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = RoseVenus.copy(alpha = 0.22f),
                                    contentColor = RoseVenus
                                ),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("move_add_member_toggle")
                            ) {
                                Icon(
                                    imageVector = if (showAddMemberForm) Icons.Filled.Close else Icons.Filled.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (showAddMemberForm) "Close" else "Add Person",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Saved Household/Crew Member Chips
                        if (savedFriends.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                savedFriends.forEach { member ->
                                    val isIncluded = member.id !in excludedMemberIds
                                    FilterChip(
                                        selected = isIncluded,
                                        onClick = {
                                            if (isIncluded) excludedMemberIds.add(member.id) else excludedMemberIds.remove(member.id)
                                        },
                                        label = {
                                            Text(
                                                "${member.name} (${member.humanDesignType ?: "Chart"})",
                                                fontSize = 11.sp
                                            )
                                        },
                                        leadingIcon = {
                                            if (isIncluded) {
                                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                            }
                                        },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Remove ${member.name}",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { onDeleteMember(member.id) }
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RoseVenus,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("move_member_chip_${member.id}")
                                    )
                                }
                            }
                        }

                        // Inline Add Person Form
                        AnimatedVisibility(visible = showAddMemberForm) {
                            Surface(
                                color = CosmicDarkSurfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, RoseVenus.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Add Family Member, Partner, or Roommate",
                                        color = GoldLight,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedTextField(
                                        value = memberName,
                                        onValueChange = { memberName = it },
                                        label = { Text("Name (e.g. Partner, Maya, Kid)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Next
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("move_member_name_input")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = memberDate,
                                            onValueChange = { memberDate = it },
                                            label = { Text("Birth Date (YYYY-MM-DD)") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Ascii,
                                                autoCorrectEnabled = false,
                                                imeAction = ImeAction.Next
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onNext = { focusManager.moveFocus(FocusDirection.Right) }
                                            ),
                                            modifier = Modifier.weight(1.15f)
                                        )
                                        OutlinedTextField(
                                            value = memberTime,
                                            onValueChange = { memberTime = it },
                                            label = { Text("Time") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Ascii,
                                                autoCorrectEnabled = false,
                                                imeAction = ImeAction.Next
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                            ),
                                            modifier = Modifier.weight(0.85f)
                                        )
                                    }
                                    OutlinedTextField(
                                        value = memberCity,
                                        onValueChange = { memberCity = it },
                                        label = { Text("Birth City") },
                                        trailingIcon = {
                                            if (memberCity.isNotEmpty()) {
                                                IconButton(onClick = { memberCity = "" }) {
                                                    Icon(Icons.Filled.Close, contentDescription = "Clear birth city", tint = TextMuted)
                                                }
                                            }
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = { focusManager.clearFocus() }
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            focusManager.clearFocus()
                                            memberGpsRequester.requestGps()
                                        },
                                        border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.65f)),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("move_member_use_gps_button")
                                    ) {
                                        if (memberGpsRequester.isLocating) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldEarth)
                                        } else {
                                            Icon(Icons.Filled.MyLocation, contentDescription = null, tint = EmeraldEarth, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (memberGpsRequester.isLocating) "Detecting GPS Coordinates..." else "Use Phone GPS Coordinates",
                                            color = EmeraldEarth,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (isGeocodingMember) {
                                        Text("Resolving birth city...", color = TextMuted, fontSize = 11.sp)
                                    } else if (memberGeocoded != null) {
                                        Text(
                                            "Found: ${memberGeocoded!!.shortLabel} (${"%.2f".format(memberGeocoded!!.latitude)}°, ${"%.2f".format(memberGeocoded!!.longitude)}°)",
                                            color = GoldLight,
                                            fontSize = 11.sp
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val cleanName = memberName.trim().ifBlank { "Household Member" }
                                            coroutineScope.launch {
                                                isGeocodingMember = true
                                                val geo = GeocodingService.geocode(memberCity, context = context)
                                                memberGeocoded = geo
                                                isGeocodingMember = false
                                                val chart = BirthChartCalculator.calculateChart(
                                                    birthDate = memberDate,
                                                    birthTime = memberTime,
                                                    birthCity = memberCity,
                                                    birthLat = geo.latitude,
                                                    birthLon = geo.longitude,
                                                    timeZoneIdOverride = geo.timeZoneId
                                                )
                                                val sun = chart.placements.firstOrNull { it.planet == PlanetType.SUN }?.sign?.displayName ?: "Sun"
                                                onAddMember(
                                                    cleanName,
                                                    memberDate,
                                                    memberTime,
                                                    memberCity,
                                                    geo.latitude,
                                                    geo.longitude,
                                                    chart.humanDesignType,
                                                    sun,
                                                    chart.risingSign.displayName
                                                )
                                                memberName = ""
                                                showAddMemberForm = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("move_save_member_button")
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add & Score Their Move Tolerance", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Results Count Heading
            item {
                val exactCount = recommendations.count { it.isExactEnvMatch }
                Text(
                    text = "Top ${recommendations.size} Matches for $selectedEnvironment (${moveContext.label}) • $exactCount Direct $selectedEnvironment Spots",
                    color = GoldLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Auto-Generated Recommendations List
            itemsIndexed(
                items = recommendations,
                key = { _, item -> "${item.city.name}_${item.city.latitude}_${item.city.longitude}" }
            ) { index, rec ->
                val cityKey = "${rec.city.name}_${rec.city.latitude}"
                val isExpanded = expandedCityKeys[cityKey] == true
                MoveRecommendationCard(
                    rank = index + 1,
                    item = rec,
                    selectedEnvironment = selectedEnvironment,
                    moveContext = moveContext,
                    isExpanded = isExpanded,
                    onToggleExpand = { expandedCityKeys[cityKey] = !isExpanded },
                    onPromptAddHouseholdMember = { showAddMemberForm = true },
                    onOpenOnMap = { onOpenOnMap(rec.city) },
                    onOpenLocationProfile = { onOpenLocationProfile(rec.reading) },
                    onSaveCity = { onSaveCity(rec.reading) },
                    onAskAi = { onAskAiForMove(rec, moveContext) }
                )
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun MoveRecommendationCard(
    rank: Int,
    item: MoveRecommendationItem,
    selectedEnvironment: String,
    moveContext: MoveContext,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onPromptAddHouseholdMember: () -> Unit,
    onOpenOnMap: () -> Unit,
    onOpenLocationProfile: () -> Unit,
    onSaveCity: () -> Unit,
    onAskAi: () -> Unit
) {
    val topLine = item.reading.dominantLines.firstOrNull()?.line?.label ?: "Open Sky"
    val borderColor = if (item.isExactEnvMatch) GoldPrimary.copy(alpha = 0.55f) else CosmicBorder

    Card(
        colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("move_rec_card_${item.city.name.lowercase().replace(" ", "_")}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top Summary Row (Clickable to Expand)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (item.isExactEnvMatch) GoldPrimary.copy(alpha = 0.2f) else MysticViolet.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rank",
                        color = if (item.isExactEnvMatch) GoldPrimary else Color(0xFFDDD6FE),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.city.name}, ${item.city.country}",
                        color = TextWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.city.environmentType,
                            color = if (item.isExactEnvMatch) EmeraldEarth else GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text("•", color = TextMuted, fontSize = 11.sp)
                        Text(
                            text = item.city.tier.displayName,
                            color = TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text("•", color = TextMuted, fontSize = 11.sp)
                        Text(
                            text = topLine,
                            color = MysticViolet,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(GoldPrimary.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${item.moveFitScore}/100",
                            color = GoldPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (item.personTolerances.size > 1) {
                            "Group ${item.householdToleranceScore}%"
                        } else {
                            "Tol ${item.householdToleranceScore}%"
                        },
                        color = EmeraldEarth,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = item.city.description,
                color = Color(0xFFE2E8F0),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            // Expand / Collapse Bar
            Surface(
                color = CosmicDarkSurfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { onToggleExpand() }
                    .testTag("expand_move_rec_${item.city.name.lowercase().replace(" ", "_")}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isExpanded) {
                            "Hide Breakdown & Tolerance"
                        } else {
                            "Expand ${moveContext.label} Breakdown & How Everyone Tolerates It"
                        },
                        color = GoldLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = GoldLight
                    )
                }
            }

            // Expanded Deep Details & Everyone's Tolerance
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // HD Environment Fit
                    Surface(
                        color = Color(0xFF1E1B4B),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "WHY IT FITS ${selectedEnvironment.uppercase()}",
                                color = MysticViolet,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.whyItFitsEnvironment,
                                color = Color(0xFFE2E8F0),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    // Move Lift & Grit
                    Surface(
                        color = EmeraldEarth.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.moveLift,
                            color = Color(0xFFD1FAE5),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Surface(
                        color = Color(0xFF451A03).copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFF97316).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.moveGrit,
                            color = Color(0xFFFED7AA),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    // How Everyone Will Tolerate the Move
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "How Everyone Will Tolerate the Move",
                                color = GoldLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Avg ${item.householdToleranceScore}%",
                                color = EmeraldEarth,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        item.personTolerances.forEach { person ->
                            PersonToleranceCard(person = person)
                        }

                        if (item.personTolerances.size == 1) {
                            OutlinedButton(
                                onClick = onPromptAddHouseholdMember,
                                border = BorderStroke(1.dp, RoseVenus.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseVenus),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Add Family / Partner to Check Group Tolerance",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Quick Action Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenOnMap,
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Map", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = onOpenLocationProfile,
                            border = BorderStroke(1.dp, MysticViolet.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDDD6FE)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.AutoStories, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Full Profile", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = onSaveCity,
                            border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldEarth),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = onAskAi,
                            colors = ButtonDefaults.buttonColors(containerColor = MysticViolet, contentColor = Color.White),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ask AI", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonToleranceCard(person: PersonMoveTolerance) {
    val statusColor = when {
        person.toleranceScore >= 85 -> EmeraldEarth
        person.toleranceScore >= 73 -> GoldPrimary
        person.toleranceScore >= 60 -> Color(0xFFF59E0B)
        else -> Color(0xFFF97316)
    }

    Surface(
        color = CosmicDarkSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${person.personName} • ${person.hdType}",
                        color = TextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${person.hdEnvironment} Space • ${person.topLineLabel}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusColor.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${person.toleranceScore}% • ${person.verdictBadge}",
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (person.toleranceScore / 100f).coerceIn(0f, 1f) },
                color = statusColor,
                trackColor = CosmicDarkSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Text(
                text = person.howTheyHandleIt,
                color = Color(0xFFE2E8F0),
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}
