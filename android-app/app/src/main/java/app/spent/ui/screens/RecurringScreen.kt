package app.spent.ui.screens

import app.spent.ui.components.spoken
import app.spent.ui.components.closeSheet
import app.spent.ui.components.card
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.LoadFailed
import app.spent.ui.components.LucideIcon
import app.spent.data.toMinor
import app.spent.ui.components.SelectField
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.spent.data.fmtLong
import app.spent.data.fmtShort
import app.spent.ui.components.BackHeader
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.pressable
import java.time.temporal.ChronoUnit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.DAY_RULES
import app.spent.data.DueConfirmation
import app.spent.data.FREQUENCIES
import app.spent.data.Recurring
import app.spent.data.dateLong
import app.spent.data.dateShort
import app.spent.data.formatMoney
import app.spent.data.plainAmount
import app.spent.data.toIsoStart
import app.spent.data.toLocalDate
import app.spent.ui.components.AmountField
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.DateField
import app.spent.ui.components.EmptyState
import app.spent.ui.components.FormSheet
import app.spent.ui.components.IconChip
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.Segmented
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.SelectChip
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SpentSwitch
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.ToggleRow
import app.spent.ui.theme.Spent
import app.spent.ui.theme.fadeUpOnAppear
import java.time.LocalDate
import kotlinx.coroutines.launch

private fun frequencyLabel(r: Recurring): String {
    val (one, many) = when (r.frequency) {
        "DAILY" -> "Daily" to "days"
        "WEEKLY" -> "Weekly" to "weeks"
        "MONTHLY" -> "Monthly" to "months"
        "YEARLY" -> "Yearly" to "years"
        else -> r.frequency to ""
    }
    return if (r.interval <= 1) one else "Every ${r.interval} $many"
}

/** Occurrences per month, so every cadence can be added up as a monthly figure. */
private fun monthlyFactor(frequency: String, interval: Int): Double {
    val per = when (frequency) { "DAILY" -> 365.0 / 12; "WEEKLY" -> 52.0 / 12; "MONTHLY" -> 1.0; "YEARLY" -> 1.0 / 12; else -> 1.0 }
    return per / maxOf(1, interval)
}

private const val UPCOMING_WINDOW_DAYS = 7

@Composable
fun RecurringScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.recurring.start() }
    val state by container.repo.recurring.state.collectAsStateWithLifecycle()
    val data = state.data
    val currency = container.userCurrency()
    var detail by remember { mutableStateOf<Recurring?>(null) }
    var editing by remember { mutableStateOf<Recurring?>(null) }
    var adding by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf<DueConfirmation?>(null) }
    var tab by remember { mutableStateOf("all") }
    val sky = c.infoSubtle
    val skyText = c.textPrimary
    val skyText2 = c.textSecondary

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 160.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item(key = "head") { BackHeader("Recurring", onBack, Modifier.statusBarsPadding().padding(top = 20.dp)) { SquareIconButton("plus", "New recurring", { adding = true }, filled = true) } }
        if (state.stale) {
            item(key = "stale") { StaleBanner(state.offline, state.refreshing, { container.repo.recurring.refresh() }, Modifier.padding(horizontal = 20.dp)) }
        }
        if (state.failed) {
            item(key = "failed") { LoadFailed(state.error, { container.repo.recurring.refresh() }) }
        } else if (data == null) {
            items(3, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(84.dp)) }
        } else {
            if (data.due.isNotEmpty()) {
                item(key = "due") {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Needs your amount", Modifier.padding(horizontal = 4.dp))
                        data.due.forEach { d ->
                            SurfaceCard(Modifier.fillMaxWidth(), onClick = { confirming = d }, color = c.warningSubtle) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text(d.title, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        Text("${d.date.dateShort()} · ${d.accountName}", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                                    }
                                    Text("Confirm", color = c.warning, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
            val rules = data.rules
            if (rules.isEmpty()) {
                item(key = "empty") { EmptyState("repeat", "No recurring transactions yet", "Add rent, salary or subscriptions once.") }
            } else {
                val today = LocalDate.now()
                val bills = rules.filter { it.isActive && it.type == "EXPENSE" && it.currency == currency }
                val committed = Math.round(bills.sumOf { it.amount * monthlyFactor(it.frequency, it.interval) })
                val nextDays = bills.map { ChronoUnit.DAYS.between(today, it.nextOccurrence.toLocalDate()) }.filter { it >= 0 }
                val nextDue = nextDays.minOrNull()
                item(key = "summary") {
                    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(sky).padding(horizontal = 22.dp, vertical = 18.dp)) {
                        Text("Committed each month", color = skyText2, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(formatMoney(committed, currency), color = skyText, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
                        Text(
                            "${bills.size} ${if (bills.size == 1) "bill" else "bills"}" + (if (nextDue != null) " · next due " + (if (nextDue == 0L) "today" else if (nextDue == 1L) "tomorrow" else "in $nextDue days") else ""),
                            color = skyText2, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                        )
                    }
                }
                item(key = "tabs") { Box(Modifier.padding(horizontal = 20.dp)) { Segmented(listOf("all" to "All", "bills" to "Bills", "income" to "Income"), tab, { tab = it }) } }
                val visible = rules.filter { if (tab == "bills") it.type == "EXPENSE" else if (tab == "income") it.type == "INCOME" else true }
                if (visible.isEmpty()) {
                    item(key = "none") { Text("Nothing here yet.", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp)) }
                } else {
                    val comingUp = visible.filter { it.isActive && ChronoUnit.DAYS.between(today, it.nextOccurrence.toLocalDate()) <= UPCOMING_WINDOW_DAYS }
                    val later = visible.filter { it !in comingUp }
                    listOf("Coming up" to comingUp, "Later" to later).filter { it.second.isNotEmpty() }.forEach { (label, items) ->
                        item(key = "g-$label-$tab") {
                            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionLabel(label, Modifier.padding(horizontal = 4.dp))
                                items.forEachIndexed { i, r -> RecurringCard(r, i) { detail = r } }
                            }
                        }
                    }
                }
            }
        }
    }

    confirming?.let { d -> ConfirmDueSheet(container, d, waiting = data?.due?.size ?: 1, onClose = { confirming = null }) }
    detail?.let { r -> RecurringDetails(container, r, onClose = { detail = null }, onEdit = { editing = r; detail = null }) }
    editing?.let { r -> RecurringFormSheet(container, r, onClose = { editing = null }, onSaved = { editing = null }) }
    if (adding) RecurringFormSheet(container, null, onClose = { adding = false }, onSaved = { adding = false })
}

@Composable
private fun RecurringCard(r: Recurring, index: Int = 0, onClick: () -> Unit) {
    val c = Spent.colors
    val days = ChronoUnit.DAYS.between(LocalDate.now(), r.nextOccurrence.toLocalDate())
    val (label, bg, fg) = when {
        !r.isActive -> Triple("Paused", null, c.textSecondary)
        days <= 3 -> Triple(if (days <= 0) "Today" else if (days == 1L) "Tomorrow" else "in $days days", c.warningSubtle, c.warning)
        days <= 14 -> Triple(r.nextOccurrence.toLocalDate().fmtShort(), c.accentSubtle, c.accentHover)
        else -> Triple(r.nextOccurrence.toLocalDate().fmtShort(), null, c.textSecondary)
    }
    Row(
        Modifier.fillMaxWidth().fadeUpOnAppear(index).alpha(if (r.isActive) 1f else 0.6f).card(RoundedCornerShape(22.dp)).pressable(onClick, scaleTo = 0.985f).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconChip(r.category?.icon ?: "repeat", r.category?.color ?: "slate", size = 52.dp)
        Column(Modifier.weight(1f)) {
            Text(r.title, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${frequencyLabel(r)} · ${r.account?.name.orEmpty()}", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(formatMoney(if (r.type == "EXPENSE") -r.amount else r.amount, r.currency, signed = r.type == "INCOME"), color = if (r.type == "INCOME") c.income else c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(label, color = fg, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, modifier = if (bg != null) Modifier.clip(CircleShape).background(bg).padding(horizontal = 10.dp, vertical = 2.dp) else Modifier)
        }
    }
}

@Composable
internal fun RecurringDetails(container: AppContainer, r: Recurring, onClose: () -> Unit, onEdit: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    fun run(name: String, vararg args: Any?) {
        busy = true
        scope.launch {
            val problem = container.repo.act(name, *args)
            busy = false
            if (problem != null) error = problem else closeSheet(onClose)
        }
    }
    val rows = buildList {
        add("Frequency" to frequencyLabel(r))
        add("Account" to r.account?.name.orEmpty())
        add("Category" to (r.category?.name ?: "Uncategorized"))
        add("Started" to r.startDate.toLocalDate().fmtLong())
        r.endDate?.let { add("Ends" to it.toLocalDate().fmtLong()) }
        add(if (r.isActive) "Next occurrence" to r.nextOccurrence.toLocalDate().fmtLong() else "Status" to "Paused")
    }
    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            app.spent.ui.components.SheetTitleRow("Recurring details", onClose)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconChip(r.category?.icon ?: "repeat", r.category?.color ?: "slate", size = 52.dp)
                Column(Modifier.weight(1f)) {
                    Text(r.title, color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatMoney(if (r.type == "EXPENSE") -r.amount else r.amount, r.currency, signed = r.type == "INCOME"), color = if (r.type == "INCOME") c.income else c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.fillMaxWidth().card(RoundedCornerShape(24.dp)).padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(k, color = c.textSecondary, fontSize = 14.sp)
                        Text(v, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (confirm != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (confirm == "delete") "Delete \"${r.title}\"? This cannot be undone." else "Pause \"${r.title}\"?", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SecondaryButton("Cancel", { confirm = null }, Modifier.weight(1f), enabled = !busy)
                        if (confirm == "delete") SecondaryButton("Yes, delete", { run("deleteRecurringAction", r.id) }, Modifier.weight(1f), destructive = true, enabled = !busy)
                        else PrimaryButton("Yes, pause", { run("setRecurringActiveAction", r.id, false) }, Modifier.weight(1f), loading = busy)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("Edit", onEdit, Modifier.fillMaxWidth(), icon = "pencil")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (r.isActive) SecondaryButton("Pause", { confirm = "pause" }, Modifier.weight(1f), icon = "pause", enabled = !busy)
                        else SecondaryButton("Resume", { run("setRecurringActiveAction", r.id, true) }, Modifier.weight(1f), icon = "play", enabled = !busy)
                        SecondaryButton("Delete", { confirm = "delete" }, Modifier.weight(1f), icon = "trash-2", destructive = true, enabled = !busy)
                    }
                }
            }
            if (error != null) Text(error!!, color = c.expense, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** On the due date of an "ask me each time" item: confirm the usual amount, or change it (web confirm-due-sheet.tsx). */
@Composable
private fun ConfirmDueSheet(container: AppContainer, due: DueConfirmation, waiting: Int, onClose: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var changing by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun finish(newAmount: Double?) {
        busy = true
        error = null
        scope.launch {
            val problem = if (newAmount == null) container.repo.act("confirmRecurringOccurrenceAction", due.id) else container.repo.act("confirmRecurringOccurrenceAction", due.id, newAmount)
            busy = false
            if (problem != null) {
                error = problem
            } else {
                toast(context, if (newAmount == null) "${due.title} confirmed" else "${due.title} saved")
                closeSheet(onClose)
            }
        }
    }

    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 4.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(22.dp)).background(c.accent), contentAlignment = Alignment.Center) {
                LucideIcon("calendar-clock", size = 30.dp, tint = c.textOnAccent)
            }
            Text(
                ((if (due.type == "INCOME") "Expected today" else "Due") + " · " + due.date.toLocalDate().format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ENGLISH))).uppercase(),
                color = c.textSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(due.title, color = c.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            Text(formatMoney(due.amount, due.currency), color = c.textPrimary, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.9).sp, modifier = Modifier.padding(top = 4.dp))
            Text(due.accountName, color = c.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
            if (changing) {
                AmountField(amount, { amount = it }, due.currency, Modifier.padding(top = 16.dp), label = "What was it this time?", error = error, big = false)
            } else if (error != null) {
                Text(error!!, color = c.expense, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            }
            Row(Modifier.padding(top = 20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (changing) {
                    SecondaryButton("Back", { changing = false }, Modifier.weight(1f), enabled = !busy)
                    PrimaryButton("Save", { finish(amount.toDouble()) }, Modifier.weight(1f), loading = busy, enabled = (amount.toDoubleOrNull() ?: 0.0) > 0)
                } else {
                    SecondaryButton("Change", { changing = true }, Modifier.weight(1f), enabled = !busy)
                    PrimaryButton("Confirm", { finish(null) }, Modifier.weight(1f), loading = busy)
                }
            }
            Text(
                "Later" + if (waiting > 1) " ($waiting waiting)" else "",
                color = c.textSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp).pressable({ closeSheet(onClose) }, scaleTo = 0.95f).padding(4.dp),
            )
        }
    }
}

/** One question with its answers stacked underneath; the answer so far is the green pill (web choice-card.tsx). */
@Composable
private fun ChoiceCard(icon: String, title: String, hint: String?, options: List<Triple<String, String, String?>>, value: String?, onPick: (String) -> Unit) {
    val c = Spent.colors
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(c.accentSubtle).border(1.dp, c.accentBorder, shape).padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 20.dp, tint = c.accentHover) }
            Column(Modifier.weight(1f)) {
                Text(title, color = c.textPrimary, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold)
                if (hint != null) Text(hint, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (v, label, note) ->
                val on = v == value
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(CircleShape).background(if (on) c.accent else c.surface3).pressable({ onPick(v) }, scaleTo = 0.98f).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(label, color = if (on) c.textOnAccent else c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    if (note != null) Text(note, color = if (on) c.textOnAccent.copy(alpha = 0.85f) else c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** A card with an icon, a title and a hint, and two buttons (web PromptCard). */
@Composable
private fun PromptCard(icon: String, title: String, hint: String, primaryLabel: String, secondaryLabel: String, onPrimary: () -> Unit, onSecondary: () -> Unit, green: Boolean = true) {
    val c = Spent.colors
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(if (green) c.accentSubtle else c.warningSubtle).border(1.dp, if (green) c.accentBorder else c.warning.copy(alpha = 0.3f), shape).padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 20.dp, tint = if (green) c.accentHover else c.warning) }
            Column(Modifier.weight(1f)) {
                Text(title, color = c.textPrimary, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(hint, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f).height(44.dp).clip(CircleShape).background(c.accent).pressable(onPrimary, scaleTo = 0.97f), contentAlignment = Alignment.Center) { Text(primaryLabel, color = c.textOnAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            Box(Modifier.weight(1f).height(44.dp).clip(CircleShape).background(c.surface3).pressable(onSecondary, scaleTo = 0.97f), contentAlignment = Alignment.Center) { Text(secondaryLabel, color = c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

private val RECURRING_CATEGORY_NAMES = listOf("Rent", "SIP", "Term Insurance", "Health Insurance", "Loan/EMI", "Subscriptions", "Emergency Fund", "Salary")
private val DAY_RULE_LABELS = mapOf("DAY" to "Same date each month", "MONTH_END" to "Last day of the month", "LAST_WORKING_DAY" to "Last working day")
private val FREQUENCY_UNITS = mapOf("DAILY" to "day", "WEEKLY" to "week", "MONTHLY" to "month", "YEARLY" to "year")

private fun looksLikeSalary(title: String) = Regex("\\b(salary|payroll|wages?|stipend|pay ?cheque|pay ?check)\\b", RegexOption.IGNORE_CASE).containsMatchIn(title)
private fun looksLikeRent(title: String) = Regex("\\b(rent|maintenance|emi|insurance|premium|subscription|bill)\\b", RegexOption.IGNORE_CASE).containsMatchIn(title)

private fun ordinal(n: Int): String {
    val suffix = if (n % 100 in 11..13) "th" else when (n % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
    return "$n$suffix"
}

/** Create or edit a recurring item (web recurring-form.tsx). */
@Composable
fun RecurringFormSheet(container: AppContainer, editing: Recurring?, onClose: () -> Unit, onSaved: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val boot = bootstrapData(container)
    val accounts = boot?.accounts.orEmpty().filter { !it.isArchived }
    var type by remember { mutableStateOf(editing?.type ?: "EXPENSE") }
    var title by remember { mutableStateOf(editing?.title ?: "") }
    var accountId by remember { mutableStateOf(editing?.accountId) }
    var categoryId by remember { mutableStateOf(editing?.categoryId) }
    val currency = accounts.firstOrNull { it.id == accountId }?.currency ?: editing?.currency ?: container.userCurrency()
    var amount by remember { mutableStateOf(editing?.let { plainAmount(it.amount, it.currency) } ?: "") }
    var frequency by remember { mutableStateOf(editing?.frequency ?: "MONTHLY") }
    var interval by remember { mutableStateOf((editing?.interval ?: 1).toString()) }
    var start by remember { mutableStateOf(editing?.startDate?.toLocalDate() ?: LocalDate.now()) }
    var hasEnd by remember { mutableStateOf(editing?.endDate != null) }
    var end by remember { mutableStateOf(editing?.endDate?.toLocalDate() ?: LocalDate.now()) }
    var dayRule by remember { mutableStateOf(editing?.dayRule ?: "DAY") }
    var varies by remember { mutableStateOf(editing?.amountVaries ?: false) }
    var bonusOn by remember { mutableStateOf(editing?.bonusAmount != null && editing.bonusAmount != 0L) }
    var bonus by remember { mutableStateOf(editing?.bonusAmount?.let { plainAmount(it, editing.currency) } ?: "") }
    var bonusEvery by remember { mutableStateOf(editing?.bonusEveryMonths?.toString() ?: "3") }
    var step by remember { mutableStateOf(if (editing != null) "done" else "day") }
    var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf<RecurringHint?>(null) }

    LaunchedEffect(accounts) { if (accountId == null && accounts.isNotEmpty()) accountId = accounts.first().id }
    val categories = (if (type == "INCOME") boot?.incomeCategories else boot?.expenseCategories).orEmpty().filter { !it.isArchived && it.name in RECURRING_CATEGORY_NAMES }

    // "Use your last amount": offered once the title matches something already recorded.
    LaunchedEffect(title, type) {
        if (editing != null || amount.isNotEmpty() || title.trim().length < 2) {
            if (title.trim().length < 2) hint = null
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(700)
        hint = runCatching {
            val raw = container.api.action("lookupRecurringHintAction", kotlinx.serialization.json.JsonPrimitive(title), kotlinx.serialization.json.JsonPrimitive(type)) as? kotlinx.serialization.json.JsonObject ?: return@runCatching null
            fun s(k: String) = (raw[k] as? kotlinx.serialization.json.JsonPrimitive)?.content
            RecurringHint(s("amount")?.toLongOrNull() ?: return@runCatching null, s("currency") ?: currency, s("accountId") ?: return@runCatching null, s("accountName") ?: "", s("categoryId")?.takeIf { it != "null" })
        }.getOrNull()?.takeIf { h -> accounts.any { it.id == h.accountId } }
    }

    val monthly = frequency == "MONTHLY"
    val open = editing != null || title.trim().length >= 2
    val salary = type == "INCOME" && looksLikeSalary(title)
    val shown = if (!open) "done" else if (step == "day" && !monthly) "amount" else if (step == "bonus" && !(type == "INCOME" && monthly)) "done" else step

    fun pickCategory(id: String) {
        categoryId = id
        errors = errors - "categoryId"
        val cat = categories.firstOrNull { it.id == id }
        if (cat?.name == "Emergency Fund") accounts.firstOrNull { it.isEmergencyFund }?.let { accountId = it.id }
    }

    fun save() {
        error = null
        val e = mutableMapOf<String, String>()
        val value = amount.toDoubleOrNull() ?: 0.0
        val every = interval.toIntOrNull() ?: 0
        val withBonus = type == "INCOME" && monthly && bonusOn
        val bonusValue = if (withBonus) bonus.toDoubleOrNull()?.takeIf { it != 0.0 } else null
        val bonusEveryValue = if (withBonus) bonusEvery.toIntOrNull()?.takeIf { it != 0 } else null
        if (title.isBlank()) e["title"] = "Title is required"
        if (value <= 0) e["amount"] = "Amount must be greater than 0"
        if (accountId == null) e["accountId"] = "Choose an account"
        if (every < 1) e["interval"] = "Must be at least 1" else if (every > 365) e["interval"] = "Number must be less than or equal to 365"
        if (categoryId == null) e["categoryId"] = "Please select a category."
        if ((bonusValue == null) != (bonusEveryValue == null)) e["bonusAmount"] = "Enter both the bonus amount and how often"
        if (bonusEveryValue != null && bonusEveryValue > 24) e["bonusEveryMonths"] = "Up to 24 months"
        if (hasEnd && end < start) e["endDate"] = "End date must be after the start date"
        errors = e
        if (e.isNotEmpty()) return
        val payload = buildMap<String, Any?> {
            put("title", title.trim())
            put("amount", value)
            put("type", type)
            put("accountId", accountId)
            put("categoryId", categoryId)
            put("frequency", frequency)
            put("interval", every)
            put("startDate", start.toIsoStart())
            if (hasEnd) put("endDate", end.toIsoStart())
            put("isSubscription", editing?.isSubscription ?: false)
            put("dayRule", if (monthly) dayRule else "DAY")
            put("amountVaries", varies)
            if (bonusValue != null) put("bonusAmount", bonusValue)
            if (bonusEveryValue != null) put("bonusEveryMonths", bonusEveryValue)
            put("skipFirst", false)
        }
        saving = true
        scope.launch {
            val problem = if (editing != null) container.repo.act("updateRecurringAction", editing.id, payload) else container.repo.act("createRecurringAction", payload)
            saving = false
            if (problem != null) {
                error = problem
            } else {
                toast(context, if (editing != null) "Recurring transaction updated" else "Recurring transaction created")
                closeSheet(onSaved)
            }
        }
    }

    FormSheet(
        if (editing == null) "New recurring" else "Edit recurring transaction",
        onClose,
        ::save,
        saveLabel = if (editing != null) "Save changes" else "Save recurring",
        saving = saving,
        error = error,
        height = 680,
    ) {
        BootstrapNotice(container)
        Segmented(listOf("EXPENSE" to "Expense", "INCOME" to "Income"), type, { type = it; categoryId = null; hint = null })
        PillField("Title", title, { title = it }, placeholder = "e.g. Rent, Netflix, Salary", error = errors["title"])
        hint?.let { h ->
            PromptCard(
                "history",
                "Use your last ${title.trim()}?",
                "${formatMoney(h.amount, h.currency)} from ${h.accountName}.",
                "Use it",
                "No thanks",
                onPrimary = {
                    amount = plainAmount(h.amount, h.currency)
                    accountId = h.accountId
                    if (h.categoryId != null && categories.any { it.id == h.categoryId }) categoryId = h.categoryId
                    hint = null
                },
                onSecondary = { hint = null },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AmountField(amount, { amount = it }, currency, Modifier.weight(1f), label = if (varies) "Usual amount" else "Amount", big = false, error = errors["amount"])
            Column(Modifier.weight(1f)) {
                SelectField(
                    "Account",
                    accounts.firstOrNull { it.id == accountId }?.name,
                    accounts.filter { type != "EXPENSE" || it.allowExpense }.map { it.id to it.name },
                    { accountId = it; errors = errors - "accountId" },
                    error = errors["accountId"] != null,
                )
                if (errors["accountId"] != null) Text(errors["accountId"]!!, color = c.expense, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Category")
            SelectField(null, categories.firstOrNull { it.id == categoryId }?.name, categories.map { it.id to it.name }, { pickCategory(it) }, placeholder = "Choose a category", error = errors["categoryId"] != null)
            if (errors["categoryId"] != null) Text(errors["categoryId"]!!, color = c.expense, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Repeats")
            Segmented(FREQUENCIES.map { it.first to it.second }, frequency, { frequency = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillField("Every (${FREQUENCY_UNITS[frequency]}s)", interval, { interval = it.filter { ch -> ch.isDigit() } }, Modifier.weight(1f), keyboardType = androidx.compose.ui.text.input.KeyboardType.Number, error = errors["interval"])
            DateField("Starts", start, { start = it }, Modifier.weight(1f))
        }

        // The schedule questions, one at a time, then a one-line summary that can be reopened.
        if (shown == "day") {
            ChoiceCard(
                "calendar-clock",
                if (salary) "When does your salary arrive?" else "Which day of the month?",
                if (salary) "Most people are paid on the last working day." else "Pick the rule that matches how it is charged.",
                listOf(
                    Triple("DAY", "Same date each month", "the ${ordinal(start.dayOfMonth)}"),
                    Triple("MONTH_END", "Last day of the month", null),
                    Triple("LAST_WORKING_DAY", "Last working day", "Mon to Fri"),
                ),
                dayRule,
            ) { dayRule = it; step = "amount" }
        }
        if (shown == "amount") {
            ChoiceCard(
                "wallet",
                if (looksLikeRent(title)) "Is the amount always the same?" else "Does the amount stay the same?",
                if (looksLikeRent(title)) "Rent is mostly the same but changes now and then. Choose ask me to check each time." else "Ask me each time shows a prompt on the due date to confirm or change it.",
                listOf(Triple("SAME", "Always the same", "added automatically"), Triple("ASK", "Ask me each time", "confirm or change")),
                if (varies) "ASK" else "SAME",
            ) {
                varies = it == "ASK"
                step = if (type == "INCOME" && monthly) "bonus" else "done"
            }
        }
        if (shown == "bonus") {
            ChoiceCard(
                "gift",
                "Do you get a bonus?",
                "Many employers pay one every few months, on top of the regular amount.",
                listOf(Triple("NO", "No bonus", null), Triple("YES", "Yes, add a bonus", null)),
                if (bonusOn) "YES" else "NO",
            ) {
                bonusOn = it == "YES"
                if (it == "NO") step = "done"
            }
            if (bonusOn) {
                Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AmountField(bonus, { bonus = it }, currency, Modifier.weight(1f), label = "Bonus amount", big = false, error = errors["bonusAmount"])
                        PillField("Every (months)", bonusEvery, { bonusEvery = it.filter { ch -> ch.isDigit() } }, Modifier.weight(1f), keyboardType = androidx.compose.ui.text.input.KeyboardType.Number, error = errors["bonusEveryMonths"])
                    }
                    PrimaryButton("Done", { step = "done" }, Modifier.padding(top = 12.dp), enabled = bonus.isNotEmpty() && bonusEvery.isNotEmpty())
                }
            }
        }
        if (open && shown == "done") {
            val bonusMinor = toMinor(bonus.toDoubleOrNull() ?: 0.0, currency)
            val summary = listOf(
                if (monthly) DAY_RULE_LABELS[dayRule] ?: dayRule else FREQUENCIES.firstOrNull { it.first == frequency }?.second ?: frequency,
                if (varies) "Ask me each time" else "Same amount",
            ) + (if (type == "INCOME" && monthly) listOf(if (bonusOn && bonus.isNotEmpty()) "Bonus ${formatMoney(bonusMinor, currency)} every ${bonusEvery.ifEmpty { "3" }} months" else "No bonus") else emptyList())
            Row(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon("calendar-clock", size = 20.dp, tint = c.accentHover) }
                Column(Modifier.weight(1f)) {
                    Text("Schedule", color = c.textPrimary, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text(summary.joinToString(" · "), color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
                }
                Box(Modifier.spoken("Close").size(36.dp).clip(CircleShape).background(c.surface3).pressable({ step = "day" }, scaleTo = 0.9f), contentAlignment = Alignment.Center) { LucideIcon("x", size = 16.dp, tint = c.textSecondary) }
            }
        }
        if (errors["bonusAmount"] != null && shown != "bonus") Text(errors["bonusAmount"]!!, color = c.expense, fontSize = 13.sp)
        if (hasEnd) {
            DateField("Ends", end, { end = it })
            if (errors["endDate"] != null) Text(errors["endDate"]!!, color = c.expense, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).card(RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Has an end date", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            SpentSwitch(hasEnd, { hasEnd = it })
        }
    }
}

private class RecurringHint(val amount: Long, val currency: String, val accountId: String, val accountName: String, val categoryId: String?)
