package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.CreateMatchOptions
import com.example.game.Difficulty
import com.example.game.GraphicsQuality
import com.example.game.MapId
import com.example.game.TuningParams
import com.example.game.createM01GymState
import com.example.game.stepSim
import com.example.i18n.UiStrings
import com.example.styles.getStyleDirection
import com.example.ui.AppUiState
import com.example.ui.CameraState
import com.example.ui.MainViewModel
import com.example.ui.ViewMode
import com.example.ui.components.FactionCrest
import com.example.ui.components.mapTitle
import com.example.ui.render.BattlefieldCanvas
import com.example.ui.theme.EisenColors
import kotlinx.coroutines.delay

@Composable
fun MainMenuScreen(
    ui: AppUiState,
    strings: UiStrings,
    vm: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val style = getStyleDirection(ui.styleId)
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()

    var showSettings by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }

    // Live animated battlefield diorama backdrop
    val previewSim = remember(ui.selectedMapId, ui.selectedFaction) {
        createM01GymState(
            seed = 1412,
            difficulty = Difficulty.STORY,
            mapId = ui.selectedMapId,
            options = CreateMatchOptions(playerFaction = ui.selectedFaction, fogEnabled = false),
        )
    }
    var previewTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(previewSim) {
        while (true) {
            delay(33L)
            stepSim(previewSim, 0.033f, TuningParams())
            previewSim.events.clear()
            previewTick++
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        BattlefieldCanvas(
            state = previewSim,
            camera = CameraState(
                x = if (ui.selectedMapId == MapId.DUSKWOOD_FORD) 1420f else previewSim.shrine.x,
                y = previewSim.shrine.y,
                zoom = 0.78f,
            ),
            style = style,
            quality = GraphicsQuality.MEDIUM,
            tuning = ui.tuning,
            frameTick = previewTick,
            boxSelectMode = false,
            placementMode = null,
            onViewportChanged = {},
            onTapWorld = { _, _, _ -> },
            onPanByScreenDelta = { _, _ -> },
            onZoomAtScreenPoint = { _, _ -> },
            onMarqueeSelect = { _, _ -> },
        )

        // Cinematic dark gradient vignette over the diorama
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xBB0B0E14),
                            Color(0x660B0E14),
                            Color(0xDD0B0E14),
                        )
                    )
                ),
        )

        // Top Bar: Language, Style Board, Mute
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(safeInsets)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalIconButton(
                onClick = { showLanguage = true },
                modifier = Modifier.size(48.dp).testTag("menu_language_button"),
            ) {
                Icon(Icons.Filled.Language, contentDescription = strings.langSelect, tint = EisenColors.BrassGold)
            }
            FilledTonalIconButton(
                onClick = { vm.setViewMode(ViewMode.STYLE_BOARD) },
                modifier = Modifier.size(48.dp).testTag("menu_style_board_button"),
            ) {
                Icon(Icons.Filled.Palette, contentDescription = strings.styleBoard, tint = EisenColors.Ivory)
            }
            FilledTonalIconButton(
                onClick = vm::toggleMute,
                modifier = Modifier.size(48.dp).testTag("menu_mute_button"),
            ) {
                Icon(
                    imageVector = if (ui.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = strings.soundToggle,
                    tint = if (ui.muted) EisenColors.SchwarzwaldCrimson else EisenColors.Ivory,
                )
            }
        }

        // Center Title + Action Dock
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(safeInsets)
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FactionCrest(faction = ui.selectedFaction, size = 64.dp)

            Text(
                text = "EISENKRONE",
                style = MaterialTheme.typography.displayLarge,
                color = EisenColors.BrassGold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = strings.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = EisenColors.MutedParchment,
                textAlign = TextAlign.Center,
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EisenColors.SlatePanel.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, EisenColors.BorderBrass),
            ) {
                Text(
                    text = "${mapTitle(ui.selectedMapId, strings)} • ${ui.difficulty.name}",
                    style = MaterialTheme.typography.labelLarge,
                    color = EisenColors.Ivory,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EisenColors.SlatePanel.copy(alpha = 0.90f),
                border = BorderStroke(1.5.dp, EisenColors.BorderBrass),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (ui.hasActiveMatch) {
                        Button(
                            onClick = vm::resumeActiveBattle,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("menu_continue_battle"),
                            colors = ButtonDefaults.buttonColors(containerColor = EisenColors.ForestEmerald),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFF052010))
                            Text("  ${strings.continueBattle}", color = Color(0xFF052010), style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Button(
                        onClick = { vm.startNewBattle(ui.selectedMapId) },
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("menu_start_battle"),
                        colors = ButtonDefaults.buttonColors(containerColor = EisenColors.BrassGold),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color(0xFF1A1205))
                        Text("  ${strings.playBattle}", color = Color(0xFF1A1205), style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = { showSettings = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("menu_campaign_settings"),
                        border = BorderStroke(1.dp, EisenColors.BorderBrass),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = EisenColors.BrassGold)
                        Text("  ${strings.settingsTitle}", color = EisenColors.Ivory, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showSettings) {
        CampaignSettingsDialog(
            ui = ui,
            strings = strings,
            vm = vm,
            onDismiss = { showSettings = false },
        )
    }

    if (showLanguage) {
        LanguageSelectorDialog(
            current = ui.lang,
            strings = strings,
            onSelect = vm::setLanguage,
            onDismiss = { showLanguage = false },
        )
    }
}
