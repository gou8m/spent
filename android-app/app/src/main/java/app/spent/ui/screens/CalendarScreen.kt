package app.spent.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.data.CalendarItem
import app.spent.data.CalendarMonth
import app.spent.data.Transaction
import app.spent.data.fmtShort
import app.spent.data.formatMoney
import app.spent.data.toDeviceDate
import app.spent.data.toLocalDate
import app.spent.ui.components.BackHeader
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SlidingTabs
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.StatTile
import app.spent.ui.components.compactMoney
import app.spent.ui.components.TransactionRow
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val GOAL_DOT = Color(0xFF6B4FB3)
private val BUDGET_DOT = Color(0xFF0F8F82)
private val HOLIDAY_DOT = Color(0xFFC2417A)

private fun kindDot(kind: String, bill: Color, loan: Color): Color = when (kind) {
    "BILL" -> bill
    "LOAN" -> loan
    "GOAL" -> GOAL_DOT
    "BUDGET" -> BUDGET_DOT
    else -> HOLIDAY_DOT
}

private fun kindLabel(kind: String) = when (kind) {
    "BILL" -> "Bill due"
    "LOAN" -> "Loan due"
    "GOAL" -> "Goal date"
    "BUDGET" -> "Budget ends"
    else -> "Holiday"
}

private fun kindIcon(kind: String) = when (kind) {
    "BILL" -> "clock"
    "LOAN" -> "handshake"
    "GOAL" -> "target"
    "BUDGET" -> "wallet"
    else -> "flag"
}

private class DayInfo {
    var income = 0L
    var expense = 0L
    var count = 0
    val txs = mutableListOf<Transaction>()
    val items = mutableListOf<CalendarItem>()
    var hasBill = false
}

@Composable
fun CalendarScreen(container: AppContainer, onBack: () -> Unit, onOpenTransaction: (String) -> Unit, onAddTransaction: (LocalDate) -> Unit = {}) {
    val c = Spent.colors
    val currency = container.userCurrency()
    val boot = bootstrapData(container)
    val accounts = boot?.accounts.orEmpty().filter { !it.isArchived }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var direction by remember { mutableStateOf(1) }
    var type by remember { mutableStateOf("all") }
    var accountId by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<LocalDate?>(null) }
    val cache = remember { mutableStateMapOf<String, CalendarMonth>() }
    var agenda by remember { mutableStateOf<List<CalendarItem>?>(null) }
    var accountMenu by remember { mutableStateOf(false) }
    val key = month.toString()

    LaunchedEffect(key) {
        if (cache[key] == null) runCatching { container.repo.calendarMonth(key) }.onSuccess { cache[key] = it }
        for (m in listOf(month.minusMonths(1), month.plusMonths(1))) {
            if (cache[m.toString()] == null) runCatching { container.repo.calendarMonth(m.toString()) }.onSuccess { cache[m.toString()] = it }
        }
    }
    LaunchedEffect(Unit) { agenda = runCatching { container.repo.calendarAgenda() }.getOrNull() }

    val data = cache[key]
    val days = remember(data, type, accountId) {
        val map = HashMap<LocalDate, DayInfo>()
        fun info(d: LocalDate) = map.getOrPut(d) { DayInfo() }
        data?.transactions.orEmpty().forEach { tx ->
            if (accountId != null && tx.accountId != accountId && tx.transferToAccountId != accountId) return@forEach
            if (type == "EXPENSE" && tx.type != "EXPENSE") return@forEach
            if (type == "INCOME" && tx.type != "INCOME") return@forEach
            if (type == "BILLS" && tx.status != "UPCOMING") return@forEach
            val d = info(tx.date.toLocalDate())
            d.txs.add(tx)
            d.count++
            if (tx.status == "UPCOMING") d.hasBill = true
            if (tx.status == "COMPLETED" && tx.currency == currency) {
                if (tx.type == "EXPENSE") d.expense += tx.amount else if (tx.type == "INCOME") d.income += tx.amount
            }
        }
        if (type == "all" || type == "BILLS") data?.items.orEmpty().forEach { item ->
            val d = info(item.date.toDeviceDate())
            d.items.add(item)
            if (item.kind == "BILL") d.hasBill = true
        }
        map
    }
    val inMonth = days.filterKeys { YearMonth.from(it) == month }
    val income = inMonth.values.sumOf { it.income }
    val expense = inMonth.values.sumOf { it.expense }
    val spendDays = inMonth.values.count { it.expense > 0 }
    val biggest = inMonth.filter { it.value.expense > 0 }.maxByOrNull { it.value.expense }
    val today = LocalDate.now()
    val elapsed = if (month == YearMonth.now()) today.dayOfMonth else if (month.isBefore(YearMonth.now())) month.lengthOfMonth() else 0
    val perDay = if (elapsed > 0) (expense.toDouble() / elapsed).roundToInt().toLong() else 0L
    val noSpend = maxOf(0, elapsed - spendDays)
    val maxExpense = inMonth.values.maxOfOrNull { it.expense } ?: 0L
    val otherCurrency = data?.transactions.orEmpty().any { it.currency != currency }

    LazyColumn(
        Modifier.fillMaxSize().background(c.bg).pointerInput(month) {
            var total = 0f
            detectHorizontalDragGestures(
                onDragStart = { total = 0f },
                onDragEnd = { if (abs(total) > 160f) { direction = if (total < 0) 1 else -1; month = if (total < 0) month.plusMonths(1) else month.minusMonths(1); selected = null } },
                onHorizontalDrag = { _, d -> total += d },
            )
        },
        contentPadding = PaddingValues(bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "head") {
            BackHeader("Calendar", onBack, Modifier.statusBarsPadding().padding(top = 20.dp)) {
                Box(Modifier.height(44.dp).clip(RoundedCornerShape(14.dp)).background(c.surface2).pressable({ direction = if (month.isBefore(YearMonth.now())) 1 else -1; month = YearMonth.now(); selected = null }, scaleTo = 0.95f).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Text("Today", color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item(key = "month") {
            Row(Modifier.padding(horizontal = 20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SquareIconButton("chevron-left", "Previous month", { direction = -1; month = month.minusMonths(1); selected = null })
                MonthSelector(month) { direction = if (it.isAfter(month)) 1 else -1; month = it; selected = null }
                SquareIconButton("chevron-right", "Next month", { direction = 1; month = month.plusMonths(1); selected = null })
            }
        }
        item(key = "hero") {
            Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.heroBrush).padding(horizontal = 24.dp, vertical = 20.dp)) {
                Text("Spent in ${month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}", color = c.heroTextSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(formatMoney(expense, currency), color = c.heroText, fontSize = 36.sp, lineHeight = 45.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.1).sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Money in", "+" + formatMoney(income, currency), Modifier.weight(1f))
                    val net = income - expense
                    StatTile("Net", (if (net >= 0) "+" else "-") + formatMoney(abs(net), currency), Modifier.weight(1f))
                }
                if (elapsed > 0) {
                    Row(Modifier.padding(top = 14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalHeroStat("A day", formatMoney(perDay, currency, 0), Modifier.weight(1f))
                        CalHeroStat(
                            if (biggest != null) "Biggest day, ${biggest.key.fmtShort()}" else "Biggest day",
                            if (biggest != null) formatMoney(biggest.value.expense, currency, 0) else "none",
                            Modifier.weight(1f),
                        )
                        CalHeroStat("No-spend days", noSpend.toString(), Modifier.weight(1f))
                    }
                }
            }
        }
        if (otherCurrency) item(key = "other") { Text("Totals count $currency only; other-currency transactions are listed on their day.", color = c.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 24.dp)) }
        item(key = "filters") {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SlidingTabs(listOf("all" to "All", "EXPENSE" to "Spent", "INCOME" to "Income", "BILLS" to "Bills"), type, { type = it })
                if (accounts.size > 1) {
                    Box {
                        Row(
                            Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(18.dp)).background(c.surface2).pressable({ accountMenu = true }, scaleTo = 0.99f).padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(accounts.firstOrNull { it.id == accountId }?.name ?: "All accounts", color = if (accountId == null) c.textSecondary else c.textPrimary, fontSize = 15.sp, fontWeight = if (accountId == null) FontWeight.Normal else FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            LucideIcon("chevron-down", size = 18.dp, tint = c.textSecondary)
                        }
                        DropdownMenu(expanded = accountMenu, onDismissRequest = { accountMenu = false }, containerColor = c.surface) {
                            DropdownMenuItem(text = { Text("All accounts", color = c.textPrimary, fontWeight = FontWeight.SemiBold) }, onClick = { accountId = null; accountMenu = false })
                            accounts.forEach { a -> DropdownMenuItem(text = { Text(a.name, color = c.textPrimary, fontWeight = FontWeight.SemiBold) }, onClick = { accountId = a.id; accountMenu = false }) }
                        }
                    }
                }
            }
        }
        item(key = "grid") {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface2).padding(12.dp)) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { d -> Text(d, color = c.textSecondary, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
                    }
                    AnimatedContent(
                        month,
                        transitionSpec = {
                            val dir = if (targetState.isAfter(initialState)) 1 else -1
                            (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 6 * dir }) togetherWith (fadeOut(tween(120)) + slideOutHorizontally(tween(200)) { -it / 8 * dir })
                        },
                        label = "monthGrid",
                    ) { m ->
                        val first = m.atDay(1)
                        val lead = first.dayOfWeek.value % 7
                        val cells: List<LocalDate?> = List(lead) { null } + (1..m.lengthOfMonth()).map { m.atDay(it) }
                        val padded = cells + List((7 - cells.size % 7) % 7) { null }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            padded.chunked(7).forEach { week ->
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    week.forEach { day ->
                                        Box(Modifier.weight(1f).aspectRatio(0.86f)) {
                                            if (day != null) DayCell(day, days[day], maxExpense, currency, selected == day, day == today) { selected = day }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Legend()
            }
        }
        item(key = "comingup") {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text("Coming up", color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 4.dp))
                Text("The next 30 days: bills, loans, goal dates and holidays.", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(bottom = 12.dp))
                val list = agenda
                when {
                    list == null -> Skeleton(Modifier.fillMaxWidth().height(70.dp))
                    list.isEmpty() -> Text("Nothing coming up in the next 30 days.", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface2).padding(horizontal = 16.dp, vertical = 32.dp))
                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        list.forEach { item -> AgendaRow(item, currency, inSheet = false) { val d = item.date.toDeviceDate(); direction = if (YearMonth.from(d).isAfter(month)) 1 else -1; month = YearMonth.from(d); selected = d } }
                    }
                }
            }
        }
    }

    selected?.let { day ->
        val info = days[day]
        SpentSheet(onDismiss = { selected = null }) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(day.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH)), color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface2).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (info != null && info.count > 0) "Net for the day" else "Nothing recorded", color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (info != null && info.count > 0) {
                        val net = info.income - info.expense
                        Text(formatMoney(net, currency, signed = net > 0), color = if (net < 0) c.textPrimary else c.income, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                if (info != null && info.items.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("On this day")
                        info.items.forEach { AgendaRow(it, currency, inSheet = true) {} }
                    }
                }
                if (info != null && info.txs.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Transactions")
                        info.txs.forEach { tx -> TransactionRow(tx, onClick = { selected = null; onOpenTransaction(tx.id) }) }
                    }
                }
                PrimaryButton("Add transaction on ${day.fmtShort()}", { selected = null; onAddTransaction(day) }, Modifier.fillMaxWidth(), icon = "plus")
            }
        }
    }
}

@Composable
private fun CalHeroStat(label: String, value: String, modifier: Modifier) {
    val c = Spent.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = c.heroTextSecondary, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(value, color = c.heroText, fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DayCell(day: LocalDate, info: DayInfo?, maxExpense: Long, currency: String, selected: Boolean, today: Boolean, onClick: () -> Unit) {
    val c = Spent.colors
    val heat = if (info != null && maxExpense > 0) info.expense.toFloat() / maxExpense else 0f
    val base = if (!selected && heat > 0f) lerp(c.surface, c.expense, (8 + heat * 26).roundToInt() / 100f) else c.surface
    val dots = buildList {
        if (info != null) {
            if (info.income > 0) add(c.income)
            if (info.hasBill) add(c.warning)
            for (k in listOf("LOAN", "GOAL", "BUDGET", "HOLIDAY")) if (info.items.any { it.kind == k }) add(kindDot(k, c.warning, c.info))
        }
    }
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxSize()
            .then(if (selected) Modifier.shadow(6.dp, shape, ambientColor = c.accent.copy(alpha = 0.3f), spotColor = c.accent.copy(alpha = 0.3f)) else Modifier)
            .clip(shape)
            .background(if (selected) c.accent else base)
            .then(if (today && !selected) Modifier.border(2.dp, c.accent, shape) else Modifier)
            .pressable(onClick, scaleTo = 0.95f)
            .padding(start = 2.dp, end = 2.dp, top = 6.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(day.dayOfMonth.toString(), color = if (selected) c.textOnAccent else c.textPrimary, fontSize = 13.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            dots.take(4).forEach { Box(Modifier.size(6.dp).background(if (selected) c.textOnAccent.copy(alpha = 0.8f) else it, CircleShape)) }
        }
        Text(
            if (info != null && info.expense > 0) compactMoney(info.expense, currency) else "",
            color = if (selected) c.textOnAccent.copy(alpha = 0.9f) else c.textSecondary, fontSize = 9.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        )
    }
}

@Composable
private fun Legend() {
    val c = Spent.colors
    val entries = listOf(c.income to "Income") + listOf("BILL", "LOAN", "GOAL", "BUDGET", "HOLIDAY").map { kindDot(it, c.warning, c.info) to kindLabel(it) }
    androidx.compose.foundation.layout.FlowRow(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        entries.forEach { (color, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).background(color, CircleShape))
                Text(label, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(width = 20.dp, height = 8.dp).background(c.expense.copy(alpha = 0.4f), CircleShape))
            Text("Spending (darker = more)", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun AgendaRow(item: CalendarItem, currency: String, inSheet: Boolean, onClick: () -> Unit) {
    val c = Spent.colors
    val dot = kindDot(item.kind, c.warning, c.info)
    val sub = buildString {
        append(
            when (item.kind) {
                "LOAN" -> if (item.direction == "LENT") "Money to come back" else "Repay by"
                "HOLIDAY" -> if (item.holidayKind == "public") "Public holiday" else "Festival"
                else -> kindLabel(item.kind)
            },
        )
        if (item.projected) append(" (forecast)")
        if (item.approx) append(" · date may shift by a day")
        if (!inSheet) append(" · " + item.date.toDeviceDate().format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)))
        if (item.overdue) append(" · overdue")
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface2).then(if (!inSheet) Modifier.pressable(onClick, scaleTo = 0.985f) else Modifier).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(dot), contentAlignment = Alignment.Center) { LucideIcon(kindIcon(item.kind), size = 20.dp, tint = Color.White) }
        Column(Modifier.weight(1f)) {
            Text(item.title, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
        }
        if (item.amount != null && item.kind != "HOLIDAY") Text(formatMoney(item.amount, item.currency ?: currency), color = if (item.overdue) c.expense else c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
    }
}
