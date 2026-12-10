package app.spent.ui.wrapped

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.core.AppLock
import app.spent.data.WrappedStory
import app.spent.ui.components.pressable
import kotlin.coroutines.cancellation.CancellationException

/** Wrapped, full screen inside the app. The back gesture or the cross closes it. */
@Composable
fun WrappedViewer(container: AppContainer, onClose: () -> Unit) {
    val close by rememberUpdatedState(onClose)
    // A dialog draws above the lock screen, so it must go away when the app locks.
    val locked by AppLock.locked.collectAsStateWithLifecycle()
    LaunchedEffect(locked) { if (locked) close() }

    var story by remember { mutableStateOf<WrappedStory?>(null) }
    var failed by remember { mutableStateOf(false) }
    var over by remember { mutableStateOf(false) } // the server says there is nothing to show now
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        failed = false
        over = false
        try {
            story = container.repo.wrappedStory()
            over = story == null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
    }

    Dialog(onDismissRequest = { close() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        SideEffect {
            view.keepScreenOn = true
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
        val loaded = story
        if (loaded != null) {
            WrappedPlayer(loaded, onClose = { close() })
        } else {
            Box(Modifier.fillMaxSize().background(Color(0xFF0B0E1C)), contentAlignment = Alignment.Center) {
                if (over) {
                    Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Words("Wrapped isn't open right now", 20, align = TextAlign.Center)
                        Words("It runs from 30 December to 31 January.", 14, REGULAR, color = Color(0xFFB9BFD8), align = TextAlign.Center)
                        Words("Close", 14, color = INK, modifier = Modifier.padding(top = 8.dp).pressable({ close() }).clip(CircleShape).background(Color.White).padding(horizontal = 24.dp, vertical = 11.dp))
                    }
                } else if (failed) {
                    Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Words("Couldn't open your Wrapped", 20, align = TextAlign.Center)
                        Words("Check your internet and try again.", 14, REGULAR, color = Color(0xFFB9BFD8), align = TextAlign.Center)
                        Words("Try again", 14, color = INK, modifier = Modifier.padding(top = 8.dp).pressable({ attempt++ }).clip(CircleShape).background(Color.White).padding(horizontal = 24.dp, vertical = 11.dp))
                        Words("Close", 14, SEMI, modifier = Modifier.pressable({ close() }).padding(12.dp))
                    }
                } else {
                    CircularProgressIndicator(color = Color(0xFF7C9BFF))
                }
            }
        }
    }
}
