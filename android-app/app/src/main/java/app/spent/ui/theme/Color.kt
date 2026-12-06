package app.spent.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.compositeOver

/**
 * The "Porcelain" colours (docs/design/porcelain/tokens.json). [surface] is for what floats (menus, dialogs, the
 * bottom bar), [surface2] for cards and fields, [surface3] for the grey inset of tracks and tiles on a card.
 */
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
    val textMuted: Color,
    /** The raised choice in a segmented control or tab switcher. */
    val segmentOn: Color,
    /** Bottom sheets have their own ground, card and inset colours. */
    val sheet: Color,
    val sheetCard: Color,
    val sheetInset: Color,
    val heroInk: Color,
    val heroIncome: Color,
    val heroExpense: Color,
) {
    /** The same palette as it applies inside a bottom sheet. */
    fun onSheet() = copy(bg = sheet, surface = sheetCard, surface2 = sheetCard, surface3 = sheetInset)
}

/** Deep ink with a soft blue light in the top right corner. */
private class HeroBrush(private val ink: Color, private val glow: Color) : ShaderBrush() {
    override fun createShader(size: Size): Shader = RadialGradientShader(
        center = Offset(size.width, 0f),
        radius = maxOf(size.width, size.height, 1f) * 0.85f,
        colors = listOf(glow.compositeOver(ink), ink),
    )

    override fun equals(other: Any?) = other is HeroBrush && other.ink == ink && other.glow == glow
    override fun hashCode() = ink.hashCode() * 31 + glow.hashCode()
}

val LightSpentColors = SpentColors(
    bg = Color(0xFFF4F5F8),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFFFFFFF),
    surface3 = Color(0xFFECEEF3),
    border = Color(0x1210162F),
    borderStrong = Color(0x2610162F),
    divider = Color(0x0F10162F),
    overlay = Color(0x730F1220),
    textPrimary = Color(0xFF101320),
    textSecondary = Color(0xFF4B5064),
    textOnAccent = Color(0xFFFFFFFF),
    accent = Color(0xFF2654F0),
    accentHover = Color(0xFF1A3FD6),
    accentSubtle = Color(0x142654F0),
    accentBorder = Color(0x592654F0),
    income = Color(0xFF08754A),
    incomeSubtle = Color(0x1C12A36D),
    expense = Color(0xFFBE2C35),
    expenseSubtle = Color(0x17E5484D),
    warning = Color(0xFF96520A),
    warningSubtle = Color(0x1FE59213),
    info = Color(0xFF0B6A8A),
    infoSubtle = Color(0x1C0EA5B7),
    heroBrush = HeroBrush(Color(0xFF0F1220), Color(0x662654F0)),
    heroText = Color(0xFFFFFFFF),
    heroTextSecondary = Color(0xFFBCC1D6),
    isDark = false,
    textMuted = Color(0xFF5E6376),
    segmentOn = Color(0xFFFFFFFF),
    sheet = Color(0xFFF4F5F8),
    sheetCard = Color(0xFFFFFFFF),
    sheetInset = Color(0xFFECEEF3),
    heroInk = Color(0xFF0F1220),
    heroIncome = Color(0xFF6EE7B7),
    heroExpense = Color(0xFFFFB4A1),
)

val DarkSpentColors = SpentColors(
    bg = Color(0xFF000000),
    surface = Color(0xFF14151B),
    surface2 = Color(0xFF0F1015),
    surface3 = Color(0xFF181A21),
    border = Color(0x14FFFFFF),
    borderStrong = Color(0x2EFFFFFF),
    divider = Color(0x0FFFFFFF),
    overlay = Color(0xB8000000),
    textPrimary = Color(0xFFF3F4F8),
    textSecondary = Color(0xFFB4B8C7),
    textOnAccent = Color(0xFF06102E),
    accent = Color(0xFF8FA8FF),
    accentHover = Color(0xFFB0C1FF),
    accentSubtle = Color(0x218FA8FF),
    accentBorder = Color(0x598FA8FF),
    income = Color(0xFF5FDCA6),
    incomeSubtle = Color(0x215FDCA6),
    expense = Color(0xFFFF8A8F),
    expenseSubtle = Color(0x24FF6B70),
    warning = Color(0xFFF2BA6B),
    warningSubtle = Color(0x29E59213),
    info = Color(0xFF6FD3E6),
    infoSubtle = Color(0x290EA5B7),
    heroBrush = HeroBrush(Color(0xFF12162A), Color(0x663D63E6)),
    heroText = Color(0xFFFFFFFF),
    heroTextSecondary = Color(0xFFB9BFD8),
    isDark = true,
    textMuted = Color(0xFF969BAC),
    segmentOn = Color(0xFF2C2F3A),
    sheet = Color(0xFF14151B),
    sheetCard = Color(0xFF1F212A),
    sheetInset = Color(0xFF181A21),
    heroInk = Color(0xFF12162A),
    heroIncome = Color(0xFF6EE7B7),
    heroExpense = Color(0xFFFFB4A1),
)

val LocalSpentColors = staticCompositionLocalOf { LightSpentColors }

/** Category / goal / budget tints: a readable foreground and a soft background per hue, light and dark. */
data class Swatch(val fg: Color, val bg: Color)

private val LIGHT_SWATCHES = mapOf(
    "rose" to Swatch(Color(0xFFB4232C), Color(0xFFFCE9EA)),
    "orange" to Swatch(Color(0xFFA6470E), Color(0xFFFCEBDF)),
    "amber" to Swatch(Color(0xFF8A5A00), Color(0xFFFAF0D7)),
    "lime" to Swatch(Color(0xFF486A0C), Color(0xFFECF4DC)),
    "emerald" to Swatch(Color(0xFF08704A), Color(0xFFDEF3EA)),
    "teal" to Swatch(Color(0xFF0A6B66), Color(0xFFDCF2F1)),
    "cyan" to Swatch(Color(0xFF0B6784), Color(0xFFDDF1F8)),
    "blue" to Swatch(Color(0xFF1D4FD0), Color(0xFFE3EAFD)),
    "indigo" to Swatch(Color(0xFF4540C4), Color(0xFFE9E8FC)),
    "violet" to Swatch(Color(0xFF6B35C9), Color(0xFFEFE7FC)),
    "pink" to Swatch(Color(0xFFAD2468), Color(0xFFFBE6F0)),
    "slate" to Swatch(Color(0xFF4B5064), Color(0xFFECEEF3)),
)

private val DARK_SWATCHES = mapOf(
    "rose" to Swatch(Color(0xFFFF9BA0), Color(0xFF3A1A1E)),
    "orange" to Swatch(Color(0xFFFFAB78), Color(0xFF39210F)),
    "amber" to Swatch(Color(0xFFEFC164), Color(0xFF33270B)),
    "lime" to Swatch(Color(0xFFB4DC72), Color(0xFF222E0F)),
    "emerald" to Swatch(Color(0xFF6BDDAC), Color(0xFF0E2D21)),
    "teal" to Swatch(Color(0xFF66D9D2), Color(0xFF0C2C2B)),
    "cyan" to Swatch(Color(0xFF72D2EE), Color(0xFF0D2A35)),
    "blue" to Swatch(Color(0xFF9DB5FF), Color(0xFF17213F)),
    "indigo" to Swatch(Color(0xFFB3AFFF), Color(0xFF201F42)),
    "violet" to Swatch(Color(0xFFC7A6FF), Color(0xFF2A1C45)),
    "pink" to Swatch(Color(0xFFFF9CC8), Color(0xFF3A1729)),
    "slate" to Swatch(Color(0xFFB4B8C7), Color(0xFF22242D)),
)

fun swatchFor(name: String, dark: Boolean): Swatch = (if (dark) DARK_SWATCHES else LIGHT_SWATCHES)[name] ?: (if (dark) DARK_SWATCHES else LIGHT_SWATCHES).getValue("slate")
