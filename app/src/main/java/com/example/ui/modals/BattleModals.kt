package com.example.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.BattleOutcome
import com.example.game.BattleRank
import com.example.game.GameMode
import com.example.game.GraphicsQuality
import com.example.game.PlayableFaction
import com.example.game.SaveSlotId
import com.example.game.TuningParams
import com.example.game.getNextChapterId
import com.example.i18n.UiStrings
import com.example.ui.ActiveBattleModal
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.PendingLeaveAction
import com.example.ui.components.AudioMiniPlayer
import com.example.ui.components.mapTitle
import com.example.ui.render.formatClockSeconds
import com.example.ui.theme.EisenColors
import kotlin.math.roundToInt

@Composable
fun BattleModalsHost(
    ui: AppUiState,
    strings: UiStrings,
    vm: MainViewModel,
) {
    val hud = ui.battleHud

    // 1. Outcome Modal (Victory / Defeat)
    if (hud.outcome != BattleOutcome.PLAYING) {
        OutcomeModal(ui = ui, strings = strings, vm = vm)
    }

    // 2. Confirm Leave Dialog
    ui.pendingLeave?.let { pending ->
        AlertDialog(
            onDismissRequest = { vm.requestLeaveAction(null) },
            containerColor = EisenColors.SlatePanel,
            titleContentColor = EisenColors.BrassGold,
            textContentColor = EisenColors.Ivory,
            title = {
                Text(
                    if (pending == PendingLeaveAction.RESTART) strings.newBattle else strings.confirmLeaveTitle,
                    style = MaterialTheme.typography.headlineMedium,
                )
            },
            text = { Text(strings.confirmLeaveBody, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = vm::confirmLeaveAction,
                    colors = ButtonDefaults.buttonColors(containerColor = EisenColors.SchwarzwaldCrimson),
                    modifier = Modifier.testTag("confirm_leave_yes"),
                ) {
                    Text(
                        if (pending == PendingLeaveAction.RESTART) strings.newBattle else strings.confirmLeaveYes,
                        color = Color.White,
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { vm.requestLeaveAction(null) },
                    modifier = Modifier.testTag("confirm_leave_cancel"),
                ) {
                    Text(strings.confirmLeaveStay)
                }
            },
        )
    }

    // 3. Active Auxiliary Modals
    when (ui.activeModal) {
        ActiveBattleModal.PAUSE -> PauseModal(ui = ui, strings = strings, vm = vm)
        ActiveBattleModal.TUNING -> TuningModal(ui = ui, strings = strings, vm = vm)
        ActiveBattleModal.TACTICAL_MAP -> TacticalMapModal(ui = ui, strings = strings, vm = vm)
        ActiveBattleModal.CODEX -> CodexModal(ui = ui, strings = strings, vm = vm)
        ActiveBattleModal.NONE -> Unit
    }
}

@Composable
private fun OutcomeModal(
    ui: AppUiState,
    strings: UiStrings,
    vm: MainViewModel,
) {
    val hud = ui.battleHud
    val isVictory = hud.outcome == BattleOutcome.VICTORY
    val nextMap = if (hud.gameMode == GameMode.CAMPAIGN) getNextChapterId(hud.mapId) else null

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = EisenColors.SlatePanel,
            border = BorderStroke(1.5.dp, if (isVictory) EisenColors.BrassGold else EisenColors.SchwarzwaldCrimson),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (isVictory) strings.victoryTitle else strings.defeatTitle,
                    style = MaterialTheme.typography.displaySmall,
                    color = if (isVictory) EisenColors.BrassGold else EisenColors.SchwarzwaldCrimson,
                )
                val desc = if (isVictory) {
                    if (hud.playerFaction == PlayableFaction.BLOODTUSK) strings.victoryDescHorde else strings.victoryDesc
                } else {
                    if (hud.playerFaction == PlayableFaction.BLOODTUSK) strings.defeatDescHorde else strings.defeatDesc
                }
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EisenColors.Ivory,
                )
                if (isVictory && hud.battleRank != null) {
                    val rankColor = when (hud.battleRank) {
                        BattleRank.S -> Color(0xFFFACC15)
                        BattleRank.A -> EisenColors.NordmarkBlue
                        BattleRank.B -> EisenColors.ForestEmerald
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = rankColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, rankColor),
                    ) {
                        Text(
                            text = "${strings.battleRank}: ${hud.battleRank.name}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = rankColor,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EisenColors.CardSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StatRow(strings.statTime, formatClockSeconds(hud.simTime))
                        StatRow(strings.statCreeps, "${hud.stats.enemiesDefeated}")
                        StatRow(strings.statGold, "${hud.stats.goldGathered}")
                        StatRow(strings.statLumber, "${hud.stats.lumberGathered}")
                        StatRow(strings.statLost, "${hud.stats.alliesLost}")
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (isVictory && nextMap != null) {
                        Button(
                            onClick = vm::startNextCampaignChapter,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("outcome_next_chapter"),
                            colors = ButtonDefaults.buttonColors(containerColor = EisenColors.BrassGold),
                        ) {
                            Text("${strings.nextMap}: ${mapTitle(nextMap, strings)}", color = Color(0xFF1A1205))
                        }
                    }
                    Button(
                        onClick = { vm.startNewBattle(hud.mapId) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("outcome_play_again"),
                        colors = ButtonDefaults.buttonColors(containerColor = EisenColors.ElevatedSurface),
                    ) {
                        Text(strings.replayMap, color = EisenColors.Ivory)
                    }
                    OutlinedButton(
                        onClick = { vm.setViewMode(com.example.ui.ViewMode.MENU) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("outcome_exit_menu"),
                    ) {
                        Text(strings.mainMenu, color = EisenColors.MutedParchment)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = EisenColors.MutedParchment)
        Text(value, style = MaterialTheme.typography.titleMedium, color = EisenColors.Ivory)
    }
}

@Composable
private fun PauseModal(
    ui: AppUiState,
    strings: UiStrings,
    vm: MainViewModel,
) {
    Dialog(onDismissRequest = { vm.setPauseModal(false) }) {
        Surface(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = EisenColors.SlatePanel,
            border = BorderStroke(1.5.dp, EisenColors.BorderBrass),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium, color = EisenColors.BrassGold)

                Button(
                    onClick = { vm.setPauseModal(false) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_resume_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = EisenColors.BrassGold),
                ) {
                    Text(strings.resumeBattle, color = Color(0xFF1A1205))
                }

                AudioMiniPlayer(
                    strings = strings,
                    muted = ui.muted,
                    musicMuted = ui.musicMuted,
                    volume = ui.volume,
                    trackLabel = ui.musicTrackLabel,
                    onToggleMute = vm::toggleMute,
                    onToggleMusicMute = vm::toggleMusicMute,
                    onCycleTrack = vm::cycleMusicTrack,
                    onVolumeChange = vm::setVolume,
                )

                Text(strings.graphics, style = MaterialTheme.typography.labelLarge, color = EisenColors.BrassGold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        val active = ui.graphicsQuality == q
                        OutlinedButton(
                            onClick = { vm.setGraphicsQuality(q) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            border = BorderStroke(1.dp, if (active) EisenColors.BrassGold else EisenColors.BorderSlate),
                        ) {
                            Text(q.name.take(3), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Text(strings.saveSlotsTitle, style = MaterialTheme.typography.labelLarge, color = EisenColors.BrassGold)
                SaveSlotId.entries.forEach { slot ->
                    val meta = ui.saveSlots[slot]
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EisenColors.CardSurface,
                        border = BorderStroke(1.dp, EisenColors.BorderSlate),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(slot.name, style = MaterialTheme.typography.labelLarge, color = EisenColors.Ivory)
                                Text(
                                    text = if (meta != null) "${mapTitle(meta.mapId, strings)} • ${formatClockSeconds(meta.simTime.toFloat())}" else strings.slotEmpty,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EisenColors.MutedParchment,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { vm.saveToSlot(slot) }, modifier = Modifier.height(48.dp)) {
                                    Text(strings.saveGame, style = MaterialTheme.typography.labelSmall)
                                }
                                if (meta != null) {
                                    OutlinedButton(onClick = { vm.loadFromSlot(slot) }, modifier = Modifier.height(48.dp)) {
                                        Text(strings.loadGame, style = MaterialTheme.typography.labelSmall, color = EisenColors.ForestEmerald)
                                    }
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { vm.requestLeaveAction(PendingLeaveAction.RESTART) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pause_restart_btn"),
                    ) {
                        Text(strings.newBattle)
                    }
                    OutlinedButton(
                        onClick = { vm.requestLeaveAction(PendingLeaveAction.MENU) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pause_exit_btn"),
                    ) {
                        Text(strings.mainMenu, color = EisenColors.SchwarzwaldCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun TuningModal(
    ui: AppUiState,
    strings: UiStrings,
    vm: MainViewModel,
) {
    val t = ui.tuning
    Dialog(onDismissRequest = { vm.openModal(ActiveBattleModal.NONE) }) {
        Surface(
            modifier = Modifier.widthIn(max = 500.dp).fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = EisenColors.SlatePanel,
            border = BorderStroke(1.5.dp, EisenColors.BorderBrass),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.tuning, style = MaterialTheme.typography.headlineMedium, color = EisenColors.BrassGold)
                    OutlinedButton(onClick = vm::resetTuning, modifier = Modifier.height(48.dp)) {
                        Text(strings.reset)
                    }
                }
                TuningSlider("Unit Speed", t.unitMoveSpeed, 80f..260f) { vm.updateTuning(t.copy(unitMoveSpeed = it)) }
                TuningSlider("Hero Speed", t.heroMoveSpeed, 90f..280f) { vm.updateTuning(t.copy(heroMoveSpeed = it)) }
                TuningSlider("Paladin / Warboss Dmg", t.paladinDamage, 20f..85f) { vm.updateTuning(t.copy(paladinDamage = it)) }
                TuningSlider("Day Vision Radius", t.dayVisionRadius, 150f..420f) { vm.updateTuning(t.copy(dayVisionRadius = it)) }
                TuningSlider("Night Vision Radius", t.nightVisionRadius, 80f..280f) { vm.updateTuning(t.copy(nightVisionRadius = it)) }
                TuningSlider("Brazier Vision Radius", t.brazierVisionRadius, 100f..340f) { vm.updateTuning(t.copy(brazierVisionRadius = it)) }

                Button(
                    onClick = { vm.openModal(ActiveBattleModal.NONE) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EisenColors.BrassGold),
                ) {
                    Text(strings.closeBtn, color = Color(0xFF1A1205))
                }
            }
        }
    }
}

@Composable
private fun TuningSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = EisenColors.Ivory)
            Text("${value.roundToInt()}", style = MaterialTheme.typography.labelLarge, color = EisenColors.BrassGold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = EisenColors.BrassGold, activeTrackColor = EisenColors.BrassGold),
        )
    }
}
