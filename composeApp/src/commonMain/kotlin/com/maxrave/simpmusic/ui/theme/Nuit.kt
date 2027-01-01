package com.maxrave.simpmusic.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// "Nuit", the look of Poulet Music: a dark aubergine page, pink for what can be pressed, covers first.

/** The page. */
val NuitFond = Color(0xFF170A1C)

private val Rose = Color(0xFFFF7DB0)
private val Texte = Color(0xFFFDF1F7)
private val TexteDoux = Color(0xFFC9AEBF)

/**
 * The app's own dark scheme. Written out rather than generated from [seed]: the generated palettes
 * turn the aubergine grey and the pink pale. A colour picked in Settings still generates its own.
 */
val NuitColorScheme: ColorScheme =
    darkColorScheme(
        primary = Rose,
        onPrimary = NuitFond,
        primaryContainer = Color(0xFF6B2347),
        onPrimaryContainer = Color(0xFFFFD9E6),
        inversePrimary = Color(0xFFA83A6B),
        secondary = Color(0xFFE3BBD1),
        onSecondary = Color(0xFF2A1632),
        secondaryContainer = Color(0xFF452A52),
        onSecondaryContainer = Texte,
        tertiary = Color(0xFF8FE0B0),
        onTertiary = Color(0xFF06301A),
        tertiaryContainer = Color(0xFF1F4D33),
        onTertiaryContainer = Color(0xFFC4F5D6),
        background = NuitFond,
        onBackground = Texte,
        surface = NuitFond,
        onSurface = Texte,
        surfaceVariant = Color(0xFF341D3D),
        onSurfaceVariant = TexteDoux,
        surfaceTint = Rose,
        inverseSurface = Texte,
        inverseOnSurface = Color(0xFF2A1632),
        outline = Color(0xFF93788A),
        outlineVariant = Color(0xFF523A5C),
        scrim = Color.Black,
        surfaceBright = Color(0xFF432A4D),
        surfaceDim = NuitFond,
        surfaceContainerLowest = Color(0xFF110715),
        surfaceContainerLow = Color(0xFF211028),
        surfaceContainer = Color(0xFF2A1632),
        surfaceContainerHigh = Color(0xFF351E3E),
        surfaceContainerHighest = Color(0xFF42274D),
    )
