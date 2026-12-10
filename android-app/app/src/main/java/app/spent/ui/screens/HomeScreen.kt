package app.spent.ui.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.spent.data.safeToSpend
import app.spent.ui.components.FitText
import app.spent.ui.components.card
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.LoadFailed
import androidx.compose.foundation.Canvas
import app.spent.ui.components.pressable
import app.spent.ui.components.HeroStats
import app.spent.ui.components.EmptyState
import app.spent.data.dateShort
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.Dashboard
import app.spent.data.TrendMonth
import app.spent.data.formatMoney
import app.spent.ui.components.HeroCard
import app.spent.ui.components.IconChip
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.Pill
import app.spent.ui.components.ScreenTitle
import app.spent.ui.components.SectionHeader
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.TransactionCard
import app.spent.ui.components.compactMoney
import app.spent.ui.theme.Spent
import app.spent.ui.theme.swatchFor
import java.time.YearMonth
import java.time.format.TextStyle as JTextStyle
import java.util.Locale

@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenTransaction: (String) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenNotifications: () -> Unit,
    notificationCount: Int,
    onOpenProfile: () -> Unit = {},
    onOpenRecurring: () -> Unit = {},
    onAddTransaction: () -> Unit = {},
) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.dashboard.start(); container.repo.wrapped.start() }
    val wrapped by container.repo.wrapped.state.collectAsStateWithLifecycle()
    val wrappedHidden by container.prefs.wrappedHidden.collectAsStateWithLifecycle()
    var watching by rememberSaveable { mutableStateOf(false) }
    val state by container.repo.dashboard.state.collectAsStateWithLifecycle()
    val data = state.data
    val user = bootstrapData(container)?.user
    val dismissed by container.prefs.checklistDismissed.collectAsStateWithLifecycle()

    LazyColumn(
        Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(top = 0.dp, bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item(key = "header") {
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp).padding(top = 28.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Spent.", color = c.accent, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp, modifier = Modifier.weight(1f))
                    Box {
                        SquareIconButton("bell", "Notifications", onOpenNotifications)
                        if (notificationCount > 0) {
                            Box(
                                Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp).defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                                    .background(c.expense, CircleShape).border(2.dp, c.bg, CircleShape).padding(horizontal = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(if (notificationCount > 9) "9+" else notificationCount.toString(), color = Color.White, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                    Box(Modifier.width(12.dp))
                    SquareIconButton("menu", "Menu", onOpenMenu)
                }
                Text(greeting(user?.name), color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, modifier = Modifier.padding(top = 12.dp))
            }
        }

        wrapped.data?.takeIf { it.show && it.year != wrappedHidden }?.let { card ->
            item(key = "wrapped") {
                WrappedHomeCard(
                    card,
                    onOpen = { watching = true },
                    onDismiss = { container.prefs.hideWrapped(card.year) },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }

        if (user != null && user.dateOfBirth == null) {
            item(key = "dob") {
                Row(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.accentSubtle).pressable(onOpenProfile, scaleTo = 0.985f).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LucideIcon("cake", size = 22.dp, tint = c.accentHover)
                    Text("Add your date of birth", color = c.accentHover, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    LucideIcon("chevron-right", size = 18.dp, tint = c.accentHover)
                }
            }
        }

        if (state.stale) {
            item(key = "stale") { StaleBanner(state.offline, state.refreshing, { container.repo.dashboard.refresh() }, Modifier.padding(horizontal = 20.dp)) }
        }

        if (state.failed) {
            item(key = "failed") { LoadFailed(state.error, { container.repo.dashboard.refresh() }) }
        } else if (data == null) {
            item(key = "skeleton") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Skeleton(Modifier.fillMaxWidth().height(172.dp), RoundedCornerShape(28.dp))
                    Skeleton(Modifier.fillMaxWidth().height(250.dp))
                    repeat(3) { Skeleton(Modifier.fillMaxWidth().height(78.dp)) }
                }
            }
        } else {
            val currency = container.currencyOf(data)
            val done = listOf(data.checklist.createdAccount, data.checklist.addedAccount, data.checklist.addedTransaction, data.checklist.setBudget)
            if (!dismissed && !done.all { it }) {
                item(key = "checklist") { GetStartedCard(data.checklist, onOpenAccounts, onAddTransaction, onOpenBudgets, onDismiss = { container.prefs.dismissChecklist() }) }
            }
            item(key = "balance") { BalanceCard(data, container, onOpenAccounts) }
            safeToSpend(data, currency)?.let { safe -> item(key = "safe") { SafeToSpendCard(safe, currency, onOpenAccounts) } }
            item(key = "cashflow") { CashFlowCard(data.trend, currency) }
            item(key = "recent") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        Text("Recent Transactions", color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, modifier = Modifier.weight(1f))
                        if (data.recentTransactions.isNotEmpty()) {
                            Text("See all", color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.pressable(onOpenTransactions, scaleTo = 0.94f).padding(4.dp))
                        }
                    }
                    if (data.recentTransactions.isEmpty()) {
                        EmptyState("receipt", "No transactions yet", "Add your first expense or income and it will show up here.")
                    } else {
                        TransactionCard(data.recentTransactions.take(6), Modifier.padding(horizontal = 20.dp)) { onOpenTransaction(it.id) }
                    }
                }
            }
            item(key = "goals") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Quick Goals", color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, modifier = Modifier.padding(horizontal = 20.dp))
                    val goals = data.goals.filter { it.status != "ARCHIVED" }
                    if (goals.isEmpty()) {
                        Row(
                            Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(64.dp).clip(RoundedCornerShape(22.dp)).border(2.dp, c.accentBorder, RoundedCornerShape(22.dp)).pressable(onOpenGoals, scaleTo = 0.985f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            LucideIcon("plus", size = 20.dp, tint = c.textSecondary)
                            Text("  Create your first goal", color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            itemsIndexed(goals.take(6), key = { _, g -> g.id }) { i, goal ->
                                val bg = c.surface2
                                val fg = when (i % 3) {
                                    0 -> c.info
                                    1 -> c.accent
                                    else -> c.textPrimary
                                }
                                Column(
                                    Modifier.width(168.dp).height(96.dp).clip(RoundedCornerShape(22.dp)).background(bg).pressable(onOpenGoals, scaleTo = 0.97f).padding(16.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    LucideIcon(goal.icon, size = 24.dp, tint = fg)
                                    Text(goal.name, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
            item(key = "upcoming") { UpcomingCard(data, currency, onOpenRecurring) }
            item(key = "budgets") { BudgetsCard(data, currency, onOpenBudgets) }
        }
    }
    if (watching) app.spent.ui.wrapped.WrappedViewer(container) { watching = false }
}

private fun greeting(name: String?): String {
    val hour = java.time.LocalTime.now().hour
    val word = if (hour < 12) "Good morning" else if (hour < 17) "Good afternoon" else if (hour < 21) "Good evening" else "Good night"
    val first = name?.trim()?.split(" ")?.firstOrNull().orEmpty()
    return if (first.isEmpty()) word else "$word, $first"
}

@Composable
private fun GetStartedCard(checklist: app.spent.data.Checklist, onAccounts: () -> Unit, onAdd: () -> Unit, onBudgets: () -> Unit, onDismiss: () -> Unit) {
    val c = Spent.colors
    val items = listOf(
        Triple("Create your account", null as String?, checklist.createdAccount) to {},
        Triple("Add an account", "Bank, cash or card", checklist.addedAccount) to onAccounts,
        Triple("Add your first transaction", "Takes about 10 seconds", checklist.addedTransaction) to onAdd,
        Triple("Set a monthly budget", "See what is left to spend", checklist.setBudget) to onBudgets,
    )
    val doneCount = items.count { it.first.third }
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Get started", color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("$doneCount of ${items.size} done", color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        ProgressBar(doneCount / items.size.toFloat())
        items.forEach { (meta, action) ->
            val (label, caption, done) = meta
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (done) c.accentSubtle else c.surface3).pressable({ if (!done) action() }, scaleTo = 0.985f).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(if (done) c.accent else c.surface3), contentAlignment = Alignment.Center) {
                    if (done) LucideIcon("check", size = 16.dp, tint = c.textOnAccent, strokeWidth = 3f)
                }
                Column(Modifier.weight(1f)) {
                    Text(label, color = if (done) c.accentHover else c.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    if (caption != null && !done) Text(caption, color = c.textSecondary, fontSize = 12.sp)
                }
                if (!done) LucideIcon("chevron-right", size = 18.dp, tint = c.textSecondary)
            }
        }
        Text("Hide this", color = c.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.pressable(onDismiss, scaleTo = 0.95f).padding(vertical = 4.dp))
    }
}

@Composable
private fun UpcomingCard(data: Dashboard, currency: String, onManage: () -> Unit) {
    val c = Spent.colors
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().card(RoundedCornerShape(28.dp)).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Upcoming bills", color = c.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("Manage", color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.pressable(onManage, scaleTo = 0.94f).padding(4.dp))
        }
        if (data.upcoming.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(c.accentSubtle), contentAlignment = Alignment.Center) { LucideIcon("calendar", size = 30.dp, tint = c.accentHover) }
                Text("Nothing upcoming", color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text("Scheduled bills and income will show up here.", color = c.textSecondary, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        } else {
            data.upcoming.forEach { tx ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconChip(tx.category?.icon ?: "calendar", tx.category?.color ?: "slate", size = 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text(tx.title, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(tx.date.dateShort(), color = c.textSecondary, fontSize = 12.sp)
                    }
                    Text(formatMoney(tx.amount, tx.currency), color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun BudgetsCard(data: Dashboard, currency: String, onViewAll: () -> Unit) {
    val c = Spent.colors
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().card(RoundedCornerShape(28.dp)).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Budgets", color = c.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("View all", color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.pressable(onViewAll, scaleTo = 0.94f).padding(4.dp))
        }
        if (data.budgets.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(c.accentSubtle), contentAlignment = Alignment.Center) { LucideIcon("calculator", size = 30.dp, tint = c.accentHover) }
                Text("No budgets yet", color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text("Set a spending limit for a category to see your progress here.", color = c.textSecondary, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        } else {
            data.budgets.forEach { b ->
                val over = b.spent > b.amount
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(b.name, color = if (over) c.expense else c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                        Text("${formatMoney(b.spent, currency, 0)} of ${formatMoney(b.amount, currency, 0)}", color = if (over) c.expense else c.textSecondary, fontSize = 13.sp, fontWeight = if (over) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                    }
                    ProgressBar((b.percentUsed / 100).toFloat(), over = over)
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(data: Dashboard, container: AppContainer, onOpenAccounts: () -> Unit) {
    val c = Spent.colors
    val currency = container.currencyOf(data)
    Box(Modifier.padding(horizontal = 20.dp)) {
        HeroCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Total Balance", color = c.heroText.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.pressable(onOpenAccounts, scaleTo = 0.99f))
                FitText(formatMoney(app.spent.ui.theme.animatedAmount("home.balance", data.totalBalance.toDouble()).let { Math.round(it) }, currency), c.heroText, 44.sp, FontWeight.ExtraBold, letterSpacing = (-1.32).sp)
                HeroStats("Income" to "+" + formatMoney(data.income, currency), "Spent" to "-" + formatMoney(data.expense, currency), modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

/** The money that is free to spend: after bills due this month and what is set aside for goals. */
@Composable
private fun SafeToSpendCard(safe: app.spent.data.SafeToSpend, currency: String, onClick: () -> Unit) {
    val c = Spent.colors
    val short = safe.amount < 0
    Column(
        Modifier.padding(horizontal = 20.dp).fillMaxWidth().card(RoundedCornerShape(24.dp)).pressable(onClick, scaleTo = 0.99f).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LucideIcon("shield-check", size = 16.dp, tint = if (short) c.expense else c.income)
            Text(if (short) "Short by" else "Safe to spend", color = c.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        FitText(formatMoney(kotlin.math.abs(safe.amount), currency), if (short) c.expense else c.textPrimary, 30.sp, FontWeight.ExtraBold, letterSpacing = (-0.8).sp)
        val parts = buildList {
            add("${formatMoney(safe.inSpending, currency, 0)} in your accounts")
            if (safe.billsDue > 0) add("${formatMoney(safe.billsDue, currency, 0)} bills due this month")
            if (safe.forGoals > 0) add("${formatMoney(safe.forGoals, currency, 0)} set aside for goals")
        }
        Text(parts.joinToString(" − ").replaceFirst(" − ", " − "), color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun CashFlowCard(trend: List<TrendMonth>, currency: String) {
    val c = Spent.colors
    SurfaceCard(Modifier.padding(horizontal = 20.dp), shape = RoundedCornerShape(22.dp), contentPadding = PaddingValues(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Cash flow", color = c.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Legend(c.accent, "Income")
                Box(Modifier.width(12.dp))
                Legend(c.warning, "Expenses")
            }
            BarChart(trend, currency)
        }
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, color = Spent.colors.textSecondary, fontSize = 12.sp)
    }
}

/** Income and expense bars per month, drawn on a canvas with a few gridlines. */
@Composable
fun BarChart(trend: List<TrendMonth>, currency: String, modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 224.dp) {
    val c = Spent.colors
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = c.textSecondary, fontSize = 11.sp)
    val max = (trend.maxOfOrNull { maxOf(it.income, it.expense) } ?: 0L).coerceAtLeast(100L)
    // Round the top of the scale up to a tidy number so the gridlines read well (25K, 50K, 75K, 1L).
    val step = niceStep(max / 4.0)
    val top = step * 4
    Canvas(modifier.fillMaxWidth().height(height)) {
        val leftPad = 52.dp.toPx()
        val topPad = 7.5.dp.toPx()
        val bottomPad = 30.5.dp.toPx()
        val chartH = size.height - bottomPad - topPad
        val chartW = size.width - leftPad
        for (i in 0..4) {
            val y = topPad + chartH - chartH * i / 4f
            drawLine(c.divider, Offset(leftPad, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            val label = compactMoney((step * i).toLong(), currency)
            val measured = measurer.measure(label, labelStyle)
            drawText(measured, topLeft = Offset(leftPad - measured.size.width - 8.dp.toPx(), y - measured.size.height / 2f))
        }
        if (trend.isEmpty()) return@Canvas
        val slot = chartW / trend.size
        // As the website's chart: bars at most 28 wide, 6 apart, centred in each month's slot.
        val gap = 6.dp.toPx()
        val barW = ((slot * 0.8f - gap) / 2f).coerceAtMost(28.dp.toPx())
        trend.forEachIndexed { i, m ->
            val cx = leftPad + slot * i + slot / 2f
            val incomeH = chartH * (m.income / top.toFloat())
            val expenseH = chartH * (m.expense / top.toFloat())
            drawRoundRect(c.accent, Offset(cx - gap / 2f - barW, topPad + chartH - incomeH), Size(barW, incomeH), CornerRadius(4.dp.toPx()))
            drawRoundRect(c.warning, Offset(cx + gap / 2f, topPad + chartH - expenseH), Size(barW, expenseH), CornerRadius(4.dp.toPx()))
            val month = runCatching { YearMonth.parse(m.month).month.getDisplayName(JTextStyle.SHORT, Locale.ENGLISH) }.getOrDefault(m.month)
            val measured = measurer.measure(month, labelStyle)
            drawText(measured, topLeft = Offset(cx - measured.size.width / 2f, topPad + chartH + 6.dp.toPx()))
        }
    }
}

private fun niceStep(raw: Double): Double {
    if (raw <= 0) return 1.0
    val pow = Math.pow(10.0, Math.floor(Math.log10(raw)))
    val f = raw / pow
    val nice = when {
        f <= 1 -> 1.0
        f <= 2 -> 2.0
        f <= 2.5 -> 2.5
        f <= 3 -> 3.0
        f <= 4 -> 4.0
        f <= 5 -> 5.0
        f <= 6 -> 6.0
        f <= 8 -> 8.0
        else -> 10.0
    }
    return nice * pow
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, over: Boolean = false, warn: Boolean = false) {
    val c = Spent.colors
    Box(modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(c.surface3)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(10.dp).clip(CircleShape).background(if (over) c.expense else if (warn) c.warning else c.accent))
    }
}
