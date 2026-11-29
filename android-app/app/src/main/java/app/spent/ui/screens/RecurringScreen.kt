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
    val unit = when (r.frequency) {
        "DAILY" -> "day"
        "WEEKLY" -> "week"
        "MONTHLY" -> "month"
        else -> "year"
    }
    return if (r.interval <= 1) "Every $unit" else "Every ${r.interval} ${unit}s"
}

@Composable
fun RecurringScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { container.repo.recurring.start() }
    val state by container.repo.recurring.state.collectAsStateWithLifecycle()
    val data = state.data
    var editing by remember { mutableStateOf<Recurring?>(null) }
    var adding by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf<DueConfirmation?>(null) }

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { StackHeader("Recurring", onBack) { SquareIconButton("plus", "New repeating item", { adding = true }, filled = true) } }
        if (data == null) {
            items(3, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(84.dp)) }
        } else {
            if (data.due.isNotEmpty()) {
                item { SectionLabel("Needs your amount", Modifier.padding(horizontal = 24.dp)) }
                items(data.due, key = { "d" + it.id }) { d ->
                    SurfaceCard(Modifier.padding(horizontal = 20.dp), onClick = { confirming = d }, color = c.warningSubtle) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(d.title, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text("${d.date.dateShort()} · ${d.accountName}", color = c.textSecondary, fontSize = 12.5.sp)
                            }
                            Text("Confirm", color = c.warning, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            if (data.rules.isEmpty()) {
                item {
                    EmptyState("repeat", "Nothing repeating", "Rent, salary and subscriptions can be added on their day, even month-end or the last working day.") {
                        PrimaryButton("New repeating item", { adding = true }, Modifier.padding(horizontal = 20.dp), icon = "plus")
                    }
                }
            }
            items(data.rules, key = { it.id }) { r ->
                SurfaceCard(Modifier.padding(horizontal = 20.dp), onClick = { editing = r }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconChip(r.category?.icon ?: "repeat", r.category?.color ?: "slate", size = 46.dp)
                        Column(Modifier.weight(1f)) {
                            Text(r.title, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("${frequencyLabel(r)} · next ${r.nextOccurrence.dateShort()}", color = c.textSecondary, fontSize = 12.5.sp, maxLines = 1)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                formatMoney(if (r.type == "EXPENSE") -r.amount else r.amount, r.currency, signed = r.type == "INCOME"),
                                color = if (r.type == "INCOME") c.income else c.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                            SpentSwitch(r.isActive, { on -> scope.launch { container.repo.act("setRecurringActiveAction", r.id, on) } })
                        }
                    }
                }
            }
        }
    }

    confirming?.let { d -> ConfirmDueSheet(container, d, onClose = { confirming = null }) }
    editing?.let { r -> RecurringFormSheet(container, r, onClose = { editing = null }, onSaved = { editing = null }) }
    if (adding) RecurringFormSheet(container, null, onClose = { adding = false }, onSaved = { adding = false })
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
