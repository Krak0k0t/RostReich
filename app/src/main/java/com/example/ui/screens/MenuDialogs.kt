package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.game.AiPersonality
import com.example.game.Difficulty
import com.example.game.GameMode
import com.example.game.GraphicsQuality
import com.example.game.MAP_ORDER
import com.example.game.PlayableFaction
import com.example.game.RewardRelicId
import com.example.game.SaveSlotId
import com.example.game.SkirmishResources
import com.example.game.createInitialProgression
import com.example.game.isChapterUnlocked
import com.example.i18n.LangCode
import com.example.i18n.UiStrings
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.ViewMode
import com.example.ui.components.AudioMiniPlayer
import com.example.ui.components.FactionCrest
import com.example.ui.components.mapSubtitle
import com.example.ui.components.mapTitle
import com.example.ui.render.formatClockSeconds
import com.example.ui.theme.EisenColors

@Composable
fun LanguageSelectorDialog(
    current: LangCode,
    strings: UiStrings,
    onSelect: (LangCode) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = EisenColors.SlatePanel,
            border = BorderStroke(1.5.dp, EisenColors.BorderBrass),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(strings.langSelect, style = MaterialTheme.typography.headlineMedium, color = EisenColors.BrassGold)
                Column(
                    modifier = Modifier.height(320.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LangCode.entries.forEach { lang ->
                        val active = lang == current
                        OutlinedButton(
                            onClick = {
                                onSelect(lang)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            border = BorderStroke(1.dp, if (active) EisenColors.BrassGold else EisenColors.BorderSlate),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(lang.label, color = if (active) EisenColors.BrassGold else EisenColors.Ivory)
                                Text(lang.code.uppercase(), style = MaterialTheme.typography.labelSmall, color = EisenColors.MutedParchment)
                            }
                        }
                    }
                }
                Button(
                    onClick = onDismiss,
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
fun CampaignSettingsDialog(
    ui: AppUiState,
    strings: UiStrings,
    vm: MainViewModel,
    onDismiss: () -> Unit,
) {
    val prog = ui.progressionByFaction[ui.selectedFaction] ?: createInitialProgression()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = EisenColors.SlatePanel,
            border = BorderStroke(1.5.dp, EisenColors.BorderBrass),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium, color = EisenColors.BrassGold)

                // Mode Switch (Campaign / Skirmish)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(GameMode.CAMPAIGN to strings.modeCampaign, GameMode.SKIRMISH to strings.modeSkirmish).forEach { (mode, label) ->
                        val active = ui.gameMode == mode
                        Button(
                            onClick = { vm.setGameMode(mode) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("mode_${mode.name.lowercase()}"),
                            colors = ButtonDefaults.buttonColors(containerColor = if (active) EisenColors.BrassGold else EisenColors.CardSurface),
                        ) {
                            Text(label, color = if (active) Color(0xFF1A1205) else EisenColors.Ivory)
                        }
                    }
                }

                // Faction Selector
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayableFaction.entries.forEach { pf ->
                        val active = ui.selectedFaction == pf
                        val label = if (pf == PlayableFaction.ALLIANCE) strings.factionAlliance else strings.factionBloodtusk
                        OutlinedButton(
                            onClick = { vm.setFaction(pf) },
                            modifier = Modifier.weight(1f).height(52.dp).testTag("faction_${pf.name.lowercase()}"),
                            border = BorderStroke(1.5.dp, if (active) EisenColors.BrassGold else EisenColors.BorderSlate),
                        ) {
                            FactionCrest(faction = pf, size = 24.dp)
                            Text("  $label", style = MaterialTheme.typography.labelLarge, color = if (active) EisenColors.BrassGold else EisenColors.Ivory)
                        }
                    }
                }

                // Relics earned by faction
                if (prog.rewards.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${strings.rewardsTitle}:", style = MaterialTheme.typography.labelSmall, color = EisenColors.BrassGold)
                        prog.rewards.forEach { relic ->
                            val rName = strings.rewardNames[relic] ?: relic.name
                            Surface(shape = RoundedCornerShape(6.dp), color = EisenColors.BrassGold.copy(alpha = 0.2f)) {
                                Text(rName, style = MaterialTheme.typography.labelSmall, color = EisenColors.Ivory, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                }

                // 5 Chapters List
                Text(strings.selectMap, style = MaterialTheme.typography.labelLarge, color = EisenColors.BrassGold)
                MAP_ORDER.forEachIndexed { idx, mapId ->
                    val unlocked = isChapterUnlocked(prog, mapId, ui.gameMode)
                    val record = prog.records[mapId]
                    val active = ui.selectedMapId == mapId
                    Surface(
                        onClick = { if (unlocked) vm.setSelectedMap(mapId) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) EisenColors.ElevatedSurface else EisenColors.CardSurface,
                        border = BorderStroke(1.dp, if (active) EisenColors.BrassGold else EisenColors.BorderSlate),
                        modifier = Modifier.fillMaxWidth().testTag("chapter_${mapId.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${idx + 1}. ${mapTitle(mapId, strings)}", style = MaterialTheme.typography.titleMedium, color = if (unlocked) EisenColors.Ivory else EisenColors.MutedParchment)
                                Text(mapSubtitle(mapId, strings), style = MaterialTheme.typography.labelSmall, color = EisenColors.MutedParchment)
                            }
                            if (!unlocked) {
                                Icon(Icons.Filled.Lock, contentDescription = strings.chapterLocked, tint = EisenColors.MutedParchment)
                            } else if (record != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    repeat(record.stars) {
                                        Icon(Icons.Filled.Star, contentDescription = null, tint = Color(0xFFFACC15))
                                    }
                                    Text(" ${record.rank.name}", style = MaterialTheme.typography.labelLarge, color = EisenColors.BrassGold)
                                }
                            }
                        }
                    }
                }

                // Difficulty
                Text(strings.difficulty, style = MaterialTheme.typography.labelLarge, color = EisenColors.BrassGold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Difficulty.STORY to strings.diffStory, Difficulty.TACTICIAN to strings.diffTactician, Difficulty.NIGHTMARE to strings.diffNightmare).forEach { (d, lbl) ->
                        OutlinedButton(
                            onClick = { vm.setDifficulty(d) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            border = BorderStroke(1.dp, if (ui.difficulty == d) EisenColors.BrassGold else EisenColors.BorderSlate),
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Skirmish options if Skirmish mode
                if (ui.gameMode == GameMode.SKIRMISH) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AiPersonality.entries.forEach { p ->
                            OutlinedButton(
                                onClick = { vm.setAiPersonality(p) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                border = BorderStroke(1.dp, if (ui.aiPersonality == p) EisenColors.BrassGold else EisenColors.BorderSlate),
                            ) {
                                Text(p.name, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SkirmishResources.entries.forEach { sr ->
                            OutlinedButton(
                                onClick = { vm.setStartingResources(sr) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                border = BorderStroke(1.dp, if (ui.startingResources == sr) EisenColors.BrassGold else EisenColors.BorderSlate),
                            ) {
                                Text(sr.name, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.fogOfWar, style = MaterialTheme.typography.bodyMedium, color = EisenColors.Ivory)
                        Switch(checked = ui.fogEnabled, onCheckedChange = vm::setFogEnabled)
                    }
                }

                // Graphics Quality + Audio Mini Player + Style Board button
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        OutlinedButton(
                            onClick = { vm.setGraphicsQuality(q) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            border = BorderStroke(1.dp, if (ui.graphicsQuality == q) EisenColors.BrassGold else EisenColors.BorderSlate),
                        ) {
                            Text(q.name.take(3), style = MaterialTheme.typography.labelSmall)
                        }
                    }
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

                // Saved Games
                val populated = ui.saveSlots.entries.filter { it.value != null }
                if (populated.isNotEmpty()) {
                    Text(strings.saveSlotsTitle, style = MaterialTheme.typography.labelLarge, color = EisenColors.BrassGold)
                    populated.forEach { (slot, meta) ->
                        meta ?: return@forEach
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    vm.loadFromSlot(slot)
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Text("${slot.name}: ${mapTitle(meta.mapId, strings)} (${formatClockSeconds(meta.simTime.toFloat())})", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { vm.deleteSlot(slot) }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Filled.Delete, contentDescription = strings.deleteSave, tint = EisenColors.SchwarzwaldCrimson)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            vm.setViewMode(ViewMode.STYLE_BOARD)
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_style_board_btn"),
                    ) {
                        Text(strings.styleBoard)
                    }
                    OutlinedButton(
                        onClick = { vm.resetProgression(ui.selectedFaction) },
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(strings.resetCampaign, color = EisenColors.SchwarzwaldCrimson)
                    }
                }

                Button(
                    onClick = {
                        onDismiss()
                        vm.startNewBattle(ui.selectedMapId)
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_launch_battle"),
                    colors = ButtonDefaults.buttonColors(containerColor = EisenColors.BrassGold),
                ) {
                    Text(strings.playBattle, color = Color(0xFF1A1205))
                }
            }
        }
    }
}
