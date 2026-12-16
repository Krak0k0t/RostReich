package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.BUILDING_COSTS
import com.example.game.BuildingKind
import com.example.game.ForgeUpgradeId
import com.example.game.LootKind
import com.example.game.MapId
import com.example.game.MerchantItemId
import com.example.game.MissionQuest
import com.example.game.PlayableFaction
import com.example.game.UNIT_COSTS
import com.example.game.UnitKind
import com.example.game.UnitStance
import com.example.game.getBuildingDisplayName
import com.example.i18n.UiStrings
import com.example.ui.theme.EisenColors
import kotlin.math.hypot
import kotlin.math.roundToInt

fun buildingShortLabel(faction: PlayableFaction, kind: BuildingKind): String =
    getBuildingDisplayName(faction, kind)

fun buildingCostText(kind: BuildingKind): String {
    val c = BUILDING_COSTS.getValue(kind)
    return "${c.gold}G ${c.lumber}L"
}

fun unitTrainOptionsFor(kind: BuildingKind, faction: PlayableFaction): List<UnitKind> = when (kind) {
    BuildingKind.TOWNHALL -> if (faction == PlayableFaction.ALLIANCE) {
        listOf(UnitKind.WORKER, UnitKind.RANGER)
    } else {
        listOf(UnitKind.WORKER)
    }
    BuildingKind.BARRACKS -> if (faction == PlayableFaction.ALLIANCE) {
        listOf(
            UnitKind.FOOTMAN,
            UnitKind.RIFLEMAN,
            UnitKind.PRIEST,
            UnitKind.KNIGHT,
            UnitKind.SORCERESS,
            UnitKind.BALLISTA,
            UnitKind.GRYPHON,
        )
    } else {
        listOf(UnitKind.GRUNT, UnitKind.RAIDER, UnitKind.SHAMAN, UnitKind.BALLISTA, UnitKind.GOLEM)
    }
    BuildingKind.ALTAR -> listOf(UnitKind.ARCHMAGE)
    else -> emptyList()
}

fun unitDisplayLabel(kind: UnitKind, faction: PlayableFaction): String = when (kind) {
    UnitKind.PALADIN -> "Markgraf"
    UnitKind.ARCHMAGE -> if (faction == PlayableFaction.BLOODTUSK) "Konrad" else "Aurelia"
    UnitKind.RANGER -> "Ranger"
    UnitKind.FOOTMAN -> "Footman"
    UnitKind.RIFLEMAN -> "Arquebus"
    UnitKind.PRIEST -> "Medikus"
    UnitKind.SORCERESS -> "Alchemist"
    UnitKind.KNIGHT -> "Knight"
    UnitKind.GRYPHON -> "Falconer"
    UnitKind.BALLISTA -> "Ballista"
    UnitKind.WORKER -> if (faction == PlayableFaction.ALLIANCE) "Peasant" else "Fron"
    UnitKind.GRUNT -> "Söldner"
    UnitKind.RAIDER -> "Hussar"
    UnitKind.SHAMAN -> "Chaplain"
    UnitKind.WARBOSS -> "Wolfhart"
    UnitKind.GOLEM -> if (faction == PlayableFaction.BLOODTUSK) "Colossus" else "Watchman"
    UnitKind.MERC_HEAVY -> "Halberd"
    UnitKind.MERC_RANGED -> "Crossbow"
    UnitKind.DRAGON -> "Lindwurm"
    UnitKind.WOLF -> "Wolf"
    UnitKind.BOAR -> "Boar"
}

fun unitCostLabel(kind: UnitKind, faction: PlayableFaction): String {
    val c = if (faction == PlayableFaction.BLOODTUSK && kind == UnitKind.GOLEM) "175G 65L" else {
        val sp = UNIT_COSTS.getValue(kind)
        if (sp.lumber > 0) "${sp.gold}G ${sp.lumber}L" else "${sp.gold}G"
    }
    return c
}

fun stanceLabel(stance: UnitStance, strings: UiStrings): String = when (stance) {
    UnitStance.AGGRESSIVE -> strings.stanceAggressive
    UnitStance.DEFENSIVE -> strings.stanceDefensive
    UnitStance.NEUTRAL -> strings.stanceNeutral
}

fun questTitle(q: MissionQuest, strings: UiStrings): String =
    strings.questTitles[q.titleKey] ?: q.id

fun mapTitle(mapId: MapId, strings: UiStrings): String =
    strings.mapNames[mapId] ?: mapId.id

fun mapSubtitle(mapId: MapId, strings: UiStrings): String =
    strings.mapHints[mapId] ?: ""

fun merchantItemLabel(id: MerchantItemId, strings: UiStrings): String = when (id) {
    MerchantItemId.PORTAL -> strings.itemPortal
    MerchantItemId.HEAL_SCROLL -> strings.itemHealScroll
    MerchantItemId.SPEED_SCROLL -> strings.itemSpeedScroll
    MerchantItemId.BOOTS -> strings.itemBoots
    MerchantItemId.POTION_HP -> strings.itemPotionHp
}

fun lootShortTag(kind: LootKind): String = when (kind) {
    LootKind.POTION_HP -> "HP"
    LootKind.POTION_MANA -> "MP"
    LootKind.RING -> "RNG"
    LootKind.ORB -> "ORB"
    LootKind.BOOTS -> "BTS"
    LootKind.SPEED_SCROLL -> "SPD"
    LootKind.CROWN -> "CRN"
    LootKind.HALBERD -> "HLB"
}

fun forgeUpgradeLabel(id: ForgeUpgradeId, strings: UiStrings): String = when (id) {
    ForgeUpgradeId.ARMOR -> strings.upgradeArmor
    ForgeUpgradeId.WEAPONS -> strings.upgradeWeapons
    ForgeUpgradeId.CLERICS -> strings.upgradeClerics
}

@Composable
fun VirtualPanJoystick(
    followHero: Boolean,
    onMoveVector: (dx: Float, dy: Float) -> Unit,
    modifier: Modifier = Modifier,
    outerSize: Dp = 92.dp,
) {
    val maxRadiusPx = with(LocalDensity.current) { (outerSize * 0.34f).toPx() }
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(outerSize)
            .testTag("virtual_joystick")
            .semantics { contentDescription = if (followHero) "Hero movement joystick" else "Camera pan joystick" }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobX = 0f
                        knobY = 0f
                        onMoveVector(0f, 0f)
                    },
                    onDragCancel = {
                        knobX = 0f
                        knobY = 0f
                        onMoveVector(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val nx = knobX + dragAmount.x
                        val ny = knobY + dragAmount.y
                        val dist = hypot(nx, ny)
                        if (dist > maxRadiusPx && dist > 0.001f) {
                            knobX = (nx / dist) * maxRadiusPx
                            knobY = (ny / dist) * maxRadiusPx
                        } else {
                            knobX = nx
                            knobY = ny
                        }
                        onMoveVector(knobX / maxRadiusPx, knobY / maxRadiusPx)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(outerSize),
            shape = CircleShape,
            color = EisenColors.SlatePanel.copy(alpha = 0.72f),
            border = BorderStroke(1.5.dp, if (followHero) EisenColors.BrassGold else EisenColors.BorderBrass),
        ) {}
        Surface(
            modifier = Modifier
                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                .size(38.dp),
            shape = CircleShape,
            color = if (followHero) EisenColors.BrassGold else EisenColors.ElevatedSurface,
            border = BorderStroke(1.5.dp, EisenColors.Ivory.copy(alpha = 0.65f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = if (followHero) "H" else "CAM",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (followHero) Color(0xFF1A1205) else EisenColors.Ivory,
                )
            }
        }
    }
}

@Composable
fun ResourcePill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = EisenColors.CardSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Text(
            text = "$label $value",
            style = MaterialTheme.typography.labelSmall,
            color = EisenColors.Ivory,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        )
    }
}
