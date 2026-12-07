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
        displayName = "Royal Purple Butterfly",
        subtitle = "Electric orchid, velvet purple & fluttering wings",
        backgroundTop = Color(0xFF1A0B2E),
        backgroundBottom = Color(0xFF140924),
        headerSurface = Color(0xFF23113D),
        cardSurface = Color(0xFF281347),
        cardBorder = Color(0xFFA855F7),
        myBubbleStart = Color(0xFF9333EA),
        myBubbleEnd = Color(0xFF6B21A8),
        myBubbleText = Color(0xFFF8FAFC),
        partnerBubble = Color(0xFF2E1652),
        partnerBubbleBorder = Color(0xFF7E22CE),
        partnerBubbleText = Color(0xFFF3E8FF),
        accentColor = Color(0xFFC084FC),
        highlightColor = Color(0xFFF0ABFC),
        showButterflies = true
    )

    val VelvetPlum = ChatThemePalette(
        id = "velvet_plum",
        displayName = "Velvet Plum",
        subtitle = "Deep warm plum with rose-gold shimmer",
        backgroundTop = Color(0xFF220B1C),
        backgroundBottom = Color(0xFF150712),
        headerSurface = Color(0xFF2D1025),
        cardSurface = Color(0xFF33132B),
        cardBorder = Color(0xFFD946EF),
        myBubbleStart = Color(0xFFA21CAF),
        myBubbleEnd = Color(0xFF701A75),
        myBubbleText = Color(0xFFFDF4FF),
        partnerBubble = Color(0xFF3B1531),
        partnerBubbleBorder = Color(0xFFE5A99B),
        partnerBubbleText = Color(0xFFFCE7F3),
        accentColor = Color(0xFFE5A99B),
        highlightColor = Color(0xFFF4C2B8),
        showButterflies = true
    )

    val LavenderMist = ChatThemePalette(
        id = "lavender_mist",
        displayName = "Lavender Mist",
        subtitle = "Soft twilight indigo & glowing lilac cloud",
        backgroundTop = Color(0xFF191536),
        backgroundBottom = Color(0xFF100D24),
        headerSurface = Color(0xFF221D4A),
        cardSurface = Color(0xFF272154),
        cardBorder = Color(0xFF818CF8),
        myBubbleStart = Color(0xFF7C3AED),
        myBubbleEnd = Color(0xFF4F46E5),
        myBubbleText = Color(0xFFF8FAFC),
        partnerBubble = Color(0xFF2C265E),
        partnerBubbleBorder = Color(0xFFA5B4FC),
        partnerBubbleText = Color(0xFFE0E7FF),
        accentColor = Color(0xFFA78BFA),
        highlightColor = Color(0xFFDDD6FE),
        showButterflies = true
    )

    val MidnightRose = ChatThemePalette(
        id = "midnight_rose",
        displayName = "Midnight Rose",
        subtitle = "Starry obsidian velvet & romantic rose glow",
        backgroundTop = Color(0xFF1D0919),
        backgroundBottom = Color(0xFF0E050E),
        headerSurface = Color(0xFF2A0F24),
        cardSurface = Color(0xFF30122A),
        cardBorder = Color(0xFFF43F5E),
        myBubbleStart = Color(0xFFBE185D),
        myBubbleEnd = Color(0xFF831843),
        myBubbleText = Color(0xFFFFF1F2),
        partnerBubble = Color(0xFF33142C),
        partnerBubbleBorder = Color(0xFFF472B6),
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
