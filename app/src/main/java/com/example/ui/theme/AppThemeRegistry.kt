package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class UsAppThemeSpec(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val background: Color,
    val backgroundMid: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val primary: Color,
    val secondary: Color,
    val highlight: Color,
    val container: Color,
    val outline: Color,
    val glowBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val outgoingBubbleStart: Color,
    val outgoingBubbleEnd: Color,
    val incomingBubble: Color
)

object UsAppThemes {
    val MidnightViolet = UsAppThemeSpec(
        id = "midnight_violet",
        displayName = "Midnight Violet",
        subtitle = "Obsidian charcoal with soft violet & rose-lavender glow",
        background = Color(0xFF0E0D12),
        backgroundMid = Color(0xFF14121D),
        surface = Color(0xFF181622),
        surfaceHigh = Color(0xFF221F30),
        surfaceHighest = Color(0xFF2C283E),
        primary = Color(0xFFA855F7),
        secondary = Color(0xFFC4B5FD),
        highlight = Color(0xFFF0ABFC),
        container = Color(0xFF342154),
        outline = Color(0xFF332D4A),
        glowBorder = Color(0xFF8B5CF6),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFCFC8E4),
        outgoingBubbleStart = Color(0xFF5B3691),
        outgoingBubbleEnd = Color(0xFF3E2469),
        incomingBubble = Color(0xFF1E1C28)
    )

    val RoseVelvet = UsAppThemeSpec(
        id = "rose_velvet",
        displayName = "Rose Velvet",
        subtitle = "Velvet obsidian with warm rose & blush shimmer",
        background = Color(0xFF110B10),
        backgroundMid = Color(0xFF181018),
        surface = Color(0xFF1C131B),
        surfaceHigh = Color(0xFF271A25),
        surfaceHighest = Color(0xFF332231),
        primary = Color(0xFFEC4899),
        secondary = Color(0xFFF9A8D4),
        highlight = Color(0xFFFDA4AF),
        container = Color(0xFF4D1D37),
        outline = Color(0xFF472A3D),
        glowBorder = Color(0xFFF472B6),
        textPrimary = Color(0xFFFFF5F7),
        textSecondary = Color(0xFFE5C8D6),
        outgoingBubbleStart = Color(0xFF7D244D),
        outgoingBubbleEnd = Color(0xFF561735),
        incomingBubble = Color(0xFF231722)
    )

    val OceanicDusk = UsAppThemeSpec(
        id = "oceanic_dusk",
        displayName = "Oceanic Dusk",
        subtitle = "Deep slate midnight with twilight cyan & indigo",
        background = Color(0xFF0A0F15),
        backgroundMid = Color(0xFF101822),
        surface = Color(0xFF131C28),
        surfaceHigh = Color(0xFF1B2738),
        surfaceHighest = Color(0xFF243348),
        primary = Color(0xFF38BDF8),
        secondary = Color(0xFF818CF8),
        highlight = Color(0xFFBAE6FD),
        container = Color(0xFF173552),
        outline = Color(0xFF253850),
        glowBorder = Color(0xFF60A5FA),
        textPrimary = Color(0xFFF1F8FF),
        textSecondary = Color(0xFFBDD1E8),
        outgoingBubbleStart = Color(0xFF1E4B7A),
        outgoingBubbleEnd = Color(0xFF173659),
        incomingBubble = Color(0xFF172130)
    )

    val EmeraldEmber = UsAppThemeSpec(
        id = "emerald_ember",
        displayName = "Emerald Ember",
        subtitle = "Forest obsidian with luminous emerald & amber warmth",
        background = Color(0xFF09100D),
        backgroundMid = Color(0xFF0F1A15),
        surface = Color(0xFF121F1A),
        surfaceHigh = Color(0xFF192B24),
        surfaceHighest = Color(0xFF223830),
        primary = Color(0xFF10B981),
        secondary = Color(0xFF6EE7B7),
        highlight = Color(0xFFFBBF24),
        container = Color(0xFF134232),
        outline = Color(0xFF233F34),
        glowBorder = Color(0xFF34D399),
        textPrimary = Color(0xFFF2FBF7),
        textSecondary = Color(0xFFBBDCD0),
        outgoingBubbleStart = Color(0xFF145E45),
        outgoingBubbleEnd = Color(0xFF0F4432),
        incomingBubble = Color(0xFF16241F)
    )

    val AmethystNoir = UsAppThemeSpec(
        id = "amethyst_noir",
        displayName = "Amethyst Noir",
        subtitle = "True obsidian noir with crisp electric amethyst",
        background = Color(0xFF09080D),
        backgroundMid = Color(0xFF100E18),
        surface = Color(0xFF14121E),
        surfaceHigh = Color(0xFF1E1B2C),
        surfaceHighest = Color(0xFF28243B),
        primary = Color(0xFF9333EA),
        secondary = Color(0xFFD8B4FE),
        highlight = Color(0xFFF5D0FE),
        container = Color(0xFF39195E),
        outline = Color(0xFF322B47),
        glowBorder = Color(0xFFC084FC),
        textPrimary = Color(0xFFFAF8FF),
        textSecondary = Color(0xFFD1C7E6),
        outgoingBubbleStart = Color(0xFF6B21A8),
        outgoingBubbleEnd = Color(0xFF4C1D95),
        incomingBubble = Color(0xFF1B1826)
    )

    val all: List<UsAppThemeSpec> = listOf(
        MidnightViolet,
        RoseVelvet,
        OceanicDusk,
        EmeraldEmber,
        AmethystNoir
    )

    fun byId(id: String?): UsAppThemeSpec {
        return all.firstOrNull { it.id == id } ?: MidnightViolet
    }
}

val LocalUsAppTheme = staticCompositionLocalOf { UsAppThemes.MidnightViolet }
