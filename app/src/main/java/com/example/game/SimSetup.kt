package com.example.game

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class CreateMatchOptions(
    val playerFaction: PlayableFaction = PlayableFaction.ALLIANCE,
    val gameMode: GameMode = GameMode.CAMPAIGN,
    val aiPersonality: AiPersonality = AiPersonality.BALANCED,
    val startingResources: SkirmishResources = SkirmishResources.STANDARD,
    val fogEnabled: Boolean = true,
    val heroCarryover: HeroCarryover? = null,
)

private val PROCEDURAL_TREE_BY_BIOME = mapOf(
    BiomeId.DUSKWOOD to listOf(TreeSpecies.PINE, TreeSpecies.OAK, TreeSpecies.BIRCH, TreeSpecies.AUTUMN_OAK, TreeSpecies.CYPRESS),
    BiomeId.GLADE to listOf(TreeSpecies.WILLOW, TreeSpecies.BIRCH, TreeSpecies.PINE, TreeSpecies.AUTUMN_OAK),
    BiomeId.HIGHLANDS to listOf(TreeSpecies.PINE, TreeSpecies.CYPRESS, TreeSpecies.OAK, TreeSpecies.DEADWOOD),
    BiomeId.MIRE to listOf(TreeSpecies.WILLOW, TreeSpecies.DEADWOOD, TreeSpecies.OAK, TreeSpecies.CYPRESS),
    BiomeId.CITADEL to listOf(TreeSpecies.ASH, TreeSpecies.DEADWOOD, TreeSpecies.PINE, TreeSpecies.AUTUMN_OAK),
)

private val PROCEDURAL_BUSH_BY_BIOME = mapOf(
    BiomeId.DUSKWOOD to listOf(BushKind.FERN, BushKind.BERRY, BushKind.FLOWER, BushKind.MUSHROOM, BushKind.HEATHER),
    BiomeId.GLADE to listOf(BushKind.FLOWER, BushKind.FERN, BushKind.BERRY, BushKind.MUSHROOM, BushKind.REED),
    BiomeId.HIGHLANDS to listOf(BushKind.HEATHER, BushKind.FERN, BushKind.BERRY, BushKind.FLOWER),
    BiomeId.MIRE to listOf(BushKind.REED, BushKind.FERN, BushKind.MUSHROOM, BushKind.BERRY),
    BiomeId.CITADEL to listOf(BushKind.HEATHER, BushKind.FERN, BushKind.MUSHROOM, BushKind.BERRY),
)

private val PROCEDURAL_RUIN_KINDS = listOf(
    RuinKind.ARCH, RuinKind.WALL_RUIN, RuinKind.OBELISK, RuinKind.WAGON, RuinKind.TOWER_RUIN
)

private val PROC_QUEST_POOL = listOf(
    "proc-hunt-beasts", "proc-runestones", "proc-watchfires", "proc-timber-quota",
    "proc-gold-quota", "proc-explorer", "proc-slay-dragon", "proc-frontier-beacon",
    "proc-relic-ruins", "proc-mercenary-pact", "proc-hero-ascension",
)

fun buildQuestFromTemplate(
    id: String,
    map: MapDefinition,
    exploredTotal: Int,
    currentLit: Int,
    currentGold: Float,
    currentLumber: Float,
    currentExplored: Int,
): MissionQuest = when (id) {
    "proc-hunt-beasts" -> MissionQuest(id, "bonus", "questProcHuntBeasts", 0, 3, false, 145, 75, 95)
    "proc-runestones" -> MissionQuest(id, "bonus", "questProcRunestones", 0, 2, false, 130, 80, 90)
    "proc-watchfires" -> MissionQuest(id, "bonus", "questProcWatchfires", 0, min(map.braziers.size, currentLit + 2), false, 135, 85, 85)
    "proc-timber-quota" -> MissionQuest(id, "bonus", "questProcTimberQuota", 0, max(320, floor(currentLumber).toInt() + 180), false, 155, 50, 80)
    "proc-gold-quota" -> MissionQuest(id, "bonus", "questProcGoldQuota", 0, max(520, floor(currentGold).toInt() + 260), false, 90, 140, 85)
    "proc-explorer" -> MissionQuest(id, "bonus", "questProcExplorer", 0, min(exploredTotal, max(45, currentExplored + 45)), false, 150, 95, 100)
    "proc-slay-dragon" -> MissionQuest(id, "bonus", "questProcSlayDragon", 0, 1, false, 260, 150, 160)
    "proc-frontier-beacon" -> MissionQuest(id, "bonus", "questProcFrontierBeacon", 0, 1, false, 165, 95, 110)
    "proc-relic-ruins" -> MissionQuest(id, "bonus", "questProcRelicRuins", 0, 4, false, 175, 105, 120)
    "proc-mercenary-pact" -> MissionQuest(id, "bonus", "questProcMercenaryPact", 0, 2, false, 140, 100, 95)
    else -> MissionQuest("proc-hero-ascension", "bonus", "questProcHeroAscension", 1, 3, false, 150, 85, 115)
}

fun createProceduralQuests(
    seed: Int,
    map: MapDefinition,
    exploredTotal: Int,
    excludeIds: Set<String> = emptySet(),
    currentLit: Int = 0,
    currentGold: Float = 0f,
    currentLumber: Float = 0f,
    currentExplored: Int = 0,
): List<MissionQuest> {
    val qRng = SeededRng(seed xor 0x51f2d9b3)
    val pool = PROC_QUEST_POOL.toMutableList()
    for (i in pool.lastIndex downTo 1) {
        val j = qRng.int(0, i)
        val tmp = pool[i]
        pool[i] = pool[j]
        pool[j] = tmp
    }
    val out = mutableListOf<MissionQuest>()
    for (id in pool) {
        if (excludeIds.contains(id)) continue
        if (id == "proc-watchfires" && currentLit >= map.braziers.size) continue
        if (id == "proc-explorer" && currentExplored >= exploredTotal - 10) continue
        if (out.size >= 2) break
        out.add(buildQuestFromTemplate(id, map, exploredTotal, currentLit, currentGold, currentLumber, currentExplored))
    }
    return out
}

private fun applySeededProceduralScenery(
    rng: SeededRng,
    map: MapDefinition,
    trees: MutableList<TreeProp>,
    bushes: MutableList<BushProp>,
    rocks: MutableList<RockProp>,
    ruins: MutableList<RuinProp>,
    units: MutableList<Unit>,
    startUnitId: Int,
): Int {
    var nextUnitId = startUnitId
    val speciesPool = PROCEDURAL_TREE_BY_BIOME.getValue(map.biome)
    val bushPool = PROCEDURAL_BUSH_BY_BIOME.getValue(map.biome)
    fun isInSafeCorner(x: Float, y: Float) = x < 760f && y < 340f
    fun isNearKey(x: Float, y: Float, minDist: Float): Boolean {
        val minSq = minDist * minDist
        for (u in units) if (distSq(x, y, u.x, u.y) < minSq) return true
        val keys = listOf(
            map.allianceBase.townHall, map.bloodtuskBase.townHall,
            map.shrine, map.merchant, map.mercCamp,
        )
        return keys.any { distSq(x, y, it.x, it.y) < minSq }
    }

    var nextTreeId = trees.size + 1
    var attempts = 0
    var addedTrees = 0
    while (addedTrees < 18 && attempts < 140) {
        attempts++
        val x = rng.range(180f, map.worldWidth - 180f)
        val y = rng.range(180f, map.worldHeight - 180f)
        if (isInSafeCorner(x, y) || !isClearForScenery(map, x, y, 200f)) continue
        if (trees.any { distSq(it.x, it.y, x, y) < 62f * 62f }) continue
        val species = speciesPool[rng.int(0, speciesPool.lastIndex)]
        val scale = rng.range(0.84f, 1.24f)
        trees.add(TreeProp(nextTreeId++, x, y, scale, rng.int(0, 2), species, 300, 300, 0f))
        addedTrees++
        val ang = rng.range(0f, (PI * 2).toFloat())
        val d = 30f * scale + rng.range(6f, 16f)
        bushes.add(
            BushProp(
                clampf(x + cos(ang) * d, 48f, map.worldWidth - 48f),
                clampf(y + sin(ang) * d * 0.78f, 48f, map.worldHeight - 48f),
                rng.range(0.8f, 1.22f),
                bushPool[rng.int(0, bushPool.lastIndex)],
                rng.int(0, 2),
            )
        )
    }

    repeat(30) {
        val x = rng.range(160f, map.worldWidth - 160f)
        val y = rng.range(160f, map.worldHeight - 160f)
        if (!isInSafeCorner(x, y) && isClearForScenery(map, x, y, 160f)) {
            bushes.add(BushProp(x, y, rng.range(0.78f, 1.26f), bushPool[rng.int(0, bushPool.lastIndex)], rng.int(0, 2)))
        }
    }

    var addedRocks = 0
    var rTries = 0
    while (rTries < 60 && addedRocks < 9) {
        rTries++
        val x = rng.range(240f, map.worldWidth - 240f)
        val y = rng.range(240f, map.worldHeight - 240f)
        if (isInSafeCorner(x, y) || !isClearForScenery(map, x, y, 220f)) continue
        if (rocks.any { distSq(it.x, it.y, x, y) < 88f * 88f }) continue
        rocks.add(RockProp(x, y, rng.range(0.9f, 1.38f), rng.int(0, 5), isCrystal = rng.chance(0.28)))
        addedRocks++
    }

    var addedRuins = 0
    var rnTries = 0
    while (rnTries < 50 && addedRuins < 3) {
        rnTries++
        val x = rng.range(380f, map.worldWidth - 380f)
        val y = rng.range(320f, map.worldHeight - 320f)
        if (isInSafeCorner(x, y) || !isClearForScenery(map, x, y, 240f)) continue
        if (ruins.any { distSq(it.x, it.y, x, y) < 260f * 260f } || isNearKey(x, y, 300f)) continue
        ruins.add(RuinProp(x, y, PROCEDURAL_RUIN_KINDS[rng.int(0, PROCEDURAL_RUIN_KINDS.lastIndex)], rng.range(0.95f, 1.18f), rng.int(0, 2), rng.range(-0.35f, 0.35f)))
        addedRuins++
    }

    var packsAdded = 0
    var pTries = 0
    while (pTries < 65 && packsAdded < 2) {
        pTries++
        val x = rng.range(360f, map.worldWidth - 360f)
        val y = rng.range(360f, map.worldHeight - 360f)
        if (isInSafeCorner(x, y) || !isClearForScenery(map, x, y, 240f) || isNearKey(x, y, 520f)) continue
        val kind = if (packsAdded == 0 || rng.chance(0.6)) UnitKind.WOLF else UnitKind.BOAR
        val count = if (kind == UnitKind.WOLF) 2 else 1
        for (k in 0 until count) {
            val ang = rng.range(0f, (PI * 2).toFloat())
            units.add(
                makeUnit(
                    nextUnitId++,
                    Faction.NEUTRAL,
                    kind,
                    clampf(x + if (k == 0) 0f else cos(ang) * 44f, 90f, map.worldWidth - 90f),
                    clampf(y + if (k == 0) 0f else sin(ang) * 44f, 90f, map.worldHeight - 90f),
                    rng.range(0f, (PI * 2).toFloat()),
                )
            )
        }
        packsAdded++
    }
    return nextUnitId
}

private fun createMapQuests(
    mapId: MapId,
    playerFaction: PlayableFaction,
    gameMode: GameMode,
    seed: Int,
    exploredTotal: Int,
): MutableList<MissionQuest> {
    val primary = MissionQuest(
        id = "primary-victory",
        kind = "primary",
        titleKey = if (playerFaction == PlayableFaction.BLOODTUSK) "questPrimaryEnemy_${mapId.id}" else "questPrimary_${mapId.id}",
        progress = 0,
        target = 1,
    )
    if (gameMode == GameMode.SKIRMISH) {
        val map = MapsRegistry.getMapDefinition(mapId)
        val initialLit = map.braziers.count { it.lit }
        return (listOf(primary) + createProceduralQuests(seed, map, exploredTotal, emptySet(), initialLit, 280f, 180f, 0)).toMutableList()
    }
    val bonus = when (mapId) {
        MapId.DUSKWOOD_FORD -> listOf(
            MissionQuest("capture-shrine", "bonus", "questCaptureShrine", 0, 1, false, 120, 60, 75),
            MissionQuest("slay-golem", "bonus", "questSlayGolem", 0, 1, false, 140, 80, 100),
        )
        MapId.MOONWELL_GLADE -> listOf(
            MissionQuest("tier-2", "bonus", "questTier2", 0, 1, false, 150, 90, 90),
            MissionQuest("visit-merchant", "bonus", "questVisitMerchant", 0, 1, false, 110, 70, 80),
        )
        MapId.IRONCRAG_PASS -> listOf(
            MissionQuest("build-altar-archmage", "bonus", "questSummonArchmage", 0, 1, false, 160, 100, 110),
            MissionQuest("train-knights", "bonus", "questTrainKnights", 0, 2, false, 130, 80, 85),
        )
        MapId.ASHEN_MIRE -> listOf(
            MissionQuest("tier-3", "bonus", "questTier3", 0, 1, false, 200, 120, 120),
            MissionQuest("train-gryphon", "bonus", "questTrainGryphon", 0, 1, false, 150, 90, 100),
        )
        MapId.BLOODTUSK_CITADEL -> listOf(
            MissionQuest("slay-creeps-2", "bonus", "questSlayCreeps2", 0, 2, false, 160, 100, 120),
            MissionQuest("forge-mastery", "bonus", "questForgeMastery", 0, 3, false, 180, 110, 110),
        )
    }
    return (listOf(primary) + bonus).toMutableList()
}

fun applySavedHeroSnapshot(unit: Unit, entry: SavedHeroEntry?) {
    if (entry == null || !unit.isHero) return
    val lvl = entry.level.coerceIn(1, 6)
    val bonusLevels = lvl - 1
    unit.level = lvl
    unit.xpToNext = lvl * 100
    unit.xp = entry.xp.coerceIn(0, unit.xpToNext)
    unit.maxHp += bonusLevels * 55f
    unit.hp = unit.maxHp
    unit.maxMana += bonusLevels * 15f
    unit.mana = unit.maxMana
    unit.inventory.clear()
    val items = entry.inventory.take(MAX_HERO_INVENTORY)
    unit.inventory.addAll(items)
    val crownCount = items.count { it == LootKind.CROWN }
    if (crownCount > 0) {
        unit.maxHp += crownCount * 80f
        unit.hp = unit.maxHp
    }
}

fun createM01GymState(
    seed: Int = 1337,
    tuning: TuningParams? = DEFAULT_TUNING,
    difficulty: Difficulty = Difficulty.TACTICIAN,
    mapId: MapId = MapId.DUSKWOOD_FORD,
    options: CreateMatchOptions = CreateMatchOptions(),
): SimState {
    val rng = SeededRng(seed)
    val map = MapsRegistry.getMapDefinition(mapId)
    val brazierRadius = tuning?.brazierVisionRadius ?: 195f
    val playerFaction = options.playerFaction
    val playerFactionEnum = playerFaction.toFaction()
    val gameMode = options.gameMode
    val aiPersonality = options.aiPersonality
    val startingResources = options.startingResources
    val fogEnabled = options.fogEnabled

    val braziers = buildMapBraziers(map, brazierRadius)
    val goldMines = buildMapGoldMines(map)
    val trees = buildMapTrees(map) { minV, maxV -> rng.range(minV, maxV) }
    val bushes = buildMapBushes(map, trees) { minV, maxV -> rng.range(minV, maxV) }
    val rocks = map.rocks.map { it.copy(x = it.x + rng.range(-7f, 7f), y = it.y + rng.range(-5f, 5f)) }.toMutableList()

    var nextBuildingId = 1
    val buildings = mutableListOf(
        makeBuilding(nextBuildingId++, PlayableFaction.ALLIANCE, BuildingKind.TOWNHALL, map.allianceBase.townHall.x, map.allianceBase.townHall.y, false, true),
        makeBuilding(nextBuildingId++, PlayableFaction.ALLIANCE, BuildingKind.BARRACKS, map.allianceBase.barracks.x, map.allianceBase.barracks.y, false, false),
        makeBuilding(nextBuildingId++, PlayableFaction.ALLIANCE, BuildingKind.TOWER, map.allianceBase.tower.x, map.allianceBase.tower.y, false, false),
        makeBuilding(nextBuildingId++, PlayableFaction.BLOODTUSK, BuildingKind.TOWNHALL, map.bloodtuskBase.townHall.x, map.bloodtuskBase.townHall.y, false, true),
        makeBuilding(nextBuildingId++, PlayableFaction.BLOODTUSK, BuildingKind.BARRACKS, map.bloodtuskBase.barracks.x, map.bloodtuskBase.barracks.y, false, false),
        makeBuilding(nextBuildingId++, PlayableFaction.BLOODTUSK, BuildingKind.TOWER, map.bloodtuskBase.tower.x, map.bloodtuskBase.tower.y, false, false),
    )

    val units = mutableListOf<Unit>()
    var nextId = 1
    var btCombatIdx = 0
    for (sp in map.spawns) {
        val u = makeUnit(nextId++, sp.faction, sp.kind, sp.x, sp.y, sp.facing)
        if (sp.faction == playerFactionEnum && sp.kind != UnitKind.WORKER) {
            u.selected = true
            u.controlGroup = sp.controlGroup ?: if (sp.faction == Faction.BLOODTUSK) { if (btCombatIdx++ < 4) 1 else 2 } else null
        }
        if (playerFaction == PlayableFaction.BLOODTUSK && u.kind == UnitKind.WARBOSS) {
            val wolfhart = u.copy(isHero = true, maxHp = 620f, hp = 620f, maxMana = 150f, mana = 150f, controlGroup = 1, selected = true)
            units.add(wolfhart)
            continue
        }
        units.add(u)
    }

    if (playerFaction == PlayableFaction.BLOODTUSK && units.none { it.faction == Faction.BLOODTUSK && it.kind == UnitKind.WARBOSS }) {
        val hx = clampf(map.bloodtuskBase.townHall.x - 185f, 90f, map.worldWidth - 90f)
        val hy = clampf(map.bloodtuskBase.townHall.y, 110f, map.worldHeight - 110f)
        val wolfhart = makeUnit(nextId++, Faction.BLOODTUSK, UnitKind.WARBOSS, hx, hy, PI.toFloat()).copy(
            isHero = true, maxHp = 580f, hp = 580f, maxMana = 150f, mana = 150f, selected = true, controlGroup = 1,
        )
        units.add(0, wolfhart)
    }

    val heroCarryover = if (gameMode == GameMode.CAMPAIGN) options.heroCarryover else null
    if (heroCarryover != null) {
        for (u in units) {
            if (u.faction == playerFactionEnum && u.isHero) {
                when (u.kind) {
                    UnitKind.PALADIN -> applySavedHeroSnapshot(u, heroCarryover.paladin)
                    UnitKind.ARCHMAGE -> applySavedHeroSnapshot(u, heroCarryover.archmage)
                    UnitKind.WARBOSS -> applySavedHeroSnapshot(u, heroCarryover.warboss)
                    else -> Unit
                }
            }
        }
    }

    val pRes = when (startingResources) {
        SkirmishResources.DEATHMATCH -> FactionResources(1800f, 1200f)
        SkirmishResources.RICH -> FactionResources(750f, 450f)
        SkirmishResources.STANDARD -> FactionResources(280f, 180f)
    }
    val aiRes = when (startingResources) {
        SkirmishResources.DEATHMATCH -> FactionResources(1400f, 900f)
        SkirmishResources.RICH -> FactionResources(520f, 320f)
        SkirmishResources.STANDARD -> FactionResources(190f, 130f)
    }

    val ruins = map.ruins.map { it.copy() }.toMutableList()
    nextId = applySeededProceduralScenery(rng, map, trees, bushes, rocks, ruins, units, nextId)

    val exploredCols = ceil(map.worldWidth / EXPLORED_CELL_SIZE).toInt()
    val exploredRows = ceil(map.worldHeight / EXPLORED_CELL_SIZE).toInt()
    val exploredGrid = ByteArray(exploredCols * exploredRows)
    if (!fogEnabled) exploredGrid.fill(1)

    val playerHall = if (playerFaction == PlayableFaction.ALLIANCE) map.allianceBase.townHall else map.bloodtuskBase.townHall
    val state = SimState(
        mapId = map.id,
        biome = map.biome,
        playerFaction = playerFaction,
        gameMode = gameMode,
        aiPersonality = aiPersonality,
        fogEnabled = fogEnabled,
        heroCarryover = heroCarryover,
        worldWidth = map.worldWidth,
        worldHeight = map.worldHeight,
        difficulty = difficulty,
        nightMix = if (map.startNight) 1f else 0f,
        targetNightMix = if (map.startNight) 1f else 0f,
        autoCycle = map.autoCycle,
        weather = map.defaultWeather,
        windStrength = if (map.defaultWeather == WeatherType.WIND) 1f else 0.35f,
        lightningTimer = 7f,
        upgrades = mutableMapOf(
            PlayableFaction.ALLIANCE to FactionUpgrades(),
            PlayableFaction.BLOODTUSK to FactionUpgrades(),
        ),
        baseAlertX = playerHall.x,
        baseAlertY = playerHall.y,
        skirmishX = map.shrine.x,
        skirmishY = map.shrine.y,
        brazierFuelTimer = 22f,
        resources = mutableMapOf(
            PlayableFaction.ALLIANCE to if (playerFaction == PlayableFaction.ALLIANCE) pRes else aiRes,
            PlayableFaction.BLOODTUSK to if (playerFaction == PlayableFaction.BLOODTUSK) pRes else aiRes,
        ),
        units = units,
        nextUnitId = nextId,
        buildings = buildings,
        nextBuildingId = nextBuildingId,
        goldMines = goldMines,
        exploredGrid = exploredGrid,
        exploredCols = exploredCols,
        exploredRows = exploredRows,
        exploredCellSize = EXPLORED_CELL_SIZE,
        aiTimer = if (aiPersonality == AiPersonality.RUSHER) 0.9f else 1.5f,
        aiWaveTimer = when (aiPersonality) {
            AiPersonality.RUSHER -> 11f
            AiPersonality.TURTLE -> 22f
            AiPersonality.BALANCED -> 16f
        },
        braziers = braziers,
        shrine = ShrineState(map.shrine.x, map.shrine.y),
        watchtower = map.watchtower.x to map.watchtower.y,
        merchant = MerchantShop(map.merchant.x, map.merchant.y, 34f, 0f),
        mercCamp = MercenaryCamp(map.mercCamp.x, map.mercCamp.y, 40f),
        manaFountain = ManaFountain(map.manaFountain.x, map.manaFountain.y, 42f, 0f),
        dragonLair = DragonLair(map.dragonLair.x, map.dragonLair.y, 46f),
        proceduralQuestsSpawned = gameMode == GameMode.SKIRMISH,
        matchSeed = seed,
        watchfireMoraleActive = braziers.count { it.lit } >= 2,
        quests = createMapQuests(mapId, playerFaction, gameMode, seed, exploredGrid.size),
        trees = trees,
        bushes = bushes,
        rocks = rocks,
        ruins = ruins,
        projectiles = MutableList(PROJECTILE_POOL_SIZE) { Projectile() },
        particles = MutableList(PARTICLE_POOL_SIZE) { Particle() },
        trails = MutableList(TRAIL_POOL_SIZE) { TrailPoint() },
        shockwaves = MutableList(SHOCKWAVE_POOL_SIZE) { Shockwave() },
        floatingNumbers = MutableList(FLOAT_POOL_SIZE) { FloatingNumber() },
        pings = MutableList(PING_POOL_SIZE) { MovePing() },
        footprints = MutableList(FOOTPRINT_POOL_SIZE) { Footprint() },
    )

    for (faction in listOf(Faction.ALLIANCE, Faction.BLOODTUSK)) {
        val fw = state.units.filter { it.faction == faction && it.kind == UnitKind.WORKER }
        fw.getOrNull(0)?.let { w -> findNearestMine(state, w.x, w.y)?.let { assignWorkerToMine(w, it) } }
        fw.getOrNull(1)?.let { w -> findNearestTree(state, w.x, w.y)?.let { assignWorkerToTree(w, it) } }
    }
    if (tuning != null) updateExploredGrid(state, tuning)
    return state
}
