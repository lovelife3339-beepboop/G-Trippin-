package com.example.ui.almanac

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.astro.*
import com.example.data.model.UserProfile
import com.example.ui.theme.*
import java.util.Calendar
import kotlin.math.roundToInt

private enum class AlmanacTab(val title: String) {
    ENCYCLOPEDIA("Encyclopedia"),
    EPHEMERIS("Ephemeris"),
    ELECTIONAL("Electional Search")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CosmicAlmanacScreen(
    userProfile: UserProfile?,
    onPreviewDateOnCycloMap: (dayOffset: Double, targetCity: CityLocation?) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    var activeTab by remember { mutableStateOf(AlmanacTab.ENCYCLOPEDIA) }

    Surface(
        color = CosmicDarkBackground,
        modifier = Modifier
            .fillMaxSize()
            .testTag("cosmic_almanac_screen")
    ) {
        Scaffold(
            containerColor = CosmicDarkBackground,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Cosmic Almanac & Search",
                                color = TextWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Tables • Ephemeris Generator • Electional Engine",
                                color = GoldLight,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onClose, modifier = Modifier.testTag("close_almanac_button")) {
                            Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = TextWhite)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = CosmicDarkSurface)
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                TabRow(
                    selectedTabIndex = activeTab.ordinal,
                    containerColor = CosmicDarkSurface,
                    contentColor = GoldPrimary
                ) {
                    AlmanacTab.entries.forEach { tab ->
                        Tab(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            text = {
                                Text(
                                    text = tab.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("almanac_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                when (activeTab) {
                    AlmanacTab.ENCYCLOPEDIA -> EncyclopediaTablesView()
                    AlmanacTab.EPHEMERIS -> EphemerisGeneratorView()
                    AlmanacTab.ELECTIONAL -> ElectionalSearchView(
                        userProfile = userProfile,
                        onPreviewDateOnCycloMap = onPreviewDateOnCycloMap
                    )
                }
            }
        }
    }
}

@Composable
private fun EncyclopediaTablesView() {
    var selectedCategory by remember { mutableStateOf(EncyclopediaCategory.ZODIAC_DIGNITIES) }
    var searchQuery by remember { mutableStateOf("") }

    val entries = remember(selectedCategory, searchQuery) {
        AstroEncyclopediaEngine.getEntriesForCategory(selectedCategory, searchQuery)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter dignities, fixed stars, lunar mansions...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = GoldPrimary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldPrimary,
                    unfocusedBorderColor = CosmicBorder,
                    focusedContainerColor = CosmicDarkSurfaceVariant,
                    unfocusedContainerColor = CosmicDarkSurfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("encyclopedia_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EncyclopediaCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.title, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = CosmicDarkBackground
                        ),
                        modifier = Modifier.testTag("encyclopedia_cat_${cat.name.lowercase()}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(selectedCategory.subtitle, color = TextMuted, fontSize = 12.sp)
        }

        items(entries) { entry ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                border = BorderStroke(1.dp, CosmicBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(entry.title, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MysticViolet.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = entry.badge,
                                color = GoldLight,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(entry.primaryMetrics, color = AzureMercury, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text(entry.secondaryMetrics, color = EmeraldEarth, fontSize = 11.sp)
                    Text(entry.description, color = Color(0xFFD1D5DB), fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
        }
    }
}

@Composable
private fun EphemerisGeneratorView() {
    val currentCal = remember { Calendar.getInstance() }
    var year by remember { mutableIntStateOf(currentCal.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(currentCal.get(Calendar.MONTH) + 1) }
    var stepDays by remember { mutableIntStateOf(2) }
    var rowsCount by remember { mutableIntStateOf(15) }

    val monthNames = remember { listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec") }
    val ephemerisRows = remember(year, month, stepDays, rowsCount) {
        AstroEncyclopediaEngine.generateEphemeris(year, month, rowsCount, stepDays)
    }

    val hScroll = rememberScrollState()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { year = (year - 1).coerceAtLeast(1920) }) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous Year", tint = GoldLight)
                            }
                            Text("$year", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            IconButton(onClick = { year = (year + 1).coerceAtMost(2090) }) {
                                Icon(Icons.Filled.ChevronRight, contentDescription = "Next Year", tint = GoldLight)
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 2, 5, 7).forEach { s ->
                                FilterChip(
                                    selected = stepDays == s,
                                    onClick = { stepDays = s },
                                    label = { Text("${s}d", fontSize = 11.sp, maxLines = 1) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        monthNames.forEachIndexed { idx, label ->
                            val mVal = idx + 1
                            FilterChip(
                                selected = month == mVal,
                                onClick = { month = mVal },
                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldPrimary,
                                    selectedLabelColor = CosmicDarkBackground
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Rows:", color = TextMuted, fontSize = 11.sp)
                        listOf(10, 15, 30).forEach { cnt ->
                            FilterChip(
                                selected = rowsCount == cnt,
                                onClick = { rowsCount = cnt },
                                label = { Text("$cnt entries", fontSize = 11.sp, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = Color(0xFF1A1636),
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                border = BorderStroke(1.dp, CosmicBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(hScroll)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Date (00:00 UT)", color = GoldPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(104.dp))
                    Text("GST", color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(64.dp))
                    Text("Moon %", color = AzureMercury, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(110.dp))
                    ephemerisRows.firstOrNull()?.bodies?.forEach { b ->
                        Text("${b.symbol} ${b.name}", color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.width(68.dp))
                    }
                }
            }
        }

        items(ephemerisRows) { row ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CosmicDarkSurface)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(hScroll)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(row.dateLabel, color = TextWhite, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(104.dp))
                    Text(row.gstLabel, color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(64.dp))
                    Text("${row.lunarPhaseLabel} (${row.illuminationPct}%)", color = AzureMercury, fontSize = 11.sp, modifier = Modifier.width(110.dp))
                    row.bodies.forEach { b ->
                        Text(
                            text = b.formatCompact(),
                            color = if (b.isRetrograde) RoseVenus else Color(0xFFE2E8F0),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.width(68.dp)
                        )
                    }
                }
                if (row.eventCallout != null) {
                    Text(
                        text = "★ ${row.eventCallout}",
                        color = EmeraldEarth,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 6.dp)
                    )
                }
                HorizontalDivider(color = CosmicBorder.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun ElectionalSearchView(
    userProfile: UserProfile?,
    onPreviewDateOnCycloMap: (dayOffset: Double, targetCity: CityLocation?) -> Unit
) {
    var query by remember { mutableStateOf(AstroEncyclopediaEngine.presetDefaults(ElectionalPreset.BUSINESS_LAUNCH)) }
    var results by remember { mutableStateOf(AstroEncyclopediaEngine.searchElectionalWindows(query, userProfile)) }
    var cityDropdownOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("ELECTIONAL INTENT PRESET", color = GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ElectionalPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = query.preset == preset,
                        onClick = {
                            val updated = AstroEncyclopediaEngine.presetDefaults(preset).copy(
                                searchDays = query.searchDays,
                                targetCity = query.targetCity
                            )
                            query = updated
                            results = AstroEncyclopediaEngine.searchElectionalWindows(updated, userProfile)
                        },
                        label = { Text(preset.displayName, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldPrimary,
                            selectedLabelColor = CosmicDarkBackground
                        )
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                border = BorderStroke(1.dp, CosmicBorder),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CONSTRAINT BUILDER", color = AzureMercury, fontSize = 11.sp, fontWeight = FontWeight.Bold)

                    // Moon Phase Constraint
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MoonPhaseConstraint.entries.forEach { phase ->
                            FilterChip(
                                selected = query.moonPhaseConstraint == phase,
                                onClick = { query = query.copy(moonPhaseConstraint = phase) },
                                label = { Text(phase.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    // Moon Sign Filter Chips (Multi-Select)
                    Text("MOON SIGN FILTER (${if (query.allowedMoonSigns.isEmpty()) "Any Sign" else "${query.allowedMoonSigns.size} selected"})", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = query.allowedMoonSigns.isEmpty(),
                            onClick = { query = query.copy(allowedMoonSigns = emptySet(), preset = ElectionalPreset.CUSTOM) },
                            label = { Text("Any ☽ Sign", fontSize = 11.sp) }
                        )
                        ZodiacSign.entries.forEach { sign ->
                            val isSelected = sign in query.allowedMoonSigns
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    val nextSet = if (isSelected) query.allowedMoonSigns - sign else query.allowedMoonSigns + sign
                                    query = query.copy(allowedMoonSigns = nextSet, preset = ElectionalPreset.CUSTOM)
                                },
                                label = { Text("${sign.symbol} ${sign.displayName}", fontSize = 11.sp) }
                            )
                        }
                    }

                    // Retrograde Exclusions & Benefics
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = query.excludeMercuryRx,
                            onClick = { query = query.copy(excludeMercuryRx = !query.excludeMercuryRx) },
                            label = { Text("No ☿ Rx", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = query.excludeVenusRx,
                            onClick = { query = query.copy(excludeVenusRx = !query.excludeVenusRx) },
                            label = { Text("No ♀ Rx", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = query.excludeMarsRx,
                            onClick = { query = query.copy(excludeMarsRx = !query.excludeMarsRx) },
                            label = { Text("No ♂ Rx", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = query.requireBeneficAspectToNatalSunOrMoon,
                            onClick = {
                                query = query.copy(
                                    requireBeneficAspectToNatalSunOrMoon = !query.requireBeneficAspectToNatalSunOrMoon
                                )
                            },
                            label = { Text("Benefic Natal Link", fontSize = 11.sp) }
                        )
                    }

                    // Optional Target City Calibration (Major cities + towns & suburbs)
                    Box {
                        OutlinedButton(
                            onClick = { cityDropdownOpen = true },
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = query.targetCity?.let { "Calibrate Location: ${it.name} (${it.tier.displayName})" }
                                    ?: "Optional: Calibrate City or Town",
                                color = TextWhite,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        DropdownMenu(
                            expanded = cityDropdownOpen,
                            onDismissRequest = { cityDropdownOpen = false },
                            modifier = Modifier
                                .background(CosmicDarkSurface)
                                .heightIn(max = 280.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Global / Any Horizon", color = TextMuted) },
                                onClick = {
                                    query = query.copy(targetCity = null)
                                    cityDropdownOpen = false
                                }
                            )
                            AstrocartographyEngine.allLocations.take(28).forEach { loc ->
                                DropdownMenuItem(
                                    text = { Text("${loc.name}, ${loc.country} (${loc.tier.displayName})", color = TextWhite, fontSize = 12.sp) },
                                    onClick = {
                                        query = query.copy(targetCity = loc)
                                        cityDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Search Horizon & Score Threshold
                    Column {
                        Text(
                            text = "Horizon: ${query.searchDays} days • Min Score: ${query.minimumDignityScore}%",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                        Slider(
                            value = query.searchDays.toFloat(),
                            onValueChange = { query = query.copy(searchDays = it.roundToInt()) },
                            valueRange = 30f..365f
                        )
                    }

                    Button(
                        onClick = {
                            results = AstroEncyclopediaEngine.searchElectionalWindows(query, userProfile)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("run_electional_search_button")
                    ) {
                        Icon(Icons.Filled.ManageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Search Optimal Electional Windows", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        item {
            Text(
                text = if (results.isEmpty()) "No dates matched strict thresholds—try lowering Min Score or widening constraints."
                else "TOP ${results.size} ELECTIONAL WINDOWS",
                color = GoldLight,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        items(results) { res ->
            Card(
                colors = CardDefaults.cardColors(containerColor = CosmicDarkSurfaceVariant),
                border = BorderStroke(1.dp, EmeraldEarth.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(res.dateLabel, color = TextWhite, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("☽ ${res.moonSign.displayName} • ${res.moonPhaseLabel}", color = AzureMercury, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = EmeraldEarth.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${res.overallScore}%",
                                color = EmeraldEarth,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Text("Peak Local Hour: ${res.bestLocalWindow}", color = GoldLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)

                    res.matchedRules.forEach { rule ->
                        Text("✓ $rule", color = EmeraldEarth, fontSize = 11.sp)
                    }
                    res.cautionNotes.forEach { warn ->
                        Text("! $warn", color = RoseVenus, fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = { onPreviewDateOnCycloMap(res.dayOffsetFromToday, query.targetCity) },
                        border = BorderStroke(1.dp, AzureMercury.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("preview_electional_cyclo_button")
                    ) {
                        Icon(Icons.Filled.Timelapse, contentDescription = null, tint = AzureMercury, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Preview Date on Cyclocartography Map ›",
                            color = AzureMercury,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
