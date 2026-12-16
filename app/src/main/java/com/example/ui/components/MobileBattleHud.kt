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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.SelectAll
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
import com.example.game.BUILDING_COSTS
import com.example.game.BuildingKind
import com.example.game.FORGE_UPGRADES
import com.example.game.ForgeUpgradeId
import com.example.game.MERCENARY_COSTS
import com.example.game.MERCHANT_ITEMS
import com.example.game.MerchantItemId
import com.example.game.PlayableFaction
import com.example.game.UnitKind
import com.example.game.UnitStance
import com.example.i18n.UiStrings
import com.example.ui.ActiveBattleModal
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.TouchCommandMode
import com.example.ui.render.formatClockSeconds
import com.example.ui.theme.EisenColors
import kotlin.math.ceil

@Composable
fun MobileBattleHud(
    ui: AppUiState,
    strings: UiStrings,
    vm: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val hud = ui.battleHud
    val safeInsets = WindowInsets.safeDrawing.asPaddingValues()
    var showBuildDrawer by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(safeInsets)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        // Top Compact Economy + Utility Bar
        Column(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EisenColors.SlatePanel.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, EisenColors.BorderBrass),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ResourcePill("G", "${hud.gold}", Color(0xFFFACC15))
                        ResourcePill("L", "${hud.lumber}", Color(0xFF4ADE80))
                        ResourcePill("F", "${hud.foodUsed}/${hud.foodCap}", EisenColors.NordmarkBlue)
                        ResourcePill("T", formatClockSeconds(hud.simTime), EisenColors.Ivory)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        FilledTonalIconButton(
                            onClick = vm::toggleTimeOfDay,
                            modifier = Modifier.size(48.dp).testTag("mobile_time_button"),
                        ) {
                            Icon(
                                imageVector = if (hud.isNight) Icons.Filled.DarkMode else Icons.Filled.WbSunny,
                                contentDescription = if (hud.isNight) strings.night else strings.day,
                                tint = if (hud.isNight) EisenColors.NordmarkBlue else EisenColors.WarmAmber,
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { vm.openModal(ActiveBattleModal.TACTICAL_MAP) },
                            modifier = Modifier.size(48.dp).testTag("mobile_map_button"),
                        ) {
                            Icon(Icons.Filled.Map, contentDescription = strings.worldMap, tint = EisenColors.BrassGold)
                        }
                        FilledTonalIconButton(
                            onClick = { vm.openModal(ActiveBattleModal.CODEX) },
                            modifier = Modifier.size(48.dp).testTag("mobile_codex_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = strings.codexTitle, tint = EisenColors.Ivory)
                        }
                        FilledTonalIconButton(
                            onClick = { vm.setPauseModal(true) },
                            modifier = Modifier.size(48.dp).testTag("mobile_pause_button"),
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = strings.mainMenu, tint = EisenColors.Ivory)
                        }
                    }
                }
            }

            // Hero status chip, Follow Hero toggle, Alerts & Boss bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                hud.hero?.let { hero ->
                    Surface(
                        onClick = vm::centerOnHero,
                        shape = RoundedCornerShape(10.dp),
                        color = EisenColors.CardSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, EisenColors.BorderBrass),
                        modifier = Modifier.testTag("mobile_hero_chip"),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                            Text(
                                text = "Lv${hero.level} ${hero.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EisenColors.BrassGold,
                            )
                            Text(
                                text = "${hero.hp.toInt()}/${hero.maxHp.toInt()} HP • ${hero.mana.toInt()} MP",
                                style = MaterialTheme.typography.labelSmall,
                                color = EisenColors.Ivory,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalIconButton(
                        onClick = vm::toggleFollowHero,
                        modifier = Modifier.size(48.dp).testTag("mobile_follow_hero_button"),
                    ) {
                        Icon(
                            Icons.Filled.MyLocation,
                            contentDescription = "Follow hero",
                            tint = if (ui.followHero) EisenColors.BrassGold else EisenColors.MutedParchment,
                        )
                    }
                    FilledTonalIconButton(
                        onClick = vm::toggleBoxSelectMode,
                        modifier = Modifier.size(48.dp).testTag("mobile_box_select_button"),
                    ) {
                        Icon(
                            Icons.Filled.SelectAll,
                            contentDescription = "Box select",
                            tint = if (ui.boxSelectMode) EisenColors.ForestEmerald else EisenColors.MutedParchment,
                        )
                    }
                }
            }

            // Boss & Under Attack Alert banner
            hud.boss?.let { boss ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xCC3B0D0D),
                    border = BorderStroke(1.dp, EisenColors.SchwarzwaldCrimson),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(
                            text = "${boss.name} ${if (boss.enraged) "(ENRAGED)" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFCA5A5),
                        )
                        LinearProgressIndicator(
                            progress = { (boss.hp / boss.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(5.dp),
                            color = EisenColors.SchwarzwaldCrimson,
                            trackColor = Color(0xFF1F1212),
                        )
                    }
                }
            }

            hud.baseAlert?.let { alert ->
                Surface(
                    onClick = { vm.jumpCameraToWorld(alert.x, alert.y) },
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xDD7F1D1D),
                    modifier = Modifier.testTag("mobile_base_alert_chip"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFFEF08A), modifier = Modifier.size(16.dp))
                        Text(strings.baseAlert, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }

        // Bottom Controls: Contextual Merchant/Merc/Build/Train strip + Left Joystick + Right Thumb Abilities
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (hud.nearMerchant) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MerchantItemId.entries.forEach { itemId ->
                        Button(
                            onClick = { vm.buyMerchant(itemId) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF92400E)),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(
                                "${merchantItemLabel(itemId, strings)} ${MERCHANT_ITEMS.getValue(itemId)}G",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            if (hud.nearMercCamp) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(UnitKind.MERC_HEAVY, UnitKind.MERC_RANGED).forEach { mk ->
                        val c = MERCENARY_COSTS.getValue(mk)
                        Button(
                            onClick = { vm.hireMerc(mk) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C2D12)),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("${unitDisplayLabel(mk, hud.playerFaction)} ${c.gold}G", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }

            // Contextual Selected Building Train / Upgrade bar
            hud.selectedBuilding?.let { sb ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EisenColors.SlatePanel.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, EisenColors.BorderBrass),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(sb.name, style = MaterialTheme.typography.labelSmall, color = EisenColors.BrassGold)
                        if (sb.underConstruction) {
                            OutlinedButton(onClick = { vm.resumeBuild(sb.id) }, modifier = Modifier.height(48.dp)) {
                                Text(strings.resumeBuild, style = MaterialTheme.typography.labelSmall)
                            }
                            if (!sb.isMainBase) {
                                OutlinedButton(onClick = { vm.cancelBuild(sb.id) }, modifier = Modifier.height(48.dp)) {
                                    Text(strings.cancelBuild, style = MaterialTheme.typography.labelSmall, color = EisenColors.SchwarzwaldCrimson)
                                }
                            }
                        } else {
                            unitTrainOptionsFor(sb.kind, hud.playerFaction).forEach { uk ->
                                OutlinedButton(
                                    onClick = { vm.trainUnit(sb.id, uk) },
                                    modifier = Modifier.height(48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Text("${unitDisplayLabel(uk, hud.playerFaction)} (${unitCostLabel(uk, hud.playerFaction)})", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (sb.kind == BuildingKind.TOWNHALL && sb.tier < 3 && sb.tierUpgradeQueue == null) {
                                OutlinedButton(onClick = { vm.upgradeTownHallTier(sb.id) }, modifier = Modifier.height(48.dp)) {
                                    Text("Tier ${sb.tier + 1}", style = MaterialTheme.typography.labelSmall, color = EisenColors.BrassGold)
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
                                    Text("$revLbl 100G", style = MaterialTheme.typography.labelSmall, color = EisenColors.ForestEmerald)
                                }
                            }
                        }
                    }
                }
            }

            // Optional Build Drawer when Build button toggled
            if (showBuildDrawer || hud.placementMode != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EisenColors.SlatePanel.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, EisenColors.BorderBrass),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BuildingKind.entries.forEach { bk ->
                            val cost = BUILDING_COSTS.getValue(bk)
                            val active = hud.placementMode == bk
                            OutlinedButton(
                                onClick = {
                                    vm.setPlacementMode(bk)
                                    showBuildDrawer = false
                                },
                                modifier = Modifier.height(48.dp),
                                border = BorderStroke(1.dp, if (active) EisenColors.ForestEmerald else EisenColors.BorderBrass),
                            ) {
                                Text("${buildingShortLabel(hud.playerFaction, bk)} (${cost.gold}G/${cost.lumber}L)", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                VirtualPanJoystick(
                    followHero = ui.followHero,
                    onMoveVector = vm::setVirtualJoystick,
                )

                // Right Thumb Cluster: Hero Spells & Tactical Commands
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SpellCircleBtn(
                            label = if (hud.playerFaction == PlayableFaction.ALLIANCE) "Q" else "Q",
                            cooldown = hud.hero?.qCooldown ?: 0f,
                            accent = EisenColors.BrassGold,
                            onClick = vm::castQ,
                            tag = "mobile_spell_q",
                        )
                        SpellCircleBtn(
                            label = "R",
                            cooldown = hud.hero?.wCooldown ?: 0f,
                            accent = EisenColors.WarmAmber,
                            onClick = vm::castR,
                            tag = "mobile_spell_r",
                        )
                        SpellCircleBtn(
                            label = "F",
                            cooldown = hud.hero?.dCooldown ?: 0f,
                            accent = EisenColors.NordmarkBlue,
                            onClick = vm::castF,
                            tag = "mobile_spell_f",
                        )
                        if (hud.companionHero != null) {
                            SpellCircleBtn(
                                label = "Z",
                                cooldown = hud.companionHero.qCooldown,
                                accent = EisenColors.ArcaneViolet,
                                onClick = vm::castZ,
                                tag = "mobile_spell_z",
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { vm.setCommandMode(TouchCommandMode.ATTACK_MOVE) },
                            modifier = Modifier.height(48.dp).testTag("mobile_atk_move_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (ui.commandMode == TouchCommandMode.ATTACK_MOVE) EisenColors.SchwarzwaldCrimson else EisenColors.BorderBrass,
                            ),
                        ) {
                            Text("Atk", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = vm::cycleStance,
                            modifier = Modifier.height(48.dp).testTag("mobile_stance_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Text(
                                hud.primarySelectedUnit?.let { stanceLabel(it.stance, strings) } ?: strings.stanceLabel,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { showBuildDrawer = !showBuildDrawer },
                            modifier = Modifier.size(48.dp).testTag("mobile_build_drawer_button"),
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = strings.buildMenu, tint = EisenColors.BrassGold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpellCircleBtn(
    label: String,
    cooldown: Float,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (cooldown > 0f) EisenColors.SlatePanel else accent.copy(alpha = 0.24f),
        border = BorderStroke(1.5.dp, if (cooldown > 0f) EisenColors.BorderSlate else accent),
        modifier = Modifier.size(48.dp).testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = if (cooldown > 0.2f) "${ceil(cooldown).toInt()}" else label,
                style = MaterialTheme.typography.labelLarge,
                color = if (cooldown > 0f) EisenColors.MutedParchment else EisenColors.Ivory,
            )
        }
    }
}
