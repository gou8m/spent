package app.spent.ui.components

import kotlinx.coroutines.launch
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import app.spent.ui.theme.LocalSpentColors
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.spent.ui.theme.Spent

/** The sheets that are open, the topmost last. */
private val openSheets = mutableListOf<(() -> Unit) -> Unit>()

/**
 * Slides the topmost sheet away and then runs [then] (which normally removes it). Removing a sheet directly makes
 * it vanish in one frame, so every close button, save and pick goes through here. With no sheet open, [then] just runs.
 */
fun closeSheet(then: () -> Unit) {
    openSheets.lastOrNull()?.invoke(then) ?: then()
}

/**
 * A bottom sheet in the website's style: rounded top, soft background, content lifted above the keyboard.
 * It opens fully (no half-open stop), so forms never hide behind the gesture bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpentSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = Spent.colors.onSheet()
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    DisposableEffect(state) {
        var closing = false
        val close: (() -> Unit) -> Unit = { then ->
            if (!closing) {
                closing = true
                scope.launch {
                    state.hide()
                    then()
                    // Still here a moment later means the sheet was meant to stay: bring it back.
                    withFrameNanos { }
                    withFrameNanos { }
                    state.show()
                    closing = false
                }
            }
        }
        openSheets.add(close)
        onDispose { openSheets.remove(close) }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = c.sheet,
        scrimColor = c.overlay,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 6.dp).width(40.dp).height(5.dp).background(c.borderStrong, RoundedCornerShape(3.dp)))
        },
    ) {
        app.spent.ui.OverlayMarker()
        // Inside a sheet, cards and insets take the sheet's own colours.
        CompositionLocalProvider(LocalSpentColors provides c) {
            Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding(), horizontalAlignment = Alignment.Start) { content() }
        }
    }
}
