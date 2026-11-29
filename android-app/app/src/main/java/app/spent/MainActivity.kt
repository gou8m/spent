package app.spent

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.spent.ui.screens.LegalPage
import app.spent.ui.screens.LegalPageScreen
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import app.spent.core.AppLock
import app.spent.platform.LaunchActions
import app.spent.ui.MainShell
import app.spent.ui.screens.GetStartedScreen
import app.spent.ui.screens.LockScreen
import app.spent.ui.screens.LoginScreen
import app.spent.ui.theme.Spent
import app.spent.ui.theme.SpentTheme
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

// FragmentActivity (a ComponentActivity) is needed for the system fingerprint / face prompt.
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SpentApp).container
        AppLock.onCreate(container.prefs.appLock.value && container.session.value is Session.SignedIn)
        if (savedInstanceState == null) {
            LaunchActions.handle(intent)
            app.spent.platform.AuthLinks.handle(intent)
        }

        // Show the system unlock prompt whenever the app is on screen, signed in and locked.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(AppLock.locked, container.session) { locked, session -> locked && session is Session.SignedIn }.collect { needed ->
                    if (needed) AppLock.prompt(this@MainActivity)
                }
            }
        }

        setContent {
            val mode by container.prefs.theme.collectAsStateWithLifecycle()
            val dark = when (mode) {
                "dark" -> true
                "light" -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            SpentTheme(darkTheme = dark) {
                Root(container, onUnlock = { AppLock.prompt(this@MainActivity) })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        LaunchActions.handle(intent)
        app.spent.platform.AuthLinks.handle(intent)
    }

    override fun onStart() {
        super.onStart()
        (application as SpentApp).container.let { AppLock.onStart(it.prefs.appLock.value) }
    }

    override fun onStop() {
        super.onStop()
        AppLock.onStop()
    }
}

@Composable
private fun Root(container: AppContainer, onUnlock: () -> Unit) {
    val session by container.session.collectAsStateWithLifecycle()
    val locked by AppLock.locked.collectAsStateWithLifecycle()
    val seen by container.prefs.onboardingSeen.collectAsStateWithLifecycle()
    val signedIn = session is Session.SignedIn
    var overlay by rememberSaveable { mutableStateOf<String?>(null) }
    var loginMode by rememberSaveable { mutableStateOf("signin") }
    val authLink by app.spent.platform.AuthLinks.pending.collectAsStateWithLifecycle()
    val sessionEnded by app.spent.platform.AuthLinks.sessionEnded.collectAsStateWithLifecycle()
    // Whoever is already signed in (an update, or a returning person) never sees the first-run slides.
    LaunchedEffect(signedIn) { if (signedIn) container.prefs.setOnboardingSeen() }
    val blur by androidx.compose.animation.core.animateDpAsState(if (app.spent.ui.Overlays.open.intValue > 0) 6.dp else 0.dp, tween(200), label = "overlayBlur")
    Box(Modifier.fillMaxSize().background(Spent.colors.bg)) {
        androidx.compose.animation.AnimatedContent(
            targetState = signedIn,
            modifier = Modifier.fillMaxSize().then(if (blur > 0.dp) Modifier.blur(blur) else Modifier),
            transitionSpec = {
                (fadeIn(tween(280, delayMillis = 60)) + androidx.compose.animation.scaleIn(tween(320, delayMillis = 60), initialScale = 0.97f)) togetherWith
                    (fadeOut(tween(160)) + androidx.compose.animation.scaleOut(tween(200), targetScale = 1.02f))
            },
            label = "session",
        ) { isIn ->
            if (isIn) MainShell(container) else if (!seen) GetStartedScreen(onDone = { container.prefs.setOnboardingSeen() }, signedIn = false) else androidx.compose.runtime.key(loginMode) { LoginScreen(container, onOpenGetStarted = { overlay = "get_started" }, onOpenLegal = { overlay = it.name }, startMode = loginMode) }
        }
        // In-app overlays opened from the login screen: the how-to guide and the legal pages. Never a browser.
        var shown by remember { mutableStateOf(overlay) }
        if (overlay != null) shown = overlay
        AnimatedVisibility(
            visible = overlay != null && !signedIn,
            enter = slideInVertically(tween(300)) { it / 6 } + fadeIn(tween(300)),
            exit = slideOutVertically(tween(300)) { it / 6 } + fadeOut(tween(300)),
        ) {
            val close = { overlay = null }
            BackHandler(onBack = close)
            Box(Modifier.fillMaxSize().background(Spent.colors.bg)) {
                if (shown == "get_started") GetStartedScreen(onDone = close, signedIn = false)
                else LegalPage.entries.firstOrNull { it.name == shown }
                    ?.let { LegalPageScreen(it, onBack = close, onOpen = { next -> overlay = next.name }) }
            }
        }
        // Session ended by the server, and the links from Spent's emails: full screens on top, never the browser.
        AnimatedVisibility(visible = sessionEnded && !signedIn && authLink == null, enter = fadeIn(tween(240)), exit = fadeOut(tween(200))) {
            BackHandler { app.spent.platform.AuthLinks.clearSessionEnded() }
            app.spent.ui.screens.SessionEndedScreen(
                onSignIn = { loginMode = "signin"; app.spent.platform.AuthLinks.clearSessionEnded() },
                onCreate = { loginMode = "signup"; app.spent.platform.AuthLinks.clearSessionEnded() },
            )
        }
        var shownLink by remember { mutableStateOf(authLink) }
        if (authLink != null) shownLink = authLink
        AnimatedVisibility(
            visible = authLink != null,
            enter = slideInVertically(tween(300)) { it / 6 } + fadeIn(tween(300)),
            exit = slideOutVertically(tween(300)) { it / 6 } + fadeOut(tween(300)),
        ) {
            val link = shownLink
            val finish = { app.spent.platform.AuthLinks.done() }
            BackHandler(onBack = finish)
            if (link != null) {
                if (link.kind == "reset") {
                    app.spent.ui.screens.ResetPasswordScreen(container, link.token, onForgot = { loginMode = "forgot"; finish() }, onDone = { loginMode = "signin"; finish() })
                } else {
                    app.spent.ui.screens.VerifyLinkScreen(container, link.kind == "verify-change", link.token, onDone = finish)
                }
            }
        }
        if (locked && signedIn) LockScreen(onUnlock)
        app.spent.ui.screens.SplashOverlay()
    }
}
