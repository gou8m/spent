package app.spent.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.pressable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.core.ApiException
import app.spent.ui.components.EmptyState
import app.spent.ui.components.FormSheet
import app.spent.ui.components.HeroCard
import app.spent.ui.components.IconChip
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.theme.Spent
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Download a full backup to a file you choose, restore from one, or start over. Same file format as the website. */
@Composable
fun BackupScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val email = bootstrapData(container)?.user?.email.orEmpty()
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            try {
                val json = container.api.query("backup").toString()
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) } }
                message = "Backup saved."
            } catch (e: ApiException) {
                message = e.message
            } catch (e: Exception) {
                message = "Could not save the file."
            }
            busy = false
        }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) { runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull() }
            if (text.isNullOrBlank()) message = "That file could not be read." else pendingRestore = text
        }
    }

    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).padding(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StackHeader("Backup & restore", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            HeroCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LucideIcon("shield-check", size = 20.dp, tint = c.heroTextSecondary)
                        Text("Backup", color = c.heroTextSecondary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("A full copy of your data", color = c.heroText, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
                    Row(
                        Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(18.dp)).pressable({ if (!busy) save.launch("spent-backup-${LocalDate.now()}.json") }, scaleTo = 0.98f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        LucideIcon("download", size = 18.dp, tint = c.heroText)
                        Text(if (busy) "Saving…" else "Download backup", color = c.heroText, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
            SurfaceCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Restore from backup", color = c.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Replaces all your data with the file.", color = c.textSecondary, fontSize = 13.5.sp)
                    SecondaryButton("Restore", { pick.launch(arrayOf("application/json", "text/plain", "*/*")) }, Modifier.fillMaxWidth(), icon = "upload", onCard = true)
                }
            }
            SurfaceCard(color = c.expenseSubtle) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Danger zone", color = c.expense, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Resets everything to a fresh start. Back up first.", color = c.expense.copy(alpha = 0.85f), fontSize = 13.5.sp)
                    SecondaryButton("Clear all data", { confirmClear = true }, Modifier.fillMaxWidth(), destructive = true, onCard = true)
                }
            }
            if (message != null) Text(message!!, color = c.textSecondary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    pendingRestore?.let { text ->
        var saving by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        FormSheet(
            "Replace all current data?",
            onClose = { pendingRestore = null },
            onSave = {
                saving = true
                scope.launch {
                    val problem = container.repo.act("restoreBackupAction", text)
                    saving = false
                    if (problem != null) error = problem else {
                        pendingRestore = null
                        message = "Backup restored."
                    }
                }
            },
            saveLabel = "Restore",
            saving = saving,
            error = error,
            height = 320,
        ) { Text("Everything you have now (accounts, transactions, budgets, goals, recurring items, loans) is replaced by this file. It cannot be undone.", color = c.textSecondary, fontSize = 14.sp) }
    }
    if (confirmClear) {
        var typed by remember { mutableStateOf("") }
        var saving by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        FormSheet(
            "Clear all data?",
            onClose = { confirmClear = false },
            onSave = {
                if (!typed.trim().equals(email, ignoreCase = true)) return@FormSheet run { error = "Type your email to confirm" }
                saving = true
                scope.launch {
                    val problem = container.repo.act("clearAllDataAction")
                    saving = false
                    if (problem != null) error = problem else {
                        confirmClear = false
                        message = "All data cleared."
                    }
                }
            },
            saveLabel = "Clear data",
            saving = saving,
            error = error,
            height = 400,
        ) {
            Text("This deletes all your data and cannot be undone.", color = c.textSecondary, fontSize = 14.sp)
            PillField("Type your email to confirm", typed, { typed = it }, placeholder = email)
        }
    }
}

/** Alerts the server worked out (bills due, budgets near their limit, loans due), newest first. */
@Composable
fun NotificationsScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val boot = bootstrapData(container)
    val list = boot?.notifications.orEmpty()
    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            StackHeader("Notifications", onBack) {
                if (list.any { !it.read }) {
                    SecondaryButton("Mark read", { scope.launch { container.repo.act("markNotificationsReadAction", list.map { it.id }) } })
                }
            }
        }
        if (list.isEmpty()) item { EmptyState("bell", "You are all caught up", "Bills, budgets and loans that need a look show up here.") }
        items(list, key = { it.id }) { n ->
            SurfaceCard(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconChip(n.icon, n.color, size = 44.dp)
                    Column(Modifier.weight(1f)) {
                        Text(n.title, color = c.textPrimary, fontSize = 15.sp, fontWeight = if (n.read) FontWeight.SemiBold else FontWeight.ExtraBold)
                        if (n.description.isNotBlank()) Text(n.description, color = c.textSecondary, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

/** The list of places behind the Home menu button. */
@Composable
fun MenuSheet(onClose: () -> Unit, onPick: (String) -> Unit) {
    val c = Spent.colors
    app.spent.ui.components.SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Menu", color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            listOf(
                Triple("budgets", "Budgets", "piggy-bank"),
                Triple("goals", "Goals", "target"),
                Triple("recurring", "Recurring", "repeat"),
                Triple("calendar", "Calendar", "calendar"),
                Triple("reports", "Reports", "chart-pie"),
                Triple("categories", "Categories", "tag"),
                Triple("notifications", "Notifications", "bell"),
            ).forEach { (route, label, icon) ->
                SurfaceCard(onClick = { onPick(route) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        IconChip(icon, "emerald", size = 42.dp)
                        Text(label, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Suppress("unused")
private val keepHeight = Modifier.height(0.dp)
