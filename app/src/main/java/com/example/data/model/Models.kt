package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val birthDate: String? = null,
    val birthTime: String? = null,
    val birthCity: String? = null,
    val birthLatitude: Double? = null,
    val birthLongitude: Double? = null,
    val humanDesignType: String? = null,
    val humanDesignAuthority: String? = null,
    val humanDesignProfile: String? = null,
    val humanDesignEnvironment: String? = null,
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class UserList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String? = null,
    val colorTag: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class LocationInquiry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val locationName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val listIds: List<String> = emptyList(),
    val topLine: String = "",
    val summary: String = "",
    val resonanceScore: Int = 0,
    val category: String? = null,
    val humanDesignInsights: String? = null,
    val humanDesignScore: Int? = null,
    val userNotes: String? = null,
    val vibeChecks: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class VibeCheckItem(
    val raw: String,
    val rating: Int,
    val moodTag: String,
    val dateLabel: String,
    val note: String
) {
    companion object {
        fun format(rating: Int, moodTag: String, dateLabel: String, note: String): String {
            val cleanMood = moodTag.replace("[", "(").replace("]", ")").replace("|", "/").trim()
            val cleanDate = dateLabel.replace("[", "(").replace("]", ")").replace("|", "/").trim()
            val cleanNote = note.trim()
            return "[${rating.coerceIn(1, 5)}★ | $cleanMood | $cleanDate] $cleanNote"
        }

        fun parse(raw: String): VibeCheckItem {
            val trimmed = raw.trim()
            if (trimmed.startsWith("[")) {
                val closeIdx = trimmed.indexOf(']')
                if (closeIdx > 1) {
                    val header = trimmed.substring(1, closeIdx)
                    val body = trimmed.substring(closeIdx + 1).trim()
                    val parts = header.split("|").map { it.trim() }
                    if (parts.size >= 3) {
                        val stars = parts[0].filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 5) ?: 5
                        return VibeCheckItem(
                            raw = raw,
                            rating = stars,
                            moodTag = parts[1].ifBlank { "Vibe Check" },
                            dateLabel = parts[2].ifBlank { "Recent" },
                            note = body
                        )
                    }
                }
            }
            return VibeCheckItem(
                raw = raw,
                rating = 5,
                moodTag = "Vibe Check",
                dateLabel = "Saved",
                note = trimmed
            )
        }
    }
}

@IgnoreExtraProperties
data class AppFeedbackReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Int = 5,
    val feedbackText: String = "",
    val favoriteLocation: String? = null,
    val websiteAttribution: String = "Firebase Console",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FriendProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val birthDate: String = "",
    val birthTime: String = "",
    val birthCity: String = "",
    val birthLatitude: Double = 0.0,
    val birthLongitude: Double = 0.0,
    val humanDesignType: String? = null,
    val sunSign: String? = null,
    val risingSign: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
