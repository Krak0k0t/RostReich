package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val BIOME_FULL_SPECIES: Map<BiomeId, List<TreeSpecies>> = mapOf(
    BiomeId.DUSKWOOD to listOf(TreeSpecies.OAK, TreeSpecies.PINE, TreeSpecies.BIRCH, TreeSpecies.AUTUMN_OAK, TreeSpecies.CYPRESS, TreeSpecies.PINE, TreeSpecies.OAK, TreeSpecies.DEADWOOD),
    BiomeId.GLADE to listOf(TreeSpecies.WILLOW, TreeSpecies.BIRCH, TreeSpecies.PINE, TreeSpecies.AUTUMN_OAK, TreeSpecies.OAK, TreeSpecies.CYPRESS, TreeSpecies.WILLOW, TreeSpecies.BIRCH),
    BiomeId.HIGHLANDS to listOf(TreeSpecies.PINE, TreeSpecies.CYPRESS, TreeSpecies.BIRCH, TreeSpecies.OAK, TreeSpecies.DEADWOOD, TreeSpecies.PINE, TreeSpecies.AUTUMN_OAK, TreeSpecies.CYPRESS),
    BiomeId.MIRE to listOf(TreeSpecies.WILLOW, TreeSpecies.DEADWOOD, TreeSpecies.OAK, TreeSpecies.CYPRESS, TreeSpecies.WILLOW, TreeSpecies.PINE, TreeSpecies.DEADWOOD, TreeSpecies.AUTUMN_OAK),
    BiomeId.CITADEL to listOf(TreeSpecies.ASH, TreeSpecies.DEADWOOD, TreeSpecies.PINE, TreeSpecies.CYPRESS, TreeSpecies.ASH, TreeSpecies.AUTUMN_OAK, TreeSpecies.ASH, TreeSpecies.DEADWOOD),
)

private val BIOME_RUIN_KINDS: Map<BiomeId, List<RuinKind>> = mapOf(
    BiomeId.DUSKWOOD to listOf(RuinKind.ARCH, RuinKind.WALL_RUIN, RuinKind.TOWER_RUIN, RuinKind.WAGON, RuinKind.OBELISK),
    BiomeId.GLADE to listOf(RuinKind.OBELISK, RuinKind.ARCH, RuinKind.TOWER_RUIN, RuinKind.WALL_RUIN, RuinKind.WAGON),
    BiomeId.HIGHLANDS to listOf(RuinKind.TOWER_RUIN, RuinKind.WALL_RUIN, RuinKind.OBELISK, RuinKind.ARCH, RuinKind.WAGON),
    BiomeId.MIRE to listOf(RuinKind.OBELISK, RuinKind.ARCH, RuinKind.WAGON, RuinKind.WALL_RUIN, RuinKind.TOWER_RUIN),
    BiomeId.CITADEL to listOf(RuinKind.WALL_RUIN, RuinKind.TOWER_RUIN, RuinKind.OBELISK, RuinKind.ARCH, RuinKind.WAGON),
)

private data class OccupiedSpot(val x: Float, val y: Float, val r: Float)

fun enrichMapScenery(map: MapDefinition): MapDefinition {
    val rng = SeededRng(1412 + map.index * 919)
    val speciesPool = BIOME_FULL_SPECIES.getValue(map.biome)
    val ruinPool = BIOME_RUIN_KINDS.getValue(map.biome)

    if (map.river != null) {
        for (i in map.river.bridges.indices) {
            val br = map.river.bridges[i]
            map.river.bridges[i] = Point2D(getRiverCenterX(map.river, map.worldHeight, br.y).roundToInt().toFloat(), br.y)
        }
    }

    val frontierBaseId = map.goldMines.size + 1
    val mineCandidates = listOf(
        Triple(map.worldWidth - 760f, 740f, 2600),
        Triple(map.worldWidth * 0.62f, map.worldHeight - 480f, 2700),
        Triple(map.worldWidth - 980f, map.worldHeight - 620f, 2900),
    )
    var addedMines = 0
    for ((mx, my, gold) in mineCandidates) {
        if (addedMines >= 2) break
        val rx = mx.roundToInt().toFloat()
        val ry = my.roundToInt().toFloat()
        if (!isClearForScenery(map, rx, ry, 70f)) continue
        map.goldMines.add(MapMineSpec(frontierBaseId + addedMines, rx, ry, gold))
        map.spawns.add(
            MapUnitSpawn(
                faction = Faction.NEUTRAL,
                kind = if (addedMines == 0) UnitKind.WOLF else UnitKind.BOAR,
                x = rx,
                y = ry - 95f,
                facing = (PI * 0.5).toFloat(),
            )
        )
        addedMines++
    }

    val frontierBrazierX = (map.worldWidth - 1180f).roundToInt().toFloat()
    val frontierBrazierY = (map.worldHeight - 760f).roundToInt().toFloat()
    if (isClearForScenery(map, frontierBrazierX, frontierBrazierY, 45f)) {
        map.braziers.add(MapBrazierSpec("frontier-beacon-${map.index}", frontierBrazierX, frontierBrazierY, false))
    }

    val occupied = mutableListOf<OccupiedSpot>()
    for (ta in map.treeAnchors) occupied.add(OccupiedSpot(ta.x, ta.y, 62f))
    for (rk in map.rocks) occupied.add(OccupiedSpot(rk.x, rk.y, 58f))
    for (rn in map.ruins) occupied.add(OccupiedSpot(rn.x, rn.y, 95f))
    for (cf in map.cliffs) occupied.add(OccupiedSpot(cf.x, cf.y, max(cf.w, cf.h) * 0.8f))

    fun hasOverlap(x: Float, y: Float, r: Float): Boolean {
        for (o in occupied) {
            if (hypot(x - o.x, y - o.y) < o.r + r) return true
        }
        return false
    }

    var cliffTries = 0
    while (map.cliffs.size < 22 && cliffTries < 280) {
        cliffTries++
        val x = rng.range(360f, map.worldWidth - 320f)
        val y = when {
            cliffTries % 3 == 0 -> rng.range(240f, map.worldHeight - 240f)
            cliffTries % 2 == 0 -> rng.range(200f, 740f)
            else -> rng.range(map.worldHeight - 780f, map.worldHeight - 200f)
        }
        if (!isClearForScenery(map, x, y, 65f) || hasOverlap(x, y, 78f)) continue
        val w = rng.range(92f, 148f)
        val h = rng.range(34f, 54f)
        map.cliffs.add(CliffSpec(x.roundToInt().toFloat(), y.roundToInt().toFloat(), w.roundToInt().toFloat(), h.roundToInt().toFloat()))
        occupied.add(OccupiedSpot(x, y, 85f))
    }

    var ruinTries = 0
    while (map.ruins.size < 30 && ruinTries < 460) {
        ruinTries++
        val x = rng.range(420f, map.worldWidth - 360f)
        val y = rng.range(260f, map.worldHeight - 240f)
        if (!isClearForScenery(map, x, y, 52f) || hasOverlap(x, y, 82f)) continue
        val kind = ruinPool[map.ruins.size % ruinPool.size]
        val scale = (rng.range(0.92f, 1.28f) * 100f).roundToInt() / 100f
        val variant = map.ruins.size % 2
        val angle = if (kind == RuinKind.WAGON || kind == RuinKind.WALL_RUIN) rng.range(-0.34f, 0.34f) else rng.range(-0.18f, 0.18f)
        map.ruins.add(RuinProp(x.roundToInt().toFloat(), y.roundToInt().toFloat(), kind, scale, variant, angle))
        occupied.add(OccupiedSpot(x, y, 84f))
    }

    var rockTries = 0
    while (map.rocks.size < 68 && rockTries < 450) {
        rockTries++
        val x = rng.range(220f, map.worldWidth - 220f)
        val y = rng.range(220f, map.worldHeight - 220f)
        if (!isClearForScenery(map, x, y, 36f) || hasOverlap(x, y, 46f)) continue
        val isRunestone = map.rocks.size % 9 == 0
        map.rocks.add(
            RockProp(
                x = x.roundToInt().toFloat(),
                y = y.roundToInt().toFloat(),
                scale = (rng.range(0.88f, 1.52f) * 100f).roundToInt() / 100f,
                variant = map.rocks.size % 6,
                isRunestone = isRunestone,
            )
        )
        occupied.add(OccupiedSpot(x, y, 44f))
    }

    var treeTries = 0
    while (map.treeAnchors.size < 240 && treeTries < 2200) {
        treeTries++
        val x: Float
        val y: Float
        if (map.treeAnchors.size > 24 && treeTries % 3 != 0) {
            val seedTree = map.treeAnchors[floor(rng.range(0f, map.treeAnchors.size.toFloat())).toInt().coerceIn(0, map.treeAnchors.lastIndex)]
            val ang = rng.range(0f, (PI * 2).toFloat())
            val dist = rng.range(76f, 175f)
            x = seedTree.x + cos(ang) * dist
            y = seedTree.y + sin(ang) * dist * 0.78f
        } else {
            x = rng.range(140f, map.worldWidth - 140f)
            y = rng.range(160f, map.worldHeight - 160f)
        }
        if (!isClearForScenery(map, x, y, 24f) || hasOverlap(x, y, 50f)) continue
        val sp = speciesPool[map.treeAnchors.size % speciesPool.size]
        val sc = (rng.range(0.92f, 1.35f) * 100f).roundToInt() / 100f
        map.treeAnchors.add(TreeAnchor(x.roundToInt().toFloat(), y.roundToInt().toFloat(), sc, sp))
        occupied.add(OccupiedSpot(x, y, 48f))
    }

    var logTries = 0
    while (map.logs.size < 32 && logTries < 340) {
        logTries++
        val x = rng.range(300f, map.worldWidth - 300f)
        val y = rng.range(240f, map.worldHeight - 240f)
        if (!isClearForScenery(map, x, y, 22f) || hasOverlap(x, y, 36f)) continue
        val ang = (rng.range(-0.55f, 0.55f) * 100f).roundToInt() / 100f
        map.logs.add(LogProp(x.roundToInt().toFloat(), y.roundToInt().toFloat(), ang))
        occupied.add(OccupiedSpot(x, y, 34f))
    }
    return map
}

fun buildMapBraziers(map: MapDefinition, radius: Float): MutableList<Brazier> =
    map.braziers.map { Brazier(it.id, it.x, it.y, it.lit, radius) }.toMutableList()

fun buildMapGoldMines(map: MapDefinition): MutableList<GoldMine> =
    map.goldMines.map { GoldMine(it.id, it.x, it.y, it.gold, it.gold, 30f) }.toMutableList()

private val BIOME_TREE_CYCLE: Map<BiomeId, List<TreeSpecies>> = mapOf(
    BiomeId.DUSKWOOD to listOf(TreeSpecies.PINE, TreeSpecies.OAK, TreeSpecies.BIRCH, TreeSpecies.AUTUMN_OAK, TreeSpecies.CYPRESS),
    BiomeId.GLADE to listOf(TreeSpecies.WILLOW, TreeSpecies.BIRCH, TreeSpecies.PINE, TreeSpecies.AUTUMN_OAK, TreeSpecies.CYPRESS),
    BiomeId.HIGHLANDS to listOf(TreeSpecies.PINE, TreeSpecies.CYPRESS, TreeSpecies.BIRCH, TreeSpecies.OAK, TreeSpecies.DEADWOOD),
    BiomeId.MIRE to listOf(TreeSpecies.WILLOW, TreeSpecies.DEADWOOD, TreeSpecies.OAK, TreeSpecies.CYPRESS, TreeSpecies.PINE),
    BiomeId.CITADEL to listOf(TreeSpecies.ASH, TreeSpecies.DEADWOOD, TreeSpecies.PINE, TreeSpecies.CYPRESS, TreeSpecies.AUTUMN_OAK),
)

fun buildMapTrees(map: MapDefinition, randOffset: (Float, Float) -> Float): MutableList<TreeProp> {
    val cycle = BIOME_TREE_CYCLE.getValue(map.biome)
    return map.treeAnchors.mapIndexed { i, ta ->
        TreeProp(
            id = i + 1,
            x = ta.x + randOffset(-10f, 10f),
            y = ta.y + randOffset(-7f, 7f),
            scale = ta.scale + randOffset(-0.06f, 0.08f),
            variant = i % 3,
            species = ta.species ?: cycle[i % cycle.size],
            lumber = 300,
            maxLumber = 300,
            shakeTimer = 0f,
        )
    }.toMutableList()
}

fun buildMapBushes(
    map: MapDefinition,
    trees: List<TreeProp>,
    randOffset: (Float, Float) -> Float,
): MutableList<BushProp> {
    val bushes = mutableListOf<BushProp>()
    val palette = when (map.biome) {
        BiomeId.DUSKWOOD -> listOf(BushKind.FERN, BushKind.BERRY, BushKind.FLOWER, BushKind.MUSHROOM, BushKind.FERN, BushKind.HEATHER)
        BiomeId.GLADE -> listOf(BushKind.FLOWER, BushKind.FERN, BushKind.BERRY, BushKind.MUSHROOM, BushKind.REED, BushKind.FLOWER)
        BiomeId.HIGHLANDS -> listOf(BushKind.HEATHER, BushKind.FERN, BushKind.BERRY, BushKind.FLOWER, BushKind.HEATHER, BushKind.FERN)
        BiomeId.MIRE -> listOf(BushKind.REED, BushKind.FERN, BushKind.MUSHROOM, BushKind.REED, BushKind.BERRY, BushKind.FERN)
        BiomeId.CITADEL -> listOf(BushKind.HEATHER, BushKind.FERN, BushKind.MUSHROOM, BushKind.REED, BushKind.BERRY, BushKind.HEATHER)
    }

    for (i in trees.indices) {
        val t = trees[i]
        val ang = ((i * 2.17) % (PI * 2)).toFloat()
        val dist = 34f * t.scale + randOffset(6f, 20f)
        val bx = (t.x + cos(ang) * dist).coerceIn(40f, map.worldWidth - 40f)
        val by = (t.y + sin(ang) * dist * 0.72f).coerceIn(40f, map.worldHeight - 40f)
        bushes.add(BushProp(bx, by, 0.85f + randOffset(0f, 0.38f), palette[i % palette.size], i % 3))
        if (i % 4 == 0 && bushes.size < 250) {
            val ang2 = ang + 2.3f
            val dist2 = 42f * t.scale + randOffset(8f, 22f)
            bushes.add(
                BushProp(
                    x = (t.x + cos(ang2) * dist2).coerceIn(40f, map.worldWidth - 40f),
                    y = (t.y + sin(ang2) * dist2 * 0.75f).coerceIn(40f, map.worldHeight - 40f),
                    scale = 0.78f + randOffset(0f, 0.32f),
                    kind = if (i % 8 == 0) BushKind.MUSHROOM else palette[(i + 2) % palette.size],
                    variant = (i + 1) % 3,
                )
            )
        }
    }

    for (i in 0 until 28) {
        val px = ((0.14f + ((i * 37) % 72) * 0.01f) * map.worldWidth + randOffset(-90f, 90f)).coerceIn(260f, map.worldWidth - 260f)
        val py = ((0.16f + ((i * 53) % 68) * 0.01f) * map.worldHeight + randOffset(-70f, 70f)).coerceIn(280f, map.worldHeight - 280f)
        if (!isClearForScenery(map, px, py, 10f)) continue
        bushes.add(BushProp(px, py, 0.9f + randOffset(0f, 0.35f), if (i % 3 == 0) BushKind.HEATHER else BushKind.FLOWER, i % 3))
    }

    if (map.river != null) {
        val r = map.river
        var y = 140f
        while (y < map.worldHeight - 140f) {
            if (r.bridges.none { abs(y - it.y) < 110f }) {
                val cx = getRiverCenterX(r, map.worldHeight, y)
                val side = (if ((floor(y / 120f).toInt() % 2) == 0) -1f else 1f) * (r.width * 0.54f + 10f)
                bushes.add(BushProp(cx + side, y, 0.95f + randOffset(-0.08f, 0.2f), BushKind.REED, floor(y).toInt() % 3))
            }
            y += 120f
        }
    }
    return bushes
}
