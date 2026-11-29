package app.spent.ui.screens

import androidx.compose.foundation.Canvas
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
import app.spent.ui.components.TransactionRow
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
) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.dashboard.start() }
    val state by container.repo.dashboard.state.collectAsStateWithLifecycle()
    val data = state.data

    LazyColumn(
        Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(top = 0.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "header") {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Spent.", color = c.accent, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.2).sp, modifier = Modifier.weight(1f))
                Box {
                    SquareIconButton("bell", "Notifications", onOpenNotifications)
                    if (notificationCount > 0) Box(Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp).size(10.dp).clip(CircleShape).background(c.expense))
                }
                Box(Modifier.width(10.dp))
                SquareIconButton("menu", "Menu", onOpenMenu)
            }
        }

        if (data == null) {
            item(key = "skeleton") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Skeleton(Modifier.fillMaxWidth().height(172.dp), RoundedCornerShape(28.dp))
                    Skeleton(Modifier.fillMaxWidth().height(250.dp))
                    repeat(3) { Skeleton(Modifier.fillMaxWidth().height(78.dp)) }
                }
            }
        } else {
            item(key = "balance") { BalanceCard(data, container, onOpenAccounts) }
            item(key = "cashflow") { CashFlowCard(data.trend, container.currencyOf(data)) }
            item(key = "recent-title") { SectionHeader("Recent Transactions", action = "See all", onAction = onOpenTransactions) }
            if (data.recentTransactions.isEmpty()) {
                item(key = "recent-empty") {
                    Text("No transactions yet. Tap + to add your first one.", color = c.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 24.dp))
                }
            }
            items(data.recentTransactions, key = { it.id }) { tx ->
                TransactionRow(tx, Modifier.padding(horizontal = 20.dp), onClick = { onOpenTransaction(tx.id) })
            }
            if (data.goals.isNotEmpty()) {
                item(key = "goals-title") { SectionHeader("Goals", action = "See all", onAction = onOpenGoals) }
                item(key = "goals") {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(data.goals.filter { it.status != "ARCHIVED" }.take(8), key = { it.id }) { goal ->
                            SurfaceCard(Modifier.width(176.dp), onClick = onOpenGoals) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    IconChip(goal.icon, goal.color, size = 40.dp)
                                    Text(goal.name, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    ProgressBar(goal.percent / 100f)
                                    Text("${goal.percent}% of ${formatMoney(goal.targetAmount, goal.currency, 0)}", color = c.textSecondary, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
            if (data.budgets.isNotEmpty()) {
                item(key = "budgets-title") { SectionHeader("Budgets", action = "See all", onAction = onOpenBudgets) }
                items(data.budgets.take(3), key = { "b-" + it.id }) { b ->
                    SurfaceCard(Modifier.padding(horizontal = 20.dp), onClick = onOpenBudgets) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                IconChip(b.icon, b.color, size = 40.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(b.name, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text("${formatMoney(b.spent, container.currencyOf(data), 0)} of ${formatMoney(b.amount, container.currencyOf(data), 0)}", color = c.textSecondary, fontSize = 12.5.sp)
                                }
                                Text("${b.percentUsed.toInt()}%", color = if (b.rawPercentUsed > 100) c.expense else c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            ProgressBar((b.percentUsed / 100).toFloat(), over = b.rawPercentUsed > 100)
                        }
                    }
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
                Text("Total Balance", color = c.textOnAccent.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(formatMoney(data.totalBalance, currency), color = c.textOnAccent, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp, maxLines = 1)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val pillBg = if (c.isDark) androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.1f) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f)
                    Pill("+${formatMoney(data.income, currency)} income", background = pillBg, content = c.textOnAccent)
                }
                Pill("-${formatMoney(data.expense, currency)} spent", background = if (c.isDark) androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.1f) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f), content = c.textOnAccent)
            }
        }
    }
}

@Composable
private fun CashFlowCard(trend: List<TrendMonth>, currency: String) {
    val c = Spent.colors
    SurfaceCard(Modifier.padding(horizontal = 20.dp), contentPadding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Cash flow", color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Legend(c.income, "Income")
                Box(Modifier.width(12.dp))
                Legend(c.expense, "Expenses")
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
fun BarChart(trend: List<TrendMonth>, currency: String, modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 190.dp) {
    val c = Spent.colors
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = c.textSecondary, fontSize = 11.sp)
    val max = (trend.maxOfOrNull { maxOf(it.income, it.expense) } ?: 0L).coerceAtLeast(100L)
    // Round the top of the scale up to a tidy number so the gridlines read well (25K, 50K, 75K, 1L).
    val step = niceStep(max / 4.0)
    val top = step * 4
    Canvas(modifier.fillMaxWidth().height(height)) {
        val leftPad = 52.dp.toPx()
        val bottomPad = 22.dp.toPx()
        val chartH = size.height - bottomPad
        val chartW = size.width - leftPad
        for (i in 0..4) {
            val y = chartH - chartH * i / 4f
            drawLine(c.divider, Offset(leftPad, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            val label = compactMoney((step * i).toLong(), currency)
            val measured = measurer.measure(label, labelStyle)
            drawText(measured, topLeft = Offset(leftPad - measured.size.width - 8.dp.toPx(), y - measured.size.height / 2f))
        }
        if (trend.isEmpty()) return@Canvas
        val slot = chartW / trend.size
        val barW = (slot * 0.26f).coerceAtMost(30.dp.toPx())
        trend.forEachIndexed { i, m ->
            val cx = leftPad + slot * i + slot / 2f
            val incomeH = chartH * (m.income / top.toFloat())
            val expenseH = chartH * (m.expense / top.toFloat())
            drawRoundRect(c.income, Offset(cx - barW - 2.dp.toPx(), chartH - incomeH), Size(barW, incomeH), CornerRadius(4.dp.toPx()))
            drawRoundRect(c.expense, Offset(cx + 2.dp.toPx(), chartH - expenseH), Size(barW, expenseH), CornerRadius(4.dp.toPx()))
            val month = runCatching { YearMonth.parse(m.month).month.getDisplayName(JTextStyle.SHORT, Locale.ENGLISH) }.getOrDefault(m.month)
            val measured = measurer.measure(month, labelStyle)
            drawText(measured, topLeft = Offset(cx - measured.size.width / 2f, chartH + 5.dp.toPx()))
        }
    }
}

private fun niceStep(raw: Double): Double {
    if (raw <= 0) return 1.0
    val pow = Math.pow(10.0, Math.floor(Math.log10(raw)))
    val f = raw / pow
    val nice = when {
        f <= 1 -> 1.0
        f <= 2.5 -> 2.5
        f <= 5 -> 5.0
        else -> 10.0
    }
    return nice * pow
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, over: Boolean = false) {
    val c = Spent.colors
    Box(modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(c.surface)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).clip(CircleShape).background(if (over) c.expense else c.accent))
    }
}
