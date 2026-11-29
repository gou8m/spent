package app.spent

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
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
        if (savedInstanceState == null) LaunchActions.handle(intent)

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
    // Whoever is already signed in (an update, or a returning person) never sees the first-run slides.
    LaunchedEffect(signedIn) { if (signedIn) container.prefs.setOnboardingSeen() }
    Box(Modifier.fillMaxSize().background(Spent.colors.bg)) {
        Crossfade(targetState = signedIn, animationSpec = tween(300), label = "session") { isIn ->
            if (isIn) MainShell(container) else if (!seen) GetStartedScreen(onDone = { container.prefs.setOnboardingSeen() }, signedIn = false) else LoginScreen(container)
        }
        if (locked && signedIn) LockScreen(onUnlock)
    }
}
