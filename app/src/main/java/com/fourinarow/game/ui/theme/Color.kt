package com.fourinarow.game.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Material 3 fallback tonal palette (Indigo / Cobalt seed)
val MdLightPrimary = Color(0xFF2855B8)
val MdLightOnPrimary = Color(0xFFFFFFFF)
val MdLightPrimaryContainer = Color(0xFFDAE2FF)
val MdLightOnPrimaryContainer = Color(0xFF001849)
val MdLightSecondary = Color(0xFF575E71)
val MdLightOnSecondary = Color(0xFFFFFFFF)
val MdLightSecondaryContainer = Color(0xFFDBE2F9)
val MdLightOnSecondaryContainer = Color(0xFF141B2C)
val MdLightTertiary = Color(0xFF725572)
val MdLightOnTertiary = Color(0xFFFFFFFF)
val MdLightTertiaryContainer = Color(0xFFFDD7FA)
val MdLightOnTertiaryContainer = Color(0xFF2A132C)
val MdLightBackground = Color(0xFFF9F9FF)
val MdLightOnBackground = Color(0xFF1A1B20)
val MdLightSurface = Color(0xFFF9F9FF)
val MdLightOnSurface = Color(0xFF1A1B20)
val MdLightSurfaceVariant = Color(0xFFE1E2EC)
val MdLightOnSurfaceVariant = Color(0xFF44474F)
val MdLightSurfaceContainerLowest = Color(0xFFFFFFFF)
val MdLightSurfaceContainerLow = Color(0xFFF3F3FA)
val MdLightSurfaceContainer = Color(0xFFEDEDf4)
val MdLightSurfaceContainerHigh = Color(0xFFE7E8EE)
val MdLightOutline = Color(0xFF757780)
val MdLightOutlineVariant = Color(0xFFC5C6D0)

val MdDarkPrimary = Color(0xFFB2C5FF)
val MdDarkOnPrimary = Color(0xFF002B75)
val MdDarkPrimaryContainer = Color(0xFF063E9F)
val MdDarkOnPrimaryContainer = Color(0xFFDAE2FF)
val MdDarkSecondary = Color(0xFFBFC6DC)
val MdDarkOnSecondary = Color(0xFF293041)
val MdDarkSecondaryContainer = Color(0xFF3F4759)
val MdDarkOnSecondaryContainer = Color(0xFFDBE2F9)
val MdDarkTertiary = Color(0xFFE0BBDD)
val MdDarkOnTertiary = Color(0xFF412742)
val MdDarkTertiaryContainer = Color(0xFF593D5A)
val MdDarkOnTertiaryContainer = Color(0xFFFDD7FA)
val MdDarkBackground = Color(0xFF121318)
val MdDarkOnBackground = Color(0xFFE2E2E9)
val MdDarkSurface = Color(0xFF121318)
val MdDarkOnSurface = Color(0xFFE2E2E9)
val MdDarkSurfaceVariant = Color(0xFF44474F)
val MdDarkOnSurfaceVariant = Color(0xFFC5C6D0)
val MdDarkSurfaceContainerLowest = Color(0xFF0C0E13)
val MdDarkSurfaceContainerLow = Color(0xFF1A1B20)
val MdDarkSurfaceContainer = Color(0xFF1E1F25)
val MdDarkSurfaceContainerHigh = Color(0xFF282A2F)
val MdDarkOutline = Color(0xFF8E9099)
val MdDarkOutlineVariant = Color(0xFF44474F)

@Immutable
data class GameColors(
    val boardTop: Color,
    val boardBottom: Color,
    val boardEdgeShadow: Color,
    val boardStand: Color,
    val slotInnerRim: Color,
    val redMain: Color,
    val redDark: Color,
    val redHighlight: Color,
    val yellowMain: Color,
    val yellowDark: Color,
    val yellowHighlight: Color,
    val winHalo: Color,
    val chevronGuide: Color
)

val LightGameColors = GameColors(
    boardTop = Color(0xFF2459D6),
    boardBottom = Color(0xFF1A47B8),
    boardEdgeShadow = Color(0xFF12328A),
    boardStand = Color(0xFF163B9E),
    slotInnerRim = Color(0xFF153794),
    redMain = Color(0xFFE53935),
    redDark = Color(0xFFB71C1C),
    redHighlight = Color(0xFFFF8A80),
    yellowMain = Color(0xFFFFC107),
    yellowDark = Color(0xFFC79100),
    yellowHighlight = Color(0xFFFFF176),
    winHalo = Color(0xFFFFFFFF),
    chevronGuide = Color(0xFF5B6378)
)

val DarkGameColors = GameColors(
    boardTop = Color(0xFF295FD9),
    boardBottom = Color(0xFF1C48B5),
    boardEdgeShadow = Color(0xFF0E2569),
    boardStand = Color(0xFF14358F),
    slotInnerRim = Color(0xFF123082),
    redMain = Color(0xFFEF5350),
    redDark = Color(0xFFC62828),
    redHighlight = Color(0xFFFFAB91),
    yellowMain = Color(0xFFFFCA28),
    yellowDark = Color(0xFFC79100),
    yellowHighlight = Color(0xFFFFF59D),
    winHalo = Color(0xFFFFFFFF),
    chevronGuide = Color(0xFF94A3B8)
)

val LocalGameColors = staticCompositionLocalOf { LightGameColors }
