package com.example.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.BushKind
import com.example.game.Faction
import com.example.game.GraphicsQuality
import com.example.game.MapsRegistry
import com.example.game.PlayableFaction
import com.example.game.RuinKind
import com.example.game.SimState
import com.example.game.TreeSpecies
import com.example.game.getRiverCenterX
import com.example.styles.StyleDirection
import com.example.ui.CameraState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

internal fun DrawScope.drawBattlefieldTerrain(
    state: SimState,
    camera: CameraState,
    viewport: Size,
    style: StyleDirection,
    quality: GraphicsQuality,
    shakeX: Float,
    shakeY: Float,
) {
    val mapDef = MapsRegistry.getMapDefinition(state.mapId)
    val colors = biomeColorsFor(state.biome, style)
    val nm = state.nightMix.coerceIn(0f, 1f)
    val groundColor = lerpColor(colors.groundDay, colors.groundNight, nm)
    val patchColor = lerpColor(colors.patchDay, colors.patchNight, nm)
    val roadColor = lerpColor(colors.roadDay, colors.roadNight, nm)
    val waterColor = lerpColor(colors.waterDay, colors.waterNight, nm)
    val canopyBase = lerpColor(colors.canopyDay, colors.canopyNight, nm)

    drawRect(color = groundColor)

    val topLeftWorld = screenToWorld(0f, 0f, camera, viewport)
    val botRightWorld = screenToWorld(viewport.width, viewport.height, camera, viewport)
    val minX = topLeftWorld.x - 220f
    val maxX = botRightWorld.x + 220f
    val minY = topLeftWorld.y - 220f
    val maxY = botRightWorld.y + 220f

    val zoom = camera.zoom
    fun toScr(wx: Float, wy: Float) = worldToScreen(wx, wy, camera, viewport, shakeX, shakeY)

    // Terrain moss/grass patches on coarse world grid
    val cell = 240f
    val gx0 = (max(0f, minX) / cell).toInt()
    val gx1 = (kotlin.math.min(state.worldWidth, maxX) / cell).toInt()
    val gy0 = (max(0f, minY) / cell).toInt()
    val gy1 = (kotlin.math.min(state.worldHeight, maxY) / cell).toInt()
    for (gy in gy0..gy1) {
        for (gx in gx0..gx1) {
            val hash = ((gx * 73856093) xor (gy * 19349663)) and 0xFF
            if (hash < 110) {
                val wx = gx * cell + (hash % 70)
                val wy = gy * cell + ((hash * 3) % 70)
                val p = toScr(wx, wy)
                drawOval(
                    color = patchColor.copy(alpha = 0.45f),
                    topLeft = Offset(p.x - 85f * zoom, p.y - 48f * zoom),
                    size = Size(170f * zoom, 96f * zoom),
                )
            }
        }
    }

    // World boundary stone border
    val wTL = toScr(0f, 0f)
    val wBR = toScr(state.worldWidth, state.worldHeight)
    drawRect(
        color = Color(0x66D99B26),
        topLeft = wTL,
        size = Size(wBR.x - wTL.x, wBR.y - wTL.y),
        style = Stroke(width = max(2f, 4f * zoom)),
    )

    // Roads
    for (seg in mapDef.roads) {
        if (seg.points.size < 2) continue
        val roadPath = Path()
        val first = toScr(seg.points[0].x, seg.points[0].y)
        roadPath.moveTo(first.x, first.y)
        for (i in 1 until seg.points.size) {
            val pt = toScr(seg.points[i].x, seg.points[i].y)
            roadPath.lineTo(pt.x, pt.y)
        }
        drawPath(
            path = roadPath,
            color = roadColor.copy(alpha = 0.88f),
            style = Stroke(width = seg.width * zoom * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = roadPath,
            color = roadColor.copy(alpha = 0.32f),
            style = Stroke(width = seg.width * zoom * 1.12f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }

    // River and stone/timber bridges
    val river = mapDef.river
    if (river != null) {
        val leftPts = mutableListOf<Offset>()
        val rightPts = mutableListOf<Offset>()
        val centerPts = mutableListOf<Offset>()
        val steps = 36
        for (i in 0..steps) {
            val wy = (i.toFloat() / steps) * state.worldHeight
            val cx = getRiverCenterX(river, state.worldHeight, wy)
            val halfW = river.width * 0.5f
            centerPts.add(toScr(cx, wy))
            leftPts.add(toScr(cx - halfW, wy))
            rightPts.add(toScr(cx + halfW, wy))
        }
        val riverPoly = Path().apply {
            moveTo(leftPts[0].x, leftPts[0].y)
            for (i in 1 until leftPts.size) lineTo(leftPts[i].x, leftPts[i].y)
            for (i in rightPts.lastIndex downTo 0) lineTo(rightPts[i].x, rightPts[i].y)
            close()
        }
        drawPath(
            path = riverPoly,
            color = Color(0x441B1914),
            style = Stroke(width = 16f * zoom, join = StrokeJoin.Round),
        )
        drawPath(path = riverPoly, color = waterColor)

        // Subtle shimmering water ripples
        if (quality != GraphicsQuality.LOW) {
            val wavePhase = state.simTime * 1.8f
            for (i in 2 until centerPts.size step 3) {
                val c = centerPts[i]
                val shift = sin(wavePhase + i * 0.7f) * 14f * zoom
                drawLine(
                    color = Color(0x44BAE6FD),
                    start = Offset(c.x - 18f * zoom + shift, c.y),
                    end = Offset(c.x + 18f * zoom + shift, c.y + 4f * zoom),
                    strokeWidth = max(1.5f, 2.5f * zoom),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Bridges across river
        for (br in river.bridges) {
            if (!isWorldRectVisible(br.x, br.y, 240f, minX, maxX, minY, maxY)) continue
            val bp = toScr(br.x, br.y)
            val bw = river.width * 1.45f * zoom
            val bh = 96f * zoom
            drawRect(
                color = Color(0xFF443627),
                topLeft = Offset(bp.x - bw * 0.5f, bp.y - bh * 0.5f),
                size = Size(bw, bh),
            )
            drawRect(
                color = Color(0xFF6B5339),
                topLeft = Offset(bp.x - bw * 0.46f, bp.y - bh * 0.42f),
                size = Size(bw * 0.92f, bh * 0.84f),
            )
            // Bridge stone rails
            drawLine(
                color = Color(0xFF9CA3AF),
                start = Offset(bp.x - bw * 0.5f, bp.y - bh * 0.48f),
                end = Offset(bp.x + bw * 0.5f, bp.y - bh * 0.48f),
                strokeWidth = max(2f, 5f * zoom),
            )
            drawLine(
                color = Color(0xFF9CA3AF),
                start = Offset(bp.x - bw * 0.5f, bp.y + bh * 0.48f),
                end = Offset(bp.x + bw * 0.5f, bp.y + bh * 0.48f),
                strokeWidth = max(2f, 5f * zoom),
            )
        }
    }

    // Cliffs
    for (cl in mapDef.cliffs) {
        if (!isWorldRectVisible(cl.x, cl.y, cl.w + 80f, minX, maxX, minY, maxY)) continue
        val p = toScr(cl.x, cl.y)
        val cw = cl.w * zoom
        val ch = cl.h * WORLD_Y_PITCH * zoom
        drawOval(
            color = Color(0x55000000),
            topLeft = Offset(p.x - cw * 0.55f, p.y - ch * 0.35f),
            size = Size(cw * 1.15f, ch * 1.1f),
        )
        drawOval(
            color = colors.cliffColor,
            topLeft = Offset(p.x - cw * 0.5f, p.y - ch * 0.65f),
            size = Size(cw, ch),
        )
        drawOval(
            color = colors.cliffColor.copy(red = (colors.cliffColor.red + 0.12f).coerceAtMost(1f)),
            topLeft = Offset(p.x - cw * 0.38f, p.y - ch * 0.58f),
            size = Size(cw * 0.76f, ch * 0.58f),
        )
    }

    // Points of interest: Shrine, Mana Fountain, Merchant, Merc Camp, Dragon Lair
    drawLandmarks(state, camera, viewport, zoom, shakeX, shakeY, minX, maxX, minY, maxY)

    // Gold Mines
    for (m in state.goldMines) {
        if (!isWorldRectVisible(m.x, m.y, 120f, minX, maxX, minY, maxY)) continue
        val p = toScr(m.x, m.y)
        val r = m.radius * zoom
        drawOval(color = Color(0x55000000), topLeft = Offset(p.x - r * 1.1f, p.y - r * 0.5f), size = Size(r * 2.2f, r * 1.25f))
        drawOval(color = Color(0xFF4B5563), topLeft = Offset(p.x - r, p.y - r * 0.85f), size = Size(r * 2f, r * 1.45f))
        drawCircle(color = Color(0xFF1F2937), radius = r * 0.55f, center = Offset(p.x, p.y - r * 0.1f))
        if (m.gold > 0) {
            drawCircle(color = Color(0xFFFACC15), radius = r * 0.24f, center = Offset(p.x - r * 0.32f, p.y - r * 0.2f))
            drawCircle(color = Color(0xFFF59E0B), radius = r * 0.2f, center = Offset(p.x + r * 0.28f, p.y - r * 0.15f))
            drawCircle(color = Color(0xFFFEF08A), radius = r * 0.16f, center = Offset(p.x + r * 0.04f, p.y + r * 0.18f))
        }
    }

    // Ruins
    for (ruin in state.ruins) {
        if (!isWorldRectVisible(ruin.x, ruin.y, 110f, minX, maxX, minY, maxY)) continue
        val p = toScr(ruin.x, ruin.y)
        val s = ruin.scale * zoom
        drawOval(color = Color(0x44000000), topLeft = Offset(p.x - 24f * s, p.y - 10f * s), size = Size(48f * s, 22f * s))
        when (ruin.kind) {
            RuinKind.OBELISK -> {
                drawRect(color = Color(0xFF6B7280), topLeft = Offset(p.x - 8f * s, p.y - 36f * s), size = Size(16f * s, 38f * s))
                drawCircle(color = Color(0xFF38BDF8), radius = 3.5f * s, center = Offset(p.x, p.y - 26f * s))
            }
            RuinKind.ARCH, RuinKind.TOWER_RUIN -> {
                drawRect(color = Color(0xFF52525B), topLeft = Offset(p.x - 18f * s, p.y - 26f * s), size = Size(10f * s, 26f * s))
                drawRect(color = Color(0xFF52525B), topLeft = Offset(p.x + 8f * s, p.y - 26f * s), size = Size(10f * s, 26f * s))
                drawRect(color = Color(0xFF71717A), topLeft = Offset(p.x - 20f * s, p.y - 32f * s), size = Size(40f * s, 8f * s))
            }
            else -> {
                drawRect(color = Color(0xFF6B5339), topLeft = Offset(p.x - 16f * s, p.y - 12f * s), size = Size(32f * s, 16f * s))
            }
        }
    }

    // Logs & Rocks / Runestones
    for (log in mapDef.logs) {
        if (!isWorldRectVisible(log.x, log.y, 60f, minX, maxX, minY, maxY)) continue
        val p = toScr(log.x, log.y)
        val dx = cos(log.angle) * 20f * zoom
        val dy = sin(log.angle) * 14f * zoom
        drawLine(color = Color(0xFF5C4033), start = Offset(p.x - dx, p.y - dy), end = Offset(p.x + dx, p.y + dy), strokeWidth = max(3f, 8f * zoom), cap = StrokeCap.Round)
    }
    for (rock in state.rocks) {
        if (!isWorldRectVisible(rock.x, rock.y, 70f, minX, maxX, minY, maxY)) continue
        val p = toScr(rock.x, rock.y)
        val r = 16f * rock.scale * zoom
        drawOval(color = Color(0x44000000), topLeft = Offset(p.x - r, p.y - r * 0.4f), size = Size(r * 2f, r * 1.1f))
        drawOval(color = if (rock.isRunestone) Color(0xFF475569) else Color(0xFF64748B), topLeft = Offset(p.x - r * 0.9f, p.y - r * 0.95f), size = Size(r * 1.8f, r * 1.35f))
        if (rock.isRunestone) {
            drawCircle(color = Color(0xFF38BDF8).copy(alpha = 0.75f), radius = r * 0.28f, center = Offset(p.x, p.y - r * 0.3f))
        }
    }

    // Bushes
    if (quality != GraphicsQuality.LOW) {
        for (bush in state.bushes) {
            if (!isWorldRectVisible(bush.x, bush.y, 40f, minX, maxX, minY, maxY)) continue
            val p = toScr(bush.x, bush.y)
            val r = 9f * bush.scale * zoom
            val c = when (bush.kind) {
                BushKind.FLOWER -> Color(0xFFF472B6)
                BushKind.MUSHROOM -> Color(0xFFFB923C)
                BushKind.BERRY -> Color(0xFF6366F1)
                BushKind.REED -> Color(0xFF84CC16)
                else -> canopyBase
            }
            drawCircle(color = canopyBase.copy(alpha = 0.85f), radius = r, center = p)
            if (bush.kind != BushKind.FERN) {
                drawCircle(color = c, radius = r * 0.35f, center = Offset(p.x - r * 0.25f, p.y - r * 0.2f))
            }
        }
    }

    // Trees with gentle wind sway
    for (tree in state.trees) {
        if (tree.lumber <= 0 || !isWorldRectVisible(tree.x, tree.y, 85f, minX, maxX, minY, maxY)) continue
        val p = toScr(tree.x, tree.y)
        val sc = tree.scale * zoom * (0.7f + 0.3f * (tree.lumber.toFloat() / tree.maxLumber.coerceAtLeast(1)))
        val sway = sin(state.simTime * (1.4f + state.windStrength) + tree.id * 0.7f) * (2.5f + state.windStrength * 3f) * zoom
        drawOval(
            color = Color(0x45000000),
            topLeft = Offset(p.x - 16f * sc, p.y - 6f * sc),
            size = Size(32f * sc, 15f * sc),
        )
        drawRect(
            color = Color(0xFF4A3321),
            topLeft = Offset(p.x - 4f * sc, p.y - 20f * sc),
            size = Size(8f * sc, 22f * sc),
        )
        val leafColor = when (tree.species) {
            TreeSpecies.AUTUMN_OAK -> lerpColor(Color(0xFFB45309), Color(0xFF422006), nm * 0.7f)
            TreeSpecies.BIRCH -> lerpColor(Color(0xFF65A30D), Color(0xFF1A2E05), nm * 0.7f)
            TreeSpecies.DEADWOOD -> Color(0xFF57534E)
            TreeSpecies.ASH -> Color(0xFF3F3F46)
            else -> canopyBase
        }
        drawCircle(color = leafColor, radius = 17f * sc, center = Offset(p.x + sway, p.y - 28f * sc))
        drawCircle(color = leafColor.copy(alpha = 0.85f), radius = 13f * sc, center = Offset(p.x - 8f * sc + sway, p.y - 23f * sc))
        drawCircle(color = leafColor.copy(alpha = 0.85f), radius = 12f * sc, center = Offset(p.x + 8f * sc + sway, p.y - 24f * sc))
    }

    // Watchfire Braziers
    for (br in state.braziers) {
        if (!isWorldRectVisible(br.x, br.y, 160f, minX, maxX, minY, maxY)) continue
        val p = toScr(br.x, br.y)
        val r = 13f * zoom
        if (br.lit) {
            val haloR = (88f + sin(state.simTime * 5f + br.x * 0.01f) * 8f) * zoom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x77F59E0B), Color(0x00F59E0B)),
                    center = p,
                    radius = haloR,
                ),
                radius = haloR,
                center = p,
            )
        }
        drawCircle(color = Color(0xFF374151), radius = r, center = p)
        drawCircle(
            color = if (br.lit) Color(0xFFFBBF24) else Color(0xFF1F2937),
            radius = r * 0.62f,
            center = Offset(p.x, p.y - 2f * zoom),
        )
    }
}

private fun DrawScope.drawLandmarks(
    state: SimState,
    camera: CameraState,
    viewport: Size,
    zoom: Float,
    shakeX: Float,
    shakeY: Float,
    minX: Float,
    maxX: Float,
    minY: Float,
    maxY: Float,
) {
    fun toScr(wx: Float, wy: Float) = worldToScreen(wx, wy, camera, viewport, shakeX, shakeY)

    // Sacred Chapel Shrine
    if (isWorldRectVisible(state.shrine.x, state.shrine.y, 240f, minX, maxX, minY, maxY)) {
        val sp = toScr(state.shrine.x, state.shrine.y)
        val ringR = 160f * zoom
        val ownerColor = when (state.shrine.owner) {
            Faction.ALLIANCE -> Color(0xFF38BDF8)
            Faction.BLOODTUSK -> Color(0xFFEF4444)
            Faction.NEUTRAL -> Color(0xFFFACC15)
        }
        drawCircle(color = ownerColor.copy(alpha = 0.14f), radius = ringR, center = sp)
        drawCircle(color = ownerColor.copy(alpha = 0.65f), radius = ringR, center = sp, style = Stroke(width = max(2f, 3f * zoom)))
        val capAbs = kotlin.math.abs(state.shrine.captureProgress) / 100f
        if (capAbs > 0.02f) {
            val arcColor = if (state.shrine.captureProgress >= 0f) Color(0xFF38BDF8) else Color(0xFFEF4444)
            drawArc(
                color = arcColor,
                startAngle = -90f,
                sweepAngle = 360f * capAbs.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(sp.x - ringR, sp.y - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = max(3f, 6f * zoom), cap = StrokeCap.Round),
            )
        }
        drawCircle(color = Color(0xFFE5E7EB), radius = 24f * zoom, center = sp)
        drawCircle(color = ownerColor, radius = 14f * zoom, center = sp)
    }

    // Mana Fountain
    if (isWorldRectVisible(state.manaFountain.x, state.manaFountain.y, 160f, minX, maxX, minY, maxY)) {
        val mp = toScr(state.manaFountain.x, state.manaFountain.y)
        val pulse = (1f + 0.1f * sin(state.simTime * 3.5f)) * zoom
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0x6638BDF8), Color(0x0038BDF8)), center = mp, radius = 92f * pulse),
            radius = 92f * pulse,
            center = mp,
        )
        drawCircle(color = Color(0xFF1E3A5F), radius = 28f * zoom, center = mp)
        drawCircle(color = Color(0xFF7DD3FC), radius = 18f * zoom, center = mp)
    }

    // Merchant Tent
    if (isWorldRectVisible(state.merchant.x, state.merchant.y, 180f, minX, maxX, minY, maxY)) {
        val p = toScr(state.merchant.x, state.merchant.y)
        val w = 52f * zoom
        val h = 38f * zoom
        drawOval(color = Color(0x44000000), topLeft = Offset(p.x - w * 0.6f, p.y - h * 0.25f), size = Size(w * 1.2f, h * 0.7f))
        val tent = Path().apply {
            moveTo(p.x, p.y - h * 0.9f)
            lineTo(p.x + w * 0.55f, p.y + h * 0.2f)
            lineTo(p.x - w * 0.55f, p.y + h * 0.2f)
            close()
        }
        drawPath(tent, color = Color(0xFFD97706))
        drawPath(tent, color = Color(0xFFFEF08A), style = Stroke(width = max(1.5f, 2f * zoom)))
    }

    // Mercenary Camp
    if (isWorldRectVisible(state.mercCamp.x, state.mercCamp.y, 180f, minX, maxX, minY, maxY)) {
        val p = toScr(state.mercCamp.x, state.mercCamp.y)
        val r = 28f * zoom
        drawCircle(color = Color(0x44000000), radius = r * 1.15f, center = p)
        drawCircle(color = Color(0xFF78350F), radius = r, center = p, style = Stroke(width = max(2f, 4f * zoom)))
        drawCircle(color = Color(0xFFF59E0B), radius = r * 0.36f, center = p)
    }

    // Dragon Lair
    if (isWorldRectVisible(state.dragonLair.x, state.dragonLair.y, 180f, minX, maxX, minY, maxY)) {
        val dp = toScr(state.dragonLair.x, state.dragonLair.y)
        drawCircle(color = Color(0x33EF4444), radius = 78f * zoom, center = dp)
        drawCircle(color = Color(0xFF450A0A), radius = 32f * zoom, center = dp, style = Stroke(width = max(2f, 3f * zoom)))
    }
}
