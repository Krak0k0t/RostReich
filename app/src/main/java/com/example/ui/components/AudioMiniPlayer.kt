package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.UiStrings
import com.example.ui.theme.EisenColors
import kotlin.math.roundToInt

@Composable
fun AudioMiniPlayer(
    strings: UiStrings,
    muted: Boolean,
    musicMuted: Boolean,
    volume: Float,
    trackLabel: String,
    onToggleMute: () -> Unit,
    onToggleMusicMute: () -> Unit,
    onCycleTrack: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = EisenColors.CardSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, EisenColors.BorderBrass),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = onToggleMusicMute,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_toggle_music_button"),
                    ) {
                        Icon(
                            imageVector = if (musicMuted) Icons.Filled.MusicOff else Icons.Filled.MusicNote,
                            contentDescription = if (musicMuted) strings.playMusic else strings.pauseMusic,
                            tint = if (musicMuted) EisenColors.MutedParchment else EisenColors.BrassGold,
                        )
                    }
                    Column {
                        Text(
                            text = strings.audioPlayer,
                            style = MaterialTheme.typography.labelSmall,
                            color = EisenColors.MutedParchment,
                        )
                        Text(
                            text = trackLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = EisenColors.Ivory,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onCycleTrack,
                        modifier = Modifier.testTag("audio_cycle_track_button"),
                        border = BorderStroke(1.dp, EisenColors.BorderBrass),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = EisenColors.BrassGold,
                        )
                        Text(
                            text = " ${strings.nextTrack}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EisenColors.Ivory,
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_master_mute_button"),
                    ) {
                        Icon(
                            imageVector = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = strings.soundToggle,
                            tint = if (muted) EisenColors.SchwarzwaldCrimson else EisenColors.Ivory,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${(volume * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = EisenColors.BrassGold,
                )
                Slider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audio_volume_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = EisenColors.BrassGold,
                        activeTrackColor = EisenColors.BrassGold,
                        inactiveTrackColor = EisenColors.BorderSlate,
                    ),
                )
            }
        }
    }
}
