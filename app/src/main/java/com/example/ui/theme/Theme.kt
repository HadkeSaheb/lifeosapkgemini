package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class LifeOsExtendedColors(
    val isDark: Boolean,
    val paper: Color,
    val panel: Color,
    val panelElevated: Color,
    val rail: Color,
    val ink: Color,
    val sub: Color,
    val edge: Color,
    val gold: Color,
    val goldInk: Color,
    val selection: Color
)

val LocalLifeOsColors = staticCompositionLocalOf {
    LifeOsExtendedColors(
        isDark = true,
        paper = LifeOsPalette.DarkPaper,
        panel = LifeOsPalette.DarkPanel,
        panelElevated = LifeOsPalette.DarkPanelElevated,
        rail = LifeOsPalette.DarkRail,
        ink = LifeOsPalette.DarkInk,
        sub = LifeOsPalette.DarkSub,
        edge = LifeOsPalette.DarkEdge,
        gold = LifeOsPalette.Gold,
        goldInk = LifeOsPalette.Gold,
        selection = LifeOsPalette.DarkSelection
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = LifeOsPalette.Gold,
    onPrimary = LifeOsPalette.FeatureInk,
    primaryContainer = LifeOsPalette.DarkSelection,
    onPrimaryContainer = LifeOsPalette.Gold,
    secondary = LifeOsPalette.LilacCard,
    onSecondary = LifeOsPalette.LilacCardInk,
    secondaryContainer = LifeOsPalette.LilacBg,
    onSecondaryContainer = LifeOsPalette.LilacFg,
    tertiary = LifeOsPalette.Emerald,
    onTertiary = Color(0xFF042218),
    background = LifeOsPalette.DarkPaper,
    onBackground = LifeOsPalette.DarkInk,
    surface = LifeOsPalette.DarkPanel,
    onSurface = LifeOsPalette.DarkInk,
    surfaceVariant = LifeOsPalette.DarkPanelElevated,
    onSurfaceVariant = LifeOsPalette.DarkSub,
    outline = LifeOsPalette.DarkEdge,
    outlineVariant = LifeOsPalette.DarkEdge,
    error = LifeOsPalette.Rose,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = LifeOsPalette.GoldInkLight,
    onPrimary = Color.White,
    primaryContainer = LifeOsPalette.LightSelection,
    onPrimaryContainer = LifeOsPalette.FeatureInk,
    secondary = LifeOsPalette.LilacCardInk,
    onSecondary = Color.White,
    secondaryContainer = LifeOsPalette.CoverPlumLight,
    onSecondaryContainer = LifeOsPalette.LilacCardInk,
    tertiary = Color(0xFF22664C),
    onTertiary = Color.White,
    background = LifeOsPalette.LightPaper,
    onBackground = LifeOsPalette.LightInk,
    surface = LifeOsPalette.LightPanel,
    onSurface = LifeOsPalette.LightInk,
    surfaceVariant = LifeOsPalette.LightPanelElevated,
    onSurfaceVariant = LifeOsPalette.LightSub,
    outline = LifeOsPalette.LightEdge,
    outlineVariant = LifeOsPalette.LightEdge,
    error = Color(0xFF9C375C),
    onError = Color.White
)

@Composable
fun LifeOsTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val extendedColors = if (darkTheme) {
        LifeOsExtendedColors(
            isDark = true,
            paper = LifeOsPalette.DarkPaper,
            panel = LifeOsPalette.DarkPanel,
            panelElevated = LifeOsPalette.DarkPanelElevated,
            rail = LifeOsPalette.DarkRail,
            ink = LifeOsPalette.DarkInk,
            sub = LifeOsPalette.DarkSub,
            edge = LifeOsPalette.DarkEdge,
            gold = LifeOsPalette.Gold,
            goldInk = LifeOsPalette.Gold,
            selection = LifeOsPalette.DarkSelection
        )
    } else {
        LifeOsExtendedColors(
            isDark = false,
            paper = LifeOsPalette.LightPaper,
            panel = LifeOsPalette.LightPanel,
            panelElevated = LifeOsPalette.LightPanelElevated,
            rail = LifeOsPalette.LightRail,
            ink = LifeOsPalette.LightInk,
            sub = LifeOsPalette.LightSub,
            edge = LifeOsPalette.LightEdge,
            gold = LifeOsPalette.Gold,
            goldInk = LifeOsPalette.GoldInkLight,
            selection = LifeOsPalette.LightSelection
        )
    }

    CompositionLocalProvider(LocalLifeOsColors provides extendedColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = LifeOsTypography,
            shapes = LifeOsShapes,
            content = content
        )
    }
}
