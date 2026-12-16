package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.BuildingKind
import com.example.game.FORGE_UPGRADES
import com.example.game.ForgeUpgradeId
import com.example.game.MERCENARY_COSTS
import com.example.game.MERCHANT_ITEMS
import com.example.game.MerchantItemId
import com.example.game.PlayableFaction
import com.example.game.SimState
import com.example.game.UnitKind
import com.example.game.UnitStance
import com.example.i18n.UiStrings
import com.example.styles.StyleDirection
import com.example.ui.ActiveBattleModal
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.TouchCommandMode
import com.example.ui.render.formatClockSeconds
import com.example.ui.theme.EisenColors
import kotlin.math.ceil

@Composable
fun TabletBattleHud(
    ui: AppUiState,
    simState: SimState?,
    style: StyleDirection,
    strings: UiStrings,
    vm: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val hud = ui.battleHud
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    var questsExpanded by remember { mutableStateOf(true) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(safeInsets)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        // Top Perimeter Resource & Utility Bar
        Surface(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = EisenColors.SlatePanel.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, EisenColors.BorderBrass),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FactionCrest(faction = hud.playerFaction, size = 30.dp)
                    ResourcePill(strings.gold, "${hud.gold}", Color(0xFFFACC15))
                    ResourcePill(strings.lumber, "${hud.lumber}", Color(0xFF4ADE80))
                    ResourcePill(strings.food, "${hud.foodUsed}/${hud.foodCap}", EisenColors.NordmarkBlue)
                    ResourcePill("T${hud.townHallTier}", "", EisenColors.BrassGold)
                    ResourcePill(
                        if (hud.isNight) strings.night else strings.day,
                        formatClockSeconds(hud.simTime),
                        if (hud.isNight) EisenColors.NordmarkBlue else EisenColors.WarmAmber,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalIconButton(onClick = vm::toggleTimeOfDay, modifier = Modifier.size(48.dp).testTag("tablet_time_btn")) {
                        Icon(
                            if (hud.isNight) Icons.Filled.DarkMode else Icons.Filled.WbSunny,
                            contentDescription = if (hud.isNight) strings.night else strings.day,
                            tint = if (hud.isNight) EisenColors.NordmarkBlue else EisenColors.WarmAmber,
                        )
                    }
                    FilledTonalIconButton(onClick = vm::cycleWeatherMode, modifier = Modifier.size(48.dp).testTag("tablet_weather_btn")) {
                        Icon(Icons.Filled.Cloud, contentDescription = strings.weather, tint = EisenColors.NordmarkBlue)
                    }
                    FilledTonalIconButton(onClick = { vm.openModal(ActiveBattleModal.TACTICAL_MAP) }, modifier = Modifier.size(48.dp).testTag("tablet_map_btn")) {
                        Icon(Icons.Filled.Map, contentDescription = strings.worldMap, tint = EisenColors.BrassGold)
                    }
                    FilledTonalIconButton(onClick = { vm.openModal(ActiveBattleModal.CODEX) }, modifier = Modifier.size(48.dp).testTag("tablet_codex_btn")) {
                        Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = strings.codexTitle, tint = EisenColors.Ivory)
                    }
                    FilledTonalIconButton(onClick = { vm.openModal(ActiveBattleModal.TUNING) }, modifier = Modifier.size(48.dp).testTag("tablet_tuning_btn")) {
                        Icon(Icons.Filled.Tune, contentDescription = strings.tuning, tint = EisenColors.Ivory)
                    }
                    FilledTonalIconButton(onClick = { vm.setPauseModal(true) }, modifier = Modifier.size(48.dp).testTag("tablet_pause_btn")) {
                        Icon(Icons.Filled.Pause, contentDescription = strings.mainMenu, tint = EisenColors.Ivory)
                    }
                }
            }
        }

        // Top-Left Hero Portraits + Quest Tracker
        Column(
            modifier = Modifier.align(Alignment.TopStart).padding(top = 64.dp).width(248.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            hud.hero?.let { h ->
                Surface(
                    onClick = vm::centerOnHero,
                    shape = RoundedCornerShape(12.dp),
                    color = EisenColors.CardSurface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, EisenColors.BorderBrass),
                    modifier = Modifier.fillMaxWidth().testTag("tablet_hero_card"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(h.name, style = MaterialTheme.typography.titleMedium, color = EisenColors.BrassGold)
                            Text("${strings.heroLevel} ${h.level}", style = MaterialTheme.typography.labelSmall, color = EisenColors.Ivory)
                        }
                        LinearProgressIndicator(
                            progress = { (h.hp / h.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = EisenColors.ForestEmerald,
                            trackColor = EisenColors.DeepNight,
                        )
                        LinearProgressIndicator(
                            progress = { (h.mana / h.maxMana.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(5.dp),
                            color = EisenColors.NordmarkBlue,
                            trackColor = EisenColors.DeepNight,
                        )
                    }
                }
            }

            if (hud.quests.isNotEmpty()) {
                Surface(
                    onClick = { questsExpanded = !questsExpanded },
                    shape = RoundedCornerShape(12.dp),
                    color = EisenColors.SlatePanel.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, EisenColors.BorderSlate),
                    modifier = Modifier.fillMaxWidth().testTag("tablet_quests_panel"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${strings.objectivesTitle} (${hud.quests.count { it.completed }}/${hud.quests.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = EisenColors.BrassGold,
                        )
                        if (questsExpanded) {
                            hud.quests.forEach { q ->
                                val mark = if (q.completed) "[Done]" else "${q.progress}/${q.target}"
                                Text(
                                    text = "$mark ${questTitle(q, strings)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (q.completed) EisenColors.ForestEmerald else EisenColors.Ivory,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top-Center Boss Bar & Attack Alert
        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp).width(340.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            hud.boss?.let { boss ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xCC3B0D0D),
                    border = BorderStroke(1.dp, EisenColors.SchwarzwaldCrimson),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(
                            "${boss.name} ${if (boss.enraged) "- ENRAGED" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFCA5A5),
                        )
                        LinearProgressIndicator(
                            progress = { (boss.hp / boss.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = EisenColors.SchwarzwaldCrimson,
                            trackColor = Color(0xFF1F1212),
                        )
                    }
                }
            }
            hud.baseAlert?.let { alert ->
                Surface(
                    onClick = { vm.jumpCameraToWorld(alert.x, alert.y) },
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xDD7F1D1D),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFFEF08A), modifier = Modifier.size(18.dp))
                        Text(strings.baseAlert, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }

        // Right Quick Action Rail
        Surface(
            modifier = Modifier.align(Alignment.CenterEnd),
            shape = RoundedCornerShape(12.dp),
            color = EisenColors.SlatePanel.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, EisenColors.BorderBrass),
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(onClick = vm::selectTownHall, modifier = Modifier.height(48.dp)) {
                    Text(strings.buildingTownHall, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = vm::selectBarracks, modifier = Modifier.height(48.dp)) {
                    Text(strings.buildingBarracks, style = MaterialTheme.typography.labelSmall)
                }
                if (hud.idleWorkerCount > 0) {
                    Button(
                        onClick = vm::selectNextIdleWorker,
                        colors = ButtonDefaults.buttonColors(containerColor = EisenColors.BrassGold),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("${strings.idleWorkers} (${hud.idleWorkerCount})", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1A1205))
                    }
                }
                OutlinedButton(onClick = vm::callToArms, modifier = Modifier.height(48.dp)) {
                    Text(strings.callToArms, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(onClick = vm::cycleFormationMode, modifier = Modifier.height(48.dp)) {
                    Text(strings.formationLabels[hud.formation] ?: hud.formation.name, style = MaterialTheme.typography.labelSmall)
                }
                if (hud.pactCharges > 0) {
                    Button(
                        onClick = vm::summonPact,
                        colors = ButtonDefaults.buttonColors(containerColor = EisenColors.ArcaneViolet),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("${strings.creepPact} (${hud.pactCharges})", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
                OutlinedButton(onClick = vm::sendTestWave, modifier = Modifier.height(48.dp)) {
                    Text(strings.wave, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Bottom Perimeter Command Dock (Minimap + Contextual Train/Build/Inventory + Spells)
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = EisenColors.SlatePanel.copy(alpha = 0.92f),
            border = BorderStroke(1.5.dp, EisenColors.BorderBrass),
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MinimapCanvas(
                    state = simState,
                    camera = ui.camera,
                    style = style,
                    tuning = ui.tuning,
                    frameTick = ui.frameTick,
                    width = 176.dp,
                    height = 104.dp,
                    onJumpToWorld = vm::jumpCameraToWorld,
                )

                // Center Selection / Subgroups / Contextual Production or Building Placement
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (hud.subgroups.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            hud.subgroups.forEach { sg ->
                                OutlinedButton(
                                    onClick = { vm.selectSubgroupKind(sg.kind) },
                                    modifier = Modifier.height(48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Text("${unitDisplayLabel(sg.kind, hud.playerFaction)} x${sg.count}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            UnitStance.entries.forEach { st ->
                                val active = hud.primarySelectedUnit?.stance == st
                                OutlinedButton(
                                    onClick = { vm.setStance(st) },
                                    modifier = Modifier.height(48.dp),
                                    border = BorderStroke(1.dp, if (active) EisenColors.BrassGold else EisenColors.BorderSlate),
                                ) {
                                    Text(stanceLabel(st, strings), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    // Contextual Production, Forge, Hero Inventory, or Build Strip
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val sb = hud.selectedBuilding
                        when {
                            sb != null -> {
                                if (sb.underConstruction) {
                                    OutlinedButton(onClick = { vm.resumeBuild(sb.id) }, modifier = Modifier.height(48.dp)) {
                                        Text("${strings.resumeBuild} ${(sb.buildProgress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (!sb.isMainBase) {
                                        OutlinedButton(onClick = { vm.cancelBuild(sb.id) }, modifier = Modifier.height(48.dp)) {
                                            Text(strings.cancelBuild, style = MaterialTheme.typography.labelSmall, color = EisenColors.SchwarzwaldCrimson)
                                        }
                                    }
                                } else {
                                    unitTrainOptionsFor(sb.kind, hud.playerFaction).forEach { uk ->
                                        OutlinedButton(onClick = { vm.trainUnit(sb.id, uk) }, modifier = Modifier.height(48.dp)) {
                                            Text("${unitDisplayLabel(uk, hud.playerFaction)} ${unitCostLabel(uk, hud.playerFaction)}", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    if (sb.kind == BuildingKind.TOWNHALL && sb.tier < 3 && sb.tierUpgradeQueue == null) {
                                        OutlinedButton(onClick = { vm.upgradeTownHallTier(sb.id) }, modifier = Modifier.height(48.dp)) {
                                            Text("Upgrade T${sb.tier + 1}", style = MaterialTheme.typography.labelSmall, color = EisenColors.BrassGold)
                                        }
                                    }
                                    if (sb.kind == BuildingKind.FORGE) {
                                        ForgeUpgradeId.entries.forEach { fid ->
                                            val cfg = FORGE_UPGRADES.getValue(fid)
                                            OutlinedButton(onClick = { vm.researchForge(sb.id, fid) }, modifier = Modifier.height(48.dp)) {
                                                Text("${forgeUpgradeLabel(fid, strings)} ${cfg.gold}G", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                    if (sb.kind == BuildingKind.ALTAR && hud.hero?.dead == true) {
                                        OutlinedButton(onClick = { vm.reviveHero(hud.hero.kind) }, modifier = Modifier.height(48.dp)) {
                                            val revLbl = if (hud.playerFaction == PlayableFaction.ALLIANCE) strings.revivePaladin else strings.reviveGrimjaw
                                            Text("$revLbl 100G", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                            hud.nearMerchant -> {
                                MerchantItemId.entries.forEach { id ->
                                    Button(
                                        onClick = { vm.buyMerchant(id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF92400E)),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("${merchantItemLabel(id, strings)} ${MERCHANT_ITEMS.getValue(id)}G", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            hud.nearMercCamp -> {
                                listOf(UnitKind.MERC_HEAVY, UnitKind.MERC_RANGED).forEach { mk ->
                                    Button(
                                        onClick = { vm.hireMerc(mk) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C2D12)),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text("${unitDisplayLabel(mk, hud.playerFaction)} ${MERCENARY_COSTS.getValue(mk).gold}G", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            hud.hasSelectedWorker -> {
                                BuildingKind.entries.forEach { bk ->
                                    OutlinedButton(
                                        onClick = { vm.setPlacementMode(bk) },
                                        modifier = Modifier.height(48.dp),
                                        border = BorderStroke(1.dp, if (hud.placementMode == bk) EisenColors.ForestEmerald else EisenColors.BorderBrass),
                                    ) {
                                        Text("${buildingShortLabel(hud.playerFaction, bk)} (${buildingCostText(bk)})", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            else -> {
                                hud.hero?.inventory?.forEachIndexed { idx, item ->
                                    OutlinedButton(
                                        onClick = { vm.useItem(idx, hud.hero.id) },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text(lootShortTag(item), style = MaterialTheme.typography.labelSmall, color = EisenColors.BrassGold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Right Spells + Tactical Command Matrix
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SpellBtn("Q", hud.hero?.qCooldown ?: 0f, EisenColors.BrassGold, vm::castQ)
                        SpellBtn("R", hud.hero?.wCooldown ?: 0f, EisenColors.WarmAmber, vm::castR)
                        SpellBtn("F", hud.hero?.dCooldown ?: 0f, EisenColors.NordmarkBlue, vm::castF)
                        if (hud.companionHero != null) {
                            SpellBtn("Z", hud.companionHero.qCooldown, EisenColors.ArcaneViolet, vm::castZ)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { vm.setCommandMode(TouchCommandMode.ATTACK_MOVE) },
                            modifier = Modifier.height(48.dp),
                            border = BorderStroke(1.dp, if (ui.commandMode == TouchCommandMode.ATTACK_MOVE) EisenColors.SchwarzwaldCrimson else EisenColors.BorderBrass),
                        ) { Text(strings.atkMove, style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(
                            onClick = { vm.setCommandMode(TouchCommandMode.PATROL) },
                            modifier = Modifier.height(48.dp),
                            border = BorderStroke(1.dp, if (ui.commandMode == TouchCommandMode.PATROL) EisenColors.BrassGold else EisenColors.BorderBrass),
                        ) { Text(strings.patrol, style = MaterialTheme.typography.labelSmall) }
                        OutlinedButton(onClick = vm::leapSquad, modifier = Modifier.height(48.dp)) {
                            Text(strings.leap, style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = vm::stopSelected, modifier = Modifier.height(48.dp)) {
                            Text(strings.stop, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpellBtn(label: String, cd: Float, accent: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.height(48.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (cd > 0f) EisenColors.ElevatedSurface else accent.copy(alpha = 0.25f)),
        border = BorderStroke(1.dp, if (cd > 0f) EisenColors.BorderSlate else accent),
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        Text(
            text = if (cd > 0.2f) "$label ${ceil(cd).toInt()}s" else label,
            style = MaterialTheme.typography.labelLarge,
            color = if (cd > 0f) EisenColors.MutedParchment else EisenColors.Ivory,
        )
    }
}
