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
import app.spent.data.BUDGET_ICONS
import app.spent.data.Budget
import app.spent.data.PERIODS
import app.spent.data.SWATCH_IDS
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
import app.spent.ui.components.IconPicker
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.SelectChip
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.SwatchPicker
import app.spent.ui.components.ToggleRow
import app.spent.ui.theme.Spent
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun BudgetsScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.budgets.start() }
    val state by container.repo.budgets.state.collectAsStateWithLifecycle()
    val budgets = state.data
    var editing by remember { mutableStateOf<Budget?>(null) }
    var adding by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { StackHeader("Budgets", onBack) { SquareIconButton("plus", "New budget", { adding = true }, filled = true) } }
        if (budgets == null) {
            items(3, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(120.dp)) }
        } else {
            val active = budgets.filter { !it.isArchived }
            val archived = budgets.filter { it.isArchived }
            if (active.isEmpty()) {
                item {
                    EmptyState("piggy-bank", "No budgets yet", "Set a limit for a category and see what is left, day by day.") {
                        PrimaryButton("New budget", { adding = true }, Modifier.padding(horizontal = 20.dp), icon = "plus")
                    }
                }
            }
            items(active, key = { it.id }) { b -> BudgetCard(b, container.userCurrency()) { editing = b } }
            if (archived.isNotEmpty()) {
                item {
                    SecondaryButton(if (showArchived) "Hide archived" else "Show archived (${archived.size})", { showArchived = !showArchived }, Modifier.padding(horizontal = 20.dp))
                }
                if (showArchived) items(archived, key = { "a" + it.id }) { b -> BudgetCard(b, container.userCurrency()) { editing = b } }
            }
        }
    }
    editing?.let { b -> BudgetFormSheet(container, b, onClose = { editing = null }, onSaved = { editing = null }) }
    if (adding) BudgetFormSheet(container, null, onClose = { adding = false }, onSaved = { adding = false })
}

@Composable
private fun BudgetCard(b: Budget, currency: String, onClick: () -> Unit) {
    val c = Spent.colors
    val over = b.remaining < 0
    SurfaceCard(Modifier.padding(horizontal = 20.dp), onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconChip(b.icon, b.color, size = 44.dp)
                Column(Modifier.weight(1f)) {
                    Text(b.name, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    if (b.periodStart.isNotEmpty()) Text("${b.periodStart.dateShort()} to ${b.periodEnd.dateShort()}", color = c.textSecondary, fontSize = 12.5.sp)
                }
                Text(if (over) "Over" else "${b.percentUsed.toInt()}%", color = if (over) c.expense else c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }
            ProgressBar((b.percentUsed / 100.0).toFloat(), over = over)
            Row {
                Text("${formatMoney(b.spent, currency)} of ${formatMoney(b.amount, currency)}", color = c.textSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text(
                    if (over) "${formatMoney(-b.remaining, currency)} over" else "${formatMoney(b.remaining, currency)} left",
                    color = if (over) c.expense else c.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun BudgetFormSheet(container: AppContainer, editing: Budget?, onClose: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    val boot = bootstrapData(container)
    val currency = container.userCurrency()
    val categories = boot?.expenseCategories.orEmpty().filter { !it.isArchived }
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var amount by remember { mutableStateOf(editing?.let { plainAmount(it.amount, currency) } ?: "") }
    var period by remember { mutableStateOf(editing?.period ?: "MONTHLY") }
    var start by remember { mutableStateOf(editing?.startDate?.takeIf { it.isNotEmpty() }?.toLocalDate() ?: LocalDate.now().withDayOfMonth(1)) }
    var end by remember { mutableStateOf(editing?.endDate?.toLocalDate() ?: LocalDate.now().plusMonths(1)) }
    var rollover by remember { mutableStateOf(editing?.rollover ?: false) }
    var picked by remember { mutableStateOf(editing?.categories?.map { it.categoryId }?.toSet() ?: emptySet()) }
    var icon by remember { mutableStateOf(editing?.icon ?: "piggy-bank") }
    var color by remember { mutableStateOf(editing?.color ?: "violet") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun save() {
        error = null
        if (name.isBlank()) return run { error = "Name is required" }
        val value = amount.toDoubleOrNull() ?: 0.0
        if (value <= 0) return run { error = "Enter an amount above 0" }
        val payload = buildMap<String, Any?> {
            put("name", name.trim())
            put("amount", value)
            put("period", period)
            put("startDate", start.toIsoStart())
            if (period == "CUSTOM") put("endDate", end.toIsoStart())
            put("rollover", rollover)
            put("color", color)
            put("icon", icon)
            put("categoryIds", picked.toList())
        }
        saving = true
        scope.launch {
            val problem = if (editing != null) container.repo.act("updateBudgetAction", editing.id, payload) else container.repo.act("createBudgetAction", payload)
            saving = false
            if (problem != null) error = problem else onSaved()
        }
    }

    FormSheet(
        if (editing != null) "Edit budget" else "New budget",
        onClose,
        ::save,
        saving = saving,
        error = error,
        extraActions = if (editing != null) {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(
                        if (editing.isArchived) "Restore" else "Archive",
                        {
                            scope.launch {
                                val problem = container.repo.act(if (editing.isArchived) "restoreBudgetAction" else "archiveBudgetAction", editing.id)
                                if (problem != null) error = problem else onSaved()
                            }
                        },
                        Modifier.weight(1f),
                        icon = "archive",
                    )
                    SecondaryButton(
                        "Delete",
                        {
                            scope.launch {
                                val problem = container.repo.act("deleteBudgetAction", editing.id)
                                if (problem != null) error = problem else onSaved()
                            }
                        },
                        Modifier.weight(1f),
                        icon = "trash-2",
                        destructive = true,
                    )
                }
            }
        } else {
            null
        },
    ) {
        PillField("Name", name, { name = it }, placeholder = "e.g. Food and dining")
        AmountField(amount, { amount = it }, currency, label = "Limit", big = false)
        SectionLabel("Repeats")
        ChipFlow { PERIODS.forEach { (v, label) -> SelectChip(label, period == v, { period = v }) } }
        DateField(if (period == "CUSTOM") "From" else "Starts", start, { start = it })
        if (period == "CUSTOM") DateField("Until", end, { end = it })
        ToggleRow("Roll over", "Unused money carries to the next period", rollover, { rollover = it })
        SectionLabel("Categories (none means all spending)")
        ChipFlow {
            categories.forEach { cat ->
                SelectChip(cat.name, cat.id in picked, { picked = if (cat.id in picked) picked - cat.id else picked + cat.id }, leadingIcon = cat.icon)
            }
        }
        SectionLabel("Icon")
        IconPicker(icon, BUDGET_ICONS, color) { icon = it }
        SectionLabel("Colour")
        SwatchPicker(color, SWATCH_IDS) { color = it }
    }
}
