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

val PlusJakarta = FontFamily(
    Font(R.font.plus_jakarta_sans_400, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_500, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_600, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_700, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_800, FontWeight.ExtraBold),
)

private fun style(size: Int, weight: FontWeight, spacing: Double = 0.0, line: Int = size + 6) =
    TextStyle(fontFamily = PlusJakarta, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

val SpentTypography = Typography(
    displayLarge = style(44, FontWeight.ExtraBold, -1.5, 48),
    displayMedium = style(34, FontWeight.ExtraBold, -1.0, 40),
    headlineLarge = style(28, FontWeight.ExtraBold, -0.5, 34),
    headlineMedium = style(26, FontWeight.ExtraBold, -0.5, 32),
    headlineSmall = style(22, FontWeight.ExtraBold, -0.3, 28),
    titleLarge = style(20, FontWeight.ExtraBold, -0.3, 26),
    titleMedium = style(16, FontWeight.Bold, 0.0, 22),
    titleSmall = style(14, FontWeight.Bold, 0.0, 20),
    bodyLarge = style(16, FontWeight.Normal, 0.0, 24),
    bodyMedium = style(14, FontWeight.Normal, 0.0, 20),
    bodySmall = style(12, FontWeight.Normal, 0.0, 16),
    labelLarge = style(15, FontWeight.Bold, 0.0, 20),
    labelMedium = style(13, FontWeight.Bold, 0.0, 18),
    labelSmall = style(11, FontWeight.Bold, 0.2, 14),
)

private val SpentShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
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
            // The website sets line height at 1.5 times the text size; without this every line would use the roomier Material default.
            androidx.compose.material3.ProvideTextStyle(TextStyle(fontFamily = PlusJakarta, lineHeight = 1.5.em, letterSpacing = 0.sp), content)
        }
    }
}

/** Shorthand: `Spent.colors.accent`. */
object Spent {
    val colors: SpentColors
        @Composable get() = LocalSpentColors.current
}
