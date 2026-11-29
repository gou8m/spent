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
import app.spent.data.GOAL_ICONS
import app.spent.data.Goal
import app.spent.data.SWATCH_IDS
import app.spent.data.dateLong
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
fun GoalsScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.goals.start() }
    val state by container.repo.goals.state.collectAsStateWithLifecycle()
    val goals = state.data
    var open by remember { mutableStateOf<Goal?>(null) }
    var editing by remember { mutableStateOf<Goal?>(null) }
    var adding by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { StackHeader("Goals", onBack) { SquareIconButton("plus", "New goal", { adding = true }, filled = true) } }
        if (goals == null) {
            items(3, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(110.dp)) }
        } else {
            val list = goals.filter { it.status != "ARCHIVED" }
            if (list.isEmpty()) {
                item {
                    EmptyState("target", "No goals yet", "Save towards something. Add money any time and watch the bar fill.") {
                        PrimaryButton("New goal", { adding = true }, Modifier.padding(horizontal = 20.dp), icon = "plus")
                    }
                }
            }
            items(list, key = { it.id }) { g ->
                SurfaceCard(Modifier.padding(horizontal = 20.dp), onClick = { open = g }) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IconChip(g.icon, g.color, size = 44.dp)
                            Column(Modifier.weight(1f)) {
                                Text(g.name, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(if (g.status == "COMPLETED") "Reached" else g.targetDate?.let { "By ${it.dateLong()}" } ?: "No date", color = c.textSecondary, fontSize = 12.5.sp)
                            }
                            Text("${g.percent.toInt()}%", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        ProgressBar((g.percent / 100.0).toFloat())
                        Text("${formatMoney(g.currentAmount, g.currency)} of ${formatMoney(g.targetAmount, g.currency)}", color = c.textSecondary, fontSize = 13.sp)
                    }
                }
            }
        }
    }
    open?.let { g -> GoalDetailSheet(container, g, onClose = { open = null }, onEdit = { editing = g; open = null }) }
    editing?.let { g -> GoalFormSheet(container, g, onClose = { editing = null }, onSaved = { editing = null }) }
    if (adding) GoalFormSheet(container, null, onClose = { adding = false }, onSaved = { adding = false })
}

@Composable
private fun GoalDetailSheet(container: AppContainer, goal: Goal, onClose: () -> Unit, onEdit: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    FormSheet(
        goal.name,
        onClose,
        onSave = {
            error = null
            val value = amount.toDoubleOrNull() ?: 0.0
            if (value <= 0) return@FormSheet run { error = "Enter an amount" }
            saving = true
            scope.launch {
                val problem = container.repo.act("contributeToGoalAction", goal.id, mapOf("amount" to value))
                saving = false
                if (problem != null) error = problem else onClose()
            }
        },
        saveLabel = "Add money",
        saving = saving,
        error = error,
        height = 560,
        extraActions = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Edit", onEdit, Modifier.weight(1f), icon = "pencil")
                SecondaryButton(
                    "Archive",
                    {
                        scope.launch {
                            val problem = container.repo.act("setGoalStatusAction", goal.id, "ARCHIVED")
                            if (problem != null) error = problem else onClose()
                        }
                    },
                    Modifier.weight(1f),
                    icon = "archive",
                )
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconChip(goal.icon, goal.color, size = 54.dp)
            Column(Modifier.weight(1f)) {
                Text(formatMoney(goal.currentAmount, goal.currency), color = c.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp)
                Text("of ${formatMoney(goal.targetAmount, goal.currency)}", color = c.textSecondary, fontSize = 14.sp)
            }
        }
        ProgressBar((goal.percent / 100.0).toFloat())
        Text("${formatMoney(goal.remaining, goal.currency)} to go", color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        AmountField(amount, { amount = it }, goal.currency, label = "Add to this goal", big = false)
    }
}

@Composable
fun GoalFormSheet(container: AppContainer, editing: Goal?, onClose: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    val boot = bootstrapData(container)
    val currency = editing?.currency ?: container.userCurrency()
    val accounts = boot?.accounts.orEmpty().filter { !it.isArchived && it.currency == currency }
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var target by remember { mutableStateOf(editing?.let { plainAmount(it.targetAmount, currency) } ?: "") }
    var hasDate by remember { mutableStateOf(editing?.targetDate != null) }
    var date by remember { mutableStateOf(editing?.targetDate?.toLocalDate() ?: LocalDate.now().plusMonths(6)) }
    var accountId by remember { mutableStateOf(editing?.accountId) }
    var icon by remember { mutableStateOf(editing?.icon ?: "target") }
    var color by remember { mutableStateOf(editing?.color ?: "indigo") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun save() {
        error = null
        if (name.isBlank()) return run { error = "Name is required" }
        val value = target.toDoubleOrNull() ?: 0.0
        if (value <= 0) return run { error = "Enter a target amount" }
        val payload = buildMap<String, Any?> {
            put("name", name.trim())
            put("targetAmount", value)
            put("targetDate", if (hasDate) date.toIsoStart() else null)
            put("accountId", accountId)
            put("icon", icon)
            put("color", color)
        }
        saving = true
        scope.launch {
            val problem = if (editing != null) container.repo.act("updateGoalAction", editing.id, payload) else container.repo.act("createGoalAction", payload)
            saving = false
            if (problem != null) error = problem else onSaved()
        }
    }

    FormSheet(
        if (editing != null) "Edit goal" else "New goal",
        onClose,
        ::save,
        saving = saving,
        error = error,
        extraActions = if (editing != null) {
            {
                SecondaryButton(
                    "Delete goal",
                    {
                        scope.launch {
                            val problem = container.repo.act("deleteGoalAction", editing.id)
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
        PillField("Name", name, { name = it }, placeholder = "e.g. New laptop")
        AmountField(target, { target = it }, currency, label = "Target", big = false)
        ToggleRow("Target date", "Optional", hasDate, { hasDate = it })
        if (hasDate) DateField(null, date, { date = it })
        SectionLabel("Saved in (optional)")
        ChipFlow {
            SelectChip("Anywhere", accountId == null, { accountId = null })
            accounts.forEach { a -> SelectChip(a.name, accountId == a.id, { accountId = a.id }, leadingIcon = a.icon) }
        }
        SectionLabel("Icon")
        IconPicker(icon, GOAL_ICONS, color) { icon = it }
        SectionLabel("Colour")
        SwatchPicker(color, SWATCH_IDS) { color = it }
    }
}
