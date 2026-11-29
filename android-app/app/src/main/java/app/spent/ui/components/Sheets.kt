package app.spent.ui.components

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

/**
 * A bottom sheet in the website's style: rounded top, soft background, content lifted above the keyboard.
 * It opens fully (no half-open stop), so forms never hide behind the gesture bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpentSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = Spent.colors
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = c.bg,
        scrimColor = c.overlay,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 6.dp).width(40.dp).height(5.dp).background(c.borderStrong, RoundedCornerShape(3.dp)))
        },
    ) {
        app.spent.ui.OverlayMarker()
        Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding(), horizontalAlignment = Alignment.Start) { content() }
    }
}
