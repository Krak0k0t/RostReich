package com.example.game

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

const val MAX_HERO_INVENTORY = 6
const val PARTICLE_POOL_SIZE = 160
const val TRAIL_POOL_SIZE = 160
const val SHOCKWAVE_POOL_SIZE = 24
const val FLOAT_POOL_SIZE = 56
const val PING_POOL_SIZE = 24
const val PROJECTILE_POOL_SIZE = 64
const val FOOTPRINT_POOL_SIZE = 120
const val EXPLORED_CELL_SIZE = 64f

val DEFAULT_TUNING = TuningParams()

data class BuildingCostSpec(
    val gold: Int,
    val lumber: Int,
    val buildTime: Float,
    val hp: Float,
    val radius: Float,
)

data class TierCostSpec(
    val gold: Int,
    val lumber: Int,
    val researchTime: Float,
    val hpBonus: Float,
)

data class UnitCostSpec(
    val gold: Int,
    val lumber: Int,
    val trainTime: Float,
)

data class ForgeUpgradeCostSpec(
    val gold: Int,
    val lumber: Int,
    val researchTime: Float,
)

data class MercCostSpec(
    val gold: Int,
    val food: Int,
)

val BUILDING_COSTS: Map<BuildingKind, BuildingCostSpec> = mapOf(
    BuildingKind.TOWNHALL to BuildingCostSpec(220, 120, 9.0f, 960f, 44f),
    BuildingKind.BARRACKS to BuildingCostSpec(120, 75, 6.5f, 640f, 36f),
    BuildingKind.TOWER to BuildingCostSpec(85, 55, 5.0f, 440f, 26f),
    BuildingKind.FORGE to BuildingCostSpec(110, 70, 5.5f, 560f, 34f),
    BuildingKind.FARM to BuildingCostSpec(65, 25, 4.0f, 320f, 24f),
    BuildingKind.ALTAR to BuildingCostSpec(145, 85, 6.0f, 620f, 34f),
    BuildingKind.WALL to BuildingCostSpec(25, 35, 2.6f, 580f, 22f),
)

val TOWN_HALL_TIERS: Map<Int, TierCostSpec> = mapOf(
    2 to TierCostSpec(180, 110, 9.0f, 280f),
    3 to TierCostSpec(260, 160, 11.0f, 360f),
)

val MERCHANT_ITEMS: Map<MerchantItemId, Int> = mapOf(
    MerchantItemId.PORTAL to 115,
    MerchantItemId.HEAL_SCROLL to 85,
    MerchantItemId.SPEED_SCROLL to 75,
    MerchantItemId.BOOTS to 95,
    MerchantItemId.POTION_HP to 55,
)

val MERCENARY_COSTS: Map<UnitKind, MercCostSpec> = mapOf(
    UnitKind.MERC_HEAVY to MercCostSpec(110, 1),
    UnitKind.MERC_RANGED to MercCostSpec(120, 1),
)

val FORGE_UPGRADES: Map<ForgeUpgradeId, ForgeUpgradeCostSpec> = mapOf(
    ForgeUpgradeId.ARMOR to ForgeUpgradeCostSpec(100, 60, 7.0f),
    ForgeUpgradeId.WEAPONS to ForgeUpgradeCostSpec(110, 65, 7.0f),
    ForgeUpgradeId.CLERICS to ForgeUpgradeCostSpec(95, 75, 7.0f),
)

val FORMATION_CYCLE: List<FormationKind> = listOf(FormationKind.LINE, FormationKind.WEDGE, FormationKind.SPREAD)
val WEATHER_CYCLE: List<WeatherType> = listOf(WeatherType.CLEAR, WeatherType.RAIN, WeatherType.SNOW, WeatherType.WIND)
val STANCE_CYCLE: List<UnitStance> = listOf(UnitStance.AGGRESSIVE, UnitStance.DEFENSIVE, UnitStance.NEUTRAL)

val UNIT_COSTS: Map<UnitKind, UnitCostSpec> = mapOf(
    UnitKind.PALADIN to UnitCostSpec(0, 0, 8f),
    UnitKind.ARCHMAGE to UnitCostSpec(185, 55, 7.5f),
    UnitKind.RANGER to UnitCostSpec(160, 50, 6.5f),
    UnitKind.WORKER to UnitCostSpec(45, 0, 3.4f),
    UnitKind.FOOTMAN to UnitCostSpec(75, 20, 4.4f),
    UnitKind.RIFLEMAN to UnitCostSpec(85, 30, 4.8f),
    UnitKind.PRIEST to UnitCostSpec(90, 35, 5.2f),
    UnitKind.SORCERESS to UnitCostSpec(105, 45, 5.2f),
    UnitKind.KNIGHT to UnitCostSpec(145, 45, 5.8f),
    UnitKind.GRYPHON to UnitCostSpec(180, 70, 6.4f),
    UnitKind.BALLISTA to UnitCostSpec(135, 65, 6.2f),
    UnitKind.GRUNT to UnitCostSpec(75, 20, 4.4f),
    UnitKind.RAIDER to UnitCostSpec(95, 35, 5.2f),
    UnitKind.SHAMAN to UnitCostSpec(90, 35, 5.2f),
    UnitKind.WARBOSS to UnitCostSpec(0, 0, 10f),
    UnitKind.WOLF to UnitCostSpec(0, 0, 4f),
    UnitKind.BOAR to UnitCostSpec(0, 0, 4f),
    UnitKind.GOLEM to UnitCostSpec(0, 0, 6f),
    UnitKind.MERC_HEAVY to UnitCostSpec(110, 0, 0f),
    UnitKind.MERC_RANGED to UnitCostSpec(120, 0, 0f),
    UnitKind.DRAGON to UnitCostSpec(0, 0, 10f),
)

val UNIT_FOOD_COST: Map<UnitKind, Int> = mapOf(
    UnitKind.PALADIN to 0,
    UnitKind.ARCHMAGE to 0,
    UnitKind.RANGER to 1,
    UnitKind.WORKER to 1,
    UnitKind.FOOTMAN to 1,
    UnitKind.RIFLEMAN to 1,
    UnitKind.PRIEST to 1,
    UnitKind.SORCERESS to 1,
    UnitKind.KNIGHT to 2,
    UnitKind.GRYPHON to 2,
    UnitKind.BALLISTA to 2,
    UnitKind.GRUNT to 1,
    UnitKind.RAIDER to 2,
    UnitKind.SHAMAN to 1,
    UnitKind.WARBOSS to 0,
    UnitKind.WOLF to 0,
    UnitKind.BOAR to 0,
    UnitKind.GOLEM to 0,
    UnitKind.MERC_HEAVY to 1,
    UnitKind.MERC_RANGED to 1,
    UnitKind.DRAGON to 0,
)

fun PlayableFaction.toFaction(): Faction =
    if (this == PlayableFaction.ALLIANCE) Faction.ALLIANCE else Faction.BLOODTUSK

fun Faction.toPlayableOrNull(): PlayableFaction? = when (this) {
    Faction.ALLIANCE -> PlayableFaction.ALLIANCE
    Faction.BLOODTUSK -> PlayableFaction.BLOODTUSK
    Faction.NEUTRAL -> null
}

fun lerpf(a: Float, b: Float, t: Float): Float = a + (b - a) * t
fun clampf(v: Float, min: Float, max: Float): Float = if (v < min) min else if (v > max) max else v
fun distSq(ax: Float, ay: Float, bx: Float, by: Float): Float {
    val dx = ax - bx
    val dy = ay - by
    return dx * dx + dy * dy
}

fun getBuildingDisplayName(faction: PlayableFaction, kind: BuildingKind): String {
    if (faction == PlayableFaction.ALLIANCE) {
        return when (kind) {
            BuildingKind.TOWNHALL -> "Hanseatic Rathouse"
            BuildingKind.BARRACKS -> "Nordmark Barracks"
            BuildingKind.FORGE -> "Nordmark Forge"
            BuildingKind.FARM -> "Fachwerk Homestead"
            BuildingKind.ALTAR -> "Chapter Chapel"
            BuildingKind.WALL -> "Palisade Wall"
            BuildingKind.TOWER -> "Watchtower"
        }
    }
    return when (kind) {
        BuildingKind.TOWNHALL -> "Ducal Keep"
        BuildingKind.BARRACKS -> "Söldner Hall"
        BuildingKind.FORGE -> "Schwarzwald Armorer"
        BuildingKind.FARM -> "Black Forest Croft"
        BuildingKind.ALTAR -> "War Chapel"
        BuildingKind.WALL -> "Timber Barricade"
        BuildingKind.TOWER -> "Bastion Tower"
    }
}

fun makeBuilding(
    id: Int,
    faction: PlayableFaction,
    kind: BuildingKind,
    x: Float,
    y: Float,
    underConstruction: Boolean = false,
    isMainBase: Boolean = false,
): Building {
    val cfg = BUILDING_COSTS.getValue(kind)
    val dir = if (faction == PlayableFaction.ALLIANCE) 1f else -1f
    return Building(
        id = id,
        faction = faction,
        kind = kind,
        name = getBuildingDisplayName(faction, kind),
        x = x,
        y = y,
        radius = cfg.radius,
        hp = if (underConstruction) (cfg.hp * 0.25f).roundToInt().toFloat() else cfg.hp,
        maxHp = cfg.hp,
        selected = false,
        underConstruction = underConstruction,
        buildProgress = if (underConstruction) 0.1f else 1f,
        attackTimer = 0f,
        hitFlashTimer = 0f,
        rallyX = x + dir * 72f,
        rallyY = y + 48f,
        isMainBase = isMainBase,
    )
}

private data class UnitBaseStat(
    val name: String,
    val isHero: Boolean,
    val hp: Float,
    val mana: Float,
    val range: Float,
    val radius: Float,
    val isFlying: Boolean = false,
)

fun makeUnit(
    id: Int,
    faction: Faction,
    kind: UnitKind,
    x: Float,
    y: Float,
    facing: Float,
    state: SimState? = null,
): Unit {
    val cfg = when (kind) {
        UnitKind.PALADIN -> UnitBaseStat("Markgraf Aldric", true, 520f, 150f, 48f, 18f)
        UnitKind.ARCHMAGE -> UnitBaseStat(if (faction == Faction.BLOODTUSK) "Bruder Konrad" else "Hofmagister Aurelia", true, 410f, 190f, 235f, 16f)
        UnitKind.RANGER -> UnitBaseStat("Reichsjäger", true, 360f, 120f, 245f, 15f)
        UnitKind.FOOTMAN -> UnitBaseStat("Landsknecht", false, 340f, 0f, 42f, 15f)
        UnitKind.RIFLEMAN -> UnitBaseStat("Arkebusier", false, 135f, 0f, 225f, 13f)
        UnitKind.PRIEST -> UnitBaseStat("Feldmedikus", false, 145f, 120f, 235f, 13f)
        UnitKind.SORCERESS -> UnitBaseStat("Alchimistin", false, 165f, 130f, 225f, 13f)
        UnitKind.KNIGHT -> UnitBaseStat("Imperial Knight", false, 435f, 0f, 46f, 17f)
        UnitKind.GRYPHON -> UnitBaseStat("Falconer Knight", false, 330f, 0f, 215f, 17f, isFlying = true)
        UnitKind.BALLISTA -> UnitBaseStat("Siege Ballista", false, 210f, 0f, 275f, 17f)
        UnitKind.WORKER -> UnitBaseStat(if (faction == Faction.ALLIANCE) "Peasant" else "Fronarbeiter", false, 110f, 0f, 34f, 12f)
        UnitKind.GRUNT -> UnitBaseStat("Schwarzwald Söldner", false, 265f, 0f, 44f, 15f)
        UnitKind.RAIDER -> UnitBaseStat("Black Hussar", false, 210f, 0f, 46f, 16f)
        UnitKind.SHAMAN -> UnitBaseStat("Field Chaplain", false, 160f, 120f, 200f, 13f)
        UnitKind.WARBOSS -> UnitBaseStat("Graf Wolfhart", false, 1450f, 0f, 64f, 24f)
        UnitKind.WOLF -> UnitBaseStat("Feral Timber Wolf", false, 145f, 0f, 38f, 14f)
        UnitKind.BOAR -> UnitBaseStat("Razorback Boar", false, 175f, 0f, 40f, 15f)
        UnitKind.GOLEM -> UnitBaseStat(if (faction == Faction.BLOODTUSK) "Iron Colossus" else "Stone Watchman", false, 390f, 0f, 46f, 20f)
        UnitKind.MERC_HEAVY -> UnitBaseStat("Swiss Halberdier", false, 440f, 0f, 46f, 16f)
        UnitKind.MERC_RANGED -> UnitBaseStat("Bohemian Crossbowman", false, 235f, 0f, 250f, 13f)
        UnitKind.DRAGON -> UnitBaseStat("Elder Lindwurm", false, 1150f, 0f, 200f, 24f, isFlying = true)
    }
    var maxHp = cfg.hp
    var range = cfg.range
    val pf = faction.toPlayableOrNull()
    if (state != null && pf != null) {
        val upg = state.upgrades[pf]
        if (upg != null) {
            if (upg.armor > 0 && (kind == UnitKind.PALADIN || kind == UnitKind.FOOTMAN || kind == UnitKind.KNIGHT || kind == UnitKind.GRUNT)) {
                maxHp += 65f
            }
            if (upg.weapons > 0 && (kind == UnitKind.RIFLEMAN || kind == UnitKind.RANGER || kind == UnitKind.BALLISTA || kind == UnitKind.GRYPHON)) {
                range += 28f
            }
        }
    }
    return Unit(
        id = id,
        name = cfg.name,
        faction = faction,
        kind = kind,
        isHero = cfg.isHero,
        x = x,
        y = y,
        facing = facing,
        radius = cfg.radius,
        hp = maxHp,
        maxHp = maxHp,
        mana = cfg.mana,
        maxMana = cfg.mana,
        range = range,
        walkPhase = ((id * 0.87) % (PI * 2)).toFloat(),
        isFlying = cfg.isFlying,
        bossSpecialTimer = 4.5f,
    )
}

fun pushEvent(state: SimState, type: SimEventType, x: Float? = null, y: Float? = null, weight: Float = 1f) {
    state.events.add(SimEvent(type, x, y, weight))
}

fun spawnParticle(state: SimState, x: Float, y: Float, vx: Float, vy: Float, size: Float, color: Long, maxLife: Float) {
    val p = state.particles[state.particleCursor]
    state.particleCursor = (state.particleCursor + 1) % state.particles.size
    p.active = true
    p.x = x
    p.y = y
    p.vx = vx
    p.vy = vy
    p.size = size
    p.color = color
    p.life = maxLife
    p.maxLife = maxLife
}

fun spawnBurst(state: SimState, x: Float, y: Float, count: Int, speed: Float, color: Long, size: Float, life: Float) {
    for (i in 0 until count) {
        val angle = (i.toFloat() / count) * (PI.toFloat() * 2f) + (state.simTime * 3.7f + i) * 0.45f
        val spd = speed * (0.55f + ((i * 37) % 10) / 14f)
        spawnParticle(state, x, y, cos(angle) * spd, sin(angle) * spd - 14f, size, color, life)
    }
}

fun spawnFloat(state: SimState, x: Float, y: Float, text: String, color: Long) {
    val f = state.floatingNumbers[state.floatCursor]
    state.floatCursor = (state.floatCursor + 1) % state.floatingNumbers.size
    f.active = true
    f.x = x
    f.y = y
    f.text = text
    f.color = color
    f.life = 0.78f
    f.maxLife = 0.78f
}

fun spawnPing(state: SimState, x: Float, y: Float, kind: String) {
    val p = state.pings[state.pingCursor]
    state.pingCursor = (state.pingCursor + 1) % state.pings.size
    p.active = true
    p.x = x
    p.y = y
    p.kind = kind
    p.life = 0.58f
    p.maxLife = 0.58f
}

fun spawnTrail(state: SimState, x: Float, y: Float, size: Float, color: Long, maxLife: Float) {
    val t = state.trails[state.trailCursor]
    state.trailCursor = (state.trailCursor + 1) % state.trails.size
    t.active = true
    t.x = x
    t.y = y
    t.size = size
    t.color = color
    t.life = maxLife
    t.maxLife = maxLife
}

fun spawnShockwave(state: SimState, x: Float, y: Float, maxRadius: Float, color: Long, maxLife: Float) {
    val sw = state.shockwaves[state.shockwaveCursor]
    state.shockwaveCursor = (state.shockwaveCursor + 1) % state.shockwaves.size
    sw.active = true
    sw.x = x
    sw.y = y
    sw.radius = 10f
    sw.maxRadius = maxRadius
    sw.color = color
    sw.life = maxLife
    sw.maxLife = maxLife
}

fun spawnFootprint(state: SimState, x: Float, y: Float, angle: Float) {
    val fp = state.footprints[state.footprintCursor]
    state.footprintCursor = (state.footprintCursor + 1) % state.footprints.size
    fp.active = true
    fp.x = x
    fp.y = y
    fp.angle = angle
    fp.life = 4.5f
    fp.maxLife = 4.5f
}

fun spawnProjectile(
    state: SimState,
    faction: Faction,
    x: Float,
    y: Float,
    targetUnit: Unit?,
    targetBuilding: Building?,
    damage: Float,
    color: Long,
    splashRadius: Float = 0f,
    buildingMult: Float = 1f,
    slowSec: Float = 0f,
) {
    for (p in state.projectiles) {
        if (p.active) continue
        val tx = targetUnit?.x ?: targetBuilding?.x ?: (x + 40f)
        val ty = targetUnit?.y ?: targetBuilding?.y ?: y
        val ang = atan2(ty - y, tx - x)
        val speed = 560f
        p.active = true
        p.faction = faction
        p.x = x
        p.y = y
        p.vx = cos(ang) * speed
        p.vy = sin(ang) * speed
        p.targetUnitId = targetUnit?.id ?: -1
        p.targetBuildingId = targetBuilding?.id ?: -1
        p.damage = damage
        p.color = color
        p.life = 0.95f
        p.splashRadius = splashRadius
        p.buildingMult = buildingMult
        p.slowSec = slowSec
        return
    }
}
