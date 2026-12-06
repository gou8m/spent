package app.spent.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf

/**
 * Counts the sheets and dialogs that are open, so swiping between tabs is ignored meanwhile. The screen behind is
 * only dimmed: blurring it redrew the whole app every frame while a popup moved. Each sheet or dialog calls
 * [OverlayMarker] once.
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
