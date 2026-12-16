package com.example.game

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

fun setDifficulty(state: SimState, difficulty: Difficulty) {
    state.difficulty = difficulty
}

fun setWeather(state: SimState, weather: WeatherType) {
    state.weather = weather
    state.windStrength = when (weather) {
        WeatherType.WIND -> 1.0f
        WeatherType.RAIN -> 0.65f
        WeatherType.SNOW -> 0.5f
        WeatherType.CLEAR -> 0.25f
    }
}

fun cycleWeather(state: SimState): WeatherType {
    val idx = WEATHER_CYCLE.indexOf(state.weather)
    val next = WEATHER_CYCLE[(idx + 1) % WEATHER_CYCLE.size]
    setWeather(state, next)
    return next
}

fun setFormation(state: SimState, formation: FormationKind) {
    state.formation = formation
}

fun cycleFormation(state: SimState): FormationKind {
    val idx = FORMATION_CYCLE.indexOf(state.formation)
    val next = FORMATION_CYCLE[(idx + 1) % FORMATION_CYCLE.size]
    state.formation = next
    pushEvent(state, SimEventType.SELECT)
    return next
}

fun toggleDayNight(state: SimState) {
    state.targetNightMix = if (state.targetNightMix > 0.5f) 0f else 1f
    state.cycleTimer = 0f
    pushEvent(state, SimEventType.TIME_SHIFT)
}

fun toggleBrazierAt(state: SimState, wx: Float, wy: Float): Brazier? {
    for (b in state.braziers) {
        if (distSq(wx, wy, b.x, b.y) <= 34f * 34f) {
            b.lit = !b.lit
            spawnBurst(state, b.x, b.y - 10f, 8, 60f, if (b.lit) 0xFFE6A12AL else 0xFF64748BL, 3f, 0.4f)
            pushEvent(state, SimEventType.TIME_SHIFT, b.x, b.y)
            return b
        }
    }
    return null
}

fun clearBuildingSelection(state: SimState) {
    for (b in state.buildings) b.selected = false
}

fun selectBuildingAtPoint(state: SimState, wx: Float, wy: Float): Building? {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    var hit: Building? = null
    var bestD2 = Float.POSITIVE_INFINITY
    for (b in state.buildings) {
        if (b.hp <= 0f || b.faction != pf) continue
        val r = b.radius + 16f
        val d2 = kotlin.math.min(distSq(wx, wy, b.x, b.y), distSq(wx, wy, b.x, b.y - b.radius * 0.65f))
        if (d2 <= r * r && d2 < bestD2) {
            bestD2 = d2
            hit = b
        }
    }
    if (hit != null) {
        for (u in state.units) if (u.faction == pff) u.selected = false
        clearBuildingSelection(state)
        hit.selected = true
        pushEvent(state, SimEventType.SELECT, hit.x, hit.y)
    }
    return hit
}

fun selectAtPoint(state: SimState, wx: Float, wy: Float, additive: Boolean): Unit? {
    val pf = state.playerFaction.toFaction()
    var hit: Unit? = null
    var bestDist = Float.POSITIVE_INFINITY
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction != pf) continue
        val r = u.radius + 12f
        val d2 = distSq(wx, wy, u.x, u.y)
        if (d2 <= r * r && d2 < bestDist) {
            bestDist = d2
            hit = u
        }
    }
    if (!additive) {
        for (u in state.units) if (u.faction == pf) u.selected = false
        clearBuildingSelection(state)
    }
    if (hit != null) {
        clearBuildingSelection(state)
        hit.selected = if (additive) !hit.selected else true
        pushEvent(state, SimEventType.SELECT, hit.x, hit.y)
    }
    return hit
}

fun selectByKind(state: SimState, kind: UnitKind): Int {
    val pf = state.playerFaction.toFaction()
    var count = 0
    clearBuildingSelection(state)
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction != pf) continue
        val match = u.kind == kind
        u.selected = match
        if (match) count++
    }
    if (count > 0) pushEvent(state, SimEventType.SELECT)
    return count
}

fun selectInRect(state: SimState, x1: Float, y1: Float, x2: Float, y2: Float, additive: Boolean): Int {
    val pf = state.playerFaction.toFaction()
    val minX = kotlin.math.min(x1, x2)
    val maxX = kotlin.math.max(x1, x2)
    val minY = kotlin.math.min(y1, y2)
    val maxY = kotlin.math.max(y1, y2)
    if (!additive) {
        for (u in state.units) if (u.faction == pf) u.selected = false
    }
    var selectedCount = 0
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction != pf) continue
        if (u.x >= minX - u.radius && u.x <= maxX + u.radius && u.y >= minY - u.radius && u.y <= maxY + u.radius) {
            u.selected = true
            selectedCount++
        } else if (u.selected) {
            selectedCount++
        }
    }
    if (selectedCount > 0) {
        clearBuildingSelection(state)
        pushEvent(state, SimEventType.SELECT)
    }
    return selectedCount
}

fun assignControlGroup(state: SimState, groupNum: Int) {
    val selected = getSelectedUnits(state)
    if (selected.isEmpty()) return
    for (u in state.units) if (u.controlGroup == groupNum) u.controlGroup = null
    for (u in selected) u.controlGroup = groupNum
    pushEvent(state, SimEventType.SELECT)
}

fun recallControlGroup(state: SimState, groupNum: Int): Int {
    val pf = state.playerFaction.toFaction()
    val count = state.units.count { !it.dead && it.koTimer <= 0f && it.faction == pf && it.controlGroup == groupNum }
    if (count == 0) return 0
    clearBuildingSelection(state)
    for (u in state.units) {
        if (u.faction == pf) u.selected = u.controlGroup == groupNum
    }
    pushEvent(state, SimEventType.SELECT)
    return count
}

fun issueMoveOrder(state: SimState, destX: Float, destY: Float) {
    val selected = getSelectedUnits(state)
    if (selected.isEmpty()) {
        val b = getSelectedBuilding(state)
        if (b != null) {
            b.rallyX = clampf(destX, 42f, state.worldWidth - 42f)
            b.rallyY = clampf(destY, 42f, state.worldHeight - 42f)
            spawnPing(state, b.rallyX, b.rallyY, "move")
        }
        return
    }
    var avgX = 0f
    var avgY = 0f
    for (u in selected) {
        avgX += u.x
        avgY += u.y
    }
    avgX /= selected.size
    avgY /= selected.size
    val facing = atan2(destY - avgY, destX - avgX)
    val offsets = computeFormationOffsets(selected, facing, state.formation)
    for (i in selected.indices) {
        val u = selected[i]
        u.order = OrderType.MOVE
        u.workerPhase = WorkerPhase.IDLE
        u.targetUnitId = null
        u.targetBuildingId = null
        u.harvestTargetId = null
        u.buildTargetId = null
        u.targetX = clampf(destX + offsets[i].dx, 42f, state.worldWidth - 42f)
        u.targetY = clampf(destY + offsets[i].dy, 42f, state.worldHeight - 42f)
        u.guardX = u.targetX
        u.guardY = u.targetY
    }
    state.stats.ordersIssued++
    spawnPing(state, destX, destY, "move")
    pushEvent(state, SimEventType.ORDER_MOVE, destX, destY)
}

fun issueAttackMoveOrder(state: SimState, destX: Float, destY: Float) {
    val selected = getSelectedUnits(state)
    if (selected.isEmpty()) return
    var avgX = 0f
    var avgY = 0f
    for (u in selected) {
        avgX += u.x
        avgY += u.y
    }
    avgX /= selected.size
    avgY /= selected.size
    val facing = atan2(destY - avgY, destX - avgX)
    val offsets = computeFormationOffsets(selected, facing, state.formation)
    for (i in selected.indices) {
        val u = selected[i]
        u.order = OrderType.ATTACK_MOVE
        u.workerPhase = WorkerPhase.IDLE
        u.targetUnitId = null
        u.targetBuildingId = null
        u.harvestTargetId = null
        u.buildTargetId = null
        u.targetX = clampf(destX + offsets[i].dx, 42f, state.worldWidth - 42f)
        u.targetY = clampf(destY + offsets[i].dy, 42f, state.worldHeight - 42f)
        u.guardX = u.targetX
        u.guardY = u.targetY
    }
    state.stats.ordersIssued++
    spawnPing(state, destX, destY, "attack")
    pushEvent(state, SimEventType.ORDER_ATTACK, destX, destY)
}

fun issueAttackUnitOrder(state: SimState, targetId: Int) {
    val target = state.units.find { it.id == targetId && !it.dead && it.koTimer <= 0f } ?: return
    val selected = getSelectedUnits(state)
    if (selected.isEmpty()) return
    for (u in selected) {
        u.order = OrderType.ATTACK_UNIT
        u.workerPhase = WorkerPhase.IDLE
        u.targetUnitId = target.id
        u.targetBuildingId = null
        u.targetX = target.x
        u.targetY = target.y
    }
    state.stats.ordersIssued++
    spawnPing(state, target.x, target.y, "attack")
    pushEvent(state, SimEventType.ORDER_ATTACK, target.x, target.y)
}

fun issueAttackBuildingOrder(state: SimState, buildingId: Int) {
    val target = state.buildings.find { it.id == buildingId && it.hp > 0f } ?: return
    val selected = getSelectedUnits(state)
    if (selected.isEmpty()) return
    for (u in selected) {
        u.order = OrderType.ATTACK_BUILDING
        u.workerPhase = WorkerPhase.IDLE
        u.targetUnitId = null
        u.targetBuildingId = target.id
        u.targetX = target.x
        u.targetY = target.y
    }
    state.stats.ordersIssued++
    spawnPing(state, target.x, target.y, "attack")
    pushEvent(state, SimEventType.ORDER_ATTACK, target.x, target.y)
}

fun issuePatrolOrder(state: SimState, destX: Float, destY: Float) {
    val selected = getSelectedUnits(state)
    if (selected.isEmpty()) return
    val avgX = selected.sumOf { it.x.toDouble() }.toFloat() / selected.size
    val avgY = selected.sumOf { it.y.toDouble() }.toFloat() / selected.size
    val facing = atan2(destY - avgY, destX - avgX)
    val offsets = computeFormationOffsets(selected, facing, state.formation)
    selected.forEachIndexed { idx, u ->
        val off = offsets.getOrNull(idx) ?: Offset2D(0f, 0f)
        val bx = clampf(destX + off.dx, 36f, state.worldWidth - 36f)
        val by = clampf(destY + off.dy, 36f, state.worldHeight - 36f)
        u.order = OrderType.PATROL
        u.workerPhase = WorkerPhase.IDLE
        u.targetUnitId = null
        u.targetBuildingId = null
        u.patrolAx = u.x
        u.patrolAy = u.y
        u.patrolBx = bx
        u.patrolBy = by
        u.patrolForward = true
        u.targetX = bx
        u.targetY = by
        u.guardX = bx
        u.guardY = by
    }
    state.stats.ordersIssued++
    spawnPing(state, destX, destY, "attack")
    pushEvent(state, SimEventType.ORDER_ATTACK, destX, destY)
}

fun issueStopOrder(state: SimState) {
    val selected = getSelectedUnits(state)
    if (selected.isEmpty()) return
    for (u in selected) {
        u.order = OrderType.IDLE
        u.workerPhase = WorkerPhase.IDLE
        u.targetUnitId = null
        u.targetBuildingId = null
        u.harvestTargetId = null
        u.buildTargetId = null
        u.repairTargetId = null
        u.targetX = u.x
        u.targetY = u.y
        u.guardX = u.x
        u.guardY = u.y
        u.vx = 0f
        u.vy = 0f
    }
    state.stats.ordersIssued++
    pushEvent(state, SimEventType.SELECT)
}

fun setSelectedUnitsStance(state: SimState, stance: UnitStance): Int {
    val selected = getSelectedUnits(state)
    if (selected.isEmpty()) return 0
    for (u in selected) {
        u.stance = stance
        if (stance == UnitStance.DEFENSIVE) {
            u.guardX = u.x
            u.guardY = u.y
        } else if (stance == UnitStance.NEUTRAL && (u.order == OrderType.IDLE || u.order == OrderType.HOLD)) {
            u.targetUnitId = null
            u.targetBuildingId = null
        }
    }
    val lead = selected[0]
    val label = when (stance) {
        UnitStance.NEUTRAL -> "NEUTRAL"
        UnitStance.DEFENSIVE -> "DEFENSE"
        UnitStance.AGGRESSIVE -> "AGGRESSION"
    }
    val color = when (stance) {
        UnitStance.NEUTRAL -> 0xFFCBD5E1L
        UnitStance.DEFENSIVE -> 0xFF38BDF8L
        UnitStance.AGGRESSIVE -> 0xFFF87171L
    }
    spawnFloat(state, lead.x, lead.y - 28f, label, color)
    pushEvent(state, SimEventType.SELECT, lead.x, lead.y)
    return selected.size
}

fun cycleSelectedUnitsStance(state: SimState): UnitStance? {
    val selected = getSelectedUnits(state)
    if (selected.isEmpty()) return null
    val combatSelected = selected.filter { it.kind != UnitKind.WORKER }
    val pool = combatSelected.ifEmpty { selected }
    val cur = pool[0].stance
    val idx = STANCE_CYCLE.indexOf(cur)
    val next = STANCE_CYCLE[(idx + 1) % STANCE_CYCLE.size]
    setSelectedUnitsStance(state, next)
    return next
}

fun triggerSquadLeap(state: SimState, destX: Float, destY: Float): Boolean {
    val selected = getSelectedUnits(state)
    if (selected.isEmpty()) return false
    var leaped = false
    for (u in selected) {
        if (u.leapCooldown > 0f || u.stunTimer > 0f || u.kind == UnitKind.WORKER) continue
        val dx = destX - u.x
        val dy = destY - u.y
        val dist = hypot(dx, dy)
        val dir = if (dist > 4f) atan2(dy, dx) else u.facing
        val leapDist = kotlin.math.min(135f, kotlin.math.max(78f, if (dist > 4f) dist else 115f))
        u.facing = dir
        u.order = OrderType.ATTACK_MOVE
        u.targetUnitId = null
        u.targetBuildingId = null
        u.targetX = clampf(u.x + cos(dir) * leapDist, 42f, state.worldWidth - 42f)
        u.targetY = clampf(u.y + sin(dir) * leapDist, 42f, state.worldHeight - 42f)
        u.guardX = u.targetX
        u.guardY = u.targetY
        u.leapTimer = 0.24f
        u.leapCooldown = 2.8f
        u.squashX = 0.82f
        u.squashY = 1.24f
        spawnBurst(state, u.x, u.y + 4f, 6, 75f, if (u.isHero) 0xFFE6A12AL else 0xFF93C5FDL, 3f, 0.32f)
        spawnShockwave(state, u.x, u.y, 46f, if (u.isHero) 0xFFE6A12AL else 0xFF60A5FAL, 0.28f)
        leaped = true
    }
    if (leaped) {
        state.stats.ordersIssued++
        spawnPing(state, destX, destY, "spell")
        pushEvent(state, SimEventType.LEAP, destX, destY)
    }
    return leaped
}
