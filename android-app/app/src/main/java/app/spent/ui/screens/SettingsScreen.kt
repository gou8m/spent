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
fun SettingsScreen(container: AppContainer, onProfile: () -> Unit, onPreferences: () -> Unit, onBackup: () -> Unit, onAbout: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val user = bootstrapData(container)?.user

    Column(
        Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp).padding(bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenTitle("Settings")
        SurfaceCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(56.dp).background(c.accent, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                    Text((user?.name ?: "?").take(1).uppercase(), color = c.textOnAccent, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column {
                    Text(user?.name ?: "", color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text(user?.email ?: "", color = c.textSecondary, fontSize = 14.sp, maxLines = 1)
                }
            }
        }
        SectionLabel("Account", Modifier.padding(start = 4.dp, top = 6.dp))
        GroupCard {
            NavRow("user-round", "Profile", onProfile)
            RowDivider()
            NavRow("sliders-horizontal", "Preferences", onPreferences)
        }
        SectionLabel("Data", Modifier.padding(start = 4.dp, top = 6.dp))
        GroupCard { NavRow("shield", "Backup and restore", onBackup) }
        SectionLabel("Help and support", Modifier.padding(start = 4.dp, top = 6.dp))
        GroupCard {
            NavRow("circle-help", "How to use", { open(context, "$SITE/get-started") })
            RowDivider()
            NavRow("info", "About", onAbout)
        }
        Box(Modifier.padding(top = 6.dp)) { SecondaryButton("Sign out", { scope.launch { container.signOut() } }, Modifier.fillMaxWidth(), icon = "log-out", destructive = true) }
        Text("Spent. · Version ${BuildConfig.VERSION_NAME}", color = c.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterHorizontally))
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

    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).padding(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StackHeader("Profile", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            GroupCard {
                NavRow("user-round", "Name", { sheet = "name" }, value = user?.name)
                RowDivider()
                NavRow("cake", "Birthday", { sheet = "birthday" }, value = user?.dateOfBirth?.toLocalDate()?.fmtLong() ?: "Add")
                RowDivider()
                NavRow("phone", "Phone", { sheet = "phone" }, value = user?.phone ?: "Add")
                RowDivider()
                NavRow("mail", "Email", { sheet = "email" }, value = user?.email)
                RowDivider()
                NavRow("key-round", "Password", { sheet = "password" })
            }
            if (user?.pendingEmail != null) Text("Waiting for you to confirm ${user.pendingEmail}. Open the link we emailed.", color = c.textSecondary, fontSize = 13.sp)
        }
    }

    when (sheet) {
        "name" -> TextEditSheet("Name", "Your name", user?.name.orEmpty(), { sheet = null }) { repo.act("updateNameAction", it.trim()) }
        "phone" -> TextEditSheet("Phone", "Phone number (optional)", user?.phone.orEmpty(), { sheet = null }, KeyboardType.Phone) { repo.act("updatePhoneAction", it.trim()) }
        "email" -> TextEditSheet("Change email", "New email", "", { sheet = null }, KeyboardType.Email) { repo.act("requestEmailChangeAction", mapOf("newEmail" to it.trim())) }
        "password" -> PasswordSheet(container, onClose = { sheet = null })
        "birthday" -> BirthdaySheet(container, user, onClose = { sheet = null })
    }
}

@Composable
private fun PasswordSheet(container: AppContainer, onClose: () -> Unit) {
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

@Composable
fun PreferencesScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val user = bootstrapData(container)?.user
    val theme by container.prefs.theme.collectAsStateWithLifecycle()
    var pendingCurrency by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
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

    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).padding(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StackHeader("Preferences", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionLabel("Primary currency")
            ChipFlow {
                app.spent.data.CURRENCY_CODES.forEach { code ->
                    SelectChip(code, user?.currency == code, { if (user?.currency != code) pendingCurrency = code })
                }
            }
            val left = 3 - (user?.currencyChangeCount ?: 0)
            Text("Amounts are not converted. $left ${if (left == 1) "change" else "changes"} left.", color = c.textSecondary, fontSize = 12.5.sp)
            if (error != null) Text(error!!, color = c.expense, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            SectionLabel("Theme", Modifier.padding(top = 6.dp))
            Segmented(listOf("system" to "System", "light" to "Light", "dark" to "Dark"), theme, { container.prefs.setTheme(it) })
            SectionLabel("Alerts", Modifier.padding(top = 6.dp))
            GroupCard {
                rows.forEachIndexed { i, (meta, icon) ->
                    val (key, title, caption) = meta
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
                    if (i < rows.lastIndex) RowDivider()
                }
            }
        }
    }

    pendingCurrency?.let { code ->
        FormSheet(
            "Change currency to $code?",
            onClose = { pendingCurrency = null },
            onSave = {
                scope.launch {
                    val problem = container.repo.act("updateCurrencyAction", code)
                    if (problem != null) error = problem
                    pendingCurrency = null
                }
            },
            saveLabel = "Change to $code",
            height = 300,
        ) { Text("Your amounts are not converted. This can only be changed a few times in all.", color = c.textSecondary, fontSize = 14.sp) }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = Spent.colors
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).padding(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StackHeader("About", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.fillMaxWidth().background(c.heroBrush, RoundedCornerShape(28.dp)).padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Spent.", color = c.heroText, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp)
                Text("Version ${BuildConfig.VERSION_NAME}", color = c.heroTextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Accounts, budgets, goals and bills in one calm place.", color = c.heroTextSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            GroupCard {
                NavRow("file-text", "Terms of service", { open(context, "$SITE/terms") })
                RowDivider()
                NavRow("shield-check", "Privacy policy", { open(context, "$SITE/privacy") })
                RowDivider()
                NavRow("scale", "Acceptable use", { open(context, "$SITE/acceptable-use") })
                RowDivider()
                NavRow("mail", "Contact", { open(context, "$SITE/contact") })
            }
            Text(
                "Spent is not connected to any bank, card, UPI app or account aggregator. Everything you see is what you entered.",
                color = c.textSecondary,
                fontSize = 13.5.sp,
            )
        }
    }
}
