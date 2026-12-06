package app.spent.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.data.Transaction
import app.spent.data.fmtDay
import app.spent.data.formatMoney
import app.spent.ui.theme.Spent
import app.spent.ui.theme.swatchFor
import java.time.LocalDate
import kotlin.math.abs

/** "₹1L", "₹25K": short money for chart axes. Indian currencies group by lakh/crore, the rest by K/M. */
fun compactMoney(minor: Long, currency: String): String {
    val major = abs(minor) / 100.0
    val symbol = app.spent.data.currencySymbol(currency)
    val body = if (currency == "INR") {
        when {
            major >= 1e7 -> "${trim(major / 1e7)}Cr"
            major >= 1e5 -> "${trim(major / 1e5)}L"
            major >= 1e3 -> "${trim(major / 1e3)}K"
            else -> trim(major)
        }
    } else {
        when {
            major >= 1e6 -> "${trim(major / 1e6)}M"
            major >= 1e3 -> "${trim(major / 1e3)}K"
            else -> trim(major)
        }
    }
    return symbol + body
}

private fun trim(v: Double): String = if (v == v.toLong().toDouble()) v.toLong().toString() else "%.1f".format(v)

fun dayHeading(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "TODAY"
    today.minusDays(1) -> "YESTERDAY"
    else -> date.fmtDay()
}

/** A set of transactions (one day, one list) in a single card. */
@Composable
fun TransactionCard(
    items: List<Transaction>,
    modifier: Modifier = Modifier,
    balanceAfter: (Transaction) -> Long? = { null },
    onOpen: (Transaction) -> Unit,
) {
    Column(modifier.fillMaxWidth().card(RoundedCornerShape(24.dp))) {
        items.forEachIndexed { i, tx ->
            if (i > 0) RowDivider(16.dp)
            TransactionItem(tx, balanceAfter(tx)) { onOpen(tx) }
        }
    }
}

/** One tappable transaction inside a card. */
@Composable
fun TransactionItem(tx: Transaction, balanceAfter: Long? = null, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().pressable({ app.spent.data.TxPreview.remember(tx, balanceAfter); onClick() }, scaleTo = 0.985f).padding(horizontal = 16.dp, vertical = 12.dp)) {
        TransactionLine(tx, balanceAfter)
    }
}

@Composable
private fun TransactionLine(tx: Transaction, balanceAfter: Long?) {
    val c = Spent.colors
    val transfer = tx.type == "TRANSFER"
    val sign = when (tx.type) {
        "EXPENSE" -> -1
        "INCOME" -> 1
        else -> 0
    }
    val subtitle = if (transfer) "${tx.account?.name.orEmpty()} → ${tx.transferToAccount?.name.orEmpty()}" else "${tx.category?.name ?: "Uncategorized"} · ${tx.account?.name.orEmpty()}"
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (transfer) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon("arrow-left-right", size = 24.dp, tint = c.info) }
        } else {
            IconChip(tx.category?.icon ?: "circle", tx.category?.color ?: "slate", size = 52.dp)
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tx.title, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (tx.status == "UPCOMING") LucideIcon("clock", size = 12.dp, tint = c.warning)
                if (tx.loan != null || tx.loanPayments.isNotEmpty()) LucideIcon("handshake", size = 12.dp, tint = c.accent)
            }
            Text(subtitle, color = c.textSecondary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                formatMoney(tx.amount * if (sign == 0) 1 else sign, tx.currency, signed = sign > 0),
                color = if (sign > 0) c.income else c.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.alpha(if (tx.status == "UPCOMING") 0.6f else 1f),
            )
            if (balanceAfter != null) Text(formatMoney(balanceAfter, tx.currency), color = c.textSecondary.copy(alpha = 0.85f), fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp), maxLines = 1)
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    val c = Spent.colors
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) Text(action, color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.pressable(onAction, scaleTo = 0.92f).padding(4.dp))
    }
}

@Composable
fun DayHeading(text: String, total: String? = null, modifier: Modifier = Modifier) {
    val c = Spent.colors
    Row(modifier.fillMaxWidth().padding(horizontal = 24.dp).height(20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = c.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp, modifier = Modifier.weight(1f))
        if (total != null) Text(total, color = c.textSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}
