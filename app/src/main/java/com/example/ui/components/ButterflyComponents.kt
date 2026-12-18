package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CrispWhiteText
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.LavenderPinkHighlight
import com.example.ui.theme.OrchidPrimary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawPurpleButterfly(
    center: Offset,
    sizePx: Float,
    wingScaleX: Float = 1f,
    alpha: Float = 1f,
    wingColor: Color = OrchidPrimary,
    highlightColor: Color = LavenderPinkHighlight
) {
    val half = sizePx * 0.5f * wingScaleX.coerceIn(0.28f, 1.05f)
    val hHalf = sizePx * 0.5f

    // Left upper wing
    val leftUpper = Path().apply {
        moveTo(center.x - sizePx * 0.03f, center.y)
        cubicTo(
            center.x - half * 0.48f, center.y - hHalf * 0.95f,
            center.x - half * 1.15f, center.y - hHalf * 0.72f,
            center.x - half * 0.95f, center.y - hHalf * 0.12f
        )
        cubicTo(
            center.x - half * 0.85f, center.y + hHalf * 0.18f,
            center.x - half * 0.3f, center.y + hHalf * 0.12f,
            center.x - sizePx * 0.03f, center.y + hHalf * 0.08f
        )
        close()
    }
    drawPath(leftUpper, color = wingColor.copy(alpha = alpha))

    // Right upper wing
    val rightUpper = Path().apply {
        moveTo(center.x + sizePx * 0.03f, center.y)
        cubicTo(
            center.x + half * 0.48f, center.y - hHalf * 0.95f,
            center.x + half * 1.15f, center.y - hHalf * 0.72f,
            center.x + half * 0.95f, center.y - hHalf * 0.12f
        )
        cubicTo(
            center.x + half * 0.85f, center.y + hHalf * 0.18f,
            center.x + half * 0.3f, center.y + hHalf * 0.12f,
            center.x + sizePx * 0.03f, center.y + hHalf * 0.08f
        )
        close()
    }
    drawPath(rightUpper, color = wingColor.copy(alpha = alpha))

    // Inner iridescent wing highlights
    val leftInner = Path().apply {
        moveTo(center.x - sizePx * 0.06f, center.y - hHalf * 0.02f)
        cubicTo(
            center.x - half * 0.38f, center.y - hHalf * 0.62f,
            center.x - half * 0.82f, center.y - hHalf * 0.45f,
            center.x - half * 0.65f, center.y - hHalf * 0.08f
        )
        close()
    }
    drawPath(leftInner, color = highlightColor.copy(alpha = alpha * 0.75f))

    val rightInner = Path().apply {
        moveTo(center.x + sizePx * 0.06f, center.y - hHalf * 0.02f)
        cubicTo(
            center.x + half * 0.38f, center.y - hHalf * 0.62f,
            center.x + half * 0.82f, center.y - hHalf * 0.45f,
            center.x + half * 0.65f, center.y - hHalf * 0.08f
        )
        close()
    }
    drawPath(rightInner, color = highlightColor.copy(alpha = alpha * 0.75f))

    // Lower wings
    val leftLower = Path().apply {
        moveTo(center.x - sizePx * 0.03f, center.y + hHalf * 0.08f)
        cubicTo(
            center.x - half * 0.75f, center.y + hHalf * 0.14f,
            center.x - half * 0.82f, center.y + hHalf * 0.72f,
            center.x - half * 0.38f, center.y + hHalf * 0.82f
        )
        cubicTo(
            center.x - half * 0.16f, center.y + hHalf * 0.86f,
            center.x - half * 0.08f, center.y + hHalf * 0.46f,
            center.x - sizePx * 0.03f, center.y + hHalf * 0.24f
        )
        close()
    }
    drawPath(leftLower, color = ElectricLavender.copy(alpha = alpha * 0.88f))

    val rightLower = Path().apply {
        moveTo(center.x + sizePx * 0.03f, center.y + hHalf * 0.08f)
        cubicTo(
            center.x + half * 0.75f, center.y + hHalf * 0.14f,
            center.x + half * 0.82f, center.y + hHalf * 0.72f,
            center.x + half * 0.38f, center.y + hHalf * 0.82f
        )
        cubicTo(
            center.x + half * 0.16f, center.y + hHalf * 0.86f,
            center.x + half * 0.08f, center.y + hHalf * 0.46f,
            center.x + sizePx * 0.03f, center.y + hHalf * 0.24f
        )
        close()
    }
    drawPath(rightLower, color = ElectricLavender.copy(alpha = alpha * 0.88f))

    // Body
    drawLine(
        color = CrispWhiteText.copy(alpha = alpha * 0.92f),
        start = Offset(center.x, center.y - hHalf * 0.32f),
        end = Offset(center.x, center.y + hHalf * 0.44f),
        strokeWidth = (sizePx * 0.065f).coerceAtLeast(1.5f),
        cap = StrokeCap.Round
    )

    // Antennae
    val antWidth = (sizePx * 0.035f).coerceAtLeast(1f)
    val leftAnt = Path().apply {
        moveTo(center.x - sizePx * 0.02f, center.y - hHalf * 0.3f)
        cubicTo(
            center.x - sizePx * 0.08f, center.y - hHalf * 0.62f,
            center.x - sizePx * 0.22f, center.y - hHalf * 0.68f,
            center.x - sizePx * 0.26f, center.y - hHalf * 0.62f
        )
    }
    val rightAnt = Path().apply {
        moveTo(center.x + sizePx * 0.02f, center.y - hHalf * 0.3f)
        cubicTo(
            center.x + sizePx * 0.08f, center.y - hHalf * 0.62f,
            center.x + sizePx * 0.22f, center.y - hHalf * 0.68f,
            center.x + sizePx * 0.26f, center.y - hHalf * 0.62f
        )
    }
    drawPath(leftAnt, color = highlightColor.copy(alpha = alpha * 0.85f), style = Stroke(antWidth, cap = StrokeCap.Round))
    drawPath(rightAnt, color = highlightColor.copy(alpha = alpha * 0.85f), style = Stroke(antWidth, cap = StrokeCap.Round))
}

@Composable
fun ButterflyMark(
    modifier: Modifier = Modifier,
    animated: Boolean = true,
    wingColor: Color = OrchidPrimary,
    highlightColor: Color = LavenderPinkHighlight
) {
    val flapScale = if (animated) {
        val transition = rememberInfiniteTransition(label = "butterfly_mark_flap")
        val value by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flap"
        )
        value
    } else {
        1f
    }

    Canvas(modifier = modifier) {
        drawPurpleButterfly(
            center = Offset(size.width / 2f, size.height / 2f),
            sizePx = size.minDimension * 0.9f,
            wingScaleX = flapScale,
            wingColor = wingColor,
            highlightColor = highlightColor
        )
    }
}

@Composable
fun ButterflyDivider(
    modifier: Modifier = Modifier
) {
    val appTheme = com.example.ui.theme.LocalUsAppTheme.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, appTheme.glowBorder.copy(alpha = 0.65f))
                    )
                )
        )
        ButterflyMark(
            modifier = Modifier.size(22.dp),
            animated = true,
            wingColor = appTheme.primary,
            highlightColor = appTheme.highlight
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(appTheme.glowBorder.copy(alpha = 0.65f), Color.Transparent)
                    )
                )
        )
    }
}

private data class ButterflyParticleSpec(
    val xStart: Float,
    val yStart: Float,
    val sizeDp: Float,
    val phaseOffset: Float,
    val speedFactor: Float,
    val tiltDeg: Float,
    val alpha: Float
)

@Composable
fun FloatingButterfliesOverlay(
    count: Int = 6,
    includeSparkleHearts: Boolean = false,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "floating_butterflies")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift_phase"
    )
    val wingFlap by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wing_flap_phase"
    )

    val specs = remember(count) {
        listOf(
            ButterflyParticleSpec(0.14f, 0.18f, 20f, 0.3f, 1.0f, -14f, 0.58f),
            ButterflyParticleSpec(0.84f, 0.22f, 18f, 1.8f, 1.2f, 16f, 0.52f),
            ButterflyParticleSpec(0.24f, 0.72f, 16f, 3.1f, 0.9f, -10f, 0.45f),
            ButterflyParticleSpec(0.78f, 0.68f, 21f, 4.4f, 1.1f, 12f, 0.50f),
            ButterflyParticleSpec(0.50f, 0.14f, 15f, 2.2f, 1.3f, 8f, 0.42f),
            ButterflyParticleSpec(0.10f, 0.46f, 17f, 5.0f, 1.0f, -18f, 0.46f),
            ButterflyParticleSpec(0.88f, 0.44f, 16f, 0.9f, 1.15f, 15f, 0.44f),
            ButterflyParticleSpec(0.62f, 0.84f, 19f, 3.8f, 0.95f, -12f, 0.48f)
        ).take(count)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        specs.forEachIndexed { idx, spec ->
            val t = progress * spec.speedFactor + spec.phaseOffset
            val cx = size.width * spec.xStart + sin(t) * 26.dp.toPx()
            val cy = size.height * spec.yStart + cos(t * 0.8f) * 22.dp.toPx()
            val flap = 0.45f + 0.55f * abs(sin(wingFlap + spec.phaseOffset))

            rotate(degrees = spec.tiltDeg + sin(t) * 8f, pivot = Offset(cx, cy)) {
                drawPurpleButterfly(
                    center = Offset(cx, cy),
                    sizePx = spec.sizeDp.dp.toPx(),
                    wingScaleX = flap,
                    alpha = spec.alpha
                )
            }

            if (includeSparkleHearts && idx % 2 == 0) {
                val hx = cx + cos(t * 1.4f) * 22.dp.toPx()
                val hy = cy - 18.dp.toPx() + sin(t * 1.2f) * 14.dp.toPx()
                drawCircle(
                    color = LavenderPinkHighlight.copy(alpha = 0.35f),
                    radius = 2.6.dp.toPx(),
                    center = Offset(hx, hy)
                )
            }
        }
    }
}
