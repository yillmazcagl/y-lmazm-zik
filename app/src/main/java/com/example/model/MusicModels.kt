package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PlayerVisualMode {
    AUDIO_ART,
    YOUTUBE_VIDEO,
    CANVAS
}

enum class AudioQuality(val labelTr: String, val bitrateLabel: String) {
    LOW("Düşük", "64 kbps • Veri Tasarrufu"),
    NORMAL("Normal", "128 kbps • Dengeli"),
    HIGH("Yüksek", "256 kbps • Stüdyo"),
    VERY_HIGH("Çok Yüksek", "320 kbps • Kayıpsız His");

    companion object {
        fun fromRaw(raw: String?): AudioQuality =
            entries.firstOrNull { it.name == raw } ?: HIGH
    }
}

data class EqPreset(
    val name: String,
    val bands: List<Int>,
    val bassBoost: Int,
    val virtualizer: Int
)

val DefaultEqPresets = listOf(
    EqPreset("Türkçe Rap", listOf(7, 4, 0, 2, 5), bassBoost = 75, virtualizer = 45),
    EqPreset("Stüdyo", listOf(2, 1, 0, 1, 2), bassBoost = 35, virtualizer = 30),
    EqPreset("Gece Modu", listOf(5, 3, -1, 1, 3), bassBoost = 60, virtualizer = 65),
    EqPreset("Vokal", listOf(-2, 1, 5, 4, 1), bassBoost = 20, virtualizer = 25),
    EqPreset("Derin Bas", listOf(10, 6, 1, 0, 2), bassBoost = 95, virtualizer = 50),
    EqPreset("Düz", listOf(0, 0, 0, 0, 0), bassBoost = 0, virtualizer = 0)
)

val EqBandFrequencies = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")

@Keep
@IgnoreExtraProperties
data class Track(
    val videoId: String = "",
    val title: String = "",
    val artist: String = "",
    val thumbnailUrl: String = "",
    val durationLabel: String = "3:30",
    val genre: String = "Türkçe Rap",
    val searchQuery: String = ""
) {
    fun toSummaryMap(): Map<String, Any> = mapOf(
        "videoId" to videoId,
        "title" to title.take(200),
        "artist" to artist.take(120),
        "thumbnailUrl" to thumbnailUrl.take(500),
        "durationLabel" to durationLabel.take(20),
        "genre" to genre.take(60)
    )

    companion object {
        fun fromMap(map: Map<*, *>): Track {
            return Track(
                videoId = (map["videoId"] as? String).orEmpty(),
                title = (map["title"] as? String).orEmpty(),
                artist = (map["artist"] as? String).orEmpty(),
                thumbnailUrl = (map["thumbnailUrl"] as? String).orEmpty(),
                durationLabel = (map["durationLabel"] as? String).orEmpty().ifBlank { "3:30" },
                genre = (map["genre"] as? String).orEmpty().ifBlank { "Türkçe Rap" }
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserAudioProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Dinleyici",
    val email: String? = null,
    val photoUrl: String? = null,
    val eqPreset: String = "Türkçe Rap",
    val eqBands: List<Long> = listOf(7L, 4L, 0L, 2L, 5L),
    val bassBoost: Long = 75L,
    val virtualizer: Long = 45L,
    val crossfadeSeconds: Long = 4L,
    val normalizeVolume: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val audioQuality: String = AudioQuality.VERY_HIGH.name,
    val autoVideoMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun eqBandsInt(): List<Int> {
        val raw = eqBands.map { it.toInt().coerceIn(-12, 12) }
        return if (raw.size == 5) raw else listOf(7, 4, 0, 2, 5)
    }

    fun qualityEnum(): AudioQuality = AudioQuality.fromRaw(audioQuality)
}

@Keep
@IgnoreExtraProperties
data class LikedTrackDoc(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val title: String = "",
    val artist: String = "",
    val thumbnailUrl: String = "",
    val durationLabel: String = "3:30",
    val genre: String = "Türkçe Rap",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toTrack(): Track = Track(
        videoId = videoId,
        title = title,
        artist = artist,
        thumbnailUrl = thumbnailUrl,
        durationLabel = durationLabel,
        genre = genre
    )
}

@Keep
@IgnoreExtraProperties
data class PlaylistDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val coverStyle: String = "NEON_ISTANBUL",
    val trackVideoIds: List<String> = emptyList(),
    val tracksSummary: List<Map<String, Any>> = emptyList(),
    val coverThumbBase64: String? = null,
    val coverAspectRatio: String? = null,
    val coverResolution: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun tracks(): List<Track> = tracksSummary.map { Track.fromMap(it) }
}

@Keep
@IgnoreExtraProperties
data class BlendRoomDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val inviteCode: String = "",
    val creatorUid: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val compatibilityScore: Long = 85L,
    val sharedTracks: List<Map<String, Any>> = emptyList(),
    val joinOpen: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun tracks(): List<Track> = sharedTracks.map { Track.fromMap(it) }
}

enum class CoverResolutionOption(val label: String, val detail: String) {
    RES_1K("1K", "1024px • Hızlı"),
    RES_2K("2K", "2048px • Keskin"),
    RES_4K("4K", "4096px • Ultra HD")
}

enum class CoverAspectRatioOption(val label: String, val usageHint: String) {
    RATIO_1_1("1:1", "Albüm Kapağı"),
    RATIO_2_3("2:3", "Poster"),
    RATIO_3_2("3:2", "Fotoğraf"),
    RATIO_3_4("3:4", "Dikey Kapak"),
    RATIO_4_3("4:3", "Klasik"),
    RATIO_9_16("9:16", "Canvas / Story"),
    RATIO_16_9("16:9", "Klip Banner"),
    RATIO_21_9("21:9", "Sinematik")
}

object CuratedTurkishRapCatalog {
    val quickArtists = listOf("Tümü", "No.1", "Motive", "Şam", "Ezhel", "Sagopa Kajmer", "Ceza")

    val featuredTracks: List<Track> = listOf(
        Track(
            videoId = "M1x2x8eL9xM",
            title = "Dünya Gül Bana (feat. Heja)",
            artist = "No.1",
            thumbnailUrl = "https://i.ytimg.com/vi/M1x2x8eL9xM/hqdefault.jpg",
            durationLabel = "4:08",
            genre = "Türkçe Rap",
            searchQuery = "No.1 Dünya Gül Bana"
        ),
        Track(
            videoId = "2RAbPC9aKQ0",
            title = "10 MG",
            artist = "Motive",
            thumbnailUrl = "https://i.ytimg.com/vi/2RAbPC9aKQ0/hqdefault.jpg",
            durationLabel = "2:54",
            genre = "Türkçe Rap",
            searchQuery = "Motive 10 MG official"
        ),
        Track(
            videoId = "1YH5tkzjH3M",
            title = "İris (P.O.P Mixtape, Pt. 3)",
            artist = "Şam",
            thumbnailUrl = "https://i.ytimg.com/vi/1YH5tkzjH3M/hqdefault.jpg",
            durationLabel = "3:19",
            genre = "Türkçe Rap",
            searchQuery = "Şam İris"
        ),
        Track(
            videoId = "c8i2s4d9l3k",
            title = "Çiçeklerde Bir Telaş Var",
            artist = "No.1",
            thumbnailUrl = "https://i.ytimg.com/vi/M1x2x8eL9xM/mqdefault.jpg",
            durationLabel = "3:51",
            genre = "Türkçe Rap",
            searchQuery = "No.1 Çiçeklerde Bir Telaş Var"
        ),
        Track(
            videoId = "p2k9m4v7n8q",
            title = "Tekel Mavisi",
            artist = "No.1",
            thumbnailUrl = "https://i.ytimg.com/vi/2RAbPC9aKQ0/mqdefault.jpg",
            durationLabel = "3:36",
            genre = "Türkçe Rap",
            searchQuery = "No.1 Tekel Mavisi"
        ),
        Track(
            videoId = "y8m2v4n9c5w",
            title = "YIN YANG",
            artist = "Motive",
            thumbnailUrl = "https://i.ytimg.com/vi/2RAbPC9aKQ0/hqdefault.jpg",
            durationLabel = "3:05",
            genre = "Türkçe Rap",
            searchQuery = "Motive YIN YANG"
        ),
        Track(
            videoId = "s7k3p9d2w4x",
            title = "Gözlerime Bak",
            artist = "Şam",
            thumbnailUrl = "https://i.ytimg.com/vi/1YH5tkzjH3M/hqdefault.jpg",
            durationLabel = "3:12",
            genre = "Türkçe Rap",
            searchQuery = "Şam Gözlerime Bak"
        ),
        Track(
            videoId = "k4n8r2t6v9b",
            title = "Böyle İyi",
            artist = "No.1",
            thumbnailUrl = "https://i.ytimg.com/vi/M1x2x8eL9xM/hqdefault.jpg",
            durationLabel = "3:44",
            genre = "Türkçe Rap",
            searchQuery = "No.1 Böyle İyi"
        ),
        Track(
            videoId = "m5t7z3q1r8p",
            title = "SAVANA",
            artist = "Motive",
            thumbnailUrl = "https://i.ytimg.com/vi/2RAbPC9aKQ0/hqdefault.jpg",
            durationLabel = "2:49",
            genre = "Türkçe Rap",
            searchQuery = "Motive SAVANA"
        ),
        Track(
            videoId = "q9w3x5n2b7k",
            title = "Kader ve Oyunlar",
            artist = "Şam",
            thumbnailUrl = "https://i.ytimg.com/vi/1YH5tkzjH3M/hqdefault.jpg",
            durationLabel = "3:28",
            genre = "Türkçe Rap",
            searchQuery = "Şam Kader ve Oyunlar"
        )
    )

    val verifiedDirectIds = setOf("2RAbPC9aKQ0", "1YH5tkzjH3M")
}
