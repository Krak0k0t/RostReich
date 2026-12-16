package com.example.styles

enum class StyleDirectionId(val id: String) {
    SUNSTONE_IRON("sunstone-iron"),
    DUSKWOOD_INK("duskwood-ink"),
    ILLUMINATED_HERALDRY("illuminated-heraldry"),
    OBSIDIAN_EMBER("obsidian-ember");

    companion object {
        fun fromId(raw: String?): StyleDirectionId =
            entries.find { it.id == raw } ?: DUSKWOOD_INK
    }
}

data class PaletteSwatch(val hex: Long, val hexLabel: String, val role: String)

data class CanvasTheme(
    val dayGround: Long,
    val dayGrid: Long,
    val nightGround: Long,
    val nightGrid: Long,
    val foliageDay: Long,
    val foliageNight: Long,
    val outline: Long,
    val outlineWidth: Float,
    val alliance: Long,
    val bloodtusk: Long,
    val torchGlow: Long,
    val shrineGlow: Long,
    val nightDarknessAlpha: Float,
)

data class StyleDirection(
    val id: StyleDirectionId,
    val name: String,
    val origin: String,
    val rule: String,
    val mood: String,
    val shape: String,
    val palette: List<PaletteSwatch>,
    val pros: String,
    val cons: String,
    val canvasTheme: CanvasTheme,
)

val STYLE_DIRECTIONS: List<StyleDirection> = listOf(
    StyleDirection(
        id = StyleDirectionId.SUNSTONE_IRON,
        name = "Sunstone & Iron",
        origin = "Classic Painted Miniature",
        rule = "Chunky painted silhouettes with warm sunlit highlights by day and deep indigo shadow with molten amber braziers by night.",
        mood = "Heroic noon warmth shifting to hearthfire borderland tension after dusk.",
        shape = "Broad armored pauldrons, heavy timber beams, rounded mossy ridge terraces.",
        palette = listOf(
            PaletteSwatch(0xFF4B6441L, "#4B6441", "Moss Valley"),
            PaletteSwatch(0xFF1B2436L, "#1B2436", "Night Indigo"),
            PaletteSwatch(0xFF2B6CB0L, "#2B6CB0", "Nordmark Azure"),
            PaletteSwatch(0xFFC53030L, "#C53030", "Schwarzwald Crimson"),
            PaletteSwatch(0xFFF59E0BL, "#F59E0B", "Brazier Ember"),
        ),
        pros = "Instant hand-painted diorama clarity; crisp unit readability at any zoom.",
        cons = "Safe genre look unless day/night lighting swings feel dramatic.",
        canvasTheme = CanvasTheme(
            dayGround = 0xFF3E5636L,
            dayGrid = 0x1FDCC882L,
            nightGround = 0xFF192233L,
            nightGrid = 0x1A82A0DCL,
            foliageDay = 0xFF2D4724L,
            foliageNight = 0xFF121D26L,
            outline = 0xFF1A1510L,
            outlineWidth = 2f,
            alliance = 0xFF3B82F6L,
            bloodtusk = 0xFFDC2626L,
            torchGlow = 0x8CF59E0BL,
            shrineGlow = 0x73FACC15L,
            nightDarknessAlpha = 0.62f,
        ),
    ),
    StyleDirection(
        id = StyleDirectionId.DUSKWOOD_INK,
        name = "Duskwood Ink & Brass",
        origin = "Bold Stylized",
        rule = "Bold dark ink outlines on muted olive-slate terrain; only watchtower lanterns, moonwells, and steel highlights carry full saturation.",
        mood = "Tense twilight pinewoods sliced by warm brass lantern pools.",
        shape = "Sharp angular armor plates, tall crooked pines, heavy stone-and-timber watchtowers.",
        palette = listOf(
            PaletteSwatch(0xFF262E2AL, "#262E2A", "Slate Pine"),
            PaletteSwatch(0xFF121619L, "#121619", "Ink Shadow"),
            PaletteSwatch(0xFF4F7CACL, "#4F7CAC", "Steel Blue"),
            PaletteSwatch(0xFFB93829L, "#B93829", "Clan Rust"),
            PaletteSwatch(0xFFE6A12AL, "#E6A12A", "Lantern Brass"),
        ),
        pros = "Brazier and Day/Night mechanics look extraordinary; strong ink readability.",
        cons = "Daytime palette stays moody rather than bright sunny pasture.",
        canvasTheme = CanvasTheme(
            dayGround = 0xFF39423AL,
            dayGrid = 0x38121619L,
            nightGround = 0xFF14191EL,
            nightGrid = 0x14E6A12AL,
            foliageDay = 0xFF242D26L,
            foliageNight = 0xFF0C1014L,
            outline = 0xFF090B0DL,
            outlineWidth = 3f,
            alliance = 0xFF60A5FAL,
            bloodtusk = 0xFFE04F3EL,
            torchGlow = 0xADE6A12AL,
            shrineGlow = 0x8C38BDF8L,
            nightDarknessAlpha = 0.72f,
        ),
    ),
    StyleDirection(
        id = StyleDirectionId.ILLUMINATED_HERALDRY,
        name = "Illuminated Heraldry",
        origin = "Tapestry & Banner",
        rule = "Flat gouache color planes with crisp hard-edged cast shadows and bold heraldic banner shapes — zero muddy ground noise.",
        mood = "Clear storybook meadow by day; crisp silver moonlight across open ridges at night.",
        shape = "Sweeping geometric capes, tall halberds, clean tiered stone keeps.",
        palette = listOf(
            PaletteSwatch(0xFF637552L, "#637552", "Tapestry Sage"),
            PaletteSwatch(0xFF25303BL, "#25303B", "Twilight Slate"),
            PaletteSwatch(0xFF2B5B8CL, "#2B5B8C", "Royal Azure"),
            PaletteSwatch(0xFF9E2A2BL, "#9E2A2B", "Banner Scarlet"),
            PaletteSwatch(0xFFE6B85CL, "#E6B85C", "Leaf Gold"),
        ),
        pros = "Fast rendering, unmistakably original look, zero visual clutter.",
        cons = "Less gritty fantasy impact; flatter shading favors bold animation.",
        canvasTheme = CanvasTheme(
            dayGround = 0xFF5B6E4CL,
            dayGrid = 0x24E6B85CL,
            nightGround = 0xFF222C38L,
            nightGrid = 0x1FB4C8E6L,
            foliageDay = 0xFF3C5035L,
            foliageNight = 0xFF17222DL,
            outline = 0xFF1E1B18L,
            outlineWidth = 1.5f,
            alliance = 0xFF2F6DB0L,
            bloodtusk = 0xFFB83232L,
            torchGlow = 0x80E6B85CL,
            shrineGlow = 0x8CE6B85CL,
            nightDarknessAlpha = 0.55f,
        ),
    ),
    StyleDirection(
        id = StyleDirectionId.OBSIDIAN_EMBER,
        name = "Obsidian & Ember",
        origin = "High-Contrast Tactical",
        rule = "Dark basalt and ash-slate ground stays quiet so glowing faction weapons, selection rings, and brazier halos dominate the eye.",
        mood = "Volcanic borderland dusk where firelight and arcane steel carve out vision.",
        shape = "Faceted cliff walls, radiant weapon edges, clean circular ground halos.",
        palette = listOf(
            PaletteSwatch(0xFF1B212BL, "#1B212B", "Basalt Ground"),
            PaletteSwatch(0xFF0D1117L, "#0D1117", "Obsidian Fog"),
            PaletteSwatch(0xFF3B82F6L, "#3B82F6", "Alliance Steel"),
            PaletteSwatch(0xFFEF4444L, "#EF4444", "Clan Fury"),
            PaletteSwatch(0xFFF59E0BL, "#F59E0B", "Ember Pool"),
        ),
        pros = "Highest micro readability during chaotic squad fights; Fog transitions pop.",
        cons = "High-contrast nocturnal tone favors ambush missions over bright pastures.",
        canvasTheme = CanvasTheme(
            dayGround = 0xFF28303BL,
            dayGrid = 0x0FFFFFFFL,
            nightGround = 0xFF10141BL,
            nightGrid = 0x14F59E0BL,
            foliageDay = 0xFF1C242EL,
            foliageNight = 0xFF0A0D12L,
            outline = 0xFF05070AL,
            outlineWidth = 2f,
            alliance = 0xFF60A5FAL,
            bloodtusk = 0xFFF87171L,
            torchGlow = 0xB8FB923CL,
            shrineGlow = 0x8060A5FAL,
            nightDarknessAlpha = 0.78f,
        ),
    ),
)

fun getStyleDirection(id: StyleDirectionId): StyleDirection =
    STYLE_DIRECTIONS.find { it.id == id } ?: STYLE_DIRECTIONS[1]
