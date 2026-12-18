package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class ChatThemePalette(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val headerSurface: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val myBubbleStart: Color,
    val myBubbleEnd: Color,
    val myBubbleText: Color,
    val partnerBubble: Color,
    val partnerBubbleBorder: Color,
    val partnerBubbleText: Color,
    val accentColor: Color,
    val highlightColor: Color,
    val showButterflies: Boolean = true
)

object ChatThemes {
    val RoyalPurpleButterfly = ChatThemePalette(
        id = "royal_purple_butterfly",
        displayName = "Midnight Violet",
        subtitle = "Obsidian charcoal with soft violet & rose-lavender glow",
        backgroundTop = Color(0xFF0E0D12),
        backgroundBottom = Color(0xFF14121D),
        headerSurface = Color(0xFF181622),
        cardSurface = Color(0xFF1E1B2B),
        cardBorder = Color(0xFF8B5CF6),
        myBubbleStart = Color(0xFF6D28D9),
        myBubbleEnd = Color(0xFF4C1D95),
        myBubbleText = Color(0xFFF8FAFC),
        partnerBubble = Color(0xFF1D1B27),
        partnerBubbleBorder = Color(0xFF3E355E),
        partnerBubbleText = Color(0xFFECE7FA),
        accentColor = Color(0xFFC4B5FD),
        highlightColor = Color(0xFFF0ABFC),
        showButterflies = true
    )

    val VelvetPlum = ChatThemePalette(
        id = "velvet_plum",
        displayName = "Velvet Plum",
        subtitle = "Deep obsidian plum with rose-lavender shimmer",
        backgroundTop = Color(0xFF130B12),
        backgroundBottom = Color(0xFF0E090E),
        headerSurface = Color(0xFF1B111A),
        cardSurface = Color(0xFF231622),
        cardBorder = Color(0xFFD946EF),
        myBubbleStart = Color(0xFF9D174D),
        myBubbleEnd = Color(0xFF6B143B),
        myBubbleText = Color(0xFFFDF4FF),
        partnerBubble = Color(0xFF211620),
        partnerBubbleBorder = Color(0xFF59314A),
        partnerBubbleText = Color(0xFFFCE7F3),
        accentColor = Color(0xFFF472B6),
        highlightColor = Color(0xFFFDA4AF),
        showButterflies = true
    )

    val LavenderMist = ChatThemePalette(
        id = "lavender_mist",
        displayName = "Oceanic Lavender",
        subtitle = "Midnight slate indigo & glowing lilac cloud",
        backgroundTop = Color(0xFF0B1018),
        backgroundBottom = Color(0xFF0E1420),
        headerSurface = Color(0xFF131B29),
        cardSurface = Color(0xFF192436),
        cardBorder = Color(0xFF818CF8),
        myBubbleStart = Color(0xFF4F46E5),
        myBubbleEnd = Color(0xFF3730A3),
        myBubbleText = Color(0xFFF8FAFC),
        partnerBubble = Color(0xFF172030),
        partnerBubbleBorder = Color(0xFF334466),
        partnerBubbleText = Color(0xFFE0E7FF),
        accentColor = Color(0xFFA78BFA),
        highlightColor = Color(0xFFDDD6FE),
        showButterflies = true
    )

    val MidnightRose = ChatThemePalette(
        id = "midnight_rose",
        displayName = "Midnight Rose",
        subtitle = "Obsidian charcoal & warm rose-gold glow",
        backgroundTop = Color(0xFF120B10),
        backgroundBottom = Color(0xFF0D080C),
        headerSurface = Color(0xFF1B1018),
        cardSurface = Color(0xFF241520),
        cardBorder = Color(0xFFF43F5E),
        myBubbleStart = Color(0xFFBE185D),
        myBubbleEnd = Color(0xFF831843),
        myBubbleText = Color(0xFFFFF1F2),
        partnerBubble = Color(0xFF21141E),
        partnerBubbleBorder = Color(0xFF5B2D45),
        partnerBubbleText = Color(0xFFFCE7F3),
        accentColor = Color(0xFFF472B6),
        highlightColor = Color(0xFFFDA4AF),
        showButterflies = true
    )

    val all: List<ChatThemePalette> = listOf(
        RoyalPurpleButterfly,
        VelvetPlum,
        LavenderMist,
        MidnightRose
    )

    fun byId(id: String?): ChatThemePalette {
        return all.firstOrNull { it.id == id } ?: RoyalPurpleButterfly
    }
}
