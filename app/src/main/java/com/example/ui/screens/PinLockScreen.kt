package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ButterflyMark
import com.example.ui.components.FloatingButterfliesOverlay
import com.example.ui.components.PlumVelvetBackground
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LocalUsAppTheme
import kotlin.math.roundToInt

@Composable
fun PinLockScreen(
    enteredPin: String,
    errorMessage: String?,
    shakeTrigger: Int,
    cooldownSeconds: Int = 0,
    onDigitPress: (String) -> Unit,
    onBackspacePress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appTheme = LocalUsAppTheme.current
    val isLockedOut = cooldownSeconds > 0
    val infiniteTransition = rememberInfiniteTransition(label = "logo_glow")
    val logoScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_pulse"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.58f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val pattern = listOf(-18f, 18f, -14f, 14f, -8f, 8f, 0f)
            pattern.forEach { target ->
                shakeOffset.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 48)
                )
            }
        }
    }

    PlumVelvetBackground(modifier = modifier) {
        FloatingButterfliesOverlay(count = 6)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 420.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(108.dp)
                        .testTag("pin_app_logo")
                        .semantics { contentDescription = "Us app logo" }
                ) {
                    Box(
                        modifier = Modifier
                            .size(94.dp)
                            .scale(logoScale)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        appTheme.primary.copy(alpha = glowAlpha),
                                        appTheme.highlight.copy(alpha = glowAlpha * 0.4f),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )
                    Surface(
                        shape = CircleShape,
                        color = appTheme.surfaceHigh.copy(alpha = 0.92f),
                        border = BorderStroke(1.2.dp, appTheme.glowBorder.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .size(72.dp)
                            .scale(logoScale)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ButterflyMark(
                                modifier = Modifier.size(40.dp),
                                animated = true,
                                wingColor = appTheme.primary,
                                highlightColor = appTheme.highlight
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayMedium,
                    color = appTheme.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("pin_app_title")
                )

                Spacer(modifier = Modifier.height(28.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                ) {
                    repeat(4) { index ->
                        val isFilled = index < enteredPin.length
                        val dotScale by animateFloatAsState(
                            targetValue = if (isFilled) 1.15f else 1f,
                            animationSpec = spring(dampingRatio = 0.55f),
                            label = "dot_scale_$index"
                        )
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .scale(dotScale)
                                .clip(CircleShape)
                                .background(
                                    if (isFilled) appTheme.highlight else appTheme.surfaceHigh.copy(alpha = 0.72f)
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = when {
                                        errorMessage != null || isLockedOut -> ErrorBlush
                                        isFilled -> appTheme.highlight
                                        else -> appTheme.glowBorder.copy(alpha = 0.55f)
                                    },
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier.heightIn(min = 44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = errorMessage != null || isLockedOut,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!errorMessage.isNullOrBlank()) {
                                Text(
                                    text = errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ErrorBlush,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("pin_error_message")
                                )
                            }
                            if (isLockedOut) {
                                Text(
                                    text = "Try again in ${cooldownSeconds}s",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = appTheme.secondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("pin_cooldown_message")
                                )
                            }
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { rowDigits ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowDigits.forEach { digit ->
                            PinDigitButton(
                                digit = digit,
                                enabled = !isLockedOut,
                                onClick = { onDigitPress(digit) }
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.size(74.dp))
                    PinDigitButton(
                        digit = "0",
                        enabled = !isLockedOut,
                        onClick = { onDigitPress("0") }
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .alpha(if (isLockedOut) 0.4f else 1f)
                            .clickable(enabled = !isLockedOut, onClick = onBackspacePress)
                            .testTag("pin_backspace_button")
                            .semantics { contentDescription = "Delete last PIN digit" }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = appTheme.secondary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PinDigitButton(
    digit: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = appTheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, appTheme.outline),
        tonalElevation = 4.dp,
        modifier = Modifier
            .size(74.dp)
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.4f)
            .testTag("pin_digit_$digit")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = appTheme.textPrimary
            )
        }
    }
}
