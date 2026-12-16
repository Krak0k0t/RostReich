package com.example.i18n

import com.example.game.FormationKind
import com.example.game.KeybindAction
import com.example.game.MapId
import com.example.game.RewardRelicId
import com.example.game.WeatherType

enum class LangCode(val code: String, val label: String, val rtl: Boolean = false) {
    EN("en", "English"),
    FR("fr", "Français"),
    DE("de", "Deutsch"),
    ES("es", "Español"),
    PT("pt", "Português"),
    ZH("zh", "中文"),
    AR("ar", "العربية", rtl = true),
    UK("uk", "Українська"),
    RU("ru", "Русский"),
    JA("ja", "日本語"),
    PL("pl", "Polski"),
    IT("it", "Italiano"),
    VI("vi", "Tiếng Việt"),
    FA("fa", "فارسی", rtl = true),
    ELVISH("elvish", "Latina (Classic)"),
    ORCISH("orcish", "Plattdüütsch");

    companion object {
        fun fromCode(raw: String?): LangCode = entries.find { it.code == raw } ?: EN
    }
}

data class ChronicleEntry(val id: String, val title: String, val year: String, val body: String)

data class CoreUiStrings(
    val subtitle: String,
    val playBattle: String,
    val resumeBattle: String,
    val newBattle: String,
    val mainMenu: String,
    val difficulty: String,
    val diffStory: String,
    val diffTactician: String,
    val diffNightmare: String,
    val day: String,
    val night: String,
    val dayBonus: String,
    val nightBonus: String,
    val reset: String,
    val tuning: String,
    val styleBoard: String,
    val fullscreen: String,
    val exitFullscreen: String,
    val music: String,
    val atkMove: String,
    val stop: String,
    val leap: String,
    val holyLight: String,
    val sunSlam: String,
    val wave: String,
    val raiders: String,
    val shrine: String,
    val controlsTitle: String,
    val language: String,
    val atkArmedHint: String,
    val leapArmedHint: String,
    val tapMoveMode: String,
    val selectMap: String,
    val nextMap: String,
    val replayMap: String,
    val victoryTitle: String,
    val victoryDesc: String,
    val victoryDescHorde: String,
    val defeatTitle: String,
    val defeatDesc: String,
    val defeatDescHorde: String,
    val gold: String,
    val lumber: String,
    val weather: String,
    val weatherLabels: Map<WeatherType, String>,
    val battleRank: String,
    val statGold: String,
    val statLumber: String,
    val statCreeps: String,
    val statLost: String,
    val statTime: String,
    val graphics: String,
    val gfxLow: String,
    val gfxMedium: String,
    val gfxHigh: String,
    val gfxUltra: String,
    val food: String,
    val upkeep: String,
    val foodFullHint: String,
    val confirmLeaveTitle: String,
    val confirmLeaveBody: String,
    val confirmLeaveYes: String,
    val confirmLeaveStay: String,
    val closeBtn: String,
    val settingsTitle: String,
    val soundToggle: String,
    val langSelect: String,
    val startContinue: String,
    val joystickMove: String,
    val cameraReset: String,
    val actionsMenu: String,
)

data class UnitBuildingStrings(
    val buildMenu: String,
    val trainMenu: String,
    val buildingTownHall: String,
    val buildingBarracks: String,
    val buildingTower: String,
    val buildingForge: String,
    val upgradeArmor: String,
    val upgradeArmorDesc: String,
    val upgradeWeapons: String,
    val upgradeWeaponsDesc: String,
    val upgradeClerics: String,
    val upgradeClericsDesc: String,
    val researched: String,
    val formation: String,
    val formationLabels: Map<FormationKind, String>,
    val creepPact: String,
    val summonGolem: String,
    val baseAlert: String,
    val bossSpottedAlert: String,
    val warbossName: String,
    val veteranRank: String,
    val eliteRank: String,
    val unitWorker: String,
    val unitTank: String,
    val unitMarksman: String,
    val unitCleric: String,
    val placeHint: String,
    val harvestHint: String,
    val queue: String,
    val underConstruction: String,
    val rallyHint: String,
    val divineShield: String,
    val divineShieldLocked: String,
    val patrol: String,
    val patrolArmedHint: String,
    val callToArms: String,
    val repairHint: String,
    val unitRanger: String,
    val unitBallista: String,
    val unitMercHeavy: String,
    val unitMercRanged: String,
    val unitDragon: String,
    val heroLevel: String,
    val lootRing: String,
    val lootBoots: String,
    val lootOrb: String,
    val lootCrown: String,
    val lootHalberd: String,
    val lootHp: String,
    val lootMana: String,
    val tier1: String,
    val tier2: String,
    val tier3: String,
    val upgradeKeep: String,
    val upgradeCastle: String,
    val requiresTier2: String,
    val requiresTier3: String,
    val buildingFarm: String,
    val buildingAltar: String,
    val buildingWall: String,
    val unitKnight: String,
    val unitSorceress: String,
    val unitGryphon: String,
    val unitArchmage: String,
    val blizzard: String,
    val blizzardArmedHint: String,
    val healingTotemName: String,
    val healingTotemArmedHint: String,
    val whirlwindName: String,
    val revivePaladin: String,
    val reviveArchmage: String,
    val reviving: String,
    val merchantShop: String,
    val mercCampTitle: String,
    val hireMercHeavy: String,
    val hireMercRanged: String,
    val manaFountainName: String,
    val dragonLairName: String,
    val itemPortal: String,
    val itemHealScroll: String,
    val itemBoots: String,
    val itemPotionHp: String,
    val itemSpeedScroll: String,
    val lootSpeedScroll: String,
    val bloodWarcry: String,
    val seismicCleave: String,
    val avatarOfBlood: String,
    val warbossHero: String,
    val farseerName: String,
    val buildingWarHall: String,
    val buildingWarPit: String,
    val buildingWarForge: String,
    val buildingBurrow: String,
    val buildingAltarStorms: String,
    val buildingBarricade: String,
    val buildingBastionTower: String,
    val unitGrunt: String,
    val unitRaider: String,
    val unitShaman: String,
    val unitWarGolem: String,
    val reviveGrimjaw: String,
    val reviveZuljin: String,
    val resumeBuild: String,
    val cancelBuild: String,
    val buildersActive: String,
    val noBuildersHint: String,
    val stanceLabel: String,
    val stanceNeutral: String,
    val stanceDefensive: String,
    val stanceAggressive: String,
    val stanceCycleHint: String,
)

data class WorldQuestStrings(
    val mapNames: Map<MapId, String>,
    val mapHints: Map<MapId, String>,
    val objectivesTitle: String,
    val primaryObjective: String,
    val bonusObjective: String,
    val questComplete: String,
    val questTitles: Map<String, String>,
    val mapBriefings: Map<MapId, String>,
    val mapBriefingsEnemy: Map<MapId, String>,
    val dismissBriefing: String,
    val idleWorkers: String,
    val heroAlive: String,
    val heroFallen: String,
    val saveGame: String,
    val loadGame: String,
    val quicksave: String,
    val quickload: String,
    val continueBattle: String,
    val saveSlotsTitle: String,
    val slotEmpty: String,
    val saveSuccess: String,
    val loadSuccess: String,
    val deleteSave: String,
    val codexTitle: String,
    val codexTabTech: String,
    val codexTabUnits: String,
    val codexTabWorld: String,
    val matchLedger: String,
    val questsCleared: String,
    val modeCampaign: String,
    val modeSkirmish: String,
    val factionLabel: String,
    val factionAlliance: String,
    val factionBloodtusk: String,
    val aiPersonality: String,
    val aiBalanced: String,
    val aiRusher: String,
    val aiTurtle: String,
    val startingResources: String,
    val resStandard: String,
    val resRich: String,
    val resDeathmatch: String,
    val fogOfWar: String,
    val fogNormal: String,
    val fogRevealed: String,
    val gameSpeed: String,
    val resetCampaign: String,
    val carryoverLabel: String,
    val subgroupsHint: String,
    val shiftTransferHint: String,
    val worldMap: String,
    val worldMapHint: String,
    val exploredPercent: String,
    val closeMap: String,
    val chapterLocked: String,
    val chapterLockedDesc: String,
    val chapterCompleted: String,
    val chapterAvailable: String,
    val rewardsTitle: String,
    val rewardNames: Map<RewardRelicId, String>,
    val codexTabChronicles: String,
    val chronicleLockedHint: String,
    val chronicles: List<ChronicleEntry>,
    val watchfireActive: String,
)

data class ControlsAudioStrings(
    val audioPlayer: String,
    val playMusic: String,
    val pauseMusic: String,
    val nextTrack: String,
    val volumeLabel: String,
    val trackAuto: String,
    val trackMenu: String,
    val trackDay: String,
    val trackNight: String,
    val trackCombat: String,
    val controlsSettings: String,
    val pressAnyKey: String,
    val resetDefaults: String,
    val panModeLabel: String,
    val panRmbDrag: String,
    val panMmb: String,
    val panShiftLmb: String,
    val rightClickActionLabel: String,
    val rmbContext: String,
    val rmbLeap: String,
    val centerHeroBtn: String,
    val heroCamLabel: String,
    val freeCamLabel: String,
    val lockedTargetLabel: String,
    val clearTargetLabel: String,
    val camToggleHint: String,
    val keyActionLabels: Map<KeybindAction, String>,
)

data class UiStrings(
    val core: CoreUiStrings,
    val units: UnitBuildingStrings,
    val world: WorldQuestStrings,
    val sys: ControlsAudioStrings,
) {
    val subtitle get() = core.subtitle
    val playBattle get() = core.playBattle
    val resumeBattle get() = core.resumeBattle
    val newBattle get() = core.newBattle
    val mainMenu get() = core.mainMenu
    val difficulty get() = core.difficulty
    val diffStory get() = core.diffStory
    val diffTactician get() = core.diffTactician
    val diffNightmare get() = core.diffNightmare
    val day get() = core.day
    val night get() = core.night
    val dayBonus get() = core.dayBonus
    val nightBonus get() = core.nightBonus
    val reset get() = core.reset
    val tuning get() = core.tuning
    val styleBoard get() = core.styleBoard
    val fullscreen get() = core.fullscreen
    val exitFullscreen get() = core.exitFullscreen
    val music get() = core.music
    val atkMove get() = core.atkMove
    val stop get() = core.stop
    val leap get() = core.leap
    val holyLight get() = core.holyLight
    val sunSlam get() = core.sunSlam
    val wave get() = core.wave
    val raiders get() = core.raiders
    val shrine get() = core.shrine
    val controlsTitle get() = core.controlsTitle
    val language get() = core.language
    val atkArmedHint get() = core.atkArmedHint
    val leapArmedHint get() = core.leapArmedHint
    val tapMoveMode get() = core.tapMoveMode
    val selectMap get() = core.selectMap
    val nextMap get() = core.nextMap
    val replayMap get() = core.replayMap
    val victoryTitle get() = core.victoryTitle
    val victoryDesc get() = core.victoryDesc
    val victoryDescHorde get() = core.victoryDescHorde
    val defeatTitle get() = core.defeatTitle
    val defeatDesc get() = core.defeatDesc
    val defeatDescHorde get() = core.defeatDescHorde
    val gold get() = core.gold
    val lumber get() = core.lumber
    val weather get() = core.weather
    val weatherLabels get() = core.weatherLabels
    val battleRank get() = core.battleRank
    val statGold get() = core.statGold
    val statLumber get() = core.statLumber
    val statCreeps get() = core.statCreeps
    val statLost get() = core.statLost
    val statTime get() = core.statTime
    val graphics get() = core.graphics
    val gfxLow get() = core.gfxLow
    val gfxMedium get() = core.gfxMedium
    val gfxHigh get() = core.gfxHigh
    val gfxUltra get() = core.gfxUltra
    val food get() = core.food
    val upkeep get() = core.upkeep
    val foodFullHint get() = core.foodFullHint
    val confirmLeaveTitle get() = core.confirmLeaveTitle
    val confirmLeaveBody get() = core.confirmLeaveBody
    val confirmLeaveYes get() = core.confirmLeaveYes
    val confirmLeaveStay get() = core.confirmLeaveStay
    val closeBtn get() = core.closeBtn
    val settingsTitle get() = core.settingsTitle
    val soundToggle get() = core.soundToggle
    val langSelect get() = core.langSelect
    val startContinue get() = core.startContinue
    val joystickMove get() = core.joystickMove
    val cameraReset get() = core.cameraReset
    val actionsMenu get() = core.actionsMenu

    val buildMenu get() = units.buildMenu
    val trainMenu get() = units.trainMenu
    val buildingTownHall get() = units.buildingTownHall
    val buildingBarracks get() = units.buildingBarracks
    val buildingTower get() = units.buildingTower
    val buildingForge get() = units.buildingForge
    val upgradeArmor get() = units.upgradeArmor
    val upgradeArmorDesc get() = units.upgradeArmorDesc
    val upgradeWeapons get() = units.upgradeWeapons
    val upgradeWeaponsDesc get() = units.upgradeWeaponsDesc
    val upgradeClerics get() = units.upgradeClerics
    val upgradeClericsDesc get() = units.upgradeClericsDesc
    val researched get() = units.researched
    val formation get() = units.formation
    val formationLabels get() = units.formationLabels
    val creepPact get() = units.creepPact
    val summonGolem get() = units.summonGolem
    val baseAlert get() = units.baseAlert
    val bossSpottedAlert get() = units.bossSpottedAlert
    val warbossName get() = units.warbossName
    val veteranRank get() = units.veteranRank
    val eliteRank get() = units.eliteRank
    val unitWorker get() = units.unitWorker
    val unitTank get() = units.unitTank
    val unitMarksman get() = units.unitMarksman
    val unitCleric get() = units.unitCleric
    val placeHint get() = units.placeHint
    val harvestHint get() = units.harvestHint
    val queue get() = units.queue
    val underConstruction get() = units.underConstruction
    val rallyHint get() = units.rallyHint
    val divineShield get() = units.divineShield
    val divineShieldLocked get() = units.divineShieldLocked
    val patrol get() = units.patrol
    val patrolArmedHint get() = units.patrolArmedHint
    val callToArms get() = units.callToArms
    val repairHint get() = units.repairHint
    val unitRanger get() = units.unitRanger
    val unitBallista get() = units.unitBallista
    val unitMercHeavy get() = units.unitMercHeavy
    val unitMercRanged get() = units.unitMercRanged
    val unitDragon get() = units.unitDragon
    val heroLevel get() = units.heroLevel
    val lootRing get() = units.lootRing
    val lootBoots get() = units.lootBoots
    val lootOrb get() = units.lootOrb
    val lootCrown get() = units.lootCrown
    val lootHalberd get() = units.lootHalberd
    val lootHp get() = units.lootHp
    val lootMana get() = units.lootMana
    val tier1 get() = units.tier1
    val tier2 get() = units.tier2
    val tier3 get() = units.tier3
    val upgradeKeep get() = units.upgradeKeep
    val upgradeCastle get() = units.upgradeCastle
    val requiresTier2 get() = units.requiresTier2
    val requiresTier3 get() = units.requiresTier3
    val buildingFarm get() = units.buildingFarm
    val buildingAltar get() = units.buildingAltar
    val buildingWall get() = units.buildingWall
    val unitKnight get() = units.unitKnight
    val unitSorceress get() = units.unitSorceress
    val unitGryphon get() = units.unitGryphon
    val unitArchmage get() = units.unitArchmage
    val blizzard get() = units.blizzard
    val blizzardArmedHint get() = units.blizzardArmedHint
    val healingTotemName get() = units.healingTotemName
    val healingTotemArmedHint get() = units.healingTotemArmedHint
    val whirlwindName get() = units.whirlwindName
    val revivePaladin get() = units.revivePaladin
    val reviveArchmage get() = units.reviveArchmage
    val reviving get() = units.reviving
    val merchantShop get() = units.merchantShop
    val mercCampTitle get() = units.mercCampTitle
    val hireMercHeavy get() = units.hireMercHeavy
    val hireMercRanged get() = units.hireMercRanged
    val manaFountainName get() = units.manaFountainName
    val dragonLairName get() = units.dragonLairName
    val itemPortal get() = units.itemPortal
    val itemHealScroll get() = units.itemHealScroll
    val itemBoots get() = units.itemBoots
    val itemPotionHp get() = units.itemPotionHp
    val itemSpeedScroll get() = units.itemSpeedScroll
    val lootSpeedScroll get() = units.lootSpeedScroll
    val bloodWarcry get() = units.bloodWarcry
    val seismicCleave get() = units.seismicCleave
    val avatarOfBlood get() = units.avatarOfBlood
    val warbossHero get() = units.warbossHero
    val farseerName get() = units.farseerName
    val buildingWarHall get() = units.buildingWarHall
    val buildingWarPit get() = units.buildingWarPit
    val buildingWarForge get() = units.buildingWarForge
    val buildingBurrow get() = units.buildingBurrow
    val buildingAltarStorms get() = units.buildingAltarStorms
    val buildingBarricade get() = units.buildingBarricade
    val buildingBastionTower get() = units.buildingBastionTower
    val unitGrunt get() = units.unitGrunt
    val unitRaider get() = units.unitRaider
    val unitShaman get() = units.unitShaman
    val unitWarGolem get() = units.unitWarGolem
    val reviveGrimjaw get() = units.reviveGrimjaw
    val reviveZuljin get() = units.reviveZuljin
    val resumeBuild get() = units.resumeBuild
    val cancelBuild get() = units.cancelBuild
    val buildersActive get() = units.buildersActive
    val noBuildersHint get() = units.noBuildersHint
    val stanceLabel get() = units.stanceLabel
    val stanceNeutral get() = units.stanceNeutral
    val stanceDefensive get() = units.stanceDefensive
    val stanceAggressive get() = units.stanceAggressive
    val stanceCycleHint get() = units.stanceCycleHint

    val mapNames get() = world.mapNames
    val mapHints get() = world.mapHints
    val objectivesTitle get() = world.objectivesTitle
    val primaryObjective get() = world.primaryObjective
    val bonusObjective get() = world.bonusObjective
    val questComplete get() = world.questComplete
    val questTitles get() = world.questTitles
    val mapBriefings get() = world.mapBriefings
    val mapBriefingsEnemy get() = world.mapBriefingsEnemy
    val dismissBriefing get() = world.dismissBriefing
    val idleWorkers get() = world.idleWorkers
    val heroAlive get() = world.heroAlive
    val heroFallen get() = world.heroFallen
    val saveGame get() = world.saveGame
    val loadGame get() = world.loadGame
    val quicksave get() = world.quicksave
    val quickload get() = world.quickload
    val continueBattle get() = world.continueBattle
    val saveSlotsTitle get() = world.saveSlotsTitle
    val slotEmpty get() = world.slotEmpty
    val saveSuccess get() = world.saveSuccess
    val loadSuccess get() = world.loadSuccess
    val deleteSave get() = world.deleteSave
    val codexTitle get() = world.codexTitle
    val codexTabTech get() = world.codexTabTech
    val codexTabUnits get() = world.codexTabUnits
    val codexTabWorld get() = world.codexTabWorld
    val matchLedger get() = world.matchLedger
    val questsCleared get() = world.questsCleared
    val modeCampaign get() = world.modeCampaign
    val modeSkirmish get() = world.modeSkirmish
    val factionLabel get() = world.factionLabel
    val factionAlliance get() = world.factionAlliance
    val factionBloodtusk get() = world.factionBloodtusk
    val aiPersonality get() = world.aiPersonality
    val aiBalanced get() = world.aiBalanced
    val aiRusher get() = world.aiRusher
    val aiTurtle get() = world.aiTurtle
    val startingResources get() = world.startingResources
    val resStandard get() = world.resStandard
    val resRich get() = world.resRich
    val resDeathmatch get() = world.resDeathmatch
    val fogOfWar get() = world.fogOfWar
    val fogNormal get() = world.fogNormal
    val fogRevealed get() = world.fogRevealed
    val gameSpeed get() = world.gameSpeed
    val resetCampaign get() = world.resetCampaign
    val carryoverLabel get() = world.carryoverLabel
    val subgroupsHint get() = world.subgroupsHint
    val shiftTransferHint get() = world.shiftTransferHint
    val worldMap get() = world.worldMap
    val worldMapHint get() = world.worldMapHint
    val exploredPercent get() = world.exploredPercent
    val closeMap get() = world.closeMap
    val chapterLocked get() = world.chapterLocked
    val chapterLockedDesc get() = world.chapterLockedDesc
    val chapterCompleted get() = world.chapterCompleted
    val chapterAvailable get() = world.chapterAvailable
    val rewardsTitle get() = world.rewardsTitle
    val rewardNames get() = world.rewardNames
    val codexTabChronicles get() = world.codexTabChronicles
    val chronicleLockedHint get() = world.chronicleLockedHint
    val chronicles get() = world.chronicles
    val watchfireActive get() = world.watchfireActive

    val audioPlayer get() = sys.audioPlayer
    val playMusic get() = sys.playMusic
    val pauseMusic get() = sys.pauseMusic
    val nextTrack get() = sys.nextTrack
    val volumeLabel get() = sys.volumeLabel
    val trackAuto get() = sys.trackAuto
    val trackMenu get() = sys.trackMenu
    val trackDay get() = sys.trackDay
    val trackNight get() = sys.trackNight
    val trackCombat get() = sys.trackCombat
    val controlsSettings get() = sys.controlsSettings
    val pressAnyKey get() = sys.pressAnyKey
    val resetDefaults get() = sys.resetDefaults
    val panModeLabel get() = sys.panModeLabel
    val panRmbDrag get() = sys.panRmbDrag
    val panMmb get() = sys.panMmb
    val panShiftLmb get() = sys.panShiftLmb
    val rightClickActionLabel get() = sys.rightClickActionLabel
    val rmbContext get() = sys.rmbContext
    val rmbLeap get() = sys.rmbLeap
    val centerHeroBtn get() = sys.centerHeroBtn
    val heroCamLabel get() = sys.heroCamLabel
    val freeCamLabel get() = sys.freeCamLabel
    val lockedTargetLabel get() = sys.lockedTargetLabel
    val clearTargetLabel get() = sys.clearTargetLabel
    val camToggleHint get() = sys.camToggleHint
    val keyActionLabels get() = sys.keyActionLabels
}

val EN_STRINGS = UiStrings(
    core = CoreUiStrings(
        subtitle = "Markgrafschaft Nordmark vs. Herzogtum Schwarzwald · 1412 Tactical RTS",
        playBattle = "Enter Battlefield",
        resumeBattle = "Resume Battle",
        newBattle = "New Battle",
        mainMenu = "Menu",
        difficulty = "Difficulty",
        diffStory = "Story",
        diffTactician = "Tactician",
        diffNightmare = "Nightmare",
        day = "Day",
        night = "Night",
        dayBonus = "+15% Nordmark",
        nightBonus = "+15% Schwarzwald · Fog",
        reset = "Reset",
        tuning = "Tuning",
        styleBoard = "Style",
        fullscreen = "Fullscreen",
        exitFullscreen = "Windowed",
        music = "Music",
        atkMove = "Atk-Move",
        stop = "Stop",
        leap = "Vanguard Charge",
        holyLight = "Field Benediction",
        sunSlam = "Mace Cleave",
        wave = "Wave",
        raiders = "Enemies",
        shrine = "Chapel",
        controlsTitle = "Tactical Controls",
        language = "Language",
        atkArmedHint = "Attack-Move armed — Tap destination or enemy",
        leapArmedHint = "Vanguard Charge armed — Tap direction to surge forward",
        tapMoveMode = "Tap-Move",
        selectMap = "Battlefield Map",
        nextMap = "Next Map →",
        replayMap = "Replay Map",
        victoryTitle = "Victory!",
        victoryDesc = "Schwarzwald banners are broken and their forts lie in ruin.",
        victoryDescHorde = "Nordmark citadels lie in ruins. Herzogtum Schwarzwald claims the crown!",
        defeatTitle = "Defeat",
        defeatDesc = "The Nordmark vanguard has fallen. Rally and strike again.",
        defeatDescHorde = "Your Ducal Keep and warband have fallen. Rally the Duchy!",
        gold = "Gold",
        lumber = "Lumber",
        weather = "Weather",
        weatherLabels = mapOf(
            WeatherType.CLEAR to "Clear",
            WeatherType.RAIN to "Rain",
            WeatherType.SNOW to "Snow",
            WeatherType.WIND to "Gale Wind",
        ),
        battleRank = "Battle Rank",
        statGold = "Gold Mined",
        statLumber = "Lumber Chopped",
        statCreeps = "Hostiles Slain",
        statLost = "Allies Lost",
        statTime = "Elapsed",
        graphics = "Graphics",
        gfxLow = "Low",
        gfxMedium = "Medium",
        gfxHigh = "High",
        gfxUltra = "Ultra",
        food = "Food",
        upkeep = "Upkeep",
        foodFullHint = "Need more Farms!",
        confirmLeaveTitle = "Leave Active Battle?",
        confirmLeaveBody = "Current unsaved progress in this chapter will be lost. Leave the battlefield?",
        confirmLeaveYes = "Leave Battle",
        confirmLeaveStay = "Stay in Battle",
        closeBtn = "Close",
        settingsTitle = "Campaign & Settings",
        soundToggle = "Sound On / Off",
        langSelect = "Language",
        startContinue = "Start / Continue Battle",
        joystickMove = "Camera Pan Joystick",
        cameraReset = "Center Camera",
        actionsMenu = "Tactical Actions",
    ),
    units = UnitBuildingStrings(
        buildMenu = "Construct",
        trainMenu = "Produce",
        buildingTownHall = "Town Hall",
        buildingBarracks = "Barracks",
        buildingTower = "Guard Tower",
        buildingForge = "Blacksmith",
        upgradeArmor = "Tempered Plate",
        upgradeArmorDesc = "+65 HP & -20% dmg",
        upgradeWeapons = "Forged Barrels & Steel",
        upgradeWeaponsDesc = "+22% dmg & range",
        upgradeClerics = "Abbey Medicalia",
        upgradeClericsDesc = "Dual heal +8 HP",
        researched = "Done",
        formation = "Formation",
        formationLabels = mapOf(
            FormationKind.LINE to "Shield Wall",
            FormationKind.WEDGE to "Wedge",
            FormationKind.SPREAD to "Loose",
        ),
        creepPact = "Watchman Accord",
        summonGolem = "Call Stone Watchman",
        baseAlert = "Base Under Attack!",
        bossSpottedAlert = "Elder Lindwurm Spotted!",
        warbossName = "Graf Wolfhart",
        veteranRank = "Veteran",
        eliteRank = "Elite",
        unitWorker = "Peasant",
        unitTank = "Landsknecht",
        unitMarksman = "Arkebusier",
        unitCleric = "Feldmedikus",
        placeHint = "Tap valid ground to place building",
        harvestHint = "Tap Gold Mine or Forest to gather resources",
        queue = "Queue",
        underConstruction = "Constructing",
        rallyHint = "Tap ground to set Rally Point",
        divineShield = "Imperial Aegis",
        divineShieldLocked = "Lv.4 Ultimate",
        patrol = "Patrol",
        patrolArmedHint = "Patrol armed — Tap destination to guard back and forth",
        callToArms = "Call to Arms",
        repairHint = "Tap damaged friendly building to repair",
        unitRanger = "Reichsjäger",
        unitBallista = "Siege Ballista",
        unitMercHeavy = "Swiss Halberdier",
        unitMercRanged = "Bohemian Crossbow",
        unitDragon = "Elder Lindwurm",
        heroLevel = "Lv",
        lootRing = "Signet Ring (-18% dmg)",
        lootBoots = "Courier Boots (+18% spd)",
        lootOrb = "Alchemist Fire-Flask (+10 AoE dmg)",
        lootCrown = "Imperial Crown (-24% dmg & +20% aura)",
        lootHalberd = "Imperial Halberd (+18 AoE dmg & +14% atk)",
        lootHp = "Healing Draught (+160 HP)",
        lootMana = "Aqua Vitae (+90 MP)",
        tier1 = "Tier 1 · Rathouse",
        tier2 = "Tier 2 · Keep",
        tier3 = "Tier 3 · Citadel",
        upgradeKeep = "Upgrade to Keep",
        upgradeCastle = "Upgrade to Citadel",
        requiresTier2 = "Requires Keep (T2)",
        requiresTier3 = "Requires Citadel (T3)",
        buildingFarm = "Farmstead (+6)",
        buildingAltar = "Chapel of Electors",
        buildingWall = "Palisade Wall",
        unitKnight = "Imperial Knight",
        unitSorceress = "Alchimistin",
        unitGryphon = "Falconer Knight",
        unitArchmage = "Hofmagister",
        blizzard = "Bombard Hail",
        blizzardArmedHint = "Bombard Hail armed — Tap target zone for freezing Alpine volley",
        healingTotemName = "Sanctuary Banner",
        healingTotemArmedHint = "Sanctuary Banner armed — Tap zone to plant banner",
        whirlwindName = "Zweihänder Sweep",
        revivePaladin = "Revive Aldric",
        reviveArchmage = "Revive Aurelia",
        reviving = "Reviving...",
        merchantShop = "Hanseatic Trader",
        mercCampTitle = "Mercenary Camp",
        hireMercHeavy = "Swiss Halberdier",
        hireMercRanged = "Bohemian Crossbow",
        manaFountainName = "Monastic Spring",
        dragonLairName = "Lindwurm Crag",
        itemPortal = "Bailiff Recall",
        itemHealScroll = "Field Treatise",
        itemBoots = "Courier Boots",
        itemPotionHp = "HP Draught",
        itemSpeedScroll = "Forced March Writ",
        lootSpeedScroll = "Writ of Forced March (+45% AoE spd 7.5s)",
        bloodWarcry = "Duchy Warcry",
        seismicCleave = "Zweihänder Sweep",
        avatarOfBlood = "Iron Fury",
        warbossHero = "Graf Wolfhart",
        farseerName = "Bruder Konrad",
        buildingWarHall = "Ducal Keep",
        buildingWarPit = "Söldner Hall",
        buildingWarForge = "Armorer",
        buildingBurrow = "Croft (+6)",
        buildingAltarStorms = "War Chapel",
        buildingBarricade = "Barricade",
        buildingBastionTower = "Bastion Tower",
        unitGrunt = "Schwarzwald Söldner",
        unitRaider = "Black Hussar",
        unitShaman = "Field Chaplain",
        unitWarGolem = "Iron Colossus",
        reviveGrimjaw = "Revive Wolfhart",
        reviveZuljin = "Revive Konrad",
        resumeBuild = "Resume Build",
        cancelBuild = "Cancel (75%)",
        buildersActive = "Builders",
        noBuildersHint = "Paused — tap Resume Build",
        stanceLabel = "Behavior",
        stanceNeutral = "Neutral",
        stanceDefensive = "Defense",
        stanceAggressive = "Aggression",
        stanceCycleHint = "Cycle stance: Neutral / Defense / Aggression",
    ),
    world = WorldQuestStrings(
        mapNames = mapOf(
            MapId.DUSKWOOD_FORD to "Elbe Crossing",
            MapId.MOONWELL_GLADE to "Heidelberg Clearing",
            MapId.IRONCRAG_PASS to "Harz Granite Pass",
            MapId.ASHEN_MIRE to "Spreewald Mire",
            MapId.BLOODTUSK_CITADEL to "Schwarzwaldburg",
        ),
        mapHints = mapOf(
            MapId.DUSKWOOD_FORD to "1 Bridge · Balanced Day Skirmish",
            MapId.MOONWELL_GLADE to "2 Bridges · Dynamic Night/Day Cycle",
            MapId.IRONCRAG_PASS to "Dry Canyon · 3 Flanking Granite Lanes",
            MapId.ASHEN_MIRE to "Dual Bridges · Fog-Shrouded Chapel Isle",
            MapId.BLOODTUSK_CITADEL to "Crimson Moat · Reinforced Fortress Siege",
        ),
        objectivesTitle = "Objectives",
        primaryObjective = "Primary",
        bonusObjective = "Bonus",
        questComplete = "Quest Complete!",
        questTitles = mapOf(
            "questPrimary_duskwood-ford" to "Break all Schwarzwald forces at Elbe Crossing",
            "questPrimary_moonwell-glade" to "Shatter the Schwarzwald camp at Heidelberg Clearing",
            "questPrimary_ironcrag-pass" to "Break the Swabian banners in Harz Granite Pass",
            "questPrimary_ashen-mire" to "Purge Schwarzwald warbands from Spreewald Mire",
            "questPrimary_bloodtusk-citadel" to "Defeat Graf Wolfhart & storm Schwarzwaldburg",
            "questPrimaryEnemy_duskwood-ford" to "Crush the Nordmark vanguard at Elbe Crossing",
            "questPrimaryEnemy_moonwell-glade" to "Overrun the Nordmark outposts in Heidelberg Clearing",
            "questPrimaryEnemy_ironcrag-pass" to "Breach the Imperial lines in Harz Granite Pass",
            "questPrimaryEnemy_ashen-mire" to "Drive Nordmark regiments from Spreewald Mire",
            "questPrimaryEnemy_bloodtusk-citadel" to "Defend Schwarzwaldburg & shatter Nordmark",
            "questCaptureShrine" to "Capture the Consecrated Waychapel",
            "questSlayGolem" to "Slay an Elder Stone Sentinel",
            "questTier2" to "Upgrade Rathouse to Keep (T2)",
            "questVisitMerchant" to "Trade with the Hanseatic Merchant",
            "questSummonArchmage" to "Build Chapel & summon secondary Hero",
            "questTrainKnights" to "Field 2 Heavy Knights / Black Hussars",
            "questTier3" to "Upgrade Keep to Citadel (T3)",
            "questTrainGryphon" to "Field a Falconer Knight / Iron Colossus",
            "questSlayCreeps2" to "Slay 2 Elder Stone Sentinels",
            "questForgeMastery" to "Research all 3 Blacksmith Upgrades",
            "questProcHuntBeasts" to "Hunt 3 Wild Beasts & Monsters in the Borderlands",
            "questProcRunestones" to "Decipher 2 Ancient 1412 Runestones",
            "questProcWatchfires" to "Hold 3 Lit Signal Watchfires Simultaneously",
            "questProcTimberQuota" to "Fell 240 Timber from the Wild Woods",
            "questProcGoldQuota" to "Extract 300 Gold from Regional Veins",
            "questProcExplorer" to "Scout 35% of the Battlefield",
            "questProcSlayDragon" to "Slay the Elder Lindwurm",
            "questProcFrontierBeacon" to "Relight the Outer Frontier Watchfire",
            "questProcRelicRuins" to "Decipher 4 Ancient Chronicles & Shrines",
            "questProcMercenaryPact" to "Hire 2 Mercenary Contracts at the Camp",
            "questProcHeroAscension" to "Ascend Your Commander to Level 3",
        ),
        mapBriefings = mapOf(
            MapId.DUSKWOOD_FORD to "Hold the river bridge, claim the Waychapel to mend your Landsknechte, and rout Graf Wolfhart's scouts.",
            MapId.MOONWELL_GLADE to "Dusk settles swiftly across Heidelberg. Upgrade to Keep (T2), visit the Hanseatic Trader, and hire mercenaries.",
            MapId.IRONCRAG_PASS to "Three granite passes invite cavalry flanks. Raise the Chapel of Electors for Aurelia and charge with Knights.",
            MapId.ASHEN_MIRE to "Mist cloaks the mire island and Lindwurm Crag. Ascend to Citadel (T3) and strike across obstacles.",
            MapId.BLOODTUSK_CITADEL to "Graf Wolfhart guards his crimson moat with Black Hussars and Mystics. Forge your steel and storm Schwarzwaldburg.",
        ),
        mapBriefingsEnemy = mapOf(
            MapId.DUSKWOOD_FORD to "Strike across the Elbe bridge for Graf Wolfhart! Slay Nordmark troops for war ransom and seize the Waychapel.",
            MapId.MOONWELL_GLADE to "Night empowers your Schwarzwald regiments. Upgrade to Keep (T2), hire Swiss Halberdiers, and break Nordmark.",
            MapId.IRONCRAG_PASS to "Flank all three granite lanes with Black Hussars. Summon Bruder Konrad at the Chapel to plant Healing Standards.",
            MapId.ASHEN_MIRE to "Slay the Elder Lindwurm in the mist for its Imperial Relic, raise a Citadel (T3), and march Iron Colossi.",
            MapId.BLOODTUSK_CITADEL to "Hold Schwarzwaldburg against Nordmark's crusade, then counter-attack to topple the Markgraf!",
        ),
        dismissBriefing = "To Arms",
        idleWorkers = "Idle Workers",
        heroAlive = "Ready",
        heroFallen = "Fallen",
        saveGame = "Save",
        loadGame = "Load",
        quicksave = "Quicksave",
        quickload = "Quickload",
        continueBattle = "Continue Saved Battle",
        saveSlotsTitle = "Campaign Save Slots",
        slotEmpty = "Empty Slot",
        saveSuccess = "Battle saved",
        loadSuccess = "Battle loaded",
        deleteSave = "Delete",
        codexTitle = "Armory & Codex",
        codexTabTech = "Tech Tree & Upkeep",
        codexTabUnits = "Units & Heroes",
        codexTabWorld = "World & Relics",
        matchLedger = "Battle Ledger",
        questsCleared = "Quests",
        modeCampaign = "Campaign",
        modeSkirmish = "Skirmish",
        factionLabel = "Playable Principality",
        factionAlliance = "Markgrafschaft Nordmark",
        factionBloodtusk = "Herzogtum Schwarzwald",
        aiPersonality = "AI Personality",
        aiBalanced = "Balanced",
        aiRusher = "Rusher",
        aiTurtle = "Turtle",
        startingResources = "Starting Resources",
        resStandard = "Standard",
        resRich = "Rich",
        resDeathmatch = "Deathmatch",
        fogOfWar = "Fog of War",
        fogNormal = "Standard Fog",
        fogRevealed = "Revealed Map",
        gameSpeed = "Match Speed",
        resetCampaign = "Reset Campaign",
        carryoverLabel = "Hero Carry-Over",
        subgroupsHint = "Cycle subgroup",
        shiftTransferHint = "Tap item to activate",
        worldMap = "Tactical Map",
        worldMapHint = "Drag to pan · Double-tap to jump & close",
        exploredPercent = "Explored",
        closeMap = "Close Map",
        chapterLocked = "Locked",
        chapterLockedDesc = "Clear the preceding chapter in Campaign mode to unlock.",
        chapterCompleted = "Cleared",
        chapterAvailable = "Available",
        rewardsTitle = "Campaign Relics",
        rewardNames = mapOf(
            RewardRelicId.ELBE_SEAL to "Elbe River Seal",
            RewardRelicId.HANSE_CHARTER to "Hanseatic Charter",
            RewardRelicId.HARZ_SPUR to "Harz Silver Spur",
            RewardRelicId.LINDWURM_SCALE to "Lindwurm Scale",
            RewardRelicId.EISENKRONE_CROWN to "Iron Crown of 1412",
        ),
        codexTabChronicles = "Chronicles",
        chronicleLockedHint = "Send your troops near ancient runestones, chapels, or springs to decipher this 1412 chronicle (+25G · +30 XP).",
        chronicles = listOf(
            ChronicleEntry("chronicle_1", "Charter of the Elbe Fords", "March 1412", "Margrave Aldric swore the bridge toll at Tangermünde would remain open to Hanseatic grain barges, defying the Duke of Schwarzwald's winter embargo."),
            ChronicleEntry("chronicle_2", "Watchfires of the Old March", "April 1412", "Signal braziers raised upon granite knolls linked three border parishes in under an hour; when two fires burn together, garrisons hold fast against night raids."),
            ChronicleEntry("chronicle_3", "The Black Hussar Pact", "May 1412", "Graf Wolfhart recruited Bohemian mountain lancers and ironwrights in the Harz foothills, forging dusk-stained barding that turned moonlight raids lethal."),
            ChronicleEntry("chronicle_4", "Waychapel of Luminous Dew", "June 1412", "Pilgrims built limestone shrines beside bioluminescent springs where weary bannermen washed soot from steel and knelt beneath pale starlight."),
            ChronicleEntry("chronicle_5", "The Iron Crown of Magdeburg", "August 1412", "Whichever house commands the river crossings before autumn frost claims the Eisenkrone writ and the loyalty of the northern free cities."),
            ChronicleEntry("chronicle_6", "Oath of the Eastern Frontier Beacon", "September 1412", "Beyond the old border stone stood a forgotten brass beacon; royal scouts who kindled its pitch fire rallied borderland militias from miles across the downs."),
            ChronicleEntry("chronicle_7", "Hoard of the Elder Lindwurm", "October 1412", "Beneath charred crags the ancient wyrm coiled around melted silver seals of the Hanse—slaying it returns both imperial relics and unchallenged passage."),
        ),
        watchfireActive = "Watchfire Relay (+12% Armor · +15% Vision)",
    ),
    sys = ControlsAudioStrings(
        audioPlayer = "Soundtrack",
        playMusic = "Play Music",
        pauseMusic = "Pause Music",
        nextTrack = "Cycle Track",
        volumeLabel = "Volume",
        trackAuto = "Auto",
        trackMenu = "Menu",
        trackDay = "Day",
        trackNight = "Night",
        trackCombat = "Combat",
        controlsSettings = "Controls & Keys",
        pressAnyKey = "Press key...",
        resetDefaults = "Reset Defaults",
        panModeLabel = "Camera Pan",
        panRmbDrag = "Drag Pan",
        panMmb = "Two-Finger Pan",
        panShiftLmb = "Box Select",
        rightClickActionLabel = "Primary Tap Order",
        rmbContext = "Move / Attack / Harvest",
        rmbLeap = "Vanguard Charge",
        centerHeroBtn = "Center Hero",
        heroCamLabel = "Hero Cam",
        freeCamLabel = "Free Cam",
        lockedTargetLabel = "Locked Target",
        clearTargetLabel = "Clear Target",
        camToggleHint = "Switch Hero / Free Cam",
        keyActionLabels = mapOf(
            KeybindAction.CENTER_HERO to "Return Camera to Hero",
            KeybindAction.ATK_MOVE to "Attack-Move",
            KeybindAction.LEAP to "Vanguard Charge",
            KeybindAction.PATROL to "Patrol Route",
            KeybindAction.STOP to "Stop / Hold",
            KeybindAction.HERO_Q to "Hero Skill 1",
            KeybindAction.HERO_W to "Hero Skill 2",
            KeybindAction.HERO_D to "Hero Ultimate",
            KeybindAction.HERO_Z to "Companion Skill",
            KeybindAction.STANCE_CYCLE to "Cycle Unit Stance",
            KeybindAction.FORMATION_CYCLE to "Cycle Formation",
            KeybindAction.WORLD_MAP to "Tactical Map",
            KeybindAction.DAY_NIGHT to "Toggle Day / Night",
            KeybindAction.WEATHER to "Cycle Weather",
            KeybindAction.CODEX to "Armory & Codex",
            KeybindAction.PAUSE to "Pause / Menu",
        ),
    ),
)
