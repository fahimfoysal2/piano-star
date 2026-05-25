package com.example.piano.domain

import kotlinx.coroutines.flow.Flow

// Domain model representing parental progress tracking metrics
data class ProgressLog(
    val id: Int = 0,
    val date: String, // "YYYY-MM-DD"
    val notesPlayed: Int,
    val songsCompleted: Int,
    val activityMinutes: Double,
    val timestamp: Long = System.currentTimeMillis()
)

// Domain model representing private toddler-recorded compositions
data class Recording(
    val id: Int = 0,
    val title: String,
    val notesData: String, // Serialized notes: "C:0,D:300,E:600..."
    val timestamp: Long = System.currentTimeMillis()
)

// Domain model representing user profiles and daily motivator systems
data class DailyReward(
    val userId: String = "toddler_profile",
    val currentStreak: Int,
    val lastClaimedDate: String, // "YYYY-MM-DD"
    val rewardsClaimedCount: Int
)

// The Repository Interface (Dependency Inversion Principle)
// High-level VM and logic depend on this interface, not the actual database storage layout
interface PianoRepository {
    fun getProgressLogs(): Flow<List<ProgressLog>>
    suspend fun saveProgressLog(log: ProgressLog)
    
    fun getRecordings(): Flow<List<Recording>>
    suspend fun saveRecording(recording: Recording)
    suspend fun deleteRecording(id: Int)
    
    fun getDailyReward(): Flow<DailyReward?>
    suspend fun saveDailyReward(reward: DailyReward)
}
