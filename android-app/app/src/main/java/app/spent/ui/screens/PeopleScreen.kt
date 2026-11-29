package app.spent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.data.MergeSuggestion
import app.spent.data.PartiesResponse
import app.spent.data.PartyItem
import app.spent.data.PartyMessage
import app.spent.data.PartyThread
import app.spent.data.LoanSummary
import app.spent.data.decimalsFor
import app.spent.data.dateLong
import app.spent.data.dateShort
import app.spent.data.formatMoney
import app.spent.data.friendlyMessage
import app.spent.data.initialsOf
import app.spent.data.loadCatching
import app.spent.data.normalizeName
import app.spent.data.queryPartyThread
import app.spent.data.queryParties
import app.spent.data.toLocalDate
import app.spent.data.toneFor
import app.spent.ui.components.BackHeader
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.EmptyState
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SelectField
import app.spent.ui.components.SheetTitleRow
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SlidingTabs
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.pressable
import app.spent.ui.theme.PlusJakarta
import app.spent.ui.theme.Spent
import app.spent.ui.theme.fadeUpOnAppear
import app.spent.ui.theme.swatchFor
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// The website's /people (list) and /people/[key] (chat with one name).

/** "Timeline | People | Groups": the ways to look at your transactions. */
@Composable
fun PartyTabs(current: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    SlidingTabs(
        listOf("timeline" to "Timeline", "people" to "People", "groups" to "Groups"),
        current,
        onSelect,
        modifier,
    )
}

/** A round avatar with the name's initials, in a colour that is the same every time for the same name. */
@Composable
fun PartyAvatar(name: String, keyName: String, size: Dp = 48.dp, bank: Boolean = false) {
    val sw = swatchFor(toneFor(keyName), Spent.colors.isDark)
    Box(Modifier.size(size).clip(CircleShape).background(sw.bg), contentAlignment = Alignment.Center) {
        if (bank) LucideIcon("landmark", size = size * 0.46f, tint = sw.fg)
        else Text(initialsOf(name), color = sw.fg, fontSize = (size.value * 0.36f).sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** Uppercase 13sp section title, 10dp above its cards. */
@Composable
internal fun PartySectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = Spent.colors.textSecondary,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.3.sp,
        modifier = Modifier.padding(bottom = 10.dp),
    )
}

/** The small white tile on the green card: a label over a figure. */
@Composable
internal fun HeroStat(label: String, value: String, modifier: Modifier = Modifier) {
    val c = Spent.colors
    Column(
        modifier.clip(RoundedCornerShape(28.dp)).background(Color.White.copy(alpha = 0.2f)).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = c.heroTextSecondary, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(value, color = c.heroText, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

/** A full-width pill button (the website's size lg, rounded-full). */
@Composable
internal fun PartyPillButton(text: String, icon: String?, primary: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, circle: Boolean = true) {
    val c = Spent.colors
    Row(
        modifier
            .height(52.dp)
            .clip(if (circle) CircleShape else RoundedCornerShape(18.dp))
            .background(if (primary) (if (enabled) c.accent else c.accent.copy(alpha = 0.4f)) else c.surface2)
            .pressable(onClick, enabled = enabled)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) LucideIcon(icon, size = 18.dp, tint = if (primary) c.textOnAccent else c.textPrimary, strokeWidth = 2.5f)
        Text(
            text,
            color = if (primary) c.textOnAccent else c.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = if (icon != null) 8.dp else 0.dp),
        )
    }
}

@Composable
private fun PartySearch(value: String, onChange: (String) -> Unit, placeholder: String) {
    val c = Spent.colors
    Row(
        Modifier.fillMaxWidth().height(48.dp).background(c.surface2, RoundedCornerShape(18.dp)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LucideIcon("search", size = 18.dp, tint = c.textSecondary)
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, color = c.textSecondary, fontSize = 15.sp, maxLines = 1)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = c.textPrimary, fontSize = 15.sp, fontFamily = PlusJakarta),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PartyChip(text: String, warn: Boolean) {
    val c = Spent.colors
    Box(
        Modifier.height(22.dp).clip(CircleShape).background(if (warn) c.warningSubtle else c.accentSubtle).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (warn) c.warning else c.accentHover, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}

@Composable
private fun PartyCard(party: PartyItem, currency: String, index: Int = 0, onOpen: () -> Unit) {
    val c = Spent.colors
    val isPerson = party.kind == "PERSON"
    val owed = party.owedToYou > 0
    val owe = party.youOwe > 0
    val subtitle = if (party.count > 0) "${if (party.lastIncome) "+" else "-"}${formatMoney(party.lastAmount, party.lastCurrency)}" else ""
    SurfaceCard(Modifier.fillMaxWidth().fadeUpOnAppear(index), onClick = onOpen, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            PartyAvatar(party.name, party.key, bank = party.kind == "BANK")
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(party.name, color = c.textPrimary, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (isPerson) {
                        when {
                            owed && owe -> PartyChip("Open loans", warn = true)
                            owed -> PartyChip("Lent", warn = false)
                            owe -> PartyChip("Borrowed", warn = true)
                        }
                    }
                    if (party.pinned) LucideIcon("pin", size = 12.dp, tint = c.textSecondary)
                    if (party.muted) LucideIcon("bell-off", size = 12.dp, tint = c.textSecondary)
                }
                Text(
                    subtitle,
                    color = if (party.overdue) c.expense else c.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    fontWeight = if (party.overdue) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (isPerson) {
                    if (owed) {
                        Text("Owes you", color = c.textSecondary, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(formatMoney(party.owedToYou, currency), color = c.income, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    if (owe) {
                        Column(Modifier.padding(top = if (owed) 4.dp else 0.dp), horizontalAlignment = Alignment.End) {
                            Text("You owe", color = c.textSecondary, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(formatMoney(party.youOwe, currency), color = c.expense, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                } else if (party.monthSpend > 0) {
                    Text(formatMoney(-party.monthSpend, currency), color = c.textPrimary, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text("This month", color = c.textSecondary, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private const val DISMISSED_KEY = "people-merge-dismissed"

/** People list: shown inside the Transactions tab when "People" is chosen. */
@Composable
fun PeopleListScreen(container: AppContainer, onBack: () -> Unit, onView: (String) -> Unit, onOpenParty: (String) -> Unit) {
    val c = Spent.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currency = container.userCurrency()
    var data by remember { mutableStateOf<PartiesResponse?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var merging by remember { mutableStateOf<MergeSuggestion?>(null) }
    var busy by remember { mutableStateOf(false) }
    val store = remember { context.getSharedPreferences("spent_party", android.content.Context.MODE_PRIVATE) }
    var dismissed by remember { mutableStateOf(store.getStringSet(DISMISSED_KEY, emptySet()).orEmpty().toSet()) }

    LaunchedEffect(version) {
        loadCatching { container.api.queryParties() }
            .onSuccess { data = it; error = null }
            .onFailure { if (data == null) error = it.friendlyMessage() }
    }

    val parties = data?.parties ?: emptyList()
    val q = normalizeName(query)
    val shown = if (q.isNotEmpty()) parties.filter { it.key.contains(q) } else parties
    val pinned = shown.filter { it.pinned }
    val people = shown.filter { !it.pinned && it.kind == "PERSON" }
    val banks = shown.filter { !it.pinned && it.kind == "BANK" }
    val shops = shown.filter { !it.pinned && it.kind == "MERCHANT" }
    val owedToYou = parties.sumOf { it.owedToYou }
    val youOwe = parties.sumOf { it.youOwe }
    val hasLoans = parties.any { it.openLoanCount > 0 }
    val suggestions = (data?.suggestions ?: emptyList()).filter { "${it.aKey}|${it.bKey}" !in dismissed }

    LazyColumn(
        Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "head") {
            Column(Modifier.statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                BackHeader("Transactions", onBack, Modifier.padding(top = 20.dp))
                PartyTabs("people", onView, Modifier.padding(horizontal = 20.dp))
            }
        }
        item(key = "search") { Box(Modifier.padding(horizontal = 20.dp)) { PartySearch(query, { query = it }, "Search people") } }
        if (data == null && error == null) {
            items(5, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(80.dp)) }
        } else if (data == null) {
            item(key = "err") { EmptyState("circle-alert", "Couldn't load", error.orEmpty()) }
        } else {
            if (hasLoans && q.isEmpty()) {
                item(key = "hero") {
                    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.heroBrush).padding(horizontal = 24.dp, vertical = 20.dp)) {
                        Text("Open loans only", color = c.heroTextSecondary, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
                        val net = owedToYou - youOwe
                        Text(
                            "${if (net >= 0) "+" else "-"}${formatMoney(kotlin.math.abs(net), currency)}",
                            color = c.heroText, fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp, modifier = Modifier.padding(top = 4.dp),
                        )
                        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HeroStat("Owed to you", formatMoney(owedToYou, currency, 0), Modifier.weight(1f))
                            HeroStat("You owe", formatMoney(youOwe, currency, 0), Modifier.weight(1f))
                        }
                        Text("Gifts are never counted as owed.", color = c.heroTextSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 12.dp))
                    }
                }
            }
            if (q.isEmpty()) {
                items(suggestions.size, key = { "sg${suggestions[it].aKey}|${suggestions[it].bKey}" }) { i ->
                    val s = suggestions[i]
                    Row(
                        Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.warningSubtle).pressable({ merging = s }, scaleTo = 0.985f).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LucideIcon("git-merge", size = 20.dp, tint = c.warning)
                        Text("“${s.aName}” and “${s.bName}” look alike. Same person?", color = c.warning, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("Review", color = c.warning, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            if (shown.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        "users",
                        if (q.isNotEmpty()) "No match" else "Nothing here yet",
                        if (q.isNotEmpty()) "Try another name." else "Payments that share a name are grouped into one chat, so you can see everything with a person or a shop in one place.",
                    )
                }
            } else {
                item(key = "sections") {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        listOf("Pinned" to pinned, "People" to people, "Banks" to banks, "Shops and merchants" to shops).forEach { (title, list) ->
                            if (list.isNotEmpty()) {
                                Column {
                                    PartySectionLabel(title)
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        list.forEachIndexed { i, p -> PartyCard(p, currency, i) { onOpenParty(p.key) } }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    merging?.let { m ->
        MergeSheet(
            m,
            parties,
            busy,
            onClose = { merging = null },
            onKeepSeparate = {
                val id = "${m.aKey}|${m.bKey}"
                dismissed = dismissed + id
                store.edit().putStringSet(DISMISSED_KEY, dismissed).apply()
                merging = null
            },
            onMerge = { intoKey, fromKey ->
                busy = true
                scope.launch {
                    val problem = container.repo.act("mergePartiesAction", fromKey, intoKey)
                    busy = false
                    if (problem != null) {
                        toast(context, problem)
                    } else {
                        toast(context, "Merged into one chat")
                        merging = null
                        version++
                    }
                }
            },
        )
    }
}

@Composable
private fun MergeSheet(
    s: MergeSuggestion,
    parties: List<PartyItem>,
    busy: Boolean,
    onClose: () -> Unit,
    onKeepSeparate: () -> Unit,
    onMerge: (intoKey: String, fromKey: String) -> Unit,
) {
    val c = Spent.colors
    fun countOf(k: String) = parties.firstOrNull { it.key == k }?.count ?: 0
    var keep by remember { mutableStateOf(if (countOf(s.aKey) >= countOf(s.bKey)) s.aKey else s.bKey) }
    val into = if (keep == s.aKey) s.aKey else s.bKey
    val from = if (keep == s.aKey) s.bKey else s.aKey
    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SheetTitleRow("Same person?", onClose)
            Text("Put every payment under one name. You can undo it.", color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp)
            listOf(s.aKey to s.aName, s.bKey to s.bName).forEach { (key, name) ->
                val on = keep == key
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (on) c.accentSubtle else c.surface2)
                        .border(2.dp, if (on) c.accent else Color.Transparent, RoundedCornerShape(18.dp))
                        .pressable({ keep = key }, scaleTo = 0.985f).padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PartyAvatar(name, key, size = 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Keep “$name”", color = c.textPrimary, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
                        val n = countOf(key)
                        Text("$n ${if (n == 1) "payment" else "payments"}", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                    Box(Modifier.size(22.dp).border(2.dp, if (on) c.accent else c.borderStrong, CircleShape), contentAlignment = Alignment.Center) {
                        if (on) Box(Modifier.size(10.dp).background(c.accent, CircleShape))
                    }
                }
            }
            Row(Modifier.padding(top = 4.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Keep separate", onKeepSeparate, Modifier.weight(1f), enabled = !busy)
                PrimaryButton("Merge", { onMerge(into, from) }, Modifier.weight(1f), loading = busy)
            }
        }
    }
}

// ---------------------------------------------------------------- the chat with one name

private data class KindChoice(val kind: String, val label: String, val article: String, val section: String, val icon: String)

private val KIND_CHOICES = listOf(
    KindChoice("PERSON", "A person", "a person", "people", "user"),
    KindChoice("BANK", "A bank", "a bank", "banks", "landmark"),
    KindChoice("MERCHANT", "Shop or merchant", "a shop or merchant", "shops and merchants", "store"),
)

private fun describeInterest(rate: Double?, period: String?): String? {
    if (rate == null || rate <= 0 || period == null) return null
    val n = java.math.BigDecimal(rate).setScale(3, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    return "$n% per ${if (period == "MONTH") "month" else "year"}"
}

/** "₹2,000" for a round amount, "₹14,225.50" when there are minor units. */
private fun wholeOrExact(amount: Long, currency: String): String {
    var unit = 1L
    repeat(decimalsFor(currency)) { unit *= 10 }
    return formatMoney(amount, currency, if (amount % unit == 0L) 0 else null)
}

@Composable
private fun BubbleTag(text: String, tone: String) {
    val c = Spent.colors
    val (bg, fg) = when (tone) {
        "onGreen" -> Color.White.copy(alpha = 0.2f) to c.textOnAccent
        "green" -> c.accentSubtle to c.accentHover
        "amber" -> c.warningSubtle to c.warning
        else -> c.surface3 to c.textSecondary
    }
    Box(Modifier.padding(bottom = 4.dp).clip(CircleShape).background(bg).padding(horizontal = 8.dp, vertical = 2.dp)) {
        Text(text.uppercase(), color = fg, fontSize = 10.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.3.sp)
    }
}

/** One payment as a chat bubble: money that left you on the right, money that came to you on the left. */
@Composable
private fun Bubble(m: PartyMessage, person: Boolean, bank: Boolean, firstName: String, onOpen: () -> Unit) {
    val c = Spent.colors
    val out = m.direction == "OUT"
    val loan = m.loan
    val interest = loan?.let { describeInterest(it.interestRate, it.interestPeriod) }
    val upcoming = m.status == "UPCOMING"
    val plain = m.kind == "GIVEN" || m.kind == "RECEIVED"
    val dashed = person && plain
    val green = out && !dashed

    var tag: Pair<String, String>? = null
    if (m.kind == "LOAN_GIVEN" && loan != null) tag = (if (loan.dueDate != null) "Loan, return by ${loan.dueDate.dateShort()}" else "Loan") to "onGreen"
    else if (m.kind == "LOAN_TAKEN" && loan != null) tag = (if (loan.dueDate != null) "You borrowed, repay by ${loan.dueDate.dateShort()}" else "You borrowed") to "green"
    else if (m.kind == "REPAY_IN" || m.kind == "REPAY_OUT") tag = "Repayment" to (if (out) "onGreen" else "green")
    else if (dashed) tag = (if (out) "Gift or payment" else "Received") to "gray"
    else if (!person && !out) tag = (if (bank) "Received" else "Refund") to "green"

    val who = if (out) "You gave" else "$firstName gave you"
    val lead = when (m.kind) {
        "LOAN_GIVEN" -> "You lent"
        "LOAN_TAKEN" -> "$firstName lent you"
        "REPAY_IN" -> "$firstName paid back"
        "REPAY_OUT" -> "You paid back"
        else -> if (person) who else if (out) "You paid" else if (bank) "Received" else "Refund"
    }

    val meta = mutableListOf<String>()
    if (m.splits.isNotEmpty() && m.splits.any { it.toInterest > 0 }) {
        val interestPart = m.splits.sumOf { it.toInterest }
        val principalPart = m.splits.sumOf { it.toPrincipal }
        meta.add("${formatMoney(interestPart, m.currency)} interest + ${formatMoney(principalPart, m.currency)} off the loan")
    } else if (m.splits.isNotEmpty()) {
        meta.add("All of it off the loan")
    }
    if (m.splits.any { it.settled }) meta.add("Loan settled")
    if (loan != null && (m.kind == "LOAN_GIVEN" || m.kind == "LOAN_TAKEN")) {
        meta.add(if (interest != null) "$interest${if (loan.state.interestPerDay > 0) ", adds about ${formatMoney(loan.state.interestPerDay, loan.currency)} a day" else ""}" else "No interest")
        if (loan.state.status == "SETTLED") meta.add("Settled")
        if (loan.state.status == "WAIVED") meta.add("Waived")
        if (loan.state.status == "ROLLED_OVER") meta.add("Moved to a new loan")
    }
    if (!m.note.isNullOrBlank()) meta.add(m.note)

    val textColor = if (green) c.textOnAccent else c.textPrimary
    val shape = RoundedCornerShape(
        topStart = 20.dp, topEnd = 20.dp,
        bottomEnd = if (out) 6.dp else 20.dp,
        bottomStart = if (out) 20.dp else 6.dp,
    )
    BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = if (out) Alignment.CenterEnd else Alignment.CenterStart) {
        var box = Modifier.widthIn(max = maxWidth * 0.8f).clip(shape)
        box = when {
            green -> box.background(c.accent)
            dashed && out -> box.background(c.surface2).dashedBorder(c.borderStrong, 20.dp)
            else -> box.background(c.surface).border(1.dp, c.divider, shape)
        }
        Column(box.pressable(onOpen, scaleTo = 0.98f).padding(horizontal = 14.dp, vertical = 10.dp)) {
            tag?.let { BubbleTag(it.first, it.second) }
            if (upcoming) {
                Row(Modifier.padding(start = 4.dp, bottom = 4.dp).alpha(0.8f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    LucideIcon("clock", size = 11.dp, tint = textColor)
                    Text("Upcoming", color = textColor, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            val plus = !out && (m.kind == "REPAY_IN" || m.kind == "RECEIVED")
            val amountColor = when {
                out -> textColor
                m.kind != "REPAY_IN" && m.kind != "RECEIVED" -> c.expense
                else -> c.income
            }
            Text("${if (plus) "+" else ""}${wholeOrExact(m.amount, m.currency)}", color = amountColor, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp)
            Text("$lead · ${m.accountName}", color = textColor, fontSize = 14.sp, lineHeight = 20.sp)
            meta.forEach { line ->
                Text(line, color = textColor.copy(alpha = 0.8f), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
private fun MenuItem(icon: String, label: String, busy: Boolean, onClick: () -> Unit, danger: Boolean = false) {
    val c = Spent.colors
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().alpha(if (busy) 0.6f else 1f).pressable(onClick, enabled = !busy, scaleTo = 0.99f).padding(horizontal = 4.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (danger) c.expenseSubtle else c.surface2), contentAlignment = Alignment.Center) {
                LucideIcon(icon, size = 20.dp, tint = if (danger) c.expense else c.textPrimary)
            }
            Text(label, color = if (danger) c.expense else c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
    }
}

private fun shareText(context: android.content.Context, text: String) {
    runCatching {
        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, text)
        }
        context.startActivity(android.content.Intent.createChooser(send, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure { toast(context, "Could not share from this device") }
}

/** The chat with one name: every payment as a bubble, the summary card, reminders and the chat options. */
@Composable
fun PartyChatScreen(
    container: AppContainer,
    partyKey: String,
    onBack: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    onOpenLoans: () -> Unit,
    /** Opens the new-transaction form with this name filled in: (name, type EXPENSE or INCOME). */
    onAddForParty: (String, String) -> Unit,
    /** Changes after a transaction is saved elsewhere, so the chat reloads. */
    refreshKey: Int = 0,
) {
    val c = Spent.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var thread by remember { mutableStateOf<PartyThread?>(null) }
    var others by remember { mutableStateOf<List<PartyItem>>(emptyList()) }
    var missing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    var mergeOpen by remember { mutableStateOf(false) }
    var mergeInto by remember { mutableStateOf<String?>(null) }
    var confirmSquare by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var openLoan by remember { mutableStateOf<LoanSummary?>(null) }
    LaunchedEffect(Unit) { runCatching { container.repo.loans.start() } }
    val listState = rememberLazyListState()

    LaunchedEffect(version, refreshKey) {
        loadCatching { container.api.queryPartyThread(normalizeName(partyKey)) }
            .onSuccess { thread = it; missing = it == null; error = null }
            .onFailure { if (thread == null) error = it.friendlyMessage() }
        loadCatching { container.api.queryParties() }.onSuccess { r -> others = r.parties }
    }

    fun run(task: suspend () -> String?, success: String?, then: () -> Unit = {}) {
        busy = true
        scope.launch {
            val problem = task()
            busy = false
            if (problem != null) {
                toast(context, problem)
            } else {
                if (success != null) toast(context, success)
                version++
                then()
            }
        }
    }

    val t = thread
    val messageCount = t?.messages?.size ?: 0
    // Newest at the bottom, like a chat: land there.
    LaunchedEffect(messageCount, t != null) {
        if (messageCount > 0) {
            androidx.compose.runtime.withFrameNanos { }
            val last = listState.layoutInfo.totalItemsCount - 1
            if (last > 0) listState.scrollToItem(last)
        }
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        if (t == null) {
            Column(Modifier.statusBarsPadding().padding(top = 20.dp)) {
                BackHeader(if (missing) "Chat not found" else "", onBack)
                if (missing) EmptyState("message-circle", "Chat not found", "There is nothing under this name.")
                else if (error != null) EmptyState("circle-alert", "Couldn't load", error.orEmpty())
                else Column(Modifier.padding(horizontal = 20.dp).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Skeleton(Modifier.fillMaxWidth().height(100.dp))
                    Skeleton(Modifier.fillMaxWidth().height(60.dp))
                }
            }
            return@Box
        }

        val person = t.kind == "PERSON"
        val firstName = t.name.split(Regex("\\s+")).firstOrNull()?.ifEmpty { t.name } ?: t.name
        val currency = t.currency
        val s = t.summary
        val hasOpen = s.openLoanCount > 0
        val days = remember(t.messages) { t.messages.groupBy { it.date.toLocalDate() }.toList() }
        val loansCount = t.messages.count { it.kind == "LOAN_GIVEN" || it.kind == "LOAN_TAKEN" }
        val since = s.since?.let { "since ${it.dateShort()}" }
        val subtitle = if (person) listOfNotNull(
            if (loansCount > 0) "$loansCount ${if (loansCount == 1) "loan" else "loans"}" else null,
            since,
        ).joinToString(" · ")
        else "${s.count} ${if (s.count == 1) "payment" else "payments"}${if (s.since != null) " · $since" else ""}"
        val today = LocalDate.now()

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 140.dp),
        ) {
            item(key = "head") {
                Column(Modifier.statusBarsPadding().padding(top = 20.dp)) {
                    BackHeader(t.name, onBack) { SquareIconButton("ellipsis", "Chat options", { menuOpen = true }) }
                    Text(
                        subtitle.ifEmpty { "No payments yet" },
                        color = c.textSecondary, fontSize = 13.sp, lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 76.dp, end = 20.dp, top = 0.dp, bottom = 12.dp),
                    )
                }
            }
            if (hasOpen && (s.owedToYou > 0 || s.youOwe > 0)) {
                item(key = "summary") {
                    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.heroBrush).padding(horizontal = 20.dp, vertical = 16.dp)) {
                        val both = s.owedToYou > 0 && s.youOwe > 0
                        Text(
                            if (both) "Net with $firstName" else if (s.owedToYou > 0) "$firstName owes you (loans only)" else "You owe $firstName (loans only)",
                            color = c.heroTextSecondary, fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            if (both) "${if (s.owedToYou - s.youOwe >= 0) "+" else "-"}${formatMoney(kotlin.math.abs(s.owedToYou - s.youOwe), currency)}"
                            else formatMoney(if (s.owedToYou > 0) s.owedToYou else s.youOwe, currency),
                            color = c.heroText, fontSize = 28.sp, lineHeight = 35.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, modifier = Modifier.padding(top = 2.dp),
                        )
                        val rate = describeInterest(s.interestRate, s.interestPeriod)
                        val chips = buildList {
                            if (s.interestOutstanding > 0) add("${formatMoney(s.principalOutstanding, currency)} + ${formatMoney(s.interestOutstanding, currency)} interest")
                            if (s.interestRate != null && s.interestRate > 0) {
                                if (rate != null) add(rate)
                            } else if (s.interestOutstanding == 0L) {
                                add("No interest")
                            }
                        }
                        if (chips.isNotEmpty()) {
                            ChipFlow(Modifier.padding(top = 10.dp)) {
                                chips.forEach { text ->
                                    Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.2f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                                        Text(text, color = c.heroText, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (!person && t.kindAsked) {
                item(key = "asked") {
                    Column(
                        Modifier.padding(horizontal = 20.dp).padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.accentSubtle)
                            .border(1.dp, c.accentBorder, RoundedCornerShape(22.dp)).padding(16.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface), contentAlignment = Alignment.Center) { LucideIcon("landmark", size = 20.dp, tint = c.accentHover) }
                            Column(Modifier.weight(1f)) {
                                Text("What is ${t.name}?", color = c.textPrimary, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold)
                                Text("It decides where this chat is listed. You can change it later from the menu.", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            KIND_CHOICES.forEach { k ->
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(CircleShape).background(c.surface).pressable(
                                        { run({ container.repo.act("setPartyPrefsAction", t.key, mapOf("kind" to k.kind)) }, "Listed under ${k.section}") },
                                        scaleTo = 0.98f,
                                    ).padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) { Text(k.label, color = c.textPrimary, fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }
            if (person) {
                items(t.reminders.size, key = { "rem${t.reminders[it].loanId}" }) { i ->
                    val r = t.reminders[i]
                    val due = r.dueDate.toLocalDate()
                    val daysTo = ChronoUnit.DAYS.between(today, due).toInt()
                    val suffix = if (t.muted) "Reminders muted." else "Reminder the day before."
                    val text = if (r.overdue) {
                        "${if (r.direction == "LENT") "Was due back" else "Was due to repay"} ${r.dueDate.dateShort()}. ${r.daysLate} ${if (r.daysLate == 1) "day" else "days"} late. $suffix"
                    } else {
                        "${if (r.direction == "LENT") "Due back" else "Repay by"} ${r.dueDate.dateShort()}, ${if (daysTo == 0) "today" else if (daysTo == 1) "tomorrow" else "in $daysTo days"}. $suffix"
                    }
                    Row(
                        Modifier.padding(horizontal = 20.dp).padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(if (r.overdue) c.expenseSubtle else c.warningSubtle).padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        LucideIcon(if (t.muted) "bell-off" else "bell", size = 18.dp, tint = if (r.overdue) c.expense else c.warning)
                        Text(text, color = if (r.overdue) c.expense else c.warning, fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (days.isEmpty()) {
                item(key = "none") {
                    Text("No payments yet.", color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp))
                }
            }
            days.forEach { (day, list) ->
                item(key = "d$day") {
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            day.format(java.time.format.DateTimeFormatter.ofPattern("MMM d", java.util.Locale.ENGLISH)).uppercase(),
                            color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        )
                        list.forEach { m ->
                            Bubble(m, person, t.kind == "BANK", firstName) {
                                // Loans and payments made outside Spent have no transaction: open the loan itself.
                                if (m.id.startsWith("loan:") || m.id.startsWith("manual:")) {
                                    val l = m.loan
                                    if (l != null) openLoan = l else onOpenLoans()
                                } else onOpenTransaction(m.id)
                            }
                        }
                    }
                }
            }
            if (person && !t.muted) {
                val upcoming = t.reminders.filter { !it.overdue }
                if (upcoming.isNotEmpty()) {
                    item(key = "notes") {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            upcoming.forEach { r ->
                                Text(
                                    "Reminder set for ${r.remindOn.dateShort()}: " + if (r.direction == "LENT") "${t.name}'s ${formatMoney(r.outstanding, r.currency)} is due back ${r.dueDate.dateShort()}"
                                    else "repay ${t.name} ${formatMoney(r.outstanding, r.currency)} by ${r.dueDate.dateShort()}",
                                    color = c.warning, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                                    modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(c.warningSubtle).padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Composer
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(c.bg)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
            Row(Modifier.navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (person) {
                    PartyPillButton("I gave", "minus", false, { onAddForParty(t.name, "EXPENSE") }, Modifier.weight(1f))
                    PartyPillButton("$firstName gave", "plus", true, { onAddForParty(t.name, "INCOME") }, Modifier.weight(1f))
                } else {
                    PartyPillButton(if (t.kind == "BANK") "Money in" else "Refund", "plus", false, { onAddForParty(t.name, "INCOME") }, Modifier.weight(1f))
                    PartyPillButton("I paid", "minus", true, { onAddForParty(t.name, "EXPENSE") }, Modifier.weight(1f))
                }
            }
        }

        openLoan?.let { l ->
            // Always show the freshest copy of the loan once the chat reloads after a payment.
            val live = t.messages.firstNotNullOfOrNull { m -> m.loan?.takeIf { it.id == l.id } } ?: l
            LoanSheet(
                container, live, container.userCurrency(), container.repo.loans.state.value.data?.rates ?: emptyMap(),
                onClose = { openLoan = null; version++ },
                onOpenTransaction = { openLoan = null; onOpenTransaction(it) },
            )
        }

        if (menuOpen) {
            val summaryText = listOfNotNull(
                "${t.name} on Spent.",
                if (s.owedToYou > 0) "${t.name} owes me ${formatMoney(s.owedToYou, currency)}${if (s.interestOutstanding > 0) " (${formatMoney(s.principalOutstanding, currency)} + ${formatMoney(s.interestOutstanding, currency)} interest)" else ""}." else null,
                if (s.youOwe > 0) "I owe ${t.name} ${formatMoney(s.youOwe, currency)}." else null,
                s.nextDue?.let { "Due ${it.dateLong()}." },
            ).joinToString(" ")
            val reminderText = "Hi $firstName, a gentle reminder about the ${formatMoney(s.owedToYou, currency)} you owe me${s.nextDue?.let { ", due ${it.dateShort()}" } ?: ""}. Thank you!"
            SpentSheet(onDismiss = { menuOpen = false }) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 8.dp)) {
                    SheetTitleRow(t.name, { menuOpen = false })
                    if (s.owedToYou > 0) MenuItem("message-circle", "Send a gentle reminder", busy, { menuOpen = false; shareText(context, reminderText) })
                    MenuItem("share-2", "Share a summary", busy, { menuOpen = false; shareText(context, summaryText) })
                    if (hasOpen) MenuItem(if (t.muted) "bell" else "bell-off", if (t.muted) "Turn reminders back on" else "Mute reminders for $firstName", busy, {
                        run({ container.repo.act("setPartyPrefsAction", t.key, mapOf("muted" to !t.muted)) }, if (t.muted) "Reminders are on again" else "Reminders muted") { menuOpen = false }
                    })
                    if (hasOpen) MenuItem("check-check", "Mark all square (waive the rest)", busy, { menuOpen = false; confirmSquare = true })
                    MenuItem("git-merge", "Merge with another name", busy, { menuOpen = false; mergeOpen = true })
                    t.mergedNames.forEach { n ->
                        MenuItem("undo-2", "Separate out \"${n.name}\"", busy, {
                            run({ container.repo.act("unmergePartyAction", n.key) }, "\"${n.name}\" is its own chat again") { menuOpen = false }
                        })
                    }
                    MenuItem(if (t.pinned) "pin-off" else "pin", if (t.pinned) "Unpin this chat" else "Pin this chat", busy, {
                        run({ container.repo.act("setPartyPrefsAction", t.key, mapOf("pinned" to !t.pinned)) }, null) { menuOpen = false }
                    })
                    KIND_CHOICES.filter { it.kind != t.kind }.forEach { k ->
                        MenuItem(k.icon, "Treat as ${k.article}", busy, {
                            run({ container.repo.act("setPartyPrefsAction", t.key, mapOf("kind" to k.kind)) }, "Now listed under ${k.section}") { menuOpen = false }
                        })
                    }
                }
            }
        }

        if (mergeOpen) {
            SpentSheet(onDismiss = { mergeOpen = false }) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SheetTitleRow("Merge with another name", { mergeOpen = false })
                    Text(
                        "Choose the name that is really the same ${if (person) "person" else "shop"}. Its payments move into this chat. Nothing is renamed, and you can separate it again.",
                        color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp,
                    )
                    val options = others.filter { it.key != t.key && it.count > 0 }.map { it.key to it.name }
                    SelectField(null, options.firstOrNull { it.first == mergeInto }?.second, options, { mergeInto = it }, placeholder = "Choose a name")
                    PrimaryButton("Merge into ${t.name}", {
                        val from = mergeInto ?: return@PrimaryButton
                        run({ container.repo.act("mergePartiesAction", from, t.key) }, "Merged into one chat") { mergeOpen = false; mergeInto = null }
                    }, enabled = mergeInto != null && !busy, loading = busy)
                }
            }
        }

        if (confirmSquare) {
            ConfirmDialog(
                title = "Mark all square with $firstName?",
                description = "This waives what is still owed (${formatMoney(s.owedToYou + s.youOwe, currency)}) and closes the open ${if (s.openLoanCount == 1) "loan" else "loans"}. The history stays, and you can reopen a loan from the Loans page.",
                confirmLabel = "Mark all square",
                busy = busy,
                onConfirm = { run({ container.repo.act("markAllSquareAction", t.key) }, "All square") { confirmSquare = false } },
                onDismiss = { confirmSquare = false },
            )
        }
    }
}
