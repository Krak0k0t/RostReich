package com.example.ui

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MusicMode
import com.example.audio.SoundEngine
import com.example.game.AiPersonality
import com.example.game.AndroidPersistenceStore
import com.example.game.BattleOutcome
import com.example.game.BuildingKind
import com.example.game.CreateMatchOptions
import com.example.game.Difficulty
import com.example.game.DirectHeroInput
import com.example.game.Faction
import com.example.game.ForgeUpgradeId
import com.example.game.GameMode
import com.example.game.GraphicsQuality
import com.example.game.HeroCarryover
import com.example.game.KeybindAction
import com.example.game.MAP_ORDER
import com.example.game.MapId
import com.example.game.MerchantItemId
import com.example.game.PlayableFaction
import com.example.game.SaveSlotId
import com.example.game.SavedHeroEntry
import com.example.game.SimState
import com.example.game.SkirmishResources
import com.example.game.TrackOverrideMode
import com.example.game.TuningParams
import com.example.game.UnitKind
import com.example.game.UnitStance
import com.example.game.buyMerchantItem
import com.example.game.cancelBuildingConstruction
import com.example.game.castBlizzard
import com.example.game.castDivineShield
import com.example.game.castPaladinLight
import com.example.game.castSunwardSlam
import com.example.game.clampf
import com.example.game.computeBattleRank
import com.example.game.createM01GymState
import com.example.game.cycleFormation
import com.example.game.cycleSelectedUnitsStance
import com.example.game.cycleWeather
import com.example.game.dropHeroLootSlot
import com.example.game.findBuildingAtPoint
import com.example.game.findEnemyAtPoint
import com.example.game.findMineAtPoint
import com.example.game.findTreeAtPoint
import com.example.game.getHero
import com.example.game.getIdlePlayerWorkers
import com.example.game.getNextChapterId
import com.example.game.getSelectedUnits
import com.example.game.hireMercenary
import com.example.game.issueAttackBuildingOrder
import com.example.game.issueAttackMoveOrder
import com.example.game.issueAttackUnitOrder
import com.example.game.issueBuildAssistOrder
import com.example.game.issueHarvestMineOrder
import com.example.game.issueHarvestTreeOrder
import com.example.game.issueMoveOrder
import com.example.game.issuePatrolOrder
import com.example.game.issueRepairOrder
import com.example.game.issueStopOrder
import com.example.game.placeBuilding
import com.example.game.queueForgeUpgrade
import com.example.game.queueTierUpgrade
import com.example.game.queueUnitTraining
import com.example.game.reassignKeybind
import com.example.game.recordChapterVictory
import com.example.game.resumeBuildingConstruction
import com.example.game.reviveHeroAtAltar
import com.example.game.selectAtPoint
import com.example.game.selectBuildingAtPoint
import com.example.game.selectByKind
import com.example.game.selectInRect
import com.example.game.setDifficulty
import com.example.game.setSelectedUnitsStance
import com.example.game.spawnEnemyWave
import com.example.game.stepSim
import com.example.game.summonCreepPact
import com.example.game.toFaction
import com.example.game.toggleBrazierAt
import com.example.game.toggleDayNight
import com.example.game.transferHeroLootSlot
import com.example.game.triggerCallToArms
import com.example.game.triggerSquadLeap
import com.example.game.useHeroLootSlot
import com.example.i18n.LangCode
import com.example.styles.StyleDirectionId
import com.example.ui.render.WORLD_Y_PITCH
import com.example.ui.render.clampZoom
import com.example.ui.render.screenToWorld
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = AndroidPersistenceStore(app)
    val sound = SoundEngine(store)

    private var simState: SimState? = null
    private var viewportSize: Size = Size(1280f, 720f)
    private var placementMode: BuildingKind? = null
    private var recordedVictoryThisMatch = false
    private var joyInputX = 0f
    private var joyInputY = 0f

    private val _uiState = MutableStateFlow(loadInitialUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    val currentSimState: SimState?
        get() = simState

    init {
        startGameLoop()
    }

    private fun loadInitialUiState(): AppUiState {
        val savedLang = runCatching { LangCode.valueOf(store.getString("lang", LangCode.EN.name)) }.getOrDefault(LangCode.EN)
        val savedStyle = runCatching { StyleDirectionId.valueOf(store.getString("styleId", StyleDirectionId.SUNSTONE_IRON.name)) }.getOrDefault(StyleDirectionId.SUNSTONE_IRON)
        val savedQuality = runCatching { GraphicsQuality.valueOf(store.getString("quality", GraphicsQuality.HIGH.name)) }.getOrDefault(GraphicsQuality.HIGH)
        val progMap = mapOf(
            PlayableFaction.ALLIANCE to store.loadProgression(PlayableFaction.ALLIANCE),
            PlayableFaction.BLOODTUSK to store.loadProgression(PlayableFaction.BLOODTUSK),
        )
        return AppUiState(
            lang = savedLang,
            styleId = savedStyle,
            graphicsQuality = savedQuality,
            progressionByFaction = progMap,
            controlsSettings = store.loadControlsSettings(),
            muted = sound.muted,
            musicMuted = sound.musicMuted,
            volume = sound.volume,
            musicMode = sound.trackOverride,
            musicTrackLabel = trackLabel(sound.trackOverride),
            saveSlots = store.listSaveSlots().toMap(),
        )
    }

    private fun trackLabel(mode: TrackOverrideMode): String = when (mode) {
        TrackOverrideMode.AUTO -> "Auto"
        TrackOverrideMode.MENU -> "Citadel Hall"
        TrackOverrideMode.DAY -> "Sunlit March"
        TrackOverrideMode.NIGHT -> "Dusk Vigil"
        TrackOverrideMode.COMBAT -> "Iron Clash"
    }

    private fun startGameLoop() {
        viewModelScope.launch {
            var lastNs = System.nanoTime()
            var hudAccum = 0f
            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNs = nowNs

                val ui = _uiState.value
                val st = simState
                if (ui.viewMode == ViewMode.BATTLE && st != null && !ui.paused && ui.activeModal == ActiveBattleModal.NONE && ui.pendingLeave == null) {
                    applyJoystickCameraOrHero(st, dt)
                    if (st.outcome == BattleOutcome.PLAYING) {
                        stepSim(st, dt, ui.tuning)
                    }
                    flushSimAudioAndMusic(st)
                    handleCampaignOutcomeIfNeeded(st)

                    if (ui.followHero) {
                        getHero(st)?.let { h ->
                            _uiState.update { cur ->
                                cur.copy(camera = clampCamera(CameraState(h.x, h.y, cur.camera.zoom), st))
                            }
                        }
                    }

                    hudAccum += dt
                    if (hudAccum >= 0.08f) {
                        hudAccum = 0f
                        val snap = buildHudSnapshot(st, placementMode)
                        _uiState.update { it.copy(battleHud = snap, frameTick = it.frameTick + 1L) }
                    } else {
                        _uiState.update { it.copy(frameTick = it.frameTick + 1L) }
                    }
                } else if (ui.viewMode == ViewMode.MENU) {
                    sound.setMusicMode(MusicMode.MENU)
                }
            }
        }
    }

    private fun applyJoystickCameraOrHero(st: SimState, dt: Float) {
        if (joyInputX == 0f && joyInputY == 0f) {
            st.directHeroInput = null
            return
        }
        val mag = hypot(joyInputX, joyInputY)
        if (_uiState.value.followHero) {
            val ang = atan2(joyInputY, joyInputX)
            st.directHeroInput = DirectHeroInput(
                moveX = joyInputX,
                moveY = joyInputY,
                speedScale = mag.coerceIn(0f, 1f),
                moving = mag > 0.1f,
                facing = ang,
            )
        } else {
            st.directHeroInput = null
            val panSpeed = _uiState.value.tuning.cameraPanSpeed / _uiState.value.camera.zoom.coerceAtLeast(0.6f)
            panCameraWorld(joyInputX * panSpeed * dt, joyInputY * panSpeed * dt)
        }
    }

    private fun flushSimAudioAndMusic(st: SimState) {
        if (st.events.isNotEmpty()) {
            for (ev in st.events) sound.playEvent(ev.type)
            st.events.clear()
        }
        val mode = when {
            st.skirmishTimer > 0f -> MusicMode.COMBAT
            st.nightMix >= 0.5f -> MusicMode.NIGHT
            else -> MusicMode.DAY
        }
        sound.setMusicMode(mode)
    }

    private fun handleCampaignOutcomeIfNeeded(st: SimState) {
        if (recordedVictoryThisMatch || st.outcome != BattleOutcome.VICTORY) return
        recordedVictoryThisMatch = true
        if (st.gameMode == GameMode.CAMPAIGN) {
            val rank = computeBattleRank(st)
            val pf = st.playerFaction
            val currentProg = store.loadProgression(pf)
            val nextProg = recordChapterVictory(currentProg, st.mapId, rank, st.difficulty)
            store.saveProgression(pf, nextProg)

            val pff = pf.toFaction()
            fun extractHero(kind: UnitKind): SavedHeroEntry? =
                st.units.find { it.faction == pff && it.kind == kind && it.isHero }?.let {
                    SavedHeroEntry(it.level, it.xp, it.xpToNext, it.inventory.toList())
                }
            val prevCarry = store.loadCarryover(pf)
            val nextCarry = HeroCarryover(
                paladin = extractHero(UnitKind.PALADIN) ?: prevCarry.paladin,
                archmage = extractHero(UnitKind.ARCHMAGE) ?: prevCarry.archmage,
                warboss = extractHero(UnitKind.WARBOSS) ?: prevCarry.warboss,
            )
            store.saveCarryover(pf, nextCarry)
            _uiState.update { cur ->
                val map = cur.progressionByFaction.toMutableMap().apply { put(pf, nextProg) }
                cur.copy(progressionByFaction = map)
            }
        }
    }

    fun setViewMode(mode: ViewMode) {
        sound.playUiClick()
        _uiState.update { it.copy(viewMode = mode, pendingLeave = null, activeModal = ActiveBattleModal.NONE) }
    }

    fun setLanguage(lang: LangCode) {
        sound.playUiClick()
        store.putString("lang", lang.name)
        _uiState.update { it.copy(lang = lang) }
    }

    fun setStyleDirection(styleId: StyleDirectionId) {
        sound.playUiClick()
        store.putString("styleId", styleId.name)
        _uiState.update { it.copy(styleId = styleId) }
    }

    fun setFaction(faction: PlayableFaction) {
        sound.playUiClick()
        _uiState.update { it.copy(selectedFaction = faction) }
    }

    fun setGameMode(mode: GameMode) {
        sound.playUiClick()
        _uiState.update { it.copy(gameMode = mode) }
    }

    fun setSelectedMap(mapId: MapId) {
        sound.playUiClick()
        _uiState.update { it.copy(selectedMapId = mapId) }
    }

    fun setDifficulty(difficulty: Difficulty) {
        sound.playDifficultySwitch()
        simState?.let { setDifficulty(it, difficulty) }
        _uiState.update { it.copy(difficulty = difficulty) }
        syncSnapshotNow()
    }

    fun setAiPersonality(p: AiPersonality) {
        sound.playUiClick()
        _uiState.update { it.copy(aiPersonality = p) }
    }

    fun setStartingResources(sr: SkirmishResources) {
        sound.playUiClick()
        _uiState.update { it.copy(startingResources = sr) }
    }

    fun setFogEnabled(enabled: Boolean) {
        sound.playUiClick()
        _uiState.update { it.copy(fogEnabled = enabled) }
    }

    fun setGraphicsQuality(q: GraphicsQuality) {
        sound.playUiClick()
        store.putString("quality", q.name)
        _uiState.update { it.copy(graphicsQuality = q) }
    }

    fun resetProgression(faction: PlayableFaction) {
        sound.playUiClick()
        store.clearProgression(faction)
        val fresh = store.loadProgression(faction)
        _uiState.update { cur ->
            val m = cur.progressionByFaction.toMutableMap().apply { put(faction, fresh) }
            cur.copy(progressionByFaction = m, selectedMapId = MapId.DUSKWOOD_FORD)
        }
    }

    fun startNewBattle(mapId: MapId = _uiState.value.selectedMapId) {
        val ui = _uiState.value
        sound.unlock()
        sound.playStartGame()
        val carryover = if (ui.gameMode == GameMode.CAMPAIGN) store.loadCarryover(ui.selectedFaction) else null
        val created = createM01GymState(
            seed = (System.currentTimeMillis() and 0x7FFFFFFFL).toInt(),
            tuning = ui.tuning,
            difficulty = ui.difficulty,
            mapId = mapId,
            options = CreateMatchOptions(
                playerFaction = ui.selectedFaction,
                gameMode = ui.gameMode,
                aiPersonality = ui.aiPersonality,
                startingResources = ui.startingResources,
                fogEnabled = ui.fogEnabled,
                heroCarryover = carryover,
            ),
        )
        simState = created
        placementMode = null
        recordedVictoryThisMatch = false
        val cam = getInitialCameraForMatch(created)
        _uiState.update {
            it.copy(
                selectedMapId = mapId,
                viewMode = ViewMode.BATTLE,
                paused = false,
                activeModal = ActiveBattleModal.NONE,
                pendingLeave = null,
                hasActiveMatch = true,
                followHero = false,
                boxSelectMode = false,
                commandMode = TouchCommandMode.DEFAULT,
                showMissionBriefing = true,
                camera = cam,
                battleHud = buildHudSnapshot(created, null),
            )
        }
    }

    fun resumeActiveBattle() {
        if (simState == null) return
        sound.playUiClick()
        _uiState.update { it.copy(viewMode = ViewMode.BATTLE, paused = false, activeModal = ActiveBattleModal.NONE) }
    }

    fun startNextCampaignChapter() {
        val cur = simState?.mapId ?: _uiState.value.selectedMapId
        val next = getNextChapterId(cur) ?: MapId.DUSKWOOD_FORD
        startNewBattle(next)
    }

    fun saveToSlot(slotId: SaveSlotId) {
        val st = simState ?: return
        sound.playUiClick()
        store.saveGameToSlot(slotId, st)
        _uiState.update { it.copy(saveSlots = store.listSaveSlots().toMap()) }
    }

    fun loadFromSlot(slotId: SaveSlotId) {
        val loaded = store.loadGameFromSlot(slotId) ?: return
        sound.unlock()
        sound.playStartGame()
        val (_, st) = loaded
        simState = st
        placementMode = null
        recordedVictoryThisMatch = st.outcome == BattleOutcome.VICTORY
        val cam = getInitialCameraForMatch(st)
        _uiState.update {
            it.copy(
                selectedFaction = st.playerFaction,
                selectedMapId = st.mapId,
                difficulty = st.difficulty,
                gameMode = st.gameMode,
                viewMode = ViewMode.BATTLE,
                paused = false,
                activeModal = ActiveBattleModal.NONE,
                pendingLeave = null,
                hasActiveMatch = true,
                camera = cam,
                battleHud = buildHudSnapshot(st, null),
            )
        }
    }

    fun deleteSlot(slotId: SaveSlotId) {
        sound.playUiClick()
        store.deleteSaveSlot(slotId)
        _uiState.update { it.copy(saveSlots = store.listSaveSlots().toMap()) }
    }

    fun toggleMute() {
        sound.setMuted(!sound.muted)
        _uiState.update { it.copy(muted = sound.muted) }
    }

    fun toggleMusicMute() {
        sound.setMusicMuted(!sound.musicMuted)
        _uiState.update { it.copy(musicMuted = sound.musicMuted) }
    }

    fun setVolume(v: Float) {
        sound.setVolume(v)
        sound.playSliderRustle()
        _uiState.update { it.copy(volume = sound.volume) }
    }

    fun cycleMusicTrack() {
        val next = sound.cycleTrack()
        _uiState.update { it.copy(musicMode = next, musicTrackLabel = trackLabel(next)) }
    }

    fun setPauseModal(open: Boolean) {
        sound.playUiClick()
        _uiState.update {
            it.copy(
                paused = open,
                activeModal = if (open) ActiveBattleModal.PAUSE else ActiveBattleModal.NONE,
            )
        }
    }

    fun togglePaused() {
        sound.playUiClick()
        _uiState.update { it.copy(paused = !it.paused) }
    }

    fun openModal(modal: ActiveBattleModal) {
        sound.playUiClick()
        _uiState.update { it.copy(activeModal = modal) }
    }

    fun requestLeaveAction(action: PendingLeaveAction?) {
        sound.playUiClick()
        _uiState.update { it.copy(pendingLeave = action) }
    }

    fun confirmLeaveAction() {
        val action = _uiState.value.pendingLeave ?: return
        _uiState.update { it.copy(pendingLeave = null) }
        when (action) {
            PendingLeaveAction.MENU -> setViewMode(ViewMode.MENU)
            PendingLeaveAction.RESTART -> startNewBattle(_uiState.value.selectedMapId)
        }
    }

    fun dismissMissionBriefing() {
        _uiState.update { it.copy(showMissionBriefing = false) }
    }

    fun toggleFollowHero() {
        sound.playUiClick()
        val next = !_uiState.value.followHero
        _uiState.update { it.copy(followHero = next) }
        if (next) centerOnHero()
    }

    fun toggleBoxSelectMode() {
        sound.playUiClick()
        _uiState.update { it.copy(boxSelectMode = !it.boxSelectMode) }
    }

    fun setCommandMode(mode: TouchCommandMode) {
        sound.playUiClick()
        placementMode = null
        _uiState.update { cur ->
            val next = if (cur.commandMode == mode) TouchCommandMode.DEFAULT else mode
            cur.copy(commandMode = next)
        }
        syncSnapshotNow()
    }

    fun setPlacementMode(kind: BuildingKind?) {
        sound.playUiClick()
        placementMode = if (placementMode == kind) null else kind
        syncSnapshotNow()
    }

    fun setVirtualJoystick(dx: Float, dy: Float) {
        joyInputX = dx
        joyInputY = dy
    }

    fun updateViewport(sz: Size) {
        viewportSize = sz
    }

    fun panCameraByScreenDelta(dx: Float, dy: Float) {
        val zoom = _uiState.value.camera.zoom.coerceAtLeast(0.4f)
        panCameraWorld(-dx / zoom, -dy / (zoom * WORLD_Y_PITCH))
    }

    private fun panCameraWorld(dwx: Float, dwy: Float) {
        val st = simState ?: return
        _uiState.update { cur ->
            val nextCam = clampCamera(cur.camera.copy(x = cur.camera.x + dwx, y = cur.camera.y + dwy), st)
            cur.copy(followHero = false, camera = nextCam)
        }
    }

    fun zoomCameraAtScreenPoint(zoomFactor: Float, focusScreen: Offset) {
        val st = simState ?: return
        _uiState.update { cur ->
            val prev = cur.camera
            val nextZoom = clampZoom(prev.zoom * zoomFactor)
            val beforeWorld = screenToWorld(focusScreen.x, focusScreen.y, prev, viewportSize)
            val nextRaw = prev.copy(zoom = nextZoom)
            val afterWorld = screenToWorld(focusScreen.x, focusScreen.y, nextRaw, viewportSize)
            val adjusted = nextRaw.copy(
                x = prev.x + (beforeWorld.x - afterWorld.x),
                y = prev.y + (beforeWorld.y - afterWorld.y),
            )
            cur.copy(camera = clampCamera(adjusted, st))
        }
    }

    fun jumpCameraToWorld(wx: Float, wy: Float) {
        val st = simState ?: return
        _uiState.update { cur ->
            cur.copy(followHero = false, camera = clampCamera(cur.camera.copy(x = wx, y = wy), st))
        }
    }

    private fun clampCamera(cam: CameraState, st: SimState): CameraState =
        cam.copy(
            x = clampf(cam.x, 120f, st.worldWidth - 120f),
            y = clampf(cam.y, 120f, st.worldHeight - 120f),
        )

    fun centerOnHero() {
        val st = simState ?: return
        getHero(st)?.let { jumpCameraToWorld(it.x, it.y) }
    }

    fun centerOnBase() {
        val st = simState ?: return
        val hall = st.buildings.find { it.hp > 0f && it.faction == st.playerFaction && it.kind == BuildingKind.TOWNHALL }
        hall?.let { jumpCameraToWorld(it.x, it.y) }
    }

    fun onMarqueeSelect(startScreen: Offset, endScreen: Offset) {
        val st = simState ?: return
        val w1 = screenToWorld(startScreen.x, startScreen.y, _uiState.value.camera, viewportSize)
        val w2 = screenToWorld(endScreen.x, endScreen.y, _uiState.value.camera, viewportSize)
        selectInRect(st, w1.x, w1.y, w2.x, w2.y, additive = false)
        syncSnapshotNow()
    }

    fun onTapWorld(wx: Float, wy: Float, isDoubleTap: Boolean) {
        val st = simState ?: return
        val tuning = _uiState.value.tuning
        val curPlace = placementMode
        if (curPlace != null) {
            if (placeBuilding(st, curPlace, wx, wy, tuning) != null) {
                placementMode = null
            }
            syncSnapshotNow()
            return
        }

        val cmdMode = _uiState.value.commandMode
        if (cmdMode == TouchCommandMode.ATTACK_MOVE) {
            issueAttackMoveOrder(st, wx, wy)
            _uiState.update { it.copy(commandMode = TouchCommandMode.DEFAULT) }
            syncSnapshotNow()
            return
        }
        if (cmdMode == TouchCommandMode.PATROL) {
            issuePatrolOrder(st, wx, wy)
            _uiState.update { it.copy(commandMode = TouchCommandMode.DEFAULT) }
            syncSnapshotNow()
            return
        }

        if (toggleBrazierAt(st, wx, wy) != null) {
            syncSnapshotNow()
            return
        }

        // Check enemy first -> attack order if player units selected
        val enemy = findEnemyAtPoint(st, wx, wy, tuning)
        val selectedUnits = getSelectedUnits(st)
        if (enemy != null && selectedUnits.isNotEmpty()) {
            issueAttackUnitOrder(st, enemy.id)
            syncSnapshotNow()
            return
        }

        // Friendly unit tap
        val friendlyUnit = selectAtPoint(st, wx, wy, additive = false)
        if (friendlyUnit != null) {
            if (isDoubleTap) selectByKind(st, friendlyUnit.kind)
            syncSnapshotNow()
            return
        }

        // Enemy building or friendly building
        val anyBuilding = findBuildingAtPoint(st, wx, wy, null)
        if (anyBuilding != null) {
            if (anyBuilding.faction != st.playerFaction && selectedUnits.isNotEmpty()) {
                issueAttackBuildingOrder(st, anyBuilding.id)
                syncSnapshotNow()
                return
            }
            if (anyBuilding.faction == st.playerFaction) {
                val hasWorkers = selectedUnits.any { it.kind == UnitKind.WORKER }
                if (hasWorkers && anyBuilding.underConstruction) {
                    issueBuildAssistOrder(st, anyBuilding.id)
                } else if (hasWorkers && anyBuilding.hp < anyBuilding.maxHp) {
                    issueRepairOrder(st, anyBuilding.id)
                } else {
                    selectBuildingAtPoint(st, wx, wy)
                }
                syncSnapshotNow()
                return
            }
        }

        // Gold mine or tree harvest when worker selected
        if (selectedUnits.any { it.kind == UnitKind.WORKER }) {
            findMineAtPoint(st, wx, wy)?.let { mine ->
                issueHarvestMineOrder(st, mine.id)
                syncSnapshotNow()
                return
            }
            findTreeAtPoint(st, wx, wy)?.let { tree ->
                issueHarvestTreeOrder(st, tree.id)
                syncSnapshotNow()
                return
            }
        }

        // Otherwise move selected squad or set building rally
        issueMoveOrder(st, wx, wy)
        syncSnapshotNow()
    }

    // --- Abilities, Formations, Stances, Economy ---
    fun castQ() { simState?.let { castPaladinLight(it, tuning = _uiState.value.tuning) }; syncSnapshotNow() }
    fun castR() { simState?.let { castSunwardSlam(it, _uiState.value.tuning) }; syncSnapshotNow() }
    fun castF() { simState?.let { castDivineShield(it, _uiState.value.tuning) }; syncSnapshotNow() }
    fun castZ() {
        val st = simState ?: return
        val cam = _uiState.value.camera
        castBlizzard(st, cam.x, cam.y)
        syncSnapshotNow()
    }
    fun leapSquad() {
        val st = simState ?: return
        val h = getHero(st)
        val tx = (h?.x ?: _uiState.value.camera.x) + if (st.playerFaction == PlayableFaction.ALLIANCE) 120f else -120f
        val ty = h?.y ?: _uiState.value.camera.y
        triggerSquadLeap(st, tx, ty)
        syncSnapshotNow()
    }
    fun stopSelected() { simState?.let { issueStopOrder(it) }; syncSnapshotNow() }
    fun cycleStance() { simState?.let { cycleSelectedUnitsStance(it) }; syncSnapshotNow() }
    fun setStance(stance: UnitStance) { simState?.let { setSelectedUnitsStance(it, stance) }; syncSnapshotNow() }
    fun cycleFormationMode() { simState?.let { cycleFormation(it) }; syncSnapshotNow() }
    fun toggleTimeOfDay() { simState?.let { toggleDayNight(it) }; syncSnapshotNow() }
    fun cycleWeatherMode() { simState?.let { cycleWeather(it) }; syncSnapshotNow() }
    fun callToArms() { simState?.let { triggerCallToArms(it) }; syncSnapshotNow() }
    fun summonPact() { simState?.let { summonCreepPact(it, _uiState.value.tuning) }; syncSnapshotNow() }
    fun buyMerchant(item: MerchantItemId) { simState?.let { buyMerchantItem(it, item) }; syncSnapshotNow() }
    fun hireMerc(kind: UnitKind) { simState?.let { hireMercenary(it, kind, _uiState.value.tuning) }; syncSnapshotNow() }
    fun useItem(slot: Int, heroId: Int? = null) { simState?.let { useHeroLootSlot(it, slot, heroId) }; syncSnapshotNow() }
    fun transferItem(fromHeroId: Int, slot: Int) { simState?.let { transferHeroLootSlot(it, fromHeroId, slot) }; syncSnapshotNow() }
    fun dropItem(heroId: Int, slot: Int) { simState?.let { dropHeroLootSlot(it, heroId, slot) }; syncSnapshotNow() }

    fun selectSubgroupKind(kind: UnitKind) { simState?.let { selectByKind(it, kind) }; syncSnapshotNow() }
    fun selectTownHall() { selectBuildingKind(BuildingKind.TOWNHALL) }
    fun selectBarracks() { selectBuildingKind(BuildingKind.BARRACKS) }
    private fun selectBuildingKind(kind: BuildingKind) {
        val st = simState ?: return
        val b = st.buildings.find { it.hp > 0f && it.faction == st.playerFaction && it.kind == kind } ?: return
        selectBuildingAtPoint(st, b.x, b.y)
        jumpCameraToWorld(b.x, b.y)
        syncSnapshotNow()
    }

    fun selectNextIdleWorker() {
        val st = simState ?: return
        val w = getIdlePlayerWorkers(st).firstOrNull() ?: return
        selectAtPoint(st, w.x, w.y, additive = false)
        jumpCameraToWorld(w.x, w.y)
        syncSnapshotNow()
    }

    fun trainUnit(buildingId: Int, kind: UnitKind) { simState?.let { queueUnitTraining(it, buildingId, kind) }; syncSnapshotNow() }
    fun upgradeTownHallTier(buildingId: Int) { simState?.let { queueTierUpgrade(it, buildingId) }; syncSnapshotNow() }
    fun researchForge(buildingId: Int, up: ForgeUpgradeId) { simState?.let { queueForgeUpgrade(it, buildingId, up) }; syncSnapshotNow() }
    fun reviveHero(kind: UnitKind) { simState?.let { reviveHeroAtAltar(it, kind) }; syncSnapshotNow() }
    fun resumeBuild(buildingId: Int) { simState?.let { resumeBuildingConstruction(it, buildingId) }; syncSnapshotNow() }
    fun cancelBuild(buildingId: Int) { simState?.let { cancelBuildingConstruction(it, buildingId) }; syncSnapshotNow() }
    fun sendTestWave() { simState?.let { spawnEnemyWave(it, 3) }; syncSnapshotNow() }

    fun updateTuning(next: TuningParams) {
        _uiState.update { it.copy(tuning = next) }
    }
    fun resetTuning() {
        _uiState.update { it.copy(tuning = TuningParams()) }
    }

    fun updateKeybind(action: KeybindAction, keyCode: String) {
        val next = reassignKeybind(_uiState.value.controlsSettings, action, keyCode)
        store.saveControlsSettings(next)
        _uiState.update { it.copy(controlsSettings = next) }
    }

    private fun syncSnapshotNow() {
        val st = simState ?: return
        _uiState.update { it.copy(battleHud = buildHudSnapshot(st, placementMode)) }
    }

    override fun onCleared() {
        sound.release()
        super.onCleared()
    }
}
