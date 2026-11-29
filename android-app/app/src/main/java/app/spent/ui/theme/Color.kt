package app.spent.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** The website's "Mint" tokens, 1:1, so the app looks like the site in light and dark. */
@Immutable
data class SpentColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val border: Color,
    val borderStrong: Color,
    val divider: Color,
    val overlay: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textOnAccent: Color,
    val accent: Color,
    val accentHover: Color,
    val accentSubtle: Color,
    val accentBorder: Color,
    val income: Color,
    val incomeSubtle: Color,
    val expense: Color,
    val expenseSubtle: Color,
    val warning: Color,
    val warningSubtle: Color,
    val info: Color,
    val infoSubtle: Color,
    val heroBrush: Brush,
    val heroText: Color,
    val heroTextSecondary: Color,
    val isDark: Boolean,
    /** The website's text-muted: equal to secondary in light, a step dimmer in dark. */
    val textMuted: Color = textSecondary,
)

val LightSpentColors = SpentColors(
    bg = Color(0xFFF4FAF2),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFE8EEE9),
    surface3 = Color(0xFFD3E5D3),
    border = Color(0xFFE1EAE2),
    borderStrong = Color(0xFFC9D6CC),
    divider = Color(0xFFD5DED7),
    overlay = Color(0x7314231A),
    textPrimary = Color(0xFF14231A),
    textSecondary = Color(0xFF4A5D50),
    textOnAccent = Color(0xFFFFFFFF),
    accent = Color(0xFF1B6B33),
    accentHover = Color(0xFF14502A),
    accentSubtle = Color(0xFFD3E5D3),
    accentBorder = Color(0xFF9DB5A2),
    income = Color(0xFF1B6B33),
    incomeSubtle = Color(0xFFD3E5D3),
    expense = Color(0xFFB3261E),
    expenseSubtle = Color(0xFFFDE3DF),
    warning = Color(0xFF8A5A2B),
    warningSubtle = Color(0xFFF6E7D3),
    info = Color(0xFF1B4F7A),
    infoSubtle = Color(0xFFC4E4FF),
    heroBrush = Brush.linearGradient(listOf(Color(0xFF1B6B33), Color(0xFF1B6B33))),
    heroText = Color(0xFFFFFFFF),
    heroTextSecondary = Color(0xD1FFFFFF),
    isDark = false,
)

val DarkSpentColors = SpentColors(
    bg = Color(0xFF000000),
    surface = Color(0xFF0A0A0A),
    surface2 = Color(0xFF131313),
    surface3 = Color(0xFF1C1C1C),
    border = Color(0xFF1F1F1F),
    borderStrong = Color(0xFF2E2E2E),
    divider = Color(0xFF1A1A1A),
    overlay = Color(0xB8000000),
    textPrimary = Color(0xFFF4F4F4),
    textSecondary = Color(0xFFA4A4A4),
    textOnAccent = Color(0xFF06130A),
    accent = Color(0xFF6FDC8C),
    accentHover = Color(0xFF8EE6A6),
    accentSubtle = Color(0x216FDC8C),
    accentBorder = Color(0x526FDC8C),
    income = Color(0xFF6FDC8C),
    incomeSubtle = Color(0x2E6FDC8C),
    expense = Color(0xFFFF6B70),
    expenseSubtle = Color(0x2EE5484D),
    warning = Color(0xFFE0B27A),
    warningSubtle = Color(0x33B5730A),
    info = Color(0xFFCFE8FF),
    infoSubtle = Color(0x990F1D2B),
    heroBrush = Brush.linearGradient(listOf(Color(0xFF1D6B3A), Color(0xFF0F3D22))),
    heroText = Color(0xFFFFFFFF),
    heroTextSecondary = Color(0xC7FFFFFF),
    isDark = true,
    textMuted = Color(0xFF8A8A8A),
)

val LocalSpentColors = staticCompositionLocalOf { LightSpentColors }

/** Category / goal / budget tints: a readable foreground and a soft background per hue, light and dark. */
data class Swatch(val fg: Color, val bg: Color)

private val LIGHT_SWATCHES = mapOf(
    "rose" to Swatch(Color(0xFF8C1D18), Color(0xFFFDE3DF)),
    "orange" to Swatch(Color(0xFFA3511B), Color(0xFFFBE4D3)),
    "amber" to Swatch(Color(0xFF6B4310), Color(0xFFF6E7D3)),
    "lime" to Swatch(Color(0xFF4D6B1B), Color(0xFFE3F0D3)),
    "emerald" to Swatch(Color(0xFF14502A), Color(0xFFD3E5D3)),
    "teal" to Swatch(Color(0xFF0F5C52), Color(0xFFD3EDE8)),
    "cyan" to Swatch(Color(0xFF0F5C72), Color(0xFFD3E9F0)),
    "blue" to Swatch(Color(0xFF123049), Color(0xFFC4E4FF)),
    "indigo" to Swatch(Color(0xFF1B4F7A), Color(0xFFD6E3F2)),
    "violet" to Swatch(Color(0xFF4B2E8C), Color(0xFFE6DDF6)),
    "pink" to Swatch(Color(0xFF9B1D56), Color(0xFFF6D9E6)),
    "slate" to Swatch(Color(0xFF4A5D50), Color(0xFFE8EEE9)),
)

private val DARK_SWATCHES = mapOf(
    "rose" to Swatch(Color(0xFFFF9D95), Color(0x2EE5484D)),
    "orange" to Swatch(Color(0xFFF0A875), Color(0x38B0641F)),
    "amber" to Swatch(Color(0xFFE0B27A), Color(0x388A5A2B)),
    "lime" to Swatch(Color(0xFFB5DD7A), Color(0x335C8C2D)),
    "emerald" to Swatch(Color(0xFF6FDC8C), Color(0x2E6FDC8C)),
    "teal" to Swatch(Color(0xFF6FD9C7), Color(0x332D9687)),
    "cyan" to Swatch(Color(0xFF7FD4EA), Color(0x332D8296)),
    "blue" to Swatch(Color(0xFFCFE8FF), Color(0x9917324A)),
    "indigo" to Swatch(Color(0xFF9DC4EA), Color(0x4D1B4F7A)),
    "violet" to Swatch(Color(0xFFB39DDB), Color(0x386B4FB3)),
    "pink" to Swatch(Color(0xFFF08FB8), Color(0x389B1D56)),
    "slate" to Swatch(Color(0xFFA7BBAD), Color(0xFF274034)),
)

fun swatchFor(name: String, dark: Boolean): Swatch = (if (dark) DARK_SWATCHES else LIGHT_SWATCHES)[name] ?: (if (dark) DARK_SWATCHES else LIGHT_SWATCHES).getValue("slate")
