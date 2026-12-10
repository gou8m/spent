package app.spent.ui.wrapped

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.spent.BuildConfig
import app.spent.data.WrappedStory
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.pressable
import app.spent.ui.components.spoken
import kotlinx.coroutines.delay
import kotlin.math.min

/** The screens, with how long each stays. 0 means it waits for a tap. */
internal enum class Scene(val seconds: Float) {
    INTRO(0f), STREAK(6.5f), TOTAL(6f), CATEGORIES(6.5f), PLACE(6.5f), MONTH(6f), QUIET(6f), GOALS(6.5f), PERSONA(7.5f), NEW_YEAR(8.5f), SHARE(0f), SHORT(0f)
}

/** A screen appears only if this person has something to put on it. */
internal fun scenesFor(s: WrappedStory): List<Scene> =
    if (!s.eligible) listOf(Scene.SHORT, Scene.NEW_YEAR)
    else listOfNotNull(
        Scene.INTRO,
        Scene.STREAK,
        Scene.TOTAL.takeIf { s.spent > 0 },
        Scene.CATEGORIES.takeIf { s.categories.size >= 2 },
        Scene.PLACE.takeIf { s.place != null },
        Scene.MONTH.takeIf { s.topMonth != null && s.months.size == 12 },
        Scene.QUIET.takeIf { s.noSpend.days >= 3 },
        Scene.GOALS.takeIf { s.goals != null },
        Scene.PERSONA,
        Scene.NEW_YEAR,
        Scene.SHARE,
    )

/**
 * Plays the story: tap the right side for the next screen, the left for the one before, hold to stop. Everything is
 * laid out on a 390 x 844 page that is scaled to fit the phone, so it looks the same on all of them.
 * [startAt] and [stillAt] are for drawing one screen at one moment in tests.
 */
@Composable
internal fun WrappedPlayer(story: WrappedStory, onClose: () -> Unit, startAt: Int = 0, stillAt: Float? = null) {
    val scenes = remember(story) { scenesFor(story) }
    val theme = remember(story.year) { themeFor(story.year) }
    var index by remember { mutableIntStateOf(startAt.coerceIn(0, scenes.lastIndex)) }
    var run by remember { mutableIntStateOf(0) } // goes up on "Watch again", to restart the music
    val progress = remember { mutableFloatStateOf(0f) }
    var paused by remember { mutableStateOf(false) }
    var held by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }

    // Leaving the app stops the story and the music.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val watcher = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) paused = true }
        owner.lifecycle.addObserver(watcher)
        onDispose { owner.lifecycle.removeObserver(watcher) }
    }
    if (stillAt == null) Music(playing = !paused, muted = muted, run = run)

    fun go(to: Int) {
        val next = to.coerceIn(0, scenes.lastIndex)
        if (next != index) {
            progress.floatValue = 0f
            index = next
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF05060A))) {
        // The colours of the current screen, over the whole display (behind the status bar too).
        AnimatedContent(scenes[index], transitionSpec = { fadeIn(tween(550)) togetherWith fadeOut(tween(550)) }, label = "sky") { scene ->
            Canvas(Modifier.fillMaxSize().clipToBounds()) { if (theme.isFirst) sceneBackground(scene) else themeBackground(theme, scene) }
        }
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            val perUnit = min(constraints.maxWidth / 390f, constraints.maxHeight / 844f)
            CompositionLocalProvider(LocalDensity provides Density(perUnit, 1f)) {
                Box(
                    Modifier.requiredSize(390.dp, 844.dp).pointerInput(scenes) {
                        detectTapGestures(
                            onPress = {
                                val down = System.currentTimeMillis()
                                held = true
                                val lifted = tryAwaitRelease()
                                held = false
                                if (lifted && System.currentTimeMillis() - down < 250) {
                                    go(if (it.x < size.width * 0.3f) index - 1 else index + 1)
                                }
                            },
                        )
                    },
                ) {
                    AnimatedContent(
                        index,
                        transitionSpec = { (fadeIn(tween(550)) + scaleIn(tween(900, easing = EASE_OUT), initialScale = 1.07f)) togetherWith fadeOut(tween(450)) },
                        label = "scene",
                    ) { i ->
                        val scene = scenes[i]
                        val time = remember { mutableFloatStateOf(stillAt ?: 0f) }
                        if (stillAt == null) {
                            LaunchedEffect(i == index) {
                                if (i != index) return@LaunchedEffect
                                var last = withFrameNanos { it }
                                while (true) {
                                    val now = withFrameNanos { it }
                                    val passed = ((now - last) / 1e9f).coerceAtMost(0.1f)
                                    last = now
                                    if (paused || held) continue
                                    time.floatValue += passed
                                    if (scene.seconds > 0f && i < scenes.lastIndex) {
                                        progress.floatValue = (time.floatValue / scene.seconds).coerceAtMost(1f)
                                        if (time.floatValue >= scene.seconds) go(i + 1)
                                    }
                                }
                            }
                        }
                        Box(Modifier.fillMaxSize()) {
                            // this year's decorations: bold on the opening and the New Year, faint behind the figures
                            ThemeArt(theme, { time.floatValue }, if (scene == Scene.INTRO) 1f else if (scene == Scene.NEW_YEAR || scene == Scene.SHORT) 0.55f else 0.2f)
                            SceneContent(
                                scene,
                                story,
                                clock = { time.floatValue },
                                onReplay = { run++; paused = false; go(1) },
                            )
                        }
                    }

                    // dark on the one light opening screen, white everywhere else
                    val top = if (theme.light && scenes[index] == Scene.INTRO) theme.ink else Color.White
                    // how far along, one bar per screen
                    Canvas(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp).fillMaxWidth().height(3.dp)) {
                        val gap = 4.dp.toPx()
                        val each = (size.width - gap * (scenes.size - 1)) / scenes.size
                        scenes.indices.forEach { n ->
                            val x = n * (each + gap)
                            drawRoundRect(top.copy(alpha = 0.22f), Offset(x, 0f), Size(each, size.height), CornerRadius(size.height))
                            val done = if (n < index || (n == index && n == scenes.lastIndex)) 1f else if (n == index) progress.floatValue else 0f
                            if (done > 0f) drawRoundRect(top, Offset(x, 0f), Size(each * done, size.height), CornerRadius(size.height))
                        }
                    }
                    Row(Modifier.padding(start = 18.dp, end = 12.dp, top = 28.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Words("Spent.", 17, spacing = -0.6f, color = top)
                            Words("Wrapped ${story.year}", 12, SEMI, color = top.copy(alpha = 0.65f))
                        }
                        Tool(if (muted) "volume-x" else "volume-2", if (muted) "Sound on" else "Sound off", top) { muted = !muted }
                        Tool(if (paused) "play" else "pause", if (paused) "Play" else "Pause", top) { paused = !paused }
                        Tool("x", "Close", top, onClose)
                    }
                }
            }
        }
    }
}

@Composable
private fun Tool(icon: String, label: String, ink: Color, onClick: () -> Unit) {
    Box(Modifier.spoken(label).size(34.dp).pressable(onClick, scaleTo = 0.88f).clip(CircleShape).background(ink.copy(alpha = 0.11f)), contentAlignment = Alignment.Center) {
        LucideIcon(icon, size = 16.dp, tint = ink, strokeWidth = 2.3f)
    }
}

/**
 * "Life of Riley" by Kevin MacLeod (CC BY 4.0), streamed from the website so the app stays small. It fades in, steps
 * aside for calls, and the story carries on silently if it cannot load.
 */
@Composable
private fun Music(playing: Boolean, muted: Boolean, run: Int) {
    val context = LocalContext.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var ready by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
        val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attributes).build()
        val media = MediaPlayer()
        runCatching {
            audio.requestAudioFocus(focus)
            media.setAudioAttributes(attributes)
            media.setDataSource("${BuildConfig.API_BASE}/wrapped-assets/music.mp3")
            media.isLooping = true
            media.setVolume(0f, 0f)
            media.setOnPreparedListener { ready = true }
            media.prepareAsync()
        }
        player = media
        onDispose {
            player = null
            runCatching { media.release() }
            runCatching { audio.abandonAudioFocusRequest(focus) }
        }
    }
    LaunchedEffect(ready, playing) {
        val media = player ?: return@LaunchedEffect
        if (!ready) return@LaunchedEffect
        runCatching { if (playing) media.start() else if (media.isPlaying) media.pause() }
    }
    LaunchedEffect(ready, muted, run) {
        val media = player ?: return@LaunchedEffect
        if (!ready) return@LaunchedEffect
        if (muted) {
            runCatching { media.setVolume(0f, 0f) }
            return@LaunchedEffect
        }
        for (step in 1..20) {
            runCatching { media.setVolume(0.75f * step / 20f, 0.75f * step / 20f) }
            delay(45)
        }
    }
    LaunchedEffect(run) { if (run > 0 && ready) runCatching { player?.seekTo(0) } }
}
