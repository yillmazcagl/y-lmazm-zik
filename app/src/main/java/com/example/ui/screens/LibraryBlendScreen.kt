package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BlendRoomDoc
import com.example.model.LikedTrackDoc
import com.example.model.PlaylistDoc
import com.example.model.Track
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBlack
import com.example.viewmodel.CloudState

@Composable
fun LibraryBlendScreen(
    currentUid: String,
    initialTab: Int = 0,
    likedState: CloudState<List<LikedTrackDoc>>,
    playlistsState: CloudState<List<PlaylistDoc>>,
    blendsState: CloudState<List<BlendRoomDoc>>,
    onCreatePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onCreateBlend: (String) -> Unit,
    onJoinBlend: (String) -> Unit,
    onDeleteBlend: (String) -> Unit,
    onPlayTracks: (List<Track>) -> Unit,
    onCopyNotice: (String) -> Unit
) {
    val context = LocalContext.current
    var activeSubTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var showNewBlendDialog by remember { mutableStateOf(false) }
    var showJoinBlendDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(top = 14.dp, bottom = 148.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "Kitaplık & Blend",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Segmented toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SubTabPill(
                        selected = activeSubTab == 0,
                        icon = Icons.Rounded.LibraryMusic,
                        label = "Kitaplığım",
                        tag = "subtab_library",
                        onClick = { activeSubTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    SubTabPill(
                        selected = activeSubTab == 1,
                        icon = Icons.Rounded.Groups,
                        label = "Blend Odaları",
                        tag = "subtab_blend",
                        onClick = { activeSubTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (activeSubTab == 0) {
            // Liked Tracks Card
            item {
                Spacer(modifier = Modifier.height(16.dp))
                val likedList = (likedState as? CloudState.Success)?.data.orEmpty()
                Card(
                    onClick = {
                        if (likedList.isNotEmpty()) onPlayTracks(likedList.map { it.toTrack() })
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(NeonGreen, ElectricViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = ObsidianBlack, modifier = Modifier.size(28.dp))
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Beğenilen Şarkılar", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${likedList.size} şarkı • Bulut senkronize",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (likedList.isNotEmpty()) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Çal", tint = NeonGreen, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }

            // Playlists Header
            item {
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Çalma Listelerin", style = MaterialTheme.typography.titleLarge)
                    Button(
                        onClick = { showNewPlaylistDialog = true },
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("create_playlist_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Yeni Liste")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            when (playlistsState) {
                CloudState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonGreen)
                    }
                }
                is CloudState.Error -> item {
                    ErrorBannerCard(playlistsState.message)
                }
                is CloudState.Success -> {
                    if (playlistsState.data.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "Henüz çalma listen yok. \"Yeni Liste\" ile oluştur veya AI Stüdyo'da 4K kapaklı bir liste tasarla!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(playlistsState.data, key = { it.id }) { pl ->
                            PlaylistItemCard(
                                playlist = pl,
                                onPlay = {
                                    val tracks = pl.tracks()
                                    if (tracks.isNotEmpty()) onPlayTracks(tracks)
                                },
                                onDelete = { onDeletePlaylist(pl.id) }
                            )
                        }
                    }
                }
            }
        } else {
            // BLEND TAB
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(168.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.dp, ElectricViolet.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_blend_banner_1797116570057),
                        contentDescription = "Blend görseli",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianBlack.copy(alpha = 0.58f))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("SPOTIFY TARZI BLEND", style = MaterialTheme.typography.labelMedium, color = NeonGreen)
                            Text(
                                text = "Arkadaşlarınla Zevkini Birleştir",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "6 haneli Blend kodu üret, arkadaşın katılsın, ortak Türkçe Rap akışı ve uyum skoru oluşsun.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showNewBlendDialog = true },
                                shape = RoundedCornerShape(22.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                                modifier = Modifier.testTag("create_blend_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Blend Oluştur", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showJoinBlendDialog = true },
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.testTag("join_blend_button")
                            ) {
                                Icon(Icons.Rounded.GroupAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Koda Katıl", color = Color.White)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            when (blendsState) {
                CloudState.Loading -> item {
                    Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricViolet)
                    }
                }
                is CloudState.Error -> item {
                    ErrorBannerCard(blendsState.message)
                }
                is CloudState.Success -> {
                    if (blendsState.data.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "Henüz aktif bir Blend odan yok. Yeni bir Blend oluşturup davet kodunu paylaşabilir veya arkadaşının 6 haneli kodunu girebilirsin.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(blendsState.data, key = { it.id }) { room ->
                            BlendRoomCard(
                                room = room,
                                isCreator = room.creatorUid == currentUid,
                                onPlay = {
                                    val tracks = room.tracks()
                                    if (tracks.isNotEmpty()) onPlayTracks(tracks)
                                },
                                onCopyCode = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Blend Kodu", room.inviteCode))
                                    onCopyNotice("Blend davet kodu kopyalandı: ${room.inviteCode}")
                                },
                                onDelete = { onDeleteBlend(room.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewPlaylistDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewPlaylistDialog = false },
            title = { Text("Yeni Çalma Listesi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Liste Adı") },
                        placeholder = { Text("Örn: Gece Sürüşü No.1") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Açıklama (İsteğe bağlı)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreatePlaylist(name, desc)
                    showNewPlaylistDialog = false
                }) { Text("Oluştur") }
            },
            dismissButton = {
                TextButton(onClick = { showNewPlaylistDialog = false }) { Text("İptal") }
            }
        )
    }

    if (showNewBlendDialog) {
        var blendTitle by remember { mutableStateOf("Gece Rap Blend") }
        AlertDialog(
            onDismissRequest = { showNewBlendDialog = false },
            title = { Text("Yeni Blend Oluştur") },
            text = {
                OutlinedTextField(
                    value = blendTitle,
                    onValueChange = { blendTitle = it },
                    label = { Text("Blend Adı") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreateBlend(blendTitle)
                    showNewBlendDialog = false
                }) { Text("Kod Üret") }
            },
            dismissButton = {
                TextButton(onClick = { showNewBlendDialog = false }) { Text("İptal") }
            }
        )
    }

    if (showJoinBlendDialog) {
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJoinBlendDialog = false },
            title = { Text("Blend Koduna Katıl") },
            text = {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(6) },
                    label = { Text("6 Haneli Davet Kodu") },
                    placeholder = { Text("Örn: YLM74K") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onJoinBlend(code)
                    showJoinBlendDialog = false
                }) { Text("Katıl") }
            },
            dismissButton = {
                TextButton(onClick = { showJoinBlendDialog = false }) { Text("İptal") }
            }
        )
    }
}

@Composable
private fun SubTabPill(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PlaylistItemCard(
    playlist: PlaylistDoc,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    val coverBitmap = remember(playlist.coverThumbBase64) {
        val raw = playlist.coverThumbBase64
        if (!raw.isNullOrBlank()) {
            try {
                val bytes = Base64.decode(raw, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) {
                null
            }
        } else null
    }

    Card(
        onClick = onPlay,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (coverBitmap != null) {
                Image(
                    bitmap = coverBitmap.asImageBitmap(),
                    contentDescription = playlist.name,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(ElectricViolet.copy(alpha = 0.6f), NeonGreen.copy(alpha = 0.5f)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = Color.White)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = buildString {
                    append("${playlist.trackVideoIds.size} parça")
                    if (!playlist.coverResolution.isNullOrBlank()) {
                        append(" • AI ${playlist.coverResolution} (${playlist.coverAspectRatio.orEmpty()})")
                    }
                }
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onPlay) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Listeyi çal", tint = NeonGreen)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Listeyi sil", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BlendRoomCard(
    room: BlendRoomDoc,
    isCreator: Boolean,
    onPlay: () -> Unit,
    onCopyCode: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(1.dp, ElectricViolet.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(room.title, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Üyeler: ${room.memberNames.joinToString(" + ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(NeonGreen, ElectricViolet))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "%${room.compatibilityScore}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ObsidianBlack,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onCopyCode,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "KOD: ${room.inviteCode}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonGreen
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Kodu kopyala", tint = NeonGreen, modifier = Modifier.size(16.dp))
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = onPlay,
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Çal (${room.sharedTracks.size})")
                    }
                    if (isCreator) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Blend sil", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorBannerCard(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(14.dp)
        )
    }
}
