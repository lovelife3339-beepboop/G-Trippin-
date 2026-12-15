package com.example.ui.lists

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LocationInquiry
import com.example.data.model.UserList
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsScreen(
    userLists: List<UserList>,
    savedInquiries: List<LocationInquiry>,
    onCreateList: (name: String, description: String?, colorTag: String?) -> Unit,
    onUpdateList: (listId: String, name: String, description: String?, colorTag: String?) -> Unit,
    onDeleteList: (listId: String) -> Unit,
    onSelectLocation: (LocationInquiry) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var listToEdit by remember { mutableStateOf<UserList?>(null) }
    var selectedListForDetail by remember { mutableStateOf<UserList?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = GoldPrimary,
                contentColor = CosmicDarkBackground,
                shape = CircleShape,
                modifier = Modifier.testTag("create_list_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Create List")
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(CosmicDarkBackground)
        ) {
            if (userLists.isEmpty()) {
                // Empty state with friendly recommendations
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(CosmicDarkSurfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.FormatListBulleted,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "No Lists Created Yet",
                        color = TextWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Organize locations by your life intentions (e.g. 'Dream Destinations', 'Relocation Options', 'Winter Sabbatical').",
                        color = TextMuted,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            onCreateList("Dream Destinations", "Places calling for vacation and exploration", "#F59E0B")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Create 'Dream Destinations'", fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            onCreateList("Relocation Options", "Top cities for long-term home and career alignment", "#A855F7")
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticViolet),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Create 'Relocation Options'", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text(
                            text = "Travel & Relocation Lists",
                            color = GoldLight,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Curate collections based on astrological resonance and goals",
                            color = TextMuted,
                            fontSize = 13.sp
                        )
                    }

                    items(userLists) { list ->
                        val assignedLocations = savedInquiries.filter { it.listIds.contains(list.id) }
                        val isExpanded = selectedListForDetail?.id == list.id

                        val badgeColor = remember(list.colorTag) {
                            try {
                                if (!list.colorTag.isNullOrBlank()) Color(android.graphics.Color.parseColor(list.colorTag)) else GoldPrimary
                            } catch (_: Exception) {
                                GoldPrimary
                            }
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = CosmicDarkSurface),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedListForDetail = if (isExpanded) null else list
                                }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = list.name,
                                        color = TextWhite,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(CosmicDarkSurfaceVariant)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "${assignedLocations.size} saved",
                                            color = TextWhite,
                                            fontSize = 12.sp
                                        )
                                    }

                                    IconButton(onClick = { listToEdit = list }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit List", tint = TextMuted, modifier = Modifier.size(18.dp))
                                    }

                                    IconButton(onClick = { onDeleteList(list.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete List", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }

                                if (!list.description.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = list.description,
                                        color = TextMuted,
                                        fontSize = 13.sp
                                    )
                                }

                                // Expanded view of assigned locations
                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Divider(color = CosmicBorder)
                                    Spacer(modifier = Modifier.height(10.dp))

                                    if (assignedLocations.isEmpty()) {
                                        Text(
                                            text = "No locations assigned to this list yet. Drop a pin on the map to add spots!",
                                            color = TextMuted,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    } else {
                                        assignedLocations.forEach { loc ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSelectLocation(loc) }
                                                    .padding(vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Filled.Place,
                                                    contentDescription = null,
                                                    tint = GoldPrimary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = loc.locationName,
                                                        color = TextWhite,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = loc.topLine,
                                                        color = MysticViolet,
                                                        fontSize = 12.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "${loc.resonanceScore}/100",
                                                    color = GoldPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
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
    }

    // Create / Edit List Dialog
    if (showCreateDialog || listToEdit != null) {
        val editing = listToEdit != null
        var name by remember { mutableStateOf(listToEdit?.name ?: "") }
        var description by remember { mutableStateOf(listToEdit?.description ?: "") }
        var selectedColor by remember { mutableStateOf(listToEdit?.colorTag ?: "#F59E0B") }

        val palette = listOf("#F59E0B", "#A855F7", "#EC4899", "#38BDF8", "#10B981", "#EF4444")

        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                listToEdit = null
            },
            containerColor = CosmicDarkSurface,
            title = {
                Text(
                    text = if (editing) "Rename / Edit List" else "Create New List",
                    color = TextWhite,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .imePadding(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("List Name (e.g. Dream Destinations)") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = CosmicBorder
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description & Goal") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = CosmicBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Color Tag:", color = TextMuted, fontSize = 13.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        palette.forEach { hex ->
                            val color = Color(android.graphics.Color.parseColor(hex))
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { selectedColor = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(color),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selectedColor == hex) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Selected color",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            if (editing) {
                                onUpdateList(listToEdit!!.id, name.trim(), description.trim(), selectedColor)
                            } else {
                                onCreateList(name.trim(), description.trim(), selectedColor)
                            }
                            showCreateDialog = false
                            listToEdit = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = CosmicDarkBackground)
                ) {
                    Text(if (editing) "Save" else "Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateDialog = false
                    listToEdit = null
                }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }
}
