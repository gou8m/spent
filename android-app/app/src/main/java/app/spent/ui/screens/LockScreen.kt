package app.spent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.PrimaryButton
import app.spent.ui.theme.Spent

/** Covers the whole app while it is locked. It swallows every touch so nothing underneath can be used. */
@Composable
fun LockScreen(onUnlock: () -> Unit) {
    val c = Spent.colors
    Box(
        Modifier.fillMaxSize().background(c.bg).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(88.dp).clip(RoundedCornerShape(26.dp)).background(c.accentSubtle), contentAlignment = Alignment.Center) {
                LucideIcon("lock", size = 36.dp, tint = c.accent)
            }
            Text("Spent is locked", color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text("Use your fingerprint, face or screen lock to open it.", color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp)
            PrimaryButton("Unlock", onUnlock, Modifier.padding(top = 8.dp))
        }
    }
}
