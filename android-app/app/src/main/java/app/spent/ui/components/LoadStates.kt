package app.spent.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.theme.Spent

const val NO_CONNECTION = "No connection. Check your internet and try again."

/** Nothing could be loaded and there is nothing saved to show: say so, and offer to try again. */
@Composable
fun LoadFailed(message: String?, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    EmptyState("circle-alert", "Couldn't load", message ?: NO_CONNECTION, modifier) {
        PrimaryButton("Try again", onRetry, Modifier.padding(horizontal = 20.dp), icon = "rotate-cw")
    }
}

/** A short line with its own "Try again", for a part of a screen or a sheet. */
@Composable
fun RetryNote(text: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val c = Spent.colors
    Row(
        modifier.fillMaxWidth().card(RoundedCornerShape(18.dp)).padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text, color = c.textSecondary, fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(
            "Try again", color = c.accent, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.pressable(onRetry, scaleTo = 0.95f).padding(horizontal = 10.dp, vertical = 12.dp),
        )
    }
}

/** Figures are on screen but the last refresh failed, so they may be old. */
@Composable
fun StaleBanner(offline: Boolean, refreshing: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val c = Spent.colors
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.warningSubtle).padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LucideIcon(if (offline) "wifi-off" else "circle-alert", size = 18.dp, tint = c.warning)
        Text(
            (if (offline) "Offline." else "Couldn't refresh.") + " These figures may be out of date.",
            color = c.warning, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
        )
        Text(
            if (refreshing) "Retrying…" else "Retry", color = c.warning, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.pressable({ if (!refreshing) onRetry() }, scaleTo = 0.95f).padding(horizontal = 10.dp, vertical = 12.dp),
        )
    }
}
