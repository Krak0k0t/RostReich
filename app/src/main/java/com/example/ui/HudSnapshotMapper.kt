package com.example.ui

import com.example.game.BattleOutcome
import com.example.game.Building
import com.example.game.BuildingKind
import com.example.game.Faction
import com.example.game.FactionUpgrades
import com.example.game.MapsRegistry
import com.example.game.PlayableFaction
import com.example.game.SimState
import com.example.game.Unit
import com.example.game.UnitKind
import com.example.game.canUseMercCamp
import com.example.game.canUseMerchant
import com.example.game.computeBattleRank
import com.example.game.distSq
import com.example.game.getEnemyFaction
import com.example.game.getFactionTier
import com.example.game.getFoodStatus
import com.example.game.getHero
import com.example.game.getIdlePlayerWorkers
import com.example.game.getSelectedBuilding
import com.example.game.getSelectedUnits
import com.example.game.toFaction
import kotlin.math.roundToInt

fun Unit.toHudSummary(): UnitHudSummary = UnitHudSummary(
    id = id,
    name = name,
    kind = kind,
    hp = hp,
    maxHp = maxHp,
    mana = mana,
    maxMana = maxMana,
    level = level,
    xp = xp,
    xpToNext = xpToNext,
    rank = rank,
    dead = dead,
    koTimer = koTimer,
    qCooldown = qCooldown,
    wCooldown = wCooldown,
    dCooldown = dCooldown,
    leapCooldown = leapCooldown,
    inventory = inventory.toList(),
    stance = stance,
    controlGroup = controlGroup,
    x = x,
    y = y,
)

fun buildHudSnapshot(
    state: SimState,
    placementMode: BuildingKind?,
): HudSnapshot {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    val res = state.resources[pf] ?: return HudSnapshot(placementMode = placementMode)
    val food = getFoodStatus(state, pf)
    val selected = getSelectedUnits(state)
    val selectedBuilding = getSelectedBuilding(state)
    val heroUnit = getHero(state)
    val companionUnit = state.units.find { u ->
        !u.dead && u.koTimer <= 0f && u.faction == pff && u.isHero && u.id != heroUnit?.id
    }
    val groupsMap = linkedMapOf<UnitKind, MutableList<Unit>>()
    for (u in selected) {
        groupsMap.getOrPut(u.kind) { mutableListOf() }.add(u)
    }
    val subgroups = groupsMap.entries.map { (kind, list) ->
        val avgHp = list.sumOf { (it.hp / it.maxHp.coerceAtLeast(1f)).toDouble() }.toFloat() / list.size
        SubgroupInfo(
            kind = kind,
            count = list.size,
            leadId = list[0].id,
            hpRatio = avgHp,
        )
    }

    val exploredCount = state.exploredGrid.count { it.toInt() == 1 }
    val exploredPct = if (state.exploredGrid.isNotEmpty()) {
        ((exploredCount * 100f) / state.exploredGrid.size).roundToInt().coerceIn(0, 100)
    } else 0

    val ef = getEnemyFaction(state).toFaction()
    val bossUnit = state.units.find { !it.dead && it.koTimer <= 0f && it.faction == ef && it.kind == UnitKind.WARBOSS }
        ?: state.units.find { !it.dead && it.koTimer <= 0f && it.faction == Faction.NEUTRAL && it.kind == UnitKind.DRAGON }

    val primaryUnit = selected.firstOrNull()
    val lockedTarget = primaryUnit?.targetUnitId?.let { tid ->
        state.units.find { it.id == tid && !it.dead && it.koTimer <= 0f }?.let { tu ->
            LockedTargetInfo(tu.id, tu.name, tu.hp, tu.maxHp, tu.faction)
        }
    }

    val sbInfo = selectedBuilding?.let { b ->
        SelectedBuildingInfo(
            id = b.id,
            kind = b.kind,
            name = b.name,
            hp = b.hp,
            maxHp = b.maxHp,
            tier = b.tier,
            underConstruction = b.underConstruction,
            buildProgress = b.buildProgress,
            isMainBase = b.isMainBase,
            queue = b.queue.toList(),
            tierUpgradeQueue = b.tierUpgradeQueue?.copy(),
            upgradeQueue = b.upgradeQueue?.copy(),
        )
    }

    val upg = state.upgrades[pf] ?: FactionUpgrades()
    val playerBuildings = state.buildings.filter { it.hp > 0f && !it.underConstruction && it.faction == pf }

    return HudSnapshot(
        simTime = state.simTime,
        mapId = state.mapId,
        playerFaction = pf,
        gameMode = state.gameMode,
        gold = res.gold.roundToInt(),
        lumber = res.lumber.roundToInt(),
        foodUsed = food.used,
        foodCap = food.cap,
        isNight = state.nightMix >= 0.5f,
        nightMix = state.nightMix,
        weather = state.weather,
        formation = state.formation,
        difficulty = state.difficulty,
        shrineProgress = state.shrine.captureProgress,
        shrineOwner = state.shrine.owner,
        pactCharges = state.pactCharges,
        callToArmsCooldown = state.callToArmsCooldown,
        litBraziers = state.braziers.count { it.lit },
        totalBraziers = state.braziers.size,
        watchfireMoraleActive = state.watchfireMoraleActive,
        townHallTier = getFactionTier(state, pf),
        upgrades = FactionUpgrades(upg.armor, upg.weapons, upg.clerics),
        selectedUnitCount = selected.size,
        hasSelectedWorker = selected.any { it.kind == UnitKind.WORKER },
        primarySelectedUnit = primaryUnit?.toHudSummary(),
        subgroups = subgroups,
        selectedBuilding = sbInfo,
        hero = heroUnit?.toHudSummary() ?: state.units.find { it.faction == pff && it.isHero }?.toHudSummary(),
        companionHero = companionUnit?.toHudSummary(),
        revivingHero = state.revivingHero?.copy(),
        quests = state.quests.map { it.copy() },
        nearMerchant = canUseMerchant(state),
        nearMercCamp = canUseMercCamp(state),
        portalChannelProgress = state.portalChannel?.let { 1f - (it.remaining / it.total.coerceAtLeast(0.1f)) },
        hasAltar = playerBuildings.any { it.kind == BuildingKind.ALTAR },
        hasForge = playerBuildings.any { it.kind == BuildingKind.FORGE },
        hasBarracks = playerBuildings.any { it.kind == BuildingKind.BARRACKS },
        hasTownHall = playerBuildings.any { it.kind == BuildingKind.TOWNHALL },
        idleWorkerCount = getIdlePlayerWorkers(state).size,
        exploredPct = exploredPct,
        outcome = state.outcome,
        battleRank = if (state.outcome == BattleOutcome.VICTORY) computeBattleRank(state) else null,
        stats = state.stats.copy(),
        boss = bossUnit?.let { BossInfo(it.name, it.hp, it.maxHp, it.bossEnraged, it.x, it.y) },
        baseAlert = if (state.baseAlertTimer > 0f) AlertInfo(state.baseAlertX, state.baseAlertY, state.baseAlertTimer) else null,
        bossAlert = if (state.bossAlertTimer > 0f) AlertInfo(state.bossAlertX, state.bossAlertY, state.bossAlertTimer) else null,
        lockedTarget = lockedTarget,
        placementMode = placementMode,
    )
}

fun getInitialCameraForMatch(state: SimState): CameraState {
    val mapDef = MapsRegistry.getMapDefinition(state.mapId)
    val base = if (state.playerFaction == PlayableFaction.ALLIANCE) mapDef.allianceBase else mapDef.bloodtuskBase
    val hall = state.buildings.find { it.hp > 0f && it.faction == state.playerFaction && it.kind == BuildingKind.TOWNHALL }
    val hero = getHero(state)
    val cx = hero?.x ?: hall?.x ?: base.townHall.x
    val cy = hero?.y ?: hall?.y ?: base.townHall.y
    return CameraState(x = cx, y = cy, zoom = 0.92f)
}
