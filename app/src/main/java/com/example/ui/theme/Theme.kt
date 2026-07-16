package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class AppTheme(val id: String, val displayName: String) {
    DEFAULT("default", "✨ Default (Frosted Glass)"),
    LIGHT("light", "☀️ Terang (Clean Slate)"),
    BW("bw", "📄 Hitam Putih (Brutalist)"),
    PITCH_BLACK("pitch-black", "🌑 Tempat Gelap (OLED)"),
    DIM("dim", "🌆 Remang-remang (Slate Warm)"),
    HACKER("hacker", "💻 Ala Hacker (Matrix)")
}

private val CosmicColorScheme = darkColorScheme(
    primary = CosmicPrimary,
    onPrimary = Color.White,
    secondary = CosmicSecondary,
    onSecondary = Color.White,
    tertiary = CosmicAccent,
    background = CosmicBg,
    onBackground = CosmicText,
    surface = CosmicCard,
    onSurface = CosmicText,
    surfaceVariant = CosmicBg,
    onSurfaceVariant = CosmicText
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    secondary = LightSecondary,
    onSecondary = Color.White,
    background = LightBg,
    onBackground = LightText,
    surface = LightCard,
    onSurface = LightText,
    surfaceVariant = LightBg,
    onSurfaceVariant = LightText
)

private val BwColorScheme = lightColorScheme(
    primary = BwPrimary,
    onPrimary = Color.White,
    secondary = BwSecondary,
    onSecondary = Color.White,
    background = BwBg,
    onBackground = BwText,
    surface = BwCard,
    onSurface = BwText,
    surfaceVariant = Color(0xFFEEEEEE),
    onSurfaceVariant = BwText
)

private val PitchColorScheme = darkColorScheme(
    primary = PitchPrimary,
    onPrimary = Color.White,
    secondary = PitchSecondary,
    onSecondary = Color.White,
    background = PitchBg,
    onBackground = PitchText,
    surface = PitchCard,
    onSurface = PitchText,
    surfaceVariant = PitchBg,
    onSurfaceVariant = PitchText
)

private val DimColorScheme = darkColorScheme(
    primary = DimPrimary,
    onPrimary = Color.Black,
    secondary = DimSecondary,
    onSecondary = Color.White,
    background = DimBg,
    onBackground = DimText,
    surface = DimCard,
    onSurface = DimText,
    surfaceVariant = DimBg,
    onSurfaceVariant = DimText
)

private val HackerColorScheme = darkColorScheme(
    primary = HackerPrimary,
    onPrimary = Color.Black,
    secondary = HackerSecondary,
    onSecondary = HackerPrimary,
    background = HackerBg,
    onBackground = HackerText,
    surface = HackerCard,
    onSurface = HackerText,
    surfaceVariant = HackerBg,
    onSurfaceVariant = HackerText
)

@Composable
fun TestrxBoxTheme(
    selectedTheme: AppTheme = AppTheme.DEFAULT,
    content: @Composable () -> Unit
) {
    val colorScheme = when (selectedTheme) {
        AppTheme.DEFAULT -> CosmicColorScheme
        AppTheme.LIGHT -> LightColorScheme
        AppTheme.BW -> BwColorScheme
        AppTheme.PITCH_BLACK -> PitchColorScheme
        AppTheme.DIM -> DimColorScheme
        AppTheme.HACKER -> HackerColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
