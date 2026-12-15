package com.example.ui.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.LocationInquiry
import com.example.data.model.UserList
import com.example.data.model.UserProfile
import com.example.ui.theme.*

@Composable
fun AiAssistantScreen(
    userProfile: UserProfile?,
    savedInquiries: List<LocationInquiry>,
    userLists: List<UserList>,
    initialPrompt: String? = null,
    onConsumeInitialPrompt: () -> Unit = {},
    viewModel: AiAssistantViewModel = viewModel()
) {
    val listState = rememberLazyListState()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val isGenerating = uiState is AiUiState.Loading || uiState is AiUiState.Streaming
    var inputPrompt by remember { mutableStateOf("") }

    LaunchedEffect(userProfile?.humanDesignType) {
        viewModel.ensureWelcomeMessage(userProfile?.humanDesignType)
    }

    // Consume initialPrompt immediately once triggered from Map, Birth Chart, or City Comparison
    LaunchedEffect(initialPrompt) {
        val pending = initialPrompt?.trim()
        if (!pending.isNullOrBlank()) {
            onConsumeInitialPrompt()
            viewModel.sendConsultationPrompt(
                goal = pending,
                savedInquiries = savedInquiries,
                userLists = userLists,
                userProfile = userProfile
            )
        }
    }

    LaunchedEffect(messages.size, uiState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val presetChips = listOf(
        "⚖️ Compare my top 2 cities: give me the Lift & the Grit",
        "🔥 Real-deal vibe check on my saved spots",
        "🔮 New cities that actually fit my birth chart",
        "🏡 Best cities to live in for my Human Design",
        "💼 Where does my career catch fire?",
        "🪨 Honest watch-outs for my saved cities"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicDarkBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MysticViolet.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MysticViolet,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "G Trippin' AI Advisor",
                        color = GoldLight,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Real-Deal City & Chart Advisor",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            // Quick Preset Prompts Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetChips.forEach { prompt ->
                    AssistChip(
                        onClick = {
                            if (!isGenerating) {
                                viewModel.sendConsultationPrompt(
                                    goal = prompt,
                                    savedInquiries = savedInquiries,
                                    userLists = userLists,
                                    userProfile = userProfile
                                )
                            }
                        },
                        label = { Text(prompt, fontSize = 12.sp) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = CosmicDarkSurfaceVariant,
                            labelColor = TextWhite
                        ),
                        border = BorderStroke(1.dp, CosmicBorder)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Chat Messages Stream
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isAi = msg.sender == "ai"
                    val isLastItem = msg.id == messages.lastOrNull()?.id
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isAi) Arrangement.Start else Arrangement.End
                    ) {
                        if (isAi) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MysticViolet.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MysticViolet,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = when {
                                    isAi && msg.isError -> Color(0xFF3B1A24)
                                    isAi -> CosmicDarkSurface
                                    else -> GoldPrimary
                                }
                            ),
                            border = if (isAi && msg.isError) BorderStroke(1.dp, RoseVenus.copy(alpha = 0.6f)) else null,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isAi) 4.dp else 16.dp,
                                bottomEnd = if (isAi) 16.dp else 4.dp
                            ),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .widthIn(max = 520.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                val displayText = if (msg.text.isEmpty() && isGenerating && isAi && isLastItem) {
                                    "Comparing your chart and cities—hang tight for a few seconds..."
                                } else {
                                    msg.text
                                }
                                Text(
                                    text = displayText,
                                    color = if (isAi) TextWhite else CosmicDarkBackground,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )

                                if (isAi && msg.isError && isLastItem) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FilledTonalButton(
                                        onClick = { viewModel.retryLastPrompt() },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = GoldPrimary,
                                            contentColor = CosmicDarkBackground
                                        ),
                                        modifier = Modifier.testTag("ai_retry_button")
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Retry", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        if (!isAi) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(GoldPrimary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputPrompt,
                    onValueChange = { inputPrompt = it },
                    placeholder = { Text("Ask about cities, comparisons, or lines...", fontSize = 13.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            val goal = inputPrompt.trim()
                            if (goal.isNotBlank() && !isGenerating) {
                                inputPrompt = ""
                                viewModel.sendConsultationPrompt(
                                    goal = goal,
                                    savedInquiries = savedInquiries,
                                    userLists = userLists,
                                    userProfile = userProfile
                                )
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = CosmicBorder,
                        focusedContainerColor = CosmicDarkSurfaceVariant,
                        unfocusedContainerColor = CosmicDarkSurfaceVariant
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        val goal = inputPrompt.trim()
                        if (goal.isNotBlank() && !isGenerating) {
                            inputPrompt = ""
                            viewModel.sendConsultationPrompt(
                                goal = goal,
                                savedInquiries = savedInquiries,
                                userLists = userLists,
                                userProfile = userProfile
                            )
                        }
                    },
                    enabled = inputPrompt.isNotBlank() && !isGenerating,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = GoldPrimary,
                        contentColor = CosmicDarkBackground
                    ),
                    modifier = Modifier.size(48.dp)
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = CosmicDarkBackground,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Prompt")
                    }
                }
            }
        }
    }
}
