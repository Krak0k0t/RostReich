package com.example.ui.modals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.game.BuildingKind
import com.example.game.Faction
import com.example.game.MapsRegistry
import com.example.game.UNIT_COSTS
import com.example.game.UNIT_FOOD_COST
import com.example.game.UnitKind
import com.example.game.getRiverCenterX
import com.example.game.isPointExplored
import com.example.game.isUnitVisibleToPlayer
import com.example.game.toFaction
import com.example.i18n.UiStrings
import com.example.styles.getStyleDirection
import com.example.ui.ActiveBattleModal
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.components.buildingCostText
import com.example.ui.components.buildingShortLabel
import com.example.ui.components.mapTitle
import com.example.ui.components.unitDisplayLabel
import com.example.ui.render.biomeColorsFor
import com.example.ui.render.factionColor
import com.example.ui.render.lerpColor
import com.example.ui.theme.EisenColors

@Composable
fun TacticalMapModal(
    ui: AppUiState,
    strings: UiStrings,
    vm: MainViewModel,
) {
    val sim = vm.currentSimState
    var orderMode by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { vm.openModal(ActiveBattleModal.NONE) }) {
        Surface(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = EisenColors.SlatePanel,
            border = BorderStroke(1.5.dp, EisenColors.BorderBrass),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${strings.worldMap} — ${mapTitle(ui.battleHud.mapId, strings)}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EisenColors.BrassGold,
                    )
                    OutlinedButton(
                        onClick = { orderMode = !orderMode },
                        modifier = Modifier.height(48.dp).testTag("tactical_map_mode_toggle"),
                        border = BorderStroke(1.dp, if (orderMode) EisenColors.SchwarzwaldCrimson else EisenColors.BorderBrass),
                    ) {
                        Text(if (orderMode) strings.atkMove else strings.freeCamLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (sim != null) {
                    val style = getStyleDirection(ui.styleId)
                    val mapDef = MapsRegistry.getMapDefinition(sim.mapId)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .testTag("tactical_world_map_canvas")
                            .pointerInput(sim.mapId, orderMode) {
                                detectTapGestures { pos ->
                                    val wx = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * sim.worldWidth
                                    val wy = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f) * sim.worldHeight
                                    if (orderMode) {
                                        vm.onTapWorld(wx, wy, false)
                                    } else {
                                        vm.jumpCameraToWorld(wx, wy)
                                        vm.openModal(ActiveBattleModal.NONE)
                                    }
                                }
                            },
                    ) {
                        val bc = biomeColorsFor(sim.biome, style)
                        drawRect(color = lerpColor(bc.groundDay, bc.groundNight, sim.nightMix))
                        val sx = size.width / sim.worldWidth
                        val sy = size.height / sim.worldHeight

                        mapDef.river?.let { river ->
                            for (i in 0..32) {
                                val wy = (i / 32f) * sim.worldHeight
                                val rx = getRiverCenterX(river, sim.worldHeight, wy)
                                drawCircle(color = lerpColor(bc.waterDay, bc.waterNight, sim.nightMix), radius = 7f, center = Offset(rx * sx, wy * sy))
                            }
                        }
                        for (m in sim.goldMines) {
                            if (m.gold > 0) drawCircle(color = Color(0xFFFACC15), radius = 5f, center = Offset(m.x * sx, m.y * sy))
                        }
                        drawCircle(color = Color(0xFFFDE047), radius = 7f, center = Offset(sim.shrine.x * sx, sim.shrine.y * sy))
                        drawCircle(color = Color(0xFFD97706), radius = 6f, center = Offset(sim.merchant.x * sx, sim.merchant.y * sy))

                        for (b in sim.buildings) {
                            if (b.hp <= 0f) continue
                            if (sim.fogEnabled && b.faction != sim.playerFaction && !isPointExplored(sim, b.x, b.y)) continue
                            drawRect(
                                color = factionColor(b.faction, style),
                                topLeft = Offset(b.x * sx - 5f, b.y * sy - 5f),
                                size = Size(10f, 10f),
                            )
                        }
                        val pff = sim.playerFaction.toFaction()
                        for (u in sim.units) {
                            if (u.dead || u.koTimer > 0f) continue
                            if (sim.fogEnabled && u.faction != pff && !isUnitVisibleToPlayer(sim, u, ui.tuning)) continue
                            val c = if (u.isHero && u.faction == pff) Color(0xFFFACC15) else if (u.faction == Faction.NEUTRAL) Color(0xFFC084FC) else factionColor(u.faction, style)
                            drawCircle(color = c, radius = if (u.isHero) 5f else 3f, center = Offset(u.x * sx, u.y * sy))
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${strings.exploredPercent}: ${ui.battleHud.exploredPct}%", style = MaterialTheme.typography.labelLarge, color = EisenColors.Ivory)
                    Button(
                        onClick = { vm.openModal(ActiveBattleModal.NONE) },
                        modifier = Modifier.height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EisenColors.BrassGold),
                    ) {
                        Text(strings.closeMap, color = Color(0xFF1A1205))
                    }
                }
            }
        }
    }
}

@Composable
fun CodexModal(
    ui: AppUiState,
    strings: UiStrings,
    vm: MainViewModel,
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf(strings.codexTabTech, strings.codexTabUnits, strings.codexTabWorld, strings.codexTabChronicles)

    Dialog(onDismissRequest = { vm.openModal(ActiveBattleModal.NONE) }) {
        Surface(
            modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = EisenColors.SlatePanel,
            border = BorderStroke(1.5.dp, EisenColors.BorderBrass),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.codexTitle, style = MaterialTheme.typography.headlineMedium, color = EisenColors.BrassGold)

                TabRow(selectedTabIndex = tab, containerColor = EisenColors.CardSurface) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = tab == idx,
                            onClick = { tab = idx },
                            text = { Text(title, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                Column(
                    modifier = Modifier.height(300.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (tab) {
                        0 -> BuildingKind.entries.forEach { bk ->
                            CodexRow(buildingShortLabel(ui.battleHud.playerFaction, bk), buildingCostText(bk))
                        }
                        1 -> listOf(
                            UnitKind.PALADIN, UnitKind.ARCHMAGE, UnitKind.RANGER, UnitKind.WORKER,
                            UnitKind.FOOTMAN, UnitKind.RIFLEMAN, UnitKind.PRIEST, UnitKind.KNIGHT,
                            UnitKind.SORCERESS, UnitKind.GRYPHON, UnitKind.BALLISTA,
                            UnitKind.WARBOSS, UnitKind.GRUNT, UnitKind.RAIDER, UnitKind.SHAMAN, UnitKind.GOLEM,
                        ).forEach { uk ->
                            val cost = UNIT_COSTS.getValue(uk)
                            val food = UNIT_FOOD_COST[uk] ?: 0
                            CodexRow(unitDisplayLabel(uk, ui.battleHud.playerFaction), "${cost.gold}G / ${cost.lumber}L • Food $food")
                        }
                        2 -> {
                            CodexRow(strings.shrine, "${strings.dayBonus} · ${strings.nightBonus}")
                            CodexRow(strings.manaFountainName, strings.bonusObjective)
                            CodexRow(strings.merchantShop, "${strings.itemPortal} • ${strings.itemHealScroll} • ${strings.itemBoots}")
                            CodexRow(strings.mercCampTitle, "${strings.hireMercHeavy} • ${strings.hireMercRanged}")
                            CodexRow(strings.dragonLairName, strings.unitDragon)
                        }
                        else -> strings.chronicles.forEach { entry ->
                            CodexRow("${entry.title} (${entry.year})", entry.body)
                        }
                    }
                }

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
private fun CodexRow(title: String, detail: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = EisenColors.CardSurface,
        border = BorderStroke(1.dp, EisenColors.BorderSlate),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = EisenColors.BrassGold)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = EisenColors.Ivory)
        }
    }
}
