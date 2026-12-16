package com.example.game

import kotlin.math.PI

private fun p(x: Float, y: Float) = Point2D(x, y)

internal fun createRawMapsB(): Map<MapId, MapDefinition> {
    val pi = PI.toFloat()
    val halfPi = (PI * 0.5).toFloat()

    val ashenMire = MapDefinition(
        id = MapId.ASHEN_MIRE,
        index = 4,
        biome = BiomeId.MIRE,
        worldWidth = 10600f,
        worldHeight = 6200f,
        startNight = true,
        autoCycle = true,
        defaultWeather = WeatherType.RAIN,
        initialCam = p(860f, 2750f),
        shrine = p(4700f, 2750f),
        watchtower = p(950f, 2460f),
        merchant = p(3240f, 2750f),
        mercCamp = p(3420f, 3840f),
        manaFountain = p(3380f, 1640f),
        dragonLair = p(6300f, 1720f),
        allianceBase = MapBaseLayout(p(470f, 2750f), p(635f, 2965f), p(950f, 2460f)),
        bloodtuskBase = MapBaseLayout(p(8860f, 2750f), p(8625f, 2955f), p(8270f, 2460f)),
        goldMines = mutableListOf(
            MapMineSpec(1, 315f, 2470f, 2500), MapMineSpec(2, 9070f, 2460f, 2500),
            MapMineSpec(3, 4700f, 820f, 2900), MapMineSpec(4, 4700f, 4680f, 2900),
            MapMineSpec(5, 2720f, 1120f, 2200), MapMineSpec(6, 6680f, 4380f, 2200),
            MapMineSpec(7, 2420f, 4340f, 2200), MapMineSpec(8, 6880f, 1080f, 2200),
            MapMineSpec(9, 5720f, 2750f, 2600),
        ),
        braziers = mutableListOf(
            MapBrazierSpec("mire-camp", 1640f, 2720f, true),
            MapBrazierSpec("mire-isle-w", 4280f, 2750f, true),
            MapBrazierSpec("mire-isle-e", 5120f, 2750f, false),
            MapBrazierSpec("mire-east", 7520f, 2750f, true),
            MapBrazierSpec("mire-north", 4700f, 1580f, true),
            MapBrazierSpec("mire-south", 4700f, 3920f, false),
        ),
        river = RiverSpec(4700f, 4280f, 5120f, 4700f, 168f, mutableListOf(p(4540f, 1580f), p(4860f, 3920f))),
        roads = listOf(
            RoadSegment(listOf(p(280f, 2750f), p(1920f, 2750f), p(3380f, 1660f), p(4540f, 1580f), p(6220f, 1740f), p(8580f, 2750f)), 104f),
            RoadSegment(listOf(p(1920f, 2750f), p(3420f, 3840f), p(4860f, 3920f), p(6260f, 3760f), p(8580f, 2750f)), 104f),
            RoadSegment(listOf(p(4020f, 2750f), p(4700f, 2750f)), 64f),
        ),
        treeAnchors = mutableListOf(
            TreeAnchor(420f, 520f, 1.24f, TreeSpecies.WILLOW), TreeAnchor(1120f, 480f, 1.15f, TreeSpecies.OAK),
            TreeAnchor(1920f, 540f, 1.2f, TreeSpecies.DEADWOOD), TreeAnchor(2880f, 460f, 1.14f, TreeSpecies.PINE),
            TreeAnchor(3760f, 530f, 1.18f, TreeSpecies.WILLOW), TreeAnchor(5640f, 490f, 1.2f, TreeSpecies.WILLOW),
            TreeAnchor(6600f, 540f, 1.22f, TreeSpecies.OAK), TreeAnchor(7580f, 480f, 1.16f, TreeSpecies.DEADWOOD),
            TreeAnchor(8480f, 600f, 1.16f, TreeSpecies.CYPRESS), TreeAnchor(700f, 1500f, 1.1f, TreeSpecies.WILLOW),
            TreeAnchor(1700f, 1360f, 1.08f, TreeSpecies.OAK), TreeAnchor(7400f, 1480f, 1.14f, TreeSpecies.WILLOW),
            TreeAnchor(8560f, 1700f, 1.16f, TreeSpecies.PINE), TreeAnchor(520f, 4040f, 1.2f, TreeSpecies.WILLOW),
            TreeAnchor(1400f, 4420f, 1.16f, TreeSpecies.DEADWOOD), TreeAnchor(2360f, 4620f, 1.2f, TreeSpecies.WILLOW),
            TreeAnchor(3460f, 4560f, 1.15f, TreeSpecies.AUTUMN_OAK), TreeAnchor(5940f, 4600f, 1.18f, TreeSpecies.WILLOW),
            TreeAnchor(7080f, 4440f, 1.22f, TreeSpecies.OAK), TreeAnchor(8080f, 4260f, 1.18f, TreeSpecies.WILLOW),
            TreeAnchor(8780f, 3860f, 1.16f, TreeSpecies.PINE), TreeAnchor(2760f, 3040f, 1.1f, TreeSpecies.DEADWOOD),
            TreeAnchor(6520f, 2640f, 1.14f, TreeSpecies.OAK),
        ),
        rocks = mutableListOf(
            RockProp(4460f, 2540f, 1.15f, 0, true), RockProp(4940f, 2540f, 1.15f, 1, true),
            RockProp(3020f, 2750f, 1.32f, 2), RockProp(6380f, 2750f, 1.32f, 3),
            RockProp(2100f, 3640f, 1.22f, 4), RockProp(7260f, 1820f, 1.24f, 5),
            RockProp(3540f, 1120f, 1.18f, 0),
        ),
        ruins = mutableListOf(
            RuinProp(2620f, 2180f, RuinKind.ARCH, 1.16f, 0),
            RuinProp(3920f, 2040f, RuinKind.OBELISK, 1.16f, 0),
            RuinProp(5980f, 3260f, RuinKind.TOWER_RUIN, 1.14f, 0),
            RuinProp(6960f, 2220f, RuinKind.WALL_RUIN, 1.15f, 0, 0.18f),
            RuinProp(2540f, 3340f, RuinKind.WAGON, 1.12f, 0, -0.25f),
        ),
        logs = mutableListOf(
            LogProp(2440f, 1920f, 0.4f), LogProp(6960f, 2140f, -0.32f),
            LogProp(2540f, 3820f, -0.15f), LogProp(7040f, 3780f, 0.25f),
        ),
        cliffs = mutableListOf(
            CliffSpec(1620f, 820f, 122f, 46f), CliffSpec(7740f, 840f, 128f, 46f),
            CliffSpec(1880f, 4620f, 122f, 44f), CliffSpec(7580f, 4600f, 128f, 44f),
        ),
        spawns = mutableListOf(
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.PALADIN, 775f, 2750f, 0f, 1),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.FOOTMAN, 850f, 2690f, 0f, 1),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.FOOTMAN, 850f, 2810f, 0f, 1),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.FOOTMAN, 905f, 2750f, 0f, 1),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.RIFLEMAN, 700f, 2685f, 0f, 2),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.RIFLEMAN, 700f, 2815f, 0f, 2),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.PRIEST, 665f, 2750f, 0f, 2),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.WORKER, 485f, 2615f, 0f),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.WORKER, 490f, 2885f, 0f),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.SHAMAN, 6300f, 1820f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.GRUNT, 6000f, 1720f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.RAIDER, 6520f, 2220f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.SHAMAN, 6320f, 3680f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.GRUNT, 6020f, 3780f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.RAIDER, 6580f, 3280f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.GRUNT, 7640f, 2750f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.WORKER, 8870f, 2615f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.WORKER, 8740f, 2875f, pi),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.GOLEM, 4700f, 915f, halfPi),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.GOLEM, 4700f, 4585f, -halfPi),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.WOLF, 2720f, 1215f, 0.3f),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.WOLF, 2420f, 4245f, -0.3f),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.BOAR, 6680f, 4285f, pi - 0.3f),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.BOAR, 6880f, 1175f, pi + 0.3f),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.DRAGON, 6300f, 1820f, pi),
        ),
    )

    val citadel = MapDefinition(
        id = MapId.BLOODTUSK_CITADEL,
        index = 5,
        biome = BiomeId.CITADEL,
        worldWidth = 11600f,
        worldHeight = 6500f,
        startNight = true,
        autoCycle = false,
        defaultWeather = WeatherType.WIND,
        initialCam = p(880f, 2900f),
        shrine = p(6680f, 2900f),
        watchtower = p(960f, 2600f),
        merchant = p(3420f, 2900f),
        mercCamp = p(3600f, 4000f),
        manaFountain = p(3560f, 1680f),
        dragonLair = p(7060f, 4040f),
        allianceBase = MapBaseLayout(p(480f, 2900f), p(650f, 3120f), p(960f, 2600f)),
        bloodtuskBase = MapBaseLayout(p(9780f, 2900f), p(9500f, 3130f), p(8980f, 2480f)),
        goldMines = mutableListOf(
            MapMineSpec(1, 320f, 2610f, 2700), MapMineSpec(2, 10020f, 2590f, 2700),
            MapMineSpec(3, 5720f, 1000f, 3200), MapMineSpec(4, 5720f, 4800f, 3200),
            MapMineSpec(5, 3160f, 1320f, 2400), MapMineSpec(6, 3200f, 4480f, 2400),
            MapMineSpec(7, 7420f, 1200f, 2400), MapMineSpec(8, 7520f, 4580f, 2400),
            MapMineSpec(9, 5840f, 2900f, 2800),
        ),
        braziers = mutableListOf(
            MapBrazierSpec("citadel-vanguard", 1980f, 2900f, true),
            MapBrazierSpec("citadel-gate-n", 5060f, 2480f, true),
            MapBrazierSpec("citadel-gate-s", 5060f, 3320f, true),
            MapBrazierSpec("citadel-sanctum", 6680f, 2740f, true),
            MapBrazierSpec("citadel-keep", 8620f, 2900f, true),
            MapBrazierSpec("citadel-north", 4420f, 1680f, false),
            MapBrazierSpec("citadel-south", 4460f, 4120f, false),
        ),
        river = RiverSpec(4820f, 4680f, 4960f, 4820f, 174f, mutableListOf(p(4780f, 1680f), p(4820f, 2900f), p(4860f, 4120f))),
        roads = listOf(
            RoadSegment(listOf(p(280f, 2900f), p(2240f, 2900f), p(4820f, 2900f), p(6680f, 2900f), p(9680f, 2900f)), 128f),
            RoadSegment(listOf(p(2980f, 2900f), p(4780f, 1680f), p(6820f, 1740f), p(8620f, 2180f), p(9420f, 2900f)), 86f),
            RoadSegment(listOf(p(2980f, 2900f), p(4860f, 4120f), p(6820f, 4060f), p(8620f, 3620f), p(9420f, 2900f)), 86f),
        ),
        treeAnchors = mutableListOf(
            TreeAnchor(480f, 600f, 1.14f, TreeSpecies.ASH), TreeAnchor(1260f, 520f, 1.08f, TreeSpecies.PINE),
            TreeAnchor(2120f, 620f, 1.12f, TreeSpecies.ASH), TreeAnchor(3080f, 540f, 1.1f, TreeSpecies.DEADWOOD),
            TreeAnchor(740f, 4820f, 1.14f, TreeSpecies.ASH), TreeAnchor(1680f, 4720f, 1.08f, TreeSpecies.PINE),
            TreeAnchor(2720f, 4780f, 1.12f, TreeSpecies.ASH), TreeAnchor(3720f, 4820f, 1.1f, TreeSpecies.DEADWOOD),
            TreeAnchor(8980f, 680f, 1.14f, TreeSpecies.ASH), TreeAnchor(9680f, 1040f, 1.16f, TreeSpecies.ASH),
            TreeAnchor(9020f, 4780f, 1.14f, TreeSpecies.ASH), TreeAnchor(9720f, 4420f, 1.16f, TreeSpecies.ASH),
            TreeAnchor(2420f, 1840f, 1.1f, TreeSpecies.DEADWOOD), TreeAnchor(2460f, 3960f, 1.1f, TreeSpecies.ASH),
        ),
        rocks = mutableListOf(
            RockProp(6360f, 2620f, 1.25f, 0, true), RockProp(7000f, 2620f, 1.25f, 1, true),
            RockProp(6680f, 3200f, 1.2f, 0, true), RockProp(5560f, 2100f, 1.48f, 3),
            RockProp(5560f, 3700f, 1.48f, 2), RockProp(7980f, 1680f, 1.4f, 4),
            RockProp(7980f, 4120f, 1.4f, 5), RockProp(3160f, 1880f, 1.32f, 2),
            RockProp(3160f, 3920f, 1.32f, 1),
        ),
        ruins = mutableListOf(
            RuinProp(3680f, 2240f, RuinKind.WALL_RUIN, 1.18f, 0, 0.12f),
            RuinProp(5980f, 2120f, RuinKind.TOWER_RUIN, 1.16f, 0),
            RuinProp(5980f, 3680f, RuinKind.ARCH, 1.16f, 0),
            RuinProp(7740f, 2360f, RuinKind.OBELISK, 1.2f, 0),
            RuinProp(3840f, 3480f, RuinKind.WAGON, 1.12f, 0, -0.2f),
        ),
        logs = mutableListOf(
            LogProp(2440f, 1460f, 0.25f), LogProp(2520f, 4280f, -0.22f),
            LogProp(6820f, 1380f, -0.18f), LogProp(6900f, 4380f, 0.2f),
        ),
        cliffs = mutableListOf(
            CliffSpec(1220f, 900f, 148f, 54f), CliffSpec(2980f, 820f, 160f, 58f),
            CliffSpec(6380f, 840f, 172f, 62f), CliffSpec(8400f, 900f, 154f, 56f),
            CliffSpec(6380f, 4920f, 168f, 58f), CliffSpec(8400f, 4880f, 152f, 54f),
        ),
        spawns = mutableListOf(
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.PALADIN, 785f, 2900f, 0f, 1),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.FOOTMAN, 865f, 2820f, 0f, 1),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.FOOTMAN, 865f, 2900f, 0f, 1),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.FOOTMAN, 865f, 2980f, 0f, 1),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.RIFLEMAN, 705f, 2815f, 0f, 2),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.RIFLEMAN, 705f, 2900f, 0f, 2),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.PRIEST, 705f, 2985f, 0f, 2),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.WORKER, 500f, 2765f, 0f),
            MapUnitSpawn(Faction.ALLIANCE, UnitKind.WORKER, 505f, 3035f, 0f),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.GRUNT, 5520f, 2820f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.GRUNT, 5520f, 2980f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.RAIDER, 5940f, 1820f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.RAIDER, 5940f, 3980f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.SHAMAN, 6260f, 2900f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.GRUNT, 7780f, 2810f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.GRUNT, 7780f, 2990f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.RAIDER, 8160f, 2440f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.SHAMAN, 8340f, 2900f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.WARBOSS, 8920f, 2900f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.WORKER, 9785f, 2755f, pi),
            MapUnitSpawn(Faction.BLOODTUSK, UnitKind.WORKER, 9635f, 3035f, pi),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.GOLEM, 5720f, 1100f, halfPi),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.GOLEM, 5720f, 4700f, -halfPi),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.GOLEM, 5840f, 3000f, pi),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.WOLF, 3160f, 1415f, 0.2f),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.WOLF, 3560f, 4220f, -0.2f),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.BOAR, 3200f, 4385f, -0.2f),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.BOAR, 7420f, 1295f, pi + 0.2f),
            MapUnitSpawn(Faction.NEUTRAL, UnitKind.DRAGON, 7060f, 3940f, pi),
        ),
    )

    return mapOf(
        MapId.ASHEN_MIRE to ashenMire,
        MapId.BLOODTUSK_CITADEL to citadel,
    )
}

object MapsRegistry {
    private val maps: Map<MapId, MapDefinition> by lazy {
        val raw = createRawMapsA() + createRawMapsB()
        raw.mapValues { (_, def) -> enrichMapScenery(def) }
    }

    fun getMapDefinition(mapId: MapId = MapId.DUSKWOOD_FORD): MapDefinition =
        maps[mapId] ?: maps.getValue(MapId.DUSKWOOD_FORD)

    fun getNextMapId(current: MapId): MapId? {
        val idx = MAP_ORDER.indexOf(current)
        if (idx < 0 || idx >= MAP_ORDER.lastIndex) return null
        return MAP_ORDER[idx + 1]
    }
}
