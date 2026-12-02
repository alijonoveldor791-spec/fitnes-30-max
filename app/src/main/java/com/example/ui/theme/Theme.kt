package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class FitnessSemanticColors(
    val completed: Color,
    val onCompleted: Color,
    val completedContainer: Color,
    val onCompletedContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val infoContainer: Color
)

private val DarkSemanticColors = FitnessSemanticColors(
    completed = CompletedGreen,
    onCompleted = DarkBackground,
    completedContainer = CompletedGreenContainerDark,
    onCompletedContainer = Color(0xFF86EFAC),
    warning = WarningAmber,
    onWarning = DarkBackground,
    warningContainer = WarningContainerDark,
    onWarningContainer = Color(0xFFFDE68A),
    info = CyanRecovery,
    infoContainer = CyanContainerDark
)

private val LightSemanticColors = FitnessSemanticColors(
    completed = CompletedGreenDark,
    onCompleted = Color.White,
    completedContainer = CompletedGreenContainerLight,
    onCompletedContainer = Color(0xFF14532D),
    warning = WarningAmberDark,
    onWarning = Color.White,
    warningContainer = WarningContainerLight,
    onWarningContainer = Color(0xFF78350F),
    info = CyanRecoveryDark,
    infoContainer = CyanContainerLight
)

val LocalFitnessColors = staticCompositionLocalOf { DarkSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = NeonLime,
    onPrimary = DarkBackground,
    primaryContainer = NeonLimeContainer,
    onPrimaryContainer = NeonLime,
    secondary = CyanRecovery,
    onSecondary = DarkBackground,
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = CyanRecovery,
    tertiary = WarningAmber,
    onTertiary = DarkBackground,
    tertiaryContainer = WarningContainerDark,
    onTertiaryContainer = WarningAmber,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkElevated,
    outline = DarkBorder,
    outlineVariant = DarkTextSecondary,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val LightColorScheme = lightColorScheme(
    primary = LightActiveLime,
    onPrimary = Color.White,
    primaryContainer = LightActiveLimeContainer,
    onPrimaryContainer = LightTextPrimary,
    secondary = CyanRecoveryDark,
    onSecondary = Color.White,
    secondaryContainer = CyanContainerLight,
    onSecondaryContainer = LightTextPrimary,
    tertiary = WarningAmberDark,
    onTertiary = Color.White,
    tertiaryContainer = WarningContainerLight,
    onTertiaryContainer = Color(0xFF78350F),
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCardVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightCardVariant,
    outline = LightBorder,
    outlineVariant = LightTextSecondary,
    error = ErrorRedDark,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Fitness30MaxTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    CompositionLocalProvider(LocalFitnessColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
