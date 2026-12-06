package app.spent.ui.screens

import app.spent.ui.components.spoken
import app.spent.ui.components.readyToOpen
import app.spent.ui.components.closeSheet
import app.spent.ui.components.FitText
import app.spent.ui.components.card
import app.spent.ui.components.RetryNote
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.LoadFailed
import app.spent.ui.components.pressable
import app.spent.data.toMinor
import app.spent.data.toMajor
import app.spent.data.fmtMonthYear
import app.spent.data.fmtShort
import app.spent.data.fmtLong
import app.spent.ui.components.compactMoney
import app.spent.ui.components.SelectField
import app.spent.ui.components.HeroAmountField
import kotlin.math.roundToLong
import androidx.compose.ui.text.style.TextAlign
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
import kotlinx.serialization.json.put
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
import app.spent.ui.theme.fadeUpOnAppear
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
    val sky = c.infoSubtle
    val skyText = c.textPrimary
    val skyText2 = c.textSecondary

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 160.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item(key = "head") {
            Row(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 28.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Goals", color = c.textPrimary, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, modifier = Modifier.weight(1f))
                SquareIconButton("plus", "New goal", { adding = true }, filled = true)
            }
        }
        if (state.stale) {
            item(key = "stale") { StaleBanner(state.offline, state.refreshing, { container.repo.goals.refresh() }, Modifier.padding(horizontal = 20.dp)) }
        }
        if (state.failed) {
            item(key = "failed") { LoadFailed(state.error, { container.repo.goals.refresh() }) }
        } else if (goals == null) {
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
                    ProgressRing(closest.percent, 124.dp, c.surface2, c.info) {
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
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { (active + completed).forEachIndexed { i, g -> GoalCard(g, i) { open = g } } }
                }
            }
            if (archived.isNotEmpty()) item(key = "archived") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Archived", color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Column(Modifier.alpha(0.6f), verticalArrangement = Arrangement.spacedBy(10.dp)) { archived.forEachIndexed { i, g -> GoalCard(g, i) { open = g } } }
                }
            }
        }
    }
    open?.let { g -> GoalDetailSheet(container, g, onClose = { open = null }, onEdit = { editing = g; open = null }) }
    editing?.let { g -> GoalFormSheet(container, g, onClose = { editing = null }, onSaved = { editing = null }) }
    if (adding) GoalFormSheet(container, null, onClose = { adding = false }, onSaved = { adding = false })
}

@Composable
private fun GoalCard(g: Goal, index: Int = 0, onClick: () -> Unit) {
    val c = Spent.colors
    if (g.status == "COMPLETED") {
        SurfaceCard(Modifier.fillMaxWidth().fadeUpOnAppear(index), onClick = onClick, color = c.accentSubtle) {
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
    SurfaceCard(Modifier.fillMaxWidth().fadeUpOnAppear(index), onClick = onClick) {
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

private val WEB_GOAL_ICONS = listOf("target", "plane", "laptop", "house", "car-front", "gift", "graduation-cap", "heart", "baby", "bike", "smartphone", "luggage")
private val WEB_GOAL_COLORS = listOf("blue", "emerald", "amber", "violet", "rose")

private class Contribution(val id: String, val title: String, val date: LocalDate, val amount: Long, val currency: String, val account: String)

private fun monthsLeft(goal: Goal): Int? {
    val d = goal.targetDate?.toDeviceDate() ?: return null
    val months = ChronoUnit.MONTHS.between(java.time.YearMonth.from(LocalDate.now()), java.time.YearMonth.from(d)).toInt()
    return maxOf(1, months)
}

/** A goal's details (web goal-details.tsx): progress ring, on-track note, Add money, contributions, actions. */
@Composable
internal fun GoalDetailSheet(container: AppContainer, goal: Goal, onClose: () -> Unit, onEdit: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var contributions by remember { mutableStateOf<List<Contribution>?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var contribute by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var reload by remember { mutableStateOf(0) }
    var contributionsFailed by remember { mutableStateOf(false) }
    val tick by container.repo.tick.collectAsStateWithLifecycle()
    LaunchedEffect(goal.id, reload, tick) {
        val loaded = runCatching {
            val raw = container.api.query("goalContributions", kotlinx.serialization.json.buildJsonObject { put("id", goal.id) })
            (raw as kotlinx.serialization.json.JsonArray).map { el ->
                val o = el as kotlinx.serialization.json.JsonObject
                fun s(k: String) = (o[k] as? kotlinx.serialization.json.JsonPrimitive)?.content ?: ""
                Contribution(
                    s("id"),
                    s("title"),
                    s("date").toDeviceDate(),
                    s("amount").toLongOrNull() ?: 0L,
                    s("currency").ifEmpty { goal.currency },
                    ((o["account"] as? kotlinx.serialization.json.JsonObject)?.get("name") as? kotlinx.serialization.json.JsonPrimitive)?.content ?: "",
                )
            }
        }.getOrNull()
        if (loaded != null) contributions = loaded
        contributionsFailed = loaded == null
    }
    val sky = c.infoSubtle
    val skyText = c.textPrimary
    val skyText2 = c.textSecondary
    val months = monthsLeft(goal)
    val monthly = months?.let { goal.remaining.toDouble() / it }
    val active = goal.status == "ACTIVE"

    if (!readyToOpen(contributions != null || contributionsFailed)) return
    DetailSheet("Goal details", onClose) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(sky).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ProgressRing(goal.percent, 168.dp, c.surface2, c.info) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${goal.percent.roundToInt()}%", color = skyText, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp)
                    Text("saved", color = skyText2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Row(Modifier.padding(top = 14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Saved" to goal.currentAmount, "Target" to goal.targetAmount, "To go" to goal.remaining).forEach { (label, value) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, color = skyText2, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                        FitText(formatMoney(value, goal.currency), skyText, 18.sp, FontWeight.Bold, Modifier.padding(top = 2.dp))
                    }
                }
            }
        }

        if (active && goal.targetDate != null && monthly != null) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.accentSubtle).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.accent), contentAlignment = Alignment.Center) { LucideIcon("trending-up", size = 18.dp, tint = c.textOnAccent) }
                Text(
                    "On track. ${formatMoney(monthly.roundToLong(), goal.currency)} a month reaches your goal by ${goal.targetDate.toDeviceDate().fmtMonthYear()}.",
                    color = c.accentHover,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (active) PrimaryButton("Add money", { contribute = true }, icon = "plus", enabled = !busy, large = true)

        Column {
            Text("Contributions", color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val list = contributions
                if (list == null && contributionsFailed) {
                    RetryNote("Couldn't load the contributions.", { contributionsFailed = false; reload++ })
                } else if (list == null) {
                    Text("Loading…", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
                } else if (list.isEmpty()) {
                    Text("No contributions yet.", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
                } else {
                    list.forEach { t ->
                        Row(
                            Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon("plus", size = 18.dp, tint = c.accent) }
                            Column(Modifier.weight(1f)) {
                                Text(t.title, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${t.date.fmtShort()} · from ${t.account}", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                            }
                            Text("+" + formatMoney(t.amount, t.currency), color = c.income, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton("Edit", onEdit, Modifier.weight(1f), icon = "pencil", enabled = !busy)
            SecondaryButton(
                if (goal.status == "ARCHIVED") "Unarchive" else "Archive",
                {
                    busy = true
                    scope.launch {
                        val problem = container.repo.act("setGoalStatusAction", goal.id, if (goal.status == "ARCHIVED") "ACTIVE" else "ARCHIVED")
                        busy = false
                        if (problem != null) {
                            toast(context, problem)
                        } else {
                            toast(context, if (goal.status == "ARCHIVED") "Goal unarchived" else "Goal archived")
                            closeSheet(onClose)
                        }
                    }
                },
                Modifier.weight(1f),
                icon = if (goal.status == "ARCHIVED") "archive-restore" else "archive",
                enabled = !busy,
            )
            SecondaryButton("", { confirmDelete = true }, icon = "trash-2", destructive = true, enabled = !busy)
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            "Delete this goal?",
            "Goals with contributions are archived instead.",
            confirmLabel = "Delete",
            destructive = true,
            busy = busy,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                busy = true
                scope.launch {
                    val raw = runCatching { container.repo.actRaw("deleteGoalAction", goal.id) }.getOrNull()
                    busy = false
                    confirmDelete = false
                    val obj = raw as? kotlinx.serialization.json.JsonObject
                    val err = (obj?.get("error") as? kotlinx.serialization.json.JsonPrimitive)?.content
                    if (err != null && err != "null") {
                        toast(context, err)
                    } else {
                        val archived = (obj?.get("archived") as? kotlinx.serialization.json.JsonPrimitive)?.content == "true"
                        toast(context, if (archived) "Goal archived (it has contributions)" else "Goal deleted")
                        closeSheet(onClose)
                    }
                }
            },
        )
    }
    if (contribute) ContributeSheet(container, goal, onClose = { contribute = false }, onDone = { contribute = false; reload++ })
}

/** The "Add money" sheet of a goal (web contribute-dialog.tsx). */
@Composable
private fun ContributeSheet(container: AppContainer, goal: Goal, onClose: () -> Unit, onDone: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val months = monthsLeft(goal)
    val monthlyMinor = months?.let { goal.remaining.toDouble() / it }
    val monthlyMajor = monthlyMinor?.let { Math.round(toMajor(it.roundToLong(), goal.currency)).toString() }
    val presets = remember(goal.remaining, goal.currency) {
        val majorRemaining = toMajor(goal.remaining, goal.currency)
        listOf(0.1, 0.25, 0.5).map { f -> maxOf(1L, Math.round(majorRemaining * f)) }.distinct().map { it.toString() }
    }
    val amountMinor = amount.toDoubleOrNull()?.let { toMinor(it, goal.currency) } ?: 0L
    val projected = goal.currentAmount + amountMinor

    FormSheet(
        "Add money",
        onClose,
        onSave = {
            error = null
            val value = amount.toDoubleOrNull() ?: 0.0
            if (amount.isEmpty()) return@FormSheet
            if (value <= 0) {
                error = "Enter an amount"
                return@FormSheet
            }
            saving = true
            scope.launch {
                val problem = container.repo.act("contributeToGoalAction", goal.id, mapOf("amount" to value))
                saving = false
                if (problem != null) {
                    error = problem
                } else {
                    toast(context, if (goal.account != null) "Set aside for ${goal.name}" else "Added to ${goal.name}")
                    onDone()
                }
            }
        },
        saveLabel = if (amount.isNotEmpty()) "Add ${formatMoney(amountMinor, goal.currency)}" else "Add money",
        saving = saving,
        error = error,
    ) {
        Column(Modifier.fillMaxWidth().card(RoundedCornerShape(24.dp)).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconChip(goal.icon, goal.color, size = 44.dp)
                Column(Modifier.weight(1f)) {
                    Text(goal.name, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${formatMoney(goal.currentAmount, goal.currency)} of ${formatMoney(goal.targetAmount, goal.currency)}", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                }
                Text("${goal.percent.roundToInt()}%", color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
            ProgressBar((goal.percent / 100.0).toFloat(), Modifier.padding(top = 10.dp))
        }
        HeroAmountField(
            amount,
            { amount = it },
            goal.currency,
            footer = if (amount.isNotEmpty()) "${goal.name} will be ${formatMoney(projected, goal.currency)} of ${formatMoney(goal.targetAmount, goal.currency)}" else null,
        )
        if (goal.account != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Saved in")
                Box(Modifier.fillMaxWidth().height(52.dp).card(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                    Text(goal.account.name, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "This money is already in ${goal.account.name}. It is set aside for this goal, not moved, and can only come from what is not already set aside for other goals.",
                    color = c.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
        }
        ChipFlow {
            presets.forEach { p -> SelectChip(compactMoney(toMinor(p.toDouble(), goal.currency), goal.currency), amount == p, { amount = p }) }
            if (monthlyMajor != null) SelectChip("Monthly amount", amount == monthlyMajor, { amount = monthlyMajor })
        }
        if (monthlyMinor != null && goal.targetDate != null) {
            Text("Needs ${formatMoney(monthlyMinor.roundToLong(), goal.currency)} a month to finish by ${goal.targetDate.toDeviceDate().fmtMonthYear()}.", color = c.textSecondary, fontSize = 13.sp, lineHeight = 20.sp)
        }
    }
}

/** Create or edit a goal (web goal-form.tsx). */
@Composable
fun GoalFormSheet(container: AppContainer, editing: Goal?, onClose: () -> Unit, onSaved: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val boot = bootstrapData(container)
    val currency = editing?.currency ?: container.userCurrency()
    val accounts = boot?.accounts.orEmpty().filter { !it.isArchived && it.currency == currency }
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var target by remember { mutableStateOf(editing?.let { plainAmount(it.targetAmount, currency) } ?: "") }
    var date by remember { mutableStateOf<LocalDate?>(editing?.targetDate?.toLocalDate()) }
    // null: not chosen yet; "none": tracked by hand; otherwise an account id.
    var accountSel by remember { mutableStateOf<String?>(if (editing != null) (editing.accountId ?: "none") else null) }
    var icon by remember { mutableStateOf(editing?.icon ?: "target") }
    var color by remember { mutableStateOf(editing?.color ?: "blue") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var targetError by remember { mutableStateOf<String?>(null) }
    var accountError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }

    fun save() {
        error = null
        nameError = null
        targetError = null
        accountError = null
        if (accountSel == null && accounts.isNotEmpty()) {
            accountError = "Choose the account you save this in, or pick the track-it-myself option"
            return
        }
        if (name.isBlank()) {
            nameError = "Name is required"
            return
        }
        val value = target.toDoubleOrNull() ?: 0.0
        if (value <= 0) {
            targetError = "Enter a target amount"
            return
        }
        val payload = buildMap<String, Any?> {
            put("name", name.trim())
            put("targetAmount", value)
            put("targetDate", date?.toIsoStart())
            put("accountId", accountSel?.takeIf { it != "none" })
            put("icon", icon)
            put("color", color)
        }
        saving = true
        scope.launch {
            val problem = if (editing != null) container.repo.act("updateGoalAction", editing.id, payload) else container.repo.act("createGoalAction", payload)
            saving = false
            if (problem != null) {
                error = problem
            } else {
                toast(context, if (editing != null) "Goal updated" else "Goal created")
                closeSheet(onSaved)
            }
        }
    }

    FormSheet(
        if (editing != null) "Edit goal" else "New goal",
        onClose,
        ::save,
        saveLabel = if (editing != null) "Save changes" else "Create goal",
        saving = saving,
        error = error,
    ) {
        BootstrapNotice(container)
        PillField("Name", name, { name = it }, placeholder = "e.g. Emergency fund", error = nameError)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AmountField(target, { target = it }, currency, Modifier.weight(1f), label = "Target amount", big = false, error = targetError)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Target date")
                val d = date
                Row(
                    Modifier.fillMaxWidth().height(56.dp).card(RoundedCornerShape(20.dp)).pressable({ pickDate = true }, scaleTo = 0.985f).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LucideIcon("calendar", size = 16.dp, tint = c.textSecondary)
                    Text(d?.fmtLong() ?: "Optional", color = if (d == null) c.textSecondary else c.textPrimary, fontSize = 14.sp, fontWeight = if (d == null) FontWeight.Normal else FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                    if (d != null) Box(Modifier.spoken("Clear date").size(24.dp).pressable({ date = null }, scaleTo = 0.85f), contentAlignment = Alignment.Center) { LucideIcon("x", size = 16.dp, tint = c.textSecondary) }
                }
            }
        }
        if (pickDate) {
            PickDateDialog(date ?: LocalDate.now(), onPick = { date = it; pickDate = false }, onDismiss = { pickDate = false })
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectField(
                "Saving account",
                when (accountSel) {
                    null -> null
                    "none" -> "None, I will track it myself"
                    else -> accounts.firstOrNull { it.id == accountSel }?.let { "${it.name} (${it.currency})" }
                },
                listOf<Pair<String, String>>("none" to "None, I will track it myself") + accounts.map { it.id to "${it.name} (${it.currency})" },
                { accountSel = it; accountError = null },
                placeholder = "Which account do you save this in?",
                error = accountError != null,
            )
            if (accountError != null) Text(accountError!!, color = c.expense, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
            Text(
                "The account this goal's money sits in. When money arrives there you will be asked if it is for a goal, and spending from that account warns you before it touches money set aside for goals.",
                color = c.textSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Icon")
            IconPicker(if (icon in WEB_GOAL_ICONS) icon else icon, if (icon in WEB_GOAL_ICONS) WEB_GOAL_ICONS else listOf(icon) + WEB_GOAL_ICONS, color) { icon = it }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Colour")
            SwatchPicker(color, if (color in WEB_GOAL_COLORS) WEB_GOAL_COLORS else listOf(color) + WEB_GOAL_COLORS) { color = it }
        }
        if (editing != null) SecondaryButton("Discard", { closeSheet(onClose) }, Modifier.fillMaxWidth())
    }
}
