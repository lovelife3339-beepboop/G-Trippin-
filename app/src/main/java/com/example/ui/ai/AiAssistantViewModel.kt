package com.example.ui.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.LocationInquiry
import com.example.data.model.UserList
import com.example.data.model.UserProfile
import com.example.data.repository.AiAssistantRepository
import com.example.data.repository.AiStreamEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatMessage(
    val id: Long = System.nanoTime(),
    val sender: String, // "user" or "ai"
    val text: String,
    val isError: Boolean = false
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class AiAssistantViewModel(
    private val repository: AiAssistantRepository = AiAssistantRepository()
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var lastPrompt: String? = null
    private var lastSavedInquiries: List<LocationInquiry> = emptyList()
    private var lastUserLists: List<UserList> = emptyList()
    private var lastUserProfile: UserProfile? = null

    fun ensureWelcomeMessage(hdType: String?) {
        if (_messages.value.isEmpty()) {
            _messages.value = listOf(
                ChatMessage(
                    sender = "ai",
                    text = "What's up! ✨ Ask me about any city or comparison and I'll hand you the real-deal vibe — The Lift (what actually lights up) and The Grit (honest friction & watch-outs) tailored to your chart and Human Design (${hdType ?: "set in Profile"})."
                )
            )
        }
    }

    fun sendConsultationPrompt(
        goal: String,
        savedInquiries: List<LocationInquiry>,
        userLists: List<UserList>,
        userProfile: UserProfile?
    ) {
        val trimmed = goal.trim()
        if (trimmed.isBlank()) return

        // Cancel any stale in-flight request so new comparison requests aren't blocked
        activeJob?.cancel()

        lastPrompt = trimmed
        lastSavedInquiries = savedInquiries
        lastUserLists = userLists
        lastUserProfile = userProfile

        ensureWelcomeMessage(userProfile?.humanDesignType)

        val userMsg = ChatMessage(sender = "user", text = trimmed)
        val placeholderId = System.nanoTime() + 1L
        val placeholderAiMsg = ChatMessage(id = placeholderId, sender = "ai", text = "")

        _messages.value = _messages.value + userMsg + placeholderAiMsg
        _uiState.value = AiUiState.Loading

        activeJob = viewModelScope.launch {
            val accumulated = StringBuilder()
            var encounteredError: String? = null

            try {
                repository.streamLocationRecommendations(
                    savedInquiries = savedInquiries,
                    userLists = userLists,
                    userProfile = userProfile,
                    userGoal = trimmed
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Chunk -> {
                            accumulated.append(event.text)
                            val partial = accumulated.toString()
                            _uiState.value = AiUiState.Streaming(partial)
                            updateMessage(placeholderId, partial, isError = false)
                        }
                        is AiStreamEvent.Error -> {
                            encounteredError = event.message
                        }
                    }
                }

                val err = encounteredError
                if (err != null) {
                    val existing = accumulated.toString().trim()
                    val displayText = if (existing.isNotEmpty()) {
                        "$existing\n\n⚠️ $err"
                    } else {
                        err
                    }
                    updateMessage(placeholderId, displayText, isError = true)
                    _uiState.value = AiUiState.Error(err)
                } else {
                    val finalText = accumulated.toString().trim()
                    if (finalText.isNotEmpty()) {
                        updateMessage(placeholderId, finalText, isError = false)
                        _uiState.value = AiUiState.Success(finalText)
                    } else {
                        val msg = "No response received from the AI advisor. Please tap Retry."
                        updateMessage(placeholderId, msg, isError = true)
                        _uiState.value = AiUiState.Error(msg)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Something went wrong reaching the AI advisor."
                updateMessage(placeholderId, msg, isError = true)
                _uiState.value = AiUiState.Error(msg)
            }
        }
    }

    fun retryLastPrompt() {
        val prompt = lastPrompt ?: return
        sendConsultationPrompt(
            goal = prompt,
            savedInquiries = lastSavedInquiries,
            userLists = lastUserLists,
            userProfile = lastUserProfile
        )
    }

    private fun updateMessage(targetId: Long, text: String, isError: Boolean) {
        _messages.value = _messages.value.map { msg ->
            if (msg.id == targetId) msg.copy(text = text, isError = isError) else msg
        }
    }
}
