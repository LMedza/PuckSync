package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val PuckShiftDarkColorScheme = darkColorScheme(
    primary = WarmOchre,
    onPrimary = ObsidianBlack,
    primaryContainer = OchreTintContainer,
    onPrimaryContainer = LightWarmOchre,
    secondary = WarmOchre,
    onSecondary = ObsidianBlack,
    secondaryContainer = OchreTintContainer,
    onSecondaryContainer = LightWarmOchre,
    tertiary = LightWarmOchre,
    onTertiary = ObsidianBlack,
    tertiaryContainer = OchreTintContainer,
    onTertiaryContainer = LightWarmOchre,
    background = ObsidianBlack,
    onBackground = OffWhiteText,
    surface = CharcoalSurface,
    onSurface = OffWhiteText,
    surfaceVariant = ElevatedCharcoal,
    onSurfaceVariant = MutedSlateGrey,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = ElevatedCharcoal,
    surfaceContainerHigh = ElevatedCharcoal,
    surfaceContainerHighest = ElevatedCharcoal,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = DangerCoral,
    onError = ObsidianBlack,
    errorContainer = DangerContainer,
    onErrorContainer = DangerCoral
)

private val PuckShiftShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun PuckShiftTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalPuckShiftColors provides PuckShiftExtendedColors()
    ) {
        MaterialTheme(
            colorScheme = PuckShiftDarkColorScheme,
            typography = PuckShiftTypography,
            shapes = PuckShiftShapes,
            content = content
        )
    }
}

object PuckShiftThemeTokens {
    val extended: PuckShiftExtendedColors
        @Composable
        get() = LocalPuckShiftColors.current
}
