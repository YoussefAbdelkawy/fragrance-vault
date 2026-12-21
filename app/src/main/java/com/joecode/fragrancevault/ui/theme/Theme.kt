package com.joecode.fragrancevault.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.joecode.fragrancevault.R

/*
 * Design tokens. The rules behind every value are in docs/DESIGN.md: change
 * the rule there first, then the value here. Screens use these tokens and
 * never raw colours, font sizes or off-grid dp values.
 */
object VaultColors {
    val Gold = Color(0xFFC9A96E)
    val GoldContainer = Color(0xFF3A3122)
    val OnGoldContainer = Color(0xFFEAD9B5)
    val Background = Color(0xFF111111)
    val Surface = Color(0xFF1A1A1A)
    val SurfaceHigh = Color(0xFF242424)
    val SurfaceHighest = Color(0xFF2E2E2E)
    val Outline = Color(0xFF7A766F)
    val Divider = Color(0xFF2A2A2A)
    val TextPrimary = Color(0xFFF2EEE7)
    val TextSecondary = Color(0xFF9A958C)
    val Error = Color(0xFFE57373)
    val Success = Color(0xFF81C784)
    val Warning = Color(0xFFFFC107)
    val ShelfWood = Color(0xFF6B3F1A)
    val ShelfShadow = Color(0xFF3D2810)
}

/** 4dp spacing scale. See "Spacing and layout" in docs/DESIGN.md. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** Horizontal margin of every screen. */
    val screen = lg
}

/** Motion durations and easing. See "Motion" in docs/DESIGN.md. */
object Motion {
    const val SHORT = 150
    const val MEDIUM = 250
    const val LONG = 400
    val Emphasized = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val StandardAccelerate = CubicBezierEasing(0.3f, 0f, 1f, 1f)
}

private val colorScheme = darkColorScheme(
    primary = VaultColors.Gold,
    onPrimary = VaultColors.Background,
    primaryContainer = VaultColors.GoldContainer,
    onPrimaryContainer = VaultColors.OnGoldContainer,
    secondary = VaultColors.Gold,
    onSecondary = VaultColors.Background,
    secondaryContainer = VaultColors.GoldContainer,
    onSecondaryContainer = VaultColors.OnGoldContainer,
    tertiary = VaultColors.OnGoldContainer,
    onTertiary = VaultColors.Background,
    background = VaultColors.Background,
    onBackground = VaultColors.TextPrimary,
    surface = VaultColors.Background,
    onSurface = VaultColors.TextPrimary,
    surfaceVariant = VaultColors.SurfaceHigh,
    onSurfaceVariant = VaultColors.TextSecondary,
    surfaceTint = Color.Transparent,
    surfaceBright = VaultColors.SurfaceHighest,
    surfaceDim = VaultColors.Background,
    surfaceContainerLowest = VaultColors.Background,
    surfaceContainerLow = VaultColors.Surface,
    surfaceContainer = VaultColors.Surface,
    surfaceContainerHigh = VaultColors.SurfaceHigh,
    surfaceContainerHighest = VaultColors.SurfaceHighest,
    inverseSurface = VaultColors.TextPrimary,
    inverseOnSurface = VaultColors.Background,
    inversePrimary = VaultColors.GoldContainer,
    outline = VaultColors.Outline,
    outlineVariant = VaultColors.Divider,
    error = VaultColors.Error,
    onError = VaultColors.Background,
    scrim = Color.Black,
)

/*
 * Playfair Display ships as one variable font. API 26 and up pick each weight
 * from the wght axis; older devices fall back to the regular instance.
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun playfair(weight: FontWeight) = Font(
    R.font.playfair_display,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

val DisplayFamily = FontFamily(
    playfair(FontWeight.Normal),
    playfair(FontWeight.Medium),
    playfair(FontWeight.SemiBold),
    playfair(FontWeight.Bold),
)

private val base = Typography()

// Playfair defaults to old-style figures, where 0 looks like o. Prices and counts need lining figures.
private const val LINING = "lnum"

private val typography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = DisplayFamily, fontFeatureSettings = LINING),
    displayMedium = base.displayMedium.copy(fontFamily = DisplayFamily, fontFeatureSettings = LINING),
    displaySmall = base.displaySmall.copy(fontFamily = DisplayFamily, fontFeatureSettings = LINING, fontWeight = FontWeight.Medium),
    headlineLarge = base.headlineLarge.copy(fontFamily = DisplayFamily, fontFeatureSettings = LINING, fontWeight = FontWeight.Medium),
    headlineMedium = base.headlineMedium.copy(fontFamily = DisplayFamily, fontFeatureSettings = LINING, fontWeight = FontWeight.Medium),
    headlineSmall = base.headlineSmall.copy(fontFamily = DisplayFamily, fontFeatureSettings = LINING, fontWeight = FontWeight.Medium),
    titleLarge = base.titleLarge.copy(fontFamily = DisplayFamily, fontFeatureSettings = LINING, fontWeight = FontWeight.Medium),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Medium),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.Medium),
    bodyLarge = base.bodyLarge,
    bodyMedium = base.bodyMedium,
    bodySmall = base.bodySmall,
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Medium),
    labelMedium = base.labelMedium.copy(fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Medium),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FragranceVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colorScheme, typography = typography, shapes = shapes, content = content)
}
