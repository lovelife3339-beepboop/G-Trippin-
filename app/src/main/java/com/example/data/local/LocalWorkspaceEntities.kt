package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.data.model.FriendProfile
import com.example.data.model.LocationInquiry
import com.example.data.model.UserList
import com.example.data.model.UserProfile
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

@Entity(tableName = "local_user_profile")
data class LocalUserProfileEntity(
    @PrimaryKey val id: String = LOCAL_PROFILE_ID,
    val displayName: String,
    val email: String,
    val birthDate: String?,
    val birthTime: String?,
    val birthCity: String?,
    val birthLatitude: Double?,
    val birthLongitude: Double?,
    val humanDesignType: String?,
    val humanDesignAuthority: String?,
    val humanDesignProfile: String?,
    val humanDesignEnvironment: String?,
    val onboardingCompleted: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val LOCAL_PROFILE_ID = "local_user"
    }
}

@Entity(tableName = "local_user_lists")
data class LocalUserListEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String?,
    val colorTag: String?,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_inquiries")
data class LocalLocationInquiryEntity(
    @PrimaryKey val id: String,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val listIdsJson: String,
    val topLine: String,
    val summary: String,
    val resonanceScore: Int,
    val category: String?,
    val humanDesignInsights: String?,
    val humanDesignScore: Int?,
    val userNotes: String?,
    val vibeChecksJson: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_friends")
data class LocalFriendEntity(
    @PrimaryKey val id: String,
    val name: String,
    val birthDate: String,
    val birthTime: String,
    val birthCity: String,
    val birthLatitude: Double,
    val birthLongitude: Double,
    val humanDesignType: String?,
    val sunSign: String?,
    val risingSign: String?,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface LocalWorkspaceDao {
    @Query("SELECT * FROM local_user_profile WHERE id = 'local_user' LIMIT 1")
    fun observeProfile(): Flow<LocalUserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(entity: LocalUserProfileEntity)

    @Query("SELECT * FROM local_user_lists ORDER BY updatedAtMillis DESC")
    fun observeLists(): Flow<List<LocalUserListEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertList(entity: LocalUserListEntity)

    @Query("DELETE FROM local_user_lists WHERE id = :id")
    suspend fun deleteList(id: String)

    @Query("SELECT * FROM local_inquiries ORDER BY updatedAtMillis DESC")
    fun observeInquiries(): Flow<List<LocalLocationInquiryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInquiry(entity: LocalLocationInquiryEntity)

    @Query("DELETE FROM local_inquiries WHERE id = :id")
    suspend fun deleteInquiry(id: String)

    @Query("SELECT * FROM local_friends ORDER BY updatedAtMillis DESC")
    fun observeFriends(): Flow<List<LocalFriendEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFriend(entity: LocalFriendEntity)

    @Query("DELETE FROM local_friends WHERE id = :id")
    suspend fun deleteFriend(id: String)
}

class LocalAppRepository(private val dao: LocalWorkspaceDao) {
    private val moshi = Moshi.Builder().build()
    private val listType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stringListAdapter = moshi.adapter<List<String>>(listType)

    fun observeUserProfile(): Flow<UserProfile?> = dao.observeProfile().map { entity ->
        entity?.let {
            UserProfile(
                id = it.id,
                userId = it.id,
                displayName = it.displayName,
                email = it.email,
                birthDate = it.birthDate,
                birthTime = it.birthTime,
                birthCity = it.birthCity,
                birthLatitude = it.birthLatitude,
                birthLongitude = it.birthLongitude,
                humanDesignType = it.humanDesignType,
                humanDesignAuthority = it.humanDesignAuthority,
                humanDesignProfile = it.humanDesignProfile,
                humanDesignEnvironment = it.humanDesignEnvironment,
                onboardingCompleted = it.onboardingCompleted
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
        onboardingCompleted: Boolean = false
    ) {
        dao.upsertProfile(
            LocalUserProfileEntity(
                displayName = displayName,
                email = email,
                birthDate = birthDate,
                birthTime = birthTime,
                birthCity = birthCity,
                birthLatitude = birthLat,
                birthLongitude = birthLon,
                humanDesignType = hdType,
                humanDesignAuthority = hdAuthority,
                humanDesignProfile = hdProfile,
                humanDesignEnvironment = hdEnvironment,
                onboardingCompleted = onboardingCompleted,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun observeUserLists(): Flow<List<UserList>> = dao.observeLists().map { list ->
        list.map {
            UserList(
                id = it.id,
                userId = LocalUserProfileEntity.LOCAL_PROFILE_ID,
                name = it.name,
                description = it.description,
                colorTag = it.colorTag
            )
        }
    }

    suspend fun addUserList(name: String, description: String?, colorTag: String?): String {
        val id = "local_list_${UUID.randomUUID()}"
        dao.upsertList(
            LocalUserListEntity(
                id = id,
                name = name,
                description = description,
                colorTag = colorTag
            )
        )
        return id
    }

    suspend fun updateUserList(listId: String, name: String, description: String?, colorTag: String?) {
        dao.upsertList(
            LocalUserListEntity(
                id = listId,
                name = name,
                description = description,
                colorTag = colorTag
            )
        )
    }

    suspend fun deleteUserList(listId: String) {
        dao.deleteList(listId)
    }

    fun observeInquiries(): Flow<List<LocationInquiry>> = dao.observeInquiries().map { list ->
        list.map {
            LocationInquiry(
                id = it.id,
                userId = LocalUserProfileEntity.LOCAL_PROFILE_ID,
                locationName = it.locationName,
                latitude = it.latitude,
                longitude = it.longitude,
                listIds = decodeStrings(it.listIdsJson),
                topLine = it.topLine,
                summary = it.summary,
                resonanceScore = it.resonanceScore,
                category = it.category,
                humanDesignInsights = it.humanDesignInsights,
                humanDesignScore = it.humanDesignScore,
                userNotes = it.userNotes,
                vibeChecks = decodeStrings(it.vibeChecksJson)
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
        val id = "local_inq_${UUID.randomUUID()}"
        dao.upsertInquiry(
            LocalLocationInquiryEntity(
                id = id,
                locationName = locationName,
                latitude = latitude,
                longitude = longitude,
                listIdsJson = stringListAdapter.toJson(listIds),
                topLine = topLine,
                summary = summary,
                resonanceScore = resonanceScore,
                category = category,
                humanDesignInsights = humanDesignInsights,
                humanDesignScore = humanDesignScore,
                userNotes = userNotes,
                vibeChecksJson = stringListAdapter.toJson(vibeChecks.take(30))
            )
        )
        return id
    }

    suspend fun updateInquiry(inquiry: LocationInquiry) {
        dao.upsertInquiry(
            LocalLocationInquiryEntity(
                id = inquiry.id,
                locationName = inquiry.locationName,
                latitude = inquiry.latitude,
                longitude = inquiry.longitude,
                listIdsJson = stringListAdapter.toJson(inquiry.listIds),
                topLine = inquiry.topLine,
                summary = inquiry.summary,
                resonanceScore = inquiry.resonanceScore,
                category = inquiry.category,
                humanDesignInsights = inquiry.humanDesignInsights,
                humanDesignScore = inquiry.humanDesignScore,
                userNotes = inquiry.userNotes,
                vibeChecksJson = stringListAdapter.toJson(inquiry.vibeChecks.take(30))
            )
        )
    }

    suspend fun deleteInquiry(inquiryId: String) {
        dao.deleteInquiry(inquiryId)
    }

    fun observeFriends(): Flow<List<FriendProfile>> = dao.observeFriends().map { list ->
        list.map {
            FriendProfile(
                id = it.id,
                userId = LocalUserProfileEntity.LOCAL_PROFILE_ID,
                name = it.name,
                birthDate = it.birthDate,
                birthTime = it.birthTime,
                birthCity = it.birthCity,
                birthLatitude = it.birthLatitude,
                birthLongitude = it.birthLongitude,
                humanDesignType = it.humanDesignType,
                sunSign = it.sunSign,
                risingSign = it.risingSign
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
        val id = "local_friend_${UUID.randomUUID()}"
        dao.upsertFriend(
            LocalFriendEntity(
                id = id,
                name = name.trim(),
                birthDate = birthDate.trim(),
                birthTime = birthTime.trim(),
                birthCity = birthCity.trim(),
                birthLatitude = birthLat,
                birthLongitude = birthLon,
                humanDesignType = hdType,
                sunSign = sunSign,
                risingSign = risingSign
            )
        )
        return id
    }

    suspend fun deleteFriend(friendId: String) {
        dao.deleteFriend(friendId)
    }

    private fun decodeStrings(json: String): List<String> {
        return try {
            stringListAdapter.fromJson(json).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }
}
