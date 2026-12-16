package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.PlayableFaction

@Composable
fun FactionCrest(
    faction: PlayableFaction,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    val label = if (faction == PlayableFaction.ALLIANCE) "Nordmark League crest" else "Duchy of Schwarzwald crest"
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = label },
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f

        val shield = Path().apply {
            moveTo(cx, h * 0.06f)
            lineTo(w * 0.88f, h * 0.22f)
            lineTo(w * 0.82f, h * 0.62f)
            quadraticTo(cx, h * 0.94f, cx, h * 0.94f)
            quadraticTo(w * 0.18f, h * 0.62f, w * 0.18f, h * 0.62f)
            lineTo(w * 0.12f, h * 0.22f)
            close()
        }

        val bgBrush = if (faction == PlayableFaction.ALLIANCE) {
            Brush.verticalGradient(listOf(Color(0xFF1E3A5F), Color(0xFF0F1E33)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF6B1818), Color(0xFF2B0A0A)))
        }
        val borderColor = if (faction == PlayableFaction.ALLIANCE) Color(0xFFE6A12A) else Color(0xFFDC2626)

        drawPath(shield, brush = bgBrush)
        drawPath(
            shield,
            color = borderColor,
            style = Stroke(width = w * 0.08f, join = StrokeJoin.Round),
        )

        if (faction == PlayableFaction.ALLIANCE) {
            // Heraldic cross & golden crown diamond
            val gold = Color(0xFFFCD34D)
            drawLine(
                color = gold,
                start = Offset(cx, h * 0.24f),
                end = Offset(cx, h * 0.74f),
                strokeWidth = w * 0.11f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = gold,
                start = Offset(w * 0.30f, h * 0.44f),
                end = Offset(w * 0.70f, h * 0.44f),
                strokeWidth = w * 0.11f,
                cap = StrokeCap.Round,
            )
            drawCircle(color = Color(0xFFFEF08A), radius = w * 0.09f, center = Offset(cx, h * 0.44f))
        } else {
            // Crossed boar tusks / black eagle chevron
            val silver = Color(0xFFE2E8F0)
            val ember = Color(0xFFFCA5A5)
            val tuskLeft = Path().apply {
                moveTo(w * 0.28f, h * 0.66f)
                quadraticTo(w * 0.26f, h * 0.35f, w * 0.46f, h * 0.26f)
            }
            val tuskRight = Path().apply {
                moveTo(w * 0.72f, h * 0.66f)
                quadraticTo(w * 0.74f, h * 0.35f, w * 0.54f, h * 0.26f)
            }
            drawPath(tuskLeft, color = silver, style = Stroke(width = w * 0.09f, cap = StrokeCap.Round))
            drawPath(tuskRight, color = silver, style = Stroke(width = w * 0.09f, cap = StrokeCap.Round))
            drawCircle(color = ember, radius = w * 0.085f, center = Offset(cx, h * 0.56f))
        }
    }
}
