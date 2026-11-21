package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.astro.DetailedLocationProfile
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.flow.Flow
import java.util.Locale
import kotlin.math.roundToInt

@Entity(tableName = "offline_packs")
data class OfflineLocationPack(
    @PrimaryKey val locationKey: String,
    val locationName: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val overallScore: Int,
    val hdScore: Int,
    val topLine: String,
    val dominantTheme: String,
    val brunchVerdict: String,
    val serializedSnapshotJson: String,
    val cachedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class OfflineHistoricalLineDto(
    val eraLabel: String,
    val yearRange: String,
    val planetLine: String,
    val intensity: Int,
    val headline: String,
    val storySummary: String
)

@JsonClass(generateAdapter = true)
data class OfflineInfluenceDto(
    val title: String,
    val natalReference: String,
    val locationalLine: String,
    val isPositive: Boolean,
    val impactScore: Int,
    val explanation: String
)

@JsonClass(generateAdapter = true)
data class OfflineProfileSnapshot(
    val readingSummary: String,
    val humanDesignAnalysis: String,
    val careerScore: Int,
    val loveScore: Int,
    val relocationScore: Int,
    val travelScore: Int,
    val spiritualScore: Int,
    val userNotes: String,
    val vibeChecks: List<String>,
    val historicalLines: List<OfflineHistoricalLineDto>,
    val positiveInfluences: List<OfflineInfluenceDto>,
    val negativeInfluences: List<OfflineInfluenceDto>
)

@Dao
interface OfflinePackDao {
    @Query("SELECT * FROM offline_packs ORDER BY cachedAtMillis DESC")
    fun observeAllPacks(): Flow<List<OfflineLocationPack>>

    @Query("SELECT * FROM offline_packs WHERE locationKey = :key LIMIT 1")
    suspend fun getPack(key: String): OfflineLocationPack?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPack(pack: OfflineLocationPack)

    @Query("DELETE FROM offline_packs WHERE locationKey = :key")
    suspend fun deletePack(key: String)
}

@Database(
    entities = [
        OfflineLocationPack::class,
        LocalUserProfileEntity::class,
        LocalUserListEntity::class,
        LocalLocationInquiryEntity::class,
        LocalFriendEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun offlinePackDao(): OfflinePackDao
    abstract fun localWorkspaceDao(): LocalWorkspaceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gtrippin_offline.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class OfflinePackRepository(private val dao: OfflinePackDao) {
    private val moshi = Moshi.Builder().build()
    private val snapshotAdapter = moshi.adapter(OfflineProfileSnapshot::class.java)

    val allPacks: Flow<List<OfflineLocationPack>> = dao.observeAllPacks()

    suspend fun cacheLocationProfile(
        profile: DetailedLocationProfile,
        userNotes: String,
        vibeChecks: List<String>
    ): OfflineLocationPack {
        val snapshot = OfflineProfileSnapshot(
            readingSummary = profile.reading.readingSummary,
            humanDesignAnalysis = profile.reading.humanDesignAnalysis,
            careerScore = profile.reading.careerScore,
            loveScore = profile.reading.loveScore,
            relocationScore = profile.reading.relocationScore,
            travelScore = profile.reading.travelScore,
            spiritualScore = profile.reading.spiritualScore,
            userNotes = userNotes,
            vibeChecks = vibeChecks,
            historicalLines = profile.historicalPlanetaryLines.map {
                OfflineHistoricalLineDto(
                    eraLabel = it.eraLabel,
                    yearRange = it.yearRange,
                    planetLine = "${it.planet.symbol} ${it.planet.displayName} ${it.angle.code}",
                    intensity = it.intensity,
                    headline = it.headline,
                    storySummary = it.storySummary
                )
            },
            positiveInfluences = profile.positiveInfluences.map {
                OfflineInfluenceDto(
                    title = it.title,
                    natalReference = it.natalReference,
                    locationalLine = it.locationalLine,
                    isPositive = true,
                    impactScore = it.impactScore,
                    explanation = it.explanation
                )
            },
            negativeInfluences = profile.negativeInfluences.map {
                OfflineInfluenceDto(
                    title = it.title,
                    natalReference = it.natalReference,
                    locationalLine = it.locationalLine,
                    isPositive = false,
                    impactScore = it.impactScore,
                    explanation = it.explanation
                )
            }
        )
        val key = buildLocationKey(
            profile.reading.locationName,
            profile.reading.latitude,
            profile.reading.longitude
        )
        val pack = OfflineLocationPack(
            locationKey = key,
            locationName = profile.reading.locationName,
            country = profile.cityInfo?.country ?: "Destination",
            latitude = profile.reading.latitude,
            longitude = profile.reading.longitude,
            overallScore = profile.reading.overallResonanceScore,
            hdScore = profile.reading.humanDesignScore,
            topLine = profile.reading.dominantLines.firstOrNull()?.line?.label ?: "Open Cosmic Sky",
            dominantTheme = profile.reading.dominantTheme,
            brunchVerdict = profile.brunchVerdict,
            serializedSnapshotJson = snapshotAdapter.toJson(snapshot),
            cachedAtMillis = System.currentTimeMillis()
        )
        dao.upsertPack(pack)
        return pack
    }

    suspend fun removePack(locationName: String, latitude: Double, longitude: Double) {
        dao.deletePack(buildLocationKey(locationName, latitude, longitude))
    }

    suspend fun getPack(locationName: String, latitude: Double, longitude: Double): OfflineLocationPack? {
        return dao.getPack(buildLocationKey(locationName, latitude, longitude))
    }

    fun parseSnapshot(pack: OfflineLocationPack): OfflineProfileSnapshot? {
        return try {
            snapshotAdapter.fromJson(pack.serializedSnapshotJson)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun buildLocationKey(name: String, lat: Double, lon: Double): String {
            val cleanName = name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
            val latBucket = (lat * 10).roundToInt()
            val lonBucket = (lon * 10).roundToInt()
            return "${cleanName}_${latBucket}_${lonBucket}"
        }
    }
}
