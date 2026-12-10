package app.spent.ui.wrapped

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.theme.Inter
import kotlin.math.roundToLong

/* The small shared pieces of the Wrapped screens. Every animation is worked out from one clock (seconds since the
   screen appeared), so pausing is just stopping that clock. */

/** Seconds since this screen appeared. */
internal typealias Clock = () -> Float

internal val INK = Color(0xFF101320)
internal val REGULAR = FontWeight.Normal
internal val SEMI = FontWeight.SemiBold
internal val HEAVY = FontWeight.ExtraBold

internal val EASE_OUT = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
internal val EASE_POP = CubicBezierEasing(0.22f, 1.4f, 0.36f, 1f)

/** How far along something is that starts at [delay] and takes [duration]: 0 to 1. */
internal fun at(time: Float, delay: Float, duration: Float): Float = ((time - delay) / duration).coerceIn(0f, 1f)

/** Rises into place. */
internal fun Modifier.up(clock: Clock, delay: Float = 0f): Modifier = graphicsLayer {
    val p = EASE_OUT.transform(at(clock(), delay, 1f))
    alpha = p.coerceIn(0f, 1f)
    translationY = (1f - p) * 30.dp.toPx()
}

/** Springs in from small. */
internal fun Modifier.pop(clock: Clock, delay: Float = 0f): Modifier = graphicsLayer {
    val raw = at(clock(), delay, 0.9f)
    val size = 0.3f + 0.7f * EASE_POP.transform(raw)
    scaleX = size
    scaleY = size
    alpha = (raw * 2.5f).coerceAtMost(1f)
}

internal fun Modifier.fadeIn(clock: Clock, delay: Float, to: Float = 1f): Modifier = graphicsLayer { alpha = at(clock(), delay, 1f) * to }

@Composable
internal fun Words(
    text: String,
    size: Number,
    weight: FontWeight = HEAVY,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    spacing: Float = 0f,
    line: Float = 1.3f,
    align: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text,
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            fontFamily = Inter,
            fontWeight = weight,
            fontSize = size.toFloat().sp,
            lineHeight = (size.toFloat() * line).sp,
            letterSpacing = spacing.sp,
            color = color,
            textAlign = align ?: TextAlign.Start,
            fontFeatureSettings = "tnum",
        ),
    )
}

@Composable
internal fun Kicker(text: String, clock: Clock, color: Color = Color.White.copy(alpha = 0.72f), modifier: Modifier = Modifier) =
    Words(text.uppercase(), 13, SEMI, modifier.up(clock), color = color, spacing = 2.1f)

@Composable
internal fun Title(text: String, clock: Clock, delay: Float = 0.15f, modifier: Modifier = Modifier, align: TextAlign? = null) =
    Words(text, 33, modifier = modifier.up(clock, delay), spacing = -1.2f, line = 1.12f, align = align)

@Composable
internal fun Soft(text: String, clock: Clock, delay: Float, modifier: Modifier = Modifier, size: Int = 16, align: TextAlign? = null) =
    Words(text, size, REGULAR, modifier.up(clock, delay), color = Color.White.copy(alpha = 0.8f), line = 1.5f, align = align)

/** The see-through panel used all over Wrapped. */
@Composable
internal fun Glass(modifier: Modifier = Modifier, radius: Int = 24, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(radius.dp)
    Box(modifier.clip(shape).background(Color.White.copy(alpha = 0.09f)).border(1.dp, Color.White.copy(alpha = 0.14f), shape), content = content)
}

/** A number that runs up to its value. [text] turns the in-between values into words. */
@Composable
internal fun counted(to: Long, clock: Clock, text: (Long) -> String): String {
    val value by remember(to) {
        derivedStateOf {
            val p = at(clock(), 0.35f, 1.5f)
            val left = 1f - p
            (to * (1f - left * left * left * left).toDouble()).roundToLong()
        }
    }
    return text(value)
}

/** A soft oval of colour fading to nothing; the centre and size are fractions of the screen. */
internal fun DrawScope.glow(color: Color, x: Float, y: Float, rx: Float, ry: Float) {
    val centre = Offset(size.width * x, size.height * y)
    val across = size.width * rx
    scale(1f, size.height * ry / across, pivot = centre) {
        drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), centre, across), across, centre)
    }
}

/** The same "random" numbers every time, so a screen looks the same on every phone and every replay. */
internal class Seeded(seed: Long) {
    private var s = seed % 2147483647L

    fun next(): Float {
        s = (s * 16807L) % 2147483647L
        return (s - 1) / 2147483646f
    }
}
