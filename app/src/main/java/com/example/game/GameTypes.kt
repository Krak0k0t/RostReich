package com.example.game

enum class Faction { ALLIANCE, BLOODTUSK, NEUTRAL }
enum class PlayableFaction { ALLIANCE, BLOODTUSK }

enum class UnitKind {
    PALADIN, ARCHMAGE, RANGER, FOOTMAN, RIFLEMAN, PRIEST, SORCERESS, KNIGHT, GRYPHON, BALLISTA,
    WORKER, GRUNT, RAIDER, SHAMAN, WARBOSS, WOLF, BOAR, GOLEM, MERC_HEAVY, MERC_RANGED, DRAGON
}

enum class BuildingKind { TOWNHALL, BARRACKS, TOWER, FORGE, FARM, ALTAR, WALL }
enum class ForgeUpgradeId { ARMOR, WEAPONS, CLERICS }
enum class FormationKind { LINE, WEDGE, SPREAD }

enum class TreeSpecies { PINE, OAK, WILLOW, BIRCH, ASH, CYPRESS, DEADWOOD, AUTUMN_OAK }
enum class RuinKind { ARCH, TOWER_RUIN, WALL_RUIN, OBELISK, WAGON }
enum class BushKind { FERN, BERRY, REED, FLOWER, MUSHROOM, HEATHER }
enum class WeatherType { CLEAR, RAIN, SNOW, WIND }

enum class LootKind { RING, BOOTS, ORB, POTION_HP, POTION_MANA, SPEED_SCROLL, CROWN, HALBERD }
enum class BattleRank { S, A, B }
enum class GraphicsQuality { LOW, MEDIUM, HIGH, ULTRA }
enum class GameMode { CAMPAIGN, SKIRMISH }
enum class AiPersonality { BALANCED, RUSHER, TURTLE }
enum class SkirmishResources { STANDARD, RICH, DEATHMATCH }
enum class Difficulty { STORY, TACTICIAN, NIGHTMARE }
enum class BattleOutcome { PLAYING, VICTORY, DEFEAT }

enum class OrderType {
    IDLE, MOVE, ATTACK_MOVE, ATTACK_UNIT, ATTACK_BUILDING, HOLD, HARVEST_MINE, HARVEST_TREE, BUILD, REPAIR, PATROL
}

enum class WorkerPhase {
    IDLE, TO_MINE, MINING, TO_TREE, CHOPPING, RETURNING, TO_BUILD, BUILDING, TO_REPAIR, REPAIRING
}

enum class AttackPhase { READY, WINDUP, RECOVER }
enum class UnitStance { NEUTRAL, DEFENSIVE, AGGRESSIVE }
enum class CameraMode { CHARACTER, FREE_CAM }

enum class MerchantItemId { PORTAL, HEAL_SCROLL, SPEED_SCROLL, BOOTS, POTION_HP }

enum class MapId(val id: String) {
    DUSKWOOD_FORD("duskwood-ford"),
    MOONWELL_GLADE("moonwell-glade"),
    IRONCRAG_PASS("ironcrag-pass"),
    ASHEN_MIRE("ashen-mire"),
    BLOODTUSK_CITADEL("bloodtusk-citadel");

    companion object {
        fun fromId(raw: String?): MapId = entries.find { it.id == raw } ?: DUSKWOOD_FORD
    }
}

enum class BiomeId { DUSKWOOD, GLADE, HIGHLANDS, MIRE, CITADEL }

data class SkirmishConfig(
    val playerFaction: PlayableFaction = PlayableFaction.ALLIANCE,
    val aiPersonality: AiPersonality = AiPersonality.BALANCED,
    val startingResources: SkirmishResources = SkirmishResources.STANDARD,
    val fogEnabled: Boolean = true,
    val gameSpeed: Float = 1f,
)

data class SavedHeroEntry(
    val level: Int = 1,
    val xp: Int = 0,
    val xpToNext: Int = 100,
    val inventory: List<LootKind> = emptyList(),
)

data class HeroCarryover(
    val paladin: SavedHeroEntry? = null,
    val archmage: SavedHeroEntry? = null,
    val warboss: SavedHeroEntry? = null,
)

data class TuningParams(
    val unitMoveSpeed: Float = 138f,
    val heroMoveSpeed: Float = 156f,
    val raiderMoveSpeed: Float = 168f,
    val attackWindupSec: Float = 0.16f,
    val meleeCooldownSec: Float = 0.85f,
    val rangedCooldownSec: Float = 1.05f,
    val aggroRadius: Float = 235f,
    val separationRadius: Float = 30f,
    val separationStrength: Float = 150f,
    val footmanDamage: Float = 24f,
    val riflemanDamage: Float = 30f,
    val paladinDamage: Float = 38f,
    val gruntDamage: Float = 22f,
    val raiderDamage: Float = 26f,
    val shamanDamage: Float = 19f,
    val dayVisionRadius: Float = 265f,
    val nightVisionRadius: Float = 160f,
    val brazierVisionRadius: Float = 195f,
    val hitFlashSec: Float = 0.055f,
    val knockbackImpulse: Float = 44f,
    val cameraPanSpeed: Float = 880f,
)

data class LootDrop(
    val id: Int,
    val kind: LootKind,
    val x: Float,
    val y: Float,
    var pulse: Float = 0f,
    var life: Float = 90f,
)

data class Unit(
    val id: Int,
    var name: String,
    val faction: Faction,
    val kind: UnitKind,
    val isHero: Boolean,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facing: Float = 0f,
    var radius: Float = 16f,
    var hp: Float,
    var maxHp: Float,
    var mana: Float = 0f,
    var maxMana: Float = 0f,
    var range: Float = 38f,
    var selected: Boolean = false,
    var controlGroup: Int? = null,
    var order: OrderType = OrderType.IDLE,
    var targetX: Float = x,
    var targetY: Float = y,
    var targetUnitId: Int? = null,
    var targetBuildingId: Int? = null,
    var attackPhase: AttackPhase = AttackPhase.READY,
    var phaseTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var stunTimer: Float = 0f,
    var swingAnimTimer: Float = 0f,
    var walkPhase: Float = 0f,
    var koTimer: Float = 0f,
    var dead: Boolean = false,
    var qCooldown: Float = 0f,
    var wCooldown: Float = 0f,
    var dCooldown: Float = 0f,
    var level: Int = 1,
    var xp: Int = 0,
    var xpToNext: Int = 100,
    val inventory: MutableList<LootKind> = mutableListOf(),
    var invulnTimer: Float = 0f,
    var blessingTimer: Float = 0f,
    var slowTimer: Float = 0f,
    var bloodlustTimer: Float = 0f,
    var militiaTimer: Float = 0f,
    var bossEnraged: Boolean = false,
    var summonedByBoss: Boolean = false,
    var isFlying: Boolean = false,
    var stealthed: Boolean = false,
    var polymorphTimer: Float = 0f,
    var innerFireTimer: Float = 0f,
    var patrolAx: Float = 0f,
    var patrolAy: Float = 0f,
    var patrolBx: Float = 0f,
    var patrolBy: Float = 0f,
    var patrolForward: Boolean = true,
    var repairTargetId: Int? = null,
    var kills: Int = 0,
    var healCount: Int = 0,
    var rank: Int = 0,
    var squashX: Float = 1f,
    var squashY: Float = 1f,
    var leapTimer: Float = 0f,
    var leapCooldown: Float = 0f,
    var bossSpecialTimer: Float = 0f,
    var bossWindupTimer: Float = 0f,
    var bossTargetX: Float = 0f,
    var bossTargetY: Float = 0f,
    var workerPhase: WorkerPhase = WorkerPhase.IDLE,
    var carryKind: String? = null,
    var carryAmount: Int = 0,
    var harvestTargetId: Int? = null,
    var buildTargetId: Int? = null,
    var harvestTimer: Float = 0f,
    var homeX: Float = x,
    var homeY: Float = y,
    var stance: UnitStance = UnitStance.AGGRESSIVE,
    var guardX: Float = x,
    var guardY: Float = y,
    var footprintTimer: Float = 0f,
    var whirlwindTimer: Float = 0f,
    var flankShockTimer: Float = 0f,
)

data class ProductionItem(
    val unitKind: UnitKind,
    var remaining: Float,
    val total: Float,
)

data class UpgradeQueueItem(
    val id: ForgeUpgradeId,
    var remaining: Float,
    val total: Float,
)

data class TierUpgradeQueueItem(
    val targetTier: Int,
    var remaining: Float,
    val total: Float,
)

data class Building(
    val id: Int,
    val faction: PlayableFaction,
    val kind: BuildingKind,
    var name: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    var hp: Float,
    var maxHp: Float,
    var selected: Boolean = false,
    var underConstruction: Boolean = false,
    var buildProgress: Float = 1f,
    var attackTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var rallyX: Float = x,
    var rallyY: Float = y + 60f,
    val queue: MutableList<ProductionItem> = mutableListOf(),
    var upgradeQueue: UpgradeQueueItem? = null,
    var tier: Int = 1,
    var tierUpgradeQueue: TierUpgradeQueueItem? = null,
    var isMainBase: Boolean = false,
)

data class MerchantShop(val x: Float, val y: Float, val radius: Float, var pulse: Float = 0f)
data class BlizzardZone(val x: Float, val y: Float, val radius: Float, var remaining: Float, var tickTimer: Float, val faction: Faction)
data class HealingTotemZone(val x: Float, val y: Float, val radius: Float, var remaining: Float, var tickTimer: Float, val faction: Faction)
data class MercenaryCamp(val x: Float, val y: Float, val radius: Float)
data class ManaFountain(val x: Float, val y: Float, val radius: Float, var pulse: Float = 0f)
data class DragonLair(val x: Float, val y: Float, val radius: Float)
data class GoldMine(val id: Int, val x: Float, val y: Float, var gold: Int, val maxGold: Int, val radius: Float)

data class Projectile(
    var active: Boolean = false,
    var faction: Faction = Faction.ALLIANCE,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var targetUnitId: Int = -1,
    var targetBuildingId: Int = -1,
    var damage: Float = 0f,
    var color: Long = 0xFFFDE047L,
    var life: Float = 0f,
    var splashRadius: Float = 0f,
    var buildingMult: Float = 1f,
    var slowSec: Float = 0f,
)

data class Particle(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var size: Float = 3f,
    var color: Long = 0xFFFFFFFFL,
    var life: Float = 0f,
    var maxLife: Float = 1f,
)

data class FloatingNumber(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var text: String = "",
    var color: Long = 0xFFFFFFFFL,
    var life: Float = 0f,
    var maxLife: Float = 1f,
)

data class MovePing(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var kind: String = "move",
    var life: Float = 0f,
    var maxLife: Float = 0.6f,
)

data class TrailPoint(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var size: Float = 4f,
    var color: Long = 0xFFFFFFFFL,
    var life: Float = 0f,
    var maxLife: Float = 0.4f,
)

data class Shockwave(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var radius: Float = 10f,
    var maxRadius: Float = 100f,
    var color: Long = 0xFFFFFFFFL,
    var life: Float = 0f,
    var maxLife: Float = 0.4f,
)

data class Footprint(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var angle: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 3.5f,
)

data class Brazier(val id: String, val x: Float, val y: Float, var lit: Boolean, val radius: Float)
data class TreeProp(val id: Int, val x: Float, val y: Float, val scale: Float, val variant: Int, val species: TreeSpecies, var lumber: Int, val maxLumber: Int, var shakeTimer: Float = 0f)
data class BushProp(val x: Float, val y: Float, val scale: Float, val kind: BushKind, val variant: Int)
data class RockProp(val x: Float, val y: Float, val scale: Float, val variant: Int, val isRunestone: Boolean = false, val isCrystal: Boolean = false)
data class RuinProp(val x: Float, val y: Float, val kind: RuinKind, val scale: Float, val variant: Int, val angle: Float = 0f)

enum class SimEventType {
    SELECT, ORDER_MOVE, ORDER_ATTACK, MELEE_HIT, RANGED_SHOT, SPELL_LIGHT, SPELL_SLAM,
    LEAP, UNIT_KO, TIME_SHIFT, BUILD_DONE, HEAL_MEND, THUNDER, HORN_ALERT, UPGRADE_DONE,
    PACT_SUMMON, RANK_UP, BOSS_SLAM, LEVEL_UP, DIVINE_SHIELD, LOOT_PICKUP, BLOODLUST,
    MILITIA_HORN, BOSS_ENRAGE, TIER_UP, POLYMORPH, BLIZZARD, TOWN_PORTAL, HERO_REVIVE,
    QUEST_COMPLETE, WHIRLWIND, TOTEM_HEAL, MERC_HIRE, BOSS_SPOTTED, SIEGE_BELL
}

data class SimEvent(
    val type: SimEventType,
    val x: Float? = null,
    val y: Float? = null,
    val weight: Float = 1f,
)

data class MissionQuest(
    val id: String,
    val kind: String,
    val titleKey: String,
    var progress: Int,
    val target: Int,
    var completed: Boolean = false,
    val rewardGold: Int = 0,
    val rewardLumber: Int = 0,
    val rewardXp: Int = 0,
)

data class FactionResources(var gold: Float, var lumber: Float)

data class FactionUpgrades(var armor: Int = 0, var weapons: Int = 0, var clerics: Int = 0)

data class ShrineState(val x: Float, val y: Float, var owner: Faction = Faction.NEUTRAL, var pulse: Float = 0f, var captureProgress: Float = 0f)
data class RevivingHeroState(val kind: UnitKind, var remaining: Float, val total: Float)
data class PortalChannelState(var remaining: Float, val total: Float, val targetX: Float, val targetY: Float)

data class DirectHeroInput(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val speedScale: Float = 1f,
    val moving: Boolean = false,
    val facing: Float? = null,
    val unitIds: List<Int>? = null,
)

data class SimStats(
    var ordersIssued: Int = 0,
    var damageDealt: Float = 0f,
    var enemiesDefeated: Int = 0,
    var alliesLost: Int = 0,
    var wavesSpawned: Int = 0,
    var goldGathered: Int = 0,
    var lumberGathered: Int = 0,
    var creepsKilled: Int = 0,
)

class SimState(
    val mapId: MapId,
    val biome: BiomeId,
    var outcome: BattleOutcome = BattleOutcome.PLAYING,
    val playerFaction: PlayableFaction = PlayableFaction.ALLIANCE,
    val gameMode: GameMode = GameMode.CAMPAIGN,
    val aiPersonality: AiPersonality = AiPersonality.BALANCED,
    val fogEnabled: Boolean = true,
    val heroCarryover: HeroCarryover? = null,
    var directHeroInput: DirectHeroInput? = null,
    val worldWidth: Float,
    val worldHeight: Float,
    var simTime: Float = 0f,
    var difficulty: Difficulty = Difficulty.TACTICIAN,
    var nightMix: Float = 0f,
    var targetNightMix: Float = 0f,
    var autoCycle: Boolean = false,
    var cycleTimer: Float = 0f,
    var weather: WeatherType = WeatherType.CLEAR,
    var windStrength: Float = 0f,
    var lightningFlashTimer: Float = 0f,
    var lightningTimer: Float = 12f,
    var formation: FormationKind = FormationKind.LINE,
    val upgrades: MutableMap<PlayableFaction, FactionUpgrades>,
    var pactCharges: Int = 0,
    var callToArmsCooldown: Float = 0f,
    var baseAlertTimer: Float = 0f,
    var baseAlertCooldown: Float = 0f,
    var baseAlertX: Float = 0f,
    var baseAlertY: Float = 0f,
    var bossAlertTimer: Float = 0f,
    var bossAlertCooldown: Float = 0f,
    var bossAlertX: Float = 0f,
    var bossAlertY: Float = 0f,
    val spottedBossIds: MutableList<Int> = mutableListOf(),
    var skirmishX: Float = 0f,
    var skirmishY: Float = 0f,
    var skirmishTimer: Float = 0f,
    var brazierFuelTimer: Float = 0f,
    var hitstopTimer: Float = 0f,
    var cameraTrauma: Float = 0f,
    var shakeKickX: Float = 0f,
    var shakeKickY: Float = 0f,
    val resources: MutableMap<PlayableFaction, FactionResources>,
    val units: MutableList<Unit> = mutableListOf(),
    var nextUnitId: Int = 1,
    val buildings: MutableList<Building> = mutableListOf(),
    var nextBuildingId: Int = 1,
    val lootDrops: MutableList<LootDrop> = mutableListOf(),
    var nextLootId: Int = 1,
    val goldMines: MutableList<GoldMine> = mutableListOf(),
    val exploredGrid: ByteArray,
    val exploredCols: Int,
    val exploredRows: Int,
    val exploredCellSize: Float,
    var aiTimer: Float = 0f,
    var aiWaveTimer: Float = 0f,
    val braziers: MutableList<Brazier> = mutableListOf(),
    val shrine: ShrineState,
    val watchtower: Pair<Float, Float>,
    val merchant: MerchantShop,
    val mercCamp: MercenaryCamp,
    val manaFountain: ManaFountain,
    val dragonLair: DragonLair,
    var mercenariesHired: Int = 0,
    var dragonSlain: Boolean = false,
    var merchantVisited: Boolean = false,
    var elderCreepsSlain: Int = 0,
    var beastsSlain: Int = 0,
    var discoveredRunes: Int = 0,
    val unlockedLoreIds: MutableList<String> = mutableListOf(),
    var proceduralQuestsSpawned: Boolean = false,
    val matchSeed: Int = 1337,
    var watchfireMoraleActive: Boolean = false,
    val quests: MutableList<MissionQuest> = mutableListOf(),
    val blizzards: MutableList<BlizzardZone> = mutableListOf(),
    val healingTotems: MutableList<HealingTotemZone> = mutableListOf(),
    var revivingHero: RevivingHeroState? = null,
    var portalChannel: PortalChannelState? = null,
    val trees: MutableList<TreeProp> = mutableListOf(),
    val bushes: MutableList<BushProp> = mutableListOf(),
    val rocks: MutableList<RockProp> = mutableListOf(),
    val ruins: MutableList<RuinProp> = mutableListOf(),
    val projectiles: MutableList<Projectile> = MutableList(120) { Projectile() },
    val particles: MutableList<Particle> = MutableList(360) { Particle() },
    var particleCursor: Int = 0,
    val trails: MutableList<TrailPoint> = MutableList(260) { TrailPoint() },
    var trailCursor: Int = 0,
    val shockwaves: MutableList<Shockwave> = MutableList(48) { Shockwave() },
    var shockwaveCursor: Int = 0,
    val floatingNumbers: MutableList<FloatingNumber> = MutableList(80) { FloatingNumber() },
    var floatCursor: Int = 0,
    val pings: MutableList<MovePing> = MutableList(24) { MovePing() },
    var pingCursor: Int = 0,
    val footprints: MutableList<Footprint> = MutableList(260) { Footprint() },
    var footprintCursor: Int = 0,
    val events: MutableList<SimEvent> = mutableListOf(),
    val stats: SimStats = SimStats(),
)

data class CameraState(
    var x: Float = 860f,
    var y: Float = 2400f,
    var zoom: Float = 0.85f,
    var yaw: Float = 0f,
    var pitch: Float = 0.25f,
)
