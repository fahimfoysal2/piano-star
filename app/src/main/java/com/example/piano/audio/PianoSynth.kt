package com.example.piano.audio

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object PianoSynth {
    private const val SAMPLE_RATE = 22050 // Optimized sample rate for short latency and size

    // Note name to standard frequency mapping (C4 to C5 octave)
    val NOTE_FREQS = mapOf(
        "C" to 261.63,   // C4 (Do)
        "D" to 293.66,   // D4 (Re)
        "E" to 329.63,   // E4 (Mi)
        "F" to 349.23,   // F4 (Fa)
        "G" to 392.00,   // G4 (Sol)
        "A" to 440.00,   // A4 (La)
        "B" to 493.88,   // B4 (Si)
        "C5" to 523.25   // C5 (Do)
    )

    // Maps note keys to standard toddler labels
    val SYLLABLES = mapOf(
        "C" to "Do",
        "D" to "Re",
        "E" to "Mi",
        "F" to "Fa",
        "G" to "Sol",
        "A" to "La",
        "B" to "Si",
        "C5" to "Do"
    )

    private val PRECOMPUTED_BUFFERS = mutableMapOf<String, ShortArray>()
    private val preallocatedTracks = mutableMapOf<String, List<AudioTrack>>()
    private val activeIndices = mutableMapOf<String, Int>()

    init {
        generatePrecomputedBuffers()
    }

    private fun generatePrecomputedBuffers() {
        NOTE_FREQS.forEach { (note, freq) ->
            try {
                val durationMs = 600
                val numSamples = (SAMPLE_RATE * (durationMs / 1000.0)).toInt()
                val buffer = ShortArray(numSamples)
                
                for (i in 0 until numSamples) {
                    val angle = 2.0 * Math.PI * i * freq / SAMPLE_RATE
                    
                    // Create sweet harmonic richness by overlaying pure frequency with natural overtones
                    var sample = Math.sin(angle)                 // Fundamental
                    sample += 0.35 * Math.sin(2.0 * angle)       // 1st Overtone
                    sample += 0.18 * Math.sin(3.0 * angle)       // 2nd Overtone
                    sample += 0.08 * Math.sin(4.0 * angle)       // 3rd Overtone
                    
                    // Modeling decay window (Soft dynamic drop-off to avoid sudden snaps/clicks)
                    val decayStart = (numSamples * 0.35).toInt()
                    val amplitude = if (i > decayStart) {
                        // Exponential-like downward linear curve
                        1.0 - (i - decayStart).toDouble() / (numSamples - decayStart)
                    } else {
                        // Soft fade-in for 12ms to prevent speaker clicks
                        val fadeInLength = (SAMPLE_RATE * 0.012).toInt()
                        if (i < fadeInLength) i.toDouble() / fadeInLength else 1.0
                    }
                    
                    val finalized = (sample / 1.6) * amplitude
                    buffer[i] = (finalized * 32767).toInt().coerceIn(-32768, 32767).toShort()
                }
                PRECOMPUTED_BUFFERS[note] = buffer

                // Pre-allocate 4 tracks in Static mode for rotating zero-latency overlap play
                val tracks = List(4) {
                    val track = AudioTrack(
                        AudioManager.STREAM_MUSIC,
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        buffer.size * 2,
                        AudioTrack.MODE_STATIC
                    )
                    track.write(buffer, 0, buffer.size)
                    track
                }
                preallocatedTracks[note] = tracks
                activeIndices[note] = 0
            } catch (e: Exception) {
                Log.e("PianoSynth", "Precomputation failed for note $note", e)
            }
        }
    }

    // Play a precompiled note with sub-millisecond start latency
    fun playNote(note: String) {
        val tracks = preallocatedTracks[note]
        if (tracks != null && tracks.isNotEmpty()) {
            val currentIndex = activeIndices[note] ?: 0
            // Synchronously update index before launching coroutine to avoid rapid tap race conditions
            activeIndices[note] = (currentIndex + 1) % tracks.size
            
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    val track = tracks[currentIndex]
                    track.stop()
                    track.setPlaybackHeadPosition(0)
                    track.play()
                } catch (e: Exception) {
                    Log.e("PianoSynth", "Failed playing pre-allocated track for $note", e)
                    playNoteFallback(note)
                }
            }
        } else {
            playNoteFallback(note)
        }
    }

    private fun playNoteFallback(note: String) {
        val freq = NOTE_FREQS[note] ?: return
        val buffer = PRECOMPUTED_BUFFERS[note]
        CoroutineScope(Dispatchers.Default).launch {
            var track: AudioTrack? = null
            try {
                val activeBuffer = buffer ?: ShortArray((SAMPLE_RATE * 0.6).toInt()).also {
                    // Simple emergency sine backup if buffer wasn't ready
                    for (i in it.indices) {
                        it[i] = (Math.sin(2.0 * Math.PI * i * freq / SAMPLE_RATE) * 20000).toInt().toShort()
                    }
                }
                track = AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    activeBuffer.size * 2,
                    AudioTrack.MODE_STATIC
                )
                track.write(activeBuffer, 0, activeBuffer.size)
                track.play()
                
                // Wait for sound duration and then clean up resources to prevent AudioTrack leakage
                delay(700)
                try {
                    track.stop()
                    track.release()
                } catch (e: Exception) {
                    // Already released
                }
            } catch (e: Exception) {
                Log.e("PianoSynth", "Failed fallback play", e)
                try {
                    track?.release()
                } catch (ex: Exception) {}
            }
        }
    }
}
