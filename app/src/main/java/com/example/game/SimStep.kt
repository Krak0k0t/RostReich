package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

private fun findNearestEnemy(state: SimState, unit: Unit, maxRadius: Float, tuning: TuningParams): Unit? {
    val pf = state.playerFaction.toFaction()
    var best: Unit? = null
    var bestDistSq = maxRadius * maxRadius
    for (other in state.units) {
        if (other.dead || other.koTimer > 0f || !areFactionsHostile(unit.faction, other.faction)) continue
        if (unit.faction == Faction.NEUTRAL && distSq(other.x, other.y, unit.homeX, unit.homeY) > 195f * 195f) continue
        if (unit.faction == pf && !isUnitVisibleToPlayer(state, other, tuning)) continue
        val d2 = distSq(unit.x, unit.y, other.x, other.y)
        if (other.stealthed && d2 > 78f * 78f) continue
        if (d2 <= bestDistSq) {
            bestDistSq = d2
            best = other
        }
    }
    return best
}

private fun findNearestEnemyBuilding(state: SimState, unit: Unit, maxRadius: Float): Building? {
    if (unit.faction == Faction.NEUTRAL) return null
    var best: Building? = null
    var bestDistSq = maxRadius * maxRadius
    for (b in state.buildings) {
        if (b.hp <= 0f || b.faction.toFaction() == unit.faction) continue
        val d2 = distSq(unit.x, unit.y, b.x, b.y)
        if (d2 <= bestDistSq) {
            bestDistSq = d2
            best = b
        }
    }
    return best
}

private fun findLowestHpFriendly(state: SimState, cleric: Unit, maxRadius: Float): Unit? {
    var best: Unit? = null
    var bestRatio = 0.98f
    val maxR2 = maxRadius * maxRadius
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction != cleric.faction || u.hp >= u.maxHp) continue
        if (distSq(cleric.x, cleric.y, u.x, u.y) > maxR2) continue
        val ratio = u.hp / u.maxHp
        if (ratio < bestRatio) {
            bestRatio = ratio
            best = u
        }
    }
    return best
}

private fun isRangedUnitKind(kind: UnitKind): Boolean = kind in setOf(
    UnitKind.RIFLEMAN, UnitKind.SHAMAN, UnitKind.RANGER, UnitKind.BALLISTA,
    UnitKind.SORCERESS, UnitKind.ARCHMAGE, UnitKind.GRYPHON, UnitKind.MERC_RANGED, UnitKind.DRAGON,
)

private fun projectileColorFor(u: Unit): Long = when (u.kind) {
    UnitKind.DRAGON -> 0xFFFB923CL
    UnitKind.RANGER, UnitKind.GRYPHON, UnitKind.ARCHMAGE -> 0xFF38BDF8L
    UnitKind.SORCERESS -> 0xFFC084FCL
    UnitKind.BALLISTA, UnitKind.MERC_RANGED -> 0xFFF59E0BL
    else -> if (u.faction == Faction.ALLIANCE) 0xFFE6A12AL else 0xFF38BDF8L
}

fun stepSim(state: SimState, dt: Float, tuning: TuningParams = DEFAULT_TUNING) {
    val pfPlayable = state.playerFaction
    val pf = pfPlayable.toFaction()
    val efPlayable = getEnemyFaction(state)
    val ef = efPlayable.toFaction()
    val clampedDt = min(dt, 0.05f)
    state.simTime += clampedDt
    state.cameraTrauma = max(0f, state.cameraTrauma - clampedDt * 1.9f)
    val kickDecay = max(0f, 1f - clampedDt * 12f)
    if (state.shakeKickX != 0f) state.shakeKickX = if (abs(state.shakeKickX) < 0.005f) 0f else state.shakeKickX * kickDecay
    if (state.shakeKickY != 0f) state.shakeKickY = if (abs(state.shakeKickY) < 0.005f) 0f else state.shakeKickY * kickDecay
    if (state.baseAlertTimer > 0f) state.baseAlertTimer = max(0f, state.baseAlertTimer - clampedDt)
    if (state.baseAlertCooldown > 0f) state.baseAlertCooldown = max(0f, state.baseAlertCooldown - clampedDt)
    if (state.bossAlertTimer > 0f) state.bossAlertTimer = max(0f, state.bossAlertTimer - clampedDt)
    if (state.bossAlertCooldown > 0f) state.bossAlertCooldown = max(0f, state.bossAlertCooldown - clampedDt)
    if (state.callToArmsCooldown > 0f) state.callToArmsCooldown = max(0f, state.callToArmsCooldown - clampedDt)
    if (state.skirmishTimer > 0f) state.skirmishTimer = max(0f, state.skirmishTimer - clampedDt)

    if (state.lightningFlashTimer > 0f) state.lightningFlashTimer = max(0f, state.lightningFlashTimer - clampedDt)
    if (state.weather == WeatherType.RAIN) {
        state.lightningTimer -= clampedDt
        if (state.lightningTimer <= 0f) {
            state.lightningTimer = 7.5f + (((state.simTime * 10f).toInt() + state.nextUnitId) % 5) * 1.3f
            state.lightningFlashTimer = 0.28f
            state.cameraTrauma = min(1f, state.cameraTrauma + 0.09f)
            pushEvent(state, SimEventType.THUNDER)
        }
    }

    state.brazierFuelTimer -= clampedDt
    if (state.brazierFuelTimer <= 0f) {
        state.brazierFuelTimer = 25f
        val litCount = state.braziers.count { it.lit }
        val res = state.resources.getValue(pfPlayable)
        if (litCount > 0 && res.lumber >= litCount) res.lumber -= litCount
    }

    if (state.autoCycle) {
        state.cycleTimer += clampedDt
        if (state.cycleTimer >= 35f) {
            state.cycleTimer = 0f
            state.targetNightMix = if (state.targetNightMix > 0.5f) 0f else 1f
            pushEvent(state, SimEventType.TIME_SHIFT)
        }
    }
    val mixDelta = state.targetNightMix - state.nightMix
    if (abs(mixDelta) > 0.001f) {
        val step = clampedDt * 2.2f
        state.nightMix = if (abs(mixDelta) <= step) state.targetNightMix else state.nightMix + sign(mixDelta) * step
    }

    for (t in state.trees) if (t.shakeTimer > 0f) t.shakeTimer = max(0f, t.shakeTimer - clampedDt)

    // Shrine capture & regen
    state.shrine.pulse = (state.shrine.pulse + clampedDt * 1.8f) % (PI.toFloat() * 2f)
    var allNear = 0
    var btNear = 0
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction == Faction.NEUTRAL) continue
        if (distSq(u.x, u.y, state.shrine.x, state.shrine.y) <= 115f * 115f) {
            if (u.faction == Faction.ALLIANCE) allNear++ else btNear++
        }
    }
    if (allNear > 0 && btNear == 0) {
        state.shrine.captureProgress = min(1f, state.shrine.captureProgress + clampedDt * 0.55f)
        if (state.shrine.captureProgress >= 1f && state.shrine.owner != Faction.ALLIANCE) {
            state.shrine.owner = Faction.ALLIANCE
            spawnShockwave(state, state.shrine.x, state.shrine.y, 96f, 0xFFFCD34DL, 0.45f)
            if (pf == Faction.ALLIANCE) spawnFloat(state, state.shrine.x, state.shrine.y - 44f, "SHRINE CAPTURED!", 0xFFFCD34DL)
            pushEvent(state, SimEventType.TIME_SHIFT, state.shrine.x, state.shrine.y)
        }
    } else if (btNear > 0 && allNear == 0) {
        state.shrine.captureProgress = max(-1f, state.shrine.captureProgress - clampedDt * 0.55f)
        if (state.shrine.captureProgress <= -1f && state.shrine.owner != Faction.BLOODTUSK) {
            state.shrine.owner = Faction.BLOODTUSK
            spawnShockwave(state, state.shrine.x, state.shrine.y, 96f, 0xFFF87171L, 0.45f)
            if (pf == Faction.BLOODTUSK) spawnFloat(state, state.shrine.x, state.shrine.y - 44f, "SHRINE CAPTURED!", 0xFFF87171L)
            pushEvent(state, SimEventType.TIME_SHIFT, state.shrine.x, state.shrine.y)
        }
    }
    if (state.shrine.owner != Faction.NEUTRAL && state.nightMix < 0.5f) {
        for (u in state.units) {
            if (u.dead || u.koTimer > 0f || u.faction != state.shrine.owner) continue
            if (distSq(u.x, u.y, state.shrine.x, state.shrine.y) <= 165f * 165f) {
                if (u.hp < u.maxHp) u.hp = min(u.maxHp, u.hp + 5.5f * clampedDt)
                if (u.isHero && u.mana < u.maxMana) u.mana = min(u.maxMana, u.mana + 2.5f * clampedDt)
            }
        }
    }

    state.manaFountain.pulse = (state.manaFountain.pulse + clampedDt * 2f) % (PI.toFloat() * 2f)
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction == Faction.NEUTRAL) continue
        if (distSq(u.x, u.y, state.manaFountain.x, state.manaFountain.y) <= 175f * 175f) {
            if (u.hp < u.maxHp) u.hp = min(u.maxHp, u.hp + 3.0f * clampedDt)
            if (u.maxMana > 0f && u.mana < u.maxMana) u.mana = min(u.maxMana, u.mana + 8.0f * clampedDt)
        }
    }

    state.watchfireMoraleActive = state.braziers.count { it.lit } >= 2

    if (state.unlockedLoreIds.size < 7) {
        val discoverR2 = 96f * 96f
        val runePoints = mutableListOf<Triple<String, Float, Float>>()
        var idx = 1
        for (r in state.rocks) {
            if (idx > 3) break
            if (r.isRunestone) runePoints.add(Triple("chronicle_${idx++}", r.x, r.y))
        }
        runePoints.add(Triple("chronicle_4", state.shrine.x, state.shrine.y))
        runePoints.add(Triple("chronicle_5", state.manaFountain.x, state.manaFountain.y))
        state.braziers.find { it.id.startsWith("frontier-beacon-") }?.let {
            runePoints.add(Triple("chronicle_6", it.x, it.y))
        }
        runePoints.add(Triple("chronicle_7", state.dragonLair.x, state.dragonLair.y))
        for ((id, rx, ry) in runePoints) {
            if (state.unlockedLoreIds.contains(id)) continue
            if (state.units.any { !it.dead && it.koTimer <= 0f && it.faction == pf && distSq(it.x, it.y, rx, ry) <= discoverR2 }) {
                state.unlockedLoreIds.add(id)
                state.discoveredRunes = state.unlockedLoreIds.size
                state.resources.getValue(pfPlayable).gold += 25f
                awardHeroXp(state, rx, ry, 30)
                spawnShockwave(state, rx, ry, 82f, 0xFF38BDF8L, 0.42f)
                spawnFloat(state, rx, ry - 36f, "CHRONICLE +25G", 0xFF38BDF8L)
                pushEvent(state, SimEventType.QUEST_COMPLETE, rx, ry)
            }
        }
    }

    // FX pools
    for (p in state.particles) if (p.active) {
        p.life -= clampedDt
        if (p.life <= 0f) p.active = false else {
            p.x += p.vx * clampedDt
            p.y += p.vy * clampedDt
            p.vx *= 0.92f
            p.vy *= 0.92f
        }
    }
    for (f in state.floatingNumbers) if (f.active) {
        f.life -= clampedDt
        if (f.life <= 0f) f.active = false else f.y -= 26f * clampedDt
    }
    for (p in state.pings) if (p.active) {
        p.life -= clampedDt
        if (p.life <= 0f) p.active = false
    }
    for (t in state.trails) if (t.active) {
        t.life -= clampedDt
        if (t.life <= 0f) t.active = false
    }
    for (sw in state.shockwaves) if (sw.active) {
        sw.life -= clampedDt
        if (sw.life <= 0f) sw.active = false else {
            val prog = 1f - sw.life / sw.maxLife
            sw.radius = 10f + (sw.maxRadius - 10f) * (1f - (1f - prog) * (1f - prog))
        }
    }
    for (fp in state.footprints) if (fp.active) {
        fp.life -= clampedDt
        if (fp.life <= 0f) fp.active = false
    }

    if (state.hitstopTimer > 0f) {
        state.hitstopTimer = max(0f, state.hitstopTimer - clampedDt)
        return
    }
    state.merchant.pulse = (state.merchant.pulse + clampedDt * 2.1f) % (PI.toFloat() * 2f)

    state.portalChannel?.let { pc ->
        pc.remaining -= clampedDt
        if (pc.remaining <= 0f) {
            val tx = pc.targetX
            val ty = pc.targetY
            state.portalChannel = null
            val anchor = state.units.find {
                !it.dead && it.koTimer <= 0f && it.faction == pf && it.isHero && distSq(it.x, it.y, state.merchant.x, state.merchant.y) <= 320f * 320f
            } ?: getHero(state)
            if (anchor != null) {
                val hx = anchor.x
                val hy = anchor.y
                var idx = 0
                for (u in state.units) {
                    if (u.dead || u.koTimer > 0f || u.faction != pf) continue
                    if (distSq(u.x, u.y, hx, hy) <= 275f * 275f) {
                        val ang = ((idx++ * 0.72) % (PI * 2)).toFloat()
                        val ring = 20f + (idx / 6) * 26f
                        u.x = clampf(tx + cos(ang) * ring, 48f, state.worldWidth - 48f)
                        u.y = clampf(ty + sin(ang) * ring, 48f, state.worldHeight - 48f)
                        u.targetX = u.x
                        u.targetY = u.y
                        u.order = OrderType.IDLE
                        spawnBurst(state, u.x, u.y - 8f, 8, 95f, 0xFF38BDF8L, 2.8f, 0.38f)
                    }
                }
                spawnShockwave(state, tx, ty, 130f, 0xFF38BDF8L, 0.48f)
                spawnFloat(state, tx, ty - 44f, "TELEPORTED!", 0xFF7DD3FCL)
                pushEvent(state, SimEventType.TOWN_PORTAL, tx, ty)
            }
        }
    }

    state.revivingHero?.let { rh ->
        rh.remaining -= clampedDt
        if (rh.remaining <= 0f) {
            val kind = rh.kind
            state.revivingHero = null
            val altar = state.buildings.find { it.hp > 0f && !it.underConstruction && it.faction == pfPlayable && it.kind == BuildingKind.ALTAR }
            val deadHero = state.units.find { it.faction == pf && it.kind == kind && (it.dead || it.koTimer > 0f) }
            if (altar != null && deadHero != null) {
                deadHero.dead = false
                deadHero.koTimer = 0f
                deadHero.hp = deadHero.maxHp
                deadHero.mana = deadHero.maxMana
                deadHero.x = clampf(altar.x + (if (pfPlayable == PlayableFaction.ALLIANCE) 48f else -48f), 48f, state.worldWidth - 48f)
                deadHero.y = clampf(altar.y + 40f, 48f, state.worldHeight - 48f)
                deadHero.targetX = deadHero.x
                deadHero.targetY = deadHero.y
                deadHero.order = OrderType.IDLE
                deadHero.selected = true
                spawnBurst(state, deadHero.x, deadHero.y - 10f, 20, 140f, 0xFFFACC15L, 3.6f, 0.5f)
                spawnShockwave(state, deadHero.x, deadHero.y, 96f, 0xFFFDE047L, 0.42f)
                spawnFloat(state, deadHero.x, deadHero.y - 42f, "HERO REVIVED!", 0xFFFEF08AL)
                pushEvent(state, SimEventType.HERO_REVIVE, deadHero.x, deadHero.y)
            }
        }
    }

    for (bi in state.blizzards.lastIndex downTo 0) {
        val bz = state.blizzards[bi]
        bz.remaining -= clampedDt
        bz.tickTimer -= clampedDt
        if (bz.tickTimer <= 0f) {
            bz.tickTimer = 0.6f
            val r2 = bz.radius * bz.radius
            for (u in state.units) {
                if (u.dead || u.koTimer > 0f || !areFactionsHostile(bz.faction, u.faction)) continue
                if (distSq(bz.x, bz.y, u.x, u.y) <= r2) {
                    u.slowTimer = max(u.slowTimer, 2.0f)
                    applyDamage(state, null, u, 26f, tuning, 0xFF7DD3FCL, bz.faction)
                }
            }
            spawnBurst(state, bz.x, bz.y - 16f, 12, 110f, 0xFF7DD3FCL, 3.2f, 0.45f)
        }
        if (bz.remaining <= 0f) state.blizzards.removeAt(bi)
    }

    for (hi in state.healingTotems.lastIndex downTo 0) {
        val ht = state.healingTotems[hi]
        ht.remaining -= clampedDt
        ht.tickTimer -= clampedDt
        if (ht.tickTimer <= 0f) {
            ht.tickTimer = 0.75f
            val r2 = ht.radius * ht.radius
            var healedAny = false
            for (u in state.units) {
                if (u.dead || u.koTimer > 0f || u.faction != ht.faction) continue
                if (distSq(ht.x, ht.y, u.x, u.y) <= r2) {
                    val healAmt = min(24f, u.maxHp - u.hp)
                    u.hp = min(u.maxHp, u.hp + 24f)
                    if (healAmt >= 1f) {
                        healedAny = true
                        spawnFloat(state, u.x, u.y - 24f, "+${healAmt.roundToInt()}", 0xFF4ADE80L)
                        spawnBurst(state, u.x, u.y - 8f, 4, 55f, 0xFF4ADE80L, 2.2f, 0.32f)
                    }
                }
            }
            if (healedAny) pushEvent(state, SimEventType.TOTEM_HEAL, ht.x, ht.y)
            spawnBurst(state, ht.x, ht.y - 12f, 8, 80f, 0xFF6EE7B7L, 2.6f, 0.42f)
        }
        if (ht.remaining <= 0f) state.healingTotems.removeAt(hi)
    }

    // Buildings
    for (b in state.buildings) {
        if (b.hp <= 0f) continue
        if (b.hitFlashTimer > 0f) b.hitFlashTimer = max(0f, b.hitFlashTimer - clampedDt)
        if (b.underConstruction) continue

        b.tierUpgradeQueue?.let { tq ->
            tq.remaining -= clampedDt
            if (tq.remaining <= 0f) {
                val targetTier = tq.targetTier
                b.tierUpgradeQueue = null
                b.tier = targetTier
                TOWN_HALL_TIERS[targetTier]?.let { cfg ->
                    b.maxHp += cfg.hpBonus
                    b.hp = min(b.maxHp, b.hp + cfg.hpBonus)
                }
                b.name = if (b.faction == PlayableFaction.ALLIANCE) {
                    if (targetTier == 2) "Nordmark Keep" else "Nordmark Citadel"
                } else {
                    if (targetTier == 2) "Schwarzwald Keep" else "Schwarzwald Citadel"
                }
                spawnShockwave(state, b.x, b.y, 115f, 0xFFFACC15L, 0.48f)
                spawnFloat(state, b.x, b.y - 52f, "TIER $targetTier COMPLETE!", 0xFFFDE047L)
                pushEvent(state, SimEventType.TIER_UP, b.x, b.y)
            }
        }

        b.upgradeQueue?.let { uq ->
            uq.remaining -= clampedDt
            if (uq.remaining <= 0f) {
                val upgId = uq.id
                b.upgradeQueue = null
                val upg = state.upgrades.getValue(b.faction)
                when (upgId) {
                    ForgeUpgradeId.ARMOR -> upg.armor = 1
                    ForgeUpgradeId.WEAPONS -> upg.weapons = 1
                    ForgeUpgradeId.CLERICS -> upg.clerics = 1
                }
                val bf = b.faction.toFaction()
                for (u in state.units) {
                    if (u.dead || u.faction != bf) continue
                    if (upgId == ForgeUpgradeId.ARMOR && (u.kind == UnitKind.PALADIN || u.kind == UnitKind.FOOTMAN || u.kind == UnitKind.KNIGHT || u.kind == UnitKind.GRUNT)) {
                        u.maxHp += 65f
                        u.hp = min(u.maxHp, u.hp + 65f)
                    } else if (upgId == ForgeUpgradeId.WEAPONS && (u.kind == UnitKind.RIFLEMAN || u.kind == UnitKind.RANGER || u.kind == UnitKind.BALLISTA || u.kind == UnitKind.GRYPHON)) {
                        u.range += 28f
                    }
                }
                spawnShockwave(state, b.x, b.y, 92f, 0xFFFACC15L, 0.42f)
                spawnFloat(state, b.x, b.y - 44f, "${upgId.name} READY!", 0xFFFDE047L)
                pushEvent(state, SimEventType.UPGRADE_DONE, b.x, b.y)
            }
        }

        if (b.queue.isNotEmpty()) {
            val item = b.queue[0]
            item.remaining -= clampedDt
            if (item.remaining <= 0f) {
                b.queue.removeAt(0)
                val dirAng = atan2(b.rallyY - b.y, b.rallyX - b.x)
                val sx = clampf(b.x + cos(dirAng) * (b.radius + 22f), 45f, state.worldWidth - 45f)
                val sy = clampf(b.y + sin(dirAng) * (b.radius + 22f), 45f, state.worldHeight - 45f)
                val u = makeUnit(state.nextUnitId++, b.faction.toFaction(), item.unitKind, sx, sy, dirAng, state)
                if (b.faction == pfPlayable && item.unitKind == UnitKind.ARCHMAGE && state.gameMode == GameMode.CAMPAIGN) {
                    state.heroCarryover?.archmage?.let { applySavedHeroSnapshot(u, it) }
                }
                state.units.add(u)
                if (u.kind == UnitKind.WORKER) {
                    val mine = findNearestMine(state, b.rallyX, b.rallyY)
                    val tree = findNearestTree(state, b.rallyX, b.rallyY)
                    when {
                        mine != null && distSq(b.rallyX, b.rallyY, mine.x, mine.y) < 110f * 110f -> assignWorkerToMine(u, mine)
                        tree != null && distSq(b.rallyX, b.rallyY, tree.x, tree.y) < 110f * 110f -> assignWorkerToTree(u, tree)
                        b.faction == efPlayable && tree != null -> assignWorkerToTree(u, tree)
                        else -> {
                            u.order = OrderType.MOVE
                            u.targetX = b.rallyX
                            u.targetY = b.rallyY
                        }
                    }
                } else {
                    u.order = OrderType.ATTACK_MOVE
                    u.targetX = b.rallyX
                    u.targetY = b.rallyY
                }
                spawnBurst(state, sx, sy, 8, 70f, if (b.faction == PlayableFaction.ALLIANCE) 0xFF93C5FDL else 0xFFF87171L, 3f, 0.35f)
            }
        }

        if (b.kind == BuildingKind.TOWER) {
            b.attackTimer = max(0f, b.attackTimer - clampedDt)
            if (b.attackTimer <= 0f) {
                val rangeBonus = if ((state.upgrades[b.faction]?.weapons ?: 0) > 0) 28f else 0f
                val towerRange = 265f + rangeBonus
                var bestTarget: Unit? = null
                var bestD2 = towerRange * towerRange
                val bf = b.faction.toFaction()
                for (u in state.units) {
                    if (u.dead || u.koTimer > 0f || !areFactionsHostile(bf, u.faction)) continue
                    if (u.faction == Faction.NEUTRAL && distSq(b.x, b.y, u.x, u.y) > 210f * 210f) continue
                    val d2 = distSq(b.x, b.y, u.x, u.y)
                    if (d2 <= bestD2) {
                        bestD2 = d2
                        bestTarget = u
                    }
                }
                if (bestTarget != null) {
                    b.attackTimer = if (getFactionTier(state, b.faction) >= 3) 0.92f else 1.15f
                    val towerDmg = if ((state.upgrades[b.faction]?.weapons ?: 0) > 0) 30f else 24f
                    spawnProjectile(state, bf, b.x, b.y - 36f, bestTarget, null, towerDmg, if (b.faction == PlayableFaction.ALLIANCE) 0xFFFBBF24L else 0xFFF87171L)
                    pushEvent(state, SimEventType.RANGED_SHOT, b.x, b.y)
                }
            }
        }
    }

    // Projectiles
    for (i in state.projectiles.indices) {
        val p = state.projectiles[i]
        if (!p.active) continue
        p.life -= clampedDt
        if (p.life <= 0f) { p.active = false; continue }
        spawnTrail(state, p.x, p.y, 4.2f, p.color, 0.18f)
        val targetUnit = if (p.targetUnitId > 0) state.units.find { it.id == p.targetUnitId && !it.dead && it.koTimer <= 0f } else null
        val targetBld = if (targetUnit == null && p.targetBuildingId > 0) state.buildings.find { it.id == p.targetBuildingId && it.hp > 0f } else null
        val windDriftY = if (state.weather == WeatherType.WIND) sin(state.simTime * 3.5f + i) * 28f else 0f
        if (targetUnit != null) {
            val ang = atan2(targetUnit.y - p.y, targetUnit.x - p.x)
            p.vx = cos(ang) * 560f
            p.vy = sin(ang) * 560f + windDriftY
            p.x += p.vx * clampedDt
            p.y += p.vy * clampedDt
            if (distSq(p.x, p.y, targetUnit.x, targetUnit.y) <= (targetUnit.radius + 8f) * (targetUnit.radius + 8f)) {
                p.active = false
                applyDamage(state, null, targetUnit, p.damage, tuning, null, p.faction)
                if (p.slowSec > 0f && !targetUnit.dead && targetUnit.koTimer <= 0f) targetUnit.slowTimer = max(targetUnit.slowTimer, p.slowSec)
                if (p.splashRadius > 0f) {
                    val sr2 = p.splashRadius * p.splashRadius
                    spawnShockwave(state, targetUnit.x, targetUnit.y, p.splashRadius, p.color, 0.28f)
                    for (other in state.units) {
                        if (other.id == targetUnit.id || other.dead || other.koTimer > 0f || !areFactionsHostile(p.faction, other.faction)) continue
                        if (distSq(targetUnit.x, targetUnit.y, other.x, other.y) <= sr2) {
                            applyDamage(state, null, other, (p.damage * 0.48f).roundToInt().toFloat(), tuning, 0xFFFDE68AL, p.faction)
                        }
                    }
                }
            }
        } else if (targetBld != null) {
            val ang = atan2(targetBld.y - p.y, targetBld.x - p.x)
            p.vx = cos(ang) * 560f
            p.vy = sin(ang) * 560f
            p.x += p.vx * clampedDt
            p.y += p.vy * clampedDt
            if (distSq(p.x, p.y, targetBld.x, targetBld.y) <= (targetBld.radius + 10f) * (targetBld.radius + 10f)) {
                p.active = false
                applyDamageToBuilding(state, p.faction, targetBld, (p.damage * p.buildingMult).roundToInt().toFloat(), tuning)
            }
        } else {
            p.x += p.vx * clampedDt
            p.y += p.vy * clampedDt
        }
    }

    // Loot auto-pickup
    for (li in state.lootDrops.lastIndex downTo 0) {
        val drop = state.lootDrops[li]
        drop.pulse = (drop.pulse + clampedDt * 3.5f) % (PI.toFloat() * 2f)
        drop.life -= clampedDt
        if (drop.life <= 0f) { state.lootDrops.removeAt(li); continue }
        val picker = state.units.find {
            !it.dead && it.koTimer <= 0f && it.faction == pf && it.isHero &&
                it.inventory.size < MAX_HERO_INVENTORY && distSq(it.x, it.y, drop.x, drop.y) <= 34f * 34f
        }
        if (picker != null) {
            picker.inventory.add(drop.kind)
            if (drop.kind == LootKind.CROWN) {
                picker.maxHp += 80f
                picker.hp += 80f
            }
            state.lootDrops.removeAt(li)
            spawnBurst(state, picker.x, picker.y - 12f, 12, 95f, 0xFFFACC15L, 3f, 0.38f)
            spawnFloat(state, picker.x, picker.y - 34f, drop.kind.name.replace('_', ' '), 0xFFFEF08AL)
            pushEvent(state, SimEventType.LOOT_PICKUP, picker.x, picker.y)
        }
    }

    // Units
    val sepR = tuning.separationRadius
    val sepRSq = sepR * sepR
    val directInput = state.directHeroInput
    val directUnitSet: Set<Int>? = directInput?.let { di ->
        di.unitIds?.takeIf { it.isNotEmpty() }?.toSet() ?: getHero(state)?.let { setOf(it.id) }
    }

    for (i in state.units.indices) {
        val u = state.units[i]
        if (u.dead) continue
        if (u.koTimer > 0f) {
            u.koTimer -= clampedDt
            if (u.koTimer <= 0f) { u.koTimer = 0f; u.dead = true }
            continue
        }

        if (u.hitFlashTimer > 0f) u.hitFlashTimer = max(0f, u.hitFlashTimer - clampedDt)
        if (u.swingAnimTimer > 0f) u.swingAnimTimer = max(0f, u.swingAnimTimer - clampedDt)
        if (u.whirlwindTimer > 0f) u.whirlwindTimer = max(0f, u.whirlwindTimer - clampedDt)
        if (u.flankShockTimer > 0f) u.flankShockTimer = max(0f, u.flankShockTimer - clampedDt)
        if (u.qCooldown > 0f) u.qCooldown = max(0f, u.qCooldown - clampedDt)
        if (u.wCooldown > 0f) u.wCooldown = max(0f, u.wCooldown - clampedDt)
        if (u.dCooldown > 0f) u.dCooldown = max(0f, u.dCooldown - clampedDt)
        if (u.leapCooldown > 0f) u.leapCooldown = max(0f, u.leapCooldown - clampedDt)
        if (u.invulnTimer > 0f) u.invulnTimer = max(0f, u.invulnTimer - clampedDt)
        if (u.blessingTimer > 0f) u.blessingTimer = max(0f, u.blessingTimer - clampedDt)
        if (u.slowTimer > 0f) u.slowTimer = max(0f, u.slowTimer - clampedDt)
        if (u.bloodlustTimer > 0f) u.bloodlustTimer = max(0f, u.bloodlustTimer - clampedDt)
        if (u.polymorphTimer > 0f) u.polymorphTimer = max(0f, u.polymorphTimer - clampedDt)
        if (u.innerFireTimer > 0f) u.innerFireTimer = max(0f, u.innerFireTimer - clampedDt)
        if (u.militiaTimer > 0f) {
            u.militiaTimer = max(0f, u.militiaTimer - clampedDt)
            if (u.militiaTimer <= 0f && u.kind == UnitKind.WORKER) {
                u.maxHp = 110f
                u.hp = min(u.hp, u.maxHp)
            }
        }

        if (u.faction != pf && (u.kind == UnitKind.WARBOSS || u.kind == UnitKind.DRAGON || u.kind == UnitKind.PALADIN) && isUnitVisibleToPlayer(state, u, tuning)) {
            if (!state.spottedBossIds.contains(u.id)) {
                state.spottedBossIds.add(u.id)
                state.bossAlertX = u.x
                state.bossAlertY = u.y
                state.bossAlertTimer = 6.5f
                if (state.bossAlertCooldown <= 0f) {
                    state.bossAlertCooldown = 14f
                    spawnPing(state, u.x, u.y, "attack")
                    pushEvent(state, SimEventType.BOSS_SPOTTED, u.x, u.y)
                }
            }
        }

        val squashRate = min(1f, clampedDt * 12f)
        u.squashX = lerpf(u.squashX, 1f, squashRate)
        u.squashY = lerpf(u.squashY, 1f, squashRate)

        if ((u.isHero || u.kind == UnitKind.PRIEST || u.kind == UnitKind.SORCERESS || u.kind == UnitKind.SHAMAN) && u.mana < u.maxMana) {
            val hasBrilliance = u.faction != Faction.NEUTRAL && state.units.any { am ->
                !am.dead && am.koTimer <= 0f && am.faction == u.faction && am.kind == UnitKind.ARCHMAGE && distSq(u.x, u.y, am.x, am.y) <= 250f * 250f
            }
            val manaRate = (if (state.difficulty == Difficulty.STORY) 5.2f else 3.2f) + (if (hasBrilliance) 2.8f else 0f)
            u.mana = min(u.maxMana, u.mana + manaRate * clampedDt)
        }

        u.stealthed = u.faction == pf && state.nightMix >= 0.55f &&
            (u.kind == UnitKind.RANGER || u.kind == UnitKind.RIFLEMAN) &&
            (u.order == OrderType.IDLE || u.order == OrderType.HOLD) &&
            u.swingAnimTimer <= 0f && hypot(u.vx, u.vy) < 12f

        if (state.difficulty == Difficulty.STORY && u.faction == pf && u.hp < u.maxHp) {
            u.hp = min(u.maxHp, u.hp + 2.4f * clampedDt)
        }
        if (u.faction == pf && u.hp < u.maxHp && (state.weather == WeatherType.SNOW || state.nightMix > 0.5f) && isNearLitBrazier(state, u.x, u.y, 155f)) {
            u.hp = min(u.maxHp, u.hp + 3.2f * clampedDt)
        }

        if (u.polymorphTimer > 0f) {
            val ang = ((state.simTime * 1.4f + u.id * 2.1f) % (PI.toFloat() * 2f))
            val spd = getUnitMoveSpeed(u, tuning, state)
            u.vx = lerpf(u.vx, cos(ang) * spd, 0.2f)
            u.vy = lerpf(u.vy, sin(ang) * spd, 0.2f)
            u.facing = atan2(u.vy, u.vx)
            u.x = clampf(u.x + u.vx * clampedDt, 36f, state.worldWidth - 36f)
            u.y = clampf(u.y + u.vy * clampedDt, 36f, state.worldHeight - 36f)
            continue
        }
        if (u.stunTimer > 0f) {
            u.stunTimer = max(0f, u.stunTimer - clampedDt)
            u.vx *= 0.85f
            u.vy *= 0.85f
            u.x = clampf(u.x + u.vx * clampedDt, 36f, state.worldWidth - 36f)
            u.y = clampf(u.y + u.vy * clampedDt, 36f, state.worldHeight - 36f)
            continue
        }
        if (u.leapTimer > 0f) {
            u.leapTimer = max(0f, u.leapTimer - clampedDt)
            val dx = u.targetX - u.x
            val dy = u.targetY - u.y
            val dist = hypot(dx, dy)
            val leapSpd = getUnitMoveSpeed(u, tuning, state) * 2.85f
            if (dist > 6f) {
                u.vx = (dx / dist) * leapSpd
                u.vy = (dy / dist) * leapSpd
            }
            u.x = clampf(u.x + u.vx * clampedDt, 36f, state.worldWidth - 36f)
            u.y = clampf(u.y + u.vy * clampedDt, 36f, state.worldHeight - 36f)
            spawnTrail(state, u.x, u.y - 10f, if (u.isHero) 7.5f else 5.5f, if (u.isHero) 0xFFE6A12AL else 0xFF60A5FAL, 0.24f)
            if (u.leapTimer <= 0f) {
                u.squashX = 1.28f
                u.squashY = 0.74f
                spawnBurst(state, u.x, u.y + 2f, 6, 70f, if (u.isHero) 0xFFE6A12AL else 0xFFCBD5E1L, 2.6f, 0.26f)
            }
            continue
        }
        if (u.kind == UnitKind.WARBOSS && !u.isHero && u.bossWindupTimer > 0f) {
            u.bossWindupTimer = max(0f, u.bossWindupTimer - clampedDt)
            u.vx *= 0.6f
            u.vy *= 0.6f
            if (u.bossWindupTimer <= 0f) {
                val cleaveR = 108f
                val cleaveDmg = if (state.difficulty == Difficulty.STORY) 42f else if (state.difficulty == Difficulty.NIGHTMARE) 84f else 62f
                for (victim in state.units) {
                    if (victim.dead || victim.koTimer > 0f || !areFactionsHostile(u.faction, victim.faction)) continue
                    if (distSq(victim.x, victim.y, u.bossTargetX, u.bossTargetY) <= cleaveR * cleaveR) {
                        applyDamage(state, u, victim, cleaveDmg, tuning, 0xFFFB7185L)
                        val ang = atan2(victim.y - u.y, victim.x - u.x)
                        victim.vx += cos(ang) * 165f
                        victim.vy += sin(ang) * 165f
                    }
                }
                state.hitstopTimer = max(state.hitstopTimer, 0.065f)
                state.cameraTrauma = min(1f, state.cameraTrauma + 0.42f)
                spawnBurst(state, u.bossTargetX, u.bossTargetY, 22, 170f, 0xFFEF4444L, 4.4f, 0.48f)
                spawnShockwave(state, u.bossTargetX, u.bossTargetY, cleaveR + 12f, 0xFFF87171L, 0.42f)
                pushEvent(state, SimEventType.BOSS_SLAM, u.bossTargetX, u.bossTargetY)
            }
            continue
        }

        var wantMoveX = 0f
        var wantMoveY = 0f
        var wantsToMove = false
        val moveSpeed = getUnitMoveSpeed(u, tuning, state)

        if (u.kind == UnitKind.WORKER && (u.order == OrderType.HARVEST_MINE || u.order == OrderType.HARVEST_TREE || u.order == OrderType.BUILD || u.order == OrderType.REPAIR)) {
            when {
                u.order == OrderType.REPAIR -> {
                    val b = state.buildings.find { it.id == u.repairTargetId && it.hp > 0f && it.hp < it.maxHp }
                    if (b == null) {
                        u.order = OrderType.IDLE; u.workerPhase = WorkerPhase.IDLE; u.repairTargetId = null
                    } else {
                        val dx = b.x - u.x; val dy = b.y - u.y; val dist = hypot(dx, dy)
                        if (dist > b.radius + 24f) {
                            u.workerPhase = WorkerPhase.TO_REPAIR
                            wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true
                            u.facing = atan2(dy, dx)
                        } else {
                            u.workerPhase = WorkerPhase.REPAIRING; u.facing = atan2(dy, dx)
                            val wf = u.faction.toPlayableOrNull() ?: PlayableFaction.ALLIANCE
                            val wRes = state.resources.getValue(wf)
                            val hasGold = wRes.gold >= 1f
                            val prevHp = floor(b.hp / 10f).toInt()
                            b.hp = min(b.maxHp, b.hp + (if (hasGold) 24f else 12f) * clampedDt)
                            val nextHp = floor(b.hp / 10f).toInt()
                            if (hasGold && nextHp > prevHp) wRes.gold = max(0f, wRes.gold - 1f)
                            u.harvestTimer -= clampedDt
                            if (u.harvestTimer <= 0f) {
                                u.harvestTimer = 0.45f; u.swingAnimTimer = 0.2f
                                spawnBurst(state, b.x, b.y - 10f, 3, 40f, 0xFF60A5FAL, 2.2f, 0.25f)
                            }
                            if (b.hp >= b.maxHp) {
                                b.hp = b.maxHp; u.order = OrderType.IDLE; u.workerPhase = WorkerPhase.IDLE; u.repairTargetId = null
                                spawnFloat(state, b.x, b.y - 36f, "REPAIRED!", 0xFF60A5FAL)
                            }
                        }
                    }
                }
                u.order == OrderType.BUILD -> {
                    val b = state.buildings.find { it.id == u.buildTargetId && it.hp > 0f && it.underConstruction }
                    if (b == null) {
                        u.order = OrderType.IDLE; u.workerPhase = WorkerPhase.IDLE; u.buildTargetId = null
                    } else {
                        val dx = b.x - u.x; val dy = b.y - u.y; val dist = hypot(dx, dy)
                        if (dist > b.radius + 22f) {
                            u.workerPhase = WorkerPhase.TO_BUILD
                            wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true
                            u.facing = atan2(dy, dx)
                        } else {
                            u.workerPhase = WorkerPhase.BUILDING; u.facing = atan2(dy, dx)
                            u.harvestTimer -= clampedDt
                            val bTime = BUILDING_COSTS.getValue(b.kind).buildTime
                            b.buildProgress = min(1f, b.buildProgress + clampedDt / bTime)
                            b.hp = min(b.maxHp, (b.maxHp * (0.25f + 0.75f * b.buildProgress)).roundToInt().toFloat())
                            if (u.harvestTimer <= 0f) {
                                u.harvestTimer = 0.45f; u.swingAnimTimer = 0.2f
                                spawnBurst(state, b.x, b.y - 10f, 3, 45f, 0xFFFBBF24L, 2.2f, 0.25f)
                            }
                            if (b.buildProgress >= 1f) {
                                b.underConstruction = false; b.hp = b.maxHp
                                u.order = OrderType.IDLE; u.workerPhase = WorkerPhase.IDLE; u.buildTargetId = null
                                spawnShockwave(state, b.x, b.y, 85f, 0xFF34D399L, 0.36f)
                                pushEvent(state, SimEventType.BUILD_DONE, b.x, b.y)
                            }
                        }
                    }
                }
                u.workerPhase == WorkerPhase.RETURNING -> {
                    val wf = u.faction.toPlayableOrNull()
                    val dropoff = wf?.let { findNearestTownHall(state, it, u.x, u.y) }
                    if (dropoff == null || wf == null) {
                        u.order = OrderType.IDLE; u.workerPhase = WorkerPhase.IDLE
                    } else {
                        val dx = dropoff.x - u.x; val dy = dropoff.y - u.y; val dist = hypot(dx, dy)
                        if (dist > dropoff.radius + 24f) {
                            wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true
                            u.facing = atan2(dy, dx)
                        } else {
                            val wRes = state.resources.getValue(wf)
                            if (u.carryKind == "gold") {
                                val food = getFoodStatus(state, wf)
                                val goldEarned = max(1, (u.carryAmount * food.upkeepPct).roundToInt())
                                wRes.gold += goldEarned
                                if (u.faction == pf) {
                                    state.stats.goldGathered += goldEarned
                                    val txt = if (food.upkeepTier > 0) "+$goldEarned (${(food.upkeepPct * 100f).roundToInt()}%)" else "+$goldEarned"
                                    spawnFloat(state, dropoff.x, dropoff.y - 36f, txt, 0xFFFACC15L)
                                }
                            } else if (u.carryKind == "lumber") {
                                wRes.lumber += u.carryAmount
                                if (u.faction == pf) {
                                    state.stats.lumberGathered += u.carryAmount
                                    spawnFloat(state, dropoff.x, dropoff.y - 36f, "+${u.carryAmount}", 0xFF4ADE80L)
                                }
                            }
                            u.carryKind = null; u.carryAmount = 0
                            u.workerPhase = if (u.order == OrderType.HARVEST_MINE) WorkerPhase.TO_MINE else WorkerPhase.TO_TREE
                        }
                    }
                }
                u.order == OrderType.HARVEST_MINE -> {
                    val mine = state.goldMines.find { it.id == u.harvestTargetId && it.gold > 0 } ?: findNearestMine(state, u.x, u.y)
                    if (mine == null) {
                        u.order = OrderType.IDLE; u.workerPhase = WorkerPhase.IDLE
                    } else {
                        u.harvestTargetId = mine.id
                        val dx = mine.x - u.x; val dy = mine.y - u.y; val dist = hypot(dx, dy)
                        if (dist > mine.radius + 20f) {
                            u.workerPhase = WorkerPhase.TO_MINE
                            wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true
                            u.facing = atan2(dy, dx)
                        } else {
                            if (u.workerPhase != WorkerPhase.MINING) { u.workerPhase = WorkerPhase.MINING; u.harvestTimer = 1.4f }
                            u.facing = atan2(dy, dx)
                            u.harvestTimer -= clampedDt
                            if (u.harvestTimer <= 0f) {
                                val take = min(10, mine.gold)
                                mine.gold -= take
                                u.carryKind = "gold"; u.carryAmount = take; u.workerPhase = WorkerPhase.RETURNING
                                spawnBurst(state, mine.x, mine.y - 8f, 4, 45f, 0xFFFACC15L, 2.4f, 0.28f)
                            }
                        }
                    }
                }
                u.order == OrderType.HARVEST_TREE -> {
                    val tree = state.trees.find { it.id == u.harvestTargetId && it.lumber > 0 } ?: findNearestTree(state, u.x, u.y)
                    if (tree == null) {
                        u.order = OrderType.IDLE; u.workerPhase = WorkerPhase.IDLE
                    } else {
                        u.harvestTargetId = tree.id
                        val dx = tree.x - u.x; val dy = tree.y - u.y; val dist = hypot(dx, dy)
                        if (dist > 26f * tree.scale + u.radius) {
                            u.workerPhase = WorkerPhase.TO_TREE
                            wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true
                            u.facing = atan2(dy, dx)
                        } else {
                            if (u.workerPhase != WorkerPhase.CHOPPING) { u.workerPhase = WorkerPhase.CHOPPING; u.harvestTimer = 1.6f }
                            u.facing = atan2(dy, dx)
                            val prevTick = floor(u.harvestTimer * 2f).toInt()
                            u.harvestTimer -= clampedDt
                            if (floor(u.harvestTimer * 2f).toInt() != prevTick) {
                                u.swingAnimTimer = 0.2f; tree.shakeTimer = 0.25f
                                spawnBurst(state, tree.x, tree.y - 12f, 3, 40f, 0xFFA3E635L, 2.2f, 0.25f)
                            }
                            if (u.harvestTimer <= 0f) {
                                val take = min(10, tree.lumber)
                                tree.lumber -= take
                                u.carryKind = "lumber"; u.carryAmount = take; u.workerPhase = WorkerPhase.RETURNING
                            }
                        }
                    }
                }
            }
        } else if (u.kind == UnitKind.PRIEST) {
            if (u.phaseTimer > 0f) u.phaseTimer = max(0f, u.phaseTimer - clampedDt)
            if (u.order == OrderType.MOVE) {
                val dx = u.targetX - u.x; val dy = u.targetY - u.y; val dist = hypot(dx, dy)
                if (dist <= 10f) { u.order = OrderType.IDLE; u.targetX = u.x; u.targetY = u.y }
                else { wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true; u.facing = atan2(dy, dx) }
            } else {
                val patient = findLowestHpFriendly(state, u, 280f)
                if (patient != null) {
                    val dx = patient.x - u.x; val dy = patient.y - u.y; val dist = hypot(dx, dy)
                    if (dist <= u.range) {
                        u.facing = atan2(dy, dx)
                        if (u.phaseTimer <= 0f) {
                            val moonBoost = if (u.faction == Faction.ALLIANCE && state.shrine.owner == Faction.ALLIANCE && state.nightMix >= 0.5f) 1.2f else 1.0f
                            val speedMult = 1f + u.rank * 0.1f + moonBoost - 1f
                            u.phaseTimer = 1.25f / max(1f, speedMult)
                            u.swingAnimTimer = 0.22f; u.squashX = 0.9f; u.squashY = 1.14f
                            val uf = u.faction.toPlayableOrNull()
                            val upgradedClerics = uf != null && (state.upgrades[uf]?.clerics ?: 0) > 0
                            val baseHeal = ((if (upgradedClerics) 34f else 26f) * (1f + u.rank * 0.15f)).roundToInt().toFloat()
                            val patients = mutableListOf(patient)
                            if (upgradedClerics) {
                                state.units.find { other ->
                                    other.id != patient.id && !other.dead && other.koTimer <= 0f && other.faction == u.faction &&
                                        other.hp < other.maxHp && distSq(u.x, u.y, other.x, other.y) <= u.range * u.range
                                }?.let { patients.add(it) }
                            }
                            for (pTarget in patients) {
                                val healAmt = min(baseHeal, pTarget.maxHp - pTarget.hp)
                                pTarget.hp = min(pTarget.maxHp, pTarget.hp + baseHeal)
                                u.healCount++
                                spawnBurst(state, pTarget.x, pTarget.y - 10f, 7, 65f, 0xFF34D399L, 2.6f, 0.38f)
                                spawnFloat(state, pTarget.x, pTarget.y - 24f, "+${healAmt.roundToInt()}", 0xFF4ADE80L)
                            }
                            promoteUnitIfEligible(state, u)
                            pushEvent(state, SimEventType.HEAL_MEND, patient.x, patient.y)
                        }
                    } else if (dist > 1f) {
                        wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true
                        u.facing = atan2(dy, dx)
                    }
                } else {
                    if (u.qCooldown <= 0f && u.mana >= 25f) {
                        state.units.find { a ->
                            !a.dead && a.koTimer <= 0f && a.faction == u.faction && a.innerFireTimer <= 1f &&
                                a.kind != UnitKind.WORKER && a.kind != UnitKind.PRIEST && distSq(u.x, u.y, a.x, a.y) <= 225f * 225f
                        }?.let { buffTarget ->
                            u.mana -= 25f; u.qCooldown = 4.5f; buffTarget.innerFireTimer = 10f; u.swingAnimTimer = 0.22f
                            spawnBurst(state, buffTarget.x, buffTarget.y - 10f, 8, 70f, 0xFFF59E0BL, 2.5f, 0.36f)
                            spawnFloat(state, buffTarget.x, buffTarget.y - 28f, "WAR LITANY!", 0xFFFCD34DL)
                        }
                    }
                    if (u.order == OrderType.ATTACK_MOVE) {
                        val dx = u.targetX - u.x; val dy = u.targetY - u.y; val dist = hypot(dx, dy)
                        if (dist <= 10f) u.order = OrderType.IDLE
                        else { wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true; u.facing = atan2(dy, dx) }
                    }
                }
            }
        } else {
            if (u.kind == UnitKind.SORCERESS && u.stance != UnitStance.NEUTRAL && u.qCooldown <= 0f && u.mana >= 55f) {
                state.units.find { e ->
                    !e.dead && e.koTimer <= 0f && areFactionsHostile(u.faction, e.faction) && !e.isHero && e.kind != UnitKind.WARBOSS &&
                        e.polymorphTimer <= 0f && (u.faction != pf || isUnitVisibleToPlayer(state, e, tuning)) && distSq(u.x, u.y, e.x, e.y) <= 245f * 245f
                }?.let { sheep ->
                    u.mana -= 55f; u.qCooldown = 9f; u.swingAnimTimer = 0.25f; sheep.polymorphTimer = 4.2f; sheep.targetUnitId = null
                    spawnBurst(state, sheep.x, sheep.y - 8f, 12, 95f, 0xFFE9D5FFL, 3.4f, 0.44f)
                    spawnShockwave(state, sheep.x, sheep.y, 52f, 0xFFC084FCL, 0.34f)
                    spawnFloat(state, sheep.x, sheep.y - 30f, "BAA!", 0xFFF5D0FEL)
                    pushEvent(state, SimEventType.POLYMORPH, sheep.x, sheep.y)
                }
            }
            if (u.kind == UnitKind.SHAMAN && u.qCooldown <= 0f) {
                state.units.find { a ->
                    !a.dead && a.koTimer <= 0f && a.faction == u.faction && a.bloodlustTimer <= 0.5f &&
                        a.kind != UnitKind.WORKER && a.kind != UnitKind.SHAMAN && distSq(u.x, u.y, a.x, a.y) <= 220f * 220f
                }?.let { ally ->
                    u.qCooldown = 7f; ally.bloodlustTimer = 10f; u.swingAnimTimer = 0.24f
                    spawnBurst(state, ally.x, ally.y - 10f, 12, 95f, 0xFFEF4444L, 3f, 0.42f)
                    spawnShockwave(state, ally.x, ally.y, 56f, 0xFFEF4444L, 0.34f)
                    spawnFloat(state, ally.x, ally.y - 30f, "BATTLE FERVOR!", 0xFFF87171L)
                    pushEvent(state, SimEventType.BLOODLUST, ally.x, ally.y)
                }
            }

            var combatTarget: Unit? = null
            if (u.targetUnitId != null) {
                val cand = state.units.find { it.id == u.targetUnitId && !it.dead && it.koTimer <= 0f }
                if (cand != null && areFactionsHostile(u.faction, cand.faction) && (u.faction != pf || isUnitVisibleToPlayer(state, cand, tuning))) {
                    combatTarget = cand
                } else {
                    u.targetUnitId = null
                    if (u.order == OrderType.ATTACK_UNIT) u.order = OrderType.IDLE
                }
            }
            if (combatTarget == null && u.order != OrderType.MOVE && u.order != OrderType.ATTACK_BUILDING &&
                (u.stance != UnitStance.NEUTRAL || u.order == OrderType.ATTACK_MOVE) && (u.kind != UnitKind.WORKER || u.militiaTimer > 0f)
            ) {
                val searchR = when {
                    u.order == OrderType.HOLD -> u.range + 22f
                    u.stance == UnitStance.DEFENSIVE -> max(u.range + 45f, tuning.aggroRadius * 0.62f)
                    u.faction == Faction.NEUTRAL -> 155f
                    u.faction == ef -> tuning.aggroRadius * 1.1f
                    else -> tuning.aggroRadius * 1.2f
                }
                findNearestEnemy(state, u, searchR, tuning)?.let {
                    combatTarget = it
                    u.targetUnitId = it.id
                }
            }

            var buildingTarget: Building? = null
            if (combatTarget == null && (u.kind != UnitKind.WORKER || u.militiaTimer > 0f)) {
                if (u.order == OrderType.ATTACK_BUILDING && u.targetBuildingId != null) {
                    val b = state.buildings.find { it.id == u.targetBuildingId && it.hp > 0f }
                    if (b != null && b.faction.toFaction() != u.faction) buildingTarget = b
                    else { u.targetBuildingId = null; u.order = OrderType.IDLE }
                } else if (u.stance == UnitStance.DEFENSIVE) {
                    buildingTarget = if (u.order == OrderType.ATTACK_MOVE) findNearestEnemyBuilding(state, u, tuning.aggroRadius * 0.85f)
                    else if (u.order != OrderType.MOVE) findNearestEnemyBuilding(state, u, u.range + 24f) else null
                } else if (u.stance != UnitStance.NEUTRAL && (u.order == OrderType.ATTACK_MOVE || u.order == OrderType.IDLE || (u.faction == ef && u.order != OrderType.MOVE))) {
                    buildingTarget = findNearestEnemyBuilding(state, u, tuning.aggroRadius * 1.05f)
                } else if (u.order == OrderType.ATTACK_MOVE) {
                    buildingTarget = findNearestEnemyBuilding(state, u, tuning.aggroRadius)
                }
            }

            val ct = combatTarget
            val bt = buildingTarget
            if (ct != null) {
                val dx = ct.x - u.x; val dy = ct.y - u.y; val dist = hypot(dx, dy)
                val weatherBonus = if (state.weather == WeatherType.RAIN && u.kind == UnitKind.SHAMAN) 25f else 0f
                val isRanged = isRangedUnitKind(u.kind)
                val attackerHigh = isRanged && isOnHighGround(state, u.x, u.y)
                val effectiveRange = u.range + weatherBonus + (if (attackerHigh) (u.range * 0.15f).roundToInt().toFloat() else 0f) + ct.radius
                if (u.kind == UnitKind.WARBOSS && !u.isHero && dist <= 102f) {
                    u.bossSpecialTimer -= clampedDt
                    if (u.bossSpecialTimer <= 0f) {
                        u.bossSpecialTimer = 6.4f; u.bossWindupTimer = 1.15f; u.bossTargetX = ct.x; u.bossTargetY = ct.y
                        u.facing = atan2(dy, dx); spawnFloat(state, u.x, u.y - 48f, "CLEAVE!", 0xFFF87171L)
                        continue
                    }
                }
                if (dist <= effectiveRange) {
                    u.facing = atan2(dy, dx)
                    when (u.attackPhase) {
                        AttackPhase.READY -> { u.attackPhase = AttackPhase.WINDUP; u.phaseTimer = tuning.attackWindupSec }
                        AttackPhase.WINDUP -> {
                            u.phaseTimer -= clampedDt
                            if (u.phaseTimer <= 0f) {
                                val dmg = getUnitBaseDamage(u, state, tuning)
                                val auraMult = if (hasHeroBannerAura(state, u)) 1.12f else 1f
                                val moonMult = if (u.faction != Faction.NEUTRAL && state.shrine.owner == u.faction && state.nightMix >= 0.5f) 1.18f else 1f
                                val buffMult = (if (u.blessingTimer > 0f) 1.2f else 1f) * (if (u.bloodlustTimer > 0f) 1.3f else 1f)
                                val shockMult = if (u.flankShockTimer > 0f) 0.78f else 1f
                                val cdDiv = auraMult * moonMult * buffMult * shockMult * (1f + u.rank * 0.08f)
                                u.swingAnimTimer = 0.22f
                                u.squashX = if (isRanged) 0.9f else 1.14f
                                u.squashY = if (isRanged) 1.1f else 0.88f
                                if (isRanged) {
                                    val targetHigh = !attackerHigh && isOnHighGround(state, ct.x, ct.y)
                                    val uphillMiss = targetHigh && ((state.simTime * 100f).toInt() + u.id + ct.id) % 5 == 0
                                    if (uphillMiss) {
                                        spawnFloat(state, ct.x, ct.y - 28f, "MISS!", 0xFF94A3B8L)
                                    } else {
                                        val projColor = projectileColorFor(u)
                                        val splash = when {
                                            u.kind == UnitKind.BALLISTA -> 38f
                                            u.kind == UnitKind.GRYPHON || u.kind == UnitKind.DRAGON -> 34f
                                            u.inventory.contains(LootKind.ORB) -> 44f
                                            else -> 0f
                                        }
                                        spawnProjectile(
                                            state, u.faction, u.x + cos(u.facing) * (u.radius + 4f), u.y + sin(u.facing) * (u.radius + 4f) - 8f,
                                            ct, null, dmg, projColor, splash, if (u.kind == UnitKind.BALLISTA) 2.0f else 1.0f,
                                            if (u.kind == UnitKind.RANGER || u.kind == UnitKind.SORCERESS) 2.8f else 0f,
                                        )
                                        if (u.kind == UnitKind.GRYPHON) {
                                            state.units.find { o ->
                                                o.id != ct.id && !o.dead && o.koTimer <= 0f && areFactionsHostile(u.faction, o.faction) && distSq(ct.x, ct.y, o.x, o.y) <= 120f * 120f
                                            }?.let { arc ->
                                                applyDamage(state, u, arc, (dmg * 0.55f).roundToInt().toFloat(), tuning, 0xFF38BDF8L)
                                                spawnBurst(state, arc.x, arc.y - 8f, 6, 85f, 0xFF38BDF8L, 2.4f, 0.25f)
                                            }
                                        }
                                        spawnBurst(state, u.x + cos(u.facing) * (u.radius + 6f), u.y + sin(u.facing) * (u.radius + 6f) - 6f, 4, 75f, projColor, 2.5f, 0.22f)
                                        pushEvent(state, SimEventType.RANGED_SHOT, u.x, u.y)
                                    }
                                    u.attackPhase = AttackPhase.RECOVER
                                    u.phaseTimer = (if (u.kind == UnitKind.BALLISTA) 1.55f else tuning.rangedCooldownSec) / cdDiv
                                } else {
                                    applyDamage(state, u, ct, dmg, tuning)
                                    val splashR = if (u.inventory.contains(LootKind.ORB) || (u.isHero && u.inventory.contains(LootKind.HALBERD))) 44f
                                    else if (u.kind == UnitKind.KNIGHT || u.kind == UnitKind.MERC_HEAVY) 40f else 0f
                                    if (splashR > 0f) {
                                        val orbR2 = splashR * splashR
                                        spawnShockwave(state, ct.x, ct.y, splashR, 0xFFF59E0BL, 0.24f)
                                        for (other in state.units) {
                                            if (other.id == ct.id || other.dead || other.koTimer > 0f || !areFactionsHostile(u.faction, other.faction)) continue
                                            if (distSq(ct.x, ct.y, other.x, other.y) <= orbR2) {
                                                applyDamage(state, u, other, (dmg * 0.38f).roundToInt().toFloat(), tuning, 0xFFFDE047L)
                                            }
                                        }
                                    }
                                    pushEvent(state, SimEventType.MELEE_HIT, ct.x, ct.y)
                                    u.attackPhase = AttackPhase.RECOVER
                                    u.phaseTimer = tuning.meleeCooldownSec / cdDiv
                                }
                            }
                        }
                        AttackPhase.RECOVER -> {
                            u.phaseTimer -= clampedDt
                            if (u.phaseTimer <= 0f) u.attackPhase = AttackPhase.READY
                            if (u.kind == UnitKind.SHAMAN && u.faction == Faction.BLOODTUSK && dist < 92f) {
                                val awayAng = atan2(u.y - ct.y, u.x - ct.x)
                                wantMoveX = cos(awayAng) * moveSpeed * 0.72f
                                wantMoveY = sin(awayAng) * moveSpeed * 0.72f
                                wantsToMove = true
                            }
                        }
                    }
                } else {
                    if (u.attackPhase == AttackPhase.WINDUP) u.attackPhase = AttackPhase.READY
                    if (u.attackPhase == AttackPhase.RECOVER) {
                        u.phaseTimer = max(0f, u.phaseTimer - clampedDt)
                        if (u.phaseTimer <= 0f) u.attackPhase = AttackPhase.READY
                    }
                    if (u.order != OrderType.HOLD) {
                        val tooFarHome = u.faction == Faction.NEUTRAL && distSq(u.x, u.y, u.homeX, u.homeY) > 210f * 210f
                        val guardMax = max(u.range + 75f, tuning.aggroRadius * 0.85f)
                        val tooFarGuard = u.stance == UnitStance.DEFENSIVE && u.order != OrderType.ATTACK_UNIT && distSq(u.x, u.y, u.guardX, u.guardY) > guardMax * guardMax
                        if (tooFarHome || tooFarGuard || (u.order != OrderType.ATTACK_UNIT && dist > tuning.aggroRadius * 1.45f)) {
                            u.targetUnitId = null
                        } else if (dist > 1f) {
                            wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true
                            u.facing = atan2(dy, dx)
                        }
                    }
                }
            } else if (bt != null) {
                val dx = bt.x - u.x; val dy = bt.y - u.y; val dist = hypot(dx, dy)
                val effectiveRange = u.range + bt.radius
                if (dist <= effectiveRange) {
                    u.facing = atan2(dy, dx)
                    when (u.attackPhase) {
                        AttackPhase.READY -> { u.attackPhase = AttackPhase.WINDUP; u.phaseTimer = tuning.attackWindupSec }
                        AttackPhase.WINDUP -> {
                            u.phaseTimer -= clampedDt
                            if (u.phaseTimer <= 0f) {
                                val dmg = getUnitBaseDamage(u, state, tuning)
                                val isRanged = isRangedUnitKind(u.kind)
                                u.swingAnimTimer = 0.22f
                                if (isRanged) {
                                    spawnProjectile(state, u.faction, u.x + cos(u.facing) * (u.radius + 4f), u.y + sin(u.facing) * (u.radius + 4f) - 8f,
                                        null, bt, dmg, projectileColorFor(u), 0f, if (u.kind == UnitKind.BALLISTA) 2.0f else 1.0f, 0f)
                                    pushEvent(state, SimEventType.RANGED_SHOT, u.x, u.y)
                                    u.attackPhase = AttackPhase.RECOVER
                                    u.phaseTimer = if (u.kind == UnitKind.BALLISTA) 1.55f else tuning.rangedCooldownSec
                                } else {
                                    applyDamageToBuilding(state, u.faction, bt, dmg, tuning)
                                    pushEvent(state, SimEventType.MELEE_HIT, bt.x, bt.y)
                                    u.attackPhase = AttackPhase.RECOVER
                                    u.phaseTimer = tuning.meleeCooldownSec
                                }
                            }
                        }
                        AttackPhase.RECOVER -> {
                            u.phaseTimer -= clampedDt
                            if (u.phaseTimer <= 0f) u.attackPhase = AttackPhase.READY
                        }
                    }
                } else if (dist > 1f) {
                    wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true
                    u.facing = atan2(dy, dx)
                }
            } else {
                if (u.attackPhase == AttackPhase.WINDUP) u.attackPhase = AttackPhase.READY
                if (u.attackPhase == AttackPhase.RECOVER) {
                    u.phaseTimer -= clampedDt
                    if (u.phaseTimer <= 0f) u.attackPhase = AttackPhase.READY
                }
                when {
                    u.order == OrderType.PATROL -> {
                        val destX = if (u.patrolForward) u.patrolBx else u.patrolAx
                        val destY = if (u.patrolForward) u.patrolBy else u.patrolAy
                        val dx = destX - u.x; val dy = destY - u.y; val dist = hypot(dx, dy)
                        if (dist <= 14f) {
                            u.patrolForward = !u.patrolForward
                            u.targetX = if (u.patrolForward) u.patrolBx else u.patrolAx
                            u.targetY = if (u.patrolForward) u.patrolBy else u.patrolAy
                        } else {
                            wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true
                            u.facing = atan2(dy, dx)
                        }
                    }
                    u.order == OrderType.MOVE || u.order == OrderType.ATTACK_MOVE -> {
                        val dx = u.targetX - u.x; val dy = u.targetY - u.y; val dist = hypot(dx, dy)
                        if (dist <= 10f) { u.order = OrderType.IDLE; u.targetX = u.x; u.targetY = u.y }
                        else { wantMoveX = (dx / dist) * moveSpeed; wantMoveY = (dy / dist) * moveSpeed; wantsToMove = true; u.facing = atan2(dy, dx) }
                    }
                    u.faction == Faction.NEUTRAL && distSq(u.x, u.y, u.homeX, u.homeY) > 36f * 36f -> {
                        val dx = u.homeX - u.x; val dy = u.homeY - u.y; val dist = hypot(dx, dy)
                        wantMoveX = (dx / dist) * moveSpeed * 0.7f; wantMoveY = (dy / dist) * moveSpeed * 0.7f; wantsToMove = true
                        u.facing = atan2(dy, dx)
                    }
                    u.stance == UnitStance.DEFENSIVE && u.order == OrderType.IDLE && distSq(u.x, u.y, u.guardX, u.guardY) > 22f * 22f -> {
                        val dx = u.guardX - u.x; val dy = u.guardY - u.y; val dist = hypot(dx, dy)
                        wantMoveX = (dx / dist) * moveSpeed * 0.85f; wantMoveY = (dy / dist) * moveSpeed * 0.85f; wantsToMove = true
                        u.facing = atan2(dy, dx)
                    }
                }
            }
        }

        if (directInput != null && directUnitSet != null && directUnitSet.contains(u.id) && u.polymorphTimer <= 0f) {
            if (directInput.moving) {
                u.order = OrderType.IDLE; u.targetX = u.x; u.targetY = u.y
                u.targetUnitId = null; u.targetBuildingId = null
                val scale = directInput.speedScale.coerceIn(0.25f, 1f)
                wantMoveX = directInput.moveX * moveSpeed * scale
                wantMoveY = directInput.moveY * moveSpeed * scale
                wantsToMove = true; u.guardX = u.x; u.guardY = u.y
                if (directInput.facing != null) u.facing = directInput.facing
                else if (u.attackPhase != AttackPhase.WINDUP) u.facing = atan2(directInput.moveY, directInput.moveX)
            } else if (directInput.facing != null && u.attackPhase != AttackPhase.WINDUP) {
                u.facing = directInput.facing
            }
        }

        var sepX = 0f
        var sepY = 0f
        for (j in state.units.indices) {
            if (i == j) continue
            val other = state.units[j]
            if (other.dead || other.koTimer > 0f) continue
            val dx = u.x - other.x; val dy = u.y - other.y
            val d2 = dx * dx + dy * dy
            val minSep = max(sepR, u.radius + other.radius + 4f)
            if (d2 > 0.001f && d2 < max(sepRSq, minSep * minSep)) {
                val d = sqrt(d2)
                val push = ((minSep - d) / minSep) * tuning.separationStrength
                sepX += (dx / d) * push; sepY += (dy / d) * push
            } else if (d2 <= 0.001f) {
                sepX += (if (i % 2 == 0) 1f else -1f) * tuning.separationStrength * 0.5f
                sepY += (if (j % 2 == 0) 1f else -1f) * tuning.separationStrength * 0.5f
            }
        }

        if (!u.isFlying) {
            for (tree in state.trees) {
                if (tree.lumber <= 0) continue
                val dx = u.x - tree.x; val dy = u.y - tree.y
                val trunkR = 17f * tree.scale + u.radius
                val d2 = dx * dx + dy * dy
                if (d2 > 0.001f && d2 < trunkR * trunkR) {
                    val d = sqrt(d2); val push = ((trunkR - d) / trunkR) * 210f
                    sepX += (dx / d) * push; sepY += (dy / d) * push
                }
            }
            for (rock in state.rocks) {
                val dx = u.x - rock.x; val dy = u.y - rock.y
                val rockR = 17f * rock.scale + u.radius
                val d2 = dx * dx + dy * dy
                if (d2 > 0.001f && d2 < rockR * rockR) {
                    val d = sqrt(d2); val push = ((rockR - d) / rockR) * 190f
                    sepX += (dx / d) * push; sepY += (dy / d) * push
                }
            }
            for (ruin in state.ruins) {
                val dx = u.x - ruin.x; val dy = u.y - ruin.y
                val ruinR = 26f * ruin.scale + u.radius
                val d2 = dx * dx + dy * dy
                if (d2 > 0.001f && d2 < ruinR * ruinR) {
                    val d = sqrt(d2); val push = ((ruinR - d) / ruinR) * 200f
                    sepX += (dx / d) * push; sepY += (dy / d) * push
                }
            }
            for (b in state.buildings) {
                if (b.hp <= 0f) continue
                val dx = u.x - b.x; val dy = u.y - b.y
                val br = b.radius + u.radius + 2f
                val d2 = dx * dx + dy * dy
                if (d2 > 0.001f && d2 < br * br) {
                    val d = sqrt(d2); val push = ((br - d) / br) * 250f
                    sepX += (dx / d) * push; sepY += (dy / d) * push
                }
            }
            for (m in state.goldMines) {
                if (m.gold <= 0) continue
                val dx = u.x - m.x; val dy = u.y - m.y
                val mr = m.radius + u.radius
                val d2 = dx * dx + dy * dy
                if (d2 > 0.001f && d2 < mr * mr) {
                    val d = sqrt(d2); val push = ((mr - d) / mr) * 210f
                    sepX += (dx / d) * push; sepY += (dy / d) * push
                }
            }
        }

        val blend = if (wantsToMove) 0.35f else 0.25f
        u.vx = lerpf(u.vx, wantMoveX + sepX, blend)
        u.vy = lerpf(u.vy, wantMoveY + sepY, blend)
        if (!wantsToMove && hypot(sepX, sepY) < 6f) { u.vx *= 0.72f; u.vy *= 0.72f }
        u.x = clampf(u.x + u.vx * clampedDt, 36f, state.worldWidth - 36f)
        u.y = clampf(u.y + u.vy * clampedDt, 36f, state.worldHeight - 36f)

        val actualSpeed = hypot(u.vx, u.vy)
        if (actualSpeed > 10f) {
            u.walkPhase = (u.walkPhase + actualSpeed * 0.095f * clampedDt) % (PI.toFloat() * 2f)
            if (state.weather == WeatherType.SNOW) {
                u.footprintTimer -= clampedDt
                if (u.footprintTimer <= 0f) {
                    u.footprintTimer = 0.24f
                    spawnFootprint(state, u.x, u.y + 3f, u.facing)
                }
            }
        }
    }

    stepStrategicAI(state, clampedDt)
    updateExploredGrid(state, tuning)

    val playerLiving = state.units.count { !it.dead && it.koTimer <= 0f && it.faction == pf }
    val enemyLiving = state.units.count { !it.dead && it.koTimer <= 0f && it.faction == ef }
    val playerBlds = state.buildings.count { it.hp > 0f && it.faction == pfPlayable }
    val enemyBlds = state.buildings.count { it.hp > 0f && it.faction == efPlayable }
    state.outcome = when {
        playerLiving == 0 && playerBlds == 0 -> BattleOutcome.DEFEAT
        enemyLiving == 0 && enemyBlds == 0 -> BattleOutcome.VICTORY
        else -> BattleOutcome.PLAYING
    }
    evaluateQuests(state)
}

private fun evaluateQuests(state: SimState) {
    val pfPlayable = state.playerFaction
    val pf = pfPlayable.toFaction()
    val tier = getFactionTier(state, pfPlayable)
    val res = state.resources.getValue(pfPlayable)
    val upg = state.upgrades.getValue(pfPlayable)
    var exploredCache = -1
    fun getExploredCount(): Int {
        if (exploredCache >= 0) return exploredCache
        exploredCache = state.exploredGrid.count { it > 0 }
        return exploredCache
    }

    if (!state.proceduralQuestsSpawned && state.simTime >= 4.0f) {
        state.proceduralQuestsSpawned = true
        val map = MapsRegistry.getMapDefinition(state.mapId)
        val existingIds = state.quests.map { it.id }.toSet()
        val currentLit = state.braziers.count { it.lit }
        state.quests.addAll(
            createProceduralQuests(state.matchSeed, map, state.exploredGrid.size, existingIds, currentLit, res.gold, res.lumber, getExploredCount())
        )
    }

    for (q in state.quests) {
        if (q.completed) continue
        when (q.id) {
            "primary-victory" -> q.progress = if (state.outcome == BattleOutcome.VICTORY) 1 else 0
            "capture-shrine" -> q.progress = if (state.shrine.owner == pf) 1 else 0
            "slay-golem", "slay-creeps-2" -> q.progress = min(q.target, state.elderCreepsSlain)
            "tier-2" -> q.progress = if (tier >= 2) 1 else 0
            "visit-merchant" -> q.progress = if (state.merchantVisited) 1 else 0
            "build-altar-archmage" -> q.progress = if (state.units.any { !it.dead && it.faction == pf && it.kind == UnitKind.ARCHMAGE }) 1 else 0
            "train-knights" -> q.progress = min(q.target, state.units.count { !it.dead && it.faction == pf && (it.kind == UnitKind.KNIGHT || it.kind == UnitKind.RAIDER) })
            "tier-3" -> q.progress = if (tier >= 3) 1 else 0
            "train-gryphon" -> q.progress = if (state.units.any { !it.dead && it.faction == pf && (it.kind == UnitKind.GRYPHON || it.kind == UnitKind.GOLEM) }) 1 else 0
            "forge-mastery" -> q.progress = min(q.target, upg.armor + upg.weapons + upg.clerics)
            "proc-hunt-beasts" -> q.progress = min(q.target, state.beastsSlain)
            "proc-runestones", "proc-relic-ruins" -> q.progress = min(q.target, state.discoveredRunes)
            "proc-watchfires" -> q.progress = min(q.target, state.braziers.count { it.lit })
            "proc-timber-quota" -> q.progress = min(q.target, floor(res.lumber).toInt())
            "proc-gold-quota" -> q.progress = min(q.target, floor(res.gold).toInt())
            "proc-explorer" -> q.progress = min(q.target, getExploredCount())
            "proc-slay-dragon" -> q.progress = if (state.dragonSlain) 1 else 0
            "proc-frontier-beacon" -> q.progress = if (state.braziers.find { it.id.startsWith("frontier-beacon-") }?.lit == true) 1 else 0
            "proc-mercenary-pact" -> q.progress = min(q.target, state.mercenariesHired)
            "proc-hero-ascension" -> q.progress = min(q.target, getHero(state)?.level ?: 1)
        }
        if (q.progress >= q.target) {
            q.completed = true
            if (q.kind == "bonus") {
                res.gold += q.rewardGold
                res.lumber += q.rewardLumber
                getHero(state)?.let { hero ->
                    awardHeroXp(state, hero.x, hero.y, q.rewardXp)
                    spawnFloat(state, hero.x, hero.y - 44f, "QUEST +${q.rewardGold}G +${q.rewardLumber}L", 0xFFFDE047L)
                    spawnBurst(state, hero.x, hero.y - 12f, 16, 120f, 0xFFFACC15L, 3.4f, 0.5f)
                }
                pushEvent(state, SimEventType.QUEST_COMPLETE)
            }
        }
    }

    if (state.proceduralQuestsSpawned) {
        val procQuests = state.quests.filter { it.id.startsWith("proc-") }
        if (procQuests.size >= 2 && procQuests.all { it.completed } && procQuests.size < 3) {
            val hasFrontier = procQuests.any { it.id == "proc-frontier-beacon" }
            val hasDragon = procQuests.any { it.id == "proc-slay-dragon" }
            val followId = when {
                !hasFrontier -> "proc-frontier-beacon"
                !hasDragon && !state.dragonSlain -> "proc-slay-dragon"
                else -> null
            }
            if (followId != null) {
                val map = MapsRegistry.getMapDefinition(state.mapId)
                state.quests.add(buildQuestFromTemplate(followId, map, state.exploredGrid.size, 0, res.gold, res.lumber, getExploredCount()))
            }
        }
    }
}
