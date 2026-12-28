package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AudioMixerSettings
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel

/**
 * Reusable Audio Mixer panel providing independent toggles and volume sliders
 * for Ambient Biome Audio, Battle/Town Music, and Chiptune SFX with automatic ducking.
 */
@Composable
fun AudioMixerPanel(
    audio: AudioMixerSettings,
    onUpdateAudio: ((AudioMixerSettings) -> AudioMixerSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(TacticalPanel)
            .border(1.dp, TacticalBorder, RoundedCornerShape(4.dp))
            .padding(12.dp)
            .testTag("audio_mixer_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "AUDIO MIXER · AUTO SFX DUCKING",
            fontFamily = IbmPlexMonoFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = ScannerCyan
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Ambient Biome Audio", style = MaterialTheme.typography.bodySmall, color = IceWhite, fontWeight = FontWeight.SemiBold)
                Text("Soft weather, ocean, forest & cave beds", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            }
            Switch(
                checked = audio.ambientEnabled,
                onCheckedChange = { checked -> onUpdateAudio { it.copy(ambientEnabled = checked) } },
                colors = SwitchDefaults.colors(checkedTrackColor = ScannerCyan),
                modifier = Modifier.testTag("mixer_ambient_switch")
            )
        }

        MixerVolumeSlider(
            label = "Ambient Volume",
            value = audio.ambientVolume,
            accent = ScannerCyan,
            testTag = "mixer_ambient_slider",
            onValueChange = { v -> onUpdateAudio { it.copy(ambientVolume = v) } }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Battle & Town Music", style = MaterialTheme.typography.bodySmall, color = IceWhite, fontWeight = FontWeight.SemiBold)
                Text("Procedural chiptune loops per context", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            }
            Switch(
                checked = audio.battleMusicEnabled,
                onCheckedChange = { checked -> onUpdateAudio { it.copy(battleMusicEnabled = checked) } },
                colors = SwitchDefaults.colors(checkedTrackColor = TacticalEmerald),
                modifier = Modifier.testTag("mixer_music_switch")
            )
        }

        MixerVolumeSlider(
            label = "Music Volume",
            value = audio.musicVolume,
            accent = TacticalEmerald,
            testTag = "mixer_music_slider",
            onValueChange = { v -> onUpdateAudio { it.copy(musicVolume = v) } }
        )

        MixerVolumeSlider(
            label = "Chiptune SFX Volume",
            value = audio.sfxVolume,
            accent = TacticalAmber,
            testTag = "mixer_sfx_slider",
            onValueChange = { v -> onUpdateAudio { it.copy(sfxVolume = v) } }
        )
    }
}

@Composable
private fun MixerVolumeSlider(
    label: String,
    value: Float,
    accent: androidx.compose.ui.graphics.Color,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Text(
                text = "${(value * 100).toInt()}%",
                fontFamily = IbmPlexMonoFontFamily,
                fontSize = 10.sp,
                color = IceWhite
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label }
                .testTag(testTag)
        )
    }
}
