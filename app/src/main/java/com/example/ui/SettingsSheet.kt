package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameSettings
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistSilver
import com.example.ui.theme.NotePalette
import com.example.ui.theme.SlateDim
import com.example.ui.theme.StarWhite
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: GameSettings,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val primary = settings.palette.laneColors[0]

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepObsidian,
        contentColor = StarWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = StarWhite
            )

            // Palette Picker
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_palette),
                    style = MaterialTheme.typography.titleMedium,
                    color = MistSilver
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NotePalette.entries.forEach { pal ->
                        val selected = pal == settings.palette
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onUpdateSettings { it.copy(palette = pal) } }
                                .testTag("palette_${pal.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) GlassSurfaceElevated else GlassSurface,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) pal.laneColors[0] else HairlineGlow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    pal.laneColors.forEach { c ->
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = pal.labelRu,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) StarWhite else MistSilver
                                )
                            }
                        }
                    }
                }
            }

            // Note Scroll Speed Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_speed),
                        style = MaterialTheme.typography.titleMedium,
                        color = MistSilver
                    )
                    Text(
                        text = String.format(Locale.getDefault(), "%.1fx", settings.speedMultiplier),
                        style = MaterialTheme.typography.labelMedium,
                        color = primary
                    )
                }
                Slider(
                    value = settings.speedMultiplier,
                    onValueChange = { v ->
                        val snapped = (v * 10f).roundToInt() / 10f
                        onUpdateSettings { it.copy(speedMultiplier = snapped) }
                    },
                    valueRange = 0.7f..1.6f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = primary,
                        activeTrackColor = primary,
                        inactiveTrackColor = GlassSurfaceElevated
                    ),
                    modifier = Modifier.testTag("speed_slider")
                )
            }

            // Audio-Visual Offset Calibration Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_offset),
                        style = MaterialTheme.typography.titleMedium,
                        color = MistSilver
                    )
                    val sign = if (settings.audioOffsetMs > 0) "+" else ""
                    Text(
                        text = "${sign}${settings.audioOffsetMs} мс",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary
                    )
                }
                Slider(
                    value = settings.audioOffsetMs.toFloat(),
                    onValueChange = { v ->
                        val snapped = ((v / 10f).roundToInt() * 10).coerceIn(-200, 200)
                        onUpdateSettings { it.copy(audioOffsetMs = snapped) }
                    },
                    valueRange = -200f..200f,
                    colors = SliderDefaults.colors(
                        thumbColor = primary,
                        activeTrackColor = primary,
                        inactiveTrackColor = GlassSurfaceElevated
                    ),
                    modifier = Modifier.testTag("offset_slider")
                )
            }

            // Toggle Controls
            SettingToggleRow(
                label = stringResource(R.string.settings_haptics),
                checked = settings.hapticsEnabled,
                accent = primary,
                tag = "toggle_haptics",
                onCheckedChange = { checked -> onUpdateSettings { it.copy(hapticsEnabled = checked) } }
            )
            SettingToggleRow(
                label = stringResource(R.string.settings_shake),
                checked = settings.screenShakeEnabled,
                accent = primary,
                tag = "toggle_shake",
                onCheckedChange = { checked -> onUpdateSettings { it.copy(screenShakeEnabled = checked) } }
            )
            SettingToggleRow(
                label = stringResource(R.string.settings_hit_sound),
                checked = settings.hitSoundEnabled,
                accent = primary,
                tag = "toggle_hit_sound",
                onCheckedChange = { checked -> onUpdateSettings { it.copy(hitSoundEnabled = checked) } }
            )
            SettingToggleRow(
                label = stringResource(R.string.settings_key_hints),
                checked = settings.keyHintsEnabled,
                accent = primary,
                tag = "toggle_key_hints",
                onCheckedChange = { checked -> onUpdateSettings { it.copy(keyHintsEnabled = checked) } }
            )

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(GlassSurface.copy(alpha = 0.65f))
            .border(1.dp, HairlineGlow.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (checked) StarWhite else SlateDim
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MidnightVoid,
                checkedTrackColor = accent,
                uncheckedThumbColor = MistSilver,
                uncheckedTrackColor = GlassSurfaceElevated
            )
        )
    }
}
