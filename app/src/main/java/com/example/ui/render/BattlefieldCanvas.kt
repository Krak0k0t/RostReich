package com.example.ui.render

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.toSize
import com.example.game.BuildingKind
import com.example.game.GraphicsQuality
import com.example.game.SimState
import com.example.game.TuningParams
import com.example.styles.StyleDirection
import com.example.ui.CameraState
import com.example.ui.MarqueeRect
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun BattlefieldCanvas(
    state: SimState?,
    camera: CameraState,
    style: StyleDirection,
    quality: GraphicsQuality,
    tuning: TuningParams,
    frameTick: Long,
    boxSelectMode: Boolean,
    placementMode: BuildingKind?,
    onViewportChanged: (Size) -> Unit,
    onTapWorld: (wx: Float, wy: Float, isDoubleTap: Boolean) -> Unit,
    onPanByScreenDelta: (dx: Float, dy: Float) -> Unit,
    onZoomAtScreenPoint: (zoomFactor: Float, focusScreen: Offset) -> Unit,
    onMarqueeSelect: (startScreen: Offset, endScreen: Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var viewportSize by remember { mutableStateOf(Size.Zero) }
    var marquee by remember { mutableStateOf(MarqueeRect()) }
    var placementPreviewWorld by remember { mutableStateOf<Offset?>(null) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }

    val curCamera by rememberUpdatedState(camera)
    val curBoxMode by rememberUpdatedState(boxSelectMode)
    val curPlacement by rememberUpdatedState(placementMode)
    val curViewport by rememberUpdatedState(viewportSize)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("battlefield_canvas")
            .onSizeChanged { sz ->
                val f = sz.toSize()
                viewportSize = f
                onViewportChanged(f)
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    val downPos = firstDown.position
                    var totalDragDist = 0f
                    var wasMultiTouch = false
                    var lastSinglePos = downPos

                    if (curPlacement != null) {
                        placementPreviewWorld = screenToWorld(downPos.x, downPos.y, curCamera, curViewport)
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break

                        if (pressed.size >= 2) {
                            wasMultiTouch = true
                            marquee = MarqueeRect()
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)
                            if (zoomChange != 1f) {
                                onZoomAtScreenPoint(zoomChange, centroid)
                            }
                            if (panChange != Offset.Zero) {
                                onPanByScreenDelta(panChange.x, panChange.y)
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else {
                            val ch = pressed[0]
                            val delta = ch.position - lastSinglePos
                            lastSinglePos = ch.position
                            totalDragDist += hypot(delta.x, delta.y)

                            if (curPlacement != null) {
                                placementPreviewWorld = screenToWorld(ch.position.x, ch.position.y, curCamera, curViewport)
                            } else if (!wasMultiTouch && totalDragDist > 12f) {
                                if (curBoxMode) {
                                    marquee = MarqueeRect(
                                        active = true,
                                        startX = downPos.x,
                                        startY = downPos.y,
                                        currentX = ch.position.x,
                                        currentY = ch.position.y,
                                    )
                                } else {
                                    onPanByScreenDelta(delta.x, delta.y)
                                }
                                ch.consume()
                            }
                        }
                    }

                    if (marquee.active) {
                        onMarqueeSelect(
                            Offset(marquee.startX, marquee.startY),
                            Offset(marquee.currentX, marquee.currentY),
                        )
                        marquee = MarqueeRect()
                    } else if (!wasMultiTouch && totalDragDist <= 16f) {
                        val now = System.currentTimeMillis()
                        val isDouble = (now - lastTapTimeMs) < 300L &&
                            hypot(downPos.x - lastTapPos.x, downPos.y - lastTapPos.y) < 42f
                        lastTapTimeMs = now
                        lastTapPos = downPos
                        val w = screenToWorld(downPos.x, downPos.y, curCamera, curViewport)
                        onTapWorld(w.x, w.y, isDouble)
                    }
                    placementPreviewWorld = null
                }
            },
    ) {
        // Bind frameTick to ensure 60fps Canvas invalidation during active simulation
        val _tick = frameTick
        val sim = state ?: return@Canvas
        val vp = this.size
        val shakeMag = sim.cameraTrauma * sim.cameraTrauma * 14f
        val shakeX = sin(sim.simTime * 58f + _tick * 0f) * shakeMag + sim.shakeKickX * 14f
        val shakeY = cos(sim.simTime * 47f) * shakeMag + sim.shakeKickY * 14f

        drawBattlefieldTerrain(
            state = sim,
            camera = camera,
            viewport = vp,
            style = style,
            quality = quality,
            shakeX = shakeX,
            shakeY = shakeY,
        )
        drawBattlefieldEntities(
            state = sim,
            camera = camera,
            viewport = vp,
            style = style,
            quality = quality,
            tuning = tuning,
            shakeX = shakeX,
            shakeY = shakeY,
            placementMode = placementMode,
            placementPreviewWorld = placementPreviewWorld,
            marquee = marquee,
        )
    }
}
