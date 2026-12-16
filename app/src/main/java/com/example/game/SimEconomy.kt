package com.example.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

fun issueHarvestMineOrder(state: SimState, mineId: Int): Boolean {
    val mine = state.goldMines.find { it.id == mineId && it.gold > 0 } ?: return false
    val workers = getSelectedUnits(state).filter { it.kind == UnitKind.WORKER }
    if (workers.isEmpty()) return false
    for (w in workers) assignWorkerToMine(w, mine)
    state.stats.ordersIssued++
    spawnPing(state, mine.x, mine.y, "move")
    pushEvent(state, SimEventType.ORDER_MOVE, mine.x, mine.y)
    return true
}

fun issueHarvestTreeOrder(state: SimState, treeId: Int): Boolean {
    val tree = state.trees.find { it.id == treeId && it.lumber > 0 } ?: return false
    val workers = getSelectedUnits(state).filter { it.kind == UnitKind.WORKER }
    if (workers.isEmpty()) return false
    for (w in workers) assignWorkerToTree(w, tree)
    state.stats.ordersIssued++
    spawnPing(state, tree.x, tree.y, "move")
    pushEvent(state, SimEventType.ORDER_MOVE, tree.x, tree.y)
    return true
}

fun issueBuildAssistOrder(state: SimState, buildingId: Int): Boolean {
    val pf = state.playerFaction
    val b = state.buildings.find { it.id == buildingId && it.hp > 0f && it.underConstruction && it.faction == pf } ?: return false
    val workers = getSelectedUnits(state).filter { it.kind == UnitKind.WORKER }
    if (workers.isEmpty()) return false
    for (w in workers) assignWorkerToBuild(w, b)
    state.stats.ordersIssued++
    spawnPing(state, b.x, b.y, "move")
    pushEvent(state, SimEventType.ORDER_MOVE, b.x, b.y)
    return true
}

fun resumeBuildingConstruction(state: SimState, buildingId: Int): Boolean {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    val b = state.buildings.find { it.id == buildingId && it.hp > 0f && it.underConstruction && it.faction == pf } ?: return false
    val selectedWorkers = getSelectedUnits(state).filter { it.kind == UnitKind.WORKER }
    if (selectedWorkers.isNotEmpty()) {
        for (w in selectedWorkers) assignWorkerToBuild(w, b)
    } else {
        val livingWorkers = state.units.filter { !it.dead && it.koTimer <= 0f && it.faction == pff && it.kind == UnitKind.WORKER }
        if (livingWorkers.isEmpty()) return false
        fun pickNearest(candidates: List<Unit>): Unit? {
            var best: Unit? = null
            var bestD2 = Float.POSITIVE_INFINITY
            for (w in candidates) {
                val d2 = distSq(w.x, w.y, b.x, b.y)
                if (d2 < bestD2) {
                    bestD2 = d2
                    best = w
                }
            }
            return best
        }
        val idleWorkers = livingWorkers.filter { it.order == OrderType.IDLE && it.workerPhase == WorkerPhase.IDLE }
        val unassigned = livingWorkers.filter { !(it.order == OrderType.BUILD && it.buildTargetId == b.id) }
        val chosen = pickNearest(idleWorkers) ?: pickNearest(unassigned) ?: pickNearest(livingWorkers) ?: return false
        assignWorkerToBuild(chosen, b)
    }
    state.stats.ordersIssued++
    spawnPing(state, b.x, b.y, "move")
    spawnFloat(state, b.x, b.y - 34f, "RESUME BUILD!", 0xFFFCD34DL)
    pushEvent(state, SimEventType.ORDER_MOVE, b.x, b.y)
    return true
}

fun cancelBuildingConstruction(state: SimState, buildingId: Int): Boolean {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    val idx = state.buildings.indexOfFirst {
        it.id == buildingId && it.hp > 0f && it.underConstruction && it.faction == pf && !it.isMainBase
    }
    if (idx < 0) return false
    val b = state.buildings[idx]
    val cfg = BUILDING_COSTS.getValue(b.kind)
    val refundGold = (cfg.gold * 0.75f).roundToInt()
    val refundLumber = (cfg.lumber * 0.75f).roundToInt()
    val res = state.resources.getValue(pf)
    res.gold += refundGold
    res.lumber += refundLumber
    for (u in state.units) {
        if (u.faction == pff && u.kind == UnitKind.WORKER && u.buildTargetId == b.id) {
            u.order = OrderType.IDLE
            u.workerPhase = WorkerPhase.IDLE
            u.buildTargetId = null
            u.targetX = u.x
            u.targetY = u.y
        }
    }
    state.buildings.removeAt(idx)
    clearBuildingSelection(state)
    spawnBurst(state, b.x, b.y - 8f, 12, 95f, 0xFFF59E0BL, 3f, 0.42f)
    spawnFloat(state, b.x, b.y - 26f, "+${refundGold}G +${refundLumber}L", 0xFFFDE047L)
    pushEvent(state, SimEventType.SELECT, b.x, b.y)
    return true
}

fun issueRepairOrder(state: SimState, buildingId: Int): Boolean {
    val pf = state.playerFaction
    val b = state.buildings.find { it.id == buildingId && it.hp > 0f && it.hp < it.maxHp && it.faction == pf } ?: return false
    val workers = getSelectedUnits(state).filter { it.kind == UnitKind.WORKER }
    if (workers.isEmpty()) return false
    for (w in workers) assignWorkerToRepair(w, b)
    state.stats.ordersIssued++
    spawnPing(state, b.x, b.y, "move")
    pushEvent(state, SimEventType.ORDER_MOVE, b.x, b.y)
    return true
}

fun canPlaceBuilding(state: SimState, kind: BuildingKind, wx: Float, wy: Float): Boolean {
    val cfg = BUILDING_COSTS.getValue(kind)
    if (wx < 75f || wx > state.worldWidth - 75f || wy < 90f || wy > state.worldHeight - 90f) return false
    for (b in state.buildings) {
        if (b.hp <= 0f) continue
        val minDist = b.radius + cfg.radius + (if (kind == BuildingKind.WALL && b.kind == BuildingKind.WALL) 6f else 20f)
        if (distSq(wx, wy, b.x, b.y) < minDist * minDist) return false
    }
    for (m in state.goldMines) {
        val minDist = m.radius + cfg.radius + 26f
        if (distSq(wx, wy, m.x, m.y) < minDist * minDist) return false
    }
    for (r in state.ruins) {
        val minDist = 36f * r.scale + cfg.radius
        if (distSq(wx, wy, r.x, r.y) < minDist * minDist) return false
    }
    return true
}

fun placeBuilding(state: SimState, kind: BuildingKind, wx: Float, wy: Float, tuning: TuningParams? = null): Building? {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    val cost = BUILDING_COSTS.getValue(kind)
    val res = state.resources.getValue(pf)
    if (res.gold < cost.gold || res.lumber < cost.lumber) return null
    if (!canPlaceBuilding(state, kind, wx, wy)) return null
    res.gold -= cost.gold
    res.lumber -= cost.lumber
    val b = makeBuilding(state.nextBuildingId++, pf, kind, wx, wy, underConstruction = true, isMainBase = false)
    state.buildings.add(b)
    val selectedWorkers = getSelectedUnits(state).filter { it.kind == UnitKind.WORKER }
    val assigned = selectedWorkers.ifEmpty {
        state.units.filter { !it.dead && it.koTimer <= 0f && it.faction == pff && it.kind == UnitKind.WORKER }.take(1)
    }
    for (w in assigned) assignWorkerToBuild(w, b)
    if (tuning != null) updateExploredGrid(state, tuning)
    spawnPing(state, wx, wy, "move")
    pushEvent(state, SimEventType.ORDER_MOVE, wx, wy)
    return b
}

fun queueTierUpgrade(state: SimState, buildingId: Int): Boolean {
    val b = state.buildings.find { it.id == buildingId && it.hp > 0f && !it.underConstruction && it.kind == BuildingKind.TOWNHALL } ?: return false
    if (b.tier >= 3 || b.tierUpgradeQueue != null) return false
    val targetTier = b.tier + 1
    val cfg = TOWN_HALL_TIERS[targetTier] ?: return false
    val res = state.resources.getValue(b.faction)
    if (res.gold < cfg.gold || res.lumber < cfg.lumber) return false
    res.gold -= cfg.gold
    res.lumber -= cfg.lumber
    b.tierUpgradeQueue = TierUpgradeQueueItem(targetTier, cfg.researchTime, cfg.researchTime)
    pushEvent(state, SimEventType.SELECT, b.x, b.y)
    return true
}

fun queueUnitTraining(state: SimState, buildingId: Int, unitKind: UnitKind): Boolean {
    val b = state.buildings.find { it.id == buildingId && it.hp > 0f && !it.underConstruction } ?: return false
    val bf = b.faction.toFaction()
    when (b.kind) {
        BuildingKind.TOWNHALL -> {
            if (unitKind == UnitKind.RANGER) {
                if (b.faction != PlayableFaction.ALLIANCE) return false
                val hasRanger = state.units.any { !it.dead && it.faction == Faction.ALLIANCE && it.kind == UnitKind.RANGER } ||
                    state.buildings.any { it.hp > 0f && it.faction == PlayableFaction.ALLIANCE && it.queue.any { q -> q.unitKind == UnitKind.RANGER } }
                if (hasRanger) return false
            } else if (unitKind != UnitKind.WORKER) return false
        }
        BuildingKind.ALTAR -> {
            if (unitKind != UnitKind.ARCHMAGE) return false
            if (getFactionTier(state, b.faction) < 2) return false
            val hasAm = state.units.any { it.faction == bf && it.kind == UnitKind.ARCHMAGE } ||
                state.buildings.any { it.hp > 0f && it.faction == b.faction && it.queue.any { q -> q.unitKind == UnitKind.ARCHMAGE } }
            if (hasAm) return false
        }
        BuildingKind.BARRACKS -> {
            val allowed = if (b.faction == PlayableFaction.ALLIANCE) {
                listOf(UnitKind.FOOTMAN, UnitKind.RIFLEMAN, UnitKind.PRIEST, UnitKind.BALLISTA, UnitKind.KNIGHT, UnitKind.SORCERESS, UnitKind.GRYPHON)
            } else {
                listOf(UnitKind.GRUNT, UnitKind.RAIDER, UnitKind.SHAMAN, UnitKind.BALLISTA, UnitKind.GOLEM)
            }
            if (!allowed.contains(unitKind)) return false
        }
        else -> return false
    }
    if (b.queue.size >= 5) return false
    val factionTier = getFactionTier(state, b.faction)
    if ((unitKind == UnitKind.KNIGHT || unitKind == UnitKind.SORCERESS) && factionTier < 2) return false
    if ((unitKind == UnitKind.GRYPHON || unitKind == UnitKind.GOLEM) && factionTier < 3) return false
    val foodCost = if (b.faction == PlayableFaction.BLOODTUSK && unitKind == UnitKind.GOLEM) 2 else (UNIT_FOOD_COST[unitKind] ?: 1)
    if (foodCost > 0) {
        val food = getFoodStatus(state, b.faction)
        if (food.used + foodCost > food.cap) return false
    }
    val cost = if (b.faction == PlayableFaction.BLOODTUSK && unitKind == UnitKind.GOLEM) UnitCostSpec(175, 65, 6.4f) else UNIT_COSTS.getValue(unitKind)
    val res = state.resources.getValue(b.faction)
    if (res.gold < cost.gold || res.lumber < cost.lumber) return false
    res.gold -= cost.gold
    res.lumber -= cost.lumber
    b.queue.add(ProductionItem(unitKind, cost.trainTime, cost.trainTime))
    pushEvent(state, SimEventType.SELECT, b.x, b.y)
    return true
}

fun reviveHeroAtAltar(state: SimState, kind: UnitKind): Boolean {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    if (state.revivingHero != null) return false
    val altar = state.buildings.find { it.hp > 0f && !it.underConstruction && it.faction == pf && it.kind == BuildingKind.ALTAR } ?: return false
    state.units.find { it.faction == pff && it.kind == kind && (it.dead || it.koTimer > 0f) } ?: return false
    val res = state.resources.getValue(pf)
    if (res.gold < 100f) return false
    res.gold -= 100f
    state.revivingHero = RevivingHeroState(kind, 6.0f, 6.0f)
    pushEvent(state, SimEventType.SELECT, altar.x, altar.y)
    return true
}

fun canUseMerchant(state: SimState): Boolean {
    val pff = state.playerFaction.toFaction()
    val m = state.merchant
    return state.units.any { !it.dead && it.koTimer <= 0f && it.faction == pff && it.isHero && distSq(it.x, it.y, m.x, m.y) <= 215f * 215f }
}

fun buyMerchantItem(state: SimState, itemId: MerchantItemId): Boolean {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    val hero = state.units.find {
        !it.dead && it.koTimer <= 0f && it.faction == pff && it.isHero && distSq(it.x, it.y, state.merchant.x, state.merchant.y) <= 215f * 215f
    } ?: return false
    val cost = MERCHANT_ITEMS.getValue(itemId)
    val res = state.resources.getValue(pf)
    if (res.gold < cost) return false
    state.merchantVisited = true

    if (itemId == MerchantItemId.PORTAL) {
        val hall = findNearestTownHall(state, pf, hero.x, hero.y) ?: return false
        if (state.portalChannel != null) return false
        res.gold -= cost
        state.portalChannel = PortalChannelState(1.5f, 1.5f, hall.x, hall.y + 72f)
        spawnShockwave(state, hero.x, hero.y, 92f, 0xFF38BDF8L, 0.45f)
        spawnFloat(state, hero.x, hero.y - 38f, "BAILIFF RECALL...", 0xFF7DD3FCL)
        pushEvent(state, SimEventType.TOWN_PORTAL, hero.x, hero.y)
        return true
    }
    if (itemId == MerchantItemId.HEAL_SCROLL) {
        res.gold -= cost
        for (u in state.units) {
            if (u.dead || u.koTimer > 0f || u.faction != pff) continue
            if (distSq(hero.x, hero.y, u.x, u.y) <= 240f * 240f) {
                val heal = min(145f, u.maxHp - u.hp)
                u.hp = min(u.maxHp, u.hp + 145f)
                if (heal >= 1f) spawnFloat(state, u.x, u.y - 24f, "+${heal.roundToInt()}", 0xFF4ADE80L)
                spawnBurst(state, u.x, u.y - 8f, 6, 65f, 0xFF4ADE80L, 2.4f, 0.35f)
            }
        }
        spawnShockwave(state, hero.x, hero.y, 180f, 0xFF4ADE80L, 0.42f)
        pushEvent(state, SimEventType.SPELL_LIGHT, hero.x, hero.y)
        return true
    }
    if (hero.inventory.size >= MAX_HERO_INVENTORY) {
        if (itemId == MerchantItemId.POTION_HP && hero.hp < hero.maxHp) {
            res.gold -= cost
            hero.hp = min(hero.maxHp, hero.hp + 160f)
            spawnFloat(state, hero.x, hero.y - 30f, "+160 HP", 0xFF4ADE80L)
            pushEvent(state, SimEventType.LOOT_PICKUP, hero.x, hero.y)
            return true
        }
        if (itemId == MerchantItemId.SPEED_SCROLL) {
            res.gold -= cost
            for (u in state.units) {
                if (u.dead || u.koTimer > 0f || u.faction != pff) continue
                if (distSq(hero.x, hero.y, u.x, u.y) <= 230f * 230f) {
                    u.blessingTimer = max(u.blessingTimer, 7.5f)
                    spawnBurst(state, u.x, u.y - 8f, 6, 75f, 0xFF38BDF8L, 2.4f, 0.34f)
                }
            }
            spawnShockwave(state, hero.x, hero.y, 190f, 0xFF38BDF8L, 0.42f)
            spawnFloat(state, hero.x, hero.y - 34f, "FORCED MARCH!", 0xFF7DD3FCL)
            pushEvent(state, SimEventType.SPELL_LIGHT, hero.x, hero.y)
            return true
        }
        return false
    }
    val loot = when (itemId) {
        MerchantItemId.SPEED_SCROLL -> LootKind.SPEED_SCROLL
        MerchantItemId.BOOTS -> LootKind.BOOTS
        MerchantItemId.POTION_HP -> LootKind.POTION_HP
        else -> return false
    }
    res.gold -= cost
    hero.inventory.add(loot)
    spawnBurst(state, hero.x, hero.y - 10f, 10, 90f, 0xFFFACC15L, 3f, 0.38f)
    pushEvent(state, SimEventType.LOOT_PICKUP, hero.x, hero.y)
    return true
}

fun canUseMercCamp(state: SimState): Boolean {
    val pff = state.playerFaction.toFaction()
    val mc = state.mercCamp
    return state.units.any { !it.dead && it.koTimer <= 0f && it.faction == pff && it.isHero && distSq(it.x, it.y, mc.x, mc.y) <= 215f * 215f }
}

fun hireMercenary(state: SimState, kind: UnitKind, tuning: TuningParams? = null): Unit? {
    if (!canUseMercCamp(state)) return null
    val pf = state.playerFaction
    val cost = MERCENARY_COSTS[kind] ?: return null
    val res = state.resources.getValue(pf)
    if (res.gold < cost.gold) return null
    val food = getFoodStatus(state, pf)
    if (food.used + cost.food > food.cap) return null
    res.gold -= cost.gold
    val offsetIdx = state.mercenariesHired % 6
    val ang = (offsetIdx / 6f) * (PI.toFloat() * 2f)
    val sx = clampf(state.mercCamp.x + cos(ang) * 46f, 48f, state.worldWidth - 48f)
    val sy = clampf(state.mercCamp.y + sin(ang) * 46f + 22f, 48f, state.worldHeight - 48f)
    val merc = makeUnit(state.nextUnitId++, pf.toFaction(), kind, sx, sy, 0f, state)
    merc.selected = true
    state.units.add(merc)
    state.mercenariesHired++
    if (tuning != null) updateExploredGrid(state, tuning)
    spawnBurst(state, sx, sy - 8f, 12, 95f, 0xFFF59E0BL, 3f, 0.38f)
    spawnShockwave(state, sx, sy, 62f, 0xFFF59E0BL, 0.34f)
    spawnFloat(state, sx, sy - 32f, merc.name.uppercase(), 0xFFFDE68AL)
    pushEvent(state, SimEventType.MERC_HIRE, sx, sy)
    return merc
}

fun queueForgeUpgrade(state: SimState, buildingId: Int, upgradeId: ForgeUpgradeId): Boolean {
    val b = state.buildings.find { it.id == buildingId && it.hp > 0f && !it.underConstruction && it.kind == BuildingKind.FORGE } ?: return false
    if (b.upgradeQueue != null) return false
    val upg = state.upgrades.getValue(b.faction)
    val level = when (upgradeId) {
        ForgeUpgradeId.ARMOR -> upg.armor
        ForgeUpgradeId.WEAPONS -> upg.weapons
        ForgeUpgradeId.CLERICS -> upg.clerics
    }
    if (level > 0) return false
    val cfg = FORGE_UPGRADES.getValue(upgradeId)
    val res = state.resources.getValue(b.faction)
    if (res.gold < cfg.gold || res.lumber < cfg.lumber) return false
    res.gold -= cfg.gold
    res.lumber -= cfg.lumber
    b.upgradeQueue = UpgradeQueueItem(upgradeId, cfg.researchTime, cfg.researchTime)
    pushEvent(state, SimEventType.SELECT, b.x, b.y)
    return true
}

fun summonCreepPact(state: SimState, tuning: TuningParams? = null): Unit? {
    if (state.pactCharges <= 0) return null
    val pf = state.playerFaction
    val hero = getHero(state)
    val hall = state.buildings.find { it.hp > 0f && it.faction == pf && it.kind == BuildingKind.TOWNHALL }
    val anchorX = hero?.x ?: hall?.x ?: 320f
    val anchorY = hero?.y ?: hall?.y ?: (state.worldHeight * 0.5f)
    val sx = clampf(anchorX + 46f, 56f, state.worldWidth - 56f)
    val sy = clampf(anchorY + 34f, 56f, state.worldHeight - 56f)
    state.pactCharges--
    val golem = makeUnit(state.nextUnitId++, pf.toFaction(), UnitKind.GOLEM, sx, sy, 0f, state)
    golem.name = "Allied Stone Watchman"
    golem.maxHp = 460f
    golem.hp = 460f
    golem.selected = true
    state.units.add(golem)
    if (tuning != null) updateExploredGrid(state, tuning)
    spawnBurst(state, sx, sy - 8f, 16, 120f, 0xFFC084FCL, 3.8f, 0.5f)
    spawnShockwave(state, sx, sy, 88f, 0xFFC084FCL, 0.42f)
    spawnFloat(state, sx, sy - 36f, "WATCHMAN ACCORD!", 0xFFE9D5FFL)
    pushEvent(state, SimEventType.PACT_SUMMON, sx, sy)
    return golem
}

fun useHeroLootSlot(state: SimState, slotIdx: Int, heroId: Int? = null): Boolean {
    val pff = state.playerFaction.toFaction()
    val hero = if (heroId != null) {
        state.units.find { it.id == heroId && !it.dead && it.koTimer <= 0f && it.faction == pff && it.isHero }
    } else getHero(state)
    if (hero == null || slotIdx < 0 || slotIdx >= hero.inventory.size) return false
    val item = hero.inventory[slotIdx]
    if (item == LootKind.POTION_HP) {
        val heal = min(160f, hero.maxHp - hero.hp)
        hero.hp = min(hero.maxHp, hero.hp + 160f)
        hero.inventory.removeAt(slotIdx)
        spawnBurst(state, hero.x, hero.y - 8f, 12, 95f, 0xFF4ADE80L, 3.2f, 0.42f)
        spawnFloat(state, hero.x, hero.y - 30f, "+${max(160f, heal).roundToInt()} HP", 0xFF4ADE80L)
        pushEvent(state, SimEventType.SPELL_LIGHT, hero.x, hero.y)
        return true
    }
    if (item == LootKind.POTION_MANA) {
        hero.mana = min(hero.maxMana, hero.mana + 90f)
        hero.inventory.removeAt(slotIdx)
        spawnBurst(state, hero.x, hero.y - 8f, 12, 95f, 0xFF38BDF8L, 3.2f, 0.42f)
        spawnFloat(state, hero.x, hero.y - 30f, "+90 MP", 0xFF38BDF8L)
        pushEvent(state, SimEventType.SPELL_LIGHT, hero.x, hero.y)
        return true
    }
    if (item == LootKind.SPEED_SCROLL) {
        hero.inventory.removeAt(slotIdx)
        for (u in state.units) {
            if (u.dead || u.koTimer > 0f || u.faction != pff) continue
            if (distSq(hero.x, hero.y, u.x, u.y) <= 230f * 230f) {
                u.blessingTimer = max(u.blessingTimer, 7.5f)
                spawnBurst(state, u.x, u.y - 8f, 6, 75f, 0xFF38BDF8L, 2.4f, 0.34f)
            }
        }
        spawnShockwave(state, hero.x, hero.y, 190f, 0xFF38BDF8L, 0.42f)
        spawnFloat(state, hero.x, hero.y - 34f, "FORCED MARCH!", 0xFF7DD3FCL)
        pushEvent(state, SimEventType.SPELL_LIGHT, hero.x, hero.y)
        return true
    }
    return false
}

fun transferHeroLootSlot(state: SimState, fromHeroId: Int, slotIdx: Int): Boolean {
    val pff = state.playerFaction.toFaction()
    val fromHero = state.units.find { it.id == fromHeroId && !it.dead && it.koTimer <= 0f && it.faction == pff && it.isHero } ?: return false
    if (slotIdx < 0 || slotIdx >= fromHero.inventory.size) return false
    val companion = state.units.find {
        it.id != fromHeroId && !it.dead && it.koTimer <= 0f && it.faction == pff && it.isHero && it.inventory.size < MAX_HERO_INVENTORY
    } ?: return false
    val item = fromHero.inventory.removeAt(slotIdx)
    if (item == LootKind.CROWN) {
        fromHero.maxHp = max(100f, fromHero.maxHp - 80f)
        fromHero.hp = min(fromHero.hp, fromHero.maxHp)
        companion.maxHp += 80f
        companion.hp += 80f
    }
    companion.inventory.add(item)
    spawnBurst(state, companion.x, companion.y - 10f, 8, 80f, 0xFFFACC15L, 2.8f, 0.35f)
    spawnFloat(state, companion.x, companion.y - 30f, item.name.replace('_', ' '), 0xFFFEF08AL)
    pushEvent(state, SimEventType.LOOT_PICKUP, companion.x, companion.y)
    return true
}

fun dropHeroLootSlot(state: SimState, heroId: Int, slotIdx: Int): Boolean {
    val pff = state.playerFaction.toFaction()
    val hero = state.units.find { it.id == heroId && !it.dead && it.koTimer <= 0f && it.faction == pff && it.isHero } ?: return false
    if (slotIdx < 0 || slotIdx >= hero.inventory.size) return false
    val item = hero.inventory.removeAt(slotIdx)
    if (item == LootKind.CROWN) {
        hero.maxHp = max(100f, hero.maxHp - 80f)
        hero.hp = min(hero.hp, hero.maxHp)
    }
    state.lootDrops.add(
        LootDrop(
            id = state.nextLootId++,
            kind = item,
            x = clampf(hero.x + 38f, 45f, state.worldWidth - 45f),
            y = clampf(hero.y + 18f, 45f, state.worldHeight - 45f),
            pulse = 0f,
            life = 60f,
        )
    )
    pushEvent(state, SimEventType.SELECT, hero.x, hero.y)
    return true
}

fun triggerCallToArms(state: SimState): Int {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    if (state.callToArmsCooldown > 0f) return 0
    val workers = state.units.filter { !it.dead && it.koTimer <= 0f && it.faction == pff && it.kind == UnitKind.WORKER }
    if (workers.isEmpty()) return 0
    state.callToArmsCooldown = 35f
    for (w in workers) {
        if (w.militiaTimer <= 0f) {
            w.maxHp = 185f
            w.hp = min(185f, w.hp + 75f)
        } else {
            w.hp = min(185f, w.hp + 30f)
        }
        w.militiaTimer = 25f
        w.workerPhase = WorkerPhase.IDLE
        w.order = OrderType.IDLE
        w.buildTargetId = null
        w.repairTargetId = null
        spawnBurst(state, w.x, w.y - 8f, 10, 75f, 0xFFFACC15L, 2.8f, 0.36f)
        spawnFloat(state, w.x, w.y - 26f, "MILITIA!", 0xFFFDE047L)
    }
    val hall = state.buildings.find { it.hp > 0f && it.faction == pf && it.kind == BuildingKind.TOWNHALL }
    val fxX = hall?.x ?: workers[0].x
    val fxY = hall?.y ?: workers[0].y
    spawnShockwave(state, fxX, fxY, 150f, 0xFFFACC15L, 0.42f)
    pushEvent(state, SimEventType.MILITIA_HORN, fxX, fxY)
    return workers.size
}
