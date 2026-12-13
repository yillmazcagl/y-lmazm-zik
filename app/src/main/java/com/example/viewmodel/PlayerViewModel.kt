package com.example.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.CuratedTurkishRapCatalog
import com.example.model.PlayerVisualMode
import com.example.model.Track
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

data class PlayerUiState(
    val currentTrack: Track = CuratedTurkishRapCatalog.featuredTracks.first(),
    val queue: List<Track> = CuratedTurkishRapCatalog.featuredTracks,
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isPlayerExpanded: Boolean = false,
    val visualMode: PlayerVisualMode = PlayerVisualMode.AUDIO_ART,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val sleepTimerMinutes: Int? = null,
    val elapsedSeconds: Int = 0,
    val durationSeconds: Int = 210,
    val customCanvasBitmap: Bitmap? = null,
    val playerReloadNonce: Int = 0
)

class PlayerViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var sleepTimerJob: Job? = null

    fun playTrack(track: Track, newQueue: List<Track>? = null, openFullPlayer: Boolean = false) {
        _uiState.update { state ->
            val updatedQueue = if (!newQueue.isNullOrEmpty()) {
                newQueue
            } else if (state.queue.any { it.videoId == track.videoId && it.title == track.title }) {
                state.queue
            } else {
                listOf(track) + state.queue
            }
            val idx = updatedQueue.indexOfFirst {
                (track.videoId.isNotBlank() && it.videoId == track.videoId) || it.title == track.title
            }.coerceAtLeast(0)
            state.copy(
                currentTrack = track,
                queue = updatedQueue,
                currentIndex = idx,
                isPlaying = true,
                isPlayerExpanded = if (openFullPlayer) true else state.isPlayerExpanded,
                elapsedSeconds = 0,
                durationSeconds = parseDurationSeconds(track.durationLabel),
                playerReloadNonce = state.playerReloadNonce + 1
            )
        }
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun setPlayingFromWebView(playing: Boolean) {
        _uiState.update { it.copy(isPlaying = playing) }
    }

    fun updatePlaybackProgress(elapsed: Int, duration: Int) {
        _uiState.update { state ->
            state.copy(
                elapsedSeconds = elapsed.coerceAtLeast(0),
                durationSeconds = if (duration > 0) duration else state.durationSeconds
            )
        }
    }

    fun setExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isPlayerExpanded = expanded) }
    }

    /** Small video icon tap toggles seamlessly between Audio Art and YouTube Music Video. */
    fun toggleMiniVideoIcon() {
        _uiState.update { state ->
            val nextMode = if (state.visualMode == PlayerVisualMode.YOUTUBE_VIDEO) {
                PlayerVisualMode.AUDIO_ART
            } else {
                PlayerVisualMode.YOUTUBE_VIDEO
            }
            state.copy(visualMode = nextMode)
        }
    }

    fun setVisualMode(mode: PlayerVisualMode) {
        _uiState.update { it.copy(visualMode = mode) }
    }

    fun setCustomCanvasBitmap(bitmap: Bitmap) {
        _uiState.update {
            it.copy(
                customCanvasBitmap = bitmap,
                visualMode = PlayerVisualMode.CANVAS
            )
        }
    }

    fun applyAutoVideoDefault(autoVideo: Boolean) {
        _uiState.update { state ->
            if (autoVideo && state.visualMode == PlayerVisualMode.AUDIO_ART) {
                state.copy(visualMode = PlayerVisualMode.YOUTUBE_VIDEO)
            } else {
                state
            }
        }
    }

    fun skipNext() {
        _uiState.update { state ->
            if (state.queue.isEmpty()) return@update state
            val nextIdx = if (state.shuffleEnabled && state.queue.size > 1) {
                (state.queue.indices - state.currentIndex).random()
            } else {
                (state.currentIndex + 1) % state.queue.size
            }
            val nextTrack = state.queue[nextIdx]
            state.copy(
                currentTrack = nextTrack,
                currentIndex = nextIdx,
                isPlaying = true,
                elapsedSeconds = 0,
                durationSeconds = parseDurationSeconds(nextTrack.durationLabel),
                playerReloadNonce = state.playerReloadNonce + 1
            )
        }
    }

    fun skipPrevious() {
        _uiState.update { state ->
            if (state.queue.isEmpty()) return@update state
            val prevIdx = if (state.currentIndex > 0) state.currentIndex - 1 else state.queue.lastIndex
            val prevTrack = state.queue[prevIdx]
            state.copy(
                currentTrack = prevTrack,
                currentIndex = prevIdx,
                isPlaying = true,
                elapsedSeconds = 0,
                durationSeconds = parseDurationSeconds(prevTrack.durationLabel),
                playerReloadNonce = state.playerReloadNonce + 1
            )
        }
    }

    fun toggleShuffle() {
        _uiState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _uiState.update { state ->
            val next = when (state.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            state.copy(repeatMode = next)
        }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        _uiState.update { it.copy(sleepTimerMinutes = minutes) }
        if (minutes != null && minutes > 0) {
            sleepTimerJob = viewModelScope.launch {
                delay(minutes * 60_000L)
                _uiState.update { it.copy(isPlaying = false, sleepTimerMinutes = null) }
            }
        }
    }

    private fun parseDurationSeconds(label: String): Int {
        val parts = label.split(":")
        if (parts.size == 2) {
            val mins = parts[0].toIntOrNull() ?: 3
            val secs = parts[1].toIntOrNull() ?: 30
            return (mins * 60 + secs).coerceAtLeast(30)
        }
        return 210
    }
}
