package app.spent.ui.screens

import app.spent.ui.theme.swatchFor
import app.spent.ui.components.card
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.LoadFailed
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.BreakdownRow
import app.spent.data.formatMoney
import app.spent.ui.components.BackHeader
import app.spent.ui.components.DateField
import app.spent.ui.components.EmptyState
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.Segmented
import app.spent.ui.components.Skeleton
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val PRESETS = listOf("thisWeek" to "Week", "thisMonth" to "Month", "thisYear" to "Year", "custom" to "Custom")
private val PHRASES = mapOf("thisWeek" to "this week", "thisMonth" to "this month", "thisYear" to "this year", "custom" to "in this range")

@Composable
private fun chartColors(): List<Color> {
    val c = Spent.colors
    return listOf(c.accent, swatchFor("pink", c.isDark).fg, swatchFor("teal", c.isDark).fg, swatchFor("amber", c.isDark).fg, c.surface3)
}

@Composable
fun ReportsScreen(container: AppContainer, onBack: () -> Unit, onSeeAll: (LocalDate, LocalDate) -> Unit = { _, _ -> }) {
    val c = Spent.colors
    var preset by remember { mutableStateOf("thisMonth") }
    var from by remember { mutableStateOf(LocalDate.now().withDayOfMonth(1)) }
    var to by remember { mutableStateOf(LocalDate.now()) }
    val value = remember(preset, from, to) { if (preset == "custom") container.repo.reports(preset, from.toString(), to.toString()) else container.repo.reports(preset) }
    LaunchedEffect(value) { value.start() }
    val state by value.state.collectAsStateWithLifecycle()
    val data = state.data
    val currency = container.userCurrency()
    val colors = chartColors()

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 160.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item(key = "head") { BackHeader("Reports", onBack, Modifier.statusBarsPadding().padding(top = 20.dp)) }
        item(key = "range") {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Segmented(PRESETS, preset, { preset = it })
                if (preset == "custom") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DateField("From", from, { from = it }, Modifier.weight(1f))
                        DateField("To", to, { to = it }, Modifier.weight(1f))
                    }
                }
            }
        }
        if (state.stale) {
            item(key = "stale") { StaleBanner(state.offline, state.refreshing, { value.refresh() }, Modifier.padding(horizontal = 20.dp)) }
        }
        if (state.failed) {
            item(key = "failed") { LoadFailed(state.error, { value.refresh() }) }
        } else if (data == null) {
            item { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(130.dp), RoundedCornerShape(26.dp)) }
            items(3, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(80.dp)) }
        } else {
            val income = data.income.total
            val expense = data.expense.total
            val top = data.expense.breakdown.firstOrNull()
            val trend = data.monthlyTrend
            val thisM = trend.lastOrNull()
            val prevM = trend.getOrNull(trend.size - 2)
            val insight = if (preset == "thisMonth" && thisM != null && prevM != null && prevM.expense > 0 && top != null) {
                val diff = (((thisM.expense - prevM.expense).toDouble() / prevM.expense) * 100).roundToInt()
                val prevName = YearMonth.parse(prevM.month).month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                "Spending is ${abs(diff)}% ${if (diff <= 0) "less" else "more"} than $prevName, mostly on ${top.name}."
            } else if (top != null) {
                "${top.name} was your biggest spend: ${top.percent.roundToInt()}% (${formatMoney(top.amount, currency, 0)})."
            } else null

            item(key = "story") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Story(income, expense, currency, PHRASES[preset] ?: "")
                    if (insight != null) Insight(insight)
                }
            }
            if (top != null) item(key = "top") { TopCategories(data.expense.breakdown, currency, colors) {
                val today = LocalDate.now()
                when (preset) {
                    "thisWeek" -> today.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)).let { onSeeAll(it, it.plusDays(6)) }
                    "thisYear" -> onSeeAll(today.withDayOfYear(1), today.withDayOfYear(today.lengthOfYear()))
                    "custom" -> onSeeAll(from, to)
                    else -> onSeeAll(today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth()))
                }
            } }
            item(key = "where") { WhereItWent(data.expense.breakdown, data.income.breakdown, currency, colors) }
            if (trend.isNotEmpty()) item(key = "monthly") {
                MonthlySpending(trend.takeLast(6).map { it.month to it.expense }) { month ->
                    val ym = YearMonth.parse(month)
                    from = ym.atDay(1)
                    to = ym.atEndOfMonth()
                    preset = "custom"
                }
            }
            if (data.expense.breakdown.isEmpty() && data.income.breakdown.isEmpty()) item(key = "empty") { EmptyState("chart-pie", "Nothing in this period", "Add some transactions and they show up here.") }
        }
    }
}

@Composable
private fun Story(income: Long, expense: Long, currency: String, phrase: String) {
    val c = Spent.colors
    val saved = income - expense
    val over = saved < 0
    val percent = if (income > 0) ((saved.toDouble() / income) * 100).roundToInt().coerceIn(0, 100) else 0
    val whole = { m: Long -> formatMoney(m, currency, 0) }
    val tint = if (over) c.expense else c.heroText
    val tint2 = if (over) c.expense else c.heroTextSecondary
    val shown by animateFloatAsState(percent / 100f, tween(900), label = "storyRing")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).then(if (over) Modifier.background(c.expenseSubtle) else Modifier.background(c.heroBrush)).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(96.dp)) {
                    val stroke = 12.dp.toPx()
                    val inset = stroke / 2
                    val arc = Size(size.width - stroke, size.height - stroke)
                    drawArc(tint.copy(alpha = 0.25f), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
                    if (shown > 0f) drawArc(tint, -90f, 360f * shown, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Text(if (over) "0%" else "$percent%", color = tint, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            Column(Modifier.weight(1f)) {
                Text(if (over) "You spent more than you earned $phrase" else "You saved $phrase", color = tint2, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(whole(app.spent.ui.theme.animatedAmount("reports.saved", abs(saved).toDouble()).roundToLong()), color = tint, fontSize = 30.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.9).sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                Text(
                    if (income > 0) (if (over) "short, from ${whole(income)} earned" else "of ${whole(income)} earned") else "No income recorded",
                    color = tint2, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((label, v) in listOf("Income" to income, "Spent" to expense)) {
                Column(Modifier.weight(1f).card(RoundedCornerShape(20.dp)).padding(horizontal = 12.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                    Text(whole(v), color = c.textPrimary, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun Insight(text: String) {
    val c = Spent.colors
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.accentSubtle).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.accent), contentAlignment = Alignment.Center) { LucideIcon("trending-up", size = 18.dp, tint = c.textOnAccent) }
        Text(text, color = c.accentHover, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TopCategories(rows: List<BreakdownRow>, currency: String, colors: List<Color>, onSeeAll: () -> Unit) {
    val c = Spent.colors
    val top = rows.take(4)
    val max = maxOf(1L, top.maxOf { it.amount })
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().card(RoundedCornerShape(24.dp)).padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Top categories", color = c.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("See all", color = c.accentHover, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.pressable(onSeeAll, scaleTo = 0.95f))
        }
        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            top.forEachIndexed { i, r ->
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(r.name, color = c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(formatMoney(r.amount, currency, 0), color = c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(8.dp).clip(CircleShape).background(c.bg)) {
                        val frac by animateFloatAsState(maxOf(0.03f, r.amount.toFloat() / max), tween(700), label = "topBar")
                        Box(Modifier.fillMaxWidth(frac).height(8.dp).clip(CircleShape).background(colors[i % colors.size]))
                    }
                }
            }
        }
    }
}

@Composable
private fun WhereItWent(expense: List<BreakdownRow>, income: List<BreakdownRow>, currency: String, colors: List<Color>) {
    val c = Spent.colors
    var tab by remember { mutableStateOf("EXPENSE") }
    val rows = if (tab == "EXPENSE") expense else income
    val top = rows.take(4)
    val rest = rows.drop(4)
    val slices = if (rest.isEmpty()) top else top + BreakdownRow(null, "Other", "circle", "slate", rest.sumOf { it.amount }, rest.sumOf { it.percent })
    val total = rows.sumOf { it.amount }
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().card(RoundedCornerShape(26.dp)).padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Where it went", color = c.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Box(Modifier.width(176.dp)) { Segmented(listOf("EXPENSE" to "Expense", "INCOME" to "Income"), tab, { tab = it }) }
        }
        if (rows.isEmpty()) {
            Text("No ${if (tab == "EXPENSE") "expenses" else "income"} in this range", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp))
        } else {
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                    val sweep by animateFloatAsState(1f, tween(900), label = "donut")
                    Canvas(Modifier.size(120.dp)) {
                        val stroke = 19.dp.toPx() * (size.width / 120.dp.toPx())
                        val radius = 44.dp.toPx()
                        val topLeft = Offset(size.width / 2 - radius, size.height / 2 - radius)
                        var start = -90f
                        slices.forEachIndexed { i, s ->
                            val angle = (s.percent / 100.0 * 360.0).toFloat() * sweep
                            drawArc(colors[i % colors.size], start, angle, false, topLeft, Size(radius * 2, radius * 2), style = Stroke(stroke))
                            start += (s.percent / 100.0 * 360.0).toFloat() * sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (tab == "EXPENSE") "Spent" else "Earned", color = c.textSecondary, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(formatMoney(total, currency, 0), color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    slices.forEachIndexed { i, s ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(colors[i % colors.size]))
                            Text(s.name, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text("${s.percent.roundToInt()}%", color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlySpending(data: List<Pair<String, Long>>, onPick: (String) -> Unit) {
    val c = Spent.colors
    val colors = chartColors()
    val max = maxOf(1L, data.maxOf { it.second })
    val current = data.lastOrNull()?.first
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().card(RoundedCornerShape(26.dp)).padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text("Monthly spending", color = c.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("Last 6 months", color = c.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(Modifier.padding(top = 14.dp).fillMaxWidth().height(132.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            data.forEach { (month, expense) ->
                val isCurrent = month == current
                val target = maxOf(8f, expense.toFloat() / max * 108f)
                val h by animateFloatAsState(target, tween(700), label = "monthBar")
                Column(Modifier.weight(1f).pressable({ onPick(month) }, scaleTo = 0.95f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth().height(h.dp).clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp)).background(if (isCurrent) c.accent else colors[4]))
                    Text(YearMonth.parse(month).month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH), color = if (isCurrent) c.accentHover else c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold)
                }
            }
        }
    }
}
