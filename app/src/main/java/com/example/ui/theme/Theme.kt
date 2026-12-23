package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GlazeDarkColorScheme = darkColorScheme(
    primary = GlazeCyan,
    onPrimary = ObsidianBg,
    primaryContainer = GlazeCyanContainer,
    onPrimaryContainer = GlazeCyanBright,
    secondary = AcousticTeal,
    onSecondary = ObsidianBg,
    secondaryContainer = AcousticTealContainer,
    onSecondaryContainer = AcousticTeal,
    tertiary = ChargeAmber,
    onTertiary = ObsidianBg,
    tertiaryContainer = ChargeAmberContainer,
    onTertiaryContainer = ChargeAmber,
    error = AlertCoral,
    onError = ObsidianBg,
    errorContainer = AlertCoralContainer,
    onErrorContainer = AlertCoral,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle
)

private val GlazeLightColorScheme = lightColorScheme(
    primary = GlazeCyanLight,
    onPrimary = Color.White,
    primaryContainer = GlazeCyanContainerLight,
    onPrimaryContainer = ObsidianBg,
    secondary = Color(0xFF0F766E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    error = Color(0xFFBE123C),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    background = StudioBgLight,
    onBackground = TextPrimaryLight,
    surface = StudioSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = StudioSurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = StudioBgLight,
    surfaceContainer = StudioSurfaceVariantLight,
    surfaceContainerHigh = Color(0xFFDCE5F0),
    surfaceContainerHighest = Color(0xFFD0DCEB),
    outline = StudioOutlineLight,
    outlineVariant = Color(0xFFE2E8F0)
)

val GlazeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

enum class ThemeMode(val label: String) {
    DARK("Obsidian Dark"),
    SYSTEM("System"),
    LIGHT("Studio Light")
}

@Composable
fun GlazeMateTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) GlazeDarkColorScheme else GlazeLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GlazeTypography,
        shapes = GlazeShapes,
        content = content
    )
}
