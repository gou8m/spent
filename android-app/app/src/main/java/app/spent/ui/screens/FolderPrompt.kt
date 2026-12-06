package app.spent.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.data.remindedAfterAsking
import app.spent.data.shouldAskForFolder
import app.spent.platform.BackupFolder
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.closeSheet
import app.spent.ui.theme.Spent
import java.time.LocalDate
import kotlinx.coroutines.delay

/**
 * Asks politely for a folder for backup files: once after install (after the notifications question), and if the
 * answer was no, only again on a month's last working day.
 */
@Composable
fun BackupFolderPrompt(container: AppContainer, enabled: Boolean) {
    val c = Spent.colors
    val context = LocalContext.current
    var show by remember { mutableStateOf(false) }

    // Any answer counts, including backing out of the system chooser: no second ask until the monthly reminder.
    fun answered() {
        val prefs = container.prefs
        prefs.folderReminderMonth = remindedAfterAsking(LocalDate.now(), prefs.folderReminderMonth)
        prefs.folderAsked = true
    }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { folder ->
        if (folder != null) BackupFolder.keep(context, container.prefs, folder)
        answered()
    }

    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        // One question at a time: notifications first.
        while (!container.prefs.notificationsAsked) delay(1_000)
        delay(2_000)
        val prefs = container.prefs
        show = shouldAskForFolder(LocalDate.now(), BackupFolder.current(context, prefs) != null, prefs.folderAsked, prefs.folderReminderMonth)
    }

    if (show) {
        SpentSheet(onDismiss = { show = false; answered() }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Choose a folder for backups?", color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Spent saves your backup files there and opens them when you restore. Pick or create a folder, for example Documents › Spent. Nothing else on your phone becomes visible to Spent.",
                    color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp,
                )
                PrimaryButton("Choose folder", { closeSheet { show = false; choose.launch(null) } })
                SecondaryButton("Not now", { closeSheet { show = false; answered() } }, Modifier.fillMaxWidth())
            }
        }
    }
}
