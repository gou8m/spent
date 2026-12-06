package app.spent.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** How long a popup may wait for its content before it opens with placeholders instead. */
private const val OPEN_WAIT_MS = 450L

/**
 * Whether a popup that loads what it shows should appear yet. It waits for the content, so it slides up at its
 * real height and nothing jumps while it moves; on a slow connection it stops waiting and opens with placeholders.
 * Once open it stays open.
 */
@Composable
fun readyToOpen(ready: Boolean): Boolean {
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(ready) {
        if (!ready) delay(OPEN_WAIT_MS)
        open = true
    }
    return open
}
