package app.spent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.data.CalendarItem
import app.spent.data.CalendarMonth
import app.spent.data.fmtMonthYear
import app.spent.data.formatMoney
import app.spent.data.toLocalDate
import app.spent.ui.components.DayHeading
import app.spent.ui.components.IconChip
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.TransactionRow
import app.spent.ui.components.dayHeading
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private fun kindIcon(item: CalendarItem): Pair<String, String> = when (item.kind) {
    "LOAN" -> "handshake" to (if (item.overdue) "rose" else "emerald")
    "GOAL" -> "target" to "indigo"
    "BUDGET" -> "piggy-bank" to "violet"
    "HOLIDAY" -> "party-popper" to "amber"
    else -> "receipt" to "orange"
}

@Composable
fun CalendarScreen(container: AppContainer, onBack: () -> Unit, onOpenTransaction: (String) -> Unit) {
    val c = Spent.colors
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var data by remember { mutableStateOf<CalendarMonth?>(null) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(month) {
        failed = false
        data = null
        data = runCatching { container.repo.calendarMonth("%04d-%02d".format(month.year, month.monthValue)) }.getOrElse {
            failed = true
            null
        }
    }

    val txByDay = remember(data) { data?.transactions.orEmpty().groupBy { it.date.toLocalDate() } }
    val itemsByDay = remember(data) { data?.items.orEmpty().groupBy { it.date.toLocalDate() } }

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { StackHeader("Calendar", onBack) }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                SquareIconButton("chevron-left", "Previous month", { month = month.minusMonths(1) })
                Text(
                    month.atDay(1).fmtMonthYear(),
                    color = c.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                SquareIconButton("chevron-right", "Next month", { month = month.plusMonths(1) })
            }
        }
        item {
            Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                        Text(d, color = c.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                val first = month.atDay(1)
                val lead = (first.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
                val cells: List<LocalDate?> = List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                                if (day != null) DayCell(day, day == selected, day == LocalDate.now(), txByDay[day].orEmpty(), itemsByDay[day].orEmpty()) { selected = day }
                            }
                        }
                        repeat(7 - week.size) { Box(Modifier.weight(1f)) }
                    }
                }
            }
        }
        item { DayHeading(dayHeading(selected)) }
        val dayTx = txByDay[selected].orEmpty()
        val dayItems = itemsByDay[selected].orEmpty()
        if (data == null && !failed) {
            item { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(70.dp)) }
        } else if (failed) {
            item { Text("Could not load this month.", color = c.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 24.dp)) }
        } else if (dayTx.isEmpty() && dayItems.isEmpty()) {
            item { Text("Nothing on this day.", color = c.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 24.dp)) }
        }
        items(dayItems, key = { "i" + it.id }) { item ->
            val (icon, color) = kindIcon(item)
            Row(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface2).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconChip(icon, color, size = 42.dp)
                Column(Modifier.weight(1f)) {
                    Text(item.title, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(
                        when (item.kind) {
                            "LOAN" -> if (item.overdue) "Loan, overdue" else "Loan due"
                            "GOAL" -> "Goal date"
                            "BUDGET" -> "Budget ends"
                            "HOLIDAY" -> if (item.holidayKind == "public") "Public holiday" else "Festival"
                            else -> if (item.projected) "Bill, expected" else "Bill"
                        },
                        color = c.textSecondary,
                        fontSize = 12.5.sp,
                    )
                }
                if (item.amount != null && item.currency != null) Text(formatMoney(item.amount, item.currency), color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        items(dayTx, key = { it.id }) { tx -> TransactionRow(tx, Modifier.padding(horizontal = 20.dp), onClick = { onOpenTransaction(tx.id) }) }
    }
}

@Composable
private fun DayCell(day: LocalDate, selected: Boolean, today: Boolean, tx: List<app.spent.data.Transaction>, items: List<CalendarItem>, onClick: () -> Unit) {
    val c = Spent.colors
    val hasIncome = tx.any { it.type == "INCOME" }
    val hasExpense = tx.any { it.type == "EXPENSE" }
    Column(
        Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(if (selected) c.accent else if (today) c.accentSubtle else androidx.compose.ui.graphics.Color.Transparent)
            .pressable(onClick, scaleTo = 0.9f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(day.dayOfMonth.toString(), color = if (selected) c.textOnAccent else c.textPrimary, fontSize = 15.sp, fontWeight = if (selected || today) FontWeight.ExtraBold else FontWeight.SemiBold)
        Row(Modifier.height(6.dp).padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            val dot = if (selected) c.textOnAccent else null
            if (hasIncome) Box(Modifier.size(4.dp).background(dot ?: c.income, CircleShape))
            if (hasExpense) Box(Modifier.size(4.dp).background(dot ?: c.expense, CircleShape))
            if (items.isNotEmpty()) Box(Modifier.size(4.dp).background(dot ?: c.warning, CircleShape))
        }
    }
}
