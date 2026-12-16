package com.example.ui

import com.example.game.AiPersonality
import com.example.game.BattleOutcome
import com.example.game.BattleRank
import com.example.game.BuildingKind
import com.example.game.ChapterProgressionState
import com.example.game.ControlsSettings
import com.example.game.Difficulty
import com.example.game.Faction
import com.example.game.FactionUpgrades
import com.example.game.FormationKind
import com.example.game.GameMode
import com.example.game.GraphicsQuality
import com.example.game.LootKind
import com.example.game.MapId
import com.example.game.MissionQuest
import com.example.game.PlayableFaction
import com.example.game.ProductionItem
import com.example.game.RevivingHeroState
import com.example.game.SaveSlotId
import com.example.game.SaveSlotMeta
import com.example.game.SimStats
import com.example.game.SkirmishResources
import com.example.game.TierUpgradeQueueItem
import com.example.game.TrackOverrideMode
import com.example.game.TuningParams
import com.example.game.UnitKind
import com.example.game.UnitStance
import com.example.game.UpgradeQueueItem
import com.example.game.WeatherType
import com.example.game.createInitialProgression
import com.example.i18n.LangCode
import com.example.styles.StyleDirectionId

enum class ViewMode { MENU, BATTLE, STYLE_BOARD }

enum class PendingLeaveAction { MENU, RESTART }

enum class ActiveBattleModal {
    NONE,
    PAUSE,
    CODEX,
    TACTICAL_MAP,
    TUNING,
}

enum class TouchCommandMode {
    DEFAULT,
    ATTACK_MOVE,
    PATROL,
}

data class CameraState(
    val x: Float = 860f,
    val y: Float = 1520f,
    val zoom: Float = 1f,
)

data class SubgroupInfo(
    val kind: UnitKind,
    val count: Int,
    val leadId: Int,
    val hpRatio: Float,
)

data class SelectedBuildingInfo(
    val id: Int,
    val kind: BuildingKind,
    val name: String,
    val hp: Float,
    val maxHp: Float,
    val tier: Int,
    val underConstruction: Boolean,
    val buildProgress: Float,
    val isMainBase: Boolean,
    val queue: List<ProductionItem>,
    val tierUpgradeQueue: TierUpgradeQueueItem?,
    val upgradeQueue: UpgradeQueueItem?,
)

data class UnitHudSummary(
    val id: Int,
    val name: String,
    val kind: UnitKind,
    val hp: Float,
    val maxHp: Float,
    val mana: Float,
    val maxMana: Float,
    val level: Int,
    val xp: Int,
    val xpToNext: Int,
    val rank: Int,
    val dead: Boolean,
    val koTimer: Float,
    val qCooldown: Float,
    val wCooldown: Float,
    val dCooldown: Float,
    val leapCooldown: Float,
    val inventory: List<LootKind>,
    val stance: UnitStance,
    val controlGroup: Int?,
    val x: Float,
    val y: Float,
)

data class BossInfo(
    val name: String,
    val hp: Float,
    val maxHp: Float,
    val enraged: Boolean,
    val x: Float,
    val y: Float,
)

data class AlertInfo(
    val x: Float,
    val y: Float,
    val timer: Float,
)

data class LockedTargetInfo(
    val id: Int,
    val name: String,
    val hp: Float,
    val maxHp: Float,
    val faction: Faction,
)

data class MarqueeRect(
    val active: Boolean = false,
    val startX: Float = 0f,
    val startY: Float = 0f,
    val currentX: Float = 0f,
    val currentY: Float = 0f,
)

data class HudSnapshot(
    val simTime: Float = 0f,
    val mapId: MapId = MapId.DUSKWOOD_FORD,
    val playerFaction: PlayableFaction = PlayableFaction.ALLIANCE,
    val gameMode: GameMode = GameMode.CAMPAIGN,
    val gold: Int = 240,
    val lumber: Int = 110,
    val foodUsed: Int = 0,
    val foodCap: Int = 10,
    val isNight: Boolean = false,
    val nightMix: Float = 0f,
    val weather: WeatherType = WeatherType.CLEAR,
    val formation: FormationKind = FormationKind.LINE,
    val difficulty: Difficulty = Difficulty.TACTICIAN,
    val shrineProgress: Float = 0f,
    val shrineOwner: Faction = Faction.NEUTRAL,
    val pactCharges: Int = 0,
    val callToArmsCooldown: Float = 0f,
    val litBraziers: Int = 0,
    val totalBraziers: Int = 0,
    val watchfireMoraleActive: Boolean = false,
    val townHallTier: Int = 1,
    val upgrades: FactionUpgrades = FactionUpgrades(),
    val selectedUnitCount: Int = 0,
    val hasSelectedWorker: Boolean = false,
    val primarySelectedUnit: UnitHudSummary? = null,
    val subgroups: List<SubgroupInfo> = emptyList(),
    val selectedBuilding: SelectedBuildingInfo? = null,
    val hero: UnitHudSummary? = null,
    val companionHero: UnitHudSummary? = null,
    val revivingHero: RevivingHeroState? = null,
    val quests: List<MissionQuest> = emptyList(),
    val nearMerchant: Boolean = false,
    val nearMercCamp: Boolean = false,
    val portalChannelProgress: Float? = null,
    val hasAltar: Boolean = false,
    val hasForge: Boolean = false,
    val hasBarracks: Boolean = false,
    val hasTownHall: Boolean = false,
    val idleWorkerCount: Int = 0,
    val exploredPct: Int = 0,
    val outcome: BattleOutcome = BattleOutcome.PLAYING,
    val battleRank: BattleRank? = null,
    val stats: SimStats = SimStats(),
    val boss: BossInfo? = null,
    val baseAlert: AlertInfo? = null,
    val bossAlert: AlertInfo? = null,
    val lockedTarget: LockedTargetInfo? = null,
    val placementMode: BuildingKind? = null,
)

data class AppUiState(
    val viewMode: ViewMode = ViewMode.MENU,
    val lang: LangCode = LangCode.EN,
    val styleId: StyleDirectionId = StyleDirectionId.SUNSTONE_IRON,
    val selectedFaction: PlayableFaction = PlayableFaction.ALLIANCE,
    val gameMode: GameMode = GameMode.CAMPAIGN,
    val selectedMapId: MapId = MapId.DUSKWOOD_FORD,
    val difficulty: Difficulty = Difficulty.TACTICIAN,
    val aiPersonality: AiPersonality = AiPersonality.BALANCED,
    val startingResources: SkirmishResources = SkirmishResources.STANDARD,
    val fogEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val progressionByFaction: Map<PlayableFaction, ChapterProgressionState> = mapOf(
        PlayableFaction.ALLIANCE to createInitialProgression(),
        PlayableFaction.BLOODTUSK to createInitialProgression(),
    ),
    val controlsSettings: ControlsSettings = ControlsSettings(),
    val muted: Boolean = false,
    val musicMuted: Boolean = false,
    val volume: Float = 0.7f,
    val musicTrackLabel: String = "Auto",
    val musicMode: TrackOverrideMode = TrackOverrideMode.AUTO,
    val saveSlots: Map<SaveSlotId, SaveSlotMeta?> = emptyMap(),
    val paused: Boolean = false,
    val activeModal: ActiveBattleModal = ActiveBattleModal.NONE,
    val pendingLeave: PendingLeaveAction? = null,
    val hasActiveMatch: Boolean = false,
    val followHero: Boolean = false,
    val boxSelectMode: Boolean = false,
    val commandMode: TouchCommandMode = TouchCommandMode.DEFAULT,
    val showMissionBriefing: Boolean = true,
    val statusToast: String? = null,
    val battleHud: HudSnapshot = HudSnapshot(),
    val tuning: TuningParams = TuningParams(),
    val camera: CameraState = CameraState(),
    val frameTick: Long = 0L,
)
