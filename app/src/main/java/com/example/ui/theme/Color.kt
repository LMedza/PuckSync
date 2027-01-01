package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core PuckSync Obsidian, Charcoal & Warm Ochre Palette
val ObsidianBlack = Color(0xFF0A0B0D)
val NavBarObsidian = Color(0xFF0E1013)
val CharcoalSurface = Color(0xFF141619)
val ElevatedCharcoal = Color(0xFF1E2126)
val HairlineBorder = Color(0xFF262A30)

val WarmOchre = Color(0xFFD99B26)
val LightWarmOchre = Color(0xFFF2C45A)
val OchreTintContainer = Color(0xFF2B2211)
val MatineeCardSurface = Color(0xFF1D180F)

val OffWhiteText = Color(0xFFF5F6F7)
val MutedSlateGrey = Color(0xFF9AA0A6)
val NavInactiveSlate = Color(0xFF7E858C)

val DangerCoral = Color(0xFFE5534B)
val DangerContainer = Color(0xFF331819)

@Immutable
data class PuckShiftExtendedColors(
    val cardBorder: Color = HairlineBorder,
    val navBarBackground: Color = NavBarObsidian,
    val navBarInactive: Color = NavInactiveSlate,
    val favoriteSurface: Color = CharcoalSurface,
    val favoriteBorder: Color = HairlineBorder,
    val ochreAccent: Color = LightWarmOchre,
    val ochreContainer: Color = OchreTintContainer,
    val matineeAccent: Color = LightWarmOchre,
    val matineeContainer: Color = OchreTintContainer,
    val matineeCardSurface: Color = MatineeCardSurface,
    val matineeCardBorder: Color = WarmOchre.copy(alpha = 0.72f),
    val specialEventAccent: Color = LightWarmOchre,
    val specialEventContainer: Color = OchreTintContainer,
    val inProgressAccent: Color = LightWarmOchre,
    val inProgressContainer: Color = OchreTintContainer,
    // 8.5+ Must-Watch: Solid warm ochre fill with dark obsidian bold text
    val mustWatchAccent: Color = ObsidianBlack,
    val mustWatchContainer: Color = WarmOchre,
    // Lower excitement tiers: neutral charcoal/grey so Must-Watch jumps off the screen
    val goodGameAccent: Color = OffWhiteText,
    val goodGameContainer: Color = ElevatedCharcoal,
    val solidAccent: Color = MutedSlateGrey,
    val solidContainer: Color = ElevatedCharcoal,
    val skippableAccent: Color = NavInactiveSlate,
    val skippableContainer: Color = CharcoalSurface,
    val mutedText: Color = MutedSlateGrey
)

val LocalPuckShiftColors = staticCompositionLocalOf { PuckShiftExtendedColors() }
