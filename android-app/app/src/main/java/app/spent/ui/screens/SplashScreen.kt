package app.spent.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.theme.Motion
import app.spent.ui.theme.Inter
import app.spent.ui.theme.Spent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Process-wide: the splash plays on a cold start only, never when the activity is merely recreated. */
object SplashGate {
    @Volatile
    var played = false
}

// The launcher icon's own colours, so the splash is the same mark.
private val TileTop = Color(0xFF4C74FF)
private val TileBottom = Color(0xFF1A3FD6)
private val DotColour = Color(0xFFDCE5FF)

// One size for everything, so the spacing above, below and between the parts always balances.
private val TileSize = 96.dp
private val Gap = 22.dp
private val WordSize = 28.sp
private val WordHeight = 36.dp

/** Draws the launch animation over the app and fades it away when done. */
@Composable
fun SplashOverlay() {
    var show by remember { mutableStateOf(!SplashGate.played) }
    AnimatedVisibility(visible = show, exit = fadeOut(tween(380))) {
        SplashScreen {
            SplashGate.played = true
            show = false
        }
    }
}

/**
 * The monogram tile pops in at the exact centre (where the system splash ended), the S fades up, the dot lights
 * up in place, then the tile glides up as "Spent." rises letter by letter beneath it. The finished group
 * is centred, so the space above the tile equals the space below the wordmark.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val c = Spent.colors
    val done by rememberUpdatedState(onFinished)
    val letters = "Spent."
    val pop = remember { Animatable(0f) }
    val sAlpha = remember { Animatable(0f) }
    val dot = remember { Animatable(0f) }
    val glide = remember { Animatable(0f) }
    val rise = remember { letters.map { Animatable(0f) } }

    LaunchedEffect(Unit) {
        launch { pop.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 420f)) }
        launch { delay(170); sAlpha.animateTo(1f, tween(300)) }
        launch { delay(420); dot.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 380f)) }
        launch { delay(560); glide.animateTo(1f, tween(520, easing = Motion.EmphasizedDecel)) }
        rise.forEachIndexed { i, a -> launch { delay(620L + i * 48L); a.animateTo(1f, tween(380, easing = Motion.EmphasizedDecel)) } }
        delay(1500)
        done()
    }

    val bg = c.bg
    val wordColor = if (c.isDark) Color.White else c.accent
    Box(Modifier.fillMaxSize().background(bg).pointerInput(Unit) { detectTapGestures { } }, contentAlignment = Alignment.Center) {
        // The group is laid out in its final, centred place; until the glide the tile sits at the screen centre instead.
        val shift = (Gap + WordHeight) / 2
        Column(
            Modifier.offset(y = shift * (1f - glide.value)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            Box(
                Modifier
                    .size(TileSize)
                    .graphicsLayer {
                        val s = pop.value.coerceAtLeast(0f)
                        scaleX = s
                        scaleY = s
                    }
                    .shadow(14.dp, RoundedCornerShape(TileSize * 0.28f), ambientColor = TileBottom.copy(alpha = 0.5f), spotColor = TileBottom.copy(alpha = 0.5f))
                    .clip(RoundedCornerShape(TileSize * 0.28f))
                    .background(Brush.linearGradient(listOf(TileTop, TileBottom))),
            ) {
                // The dot rests on the same line as the foot of the S, as on the launcher icon.
                Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "S",
                        color = Color.White.copy(alpha = sAlpha.value),
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 56.sp,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Box(
                        Modifier
                            .alignBy { it.measuredHeight }
                            .size(TileSize * 0.132f)
                            .graphicsLayer {
                                val p = dot.value.coerceAtLeast(0f)
                                scaleX = p
                                scaleY = p
                                alpha = (p * 4f).coerceIn(0f, 1f)
                            }
                            .clip(CircleShape)
                            .background(DotColour),
                    )
                }
            }
            Box(Modifier.height(Gap))
            Row(Modifier.height(WordHeight), verticalAlignment = Alignment.CenterVertically) {
                letters.forEachIndexed { i, ch ->
                    Text(
                        ch.toString(),
                        color = wordColor,
                        fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = WordSize,
                        letterSpacing = (-0.5).sp,
                        modifier = Modifier.graphicsLayer {
                            val p = rise[i].value.coerceIn(0f, 1f)
                            alpha = p
                            translationY = (1f - p) * 14.dp.toPx()
                        },
                    )
                }
            }
        }
    }
}
