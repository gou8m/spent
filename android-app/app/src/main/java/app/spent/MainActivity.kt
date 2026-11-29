package app.spent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.ui.MainShell
import app.spent.ui.screens.LoginScreen
import app.spent.ui.theme.Spent
import app.spent.ui.theme.SpentTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as SpentApp).container
        setContent {
            val mode by container.prefs.theme.collectAsStateWithLifecycle()
            val dark = when (mode) {
                "dark" -> true
                "light" -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            SpentTheme(darkTheme = dark) {
                Root(container)
            }
        }
    }
}

@Composable
private fun Root(container: AppContainer) {
    val session by container.session.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(Spent.colors.bg)) {
        Crossfade(targetState = session is Session.SignedIn, animationSpec = tween(300), label = "session") { signedIn ->
            if (signedIn) MainShell(container) else LoginScreen(container)
        }
    }
}
