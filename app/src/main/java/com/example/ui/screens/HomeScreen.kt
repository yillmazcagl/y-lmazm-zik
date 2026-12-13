package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CuratedTurkishRapCatalog
import com.example.model.LikedTrackDoc
import com.example.model.Track
import com.example.ui.components.TrackArtworkThumb
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBlack

@Composable
fun HomeScreen(
    displayName: String,
    currentTrack: Track,
    likedTracks: List<LikedTrackDoc>,
    blendCount: Int,
    onPlayTrack: (Track, List<Track>, Boolean) -> Unit,
    onPlayTrackVideo: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onSearchArtistOnYouTube: (String) -> Unit,
    onOpenBlendTab: () -> Unit,
    onOpenStudioTab: () -> Unit,
    onOpenSettingsTab: () -> Unit
) {
    var selectedArtist by remember { mutableStateOf("Tümü") }
    val likedIds = remember(likedTracks) {
        likedTracks.map { it.videoId.ifBlank { it.title } }.toSet()
    }

    val filteredShowcase = remember(selectedArtist) {
        if (selectedArtist == "Tümü") {
            CuratedTurkishRapCatalog.featuredTracks
        } else {
            CuratedTurkishRapCatalog.featuredTracks.filter {
                it.artist.contains(selectedArtist, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(top = 12.dp, bottom = 148.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Yılmazın Müzik Uygulaması",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Hoş geldin, $displayName",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onOpenSettingsTab,
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Ayarlar ve Ekolayzır",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Artist Quick Filter Chips (No.1, Motive, Şam, etc.)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CuratedTurkishRapCatalog.quickArtists) { artist ->
                    val selected = selectedArtist == artist
                    FilterChip(
                        selected = selected,
                        onClick = { selectedArtist = artist },
                        label = { Text(artist, style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("artist_chip_$artist")
                    )
                }
            }
        }

        // Spotify-style 2-column quick cards
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpotifyQuickTile(
                        title = "Beğenilenler (${likedTracks.size})",
                        accent = NeonGreen,
                        icon = Icons.Rounded.Favorite,
                        onClick = {
                            val list = likedTracks.map { it.toTrack() }
                            if (list.isNotEmpty()) onPlayTrack(list.first(), list, false)
                            else onPlayTrack(CuratedTurkishRapCatalog.featuredTracks.first(), CuratedTurkishRapCatalog.featuredTracks, false)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SpotifyQuickTile(
                        title = "Blend ($blendCount)",
                        accent = ElectricViolet,
                        icon = Icons.Rounded.Groups,
                        onClick = onOpenBlendTab,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpotifyQuickTile(
                        title = "AI Kapak 4K",
                        accent = AmberGold,
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = onOpenStudioTab,
                        modifier = Modifier.weight(1f)
                    )
                    SpotifyQuickTile(
                        title = "Ekolayzır & EQ",
                        accent = NeonGreen,
                        icon = Icons.Rounded.Equalizer,
                        onClick = onOpenSettingsTab,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Hero Turkish Rap Showcase Card
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(NeonGreen.copy(alpha = 0.5f), ElectricViolet.copy(alpha = 0.5f))),
                        RoundedCornerShape(22.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_rap_hero_banner_1797116568139),
                    contentDescription = "Türkçe Rap Vitrini",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianBlack.copy(alpha = 0.92f),
                                    ObsidianBlack.copy(alpha = 0.55f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "TÜRKÇE RAP VİTRİNİ",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonGreen
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "No.1 • Motive • Şam",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Tüm YouTube müzik ve klipleri tek tıkla yanında.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val first = filteredShowcase.firstOrNull() ?: CuratedTurkishRapCatalog.featuredTracks.first()
                                onPlayTrack(first, filteredShowcase.ifEmpty { CuratedTurkishRapCatalog.featuredTracks }, true)
                            },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("hero_play_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hemen Çal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                        Surface(
                            onClick = {
                                val q = if (selectedArtist == "Tümü") "No.1 Motive Şam Türkçe Rap" else selectedArtist
                                onSearchArtistOnYouTube(q)
                            },
                            shape = RoundedCornerShape(24.dp),
                            color = ObsidianBlack.copy(alpha = 0.72f),
                            modifier = Modifier.testTag("hero_youtube_search_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("YouTube'da Ara", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Section Header
        item {
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (selectedArtist == "Tümü") "Öne Çıkan Parçalar & Klipler" else "$selectedArtist Seçkisi",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (selectedArtist != "Tümü") {
                    Text(
                        text = "YouTube'da Tümü →",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onSearchArtistOnYouTube(selectedArtist) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (filteredShowcase.isEmpty()) {
            item {
                Surface(
                    onClick = { onSearchArtistOnYouTube(selectedArtist) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonGreen)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "\"$selectedArtist\" için tüm YouTube müzik ve kliplerini aramak için dokun.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        } else {
            items(filteredShowcase, key = { "${it.videoId}_${it.title}" }) { track ->
                val isPlayingThis = currentTrack.title == track.title && currentTrack.artist == track.artist
                val isLiked = (track.videoId.ifBlank { track.title }) in likedIds
                TrackListRow(
                    track = track,
                    isActive = isPlayingThis,
                    isLiked = isLiked,
                    onClickPlay = { onPlayTrack(track, filteredShowcase, false) },
                    onClickVideoIcon = { onPlayTrackVideo(track, filteredShowcase) },
                    onClickLike = { onToggleLike(track) }
                )
            }
        }
    }
}

@Composable
private fun SpotifyQuickTile(
    title: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.height(58.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    }
}

@Composable
fun TrackListRow(
    track: Track,
    isActive: Boolean,
    isLiked: Boolean,
    onClickPlay: () -> Unit,
    onClickVideoIcon: () -> Unit,
    onClickLike: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClickPlay)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(54.dp)) {
            TrackArtworkThumb(
                thumbnailUrl = track.thumbnailUrl,
                contentDescription = track.title,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBlack.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(NeonGreen)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${track.artist} • ${track.durationLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Small Video Icon per track row so the user can launch directly in Video mode!
        IconButton(
            onClick = onClickVideoIcon,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = "${track.title} klibini aç",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(
            onClick = onClickLike,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isLiked) "Beğeniyi kaldır" else "Beğen",
                tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
