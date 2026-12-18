package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalUsAppTheme
import com.example.ui.theme.UsAppThemeSpec
import com.example.ui.theme.UsAppThemes

/**
 * Stylized vector little cat emblem representing Rick.
 */
@Composable
fun CatEmblem(
    modifier: Modifier = Modifier,
    coatColor: Color = LocalUsAppTheme.current.secondary,
    highlightColor: Color = LocalUsAppTheme.current.highlight
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.56f

        // Left & right pointed ears
        val leftEar = Path().apply {
            moveTo(cx - w * 0.28f, cy - h * 0.08f)
            lineTo(cx - w * 0.30f, cy - h * 0.42f)
            lineTo(cx - w * 0.08f, cy - h * 0.24f)
            close()
        }
        val rightEar = Path().apply {
            moveTo(cx + w * 0.28f, cy - h * 0.08f)
            lineTo(cx + w * 0.30f, cy - h * 0.42f)
            lineTo(cx + w * 0.08f, cy - h * 0.24f)
            close()
        }
        drawPath(leftEar, color = coatColor)
        drawPath(rightEar, color = coatColor)

        // Inner ear accents
        val leftInner = Path().apply {
            moveTo(cx - w * 0.24f, cy - h * 0.14f)
            lineTo(cx - w * 0.25f, cy - h * 0.33f)
            lineTo(cx - w * 0.13f, cy - h * 0.22f)
            close()
        }
        val rightInner = Path().apply {
            moveTo(cx + w * 0.24f, cy - h * 0.14f)
            lineTo(cx + w * 0.25f, cy - h * 0.33f)
            lineTo(cx + w * 0.13f, cy - h * 0.22f)
            close()
        }
        drawPath(leftInner, color = highlightColor.copy(alpha = 0.78f))
        drawPath(rightInner, color = highlightColor.copy(alpha = 0.78f))

        // Rounded cat head
        drawOval(
            color = coatColor,
            topLeft = Offset(cx - w * 0.31f, cy - h * 0.26f),
            size = androidx.compose.ui.geometry.Size(w * 0.62f, h * 0.52f)
        )

        // Bright eyes
        val eyeRadius = (w * 0.048f).coerceAtLeast(1.4f)
        drawCircle(
            color = Color(0xFF0E0D12),
            radius = eyeRadius,
            center = Offset(cx - w * 0.11f, cy - h * 0.02f)
        )
        drawCircle(
            color = Color(0xFF0E0D12),
            radius = eyeRadius,
            center = Offset(cx + w * 0.11f, cy - h * 0.02f)
        )
        // Tiny eye catchlights
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = eyeRadius * 0.36f,
            center = Offset(cx - w * 0.12f, cy - h * 0.035f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = eyeRadius * 0.36f,
            center = Offset(cx + w * 0.10f, cy - h * 0.035f)
        )

        // Cute nose
        drawCircle(
            color = highlightColor,
            radius = (w * 0.04f).coerceAtLeast(1.2f),
            center = Offset(cx, cy + h * 0.07f)
        )

        // Whiskers
        val whiskerStroke = (w * 0.032f).coerceAtLeast(1f)
        val whiskerColor = Color.White.copy(alpha = 0.72f)
        drawLine(
            color = whiskerColor,
            start = Offset(cx - w * 0.18f, cy + h * 0.06f),
            end = Offset(cx - w * 0.42f, cy + h * 0.02f),
            strokeWidth = whiskerStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = whiskerColor,
            start = Offset(cx - w * 0.18f, cy + h * 0.11f),
            end = Offset(cx - w * 0.40f, cy + h * 0.15f),
            strokeWidth = whiskerStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = whiskerColor,
            start = Offset(cx + w * 0.18f, cy + h * 0.06f),
            end = Offset(cx + w * 0.42f, cy + h * 0.02f),
            strokeWidth = whiskerStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = whiskerColor,
            start = Offset(cx + w * 0.18f, cy + h * 0.11f),
            end = Offset(cx + w * 0.40f, cy + h * 0.15f),
            strokeWidth = whiskerStroke,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Displays Rick's little cat emblem or Lizz's glowing butterfly emblem inside a styled badge.
 */
@Composable
fun SenderAvatar(
    sender: String,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    animated: Boolean = false
) {
    val theme = LocalUsAppTheme.current
    val isLizz = sender.equals("Lizz", ignoreCase = true)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        theme.primary.copy(alpha = 0.34f),
                        theme.surfaceHigh
                    )
                )
            )
            .border(1.dp, theme.highlight.copy(alpha = 0.65f), CircleShape)
    ) {
        if (isLizz) {
            ButterflyMark(
                modifier = Modifier.size(size * 0.68f),
                animated = animated,
                wingColor = theme.primary,
                highlightColor = theme.highlight
            )
        } else {
            CatEmblem(
                modifier = Modifier.size(size * 0.72f),
                coatColor = theme.secondary,
                highlightColor = theme.highlight
            )
        }
    }
}

/**
 * Compact top-bar retractable selector showing "Speaking as <Rick/Lizz>" with cat/butterfly icon.
 * Tapping expands the profile picker; selecting Rick or Lizz updates activeSender and retracts back.
 */
@Composable
fun RetractableSenderChip(
    activeSender: String,
    onSelectSender: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalUsAppTheme.current
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = { expanded = !expanded },
            shape = RoundedCornerShape(999.dp),
            color = theme.surface.copy(alpha = 0.94f),
            border = BorderStroke(
                width = 1.dp,
                color = if (expanded) theme.highlight else theme.glowBorder.copy(alpha = 0.55f)
            ),
            shadowElevation = 6.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("retractable_sender_chip")
        ) {
            Row(
                modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SenderAvatar(sender = activeSender, size = 28.dp)
                Text(
                    text = "Speaking as $activeSender",
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse profile selector" else "Switch speaker profile",
                    tint = theme.highlight,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = theme.surface.copy(alpha = 0.98f),
                border = BorderStroke(1.dp, theme.glowBorder.copy(alpha = 0.65f)),
                shadowElevation = 10.dp,
                modifier = Modifier.testTag("retractable_sender_menu")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        "Rick" to "Little Cat",
                        "Lizz" to "Butterfly"
                    ).forEach { (name, role) ->
                        val selected = activeSender.equals(name, ignoreCase = true)
                        Surface(
                            onClick = {
                                onSelectSender(name)
                                expanded = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) theme.container else theme.surfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) theme.highlight else theme.outline
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("top_sender_option_${name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SenderAvatar(sender = name, size = 26.dp)
                                Column {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = theme.textPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = role,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) theme.highlight else theme.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Glowing obsidian theme switcher pill ("Theme: <Name> • Tap to Change").
 */
@Composable
fun ThemeSwitcherPill(
    activeTheme: UsAppThemeSpec = LocalUsAppTheme.current,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = activeTheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, activeTheme.glowBorder.copy(alpha = 0.55f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("theme_switcher_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Palette,
                contentDescription = "Switch app theme",
                tint = activeTheme.highlight,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Theme: ${activeTheme.displayName} • Tap to Change",
                style = MaterialTheme.typography.labelMedium,
                color = activeTheme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppThemePickerSheet(
    activeThemeId: String,
    onSelectTheme: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val activeTheme = LocalUsAppTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = activeTheme.surface,
        contentColor = activeTheme.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = activeTheme.highlight,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "App Dark Themes",
                    style = MaterialTheme.typography.titleLarge,
                    color = activeTheme.textPrimary
                )
            }
            Text(
                text = "Customize your obsidian atmosphere across Home, Chat, Story, Envelopes, Album, and Play.",
                style = MaterialTheme.typography.bodySmall,
                color = activeTheme.textSecondary
            )

            UsAppThemes.all.forEach { option ->
                val selected = option.id == activeThemeId
                Card(
                    onClick = {
                        onSelectTheme(option.id)
                        onDismiss()
                    },
                    colors = CardDefaults.cardColors(containerColor = option.surfaceHigh),
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) option.highlight else option.outline
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_theme_option_${option.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(option.background, option.primary, option.highlight)
                                    )
                                )
                                .border(1.5.dp, option.highlight, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = option.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = option.textSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected theme",
                                tint = option.highlight
                            )
                        }
                    }
                }
            }
        }
    }
}
