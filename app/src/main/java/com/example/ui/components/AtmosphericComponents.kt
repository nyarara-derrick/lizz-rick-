package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.LavenderPinkHighlight
import com.example.ui.theme.OrchidPrimary
import com.example.ui.theme.RoyalVelvetBackground
import com.example.ui.theme.RoyalVioletContainer
import kotlin.math.sin

private data class StarParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val phase: Float,
    val isLavenderPink: Boolean
)

@Composable
fun PlumVelvetBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_glow")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_pulse"
    )

    val particles = remember {
        listOf(
            StarParticle(0.12f, 0.14f, 1.8f, 0.2f, true),
            StarParticle(0.84f, 0.11f, 2.2f, 1.3f, false),
            StarParticle(0.28f, 0.34f, 1.4f, 2.4f, false),
            StarParticle(0.76f, 0.38f, 1.9f, 3.1f, true),
            StarParticle(0.15f, 0.62f, 2.1f, 4.0f, true),
            StarParticle(0.90f, 0.57f, 1.5f, 5.1f, false),
            StarParticle(0.45f, 0.78f, 1.7f, 0.8f, true),
            StarParticle(0.70f, 0.86f, 2.0f, 2.0f, false),
            StarParticle(0.22f, 0.89f, 1.3f, 3.8f, true)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        RoyalVelvetBackground,
                        Color(0xFF1D0D36),
                        RoyalVelvetBackground
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle ambient top-right royal violet glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RoyalVioletContainer.copy(alpha = 0.48f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.12f),
                    radius = size.maxDimension * 0.45f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.12f),
                radius = size.maxDimension * 0.45f
            )

            // Soft lower-left orchid glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        OrchidPrimary.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.78f),
                    radius = size.maxDimension * 0.40f
                ),
                center = Offset(size.width * 0.15f, size.height * 0.78f),
                radius = size.maxDimension * 0.40f
            )

            // Twinkling particles
            particles.forEach { p ->
                val alpha = 0.16f + 0.28f * ((sin(pulse + p.phase) + 1f) / 2f)
                val color = if (p.isLavenderPink) LavenderPinkHighlight else ElectricLavender
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = p.radiusDp * density,
                    center = Offset(size.width * p.xFraction, size.height * p.yFraction)
                )
            }
        }
        content()
    }
}
