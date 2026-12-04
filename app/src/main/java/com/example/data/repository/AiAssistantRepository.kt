package com.example.data.repository

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import com.example.data.model.LocationInquiry
import com.example.data.model.UserList
import com.example.data.model.UserProfile

private const val TAG = "AiAssistantRepository"

sealed interface AiStreamEvent {
    data class Chunk(val text: String) : AiStreamEvent
    data class Error(val message: String, val isTimeout: Boolean = false) : AiStreamEvent
}

class AiAssistantRepository {

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash"
        )
    }

    private val fastFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite"
        )
    }

    fun buildConsultationPrompt(
        savedInquiries: List<LocationInquiry>,
        userLists: List<UserList>,
        userProfile: UserProfile?,
        userGoal: String
    ): String {
        val isComparisonRequest = userGoal.contains("compare", ignoreCase = true) ||
            userGoal.contains("versus", ignoreCase = true) ||
            userGoal.contains(" vs ", ignoreCase = true) ||
            userGoal.contains("head-to-head", ignoreCase = true)

        return buildString {
            appendLine("You are G Trippin's candid, street-smart travel & chart advisor.")
            appendLine("VOICE RULES (CRITICAL):")
            appendLine("- Hand the user the real-deal vibe straight up — talk like a sharp, honest friend who knows both the city streets and their birth chart.")
            appendLine("- ZERO robotic filler, generic astrology clichés ('cosmic tapestry', 'vibrational frequency', 'embrace the journey'), or corporate hedging.")
            appendLine("- Keep every point plain English, grounded in day-to-day reality (money, pace, people, mood, energy drain vs charge).")
            appendLine()
            appendLine("USER PROFILE:")
            appendLine("- Name: ${userProfile?.displayName ?: "Traveler"}")
            if (!userProfile?.birthCity.isNullOrBlank()) {
                appendLine("- Birth Details: ${userProfile?.birthCity} (${userProfile?.birthDate ?: ""} ${userProfile?.birthTime ?: ""})")
            }
            if (!userProfile?.humanDesignType.isNullOrBlank()) {
                appendLine("- Human Design: ${userProfile?.humanDesignType} | Decision Style: ${userProfile?.humanDesignAuthority ?: "Not set"} | Best Space: ${userProfile?.humanDesignEnvironment ?: "Not set"}")
            }

            if (userLists.isNotEmpty()) {
                appendLine()
                appendLine("SAVED LISTS: ${userLists.take(5).joinToString(", ") { it.name }}")
            }

            if (savedInquiries.isNotEmpty()) {
                appendLine()
                appendLine("SAVED CITIES (TOP RECENT):")
                savedInquiries.take(6).forEach { inq ->
                    val shortNotes = inq.userNotes?.takeIf { it.isNotBlank() }?.take(120)
                    append("• ${inq.locationName} (${inq.topLine}, Score ${inq.resonanceScore}/100)")
                    if (shortNotes != null) append(" — Note: $shortNotes")
                    appendLine()
                }
            }

            appendLine()
            appendLine("USER QUESTION: $userGoal")
            appendLine()
            if (isComparisonRequest) {
                appendLine("FORMAT THIS CITY SHOWDOWN CLEARLY (NO FLUFF):")
                appendLine("1. **The Real Vibe**: 1–2 direct sentences contrasting what daily life actually feels like in each city for this user.")
                appendLine("2. **City-by-City — The Lift & The Grit**: For EACH city, give two punchy bullets:")
                appendLine("   - **The Lift**: Real upside, momentum, wins, and why their chart/Human Design clicks here.")
                appendLine("   - **The Grit**: Honest friction, burnout traps, local pace/cost/social downsides, and what tests their patience.")
                appendLine("3. **Bottom Line Call**: Tell them plainly which city wins for making big moves vs recharging/living well right now.")
            } else {
                appendLine("FORMAT CLEARLY WITH THE LIFT & THE GRIT:")
                appendLine("1. **The Real Vibe**: Plain-English read on how their chart & Human Design actually play out here.")
                appendLine("2. **The Lift**: Top cities or moves that actually give them energy, luck, or momentum — and why.")
                appendLine("3. **The Grit**: Honest friction, watch-outs, and battery drains to plan around.")
                appendLine("4. **Next Move**: One concrete travel or timing step.")
            }
        }
    }

    /**
     * Streams personalized location consultation responses with a fast unary fallback
     * if the primary streaming call times out before producing output.
     */
    fun streamLocationRecommendations(
        savedInquiries: List<LocationInquiry>,
        userLists: List<UserList>,
        userProfile: UserProfile?,
        userGoal: String
    ): Flow<AiStreamEvent> = flow {
        val prompt = buildConsultationPrompt(savedInquiries, userLists, userProfile, userGoal)

        var emittedAnyChunk = false
        try {
            withTimeout(30_000L) {
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    val text = chunk.text.orEmpty()
                    if (text.isNotEmpty()) {
                        emittedAnyChunk = true
                        emit(AiStreamEvent.Chunk(text))
                    }
                }
            }
            if (!emittedAnyChunk) {
                // Retry once with fast unary model if stream ended empty
                val fallbackText = withTimeout(30_000L) {
                    fastFallbackModel.generateContent(prompt).text.orEmpty()
                }
                if (fallbackText.isNotBlank()) {
                    emit(AiStreamEvent.Chunk(fallbackText))
                } else {
                    emit(AiStreamEvent.Error("The AI advisor returned an empty response. Please try again."))
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Primary stream timed out; emittedAnyChunk=$emittedAnyChunk", e)
            if (emittedAnyChunk) {
                emit(AiStreamEvent.Error("The response took too long to finish.", isTimeout = true))
            } else {
                // Fallback to fast non-streaming flash-lite call before surfacing timeout
                try {
                    val fastResponse = withTimeout(30_000L) {
                        fastFallbackModel.generateContent(prompt)
                    }
                    val text = fastResponse.text
                    if (!text.isNullOrBlank()) {
                        emit(AiStreamEvent.Chunk(text))
                    } else {
                        emit(AiStreamEvent.Error("The AI advisor timed out before replying. Please tap Retry.", isTimeout = true))
                    }
                } catch (fallbackTimeout: TimeoutCancellationException) {
                    Log.e(TAG, "AI fallback also timed out", fallbackTimeout)
                    emit(AiStreamEvent.Error("Connection timed out while contacting Gemini AI. Check your connection and tap Retry.", isTimeout = true))
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (fallbackErr: Exception) {
                    Log.e(TAG, "AI fallback failed after timeout", fallbackErr)
                    emit(AiStreamEvent.Error(fallbackErr.localizedMessage ?: "AI consultation failed after timing out."))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI recommendation failed", e)
            emit(AiStreamEvent.Error(e.localizedMessage ?: "Could not reach the AI advisor. Please try again."))
        }
    }

    /**
     * Deep dive into a specific location inquiry.
     */
    fun streamLocationDeepDive(
        inquiry: LocationInquiry,
        userProfile: UserProfile?
    ): Flow<AiStreamEvent> = flow {
        val prompt = buildString {
            appendLine("You are G Trippin's candid, street-smart travel & chart advisor.")
            appendLine("Give the real-deal vibe of living in or visiting ${inquiry.locationName} (${inquiry.latitude}, ${inquiry.longitude}) with zero robotic filler.")
            appendLine("Main Line: ${inquiry.topLine} | Vibe Score: ${inquiry.resonanceScore}/100 (${inquiry.category ?: "Balanced"})")
            if (!inquiry.userNotes.isNullOrBlank()) appendLine("User Notes: ${inquiry.userNotes.take(200)}")
            if (!userProfile?.humanDesignType.isNullOrBlank()) {
                appendLine("Human Design: ${userProfile?.humanDesignType}, Decision Style: ${userProfile?.humanDesignAuthority}, Best Space: ${userProfile?.humanDesignEnvironment}")
            }
            appendLine()
            appendLine("Lay it out cleanly:")
            appendLine("1. **The Real Vibe**: What stepping off the plane and spending a week here actually feels like.")
            appendLine("2. **The Lift**: Where momentum, social chemistry, and easy wins show up.")
            appendLine("3. **The Grit**: Honest trade-offs — burnout traps, cost/pace friction, and who this city tests.")
            appendLine("4. **Short Trip vs Moving**: Straight call on visiting vs staying long-term based on their Human Design.")
        }

        try {
            var emitted = false
            withTimeout(45_000L) {
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    val text = chunk.text.orEmpty()
                    if (text.isNotEmpty()) {
                        emitted = true
                        emit(AiStreamEvent.Chunk(text))
                    }
                }
            }
            if (!emitted) {
                emit(AiStreamEvent.Error("Deep dive returned an empty response. Please try again."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Deep dive timed out", e)
            emit(AiStreamEvent.Error("Deep dive timed out. Please tap Retry.", isTimeout = true))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Deep dive failed", e)
            emit(AiStreamEvent.Error(e.localizedMessage ?: "Deep dive failed."))
        }
    }
}
