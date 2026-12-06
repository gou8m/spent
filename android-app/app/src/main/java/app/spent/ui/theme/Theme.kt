package app.spent.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.spent.R

val Inter = FontFamily(
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_600, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold),
    Font(R.font.inter_800, FontWeight.ExtraBold),
)

private fun style(size: Int, weight: FontWeight, spacing: Double = 0.0, line: Int = size + 6) =
    TextStyle(fontFamily = Inter, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

val SpentTypography = Typography(
    displayLarge = style(44, FontWeight.ExtraBold, -1.6, 50),
    displayMedium = style(34, FontWeight.Bold, -1.1, 40),
    headlineLarge = style(28, FontWeight.Bold, -0.8, 34),
    headlineMedium = style(26, FontWeight.Bold, -0.6, 32),
    headlineSmall = style(22, FontWeight.Bold, -0.4, 28),
    titleLarge = style(19, FontWeight.Bold, -0.3, 26),
    titleMedium = style(16, FontWeight.SemiBold, 0.0, 22),
    titleSmall = style(14, FontWeight.Bold, 0.0, 20),
    bodyLarge = style(16, FontWeight.Normal, 0.0, 24),
    bodyMedium = style(14, FontWeight.Normal, 0.0, 20),
    bodySmall = style(12, FontWeight.Normal, 0.0, 16),
    labelLarge = style(15, FontWeight.SemiBold, 0.0, 20),
    labelMedium = style(13, FontWeight.SemiBold, 0.0, 18),
    labelSmall = style(11, FontWeight.SemiBold, 0.0, 14),
)

private val SpentShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SpentTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkSpentColors else LightSpentColors
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent, onPrimary = colors.textOnAccent, background = colors.bg, onBackground = colors.textPrimary,
            surface = colors.surface, onSurface = colors.textPrimary, surfaceVariant = colors.surface2, onSurfaceVariant = colors.textSecondary,
            outline = colors.borderStrong, error = colors.expense,
        )
    } else {
        lightColorScheme(
            primary = colors.accent, onPrimary = colors.textOnAccent, background = colors.bg, onBackground = colors.textPrimary,
            surface = colors.surface, onSurface = colors.textPrimary, surfaceVariant = colors.surface2, onSurfaceVariant = colors.textSecondary,
            outline = colors.borderStrong, error = colors.expense,
        )
    }
    CompositionLocalProvider(LocalSpentColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = SpentTypography, shapes = SpentShapes) {
            // Figures line up in columns, and lines are set tighter than the roomier Material default.
            androidx.compose.material3.ProvideTextStyle(TextStyle(fontFamily = Inter, lineHeight = 1.4.em, letterSpacing = 0.sp, fontFeatureSettings = "tnum"), content)
        }
    }
}

/** Shorthand: `Spent.colors.accent`. */
object Spent {
    val colors: SpentColors
        @Composable get() = LocalSpentColors.current
}
