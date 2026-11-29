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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.spent.data.fmtMonthShortYear
import app.spent.data.toDeviceDate
import app.spent.ui.components.LucideIcon
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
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

/** A ring that fills clockwise with the percent, as on the website. */
@Composable
fun ProgressRing(percent: Double, size: Dp, track: Color, fill: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shown by animateFloatAsState((percent.coerceIn(0.0, 100.0) / 100.0).toFloat(), animationSpec = tween(900), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = (size.toPx() * 0.115f).let { Math.round(it).toFloat() }
            val inset = stroke / 2
            val arc = androidx.compose.ui.geometry.Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft, arc, style = Stroke(stroke))
            drawArc(fill, -90f, 360f * shown, false, topLeft, arc, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
fun GoalsScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.goals.start() }
    val state by container.repo.goals.state.collectAsStateWithLifecycle()
    val goals = state.data
    var open by remember { mutableStateOf<Goal?>(null) }
    var editing by remember { mutableStateOf<Goal?>(null) }
    var adding by remember { mutableStateOf(false) }
    val sky = if (c.isDark) Color(0xFF0F1D2B) else Color(0xFFC4E4FF)
    val skyText = if (c.isDark) Color(0xFFCFE8FF) else Color(0xFF123049)
    val skyText2 = if (c.isDark) Color(0xFFA9CBE8) else Color(0xFF26506F)

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 160.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item(key = "head") {
            Row(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 28.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Goals", color = c.accentHover, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, modifier = Modifier.weight(1f))
                SquareIconButton("plus", "New goal", { adding = true }, filled = true)
            }
        }
        if (goals == null) {
            items(3, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(110.dp)) }
        } else if (goals.isEmpty()) {
            item(key = "empty") { EmptyState("target", "No goals yet", "Set a savings target and track your progress toward it.") }
        } else {
            val active = goals.filter { it.status == "ACTIVE" }
            val completed = goals.filter { it.status == "COMPLETED" }
            val archived = goals.filter { it.status == "ARCHIVED" }
            val closest = active.maxByOrNull { it.percent }
            val months = closest?.targetDate?.let { maxOf(1L, ChronoUnit.MONTHS.between(LocalDate.now().withDayOfMonth(1), it.toDeviceDate().withDayOfMonth(1))) }
            val monthly = if (closest != null && months != null) closest.remaining / months else null
            if (closest != null) item(key = "closest") {
                Row(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(sky).padding(22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    ProgressRing(closest.percent, 124.dp, Color.White, Color(0xFF1B4F7A)) {
                        Text("${closest.percent.roundToInt()}%", color = skyText, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Closest goal", color = skyText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(closest.name, color = skyText, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                        Text("${formatMoney(closest.currentAmount, closest.currency)} of ${formatMoney(closest.targetAmount, closest.currency)}", color = skyText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                        Text(
                            (closest.targetDate?.let { "Due ${it.toDeviceDate().fmtMonthShortYear()}" } ?: "No deadline") + (if (monthly != null) " · ${formatMoney(monthly, closest.currency)} / month" else ""),
                            color = skyText2, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
            item(key = "all") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("All goals", color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { (active + completed).forEach { g -> GoalCard(g) { open = g } } }
                }
            }
            if (archived.isNotEmpty()) item(key = "archived") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Archived", color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Column(Modifier.alpha(0.6f), verticalArrangement = Arrangement.spacedBy(10.dp)) { archived.forEach { g -> GoalCard(g) { open = g } } }
                }
            }
        }
    }
    open?.let { g -> GoalDetailSheet(container, g, onClose = { open = null }, onEdit = { editing = g; open = null }) }
    editing?.let { g -> GoalFormSheet(container, g, onClose = { editing = null }, onSaved = { editing = null }) }
    if (adding) GoalFormSheet(container, null, onClose = { adding = false }, onSaved = { adding = false })
}

@Composable
private fun GoalCard(g: Goal, onClick: () -> Unit) {
    val c = Spent.colors
    if (g.status == "COMPLETED") {
        SurfaceCard(Modifier.fillMaxWidth(), onClick = onClick, color = c.accentSubtle) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(c.accent), contentAlignment = Alignment.Center) { LucideIcon("check", size = 22.dp, tint = c.textOnAccent, strokeWidth = 2.5f) }
                Column(Modifier.weight(1f)) {
                    Text(g.name, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Completed · ${formatMoney(g.currentAmount, g.currency)}", color = c.accentHover, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        return
    }
    SurfaceCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconChip(g.icon, g.color, size = 52.dp)
                Column(Modifier.weight(1f)) {
                    Text(g.name, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(g.targetDate?.let { "Due ${it.toDeviceDate().fmtMonthShortYear()}" } ?: "No deadline", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatMoney(g.currentAmount, g.currency), color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("of ${formatMoney(g.targetAmount, g.currency)}", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1)
                }
            }
            ProgressBar((g.percent / 100.0).toFloat(), Modifier.padding(top = 12.dp))
        }
    }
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
