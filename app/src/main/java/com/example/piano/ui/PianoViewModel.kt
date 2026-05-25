package com.example.piano.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.piano.audio.PianoSynth
import com.example.piano.data.PianoDatabase
import com.example.piano.data.PianoRepositoryImpl
import com.example.piano.domain.DailyReward
import com.example.piano.domain.PianoRepository
import com.example.piano.domain.ProgressLog
import com.example.piano.domain.Recording
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Nursery Rhyme definition containing note lists playable by toddlers
data class NurseryRhyme(
    val title: String,
    val description: String,
    val emoji: String,
    val notes: List<String>
)

// Main screen router representation
enum class AppScreen {
    FreePlay,
    NurseryRhymes,
    Recordings,
    ParentDashboard
}

class PianoViewModel(application: Application) : AndroidViewModel(application) {

    private val db = PianoDatabase.getDatabase(application)
    private val repository: PianoRepository = PianoRepositoryImpl(db)

    // Current screen - Defaults strictly to FreePlay on app open (as requested)
    private val _currentScreen = MutableStateFlow(AppScreen.FreePlay)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    // Interactive security gate to isolate toddlers from parental settings
    private val _isSandboxLocked = MutableStateFlow(true)
    val isSandboxLocked: StateFlow<Boolean> = _isSandboxLocked.asStateFlow()

    // Current numeric code for passcode overrides (for Parent dashboard and sandbox exiting)
    private val _parentPasscode = MutableStateFlow("1234") // Default placeholder PIN
    val parentPasscode: StateFlow<String> = _parentPasscode.asStateFlow()

    // Transient notes counter and session tracks
    private val _notesPlayedInSession = MutableStateFlow(0)
    val notesPlayedInSession: StateFlow<Int> = _notesPlayedInSession.asStateFlow()

    private val _songsCompletedCount = MutableStateFlow(0)
    val songsCompletedCount: StateFlow<Int> = _songsCompletedCount.asStateFlow()

    private var sessionStartTime: Long = System.currentTimeMillis()

    // Recording operations
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    // Temporary storage for buffered recordings in this active session
    private val recordingBuffer = mutableListOf<Pair<String, Long>>()
    private var recordingStartTimestamp: Long = 0

    // List of saved recordings
    val recordings: StateFlow<List<Recording>> = repository.getRecordings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active song state for Practice Module
    private val _selectedSong = MutableStateFlow<NurseryRhyme?>(null)
    val selectedSong: StateFlow<NurseryRhyme?> = _selectedSong.asStateFlow()

    private val _currentNoteIndex = MutableStateFlow(0)
    val currentNoteIndex: StateFlow<Int> = _currentNoteIndex.asStateFlow()

    // List of available songs
    val nurseryRhymes = listOf(
        NurseryRhyme(
            title = "Twinkle Twinkle Little Star",
            description = "A peaceful cosmic lullaby",
            emoji = "🌟",
            notes = listOf("C", "C", "G", "G", "A", "A", "G", "F", "F", "E", "E", "D", "D", "C")
        ),
        NurseryRhyme(
            title = "Mary Had a Little Lamb",
            description = "A bouncy little story",
            emoji = "🐑",
            notes = listOf("E", "D", "C", "D", "E", "E", "E", "D", "D", "D", "E", "G", "G")
        ),
        NurseryRhyme(
            title = "Row Row Your Boat",
            description = "Sail smoothly down the stream",
            emoji = "⛵",
            notes = listOf("C", "C", "C", "D", "E", "E", "D", "E", "F", "G", "C5")
        ),
        NurseryRhyme(
            title = "Old MacDonald's Farm",
            description = "E-I-E-I-O!",
            emoji = "🚜",
            notes = listOf("G", "G", "G", "D", "E", "E", "D", "B", "B", "A", "A", "G")
        )
    )

    // Saved progress logs (for Parental Dashboard graphs)
    val progressLogs: StateFlow<List<ProgressLog>> = repository.getProgressLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Streak / Reward states
    val dailyReward: StateFlow<DailyReward?> = repository.getDailyReward()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Shared flows for triggering reward particle overlays in UI
    private val _noteRewardTrigger = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val noteRewardTrigger: SharedFlow<String> = _noteRewardTrigger.asSharedFlow()

    private val _songCompletionTrigger = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val songCompletionTrigger: SharedFlow<String> = _songCompletionTrigger.asSharedFlow()

    private val _dailyRewardClaimedTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val dailyRewardClaimedTrigger: SharedFlow<Unit> = _dailyRewardClaimedTrigger.asSharedFlow()

    // Playback state of custom Toddler recordings
    private val _isPlayingBack = MutableStateFlow<Int?>(null) // Holds ID of recording being replayed
    val isPlayingBack: StateFlow<Int?> = _isPlayingBack.asStateFlow()

    private var playbackJob: Job? = null

    init {
        // Initialize simple placeholder details if they are empty
        viewModelScope.launch {
            repository.getDailyReward().collect { current ->
                if (current == null) {
                    repository.saveDailyReward(
                        DailyReward(
                            currentStreak = 0,
                            lastClaimedDate = "",
                            rewardsClaimedCount = 0
                        )
                    )
                }
            }
        }
    }

    // Navigation and screen routing
    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    // Toggle child sandbox mode (Blocks screen jumps and device app exit attempts conceptually)
    fun setSandboxLockState(locked: Boolean) {
        _isSandboxLocked.value = locked
    }

    fun updateParentPasscode(newPin: String) {
        if (newPin.length <= 8) {
            _parentPasscode.value = newPin
        }
    }

    // Piano playing input operations
    fun handleNotePlayed(note: String) {
        // Play dynamic synth tone (Toy piano oscillator)
        PianoSynth.playNote(note)

        // Increment active progress log values
        _notesPlayedInSession.value += 1

        // Record timing if in recording state
        if (_isRecording.value) {
            val elapsed = System.currentTimeMillis() - recordingStartTimestamp
            recordingBuffer.add(note to elapsed)
        }

        // Trigger confetti visual impact for note tap
        viewModelScope.launch {
            _noteRewardTrigger.emit(note)
        }

        // Check if selected song note sequence is correct!
        val song = _selectedSong.value
        if (song != null) {
            val expectedNote = song.notes[_currentNoteIndex.value]
            if (note == expectedNote) {
                val nextIndex = _currentNoteIndex.value + 1
                if (nextIndex >= song.notes.size) {
                    // Song completed!
                    _songsCompletedCount.value += 1
                    _currentNoteIndex.value = 0
                    viewModelScope.launch {
                        _songCompletionTrigger.emit(song.title)
                    }
                    saveStatsLog()
                } else {
                    _currentNoteIndex.value = nextIndex
                }
            }
        }
    }

    // Toggle composition recording
    fun startRecording() {
        recordingBuffer.clear()
        recordingStartTimestamp = System.currentTimeMillis()
        _isRecording.value = true
    }

    fun stopAndSaveRecording(title: String) {
        if (!_isRecording.value) return
        _isRecording.value = false

        if (recordingBuffer.isEmpty()) return

        // Serialize recordings to text CSV format: C:0,D:300,G:650
        val serializedData = recordingBuffer.joinToString(",") { "${it.first}:${it.second}" }
        val dateStamp = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date())
        val finalTitle = title.ifBlank { "My Toddler Tune ($dateStamp)" }

        viewModelScope.launch {
            repository.saveRecording(
                Recording(
                    title = finalTitle,
                    notesData = serializedData,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        recordingBuffer.clear()
    }

    fun cancelRecording() {
        _isRecording.value = false
        recordingBuffer.clear()
    }

    fun deleteRecording(id: Int) {
        viewModelScope.launch {
            repository.deleteRecording(id)
        }
    }

    // Playback standard custom recorded composition
    fun playRecording(recording: Recording) {
        playbackJob?.cancel()
        _isPlayingBack.value = recording.id

        playbackJob = viewModelScope.launch {
            try {
                val events = recording.notesData.split(",").mapNotNull { event ->
                    val parts = event.split(":")
                    if (parts.size == 2) {
                        parts[0] to parts[1].toLong()
                    } else null
                }

                events.forEachIndexed { index, (note, timeOffset) ->
                    val delayMs = if (index == 0) timeOffset else timeOffset - events[index - 1].second
                    if (delayMs > 0) {
                        delay(delayMs.coerceIn(0, 4000)) // Max safety cap of 4s between notes
                    }
                    PianoSynth.playNote(note)
                    _noteRewardTrigger.emit(note)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isPlayingBack.value = null
            }
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        _isPlayingBack.value = null
    }

    // Select nursery rhyme for practice
    fun selectPracticeSong(song: NurseryRhyme?) {
        _selectedSong.value = song
        _currentNoteIndex.value = 0
    }

    // Stats persistence flusher: logs session metrics to SQL (Room)
    fun saveStatsLog() {
        val notes = _notesPlayedInSession.value
        val songs = _songsCompletedCount.value
        if (notes == 0 && songs == 0) return

        val durationSec = (System.currentTimeMillis() - sessionStartTime) / 1000.0
        val activeMin = (durationSec / 60.0).coerceIn(0.1, 480.0)

        // Reset buffer variables
        _notesPlayedInSession.value = 0
        _songsCompletedCount.value = 0
        sessionStartTime = System.currentTimeMillis()

        viewModelScope.launch {
            repository.saveProgressLog(
                ProgressLog(
                    date = getTodayDateString(),
                    notesPlayed = notes,
                    songsCompleted = songs,
                    activityMinutes = activeMin,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    // Streaks claim handler
    fun claimDailyReward() {
        val currentReward = dailyReward.value ?: return
        val today = getTodayDateString()

        if (currentReward.lastClaimedDate == today) return // Already claimed today

        viewModelScope.launch {
            val updatedStreak = if (isConsecutiveDay(currentReward.lastClaimedDate)) {
                currentReward.currentStreak + 1
            } else {
                1
            }

            repository.saveDailyReward(
                DailyReward(
                    userId = currentReward.userId,
                    currentStreak = updatedStreak,
                    lastClaimedDate = today,
                    rewardsClaimedCount = currentReward.rewardsClaimedCount + 1
                )
            )
            _dailyRewardClaimedTrigger.emit(Unit)
        }
    }

    private fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    // Calculate if the streak is healthy (consecutive day since last claimed)
    private fun isConsecutiveDay(lastClaimed: String): Boolean {
        if (lastClaimed.isBlank()) return true
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val lastDate = sdf.parse(lastClaimed) ?: return false
            val todayDate = sdf.parse(getTodayDateString()) ?: return false
            
            // Difference in days
            val diff = todayDate.time - lastDate.time
            val diffDays = diff / (1000 * 60 * 60 * 24)
            diffDays <= 1
        } catch (e: Exception) {
            true
        }
    }

    override fun onCleared() {
        super.onCleared()
        saveStatsLog() // Automatically flush stats on screen exit
        stopPlayback()
    }
}
