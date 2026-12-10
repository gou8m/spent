package app.spent.ui.wrapped

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.data.WrappedStory
import app.spent.data.formatMoney
import app.spent.ui.components.LucideIcon
import app.spent.ui.theme.Inter
import androidx.compose.material3.Text
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
private val GOAL_COLOURS = listOf(Color(0xFF6EE7B7), Color(0xFF8FA8FF), Color(0xFFFFD66B))

private fun money(minor: Long, currency: String) = formatMoney(minor, currency, 0)
private fun plural(n: Int, word: String) = "$n $word${if (n == 1) "" else "s"}"
private fun entries(n: Int) = if (n == 1) "entry" else "entries"

/** Each screen's colours, painted over the whole display. */
internal fun DrawScope.sceneBackground(scene: Scene) {
    fun solid(colour: Long) = drawRect(Color(colour))
    fun fall(vararg stops: Pair<Float, Long>) = drawRect(Brush.verticalGradient(*stops.map { it.first to Color(it.second) }.toTypedArray()))
    when (scene) {
        Scene.INTRO -> { solid(0xFF0B0E1C); glow(Color(0xFF2D4FD6), 0.8f, 0.08f, 1.0f, 0.48f); glow(Color(0xFF6B35C9), 0.1f, 0.95f, 0.8f, 0.38f) }
        Scene.STREAK -> fall(0f to 0xFF04342B, 0.55f to 0xFF071A1C, 1f to 0xFF060A12)
        Scene.TOTAL -> { solid(0xFF0A0F2C); glow(Color(0xFF2654F0), 0.5f, 1.08f, 0.9f, 0.52f) }
        Scene.CATEGORIES -> fall(0f to 0xFF2A0F4A, 0.6f to 0xFF12081F, 1f to 0xFF07050D)
        Scene.PLACE -> fall(0f to 0xFFFF7A45, 0.48f to 0xFFE0413F, 1f to 0xFF7A1740)
        Scene.MONTH -> { solid(0xFF150D05); glow(Color(0xFFA85B00), 0.5f, 0f, 0.8f, 0.42f) }
        Scene.QUIET -> fall(0f to 0xFF050A24, 0.6f to 0xFF101A47, 1f to 0xFF24306E)
        Scene.GOALS -> { solid(0xFF04140F); glow(Color(0xFF0F6B52), 0.5f, 0.3f, 0.75f, 0.36f) }
        Scene.PERSONA -> solid(0xFF0B0716)
        Scene.NEW_YEAR -> { solid(0xFF060818); glow(Color(0xFF2654F0), 0.5f, 1f, 0.8f, 0.42f); glow(Color(0xFF4A24A8), 0.15f, 0.12f, 0.65f, 0.3f) }
        Scene.SHARE -> fall(0f to 0xFF101736, 1f to 0xFF080A14)
        Scene.SHORT -> { solid(0xFF0B0E1C); glow(Color(0xFF5B2FB8), 0.8f, 0.08f, 0.75f, 0.36f); glow(Color(0xFF2654F0), 0.1f, 1f, 0.85f, 0.44f) }
    }
}

@Composable
internal fun SceneContent(scene: Scene, story: WrappedStory, clock: Clock, onReplay: () -> Unit) {
    when (scene) {
        Scene.INTRO -> Intro(story, clock)
        Scene.STREAK -> Streak(story, clock)
        Scene.TOTAL -> Total(story, clock)
        Scene.CATEGORIES -> Categories(story, clock)
        Scene.PLACE -> Place(story, clock)
        Scene.MONTH -> BigMonth(story, clock)
        Scene.QUIET -> Quiet(story, clock)
        Scene.GOALS -> Goals(story, clock)
        Scene.PERSONA -> Persona(story, clock)
        Scene.NEW_YEAR -> NewYear(story, clock)
        Scene.SHARE -> ShareScreen(story, clock, onReplay)
        Scene.SHORT -> NotEnough(story, clock)
    }
}

/** The page every screen is written on. */
@Composable
internal fun Sheet(centred: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(start = 28.dp, end = 28.dp, top = 92.dp, bottom = 54.dp),
        horizontalAlignment = if (centred) Alignment.CenterHorizontally else Alignment.Start,
        content = content,
    )
}

/* ---------- 1. opening ---------- */
@Composable
private fun Intro(s: WrappedStory, clock: Clock) {
    val theme = themeFor(s.year)
    Box(Modifier.fillMaxSize()) {
        if (theme.isFirst) YearStack(s.year, clock) else ThemeYear(theme, s.year, clock)
        Sheet(centred = true) {
            Spacer(Modifier.weight(1f))
            // the dot drops in and then breathes
            Canvas(
                Modifier.size(26.dp).graphicsLayer {
                    val p = EASE_POP.transform(at(clock(), 0.9f, 1.2f))
                    translationY = (1f - p) * -480.dp.toPx()
                },
            ) {
                val beat = (1f - cos(max(0f, clock() - 2.2f) * PI.toFloat())) / 2f
                val reach = size.width * (1.7f + 0.8f * beat)
                drawCircle(Brush.radialGradient(listOf(theme.accent.copy(alpha = 0.67f), theme.accent.copy(alpha = 0f)), center, reach), reach)
                drawCircle(theme.accent)
            }
            Words("${s.firstName}, your year\nis wrapped.", 40, modifier = Modifier.padding(top = 26.dp).up(clock, 1.4f), color = theme.ink, spacing = -1.6f, line = 1.06f, align = TextAlign.Center)
            Words("A year of money, written down by you.", 16, REGULAR, Modifier.padding(top = 14.dp).up(clock, 1.65f), color = theme.ink.copy(alpha = 0.85f), align = TextAlign.Center)
            Words("Tap to begin", 13, REGULAR, Modifier.padding(top = 24.dp).fadeIn(clock, 2.6f, 0.75f), color = theme.ink)
        }
    }
}

@Composable
private fun YearStack(year: Int, clock: Clock) {
    val measurer = rememberTextMeasurer()
    val base = TextStyle(fontFamily = Inter, fontWeight = HEAVY, fontSize = 150.sp, letterSpacing = (-9).sp)
    val solid = remember(year) { measurer.measure("$year", base.copy(color = Color.White), softWrap = false) }
    val long = remember(year) { measurer.measure("$year$year", base.copy(color = Color.White.copy(alpha = 0.25f)), softWrap = false) }
    Canvas(Modifier.fillMaxSize()) {
        val t = clock()
        val line = 123.dp.toPx()
        val top = 130.dp.toPx()
        val slide = 1f - EASE_OUT.transform(at(t, 0f, 1.4f))
        val sway = sin(max(0f, t - 1.4f) * 0.45f) * 22.dp.toPx()
        val outline = Stroke(1.5.dp.toPx())
        val side = (size.width - long.size.width) / 2f
        drawText(long, topLeft = Offset(side - slide * size.width * 1.3f + sway, top), drawStyle = outline)
        drawText(long, topLeft = Offset(side + slide * size.width * 1.3f - sway, top + line * 2), drawStyle = outline)
        val z = EASE_OUT.transform(at(t, 0.2f, 1.2f))
        val scale = 2.4f - 1.4f * z
        val x = (size.width - solid.size.width * scale) / 2f
        val y = top + line + solid.size.height * (1f - scale) / 2f
        drawContext.transform.translate(x, y)
        drawContext.transform.scale(scale, scale, Offset.Zero)
        drawText(solid, alpha = z.coerceIn(0f, 1f))
    }
}

/* ---------- 2. showing up ---------- */
@Composable
private fun Streak(s: WrappedStory, clock: Clock) {
    val shades = listOf(Color(0x10FFFFFF), Color(0xFF1D5F4B), Color(0xFF2A8A69), Color(0xFF3FBB8B), Color(0xFF6EE7B7))
    val delays = remember { val r = Seeded(7); List(190) { 0.45f + (it % 19) * 0.07f + r.next() * 0.25f } }
    Sheet {
        Kicker("You showed up", clock)
        Words(counted(s.entries.toLong(), clock) { "%,d".format(it) }, 104, modifier = Modifier.padding(top = 18.dp).up(clock, 0.15f), color = Color(0xFF5FE3B0), spacing = -5f, line = 1.05f)
        Title("${entries(s.entries)}, on ${plural(s.activeDays, "day")} of the year.", clock, 0.3f)
        Canvas(Modifier.padding(top = 30.dp).fillMaxWidth().height(170.dp)) {
            val gap = 4.dp.toPx()
            val cell = (size.width - gap * 18) / 19f
            val t = clock()
            for (i in 0 until 190) {
                val p = at(t, delays[i], 0.7f)
                if (p <= 0f) continue
                val grow = if (p < 0.6f) 0.3f + (p / 0.6f) * 0.88f else 1.18f - ((p - 0.6f) / 0.4f) * 0.18f
                val side = cell * grow
                val x = (i % 19) * (cell + gap) + (cell - side) / 2f
                val y = (i / 19) * (cell + gap) + (cell - side) / 2f
                drawRoundRect(shades[(s.heat.getOrNull(i) ?: 0).coerceIn(0, 4)], Offset(x, y), Size(side, side), CornerRadius(3.dp.toPx()))
            }
        }
        Row(Modifier.padding(top = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("JAN", "APR", "JUL", "OCT", "DEC").forEach { Words(it, 11, SEMI, color = Color.White.copy(alpha = 0.55f)) }
        }
        Spacer(Modifier.weight(1f))
        if (s.streak.days >= 3) {
            Glass(Modifier.fillMaxWidth().up(clock, 2.2f)) {
                Text(
                    buildAnnotatedString {
                        append("Your longest streak: ")
                        withStyle(SpanStyle(color = Color(0xFF5FE3B0), fontWeight = HEAVY)) { append("${s.streak.days} days in a row") }
                        append(", from ${s.streak.from.orEmpty()}.")
                    },
                    Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    style = TextStyle(fontFamily = Inter, fontWeight = SEMI, fontSize = 15.sp, lineHeight = 22.sp, color = Color.White),
                )
            }
        }
    }
}

/* ---------- 3. total ---------- */
private class Coin(val x: Float, val size: Float, val seconds: Float, val delay: Float, val alpha: Float)

@Composable
private fun Total(s: WrappedStory, clock: Clock) {
    val coins = remember { val r = Seeded(11); List(18) { Coin(r.next() * 370f, 16f + r.next() * 22f, 2.6f + r.next() * 2.8f, r.next() * 3f, 0.35f + r.next() * 0.5f) } }
    val text = money(s.spent, s.currency)
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val t = clock()
            coins.forEach { c ->
                if (t < c.delay) return@forEach
                val p = ((t - c.delay) % c.seconds) / c.seconds
                val side = c.size.dp.toPx()
                val turn = abs(cos(p * 900f * PI.toFloat() / 180f)).coerceAtLeast(0.12f)
                val centre = Offset(c.x.dp.toPx() + side / 2f, -40.dp.toPx() + p * 920.dp.toPx())
                drawOval(
                    Brush.radialGradient(listOf(Color(0xFFFFF3C4), Color(0xFFF5B700), Color(0xFFB97F00)), centre - Offset(side * 0.15f, side * 0.2f), side * 0.75f),
                    Offset(centre.x - side * turn / 2f, centre.y - side / 2f),
                    Size(side * turn, side),
                    alpha = c.alpha,
                )
                drawOval(Color(0xFFFFE08A), Offset(centre.x - side * turn * 0.3f, centre.y - side * 0.3f), Size(side * turn * 0.6f, side * 0.6f), alpha = c.alpha, style = Stroke(1.5.dp.toPx()))
            }
        }
        Sheet(centred = true) {
            Spacer(Modifier.weight(1f))
            Kicker("All year, you spent", clock)
            Words(counted(s.spent, clock) { money(it, s.currency) }, if (text.length > 12) 44 else if (text.length > 9) 54 else 62, modifier = Modifier.padding(top = 16.dp).pop(clock, 0.3f), spacing = -2.4f, maxLines = 1)
            Soft("That is about ${money(s.perDay, s.currency)} a day.", clock, 1.9f, Modifier.padding(top = 14.dp))
            Spacer(Modifier.weight(1f))
            if (s.income > 0) {
                Glass(Modifier.fillMaxWidth().up(clock, 2.4f)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 18.dp)) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Words("Money in", 12, SEMI, color = Color.White.copy(alpha = 0.65f))
                            Words(shortMoney(s.income, s.currency), 21, modifier = Modifier.padding(top = 4.dp))
                        }
                        Box(Modifier.width(1.dp).height(46.dp).background(Color.White.copy(alpha = 0.16f)))
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Words("You kept", 12, SEMI, color = Color.White.copy(alpha = 0.65f))
                            Words("${s.keptPercent ?: 0}%", 21, modifier = Modifier.padding(top = 4.dp), color = Color(0xFF7FE7B6))
                        }
                    }
                }
            }
        }
    }
}

/* ---------- 4. categories ---------- */
private class Spot(val size: Int, val x: Int, val y: Int, val colours: List<Color>)

// biggest first, arranged so they never cover each other
private val SPOTS = listOf(
    Spot(176, 58, 38, listOf(Color(0xFFFF9F68), Color(0xFFE8556B))),
    Spot(130, 204, 6, listOf(Color(0xFF6EE7B7), Color(0xFF0F9D76))),
    Spot(114, 0, 190, listOf(Color(0xFF8FA8FF), Color(0xFF3B57D9))),
    Spot(96, 228, 170, listOf(Color(0xFFF0A6FF), Color(0xFFA43DD6))),
    Spot(86, 128, 246, listOf(Color(0xFFFFD66B), Color(0xFFE08A00))),
)

private fun iconFor(name: String): String {
    val n = name.lowercase()
    fun has(vararg words: String) = words.any { it in n }
    return when {
        has("dining", "food", "restaurant", "eat", "snack", "coffee", "chai") -> "utensils"
        has("grocer", "market", "vegetable") -> "shopping-cart"
        has("travel", "transport", "flight", "fuel", "cab", "trip") -> "plane"
        has("shop", "cloth", "fashion") -> "shopping-bag"
        has("rent", "home", "house", "utilit") -> "house"
        else -> "tag"
    }
}

@Composable
private fun Categories(s: WrappedStory, clock: Clock) {
    val first = s.categories[0]
    val second = s.categories.getOrNull(1)
    val verdict = if (second == null || first.percent >= second.percent * 1.5) "By a lot." else "Only just."
    Sheet {
        Kicker("Where it went", clock)
        Title("${first.name} won.\n$verdict", clock, modifier = Modifier.padding(top = 12.dp))
        Box(Modifier.padding(top = 20.dp).fillMaxWidth().height(340.dp)) {
            s.categories.take(5).forEachIndexed { n, c ->
                val spot = SPOTS[n]
                val delay = 0.35f + n * 0.18f
                Column(
                    Modifier.offset(spot.x.dp, spot.y.dp).size(spot.size.dp)
                        .pop(clock, delay)
                        .graphicsLayer {
                            val since = max(0f, clock() - delay - 0.9f)
                            translationY = -(1f - cos(since * PI.toFloat() / (2.4f + n * 0.4f))) * 6.dp.toPx()
                        }
                        .shadow(14.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(spot.colours)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    LucideIcon(iconFor(c.name), size = (spot.size * 0.2f).dp, tint = Color.White)
                    Words("${c.percent}%", spot.size * 0.17f, modifier = Modifier.padding(top = 3.dp), spacing = -0.5f, line = 1.15f)
                    Words(c.name, 11, SEMI, Modifier.padding(horizontal = 8.dp), color = Color.White.copy(alpha = 0.85f), maxLines = 1)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        val dots = listOf(Color(0xFFFF9F68), Color(0xFF6EE7B7), Color(0xFF8FA8FF))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            s.categories.take(3).forEachIndexed { i, c ->
                Glass(Modifier.fillMaxWidth().up(clock, 1.5f + i * 0.15f)) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(dots[i]), contentAlignment = Alignment.Center) { Words("${i + 1}", 12, color = Color(0xFF12081F)) }
                        Words(c.name, 14, SEMI, Modifier.weight(1f), maxLines = 1)
                        Words(money(c.amount, s.currency), 14, SEMI, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
                    }
                }
            }
        }
    }
}

/* ---------- 5. favourite place ---------- */
@Composable
private fun Place(s: WrappedStory, clock: Clock) {
    val p = s.place ?: return
    val brown = Color(0xFF2B1A12)
    val paper = Color(0xFFFFFAF2)
    Sheet {
        Kicker("Your favourite place", clock)
        Title("You kept going back.", clock, modifier = Modifier.padding(top = 12.dp))
        // the receipt prints from the top down
        Column(
            Modifier.padding(top = 26.dp, start = 6.dp, end = 6.dp).fillMaxWidth().drawWithContent {
                val q = EASE_OUT.transform(at(clock(), 0.4f, 1.6f))
                clipRect(left = -40f, top = -40f, right = size.width + 40f, bottom = (size.height + 12.dp.toPx()) * q) { this@drawWithContent.drawContent() }
            },
        ) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(paper).padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 26.dp)) {
                Words(p.name.uppercase().take(28), 28, modifier = Modifier.fillMaxWidth(), color = brown, spacing = -1f, line = 1.15f, align = TextAlign.Center)
                Words("YOUR ${s.year} TAB", 12, SEMI, Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp), color = brown.copy(alpha = 0.6f), align = TextAlign.Center)
                listOf("Visits" to counted(p.visits.toLong(), clock) { "$it" }, "Spent there" to money(p.spent, s.currency), "Usual day" to p.weekday, "Biggest visit" to money(p.biggest, s.currency)).forEach { (label, value) ->
                    Canvas(Modifier.fillMaxWidth().height(1.5.dp)) {
                        drawLine(brown.copy(alpha = 0.2f), Offset.Zero, Offset(size.width, 0f), size.height, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Words(label, 14, SEMI, color = brown)
                        Words(value, 14, SEMI, color = brown)
                    }
                }
                // one stamp per visit, up to a full card of twelve
                Canvas(Modifier.padding(top = 14.dp).fillMaxWidth().height(88.dp)) {
                    val t = clock()
                    val gap = 8.dp.toPx()
                    val side = min((size.width - gap * 5) / 6f, (size.height - gap) / 2f)
                    val step = (size.width - side) / 5f
                    for (i in 0 until min(12, p.visits)) {
                        val centre = Offset((i % 6) * step + side / 2f, (i / 6) * (side + gap) + side / 2f)
                        drawCircle(Color(0x66C2452F), side / 2f, centre, style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
                        val q = at(t, 2f + i * 0.09f, 0.35f)
                        if (q > 0f) drawCircle(Color(0xFFE0413F), side * 0.35f * (2.4f - 1.4f * EASE_POP.transform(q)), centre, alpha = q)
                    }
                }
            }
            Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                val tooth = 14.dp.toPx()
                val path = Path().apply {
                    moveTo(0f, 0f)
                    var x = 0f
                    while (x < size.width) {
                        lineTo(min(x + tooth / 2f, size.width), size.height)
                        lineTo(min(x + tooth, size.width), 0f)
                        x += tooth
                    }
                    close()
                }
                drawPath(path, paper)
            }
        }
        Spacer(Modifier.weight(1f))
        Words("That is about ${plural(p.perMonth, "visit")} a month.", 16, SEMI, Modifier.fillMaxWidth().up(clock, 3f), align = TextAlign.Center)
    }
}

/* ---------- 6. biggest month ---------- */
@Composable
private fun BigMonth(s: WrappedStory, clock: Clock) {
    val m = s.topMonth ?: return
    val gold = Color(0xFFFFD66B)
    val above = m.abovePercent
    val line = when {
        above != null && above < 10 -> "A close call this year."
        m.index == 9 || m.index == 10 -> "Festival season came for your wallet."
        m.index == 11 -> "The year ended big."
        else -> "No other month came close."
    }
    val lamps = remember { val r = Seeded(3); List(16) { r.next() * 1.4f } }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val t = clock()
            lamps.forEachIndexed { i, delay ->
                val centre = Offset((15.5f + i * 24).dp.toPx(), (69.5f + sin(i / 1.7f) * 12 + (i % 2) * 5).dp.toPx())
                val on = if (t < delay) 0.15f else 0.575f - 0.425f * cos((t - delay) * PI.toFloat() / 1.6f)
                drawCircle(Brush.radialGradient(listOf(Color(0x88FFB300), Color(0x00FFB300)), centre, 11.dp.toPx()), 11.dp.toPx(), centre, alpha = on)
                drawCircle(gold, 3.5.dp.toPx() * (0.6f + 0.55f * on), centre, alpha = on)
            }
        }
        Sheet {
            Kicker("Your biggest month", clock, gold)
            Words("${MONTHS[m.index]}.", 44, modifier = Modifier.padding(top = 12.dp).up(clock, 0.15f), spacing = -1.8f, line = 1.1f)
            Soft(line, clock, 0.3f, Modifier.padding(top = 10.dp))
            val most = max(1L, s.months.maxOrNull() ?: 1L)
            Row(Modifier.padding(top = 36.dp).fillMaxWidth().height(280.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                s.months.forEachIndexed { i, value ->
                    val top = i == m.index
                    val share = max(0.04f, value.toFloat() / most)
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        Box(
                            Modifier.fillMaxWidth().height((258 * share).dp).graphicsLayer {
                                scaleY = EASE_POP.transform(at(clock(), 0.45f + i * 0.08f, 1f))
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            }
                                .then(if (top) Modifier.shadow(18.dp, RoundedCornerShape(8.dp), ambientColor = Color(0xFFFF9D00), spotColor = Color(0xFFFF9D00)) else Modifier)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(Brush.verticalGradient(if (top) listOf(gold, Color(0xFFFF8A00)) else listOf(Color(0x3DFFFFFF), Color(0x17FFFFFF)))),
                        )
                        Words("JFMAMJJASOND"[i].toString(), 10, modifier = Modifier.padding(top = 8.dp), color = if (top) gold else Color.White.copy(alpha = 0.55f))
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Glass(Modifier.fillMaxWidth().up(clock, 1.9f)) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Words("Spent in ${MONTHS[m.index]}", 12, SEMI, color = Color.White.copy(alpha = 0.65f))
                        Words(money(m.amount, s.currency), 26, modifier = Modifier.padding(top = 4.dp), spacing = -1f, maxLines = 1)
                    }
                    if (above != null && above >= 5) {
                        Column(horizontalAlignment = Alignment.End) {
                            Words("+$above%", 20, color = gold)
                            Words("on a usual month", 11, SEMI, color = Color.White.copy(alpha = 0.65f))
                        }
                    }
                }
            }
        }
    }
}

/* ---------- 7. quiet days ---------- */
private class Star(val x: Float, val y: Float, val size: Float, val seconds: Float, val delay: Float)

@Composable
internal fun Stars(clock: Clock) {
    val stars = remember { val r = Seeded(23); List(70) { val z = r.next() * 2.4f + 0.6f; Star(r.next() * 390f, r.next() * 560f, z, 1f + r.next() * 2f, r.next() * 2f) } }
    Canvas(Modifier.fillMaxSize()) {
        val t = clock()
        stars.forEach {
            val on = if (t < it.delay) 0.15f else 0.575f - 0.425f * cos((t - it.delay) * PI.toFloat() / it.seconds)
            drawCircle(Color.White, it.size.dp.toPx() / 2f, Offset(it.x.dp.toPx(), it.y.dp.toPx()), alpha = on)
        }
    }
}

@Composable
private fun Quiet(s: WrappedStory, clock: Clock) {
    Box(Modifier.fillMaxSize()) {
        Stars(clock)
        Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(170.dp)) {
            fun x(v: Float) = v.dp.toPx()
            val back = Path().apply { moveTo(0f, x(90f)); quadraticTo(x(70f), x(30f), x(150f), x(80f)); quadraticTo(x(230f), x(130f), x(300f), x(66f)); quadraticTo(x(350f), x(40f), x(390f), x(76f)); lineTo(x(390f), x(170f)); lineTo(0f, x(170f)); close() }
            val front = Path().apply { moveTo(0f, x(132f)); quadraticTo(x(90f), x(80f), x(190f), x(124f)); quadraticTo(x(290f), x(168f), x(390f), x(112f)); lineTo(x(390f), x(170f)); lineTo(0f, x(170f)); close() }
            drawPath(back, Color(0xFF151E55))
            drawPath(front, Color(0xFF0B1138))
        }
        Sheet(centred = true) {
            Kicker("And some days were quiet", clock)
            Canvas(
                Modifier.padding(top = 40.dp).size(170.dp).graphicsLayer {
                    val p = EASE_OUT.transform(at(clock(), 0f, 1.8f))
                    val since = max(0f, clock() - 1.8f)
                    translationY = (1f - p) * 340.dp.toPx() - (1f - cos(since * PI.toFloat() / 4f)) * 6.dp.toPx()
                    scaleX = 0.7f + 0.3f * p
                    scaleY = scaleX
                    alpha = p.coerceIn(0f, 1f)
                },
            ) {
                drawCircle(Brush.radialGradient(listOf(Color(0x44F5EECA), Color(0x00F5EECA)), center, size.width * 0.82f), size.width * 0.82f)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFDF2), Color(0xFFE8E2C4), Color(0xFFC9C19A)), Offset(size.width * 0.38f, size.height * 0.36f), size.width * 0.75f))
                drawCircle(Color(0x55BDB48C), 18.dp.toPx(), Offset(56.dp.toPx(), 110.dp.toPx()))
                drawCircle(Color(0x55BDB48C), 11.dp.toPx(), Offset(115.dp.toPx(), 57.dp.toPx()))
            }
            Words(counted(s.noSpend.days.toLong(), clock) { "$it" }, 104, modifier = Modifier.padding(top = 40.dp).up(clock, 1f), spacing = -5f, line = 1.05f)
            Title("${if (s.noSpend.days == 1) "day" else "days"} you spent\nnothing at all.", clock, 1.15f, align = TextAlign.Center)
            s.noSpend.weekday?.let { Soft("Most of them were ${it}s.", clock, 1.5f, Modifier.padding(top = 14.dp)) }
        }
    }
}

/* ---------- 8. goals ---------- */
@Composable
private fun Goals(s: WrappedStory, clock: Clock) {
    val g = s.goals ?: return
    val title = if (g.done > 0) "You finished\n${g.done} of ${plural(g.total, "goal")}." else "You started\n${plural(g.total, "goal")}."
    Box(Modifier.fillMaxSize()) {
        Sheet(centred = true) {
            Kicker("What you built", clock, Color(0xFF7FE7B6))
            Title(title, clock, modifier = Modifier.padding(top = 12.dp), align = TextAlign.Center)
            Box(Modifier.padding(top = 26.dp).size(260.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val t = clock()
                    g.list.take(3).forEachIndexed { i, goal ->
                        val r = (116 - i * 24).dp.toPx()
                        val topLeft = Offset(center.x - r, center.y - r)
                        val box = Size(r * 2, r * 2)
                        drawCircle(GOAL_COLOURS[i], r, style = Stroke(18.dp.toPx()), alpha = 0.14f)
                        val sweep = 360f * goal.percent / 100f * EASE_OUT.transform(at(t, 0.5f + i * 0.25f, 1.8f))
                        if (sweep > 0f) drawArc(GOAL_COLOURS[i], -90f, sweep, false, topLeft, box, style = Stroke(18.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
                Column(Modifier.pop(clock, 1.8f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Words(shortMoney(g.saved, s.currency), 28, spacing = -1f, line = 1.15f)
                    Words("SET ASIDE", 11, SEMI, color = Color.White.copy(alpha = 0.7f), spacing = 1.2f)
                }
            }
            Spacer(Modifier.weight(1f))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                g.list.take(3).forEachIndexed { i, goal ->
                    Glass(Modifier.fillMaxWidth().up(clock, 1.9f + i * 0.15f)) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(GOAL_COLOURS[i]))
                            Words(goal.name, 14, SEMI, Modifier.weight(1f), maxLines = 1)
                            Words(if (goal.completed) "Done" else "${goal.percent}% there", 14, SEMI, color = Color.White.copy(alpha = 0.75f))
                        }
                    }
                }
            }
        }
        Confetti(clock, startsAt = 1.7f)
    }
}

private class Bit(val vx: Float, val vy: Float, val w: Float, val h: Float, val turn: Float, val spin: Float, val colour: Color)

@Composable
private fun Confetti(clock: Clock, startsAt: Float) {
    val bits = remember {
        val r = Seeded(41)
        val colours = listOf(Color(0xFF6EE7B7), Color(0xFF8FA8FF), Color(0xFFFFD66B), Color(0xFFFF9F68), Color.White)
        List(130) { n ->
            val angle = r.next() * 2f * PI.toFloat()
            val speed = 3f + r.next() * 9f
            Bit(cos(angle) * speed, sin(angle) * speed - 5f, 5f + r.next() * 6f, 8f + r.next() * 8f, r.next() * 6f, (r.next() - 0.5f) * 0.4f, colours[n % 5])
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        // in steps of a sixtieth of a second since the burst
        val f = (clock() - startsAt) * 60f
        if (f <= 0f) return@Canvas
        val life = 1f - 0.007f * f
        if (life <= 0f) return@Canvas
        bits.forEach { b ->
            val x = 195f + b.vx * (1f - 0.985f.pow(f)) / 0.015f
            val y = 330f + b.vy * f + 0.11f * f * f
            if (y > 880f) return@forEach
            val angle = b.turn + b.spin * f
            val centre = Offset(x.dp.toPx(), y.dp.toPx())
            val h = (b.h * abs(cos(angle * 2f))).dp.toPx()
            drawContext.canvas.save()
            drawContext.transform.rotate(angle * 180f / PI.toFloat(), centre)
            drawRect(b.colour, Offset(centre.x - b.w.dp.toPx() / 2f, centre.y - h / 2f), Size(b.w.dp.toPx(), h), alpha = life)
            drawContext.canvas.restore()
        }
    }
}

/* ---------- 9. personality ---------- */
@Composable
private fun Persona(s: WrappedStory, clock: Clock) {
    val flip = remember { androidx.compose.animation.core.CubicBezierEasing(0.3f, 1.35f, 0.5f, 1f) }
    val angle by remember { derivedStateOf { 180f * flip.transform(at(clock(), 1.1f, 1.4f)) } }
    val words = s.personality.title.split(" ")
    val title = if (words.size > 1) words.dropLast(1).joinToString(" ") + "\n" + words.last() else s.personality.title
    Box(Modifier.fillMaxSize()) {
        // slowly turning colours behind the card
        Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = clock() * 26f; scaleX = 1.5f; scaleY = 1.5f; alpha = 0.7f }) {
            glow(Color(0xFF2654F0), 0.3f, 0.32f, 0.45f, 0.22f)
            glow(Color(0xFF8B3DFF), 0.72f, 0.3f, 0.45f, 0.22f)
            glow(Color(0xFFFF4D8D), 0.74f, 0.68f, 0.45f, 0.22f)
            glow(Color(0xFFFFB020), 0.32f, 0.72f, 0.42f, 0.2f)
            glow(Color(0xFF12C99B), 0.5f, 0.52f, 0.34f, 0.17f)
        }
        Sheet(centred = true) {
            Kicker("Your money personality", clock)
            Words("This year, you were…", 29, modifier = Modifier.padding(top = 12.dp).up(clock, 0.2f), spacing = -1.1f, maxLines = 1)
            val card = RoundedCornerShape(32.dp)
            Box(
                Modifier.padding(top = 22.dp).size(290.dp, 400.dp).graphicsLayer {
                    val raw = at(clock(), 1.1f, 1.4f)
                    val grow = if (raw < 0.5f) 0.85f + raw * 0.46f else 1.08f - (raw - 0.5f) * 0.16f
                    scaleX = grow
                    scaleY = grow
                    // past halfway the other face is showing, turned the right way round
                    rotationY = if (angle < 90f) angle else angle - 180f
                    cameraDistance = 16f * density
                },
            ) {
                if (angle < 90f) {
                    Box(Modifier.fillMaxSize().clip(card).background(Brush.linearGradient(listOf(Color(0xFF1C2250), Color(0xFF0B0E1C)))), contentAlignment = Alignment.Center) {
                        Words("?", 96, color = Color(0xFF7C9BFF))
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().shadow(24.dp, card).clip(card).background(Brush.linearGradient(listOf(Color.White, Color(0xFFE7ECFF)))).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.size(104.dp).clip(RoundedCornerShape(34.dp)).background(Brush.linearGradient(listOf(Color(0xFF2654F0), Color(0xFF7B3DF0)))), contentAlignment = Alignment.Center) {
                            LucideIcon("compass", size = 52.dp, tint = Color.White)
                        }
                        Words(title, 31, modifier = Modifier.padding(top = 22.dp), color = INK, spacing = -1.2f, line = 1.08f, align = TextAlign.Center)
                        Words(s.personality.line, 14, REGULAR, Modifier.padding(top = 12.dp), color = Color(0xFF4B5064), line = 1.55f, align = TextAlign.Center)
                        Traits(s.personality.traits)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Soft("Worked out from your own entries, and shown only to you.", clock, 2.7f, size = 14, align = TextAlign.Center)
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Traits(traits: List<String>) {
    androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        traits.forEach { Words(it, 12, SEMI, Modifier.clip(CircleShape).background(Color(0x142654F0)).padding(horizontal = 12.dp, vertical = 6.dp), color = Color(0xFF1A3FD6)) }
    }
}

/* ---------- under ten entries ---------- */
@Composable
private fun NotEnough(s: WrappedStory, clock: Clock) {
    val have = if (s.entries == 0) "You have none yet." else "You have ${s.entries}."
    Box(Modifier.fillMaxSize()) {
        Stars(clock)
        Sheet(centred = true) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(176.dp).pop(clock, 0.2f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color.White.copy(alpha = 0.07f))
                    drawCircle(Color.White.copy(alpha = 0.33f), size.width / 2f - 1.dp.toPx(), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx()))))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Words("${s.entries}", 68, spacing = -3f, line = 1.05f)
                    Words("of 10", 14, SEMI, color = Color.White.copy(alpha = 0.65f))
                }
            }
            Words("Not enough entries\nfor your Wrapped.", 31, modifier = Modifier.padding(top = 34.dp).up(clock, 0.5f), spacing = -1.2f, line = 1.12f, align = TextAlign.Center)
            Soft("${s.firstName}, it takes 10 entries to tell your year. $have", clock, 0.75f, Modifier.padding(top = 14.dp), align = TextAlign.Center)
            Glass(Modifier.padding(top = 28.dp).up(clock, 1.1f)) {
                Words("No worries. A new year is here,\nso start new with Spent.", 15, SEMI, Modifier.padding(horizontal = 20.dp, vertical = 16.dp), line = 1.5f, align = TextAlign.Center)
            }
            Spacer(Modifier.weight(1f))
            Words("Tap to continue", 13, REGULAR, Modifier.fadeIn(clock, 1.9f, 0.75f))
        }
    }
}
