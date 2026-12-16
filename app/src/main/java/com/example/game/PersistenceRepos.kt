package com.example.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class TrackOverrideMode { AUTO, MENU, DAY, NIGHT, COMBAT }

data class AudioSettings(
    val volume: Float = 0.72f,
    val muted: Boolean = false,
    val musicPaused: Boolean = false,
    val trackMode: TrackOverrideMode = TrackOverrideMode.AUTO,
)

enum class KeybindAction {
    CENTER_HERO, ATK_MOVE, LEAP, PATROL, STOP,
    HERO_Q, HERO_W, HERO_D, HERO_Z,
    STANCE_CYCLE, FORMATION_CYCLE, WORLD_MAP, DAY_NIGHT, WEATHER, CODEX, PAUSE
}

enum class MousePanMode { RMB_DRAG, MMB, SHIFT_LMB }
enum class RightClickAction { CONTEXT, LEAP }

val DEFAULT_KEYBINDS: Map<KeybindAction, String> = mapOf(
    KeybindAction.CENTER_HERO to "Space",
    KeybindAction.ATK_MOVE to "KeyC",
    KeybindAction.LEAP to "KeyE",
    KeybindAction.PATROL to "KeyP",
    KeybindAction.STOP to "KeyX",
    KeybindAction.HERO_Q to "KeyQ",
    KeybindAction.HERO_W to "KeyR",
    KeybindAction.HERO_D to "KeyF",
    KeybindAction.HERO_Z to "KeyZ",
    KeybindAction.STANCE_CYCLE to "KeyJ",
    KeybindAction.FORMATION_CYCLE to "KeyV",
    KeybindAction.WORLD_MAP to "KeyM",
    KeybindAction.DAY_NIGHT to "KeyN",
    KeybindAction.WEATHER to "Digit4",
    KeybindAction.CODEX to "KeyI",
    KeybindAction.PAUSE to "Escape",
)

data class ControlsSettings(
    val bindings: Map<KeybindAction, String> = DEFAULT_KEYBINDS,
    val panMode: MousePanMode = MousePanMode.RMB_DRAG,
    val rightClickAction: RightClickAction = RightClickAction.CONTEXT,
)

data class ChapterRecord(
    val rank: BattleRank,
    val difficulty: Difficulty,
    val stars: Int,
)

enum class RewardRelicId {
    ELBE_SEAL, HANSE_CHARTER, HARZ_SPUR, LINDWURM_SCALE, EISENKRONE_CROWN
}

val MAP_REWARD_MAP: Map<MapId, RewardRelicId> = mapOf(
    MapId.DUSKWOOD_FORD to RewardRelicId.ELBE_SEAL,
    MapId.MOONWELL_GLADE to RewardRelicId.HANSE_CHARTER,
    MapId.IRONCRAG_PASS to RewardRelicId.HARZ_SPUR,
    MapId.ASHEN_MIRE to RewardRelicId.LINDWURM_SCALE,
    MapId.BLOODTUSK_CITADEL to RewardRelicId.EISENKRONE_CROWN,
)

data class ChapterProgressionState(
    val unlockedChapters: List<MapId>,
    val completedChapters: List<MapId>,
    val records: Map<MapId, ChapterRecord>,
    val rewards: List<RewardRelicId>,
)

fun createInitialProgression(): ChapterProgressionState = ChapterProgressionState(
    unlockedChapters = listOf(MapId.DUSKWOOD_FORD),
    completedChapters = emptyList(),
    records = emptyMap(),
    rewards = emptyList(),
)

fun getNextChapterId(mapId: MapId): MapId? {
    val idx = MAP_ORDER.indexOf(mapId)
    return if (idx < 0 || idx >= MAP_ORDER.size - 1) null else MAP_ORDER[idx + 1]
}

fun isChapterUnlocked(progression: ChapterProgressionState, mapId: MapId, mode: GameMode): Boolean {
    if (mode == GameMode.SKIRMISH) return true
    if (mapId == MapId.DUSKWOOD_FORD) return true
    return progression.unlockedChapters.contains(mapId)
}

fun recordChapterVictory(
    progression: ChapterProgressionState,
    mapId: MapId,
    rank: BattleRank,
    difficulty: Difficulty,
): ChapterProgressionState {
    val stars = when (rank) {
        BattleRank.S -> 3
        BattleRank.A -> 2
        BattleRank.B -> 1
    }
    val existing = progression.records[mapId]
    val nextRecord = if (existing != null && existing.stars > stars) existing else ChapterRecord(rank, difficulty, stars)
    val unlockedSet = progression.unlockedChapters.toMutableSet().apply {
        add(MapId.DUSKWOOD_FORD)
        add(mapId)
        getNextChapterId(mapId)?.let { add(it) }
    }
    val completedSet = progression.completedChapters.toMutableSet().apply { add(mapId) }
    val rewardsSet = progression.rewards.toMutableSet().apply {
        MAP_REWARD_MAP[mapId]?.let { add(it) }
    }
    val nextRecords = progression.records.toMutableMap().apply { put(mapId, nextRecord) }
    return ChapterProgressionState(
        unlockedChapters = MAP_ORDER.filter { it in unlockedSet },
        completedChapters = MAP_ORDER.filter { it in completedSet },
        records = nextRecords,
        rewards = rewardsSet.toList(),
    )
}

fun reassignKeybind(controls: ControlsSettings, action: KeybindAction, newCode: String): ControlsSettings {
    if (newCode.isBlank()) return controls
    val prev = controls.bindings[action] ?: ""
    val next = controls.bindings.toMutableMap()
    for ((k, v) in next) {
        if (k != action && v == newCode && prev.isNotEmpty()) {
            next[k] = prev
        }
    }
    next[action] = newCode
    return controls.copy(bindings = next)
}

fun formatKeyCodeLabel(code: String): String = when {
    code.isBlank() -> "?"
    code == "Space" -> "Space"
    code == "Escape" -> "Esc"
    code == "Backquote" -> "`"
    code == "Period" -> "."
    code.startsWith("Key") -> code.drop(3)
    code.startsWith("Digit") -> code.drop(5)
    else -> code
}

enum class SaveSlotId(val key: String) {
    QUICKSAVE("quicksave"),
    SLOT1("slot1"),
    SLOT2("slot2"),
    SLOT3("slot3"),
}

data class SaveSlotMeta(
    val slotId: SaveSlotId,
    val savedAt: Long,
    val mapId: MapId,
    val difficulty: Difficulty,
    val playerFaction: PlayableFaction,
    val gameMode: GameMode,
    val simTime: Int,
    val gold: Int,
    val lumber: Int,
    val foodUsed: Int,
    val foodCap: Int,
    val tier: Int,
    val heroLevel: Int,
)

fun serializeSimStateToJson(state: SimState, slotId: SaveSlotId): Pair<SaveSlotMeta, String> {
    val pf = state.playerFaction
    val food = getFoodStatus(state, pf)
    val hero = state.units.find { !it.dead && it.faction == pf.toFaction() && it.isHero }
    val meta = SaveSlotMeta(
        slotId = slotId,
        savedAt = System.currentTimeMillis(),
        mapId = state.mapId,
        difficulty = state.difficulty,
        playerFaction = pf,
        gameMode = state.gameMode,
        simTime = state.simTime.roundToInt(),
        gold = (state.resources[pf]?.gold ?: 0f).roundToInt(),
        lumber = (state.resources[pf]?.lumber ?: 0f).roundToInt(),
        foodUsed = food.used,
        foodCap = food.cap,
        tier = getFactionTier(state, pf),
        heroLevel = hero?.level ?: 1,
    )

    val root = JSONObject()
    root.put("version", 1)
    root.put("meta", JSONObject().apply {
        put("slotId", meta.slotId.name)
        put("savedAt", meta.savedAt)
        put("mapId", meta.mapId.id)
        put("difficulty", meta.difficulty.name)
        put("playerFaction", meta.playerFaction.name)
        put("gameMode", meta.gameMode.name)
        put("simTime", meta.simTime)
        put("gold", meta.gold)
        put("lumber", meta.lumber)
        put("foodUsed", meta.foodUsed)
        put("foodCap", meta.foodCap)
        put("tier", meta.tier)
        put("heroLevel", meta.heroLevel)
    })
    root.put("exploredGridB64", Base64.getEncoder().encodeToString(state.exploredGrid))

    val st = JSONObject().apply {
        put("mapId", state.mapId.id)
        put("outcome", state.outcome.name)
        put("playerFaction", state.playerFaction.name)
        put("gameMode", state.gameMode.name)
        put("aiPersonality", state.aiPersonality.name)
        put("fogEnabled", state.fogEnabled)
        put("simTime", state.simTime.toDouble())
        put("difficulty", state.difficulty.name)
        put("nightMix", state.nightMix.toDouble())
        put("targetNightMix", state.targetNightMix.toDouble())
        put("autoCycle", state.autoCycle)
        put("cycleTimer", state.cycleTimer.toDouble())
        put("weather", state.weather.name)
        put("formation", state.formation.name)
        put("pactCharges", state.pactCharges)
        put("callToArmsCooldown", state.callToArmsCooldown.toDouble())
        put("mercenariesHired", state.mercenariesHired)
        put("dragonSlain", state.dragonSlain)
        put("merchantVisited", state.merchantVisited)
        put("elderCreepsSlain", state.elderCreepsSlain)
        put("beastsSlain", state.beastsSlain)
        put("discoveredRunes", state.discoveredRunes)
        put("matchSeed", state.matchSeed)
        put("nextUnitId", state.nextUnitId)
        put("nextBuildingId", state.nextBuildingId)
        put("nextLootId", state.nextLootId)
        put("aiTimer", state.aiTimer.toDouble())
        put("aiWaveTimer", state.aiWaveTimer.toDouble())
        put("shrineOwner", state.shrine.owner.name)
        put("shrineProgress", state.shrine.captureProgress.toDouble())
        put("unlockedLoreIds", JSONArray(state.unlockedLoreIds))
        put("stats", JSONObject().apply {
            put("ordersIssued", state.stats.ordersIssued)
            put("damageDealt", state.stats.damageDealt.toDouble())
            put("enemiesDefeated", state.stats.enemiesDefeated)
            put("alliesLost", state.stats.alliesLost)
            put("wavesSpawned", state.stats.wavesSpawned)
            put("goldGathered", state.stats.goldGathered)
            put("lumberGathered", state.stats.lumberGathered)
            put("creepsKilled", state.stats.creepsKilled)
        })
        put("resources", JSONObject().apply {
            for ((f, r) in state.resources) {
                put(f.name, JSONObject().apply {
                    put("gold", r.gold.toDouble())
                    put("lumber", r.lumber.toDouble())
                })
            }
        })
        put("upgrades", JSONObject().apply {
            for ((f, u) in state.upgrades) {
                put(f.name, JSONObject().apply {
                    put("armor", u.armor)
                    put("weapons", u.weapons)
                    put("clerics", u.clerics)
                })
            }
        })
        put("braziers", JSONArray().apply {
            for (b in state.braziers) {
                put(JSONObject().apply {
                    put("id", b.id)
                    put("lit", b.lit)
                })
            }
        })
        put("goldMines", JSONArray().apply {
            for (m in state.goldMines) {
                put(JSONObject().apply {
                    put("id", m.id)
                    put("gold", m.gold)
                })
            }
        })
        put("quests", JSONArray().apply {
            for (q in state.quests) {
                put(JSONObject().apply {
                    put("id", q.id)
                    put("kind", q.kind)
                    put("titleKey", q.titleKey)
                    put("progress", q.progress)
                    put("target", q.target)
                    put("completed", q.completed)
                    put("rewardGold", q.rewardGold)
                    put("rewardLumber", q.rewardLumber)
                    put("rewardXp", q.rewardXp)
                })
            }
        })
        put("buildings", JSONArray().apply {
            for (b in state.buildings) {
                put(JSONObject().apply {
                    put("id", b.id)
                    put("faction", b.faction.name)
                    put("kind", b.kind.name)
                    put("x", b.x.toDouble())
                    put("y", b.y.toDouble())
                    put("hp", b.hp.toDouble())
                    put("maxHp", b.maxHp.toDouble())
                    put("underConstruction", b.underConstruction)
                    put("buildProgress", b.buildProgress.toDouble())
                    put("rallyX", b.rallyX.toDouble())
                    put("rallyY", b.rallyY.toDouble())
                    put("tier", b.tier)
                    put("isMainBase", b.isMainBase)
                })
            }
        })
        put("units", JSONArray().apply {
            for (u in state.units) {
                put(JSONObject().apply {
                    put("id", u.id)
                    put("name", u.name)
                    put("faction", u.faction.name)
                    put("kind", u.kind.name)
                    put("isHero", u.isHero)
                    put("x", u.x.toDouble())
                    put("y", u.y.toDouble())
                    put("facing", u.facing.toDouble())
                    put("hp", u.hp.toDouble())
                    put("maxHp", u.maxHp.toDouble())
                    put("mana", u.mana.toDouble())
                    put("maxMana", u.maxMana.toDouble())
                    put("dead", u.dead)
                    put("koTimer", u.koTimer.toDouble())
                    put("level", u.level)
                    put("xp", u.xp)
                    put("xpToNext", u.xpToNext)
                    put("kills", u.kills)
                    put("rank", u.rank)
                    put("stance", u.stance.name)
                    put("order", u.order.name)
                    put("targetX", u.targetX.toDouble())
                    put("targetY", u.targetY.toDouble())
                    put("guardX", u.guardX.toDouble())
                    put("guardY", u.guardY.toDouble())
                    put("controlGroup", u.controlGroup ?: -1)
                    put("inventory", JSONArray(u.inventory.map { it.name }))
                })
            }
        })
    }
    root.put("state", st)
    return meta to root.toString()
}

fun deserializeSimStateFromJson(jsonStr: String): Pair<SaveSlotMeta, SimState>? = runCatching {
    val root = JSONObject(jsonStr)
    if (root.optInt("version", 0) != 1) return null
    val metaObj = root.getJSONObject("meta")
    val slotId = SaveSlotId.valueOf(metaObj.getString("slotId"))
    val mapId = MapId.fromId(metaObj.getString("mapId"))
    val difficulty = Difficulty.valueOf(metaObj.getString("difficulty"))
    val pf = PlayableFaction.valueOf(metaObj.optString("playerFaction", PlayableFaction.ALLIANCE.name))
    val gm = GameMode.valueOf(metaObj.optString("gameMode", GameMode.CAMPAIGN.name))
    val meta = SaveSlotMeta(
        slotId = slotId,
        savedAt = metaObj.getLong("savedAt"),
        mapId = mapId,
        difficulty = difficulty,
        playerFaction = pf,
        gameMode = gm,
        simTime = metaObj.getInt("simTime"),
        gold = metaObj.getInt("gold"),
        lumber = metaObj.getInt("lumber"),
        foodUsed = metaObj.getInt("foodUsed"),
        foodCap = metaObj.getInt("foodCap"),
        tier = metaObj.getInt("tier"),
        heroLevel = metaObj.getInt("heroLevel"),
    )

    val st = root.getJSONObject("state")
    val seed = st.optInt("matchSeed", 1337)
    val state = createM01GymState(
        seed = seed,
        tuning = DEFAULT_TUNING,
        difficulty = difficulty,
        mapId = mapId,
        options = CreateMatchOptions(
            playerFaction = pf,
            gameMode = gm,
            aiPersonality = AiPersonality.valueOf(st.optString("aiPersonality", AiPersonality.BALANCED.name)),
            fogEnabled = st.optBoolean("fogEnabled", true),
        ),
    )

    val b64 = root.optString("exploredGridB64", "")
    if (b64.isNotEmpty()) {
        val decoded = Base64.getDecoder().decode(b64)
        val count = min(state.exploredGrid.size, decoded.size)
        for (i in 0 until count) state.exploredGrid[i] = decoded[i]
    }

    state.outcome = BattleOutcome.valueOf(st.optString("outcome", BattleOutcome.PLAYING.name))
    state.simTime = st.optDouble("simTime", 0.0).toFloat()
    state.nightMix = st.optDouble("nightMix", 0.0).toFloat()
    state.targetNightMix = st.optDouble("targetNightMix", 0.0).toFloat()
    state.autoCycle = st.optBoolean("autoCycle", false)
    state.cycleTimer = st.optDouble("cycleTimer", 0.0).toFloat()
    state.weather = WeatherType.valueOf(st.optString("weather", WeatherType.CLEAR.name))
    state.formation = FormationKind.valueOf(st.optString("formation", FormationKind.LINE.name))
    state.pactCharges = st.optInt("pactCharges", 0)
    state.callToArmsCooldown = st.optDouble("callToArmsCooldown", 0.0).toFloat()
    state.mercenariesHired = st.optInt("mercenariesHired", 0)
    state.dragonSlain = st.optBoolean("dragonSlain", false)
    state.merchantVisited = st.optBoolean("merchantVisited", false)
    state.elderCreepsSlain = st.optInt("elderCreepsSlain", 0)
    state.beastsSlain = st.optInt("beastsSlain", 0)
    state.discoveredRunes = st.optInt("discoveredRunes", 0)
    state.nextUnitId = st.optInt("nextUnitId", state.nextUnitId)
    state.nextBuildingId = st.optInt("nextBuildingId", state.nextBuildingId)
    state.nextLootId = st.optInt("nextLootId", state.nextLootId)
    state.aiTimer = st.optDouble("aiTimer", 0.0).toFloat()
    state.aiWaveTimer = st.optDouble("aiWaveTimer", 0.0).toFloat()
    state.shrine.owner = Faction.valueOf(st.optString("shrineOwner", Faction.NEUTRAL.name))
    state.shrine.captureProgress = st.optDouble("shrineProgress", 0.0).toFloat()

    st.optJSONArray("unlockedLoreIds")?.let { arr ->
        state.unlockedLoreIds.clear()
        for (i in 0 until arr.length()) state.unlockedLoreIds.add(arr.getString(i))
    }
    st.optJSONObject("stats")?.let { s ->
        state.stats.ordersIssued = s.optInt("ordersIssued")
        state.stats.damageDealt = s.optDouble("damageDealt").toFloat()
        state.stats.enemiesDefeated = s.optInt("enemiesDefeated")
        state.stats.alliesLost = s.optInt("alliesLost")
        state.stats.wavesSpawned = s.optInt("wavesSpawned")
        state.stats.goldGathered = s.optInt("goldGathered")
        state.stats.lumberGathered = s.optInt("lumberGathered")
        state.stats.creepsKilled = s.optInt("creepsKilled")
    }
    st.optJSONObject("resources")?.let { res ->
        for (f in PlayableFaction.entries) {
            res.optJSONObject(f.name)?.let { fo ->
                state.resources[f]?.gold = fo.optDouble("gold").toFloat()
                state.resources[f]?.lumber = fo.optDouble("lumber").toFloat()
            }
        }
    }
    st.optJSONObject("upgrades")?.let { up ->
        for (f in PlayableFaction.entries) {
            up.optJSONObject(f.name)?.let { fo ->
                state.upgrades[f]?.armor = fo.optInt("armor")
                state.upgrades[f]?.weapons = fo.optInt("weapons")
                state.upgrades[f]?.clerics = fo.optInt("clerics")
            }
        }
    }
    st.optJSONArray("braziers")?.let { arr ->
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.getString("id")
            state.braziers.find { it.id == id }?.lit = o.optBoolean("lit", true)
        }
    }
    st.optJSONArray("goldMines")?.let { arr ->
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.getInt("id")
            state.goldMines.find { it.id == id }?.gold = o.optInt("gold")
        }
    }
    st.optJSONArray("quests")?.let { arr ->
        state.quests.clear()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            state.quests.add(
                MissionQuest(
                    id = o.getString("id"),
                    kind = o.getString("kind"),
                    titleKey = o.getString("titleKey"),
                    progress = o.getInt("progress"),
                    target = o.getInt("target"),
                    completed = o.getBoolean("completed"),
                    rewardGold = o.optInt("rewardGold"),
                    rewardLumber = o.optInt("rewardLumber"),
                    rewardXp = o.optInt("rewardXp"),
                )
            )
        }
    }
    st.optJSONArray("buildings")?.let { arr ->
        state.buildings.clear()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val b = makeBuilding(
                id = o.getInt("id"),
                faction = PlayableFaction.valueOf(o.getString("faction")),
                kind = BuildingKind.valueOf(o.getString("kind")),
                x = o.getDouble("x").toFloat(),
                y = o.getDouble("y").toFloat(),
                underConstruction = o.optBoolean("underConstruction", false),
                isMainBase = o.optBoolean("isMainBase", false),
            )
            b.hp = o.getDouble("hp").toFloat()
            b.maxHp = o.getDouble("maxHp").toFloat()
            b.buildProgress = o.optDouble("buildProgress", 1.0).toFloat()
            b.rallyX = o.optDouble("rallyX", b.x.toDouble()).toFloat()
            b.rallyY = o.optDouble("rallyY", b.y.toDouble()).toFloat()
            b.tier = o.optInt("tier", 1)
            state.buildings.add(b)
        }
    }
    st.optJSONArray("units")?.let { arr ->
        state.units.clear()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val u = makeUnit(
                id = o.getInt("id"),
                faction = Faction.valueOf(o.getString("faction")),
                kind = UnitKind.valueOf(o.getString("kind")),
                x = o.getDouble("x").toFloat(),
                y = o.getDouble("y").toFloat(),
                facing = o.optDouble("facing", 0.0).toFloat(),
                state = state,
            )
            u.name = o.optString("name", u.name)
            u.hp = o.getDouble("hp").toFloat()
            u.maxHp = o.getDouble("maxHp").toFloat()
            u.mana = o.optDouble("mana", 0.0).toFloat()
            u.maxMana = o.optDouble("maxMana", 0.0).toFloat()
            u.dead = o.optBoolean("dead", false)
            u.koTimer = o.optDouble("koTimer", 0.0).toFloat()
            u.level = o.optInt("level", 1)
            u.xp = o.optInt("xp", 0)
            u.xpToNext = o.optInt("xpToNext", 100)
            u.kills = o.optInt("kills", 0)
            u.rank = o.optInt("rank", 0)
            u.stance = runCatching { UnitStance.valueOf(o.optString("stance")) }.getOrDefault(UnitStance.AGGRESSIVE)
            u.order = runCatching { OrderType.valueOf(o.optString("order")) }.getOrDefault(OrderType.IDLE)
            u.targetX = o.optDouble("targetX", u.x.toDouble()).toFloat()
            u.targetY = o.optDouble("targetY", u.y.toDouble()).toFloat()
            u.guardX = o.optDouble("guardX", u.x.toDouble()).toFloat()
            u.guardY = o.optDouble("guardY", u.y.toDouble()).toFloat()
            val cg = o.optInt("controlGroup", -1)
            u.controlGroup = if (cg >= 0) cg else null
            o.optJSONArray("inventory")?.let { inv ->
                u.inventory.clear()
                for (k in 0 until inv.length()) {
                    runCatching { LootKind.valueOf(inv.getString(k)) }.getOrNull()?.let { u.inventory.add(it) }
                }
            }
            state.units.add(u)
        }
    }
    state.events.clear()
    meta to state
}.getOrNull()

class AndroidPersistenceStore(context: Context) {
    private val prefs = context.getSharedPreferences("eisenkrone_prefs_v1", Context.MODE_PRIVATE)

    fun loadAudioSettings(): AudioSettings {
        val raw = prefs.getString("audio", null) ?: return AudioSettings()
        return runCatching {
            val o = JSONObject(raw)
            AudioSettings(
                volume = clampf(o.optDouble("volume", 0.72).toFloat(), 0f, 1f),
                muted = o.optBoolean("muted", false),
                musicPaused = o.optBoolean("musicPaused", false),
                trackMode = runCatching { TrackOverrideMode.valueOf(o.optString("trackMode")) }.getOrDefault(TrackOverrideMode.AUTO),
            )
        }.getOrDefault(AudioSettings())
    }

    fun saveAudioSettings(settings: AudioSettings) {
        val o = JSONObject().apply {
            put("volume", settings.volume.toDouble())
            put("muted", settings.muted)
            put("musicPaused", settings.musicPaused)
            put("trackMode", settings.trackMode.name)
        }
        prefs.edit().putString("audio", o.toString()).apply()
    }

    fun loadControlsSettings(): ControlsSettings {
        val raw = prefs.getString("controls", null) ?: return ControlsSettings()
        return runCatching {
            val o = JSONObject(raw)
            val map = DEFAULT_KEYBINDS.toMutableMap()
            o.optJSONObject("bindings")?.let { b ->
                for (action in KeybindAction.entries) {
                    val v = b.optString(action.name, "")
                    if (v.isNotEmpty()) map[action] = v
                }
            }
            ControlsSettings(
                bindings = map,
                panMode = runCatching { MousePanMode.valueOf(o.optString("panMode")) }.getOrDefault(MousePanMode.RMB_DRAG),
                rightClickAction = runCatching { RightClickAction.valueOf(o.optString("rightClickAction")) }.getOrDefault(RightClickAction.CONTEXT),
            )
        }.getOrDefault(ControlsSettings())
    }

    fun saveControlsSettings(settings: ControlsSettings) {
        val b = JSONObject()
        for ((k, v) in settings.bindings) b.put(k.name, v)
        val o = JSONObject().apply {
            put("bindings", b)
            put("panMode", settings.panMode.name)
            put("rightClickAction", settings.rightClickAction.name)
        }
        prefs.edit().putString("controls", o.toString()).apply()
    }

    fun loadProgression(faction: PlayableFaction): ChapterProgressionState {
        val raw = prefs.getString("prog_${faction.name}", null) ?: return createInitialProgression()
        return runCatching {
            val o = JSONObject(raw)
            val unlocked = mutableSetOf(MapId.DUSKWOOD_FORD)
            o.optJSONArray("unlocked")?.let { arr ->
                for (i in 0 until arr.length()) unlocked.add(MapId.fromId(arr.getString(i)))
            }
            val completed = mutableListOf<MapId>()
            o.optJSONArray("completed")?.let { arr ->
                for (i in 0 until arr.length()) completed.add(MapId.fromId(arr.getString(i)))
            }
            val records = mutableMapOf<MapId, ChapterRecord>()
            o.optJSONObject("records")?.let { rec ->
                for (m in MAP_ORDER) {
                    rec.optJSONObject(m.id)?.let { ro ->
                        records[m] = ChapterRecord(
                            rank = runCatching { BattleRank.valueOf(ro.optString("rank")) }.getOrDefault(BattleRank.B),
                            difficulty = runCatching { Difficulty.valueOf(ro.optString("difficulty")) }.getOrDefault(Difficulty.TACTICIAN),
                            stars = max(1, ro.optInt("stars", 1)),
                        )
                    }
                }
            }
            val rewards = mutableListOf<RewardRelicId>()
            o.optJSONArray("rewards")?.let { arr ->
                for (i in 0 until arr.length()) {
                    runCatching { RewardRelicId.valueOf(arr.getString(i)) }.getOrNull()?.let { rewards.add(it) }
                }
            }
            ChapterProgressionState(
                unlockedChapters = MAP_ORDER.filter { it in unlocked },
                completedChapters = MAP_ORDER.filter { it in completed },
                records = records,
                rewards = rewards,
            )
        }.getOrDefault(createInitialProgression())
    }

    fun saveProgression(faction: PlayableFaction, prog: ChapterProgressionState) {
        val o = JSONObject().apply {
            put("unlocked", JSONArray(prog.unlockedChapters.map { it.id }))
            put("completed", JSONArray(prog.completedChapters.map { it.id }))
            put("rewards", JSONArray(prog.rewards.map { it.name }))
            put("records", JSONObject().apply {
                for ((m, r) in prog.records) {
                    put(m.id, JSONObject().apply {
                        put("rank", r.rank.name)
                        put("difficulty", r.difficulty.name)
                        put("stars", r.stars)
                    })
                }
            })
        }
        prefs.edit().putString("prog_${faction.name}", o.toString()).apply()
    }

    fun clearProgression(faction: PlayableFaction) {
        prefs.edit()
            .remove("prog_${faction.name}")
            .remove("carryover_${faction.name}")
            .apply()
    }

    fun loadCarryover(faction: PlayableFaction): HeroCarryover {
        val raw = prefs.getString("carryover_${faction.name}", null) ?: return HeroCarryover()
        return runCatching {
            val o = JSONObject(raw)
            fun parseHero(key: String): SavedHeroEntry? {
                val h = o.optJSONObject(key) ?: return null
                val inv = mutableListOf<LootKind>()
                h.optJSONArray("inventory")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        runCatching { LootKind.valueOf(arr.getString(i)) }.getOrNull()?.let { inv.add(it) }
                    }
                }
                return SavedHeroEntry(
                    level = h.optInt("level", 1),
                    xp = h.optInt("xp", 0),
                    xpToNext = h.optInt("xpToNext", 100),
                    inventory = inv,
                )
            }
            HeroCarryover(
                paladin = parseHero("paladin"),
                archmage = parseHero("archmage"),
                warboss = parseHero("warboss"),
            )
        }.getOrDefault(HeroCarryover())
    }

    fun saveCarryover(faction: PlayableFaction, carryover: HeroCarryover) {
        fun encodeHero(e: SavedHeroEntry?): JSONObject? = e?.let {
            JSONObject().apply {
                put("level", it.level)
                put("xp", it.xp)
                put("xpToNext", it.xpToNext)
                put("inventory", JSONArray(it.inventory.map { l -> l.name }))
            }
        }
        val o = JSONObject().apply {
            encodeHero(carryover.paladin)?.let { put("paladin", it) }
            encodeHero(carryover.archmage)?.let { put("archmage", it) }
            encodeHero(carryover.warboss)?.let { put("warboss", it) }
        }
        prefs.edit().putString("carryover_${faction.name}", o.toString()).apply()
    }

    fun saveGameToSlot(slotId: SaveSlotId, state: SimState): SaveSlotMeta? = runCatching {
        val (meta, json) = serializeSimStateToJson(state, slotId)
        prefs.edit().putString("save_${slotId.key}", json).apply()
        meta
    }.getOrNull()

    fun loadGameFromSlot(slotId: SaveSlotId): Pair<SaveSlotMeta, SimState>? {
        val raw = prefs.getString("save_${slotId.key}", null) ?: return null
        return deserializeSimStateFromJson(raw)
    }

    fun deleteSaveSlot(slotId: SaveSlotId) {
        prefs.edit().remove("save_${slotId.key}").apply()
    }

    fun listSaveSlots(): List<Pair<SaveSlotId, SaveSlotMeta?>> = SaveSlotId.entries.map { slot ->
        val raw = prefs.getString("save_${slot.key}", null)
        val meta = raw?.let { deserializeSimStateFromJson(it)?.first }
        slot to meta
    }

    fun getLatestSaveSlot(): SaveSlotMeta? =
        listSaveSlots().mapNotNull { it.second }.maxByOrNull { it.savedAt }

    fun getString(key: String, def: String): String = prefs.getString(key, def) ?: def
    fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply()
}
