package com.example.game

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class Point2D(val x: Float, val y: Float)

data class RoadSegment(
    val points: List<Point2D>,
    val width: Float,
)

data class RiverSpec(
    val topX: Float,
    val midX1: Float,
    val midX2: Float,
    val botX: Float,
    val width: Float,
    val bridges: MutableList<Point2D>,
)

data class MapUnitSpawn(
    val faction: Faction,
    val kind: UnitKind,
    val x: Float,
    val y: Float,
    val facing: Float,
    val controlGroup: Int? = null,
)

data class MapBaseLayout(
    val townHall: Point2D,
    val barracks: Point2D,
    val tower: Point2D,
)

data class MapMineSpec(val id: Int, val x: Float, val y: Float, val gold: Int)
data class MapBrazierSpec(val id: String, val x: Float, val y: Float, val lit: Boolean)
data class TreeAnchor(val x: Float, val y: Float, val scale: Float, val species: TreeSpecies? = null)
data class LogProp(val x: Float, val y: Float, val angle: Float)
data class CliffSpec(val x: Float, val y: Float, val w: Float, val h: Float)

data class MapDefinition(
    val id: MapId,
    val index: Int,
    val biome: BiomeId,
    val worldWidth: Float,
    val worldHeight: Float,
    val startNight: Boolean,
    val autoCycle: Boolean,
    val defaultWeather: WeatherType,
    val initialCam: Point2D,
    val shrine: Point2D,
    val watchtower: Point2D,
    val merchant: Point2D,
    val mercCamp: Point2D,
    val manaFountain: Point2D,
    val dragonLair: Point2D,
    val allianceBase: MapBaseLayout,
    val bloodtuskBase: MapBaseLayout,
    val goldMines: MutableList<MapMineSpec>,
    val braziers: MutableList<MapBrazierSpec>,
    val river: RiverSpec?,
    val roads: List<RoadSegment>,
    val treeAnchors: MutableList<TreeAnchor>,
    val rocks: MutableList<RockProp>,
    val ruins: MutableList<RuinProp>,
    val logs: MutableList<LogProp>,
    val cliffs: MutableList<CliffSpec>,
    val spawns: MutableList<MapUnitSpawn>,
)

val MAP_ORDER: List<MapId> = listOf(
    MapId.DUSKWOOD_FORD,
    MapId.MOONWELL_GLADE,
    MapId.IRONCRAG_PASS,
    MapId.ASHEN_MIRE,
    MapId.BLOODTUSK_CITADEL,
)

fun distToSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
    val vx = bx - ax
    val vy = by - ay
    val lenSq = vx * vx + vy * vy
    if (lenSq <= 0.0001f) return hypot(px - ax, py - ay)
    val t = max(0f, min(1f, ((px - ax) * vx + (py - ay) * vy) / lenSq))
    return hypot(px - (ax + t * vx), py - (ay + t * vy))
}

fun getRiverCenterX(river: RiverSpec, worldH: Float, y: Float): Float {
    val t = max(0f, min(1f, y / worldH))
    val omt = 1f - t
    return (
        omt * omt * omt * river.topX +
            3f * omt * omt * t * river.midX1 +
            3f * omt * t * t * river.midX2 +
            t * t * t * river.botX
        )
}

fun isClearForScenery(map: MapDefinition, x: Float, y: Float, pad: Float): Boolean {
    if (x < 95f || x > map.worldWidth - 95f || y < 110f || y > map.worldHeight - 110f) {
        return false
    }
    if (x < 720f && y < 300f) return false

    val basePoints = listOf(
        map.allianceBase.townHall,
        map.allianceBase.barracks,
        map.allianceBase.tower,
        map.bloodtuskBase.townHall,
        map.bloodtuskBase.barracks,
        map.bloodtuskBase.tower,
        map.shrine,
        map.watchtower,
        map.merchant,
        map.mercCamp,
        map.manaFountain,
        map.dragonLair,
    )
    for (p in basePoints) {
        if (hypot(x - p.x, y - p.y) < 230f + pad) return false
    }
    for (m in map.goldMines) {
        if (hypot(x - m.x, y - m.y) < 165f + pad) return false
    }
    for (b in map.braziers) {
        if (hypot(x - b.x, y - b.y) < 110f + pad) return false
    }
    for (sp in map.spawns) {
        if (hypot(x - sp.x, y - sp.y) < 120f + pad) return false
    }
    if (map.river != null) {
        val rx = getRiverCenterX(map.river, map.worldHeight, y)
        if (abs(x - rx) < map.river.width * 0.9f + pad) return false
        for (br in map.river.bridges) {
            if (hypot(x - br.x, y - br.y) < 170f + pad) return false
        }
    }
    for (seg in map.roads) {
        for (i in 0 until seg.points.size - 1) {
            val a = seg.points[i]
            val b = seg.points[i + 1]
            if (distToSegment(x, y, a.x, a.y, b.x, b.y) < seg.width * 0.72f + pad) return false
        }
    }
    return true
}
