package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

fun computeBattleRank(state: SimState): BattleRank {
    var score = 100f - state.stats.alliesLost * 4f
    if (state.simTime > 240f) score -= (state.simTime - 240f) / 14f
    score += min(18, state.stats.creepsKilled * 3)
    if (state.difficulty == Difficulty.NIGHTMARE) score += 14f
    else if (state.difficulty == Difficulty.TACTICIAN) score += 6f
    return when {
        score >= 82f -> BattleRank.S
        score >= 58f -> BattleRank.A
        else -> BattleRank.B
    }
}

fun promoteUnitIfEligible(state: SimState, unit: Unit) {
    if (unit.dead || unit.kind == UnitKind.WORKER || unit.isHero || unit.faction == Faction.NEUTRAL) return
    val targetRank = when {
        unit.kills >= 5 || unit.healCount >= 7 -> 2
        unit.kills >= 2 || unit.healCount >= 3 -> 1
        else -> 0
    }
    if (targetRank > unit.rank) {
        val diff = targetRank - unit.rank
        unit.rank = targetRank
        unit.maxHp += diff * 50f
        unit.hp = min(unit.maxHp, unit.hp + diff * 50f)
        spawnBurst(state, unit.x, unit.y - 12f, 10, 95f, 0xFFFDE047L, 3.2f, 0.44f)
        spawnShockwave(state, unit.x, unit.y, 48f, 0xFFFACC15L, 0.34f)
        spawnFloat(state, unit.x, unit.y - 34f, if (targetRank == 2) "ELITE!" else "VETERAN!", 0xFFFDE047L)
        pushEvent(state, SimEventType.RANK_UP, unit.x, unit.y)
    }
}

fun awardHeroXp(state: SimState, x: Float, y: Float, amount: Int) {
    val pf = state.playerFaction.toFaction()
    val heroes = state.units.filter { !it.dead && it.koTimer <= 0f && it.faction == pf && it.isHero }
    if (heroes.isEmpty()) return
    val nearby = heroes.filter { distSq(it.x, it.y, x, y) <= 420f * 420f }
    val recipients = nearby.ifEmpty { listOf(heroes[0]) }
    val share = max(8, (amount.toFloat() / recipients.size).roundToInt())
    for (h in recipients) {
        if (h.level >= 6) continue
        h.xp += share
        while (h.level < 6 && h.xp >= h.xpToNext) {
            h.xp -= h.xpToNext
            h.level++
            h.xpToNext = h.level * 100
            h.maxHp += 55f
            h.hp = min(h.maxHp, h.hp + 75f)
            h.maxMana += 15f
            h.mana = min(h.maxMana, h.mana + 25f)
            spawnBurst(state, h.x, h.y - 10f, 20, 145f, 0xFFFACC15L, 3.8f, 0.52f)
            spawnShockwave(state, h.x, h.y, 92f, 0xFFFDE047L, 0.44f)
            spawnFloat(state, h.x, h.y - 40f, "LEVEL ${h.level}!", 0xFFFDE047L)
            pushEvent(state, SimEventType.LEVEL_UP, h.x, h.y)
        }
        if (h.level >= 6) h.xp = h.xpToNext
    }
}

private fun triggerBaseAttackAlert(state: SimState, x: Float, y: Float) {
    state.baseAlertTimer = 6.0f
    state.baseAlertX = x
    state.baseAlertY = y
    if (state.baseAlertCooldown <= 0f) {
        state.baseAlertCooldown = 10.0f
        pushEvent(state, SimEventType.HORN_ALERT, x, y)
    }
}

private fun triggerImpactJuice(
    state: SimState,
    hitstopSec: Float,
    traumaAmt: Float,
    dirX: Float = 0f,
    dirY: Float = 0f,
    kickStrength: Float = 0f,
) {
    if (hitstopSec > 0f) state.hitstopTimer = max(state.hitstopTimer, hitstopSec)
    if (traumaAmt > 0f) state.cameraTrauma = min(1f, state.cameraTrauma + traumaAmt)
    if (kickStrength > 0f) {
        val len = sqrt(dirX * dirX + dirY * dirY)
        if (len > 1e-4f) {
            state.shakeKickX = clampf(state.shakeKickX + (dirX / len) * kickStrength, -1.5f, 1.5f)
            state.shakeKickY = clampf(state.shakeKickY + (dirY / len) * kickStrength, -1.5f, 1.5f)
        }
    }
}

fun applyDamageToBuilding(
    state: SimState,
    attackerFaction: Faction,
    target: Building,
    amount: Float,
    tuning: TuningParams? = null,
) {
    if (target.hp <= 0f) return
    val pf = state.playerFaction.toFaction()
    val ef = getEnemyFaction(state).toFaction()
    var dmg = amount
    if (getFactionTier(state, target.faction) >= 3) dmg *= 0.85f
    target.hp -= dmg
    target.hitFlashTimer = tuning?.hitFlashSec ?: 0.055f
    if (attackerFaction == Faction.ALLIANCE || attackerFaction == Faction.BLOODTUSK) {
        state.skirmishX = target.x
        state.skirmishY = target.y
        state.skirmishTimer = 2.8f
    }
    if (attackerFaction == pf) state.stats.damageDealt += dmg
    else if (target.faction.toFaction() == pf) triggerBaseAttackAlert(state, target.x, target.y)
    spawnFloat(state, target.x, target.y - target.radius - 8f, "-${dmg.roundToInt()}", 0xFFFCA5A5L)
    spawnBurst(state, target.x, target.y - 12f, 6, 85f, 0xFFF59E0BL, 2.8f, 0.3f)
    if (target.hp <= 0f) {
        target.hp = 0f
        target.selected = false
        if (attackerFaction == pf && target.faction.toFaction() == ef) awardHeroXp(state, target.x, target.y, 65)
        if (attackerFaction == Faction.BLOODTUSK && target.faction.toFaction() == ef) {
            state.resources.getValue(PlayableFaction.BLOODTUSK).gold += 35f
            if (pf == Faction.BLOODTUSK) spawnFloat(state, target.x, target.y - 44f, "+35G RANSOM", 0xFFFACC15L)
        }
        state.cameraTrauma = min(1f, state.cameraTrauma + 0.42f)
        spawnBurst(state, target.x, target.y - 10f, 22, 160f, 0xFFEA580CL, 4.5f, 0.55f)
        spawnShockwave(state, target.x, target.y, 120f, 0xFFF87171L, 0.42f)
        pushEvent(state, SimEventType.SPELL_SLAM, target.x, target.y)
        if (target.kind == BuildingKind.TOWER || target.kind == BuildingKind.BARRACKS || target.kind == BuildingKind.TOWNHALL) {
            pushEvent(state, SimEventType.SIEGE_BELL, target.x, target.y)
            spawnShockwave(state, target.x, target.y, 195f, 0xFFFCD34DL, 0.55f)
            spawnFloat(state, target.x, target.y - 52f, "SIEGE BELL!", 0xFFFDE047L)
            val targetFactionEnum = target.faction.toFaction()
            for (u in state.units) {
                if (u.dead || u.koTimer > 0f) continue
                val d2 = distSq(u.x, u.y, target.x, target.y)
                if (u.faction == targetFactionEnum && d2 <= 480f * 480f) {
                    u.flankShockTimer = max(u.flankShockTimer, 4.0f)
                } else if (u.faction == attackerFaction && d2 <= 420f * 420f) {
                    u.bloodlustTimer = max(u.bloodlustTimer, 3.0f)
                }
            }
        }
    }
}

fun applyDamage(
    state: SimState,
    attacker: Unit?,
    target: Unit,
    amount: Float,
    tuning: TuningParams? = null,
    floatColor: Long? = null,
    attackerFactionOverride: Faction? = null,
) {
    if (target.dead || target.koTimer > 0f) return
    if (target.invulnTimer > 0f) {
        spawnFloat(state, target.x, target.y - 24f, "IMMUNE", 0xFFFEF08AL)
        if (attacker != null && amount >= 14f) {
            spawnBurst(state, target.x, target.y - 10f, 6, 85f, 0xFFFEF08AL, 2.4f, 0.25f)
            triggerImpactJuice(state, 0.03f, 0.09f, target.x - attacker.x, target.y - attacker.y, 0.25f)
        }
        return
    }
    val pf = state.playerFaction.toFaction()
    val ef = getEnemyFaction(state).toFaction()
    var finalAmount = amount
    val targetPlayable = target.faction.toPlayableOrNull()
    if (targetPlayable != null && (state.upgrades[targetPlayable]?.armor ?: 0) > 0 &&
        (target.kind == UnitKind.PALADIN || target.kind == UnitKind.FOOTMAN || target.kind == UnitKind.KNIGHT || target.kind == UnitKind.GRUNT || target.kind == UnitKind.WARBOSS)
    ) {
        finalAmount *= 0.8f
    }
    if (target.innerFireTimer > 0f) finalAmount *= 0.82f
    if (hasHeroBannerAura(state, target)) finalAmount *= 0.88f
    if (state.watchfireMoraleActive && target.faction == pf) finalAmount *= 0.88f
    if (target.isHero && target.inventory.contains(LootKind.CROWN)) finalAmount *= 0.88f
    val ringCount = target.inventory.count { it == LootKind.RING }.coerceAtMost(2)
    if (ringCount > 0) finalAmount *= 0.82.pow(ringCount.toDouble()).toFloat()

    if (attacker != null && !attacker.dead && areFactionsHostile(attacker.faction, target.faction) && distSq(attacker.x, attacker.y, target.x, target.y) > 16f) {
        val toAttackerAng = atan2(attacker.y - target.y, attacker.x - target.x)
        var relAng = toAttackerAng - target.facing
        val twoPi = (PI * 2).toFloat()
        while (relAng > PI) relAng -= twoPi
        while (relAng < -PI) relAng += twoPi
        val absRel = abs(relAng)
        if (absRel >= PI.toFloat() * 0.72f) {
            finalAmount *= 1.32f
            target.flankShockTimer = max(target.flankShockTimer, 3.6f)
            if (attacker.isHero || target.kind == UnitKind.WARBOSS || target.kind == UnitKind.DRAGON) {
                triggerImpactJuice(state, 0.045f, 0.2f, target.x - attacker.x, target.y - attacker.y, 0.42f)
            }
            if (attacker.faction == pf) spawnFloat(state, target.x, target.y - 38f, "REAR!", 0xFFFACC15L)
        } else if (absRel >= PI.toFloat() * 0.38f) {
            finalAmount *= 1.18f
            target.flankShockTimer = max(target.flankShockTimer, 2.5f)
        }
    }
    finalAmount = max(1f, finalAmount)
    target.hp -= finalAmount
    target.hitFlashTimer = tuning?.hitFlashSec ?: 0.055f
    target.squashX = 1.18f
    target.squashY = 0.84f

    if (attacker != null && attacker.isHero && (target.kind == UnitKind.WARBOSS || target.kind == UnitKind.DRAGON || target.kind == UnitKind.GOLEM || finalAmount >= 26f)) {
        triggerImpactJuice(state, 0.055f, 0.14f, target.x - attacker.x, target.y - attacker.y, 0.34f)
    }
    val atkFaction = attacker?.faction ?: attackerFactionOverride
    if ((atkFaction == Faction.ALLIANCE && target.faction == Faction.BLOODTUSK) || (atkFaction == Faction.BLOODTUSK && target.faction == Faction.ALLIANCE)) {
        state.skirmishX = target.x
        state.skirmishY = target.y
        state.skirmishTimer = 2.8f
    }
    if (target.faction == pf && target.kind == UnitKind.WORKER && atkFaction == ef) {
        triggerBaseAttackAlert(state, target.x, target.y)
    }

    if (target.kind == UnitKind.WARBOSS && !target.isHero && !target.bossEnraged && target.hp > 0f && target.hp <= target.maxHp * 0.5f) {
        target.bossEnraged = true
        spawnFloat(state, target.x, target.y - 54f, "ENRAGE!", 0xFFEF4444L)
        spawnShockwave(state, target.x, target.y, 135f, 0xFFEF4444L, 0.45f)
        spawnBurst(state, target.x, target.y - 10f, 22, 155f, 0xFFDC2626L, 4.0f, 0.48f)
        pushEvent(state, SimEventType.BOSS_ENRAGE, target.x, target.y)
        for (offY in listOf(-38f, 38f)) {
            val wx = clampf(target.x - 32f, 48f, state.worldWidth - 48f)
            val wy = clampf(target.y + offY, 48f, state.worldHeight - 48f)
            val wolf = makeUnit(state.nextUnitId++, Faction.BLOODTUSK, UnitKind.WOLF, wx, wy, PI.toFloat(), state).apply {
                summonedByBoss = true
                name = "Spectral Fang"
                order = OrderType.ATTACK_MOVE
                targetX = attacker?.x ?: (target.x - 160f)
                targetY = attacker?.y ?: target.y
            }
            state.units.add(wolf)
            spawnBurst(state, wx, wy, 10, 80f, 0xFFEF4444L, 2.8f, 0.35f)
        }
    }

    if (attacker != null && target.faction != attacker.faction) {
        if (attacker.faction == pf) state.stats.damageDealt += finalAmount
        val ang = atan2(target.y - attacker.y, target.x - attacker.x)
        val impulse = (tuning?.knockbackImpulse ?: 44f) * (if (target.isHero || target.kind == UnitKind.WARBOSS) 0.38f else 1f)
        target.vx += cos(ang) * impulse
        target.vy += sin(ang) * impulse
    } else if (atkFaction == pf && target.faction != pf) {
        state.stats.damageDealt += finalAmount
    }

    val dmgColor = floatColor ?: if (target.faction == pf) 0xFFFCA5A5L else 0xFFF8FAFCL
    spawnFloat(state, target.x, target.y - 24f, "-${finalAmount.roundToInt()}", dmgColor)
    val burstColor = when (target.faction) {
        Faction.BLOODTUSK -> 0xFFF87171L
        Faction.NEUTRAL -> 0xFFC084FCL
        Faction.ALLIANCE -> 0xFFE6A12AL
    }
    spawnBurst(state, target.x, target.y - 8f, 7, 92f, burstColor, 2.8f, 0.32f)

    if (target.hp <= 0f) {
        target.hp = 0f
        target.koTimer = 0.35f
        target.selected = false
        target.order = OrderType.IDLE
        target.targetUnitId = null
        target.targetBuildingId = null
        if (attacker != null) {
            attacker.kills++
            promoteUnitIfEligible(state, attacker)
        }
        if (target.faction == ef) {
            state.stats.enemiesDefeated++
            if (atkFaction == Faction.BLOODTUSK && target.kind != UnitKind.WORKER) {
                val res = state.resources.getValue(PlayableFaction.BLOODTUSK)
                res.gold += 14f
                res.lumber += 5f
                if (pf == Faction.BLOODTUSK) spawnFloat(state, target.x, target.y - 42f, "+14G +5L", 0xFFFACC15L)
            }
            if (atkFaction == pf) {
                val xpGain = if (target.kind == UnitKind.WARBOSS || target.kind == UnitKind.PALADIN) 140 else if (target.kind == UnitKind.RAIDER || target.kind == UnitKind.KNIGHT) 46 else 36
                awardHeroXp(state, target.x, target.y, xpGain)
            }
        } else if (target.faction == Faction.NEUTRAL) {
            state.stats.enemiesDefeated++
            state.stats.creepsKilled++
            state.beastsSlain++
            val goldBounty = when (target.kind) {
                UnitKind.DRAGON -> 150
                UnitKind.GOLEM -> 75
                UnitKind.BOAR -> 35
                else -> 25
            }
            val lumBounty = when (target.kind) {
                UnitKind.DRAGON -> 75
                UnitKind.GOLEM -> 35
                else -> 15
            }
            val atkPlayable = atkFaction?.toPlayableOrNull()
            if (atkPlayable != null) {
                val res = state.resources.getValue(atkPlayable)
                res.gold += goldBounty
                res.lumber += lumBounty
                if (atkFaction == pf) {
                    val xp = if (target.kind == UnitKind.DRAGON) 140 else if (target.kind == UnitKind.GOLEM) 95 else 45
                    awardHeroXp(state, target.x, target.y, xp)
                    spawnFloat(state, target.x, target.y - 40f, "+${goldBounty}G +${lumBounty}L", 0xFFFACC15L)
                    if (target.kind == UnitKind.GOLEM) {
                        state.pactCharges++
                        state.elderCreepsSlain++
                        spawnFloat(state, target.x, target.y - 58f, "+1 WATCHMAN ACCORD!", 0xFFC084FCL)
                    } else if (target.kind == UnitKind.DRAGON) {
                        state.dragonSlain = true
                        spawnFloat(state, target.x, target.y - 58f, "LINDWURM SLAIN!", 0xFFFB923CL)
                    }
                }
            }
            if (!target.summonedByBoss) {
                if (target.kind == UnitKind.DRAGON) {
                    val relic = if (state.nextLootId % 2 == 0) LootKind.CROWN else LootKind.HALBERD
                    state.lootDrops.add(LootDrop(state.nextLootId++, relic, target.x, target.y, 0f, 60f))
                    state.lootDrops.add(LootDrop(state.nextLootId++, LootKind.ORB, clampf(target.x + 26f, 42f, state.worldWidth - 42f), target.y, 0f, 60f))
                } else {
                    val loot = when (target.kind) {
                        UnitKind.GOLEM -> if (state.nextLootId % 2 == 0) LootKind.ORB else LootKind.POTION_MANA
                        UnitKind.BOAR -> if (state.nextLootId % 2 == 0) LootKind.RING else LootKind.POTION_HP
                        else -> when {
                            state.nextLootId % 3 == 0 -> LootKind.SPEED_SCROLL
                            state.nextLootId % 2 == 0 -> LootKind.BOOTS
                            else -> LootKind.POTION_HP
                        }
                    }
                    state.lootDrops.add(LootDrop(state.nextLootId++, loot, target.x, target.y, 0f, 45f))
                }
            }
        } else if (target.faction == pf) {
            state.stats.alliesLost++
        }
        if (target.kind == UnitKind.WARBOSS || target.kind == UnitKind.DRAGON) {
            state.hitstopTimer = max(state.hitstopTimer, 0.065f)
        }
        state.cameraTrauma = min(1f, state.cameraTrauma + if (target.kind == UnitKind.WARBOSS || target.kind == UnitKind.DRAGON) 0.55f else 0.18f)
        spawnBurst(state, target.x, target.y - 6f, if (target.kind == UnitKind.WARBOSS || target.kind == UnitKind.DRAGON) 28 else 14, 130f, 0xFFE6A12AL, 3.6f, 0.44f)
        spawnShockwave(state, target.x, target.y, if (target.kind == UnitKind.WARBOSS || target.kind == UnitKind.DRAGON) 120f else 64f, if (target.faction == Faction.BLOODTUSK) 0xFFF87171L else 0xFFE6A12AL, 0.32f)
        pushEvent(state, SimEventType.UNIT_KO, target.x, target.y)
    }
}

fun castPaladinLight(state: SimState, targetX: Float? = null, targetY: Float? = null, tuning: TuningParams? = null): Boolean {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    val hero = getHero(state) ?: return false
    if (hero.qCooldown > 0f || hero.mana < 35f) return false
    val fxColor = if (pf == PlayableFaction.BLOODTUSK) 0xFFF87171L else 0xFFFCD34DL
    var bestAlly: Unit? = null
    var bestScore = Float.POSITIVE_INFINITY
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction != pff) continue
        if (hypot(u.x - hero.x, u.y - hero.y) > 420f) continue
        val ratio = u.hp / u.maxHp
        if (ratio < 0.96f) {
            val bias = if (targetX != null && targetY != null) hypot(u.x - targetX, u.y - targetY) * 0.001f else 0f
            if (ratio + bias < bestScore) {
                bestScore = ratio + bias
                bestAlly = u
            }
        }
    }
    if (bestAlly != null) {
        hero.mana -= 35f
        hero.qCooldown = 5.0f
        hero.squashX = 0.86f
        hero.squashY = 1.18f
        val heal = min(130f, bestAlly.maxHp - bestAlly.hp)
        bestAlly.hp = min(bestAlly.maxHp, bestAlly.hp + 130f)
        bestAlly.hitFlashTimer = tuning?.hitFlashSec ?: 0.055f
        bestAlly.squashX = 1.2f
        bestAlly.squashY = 0.84f
        spawnBurst(state, bestAlly.x, bestAlly.y - 8f, 12, 95f, if (pf == PlayableFaction.BLOODTUSK) 0xFFEF4444L else 0xFFE6A12AL, 3.4f, 0.45f)
        spawnShockwave(state, bestAlly.x, bestAlly.y, 72f, fxColor, 0.36f)
        spawnFloat(state, bestAlly.x, bestAlly.y - 26f, "+${heal.roundToInt()}", fxColor)
        spawnPing(state, bestAlly.x, bestAlly.y, "spell")
        pushEvent(state, SimEventType.SPELL_LIGHT, bestAlly.x, bestAlly.y)
        return true
    }
    var bestEnemy: Unit? = null
    var bestDist = 340f * 340f
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction == pff) continue
        val d2 = distSq(u.x, u.y, hero.x, hero.y)
        if (d2 <= bestDist) {
            bestDist = d2
            bestEnemy = u
        }
    }
    if (bestEnemy == null) return false
    hero.mana -= 35f
    hero.qCooldown = 5.0f
    hero.squashX = 0.86f
    hero.squashY = 1.18f
    applyDamage(state, hero, bestEnemy, 95f, tuning, fxColor)
    state.hitstopTimer = max(state.hitstopTimer, 0.035f)
    state.cameraTrauma = min(1f, state.cameraTrauma + 0.16f)
    spawnBurst(state, bestEnemy.x, bestEnemy.y - 8f, 12, 110f, if (pf == PlayableFaction.BLOODTUSK) 0xFFEF4444L else 0xFFE6A12AL, 3.4f, 0.45f)
    spawnShockwave(state, bestEnemy.x, bestEnemy.y, 68f, fxColor, 0.34f)
    spawnPing(state, bestEnemy.x, bestEnemy.y, "spell")
    pushEvent(state, SimEventType.SPELL_LIGHT, bestEnemy.x, bestEnemy.y)
    return true
}

fun castSunwardSlam(state: SimState, tuning: TuningParams? = null): Boolean {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    val hero = getHero(state) ?: return false
    if (hero.wCooldown > 0f || hero.mana < 45f) return false
    hero.mana -= 45f
    hero.wCooldown = 7.5f
    hero.swingAnimTimer = 0.34f
    hero.squashX = 1.32f
    hero.squashY = 0.72f
    state.hitstopTimer = 0.045f
    state.cameraTrauma = min(1f, state.cameraTrauma + 0.55f)
    if (pf == PlayableFaction.BLOODTUSK) {
        hero.whirlwindTimer = 0.48f
        val r2 = 165f * 165f
        for (u in state.units) {
            if (u.dead || u.koTimer > 0f || u.faction == pff) continue
            if (distSq(hero.x, hero.y, u.x, u.y) <= r2) {
                u.stunTimer = max(u.stunTimer, 0.4f)
                applyDamage(state, hero, u, 78f, tuning, 0xFFFCA5A5L)
                val ang = atan2(u.y - hero.y, u.x - hero.x)
                u.vx += cos(ang) * 175f
                u.vy += sin(ang) * 175f
            }
        }
        spawnBurst(state, hero.x, hero.y, 24, 185f, 0xFFCBD5E1L, 4.2f, 0.48f)
        spawnShockwave(state, hero.x, hero.y, 175f, 0xFFEF4444L, 0.42f)
        spawnFloat(state, hero.x, hero.y - 42f, "ZWEIHÄNDER SWEEP!", 0xFFFCA5A5L)
        spawnPing(state, hero.x, hero.y, "spell")
        pushEvent(state, SimEventType.WHIRLWIND, hero.x, hero.y)
        return true
    }
    val r2 = 155f * 155f
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction == pff) continue
        if (distSq(hero.x, hero.y, u.x, u.y) <= r2) {
            u.stunTimer = max(u.stunTimer, 1.35f)
            applyDamage(state, hero, u, 68f, tuning, 0xFFFDE68AL)
            val ang = atan2(u.y - hero.y, u.x - hero.x)
            u.vx += cos(ang) * 145f
            u.vy += sin(ang) * 145f
        }
    }
    spawnBurst(state, hero.x, hero.y, 20, 175f, 0xFFE6A12AL, 4.4f, 0.52f)
    spawnShockwave(state, hero.x, hero.y, 165f, 0xFFE6A12AL, 0.44f)
    spawnPing(state, hero.x, hero.y, "spell")
    pushEvent(state, SimEventType.SPELL_SLAM, hero.x, hero.y)
    return true
}

fun castDivineShield(state: SimState, tuning: TuningParams? = null): Boolean {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    val candidates = (listOfNotNull(getHero(state)) + state.units.filter { !it.dead && it.koTimer <= 0f && it.faction == pff && it.isHero })
    val hero = candidates.find { it.level >= 4 && it.dCooldown <= 0f && it.mana >= 60f } ?: return false
    hero.mana -= 60f
    hero.dCooldown = 18.0f
    hero.invulnTimer = 3.5f
    hero.squashX = 0.84f
    hero.squashY = 1.24f
    state.hitstopTimer = max(state.hitstopTimer, 0.045f)
    state.cameraTrauma = min(1f, state.cameraTrauma + 0.28f)
    val auraR2 = 210f * 210f
    for (u in state.units) {
        if (u.dead || u.koTimer > 0f || u.faction != pff) continue
        if (distSq(hero.x, hero.y, u.x, u.y) <= auraR2) {
            val heal = min(95f, u.maxHp - u.hp)
            u.hp = min(u.maxHp, u.hp + 95f)
            u.blessingTimer = max(u.blessingTimer, 6.0f)
            u.hitFlashTimer = tuning?.hitFlashSec ?: 0.055f
            if (heal >= 1f) spawnFloat(state, u.x, u.y - 24f, "+${heal.roundToInt()}", 0xFFFDE047L)
        }
    }
    val label = if (pf == PlayableFaction.BLOODTUSK) "IRON FURY!" else "IMPERIAL AEGIS!"
    val burstColor = if (pf == PlayableFaction.BLOODTUSK) 0xFFF87171L else 0xFFFDE047L
    spawnBurst(state, hero.x, hero.y - 8f, 22, 165f, burstColor, 4.2f, 0.55f)
    spawnShockwave(state, hero.x, hero.y, 210f, if (pf == PlayableFaction.BLOODTUSK) 0xFFEF4444L else 0xFFFACC15L, 0.48f)
    spawnFloat(state, hero.x, hero.y - 44f, label, if (pf == PlayableFaction.BLOODTUSK) 0xFFFCA5A5L else 0xFFFEF08AL)
    spawnPing(state, hero.x, hero.y, "spell")
    pushEvent(state, SimEventType.DIVINE_SHIELD, hero.x, hero.y)
    return true
}

fun castBlizzard(state: SimState, wx: Float, wy: Float): Boolean {
    val pf = state.playerFaction
    val pff = pf.toFaction()
    val archmage = state.units.find { !it.dead && it.koTimer <= 0f && it.faction == pff && it.kind == UnitKind.ARCHMAGE } ?: return false
    if (archmage.qCooldown > 0f || archmage.mana < 50f) return false
    archmage.mana -= 50f
    archmage.qCooldown = 8.5f
    archmage.swingAnimTimer = 0.28f
    val tx = clampf(wx, 60f, state.worldWidth - 60f)
    val ty = clampf(wy, 60f, state.worldHeight - 60f)
    if (pf == PlayableFaction.BLOODTUSK) {
        state.healingTotems.add(HealingTotemZone(tx, ty, 155f, 7.5f, 0.01f, pff))
        spawnShockwave(state, tx, ty, 155f, 0xFF34D399L, 0.45f)
        spawnFloat(state, tx, ty - 34f, "SANCTUARY BANNER!", 0xFF6EE7B7L)
        spawnPing(state, tx, ty, "spell")
        pushEvent(state, SimEventType.TOTEM_HEAL, tx, ty)
        return true
    }
    state.blizzards.add(BlizzardZone(tx, ty, 135f, 3.6f, 0.01f, pff))
    spawnShockwave(state, tx, ty, 135f, 0xFF38BDF8L, 0.45f)
    spawnPing(state, tx, ty, "spell")
    pushEvent(state, SimEventType.BLIZZARD, tx, ty)
    return true
}

fun spawnEnemyWave(state: SimState, count: Int = 3, rng: SeededRng? = null): Int {
    val pf = state.playerFaction
    val ef = getEnemyFaction(state)
    val eff = ef.toFaction()
    val localRng = rng ?: SeededRng((state.simTime * 1000).toInt() + state.nextUnitId * 97)
    val pool = if (ef == PlayableFaction.BLOODTUSK) listOf(UnitKind.GRUNT, UnitKind.RAIDER, UnitKind.SHAMAN) else listOf(UnitKind.FOOTMAN, UnitKind.RIFLEMAN, UnitKind.PRIEST)
    val actualCount = if (state.difficulty == Difficulty.NIGHTMARE) count + 1 else count
    var spawned = 0
    val enemyBarracks = state.buildings.find { it.hp > 0f && it.faction == ef && it.kind == BuildingKind.BARRACKS }
    val spawnDir = if (ef == PlayableFaction.BLOODTUSK) -1f else 1f
    val spawnBaseX = enemyBarracks?.let { it.x + spawnDir * 45f } ?: if (ef == PlayableFaction.BLOODTUSK) max(1260f, state.worldWidth - 320f) else 320f
    val bandCenterY = enemyBarracks?.y ?: (state.worldHeight * 0.5f)
    val targetHall = findNearestTownHall(state, pf, spawnBaseX, bandCenterY)
    val targetBaseX = targetHall?.x ?: max(460f, state.watchtower.first + 80f)
    val targetBaseY = targetHall?.y ?: (state.worldHeight * 0.5f)

    for (i in 0 until actualCount) {
        val kind = pool[(state.stats.wavesSpawned + i) % pool.size]
        val sx = spawnBaseX + localRng.range(-55f, 65f)
        val sy = bandCenterY + (i - (actualCount - 1) * 0.5f) * 42f + localRng.range(-18f, 18f)
        val u = makeUnit(
            state.nextUnitId++,
            eff,
            kind,
            clampf(sx, 120f, state.worldWidth - 65f),
            clampf(sy, 110f, state.worldHeight - 110f),
            if (ef == PlayableFaction.BLOODTUSK) PI.toFloat() else 0f,
            state,
        ).apply {
            order = OrderType.ATTACK_MOVE
            targetX = targetBaseX + localRng.range(-65f, 65f)
            targetY = targetBaseY + localRng.range(-85f, 85f)
        }
        state.units.add(u)
        spawnBurst(state, u.x, u.y, 6, 65f, if (ef == PlayableFaction.BLOODTUSK) 0xFFB93829L else 0xFF60A5FAL, 3f, 0.35f)
        spawned++
    }
    state.outcome = BattleOutcome.PLAYING
    state.stats.wavesSpawned++
    return spawned
}

fun stepStrategicAI(state: SimState, dt: Float) {
    val aiFaction = getEnemyFaction(state)
    val aiF = aiFaction.toFaction()
    val humanF = state.playerFaction.toFaction()
    val pers = state.aiPersonality
    val dir = if (aiFaction == PlayableFaction.BLOODTUSK) -1f else 1f
    val aiRes = state.resources.getValue(aiFaction)

    state.aiTimer -= dt
    if (state.aiTimer <= 0f) {
        state.aiTimer = when {
            pers == AiPersonality.RUSHER -> 1.9f
            pers == AiPersonality.TURTLE -> 3.1f
            state.difficulty == Difficulty.NIGHTMARE -> 2.0f
            state.difficulty == Difficulty.STORY -> 4.2f
            else -> 2.8f
        }
        val workers = state.units.filter { !it.dead && it.koTimer <= 0f && it.faction == aiF && it.kind == UnitKind.WORKER }
        val miners = workers.count { it.order == OrderType.HARVEST_MINE }
        for (w in workers) {
            if (w.order == OrderType.IDLE) {
                if (miners < 1) findNearestMine(state, w.x, w.y)?.let { assignWorkerToMine(w, it) }
                else (findNearestTree(state, w.x, w.y)?.let { assignWorkerToTree(w, it) }
                    ?: findNearestMine(state, w.x, w.y)?.let { assignWorkerToMine(w, it) })
            }
        }
        val hall = state.buildings.find { it.hp > 0f && !it.underConstruction && it.faction == aiFaction && it.kind == BuildingKind.TOWNHALL }
        if (hall != null && workers.size < 3 && hall.queue.isEmpty()) queueUnitTraining(state, hall.id, UnitKind.WORKER)

        val aiFood = getFoodStatus(state, aiFaction)
        val farmCost = BUILDING_COSTS.getValue(BuildingKind.FARM)
        if (hall != null && aiFood.used >= aiFood.cap - 2 && aiFood.cap < 36 && aiRes.gold >= farmCost.gold && aiRes.lumber >= farmCost.lumber &&
            state.buildings.none { it.hp > 0f && it.faction == aiFaction && it.underConstruction && it.kind == BuildingKind.FARM }
        ) {
            val fx = clampf(hall.x + if (aiFood.cap % 2 == 0) -90f else 90f, 90f, state.worldWidth - 90f)
            val fy = clampf(hall.y - 110f, 100f, state.worldHeight - 100f)
            if (canPlaceBuilding(state, BuildingKind.FARM, fx, fy)) {
                aiRes.gold -= farmCost.gold
                aiRes.lumber -= farmCost.lumber
                val farm = makeBuilding(state.nextBuildingId++, aiFaction, BuildingKind.FARM, fx, fy, true, false)
                state.buildings.add(farm)
                workers.firstOrNull()?.let { assignWorkerToBuild(it, farm) }
            }
        }

        val t2Threshold = if (pers == AiPersonality.TURTLE) 55f else if (pers == AiPersonality.RUSHER) 95f else 75f
        val t3Threshold = if (pers == AiPersonality.TURTLE) 115f else 140f
        if (hall != null && hall.tier == 1 && state.simTime > t2Threshold && state.difficulty != Difficulty.STORY && hall.tierUpgradeQueue == null) {
            queueTierUpgrade(state, hall.id)
        } else if (hall != null && hall.tier == 2 && state.simTime > t3Threshold && (state.difficulty == Difficulty.NIGHTMARE || pers == AiPersonality.TURTLE) && hall.tierUpgradeQueue == null) {
            queueTierUpgrade(state, hall.id)
        }

        val maxTowers = if (pers == AiPersonality.TURTLE) 3 else if (pers == AiPersonality.RUSHER) 1 else 2
        val aiTowers = state.buildings.filter { it.hp > 0f && it.faction == aiFaction && it.kind == BuildingKind.TOWER }
        val towerCost = BUILDING_COSTS.getValue(BuildingKind.TOWER)
        if (hall != null && state.simTime > (if (pers == AiPersonality.TURTLE) 25f else 45f) && aiTowers.size < maxTowers &&
            aiRes.gold >= towerCost.gold && aiRes.lumber >= towerCost.lumber &&
            state.buildings.none { it.hp > 0f && it.faction == aiFaction && it.underConstruction && it.kind == BuildingKind.TOWER }
        ) {
            val tx = clampf(hall.x + dir * 165f, 90f, state.worldWidth - 90f)
            val ty = clampf(hall.y + when (aiTowers.size) { 0 -> -120f; 1 -> 120f; else -> 0f }, 100f, state.worldHeight - 100f)
            if (canPlaceBuilding(state, BuildingKind.TOWER, tx, ty)) {
                aiRes.gold -= towerCost.gold
                aiRes.lumber -= towerCost.lumber
                val tower = makeBuilding(state.nextBuildingId++, aiFaction, BuildingKind.TOWER, tx, ty, true, false)
                state.buildings.add(tower)
                workers.firstOrNull()?.let { assignWorkerToBuild(it, tower) }
            }
        }

        if (pers == AiPersonality.TURTLE && hall != null && state.simTime > 60f) {
            val aiForge = state.buildings.find { it.hp > 0f && it.faction == aiFaction && it.kind == BuildingKind.FORGE }
            val forgeCost = BUILDING_COSTS.getValue(BuildingKind.FORGE)
            if (aiForge == null && aiRes.gold >= forgeCost.gold && aiRes.lumber >= forgeCost.lumber) {
                val fx = clampf(hall.x - dir * 110f, 90f, state.worldWidth - 90f)
                val fy = clampf(hall.y + 125f, 100f, state.worldHeight - 100f)
                if (canPlaceBuilding(state, BuildingKind.FORGE, fx, fy)) {
                    aiRes.gold -= forgeCost.gold
                    aiRes.lumber -= forgeCost.lumber
                    val forge = makeBuilding(state.nextBuildingId++, aiFaction, BuildingKind.FORGE, fx, fy, true, false)
                    state.buildings.add(forge)
                    workers.firstOrNull()?.let { assignWorkerToBuild(it, forge) }
                }
            } else if (aiForge != null && !aiForge.underConstruction && aiForge.upgradeQueue == null) {
                val upg = state.upgrades.getValue(aiFaction)
                if (upg.armor == 0) queueForgeUpgrade(state, aiForge.id, ForgeUpgradeId.ARMOR)
                else if (upg.weapons == 0) queueForgeUpgrade(state, aiForge.id, ForgeUpgradeId.WEAPONS)
            }
        }

        val barracks = state.buildings.find { it.hp > 0f && !it.underConstruction && it.faction == aiFaction && it.kind == BuildingKind.BARRACKS }
        val aiTier = getFactionTier(state, aiFaction)
        if (barracks != null && barracks.queue.size < (if (pers == AiPersonality.RUSHER) 3 else 2)) {
            val pool = if (aiFaction == PlayableFaction.BLOODTUSK) {
                if (pers == AiPersonality.RUSHER) listOf(UnitKind.GRUNT, UnitKind.RAIDER, UnitKind.GRUNT)
                else buildList {
                    addAll(listOf(UnitKind.GRUNT, UnitKind.RAIDER, UnitKind.SHAMAN))
                    if (aiTier >= 3) add(UnitKind.GOLEM)
                }
            } else {
                if (pers == AiPersonality.RUSHER) listOf(UnitKind.FOOTMAN, UnitKind.RIFLEMAN, UnitKind.FOOTMAN)
                else buildList {
                    addAll(listOf(UnitKind.FOOTMAN, UnitKind.RIFLEMAN, UnitKind.PRIEST))
                    if (aiTier >= 2) add(UnitKind.KNIGHT)
                }
            }
            val pick = pool[(state.stats.wavesSpawned + state.nextUnitId) % pool.size]
            queueUnitTraining(state, barracks.id, pick)
        }

        if (hall != null) {
            val threat = state.units.find { !it.dead && it.koTimer <= 0f && it.faction == humanF && distSq(it.x, it.y, hall.x, hall.y) < 380f * 380f }
            if (threat != null) {
                for (u in state.units) {
                    if (!u.dead && u.koTimer <= 0f && u.faction == aiF && u.kind != UnitKind.WORKER && u.order == OrderType.IDLE) {
                        u.order = OrderType.ATTACK_MOVE
                        u.targetX = threat.x
                        u.targetY = threat.y
                    }
                }
            }
        }
    }

    state.aiWaveTimer -= dt
    val baseWave = if (state.difficulty == Difficulty.NIGHTMARE) 18f else if (state.difficulty == Difficulty.STORY) 32f else 24f
    val waveInterval = if (pers == AiPersonality.RUSHER) max(12f, baseWave - 6f) else if (pers == AiPersonality.TURTLE) baseWave + 8f else baseWave
    if (state.aiWaveTimer <= 0f) {
        state.aiWaveTimer = waveInterval
        val aiBarracks = state.buildings.find { it.hp > 0f && !it.underConstruction && it.faction == aiFaction && it.kind == BuildingKind.BARRACKS } ?: return
        val targetHall = findNearestTownHall(state, state.playerFaction, aiBarracks.x, aiBarracks.y)
        val tx = targetHall?.x ?: state.watchtower.first
        val ty = targetHall?.y ?: (state.worldHeight * 0.5f)
        val stagingX = aiBarracks.x + dir * 95f
        val stagingY = aiBarracks.y
        val minSquad = if (pers == AiPersonality.TURTLE) 4 else 2
        val rallySquad = state.units.filter {
            !it.dead && it.koTimer <= 0f && it.faction == aiF && it.kind != UnitKind.WORKER &&
                it.order == OrderType.IDLE && distSq(it.x, it.y, stagingX, stagingY) < 420f * 420f
        }
        if (rallySquad.size >= minSquad) {
            for (u in rallySquad) {
                u.order = OrderType.ATTACK_MOVE
                u.targetX = tx
                u.targetY = ty
            }
            state.stats.wavesSpawned++
        }
    }
}
