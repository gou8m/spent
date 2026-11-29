package app.spent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.BreakdownRow
import app.spent.data.dateShort
import app.spent.data.formatMoney
import app.spent.ui.components.EmptyState
import app.spent.ui.components.HeroCard
import app.spent.ui.components.IconChip
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.SelectChip
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.compactMoney
import app.spent.ui.theme.Spent
import app.spent.ui.theme.swatchFor

private val PRESETS = listOf("thisWeek" to "This week", "thisMonth" to "This month", "thisYear" to "This year")

@Composable
fun ReportsScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    var preset by remember { mutableStateOf("thisMonth") }
    val value = remember(preset) { container.repo.reports(preset) }
    LaunchedEffect(preset) { value.start() }
    val state by value.state.collectAsStateWithLifecycle()
    val data = state.data
    val currency = container.userCurrency()

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { StackHeader("Reports", onBack) }
        item {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PRESETS.forEach { (v, label) -> SelectChip(label, preset == v, { preset = v }) }
            }
        }
        if (data == null) {
            item { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(170.dp), RoundedCornerShape(28.dp)) }
            items(3, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(80.dp)) }
        } else {
            val income = data.income.total
            val spent = data.expense.total
            val saved = income - spent
            item(key = "hero") {
                Box(Modifier.padding(horizontal = 20.dp)) {
                    HeroCard {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(if (saved >= 0) "You saved" else "You overspent by", color = c.heroTextSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(formatMoney(kotlin.math.abs(saved), currency), color = c.heroText, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp, maxLines = 1)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SummaryTile("Income", formatMoney(income, currency, 0), Modifier.weight(1f))
                                SummaryTile("Spent", formatMoney(spent, currency, 0), Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            if (data.expense.breakdown.isEmpty() && data.income.breakdown.isEmpty()) {
                item { EmptyState("chart-pie", "Nothing in this period", "Add some transactions and they show up here.") }
            }
            if (data.expense.breakdown.isNotEmpty()) {
                item { SectionLabel("Where it went", Modifier.padding(horizontal = 24.dp)) }
                item { BreakdownCard(data.expense.breakdown, currency) }
            }
            if (data.income.breakdown.isNotEmpty()) {
                item { SectionLabel("Where it came from", Modifier.padding(horizontal = 24.dp)) }
                item { BreakdownCard(data.income.breakdown, currency) }
            }
            if (data.monthlyTrend.isNotEmpty()) {
                item { SectionLabel("Month by month", Modifier.padding(horizontal = 24.dp)) }
                item {
                    SurfaceCard(Modifier.padding(horizontal = 20.dp)) {
                        val peak = data.monthlyTrend.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
                                data.monthlyTrend.takeLast(6).forEach { m ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom, modifier = Modifier.fillMaxHeight()) {
                                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                                            Bar(m.income.toFloat() / peak, c.income)
                                            Bar(m.expense.toFloat() / peak, c.expense)
                                        }
                                        Text(m.month.takeLast(5).let { monthLabel(it) }, color = c.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                                    }
                                }
                            }
                            Text("Highest month ${compactMoney(peak, currency)}", color = c.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
            if (data.accountsAnalysis.isNotEmpty()) {
                item { SectionLabel("By account", Modifier.padding(horizontal = 24.dp)) }
                items(data.accountsAnalysis, key = { "a" + it.id }) { a ->
                    SurfaceCard(Modifier.padding(horizontal = 20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IconChip(a.icon, a.color, size = 44.dp)
                            Column(Modifier.weight(1f)) {
                                Text(a.name, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text("In ${formatMoney(a.incomeInRange, a.currency, 0)} · Out ${formatMoney(a.expenseInRange, a.currency, 0)}", color = c.textSecondary, fontSize = 12.5.sp, maxLines = 1)
                            }
                            Text(formatMoney(a.netInRange, a.currency, 0, signed = true), color = if (a.netInRange >= 0) c.income else c.expense, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            item { Text("${data.range.start.dateShort()} to ${data.range.end.dateShort()}", color = c.textSecondary, fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 24.dp)) }
        }
    }
}

private fun monthLabel(yyyyMm: String): String {
    val m = yyyyMm.takeLast(2).toIntOrNull() ?: return yyyyMm
    return listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec").getOrElse(m - 1) { yyyyMm }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier) {
    val c = Spent.colors
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f)).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = c.heroTextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = c.heroText, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
private fun Bar(fraction: Float, color: androidx.compose.ui.graphics.Color) {
    Box(Modifier.width(12.dp).fillMaxHeight(fraction.coerceIn(0.02f, 1f)).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(color))
}

@Composable
private fun BreakdownCard(rows: List<BreakdownRow>, currency: String) {
    val c = Spent.colors
    SurfaceCard(Modifier.padding(horizontal = 20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            rows.take(8).forEach { r ->
                val sw = swatchFor(r.color, c.isDark)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconChip(r.icon, r.color, size = 34.dp)
                        Text(r.name, color = c.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
                        Text(formatMoney(r.amount, currency, 0), color = c.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${r.percent.toInt()}%", color = c.textSecondary, fontSize = 12.5.sp, modifier = Modifier.width(36.dp))
                    }
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(c.surface)) {
                        Box(Modifier.fillMaxWidth((r.percent / 100.0).toFloat().coerceIn(0.01f, 1f)).height(6.dp).clip(CircleShape).background(sw.fg))
                    }
                }
            }
        }
    }
}
