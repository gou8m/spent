package app.spent.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf

/**
 * Counts the sheets and dialogs that are open. While any is open the screen behind is blurred, like the
 * website's `backdrop-blur` behind every popup. Each sheet or dialog calls [OverlayMarker] once.
 */
object Overlays {
    val open = mutableIntStateOf(0)
}

@Composable
fun OverlayMarker() {
    DisposableEffect(Unit) {
        Overlays.open.intValue += 1
        onDispose { Overlays.open.intValue = (Overlays.open.intValue - 1).coerceAtLeast(0) }
    }
}
