package com.example.game

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class SightSource(val x: Float, val y: Float, val r: Float)
data class Offset2D(val dx: Float, val dy: Float)
data class FoodStatus(val used: Int, val cap: Int, val upkeepPct: Float, val upkeepTier: Int)

fun getPlayerFaction(state: SimState): PlayableFaction = state.playerFaction
fun getEnemyFaction(state: SimState): PlayableFaction =
    if (state.playerFaction == PlayableFaction.ALLIANCE) PlayableFaction.BLOODTUSK else PlayableFaction.ALLIANCE

fun areFactionsHostile(a: Faction, b: Faction): Boolean = a != b

fun getSightSources(state: SimState, tuning: TuningParams): List<SightSource> {
    val pf = state.playerFaction.toFaction()
    val sources = mutableListOf<SightSource>()
    val unitSight = lerpf(tuning.dayVisionRadius, tuning.nightVisionRadius, state.nightMix)
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction != pf) continue
        val bonus = if (u.isFlying) 95f else if (u.isHero) 36f else 0f
        sources.add(SightSource(u.x, u.y, unitSight + bonus))
    }
    val buildingScale = lerpf(1f, 0.78f, state.nightMix)
    for (b in state.buildings) {
        if (b.hp <= 0f || b.faction != state.playerFaction) continue
        val baseR = when (b.kind) {
            BuildingKind.TOWNHALL -> 285f + (b.tier - 1) * 45f
            BuildingKind.TOWER -> 255f
            BuildingKind.FARM -> 145f
            BuildingKind.WALL -> 105f
            else -> 225f
        }
        sources.add(SightSource(b.x, b.y, baseR * if (b.underConstruction) 0.65f else buildingScale))
    }
    val brazierVisionMult = if (state.watchfireMoraleActive) 1.15f else 1f
    for (b in state.braziers) {
        if (b.lit) sources.add(SightSource(b.x, b.y, tuning.brazierVisionRadius * brazierVisionMult))
    }
    if (state.shrine.owner == pf) {
        sources.add(SightSource(state.shrine.x, state.shrine.y, if (state.nightMix > 0.45f) 245f else 195f))
    } else if (state.shrine.owner == Faction.NEUTRAL) {
        sources.add(SightSource(state.shrine.x, state.shrine.y, 175f))
    }
    return sources
}

fun updateExploredGrid(state: SimState, tuning: TuningParams) {
    if (!state.fogEnabled) {
        state.exploredGrid.fill(1)
        return
    }
    val sources = getSightSources(state, tuning)
    val cols = state.exploredCols
    val rows = state.exploredRows
    val cs = state.exploredCellSize
    val grid = state.exploredGrid
    for (src in sources) {
        val rSq = src.r * src.r
        val minC = max(0, floor((src.x - src.r) / cs).toInt())
        val maxC = min(cols - 1, floor((src.x + src.r) / cs).toInt())
        val minR = max(0, floor((src.y - src.r) / cs).toInt())
        val maxR = min(rows - 1, floor((src.y + src.r) / cs).toInt())
        for (r in minR..maxR) {
            val cy = (r + 0.5f) * cs
            val dy = cy - src.y
            val dySq = dy * dy
            val rowOffset = r * cols
            for (c in minC..maxC) {
                if (grid[rowOffset + c].toInt() == 1) continue
                val cx = (c + 0.5f) * cs
                val dx = cx - src.x
                if (dx * dx + dySq <= rSq) {
                    grid[rowOffset + c] = 1
                }
            }
        }
    }
}

fun isPointExplored(state: SimState, x: Float, y: Float): Boolean {
    if (!state.fogEnabled) return true
    val c = clampf(floor(x / state.exploredCellSize), 0f, (state.exploredCols - 1).toFloat()).toInt()
    val r = clampf(floor(y / state.exploredCellSize), 0f, (state.exploredRows - 1).toFloat()).toInt()
    return state.exploredGrid[r * state.exploredCols + c].toInt() == 1
}

fun isPointVisible(state: SimState, x: Float, y: Float, tuning: TuningParams): Boolean {
    if (!state.fogEnabled) return true
    val sources = getSightSources(state, tuning)
    for (src in sources) {
        if (distSq(x, y, src.x, src.y) <= src.r * src.r) return true
    }
    return false
}

fun isUnitVisibleToPlayer(state: SimState, unit: Unit, tuning: TuningParams): Boolean {
    if (!state.fogEnabled || unit.faction == state.playerFaction.toFaction()) return true
    return isPointVisible(state, unit.x, unit.y, tuning)
}

fun isBuildingVisibleToPlayer(state: SimState, building: Building, tuning: TuningParams): Boolean {
    if (!state.fogEnabled || building.faction == state.playerFaction) return true
    return isPointVisible(state, building.x, building.y, tuning) || isPointExplored(state, building.x, building.y)
}

fun findNearestMine(state: SimState, x: Float, y: Float): GoldMine? {
    var best: GoldMine? = null
    var bestD2 = Float.POSITIVE_INFINITY
    for (m in state.goldMines) {
        if (m.gold <= 0) continue
        val d2 = distSq(x, y, m.x, m.y)
        if (d2 < bestD2) {
            bestD2 = d2
            best = m
        }
    }
    return best
}

fun findNearestTree(state: SimState, x: Float, y: Float): TreeProp? {
    var best: TreeProp? = null
    var bestD2 = Float.POSITIVE_INFINITY
    for (t in state.trees) {
        if (t.lumber <= 0) continue
        val d2 = distSq(x, y, t.x, t.y)
        if (d2 < bestD2) {
            bestD2 = d2
            best = t
        }
    }
    return best
}

fun findNearestTownHall(state: SimState, faction: PlayableFaction, x: Float, y: Float): Building? {
    var best: Building? = null
    var bestD2 = Float.POSITIVE_INFINITY
    for (b in state.buildings) {
        if (b.hp <= 0f || b.underConstruction || b.faction != faction || b.kind != BuildingKind.TOWNHALL) continue
        val d2 = distSq(x, y, b.x, b.y)
        if (d2 < bestD2) {
            bestD2 = d2
            best = b
        }
    }
    if (best == null) {
        for (b in state.buildings) {
            if (b.hp <= 0f || b.underConstruction || b.faction != faction) continue
            val d2 = distSq(x, y, b.x, b.y)
            if (d2 < bestD2) {
                bestD2 = d2
                best = b
            }
        }
    }
    return best
}

fun assignWorkerToMine(worker: Unit, mine: GoldMine) {
    worker.order = OrderType.HARVEST_MINE
    worker.workerPhase = WorkerPhase.TO_MINE
    worker.harvestTargetId = mine.id
    worker.buildTargetId = null
    worker.targetUnitId = null
    worker.targetBuildingId = null
    worker.targetX = mine.x
    worker.targetY = mine.y
}

fun assignWorkerToTree(worker: Unit, tree: TreeProp) {
    worker.order = OrderType.HARVEST_TREE
    worker.workerPhase = WorkerPhase.TO_TREE
    worker.harvestTargetId = tree.id
    worker.buildTargetId = null
    worker.targetUnitId = null
    worker.targetBuildingId = null
    worker.targetX = tree.x
    worker.targetY = tree.y
}

fun assignWorkerToBuild(worker: Unit, building: Building) {
    worker.order = OrderType.BUILD
    worker.workerPhase = WorkerPhase.TO_BUILD
    worker.buildTargetId = building.id
    worker.repairTargetId = null
    worker.harvestTargetId = null
    worker.targetUnitId = null
    worker.targetBuildingId = null
    worker.targetX = building.x
    worker.targetY = building.y
}

fun assignWorkerToRepair(worker: Unit, building: Building) {
    worker.order = OrderType.REPAIR
    worker.workerPhase = WorkerPhase.TO_REPAIR
    worker.repairTargetId = building.id
    worker.buildTargetId = null
    worker.harvestTargetId = null
    worker.targetUnitId = null
    worker.targetBuildingId = null
    worker.targetX = building.x
    worker.targetY = building.y
}

fun isNearLitBrazier(state: SimState, x: Float, y: Float, radius: Float = 155f): Boolean {
    val r2 = radius * radius
    for (b in state.braziers) {
        if (b.lit && distSq(x, y, b.x, b.y) <= r2) return true
    }
    return false
}

fun hasHeroBannerAura(state: SimState, unit: Unit): Boolean {
    if (unit.faction == Faction.NEUTRAL) return false
    for (h in state.units) {
        if (h.dead || h.koTimer > 0f || h.faction != unit.faction || !h.isHero) continue
        if (distSq(unit.x, unit.y, h.x, h.y) <= 175f * 175f) return true
    }
    return false
}

fun isOnHighGround(state: SimState, x: Float, y: Float): Boolean {
    if (distSq(x, y, state.watchtower.first, state.watchtower.second) <= 115f * 115f) return true
    for (r in state.rocks) {
        if (r.isRunestone && distSq(x, y, r.x, r.y) <= 95f * 95f) return true
    }
    return false
}

fun getUnitMoveSpeed(unit: Unit, tuning: TuningParams, state: SimState? = null): Float {
    if (unit.polymorphTimer > 0f) return tuning.unitMoveSpeed * 0.45f
    var base = when (unit.kind) {
        UnitKind.PALADIN -> tuning.heroMoveSpeed
        UnitKind.ARCHMAGE -> tuning.heroMoveSpeed * 0.96f
        UnitKind.RANGER -> tuning.heroMoveSpeed * 1.04f
        UnitKind.KNIGHT -> tuning.heroMoveSpeed * 1.24f
        UnitKind.GRYPHON -> tuning.heroMoveSpeed * 1.2f
        UnitKind.RAIDER, UnitKind.WOLF -> tuning.raiderMoveSpeed * 0.96f
        UnitKind.FOOTMAN -> tuning.unitMoveSpeed * 0.86f
        UnitKind.RIFLEMAN -> tuning.unitMoveSpeed * 1.02f
        UnitKind.PRIEST, UnitKind.SORCERESS -> tuning.unitMoveSpeed * 0.98f
        UnitKind.BALLISTA -> tuning.unitMoveSpeed * 0.68f
        UnitKind.WORKER -> tuning.unitMoveSpeed * (if (unit.militiaTimer > 0f) 1.06f else 0.94f)
        UnitKind.WARBOSS -> if (unit.isHero) tuning.heroMoveSpeed * 0.98f else tuning.unitMoveSpeed * (if (unit.bossEnraged) 0.98f else 0.78f)
        UnitKind.GOLEM -> tuning.unitMoveSpeed * 0.72f
        UnitKind.MERC_HEAVY -> tuning.unitMoveSpeed * 0.96f
        UnitKind.MERC_RANGED -> tuning.unitMoveSpeed * 1.04f
        UnitKind.DRAGON -> tuning.heroMoveSpeed * 1.08f
        else -> tuning.unitMoveSpeed
    }
    if (unit.isHero && unit.inventory.contains(LootKind.BOOTS)) {
        base *= 1.18f
    } else if (state != null && unit.faction != Faction.NEUTRAL && !unit.isHero) {
        val auraBoots = state.units.any { h ->
            !h.dead && h.koTimer <= 0f && h.faction == unit.faction && h.isHero &&
                h.inventory.contains(LootKind.BOOTS) && distSq(unit.x, unit.y, h.x, h.y) <= 175f * 175f
        }
        if (auraBoots) base *= 1.1f
    }
    if (unit.blessingTimer > 0f) base *= 1.2f
    if (unit.bloodlustTimer > 0f) base *= 1.2f
    if (unit.slowTimer > 0f) base *= 0.58f
    if (state != null && state.difficulty == Difficulty.NIGHTMARE && unit.faction == getEnemyFaction(state).toFaction()) {
        base *= 1.12f
    }
    if (state != null && state.weather == WeatherType.SNOW && !unit.isHero && !unit.isFlying && !isNearLitBrazier(state, unit.x, unit.y, 165f)) {
        base *= 0.88f
    }
    return base
}

fun getUnitBaseDamage(unit: Unit, state: SimState, tuning: TuningParams): Float {
    if (unit.polymorphTimer > 0f) return 0f
    if (unit.kind == UnitKind.PRIEST) return 0f
    var dmg = when (unit.kind) {
        UnitKind.PALADIN -> tuning.paladinDamage + (unit.level - 1) * 6f
        UnitKind.ARCHMAGE -> (tuning.riflemanDamage * 1.22f).roundToInt().toFloat() + (unit.level - 1) * 5f
        UnitKind.RANGER -> (tuning.riflemanDamage * 1.35f).roundToInt().toFloat() + (unit.level - 1) * 6f
        UnitKind.KNIGHT -> (tuning.paladinDamage * 1.15f).roundToInt().toFloat()
        UnitKind.GRYPHON -> (tuning.riflemanDamage * 1.55f).roundToInt().toFloat()
        UnitKind.SORCERESS -> (tuning.riflemanDamage * 0.86f).roundToInt().toFloat()
        UnitKind.FOOTMAN -> (tuning.footmanDamage * 0.85f).roundToInt().toFloat()
        UnitKind.RIFLEMAN -> (tuning.riflemanDamage * 1.18f).roundToInt().toFloat()
        UnitKind.BALLISTA -> 38f
        UnitKind.WORKER -> if (unit.militiaTimer > 0f) 22f else 7f
        UnitKind.GRUNT -> tuning.gruntDamage
        UnitKind.RAIDER -> tuning.raiderDamage
        UnitKind.SHAMAN -> tuning.shamanDamage
        UnitKind.WARBOSS -> if (unit.isHero) tuning.paladinDamage + (unit.level - 1) * 6f else (tuning.paladinDamage * (if (unit.bossEnraged) 1.7f else 1.35f)).roundToInt().toFloat()
        UnitKind.WOLF -> 16f
        UnitKind.BOAR -> 18f
        UnitKind.GOLEM -> 28f
        UnitKind.MERC_HEAVY -> 28f
        UnitKind.MERC_RANGED -> 25f
        UnitKind.DRAGON -> 38f
        UnitKind.PRIEST -> 0f
    }
    if (unit.isHero && unit.inventory.contains(LootKind.ORB)) dmg += 10f
    if (unit.isHero && unit.inventory.contains(LootKind.HALBERD)) dmg += 14f
    if (unit.innerFireTimer > 0f) dmg = (dmg * 1.22f).roundToInt().toFloat()
    if (unit.faction == Faction.ALLIANCE && state.nightMix < 0.35f) {
        dmg = (dmg * 1.15f).roundToInt().toFloat()
    } else if (unit.faction == Faction.BLOODTUSK && state.nightMix > 0.65f) {
        dmg = (dmg * 1.15f).roundToInt().toFloat()
    }
    val pf = unit.faction.toPlayableOrNull()
    if (pf != null && (unit.kind == UnitKind.RIFLEMAN || unit.kind == UnitKind.RANGER || unit.kind == UnitKind.BALLISTA ||
            unit.kind == UnitKind.GRYPHON || unit.kind == UnitKind.SHAMAN || unit.kind == UnitKind.MERC_RANGED) &&
        (state.upgrades[pf]?.weapons ?: 0) > 0
    ) {
        dmg = (dmg * 1.22f).roundToInt().toFloat()
    }
    if (unit.rank > 0) dmg = (dmg * (1f + unit.rank * 0.15f)).roundToInt().toFloat()
    if (unit.faction == getEnemyFaction(state).toFaction()) {
        if (state.difficulty == Difficulty.STORY) dmg = (dmg * 0.72f).roundToInt().toFloat()
        else if (state.difficulty == Difficulty.NIGHTMARE) dmg = (dmg * 1.28f).roundToInt().toFloat()
    }
    return dmg
}

fun getFactionTier(state: SimState, faction: PlayableFaction): Int {
    var maxTier = 1
    for (b in state.buildings) {
        if (b.hp > 0f && !b.underConstruction && b.faction == faction && b.kind == BuildingKind.TOWNHALL) {
            if (b.tier > maxTier) maxTier = b.tier
        }
    }
    return maxTier
}

fun getFoodStatus(state: SimState, faction: PlayableFaction): FoodStatus {
    var cap = 0
    for (b in state.buildings) {
        if (b.hp <= 0f || b.underConstruction || b.faction != faction) continue
        if (b.kind == BuildingKind.TOWNHALL) cap += 14 + (b.tier - 1) * 2
        else if (b.kind == BuildingKind.FARM) cap += 6
    }
    cap = min(46, cap)
    var used = 0
    val f = faction.toFaction()
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction != f) continue
        val fc = if (u.faction == Faction.BLOODTUSK && u.kind == UnitKind.GOLEM) 2 else (UNIT_FOOD_COST[u.kind] ?: 1)
        used += fc
    }
    for (b in state.buildings) {
        if (b.hp <= 0f || b.faction != faction) continue
        for (q in b.queue) {
            val fc = if (b.faction == PlayableFaction.BLOODTUSK && q.unitKind == UnitKind.GOLEM) 2 else (UNIT_FOOD_COST[q.unitKind] ?: 1)
            used += fc
        }
    }
    val upkeepTier = if (used >= 26) 2 else if (used >= 18) 1 else 0
    val upkeepPct = if (upkeepTier == 2) 0.55f else if (upkeepTier == 1) 0.75f else 1f
    return FoodStatus(used, cap, upkeepPct, upkeepTier)
}

fun getHero(state: SimState): Unit? {
    val pf = state.playerFaction.toFaction()
    return state.units.find {
        !it.dead && it.koTimer <= 0f && it.faction == pf &&
            (it.kind == UnitKind.PALADIN || (it.kind == UnitKind.WARBOSS && it.isHero))
    } ?: state.units.find { !it.dead && it.koTimer <= 0f && it.faction == pf && it.isHero }
}

fun getSelectedUnits(state: SimState): List<Unit> {
    val pf = state.playerFaction.toFaction()
    return state.units.filter { !it.dead && it.koTimer <= 0f && it.selected && it.faction == pf }
}

fun getSelectedBuilding(state: SimState): Building? {
    return state.buildings.find { it.hp > 0f && it.selected && it.faction == state.playerFaction }
}

fun getIdlePlayerWorkers(state: SimState): List<Unit> {
    val pf = state.playerFaction.toFaction()
    return state.units.filter {
        !it.dead && it.koTimer <= 0f && it.faction == pf && it.kind == UnitKind.WORKER &&
            it.workerPhase == WorkerPhase.IDLE && it.order == OrderType.IDLE
    }
}

private fun getFormationRoleRank(kind: UnitKind): Int = when (kind) {
    UnitKind.PALADIN, UnitKind.WARBOSS, UnitKind.FOOTMAN, UnitKind.KNIGHT,
    UnitKind.GRUNT, UnitKind.RAIDER, UnitKind.GOLEM, UnitKind.MERC_HEAVY -> 0
    UnitKind.WORKER -> 1
    else -> 2
}

fun computeFormationOffsets(units: List<Unit>, facing: Float, formation: FormationKind = FormationKind.LINE): List<Offset2D> {
    if (units.size <= 1) return listOf(Offset2D(0f, 0f))
    val buckets = Array(3) { mutableListOf<Unit>() }
    for (u in units) buckets[getFormationRoleRank(u.kind)].add(u)
    val cosA = cos(facing)
    val sinA = sin(facing)
    val result = mutableMapOf<Int, Offset2D>()

    if (formation == FormationKind.WEDGE) {
        val front = buckets[0]
        for (i in front.indices) {
            val tier = ceil(i / 2.0).toInt()
            val sideSign = if (i == 0) 0 else if (i % 2 == 1) -1 else 1
            val fwd = 44f - tier * 26f
            val side = sideSign * tier * 34f
            result[front[i].id] = Offset2D(cosA * fwd - sinA * side, sinA * fwd + cosA * side)
        }
        val backList = buckets[1] + buckets[2]
        for (i in backList.indices) {
            val col = i % 3
            val subRow = i / 3
            val fwd = -26f - subRow * 36f
            val rowCount = min(3, backList.size - subRow * 3)
            val side = (col - (rowCount - 1) * 0.5f) * 40f
            result[backList[i].id] = Offset2D(cosA * fwd - sinA * side, sinA * fwd + cosA * side)
        }
        return units.map { result[it.id] ?: Offset2D(0f, 0f) }
    }

    val activeRanks = buckets.filter { it.isNotEmpty() }
    val rankStep = if (formation == FormationKind.SPREAD) 66f else 46f
    val colStep = if (formation == FormationKind.SPREAD) 64f else 38f
    for (rIdx in activeRanks.indices) {
        val group = activeRanks[rIdx]
        val localForward = ((activeRanks.size - 1) * 0.5f - rIdx) * rankStep
        val cols = min(5, group.size)
        for (i in group.indices) {
            val col = i % cols
            val subRow = i / cols
            val rowCols = if (subRow == (group.size - 1) / cols) group.size - subRow * cols else cols
            val fwd = localForward - subRow * (if (formation == FormationKind.SPREAD) 52f else 36f)
            val side = (col - (rowCols - 1) * 0.5f) * colStep
            result[group[i].id] = Offset2D(cosA * fwd - sinA * side, sinA * fwd + cosA * side)
        }
    }
    return units.map { result[it.id] ?: Offset2D(0f, 0f) }
}

fun findEnemyAtPoint(state: SimState, wx: Float, wy: Float, tuning: TuningParams): Unit? {
    val pf = state.playerFaction.toFaction()
    var best: Unit? = null
    var bestDist = Float.POSITIVE_INFINITY
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction == pf) continue
        if (!isUnitVisibleToPlayer(state, u, tuning)) continue
        val r = u.radius + 16f
        val d2 = distSq(wx, wy, u.x, u.y)
        if (d2 <= r * r && d2 < bestDist) {
            bestDist = d2
            best = u
        }
    }
    return best
}

fun findBuildingAtPoint(state: SimState, wx: Float, wy: Float, factionFilter: PlayableFaction? = null): Building? {
    var best: Building? = null
    var bestD2 = Float.POSITIVE_INFINITY
    for (b in state.buildings) {
        if (b.hp <= 0f) continue
        if (factionFilter != null && b.faction != factionFilter) continue
        val r = b.radius + 16f
        val d2 = min(distSq(wx, wy, b.x, b.y), distSq(wx, wy, b.x, b.y - b.radius * 0.65f))
        if (d2 <= r * r && d2 < bestD2) {
            bestD2 = d2
            best = b
        }
    }
    return best
}

fun findMineAtPoint(state: SimState, wx: Float, wy: Float): GoldMine? {
    for (m in state.goldMines) {
        if (m.gold <= 0) continue
        val r = m.radius + 12f
        if (distSq(wx, wy, m.x, m.y) <= r * r) return m
    }
    return null
}

fun findTreeAtPoint(state: SimState, wx: Float, wy: Float): TreeProp? {
    var best: TreeProp? = null
    var bestD2 = Float.POSITIVE_INFINITY
    for (t in state.trees) {
        if (t.lumber <= 0) continue
        val r = 34f * t.scale
        val minD2 = min(distSq(wx, wy, t.x, t.y - 18f * t.scale), distSq(wx, wy, t.x, t.y))
        if (minD2 <= r * r && minD2 < bestD2) {
            bestD2 = minD2
            best = t
        }
    }
    return best
}
