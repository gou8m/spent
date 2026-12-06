package app.spent.ui.screens

import app.spent.ui.components.spoken
import app.spent.ui.components.closeSheet
import app.spent.data.currencySymbol
import androidx.compose.ui.draw.shadow
import app.spent.data.CURRENCY_NAMES
import app.spent.ui.components.card
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.style.TextAlign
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
import app.spent.ui.components.WebMenu
import androidx.compose.ui.layout.onSizeChanged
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

private fun open(context: android.content.Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
fun SettingsScreen(
    container: AppContainer,
    onProfile: () -> Unit,
    onPreferences: () -> Unit,
    onBackup: () -> Unit,
    onAbout: () -> Unit,
    onHowToUse: () -> Unit,
    onMenu: () -> Unit,
    onCategories: () -> Unit = {},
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
            Text("Settings", color = c.textPrimary, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, modifier = Modifier.weight(1f))
            SquareIconButton("menu", "Menu", onMenu)
        }
        BootstrapNotice(container, Modifier.padding(top = 16.dp), "your profile")
        Column(Modifier.padding(top = 16.dp).fillMaxWidth().card(RoundedCornerShape(22.dp))) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                UserAvatar(user?.avatar ?: "avatar-1", user?.name.orEmpty(), 64.dp)
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(user?.name ?: "", color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (user?.verified == true) LucideIcon("badge-check", size = 14.dp, tint = c.accent, strokeWidth = 2.25f)
                    }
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
            NavRow("layout-grid", "Categories", onCategories)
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
            NavRow("bug", "Report a problem", { runCatching { context.startActivity(app.spent.platform.CrashLog.reportIntent(context)) } })
            RowDivider()
            NavRow("info", "About", onAbout)
        }
        Box(Modifier.padding(top = 28.dp)) { SecondaryButton("Sign out", { container.signOut() }, Modifier.fillMaxWidth(), icon = "log-out", destructive = true) }
        Text("Version ${BuildConfig.VERSION_NAME}", color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally))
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
internal fun StatementSheet(container: AppContainer, onClose: () -> Unit) {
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
                closeSheet(onClose)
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
        saveIcon = "download",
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
            Text("${fmt.format(period.first)} \u2013 ${fmt.format(period.second)}", color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().card(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 12.dp))
        }
    }
}

/** A saved detail as a card: a gradient tile, the label and value, and a pencil button (web FieldRow with a tile). */
@Composable
private fun FieldRowCard(
    label: String,
    value: String,
    onEdit: (() -> Unit)?,
    tile: @Composable () -> Unit,
    lockedNote: String? = null,
    extra: @Composable () -> Unit,
) {
    val c = Spent.colors
    Row(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        GradientTile(52.dp) { tile() }
        Column(Modifier.weight(1f)) {
            Text(label, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, color = c.textSecondary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            extra()
        }
        if (onEdit != null) {
            Box(Modifier.spoken("Edit").size(36.dp).clip(CircleShape).background(c.surface3).pressable(onEdit, scaleTo = 0.9f), contentAlignment = Alignment.Center) { LucideIcon("square-pen", size = 16.dp, tint = c.textSecondary) }
        } else if (lockedNote != null) {
            Text(lockedNote, color = c.textMuted, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EmailDialog(container: AppContainer, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var value by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    FormDialog(
        "Change email",
        onClose,
        onSave = {
            error = null
            val email = value.trim().lowercase()
            if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email)) {
                error = "Enter a valid email"
                return@FormDialog
            }
            saving = true
            scope.launch {
                val problem = container.repo.act("requestEmailChangeAction", mapOf("newEmail" to email))
                saving = false
                if (problem != null) {
                    error = problem
                } else {
                    toast(context, "Verification link sent to $email")
                    closeSheet(onClose)
                }
            }
        },
        description = "We'll send a verification link to the new address. Your sign-in email won't change until you click it.",
        saveLabel = "Send link",
        saving = saving,
    ) { PillField("New email", value, { value = it }, placeholder = "you@example.com", keyboardType = KeyboardType.Email, error = error) }
}

@Composable
private fun PhoneDialog(container: AppContainer, initial: String, currency: String, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var value by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    FormDialog(
        if (initial.isNotBlank()) "Change phone" else "Add phone",
        onClose,
        onSave = {
            error = null
            saving = true
            scope.launch {
                val problem = container.repo.act("updatePhoneAction", value.trim())
                saving = false
                if (problem != null) {
                    error = problem
                } else {
                    toast(context, if (value.trim().isNotEmpty()) "Phone saved" else "Phone removed")
                    closeSheet(onClose)
                }
            }
        },
        description = "Optional. Leave it empty to remove it.",
        saving = saving,
        saveEnabled = value != initial,
    ) { PillField("Phone number", value, { value = it }, placeholder = if (currency == "INR") "+91 99999 99999" else "+ …", keyboardType = KeyboardType.Phone, error = error) }
}

/** Profile: the picture, name, email, phone and birthday in one place, and the danger zone with Delete account. */
@Composable
fun ProfileScreen(container: AppContainer, onBack: () -> Unit, onBackup: () -> Unit = {}) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val user = bootstrapData(container)?.user
    var sheet by remember { mutableStateOf<String?>(null) }
    var pickerOpen by remember { mutableStateOf(false) }
    var cancelling by remember { mutableStateOf(false) }
    val dob = user?.dateOfBirth?.toLocalDate()
    val dobLocked = dob != null && (user?.dobChangeCount ?: 0) >= 1

    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 160.dp)) {
        BackHeader("Profile", onBack, Modifier.padding(top = 20.dp))
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp)) {
            BootstrapNotice(container, Modifier.padding(bottom = 12.dp), "your profile")
            // The picture, and who it is
            Row(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box {
                    Box(Modifier.pressable({ pickerOpen = true }, scaleTo = 0.93f)) { UserAvatar(user?.avatar ?: "avatar-1", user?.name.orEmpty(), 64.dp) }
                    Box(
                        Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp).size(24.dp).background(c.surface, CircleShape).border(2.dp, c.surface2, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { LucideIcon("camera", size = 12.dp, tint = c.textSecondary, strokeWidth = 2.25f) }
                    DropdownMenu(expanded = pickerOpen, onDismissRequest = { pickerOpen = false }, containerColor = c.surface) {
                        Column(Modifier.width(256.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("CHOOSE AN ICON", color = c.textMuted, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
                            AVATAR_PRESETS.chunked(5).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { p ->
                                        val on = (user?.avatar ?: "avatar-1") == p.id
                                        Box(
                                            Modifier.clip(RoundedCornerShape(16.dp)).border(2.dp, if (on) c.accent else Color.Transparent, RoundedCornerShape(16.dp)).padding(2.dp).pressable({
                                                pickerOpen = false
                                                scope.launch {
                                                    val problem = container.repo.act("updateAvatarPresetAction", p.id)
                                                    if (problem != null) toast(context, problem)
                                                }
                                            }, scaleTo = 0.9f),
                                        ) { UserAvatar(p.id, user?.name.orEmpty(), 36.dp) }
                                    }
                                }
                            }
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(user?.name.orEmpty(), color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(user?.email.orEmpty(), color = c.textSecondary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            ProfileHeading("Details")
            GroupCard {
                ProfileRow("user-round", "Name", user?.name.orEmpty(), onClick = { sheet = "name" })
                RowDivider()
                ProfileRow("mail", "Email", user?.email.orEmpty(), onClick = { sheet = "email" })
                RowDivider()
                ProfileRow("phone", "Phone", user?.phone?.takeIf { it.isNotBlank() } ?: "Not added", onClick = { sheet = "phone" })
                RowDivider()
                ProfileRow(
                    "cake", "Birthday",
                    dob?.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH)) ?: "Not added",
                    onClick = if (dobLocked) null else ({ sheet = "birthday" }),
                    note = if (dobLocked) "Changed once" else null,
                )
            }
            if (user?.pendingEmail != null) {
                Row(Modifier.padding(start = 4.dp, top = 10.dp)) {
                    Text("Verification pending for ${user.pendingEmail} \u2014 ", color = c.accentHover, fontSize = 13.sp, lineHeight = 18.sp)
                    Text(
                        "cancel", color = c.accentHover, fontSize = 13.sp, lineHeight = 18.sp, textDecoration = TextDecoration.Underline,
                        modifier = Modifier.pressable({
                            if (!cancelling) {
                                cancelling = true
                                scope.launch {
                                    val problem = container.repo.act("cancelEmailChangeAction")
                                    cancelling = false
                                    toast(context, problem ?: "Email change cancelled")
                                }
                            }
                        }, scaleTo = 0.95f),
                    )
                }
            }

            ProfileHeading("Danger zone")
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.expenseSubtle).padding(20.dp)) {
                Text("Delete account", color = c.expense, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text("Removes your account and everything in it for good. Back up first.", color = c.expense.copy(alpha = 0.85f), fontSize = 13.5.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 4.dp))
                Box(Modifier.padding(top = 14.dp)) { SecondaryButton("Delete account", { sheet = "delete" }, Modifier.fillMaxWidth(), destructive = true, onCard = true) }
            }
        }
    }

    when (sheet) {
        "name" -> NameDialog(container, user?.name.orEmpty(), onClose = { sheet = null })
        "email" -> EmailDialog(container, onClose = { sheet = null })
        "phone" -> PhoneDialog(container, user?.phone.orEmpty(), user?.currency ?: container.userCurrency(), onClose = { sheet = null })
        "birthday" -> BirthdayDialog(container, user, onClose = { sheet = null })
        "delete" -> DeleteAccountSheet(container, user?.email.orEmpty(), onClose = { sheet = null }, onBackup = { sheet = null; onBackup() })
    }
}

@Composable
private fun ProfileHeading(text: String) {
    Text(text.uppercase(), color = Spent.colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp, modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 10.dp))
}

/** One detail on the Profile page: icon, label, the value on the right, and a chevron (or a small note when it is locked). */
@Composable
private fun ProfileRow(icon: String, label: String, value: String, onClick: (() -> Unit)?, note: String? = null) {
    val c = Spent.colors
    Row(
        Modifier.fillMaxWidth().height(52.dp).then(if (onClick != null) Modifier.pressable(onClick, scaleTo = 0.99f) else Modifier).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LucideIcon(icon, size = 22.dp, tint = c.accent)
        Text(label, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        if (onClick != null) LucideIcon("chevron-right", size = 19.dp, tint = c.textSecondary) else if (note != null) Text(note, color = c.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Delete account: what goes, an offer to back up first, a typed confirmation, and two equal buttons. */
@Composable
internal fun DeleteAccountSheet(container: AppContainer, email: String, onClose: () -> Unit, onBackup: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    var typed by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var immediate by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val matches = typed.trim().equals(email, ignoreCase = true) && email.isNotEmpty()
    SpentSheet(onDismiss = { if (!busy) onClose() }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(24.dp)).background(c.expenseSubtle), contentAlignment = Alignment.Center) { LucideIcon("trash-2", size = 32.dp, tint = c.expense) }
            Text("Delete your account?", color = c.textPrimary, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp))
            Text(if (immediate) "This removes your account and everything in it now, on this phone and on our servers. It cannot be undone." else "Your account closes today and is removed after 30 days. Sign in within 30 days to restore it, or remove it sooner.", color = c.textSecondary, fontSize = 14.sp, lineHeight = 21.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))

            Column(Modifier.padding(top = 20.dp).fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 8.dp)) {
                listOf("Accounts and balances", "Transactions, budgets and goals", "Loans, people and groups", "Your sign-in on every device").forEachIndexed { i, line ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(22.dp).background(c.expenseSubtle, CircleShape), contentAlignment = Alignment.Center) { LucideIcon("x", size = 12.dp, tint = c.expense, strokeWidth = 3f) }
                        Text(line, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Row(
                Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.accentSubtle).pressable(onBackup, scaleTo = 0.98f).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon("shield", size = 20.dp, tint = c.accentHover) }
                Column(Modifier.weight(1f)) {
                    Text("Download a backup first", color = c.accentHover, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Keep a copy of your data.", color = c.accentHover.copy(alpha = 0.8f), fontSize = 12.sp, lineHeight = 16.sp)
                }
                LucideIcon("chevron-right", size = 18.dp, tint = c.accentHover)
            }

            Row(Modifier.padding(top = 12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to "In 30 days", true to "Delete now").forEach { (now, label) ->
                    val on = immediate == now
                    Box(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(16.dp)).background(if (on) c.accent else c.surface3).pressable({ if (!busy) immediate = now }, scaleTo = 0.97f),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, color = if (on) c.textOnAccent else c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                }
            }

            Column(Modifier.padding(top = 20.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Type your email to confirm")
                PillField(null, typed, { typed = it; error = null }, placeholder = email, keyboardType = KeyboardType.Email, error = error)
            }

            Row(Modifier.padding(top = 20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(18.dp)).background(c.surface3).pressable({ if (!busy) closeSheet(onClose) }, scaleTo = 0.97f), contentAlignment = Alignment.Center) {
                    Text("Cancel", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(18.dp)).background(c.expense.copy(alpha = if (matches && !busy) 1f else 0.4f)).pressable({
                        if (matches && !busy) {
                            busy = true
                            scope.launch {
                                val problem = container.repo.act("deleteMyAccountAction", mapOf("confirmEmail" to typed.trim(), "now" to immediate))
                                if (problem != null) {
                                    busy = false
                                    error = problem
                                } else {
                                    closeSheet(onClose)
                                    container.signOut()
                                }
                            }
                        }
                    }, scaleTo = 0.97f),
                    contentAlignment = Alignment.Center,
                ) {
                    if (busy) androidx.compose.material3.CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
                    else Text(if (immediate) "Delete now" else "Delete account", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun NameDialog(container: AppContainer, initial: String, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var value by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    FormDialog(
        "Edit name",
        onClose,
        onSave = {
            error = null
            val name = value.trim()
            if (name.isEmpty()) {
                error = "Name is required"
                return@FormDialog
            }
            saving = true
            scope.launch {
                val problem = container.repo.act("updateNameAction", name)
                saving = false
                if (problem != null) {
                    error = problem
                } else {
                    toast(context, "Name updated")
                    closeSheet(onClose)
                }
            }
        },
        saving = saving,
    ) { PillField("Display name", value, { value = it }, error = error) }
}

/** Change password (web change-password-dialog.tsx): current, new and confirm. */
@Composable
fun PasswordSheet(container: AppContainer, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var currentError by remember { mutableStateOf<String?>(null) }
    var nextError by remember { mutableStateOf<String?>(null) }
    var confirmError by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val c = Spent.colors
    val email = bootstrapData(container)?.user?.email.orEmpty()
    var forgotBusy by remember { mutableStateOf(false) }
    var forgotSent by remember { mutableStateOf(false) }
    FormDialog(
        "Change password",
        onClose,
        saveLabel = "Update password",
        onSave = {
            currentError = null
            nextError = null
            confirmError = null
            if (current.isEmpty()) {
                currentError = "Enter your current password"
                return@FormDialog
            }
            if (next.length < 8 || !next.any { it.isUpperCase() } || !next.any { it.isLowerCase() } || !next.any { it.isDigit() } || next.all { it.isLetterOrDigit() }) {
                nextError = "Use at least 8 characters with upper and lower case letters, a number and a symbol"
                return@FormDialog
            }
            if (next != confirm) {
                confirmError = "Passwords don't match"
                return@FormDialog
            }
            saving = true
            scope.launch {
                val problem = container.repo.act("changePasswordAction", mapOf("currentPassword" to current, "newPassword" to next))
                saving = false
                if (problem != null) {
                    currentError = problem
                } else {
                    toast(context, "Password updated")
                    closeSheet(onClose)
                }
            }
        },
        saving = saving,
    ) {
        PillField(
            "Current password", current, { current = it; currentError = null }, password = true, placeholder = "Enter current password", error = currentError,
            contentType = androidx.compose.ui.autofill.ContentType.Password,
            labelAction = {
                Text(
                    if (forgotBusy) "Sending…" else if (forgotSent) "Link sent" else "Forgot password?",
                    color = c.accentHover, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).pressable({
                        if (forgotBusy || forgotSent || email.isEmpty()) return@pressable
                        forgotBusy = true
                        scope.launch {
                            // The same email link the website sends; it opens right here in the app.
                            val problem = try {
                                val r = container.api.accountStep("forgot", mapOf("email" to email))
                                r["error"]?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                            } catch (e: app.spent.core.ApiException) {
                                e.message
                            }
                            forgotBusy = false
                            if (problem == null) {
                                forgotSent = true
                                toast(context, "Reset link sent to $email")
                            } else {
                                currentError = problem
                            }
                        }
                    }, scaleTo = 0.96f),
                )
            },
        )
        PillField(
            "New password", next, { next = it; nextError = null }, password = true, placeholder = "At least 8 characters", error = nextError,
            contentType = androidx.compose.ui.autofill.ContentType.NewPassword,
            labelInfo = "Use 8 or more characters, with an uppercase letter, a lowercase letter, a number and a symbol.",
        )
        PillField("Confirm new password", confirm, { confirm = it; confirmError = null }, password = true, placeholder = "Re-enter new password", error = confirmError, contentType = androidx.compose.ui.autofill.ContentType.NewPassword)
    }
}

@Composable
private fun BirthdayDialog(container: AppContainer, user: User?, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val initial = user?.dateOfBirth?.toLocalDate()
    var date by remember { mutableStateOf(initial ?: LocalDate.now().minusYears(18)) }
    var changed by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    FormDialog(
        if (initial != null) "Change birthday" else "Add your birthday",
        onClose,
        onSave = {
            error = null
            val age = java.time.Period.between(date, LocalDate.now()).years
            if (age < 18) {
                error = "Spent is for people aged 18 or over"
                return@FormDialog
            }
            if (age > 110) {
                error = "Check your date of birth"
                return@FormDialog
            }
            saving = true
            scope.launch {
                val problem = container.repo.act("updateBirthdayAction", date.toString())
                saving = false
                if (problem != null) {
                    error = problem
                } else {
                    toast(context, "Birthday saved")
                    closeSheet(onClose)
                }
            }
        },
        description = if (initial != null) "You can change your birthday only once." else "Spent is for people aged 18 or over.",
        saving = saving,
        saveEnabled = changed && date != initial,
    ) {
        DateField("Date of birth", date, { date = it; changed = true })
        if (error != null) Text(error!!, color = Spent.colors.expense, fontSize = 13.sp)
    }
}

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
            BootstrapNotice(container, Modifier.padding(bottom = 12.dp), "your preferences")
            val density = androidx.compose.ui.platform.LocalDensity.current
            var rowWidth by remember { mutableStateOf(0.dp) }
            Box(Modifier.onSizeChanged { rowWidth = with(density) { it.width.toDp() } }) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 70.dp).card(RoundedCornerShape(22.dp)).then(if (remaining > 0 && user != null) Modifier.pressable({ currencyMenu = true }, scaleTo = 0.99f) else Modifier).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) {
                        val symbol = currencySymbol(code)
                        Text(symbol, color = c.accent, fontSize = if (symbol.length > 2) 14.sp else 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("$currencyName ($code)", color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (remaining <= 0) "Locked, no changes left" else "$remaining change${if (remaining == 1) "" else "s"} left", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                    if (remaining > 0) LucideIcon("chevron-down", size = 18.dp, tint = c.textSecondary)
                }
                WebMenu(
                    currencyMenu, { currencyMenu = false }, rowWidth,
                    CURRENCY_NAMES.map { (k, name) -> k to "$k — $name" }, code,
                    { k -> currencyMenu = false; if (k != code) pendingCurrency = k },
                )
            }
            Text("Amounts are not converted. 3 changes in total.", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 8.dp))
            if (error != null) Text(error!!, color = c.expense, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))

            PrefHeading("Theme")
            Box(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(8.dp)) {
                ThemeSwitch(theme) { container.prefs.setTheme(it) }
            }

            PrefHeading("Alerts")
            Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp))) {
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
                        // Until the saved choices have loaded, a tap would overwrite them with guesses.
                        enabled = user != null,
                    )
                }
            }
            PhoneSettingsCard(container)
        }
    }

    pendingCurrency?.let { next ->
        val after = remaining - 1
        SpentSheet(onDismiss = { pendingCurrency = null }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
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

/** System, Light, Dark: a grey track holding a raised pill that slides under the chosen one. */
@Composable
private fun ThemeSwitch(theme: String, onPick: (String) -> Unit) {
    val c = Spent.colors
    val options = listOf(Triple("system", "System", "monitor"), Triple("light", "Light", "sun"), Triple("dark", "Dark", "moon"))
    val index = options.indexOfFirst { it.first == theme }.coerceAtLeast(0)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(c.surface3).padding(4.dp)) {
        val slot = maxWidth / 3
        val x by animateDpAsState(slot * index, spring(dampingRatio = 0.75f, stiffness = 500f), label = "themePill")
        Box(Modifier.offset(x = x).width(slot).fillMaxHeight().shadow(2.dp, CircleShape).background(c.segmentOn, CircleShape))
        Row(Modifier.fillMaxSize()) {
            options.forEach { (value, label, icon) ->
                val on = value == theme
                Row(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).pressable({ onPick(value) }, scaleTo = 0.97f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    LucideIcon(icon, size = 16.dp, tint = if (on) c.accent else c.textSecondary)
                    Text(label, color = if (on) c.textPrimary else c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit, onLegal: (LegalPage) -> Unit = {}) {
    val c = Spent.colors
    val context = LocalContext.current
    val links = listOf(
        Triple("file-text", "Terms of service", LegalPage.TERMS),
        Triple("shield-check", "Privacy policy", LegalPage.PRIVACY),
        Triple("scale", "Acceptable use", LegalPage.ACCEPTABLE_USE),
        Triple("mail", "Contact", LegalPage.CONTACT),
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
                links.forEach { (icon, label, page) ->
                    Row(
                        Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).pressable({ onLegal(page) }, scaleTo = 0.985f).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 22.dp, tint = c.accent) }
                        Text(label, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        LucideIcon("chevron-right", size = 20.dp, tint = c.textSecondary)
                    }
                }
            }
            AboutSection("What Spent asks for") {
                AboutTile("user", "Name", "So Spent can greet you.")
                AboutTile("mail", "Email", "To sign in and to reach you. If you use Google, Spent gets your name and email from Google, only to sign you in.")
                AboutTile("calendar-days", "Date of birth", "Spent is for people aged 18 or over, and it can wish you a happy birthday.")
                AboutTile("pen-line", "Phone (optional)", "Only if you want to add it.")
                Text(
                    "No bank login. No access to your SMS, contacts, location, camera or card numbers. Spent never asks for a permission on your phone to track your spending. The Android app asks only to show alerts, and only if you want them.",
                    color = c.accentHover, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 2.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.accentSubtle).padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            AboutSection("Set up in three steps") {
                AboutTile("landmark", "1. Bank account", "Add the account name and what is in it today. From then on, every payment you make or receive goes in as a transaction.")
                AboutTile("credit-card", "2. Credit card", "Add the card name, its limit and how much of the limit you have already used. Spent works out what is left.")
                AboutTile("wallet", "3. Cash", "Add the cash you have in hand. Spend it, and add each spend like any other.")
                Row(Modifier.padding(top = 2.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.warningSubtle).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon("triangle-alert", size = 22.dp, tint = c.warning) }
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
                    modifier = Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(16.dp),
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
    Row(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.accent), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 22.dp, tint = c.textOnAccent) }
        Column(Modifier.weight(1f)) {
            Text(title, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Text(text, color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
