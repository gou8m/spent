package app.spent.ui.wrapped

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import app.spent.R
import app.spent.data.WrappedStory
import app.spent.data.formatMoney
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.pressable
import app.spent.ui.components.spoken
import app.spent.ui.theme.Inter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin

private const val CREDIT = "Music: “Life of Riley” by Kevin MacLeod (incompetech.com) · CC BY 4.0"

@Composable
private fun Credit(modifier: Modifier = Modifier) = Words(CREDIT, 10.5f, REGULAR, modifier.fillMaxWidth(), color = Color.White.copy(alpha = 0.55f), line = 1.5f, align = TextAlign.Center)

/** A short figure for tight spots: ₹8.4L, ₹1.2Cr, $12K. */
internal fun shortMoney(minor: Long, currency: String): String {
    val zero = formatMoney(0, currency, 0)
    val symbol = zero.filter { !it.isDigit() && it != '.' && it != ',' && !it.isWhitespace() }
    val hundredth = formatMoney(100_000, currency, 0).filter { it.isDigit() }.toDoubleOrNull() ?: 1000.0
    val major = minor / (100_000.0 / hundredth)
    fun one(n: Double): String {
        val tenth = (n * 10).roundToLong()
        return if (tenth % 10 == 0L) "${tenth / 10}" else "${tenth / 10}.${tenth % 10}"
    }
    if (currency == "INR") {
        if (major >= 1e7) return "$symbol${one(major / 1e7)}Cr"
        if (major >= 1e5) return "$symbol${one(major / 1e5)}L"
    } else if (major >= 1e6) return "$symbol${one(major / 1e6)}M"
    if (major >= 1e4) return "$symbol${one(major / 1e3)}K"
    return formatMoney(minor, currency, 0)
}

/* ---------- Happy New Year ---------- */
private val SKY = listOf(Color(0xFF8FA8FF), Color(0xFFFFD66B), Color(0xFFFF9F68), Color(0xFF6EE7B7), Color(0xFFF0A6FF), Color.White)

private class Rocket(val launched: Float, val x: Float, val top: Float, val colour: Color, val rays: List<Pair<Float, Float>>)

private const val CLIMB = 0.75f
private const val BLOOM = 1.5f

@Composable
private fun Fireworks(clock: Clock) {
    val rockets = remember {
        val r = Seeded(77)
        fun rays() = List(44) { n -> (n / 44f * 2f * PI.toFloat() + r.next() * 0.2f) to (40f + r.next() * 85f) }
        // two are already bursting as the screen opens, then one every half second
        listOf(Rocket(-CLIMB, 95f, 190f, SKY[0], rays()), Rocket(-CLIMB + 0.15f, 300f, 150f, SKY[1], rays())) +
            List(60) { k -> Rocket(0.35f + k * 0.52f, 60f + r.next() * 270f, 120f + r.next() * 250f, SKY[(r.next() * SKY.size).toInt().coerceIn(0, SKY.lastIndex)], rays()) }
    }
    Canvas(Modifier.fillMaxSize()) {
        val t = clock()
        rockets.forEach { k ->
            val age = t - k.launched
            if (age < 0f || age > CLIMB + BLOOM) return@forEach
            if (age < CLIMB) {
                val p = age / CLIMB
                val y = 860f - (860f - k.top) * (1f - (1f - p) * (1f - p))
                drawLine(k.colour, Offset(k.x.dp.toPx(), (y + 26f * (1f - p)).dp.toPx()), Offset(k.x.dp.toPx(), y.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
            } else {
                val since = age - CLIMB
                val p = since / BLOOM
                val spread = 1f - (1f - p).pow(3)
                val fade = (1f - p).coerceIn(0f, 1f)
                val sag = 38f * since * since
                k.rays.forEach { (angle, reach) ->
                    val far = reach * spread
                    val near = far * (0.55f + 0.4f * p)
                    val from = Offset((k.x + cos(angle) * near).dp.toPx(), (k.top + sin(angle) * near + sag).dp.toPx())
                    val to = Offset((k.x + cos(angle) * far).dp.toPx(), (k.top + sin(angle) * far + sag).dp.toPx())
                    drawLine(k.colour, from, to, 2.2.dp.toPx(), StrokeCap.Round, alpha = fade, blendMode = BlendMode.Plus)
                }
            }
        }
    }
}

@Composable
internal fun NewYear(s: WrappedStory, clock: Clock) {
    val now = s.year.toString()
    val next = (s.year + 1).toString()
    val turn = remember { CubicBezierEasing(0.7f, -0.2f, 0.2f, 1.25f) }
    Box(Modifier.fillMaxSize()) {
        Fireworks(clock)
        Sheet(centred = true) {
            Spacer(Modifier.weight(1f))
            // 2026 rolls over to 2027: only the digits that change move
            Row(Modifier.height(118.dp).clipToBounds().spoken(next)) {
                now.forEachIndexed { i, digit ->
                    val moves = digit != next[i]
                    Column(
                        Modifier.wrapContentHeight(Alignment.Top, unbounded = true).graphicsLayer {
                            if (moves) translationY = -118.dp.toPx() * turn.transform(at(clock(), 1.2f, 1.3f))
                        },
                    ) {
                        Words("$digit", 118, spacing = -4f, line = 1f, modifier = Modifier.height(118.dp))
                        if (moves) Words("${next[i]}", 118, color = Color(0xFF8FA8FF), spacing = -4f, line = 1f, modifier = Modifier.height(118.dp))
                    }
                }
            }
            Words("Happy", 52, modifier = Modifier.padding(top = 30.dp).up(clock, 2.2f), spacing = -2.2f, line = 1.04f)
            Shine("New Year,", clock)
            Words("${s.firstName}.", 52, modifier = Modifier.up(clock, 2.2f), spacing = -2.2f, line = 1.04f, align = TextAlign.Center)
            Soft(if (s.eligible) "Here is to a year\nwell spent." else "New year, fresh start.\nBegin it with Spent.", clock, 2.6f, Modifier.padding(top = 18.dp), size = 18, align = TextAlign.Center)
            Spacer(Modifier.weight(1f))
            Glass(Modifier.up(clock, 3.1f), radius = 99) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(11.dp).clip(CircleShape).background(Color(0xFF7C9BFF)))
                    Words("From all of us at Spent.", 15, SEMI)
                }
            }
            // for someone without a Wrapped this is the last screen, so the music credit goes here
            if (!s.eligible) Credit(Modifier.padding(top = 14.dp))
        }
    }
}

/** "New Year," with a band of colour passing through it. */
@Composable
private fun Shine(text: String, clock: Clock) {
    val shift by remember { derivedStateOf { (clock() % 4f) / 4f } }
    val span = 700f
    val colours = listOf(Color.White, Color(0xFF8FA8FF), Color(0xFFFFD66B), Color.White)
    Text(
        text,
        Modifier.up(clock, 2.2f),
        style = TextStyle(
            fontFamily = Inter,
            fontWeight = HEAVY,
            fontSize = 52.sp,
            lineHeight = 54.sp,
            letterSpacing = (-2.2).sp,
            brush = Brush.linearGradient(colours, start = Offset(shift * span, 0f), end = Offset(shift * span + span, 0f), tileMode = androidx.compose.ui.graphics.TileMode.Repeated),
        ),
    )
}

/* ---------- the summary, and sharing it ---------- */
internal class Stat(val label: String, val value: String, val isMoney: Boolean = false)

internal fun posterStats(s: WrappedStory): List<Stat> = listOfNotNull(
    Stat("Entries", "%,d".format(s.entries)),
    if (s.streak.days >= 2) Stat("Longest streak", "${s.streak.days} days") else null,
    if (s.spent > 0) Stat("Spent", shortMoney(s.spent, s.currency), true) else null,
    s.keptPercent?.let { Stat("Kept", "$it%") },
    s.categories.firstOrNull()?.let { Stat("Top category", it.name.take(16)) },
    s.place?.let { Stat("Favourite place", it.name.take(16)) },
    Stat("Quiet days", "${s.noSpend.days}"),
    Stat("Days written", "${s.activeDays}"),
).take(6)

private const val HIDDEN = "••••"

@Composable
internal fun ShareScreen(s: WrappedStory, clock: Clock, onReplay: () -> Unit) {
    var hide by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val stats = remember(s) { posterStats(s) }
    val theme = themeFor(s.year)
    Sheet {
        Words("That was your ${s.year}.", 33, modifier = Modifier.fillMaxWidth().up(clock), spacing = -1.2f, line = 1.1f, align = TextAlign.Center)
        val card = RoundedCornerShape(30.dp)
        Column(
            Modifier.padding(top = 14.dp).fillMaxWidth().pop(clock, 0.3f).clip(card).background(if (theme.isFirst) Color(0xFF12172F) else theme.base)
                .background(Brush.radialGradient(listOf(if (theme.isFirst) Color(0xFF2654F0) else theme.corner, Color.Transparent), center = Offset(Float.POSITIVE_INFINITY, 0f), radius = 330f * LocalContext.current.resources.displayMetrics.density))
                .background(Brush.radialGradient(listOf((if (theme.isFirst) Color(0xFF7B3DF0) else theme.glow).copy(alpha = if (theme.light) 0.25f else 0.6f), Color.Transparent), center = Offset(0f, Float.POSITIVE_INFINITY), radius = 230f * LocalContext.current.resources.displayMetrics.density))
                .border(1.dp, Color.White.copy(alpha = 0.13f), card).padding(22.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Words("Spent.", 19, modifier = Modifier.weight(1f), spacing = -0.6f)
                Words("${s.firstName} · ${s.year}", 12, SEMI, color = Color.White.copy(alpha = 0.7f), maxLines = 1)
            }
            Words(s.personality.title, 27, modifier = Modifier.padding(top = 18.dp), spacing = -1f, line = 1.12f)
            Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                stats.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { stat ->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.07f)).padding(horizontal = 14.dp, vertical = 13.dp)) {
                                Words(stat.label, 11, SEMI, color = Color.White.copy(alpha = 0.65f), maxLines = 1)
                                Words(if (hide && stat.isMoney) HIDDEN else stat.value, 20, modifier = Modifier.padding(top = 5.dp), spacing = -0.6f, maxLines = 1)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Glass(Modifier.fillMaxWidth().up(clock, 0.8f).pressable({ hide = !hide }, scaleTo = 0.98f)) {
                Row(Modifier.padding(horizontal = 18.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Words("Hide amounts before sharing", 14, SEMI, Modifier.weight(1f))
                    val track by animateColorAsState(if (hide) Color(0xFF2654F0) else Color.White.copy(alpha = 0.18f), label = "track")
                    val knob by animateDpAsState(if (hide) 20.dp else 3.dp, label = "knob")
                    Box(Modifier.size(42.dp, 25.dp).clip(CircleShape).background(track)) {
                        Box(Modifier.offset(x = knob, y = 3.dp).size(19.dp).clip(CircleShape).background(Color.White))
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().height(54.dp).up(clock, 0.95f).pressable({ scope.launch { sharePoster(context, s, hide) } }, scaleTo = 0.97f).clip(CircleShape).background(Color.White),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                LucideIcon("share", size = 18.dp, tint = INK, strokeWidth = 2.4f)
                Words("Share my year", 15, modifier = Modifier.padding(start = 10.dp), color = INK)
            }
            Box(
                Modifier.fillMaxWidth().height(54.dp).up(clock, 1.1f).pressable(onReplay, scaleTo = 0.97f).clip(CircleShape).background(Color.White.copy(alpha = 0.09f)),
                contentAlignment = Alignment.Center,
            ) { Words("Watch again", 15) }
            Credit()
        }
    }
}

/** The summary drawn as a picture (1080 x 1350), so it can go to any app. */
internal fun posterImage(context: Context, s: WrappedStory, hide: Boolean): Bitmap {
    val bitmap = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bitmap)
    val theme = themeFor(s.year)
    c.drawColor(if (theme.isFirst) 0xFF12172F.toInt() else theme.base.toArgb())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    fun glow(x: Float, y: Float, r: Float, colour: Int) {
        paint.shader = RadialGradient(x, y, r, colour, colour and 0x00FFFFFF, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, 1080f, 1350f, paint)
        paint.shader = null
    }
    glow(1080f, 0f, 900f, if (theme.isFirst) 0xF22654F0.toInt() else theme.corner.toArgb())
    glow(0f, 1350f, 800f, if (theme.isFirst) 0xE67B3DF0.toInt() else theme.glow.copy(alpha = if (theme.light) 0.25f else 0.55f).toArgb())
    val heavy = runCatching { ResourcesCompat.getFont(context, R.font.inter_800) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    val semi = runCatching { ResourcesCompat.getFont(context, R.font.inter_600) }.getOrNull() ?: Typeface.DEFAULT
    fun write(text: String, x: Float, y: Float, size: Float, face: Typeface, alpha: Float = 1f, width: Float = 920f, align: Paint.Align = Paint.Align.LEFT) {
        paint.color = android.graphics.Color.WHITE
        paint.alpha = (alpha * 255).toInt()
        paint.typeface = face
        paint.textSize = size
        paint.textAlign = align
        var t = text
        while (t.length > 3 && paint.measureText(t) > width) t = t.dropLast(2) + "…"
        c.drawText(t, x, y, paint)
    }
    write("Spent.", 80f, 150f, 64f, heavy)
    write("${s.firstName} · ${s.year}", 1000f, 146f, 36f, semi, 0.7f, 520f, Paint.Align.RIGHT)
    write("MY ${s.year}, WRAPPED", 80f, 270f, 34f, semi, 0.7f)
    write(s.personality.title, 80f, 370f, 84f, heavy)
    posterStats(s).forEachIndexed { n, stat ->
        val x = 80f + (n % 2) * 470f
        val y = 450f + (n / 2) * 230f
        paint.color = 0x17FFFFFF
        c.drawRoundRect(x, y, x + 450f, y + 205f, 40f, 40f, paint)
        write(stat.label, x + 36f, y + 72f, 32f, semi, 0.68f, 380f)
        write(if (hide && stat.isMoney) HIDDEN else stat.value, x + 36f, y + 152f, 60f, heavy, 1f, 380f)
    }
    write("spentonline.in", 540f, 1275f, 32f, semi, 0.7f, 920f, Paint.Align.CENTER)
    return bitmap
}

private suspend fun sharePoster(context: Context, s: WrappedStory, hide: Boolean) {
    val uri = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.cacheDir, "share").apply { mkdirs() }.resolve("spent-wrapped.png")
            file.outputStream().use { posterImage(context, s, hide).compress(Bitmap.CompressFormat.PNG, 100, it) }
            FileProvider.getUriForFile(context, "${context.packageName}.share", file)
        }.getOrNull()
    } ?: return
    val send = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(null, uri)
    runCatching { context.startActivity(Intent.createChooser(send, "Share my year")) }
}
