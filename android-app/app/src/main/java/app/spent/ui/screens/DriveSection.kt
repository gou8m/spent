package app.spent.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.platform.DriveAccess
import app.spent.platform.DriveBackup
import app.spent.platform.DriveException
import app.spent.platform.DriveFile
import app.spent.ui.components.FormSheet
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.card
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

private val CHOICES = listOf("daily" to "Daily", "weekly" to "Weekly", "monthly" to "Monthly", "off" to "Never")

/**
 * Backup to the person's own Google Drive, kept as simple as a chat app's: how often (Daily, Weekly, Monthly or Never),
 * Back up now, and Restore. Which copies are kept, and for how long, is decided inside.
 */
@Composable
fun DriveSection(container: AppContainer, onMessage: (String) -> Unit, onRestoreText: (String) -> Unit) {
    val c = Spent.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = container.prefs
    val userId = bootstrapData(container)?.user?.id
    var frequency by remember { mutableStateOf(prefs.driveFrequency.takeIf { prefs.driveUserId == null || prefs.driveUserId == userId } ?: "off") }
    var lastAt by remember { mutableStateOf(prefs.driveLastAt) }
    var problem by remember { mutableStateOf(prefs.driveLastError) }
    var needsAccess by remember { mutableStateOf(prefs.driveNeedsAccess) }
    var busy by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }
    var files by remember { mutableStateOf<List<DriveFile>?>(null) }
    var token by remember { mutableStateOf<String?>(null) }
    // What to do once Google's consent screen is answered.
    var afterConsent by remember { mutableStateOf<((String) -> Unit)?>(null) }

    fun refreshState() {
        lastAt = prefs.driveLastAt
        problem = prefs.driveLastError
        needsAccess = prefs.driveNeedsAccess
    }

    fun turnOn(choice: String, accessToken: String) {
        frequency = choice
        prefs.driveFrequency = choice
        prefs.driveUserId = userId
        if (prefs.driveSinceDay == 0L) prefs.driveSinceDay = LocalDate.now().toEpochDay()
        DriveBackup.schedule(context, choice)
        busy = true
        scope.launch {
            val failed = DriveBackup.run(context, token = accessToken, manual = true)
            busy = false
            refreshState()
            onMessage(failed ?: "Backed up to Google Drive.")
        }
    }

    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val next = afterConsent
        afterConsent = null
        val granted = if (result.resultCode == android.app.Activity.RESULT_OK) DriveBackup.tokenFrom(context, result.data) else null
        if (granted != null && next != null) next(granted) else onMessage("Google Drive was not allowed, so nothing was backed up.")
    }

    /** Gets a Drive token (asking Google's consent screen first time) and then continues with it. */
    fun withAccess(next: (String) -> Unit) {
        scope.launch {
            try {
                when (val a = DriveBackup.access(context)) {
                    is DriveAccess.Ready -> next(a.token)
                    is DriveAccess.Consent -> {
                        afterConsent = next
                        consent.launch(IntentSenderRequest.Builder(a.pending.intentSender).build())
                    }
                }
            } catch (e: DriveException) {
                onMessage(e.message ?: "Could not reach Google Drive.")
            }
        }
    }

    fun choose(choice: String) {
        choosing = false
        if (choice == "off") {
            frequency = "off"
            prefs.driveFrequency = "off"
            DriveBackup.schedule(context, "off")
        } else withAccess { turnOn(choice, it) }
    }

    fun openRestore() {
        withAccess { t ->
            token = t
            busy = true
            scope.launch {
                files = try {
                    DriveBackup.copies(context, t)
                } catch (e: DriveException) {
                    onMessage(e.message ?: "Could not read Google Drive.")
                    null
                }
                busy = false
                if (files?.isEmpty() == true) {
                    files = null
                    onMessage("No backups in Google Drive yet.")
                }
            }
        }
    }

    Column(Modifier.fillMaxWidth().card(RoundedCornerShape(26.dp)).padding(vertical = 6.dp)) {
        DriveRow("cloud", "Back up to Google Drive", CHOICES.first { it.first == frequency }.second, { choosing = true })
        Box(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(1.dp).background(c.divider))
        DriveRow("cloud-upload", if (busy) "Backing up…" else "Back up now", null, { if (!busy) withAccess { turnOn(frequency.takeIf { it != "off" } ?: "daily", it) } })
        Box(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(1.dp).background(c.divider))
        DriveRow("history", "Restore from Google Drive", null, { if (!busy) openRestore() })
        val status = when {
            needsAccess -> "Google Drive access was removed. Choose how often again to allow it."
            problem != null -> "Last backup failed: $problem"
            lastAt > 0 -> "Last backup: ${whenText(lastAt)}"
            else -> null
        }
        if (status != null) Text(status, color = if (needsAccess || problem != null) c.expense else c.textSecondary, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp).padding(top = 6.dp, bottom = 10.dp))
    }

    if (choosing) {
        FormSheet("Back up to Google Drive", onClose = { choosing = false }, onSave = { choosing = false }, saveLabel = "Done", height = 470) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CHOICES.forEach { (key, label) ->
                    Row(Modifier.fillMaxWidth().height(52.dp).pressable({ choose(key) }, scaleTo = 0.98f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(24.dp).clip(CircleShape).background(if (frequency == key) c.accent else c.surface3), contentAlignment = Alignment.Center) {
                            if (frequency == key) Box(Modifier.size(10.dp).clip(CircleShape).background(c.textOnAccent))
                        }
                        Text(label, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text("Copies go to a folder called Spent in your own Google Drive. Spent can only see the files it makes.", color = c.textSecondary, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 10.dp))
            }
        }
    }

    files?.let { list ->
        FormSheet("Restore from Google Drive", onClose = { files = null }, onSave = { files = null }, saveLabel = "Close", height = 600) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                list.forEach { f ->
                    Row(Modifier.fillMaxWidth().height(56.dp).pressable({
                        val t = token ?: return@pressable
                        files = null
                        busy = true
                        scope.launch {
                            try {
                                onRestoreText(DriveBackup.read(t, f.id))
                            } catch (e: DriveException) {
                                onMessage(e.message ?: "Could not read that backup.")
                            }
                            busy = false
                        }
                    }, scaleTo = 0.98f), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(f.title(), color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("${f.size / 1024 + 1} KB", color = c.textSecondary, fontSize = 12.sp)
                        }
                        LucideIcon("chevron-right", size = 18.dp, tint = c.textSecondary)
                    }
                }
            }
        }
    }
}

/** One row: the icon sits in a tile centred against the whole row, with the value (if any) at the right. */
@Composable
private fun DriveRow(icon: String, label: String, value: String?, onClick: () -> Unit) {
    val c = Spent.colors
    Row(Modifier.fillMaxWidth().height(64.dp).pressable(onClick, scaleTo = 0.99f).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 20.dp, tint = c.accent) }
        Text(label, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (value != null) Text(value, color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        LucideIcon("chevron-right", size = 18.dp, tint = c.textSecondary)
    }
}

private fun whenText(millis: Long): String {
    val at = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val day = at.toLocalDate()
    val time = at.format(DateTimeFormatter.ofPattern("HH:mm"))
    return when (day) {
        LocalDate.now() -> "today, $time"
        LocalDate.now().minusDays(1) -> "yesterday, $time"
        else -> "${day.format(DateTimeFormatter.ofPattern("d MMM"))}, $time"
    }
}
