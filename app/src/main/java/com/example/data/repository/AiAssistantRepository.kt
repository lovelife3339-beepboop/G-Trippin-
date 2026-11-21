package com.example.data.repository

import android.util.Log
import com.example.data.model.LocationInquiry
import com.example.data.model.UserList
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiAssistantRepository"

class AiAssistantRepository {

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash"
        )
    }

    /**
     * Streams personalized location suggestions and opportunities based on
     * user's saved inquiries, lists, and Human Design profile.
     */
    fun streamLocationRecommendations(
        savedInquiries: List<LocationInquiry>,
        userLists: List<UserList>,
        userProfile: UserProfile?,
        userGoal: String
    ): Flow<String> = flow {
        val prompt = buildString {
            appendLine("You are an expert Astrocartography and Human Design Location Consultant.")
            appendLine("Provide personalized location recommendations and deep insights based on the user's astrological lines and Human Design energy dynamics.")
            appendLine()
            appendLine("USER PROFILE:")
            appendLine("- Display Name: ${userProfile?.displayName ?: "Traveler"}")
            if (!userProfile?.birthCity.isNullOrBlank()) {
                appendLine("- Birth Origin: ${userProfile?.birthCity} (${userProfile?.birthDate} ${userProfile?.birthTime})")
            }
            if (!userProfile?.humanDesignType.isNullOrBlank()) {
                appendLine("- Human Design Type: ${userProfile?.humanDesignType}")
                appendLine("- HD Authority: ${userProfile?.humanDesignAuthority ?: "Not specified"}")
                appendLine("- HD Environment: ${userProfile?.humanDesignEnvironment ?: "Not specified"}")
            }
            appendLine()
            appendLine("USER'S SAVED LISTS:")
            if (userLists.isEmpty()) {
                appendLine("- No custom lists yet.")
            } else {
                userLists.forEach { list ->
                    appendLine("• ${list.name}: ${list.description ?: "General collection"}")
                }
            }
            appendLine()
            appendLine("USER'S SAVED LOCATIONS & READINGS:")
            if (savedInquiries.isEmpty()) {
                appendLine("- User is exploring new global destinations.")
            } else {
                savedInquiries.forEach { inq ->
                    appendLine("• ${inq.locationName} (${inq.topLine}, Score: ${inq.resonanceScore}/100, Theme: ${inq.category ?: "General"})")
                    if (!inq.userNotes.isNullOrBlank()) appendLine("  User Notes: ${inq.userNotes}")
                }
            }
            appendLine()
            appendLine("USER REQUEST/GOAL: $userGoal")
            appendLine()
            appendLine("YOUR CONSULTATION SHOULD INCLUDE:")
            appendLine("1. **Synthesized Analysis**: How the user's saved preferences, planetary line patterns (Sun, Venus, Jupiter, Mars, Moon, Saturn, Uranus, Neptune, Pluto across MC/IC/AC/DC), and Human Design Type/Environment align.")
            appendLine("2. **3 Recommended Alternative / Complementary Locations**: Name specific global cities, their planetary line resonance, and why they serve the user's travel or relocation intentions.")
            appendLine("3. **Opportunities & Pitfalls**: Astrological and energetic highs and vulnerabilities to watch for.")
            appendLine("4. **Actionable Wisdom**: Practical advice on timing or acclimatizing to these regional frequencies.")
            appendLine("Keep tone inspiring, sophisticated, astrologically precise, and directly actionable.")
        }

        try {
            withTimeout(60_000L) {
                model.generateContentStream(prompt).collect { chunk ->
                    val text = chunk.text.orEmpty()
                    if (text.isNotEmpty()) {
                        emit(text)
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI recommendation timed out", e)
            emit("\n\n*The consultation timed out after 60 seconds. Please try asking a more specific question.*")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI recommendation failed", e)
            emit("\n\n*Astrocartography consultation unavailable: ${e.localizedMessage ?: "Unknown error"}.*")
        }
    }

    /**
     * Deep dive into a specific location inquiry.
     */
    fun streamLocationDeepDive(
        inquiry: LocationInquiry,
        userProfile: UserProfile?
    ): Flow<String> = flow {
        val prompt = buildString {
            appendLine("You are an expert Astrocartography and Human Design Locational Astrologer.")
            appendLine("Provide an in-depth breakdown for the location: ${inquiry.locationName} (${inquiry.latitude}, ${inquiry.longitude}).")
            appendLine("Planetary Line: ${inquiry.topLine}")
            appendLine("Resonance Score: ${inquiry.resonanceScore}/100 (Theme: ${inquiry.category ?: "Balanced"})")
            appendLine("Current Summary: ${inquiry.summary}")
            if (!inquiry.userNotes.isNullOrBlank()) appendLine("User Notes: ${inquiry.userNotes}")
            if (!userProfile?.humanDesignType.isNullOrBlank()) {
                appendLine("User HD Type: ${userProfile?.humanDesignType}, Authority: ${userProfile?.humanDesignAuthority}, Environment: ${userProfile?.humanDesignEnvironment}")
            }
            appendLine()
            appendLine("Explain:")
            appendLine("1. Exactly how this planetary line influences career, relationships, inner peace, and energy.")
            appendLine("2. Relocation pros and cons vs short-term travel pros and cons.")
            appendLine("3. Human Design conditioning: How someone with the user's energy type and authority thrives or struggles in this specific environment.")
            appendLine("4. Rituals or best activities to activate this location's highest positive potential.")
        }

        try {
            withTimeout(60_000L) {
                model.generateContentStream(prompt).collect { chunk ->
                    val text = chunk.text.orEmpty()
                    if (text.isNotEmpty()) emit(text)
                }
            }
        } catch (e: TimeoutCancellationException) {
            emit("\n\n*Deep dive timed out. Please retry.*")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Deep dive failed", e)
            emit("\n\n*Deep dive failed: ${e.localizedMessage}*")
        }
    }
}
