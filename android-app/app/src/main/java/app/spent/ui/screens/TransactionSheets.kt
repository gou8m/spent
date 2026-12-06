package app.spent.ui.screens

import app.spent.ui.components.spoken
import app.spent.ui.components.readyToOpen
import app.spent.data.canBeRestored
import kotlinx.serialization.json.put
import kotlinx.serialization.json.buildJsonObject
import androidx.compose.ui.draw.alpha
import app.spent.data.ownAccountNamed
import app.spent.data.guessCategoryId
import app.spent.ui.components.closeSheet
import androidx.compose.animation.animateContentSize
import app.spent.ui.components.card
import app.spent.ui.components.RetryNote
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.core.ApiException
import app.spent.core.jsonOf
import app.spent.data.Account
import app.spent.data.Category
import app.spent.data.LoanPaymentInput
import app.spent.data.LoanSummary
import app.spent.data.LoanTerms
import app.spent.data.SaveResult
import app.spent.data.SplitExpenseRef
import app.spent.data.Transaction
import app.spent.data.currencySymbol
import app.spent.data.dateLong
import app.spent.data.decimalsFor
import app.spent.data.fmtShort
import app.spent.data.formatMoney
import app.spent.data.toIsoStart
import app.spent.data.toLocalDate
import app.spent.data.toMinor
import app.spent.ui.Haptics
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.DateField
import app.spent.ui.components.HeroAmountField
import app.spent.ui.components.IconChip
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.Segmented
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.SelectChip
import app.spent.ui.components.SelectField
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.SpentSwitch
import app.spent.ui.components.displayAmount
import app.spent.ui.components.pressable
import app.spent.ui.components.sanitizeAmount
import app.spent.ui.theme.Spent
import app.spent.ui.theme.swatchFor
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

private val TYPES = listOf("EXPENSE" to "Expense", "INCOME" to "Income", "TRANSFER" to "Transfer")

// Category names the website treats specially (src/lib/constants.ts).
private const val TRANSFER_CATEGORY = "Transfer"
private const val LOAN_INCOME_CATEGORY = "Loan / Borrowed Money"
private const val LOAN_REPAY_EXPENSE_CATEGORY = "Loan Repayment"
private const val LOAN_REPAY_INCOME_CATEGORY = "Loan Repayment Received"

/** Opened from a person's or shop's chat: the name is filled in, and for a person the sheet asks the right question. */
data class PartyHint(val name: String, val person: Boolean)

private val CARD = RoundedCornerShape(22.dp)

// ---- small pure helpers (ported from the website's lib)

/** "  Ramesh K. " and "ramesh k" are the same party (src/lib/party.ts). */
private fun normalizeName(raw: String): String {
    val folded = java.text.Normalizer.normalize(raw.lowercase(), java.text.Normalizer.Form.NFKD).replace(Regex("\\p{M}"), "")
    return folded.replace(Regex("[^\\p{L}\\p{N}\\s]"), " ").replace(Regex("\\s+"), " ").trim()
}

private val SALARY_RE = Regex("\\b(salary|payroll|wages?|stipend|pay ?cheque|pay ?check)\\b", RegexOption.IGNORE_CASE)
private val RENT_RE = Regex("\\b(rent|maintenance|emi|insurance|premium|subscription|bill)\\b", RegexOption.IGNORE_CASE)
private fun looksLikeSalary(title: String) = SALARY_RE.containsMatchIn(title)
private fun looksLikeRent(title: String) = RENT_RE.containsMatchIn(title)

/** An amount as plain typed text ("1250.5"), from minor units. */
private fun plainAmountText(minor: Long, currency: String): String =
    java.math.BigDecimal.valueOf(minor).movePointLeft(decimalsFor(currency)).stripTrailingZeros().toPlainString()

private fun ordinal(day: Int): String {
    val suffix = if (day in 11..13) "th" else when (day % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
    return "$day$suffix"
}

private fun describeInterest(rate: Double?, period: String?): String? {
    if (rate == null || rate <= 0 || period == null) return null
    val text = java.math.BigDecimal(rate).setScale(3, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    return "$text% per ${if (period == "MONTH") "month" else "year"}"
}

internal class LoanCalc(val outstanding: Long, val interestOutstanding: Long)

/** What a loan owed on [asOf], given the payments made up to then (src/lib/loan-math.ts computeLoan). */
internal fun computeLoan(terms: LoanTerms, payments: List<LoanPaymentInput>, asOf: LocalDate): LoanCalc {
    val rate = if ((terms.interestRate ?: 0.0) > 0 && terms.interestPeriod != null) terms.interestRate ?: 0.0 else 0.0
    val perDays = if ((terms.interestPeriod ?: "YEAR") == "MONTH") 30.0 else 365.0
    val cutoff = listOfNotNull(terms.interestStoppedAt, terms.closedAt).map { it.toLocalDate() }.minOrNull()
    var principal = terms.principal
    var accrued = 0L
    var paid = 0L
    var cursor = terms.startDate.toLocalDate()
    fun accrueTo(date: LocalDate) {
        val to = if (cutoff != null && date.isAfter(cutoff)) cutoff else date
        if (to.isAfter(cursor)) {
            val days = ChronoUnit.DAYS.between(cursor, to)
            if (principal > 0 && rate > 0 && days > 0) accrued += Math.round(principal * rate / 100.0 * (days / perDays))
            cursor = to
        }
    }
    payments.sortedBy { it.date }.forEach { p ->
        accrueTo(p.date.toLocalDate())
        val due = max(0L, accrued - paid)
        val toInterest = min(p.amount, due)
        val toPrincipal = min(p.amount - toInterest, principal)
        paid += toInterest
        principal -= toPrincipal
    }
    accrueTo(asOf)
    if (terms.closedKind != null) return LoanCalc(0, 0)
    val interestOutstanding = max(0L, accrued - paid)
    return LoanCalc(principal + interestOutstanding, interestOutstanding)
}

private class BudgetImpactUi(val id: String, val name: String, val limit: Long, val spentAfter: Long, val percentAfter: Double, val overBy: Long)

private fun JsonElement?.asLong(): Long = (this as? JsonPrimitive)?.content?.toDoubleOrNull()?.toLong() ?: 0L

// ---- add-parts.tsx: PromptCard, DetailChip, DetailCard

@Composable
private fun CardHead(icon: String, title: String, hint: String?, iconTint: Color, alignTop: Boolean, trailing: (@Composable () -> Unit)? = null) {
    val c = Spent.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = if (alignTop) Alignment.Top else Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 20.dp, tint = iconTint) }
        Column(Modifier.weight(1f)) {
            Text(title, color = c.textPrimary, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold)
            if (hint != null) Text(hint, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
        }
        trailing?.invoke()
    }
}

/** A question with two answers, side by side and the same size. */
@Composable
private fun PromptCard(icon: String, title: String, hint: String, primaryLabel: String, secondaryLabel: String, onPrimary: () -> Unit, onSecondary: () -> Unit, error: String? = null, green: Boolean = false) {
    val c = Spent.colors
    val bg = if (error != null) c.expenseSubtle else if (green) c.accentSubtle else c.warningSubtle
    val line = if (error != null) c.expense else if (green) c.accentBorder else c.warning.copy(alpha = 0.3f)
    Column(Modifier.fillMaxWidth().clip(CARD).background(bg).border(1.dp, line, CARD).padding(16.dp)) {
        CardHead(icon, title, hint, if (green) c.accentHover else c.warning, alignTop = true)
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f).height(44.dp).clip(CircleShape).background(c.accent).pressable(onPrimary).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                Text(primaryLabel, color = c.textOnAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.weight(1f).height(44.dp).clip(CircleShape).background(c.surface3).pressable(onSecondary).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                Text(secondaryLabel, color = c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (error != null) Text(error, color = c.expense, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
    }
}

/** A detail that has been switched on: a small card with its own fields and a way to remove it. */
@Composable
internal fun DetailCard(icon: String, title: String, hint: String? = null, onRemove: (() -> Unit)? = null, green: Boolean = false, content: (@Composable ColumnScope.() -> Unit)? = null) {
    val c = Spent.colors
    val remove: (@Composable () -> Unit)? = if (onRemove != null) {
        {
            Box(Modifier.spoken("Remove").size(36.dp).clip(CircleShape).background(c.surface3).pressable(onRemove, scaleTo = 0.9f), contentAlignment = Alignment.Center) { LucideIcon("x", size = 16.dp, tint = c.textSecondary, strokeWidth = 2.25f) }
        }
    } else null
    Column(Modifier.fillMaxWidth().card(CARD, if (green) c.accentSubtle else c.surface2).padding(16.dp)) {
        CardHead(icon, title, hint, c.accentHover, alignTop = false, trailing = remove)
        if (content != null) Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }
}

/** A one-question card with several answers stacked underneath (components/recurring/choice-card.tsx). */
@Composable
private fun ChoiceCard(icon: String, title: String, hint: String?, options: List<Triple<String, String, String?>>, value: String?, onPick: (String) -> Unit) {
    val c = Spent.colors
    Column(Modifier.fillMaxWidth().clip(CARD).background(c.accentSubtle).border(1.dp, c.accentBorder, CARD).padding(16.dp)) {
        CardHead(icon, title, hint, c.accentHover, alignTop = true)
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { (v, label, note) ->
                val on = v == value
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(CircleShape).background(if (on) c.accent else c.surface3).pressable({ onPick(v) }, scaleTo = 0.98f).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(label, color = if (on) c.textOnAccent else c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    if (note != null) Text(note, color = if (on) c.textOnAccent.copy(alpha = 0.85f) else c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** A block that folds open and closed. It carries its own top gap so a closed block leaves no gap behind. */
@Composable
internal fun Reveal(show: Boolean, gap: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    AnimatedVisibility(show, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        Column(Modifier.fillMaxWidth().padding(top = if (gap) 16.dp else 8.dp)) { content() }
    }
}

@Composable
private fun Banner(text: String, bg: Color, fg: Color, icon: Boolean = true) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (icon) LucideIcon("triangle-alert", Modifier.padding(top = 2.dp), size = 18.dp, tint = fg)
        Text(text, color = fg, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FieldError(text: String?) {
    if (!text.isNullOrEmpty()) Text(text, color = Spent.colors.expense, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
}

@Composable
private fun QuickChip(label: String, selected: Boolean, dashed: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Spent.colors
    val shape = CircleShape
    Box(
        modifier.height(40.dp).card(shape, if (selected) c.accentSubtle else if (dashed) Color.Transparent else c.surface2)
            .then(if (selected) Modifier.border(2.dp, c.accent, shape) else if (dashed) Modifier.dashedBorder(c.borderStrong, 20.dp) else Modifier)
            .pressable(onClick, scaleTo = 0.95f).padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = if (selected) c.accentHover else c.textPrimary, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

@Composable
internal fun DetailChip(icon: String, label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Spent.colors
    Row(
        modifier.height(48.dp).card(CircleShape, if (active) c.accentSubtle else c.surface2)
            .then(if (active) Modifier.border(2.dp, c.accent, CircleShape) else Modifier)
            .pressable(onClick, scaleTo = 0.97f).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        LucideIcon(icon, size = 16.dp, tint = if (active) c.accentHover else c.textPrimary, strokeWidth = 2.25f)
        Text(label, color = if (active) c.accentHover else c.textPrimary, fontSize = 12.5.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
    }
}

/** Equal-width chips: all in one row up to four, otherwise three to a row. */
@Composable
private fun ChipRows(chips: List<@Composable (Modifier) -> Unit>) {
    if (chips.isEmpty()) return
    val perRow = if (chips.size <= 4) chips.size else 3
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        chips.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { chip -> chip(Modifier.weight(1f)) }
                repeat(perRow - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

// ---- account and category pickers

/** The website's AccountPicker: icon, name and balance; investment accounts ask for a confirmation. */
@Composable
private fun AccountSelect(
    label: String?,
    accounts: List<Account>,
    value: String?,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    exclude: String? = null,
    forExpense: Boolean = false,
    placeholder: String = "Select",
    error: Boolean = false,
    fallback: Account? = null,
) {
    val c = Spent.colors
    var open by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Account?>(null) }
    val selected = accounts.firstOrNull { it.id == value } ?: fallback?.takeIf { it.id == value }
    val options = accounts.filter { it.id != exclude && !(forExpense && it.type == "SAVINGS" && !it.allowExpense && it.id != value) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label != null) SectionLabel(label)
        Box {
            Row(
                Modifier.fillMaxWidth().height(52.dp).card(RoundedCornerShape(18.dp)).border(2.dp, if (error) c.expense else c.border, RoundedCornerShape(18.dp)).pressable({ open = true }, scaleTo = 0.985f).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (selected != null) {
                    IconChip(selected.icon, selected.color, size = 32.dp)
                    Column(Modifier.weight(1f)) {
                        Text(selected.name, color = c.textPrimary, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatMoney(selected.balance ?: selected.startingBalance, selected.currency), color = c.textMuted, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Text(placeholder, color = c.textSecondary, fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f).padding(start = 6.dp))
                }
                LucideIcon("chevron-down", size = 16.dp, tint = c.textSecondary)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = c.surface) {
                options.forEach { a ->
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                IconChip(a.icon, a.color, size = 32.dp)
                                Column {
                                    Text(a.name, color = c.textPrimary, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold)
                                    Text(formatMoney(a.balance ?: a.startingBalance, a.currency), color = c.textMuted, fontSize = 12.sp, lineHeight = 14.sp)
                                }
                            }
                        },
                        onClick = {
                            open = false
                            if (a.type == "INVESTMENT") pending = a else onChange(a.id)
                        },
                    )
                }
            }
        }
    }
    pending?.let { a ->
        ConfirmDialog(
            title = "Use this account?",
            description = "\"${a.name}\" is an investment account. Recording this transaction against it will affect its tracked balance.",
            confirmLabel = "Use it",
            onConfirm = { onChange(a.id); pending = null },
            onDismiss = { pending = null },
        )
    }
}

/** The "More" list: every category as a tile, most used first, with search. */
@Composable
private fun CategorySheet(categories: List<Category>, value: String?, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val c = Spent.colors
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val filtered = if (q.isEmpty()) categories else categories.filter { it.name.lowercase().contains(q) }
    val mostUsed = if (q.isEmpty()) categories.filter { it.usageCount > 0 }.take(4) else emptyList()
    val rest = filtered.filter { cat -> mostUsed.none { it.id == cat.id } }
    @Composable
    fun Grid(items: List<Category>) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.chunked(3).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    rowItems.forEach { cat ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).pressable({ closeSheet { onPick(cat.id) } }, scaleTo = 0.95f).padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.border(2.dp, if (value == cat.id) c.accent else Color.Transparent, RoundedCornerShape(18.dp))) { IconChip(cat.icon, cat.color, size = 44.dp) }
                            Text(cat.name, color = c.textSecondary, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        }
                    }
                    repeat(3 - rowItems.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
    }
    SpentSheet(onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().animateContentSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Category", color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp)
            if (categories.isEmpty()) {
                Text("No categories yet. Add one in Categories.", color = c.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(vertical = 16.dp))
            } else {
                PillField(null, query, { query = it }, placeholder = "Search categories")
                if (mostUsed.isNotEmpty()) {
                    SectionLabel("Most used")
                    Grid(mostUsed)
                    SectionLabel("Other categories")
                }
                if (filtered.isEmpty()) Text("No matching categories.", color = c.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(vertical = 16.dp)) else Grid(rest)
            }
        }
    }
}

// ---- loan fields (loan-fields.tsx)

/** "Charging interest?" for money you lend, "Paying interest?" for money you borrow. */
@Composable
internal fun LoanInterestFields(
    borrowed: Boolean,
    enabled: Boolean,
    onEnabled: (Boolean) -> Unit,
    rate: String,
    onRate: (String) -> Unit,
    period: String,
    onPeriod: (String) -> Unit,
    amountMinor: Long,
    currency: String,
    error: String?,
) {
    val c = Spent.colors
    val rateNum = rate.toDoubleOrNull() ?: 0.0
    val perPeriod = if (enabled && rateNum > 0 && amountMinor > 0) Math.round(amountMinor * rateNum / 100.0) else 0L
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(if (borrowed) "Paying interest?" else "Charging interest?", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Worked out for you, day by day, until it is paid", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
            }
            SpentSwitch(enabled, onEnabled)
        }
        Reveal(enabled, gap = false) {
            Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                    PillField("Rate (%)", rate, { onRate(it.filter { ch -> ch.isDigit() || ch == '.' }) }, Modifier.weight(1f), placeholder = "e.g. 2", keyboardType = KeyboardType.Decimal)
                    Column(Modifier.weight(1.4f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Per")
                        Segmented(listOf("MONTH" to "Month", "YEAR" to "Year"), period, onPeriod)
                    }
                }
                FieldError(error)
                Text(
                    (if (perPeriod > 0) "About ${formatMoney(perPeriod, currency)} per ${if (period == "MONTH") "month" else "year"} on ${formatMoney(amountMinor, currency)}. " else "") +
                        "Simple interest on what is still unpaid; payments go to interest first, then the amount.",
                    color = c.textSecondary, fontSize = 12.sp, lineHeight = 18.sp,
                )
            }
        }
    }
}

private class RepayRow(val loan: LoanSummary, val calc: LoanCalc)

/** Pick the loans a payment settles (one or several), see how it splits, and decide what happens to a balance left over. */
@Composable
private fun LoanRepaymentFields(
    direction: String,
    loans: List<LoanSummary>,
    selectedIds: List<String>,
    onSelected: (List<String>) -> Unit,
    amountMinor: Long,
    payDate: LocalDate,
    currency: String,
    excludeTx: String?,
    settlement: String,
    onSettlement: (String) -> Unit,
    onFill: (Long) -> Unit,
    error: String?,
) {
    val c = Spent.colors
    val rows = loans
        .filter { it.direction == direction && it.currency == currency && it.state.status != "WAIVED" && it.state.status != "ROLLED_OVER" }
        .map { l -> RepayRow(l, computeLoan(l.terms, l.payments.filter { it.transactionId != excludeTx && !it.date.toLocalDate().isAfter(payDate) }, payDate)) }
        .filter { it.calc.outstanding > 0 || it.loan.id in selectedIds }
        .sortedBy { it.loan.startDate }
    if (rows.isEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionLabel("Which loans is this repaying?")
            Text("You don't have any open ${if (direction == "BORROWED") "borrowed" else "lent"} loans right now.", color = c.textSecondary, fontSize = 14.sp)
        }
        return
    }
    val selectedRows = rows.filter { it.loan.id in selectedIds }
    // Oldest loan first: each takes what it owes until the money runs out.
    var remaining = amountMinor
    val allocations = mutableListOf<Triple<RepayRow, Long, Boolean>>()
    for (r in selectedRows) {
        if (remaining <= 0) break
        val take = min(remaining, r.calc.outstanding)
        if (take <= 0) continue
        allocations.add(Triple(r, take, take == r.calc.outstanding))
        remaining -= take
    }
    val leftover = remaining
    val partial = allocations.firstOrNull { !it.third }
    val residual = if (partial != null) partial.first.calc.outstanding - partial.second else 0L
    val totalOwed = selectedRows.sumOf { it.calc.outstanding }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            SectionLabel("Which loans is this repaying?")
            if (rows.size > 1) {
                val all = selectedIds.size == rows.size
                Text(if (all) "Clear" else "Select all", color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.pressable({ onSelected(if (all) emptyList() else rows.map { it.loan.id }) }, scaleTo = 0.95f))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                val loan = row.loan
                val on = loan.id in selectedIds
                val interest = describeInterest(loan.interestRate, loan.interestPeriod)
                Row(
                    Modifier.fillMaxWidth().card(RoundedCornerShape(18.dp), if (on) c.accentSubtle else c.surface2).then(if (on) Modifier.border(2.dp, c.accent, RoundedCornerShape(18.dp)) else Modifier)
                        .pressable({ onSelected(if (on) selectedIds - loan.id else selectedIds + loan.id) }, scaleTo = 0.985f).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(loan.title, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${formatMoney(row.calc.outstanding, loan.currency)} owed" +
                                (if (row.calc.interestOutstanding > 0) " (incl. ${formatMoney(row.calc.interestOutstanding, loan.currency)} interest)" else "") +
                                " · ${loan.startDate.toLocalDate().fmtShort()}" + (if (interest != null) " · $interest" else ""),
                            color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp,
                        )
                    }
                    Box(Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(if (on) c.accent else Color.Transparent).border(2.dp, if (on) c.accent else c.borderStrong, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                        if (on) LucideIcon("check", size = 14.dp, tint = c.textOnAccent, strokeWidth = 3f)
                    }
                }
            }
        }
        FieldError(error)

        if (selectedRows.isNotEmpty()) {
            Column(Modifier.fillMaxWidth().card(RoundedCornerShape(18.dp)).padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Owed on the selected", color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(formatMoney(totalOwed, currency), color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                if (amountMinor != totalOwed) {
                    Text("Pay all of it (${formatMoney(totalOwed, currency)})", color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp).pressable({ onFill(totalOwed) }, scaleTo = 0.97f))
                }
                if (amountMinor > 0) {
                    Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(1.dp).background(c.divider))
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        allocations.forEach { (row, amt, clears) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(row.loan.title, color = c.textPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text(formatMoney(amt, currency), color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(if (clears) "settled" else "${formatMoney(row.calc.outstanding - amt, currency)} left", color = if (clears) c.accent else c.warning, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (leftover > 0) Text("${formatMoney(leftover, currency)} is more than is owed on the selected loans.", color = c.expense, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (partial != null && residual > 0) {
            Column(Modifier.fillMaxWidth().card(RoundedCornerShape(18.dp)).padding(16.dp)) {
                Text("What about the remaining ${formatMoney(residual, currency)}?", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                val hasRate = (partial.first.loan.interestRate ?: 0.0) > 0
                val options = listOf(
                    Triple("KEEP", "Keep it open", if (hasRate) "Interest keeps adding up on what is left" else "It stays as a loan until it is paid"),
                    Triple("STOP_INTEREST", "Keep it, stop interest", "The amount owed is frozen from this date"),
                    Triple("WAIVE", "Waive it", "Write the rest off; the loan is closed"),
                    Triple("NEW_LOAN", "Move it to a new loan", "Closes this loan and opens a new one for what is left, with no interest"),
                ).filter { it.first != "STOP_INTEREST" || hasRate }
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { (value, label, hint) ->
                        val sel = settlement == value
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (sel) c.accentSubtle else c.surface3).then(if (sel) Modifier.border(2.dp, c.accent, RoundedCornerShape(16.dp)) else Modifier)
                                .pressable({ onSettlement(value) }, scaleTo = 0.985f).padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(label, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(hint, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                            }
                            Box(Modifier.size(20.dp).clip(CircleShape).border(2.dp, if (sel) c.accent else c.borderStrong, CircleShape), contentAlignment = Alignment.Center) {
                                if (sel) Box(Modifier.size(10.dp).clip(CircleShape).background(c.accent))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---- schedule questions (components/recurring/schedule-questions.tsx)

private data class ScheduleValue(
    val dayRule: String = "DAY",
    val amountVaries: Boolean = false,
    val bonusOn: Boolean = false,
    val bonusAmount: String = "",
    val bonusEvery: String = "3",
)

private val DAY_RULE_LABELS = mapOf("DAY" to "Same date each month", "MONTH_END" to "Last day of the month", "LAST_WORKING_DAY" to "Last working day")

/** The questions about a repeating item's schedule, one at a time, then a one-line summary that can be reopened. */
@Composable
private fun ScheduleQuestions(type: String, title: String, startDate: LocalDate, currency: String, value: ScheduleValue, onChange: (ScheduleValue) -> Unit) {
    val c = Spent.colors
    var step by remember { mutableStateOf("day") }
    val salary = type == "INCOME" && looksLikeSalary(title)
    val shown = if (step == "bonus" && type != "INCOME") "done" else step
    val bonusMinor = toMinor(value.bonusAmount.toDoubleOrNull() ?: 0.0, currency)
    val summary = listOfNotNull(
        DAY_RULE_LABELS[value.dayRule] ?: "",
        if (value.amountVaries) "Ask me each time" else "Same amount",
        if (type == "INCOME") (if (value.bonusOn && value.bonusAmount.isNotEmpty()) "Bonus ${formatMoney(bonusMinor, currency)} every ${value.bonusEvery.ifEmpty { "3" }} months" else "No bonus") else null,
    ).joinToString(" · ")

    Reveal(shown == "day") {
        ChoiceCard(
            "calendar-clock",
            if (salary) "When does your salary arrive?" else "Which day of the month?",
            if (salary) "Most people are paid on the last working day." else "Pick the rule that matches how it is charged.",
            listOf(
                Triple("DAY", "Same date each month", "the ${ordinal(startDate.dayOfMonth)}"),
                Triple("MONTH_END", "Last day of the month", null),
                Triple("LAST_WORKING_DAY", "Last working day", "Mon to Fri"),
            ),
            value.dayRule,
        ) { onChange(value.copy(dayRule = it)); step = "amount" }
    }
    Reveal(shown == "amount") {
        val rent = looksLikeRent(title)
        ChoiceCard(
            "wallet",
            if (rent) "Is the amount always the same?" else "Does the amount stay the same?",
            if (rent) "Rent is mostly the same but changes now and then. Choose ask me to check each time." else "Ask me each time shows a prompt on the due date to confirm or change it.",
            listOf(Triple("SAME", "Always the same", "added automatically"), Triple("ASK", "Ask me each time", "confirm or change")),
            if (value.amountVaries) "ASK" else "SAME",
        ) { onChange(value.copy(amountVaries = it == "ASK")); step = if (type == "INCOME") "bonus" else "done" }
    }
    Reveal(shown == "bonus") {
        ChoiceCard(
            "gift",
            "Do you get a bonus?",
            "Many employers pay one every few months, on top of the regular amount.",
            listOf(Triple("NO", "No bonus", null), Triple("YES", "Yes, add a bonus", null)),
            if (value.bonusOn) "YES" else "NO",
        ) { onChange(value.copy(bonusOn = it == "YES")); if (it == "NO") step = "done" }
    }
    Reveal(shown == "bonus" && value.bonusOn) {
        Column(Modifier.fillMaxWidth().card(CARD).padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillField(
                    "Bonus amount", displayAmount(value.bonusAmount, currency), { onChange(value.copy(bonusAmount = sanitizeAmount(it, currency))) }, Modifier.weight(1f),
                    placeholder = "0.00", keyboardType = KeyboardType.Decimal,
                )
                PillField("Every (months)", value.bonusEvery, { onChange(value.copy(bonusEvery = it.filter { ch -> ch.isDigit() })) }, Modifier.weight(1f), keyboardType = KeyboardType.Number)
            }
            Box(Modifier.padding(top = 12.dp)) { PrimaryButton("Done", { step = "done" }, enabled = value.bonusAmount.isNotEmpty() && value.bonusEvery.isNotEmpty()) }
        }
    }
    Reveal(shown == "done") { DetailCard("calendar-clock", "Schedule", summary, onRemove = { step = "day" }) }
}

// ---- the form

/**
 * Add a transaction, or edit one. Everything goes through the website's own server actions, so the
 * same checks apply (balance, categories, dates) and the app and website always agree.
 * Mirrors src/components/transactions/transaction-form.tsx.
 */
@Composable
fun TransactionFormSheet(
    container: AppContainer,
    editing: Transaction?,
    defaultType: String,
    onClose: () -> Unit,
    onSaved: () -> Unit,
    /** Start from `editing` but save a new transaction (Duplicate). */
    asNew: Boolean = false,
    defaultAccountId: String? = null,
    /** Opens as a repayment of this loan (from the Loans screen): category and loan are pre-selected. */
    defaultRepayLoanId: String? = null,
    /** Pre-fills the date, e.g. when adding from a day on the Calendar. */
    defaultDate: LocalDate? = null,
    party: PartyHint? = null,
    /** Edit mode only: back to the details view (Discard). Falls back to closing the sheet. */
    onDiscard: (() -> Unit)? = null,
    /** Called with the new expense's id after saving with the Split chip on, to open the "Split with a group" sheet. */
    onSplit: (String) -> Unit = {},
) {
    val isEdit = editing != null && !asNew
    val loanSource = if (asNew) null else editing
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val view = LocalView.current
    LaunchedEffect(Unit) { container.repo.bootstrap.start() }
    val boot by container.repo.bootstrap.state.collectAsStateWithLifecycle()
    val data = boot.data
    val accounts = remember(data) { data?.accounts.orEmpty().filter { !it.isArchived } }
    val expenseCats = remember(data) { data?.expenseCategories.orEmpty() }
    val incomeCats = remember(data) { data?.incomeCategories.orEmpty() }
    val openLent = data?.openLentLoans.orEmpty()
    val openBorrowed = data?.openBorrowedLoans.orEmpty()
    val goalReserves = data?.goalReserves.orEmpty()

    var type by remember { mutableStateOf(editing?.type ?: defaultType) }
    var amount by remember { mutableStateOf(editing?.let { plainAmountText(it.amount, it.currency) } ?: "") }
    var accountId by remember { mutableStateOf(editing?.accountId ?: defaultAccountId) }
    var toAccountId by remember { mutableStateOf(editing?.transferToAccountId) }
    var toAmount by remember {
        mutableStateOf(editing?.transferToAmount?.let { v -> plainAmountText(v, editing.transferToAccount?.currency ?: editing.currency) } ?: "")
    }
    var categoryId by remember { mutableStateOf(editing?.categoryId) }
    var title by remember { mutableStateOf(editing?.title ?: party?.name ?: "") }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var showNote by remember { mutableStateOf(!editing?.note.isNullOrBlank()) }
    var date by remember { mutableStateOf(if (asNew) LocalDate.now() else editing?.date?.toLocalDate() ?: defaultDate ?: LocalDate.now()) }
    var lendChoice by remember {
        mutableStateOf<String?>(
            if (loanSource?.loan?.direction == "LENT") "LEND"
            else if (isEdit && editing != null && editing.type == "EXPENSE" && editing.category?.name == TRANSFER_CATEGORY) "GIFT"
            else null,
        )
    }
    var repayDeclined by remember { mutableStateOf(false) }
    var borrowDeclined by remember { mutableStateOf(false) }
    var loanDue by remember { mutableStateOf(loanSource?.loan?.dueDate?.toLocalDate()) }
    var counterparty by remember { mutableStateOf(loanSource?.loan?.counterpartyType ?: "FRIEND") }
    var interestOn by remember { mutableStateOf((loanSource?.loan?.interestRate ?: 0.0) > 0) }
    var loanRate by remember { mutableStateOf(loanSource?.loan?.interestRate?.let { java.math.BigDecimal(it).stripTrailingZeros().toPlainString() } ?: "") }
    var loanPeriod by remember { mutableStateOf(loanSource?.loan?.interestPeriod ?: "MONTH") }
    var repaysIds by remember { mutableStateOf(loanSource?.loanPayments?.map { it.loanId }.orEmpty()) }
    var settlement by remember { mutableStateOf("KEEP") }
    var repeatMonthly by remember { mutableStateOf(false) }
    var splitAfter by remember { mutableStateOf(false) }
    var repeatDeclined by remember { mutableStateOf(false) }
    var schedule by remember { mutableStateOf(ScheduleValue()) }
    var forGoal by remember { mutableStateOf(editing?.goalId != null && editing.type != "EXPENSE") }
    var pickedGoalId by remember { mutableStateOf<String?>(if (editing?.goalId != null && editing.type != "EXPENSE") editing.goalId else null) }
    var errors by remember { mutableStateOf(emptyMap<String, String>()) }
    var saving by remember { mutableStateOf(false) }
    var pickCategory by remember { mutableStateOf(false) }

    fun clearError(key: String) { if (errors[key] != null) errors = errors - key }

    val selectedAccount = accounts.firstOrNull { it.id == accountId }
    val from = selectedAccount ?: editing?.account?.takeIf { it.id == accountId }
    val to = accounts.firstOrNull { it.id == toAccountId } ?: editing?.transferToAccount?.takeIf { it.id == toAccountId }
    val currency = from?.currency ?: container.userCurrency()
    val categories: List<Category> = remember(data, type) {
        (if (type == "INCOME") incomeCats else expenseCats).filter { !it.isArchived }.sortedWith(compareByDescending<Category> { it.usageCount }.thenBy { it.sortOrder })
    }
    val quick = categories.take(3)
    val picked = categories.firstOrNull { it.id == categoryId } ?: editing?.category?.takeIf { it.id == categoryId && it.type == (if (type == "INCOME") "INCOME" else "EXPENSE") }
    val pickedIsQuick = quick.any { it.id == categoryId }

    // "Transfer to others" is a plain EXPENSE under this category; borrowing and repaying are categories too.
    val transferCategory = expenseCats.firstOrNull { it.name == TRANSFER_CATEGORY }
    val isLendingCategory = type == "EXPENSE" && transferCategory != null && categoryId == transferCategory.id
    val isLoan = lendChoice == "LEND"
    val loanIncomeCategory = incomeCats.firstOrNull { it.name == LOAN_INCOME_CATEGORY }
    val isBorrowingCategory = type == "INCOME" && loanIncomeCategory != null && categoryId == loanIncomeCategory.id
    val repayExpenseCategory = expenseCats.firstOrNull { it.name == LOAN_REPAY_EXPENSE_CATEGORY }
    val repayIncomeCategory = incomeCats.firstOrNull { it.name == LOAN_REPAY_INCOME_CATEGORY }
    val isRepayingBorrowed = type == "EXPENSE" && repayExpenseCategory != null && categoryId == repayExpenseCategory.id
    val isRepayingLent = type == "INCOME" && repayIncomeCategory != null && categoryId == repayIncomeCategory.id
    val isRepaying = isRepayingBorrowed || isRepayingLent
    val repayDirection = if (isRepayingBorrowed) "BORROWED" else "LENT"
    val repayableLoans = if (isRepaying) ((if (isRepayingBorrowed) openBorrowed else openLent) + editing?.paidLoans.orEmpty()).distinctBy { it.id } else emptyList()

    // Silently drop a stale choice once the category changes away (once the lists are known).
    LaunchedEffect(isLendingCategory, data != null) { if (data != null && !isLendingCategory) lendChoice = null }
    LaunchedEffect(isRepaying, data != null) { if (data != null && !isRepaying) repaysIds = emptyList() }

    // Who the money is with: one-question prompts, asked only when they matter.
    val nameKey = normalizeName(title)
    val repayMatches = (if (type == "INCOME") openLent else if (type == "EXPENSE") openBorrowed else emptyList())
        .filter { nameKey.isNotEmpty() && normalizeName(it.title.removeSuffix(" (carried over)")) == nameKey }
    val showRepayPrompt = !isEdit && !isRepaying && !repayDeclined && repayMatches.isNotEmpty()
    val showLendPrompt = type == "EXPENSE" && isLendingCategory && lendChoice == null && !showRepayPrompt
    val showBorrowPrompt = type == "INCOME" && !isEdit && party?.person == true && !isRepaying && !isBorrowingCategory && !borrowDeclined && !showRepayPrompt && loanIncomeCategory != null

    fun defaultDue(): LocalDate = LocalDate.now().plusDays(30)
    fun startLend() {
        if (transferCategory != null) categoryId = transferCategory.id
        lendChoice = "LEND"
        if (loanDue == null) loanDue = defaultDue()
        clearError("lendChoice")
    }
    fun chooseGift() {
        if (transferCategory != null) categoryId = transferCategory.id
        lendChoice = "GIFT"
        clearError("lendChoice")
    }
    fun startBorrow() {
        if (loanIncomeCategory != null) categoryId = loanIncomeCategory.id
        if (loanDue == null) loanDue = defaultDue()
        borrowDeclined = false
        clearError("borrowChoice")
    }
    fun startRepay() {
        val cat = (if (type == "INCOME") repayIncomeCategory else repayExpenseCategory) ?: return
        categoryId = cat.id
        // Oldest loan first: that is the order the payment is applied in.
        repaysIds = repayMatches.sortedBy { it.startDate }.map { it.id }
    }
    fun undoRepay() { categoryId = null; repaysIds = emptyList(); repayDeclined = true }
    fun changeType(v: String) {
        type = v
        categoryId = if (v == "EXPENSE" && party?.person == true) transferCategory?.id else null
        lendChoice = null
        repayDeclined = false
        borrowDeclined = false
        repaysIds = emptyList()
        errors = emptyMap()
    }

    // First-open defaults that need the category lists (repaying a loan, paying a person, a shop's usual category).
    var initDone by remember { mutableStateOf(false) }
    LaunchedEffect(data != null) {
        if (data == null || initDone) return@LaunchedEffect
        initDone = true
        if (editing != null) return@LaunchedEffect
        if (defaultRepayLoanId != null) {
            val cat = if (defaultType == "INCOME") incomeCats.firstOrNull { it.name == LOAN_REPAY_INCOME_CATEGORY } else expenseCats.firstOrNull { it.name == LOAN_REPAY_EXPENSE_CATEGORY }
            categoryId = cat?.id
            repaysIds = listOf(defaultRepayLoanId)
        } else if (party?.person == true && defaultType == "EXPENSE") {
            categoryId = transferCategory?.id
        }
    }

    // A transfer between currencies: prefill what the other account receives from the live rate.
    val crossCurrency = type == "TRANSFER" && to != null && to.currency != currency
    var rateFailed by remember { mutableStateOf(false) }
    LaunchedEffect(crossCurrency, amount, currency, to?.currency) {
        rateFailed = false
        val dest = to?.currency
        val n = amount.toDoubleOrNull() ?: 0.0
        if (!crossCurrency || dest == null || n == 0.0) return@LaunchedEffect
        delay(250)
        val rate = runCatching { (container.api.action("getExchangeRateAction", JsonPrimitive(currency), JsonPrimitive(dest)) as? JsonPrimitive)?.content?.toDoubleOrNull() }.getOrNull()
        rateFailed = rate == null || rate <= 0
        if (rate != null && rate > 0) {
            toAmount = java.math.BigDecimal(n * rate).setScale(decimalsFor(dest), java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }
    }

    // Live warnings, from the account's known balance.
    val amountMinor = toMinor(amount.toDoubleOrNull() ?: 0.0, currency)
    val debitsAccount = type == "EXPENSE" || type == "TRANSFER"
    val insufficientBalance = !isEdit && debitsAccount && selectedAccount != null && selectedAccount.type != "CREDIT_CARD" && amountMinor > 0 && amountMinor > (selectedAccount.balance ?: selectedAccount.startingBalance)
    val oldEffect = if (isEdit && editing != null && editing.status == "COMPLETED" && editing.accountId == accountId) (if (editing.type == "INCOME") editing.amount else -editing.amount) else 0L
    val balanceAfter = selectedAccount?.let { (it.balance ?: it.startingBalance) - oldEffect + (if (type == "INCOME") amountMinor else -amountMinor) }

    val creditedAccountId = if (type == "INCOME") accountId else if (type == "TRANSFER") toAccountId else null
    val goalChoices = (goalReserves[creditedAccountId]?.goals.orEmpty()).filter { it.status == "ACTIVE" || it.id == editing?.goalId }
    val showGoalPrompt = (type == "INCOME" || type == "TRANSFER") && goalChoices.isNotEmpty()
    val activeGoalId: String? = if (showGoalPrompt && forGoal) (if (goalChoices.any { it.id == pickedGoalId }) pickedGoalId else goalChoices.first().id) else null

    val heldForGoals = goalReserves[accountId]
    val ownOldDebit = if (editing != null && !asNew && editing.accountId == accountId && editing.type != "INCOME") editing.amount else 0L
    val freeBalance = if (selectedAccount != null) (selectedAccount.balance ?: selectedAccount.startingBalance) + ownOldDebit - (heldForGoals?.reserved ?: 0L) else 0L
    val dipsIntoGoals = debitsAccount && selectedAccount != null && heldForGoals != null && heldForGoals.reserved > 0 && amountMinor > 0 && !insufficientBalance && amountMinor > freeBalance

    // Live budget warning, debounced; an answer is shown only while it still matches the inputs.
    val impactKey = if (type == "EXPENSE" && categoryId != null && (amount.toDoubleOrNull() ?: 0.0) > 0) "$categoryId|$amount|$date|$currency" else null
    var impactResult by remember { mutableStateOf<Pair<String, List<BudgetImpactUi>>?>(null) }
    LaunchedEffect(impactKey) {
        if (impactKey == null) return@LaunchedEffect
        delay(350)
        val args = buildMap<String, Any?> {
            put("categoryId", categoryId)
            put("amount", amount.toDoubleOrNull() ?: 0.0)
            put("date", date.toString())
            put("currency", currency)
            if (isEdit && editing != null) put("excludeTransactionId", editing.id)
        }
        val list = runCatching {
            val raw = container.api.action("getBudgetImpactAction", jsonOf(args)) as? JsonArray ?: JsonArray(emptyList())
            raw.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                BudgetImpactUi(
                    (o["budgetId"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                    (o["name"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                    o["limit"].asLong(), o["spentAfter"].asLong(),
                    (o["percentAfter"] as? JsonPrimitive)?.content?.toDoubleOrNull() ?: 0.0,
                    o["overBy"].asLong(),
                )
            }
        }.getOrDefault(emptyList())
        impactResult = impactKey to list
    }
    val budgetImpacts = if (impactKey != null && impactResult?.first == impactKey) impactResult?.second.orEmpty() else emptyList()

    // The category follows the name as it is typed, until the person picks one themselves.
    var autoCategory by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(title, type, data != null) {
        fun open() = (categoryId == null || categoryId == autoCategory) && lendChoice == null
        fun apply(id: String?) {
            categoryId = id
            autoCategory = id
            if (id != null) clearError("categoryId")
        }
        if (data == null || isEdit || type == "TRANSFER" || defaultRepayLoanId != null || !open()) return@LaunchedEffect
        if (party?.person == true && type == "EXPENSE") return@LaunchedEffect
        delay(250)
        if (!open()) return@LaunchedEffect
        val guessed = guessCategoryId(title, type, categories)
        apply(guessed)
        if (title.trim().length < 2) return@LaunchedEffect
        delay(350)
        val past = pastCategory(container, title.trim(), type, similar = guessed == null) ?: return@LaunchedEffect
        // Loan categories are never picked for someone: they change what is owed.
        val usable = categories.firstOrNull { it.id == past && it.name !in setOf(LOAN_INCOME_CATEGORY, LOAN_REPAY_EXPENSE_CATEGORY, LOAN_REPAY_INCOME_CATEGORY) }
        if (usable != null && open()) apply(usable.id)
    }
    var ownAccountDeclined by remember { mutableStateOf(false) }
    val ownAccount = if (isEdit || type == "TRANSFER" || ownAccountDeclined || lendChoice != null || party != null) null else ownAccountNamed(title, accounts.filter { it.id != accountId })

    val canRepeat = !isEdit && type != "TRANSFER"
    val canLoan = type != "TRANSFER" && !isRepaying && (if (type == "EXPENSE") transferCategory != null else loanIncomeCategory != null)
    val categoryName = picked?.name ?: ""
    val repeatKind: String? = if (type == "INCOME" && (looksLikeSalary(title) || categoryName == "Salary")) "salary" else if (type == "EXPENSE" && looksLikeRent(title)) "bill" else null
    val showRepeatPrompt = canRepeat && !repeatMonthly && !repeatDeclined && repeatKind != null && title.trim().length >= 2 && (amount.toDoubleOrNull() ?: 0.0) > 0
    val loanChipActive = if (type == "EXPENSE") lendChoice == "LEND" else isBorrowingCategory
    val canSplit = !isEdit && type == "EXPENSE" && lendChoice == null && !isRepaying && !repeatMonthly
    val creditedName = accounts.firstOrNull { it.id == creditedAccountId }?.name ?: "this account"

    fun save() {
        if (saving) return
        errors = emptyMap()
        val amountValue = amount.toDoubleOrNull() ?: 0.0
        val interest: Map<String, Any?> = if (interestOn && (loanRate.toDoubleOrNull() ?: 0.0) > 0) mapOf("interestRate" to loanRate.toDouble(), "interestPeriod" to loanPeriod) else emptyMap()
        val due = loanDue
        val loan: Map<String, Any?>? =
            if (isLendingCategory && isLoan && due != null) mapOf<String, Any?>("direction" to "LENT", "dueDate" to due.toIsoStart()) + interest
            else if (isBorrowingCategory && due != null) mapOf<String, Any?>("direction" to "BORROWED", "counterpartyType" to counterparty, "dueDate" to due.toIsoStart()) + interest
            else null
        val status = if (loan == null && !isRepaying && activeGoalId == null && date.isAfter(LocalDate.now())) "UPCOMING" else "COMPLETED"
        // A merchant or source is required (a transfer is simply called "Transfer"); it is no longer filled in from the category.
        val finalTitle = (if (title.isBlank()) (if (type == "TRANSFER") "Transfer" else "") else title).trim()

        if (showLendPrompt) return run { errors = mapOf("lendChoice" to "Choose lending or gift") }
        if (showBorrowPrompt) return run { errors = mapOf("borrowChoice" to "Choose one") }
        if (isLendingCategory && isLoan && due == null) return run { errors = mapOf("loanDueDate" to "Choose a return date") }
        if (isBorrowingCategory && due == null) return run { errors = mapOf("loanDueDate" to "Choose a repay date") }
        if (((isLendingCategory && isLoan) || isBorrowingCategory) && interestOn && !((loanRate.toDoubleOrNull() ?: 0.0) > 0)) return run { errors = mapOf("loanRate" to "Enter the interest rate") }
        if (isRepaying && repayableLoans.isNotEmpty() && repaysIds.isEmpty()) return run { errors = mapOf("repaysLoanIds" to "Choose which loans this repays") }

        val found = mutableMapOf<String, String>()
        if (!(amountValue > 0)) found["amount"] = "Amount must be greater than 0"
        if (accountId.isNullOrEmpty()) found["accountId"] = "Choose an account"
        if (type == "TRANSFER") {
            if (toAccountId.isNullOrEmpty()) found["transferToAccountId"] = "Choose a destination account"
            else if (toAccountId == accountId) found["transferToAccountId"] = "Pick two different accounts"
        } else if (categoryId.isNullOrEmpty()) found["categoryId"] = "Please select a category."
        if (finalTitle.isEmpty()) found["title"] = "Add a title"
        if (found.isNotEmpty()) {
            errors = found
            Haptics.error(view)
            return
        }

        val payload = buildMap<String, Any?> {
            put("type", type)
            put("amount", amountValue)
            put("currency", currency)
            put("accountId", accountId)
            if (type == "TRANSFER") {
                put("transferToAccountId", toAccountId)
                val toValue = toAmount.toDoubleOrNull()
                if (crossCurrency && toValue != null && toValue > 0) put("transferToAmount", toValue)
            } else {
                put("categoryId", categoryId)
            }
            put("title", finalTitle)
            put("note", note.trim())
            put("date", date.toIsoStart())
            put("status", status)
            put("tagIds", editing?.tags?.map { it.tag.id }.orEmpty())
            if (loan != null) put("loan", loan)
            if (isRepaying && repaysIds.isNotEmpty()) {
                put("repaysLoanIds", repaysIds)
                put("settlement", settlement)
            }
            if (activeGoalId != null) put("goalId", activeGoalId)
        }
        saving = true
        scope.launch {
            var problem: String? = null
            var newId: String? = null
            var queued = false
            if (isEdit && editing != null) {
                when (val r = container.repo.updateTransaction(editing.id, payload)) {
                    is SaveResult.Saved -> {}
                    is SaveResult.Queued -> queued = true
                    is SaveResult.Failed -> problem = r.message
                }
            } else if (splitAfter && canSplit) {
                // The new id is needed to open the split sheet, so this one goes straight to the server.
                try {
                    val raw = container.repo.actRaw("createTransactionAction", payload) as? JsonObject
                    problem = (raw?.get("error") as? JsonPrimitive)?.contentOrNull
                    newId = (raw?.get("id") as? JsonPrimitive)?.contentOrNull
                } catch (e: ApiException) {
                    problem = e.message ?: "Something went wrong."
                }
            } else {
                when (val r = container.repo.createTransaction(payload)) {
                    is SaveResult.Saved -> {}
                    is SaveResult.Queued -> queued = true
                    is SaveResult.Failed -> problem = r.message
                }
            }
            if (problem != null) {
                saving = false
                Haptics.error(view)
                android.widget.Toast.makeText(context, problem, android.widget.Toast.LENGTH_LONG).show()
                return@launch
            }
            // Repeat: this entry is the first one; the rule carries on from next month.
            if (repeatMonthly && !queued && canRepeat && categoryId != null) {
                val bonusOk = type == "INCOME" && schedule.bonusOn && (schedule.bonusAmount.toDoubleOrNull() ?: 0.0) > 0
                container.repo.act(
                    "createRecurringAction",
                    buildMap<String, Any?> {
                        put("title", finalTitle)
                        put("amount", amountValue)
                        put("type", type)
                        put("accountId", accountId)
                        put("categoryId", categoryId)
                        put("frequency", "MONTHLY")
                        put("interval", 1)
                        put("startDate", date.toIsoStart())
                        put("isSubscription", false)
                        put("dayRule", schedule.dayRule)
                        put("amountVaries", schedule.amountVaries)
                        if (bonusOk) {
                            put("bonusAmount", schedule.bonusAmount.toDouble())
                            schedule.bonusEvery.toIntOrNull()?.let { put("bonusEveryMonths", it) }
                        }
                        put("skipFirst", true)
                    },
                )
            }
            saving = false
            Haptics.success(view)
            android.widget.Toast.makeText(
                context,
                if (queued) "Saved on this phone. It will be sent when you are online." else if (isEdit) "Transaction updated" else "Saved",
                if (queued) android.widget.Toast.LENGTH_LONG else android.widget.Toast.LENGTH_SHORT,
            ).show()
            closeSheet {
                onSaved()
                if (newId != null) onSplit(newId)
            }
        }
    }

    val saveLabel = if (isEdit) "Save changes" else when (type) { "EXPENSE" -> "Save expense"; "INCOME" -> "Save income"; else -> "Save transfer" }
    val top = Modifier.padding(top = 16.dp)
    SpentSheet(onDismiss = onClose) {
        // As tall as what is in it; the body scrolls only once it would pass the screen.
        Column(Modifier.fillMaxWidth().animateContentSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (isEdit) "Edit transaction" else "New transaction", color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp, modifier = Modifier.weight(1f))
                Box(Modifier.spoken("Close").size(44.dp).card(RoundedCornerShape(14.dp)).pressable({ closeSheet(onClose) }, scaleTo = 0.92f), contentAlignment = Alignment.Center) { LucideIcon("x", size = 20.dp, tint = c.textPrimary) }
            }
            Column(
                Modifier.weight(1f, fill = false)
                    .pointerInput(type) {
                        // Swiping sideways moves between Expense, Income and Transfer.
                        var dx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { dx = 0f },
                            onDragCancel = { dx = 0f },
                            onDragEnd = {
                                if (abs(dx) >= 60.dp.toPx()) {
                                    val order = TYPES.map { it.first }
                                    order.getOrNull(order.indexOf(type) + (if (dx < 0) 1 else -1))?.let { changeType(it) }
                                }
                            },
                            onHorizontalDrag = { _, delta -> dx += delta },
                        )
                    }
                    .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 20.dp, bottom = 16.dp),
            ) {
                app.spent.ui.screens.BootstrapNotice(container, Modifier.padding(bottom = 12.dp))
                Segmented(TYPES, type, { changeType(it) })
                Box(top) {
                    HeroAmountField(
                        amount, { amount = it; clearError("amount") }, currency,
                        footer = if (selectedAccount != null && type != "TRANSFER") "${selectedAccount.name} balance after: ${formatMoney(balanceAfter ?: 0, currency)}" else null,
                        error = errors["amount"],
                    )
                }
                if (budgetImpacts.isNotEmpty()) {
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        budgetImpacts.forEach { impact ->
                            val over = impact.overBy > 0
                            Banner(
                                if (over) "This puts \"${impact.name}\" ${formatMoney(impact.overBy, currency)} over budget (${Math.round(impact.percentAfter)}% of ${formatMoney(impact.limit, currency)})."
                                else "This takes \"${impact.name}\" to ${Math.round(impact.percentAfter)}% — ${formatMoney(impact.limit - impact.spentAfter, currency)} left of ${formatMoney(impact.limit, currency)}.",
                                if (over) c.expenseSubtle else c.warningSubtle,
                                if (over) c.expense else c.warning,
                            )
                        }
                    }
                }
                Reveal(dipsIntoGoals && heldForGoals != null && selectedAccount != null, gap = false) {
                    val held = heldForGoals?.reserved ?: 0L
                    Banner(
                        "${selectedAccount?.name.orEmpty()} holds ${formatMoney(held, currency)} for goals (${heldForGoals?.goals.orEmpty().joinToString(", ") { it.name }}). Only ${formatMoney(max(0L, freeBalance), currency)} is free, so this would use ${formatMoney(amountMinor - max(0L, freeBalance), currency)} of goal money.",
                        c.warningSubtle, c.warning,
                    )
                }
                Reveal(insufficientBalance, gap = false) {
                    Banner("This would put ${selectedAccount?.name.orEmpty()} below zero.", c.expenseSubtle, c.expense, icon = false)
                }

                if (type == "TRANSFER") {
                    Column(top) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                            AccountSelect("From", accounts, accountId, { accountId = it; clearError("accountId") }, Modifier.weight(1f), error = errors["accountId"] != null, fallback = editing?.account)
                            Box(Modifier.padding(bottom = 6.dp).size(40.dp).clip(CircleShape).background(c.accentSubtle).pressable({ val a = accountId; accountId = toAccountId; toAccountId = a }, scaleTo = 0.9f), contentAlignment = Alignment.Center) {
                                LucideIcon("arrow-left-right", size = 17.dp, tint = c.accentHover)
                            }
                            AccountSelect("To", accounts, toAccountId, { toAccountId = it; clearError("transferToAccountId") }, Modifier.weight(1f), exclude = accountId, placeholder = "Choose", error = errors["transferToAccountId"] != null, fallback = editing?.transferToAccount)
                        }
                        FieldError(errors["accountId"] ?: errors["transferToAccountId"])
                    }
                    Reveal(crossCurrency && to != null) {
                        val dest = to?.currency ?: currency
                        PillField(
                            "Recipient gets", displayAmount(toAmount, dest), { toAmount = sanitizeAmount(it, dest) },
                            placeholder = "0.00", keyboardType = KeyboardType.Decimal, prefix = currencySymbol(dest), error = errors["transferToAmount"],
                        )
                        Text(if (rateFailed) "Couldn't get the exchange rate. Type the amount that arrived." else "Live exchange rate — edit the amount if your bank used a different one.", color = if (rateFailed) c.warning else c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                    }
                    DateField("Date", date, { date = it }, top)
                    Column(top, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("More details")
                        ChipRows(
                            buildList {
                                add { m -> DetailChip("sticky-note", "Note", showNote, m) { showNote = !showNote } }
                                if (showGoalPrompt) add { m -> DetailChip("target", "Goal", forGoal, m) { forGoal = !forGoal } }
                            },
                        )
                    }
                } else {
                    Column(top, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel(if (type == "INCOME") "Source" else "Merchant")
                        PillField(
                            null, title, { title = it; clearError("title") },
                            placeholder = if (isLendingCategory) "e.g. Rahul, Family, Hospital" else if (type == "INCOME") "e.g. Employer, client" else "e.g. Amazon, Starbucks",
                            error = errors["title"],
                        )
                    }

                    Reveal(ownAccount != null) {
                        val other = ownAccount ?: return@Reveal
                        PromptCard(
                            "arrow-left-right", "Moving money ${if (type == "INCOME") "from" else "to"} your own ${other.name}?", "A transfer is not counted as ${if (type == "INCOME") "income" else "spending"}.",
                            "Yes, transfer", "No",
                            {
                                val current = accountId
                                val income = type == "INCOME"
                                changeType("TRANSFER")
                                if (income) { accountId = other.id; toAccountId = current } else toAccountId = other.id
                            },
                            { ownAccountDeclined = true }, green = true,
                        )
                    }
                    Reveal(showRepayPrompt) {
                        val who = title.trim()
                        PromptCard(
                            "hand-coins",
                            if (type == "INCOME") "Is this $who paying you back?" else "Are you paying back $who?",
                            "${if (type == "INCOME") "$who owes you" else "You owe $who"} ${formatMoney(repayMatches.sumOf { it.state.outstanding }, repayMatches.firstOrNull()?.currency ?: currency)} in total.",
                            "Yes, repayment", if (type == "INCOME") "No, other income" else "No, other payment",
                            { startRepay() }, { repayDeclined = true }, green = true,
                        )
                    }
                    Reveal(showLendPrompt && ownAccount == null) {
                        PromptCard("handshake", "Paying a person. Do you expect it back?", "Gifts are never counted as owed.", "Yes, I'm lending", "Gift or payment", { startLend() }, { chooseGift() }, error = errors["lendChoice"])
                    }
                    Reveal(showBorrowPrompt) {
                        PromptCard("handshake", "Is this a loan you will repay?", "Counted as owed until repaid.", "Yes, I'm borrowing", "No, ordinary income", { startBorrow() }, { borrowDeclined = true }, error = errors["borrowChoice"])
                    }
                    Reveal(isLendingCategory && lendChoice == "GIFT") {
                        DetailCard("gift", "Gift or payment", "Not counted as owed.", onRemove = { lendChoice = null })
                    }
                    Reveal(isLendingCategory && lendChoice == "LEND") {
                        DetailCard("handshake", if (title.trim().isNotEmpty()) "Lending to ${title.trim()}" else "Lending", "Shown under Accounts and in their chat.", onRemove = { lendChoice = null }, green = true) {
                            Column {
                                DateField("Return by", loanDue ?: LocalDate.now(), { loanDue = it; clearError("loanDueDate") })
                                FieldError(errors["loanDueDate"])
                            }
                            LoanInterestFields(false, interestOn, { interestOn = it }, loanRate, { loanRate = it; clearError("loanRate") }, loanPeriod, { loanPeriod = it }, amountMinor, currency, errors["loanRate"])
                        }
                    }
                    Reveal(isBorrowingCategory) {
                        DetailCard("handshake", if (title.trim().isNotEmpty()) "Borrowing from ${title.trim()}" else "Borrowing", "Counted as owed until repaid.", onRemove = { categoryId = null; borrowDeclined = true }, green = true) {
                            SelectField("Borrowed from", counterparty.lowercase().replaceFirstChar { it.uppercase() }, listOf("FRIEND" to "Friend", "FAMILY" to "Family", "LENDER" to "Lender", "BANK" to "Bank"), { counterparty = it })
                            Column {
                                DateField("Repay by", loanDue ?: LocalDate.now(), { loanDue = it; clearError("loanDueDate") })
                                FieldError(errors["loanDueDate"])
                            }
                            LoanInterestFields(true, interestOn, { interestOn = it }, loanRate, { loanRate = it; clearError("loanRate") }, loanPeriod, { loanPeriod = it }, amountMinor, currency, errors["loanRate"])
                        }
                    }
                    Reveal(isRepaying) {
                        DetailCard("hand-coins", "Repayment", "Oldest loan first, interest first.", onRemove = { undoRepay() }, green = true) {
                            LoanRepaymentFields(
                                repayDirection, repayableLoans, repaysIds, { repaysIds = it; clearError("repaysLoanIds") }, amountMinor, date, currency,
                                if (isEdit) editing?.id else null, settlement, { settlement = it }, { amount = plainAmountText(it, currency) }, errors["repaysLoanIds"],
                            )
                        }
                    }

                    Column(top, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Category")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            quick.forEach { cat -> QuickChip(cat.name, categoryId == cat.id, dashed = false, Modifier.weight(1f)) { categoryId = cat.id; autoCategory = null; clearError("categoryId") } }
                            repeat(3 - quick.size) { Box(Modifier.weight(1f)) }
                            QuickChip(if (picked != null && !pickedIsQuick) picked.name else "More", picked != null && !pickedIsQuick, dashed = picked == null || pickedIsQuick, Modifier.weight(1f)) { pickCategory = true }
                        }
                        if (autoCategory != null && categoryId == autoCategory) {
                            Text("Picked from the name. Tap another to change it.", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(start = 4.dp))
                        }
                        FieldError(errors["categoryId"])
                    }

                    Row(top.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccountSelect("Account", accounts, accountId, { accountId = it; clearError("accountId") }, Modifier.weight(1f), forExpense = type == "EXPENSE", error = errors["accountId"] != null, fallback = editing?.account)
                        DateField("Date", date, { date = it }, Modifier.weight(1f))
                    }
                    if (errors["accountId"] != null) FieldError(errors["accountId"])

                    Column(top, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("More details")
                        ChipRows(
                            buildList {
                                add { m -> DetailChip("sticky-note", "Note", showNote, m) { showNote = !showNote } }
                                if (canRepeat) add { m -> DetailChip("repeat", "Repeat", repeatMonthly, m) { repeatMonthly = !repeatMonthly } }
                                if (canLoan) add { m ->
                                    DetailChip("handshake", "Loan", loanChipActive, m) {
                                        if (type == "EXPENSE") {
                                            if (loanChipActive) lendChoice = null else startLend()
                                        } else if (loanChipActive) categoryId = null else startBorrow()
                                    }
                                }
                                if (canSplit) add { m -> DetailChip("users", "Split", splitAfter, m) { splitAfter = !splitAfter } }
                                if (showGoalPrompt) add { m -> DetailChip("target", "Goal", forGoal, m) { forGoal = !forGoal } }
                            },
                        )
                    }
                }

                Reveal(showNote) {
                    DetailCard("sticky-note", "Note", onRemove = { note = ""; showNote = false }) {
                        PillField(null, note, { note = it }, placeholder = "Add a detail")
                    }
                }
                if (type != "TRANSFER") {
                    Reveal(splitAfter && canSplit) {
                        DetailCard("users", "Split with a group", "After saving, choose the group and how to split.", onRemove = { splitAfter = false })
                    }
                    Reveal(repeatMonthly && canRepeat) {
                        DetailCard("repeat", "Repeats every month", if (type == "INCOME") "Creates a recurring income from the next month" else "Creates a recurring bill from the next month", onRemove = { repeatMonthly = false })
                        ScheduleQuestions(type, title, date, currency, schedule) { schedule = it }
                    }
                    Reveal(showRepeatPrompt) {
                        PromptCard(
                            "repeat",
                            if (repeatKind == "salary") "Is this your regular salary?" else "Does this repeat every month?",
                            if (repeatKind == "salary") "Set it to repeat, on the last working day or any day you choose." else "Add it as a monthly item so it is recorded for you.",
                            "Yes, repeat it", "Not now", { repeatMonthly = true }, { repeatDeclined = true }, green = true,
                        )
                    }
                }
                Reveal(showGoalPrompt && forGoal) {
                    DetailCard("target", "For a goal", "It stays in $creditedName but is set aside, so it is not spent by mistake.", onRemove = { forGoal = false }) {
                        ChipFlow {
                            goalChoices.forEach { g -> SelectChip(g.name, activeGoalId == g.id, { pickedGoalId = g.id }) }
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                Row(Modifier.fillMaxWidth().background(c.bg).padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isEdit) SecondaryButton("Discard", { (onDiscard ?: onClose)() }, enabled = !saving)
                    PrimaryButton(saveLabel, { save() }, Modifier.weight(1f), loading = saving, large = true)
                }
            }
        }
    }
    if (pickCategory) {
        CategorySheet(categories, categoryId, { categoryId = it; autoCategory = null; clearError("categoryId"); pickCategory = false }, { pickCategory = false })
    }
}

/**
 * The category this name was filed under before: the person's own latest choice for the same name, or, when
 * [similar] is set, what the server remembers for names like it.
 */
private suspend fun pastCategory(container: AppContainer, title: String, type: String, similar: Boolean): String? {
    val key = normalizeName(title)
    val exact = runCatching {
        container.repo.transactionsPage(
            buildJsonObject {
                put("type", type)
                put("search", title.trim())
                put("searchCurrency", container.userCurrency())
                put("pageSize", 20)
            },
        ).transactions.firstOrNull { it.type == type && it.categoryId != null && normalizeName(it.title) == key }?.categoryId
    }.getOrNull()
    if (exact != null || !similar) return exact
    return runCatching {
        val raw = container.api.action("lookupPayeeCategoryAction", JsonPrimitive(title), JsonPrimitive(type)) as? JsonObject
        (raw?.get("categoryId") as? JsonPrimitive)?.contentOrNull
    }.getOrNull()
}

// ---- details (transaction-details.tsx)

/** About how long a sheet takes to slide up. */
private const val SLIDE_MS = 350L

/** A transaction's details, with edit, duplicate and delete. A shared (split) expense is changed from its group. */
@Composable
fun TransactionDetailSheet(
    container: AppContainer,
    id: String,
    onClose: () -> Unit,
    onEdit: (Transaction) -> Unit,
    onDuplicate: (Transaction) -> Unit,
    onDeleted: () -> Unit,
    /** "View loan history": open the Loans screen on this loan. */
    onOpenLoan: (String) -> Unit = {},
    /** "Open group to change it": open this group. */
    onOpenGroup: (String) -> Unit = {},
    /** "Split with a group": open the split sheet for this transaction. */
    onSplit: (String) -> Unit = {},
) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val view = LocalView.current
    // What the list already knows is shown straight away, so the sheet slides up at its real height.
    val seen = remember(id) { app.spent.data.TxPreview.of(id) }
    var tx by remember { mutableStateOf(seen?.first) }
    var fresh by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var runningBalance by remember { mutableStateOf(seen?.second) }
    var balanceAsked by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    LaunchedEffect(id, attempt) {
        val started = android.os.SystemClock.uptimeMillis()
        val loaded = container.repo.transaction(id)
        // Drawn from the list already: change nothing until the sheet has finished sliding up.
        if (seen != null) delay((SLIDE_MS - (android.os.SystemClock.uptimeMillis() - started)).coerceAtLeast(0))
        failed = loaded == null
        if (loaded != null) {
            tx = loaded
            fresh = true
            runCatching { container.repo.runningBalances()["${loaded.id}:${loaded.accountId}"] }.getOrNull()?.let { runningBalance = it }
            balanceAsked = true
        }
    }

    if (!readyToOpen(tx != null || failed)) return
    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().animateContentSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val t = tx
            if (t == null) {
                if (failed) RetryNote("Could not load this transaction.", { failed = false; attempt++ }, Modifier.padding(vertical = 16.dp))
                else {
                    Skeleton(Modifier.fillMaxWidth().height(64.dp))
                    Skeleton(Modifier.fillMaxWidth().height(200.dp))
                }
            } else {
                if (failed) RetryNote("Could not load everything about this transaction.", { failed = false; attempt++ })
                val transfer = t.type == "TRANSFER"
                val shared: SplitExpenseRef? = t.splitExpense?.takeIf { it.deletedAt == null } ?: (if (t.extraOut > 0) SplitExpenseRef() else null)
                val canSplit = shared == null && t.type == "EXPENSE" && t.status == "COMPLETED" && t.loan == null && t.loanPayments.isEmpty() && t.goalId == null
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (transfer) {
                        val sw = swatchFor("blue", c.isDark)
                        Box(Modifier.size(54.dp).background(sw.bg, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { LucideIcon("arrow-left-right", size = 24.dp, tint = sw.fg) }
                    } else {
                        IconChip(t.category?.icon ?: "circle", t.category?.color ?: "slate", size = 54.dp)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(t.title, color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t.date.toLocalDate().fmtShort(), color = c.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                    Box(Modifier.spoken("Close").size(40.dp).card(RoundedCornerShape(14.dp)).pressable({ closeSheet(onClose) }, scaleTo = 0.92f), contentAlignment = Alignment.Center) { LucideIcon("x", size = 18.dp, tint = c.textPrimary) }
                }
                val sign = when (t.type) {
                    "EXPENSE" -> -1
                    "INCOME" -> 1
                    else -> 0
                }
                Text(
                    formatMoney(t.amount * (if (sign == 0) 1 else sign), t.currency, signed = sign > 0),
                    color = if (sign > 0) c.income else c.textPrimary,
                    fontSize = 44.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.5).sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Column(Modifier.fillMaxWidth().card(CARD)) {
                    val rows = buildList {
                        if (transfer) {
                            add("From account" to t.account?.name.orEmpty())
                            add("To account" to (t.transferToAccount?.name ?: "—"))
                            val received = t.transferToAmount
                            val receivedIn = t.transferToAccount
                            if (received != null && received > 0 && receivedIn != null) add("Converted to" to formatMoney(received, receivedIn.currency))
                        } else {
                            add("Category" to (t.category?.name ?: "Uncategorized"))
                            add("Account" to t.account?.name.orEmpty())
                        }
                        // Its place is kept while it is fetched, so the sheet does not grow later.
                        val balance = runningBalance
                        if (balance != null) add("Balance after" to formatMoney(balance, t.currency))
                        else if (!balanceAsked && !failed && t.status == "COMPLETED") add("Balance after" to "…")
                        add("Date" to t.date.dateLong())
                        if (t.tags.isNotEmpty()) add("Tags" to t.tags.joinToString(", ") { it.tag.name })
                        if (!t.note.isNullOrBlank()) add("Note" to t.note)
                        if (shared != null) {
                            shared.group?.let { add("Shared in" to it.name) }
                            add("You paid" to formatMoney(t.amount + t.extraOut, t.currency))
                            add("Your share" to formatMoney(t.amount, t.currency))
                        }
                        t.loan?.let { loan ->
                            add((if (loan.direction == "LENT") "Returns by" else "Repay by") to (loan.dueDate?.dateLong() ?: "Not set"))
                            add("Interest" to (describeInterest(loan.interestRate, loan.interestPeriod) ?: "None"))
                            val repaid = loan.payments.sumOf { it.amount }
                            if (repaid > 0) add("Paid back so far" to formatMoney(repaid, t.currency))
                        }
                        t.loanPayments.forEach { p ->
                            val name = p.loan?.transaction?.title?.takeIf { it.isNotEmpty() } ?: p.loan?.title?.takeIf { it.isNotEmpty() } ?: "Loan"
                            add((if (p.loan?.direction == "LENT") "Repaid loan to" else "Repaid loan from") to "$name · ${formatMoney(p.amount, t.currency)}")
                        }
                    }
                    rows.forEachIndexed { i, (k, v) ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(k, color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(v, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }
                        if (i < rows.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                    }
                }
                val loanId = t.loan?.id ?: t.loanPayments.firstOrNull()?.loanId
                if (loanId != null) LinkButton(null, "View loan history") { closeSheet { onClose(); onOpenLoan(loanId) } }
                if (shared != null) {
                    shared.group?.let { g -> LinkButton("users", "Open group to change it") { closeSheet { onClose(); onOpenGroup(g.id) } } }
                } else if (canSplit) {
                    LinkButton("users", "Split with a group") { closeSheet { onClose(); onSplit(t.id) } }
                }

                if (shared == null) {
                    if (confirmDelete) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton("Cancel", { confirmDelete = false }, Modifier.weight(1f), enabled = !busy)
                            SecondaryButton(
                                if (busy) "Deleting…" else "Yes, delete",
                                {
                                    busy = true
                                    scope.launch {
                                        when (val r = container.repo.deleteTransaction(t.id)) {
                                            is SaveResult.Failed -> {
                                                busy = false
                                                Haptics.error(view)
                                                android.widget.Toast.makeText(context, r.message, android.widget.Toast.LENGTH_LONG).show()
                                            }
                                            else -> {
                                                busy = false
                                                Haptics.success(view)
                                                if (t.canBeRestored()) app.spent.ui.DeletedUndo.offer(t)
                                                else android.widget.Toast.makeText(context, "${t.title} deleted", android.widget.Toast.LENGTH_SHORT).show()
                                                closeSheet(onDeleted)
                                            }
                                        }
                                    }
                                },
                                Modifier.weight(1f),
                                destructive = true,
                                enabled = !busy,
                            )
                        }
                    } else {
                        // Until the full record has arrived these wait: editing a part-loaded one would lose its loan details.
                        Box(Modifier.alpha(if (fresh) 1f else 0.5f)) {
                            TxActions({ if (fresh) closeSheet { onEdit(t) } }, { if (fresh) closeSheet { onDuplicate(t) } }, { if (fresh) confirmDelete = true })
                        }
                    }
                }
            }
        }
    }
}

/**
 * Edit, Duplicate and Delete in one row, as on the website: three equal buttons with 8dp insides, except that a button
 * whose word needs more room than its share (Duplicate on a narrow phone) takes it from the other two, so no label wraps.
 */
@Composable
private fun TxActions(onEdit: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit) {
    val c = Spent.colors
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val style = androidx.compose.ui.text.TextStyle(fontFamily = app.spent.ui.theme.Inter, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val share = (maxWidth - 20.dp) / 3
        val need = with(density) { measurer.measure("Duplicate", style).size.width.toDp() } + 16.dp + 8.dp + 16.dp
        val dup = maxOf(share, need)
        val other = (maxWidth - 20.dp - dup) / 2
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ActionPill("Edit", "pencil", c.accent, c.textOnAccent, Modifier.width(other), onEdit)
            ActionPill("Duplicate", "copy", c.surface2, c.textPrimary, Modifier.width(dup), onDuplicate)
            ActionPill("Delete", null, c.expenseSubtle, c.expense, Modifier.width(other), onDelete)
        }
    }
}

@Composable
private fun ActionPill(text: String, icon: String?, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(52.dp).clip(RoundedCornerShape(18.dp)).background(bg).pressable(onClick, scaleTo = 0.97f).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) LucideIcon(icon, size = 16.dp, tint = fg, strokeWidth = 2.25f)
        Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = if (icon != null) 8.dp else 0.dp))
    }
}

/** The tinted full-width link under the details ("View loan history", "Split with a group"). */
@Composable
private fun LinkButton(icon: String?, label: String, onClick: () -> Unit) {
    val c = Spent.colors
    Row(
        Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(16.dp)).background(c.accentSubtle).pressable(onClick, scaleTo = 0.98f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) LucideIcon(icon, size = 16.dp, tint = c.accentHover, strokeWidth = 2.25f)
        Text(label, color = c.accentHover, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = if (icon != null) 8.dp else 0.dp))
    }
}
