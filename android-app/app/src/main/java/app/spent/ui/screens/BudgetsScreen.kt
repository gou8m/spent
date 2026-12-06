package app.spent.ui.screens

import app.spent.ui.components.spoken
import app.spent.ui.components.closeSheet
import app.spent.ui.components.card
import app.spent.ui.components.RetryNote
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.LoadFailed
import app.spent.data.fmtLong
import app.spent.ui.components.Segmented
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
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import app.spent.core.ApiException
import app.spent.data.BudgetTx
import app.spent.data.fmtShort
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.pressable
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import app.spent.ui.theme.fadeUpOnAppear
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

private val MONTHS_LONG = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

/** "November v": opens a grid of the twelve months, with the year (and its arrows) on top. */
@Composable
fun MonthSelector(month: YearMonth, onChange: (YearMonth) -> Unit) {
    val c = Spent.colors
    var open by remember { mutableStateOf(false) }
    var year by remember(open) { mutableStateOf(month.year) }
    Box {
        Row(
            Modifier.height(44.dp).card(RoundedCornerShape(14.dp)).pressable({ open = true }, scaleTo = 0.96f).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(MONTHS_LONG[month.monthValue - 1], color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            LucideIcon("chevron-down", size = 16.dp, tint = c.textPrimary)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = c.surface, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.width(240.dp).padding(horizontal = 12.dp, vertical = 4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Box(Modifier.spoken("Previous year").size(36.dp).clip(RoundedCornerShape(14.dp)).pressable({ year -= 1 }, scaleTo = 0.9f), contentAlignment = Alignment.Center) { LucideIcon("chevron-left", size = 16.dp, tint = c.textSecondary) }
                    Text(year.toString(), color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Box(Modifier.spoken("Next year").size(36.dp).clip(RoundedCornerShape(14.dp)).pressable({ year += 1 }, scaleTo = 0.9f), contentAlignment = Alignment.Center) { LucideIcon("chevron-right", size = 16.dp, tint = c.textSecondary) }
                }
                for (row in 0 until 4) {
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (col in 0 until 3) {
                            val i = row * 3 + col
                            val on = year == month.year && i == month.monthValue - 1
                            Box(
                                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(14.dp)).background(if (on) c.accent else c.surface3).pressable({ onChange(YearMonth.of(year, i + 1)); open = false }, scaleTo = 0.94f),
                                contentAlignment = Alignment.Center,
                            ) { Text(MONTHS_LONG[i].take(3), color = if (on) c.textOnAccent else c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetsScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val currency = container.userCurrency()
    var month by remember { mutableStateOf(YearMonth.now()) }
    var reload by remember { mutableStateOf(0) }
    var budgets by remember { mutableStateOf<List<Budget>?>(null) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Budget?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<String?>(null) }
    var showArchived by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val tick by container.repo.tick.collectAsStateWithLifecycle()
    var shownMonth by remember { mutableStateOf<YearMonth?>(null) }
    var loadError by remember { mutableStateOf<ApiException?>(null) }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(month, reload, tick) {
        // Another month's figures must never sit under this month's name.
        if (shownMonth != month) { budgets = null; loadError = null }
        loading = true
        try {
            budgets = container.repo.budgetsFor(month.toString())
            shownMonth = month
            loadError = null
        } catch (e: ApiException) {
            shownMonth = month
            loadError = e
        }
        loading = false
    }
    val all = budgets
    val active = all?.filter { !it.isArchived } ?: emptyList()
    val archived = all?.filter { it.isArchived } ?: emptyList()
    val selected = all?.firstOrNull { it.id == selectedId }

    if (selected != null) {
        BudgetDetail(
            container, selected, currency,
            onBack = { selectedId = null },
            onEdit = { editing = selected },
            onArchive = { scope.launch { val p = container.repo.act("archiveBudgetAction", selected.id); if (p == null) { selectedId = null; reload++ } else message = p } },
            onDelete = { deleting = selected.id },
        )
    } else {
        val totalLimit = active.sumOf { it.amount }
        val totalSpent = active.sumOf { it.spent }
        val left = totalLimit - totalSpent
        val used = if (totalLimit == 0L) 0f else minOf(1f, totalSpent.toFloat() / totalLimit)
        val isCurrent = month == YearMonth.now()
        val daysLeft = if (isCurrent) ChronoUnit.DAYS.between(LocalDate.now(), month.atEndOfMonth()).toInt() else null
        LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 160.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            item(key = "head") {
                Row(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 28.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Budgets", color = c.textPrimary, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, modifier = Modifier.weight(1f))
                    MonthSelector(month) { month = it }
                }
            }
            if (all != null && loadError != null) {
                item(key = "stale") { StaleBanner(loadError!!.isNetwork, loading, { reload++ }, Modifier.padding(horizontal = 20.dp)) }
            }
            if (all == null && loadError != null && !loading) {
                item(key = "failed") { LoadFailed(loadError!!.message, { reload++ }) }
            } else if (all == null) {
                items(3, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(120.dp)) }
            } else {
                if (active.isNotEmpty()) item(key = "hero") {
                    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.heroBrush).padding(24.dp)) {
                        Text("Left to spend", color = c.heroTextSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(formatMoney(Math.round(app.spent.ui.theme.animatedAmount("budgets.left", left.toDouble())), currency), color = c.heroText, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.3).sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                        HeroBar(used, Modifier.padding(top = 14.dp))
                        Row(Modifier.padding(top = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${formatMoney(totalSpent, currency)} spent of ${formatMoney(totalLimit, currency)}", color = c.heroTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            if (daysLeft != null) Text("$daysLeft ${if (daysLeft == 1) "day" else "days"} left", color = c.heroTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (daysLeft != null) {
                            Text(
                                if (left > 0) "${formatMoney(left / (daysLeft + 1), currency)} a day for the ${if (daysLeft == 0) "last day" else "next ${daysLeft + 1} days"}" else "Nothing left to spend this month",
                                color = c.heroText, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 12.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                item(key = "cats") {
                    Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Categories", color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Row(
                            Modifier.height(36.dp).clip(CircleShape).background(c.accentSubtle).pressable({ adding = true }, scaleTo = 0.95f).padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            LucideIcon("plus", size = 14.dp, tint = c.accentHover, strokeWidth = 2.5f)
                            Text("New budget", color = c.accentHover, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (active.isEmpty()) {
                    item(key = "empty") {
                        EmptyState("calculator", "Plan your month", "Set a limit and see what is left.") {
                            PrimaryButton("Create a budget", { adding = true }, Modifier.padding(horizontal = 20.dp))
                        }
                    }
                } else {
                    item(key = "list") {
                        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            active.forEachIndexed { i, b -> BudgetCard(b, currency, i) { selectedId = b.id } }
                        }
                    }
                }
                if (archived.isNotEmpty()) {
                    item(key = "archived") {
                        Column(Modifier.padding(horizontal = 20.dp).animateContentSize()) {
                            Row(Modifier.fillMaxWidth().pressable({ showArchived = !showArchived }, scaleTo = 0.99f).padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("ARCHIVED (${archived.size})", color = c.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp)
                                LucideIcon(if (showArchived) "chevron-up" else "chevron-down", size = 18.dp, tint = c.textSecondary)
                            }
                            if (showArchived) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                archived.forEach { b ->
                                    Row(Modifier.fillMaxWidth().card(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        IconChip(b.icon, b.color, size = 40.dp)
                                        Text(b.name, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Row(Modifier.height(36.dp).clip(CircleShape).background(c.surface3).pressable({ scope.launch { val p = container.repo.act("restoreBudgetAction", b.id); if (p == null) reload++ else message = p } }, scaleTo = 0.95f).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            LucideIcon("archive-restore", size = 14.dp, tint = c.accentHover, strokeWidth = 2.25f)
                                            Text("Restore", color = c.accentHover, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Box(Modifier.spoken("Delete budget").size(36.dp).clip(CircleShape).pressable({ deleting = b.id }, scaleTo = 0.9f), contentAlignment = Alignment.Center) { LucideIcon("trash-2", size = 16.dp, tint = c.textSecondary) }
                                    }
                                }
                            }
                        }
                    }
                }
                if (message != null) item(key = "msg") { Text(message!!, color = c.expense, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 24.dp)) }
            }
        }
    }

    editing?.let { b -> BudgetFormSheet(container, b, onClose = { editing = null }, onSaved = { editing = null; reload++ }) }
    if (adding) BudgetFormSheet(container, null, onClose = { adding = false }, onSaved = { adding = false; reload++ })
    deleting?.let { id ->
        SpentSheet(onDismiss = { deleting = null }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                app.spent.ui.components.SheetTitleRow("Delete this budget?") { deleting = null }
                Text("Your transactions are not affected.", color = c.textSecondary, fontSize = 14.sp)
                SecondaryButton("Delete", { scope.launch { val p = container.repo.act("deleteBudgetAction", id); deleting = null; if (p == null) { selectedId = null; reload++ } else message = p } }, Modifier.fillMaxWidth(), destructive = true)
                SecondaryButton("Cancel", { deleting = null }, Modifier.fillMaxWidth())
            }
        }
    }
}

/** The thick track on the green cards: a pale track with a lighter-green fill. */
@Composable
private fun HeroBar(fraction: Float, modifier: Modifier = Modifier, over: Boolean = false) {
    val c = Spent.colors
    val shown by animateFloatAsState(fraction.coerceIn(0f, 1f), label = "heroBar")
    Box(modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(if (over) c.surface3 else Color.White.copy(alpha = 0.6f))) {
        Box(Modifier.fillMaxWidth(shown).height(12.dp).clip(CircleShape).background(if (over) c.expense else c.accent))
    }
}

@Composable
private fun BudgetCard(b: Budget, currency: String, index: Int = 0, onClick: () -> Unit) {
    val c = Spent.colors
    val over = b.spent > b.amount
    val near = !over && b.percentUsed >= 80
    SurfaceCard(Modifier.fillMaxWidth().then(Modifier.fadeUpOnAppear(index)), onClick = onClick, color = if (over) c.expenseSubtle else c.surface2) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconChip(b.icon, b.color, size = 40.dp)
                Text(b.name, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(
                    buildAnnotatedString {
                        append(formatMoney(b.spent, currency) + " ")
                        withStyle(SpanStyle(color = if (over) c.expense else c.textSecondary, fontWeight = FontWeight.Medium)) { append("/ " + formatMoney(b.amount, currency)) }
                    },
                    color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                )
            }
            ProgressBar((b.percentUsed / 100.0).toFloat(), Modifier.padding(top = 12.dp), over = over, warn = near)
            Text(
                if (over) "${formatMoney(b.spent - b.amount, currency)} over budget" else "${formatMoney(b.remaining, currency)} left",
                color = if (over) c.expense else c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = if (over) FontWeight.Bold else FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp),
            )
            if (b.hasExcludedCurrency) Text("Other-currency spending not included.", color = c.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
internal fun BudgetDetail(container: AppContainer, b: Budget, currency: String, onBack: () -> Unit, onEdit: () -> Unit, onArchive: () -> Unit, onDelete: () -> Unit) {
    val c = Spent.colors
    var txs by remember(b.id, b.periodStart) { mutableStateOf<List<BudgetTx>?>(null) }
    var menu by remember { mutableStateOf(false) }
    var txsFailed by remember(b.id, b.periodStart) { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    val tick by container.repo.tick.collectAsStateWithLifecycle()
    LaunchedEffect(b.id, b.periodStart, b.periodEnd, attempt, tick) {
        try {
            txs = container.repo.budgetTransactions(b.id, b.periodStart, b.periodEnd, currency)
            txsFailed = false
        } catch (e: ApiException) {
            txsFailed = true
        }
    }
    val over = b.spent > b.amount
    val start = b.periodStart.toLocalDate()
    val end = b.periodEnd.toLocalDate()
    val weekStart = start.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
    val weekCount = (ChronoUnit.WEEKS.between(weekStart, end.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))) + 1).toInt()
    val weeks = (0 until weekCount).map { i ->
        val ws = weekStart.plusWeeks(i.toLong())
        "Wk ${i + 1}" to (txs ?: emptyList()).filter { val d = it.date.toLocalDate(); !d.isBefore(ws) && d.isBefore(ws.plusWeeks(1)) }.sumOf { it.amount }
    }
    val maxWeek = maxOf(1L, weeks.maxOfOrNull { it.second } ?: 1L)
    val today = LocalDate.now()
    val daysElapsed = maxOf(1L, ChronoUnit.DAYS.between(start, today) + 1)
    val dailyAverage = b.spent / daysElapsed
    val length = ChronoUnit.DAYS.between(start, end) + 1
    val daysRemaining = ChronoUnit.DAYS.between(today, end) + 1
    val inPeriod = !today.isBefore(start) && daysRemaining >= 1
    val leftPerDay = if (inPeriod) maxOf(0L, b.remaining) / daysRemaining else null

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 160.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item(key = "head") {
            Column(Modifier.statusBarsPadding().padding(top = 20.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SquareIconButton("chevron-left", "Back", onBack)
                    Text(b.name, color = c.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    SquareIconButton("pencil", "Edit budget", onEdit)
                    Box {
                        SquareIconButton("ellipsis", "More options", { menu = true })
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = c.surface) {
                            DropdownMenuItem(text = { Text("Delete budget", color = c.expense, fontWeight = FontWeight.SemiBold) }, leadingIcon = { LucideIcon("trash-2", size = 16.dp, tint = c.expense) }, onClick = { menu = false; onDelete() })
                        }
                    }
                }
                Text("${MONTHS_LONG[start.monthValue - 1]} · ${b.period.lowercase().replaceFirstChar { it.uppercase() }} budget", color = c.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp).padding(top = 8.dp))
            }
        }
        item(key = "hero") {
            Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).then(if (over) Modifier.background(c.expenseSubtle) else Modifier.background(c.heroBrush)).padding(24.dp)) {
                Text(if (over) "Over budget by" else "Left to spend", color = if (over) c.expense else c.heroTextSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(formatMoney(if (over) b.spent - b.amount else b.remaining, currency), color = if (over) c.expense else c.heroText, fontSize = 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.3).sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                HeroBar(minOf(100.0, b.percentUsed).toFloat() / 100f, Modifier.padding(top = 14.dp), over)
                Row(Modifier.padding(top = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${formatMoney(b.spent, currency)} spent", color = if (over) c.expense else c.heroTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("${formatMoney(b.amount, currency)} limit · ${b.rawPercentUsed.roundToInt()}%", color = if (over) c.expense else c.heroTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item(key = "stats") {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f).card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text("Daily average", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                        Text(formatMoney(dailyAverage, currency), color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                    }
                    Column(Modifier.weight(1f).card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text("Period length", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                        Text("$length days", color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                if (leftPerDay != null) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.accentSubtle).padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text("Left to spend per day", color = c.accentHover, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (b.remaining > 0) "${formatMoney(leftPerDay, currency)} for ${if (daysRemaining == 1L) "today" else "the next $daysRemaining days"}" else "Nothing left in this budget",
                            color = c.accentHover, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
        item(key = "weeks") {
            Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(18.dp)) {
                Text("Spending by week", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.padding(top = 12.dp).fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom) {
                    weeks.forEach { (label, total) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.fillMaxWidth().height(maxOf(4f, total.toFloat() / maxWeek * 72f).dp).clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 4.dp, bottomEnd = 4.dp)).background(if (total > b.amount / weeks.size) c.expense else c.info))
                            Text(label, color = c.textSecondary, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        item(key = "in") {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("In this budget", color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                when {
                    txs == null && txsFailed -> RetryNote("Couldn't load these transactions.", { txsFailed = false; attempt++ })
                    txs == null -> Text("Loading…", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
                    txs!!.isEmpty() -> Text("No spending in this budget yet.", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
                    else -> txs!!.forEach { tx ->
                        Row(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            IconChip(tx.category?.icon ?: "circle", tx.category?.color ?: "slate", size = 44.dp)
                            Column(Modifier.weight(1f)) {
                                Text(tx.title, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tx.date.toLocalDate().fmtShort(), color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                            }
                            Text(formatMoney(-tx.amount, currency), color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item(key = "actions") {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(if (over) "Raise limit" else "Edit budget", onEdit, Modifier.weight(1f))
                SecondaryButton("Archive", onArchive, Modifier.weight(1f))
            }
        }
    }
}

/** Create or edit a budget (web budget-form.tsx). */
@Composable
fun BudgetFormSheet(container: AppContainer, editing: Budget?, onClose: () -> Unit, onSaved: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val boot = bootstrapData(container)
    val currency = container.userCurrency()
    val categories = boot?.expenseCategories.orEmpty().filter { !it.isArchived }
    // Each parent sits directly before its own sub-categories, as on the website.
    val grouped = remember(categories) {
        val kids = categories.filter { it.parentId != null }.groupBy { it.parentId }.mapValues { e -> e.value.sortedBy { it.name.lowercase() } }
        categories.filter { it.parentId == null }.sortedBy { it.name.lowercase() }.flatMap { listOf(it) + (kids[it.id] ?: emptyList()) }
    }
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var amount by remember { mutableStateOf(editing?.let { plainAmount(it.amount, currency) } ?: "") }
    var period by remember { mutableStateOf(editing?.period ?: "MONTHLY") }
    var start by remember { mutableStateOf(editing?.startDate?.takeIf { it.isNotEmpty() }?.toLocalDate() ?: LocalDate.now()) }
    var end by remember { mutableStateOf<LocalDate?>(editing?.endDate?.toLocalDate()) }
    var rollover by remember { mutableStateOf(editing?.rollover ?: false) }
    var picked by remember { mutableStateOf(editing?.categories?.map { it.categoryId }?.toSet() ?: emptySet()) }
    var icon by remember { mutableStateOf(editing?.icon ?: "calculator") }
    var color by remember { mutableStateOf(editing?.color ?: "violet") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var endError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }
    val iconChoices = if (icon in BUDGET_ICONS) BUDGET_ICONS else listOf(icon) + BUDGET_ICONS

    fun save() {
        error = null
        nameError = null
        amountError = null
        endError = null
        val value = amount.toDoubleOrNull() ?: 0.0
        if (name.isBlank()) nameError = "Name is required"
        if (value <= 0) amountError = "Amount must be greater than 0"
        if (period == "CUSTOM" && end == null) endError = "Custom periods need an end date"
        if (nameError != null || amountError != null || endError != null) return
        val payload = buildMap<String, Any?> {
            put("name", name.trim())
            put("amount", value)
            put("period", period)
            put("startDate", start.toIsoStart())
            if (period == "CUSTOM") put("endDate", end?.toIsoStart())
            put("rollover", rollover)
            put("color", color)
            put("icon", icon)
            put("categoryIds", picked.toList())
        }
        saving = true
        scope.launch {
            val problem = if (editing != null) container.repo.act("updateBudgetAction", editing.id, payload) else container.repo.act("createBudgetAction", payload)
            saving = false
            if (problem != null) {
                error = problem
            } else {
                toast(context, if (editing != null) "Budget updated" else "Budget created")
                closeSheet(onSaved)
            }
        }
    }

    FormSheet(
        if (editing != null) "Edit budget" else "New budget",
        onClose,
        ::save,
        saveLabel = if (editing != null) "Save changes" else "Create budget",
        saving = saving,
        error = error,
    ) {
        BootstrapNotice(container)
        IconColorRow(icon, color, iconChoices, { i, col -> icon = i; color = col }) {
            PillField("Budget name", name, { name = it }, Modifier.weight(1f), placeholder = "e.g. Monthly groceries", error = nameError)
        }
        AmountField(amount, { amount = it }, currency, label = "Limit", big = false, error = amountError)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Period")
            Segmented(PERIODS.map { it.first to it.second }, period, { period = it })
        }
        if (period == "CUSTOM") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OptionalDateField("Start date", start, { pickStart = true }, Modifier.weight(1f), null)
                Column(Modifier.weight(1f)) {
                    OptionalDateField("End date", end, { pickEnd = true }, Modifier.fillMaxWidth(), endError)
                }
            }
        }
        if (pickStart) PickDateDialog(start, onPick = { start = it; pickStart = false }, onDismiss = { pickStart = false })
        if (pickEnd) PickDateDialog(end ?: start, onPick = { end = it; pickEnd = false; endError = null }, onDismiss = { pickEnd = false })
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Categories counted (optional — leave empty to cover all spending)")
            // As the website: one closed field ("All spending" until something is picked) that opens the list.
            var pickerOpen by remember { mutableStateOf(false) }
            val chosen = grouped.filter { it.id in picked }
            Row(
                Modifier.fillMaxWidth().height(52.dp).card(RoundedCornerShape(18.dp)).pressable({ if (grouped.isNotEmpty()) pickerOpen = true }, scaleTo = 0.985f).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (chosen.isEmpty()) "All spending" else chosen.joinToString(", ") { it.name },
                    color = if (chosen.isEmpty()) c.textSecondary else c.textPrimary, fontSize = 15.sp, fontWeight = if (chosen.isEmpty()) FontWeight.Normal else FontWeight.SemiBold,
                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                LucideIcon("chevron-down", size = 16.dp, tint = c.textSecondary)
            }
            if (pickerOpen) {
                SpentSheet(onDismiss = { pickerOpen = false }) {
                    Column(Modifier.fillMaxWidth()) {
                        Box(Modifier.padding(horizontal = 24.dp)) { app.spent.ui.components.SheetTitleRow("Categories") { pickerOpen = false } }
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                Modifier.fillMaxWidth().height(48.dp).card(RoundedCornerShape(14.dp), if (picked.isEmpty()) c.accentSubtle else c.surface2).pressable({ picked = emptySet() }, scaleTo = 0.99f).padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text("All spending", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                if (picked.isEmpty()) LucideIcon("check", size = 18.dp, tint = c.accent, strokeWidth = 2.5f)
                            }
                            grouped.forEach { cat ->
                                val on = cat.id in picked
                                Row(
                                    Modifier.fillMaxWidth().height(48.dp).card(RoundedCornerShape(14.dp), if (on) c.accentSubtle else c.surface2).pressable({ picked = if (on) picked - cat.id else picked + cat.id }, scaleTo = 0.99f).padding(start = if (cat.parentId != null) 30.dp else 14.dp, end = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    LucideIcon(cat.icon, size = 18.dp, tint = c.textSecondary)
                                    Text(cat.name, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    if (on) LucideIcon("check", size = 18.dp, tint = c.accent, strokeWidth = 2.5f)
                                }
                            }
                        }
                    }
                }
            }
            Text("Only $currency transactions count.", color = c.textMuted, fontSize = 12.sp, lineHeight = 19.sp, modifier = Modifier.padding(start = 4.dp, top = 2.dp))
        }
        ToggleCard("Roll over unused amount", "Carry what's left (or overspent) into next period.", rollover) { rollover = it }
    }
}

/** A date shown as a pill with a label above it; "Optional" until a date is set. */
@Composable
fun OptionalDateField(label: String, value: LocalDate?, onClick: () -> Unit, modifier: Modifier = Modifier, error: String? = null) {
    val c = Spent.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(label)
        Row(
            Modifier.fillMaxWidth().height(52.dp).card(RoundedCornerShape(18.dp)).pressable(onClick, scaleTo = 0.985f).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LucideIcon("calendar", size = 16.dp, tint = c.textSecondary)
            Text(value?.fmtLong() ?: "Pick a date", color = if (value == null) c.textSecondary else c.textPrimary, fontSize = 14.sp, fontWeight = if (value == null) FontWeight.Normal else FontWeight.SemiBold, maxLines = 1)
        }
        if (error != null) Text(error, color = c.expense, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
    }
}
