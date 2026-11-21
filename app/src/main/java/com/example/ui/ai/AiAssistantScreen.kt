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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Send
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
import com.example.data.model.LocationInquiry
import com.example.data.model.UserList
import com.example.data.model.UserProfile
import com.example.data.repository.AiAssistantRepository
import com.example.ui.theme.*
import kotlinx.coroutines.launch

data class ChatMessage(
    val sender: String, // "user" or "ai"
    val text: String
)

@Composable
fun AiAssistantScreen(
    userProfile: UserProfile?,
    savedInquiries: List<LocationInquiry>,
    userLists: List<UserList>,
    initialPrompt: String? = null
) {
    val repository = remember { AiAssistantRepository() }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                sender = "ai",
                text = "Greetings traveler! ✨ I am your **Astrocartography & Human Design Consultant**.\n\nI can analyze your saved locations, custom lists, planetary lines (Sun, Venus, Jupiter, Saturn, etc.), and Human Design profile (${userProfile?.humanDesignType ?: "Set in Profile"}) to recommend similar destinations and highlight hidden opportunities and challenges.\n\nWhat would you like to explore today?"
            )
        )
    }

    var inputPrompt by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }

    fun sendConsultationPrompt(goal: String) {
        if (goal.isBlank() || isGenerating) return
        messages.add(ChatMessage(sender = "user", text = goal))
        inputPrompt = ""
        isGenerating = true

        coroutineScope.launch {
            val responseIndex = messages.size
            messages.add(ChatMessage(sender = "ai", text = ""))

            val accumulated = StringBuilder()
            repository.streamLocationRecommendations(
                savedInquiries = savedInquiries,
                userLists = userLists,
                userProfile = userProfile,
                userGoal = goal
            ).collect { chunk ->
                accumulated.append(chunk)
                messages[responseIndex] = ChatMessage(sender = "ai", text = accumulated.toString())
            }
            isGenerating = false
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Trigger initial prompt if passed from Map or Inquiries
    LaunchedEffect(initialPrompt) {
        if (!initialPrompt.isNullOrBlank()) {
            sendConsultationPrompt(initialPrompt)
        }
    }

    val presetChips = listOf(
        "🔮 Build new inquiries based on my birth chart & natal lines",
        "⚖️ Compare my top saved locations and synthesize trade-offs",
        "🌟 Suggest similar locations to my saved inquiries",
        "🏡 Best relocation destinations for my Human Design",
        "💼 Where should I travel for career expansion?",
        "❤️ Which cities activate my Venus romance lines?",
        "⚠️ Relocation challenges of my saved spots"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicDarkBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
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
                        text = "Powered by Gemini 3.8 Flash & Astrological Principles",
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
                        onClick = { sendConsultationPrompt(prompt) },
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
                items(messages) { msg ->
                    val isAi = msg.sender == "ai"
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
                                containerColor = if (isAi) CosmicDarkSurface else GoldPrimary
                            ),
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isAi) 4.dp else 16.dp,
                                bottomEnd = if (isAi) 16.dp else 4.dp
                            ),
                            modifier = Modifier.widthIn(max = 300.dp)
                        ) {
                            Text(
                                text = if (msg.text.isEmpty() && isGenerating && isAi) "Consulting planetary ephemeris & Human Design field..." else msg.text,
                                color = if (isAi) TextWhite else CosmicDarkBackground,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                modifier = Modifier.padding(14.dp)
                            )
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
                    placeholder = { Text("Ask about travel, relocation, or lines...", fontSize = 13.sp) },
                    singleLine = true,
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
                    onClick = { sendConsultationPrompt(inputPrompt.trim()) },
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
                        Icon(Icons.Filled.Send, contentDescription = "Send Prompt")
                    }
                }
            }
        }
    }
}
