package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AppFeedbackReview
import com.example.data.model.FriendProfile
import com.example.data.model.LocationInquiry
import com.example.data.model.UserList
import com.example.data.model.UserProfile
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AstroRepository(
    private val db: FirebaseFirestore,
    val activeUserId: String? = Firebase.auth.currentUser?.uid
) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        Firebase.auth.currentUser?.uid
    )

    constructor(context: Context, userId: String?) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        userId
    )

    private val auth = Firebase.auth

    fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    // --- User Profile ---

    fun observeUserProfile(): Flow<UserProfile?> {
        return flow {
            val uid = requireUserId()
            val path = "users/$uid"
            emitAll(
                db.collection("users").document(uid)
                    .snapshots()
                    .map { snapshot ->
                        if (snapshot.exists()) snapshot.toObject(UserProfile::class.java) else null
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(exceptionToLog, OperationType.GET, path)
                        }
                        emit(null)
                    }
            )
        }
    }

    suspend fun saveUserProfile(
        displayName: String,
        email: String,
        birthDate: String?,
        birthTime: String?,
        birthCity: String?,
        birthLat: Double?,
        birthLon: Double?,
        hdType: String?,
        hdAuthority: String?,
        hdProfile: String?,
        hdEnvironment: String?,
        onboardingCompleted: Boolean? = null
    ) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid)
        val existing = try { docRef.get().await() } catch (_: Exception) { null }

        val payload = mutableMapOf<String, Any?>(
            "userId" to uid,
            "displayName" to displayName,
            "email" to email,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (birthDate != null) payload["birthDate"] = birthDate
        if (birthTime != null) payload["birthTime"] = birthTime
        if (birthCity != null) payload["birthCity"] = birthCity
        if (birthLat != null) payload["birthLatitude"] = birthLat
        if (birthLon != null) payload["birthLongitude"] = birthLon
        if (hdType != null) payload["humanDesignType"] = hdType
        if (hdAuthority != null) payload["humanDesignAuthority"] = hdAuthority
        if (hdProfile != null) payload["humanDesignProfile"] = hdProfile
        if (hdEnvironment != null) payload["humanDesignEnvironment"] = hdEnvironment
        if (onboardingCompleted != null) payload["onboardingCompleted"] = onboardingCompleted

        if (existing == null || !existing.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            if (onboardingCompleted == null) {
                payload["onboardingCompleted"] = false
            }
        }

        try {
            docRef.set(payload.filterValues { it != null }, com.google.firebase.firestore.SetOptions.merge()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            throw e
        }
    }

    // --- Custom Lists ---

    fun observeUserLists(): Flow<List<UserList>> {
        return flow {
            val uid = requireUserId()
            val path = "users/$uid/lists"
            emitAll(
                db.collection("users").document(uid).collection("lists")
                    .snapshots()
                    .map { snapshot -> snapshot.toObjects(UserList::class.java) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        emit(emptyList())
                    }
            )
        }
    }

    suspend fun addUserList(name: String, description: String?, colorTag: String?): String {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("lists").document()
        val payload = mutableMapOf<String, Any?>(
            "userId" to uid,
            "name" to name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!description.isNullOrBlank()) payload["description"] = description
        if (!colorTag.isNullOrBlank()) payload["colorTag"] = colorTag

        try {
            docRef.set(payload.filterValues { it != null }).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun updateUserList(listId: String, name: String, description: String?, colorTag: String?) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("lists").document(listId)
        val payload = mutableMapOf<String, Any?>(
            "name" to name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (description != null) payload["description"] = description
        if (colorTag != null) payload["colorTag"] = colorTag

        try {
            docRef.update(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteUserList(listId: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("lists").document(listId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    // --- Location Inquiries ---

    fun observeInquiries(): Flow<List<LocationInquiry>> {
        return flow {
            val uid = requireUserId()
            val path = "users/$uid/inquiries"
            emitAll(
                db.collection("users").document(uid).collection("inquiries")
                    .snapshots()
                    .map { snapshot -> snapshot.toObjects(LocationInquiry::class.java) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        emit(emptyList())
                    }
            )
        }
    }

    suspend fun saveInquiry(
        locationName: String,
        latitude: Double,
        longitude: Double,
        listIds: List<String>,
        topLine: String,
        summary: String,
        resonanceScore: Int,
        category: String?,
        humanDesignInsights: String?,
        humanDesignScore: Int?,
        userNotes: String?,
        vibeChecks: List<String> = emptyList()
    ): String {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("inquiries").document()
        val payload = mutableMapOf<String, Any?>(
            "userId" to uid,
            "locationName" to locationName,
            "latitude" to latitude,
            "longitude" to longitude,
            "listIds" to listIds,
            "topLine" to topLine,
            "summary" to summary,
            "resonanceScore" to resonanceScore,
            "vibeChecks" to vibeChecks.take(30),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!category.isNullOrBlank()) payload["category"] = category
        if (!humanDesignInsights.isNullOrBlank()) payload["humanDesignInsights"] = humanDesignInsights
        if (humanDesignScore != null) payload["humanDesignScore"] = humanDesignScore
        if (!userNotes.isNullOrBlank()) payload["userNotes"] = userNotes

        try {
            docRef.set(payload.filterValues { it != null }).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun updateInquiry(inquiry: LocationInquiry) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("inquiries").document(inquiry.id)
        val payload = mutableMapOf<String, Any?>(
            "locationName" to inquiry.locationName,
            "latitude" to inquiry.latitude,
            "longitude" to inquiry.longitude,
            "listIds" to inquiry.listIds,
            "topLine" to inquiry.topLine,
            "summary" to inquiry.summary,
            "resonanceScore" to inquiry.resonanceScore,
            "vibeChecks" to inquiry.vibeChecks.take(30),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (inquiry.category != null) payload["category"] = inquiry.category
        if (inquiry.humanDesignInsights != null) payload["humanDesignInsights"] = inquiry.humanDesignInsights
        if (inquiry.humanDesignScore != null) payload["humanDesignScore"] = inquiry.humanDesignScore
        if (inquiry.userNotes != null) payload["userNotes"] = inquiry.userNotes

        try {
            docRef.update(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteInquiry(inquiryId: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("inquiries").document(inquiryId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    // --- Saved Travel Friends (Synastry Compatibility) ---

    fun observeFriends(): Flow<List<FriendProfile>> {
        return flow {
            val uid = requireUserId()
            val path = "users/$uid/friends"
            emitAll(
                db.collection("users").document(uid).collection("friends")
                    .snapshots()
                    .map { snapshot -> snapshot.toObjects(FriendProfile::class.java) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        emit(emptyList())
                    }
            )
        }
    }

    suspend fun saveFriend(
        name: String,
        birthDate: String,
        birthTime: String,
        birthCity: String,
        birthLat: Double,
        birthLon: Double,
        hdType: String?,
        sunSign: String?,
        risingSign: String?
    ): String {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("friends").document()
        val payload = mutableMapOf<String, Any?>(
            "userId" to uid,
            "name" to name.trim(),
            "birthDate" to birthDate.trim(),
            "birthTime" to birthTime.trim(),
            "birthCity" to birthCity.trim(),
            "birthLatitude" to birthLat,
            "birthLongitude" to birthLon,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!hdType.isNullOrBlank()) payload["humanDesignType"] = hdType
        if (!sunSign.isNullOrBlank()) payload["sunSign"] = sunSign
        if (!risingSign.isNullOrBlank()) payload["risingSign"] = risingSign

        try {
            docRef.set(payload.filterValues { it != null }).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun deleteFriend(friendId: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("friends").document(friendId)
        try {
            docRef.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            throw e
        }
    }

    // --- Public Community Reviews (Stored in Firebase Console / Firestore) ---

    fun observeReviews(): Flow<List<AppFeedbackReview>> = flow {
        val path = "reviews"
        try {
            emitAll(
                db.collection("reviews")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(30)
                    .snapshots()
                    .map { snapshot -> snapshot.toObjects(AppFeedbackReview::class.java) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        emit(emptyList())
                    }
            )
        } catch (_: Exception) {
            emit(emptyList())
        }
    }

    suspend fun submitReview(
        userName: String,
        rating: Int,
        feedbackText: String,
        favoriteLocation: String? = null
    ): String {
        val uid = requireUserId()
        val docRef = db.collection("reviews").document()
        val payload = mutableMapOf<String, Any?>(
            "userId" to uid,
            "userName" to userName,
            "rating" to rating.coerceIn(1, 5),
            "feedbackText" to feedbackText,
            "websiteAttribution" to "Firebase Console",
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (!favoriteLocation.isNullOrBlank()) {
            payload["favoriteLocation"] = favoriteLocation
        }

        try {
            docRef.set(payload.filterValues { it != null }).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }
}
