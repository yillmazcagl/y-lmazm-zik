package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LibraryAddCheck
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CoverAspectRatioOption
import com.example.model.CoverResolutionOption
import com.example.model.PlaylistDoc
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBlack
import com.example.viewmodel.CoverGenState
import com.example.viewmodel.CoverStudioUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoverStudioScreen(
    state: CoverStudioUiState,
    playlists: List<PlaylistDoc>,
    onPromptChange: (String) -> Unit,
    onSelectResolution: (CoverResolutionOption) -> Unit,
    onSelectAspectRatio: (CoverAspectRatioOption) -> Unit,
    onGenerate: () -> Unit,
    onSaveToPlaylist: (String?, String, Bitmap, String, String) -> Unit,
    onApplyAsCanvas: (Bitmap) -> Unit
) {
    var showSaveDialog by remember { mutableStateOf(false) }

    val quickStyles = remember {
        listOf(
            "İstanbul gece yağmuru, neon yeşil sokak ışıkları, koyu Türkçe Rap kapağı",
            "Melankolik sisli Kadıköy sahili, mor neon ışıklar, analog film greni, yazısız",
            "Fütüristik ses dalgaları, krom yansıma, trap albüm kapağı sanatı",
            "Yeraltı stüdyo mikrofonu, amber ve zümrüt lazer ışıkları, sinematik"
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        item {
            Text(
                text = "AI Kapak & Canvas Stüdyosu",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Çalma listelerin, Blend odaların ve 9:16 Canvas arka planın için 1K–4K özel sanat eserleri üret.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Prompt Input
        item {
            OutlinedTextField(
                value = state.prompt,
                onValueChange = onPromptChange,
                label = { Text("Kapak / Canvas Tasarım Tarifi") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cover_studio_prompt_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickStyles.forEachIndexed { idx, preset ->
                    Surface(
                        onClick = { onPromptChange(preset) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = when (idx) {
                                0 -> "İstanbul Trap"
                                1 -> "No.1 Gece"
                                2 -> "Motive Siber"
                                else -> "Şam Stüdyo"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Resolution Selector (1K, 2K, 4K)
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Çözünürlük (1K / 2K / 4K)", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CoverResolutionOption.entries.forEach { res ->
                    val selected = state.selectedResolution == res
                    Surface(
                        onClick = { onSelectResolution(res) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("resolution_option_${res.label}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = res.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) ObsidianBlack else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = res.detail.substringBefore(" •"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ObsidianBlack.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Aspect Ratio Selector (all 8 ratios: 1:1, 2:3, 3:2, 3:4, 4:3, 9:16, 16:9, 21:9)
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("En-Boy Oranı (8 Seçenek)", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CoverAspectRatioOption.entries.forEach { ratio ->
                    val selected = state.selectedAspectRatio == ratio
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectAspectRatio(ratio) },
                        label = {
                            Text(
                                text = "${ratio.label} • ${ratio.usageHint}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricViolet,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier.testTag("aspect_ratio_${ratio.label}")
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Generate CTA
        item {
            val isLoading = state.generationState is CoverGenState.Loading
            Button(
                onClick = onGenerate,
                enabled = !isLoading,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("generate_cover_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp, color = ObsidianBlack)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Üretiliyor (${state.selectedResolution.label} • ${state.selectedAspectRatio.label})...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Kapak / Canvas Oluştur", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Result Preview Stage
        item {
            when (val gen = state.generationState) {
                CoverGenState.Idle -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AmberGold, modifier = Modifier.size(34.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Çözünürlük ve en-boy oranını seçip üret butonuna dokun. Çıkan tasarımı çalma listene kapak veya oynatıcıya Canvas olarak atayabilirsin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                CoverGenState.Loading -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Brush.linearGradient(listOf(NeonGreen, ElectricViolet)), RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = NeonGreen)
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Yüksek kaliteli görsel işleniyor...",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "1K–4K görsel üretimi 30–60 saniye sürebilir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                is CoverGenState.Error -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = gen.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                is CoverGenState.Success -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, NeonGreen.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Image(
                                bitmap = gen.bitmap.asImageBitmap(),
                                contentDescription = "AI ile üretilen kapak",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 360.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Fit
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "${gen.resolution.label} • ${gen.aspectRatio.label} (${gen.aspectRatio.usageHint})",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonGreen
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showSaveDialog = true },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_cover_to_playlist_button")
                                ) {
                                    Icon(Icons.Rounded.LibraryAddCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Listeye Kaydet")
                                }
                                OutlinedButton(
                                    onClick = { onApplyAsCanvas(gen.bitmap) },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("apply_as_canvas_button")
                                ) {
                                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Canvas Yap")
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(140.dp))
        }
    }

    val successState = state.generationState as? CoverGenState.Success
    if (showSaveDialog && successState != null) {
        var newName by remember { mutableStateOf("AI Seçkim (${successState.aspectRatio.label})") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Kapağı Çalma Listesine Kaydet") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playlists.isNotEmpty()) {
                        Text("Mevcut bir listeye uygula:", style = MaterialTheme.typography.labelLarge)
                        playlists.take(4).forEach { pl ->
                            Surface(
                                onClick = {
                                    onSaveToPlaylist(
                                        pl.id,
                                        pl.name,
                                        successState.bitmap,
                                        successState.aspectRatio.label,
                                        successState.resolution.label
                                    )
                                    showSaveDialog = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(pl.name, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Veya yeni çalma listesi oluştur:", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        label = { Text("Yeni Liste Adı") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveToPlaylist(
                        null,
                        newName,
                        successState.bitmap,
                        successState.aspectRatio.label,
                        successState.resolution.label
                    )
                    showSaveDialog = false
                }) { Text("Yeni Liste Oluştur") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("İptal") }
            }
        )
    }
}
