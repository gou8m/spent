package app.spent.ui.screens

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
    val sky = if (c.isDark) Color(0xFF0F1D2B) else Color(0xFFC4E4FF)
    val skyText = if (c.isDark) Color(0xFFCFE8FF) else Color(0xFF123049)
    val skyText2 = if (c.isDark) Color(0xFFA9CBE8) else Color(0xFF26506F)

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 160.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item(key = "head") { BackHeader("Recurring", onBack, Modifier.statusBarsPadding().padding(top = 20.dp)) { SquareIconButton("plus", "New recurring", { adding = true }, filled = true) } }
        if (data == null) {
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
                            "${bills.size} ${if (bills.size == 1) "recurring item" else "recurring items"}" + (if (nextDue != null) " · next due " + (if (nextDue == 0L) "today" else if (nextDue == 1L) "tomorrow" else "in $nextDue days") else ""),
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
                                items.forEach { r -> RecurringCard(r) { detail = r } }
                            }
                        }
                    }
                }
            }
        }
    }

    confirming?.let { d -> ConfirmDueSheet(container, d, onClose = { confirming = null }) }
    detail?.let { r -> RecurringDetails(container, r, onClose = { detail = null }, onEdit = { editing = r; detail = null }) }
    editing?.let { r -> RecurringFormSheet(container, r, onClose = { editing = null }, onSaved = { editing = null }) }
    if (adding) RecurringFormSheet(container, null, onClose = { adding = false }, onSaved = { adding = false })
}

@Composable
private fun RecurringCard(r: Recurring, onClick: () -> Unit) {
    val c = Spent.colors
    val days = ChronoUnit.DAYS.between(LocalDate.now(), r.nextOccurrence.toLocalDate())
    val (label, bg, fg) = when {
        !r.isActive -> Triple("Paused", null, c.textSecondary)
        days <= 3 -> Triple(if (days <= 0) "Today" else if (days == 1L) "Tomorrow" else "in $days days", c.warningSubtle, c.warning)
        days <= 14 -> Triple(r.nextOccurrence.toLocalDate().fmtShort(), c.accentSubtle, c.accentHover)
        else -> Triple(r.nextOccurrence.toLocalDate().fmtShort(), null, c.textSecondary)
    }
    Row(
        Modifier.fillMaxWidth().alpha(if (r.isActive) 1f else 0.6f).clip(RoundedCornerShape(22.dp)).background(c.surface2).pressable(onClick, scaleTo = 0.985f).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconChip(r.category?.icon ?: "repeat", r.category?.color ?: "slate", size = 52.dp, flat = true)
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
private fun RecurringDetails(container: AppContainer, r: Recurring, onClose: () -> Unit, onEdit: () -> Unit) {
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
            if (problem != null) error = problem else onClose()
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
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text("Recurring details", color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconChip(r.category?.icon ?: "repeat", r.category?.color ?: "slate", size = 52.dp)
                Column(Modifier.weight(1f)) {
                    Text(r.title, color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatMoney(if (r.type == "EXPENSE") -r.amount else r.amount, r.currency, signed = r.type == "INCOME"), color = if (r.type == "INCOME") c.income else c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.surface2).padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

@Composable
private fun ConfirmDueSheet(container: AppContainer, due: DueConfirmation, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var amount by remember { mutableStateOf(plainAmount(due.amount, due.currency)) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    FormSheet(
        due.title,
        onClose,
        onSave = {
            val value = amount.toDoubleOrNull() ?: 0.0
            if (value <= 0) return@FormSheet run { error = "Enter an amount above 0" }
            saving = true
            scope.launch {
                val problem = container.repo.act("confirmRecurringOccurrenceAction", due.id, value)
                saving = false
                if (problem != null) error = problem else onClose()
            }
        },
        saveLabel = "Confirm",
        saving = saving,
        error = error,
        height = 380,
    ) {
        Text("${due.date.dateLong()} · ${due.accountName}", color = Spent.colors.textSecondary, fontSize = 14.sp)
        AmountField(amount, { amount = it }, due.currency, label = "Amount this time", big = false)
    }
}

@Composable
fun RecurringFormSheet(container: AppContainer, editing: Recurring?, onClose: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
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
    var end by remember { mutableStateOf(editing?.endDate?.toLocalDate() ?: LocalDate.now().plusYears(1)) }
    var subscription by remember { mutableStateOf(editing?.isSubscription ?: false) }
    var dayRule by remember { mutableStateOf(editing?.dayRule ?: "DAY") }
    var varies by remember { mutableStateOf(editing?.amountVaries ?: false) }
    var bonusOn by remember { mutableStateOf(editing?.bonusAmount != null) }
    var bonus by remember { mutableStateOf(editing?.bonusAmount?.let { plainAmount(it, currency) } ?: "") }
    var bonusEvery by remember { mutableStateOf((editing?.bonusEveryMonths ?: 3).toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(accounts) { if (accountId == null && accounts.isNotEmpty()) accountId = accounts.first().id }
    val categories = (if (type == "INCOME") boot?.incomeCategories else boot?.expenseCategories).orEmpty().filter { !it.isArchived }.sortedByDescending { it.usageCount }

    fun save() {
        error = null
        if (title.isBlank()) return run { error = "Title is required" }
        val value = amount.toDoubleOrNull() ?: 0.0
        if (value <= 0) return run { error = "Enter an amount above 0" }
        if (accountId == null) return run { error = "Choose an account" }
        if (categoryId == null) return run { error = "Choose a category" }
        val every = interval.toIntOrNull() ?: 0
        if (every < 1) return run { error = "Repeat every must be at least 1" }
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
            put("isSubscription", subscription)
            put("dayRule", if (frequency == "MONTHLY") dayRule else "DAY")
            put("amountVaries", varies)
            if (bonusOn && type == "INCOME" && frequency == "MONTHLY") {
                put("bonusAmount", bonus.toDoubleOrNull() ?: 0.0)
                put("bonusEveryMonths", bonusEvery.toIntOrNull() ?: 0)
            }
        }
        saving = true
        scope.launch {
            val problem = if (editing != null) container.repo.act("updateRecurringAction", editing.id, payload) else container.repo.act("createRecurringAction", payload)
            saving = false
            if (problem != null) error = problem else onSaved()
        }
    }

    FormSheet(
        if (editing != null) "Edit repeating item" else "New repeating item",
        onClose,
        ::save,
        saving = saving,
        error = error,
        height = 680,
        extraActions = if (editing != null) {
            {
                SecondaryButton(
                    "Delete",
                    {
                        scope.launch {
                            val problem = container.repo.act("deleteRecurringAction", editing.id)
                            if (problem != null) error = problem else onSaved()
                        }
                    },
                    Modifier.fillMaxWidth(),
                    icon = "trash-2",
                    destructive = true,
                )
            }
        } else {
            null
        },
    ) {
        Segmented(listOf("EXPENSE" to "Expense", "INCOME" to "Income"), type, { type = it; categoryId = null })
        PillField("Title", title, { title = it }, placeholder = if (type == "INCOME") "e.g. Salary" else "e.g. Rent")
        AmountField(amount, { amount = it }, currency, label = "Amount", big = false)
        SectionLabel("Account")
        ChipFlow { accounts.forEach { a -> SelectChip(a.name, accountId == a.id, { accountId = a.id }, leadingIcon = a.icon) } }
        SectionLabel("Category")
        ChipFlow { categories.take(14).forEach { cat -> SelectChip(cat.name, categoryId == cat.id, { categoryId = cat.id }, leadingIcon = cat.icon) } }
        SectionLabel("Repeats")
        ChipFlow { FREQUENCIES.forEach { (v, label) -> SelectChip(label, frequency == v, { frequency = v }) } }
        PillField("Every", interval, { interval = it.filter { ch -> ch.isDigit() }.take(3) }, keyboardType = androidx.compose.ui.text.input.KeyboardType.Number, placeholder = "1")
        DateField("Starts", start, { start = it })
        if (frequency == "MONTHLY") {
            SectionLabel("Which day")
            ChipFlow { DAY_RULES.forEach { (v, label) -> SelectChip(label, dayRule == v, { dayRule = v }) } }
        }
        ToggleRow("Ends on a date", null, hasEnd, { hasEnd = it })
        if (hasEnd) DateField(null, end, { end = it })
        ToggleRow("Amount changes each time", "Ask me to confirm the amount on the day", varies, { varies = it })
        ToggleRow("Subscription", "Show it with your subscriptions", subscription, { subscription = it })
        if (type == "INCOME" && frequency == "MONTHLY") {
            ToggleRow("Extra bonus", "An extra amount every few months", bonusOn, { bonusOn = it })
            if (bonusOn) {
                AmountField(bonus, { bonus = it }, currency, label = "Bonus amount", big = false)
                PillField("Every how many months", bonusEvery, { bonusEvery = it.filter { ch -> ch.isDigit() }.take(2) }, keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            }
        }
    }
}
