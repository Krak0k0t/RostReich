package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.Faction
import com.example.game.MapsRegistry
import com.example.game.SimState
import com.example.game.TuningParams
import com.example.game.getRiverCenterX
import com.example.game.isPointExplored
import com.example.game.isUnitVisibleToPlayer
import com.example.game.toFaction
import com.example.styles.StyleDirection
import com.example.ui.CameraState
import com.example.ui.render.biomeColorsFor
import com.example.ui.render.factionColor
import com.example.ui.render.lerpColor
import com.example.ui.theme.EisenColors

@Composable
fun MinimapCanvas(
    state: SimState?,
    camera: CameraState,
    style: StyleDirection,
    tuning: TuningParams,
    frameTick: Long,
    width: Dp = 152.dp,
    height: Dp = 96.dp,
    onJumpToWorld: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .size(width, height)
            .testTag("minimap_panel")
            .semantics { contentDescription = "Tactical minimap" },
        shape = RoundedCornerShape(10.dp),
        color = EisenColors.DeepNight,
        border = BorderStroke(1.5.dp, EisenColors.BorderBrass),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state?.mapId) {
                    detectTapGestures { pos ->
                        val st = state ?: return@detectTapGestures
                        val wx = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * st.worldWidth
                        val wy = (pos.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f) * st.worldHeight
                        onJumpToWorld(wx, wy)
                    }
                }
                .pointerInput(state?.mapId) {
                    detectDragGestures { change, _ ->
                        val st = state ?: return@detectDragGestures
                        change.consume()
                        val wx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * st.worldWidth
                        val wy = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f) * st.worldHeight
                        onJumpToWorld(wx, wy)
                    }
                },
        ) {
            val _t = frameTick
            val st = state ?: return@Canvas
            val mapDef = MapsRegistry.getMapDefinition(st.mapId)
            val bc = biomeColorsFor(st.biome, style)
            val ground = lerpColor(bc.groundDay, bc.groundNight, st.nightMix)
            drawRect(color = ground)

            val sx = size.width / st.worldWidth
            val sy = size.height / st.worldHeight

            // River
            val river = mapDef.river
            if (river != null) {
                for (i in 0..24) {
                    val wy = (i / 24f) * st.worldHeight
                    val rx = getRiverCenterX(river, st.worldHeight, wy)
                    drawCircle(color = lerpColor(bc.waterDay, bc.waterNight, st.nightMix), radius = 3.5f, center = Offset(rx * sx, wy * sy))
                }
            }

            // Gold mines
            for (m in st.goldMines) {
                if (m.gold > 0) {
                    drawCircle(color = Color(0xFFFACC15), radius = 2.4f, center = Offset(m.x * sx, m.y * sy))
                }
            }

            // Buildings
            for (b in st.buildings) {
                if (b.hp <= 0f) continue
                if (st.fogEnabled && b.faction != st.playerFaction && !isPointExplored(st, b.x, b.y)) continue
                val c = factionColor(b.faction, style)
                drawRect(color = c, topLeft = Offset(b.x * sx - 3f, b.y * sy - 3f), size = Size(6f, 6f))
            }

            // Units
            val pff = st.playerFaction.toFaction()
            for (u in st.units) {
                if (u.dead || u.koTimer > 0f) continue
                if (st.fogEnabled && u.faction != pff && !isUnitVisibleToPlayer(st, u, tuning)) continue
                val c = when {
                    u.isHero && u.faction == pff -> Color(0xFFFACC15)
                    u.faction == Faction.NEUTRAL -> Color(0xFFC084FC)
                    else -> factionColor(u.faction, style)
                }
                drawCircle(color = c, radius = if (u.isHero) 3f else 1.8f, center = Offset(u.x * sx, u.y * sy))
            }

            // Alerts
            if (st.baseAlertTimer > 0f) {
                drawCircle(color = Color(0xFFEF4444), radius = 6f + (_t % 6L), center = Offset(st.baseAlertX * sx, st.baseAlertY * sy), style = Stroke(width = 1.5f))
            }

            // Camera Viewport box
            val viewW = (1100f / camera.zoom) * sx
            val viewH = (680f / camera.zoom) * sy
            val cx = camera.x * sx
            val cy = camera.y * sy
            drawRect(
                color = Color(0xFFFDE047),
                topLeft = Offset(cx - viewW * 0.5f, cy - viewH * 0.5f),
                size = Size(viewW, viewH),
                style = Stroke(width = 1.5f),
            )
        }
    }
}
