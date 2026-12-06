package app.spent.ui.screens

import app.spent.ui.components.closeSheet
import app.spent.ui.components.card
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.LoadFailed
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.CURRENCY_CODES
import app.spent.data.LoanEventRow
import app.spent.data.LoanSummary
import app.spent.data.LoansResponse
import app.spent.data.decimalsFor
import app.spent.data.formatMoney
import app.spent.data.fmtLong
import app.spent.data.fmtShort
import app.spent.data.toLocalDate
import app.spent.data.toMajor
import app.spent.data.toMinor
import app.spent.ui.components.AmountField
import app.spent.ui.components.BackHeader
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.DateField
import app.spent.ui.components.EmptyState
import app.spent.ui.components.FormSheet
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.Segmented
import app.spent.ui.components.SelectChip
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SlidingTabs
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.ToggleRow
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent
import app.spent.ui.theme.fadeUpOnAppear
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private data class Status(val label: String, val bg: Color, val fg: Color)

@Composable
private fun statusOf(loan: LoanSummary): Status {
    val c = Spent.colors
    return when (loan.state.status) {
        "SETTLED" -> Status("Settled", c.incomeSubtle, c.income)
        "WAIVED" -> Status("Waived", c.surface3, c.textSecondary)
        "ROLLED_OVER" -> Status("Moved to a new loan", c.surface3, c.textSecondary)
        else -> {
            val due = loan.dueDate?.toLocalDate()
            if (due == null) {
                Status("Open", c.accentSubtle, c.accentHover)
            } else {
                val days = ChronoUnit.DAYS.between(LocalDate.now(), due).toInt()
                when {
                    days < 0 -> Status("Overdue ${-days}d", c.expenseSubtle, c.expense)
                    days <= 7 -> Status(if (days == 0) "Due today" else "Due in ${days}d", c.warningSubtle, c.warning)
                    else -> Status("Due ${due.fmtShort()}", c.accentSubtle, c.accentHover)
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(s: Status) {
    Box(Modifier.clip(CircleShape).background(s.bg).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(s.label, color = s.fg, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

private fun interestText(rate: Double?, period: String?): String? {
    if (rate == null || rate <= 0 || period == null) return null
    val n = if (rate % 1.0 == 0.0) rate.toLong().toString() else rate.toString()
    return "$n% per ${if (period == "MONTH") "month" else "year"}"
}

@Composable
fun LoansScreen(container: AppContainer, onBack: () -> Unit, initialLoanId: String? = null, onOpenTransaction: (String) -> Unit) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.loans.start() }
    val state by container.repo.loans.state.collectAsStateWithLifecycle()
    val data = state.data
    val currency = container.userCurrency()
    var direction by remember { mutableStateOf("LENT") }
    var filter by remember { mutableStateOf("open") }
    var selectedId by remember { mutableStateOf(initialLoanId) }
    var adding by remember { mutableStateOf(false) }
    val loans = data?.loans ?: emptyList()
    val rates = data?.rates ?: emptyMap()

    fun counted(l: LoanSummary) = l.currency == currency || rates[l.currency] != null
    fun worth(l: LoanSummary, minor: Long): Long = if (l.currency == currency) minor else toMinor(toMajor(minor, l.currency) * (rates[l.currency] ?: 1.0), currency)
    val owedToYou = loans.filter { it.direction == "LENT" && it.state.status == "OPEN" && counted(it) }.sumOf { worth(it, it.state.outstanding) }
    val youOwe = loans.filter { it.direction == "BORROWED" && it.state.status == "OPEN" && counted(it) }.sumOf { worth(it, it.state.outstanding) }
    val interestEarned = loans.filter { it.direction == "LENT" && counted(it) }.sumOf { worth(it, it.state.interestAccrued) }
    val interestPaid = loans.filter { it.direction == "BORROWED" && counted(it) }.sumOf { worth(it, it.state.interestAccrued) }
    val converted = loans.any { it.state.status == "OPEN" && it.currency != currency && counted(it) }
    val noRate = loans.any { it.state.status == "OPEN" && !counted(it) }
    val shown = loans.filter { it.direction == direction && (if (filter == "open") it.state.status == "OPEN" else it.state.status != "OPEN") }
        .sortedWith(
            if (filter == "open") compareBy<LoanSummary> { it.dueDate?.toLocalDate()?.toEpochDay() ?: Long.MAX_VALUE }.thenByDescending { it.startDate }
            else compareByDescending { it.startDate },
        )
    val openCount = loans.count { it.direction == direction && it.state.status == "OPEN" }
    val selected = loans.firstOrNull { it.id == selectedId }

    LazyColumn(
        Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "head") {
            BackHeader("Loans", onBack, Modifier.statusBarsPadding().padding(top = 20.dp)) { SquareIconButton("plus", "Add an existing loan", { adding = true }, filled = true) }
        }
        if (state.stale) {
            item(key = "stale") { StaleBanner(state.offline, state.refreshing, { container.repo.loans.refresh() }, Modifier.padding(horizontal = 20.dp)) }
        }
        if (state.failed) {
            item(key = "failed") { LoadFailed(state.error, { container.repo.loans.refresh() }) }
        } else if (data == null) {
            items(3, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(110.dp)) }
        } else {
            item(key = "totals") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TotalTile("You are owed", owedToYou, interestEarned, currency, "arrow-down-left", c.incomeSubtle, c.income, Modifier.weight(1f))
                        TotalTile("You owe", youOwe, interestPaid, currency, "arrow-up-right", c.expenseSubtle, c.expense, Modifier.weight(1f))
                    }
                    if (converted) Text("Other currencies are counted at today's rate.", color = c.textSecondary, fontSize = 12.sp)
                    if (noRate) Text("A loan with no rate available right now is not in these totals.", color = c.textSecondary, fontSize = 12.sp)
                }
            }
            item(key = "direction") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Segmented(listOf("LENT" to "I lent", "BORROWED" to "I borrowed"), direction, { direction = it })
                    SlidingTabs(listOf("open" to "Open${if (openCount > 0) " ($openCount)" else ""}", "closed" to "Closed"), filter, { filter = it })
                }
            }
            if (shown.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        "handshake",
                        if (filter == "open") "Nothing open" else "No closed loans",
                        if (direction == "LENT") "Lent money from an account? Add it as a Loan in a new transaction. Gave it long ago or in cash? Use the + button."
                        else "Borrowed into an account? Add it as a Loan in a new transaction. Took it long ago or in cash? Use the + button.",
                    )
                }
            } else {
                item(key = "list-$direction-$filter") {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        shown.forEachIndexed { i, loan -> LoanCard(loan, currency, rates, i, onClick = { selectedId = loan.id }) }
                    }
                }
            }
            item(key = "add") {
                Row(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).dashedBorder(c.borderStrong).pressable({ adding = true }, scaleTo = 0.985f).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon("landmark", size = 22.dp, tint = c.accentHover) }
                    Column {
                        Text("Add an existing loan", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Taken or given long ago? Record it here. No transaction is created.", color = c.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    if (adding) AddLoanSheet(container, direction, currency, onClose = { adding = false }) { d -> direction = d; filter = "open"; adding = false }
    selected?.let { loan -> LoanSheet(container, loan, currency, rates, onClose = { selectedId = null }, onOpenTransaction = { selectedId = null; onOpenTransaction(it) }) }
}

@Composable
private fun TotalTile(label: String, amount: Long, interest: Long, currency: String, icon: String, bg: Color, fg: Color, modifier: Modifier) {
    val c = Spent.colors
    Column(modifier.fillMaxHeight().card(RoundedCornerShape(22.dp)).padding(16.dp)) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 18.dp, tint = fg, strokeWidth = 2.25f) }
        Text(label, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
        Text(formatMoney(amount, currency, 0), color = c.textPrimary, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 2.dp), maxLines = 1)
        if (interest > 0) Text("${formatMoney(interest, currency, 0)} interest", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun LoanCard(loan: LoanSummary, currency: String, rates: Map<String, Double>, index: Int, onClick: () -> Unit) {
    val c = Spent.colors
    val st = statusOf(loan)
    val closed = loan.state.status != "OPEN"
    val total = loan.originalAmount + loan.state.interestAccrued
    val paidPct = if (total > 0) loan.state.paidTotal.toDouble() / total * 100 else 0.0
    SurfaceCard(Modifier.fillMaxWidth().fadeUpOnAppear(index), onClick = onClick) {
        Column {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(loan.title, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (loan.standalone) StatusBadge(Status("Outside Spent", c.surface3, c.textSecondary))
                    }
                    Text("${formatMoney(loan.originalAmount, loan.currency)} · ${loan.startDate.toLocalDate().fmtLong()}", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
                }
                StatusBadge(st)
            }
            Row(Modifier.padding(top = 12.dp).fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(if (closed) (if (loan.state.status == "SETTLED") "Paid back" else "Closed with") else "Owed now", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        formatMoney(if (closed) (if (loan.state.status == "SETTLED") loan.state.paidTotal else loan.state.closedAmount) else loan.state.outstanding, loan.currency),
                        color = c.textPrimary, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold,
                    )
                    val rate = rates[loan.currency]
                    if (!closed && loan.currency != currency && rate != null) {
                        Text("About ${formatMoney(toMinor(toMajor(loan.state.outstanding, loan.currency) * rate, currency), currency, 0)} today", color = c.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                LucideIcon("chevron-right", size = 18.dp, tint = c.textSecondary, modifier = Modifier.padding(bottom = 6.dp))
            }
            if (loan.state.paidTotal > 0 && !closed) {
                Column(Modifier.padding(top = 12.dp)) {
                    ProgressBar((paidPct / 100).toFloat())
                    Text("${paidPct.toInt()}% paid back", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

private fun eventLabel(e: LoanEventRow, direction: String) = when (e.kind) {
    "GIVEN" -> if (direction == "LENT") "Lent" else "Borrowed"
    "PAYMENT" -> if (direction == "LENT") "Paid back to you" else "You paid back"
    "INTEREST_STOPPED" -> "Interest stopped"
    "WAIVED" -> "Waived"
    "ROLLED_OVER" -> "Moved to a new loan"
    else -> e.kind
}

@Composable
internal fun LoanSheet(container: AppContainer, loan: LoanSummary, currency: String, rates: Map<String, Double>, onClose: () -> Unit, onOpenTransaction: (String) -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    var mode by remember(loan.id) { mutableStateOf("view") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var removePayment by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun run(settle: String, then: () -> Unit = {}) {
        busy = true
        scope.launch {
            val problem = container.repo.act("settleLoanAction", mapOf("loanId" to loan.id, "mode" to settle))
            busy = false
            if (problem != null) error = problem else { error = null; mode = "view"; then() }
        }
    }

    if (mode == "edit") {
        EditTermsSheet(container, loan, onClose = { mode = "view" })
        return
    }
    if (mode == "pay") {
        PaymentSheet(container, loan, onClose = { mode = "view" })
        return
    }
    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            app.spent.ui.components.SheetTitleRow(loan.title, onClose)
            LoanOverview(loan, currency, rates[loan.currency], onRemovePayment = { removePayment = it }, onOpenTransaction = onOpenTransaction)
            AnimatedContent(mode, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "loanMode") { m ->
                if (m == "settle") {
                    Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Close out the remaining ${formatMoney(loan.state.outstanding, loan.currency)}", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        SettleOption("ban", "Waive it", "Write it off; this loan is closed", !busy) { run("WAIVE") }
                        SettleOption("file-plus-2", "Move it to a new loan", "Closes this one and opens a new loan for the same amount, no interest", !busy) { run("NEW_LOAN", onClose) }
                        if (loan.interestRate != null && loan.interestStoppedAt == null) SettleOption("snowflake", "Keep it, stop interest", "The amount owed stays as it is today", !busy) { run("STOP_INTEREST") }
                        SecondaryButton("Back", { mode = "view" }, Modifier.fillMaxWidth())
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (loan.state.status == "OPEN") {
                            PrimaryButton(
                                if (loan.direction == "LENT") "Received into one of my accounts" else "Pay from one of my accounts",
                                { app.spent.data.LoanRepay.ask(loan.id, loan.direction); onClose() },
                                Modifier.fillMaxWidth(), icon = "credit-card",
                            )
                            SecondaryButton(if (loan.direction == "LENT") "Received outside Spent (cash)" else "Paid outside Spent (cash)", { mode = "pay" }, Modifier.fillMaxWidth(), icon = "hand-coins")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton("Edit terms", { mode = "edit" }, Modifier.weight(1f), icon = "pencil")
                            if (loan.state.status == "OPEN" && loan.state.outstanding > 0) SecondaryButton("Close out", { mode = "settle" }, Modifier.weight(1f))
                        }
                        if (loan.state.status == "OPEN" && loan.interestStoppedAt != null) SecondaryButton("Resume interest", { run("RESUME_INTEREST") }, Modifier.fillMaxWidth(), icon = "play")
                        if (loan.state.status == "WAIVED" || loan.state.status == "ROLLED_OVER") SecondaryButton("Reopen this loan", { run("REOPEN") }, Modifier.fillMaxWidth(), icon = "undo-2")
                        if (loan.standalone) SecondaryButton("Delete this loan", { confirmDelete = true }, Modifier.fillMaxWidth(), icon = "trash-2", destructive = true)
                        if (loan.originTransactionId != null) {
                            Text("View the original transaction", color = c.accentHover, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).pressable({ onOpenTransaction(loan.originTransactionId!!) }, scaleTo = 0.98f).padding(vertical = 12.dp))
                        }
                    }
                }
            }
            if (error != null) Text(error!!, color = c.expense, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    if (removePayment != null) {
        ConfirmSheet("Remove this payment?", "It was recorded outside Spent. The amount goes back onto the loan.", "Remove", busy, { removePayment = null }) {
            busy = true
            scope.launch {
                val problem = container.repo.act("deleteLoanPaymentAction", removePayment)
                busy = false
                removePayment = null
                if (problem != null) error = problem
            }
        }
    }
    if (confirmDelete) {
        ConfirmSheet("Delete this loan?", "The loan and the payments recorded on it are removed. Your transactions are not touched.", "Delete", busy, { confirmDelete = false }) {
            busy = true
            scope.launch {
                val problem = container.repo.act("deleteStandaloneLoanAction", loan.id)
                busy = false
                confirmDelete = false
                if (problem != null) error = problem else closeSheet(onClose)
            }
        }
    }
}

@Composable
private fun ConfirmSheet(title: String, text: String, confirm: String, busy: Boolean, onClose: () -> Unit, onConfirm: () -> Unit) {
    val c = Spent.colors
    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            app.spent.ui.components.SheetTitleRow(title, onClose)
            Text(text, color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp)
            SecondaryButton(confirm, onConfirm, Modifier.fillMaxWidth(), destructive = true, enabled = !busy)
            SecondaryButton("Cancel", { closeSheet(onClose) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SettleOption(icon: String, title: String, hint: String, enabled: Boolean, onClick: () -> Unit) {
    val c = Spent.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface3).then(if (enabled) Modifier.pressable(onClick, scaleTo = 0.985f) else Modifier).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(c.accentSubtle), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 18.dp, tint = c.accentHover) }
        Column(Modifier.weight(1f)) {
            Text(title, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(hint, color = c.textSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun LoanOverview(loan: LoanSummary, home: String, rate: Double?, onRemovePayment: (String) -> Unit, onOpenTransaction: (String) -> Unit) {
    val c = Spent.colors
    val s = loan.state
    val st = statusOf(loan)
    var more by remember { mutableStateOf(false) }
    val rows = buildList {
        add((if (loan.direction == "LENT") "Lent" else "Borrowed") to "${formatMoney(loan.originalAmount, loan.currency)} on ${loan.startDate.toLocalDate().fmtLong()}")
        loan.dueDate?.let { add((if (loan.direction == "LENT") "Return by" else "Repay by") to it.toLocalDate().fmtLong()) }
        add("Paid back" to formatMoney(s.paidTotal, loan.currency))
    }
    val extra = buildList {
        val interest = interestText(loan.interestRate, loan.interestPeriod)
        add("Interest" to (if (interest != null) interest + (loan.interestStoppedAt?.let { " (stopped ${it.toLocalDate().fmtShort()})" } ?: "") else "None"))
        if (s.hasInterest) add("Interest so far" to formatMoney(s.interestAccrued, loan.currency))
        if (s.hasInterest) add("Amount left" to formatMoney(s.principalOutstanding, loan.currency))
        loan.rolledFrom?.let { add("Carried over from" to it.title) }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.heroBrush).padding(horizontal = 20.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(when (s.status) { "OPEN" -> "Owed now"; "SETTLED" -> "Settled"; "WAIVED" -> "Waived"; else -> "Moved to a new loan" }, color = c.heroTextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(formatMoney(when (s.status) { "OPEN" -> s.outstanding; "SETTLED" -> 0L; else -> s.closedAmount }, loan.currency), color = c.heroText, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp, modifier = Modifier.padding(top = 4.dp), maxLines = 1)
        Box(Modifier.padding(top = 8.dp)) { StatusBadge(st) }
        if (s.status == "OPEN" && loan.currency != home && rate != null) Text("About ${formatMoney(toMinor(toMajor(s.outstanding, loan.currency) * rate, home), home, 0)} today", color = c.heroTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        if (s.status == "OPEN" && s.interestPerDay > 0) Text("Grows by about ${formatMoney(s.interestPerDay, loan.currency)} a day", color = c.heroTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        if (s.status == "OPEN" && s.hasInterest) Text("${formatMoney(s.principalOutstanding, loan.currency)} + ${formatMoney(s.interestOutstanding, loan.currency)} interest", color = c.heroTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
    }
    Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).animateContentSize()) {
        (rows + if (more) extra else emptyList()).forEach { (k, v) ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(k, color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(v, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
        }
        Row(Modifier.fillMaxWidth().pressable({ more = !more }, scaleTo = 0.99f).padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(if (more) "Less" else "More details", color = c.accentHover, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            LucideIcon(if (more) "chevron-up" else "chevron-down", size = 16.dp, tint = c.accentHover)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("History")
        s.events.forEach { e ->
            val payment = if (e.kind == "PAYMENT") loan.paymentDetails.firstOrNull { it.key == e.transactionId } else null
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface3)
                    .then(if (payment != null) Modifier.pressable({ if (payment.manual) onRemovePayment(payment.paymentId) else payment.transactionId?.let(onOpenTransaction) }, scaleTo = 0.985f) else Modifier)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(eventLabel(e, loan.direction), color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    val detail = e.date.toLocalDate().fmtLong() +
                        (if (payment?.manual == true) " · Outside Spent" + (payment.note?.let { " · $it" } ?: "") else "") +
                        (if (e.kind == "PAYMENT" && s.hasInterest) " · ${formatMoney(e.toInterest, loan.currency)} interest, ${formatMoney(e.toPrincipal, loan.currency)} amount" else "")
                    Text(detail, color = c.textSecondary, fontSize = 12.sp)
                }
                if (e.kind == "GIVEN" || e.kind == "PAYMENT" || e.amount > 0) {
                    Text((if (e.kind == "PAYMENT") "+" else "") + formatMoney(e.amount, loan.currency), color = if (e.kind == "PAYMENT") c.income else c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (payment?.manual == true) LucideIcon("trash-2", size = 16.dp, tint = c.textSecondary)
            }
        }
        if (s.hasInterest && s.status == "OPEN" && s.interestOutstanding > 0) {
            Row(Modifier.fillMaxWidth().card(RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Interest owed today", color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Calculated up to ${LocalDate.now().fmtLong()}", color = c.textSecondary, fontSize = 12.sp)
                }
                Text(formatMoney(s.interestOutstanding, loan.currency), color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/** A payment made outside Spent: cash, or someone else paid. It reduces what is owed and makes no transaction. */
@Composable
private fun PaymentSheet(container: AppContainer, loan: LoanSummary, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    FormSheet(
        if (loan.direction == "LENT") "Payment received" else "Payment made",
        onClose,
        onSave = {
            val value = amount.toDoubleOrNull()
            if (value == null || value <= 0) { error = "Enter an amount above 0"; return@FormSheet }
            saving = true
            scope.launch {
                val problem = container.repo.act("recordLoanPaymentAction", mapOf("loanId" to loan.id, "amount" to value, "date" to date.toString(), "note" to note.trim().ifEmpty { null }))
                saving = false
                if (problem != null) error = problem else closeSheet(onClose)
            }
        },
        saveLabel = "Save payment",
        saving = saving,
        error = error,
        height = 520,
    ) {
        AmountField(amount, { amount = it }, loan.currency, label = "Amount")
        DateField("Date", date, { date = it })
        PillField("Note (optional)", note, { note = it })
    }
}

@Composable
private fun EditTermsSheet(container: AppContainer, loan: LoanSummary, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var who by remember { mutableStateOf(loan.title) }
    var amount by remember { mutableStateOf(toMajor(loan.originalAmount, loan.currency).let { if (decimalsFor(loan.currency) == 0 || it % 1.0 == 0.0) it.toLong().toString() else it.toString() }) }
    var started by remember { mutableStateOf(loan.startDate.toLocalDate()) }
    var dueOn by remember { mutableStateOf(loan.dueDate != null) }
    var due by remember { mutableStateOf(loan.dueDate?.toLocalDate() ?: LocalDate.now().plusDays(30)) }
    var interestOn by remember { mutableStateOf(loan.interestRate != null) }
    var rate by remember { mutableStateOf(loan.interestRate?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "") }
    var period by remember { mutableStateOf(loan.interestPeriod ?: "MONTH") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    FormSheet(
        "Edit terms",
        onClose,
        onSave = {
            if (interestOn && (rate.toDoubleOrNull() ?: 0.0) <= 0) { error = "Enter the interest rate"; return@FormSheet }
            saving = true
            scope.launch {
                val fields = mutableMapOf<String, Any?>(
                    "loanId" to loan.id,
                    "dueDate" to if (dueOn) due.toString() else null,
                    "interestRate" to if (interestOn) rate.toDoubleOrNull() else null,
                    "interestPeriod" to if (interestOn) period else null,
                )
                if (loan.standalone) {
                    fields["title"] = who
                    fields["amount"] = amount.toDoubleOrNull()
                    fields["startDate"] = started.toString()
                }
                val problem = container.repo.act("updateLoanTermsAction", fields)
                saving = false
                if (problem != null) error = problem else closeSheet(onClose)
            }
        },
        saving = saving,
        error = error,
        height = 640,
    ) {
        if (loan.standalone) {
            PillField("Who is it with", who, { who = it })
            AmountField(amount, { amount = it }, loan.currency, label = "Amount", big = false)
            DateField("Started", started, { started = it })
        }
        ToggleRow("Repay-by date", null, dueOn, { dueOn = it })
        if (dueOn) DateField(null, due, { due = it })
        ToggleRow("Interest", null, interestOn, { interestOn = it })
        if (interestOn) {
            PillField("Rate (%)", rate, { rate = it.filter { ch -> ch.isDigit() || ch == '.' } }, keyboardType = KeyboardType.Decimal)
            Segmented(listOf("MONTH" to "Per month", "YEAR" to "Per year"), period, { period = it })
        }
    }
}

@Composable
internal fun AddLoanSheet(container: AppContainer, defaultDirection: String, currency: String, onClose: () -> Unit, onCreated: (String) -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var direction by remember { mutableStateOf(defaultDirection) }
    var who by remember { mutableStateOf("") }
    var counterparty by remember { mutableStateOf("FRIEND") }
    var amount by remember { mutableStateOf("") }
    var started by remember { mutableStateOf(LocalDate.now()) }
    var interestOn by remember { mutableStateOf(false) }
    var rate by remember { mutableStateOf("") }
    var period by remember { mutableStateOf("YEAR") }
    var showDue by remember { mutableStateOf(false) }
    var due by remember { mutableStateOf(LocalDate.now().plusDays(30)) }
    var showCurrency by remember { mutableStateOf(false) }
    var loanCurrency by remember { mutableStateOf(currency) }
    var errors by remember { mutableStateOf(mapOf<String, String>()) }
    var saving by remember { mutableStateOf(false) }
    val borrowed = direction == "BORROWED"
    val amountMinor = toMinor(amount.toDoubleOrNull() ?: 0.0, loanCurrency)
    val rateNum = rate.toDoubleOrNull() ?: 0.0
    // What the loan comes to today, worked out as the details are typed (the website's preview).
    val preview = if (amountMinor > 0) {
        val terms = app.spent.data.LoanTerms(principal = amountMinor, startDate = started.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toString(), interestRate = if (interestOn && rateNum > 0) rateNum else null, interestPeriod = if (interestOn && rateNum > 0) period else null)
        computeLoan(terms, emptyList(), LocalDate.now())
    } else null
    val perDay = if (interestOn && rateNum > 0 && amountMinor > 0) Math.round(amountMinor * rateNum / 100.0 / (if (period == "MONTH") 30.0 else 365.0)) else 0L

    fun save() {
        val found = mutableMapOf<String, String>()
        if (who.isBlank()) found["who"] = "Enter who it is with"
        if (amountMinor <= 0) found["amount"] = "Enter an amount above 0"
        if (interestOn && rateNum <= 0) found["rate"] = "Enter an interest rate above 0"
        errors = found
        if (found.isNotEmpty()) return
        saving = true
        scope.launch {
            val problem = container.repo.act(
                "createStandaloneLoanAction",
                mapOf(
                    "direction" to direction,
                    "title" to who.trim(),
                    "amount" to (amount.toDoubleOrNull() ?: 0.0),
                    "currency" to loanCurrency,
                    "startDate" to started.toString(),
                    "dueDate" to if (showDue) due.toString() else null,
                    "counterpartyType" to if (borrowed) counterparty else null,
                    "interestRate" to if (interestOn && rateNum > 0) rateNum else null,
                    "interestPeriod" to if (interestOn && rateNum > 0) period else null,
                ),
            )
            saving = false
            if (problem == null) {
                toast(context, "Loan added")
                onCreated(direction)
            } else {
                val field = when {
                    Regex("who", RegexOption.IGNORE_CASE).containsMatchIn(problem) -> "who"
                    Regex("amount|large", RegexOption.IGNORE_CASE).containsMatchIn(problem) -> "amount"
                    Regex("rate|month or per year", RegexOption.IGNORE_CASE).containsMatchIn(problem) -> "rate"
                    Regex("start", RegexOption.IGNORE_CASE).containsMatchIn(problem) -> "startDate"
                    Regex("due", RegexOption.IGNORE_CASE).containsMatchIn(problem) -> "dueDate"
                    else -> ""
                }
                if (field.isNotEmpty()) errors = mapOf(field to problem) else toast(context, problem)
            }
        }
    }

    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.padding(horizontal = 24.dp)) { app.spent.ui.components.SheetTitleRow("Add an existing loan", onClose) }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 20.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Segmented(listOf("BORROWED" to "I owe", "LENT" to "They owe me"), direction, { direction = it })
                PillField(if (borrowed) "Borrowed from" else "Lent to", who, { who = it; errors = errors - "who" }, placeholder = "e.g. Suresh, a bank", error = errors["who"])
                Reveal(borrowed, gap = false) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Who is it")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("FRIEND" to "Friend", "FAMILY" to "Family", "LENDER" to "Lender", "BANK" to "Bank").forEach { (v, l) ->
                                SelectChip(l, counterparty == v, { counterparty = v }, Modifier.weight(1f))
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AmountField(amount, { amount = it; errors = errors - "amount" }, loanCurrency, Modifier.weight(1f), label = "Amount", error = errors["amount"])
                    DateField(if (borrowed) "Taken on" else "Given on", started, { started = it }, Modifier.weight(1f))
                }
                if (errors["startDate"] != null) Text(errors["startDate"]!!, color = c.expense, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Box(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(16.dp)) {
                    LoanInterestFields(borrowed, interestOn, { interestOn = it }, rate, { rate = it; errors = errors - "rate" }, period, { period = it }, amountMinor, loanCurrency, errors["rate"])
                }
                Reveal(preview != null, gap = false) {
                    val pv = preview
                    if (pv != null) {
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.accentSubtle).padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.accent), contentAlignment = Alignment.Center) { LucideIcon("calculator", size = 18.dp, tint = c.textOnAccent) }
                            Text(
                                if (pv.interestOutstanding > 0) "By today: ${formatMoney(pv.interestOutstanding, loanCurrency)} interest, ${formatMoney(pv.outstanding, loanCurrency)} in all, about ${formatMoney(perDay, loanCurrency)} more each day."
                                else "No interest. ${if (borrowed) "You owe" else "They owe you"} ${formatMoney(pv.outstanding, loanCurrency)}.",
                                color = c.accentHover, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("More details")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailChip("calendar-clock", "Repay by", showDue, Modifier.weight(1f)) { showDue = !showDue }
                        DetailChip("coins", "Currency", showCurrency, Modifier.weight(1f)) { showCurrency = !showCurrency }
                    }
                }
                Reveal(showDue, gap = false) {
                    DetailCard("calendar-clock", if (borrowed) "Repay by" else "Return by", "Reminders start the day before.", onRemove = { showDue = false }) {
                        DateField(null, due, { due = it })
                        if (errors["dueDate"] != null) Text(errors["dueDate"]!!, color = c.expense, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Reveal(showCurrency, gap = false) {
                    DetailCard("coins", "Currency", "The loan keeps its own currency.", onRemove = { showCurrency = false }) {
                        app.spent.ui.components.SelectField(null, loanCurrency, CURRENCY_CODES.map { it to it }, { loanCurrency = it })
                    }
                }
                Row(Modifier.fillMaxWidth().card(RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon("shield-check", size = 18.dp, tint = c.accentHover) }
                    Text("No transaction is created and no account balance changes.", color = c.textSecondary, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
            Box(Modifier.padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 14.dp)) {
                PrimaryButton(if (saving) "Saving\u2026" else "Save loan", { if (!saving) save() }, loading = saving, icon = "handshake", large = true)
            }
        }
    }
}

/** A 2dp dashed outline with rounded corners, like the website's dashed "add" cards. */
fun Modifier.dashedBorder(color: Color, radius: androidx.compose.ui.unit.Dp = 22.dp): Modifier = this.drawBehind {
    val w = 2.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = w, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))),
    )
}
