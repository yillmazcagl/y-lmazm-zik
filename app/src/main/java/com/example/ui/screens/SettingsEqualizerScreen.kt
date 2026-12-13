package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AudioQuality
import com.example.model.DefaultEqPresets
import com.example.model.EqBandFrequencies
import com.example.model.UserAudioProfile
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBlack

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsEqualizerScreen(
    profile: UserAudioProfile,
    userEmail: String?,
    onSaveSettings: (
        eqPreset: String,
        eqBands: List<Int>,
        bassBoost: Int,
        virtualizer: Int,
        crossfadeSeconds: Int,
        normalizeVolume: Boolean,
        gaplessPlayback: Boolean,
        audioQuality: AudioQuality,
        autoVideoMode: Boolean
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var eqPreset by remember(profile.eqPreset) { mutableStateOf(profile.eqPreset) }
    val bands = remember { mutableStateListOf(7, 4, 0, 2, 5) }
    LaunchedEffect(profile.eqBands) {
        val incoming = profile.eqBandsInt()
        for (i in 0 until 5) {
            bands[i] = incoming[i]
        }
    }
    var bassBoost by remember(profile.bassBoost) { mutableIntStateOf(profile.bassBoost.toInt()) }
    var virtualizer by remember(profile.virtualizer) { mutableIntStateOf(profile.virtualizer.toInt()) }
    var crossfade by remember(profile.crossfadeSeconds) { mutableIntStateOf(profile.crossfadeSeconds.toInt()) }
    var normalizeVolume by remember(profile.normalizeVolume) { mutableStateOf(profile.normalizeVolume) }
    var gaplessPlayback by remember(profile.gaplessPlayback) { mutableStateOf(profile.gaplessPlayback) }
    var audioQuality by remember(profile.audioQuality) { mutableStateOf(profile.qualityEnum()) }
    var autoVideoMode by remember(profile.autoVideoMode) { mutableStateOf(profile.autoVideoMode) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Ses Ayarı, Ekolayzır & Hesap",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Spotify tarzı tam ses kontrolü; tüm ayarların bulut hesabına kaydedilir.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 5-Band Equalizer Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonGreen.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = NeonGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("5-Bant Ekolayzır (EQ)", style = MaterialTheme.typography.titleLarge)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DefaultEqPresets.forEach { preset ->
                            val selected = eqPreset == preset.name
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    eqPreset = preset.name
                                    for (i in 0 until 5) bands[i] = preset.bands[i]
                                    bassBoost = preset.bassBoost
                                    virtualizer = preset.virtualizer
                                },
                                label = { Text(preset.name, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonGreen,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                                modifier = Modifier.testTag("eq_preset_${preset.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    EqBandFrequencies.forEachIndexed { index, freqLabel ->
                        val dbValue = bands[index]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(62.dp)
                            )
                            Slider(
                                value = dbValue.toFloat(),
                                onValueChange = {
                                    bands[index] = it.toInt()
                                    eqPreset = "Özel"
                                },
                                valueRange = -12f..12f,
                                colors = SliderDefaults.colors(
                                    thumbColor = NeonGreen,
                                    activeTrackColor = NeonGreen
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (dbValue >= 0) "+${dbValue}dB" else "${dbValue}dB",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (dbValue > 0) NeonGreen else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(48.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bass Boost, Virtualizer & Crossfade
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speaker, contentDescription = null, tint = ElectricViolet)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ses Efektleri & Geçiş", style = MaterialTheme.typography.titleMedium)
                    }

                    LabeledSliderRow(
                        label = "Bas Güçlendirme (Bass Boost)",
                        valueLabel = "%$bassBoost",
                        value = bassBoost.toFloat(),
                        range = 0f..100f,
                        onChange = { bassBoost = it.toInt() }
                    )
                    LabeledSliderRow(
                        label = "3D Çevresel Ses (Virtualizer)",
                        valueLabel = "%$virtualizer",
                        value = virtualizer.toFloat(),
                        range = 0f..100f,
                        onChange = { virtualizer = it.toInt() }
                    )
                    LabeledSliderRow(
                        label = "Şarkılar Arası Crossfade",
                        valueLabel = "${crossfade} sn",
                        value = crossfade.toFloat(),
                        range = 0f..12f,
                        onChange = { crossfade = it.toInt() }
                    )
                }
            }
        }

        // Playback Toggles & Streaming Quality
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = AmberGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Çalma & Akış Kalitesi", style = MaterialTheme.typography.titleMedium)
                    }

                    ToggleSettingRow(
                        title = "Ses Seviyesini Normalleştir",
                        subtitle = "Tüm parçalarda dengeli ses yüksekliği sağlar",
                        checked = normalizeVolume,
                        onCheckedChange = { normalizeVolume = it }
                    )
                    ToggleSettingRow(
                        title = "Aralıksız Çalma (Gapless)",
                        subtitle = "Albüm geçişlerinde sessiz boşluk bırakmaz",
                        checked = gaplessPlayback,
                        onCheckedChange = { gaplessPlayback = it }
                    )
                    ToggleSettingRow(
                        title = "Klip Videosunu Otomatik Aç",
                        subtitle = "Parça başladığında küçük video ikonu aktif başlar",
                        checked = autoVideoMode,
                        onCheckedChange = { autoVideoMode = it }
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Ses Akış Kalitesi", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AudioQuality.entries.forEach { q ->
                            FilterChip(
                                selected = audioQuality == q,
                                onClick = { audioQuality = q },
                                label = { Text(q.labelTr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonGreen,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            )
                        }
                    }
                    Text(
                        text = audioQuality.bitrateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Save Settings Button
        item {
            Button(
                onClick = {
                    onSaveSettings(
                        eqPreset,
                        bands.toList(),
                        bassBoost,
                        virtualizer,
                        crossfade,
                        normalizeVolume,
                        gaplessPlayback,
                        audioQuality,
                        autoVideoMode
                    )
                },
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen, contentColor = ObsidianBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_audio_settings_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ses & Ekolayzır Ayarlarını Kaydet", fontWeight = FontWeight.Bold)
            }
        }

        // Account & SMS/Email Firebase Console Guide
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(profile.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = userEmail ?: "Google Hesabı Bağlı",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "SMS Kodu & E-posta Giriş Kurulum Rehberi",
                                style = MaterialTheme.typography.titleSmall,
                                color = ElectricViolet
                            )
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.Sms, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "SMS Kodları: Firebase Console → Authentication → Sign-in method → Phone açarak SMS OTP doğrulamasını etkinleştirebilirsin.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.MarkEmailRead, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "E-posta Girişi: Firebase Console → Authentication → Email/Password → Email link seçeneğini açarak maile gelen kod/bağlantı ile girişi ekleyebilirsin.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hesaptan Çıkış Yap")
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = NeonGreen)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = ElectricViolet, activeTrackColor = ElectricViolet)
        )
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = NeonGreen
            )
        )
    }
}
