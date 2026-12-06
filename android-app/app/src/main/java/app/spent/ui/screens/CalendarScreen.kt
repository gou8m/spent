package app.spent.ui.screens

import androidx.compose.foundation.layout.fillMaxHeight
import app.spent.ui.components.Segmented
import app.spent.ui.components.FitText
import app.spent.ui.components.card
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.core.ApiException
import app.spent.ui.components.RetryNote
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.LoadFailed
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
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.compactMoney
import app.spent.ui.components.TransactionCard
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

// Mid tones that read on both the light and the dark ground.
private val GOAL_DOT = Color(0xFF7C5CD6)
private val BUDGET_DOT = Color(0xFF0F9488)
private val HOLIDAY_DOT = Color(0xFFD0457F)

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

    val tick by container.repo.tick.collectAsStateWithLifecycle()
    var attempt by remember { mutableStateOf(0) }
    val loadedAt = remember { mutableMapOf<String, Int>() }
    val errors = remember { mutableStateMapOf<String, ApiException>() }
    var agendaFailed by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(key, tick, attempt) {
        suspend fun load(m: String) {
            if (cache[m] != null && loadedAt[m] == tick) return
            try {
                cache[m] = container.repo.calendarMonth(m)
                loadedAt[m] = tick
                errors.remove(m)
            } catch (e: ApiException) {
                errors[m] = e
            }
        }
        loading = true
        load(key)
        loading = false
        for (m in listOf(month.minusMonths(1), month.plusMonths(1))) load(m.toString())
    }
    LaunchedEffect(tick, attempt) {
        val loaded = runCatching { container.repo.calendarAgenda() }.getOrNull()
        if (loaded != null) agenda = loaded
        agendaFailed = loaded == null
    }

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
                Box(Modifier.height(44.dp).card(RoundedCornerShape(14.dp)).pressable({ direction = if (month.isBefore(YearMonth.now())) 1 else -1; month = YearMonth.now(); selected = null }, scaleTo = 0.95f).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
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
        val error = errors[key]
        if (data != null && error != null) {
            item(key = "stale") { StaleBanner(error.isNetwork, loading, { attempt++ }, Modifier.padding(horizontal = 20.dp)) }
        }
        if (data == null && error != null && !loading) {
            item(key = "failed") { LoadFailed(error.message, { attempt++ }) }
        } else if (data == null) {
            item(key = "wait") { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(180.dp), RoundedCornerShape(28.dp)) }
        } else item(key = "hero") {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val net = income - expense
                // How much of what came in has gone out.
                val share = if (income > 0) (expense.toDouble() / income * 100).roundToInt() else null
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.heroBrush).padding(20.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Spent in ${month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)}", color = c.heroTextSecondary, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
                        if (share != null) Text("$share% of money in", color = c.heroTextSecondary, fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
                    }
                    FitText(formatMoney(expense, currency), c.heroText, 36.sp, FontWeight.ExtraBold, Modifier.padding(top = 2.dp), letterSpacing = (-1.1).sp)
                    Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(10.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))) {
                        val filled = if (share != null) (share / 100f).coerceIn(0f, 1f) else if (expense > 0) 1f else 0f
                        if (filled > 0f) Box(Modifier.fillMaxWidth(filled).fillMaxHeight().clip(CircleShape).background(if (net < 0) c.heroExpense else Color(0xFF8CA6FF)))
                    }
                    Row(Modifier.padding(top = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        BarFigure("In", formatMoney(income, currency), c.heroText)
                        BarFigure(if (net >= 0) "Left" else "Over by", formatMoney(abs(net), currency), if (net >= 0) c.heroIncome else c.heroExpense)
                    }
                }
                if (elapsed > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayTile(formatMoney(perDay, currency, 0), "a day", Modifier.weight(1f))
                        DayTile(
                            if (biggest != null) formatMoney(biggest.value.expense, currency, 0) else "none",
                            if (biggest != null) "biggest, ${biggest.key.fmtShort()}" else "biggest day",
                            Modifier.weight(1f),
                        )
                        DayTile(noSpend.toString(), "no-spend day${if (noSpend == 1) "" else "s"}", Modifier.weight(1f))
                    }
                }
            }
        }
        if (otherCurrency) item(key = "other") { Text("Totals count $currency only; other-currency transactions are listed on their day.", color = c.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 24.dp)) }
        item(key = "filters") {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Segmented(listOf("all" to "All", "EXPENSE" to "Spent", "INCOME" to "Income", "BILLS" to "Bills"), type, { type = it }, Modifier.fillMaxWidth())
                if (accounts.size > 1) {
                    Box {
                        Row(
                            Modifier.fillMaxWidth().height(44.dp).card(RoundedCornerShape(18.dp)).pressable({ accountMenu = true }, scaleTo = 0.99f).padding(horizontal = 16.dp),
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
        if (data != null) item(key = "grid") {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(12.dp)) {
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
                    list == null && agendaFailed -> RetryNote("Couldn't load what is coming up.", { agendaFailed = false; attempt++ })
                    list == null -> Skeleton(Modifier.fillMaxWidth().height(70.dp))
                    list.isEmpty() -> Text("Nothing coming up in the next 30 days.", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 32.dp))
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
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                app.spent.ui.components.SheetTitleRow(day.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH))) { selected = null }
                Row(Modifier.fillMaxWidth().card(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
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
                        TransactionCard(info.txs) { selected = null; onOpenTransaction(it.id) }
                    }
                }
                PrimaryButton("Add transaction on ${day.fmtShort()}", { selected = null; onAddTransaction(day) }, Modifier.fillMaxWidth(), icon = "plus")
            }
        }
    }
}

@Composable
private fun BarFigure(label: String, value: String, valueColor: Color) {
    val c = Spent.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = c.heroTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = valueColor, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun DayTile(value: String, label: String, modifier: Modifier) {
    val c = Spent.colors
    Column(modifier.card(RoundedCornerShape(18.dp)).padding(horizontal = 6.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        FitText(value, c.textPrimary, 15.sp, FontWeight.Bold)
        Text(label, color = c.textSecondary, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DayCell(day: LocalDate, info: DayInfo?, maxExpense: Long, currency: String, selected: Boolean, today: Boolean, onClick: () -> Unit) {
    val c = Spent.colors
    val heat = if (info != null && maxExpense > 0) info.expense.toFloat() / maxExpense else 0f
    val base = if (!selected && heat > 0f) lerp(c.surface3, c.expense, (8 + heat * 26).roundToInt() / 100f) else c.surface3
    val dots = buildList {
        if (info != null) {
            if (info.income > 0) add(c.income)
            if (info.hasBill) add(c.warning)
            for (k in listOf("LOAN", "HOLIDAY")) if (info.items.any { it.kind == k }) add(kindDot(k, c.warning, c.info))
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
    val entries = listOf(c.income to "Income") + listOf("BILL", "LOAN", "HOLIDAY").map { kindDot(it, c.warning, c.info) to kindLabel(it) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        entries.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (color, label) ->
                    LegendPill(label, Modifier.weight(1f)) { Box(Modifier.size(8.dp).background(color, CircleShape)) }
                }
            }
        }
        LegendPill("Spending: darker means more", Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf(0.18f, 0.36f, 0.55f).forEach { Box(Modifier.size(8.dp).background(c.expense.copy(alpha = it), CircleShape)) }
            }
        }
    }
}

@Composable
private fun LegendPill(label: String, modifier: Modifier, mark: @Composable () -> Unit) {
    val c = Spent.colors
    Row(
        modifier.height(34.dp).card(CircleShape).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        mark()
        Text(label, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        Modifier.fillMaxWidth().card(RoundedCornerShape(18.dp)).then(if (!inSheet) Modifier.pressable(onClick, scaleTo = 0.985f) else Modifier).padding(horizontal = 14.dp, vertical = 12.dp),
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
