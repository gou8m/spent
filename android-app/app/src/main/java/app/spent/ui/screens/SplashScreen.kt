package app.spent.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.theme.Motion
import app.spent.ui.theme.PlusJakarta
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The three launch animations. Change [SPLASH_STYLE] to pick one. */
enum class SplashStyle {
    /** The system splash dot travels to become the period of the "Spent." wordmark, letters rising in sequence. */
    A,
    /** A white coin pops in, spins once, and the wordmark rises beneath it. */
    B,
    /** Four bars grow like a chart, then the wordmark rises beneath them. */
    C,
}

val SPLASH_STYLE = SplashStyle.A

/** Process-wide: the splash plays on a cold start only, never when the activity is merely recreated. */
object SplashGate {
    @Volatile
    var played = false
}

private val Brand = Color(0xFF1B6B33)
private val Mint = Color(0xFFB9F0C4)
private const val SPLASH_MS = 1350L

/**
 * Continues the system splash seamlessly: same brand-green background and, at the centre, the same white dot the
 * system animation ends on. Calls [onFinished] after about 1.3 s; the caller fades it away.
 */
@Composable
fun SplashScreen(style: SplashStyle = SPLASH_STYLE, onFinished: () -> Unit) {
    val done by rememberUpdatedState(onFinished)
    val bloom = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { bloom.animateTo(1f, tween(1000, easing = Motion.EmphasizedDecel)) }
        delay(SPLASH_MS)
        done()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brand)
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        Blooms(bloom.value)
        when (style) {
            SplashStyle.A -> SplashA()
            SplashStyle.B -> SplashB()
            SplashStyle.C -> SplashC()
        }
    }
}

/** Soft light and dark green circles that bloom in behind the mark, like the login screen blobs. */
@Composable
private fun Blooms(p: Float) {
    Canvas(Modifier.fillMaxSize()) {
        val r1 = size.minDimension * (0.45f + 0.35f * p)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF3FA862).copy(alpha = 0.5f * p), Color.Transparent), center = Offset(size.width * 0.9f, size.height * 0.1f), radius = r1),
            radius = r1,
            center = Offset(size.width * 0.9f, size.height * 0.1f),
        )
        val r2 = size.minDimension * (0.55f + 0.4f * p)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF0F3D22).copy(alpha = 0.7f * p), Color.Transparent), center = Offset(size.width * 0.1f, size.height * 0.92f), radius = r2),
            radius = r2,
            center = Offset(size.width * 0.1f, size.height * 0.92f),
        )
    }
}

private val DotSize = 40.dp

@Composable
private fun Wordmark(modifier: Modifier = Modifier, progress: Float) {
    Text(
        "Spent.",
        modifier = modifier.graphicsLayer {
            alpha = progress.coerceIn(0f, 1f)
            translationY = (1f - progress) * 20.dp.toPx()
        },
        color = Color.White,
        fontFamily = PlusJakarta,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 38.sp,
        letterSpacing = (-1).sp,
    )
}

@Composable
private fun SplashA() {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val centerX = with(density) { maxWidth.toPx() / 2f }
        val centerY = with(density) { maxHeight.toPx() / 2f }
        val letters = "Spent"
        val dot = remember { Animatable(0f) }
        val rise = remember { letters.map { Animatable(0f) } }
        var start by remember { mutableStateOf<Offset?>(null) }
        LaunchedEffect(Unit) {
            delay(140)
            launch { dot.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
            rise.forEachIndexed { i, a ->
                launch {
                    delay(120L + i * 60L)
                    a.animateTo(1f, tween(420, easing = Motion.EmphasizedDecel))
                }
            }
        }
        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.Bottom) {
            letters.forEachIndexed { i, ch ->
                Text(
                    ch.toString(),
                    modifier = Modifier.graphicsLayer {
                        val p = rise[i].value
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (1f - p) * 26.dp.toPx()
                    },
                    color = Color.White,
                    fontFamily = PlusJakarta,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 56.sp,
                    letterSpacing = (-1.5).sp,
                )
            }
            Box(
                Modifier
                    .padding(start = 3.dp, bottom = 13.dp)
                    .size(11.dp)
                    .onGloballyPositioned { c ->
                        if (start == null) {
                            val pos = c.positionInRoot()
                            start = Offset(centerX - (pos.x + c.size.width / 2f), centerY - (pos.y + c.size.height / 2f))
                        }
                    }
                    .graphicsLayer {
                        val s = start
                        if (s == null) {
                            alpha = 0f
                        } else {
                            val p = dot.value
                            translationX = s.x * (1f - p)
                            translationY = s.y * (1f - p)
                            val big = DotSize.toPx() / 11.dp.toPx()
                            val k = (1f + (big - 1f) * (1f - p)).coerceAtLeast(0.2f)
                            scaleX = k
                            scaleY = k
                        }
                    }
                    .background(Color.White, CircleShape),
            )
        }
    }
}

@Composable
private fun SplashB() {
    val coin = remember { Animatable(0f) }
    val spin = remember { Animatable(0f) }
    val word = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { coin.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow)) }
        launch {
            delay(150)
            spin.animateTo(360f, tween(780, easing = Motion.Emphasized))
        }
        delay(620)
        word.animateTo(1f, tween(450, easing = Motion.EmphasizedDecel))
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .align(Alignment.Center)
                .size(104.dp)
                .graphicsLayer {
                    val start = DotSize.toPx() / 104.dp.toPx()
                    val k = (start + (1f - start) * coin.value).coerceAtLeast(0.1f)
                    scaleX = k
                    scaleY = k
                    rotationY = spin.value
                    cameraDistance = 14f * density
                }
                .background(Color.White, CircleShape)
                .padding(9.dp)
                .background(Brand.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("S", color = Brand, fontFamily = PlusJakarta, fontWeight = FontWeight.ExtraBold, fontSize = 52.sp)
        }
        Wordmark(Modifier.align(Alignment.Center).offset(y = 100.dp), word.value)
    }
}

@Composable
private fun SplashC() {
    val heights = listOf(0.45f, 0.72f, 0.55f, 1f)
    val bars = remember { heights.map { Animatable(0f) } }
    val word = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        bars.forEachIndexed { i, a ->
            launch {
                delay(100L + i * 90L)
                a.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
            }
        }
        delay(620)
        word.animateTo(1f, tween(450, easing = Motion.EmphasizedDecel))
    }
    Box(Modifier.fillMaxSize()) {
        // The hand-off dot from the system splash melts into the first bar.
        Box(
            Modifier
                .align(Alignment.Center)
                .offset(y = (-34).dp)
                .size(DotSize)
                .graphicsLayer { alpha = (1f - bars[0].value * 2f).coerceIn(0f, 1f) }
                .background(Color.White, CircleShape),
        )
        Row(
            Modifier.align(Alignment.Center).offset(y = (-34).dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            heights.forEachIndexed { i, h ->
                Box(
                    Modifier
                        .size(width = 20.dp, height = 96.dp * h)
                        .graphicsLayer {
                            scaleY = bars[i].value.coerceAtLeast(0f)
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        }
                        .background(if (i == heights.lastIndex) Mint else Color.White.copy(alpha = 0.92f), RoundedCornerShape(10.dp)),
                )
            }
        }
        Wordmark(Modifier.align(Alignment.Center).offset(y = 76.dp), word.value)
    }
}
