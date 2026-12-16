package com.example.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.example.game.BiomeId
import com.example.game.BuildingKind
import com.example.game.Faction
import com.example.game.LootKind
import com.example.game.PlayableFaction
import com.example.game.UnitKind
import com.example.styles.StyleDirection
import com.example.ui.CameraState
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val WORLD_Y_PITCH = 0.84f

fun worldToScreen(
    wx: Float,
    wy: Float,
    camera: CameraState,
    viewport: Size,
    shakeX: Float = 0f,
    shakeY: Float = 0f,
): Offset {
    val sx = (wx - camera.x) * camera.zoom + viewport.width * 0.5f + shakeX
    val sy = (wy - camera.y) * WORLD_Y_PITCH * camera.zoom + viewport.height * 0.5f + shakeY
    return Offset(sx, sy)
}

fun screenToWorld(
    sx: Float,
    sy: Float,
    camera: CameraState,
    viewport: Size,
): Offset {
    val wx = (sx - viewport.width * 0.5f) / camera.zoom + camera.x
    val wy = (sy - viewport.height * 0.5f) / (camera.zoom * WORLD_Y_PITCH) + camera.y
    return Offset(wx, wy)
}

fun lerpColor(a: Color, b: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * k,
        green = a.green + (b.green - a.green) * k,
        blue = a.blue + (b.blue - a.blue) * k,
        alpha = a.alpha + (b.alpha - a.alpha) * k,
    )
}

data class BiomeColors(
    val groundDay: Color,
    val groundNight: Color,
    val patchDay: Color,
    val patchNight: Color,
    val roadDay: Color,
    val roadNight: Color,
    val waterDay: Color,
    val waterNight: Color,
    val cliffColor: Color,
    val canopyDay: Color,
    val canopyNight: Color,
)

fun biomeColorsFor(biome: BiomeId, style: StyleDirection): BiomeColors {
    val theme = style.canvasTheme
    return when (biome) {
        BiomeId.DUSKWOOD -> BiomeColors(
            groundDay = lerpColor(Color(0xFF425429), Color(theme.dayGround), 0.45f),
            groundNight = lerpColor(Color(0xFF192227), Color(theme.nightGround), 0.45f),
            patchDay = Color(0xFF334321),
            patchNight = Color(0xFF131A20),
            roadDay = Color(0xFF7D6848),
            roadNight = Color(0xFF2B2725),
            waterDay = Color(0xFF2C6B84),
            waterNight = Color(0xFF132C3C),
            cliffColor = Color(0xFF4A4842),
            canopyDay = lerpColor(Color(0xFF2D4C25), Color(theme.foliageDay), 0.45f),
            canopyNight = lerpColor(Color(0xFF142422), Color(theme.foliageNight), 0.45f),
        )
        BiomeId.GLADE -> BiomeColors(
            groundDay = Color(0xFF496231),
            groundNight = Color(0xFF16272B),
            patchDay = Color(0xFF395027),
            patchNight = Color(0xFF101D22),
            roadDay = Color(0xFF847154),
            roadNight = Color(0xFF2B2A2B),
            waterDay = Color(0xFF307891),
            waterNight = Color(0xFF143446),
            cliffColor = Color(0xFF53575C),
            canopyDay = Color(0xFF315A33),
            canopyNight = Color(0xFF142A2B),
        )
        BiomeId.HIGHLANDS -> BiomeColors(
            groundDay = Color(0xFF53553A),
            groundNight = Color(0xFF1E2229),
            patchDay = Color(0xFF444530),
            patchNight = Color(0xFF161920),
            roadDay = Color(0xFF7E7464),
            roadNight = Color(0xFF302E30),
            waterDay = Color(0xFF2E5C78),
            waterNight = Color(0xFF132635),
            cliffColor = Color(0xFF605B54),
            canopyDay = Color(0xFF384B2A),
            canopyNight = Color(0xFF18221F),
        )
        BiomeId.MIRE -> BiomeColors(
            groundDay = Color(0xFF3D4B32),
            groundNight = Color(0xFF151E1E),
            patchDay = Color(0xFF2E3A28),
            patchNight = Color(0xFF0F1718),
            roadDay = Color(0xFF6A5C49),
            roadNight = Color(0xFF272422),
            waterDay = Color(0xFF2C544B),
            waterNight = Color(0xFF122726),
            cliffColor = Color(0xFF474945),
            canopyDay = Color(0xFF2B412C),
            canopyNight = Color(0xFF12201D),
        )
        BiomeId.CITADEL -> BiomeColors(
            groundDay = Color(0xFF46423D),
            groundNight = Color(0xFF19181E),
            patchDay = Color(0xFF383431),
            patchNight = Color(0xFF121116),
            roadDay = Color(0xFF736559),
            roadNight = Color(0xFF2C2626),
            waterDay = Color(0xFF344A59),
            waterNight = Color(0xFF152028),
            cliffColor = Color(0xFF524B49),
            canopyDay = Color(0xFF4B3D32),
            canopyNight = Color(0xFF1F1919),
        )
    }
}

fun factionColor(faction: PlayableFaction, style: StyleDirection): Color = when (faction) {
    PlayableFaction.ALLIANCE -> lerpColor(Color(0xFF38BDF8), Color(style.canvasTheme.alliance), 0.45f)
    PlayableFaction.BLOODTUSK -> lerpColor(Color(0xFFEF4444), Color(style.canvasTheme.bloodtusk), 0.45f)
}

fun factionColor(faction: Faction, style: StyleDirection): Color = when (faction) {
    Faction.ALLIANCE -> factionColor(PlayableFaction.ALLIANCE, style)
    Faction.BLOODTUSK -> factionColor(PlayableFaction.BLOODTUSK, style)
    Faction.NEUTRAL -> Color(0xFFC084FC)
}

fun unitBadgeLetter(kind: UnitKind): String = when (kind) {
    UnitKind.PALADIN -> "MA"
    UnitKind.ARCHMAGE -> "AM"
    UnitKind.RANGER -> "RJ"
    UnitKind.FOOTMAN -> "F"
    UnitKind.RIFLEMAN -> "R"
    UnitKind.PRIEST -> "P"
    UnitKind.SORCERESS -> "S"
    UnitKind.KNIGHT -> "K"
    UnitKind.GRYPHON -> "G"
    UnitKind.BALLISTA -> "B"
    UnitKind.WORKER -> "W"
    UnitKind.GRUNT -> "G"
    UnitKind.RAIDER -> "H"
    UnitKind.SHAMAN -> "C"
    UnitKind.WARBOSS -> "W"
    UnitKind.WOLF -> "W"
    UnitKind.BOAR -> "B"
    UnitKind.GOLEM -> "G"
    UnitKind.MERC_HEAVY -> "M"
    UnitKind.MERC_RANGED -> "X"
    UnitKind.DRAGON -> "D"
}

fun buildingTag(kind: BuildingKind): String = when (kind) {
    BuildingKind.TOWNHALL -> "TH"
    BuildingKind.BARRACKS -> "BK"
    BuildingKind.FORGE -> "FG"
    BuildingKind.FARM -> "FM"
    BuildingKind.ALTAR -> "CH"
    BuildingKind.WALL -> "WL"
    BuildingKind.TOWER -> "TW"
}

fun lootColor(kind: LootKind): Color = when (kind) {
    LootKind.POTION_HP -> Color(0xFFEF4444)
    LootKind.POTION_MANA -> Color(0xFF38BDF8)
    LootKind.RING -> Color(0xFF22C55E)
    LootKind.ORB -> Color(0xFFC084FC)
    LootKind.BOOTS -> Color(0xFFF59E0B)
    LootKind.SPEED_SCROLL -> Color(0xFF06B6D4)
    LootKind.CROWN -> Color(0xFFFACC15)
    LootKind.HALBERD -> Color(0xFFF97316)
}

fun clampZoom(z: Float): Float = max(0.55f, min(1.85f, z))

fun isWorldRectVisible(
    wx: Float,
    wy: Float,
    pad: Float,
    minX: Float,
    maxX: Float,
    minY: Float,
    maxY: Float,
): Boolean = wx + pad >= minX && wx - pad <= maxX && wy + pad >= minY && wy - pad <= maxY

fun colorFromLong(hex: Long): Color = Color(hex.toInt())

fun healthColor(ratio: Float): Color = when {
    ratio > 0.55f -> Color(0xFF22C55E)
    ratio > 0.25f -> Color(0xFFFACC15)
    else -> Color(0xFFEF4444)
}

fun formatClockSeconds(sec: Float): String {
    val total = max(0, sec.roundToInt())
    val m = total / 60
    val s = total % 60
    return "$m:${s.toString().padStart(2, '0')}"
}
