package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.MusicFirestoreRepository
import com.example.model.AudioQuality
import com.example.model.BlendRoomDoc
import com.example.model.CuratedTurkishRapCatalog
import com.example.model.EqPreset
import com.example.model.LikedTrackDoc
import com.example.model.PlaylistDoc
import com.example.model.Track
import com.example.model.UserAudioProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

sealed interface CloudState<out T> {
    data object Loading : CloudState<Nothing>
    data class Success<T>(val data: T) : CloudState<T>
    data class Error(val message: String) : CloudState<Nothing>
}

class LibraryViewModel(
    private val repository: MusicFirestoreRepository
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val profileState: StateFlow<CloudState<UserAudioProfile>> = repository.observeUserProfile()
        .map<UserAudioProfile?, CloudState<UserAudioProfile>> { profile ->
            CloudState.Success(profile ?: UserAudioProfile())
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(CloudState.Error((fsError ?: error).localizedMessage ?: "Profil yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudState.Loading)

    val likedTracksState: StateFlow<CloudState<List<LikedTrackDoc>>> = repository.observeLikedTracks()
        .map<List<LikedTrackDoc>, CloudState<List<LikedTrackDoc>>> { CloudState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(CloudState.Error((fsError ?: error).localizedMessage ?: "Beğenilen şarkılar yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudState.Loading)

    val playlistsState: StateFlow<CloudState<List<PlaylistDoc>>> = repository.observePlaylists()
        .map<List<PlaylistDoc>, CloudState<List<PlaylistDoc>>> { CloudState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(CloudState.Error((fsError ?: error).localizedMessage ?: "Çalma listeleri yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudState.Loading)

    val blendsState: StateFlow<CloudState<List<BlendRoomDoc>>> = repository.observeBlends()
        .map<List<BlendRoomDoc>, CloudState<List<BlendRoomDoc>>> { CloudState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(CloudState.Error((fsError ?: error).localizedMessage ?: "Blend odaları yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun toggleLike(track: Track) {
        val liked = (likedTracksState.value as? CloudState.Success)?.data.orEmpty()
        val isLiked = liked.any { it.videoId == track.videoId && track.videoId.isNotBlank() || it.title == track.title }
        viewModelScope.launch {
            val result = repository.toggleLikeTrack(track, currentlyLiked = isLiked)
            if (result.isSuccess) {
                _statusBanner.value = if (isLiked) "Beğenilerden çıkarıldı." else "Beğenilen şarkılara eklendi."
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Beğeni güncellenemedi."
            }
        }
    }

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) {
            _statusBanner.value = "Lütfen çalma listesi adı girin."
            return
        }
        viewModelScope.launch {
            val seed = CuratedTurkishRapCatalog.featuredTracks.take(3)
            val result = repository.createPlaylist(name = name, description = description, initialTracks = seed)
            _statusBanner.value = if (result.isSuccess) {
                "\"$name\" çalma listesi oluşturuldu."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Çalma listesi oluşturulamadı."
            }
        }
    }

    fun addTrackToPlaylist(playlist: PlaylistDoc, track: Track) {
        viewModelScope.launch {
            val result = repository.addTrackToPlaylist(playlist, track)
            _statusBanner.value = if (result.isSuccess) {
                "\"${track.title}\" listeye eklendi: ${playlist.name}"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Parça eklenemedi."
            }
        }
    }

    fun saveAiCoverToPlaylist(
        playlistId: String?,
        newPlaylistName: String,
        bitmap: Bitmap,
        aspectRatio: String,
        resolution: String
    ) {
        viewModelScope.launch {
            val encoded = withContext(Dispatchers.Default) {
                compressBitmapToBase64(bitmap)
            }
            val result = if (!playlistId.isNullOrBlank()) {
                repository.updatePlaylistCover(playlistId, encoded, aspectRatio, resolution)
            } else {
                repository.createPlaylist(
                    name = newPlaylistName.ifBlank { "AI Kapak Seçkisi" },
                    description = "AI Kapak Stüdyosu ($resolution • $aspectRatio) ile oluşturuldu.",
                    coverStyle = "CUSTOM_AI",
                    initialTracks = CuratedTurkishRapCatalog.featuredTracks.take(4),
                    coverThumbBase64 = encoded,
                    coverAspectRatio = aspectRatio,
                    coverResolution = resolution
                ).map { }
            }
            _statusBanner.value = if (result.isSuccess) {
                "AI kapağı Firestore çalma listene kaydedildi!"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Kapak kaydedilemedi."
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            val result = repository.deletePlaylist(playlistId)
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Liste silinemedi."
            }
        }
    }

    fun createBlend(title: String) {
        viewModelScope.launch {
            val liked = (likedTracksState.value as? CloudState.Success)?.data
                ?.map { it.toTrack() }.orEmpty()
            val seeds = (liked + CuratedTurkishRapCatalog.featuredTracks)
                .distinctBy { it.videoId.ifBlank { it.title } }
                .take(8)
            val result = repository.createBlendRoom(title = title, seedTracks = seeds)
            _statusBanner.value = if (result.isSuccess) {
                "Blend oluşturuldu! Davet Kodu: ${result.getOrNull()}"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Blend oluşturulamadı."
            }
        }
    }

    fun joinBlend(code: String) {
        viewModelScope.launch {
            val liked = (likedTracksState.value as? CloudState.Success)?.data
                ?.map { it.toTrack() }.orEmpty()
            val myTracks = liked.ifEmpty { CuratedTurkishRapCatalog.featuredTracks.take(5) }
            val result = repository.joinBlendRoom(code, myTracks)
            _statusBanner.value = if (result.isSuccess) {
                "Blend odasına katıldın! Ortak müzik zevkiniz harmanlandı."
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Blend odasına katılınamadı."
            }
        }
    }

    fun deleteBlend(blendId: String) {
        viewModelScope.launch {
            val result = repository.deleteBlendRoom(blendId)
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Blend silinemedi."
            }
        }
    }

    fun applyEqPreset(preset: EqPreset) {
        val current = (profileState.value as? CloudState.Success)?.data ?: UserAudioProfile()
        saveAudioSettings(
            eqPreset = preset.name,
            eqBands = preset.bands,
            bassBoost = preset.bassBoost,
            virtualizer = preset.virtualizer,
            crossfadeSeconds = current.crossfadeSeconds.toInt(),
            normalizeVolume = current.normalizeVolume,
            gaplessPlayback = current.gaplessPlayback,
            audioQuality = current.qualityEnum(),
            autoVideoMode = current.autoVideoMode
        )
    }

    fun saveAudioSettings(
        eqPreset: String,
        eqBands: List<Int>,
        bassBoost: Int,
        virtualizer: Int,
        crossfadeSeconds: Int,
        normalizeVolume: Boolean,
        gaplessPlayback: Boolean,
        audioQuality: AudioQuality,
        autoVideoMode: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.updateAudioSettings(
                eqPreset = eqPreset,
                eqBands = eqBands,
                bassBoost = bassBoost,
                virtualizer = virtualizer,
                crossfadeSeconds = crossfadeSeconds,
                normalizeVolume = normalizeVolume,
                gaplessPlayback = gaplessPlayback,
                audioQuality = audioQuality,
                autoVideoMode = autoVideoMode
            )
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Ses ayarları kaydedilemedi."
            }
        }
    }

    private fun compressBitmapToBase64(bitmap: Bitmap): String {
        val maxSide = 320
        val scale = minOf(maxSide.toFloat() / bitmap.width, maxSide.toFloat() / bitmap.height, 1f)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    companion object {
        fun provideFactory(repository: MusicFirestoreRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { LibraryViewModel(repository) }
            }
    }
}
