package com.joecode.fragrancevault.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/*
 * Dark luxury palette carried over from the original app: gold on near-black.
 * Final design rules are decided in the UI polish phase; screens should use
 * these theme values rather than raw colours so that phase is a one-file change.
 */
object VaultColors {
    val Gold = Color(0xFFC9A96E)
    val GoldDim = Color(0xFF8C7650)
    val Background = Color(0xFF111111)
    val Surface = Color(0xFF1A1A1A)
    val SurfaceHigh = Color(0xFF242424)
    val Outline = Color(0xFF333333)
    val TextPrimary = Color(0xFFF2EEE7)
    val TextSecondary = Color(0xFF9A958C)
    val Error = Color(0xFFE57373)
    val Success = Color(0xFF81C784)
    val Warning = Color(0xFFFFC107)
    val ShelfWood = Color(0xFF6B3F1A)
    val ShelfShadow = Color(0xFF3D2810)
}

private val colorScheme = darkColorScheme(
    primary = VaultColors.Gold,
    onPrimary = VaultColors.Background,
    primaryContainer = VaultColors.GoldDim,
    onPrimaryContainer = VaultColors.TextPrimary,
    secondary = VaultColors.Gold,
    onSecondary = VaultColors.Background,
    background = VaultColors.Background,
    onBackground = VaultColors.TextPrimary,
    surface = VaultColors.Background,
    onSurface = VaultColors.TextPrimary,
    surfaceVariant = VaultColors.SurfaceHigh,
    onSurfaceVariant = VaultColors.TextSecondary,
    surfaceContainerLowest = VaultColors.Background,
    surfaceContainerLow = VaultColors.Surface,
    surfaceContainer = VaultColors.Surface,
    surfaceContainerHigh = VaultColors.SurfaceHigh,
    surfaceContainerHighest = VaultColors.SurfaceHigh,
    outline = VaultColors.Outline,
    outlineVariant = VaultColors.Outline,
    error = VaultColors.Error,
    onError = VaultColors.Background,
)

private val base = Typography()
private val display = FontFamily.Serif

private val typography = Typography(
    displaySmall = base.displaySmall.copy(fontFamily = display, fontWeight = FontWeight.Normal),
    headlineLarge = base.headlineLarge.copy(fontFamily = display),
    headlineMedium = base.headlineMedium.copy(fontFamily = display),
    headlineSmall = base.headlineSmall.copy(fontFamily = display),
    titleLarge = base.titleLarge.copy(fontFamily = display),
    labelSmall = TextStyle(fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun FragranceVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colorScheme, typography = typography, content = content)
}
