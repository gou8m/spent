package app.spent.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import app.spent.core.ApiException
import app.spent.ui.components.BackHeader
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.pressable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SpentSheet
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.BuildConfig
import app.spent.data.User
import app.spent.data.fmtLong
import app.spent.data.toLocalDate
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.DateField
import app.spent.ui.components.FormSheet
import app.spent.ui.components.GroupCard
import app.spent.ui.components.NavRow
import app.spent.ui.components.PillField
import app.spent.ui.components.ScreenTitle
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.Segmented
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.SelectChip
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.ToggleRow
import app.spent.ui.components.RowDivider
import app.spent.ui.theme.Spent
import java.time.LocalDate
import kotlinx.coroutines.launch

private const val SITE = "https://www.spentonline.in"

private fun open(context: android.content.Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
fun SettingsScreen(
    container: AppContainer,
    onProfile: () -> Unit,
    onPreferences: () -> Unit,
    onContact: () -> Unit,
    onBackup: () -> Unit,
    onAbout: () -> Unit,
    onHowToUse: () -> Unit,
    onMenu: () -> Unit,
) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val user = bootstrapData(container)?.user
    var passwordOpen by remember { mutableStateOf(false) }
    var statementOpen by remember { mutableStateOf(false) }
    val since = user?.createdAt?.toLocalDate()?.let { java.time.format.DateTimeFormatter.ofPattern("MMM yyyy", java.util.Locale.ENGLISH).format(it) }

    Column(
        Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp).padding(top = 28.dp, bottom = 150.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Settings", color = c.accentHover, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, modifier = Modifier.weight(1f))
            SquareIconButton("menu", "Menu", onMenu)
        }
        Column(Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface2)) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(64.dp).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c.accent.copy(alpha = 0.78f), c.accentHover)), RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                    Text((user?.name ?: "?").take(1).uppercase(), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column(Modifier.weight(1f)) {
                    Text(user?.name ?: "", color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(user?.email ?: "", color = c.textSecondary, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (since != null) {
                Row(Modifier.fillMaxWidth().background(c.accentSubtle).padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(7.dp).background(c.accent, CircleShape))
                    Text("Member since $since", color = c.accentHover, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        SettingsHeading("Account")
        GroupCard {
            NavRow("user-round", "Profile", onProfile)
            RowDivider()
            NavRow("sliders-horizontal", "Preferences", onPreferences)
            RowDivider()
            NavRow("mail", "Email and phone", onContact)
            RowDivider()
            NavRow("key-round", "Password", { passwordOpen = true })
        }
        SettingsHeading("Data")
        GroupCard {
            NavRow("shield", "Backup and restore", onBackup)
            RowDivider()
            NavRow("file-text", "Download statement", { statementOpen = true })
        }
        SettingsHeading("Help and support")
        GroupCard {
            NavRow("share-2", "Share app", {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, "Spent.").putExtra(Intent.EXTRA_TEXT, "I track my money with Spent, a calm and simple app. Try it: https://spentonline.in")
                runCatching { context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }, chevron = false)
            RowDivider()
            NavRow("circle-help", "How to use", onHowToUse)
            RowDivider()
            NavRow("info", "About", onAbout)
        }
        Box(Modifier.padding(top = 28.dp)) { SecondaryButton("Sign out", { scope.launch { container.signOut() } }, Modifier.fillMaxWidth(), icon = "log-out", destructive = true) }
        Text("Spent. · Version ${BuildConfig.VERSION_NAME}", color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp).align(Alignment.CenterHorizontally))
    }
    if (passwordOpen) PasswordSheet(container, onClose = { passwordOpen = false })
    if (statementOpen) StatementSheet(container, onClose = { statementOpen = false })
}

@Composable
private fun SettingsHeading(text: String) {
    Text(text.uppercase(), color = Spent.colors.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp, modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp))
}

/** The PDF statement: pick a period, and the file is saved wherever the person chooses. */
@Composable
private fun StatementSheet(container: AppContainer, onClose: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var range by remember { mutableStateOf("last-month") }
    var from by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1)) }
    var to by remember { mutableStateOf(LocalDate.now()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val today = LocalDate.now()
    val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH)
    val period: Pair<LocalDate, LocalDate>? = when (range) {
        "last-month" -> today.minusMonths(1).let { it.withDayOfMonth(1) to it.withDayOfMonth(it.lengthOfMonth()) }
        "3-months" -> today.minusMonths(3) to today
        "6-months" -> today.minusMonths(6) to today
        else -> if (from > to) null else from to to
    }
    val tooLong = range == "custom" && period != null && java.time.temporal.ChronoUnit.DAYS.between(period.first, period.second) > 366
    val problem = if (range == "custom" && period == null) "The start date must be before the end date" else if (tooLong) "Choose a range of one year or less" else null
    val query = "/api/v1/statement?range=$range" + if (range == "custom") "&from=$from&to=$to" else ""
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        error = null
        scope.launch {
            try {
                val bytes = container.api.download(query)
                withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } }
                onClose()
            } catch (e: ApiException) {
                error = e.message
            } catch (e: Exception) {
                error = "Could not save the file."
            }
            busy = false
        }
    }
    FormSheet(
        "Download statement",
        onClose,
        onSave = { if (problem == null && period != null) save.launch("spent-statement-${period.first}-to-${period.second}.pdf") },
        saveLabel = "Download PDF",
        saving = busy,
        error = error ?: problem,
        height = 560,
    ) {
        Text("A PDF of your transactions with totals, where the money went and a per-account summary.", color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Period")
            ChipFlow {
                listOf("last-month" to "Last month", "3-months" to "Last 3 months", "6-months" to "Last 6 months", "custom" to "Date range").forEach { (v, l) ->
                    SelectChip(l, range == v, { range = v })
                }
            }
        }
        if (range == "custom") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DateField("From", from, { from = it }, Modifier.weight(1f))
                DateField("To", to, { to = it }, Modifier.weight(1f))
            }
        }
        if (period != null && problem == null) {
            Text("${fmt.format(period.first)} \u2013 ${fmt.format(period.second)}", color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().background(c.surface2, RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 12.dp))
        }
    }
}

/** Email and phone, as on the website's "Email and phone" page. */
@Composable
fun ContactScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val user = bootstrapData(container)?.user
    var sheet by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        BackHeader("Email and phone", onBack, Modifier.padding(top = 20.dp))
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            ContactCard("mail", "Email", user?.email.orEmpty(), { sheet = "email" }) {
                if (user?.pendingEmail != null) {
                    Row {
                        Text("Verification pending for ${user.pendingEmail} \u2014 ", color = c.accentHover, fontSize = 13.sp)
                        Text("cancel", color = c.accentHover, fontSize = 13.sp, textDecoration = TextDecoration.Underline, modifier = Modifier.pressable({ scope.launch { container.repo.act("cancelEmailChangeAction") } }, scaleTo = 0.95f))
                    }
                }
            }
            ContactCard("phone", "Phone", user?.phone?.takeIf { it.isNotBlank() } ?: "Not added", { sheet = "phone" }) {}
        }
    }
    when (sheet) {
        "email" -> TextEditSheet("Change email", "New email", user?.pendingEmail.orEmpty(), { sheet = null }, KeyboardType.Email) { container.repo.act("requestEmailChangeAction", mapOf("newEmail" to it.trim())) }
        "phone" -> TextEditSheet("Phone", "Phone number (optional)", user?.phone.orEmpty(), { sheet = null }, KeyboardType.Phone) { container.repo.act("updatePhoneAction", it.trim()) }
    }
}

@Composable
private fun ContactCard(icon: String, label: String, value: String, onEdit: () -> Unit, initial: String? = null, nameFirst: Boolean = false, extra: @Composable () -> Unit) {
    val c = Spent.colors
    val gradient = androidx.compose.ui.graphics.Brush.linearGradient(listOf(c.accent.copy(alpha = 0.78f), c.accentHover))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface2).padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(52.dp).background(gradient, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
            if (initial != null) Text(initial, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold) else LucideIcon(icon, size = 24.dp, tint = Color.White)
        }
        Column(Modifier.weight(1f)) {
            Text(label, color = c.textPrimary, fontSize = if (nameFirst) 16.sp else 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, color = c.textSecondary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            extra()
        }
        Box(Modifier.size(36.dp).clip(CircleShape).background(c.surface).pressable(onEdit, scaleTo = 0.9f), contentAlignment = Alignment.Center) { LucideIcon("square-pen", size = 16.dp, tint = c.textSecondary) }
    }
}

/** One text value edited in a small sheet; `action` returns an error message, or null when saved. */
@Composable
private fun TextEditSheet(
    title: String,
    label: String,
    initial: String,
    onClose: () -> Unit,
    keyboard: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
    action: suspend (String) -> String?,
) {
    val scope = rememberCoroutineScope()
    var value by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    FormSheet(
        title,
        onClose,
        onSave = {
            saving = true
            scope.launch {
                val problem = action(value)
                saving = false
                if (problem != null) error = problem else onClose()
            }
        },
        saving = saving,
        error = error,
        height = 340,
    ) { PillField(label, value, { value = it }, keyboardType = keyboard, password = password) }
}

@Composable
fun ProfileScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    val user = bootstrapData(container)?.user
    var sheet by remember { mutableStateOf<String?>(null) }
    val repo = container.repo

    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        BackHeader("Profile", onBack, Modifier.padding(top = 20.dp))
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            ContactCard("user", user?.name.orEmpty(), user?.email.orEmpty(), { sheet = "name" }, initial = (user?.name ?: "?").take(1).uppercase(), nameFirst = true) {}
            ContactCard("cake", "Birthday", user?.dateOfBirth?.toLocalDate()?.fmtLong() ?: "Not added", { sheet = "birthday" }) {}
        }
    }

    when (sheet) {
        "name" -> TextEditSheet("Name", "Your name", user?.name.orEmpty(), { sheet = null }) { repo.act("updateNameAction", it.trim()) }
        "birthday" -> BirthdaySheet(container, user, onClose = { sheet = null })
    }
}

@Composable
fun PasswordSheet(container: AppContainer, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    FormSheet(
        "Change password",
        onClose,
        onSave = {
            saving = true
            scope.launch {
                val problem = container.repo.act("changePasswordAction", mapOf("currentPassword" to current, "newPassword" to next))
                saving = false
                if (problem != null) error = problem else onClose()
            }
        },
        saving = saving,
        error = error,
        height = 460,
    ) {
        PillField("Current password", current, { current = it }, password = true)
        PillField("New password", next, { next = it }, password = true)
        Text("At least 8 characters, with upper and lower case letters, a number and a symbol.", color = Spent.colors.textSecondary, fontSize = 12.5.sp)
    }
}

@Composable
private fun BirthdaySheet(container: AppContainer, user: User?, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var date by remember { mutableStateOf(user?.dateOfBirth?.toLocalDate() ?: LocalDate.now().minusYears(25)) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    FormSheet(
        "Birthday",
        onClose,
        onSave = {
            saving = true
            scope.launch {
                val problem = container.repo.act("updateBirthdayAction", date.toString())
                saving = false
                if (problem != null) error = problem else onClose()
            }
        },
        saving = saving,
        error = error,
        height = 380,
    ) {
        DateField("Date of birth", date, { date = it })
        Text("Spent is for people aged 18 or over. You can change this a limited number of times.", color = Spent.colors.textSecondary, fontSize = 12.5.sp)
    }
}

private val CURRENCY_NAMES = mapOf(
    "USD" to "US Dollar", "EUR" to "Euro", "GBP" to "British Pound", "INR" to "Indian Rupee", "JPY" to "Japanese Yen", "CAD" to "Canadian Dollar",
    "AUD" to "Australian Dollar", "CHF" to "Swiss Franc", "CNY" to "Chinese Yuan", "SGD" to "Singapore Dollar", "AED" to "UAE Dirham",
    "BRL" to "Brazilian Real", "MXN" to "Mexican Peso", "ZAR" to "South African Rand", "KRW" to "South Korean Won",
)

@Composable
fun PreferencesScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val user = bootstrapData(container)?.user
    val theme by container.prefs.theme.collectAsStateWithLifecycle()
    var pendingCurrency by remember { mutableStateOf<String?>(null) }
    var currencyMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var alerts by remember(user) {
        mutableStateOf(
            mapOf(
                "notifyBills" to (user?.notifyBills ?: true),
                "notifyBudgets" to (user?.notifyBudgets ?: true),
                "notifyGoals" to (user?.notifyGoals ?: true),
                "notifyHolidays" to (user?.notifyHolidays ?: true),
                "notifyLoans" to (user?.notifyLoans ?: true),
            ),
        )
    }
    val rows = listOf(
        Triple("notifyBills", "Bills", "Due and overdue bills") to "receipt",
        Triple("notifyBudgets", "Budgets", "Close to or over a limit") to "piggy-bank",
        Triple("notifyGoals", "Goals", "Goal progress and dates") to "target",
        Triple("notifyHolidays", "Holidays", "Festivals and holidays") to "calendar-days",
        Triple("notifyLoans", "Loans", "Repay-by dates") to "handshake",
    )
    val remaining = 3 - (user?.currencyChangeCount ?: 0)
    val code = user?.currency ?: container.userCurrency()
    val currencyName = CURRENCY_NAMES[code] ?: code

    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 160.dp)) {
        BackHeader("Preferences", onBack, Modifier.padding(top = 20.dp))
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp)) {
            Box {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 70.dp).clip(RoundedCornerShape(22.dp)).background(c.surface2).then(if (remaining > 0) Modifier.pressable({ currencyMenu = true }, scaleTo = 0.99f) else Modifier).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(c.surface), contentAlignment = Alignment.Center) { LucideIcon("coins", size = 22.dp, tint = c.accent) }
                    Column(Modifier.weight(1f)) {
                        Text("$currencyName ($code)", color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (remaining <= 0) "Locked, no changes left" else "$remaining change${if (remaining == 1) "" else "s"} left", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                    if (remaining > 0) LucideIcon("chevron-down", size = 18.dp, tint = c.textSecondary)
                }
                DropdownMenu(expanded = currencyMenu, onDismissRequest = { currencyMenu = false }, containerColor = c.surface) {
                    CURRENCY_NAMES.forEach { (k, name) ->
                        DropdownMenuItem(
                            text = { Text("$k — $name", color = c.textPrimary, fontWeight = if (k == code) FontWeight.Bold else FontWeight.SemiBold) },
                            onClick = { currencyMenu = false; if (k != code) pendingCurrency = k },
                        )
                    }
                }
            }
            Text("Amounts are not converted. 3 changes in total.", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 8.dp))
            if (error != null) Text(error!!, color = c.expense, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))

            PrefHeading("Theme")
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface2).padding(8.dp)) {
                ThemeSwitch(theme) { container.prefs.setTheme(it) }
            }

            PrefHeading("Alerts")
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface2)) {
                rows.forEachIndexed { i, (meta, icon) ->
                    val (key, title, caption) = meta
                    if (i > 0) RowDivider()
                    ToggleRow(
                        title,
                        caption,
                        alerts[key] == true,
                        { on ->
                            val next = alerts + (key to on)
                            alerts = next
                            scope.launch {
                                val problem = container.repo.act("updateNotificationPrefsAction", next)
                                if (problem != null) {
                                    alerts = alerts + (key to !on)
                                    error = problem
                                }
                            }
                        },
                        icon = icon,
                    )
                }
            }
        }
    }

    pendingCurrency?.let { next ->
        val after = remaining - 1
        SpentSheet(onDismiss = { pendingCurrency = null }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Change primary currency?", color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("Switch to ${CURRENCY_NAMES[next] ?: next} ($next). Existing amounts are not converted, and you will have $after change${if (after == 1) "" else "s"} left.", color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp)
                PrimaryButton("Yes, proceed", {
                    saving = true
                    scope.launch {
                        val problem = container.repo.act("updateCurrencyAction", next)
                        saving = false
                        if (problem != null) error = problem
                        pendingCurrency = null
                    }
                }, Modifier.fillMaxWidth(), loading = saving)
                SecondaryButton("No, cancel", { pendingCurrency = null }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun PrefHeading(text: String) {
    Text(text.uppercase(), color = Spent.colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp, modifier = Modifier.padding(top = 24.dp, bottom = 10.dp))
}

/** System, Light, Dark: a white track holding a green pill that slides under the chosen one. */
@Composable
private fun ThemeSwitch(theme: String, onPick: (String) -> Unit) {
    val c = Spent.colors
    val options = listOf(Triple("system", "System", "monitor"), Triple("light", "Light", "sun"), Triple("dark", "Dark", "moon"))
    val index = options.indexOfFirst { it.first == theme }.coerceAtLeast(0)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(c.surface).padding(4.dp)) {
        val slot = maxWidth / 3
        val x by animateDpAsState(slot * index, spring(dampingRatio = 0.75f, stiffness = 500f), label = "themePill")
        Box(Modifier.offset(x = x).width(slot).fillMaxHeight().clip(CircleShape).background(c.accent))
        Row(Modifier.fillMaxSize()) {
            options.forEach { (value, label, icon) ->
                val on = value == theme
                Row(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).pressable({ onPick(value) }, scaleTo = 0.97f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    LucideIcon(icon, size = 16.dp, tint = if (on) c.textOnAccent else c.textPrimary)
                    Text(label, color = if (on) c.textOnAccent else c.textPrimary, fontSize = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = Spent.colors
    val context = LocalContext.current
    val links = listOf(
        Triple("file-text", "Terms of service", "$SITE/terms"),
        Triple("shield-check", "Privacy policy", "$SITE/privacy"),
        Triple("scale", "Acceptable use", "$SITE/acceptable-use"),
        Triple("mail", "Contact", "$SITE/contact"),
    )
    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 160.dp)) {
        BackHeader("About", onBack, Modifier.padding(top = 20.dp))
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.heroBrush).padding(24.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Spent.", color = c.heroText, fontSize = 44.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp)
                    Text("Version ${BuildConfig.VERSION_NAME}", color = c.heroText, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).padding(horizontal = 14.dp, vertical = 6.dp))
                }
                Box(Modifier.padding(top = 20.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.2f)))
                Text("Accounts, budgets, goals and bills in one calm place.", color = c.heroTextSecondary, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 16.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                links.forEach { (icon, label, url) ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface2).pressable({ open(context, url) }, scaleTo = 0.985f).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(c.surface), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 22.dp, tint = c.accent) }
                        Text(label, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        LucideIcon("chevron-right", size = 20.dp, tint = c.textSecondary)
                    }
                }
            }
            AboutSection("What Spent asks for") {
                AboutTile("user", "Name", "So Spent can greet you.")
                AboutTile("mail", "Email", "To sign in and to reach you.")
                AboutTile("calendar-days", "Date of birth", "Spent is for people aged 18 or over, and it can wish you a happy birthday.")
                AboutTile("pen-line", "Phone (optional)", "Only if you want to add it.")
                Text(
                    "No bank login. No access to your SMS, contacts, location, camera or card numbers. Spent never asks for a permission on your phone to track your spending.",
                    color = c.accentHover, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 2.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.accentSubtle).padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            AboutSection("Set up in three steps") {
                AboutTile("landmark", "1. Bank account", "Add the account name and what is in it today. From then on, every payment you make or receive goes in as a transaction.")
                AboutTile("credit-card", "2. Credit card", "Add the card name, its limit and how much of the limit you have already used. Spent works out what is left.")
                AboutTile("wallet", "3. Cash", "Add the cash you have in hand. Spend it, and add each spend like any other.")
                Row(Modifier.padding(top = 2.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.warningSubtle).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.surface), contentAlignment = Alignment.Center) { LucideIcon("triangle-alert", size = 22.dp, tint = c.warning) }
                    Column {
                        Text("Do not miss a transaction", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Spent only knows what you tell it. One missed payment makes a balance wrong, and that leads to confusion. Add each one when it happens: spending, income, and money moved between your own accounts.", color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
            AboutSection("Everything else you can do") {
                AboutTile("target", "Budgets and goals", "Set a limit for a category, or save towards something.")
                AboutTile("chart-pie", "Reports", "See where your money went, by week, month or year.")
                AboutTile("repeat", "Repeating bills", "Rent, salary and subscriptions are added on their day.")
                AboutTile("calendar-days", "Calendar", "Bills, due dates and holidays in one place.")
                AboutTile("handshake", "Loans", "Money you lent or borrowed, with or without interest. Loans from long ago, or outside Spent, can be added too.")
                AboutTile("users", "People", "A separate chat for each person, shop or bank, with every payment between you.")
                AboutTile("users", "Groups (split)", "Split a trip or a dinner. See who owes whom and settle up.")
                AboutTile("download", "Your data", "Download a backup or a PDF statement any time, and restore from a file.")
            }
            AboutSection("Manual, for now") {
                Text(
                    "Spent is not connected to any bank, card, UPI app or account aggregator. Everything you see is what you entered. If connecting to banks is ever added, it would be optional and would ask you first.",
                    color = c.textSecondary, fontSize = 14.sp, lineHeight = 23.sp,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface2).padding(16.dp),
                )
            }
            Text(
                buildAnnotatedString {
                    append("Ideas or problems? Write to ")
                    pushStringAnnotation("mail", "mailto:help@spentonline.in")
                    withStyle(SpanStyle(color = c.accent, fontWeight = FontWeight.Bold)) { append("help@spentonline.in") }
                    pop()
                    append(".")
                },
                color = c.textSecondary, fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp).pressable({ open(context, "mailto:help@spentonline.in") }, scaleTo = 0.99f),
            )
        }
    }
}

@Composable
private fun AboutSection(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title.uppercase(), color = Spent.colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp, modifier = Modifier.padding(bottom = 2.dp))
        content()
    }
}

@Composable
private fun AboutTile(icon: String, title: String, text: String) {
    val c = Spent.colors
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface2).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.accent), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 22.dp, tint = c.textOnAccent) }
        Column(Modifier.weight(1f)) {
            Text(title, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Text(text, color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
