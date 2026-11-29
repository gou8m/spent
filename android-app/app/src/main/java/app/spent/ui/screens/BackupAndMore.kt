package app.spent.ui.screens

import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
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
            OptionCard(
                icon = "shield-check", kicker = "Backup", title = "A full copy of your data", text = null,
                button = if (busy) "Saving\u2026" else "Download backup", buttonIcon = "download",
                tone = OptionTone.Hero, onClick = { if (!busy) save.launch("spent-backup-${LocalDate.now()}.json") },
            )
            OptionCard(
                icon = "upload", kicker = null, title = "Restore from backup", text = "Replaces all your data with the file.",
                button = "Restore", buttonIcon = "upload", tone = OptionTone.Neutral,
                onClick = { pick.launch(arrayOf("application/json", "text/plain", "*/*")) },
            )
            OptionCard(
                icon = "triangle-alert", kicker = null, title = "Danger zone", text = "Resets everything to a fresh start. Back up first.",
                button = "Clear all data", buttonIcon = "trash-2", tone = OptionTone.Danger, onClick = { confirmClear = true },
            )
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

/** Where a notification points: the screen route for a website path, or null when there is no such screen. */
private fun routeFor(href: String): String? {
    val path = href.substringBefore('?')
    return when {
        path == "/dashboard" -> "home"
        path == "/transactions" -> "transactions"
        path == "/budgets" -> "budgets"
        path == "/goals" -> "goals"
        path == "/loans" -> "loans"
        path == "/recurring" -> "recurring"
        path == "/accounts" -> "accounts"
        path.startsWith("/people/") -> "party/" + android.net.Uri.encode(android.net.Uri.decode(path.removePrefix("/people/")))
        else -> null
    }
}

/**
 * The website's bell panel: "Notifications", a "Mark all read" pill, one card per alert tinted by its colour
 * (rose reads red, blue reads sky, the rest sit on the neutral surface), an unread dot, and "You're all caught up."
 * [onNavigate] receives the route a tapped card points to.
 */
@Composable
fun NotificationsScreen(container: AppContainer, onNavigate: (String) -> Unit = {}, onBack: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val boot = bootstrapData(container)
    var cleared by remember { mutableStateOf(setOf<String>()) }
    var clearing by remember { mutableStateOf(false) }
    val fresh = boot?.notifications.orEmpty()
    // The welcome note stays visible for this visit even after it is marked read.
    var welcome by remember { mutableStateOf<app.spent.data.AppNotification?>(null) }
    LaunchedEffect(fresh) { fresh.firstOrNull { it.id == "welcome" }?.let { welcome = it } }
    val all = fresh + listOfNotNull(welcome).filter { w -> fresh.none { it.id == w.id } }
    val list = all.filter { it.id !in cleared }
    val sky = if (c.isDark) Color(0xFF0F1D2B) else Color(0xFFC4E4FF)
    val skyText = if (c.isDark) Color(0xFFCFE8FF) else Color(0xFF123049)
    val skyText2 = if (c.isDark) Color(0xFFA9CBE8) else Color(0xFF26506F)

    // The welcome note is a one-off: marked read the first time the list is opened.
    LaunchedEffect(all.any { it.id == "welcome" }) {
        if (all.any { it.id == "welcome" }) container.repo.act("markNotificationsReadAction", listOf("welcome"))
    }

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            StackHeader("Notifications", onBack) {
                if (list.isNotEmpty()) {
                    Box(
                        Modifier.height(40.dp).clip(CircleShape).background(c.accentSubtle).pressable({
                            if (!clearing) {
                                clearing = true
                                scope.launch {
                                    val ids = all.map { it.id }
                                    container.repo.act("markNotificationsReadAction", ids)
                                    cleared = ids.toSet()
                                    clearing = false
                                }
                            }
                        }, scaleTo = 0.95f).padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(if (clearing) "Marking…" else "Mark all read", color = c.accentHover, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
        if (list.isEmpty()) {
            item { Text("You're all caught up.", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 40.dp)) }
        }
        items(list, key = { it.id }) { n ->
            val card = when (n.color) { "rose" -> c.expenseSubtle; "blue" -> sky; else -> c.surface2 }
            val title = when (n.color) { "rose" -> c.expense; "blue" -> skyText; else -> c.textPrimary }
            val body = when (n.color) { "rose" -> c.expense.copy(alpha = 0.8f); "blue" -> skyText2; else -> c.textSecondary }
            val dot = if (n.color == "rose") c.expense else c.accent
            val route = routeFor(n.href)
            Row(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(card)
                    .then(if (route != null) Modifier.pressable({ onNavigate(route) }, scaleTo = 0.99f) else Modifier).padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.surface), contentAlignment = Alignment.Center) { IconChip(n.icon, n.color, size = 32.dp, flat = true) }
                Column(Modifier.weight(1f)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(n.title, color = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (!n.read) Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
                    }
                    if (n.description.isNotBlank()) Text(n.description, color = body, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

/** The page tiles behind the Home menu button: every page that is not a bottom tab, A to Z, three across. */
@Composable
fun MenuSheet(onClose: () -> Unit, onPick: (String) -> Unit) {
    val c = Spent.colors
    app.spent.ui.components.SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            app.spent.ui.components.SheetTitleRow("Menu", onClose)
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    Triple("budgets", "Budgets", "calculator"),
                    Triple("calendar", "Calendar", "calendar-days"),
                    Triple("categories", "Categories", "tags"),
                    Triple("goals", "Goals", "target"),
                    Triple("recurring", "Recurring", "repeat"),
                    Triple("reports", "Reports", "file-text"),
                ).chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (route, label, icon) ->
                            Column(
                                Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(22.dp)).background(c.surface2).pressable({ onPick(route) }, scaleTo = 0.97f).padding(horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                            ) {
                                Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(c.surface), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 24.dp, tint = c.accent) }
                                Text(label, color = c.textPrimary, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}


private enum class OptionTone { Hero, Neutral, Danger }

/**
 * One of the three choices on Backup and restore. All three share one layout: a small icon tile, a title (and a line
 * of help), then a full-width pill button, so they sit in a steady rhythm and read as a set.
 */
@Composable
private fun OptionCard(icon: String, kicker: String?, title: String, text: String?, button: String, buttonIcon: String, tone: OptionTone, onClick: () -> Unit) {
    val c = Spent.colors
    val shape = RoundedCornerShape(26.dp)
    val bg = when (tone) { OptionTone.Hero -> Modifier.background(c.heroBrush, shape); OptionTone.Neutral -> Modifier.background(c.surface2, shape); OptionTone.Danger -> Modifier.background(c.expenseSubtle, shape) }
    val titleColor = when (tone) { OptionTone.Hero -> c.heroText; OptionTone.Neutral -> c.textPrimary; OptionTone.Danger -> c.expense }
    val textColor = when (tone) { OptionTone.Hero -> c.heroTextSecondary; OptionTone.Neutral -> c.textSecondary; OptionTone.Danger -> c.expense.copy(alpha = 0.85f) }
    val tileBg = when (tone) { OptionTone.Hero -> Color.White.copy(alpha = 0.2f); OptionTone.Neutral -> c.surface; OptionTone.Danger -> c.surface }
    val tileFg = when (tone) { OptionTone.Hero -> c.heroText; OptionTone.Neutral -> c.accent; OptionTone.Danger -> c.expense }
    val pillBg = when (tone) { OptionTone.Hero -> Color.White.copy(alpha = 0.2f); else -> c.surface }
    val pillFg = when (tone) { OptionTone.Hero -> c.heroText; OptionTone.Neutral -> c.textPrimary; OptionTone.Danger -> c.expense }
    Column(Modifier.fillMaxWidth().then(bg).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tileBg), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 22.dp, tint = tileFg) }
            Column(Modifier.weight(1f)) {
                if (kicker != null) Text(kicker, color = textColor, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                Text(title, color = titleColor, fontSize = if (tone == OptionTone.Hero) 20.sp else 17.sp, lineHeight = if (tone == OptionTone.Hero) 26.sp else 24.sp, fontWeight = if (tone == OptionTone.Hero) FontWeight.ExtraBold else FontWeight.Bold, letterSpacing = (-0.3).sp)
            }
        }
        if (text != null) Text(text, color = textColor, fontSize = 13.5.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 10.dp))
        Row(
            Modifier.padding(top = 16.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(18.dp)).background(pillBg).pressable(onClick, scaleTo = 0.97f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            LucideIcon(buttonIcon, size = 18.dp, tint = pillFg)
            Text(button, color = pillFg, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
        }
    }
}
