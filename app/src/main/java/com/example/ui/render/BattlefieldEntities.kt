package com.example.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.BUILDING_COSTS
import com.example.game.BuildingKind
import com.example.game.Faction
import com.example.game.GraphicsQuality
import com.example.game.PlayableFaction
import com.example.game.SimState
import com.example.game.TuningParams
import com.example.game.UnitKind
import com.example.game.WeatherType
import com.example.game.canPlaceBuilding
import com.example.game.isBuildingVisibleToPlayer
import com.example.game.isPointExplored
import com.example.game.isPointVisible
import com.example.game.isUnitVisibleToPlayer
import com.example.game.toFaction
import com.example.styles.StyleDirection
import com.example.ui.CameraState
import com.example.ui.MarqueeRect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal fun DrawScope.drawBattlefieldEntities(
    state: SimState,
    camera: CameraState,
    viewport: Size,
    style: StyleDirection,
    quality: GraphicsQuality,
    tuning: TuningParams,
    shakeX: Float,
    shakeY: Float,
    placementMode: BuildingKind?,
    placementPreviewWorld: Offset?,
    marquee: MarqueeRect,
) {
    val zoom = camera.zoom
    val topLeft = screenToWorld(0f, 0f, camera, viewport)
    val botRight = screenToWorld(viewport.width, viewport.height, camera, viewport)
    val minX = topLeft.x - 180f
    val maxX = botRight.x + 180f
    val minY = topLeft.y - 180f
    val maxY = botRight.y + 180f

    fun toScr(wx: Float, wy: Float) = worldToScreen(wx, wy, camera, viewport, shakeX, shakeY)

    // Footprints
    if (quality != GraphicsQuality.LOW) {
        for (fp in state.footprints) {
            if (!fp.active || !isWorldRectVisible(fp.x, fp.y, 40f, minX, maxX, minY, maxY)) continue
            val p = toScr(fp.x, fp.y)
            val alpha = (fp.life / fp.maxLife.coerceAtLeast(0.1f)).coerceIn(0f, 1f) * 0.28f
            drawCircle(color = Color(0xFF1F2937).copy(alpha = alpha), radius = 2.4f * zoom, center = p)
        }
    }

    // Loot Drops
    for (loot in state.lootDrops) {
        if (!isWorldRectVisible(loot.x, loot.y, 50f, minX, maxX, minY, maxY)) continue
        if (state.fogEnabled && !isPointVisible(state, loot.x, loot.y, tuning)) continue
        val p = toScr(loot.x, loot.y)
        val bob = sin(state.simTime * 4f + loot.id) * 3f * zoom
        val c = lootColor(loot.kind)
        drawCircle(color = c.copy(alpha = 0.25f), radius = 14f * zoom, center = p)
        drawCircle(color = c, radius = 6.5f * zoom, center = Offset(p.x, p.y - 4f * zoom + bob))
        drawCircle(color = Color.White, radius = 6.5f * zoom, center = Offset(p.x, p.y - 4f * zoom + bob), style = Stroke(width = 1.5f))
    }

    // Blizzard & Sanctuary Totem AoE Zones
    for (bz in state.blizzards) {
        val p = toScr(bz.x, bz.y)
        val r = bz.radius * zoom
        drawCircle(color = Color(0x2A38BDF8), radius = r, center = p)
        drawCircle(color = Color(0x997DD3FC), radius = r, center = p, style = Stroke(width = max(1.5f, 2.5f * zoom)))
    }
    for (tz in state.healingTotems) {
        val p = toScr(tz.x, tz.y)
        val r = tz.radius * zoom
        drawCircle(color = Color(0x2634D399), radius = r, center = p)
        drawCircle(color = Color(0x996EE7B7), radius = r, center = p, style = Stroke(width = max(1.5f, 2.5f * zoom)))
    }

    // Buildings
    val sortedBuildings = state.buildings.filter { it.hp > 0f }.sortedBy { it.y }
    for (b in sortedBuildings) {
        if (!isWorldRectVisible(b.x, b.y, b.radius + 90f, minX, maxX, minY, maxY)) continue
        if (state.fogEnabled && b.faction != state.playerFaction && !isBuildingVisibleToPlayer(state, b, tuning)) continue
        val p = toScr(b.x, b.y)
        val r = b.radius * zoom
        val fc = factionColor(b.faction, style)

        // Selection ring + Rally line
        if (b.selected) {
            drawOval(
                color = Color(0xFFFACC15),
                topLeft = Offset(p.x - r * 1.18f, p.y - r * 0.72f),
                size = Size(r * 2.36f, r * 1.44f),
                style = Stroke(width = max(2f, 2.5f * zoom)),
            )
            val rp = toScr(b.rallyX, b.rallyY)
            drawLine(
                color = Color(0xAAFACC15),
                start = p,
                end = rp,
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )
            drawCircle(color = Color(0xFFFACC15), radius = 4.5f * zoom, center = rp)
        }

        // Shadow
        drawOval(
            color = Color(0x55000000),
            topLeft = Offset(p.x - r * 1.15f, p.y - r * 0.45f),
            size = Size(r * 2.3f, r * 1.25f),
        )

        val alpha = if (b.underConstruction) 0.55f + 0.45f * b.buildProgress else 1f
        val bodyColor = if (b.hitFlashTimer > 0f) Color.White else lerpColor(Color(0xFF475569), fc, 0.25f)
        val roofColor = if (b.hitFlashTimer > 0f) Color.White else lerpColor(Color(0xFF1E293B), fc, 0.62f)

        when (b.kind) {
            BuildingKind.TOWNHALL -> {
                drawRect(color = bodyColor.copy(alpha = alpha), topLeft = Offset(p.x - r * 0.85f, p.y - r * 0.8f), size = Size(r * 1.7f, r * 1.05f))
                val roof = Path().apply {
                    moveTo(p.x, p.y - r * 1.45f)
                    lineTo(p.x + r * 0.98f, p.y - r * 0.7f)
                    lineTo(p.x - r * 0.98f, p.y - r * 0.7f)
                    close()
                }
                drawPath(roof, color = roofColor.copy(alpha = alpha))
                // Tier battlements
                repeat(b.tier) { ti ->
                    val bx = p.x - (b.tier - 1) * 6f * zoom + ti * 12f * zoom
                    drawCircle(color = Color(0xFFFACC15), radius = 3.2f * zoom, center = Offset(bx, p.y - r * 1.55f))
                }
            }
            BuildingKind.TOWER -> {
                drawRect(color = bodyColor.copy(alpha = alpha), topLeft = Offset(p.x - r * 0.52f, p.y - r * 1.45f), size = Size(r * 1.04f, r * 1.65f))
                drawCircle(color = roofColor.copy(alpha = alpha), radius = r * 0.65f, center = Offset(p.x, p.y - r * 1.45f))
            }
            BuildingKind.WALL -> {
                drawRect(color = Color(0xFF6B5339).copy(alpha = alpha), topLeft = Offset(p.x - r * 0.9f, p.y - r * 0.65f), size = Size(r * 1.8f, r * 0.95f))
            }
            BuildingKind.ALTAR -> {
                drawCircle(color = Color(0xFFCBD5E1).copy(alpha = alpha), radius = r * 0.85f, center = Offset(p.x, p.y - r * 0.25f))
                drawCircle(color = Color(0xFFFDE047).copy(alpha = alpha), radius = r * 0.35f, center = Offset(p.x, p.y - r * 0.65f))
            }
            else -> {
                drawRect(color = bodyColor.copy(alpha = alpha), topLeft = Offset(p.x - r * 0.78f, p.y - r * 0.7f), size = Size(r * 1.56f, r * 0.92f))
                drawRect(color = roofColor.copy(alpha = alpha), topLeft = Offset(p.x - r * 0.86f, p.y - r * 1.05f), size = Size(r * 1.72f, r * 0.42f))
            }
        }

        if (b.underConstruction) {
            drawRect(
                color = Color(0xFFFACC15),
                topLeft = Offset(p.x - r * 0.85f, p.y - r * 0.85f),
                size = Size(r * 1.7f, r * 1.1f),
                style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))),
            )
        }

        // HP bar
        if (b.hp < b.maxHp || b.selected || b.underConstruction) {
            val bw = max(36f, r * 1.8f)
            val bh = max(4f, 5f * zoom)
            val ratio = (b.hp / b.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            drawRect(color = Color(0xCC0B0E14), topLeft = Offset(p.x - bw * 0.5f, p.y - r * 1.7f), size = Size(bw, bh))
            drawRect(color = if (b.faction == state.playerFaction) healthColor(ratio) else Color(0xFFEF4444), topLeft = Offset(p.x - bw * 0.5f, p.y - r * 1.7f), size = Size(bw * ratio, bh))
        }
    }

    // Units (Y-sorted for proper 2.5D overlap)
    val sortedUnits = state.units.filter { !it.dead && it.koTimer <= 0f }.sortedBy { it.y }
    val pff = state.playerFaction.toFaction()
    for (u in sortedUnits) {
        if (!isWorldRectVisible(u.x, u.y, u.radius + 60f, minX, maxX, minY, maxY)) continue
        if (state.fogEnabled && u.faction != pff && !isUnitVisibleToPlayer(state, u, tuning)) continue

        val p = toScr(u.x, u.y)
        val r = u.radius * zoom
        val lift = if (u.isFlying) 24f * zoom + sin(state.simTime * 5f + u.id) * 4f * zoom else if (u.leapTimer > 0f) 14f * zoom else 0f
        val bodyCenter = Offset(p.x, p.y - r * 0.45f - lift)
        val fc = factionColor(u.faction, style)
        val stealthAlpha = if (u.stealthed) 0.42f else 1f

        // Selection ring
        if (u.selected) {
            drawOval(
                color = if (u.isHero) Color(0xFFFACC15) else Color(0xFF4ADE80),
                topLeft = Offset(p.x - r * 1.25f, p.y - r * 0.65f),
                size = Size(r * 2.5f, r * 1.25f),
                style = Stroke(width = max(1.8f, 2.3f * zoom)),
            )
        }

        // Shadow
        drawOval(
            color = Color(0x55000000),
            topLeft = Offset(p.x - r * 0.95f, p.y - r * 0.4f),
            size = Size(r * 1.9f, r * 0.95f),
        )

        // Hero aura / Divine Shield / Polymorph
        if (u.invulnTimer > 0f) {
            drawCircle(color = Color(0x55FEF08A), radius = r * 1.45f, center = bodyCenter)
            drawCircle(color = Color(0xFFFACC15), radius = r * 1.45f, center = bodyCenter, style = Stroke(width = 2.5f))
        } else if (u.blessingTimer > 0f) {
            drawCircle(color = Color(0x4438BDF8), radius = r * 1.28f, center = bodyCenter, style = Stroke(width = 2f))
        }

        val unitColor = when {
            u.hitFlashTimer > 0f -> Color.White
            u.polymorphTimer > 0f -> Color(0xFFFDE68A)
            u.isHero -> lerpColor(fc, Color(0xFFFACC15), 0.35f)
            u.militiaTimer > 0f -> Color(0xFFF59E0B)
            else -> fc
        }.copy(alpha = stealthAlpha)

        val sx = r * u.squashX
        val sy = r * u.squashY
        if (u.isFlying) {
            // Wings
            val wingSpread = (1.65f + 0.35f * sin(state.simTime * 11f + u.id)) * r
            drawLine(color = unitColor, start = Offset(bodyCenter.x - wingSpread, bodyCenter.y - r * 0.25f), end = Offset(bodyCenter.x + wingSpread, bodyCenter.y - r * 0.25f), strokeWidth = max(3f, r * 0.4f), cap = StrokeCap.Round)
        }

        // Torso & Head
        drawOval(
            color = unitColor,
            topLeft = Offset(bodyCenter.x - sx * 0.85f, bodyCenter.y - sy * 0.78f),
            size = Size(sx * 1.7f, sy * 1.56f),
        )
        drawCircle(
            color = if (u.isHero) Color(0xFFFEF08A).copy(alpha = stealthAlpha) else Color(0xFFEDE7DC).copy(alpha = stealthAlpha),
            radius = r * 0.42f,
            center = Offset(bodyCenter.x, bodyCenter.y - sy * 0.68f),
        )
        drawCircle(
            color = Color(0xCC0B0E14),
            radius = r * 0.88f,
            center = bodyCenter,
            style = Stroke(width = max(1.2f, 1.8f * zoom)),
        )

        // Facing weapon / swing lunge
        val swingBoost = if (u.swingAnimTimer > 0f) 0.5f else 0f
        val weapAng = u.facing + swingBoost
        val weapLen = r * (if (u.isHero || u.kind == UnitKind.WARBOSS) 1.55f else 1.2f)
        drawLine(
            color = Color(0xFFE2E8F0).copy(alpha = stealthAlpha),
            start = bodyCenter,
            end = Offset(bodyCenter.x + cos(weapAng) * weapLen, bodyCenter.y + sin(weapAng) * weapLen * WORLD_Y_PITCH),
            strokeWidth = max(2f, 2.8f * zoom),
            cap = StrokeCap.Round,
        )

        // Carry indicator for workers
        if (u.carryKind != null && u.carryAmount > 0) {
            val sackColor = if (u.carryKind == "gold") Color(0xFFFACC15) else Color(0xFF92400E)
            drawCircle(color = sackColor, radius = r * 0.36f, center = Offset(bodyCenter.x + r * 0.6f, bodyCenter.y))
        }

        // Veteran rank stars
        if (u.rank > 0) {
            repeat(u.rank) { idx ->
                drawCircle(
                    color = Color(0xFFFACC15),
                    radius = max(2.2f, 2.8f * zoom),
                    center = Offset(bodyCenter.x - (u.rank - 1) * 4f * zoom + idx * 8f * zoom, bodyCenter.y - sy * 1.38f),
                )
            }
        }

        // Health bar
        if (u.selected || u.isHero || u.hp < u.maxHp || u.kind == UnitKind.WARBOSS) {
            val bw = max(24f, r * 2.1f)
            val bh = max(3f, 3.8f * zoom)
            val ratio = (u.hp / u.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val barTop = bodyCenter.y - sy * 1.25f - bh
            drawRect(color = Color(0xCC0B0E14), topLeft = Offset(bodyCenter.x - bw * 0.5f, barTop), size = Size(bw, bh))
            val barColor = if (u.faction == pff) healthColor(ratio) else if (u.faction == Faction.NEUTRAL) Color(0xFFC084FC) else Color(0xFFEF4444)
            drawRect(color = barColor, topLeft = Offset(bodyCenter.x - bw * 0.5f, barTop), size = Size(bw * ratio, bh))
        }
    }

    // Trails & Particles & Projectiles & Shockwaves & Pings
    for (tr in state.trails) {
        if (!tr.active) continue
        val p = toScr(tr.x, tr.y)
        val a = (tr.life / tr.maxLife.coerceAtLeast(0.05f)).coerceIn(0f, 1f) * 0.6f
        drawCircle(color = colorFromLong(tr.color).copy(alpha = a), radius = tr.size * zoom, center = p)
    }
    for (pr in state.projectiles) {
        if (!pr.active) continue
        val p = toScr(pr.x, pr.y)
        drawCircle(color = colorFromLong(pr.color), radius = 4.5f * zoom, center = p)
        drawCircle(color = Color.White, radius = 2.1f * zoom, center = p)
    }
    for (pt in state.particles) {
        if (!pt.active) continue
        val p = toScr(pt.x, pt.y)
        val a = (pt.life / pt.maxLife.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
        drawCircle(color = colorFromLong(pt.color).copy(alpha = a), radius = pt.size * zoom, center = p)
    }
    for (sw in state.shockwaves) {
        if (!sw.active) continue
        val p = toScr(sw.x, sw.y)
        val a = (sw.life / sw.maxLife.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
        drawCircle(color = colorFromLong(sw.color).copy(alpha = a * 0.85f), radius = sw.radius * zoom, center = p, style = Stroke(width = max(2f, 3.5f * zoom)))
    }
    for (pg in state.pings) {
        if (!pg.active) continue
        val p = toScr(pg.x, pg.y)
        val prog = 1f - (pg.life / pg.maxLife.coerceAtLeast(0.05f)).coerceIn(0f, 1f)
        val pingColor = when (pg.kind) {
            "attack" -> Color(0xFFEF4444)
            "spell" -> Color(0xFFFACC15)
            else -> Color(0xFF4ADE80)
        }
        drawCircle(color = pingColor.copy(alpha = 1f - prog), radius = (10f + prog * 34f) * zoom, center = p, style = Stroke(width = 2.5f))
    }

    // Weather particles & lightning flash
    drawWeatherOverlay(state, viewport, quality)

    // Fog of War overlay (sampled at tile grid for crisp low-overhead shroud)
    if (state.fogEnabled) {
        drawFogOverlay(state, camera, viewport, tuning, shakeX, shakeY)
    }

    // Building Placement Ghost
    if (placementMode != null && placementPreviewWorld != null) {
        val cfg = BUILDING_COSTS.getValue(placementMode)
        val valid = canPlaceBuilding(state, placementMode, placementPreviewWorld.x, placementPreviewWorld.y)
        val pp = toScr(placementPreviewWorld.x, placementPreviewWorld.y)
        val pr = cfg.radius * zoom
        val c = if (valid) Color(0xFF22C55E) else Color(0xFFEF4444)
        drawCircle(color = c.copy(alpha = 0.25f), radius = pr, center = pp)
        drawCircle(color = c, radius = pr, center = pp, style = Stroke(width = 2.5f))
    }

    // Marquee Selection Box
    if (marquee.active) {
        val left = min(marquee.startX, marquee.currentX)
        val top = min(marquee.startY, marquee.currentY)
        val w = kotlin.math.abs(marquee.currentX - marquee.startX)
        val h = kotlin.math.abs(marquee.currentY - marquee.startY)
        drawRect(color = Color(0x284ADE80), topLeft = Offset(left, top), size = Size(w, h))
        drawRect(color = Color(0xCC4ADE80), topLeft = Offset(left, top), size = Size(w, h), style = Stroke(width = 2f))
    }
}

private fun DrawScope.drawWeatherOverlay(
    state: SimState,
    viewport: Size,
    quality: GraphicsQuality,
) {
    if (state.lightningFlashTimer > 0f) {
        drawRect(color = Color.White.copy(alpha = (state.lightningFlashTimer * 1.4f).coerceIn(0f, 0.45f)))
    }
    if (state.weather == WeatherType.CLEAR || quality == GraphicsQuality.LOW) return
    val count = if (quality == GraphicsQuality.HIGH) 42 else 20
    val w = viewport.width.coerceAtLeast(1f)
    val h = viewport.height.coerceAtLeast(1f)
    val t = state.simTime
    for (i in 0 until count) {
        val seedX = ((i * 7919) % 1000) / 1000f
        val seedY = ((i * 3571) % 1000) / 1000f
        when (state.weather) {
            WeatherType.RAIN -> {
                val px = ((seedX * w + t * 180f) % w)
                val py = ((seedY * h + t * 520f) % h)
                drawLine(color = Color(0x55BAE6FD), start = Offset(px, py), end = Offset(px + 6f, py + 16f), strokeWidth = 1.5f)
            }
            WeatherType.SNOW -> {
                val px = ((seedX * w + sin(t + i) * 35f + w) % w)
                val py = ((seedY * h + t * 90f) % h)
                drawCircle(color = Color(0x88F8FAFC), radius = 2.3f, center = Offset(px, py))
            }
            WeatherType.WIND -> {
                val px = ((seedX * w + t * 340f) % w)
                val py = ((seedY * h + sin(t * 2f + i) * 20f + h) % h)
                drawLine(color = Color(0x33D6D3D1), start = Offset(px, py), end = Offset(px + 26f, py + 2f), strokeWidth = 1.5f)
            }
            WeatherType.CLEAR -> Unit
        }
    }
}

private fun DrawScope.drawFogOverlay(
    state: SimState,
    camera: CameraState,
    viewport: Size,
    tuning: TuningParams,
    shakeX: Float,
    shakeY: Float,
) {
    val cell = state.exploredCellSize * 2f
    val topLeft = screenToWorld(0f, 0f, camera, viewport)
    val botRight = screenToWorld(viewport.width, viewport.height, camera, viewport)
    val c0 = max(0, (topLeft.x / cell).toInt() - 1)
    val c1 = min((state.worldWidth / cell).toInt(), (botRight.x / cell).toInt() + 1)
    val r0 = max(0, (topLeft.y / cell).toInt() - 1)
    val r1 = min((state.worldHeight / cell).toInt(), (botRight.y / cell).toInt() + 1)
    val scrW = cell * camera.zoom + 1.5f
    val scrH = cell * WORLD_Y_PITCH * camera.zoom + 1.5f

    for (r in r0..r1) {
        val wy = (r + 0.5f) * cell
        for (c in c0..c1) {
            val wx = (c + 0.5f) * cell
            if (isPointVisible(state, wx, wy, tuning)) continue
            val explored = isPointExplored(state, wx, wy)
            val sp = worldToScreen(c * cell, r * cell, camera, viewport, shakeX, shakeY)
            drawRect(
                color = if (explored) Color(0x70070B12) else Color(0xDD05070C),
                topLeft = sp,
                size = Size(scrW, scrH),
            )
        }
    }
}
