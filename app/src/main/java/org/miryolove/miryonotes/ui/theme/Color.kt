package org.miryolove.miryonotes.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Warm paper palette inspired by Apple Notes, tuned for long reading sessions.
val PaperLight = Color(0xFFFBF6EE)
val CardLight = Color(0xFFFFFDF8)
val AmberInk = Color(0xFFB07D2B)
val AmberSoft = Color(0xFFF7E5BF)
val Ink = Color(0xFF1D1B16)
val InkSoft = Color(0xFF6E6656)

// Link colour keeps ~5.9:1 contrast on the light paper and ~8:1 on the dark paper.
val LinkBlueLight = Color(0xFF1257B8)
val LinkBlueDark = Color(0xFF8AB4F8)

val PaperDark = Color(0xFF131211)
val CardDark = Color(0xFF1B1918)
val AmberLight = Color(0xFFE9C57F)

internal val LightColors = lightColorScheme(
    primary = AmberInk,
    onPrimary = Color.White,
    primaryContainer = AmberSoft,
    onPrimaryContainer = Color(0xFF3C2B08),
    secondary = Color(0xFF6F6A5E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE6D6),
    onSecondaryContainer = Color(0xFF2A2418),
    tertiary = Color(0xFF7C6A4A),
    onTertiary = Color.White,
    background = PaperLight,
    onBackground = Ink,
    surface = CardLight,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0E9DC),
    onSurfaceVariant = InkSoft,
    outline = Color(0xFFD9CFBD),
    outlineVariant = Color(0xFFE8DFCE),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = Color(0xFF33302A),
    inverseOnSurface = Color(0xFFF6F0E4)
)

internal val DarkColors = darkColorScheme(
    primary = AmberLight,
    onPrimary = Color(0xFF3A2A08),
    primaryContainer = Color(0xFF54401A),
    onPrimaryContainer = Color(0xFFF8E5BC),
    secondary = Color(0xFFBEB6A4),
    onSecondary = Color(0xFF2A2418),
    secondaryContainer = Color(0xFF3A352C),
    onSecondaryContainer = Color(0xFFEDE6D6),
    tertiary = Color(0xFFD7C39E),
    onTertiary = Color(0xFF2A2114),
    background = PaperDark,
    onBackground = Color(0xFFEDE7DC),
    surface = CardDark,
    onSurface = Color(0xFFEDE7DC),
    surfaceVariant = Color(0xFF2A2622),
    onSurfaceVariant = Color(0xFFA69C8B),
    outline = Color(0xFF4A443B),
    outlineVariant = Color(0xFF332F29),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    inverseSurface = Color(0xFFEDE7DC),
    inverseOnSurface = Color(0xFF33302A)
)
