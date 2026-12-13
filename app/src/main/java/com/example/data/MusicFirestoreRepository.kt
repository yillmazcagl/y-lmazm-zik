package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AudioQuality
import com.example.model.BlendRoomDoc
import com.example.model.LikedTrackDoc
import com.example.model.PlaylistDoc
import com.example.model.Track
import com.example.model.UserAudioProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs
import kotlin.random.Random

class MusicFirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Firestore erişimi için Google ile giriş yapılmalıdır.")
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.ifBlank { "id_${abs(raw.hashCode())}" }.take(120)
    }

    // --- Profile & Audio Settings ---

    suspend fun ensureUserProfile(): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Oturum açık değil."))
            val uid = user.uid
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.trim().takeIf { !it.isNullOrBlank() } ?: "Müzik Sever").take(60),
                    "email" to user.email?.take(120),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "eqPreset" to "Türkçe Rap",
                    "eqBands" to listOf(7, 4, 0, 2, 5),
                    "bassBoost" to 75,
                    "virtualizer" to 45,
                    "crossfadeSeconds" to 4,
                    "normalizeVolume" to true,
                    "gaplessPlayback" to true,
                    "audioQuality" to AudioQuality.VERY_HIGH.name,
                    "autoVideoMode" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(): Flow<UserAudioProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserAudioProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateAudioSettings(
        eqPreset: String,
        eqBands: List<Int>,
        bassBoost: Int,
        virtualizer: Int,
        crossfadeSeconds: Int,
        normalizeVolume: Boolean,
        gaplessPlayback: Boolean,
        audioQuality: AudioQuality,
        autoVideoMode: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val safeBands = if (eqBands.size == 5) eqBands.map { it.coerceIn(-12, 12) } else listOf(0, 0, 0, 0, 0)
            val updates = mapOf(
                "eqPreset" to eqPreset.trim().ifBlank { "Özel" }.take(40),
                "eqBands" to safeBands,
                "bassBoost" to bassBoost.coerceIn(0, 100),
                "virtualizer" to virtualizer.coerceIn(0, 100),
                "crossfadeSeconds" to crossfadeSeconds.coerceIn(0, 12),
                "normalizeVolume" to normalizeVolume,
                "gaplessPlayback" to gaplessPlayback,
                "audioQuality" to audioQuality.name,
                "autoVideoMode" to autoVideoMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Liked Tracks ---

    fun observeLikedTracks(): Flow<List<LikedTrackDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/likedTracks"
        emitAll(
            db.collection("users").document(uid).collection("likedTracks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LikedTrackDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleLikeTrack(track: Track, currentlyLiked: Boolean): Result<Unit> {
        val trackKey = sanitizeDocId(track.videoId.ifBlank { track.title })
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/likedTracks/$trackKey"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("likedTracks").document(trackKey)
            path = docRef.path
            if (currentlyLiked) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "videoId" to track.videoId.ifBlank { trackKey }.take(64),
                    "title" to track.title.ifBlank { "Bilinmeyen Parça" }.take(200),
                    "artist" to track.artist.ifBlank { "Sanatçı" }.take(120),
                    "thumbnailUrl" to track.thumbnailUrl.take(500),
                    "durationLabel" to track.durationLabel.take(20),
                    "genre" to track.genre.take(60),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (currentlyLiked) OperationType.DELETE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Playlists ---

    fun observePlaylists(): Flow<List<PlaylistDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/playlists"
        emitAll(
            db.collection("users").document(uid).collection("playlists")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PlaylistDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createPlaylist(
        name: String,
        description: String,
        coverStyle: String = "NEON_ISTANBUL",
        initialTracks: List<Track> = emptyList(),
        coverThumbBase64: String? = null,
        coverAspectRatio: String? = null,
        coverResolution: String? = null
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Çalma listesi adı boş olamaz." }
            val docRef = db.collection("users").document(uid).collection("playlists").document()
            path = docRef.path
            val boundedTracks = initialTracks.take(50)
            val payload = mapOf(
                "name" to cleanName,
                "description" to description.trim().take(240),
                "coverStyle" to coverStyle.take(40),
                "trackVideoIds" to boundedTracks.map { it.videoId.ifBlank { sanitizeDocId(it.title) } },
                "tracksSummary" to boundedTracks.map { it.toSummaryMap() },
                "coverThumbBase64" to coverThumbBase64?.take(160000),
                "coverAspectRatio" to coverAspectRatio?.take(16),
                "coverResolution" to coverResolution?.take(8),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addTrackToPlaylist(playlist: PlaylistDoc, track: Track): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/${playlist.id}"
        return try {
            val uid = requireUserId()
            require(playlist.id.isNotBlank()) { "Geçersiz çalma listesi ID." }
            val docRef = db.collection("users").document(uid)
                .collection("playlists").document(playlist.id)
            path = docRef.path
            val currentTracks = playlist.tracks().toMutableList()
            val key = track.videoId.ifBlank { sanitizeDocId(track.title) }
            if (currentTracks.none { (it.videoId.ifBlank { sanitizeDocId(it.title) }) == key }) {
                currentTracks.add(track)
            }
            val bounded = currentTracks.take(50)
            docRef.update(
                mapOf(
                    "trackVideoIds" to bounded.map { it.videoId.ifBlank { sanitizeDocId(it.title) } },
                    "tracksSummary" to bounded.map { it.toSummaryMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistCover(
        playlistId: String,
        coverThumbBase64: String,
        aspectRatio: String,
        resolution: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            require(playlistId.isNotBlank()) { "Geçersiz çalma listesi ID." }
            val docRef = db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "coverStyle" to "CUSTOM_AI",
                    "coverThumbBase64" to coverThumbBase64.take(160000),
                    "coverAspectRatio" to aspectRatio.take(16),
                    "coverResolution" to resolution.take(8),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Blend Collaborative Rooms ---

    fun observeBlends(): Flow<List<BlendRoomDoc>> = flow {
        val uid = requireUserId()
        val path = "blends"
        emitAll(
            db.collection("blends")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BlendRoomDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    private fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    suspend fun createBlendRoom(
        title: String,
        seedTracks: List<Track>
    ): Result<String> {
        var path = "blends"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Google ile giriş yapmalısınız."))
            val uid = user.uid
            val code = generateInviteCode()
            val docRef = db.collection("blends").document(code)
            path = docRef.path
            val displayName = (user.displayName?.trim().takeIf { !it.isNullOrBlank() } ?: "Yılmaz").take(40)
            val bounded = seedTracks.take(30)
            val payload = mapOf(
                "title" to title.trim().ifBlank { "$displayName Blend" }.take(80),
                "inviteCode" to code,
                "creatorUid" to uid,
                "memberUids" to listOf(uid),
                "memberNames" to listOf(displayName),
                "compatibilityScore" to 86,
                "sharedTracks" to bounded.map { it.toSummaryMap() },
                "joinOpen" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinBlendRoom(
        rawCode: String,
        myTracks: List<Track>
    ): Result<Unit> {
        val code = rawCode.trim().uppercase()
        var path = "blends/$code"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Google ile giriş yapmalısınız."))
            require(code.matches(Regex("^[A-Z0-9]{6}$"))) {
                "Davet kodu 6 haneli harf ve rakamlardan oluşmalıdır."
            }
            val uid = user.uid
            val docRef = db.collection("blends").document(code)
            path = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Bu koda sahip aktif bir Blend bulunamadı."))
            }
            val room = snap.toObject(
                BlendRoomDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Blend odası okunamadı."))

            if (uid in room.memberUids) {
                return Result.success(Unit)
            }
            if (!room.joinOpen || room.memberUids.size >= 4) {
                return Result.failure(IllegalStateException("Bu Blend odası yeni katılımcılara kapalı."))
            }

            val myName = (user.displayName?.trim().takeIf { !it.isNullOrBlank() } ?: "Arkadaş").take(40)
            val mergedMembers = room.memberUids + uid
            val mergedNames = (room.memberNames + myName).take(4)

            val existingTracks = room.tracks()
            val combined = (existingTracks + myTracks)
                .distinctBy { it.videoId.ifBlank { it.title } }
                .take(30)

            val sharedArtists = existingTracks.map { it.artist.lowercase() }.toSet()
                .intersect(myTracks.map { it.artist.lowercase() }.toSet()).size
            val newScore = (74 + sharedArtists * 6 + (combined.size % 11)).coerceIn(72, 99)

            docRef.update(
                mapOf(
                    "memberUids" to mergedMembers,
                    "memberNames" to mergedNames,
                    "compatibilityScore" to newScore,
                    "sharedTracks" to combined.map { it.toSummaryMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBlendRoom(blendId: String): Result<Unit> {
        var path = "blends/$blendId"
        return try {
            requireUserId()
            val docRef = db.collection("blends").document(blendId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
