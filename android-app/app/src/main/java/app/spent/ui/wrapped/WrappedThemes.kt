package app.spent.ui.wrapped

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.theme.Inter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Wrapped looks different every year: ten designs that take turns, chosen from the year alone, so each December the
 * new one appears without anyone doing anything. 2026 is the first and 2036 comes back to it.
 * The previews are drawn by docs/design/wrapped/themes.js.
 */

internal enum class Motif { FIREWORKS, SUNSET, AURORA, LAMPS, OCEAN, NEON, BLOSSOM, FOREST, SNOW, GOLD }

internal enum class Lettering { STACK, PLAIN, ECHO, NEON, GRADIENT }

internal class WrappedTheme(
    val name: String,
    val motif: Motif,
    /** The opening screen, top to bottom. */
    val sky: List<Color>,
    /** The darker version behind the screens full of figures, so white words stay easy to read. */
    val deep: List<Color>,
    val accent: Color,
    val glow: Color,
    val lettering: Lettering,
    /** The two corners of the Home card and the share picture, over [deep]'s last colour. */
    val corner: Color,
    val base: Color,
    /** Dark words on the opening screen, for the one design with a light sky. */
    val ink: Color = Color.White,
) {
    val light: Boolean get() = ink != Color.White
}

private fun c(hex: Long) = Color(0xFF000000 or hex)

internal val WRAPPED_THEMES = listOf(
    WrappedTheme("Midnight Fireworks", Motif.FIREWORKS, listOf(c(0x0B0E1C), c(0x0B0E1C)), listOf(c(0x101736), c(0x080A14)), c(0x7C9BFF), c(0x2654F0), Lettering.STACK, c(0x6B35C9), c(0x0B0E1C)),
    WrappedTheme("Golden Sunset", Motif.SUNSET, listOf(c(0x4A1456), c(0xC2336B), c(0xFF8A4C), c(0xFFC46B)), listOf(c(0x4A1456), c(0x2A0A30)), c(0xFFF0B8), c(0xFF5D7A), Lettering.PLAIN, c(0xE0567A), c(0x3A0B2E)),
    WrappedTheme("Northern Lights", Motif.AURORA, listOf(c(0x020B1C), c(0x052A33), c(0x031A1C)), listOf(c(0x052A33), c(0x020D14)), c(0x6DFFC4), c(0x19C9FF), Lettering.ECHO, c(0x0F8F77), c(0x041A22)),
    WrappedTheme("Festival of Lamps", Motif.LAMPS, listOf(c(0x2B0716), c(0x5C0F26), c(0xA5401B)), listOf(c(0x4A0C20), c(0x1F050F)), c(0xFFD66B), c(0xFF9D00), Lettering.GRADIENT, c(0xC4511B), c(0x3D0A1B)),
    WrappedTheme("Deep Ocean", Motif.OCEAN, listOf(c(0x0FB5C9), c(0x0A6F9C), c(0x06345C), c(0x031D36)), listOf(c(0x07466E), c(0x02152A)), c(0xB6FBFF), c(0x03263F), Lettering.PLAIN, c(0x0E93B5), c(0x05294A)),
    WrappedTheme("Neon Arcade", Motif.NEON, listOf(c(0x08040F), c(0x1C0630), c(0x2A0A40), c(0x08040F)), listOf(c(0x1C0630), c(0x08040F)), c(0x2EF2FF), c(0xFF2FB9), Lettering.NEON, c(0x8A1486), c(0x0E0518)),
    WrappedTheme("Cherry Blossom", Motif.BLOSSOM, listOf(c(0xFFF1F6), c(0xFFD3E3), c(0xF7A8C4)), listOf(c(0x6E2447), c(0x2E0C1D)), c(0xB52A5E), c(0xFFFFFF), Lettering.PLAIN, c(0xD8568A), c(0x4A1630), ink = c(0x3D1426)),
    WrappedTheme("Firefly Forest", Motif.FOREST, listOf(c(0x04170F), c(0x15603B), c(0x0A3320)), listOf(c(0x0B3B25), c(0x03130C)), c(0xD8FF5C), c(0xA8E63D), Lettering.ECHO, c(0x2E8A4E), c(0x062416)),
    WrappedTheme("First Snow", Motif.SNOW, listOf(c(0x1F4A80), c(0x4C86C4), c(0x7FB0E0)), listOf(c(0x24508A), c(0x0D2444)), c(0xEAF6FF), c(0x16406F), Lettering.PLAIN, c(0x5C98D6), c(0x14335C)),
    WrappedTheme("Black & Gold", Motif.GOLD, listOf(c(0x070605), c(0x2A2009), c(0x070605)), listOf(c(0x1E1708), c(0x070605)), c(0xE8C36A), c(0xB8892C), Lettering.GRADIENT, c(0x7A5C17), c(0x0E0B05)),
)

internal fun themeFor(year: Int): WrappedTheme = WRAPPED_THEMES[Math.floorMod(year - 2026, WRAPPED_THEMES.size)]

/** The Home card for a year: its base, top-right and bottom-left colours. */
fun cardColours(year: Int): Triple<Color, Color, Color> {
    val theme = themeFor(year)
    return if (theme.isFirst) Triple(c(0x0B0E1C), c(0x6B35C9), c(0x2654F0)) else Triple(theme.base, theme.corner, theme.deep.first())
}

/** The first design has its own hand-made screens; the other nine are painted from their colours. */
internal val WrappedTheme.isFirst: Boolean get() = motif == Motif.FIREWORKS

/** A design's colours behind one screen. */
internal fun DrawScope.themeBackground(theme: WrappedTheme, scene: Scene) {
    // the light sky belongs to the opening only: the later screens are written in white
    val bright = scene == Scene.INTRO || (!theme.light && (scene == Scene.NEW_YEAR || scene == Scene.SHORT))
    drawRect(Brush.verticalGradient(if (bright) theme.sky else theme.deep))
    if (!bright) glow(theme.corner.copy(alpha = 0.5f), 0.85f, 0.1f, 0.8f, 0.36f)
}

/* ---------- the moving decorations, drawn on the 390 x 844 page ---------- */

private class Mote(val x: Float, val y: Float, val size: Float, val speed: Float, val phase: Float)

private fun scatter(seed: Long, n: Int): List<Mote> {
    val r = Seeded(seed)
    return List(n) { Mote(r.next(), r.next(), r.next(), r.next(), r.next()) }
}

@Composable
internal fun ThemeArt(theme: WrappedTheme, clock: Clock, strength: Float) {
    if (theme.isFirst) return
    val bits = remember(theme.motif) { scatter(101L + theme.motif.ordinal * 37L, 70) }
    Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = strength }) {
        val t = clock()
        when (theme.motif) {
            Motif.FIREWORKS -> Unit
            Motif.SUNSET -> sunset(t)
            Motif.AURORA -> aurora(t, bits)
            Motif.LAMPS -> lamps(t)
            Motif.OCEAN -> ocean(t, bits)
            Motif.NEON -> neon(t, bits)
            Motif.BLOSSOM -> blossom(t, bits)
            Motif.FOREST -> forest(t, bits)
            Motif.SNOW -> snow(t, bits)
            Motif.GOLD -> gold(t, bits)
        }
    }
}

private fun DrawScope.u(v: Float) = v.dp.toPx()

private fun DrawScope.at(x: Float, y: Float) = Offset(u(x), u(y))

private fun wave(t: Float, seconds: Float, phase: Float = 0f) = sin((t / seconds + phase) * 2f * PI.toFloat())

private fun DrawScope.sunset(t: Float) {
    val rise = EASE_OUT.transform(at(t, 0f, 2.2f))
    val centre = at(195f, 330f + (1f - rise) * 220f)
    val r = u(140f)
    drawCircle(Brush.verticalGradient(listOf(c(0xFFF0A8), c(0xFF5D7A)), centre.y - r, centre.y + r), r, centre)
    // the stripes of an evening sun
    for (i in 0..5) drawRect(c(0xB8386C), Offset(centre.x - r, centre.y + r * (0.2f + i * 0.14f)), Size(r * 2, u(3f + i * 2f)), alpha = 0.85f)
    listOf(62f to 118f, 100f to 86f, 312f to 150f, 281f to 108f).forEachIndexed { i, (x, y) ->
        val dy = wave(t, 3f, i * 0.25f) * 6f
        val bird = Path().apply {
            moveTo(u(x - 14f), u(y + dy)); quadraticTo(u(x - 7f), u(y - 9f + dy), u(x), u(y + dy)); quadraticTo(u(x + 7f), u(y - 9f + dy), u(x + 14f), u(y + dy))
        }
        drawPath(bird, c(0x3A0B2E), style = Stroke(u(3f), cap = StrokeCap.Round))
    }
    drawPath(
        Path().apply { moveTo(0f, u(806f)); quadraticTo(u(117f), u(752f), u(234f), u(806f)); quadraticTo(u(320f), u(850f), u(390f), u(792f)); lineTo(u(390f), u(900f)); lineTo(0f, u(900f)); close() },
        c(0x3A0B2E),
    )
}

private fun DrawScope.aurora(t: Float, bits: List<Mote>) {
    bits.forEach { drawCircle(Color.White, u(0.5f + it.size * 1.3f), at(it.x * 390f, it.y * 560f), alpha = 0.35f + 0.35f * wave(t, 2f + it.speed * 2f, it.phase)) }
    listOf(Triple(c(0x3DFFB0), 205f, 62f), Triple(c(0x19C9FF), 300f, 46f), Triple(c(0xA06BFF), 140f, 36f)).forEachIndexed { i, (colour, y, thick) ->
        val a = wave(t, 7f, i * 0.31f) * 34f
        val ribbon = Path().apply { moveTo(u(-50f), u(y + 70f)); cubicTo(u(110f), u(y - 120f + a), u(215f), u(y + 170f - a), u(440f), u(y - 50f + a)) }
        // wider, fainter strokes underneath make the soft edge
        listOf(2.2f to 0.12f, 1.5f to 0.2f, 0.9f to 0.34f, 0.4f to 0.45f).forEach { (w, alpha) -> drawPath(ribbon, colour, alpha = alpha, style = Stroke(u(thick * w), cap = StrokeCap.Round)) }
    }
    drawPath(
        Path().apply { moveTo(0f, u(900f)); lineTo(0f, u(726f)); lineTo(u(78f), u(625f)); lineTo(u(140f), u(718f)); lineTo(u(226f), u(590f)); lineTo(u(312f), u(726f)); lineTo(u(390f), u(658f)); lineTo(u(390f), u(900f)); close() },
        c(0x031A1C),
    )
}

private fun DrawScope.lamps(t: Float) {
    for (row in 0..2) {
        val y = 58f + row * 46f
        drawPath(Path().apply { moveTo(0f, u(y)); quadraticTo(u(195f), u(y + 46f), u(390f), u(y)) }, c(0xFFCF6A), alpha = 0.35f, style = Stroke(u(1.5f)))
        for (i in 0 until 11) {
            val p = (i + 0.5f + row * 0.2f) / 11f
            val centre = at(p * 390f, y + 92f * p * (1f - p) + 6f)
            val lit = 0.7f + 0.3f * wave(t, 1.6f, (i * 0.17f + row * 0.4f) % 1f)
            drawCircle(c(0xFFB020), u(11f), centre, alpha = 0.22f * lit)
            drawCircle(c(0xFFD66B), u(4f), centre, alpha = lit)
        }
    }
    listOf(36f to 826f, 112f to 840f, 278f to 840f, 354f to 826f).forEachIndexed { i, (x, y) ->
        val flicker = 1f + 0.12f * wave(t, 0.5f, i * 0.3f)
        drawOval(c(0xFFB020), at(x - 26f, y - 64f), Size(u(52f), u(82f)), alpha = 0.2f * flicker)
        drawPath(Path().apply { moveTo(u(x), u(y - 14f - 30f * flicker)); quadraticTo(u(x + 14f), u(y - 24f), u(x), u(y - 14f)); quadraticTo(u(x - 14f), u(y - 24f), u(x), u(y - 14f - 30f * flicker)); close() }, c(0xFFD66B))
        drawPath(Path().apply { moveTo(u(x - 30f), u(y - 10f)); quadraticTo(u(x), u(y + 30f), u(x + 30f), u(y - 10f)); close() }, c(0xE0662A))
    }
}

private fun DrawScope.ocean(t: Float, bits: List<Mote>) {
    bits.take(26).forEach {
        val r = 5f + it.size * 22f
        val y = 860f - ((it.y * 900f + t * (22f + it.speed * 40f)) % 900f)
        val x = it.x * 390f + wave(t, 3f, it.phase) * 8f
        drawCircle(c(0x7FF3FF), u(r), at(x, y), alpha = 0.09f)
        drawCircle(c(0x9FF6FF), u(r), at(x, y), alpha = 0.55f, style = Stroke(u(1.5f)))
        drawCircle(Color.White, u(r * 0.16f), at(x - r * 0.35f, y - r * 0.35f), alpha = 0.8f)
    }
    listOf(c(0x0B6C93) to 692f, c(0x084F74) to 743f, c(0x063654) to 793f).forEachIndexed { i, (colour, y) ->
        val shift = wave(t, 5f, i * 0.33f) * 30f
        val sea = Path().apply {
            moveTo(u(-120f + shift), u(y))
            var x = -120f + shift
            var up = true
            while (x < 460f) {
                quadraticTo(u(x + 49f), u(if (up) y - 28f else y + 28f), u(x + 98f), u(y))
                x += 98f
                up = !up
            }
            lineTo(u(x), u(900f)); lineTo(u(-160f), u(900f)); close()
        }
        drawPath(sea, colour, alpha = 0.92f)
    }
}

private fun DrawScope.neon(t: Float, bits: List<Mote>) {
    val top = 574f
    bits.take(40).forEach { drawCircle(c(0x7DF9FF), u(0.5f + it.size * 1.2f), at(it.x * 390f, it.y * top), alpha = 0.4f + 0.4f * wave(t, 1.5f + it.speed, it.phase)) }
    val pink = c(0xFF2FB9)
    for (i in 0 until 9) {
        val p = ((i + (t * 0.8f) % 1f) / 9f)
        val y = top + 270f * p * p
        drawLine(pink, at(0f, y), at(390f, y), u(1.5f), alpha = 0.8f)
    }
    for (i in 0 until 15) drawLine(pink, at(195f + (i - 7) * 27f, top), at(195f + (i - 7) * 117f, 844f), u(1.5f), alpha = 0.8f)
    val bob = wave(t, 4f) * 12f
    drawCircle(c(0x2EF2FF), u(34f), at(62f, 152f + bob), style = Stroke(u(4f)))
    drawPath(Path().apply { moveTo(u(320f), u(84f - bob)); lineTo(u(354f), u(142f - bob)); lineTo(u(286f), u(142f - bob)); close() }, c(0xFFF23D), style = Stroke(u(4f)))
    rotate(18f + t * 20f, at(320f, 495f)) { drawRect(pink, at(297f, 472f + bob), Size(u(46f), u(46f)), style = Stroke(u(4f))) }
}

private fun DrawScope.blossom(t: Float, bits: List<Mote>) {
    val branch = c(0x5A2238)
    drawPath(Path().apply { moveTo(u(390f), u(42f)); cubicTo(u(281f), u(84f), u(242f), u(168f), u(133f), u(143f)) }, branch, style = Stroke(u(7f), cap = StrokeCap.Round))
    drawPath(Path().apply { moveTo(u(281f), u(101f)); cubicTo(u(265f), u(168f), u(296f), u(194f), u(320f), u(228f)) }, branch, style = Stroke(u(7f), cap = StrokeCap.Round))
    listOf(Triple(133f, 143f, 24f), Triple(195f, 127f, 18f), Triple(257f, 127f, 28f), Triple(320f, 228f, 22f), Triple(351f, 59f, 26f)).forEachIndexed { i, (x, y, r) ->
        val grown = r * EASE_POP.transform(at(t, 0.3f + i * 0.18f, 0.9f))
        for (k in 0 until 5) rotate(k * 72f + wave(t, 6f, i * 0.2f) * 8f, at(x, y)) {
            drawOval(c(0xFF8FBB), at(x - grown * 0.42f, y - grown * 1.24f), Size(u(grown * 0.84f), u(grown * 1.24f)))
        }
        drawCircle(c(0xFFD66B), u(grown * 0.24f), at(x, y))
    }
    bits.take(34).forEach {
        val r = 4f + it.size * 8f
        val y = (it.y * 880f + t * (24f + it.speed * 34f)) % 880f
        val x = it.x * 390f + wave(t, 3.5f, it.phase) * 24f
        rotate(it.phase * 360f + t * 60f, at(x, y)) { drawOval(c(0xFF9CC2), at(x - r * 0.6f, y - r), Size(u(r * 1.2f), u(r * 2f)), alpha = 0.4f + it.size * 0.5f) }
    }
}

private fun DrawScope.forest(t: Float, bits: List<Mote>) {
    bits.take(40).forEach {
        val centre = at(it.x * 390f + wave(t, 5f + it.speed * 3f, it.phase) * 18f, it.y * 620f + wave(t, 4f + it.size * 3f, it.phase * 2f) * 14f)
        val lit = 0.55f + 0.45f * wave(t, 1.4f + it.speed, it.phase)
        val r = 1f + it.size * 2.6f
        drawCircle(c(0xD8FF5C), u(r * 4f), centre, alpha = 0.14f * lit)
        drawCircle(c(0xEAFF8A), u(r), centre, alpha = lit)
    }
    listOf(Triple(c(0x0F5A37), 625f, 7), Triple(c(0x0A4229), 692f, 6), Triple(c(0x052B1B), 760f, 8)).forEachIndexed { row, (colour, y, n) ->
        val r = Seeded(9L + row)
        for (i in 0 until n) {
            val x = ((i + r.next() * 0.5f) / n) * 429f
            val tall = 844f - y + 30f + r.next() * 60f
            val half = 26f + r.next() * 16f
            drawPath(Path().apply { moveTo(u(x), u(860f - tall)); lineTo(u(x + half), u(870f)); lineTo(u(x - half), u(870f)); close() }, colour)
        }
    }
}

private fun DrawScope.snow(t: Float, bits: List<Mote>) {
    drawCircle(Color.White, u(40f), at(304f, 118f), alpha = 0.92f)
    bits.forEachIndexed { i, it ->
        val y = (it.y * 860f + t * (18f + it.speed * 36f)) % 860f
        val x = it.x * 390f + wave(t, 4f, it.phase) * 14f
        if (i < 8) {
            val r = 9f + it.size * 12f
            rotate(t * 24f + it.phase * 60f, at(x, y)) {
                for (k in 0 until 3) rotate(k * 60f, at(x, y)) { drawLine(Color.White, at(x - r, y), at(x + r, y), u(2f), StrokeCap.Round, alpha = 0.85f) }
            }
        } else {
            drawCircle(Color.White, u(1.5f + it.size * 3f), at(x, y), alpha = 0.4f + it.speed * 0.6f)
        }
    }
    drawPath(Path().apply { moveTo(0f, u(808f)); quadraticTo(u(110f), u(760f), u(226f), u(814f)); quadraticTo(u(310f), u(848f), u(390f), u(792f)); lineTo(u(390f), u(900f)); lineTo(0f, u(900f)); close() }, c(0xDFF0FF), alpha = 0.55f)
    drawPath(Path().apply { moveTo(0f, u(834f)); quadraticTo(u(156f), u(800f), u(390f), u(838f)); lineTo(u(390f), u(900f)); lineTo(0f, u(900f)); close() }, Color.White, alpha = 0.8f)
}

private fun DrawScope.gold(t: Float, bits: List<Mote>) {
    val ring = c(0xE8C36A)
    val centre = at(195f, 338f)
    for (i in 0 until 9) {
        val grow = EASE_OUT.transform(at(t, i * 0.09f, 1.4f))
        drawCircle(ring, u((70f + i * 34f) * grow + wave(t, 5f, i * 0.11f) * 4f), centre, alpha = (0.75f - i * 0.07f) * grow, style = Stroke(u(if (i % 3 == 0) 2f else 0.8f)))
    }
    bits.take(60).forEach {
        val x = it.x * 390f
        val y = it.y * 844f
        val r = (2f + it.size * 7f) * (0.65f + 0.35f * wave(t, 1.2f + it.speed * 2f, it.phase))
        val star = Path().apply {
            moveTo(u(x), u(y - r)); quadraticTo(u(x), u(y), u(x + r), u(y)); quadraticTo(u(x), u(y), u(x), u(y + r)); quadraticTo(u(x), u(y), u(x - r), u(y)); quadraticTo(u(x), u(y), u(x), u(y - r)); close()
        }
        drawPath(star, c(0xFFE29A), alpha = 0.3f + it.speed * 0.7f)
    }
}

/* ---------- the year, lettered the design's own way ---------- */

@Composable
internal fun ThemeYear(theme: WrappedTheme, year: Int, clock: Clock) {
    val measurer = rememberTextMeasurer()
    val base = TextStyle(fontFamily = Inter, fontWeight = HEAVY, fontSize = 150.sp, letterSpacing = (-9).sp)
    val text = "$year"
    val solid = remember(theme.name, year) {
        val style = when (theme.lettering) {
            Lettering.GRADIENT -> base.copy(
                brush = Brush.verticalGradient(
                    if (theme.motif == Motif.GOLD) listOf(c(0xFFF6D0), c(0xE8C36A), c(0x9A7424), c(0xFFE9A8)) else listOf(c(0xFFF3C4), c(0xFFB020)),
                ),
            )
            Lettering.NEON -> base.copy(color = Color.White, shadow = Shadow(theme.glow, blurRadius = 60f))
            else -> base.copy(color = if (theme.light) theme.ink else Color.White, shadow = if (theme.light) null else Shadow(theme.glow.copy(alpha = 0.75f), Offset(0f, 18f), 54f))
        }
        measurer.measure(text, style, softWrap = false)
    }
    val echo = remember(theme.name, year) { measurer.measure(text, base.copy(color = theme.accent.copy(alpha = 0.7f)), softWrap = false) }
    Canvas(Modifier.fillMaxSize()) {
        val z = EASE_OUT.transform(at(clock(), 0.2f, 1.2f))
        val scale = 1.8f - 0.8f * z
        val top = u(if (theme.lettering == Lettering.ECHO) 215f else 262f)
        val x = (size.width - solid.size.width * scale) / 2f
        val y = top + solid.size.height * (1f - scale) / 2f
        if (theme.lettering == Lettering.ECHO) {
            drawText(echo, topLeft = Offset((size.width - echo.size.width) / 2f, top + u(128f) + (1f - z) * u(60f)), alpha = z.coerceIn(0f, 1f), drawStyle = Stroke(u(2f)))
        }
        drawContext.canvas.save()
        drawContext.transform.translate(x, y)
        drawContext.transform.scale(scale, scale, Offset.Zero)
        if (theme.lettering == Lettering.NEON) drawContext.transform.transform(androidx.compose.ui.graphics.Matrix().apply { values[4] = -0.14f; values[12] = u(14f) })
        drawText(solid, alpha = z.coerceIn(0f, 1f), drawStyle = androidx.compose.ui.graphics.drawscope.Fill)
        drawContext.canvas.restore()
    }
}
