package com.example.piano.data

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
import com.example.piano.domain.DailyReward
import com.example.piano.domain.PianoRepository
import com.example.piano.domain.ProgressLog
import com.example.piano.domain.Recording
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Database Entities mapping SQLite rows to Room entities
@Entity(tableName = "progress_logs")
data class ProgressLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val notesPlayed: Int,
    val songsCompleted: Int,
    val activityMinutes: Double,
    val timestamp: Long
) {
    fun toDomain() = ProgressLog(id, date, notesPlayed, songsCompleted, activityMinutes, timestamp)
    companion object {
        fun fromDomain(domain: ProgressLog) = ProgressLogEntity(
            id = domain.id,
            date = domain.date,
            notesPlayed = domain.notesPlayed,
            songsCompleted = domain.songsCompleted,
            activityMinutes = domain.activityMinutes,
            timestamp = domain.timestamp
        )
    }
}

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val notesData: String,
    val timestamp: Long
) {
    fun toDomain() = Recording(id, title, notesData, timestamp)
    companion object {
        fun fromDomain(domain: Recording) = RecordingEntity(
            id = domain.id,
            title = domain.title,
            notesData = domain.notesData,
            timestamp = domain.timestamp
        )
    }
}

@Entity(tableName = "daily_rewards")
data class DailyRewardEntity(
    @PrimaryKey val userId: String,
    val currentStreak: Int,
    val lastClaimedDate: String,
    val rewardsClaimedCount: Int
) {
    fun toDomain() = DailyReward(userId, currentStreak, lastClaimedDate, rewardsClaimedCount)
    companion object {
        fun fromDomain(domain: DailyReward) = DailyRewardEntity(
            userId = domain.userId,
            currentStreak = domain.currentStreak,
            lastClaimedDate = domain.lastClaimedDate,
            rewardsClaimedCount = domain.rewardsClaimedCount
        )
    }
}

// Room Data Access Objects
@Dao
interface ProgressLogDao {
    @Query("SELECT * FROM progress_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<ProgressLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ProgressLogEntity)
}

@Dao
interface RecordingDao {
    @Query("SELECT * FROM recordings ORDER BY timestamp DESC")
    fun getAllRecordings(): Flow<List<RecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: RecordingEntity)

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteRecording(id: Int)
}

@Dao
interface DailyRewardDao {
    @Query("SELECT * FROM daily_rewards WHERE userId = :userId LIMIT 1")
    fun getReward(userId: String): Flow<DailyRewardEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReward(reward: DailyRewardEntity)
}

// Room SQLite Database Class with Singleton instantiation
@Database(
    entities = [ProgressLogEntity::class, RecordingEntity::class, DailyRewardEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PianoDatabase : RoomDatabase() {
    abstract fun progressLogDao(): ProgressLogDao
    abstract fun recordingDao(): RecordingDao
    abstract fun dailyRewardDao(): DailyRewardDao

    companion object {
        @Volatile
        private var INSTANCE: PianoDatabase? = null

        fun getDatabase(context: Context): PianoDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PianoDatabase::class.java,
                    "piano_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

// Standard Repository Implementation conforming to Dependency Inversion
class PianoRepositoryImpl(private val db: PianoDatabase) : PianoRepository {
    override fun getProgressLogs(): Flow<List<ProgressLog>> {
        return db.progressLogDao().getAllLogs().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun saveProgressLog(log: ProgressLog) {
        db.progressLogDao().insertLog(ProgressLogEntity.fromDomain(log))
    }

    override fun getRecordings(): Flow<List<Recording>> {
        return db.recordingDao().getAllRecordings().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun saveRecording(recording: Recording) {
        db.recordingDao().insertRecording(RecordingEntity.fromDomain(recording))
    }

    override suspend fun deleteRecording(id: Int) {
        db.recordingDao().deleteRecording(id)
    }

    override fun getDailyReward(): Flow<DailyReward?> {
        return db.dailyRewardDao().getReward("toddler_profile").map { entity ->
            entity?.toDomain()
        }
    }

    override suspend fun saveDailyReward(reward: DailyReward) {
        db.dailyRewardDao().insertReward(DailyRewardEntity.fromDomain(reward))
    }
}
