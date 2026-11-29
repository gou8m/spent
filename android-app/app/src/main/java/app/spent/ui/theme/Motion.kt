package app.spent.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The app's motion language, mirrored from the website (globals.css): one set of curves and durations. */
object Motion {
    /** Material emphasized curve: fast start, long soft landing. Used for screen pushes. */
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    /** Entering elements decelerate into place (the web's fade-up curve is 0.2, 0.7, 0.2, 1). */
    val EmphasizedDecel = CubicBezierEasing(0.2f, 0.7f, 0.2f, 1f)
    /** The web sheet curve, 0.32 0.72 0 1. */
    val Sheet = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    const val PUSH_MS = 320
    const val FADE_IN_MS = 240
    const val FADE_OUT_MS = 120
    const val FADE_UP_MS = 280

    /** The web's spring easing (0.34, 1.35, 0.5, 1) as a real spring: small overshoot, quick settle. */
    fun <T> springy() = spring<T>(dampingRatio = 0.66f, stiffness = Spring.StiffnessMediumLow)
    fun <T> springyFast() = spring<T>(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)
    fun <T> push() = tween<T>(PUSH_MS, easing = Emphasized)
}

/**
 * Fade up on first show, like the web's animate-fade-up: 10dp rise plus fade, staggered by [index]
 * (capped, so long lists do not wait). Items beyond the first screenful appear instantly, so scrolling
 * a long lazy list never replays the animation.
 */
@Composable
fun Modifier.fadeUpOnAppear(index: Int = 0, rise: Dp = 8.dp, maxAnimated: Int = 12): Modifier {
    val progress = remember { Animatable(if (index >= maxAnimated) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (progress.value < 1f) {
            progress.animateTo(1f, tween(260, delayMillis = index.coerceIn(0, 8) * 30, easing = Motion.EmphasizedDecel))
        }
    }
    return this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * rise.toPx()
    }
}

/** What each hero amount last showed, for the whole run of the app, so coming back to a screen never replays the count-up. */
private val lastShown = java.util.concurrent.ConcurrentHashMap<String, Double>()

/**
 * Count-up for hero amounts. It runs once per app start (from 0), and again only when the figure itself changes
 * (from what was last shown to the new value). Returning to a screen shows the figure at once. Lands exactly on
 * [target]. Format the result yourself, e.g. `money(animatedAmount("home.balance", x))`.
 */
@Composable
fun animatedAmount(key: String, target: Double, durationMs: Int = 700): Double {
    val start = remember(key) { lastShown[key] ?: 0.0 }
    val progress = remember(key) { Animatable(if (start == target) 1f else 0f) }
    val from = remember(key) { doubleArrayOf(start) }
    val to = remember(key) { doubleArrayOf(target) }
    LaunchedEffect(key, target) {
        if (to[0] == target && progress.value >= 1f) {
            lastShown[key] = target
            return@LaunchedEffect
        }
        from[0] = from[0] + (to[0] - from[0]) * progress.value
        to[0] = target
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMs, easing = Motion.EmphasizedDecel))
        lastShown[key] = target
    }
    val p = progress.value
    return if (p >= 1f) target else from[0] + (to[0] - from[0]) * p
}
