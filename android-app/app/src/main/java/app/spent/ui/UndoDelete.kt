package app.spent.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.data.SaveResult
import app.spent.data.Transaction
import app.spent.data.restorePayload
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The entry that was just deleted and can still be put back. */
object DeletedUndo {
    var pending by mutableStateOf<Transaction?>(null)
        private set

    fun offer(transaction: Transaction) {
        pending = transaction
    }

    fun clear() {
        pending = null
    }
}

private const val SHOWN_MS = 7000L

/** "Deleted · Undo", floating above the bottom bar for a few seconds. */
@Composable
fun UndoDeleteBar(container: AppContainer, modifier: Modifier = Modifier, onRestored: () -> Unit) {
    val c = Spent.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pending = DeletedUndo.pending
    // Kept while the bar slides away, so its words do not vanish first.
    val last = remember { arrayOfNulls<Transaction>(1) }
    if (pending != null) last[0] = pending
    LaunchedEffect(pending) {
        if (pending != null) {
            delay(SHOWN_MS)
            DeletedUndo.clear()
        }
    }
    DisposableEffect(Unit) { onDispose { DeletedUndo.clear() } }
    AnimatedVisibility(
        visible = pending != null,
        modifier = modifier,
        enter = slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(200)),
        exit = slideOutVertically(tween(220)) { it / 2 } + fadeOut(tween(160)),
    ) {
        val shown = last[0] ?: return@AnimatedVisibility
        Row(
            Modifier.fillMaxWidth().shadow(12.dp, RoundedCornerShape(20.dp)).background(c.textPrimary, RoundedCornerShape(20.dp)).padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("${shown.title} deleted", color = c.bg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(
                "Undo",
                color = c.bg,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.pressable({
                    val entry = DeletedUndo.pending ?: return@pressable
                    // Cleared first, so a second tap cannot add it twice.
                    DeletedUndo.clear()
                    val app = context.applicationContext
                    scope.launch {
                        val message = when (val r = container.repo.createTransaction(entry.restorePayload())) {
                            is SaveResult.Saved -> "Transaction restored"
                            is SaveResult.Queued -> "Saved on this phone. It will be restored when you are online."
                            is SaveResult.Failed -> r.message
                        }
                        android.widget.Toast.makeText(app, message, android.widget.Toast.LENGTH_SHORT).show()
                        onRestored()
                    }
                }, scaleTo = 0.95f).padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
    }
}
