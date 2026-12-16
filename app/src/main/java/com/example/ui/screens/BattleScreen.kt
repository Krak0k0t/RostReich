package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.BattleOutcome
import com.example.game.PlayableFaction
import com.example.i18n.UiStrings
import com.example.styles.getStyleDirection
import com.example.ui.ActiveBattleModal
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.TouchCommandMode
import com.example.ui.components.MobileBattleHud
import com.example.ui.components.TabletBattleHud
import com.example.ui.components.mapTitle
import com.example.ui.modals.BattleModalsHost
import com.example.ui.render.BattlefieldCanvas
import com.example.ui.theme.EisenColors

@Composable
fun BattleScreen(
    ui: AppUiState,
    strings: UiStrings,
    vm: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val style = getStyleDirection(ui.styleId)
    val hud = ui.battleHud

    BackHandler {
        when {
            ui.pendingLeave != null -> vm.requestLeaveAction(null)
            ui.activeModal != ActiveBattleModal.NONE -> {
                if (ui.activeModal == ActiveBattleModal.PAUSE) vm.setPauseModal(false)
                else vm.openModal(ActiveBattleModal.NONE)
            }
            hud.placementMode != null -> vm.setPlacementMode(null)
            ui.commandMode != TouchCommandMode.DEFAULT -> vm.setCommandMode(TouchCommandMode.DEFAULT)
            else -> vm.setPauseModal(true)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        BattlefieldCanvas(
            state = vm.currentSimState,
            camera = ui.camera,
            style = style,
            quality = ui.graphicsQuality,
            tuning = ui.tuning,
            frameTick = ui.frameTick,
            boxSelectMode = ui.boxSelectMode,
            placementMode = hud.placementMode,
            onViewportChanged = vm::updateViewport,
            onTapWorld = vm::onTapWorld,
            onPanByScreenDelta = vm::panCameraByScreenDelta,
            onZoomAtScreenPoint = vm::zoomCameraAtScreenPoint,
            onMarqueeSelect = vm::onMarqueeSelect,
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            if (maxWidth < 840.dp) {
                MobileBattleHud(ui = ui, strings = strings, vm = vm)
            } else {
                TabletBattleHud(ui = ui, simState = vm.currentSimState, style = style, strings = strings, vm = vm)
            }
        }

        if (ui.showMissionBriefing && hud.outcome == BattleOutcome.PLAYING && ui.activeModal == ActiveBattleModal.NONE) {
            val briefing = if (hud.playerFaction == PlayableFaction.BLOODTUSK) {
                strings.mapBriefingsEnemy[hud.mapId] ?: ""
            } else {
                strings.mapBriefings[hud.mapId] ?: ""
            }
            if (briefing.isNotBlank()) {
                val safe = WindowInsets.safeDrawing.asPaddingValues()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EisenColors.SlatePanel.copy(alpha = 0.94f),
                    border = BorderStroke(1.5.dp, EisenColors.BorderBrass),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(safe)
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .testTag("mission_briefing_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = mapTitle(hud.mapId, strings),
                            style = MaterialTheme.typography.headlineMedium,
                            color = EisenColors.BrassGold,
                        )
                        Text(
                            text = briefing,
                            style = MaterialTheme.typography.bodyMedium,
                            color = EisenColors.Ivory,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Button(
                                onClick = vm::dismissMissionBriefing,
                                modifier = Modifier.height(48.dp).testTag("dismiss_briefing_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = EisenColors.BrassGold),
                            ) {
                                Text(strings.dismissBriefing, color = Color(0xFF1A1205))
                            }
                        }
                    }
                }
            }
        }

        BattleModalsHost(ui = ui, strings = strings, vm = vm)
    }
}
