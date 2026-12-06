package app.spent.ui.screens

import app.spent.ui.components.FitText
import app.spent.ui.components.RetryNote
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.LoadFailed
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import app.spent.data.ACCOUNT_TYPES
import app.spent.data.BANK_SUBTYPES
import app.spent.data.LoanSummary
import app.spent.data.LoansResponse
import app.spent.data.toMajor
import app.spent.data.toMinor
import app.spent.ui.components.BackHeader
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.HeroStats
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import app.spent.ui.theme.fadeUpOnAppear
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.Account
import app.spent.data.formatMoney
import app.spent.ui.components.EmptyState
import app.spent.ui.components.HeroCard
import app.spent.ui.components.IconChip
import app.spent.ui.components.Pill
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.ScreenTitle
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent

@Composable
fun AccountsScreen(container: AppContainer, onBack: () -> Unit, onOpenLoans: () -> Unit, onSeeAllTransactions: (String) -> Unit = {}, onOpenTransaction: (String) -> Unit) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.accounts.start() }
    val state by container.repo.accounts.state.collectAsStateWithLifecycle()
    val accounts = state.data
    var selected by remember { mutableStateOf<Account?>(null) }
    var editing by remember { mutableStateOf<Account?>(null) }
    var adding by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    var reordering by remember { mutableStateOf(false) }
    var order by remember { mutableStateOf<List<Account>>(emptyList()) }
    val scope = rememberCoroutineScope()
    val boot by container.repo.bootstrap.state.collectAsStateWithLifecycle()
    val reserves = boot.data?.goalReserves ?: emptyMap()
    LaunchedEffect(Unit) { container.repo.loans.start() }
    val loans by container.repo.loans.state.collectAsStateWithLifecycle()

    LazyColumn(
        Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "head") {
            BackHeader("Accounts", onBack, Modifier.statusBarsPadding().padding(top = 20.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (reordering) {
                        PrimaryButton("Done", { reordering = false }, icon = "check")
                    } else {
                        if ((accounts?.count { !it.isArchived } ?: 0) > 1) SquareIconButton("arrow-up-down", "Reorder accounts", { reordering = true; order = emptyList() })
                        SquareIconButton("plus", "Add an account", { adding = true }, filled = true)
                    }
                }
            }
        }
        if (state.stale) {
            item(key = "stale") { StaleBanner(state.offline, state.refreshing, { container.repo.accounts.refresh() }, Modifier.padding(horizontal = 20.dp)) }
        }
        if (state.failed) {
            item(key = "failed") { LoadFailed(state.error, { container.repo.accounts.refresh() }) }
        } else if (accounts == null) {
            items(4, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(84.dp)) }
        } else if (accounts.isEmpty()) {
            item {
                EmptyState("wallet", "No accounts yet", "Add your bank account with today's balance, a credit card, or cash in hand.") {
                    PrimaryButton("Add an account", { adding = true }, Modifier.padding(horizontal = 20.dp), icon = "plus")
                }
            }
        } else {
            val currency = container.userCurrency()
            val active = accounts.filter { !it.isArchived }
            val archived = accounts.filter { it.isArchived }
            val assets = active.filter { it.currency == currency && it.type != "CREDIT_CARD" }.sumOf { it.balance ?: it.startingBalance }
            val owed = active.filter { it.currency == currency && it.type == "CREDIT_CARD" }.sumOf { maxOf(0L, -(it.balance ?: it.startingBalance)) }
            if (!reordering) item(key = "net") {
                Column(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.heroBrush).padding(24.dp),
                ) {
                    Text("Net worth", color = c.heroTextSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    FitText(formatMoney(app.spent.ui.theme.animatedAmount("accounts.net", (assets - owed).toDouble()).roundToLong(), currency), c.heroText, 44.sp, FontWeight.ExtraBold, Modifier.padding(top = 8.dp), letterSpacing = (-1.3).sp)
                    HeroStats("Assets" to formatMoney(assets, currency), "Owed" to formatMoney(owed, currency), modifier = Modifier.padding(top = 14.dp))
                    if (active.any { it.currency != currency }) {
                        Text("Other-currency accounts are not included above.", color = c.heroTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 12.dp))
                    }
                }
            }
            if (reordering) {
                if (order.isEmpty()) order = active
                fun move(i: Int, d: Int) {
                    order = order.toMutableList().also { l -> l.add(i + d, l.removeAt(i)) }
                    scope.launch { container.repo.act("reorderAccountsAction", order.map { it.id }) }
                }
                itemsIndexed(order, key = { _, a -> "o-" + a.id }) { i, a ->
                    AccountCard(a, reserves[a.id]?.reserved, onClick = {}, index = i, reorder = ReorderControls(
                        up = if (i > 0) ({ move(i, -1) }) else null,
                        down = if (i < order.size - 1) ({ move(i, 1) }) else null,
                    ))
                }
                return@LazyColumn
            }
            val groups = listOf("Cash & bank" to active.filter { it.type != "CREDIT_CARD" }, "Credit" to active.filter { it.type == "CREDIT_CARD" })
            groups.filter { it.second.isNotEmpty() }.forEach { (title, list) ->
                item(key = "g-$title") {
                    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel(title, Modifier.padding(horizontal = 24.dp))
                        list.forEachIndexed { i, a -> AccountCard(a, reserves[a.id]?.reserved, onClick = { selected = a }, index = i) }
                    }
                }
            }
            item(key = "loans") {
                Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Loans", Modifier.padding(horizontal = 24.dp))
                    if (loans.failed) RetryNote("Couldn't load your loans.", { container.repo.loans.refresh() }, Modifier.padding(horizontal = 20.dp))
                    else LoansCard(loans.data, currency, onOpenLoans)
                }
            }
            if (archived.isNotEmpty()) {
                item(key = "archived-toggle") {
                    Text(
                        if (showArchived) "Hide archived" else "Show archived (${archived.size})",
                        color = c.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp).padding(top = 8.dp).pressable({ showArchived = !showArchived }, scaleTo = 0.95f).padding(12.dp),
                    )
                }
                if (showArchived) itemsIndexed(archived, key = { _, a -> "a-" + a.id }) { i, a -> AccountCard(a, reserves[a.id]?.reserved, onClick = { selected = a }, index = i) }
            }
        }
    }

    selected?.let { a ->
        AccountDetailSheet(
            container,
            a,
            onClose = { selected = null },
            onEdit = { editing = a; selected = null },
            onOpenTransaction = { selected = null; onOpenTransaction(it) },
            onChanged = { selected = null },
            onSeeAll = { id -> selected = null; onSeeAllTransactions(id) },
        )
    }
    editing?.let { a -> AccountFormSheet(container, a, onClose = { editing = null }, onSaved = { editing = null }) }
    if (adding) AccountFormSheet(container, null, onClose = { adding = false }, onSaved = { adding = false })
}

class ReorderControls(val up: (() -> Unit)?, val down: (() -> Unit)?)

@Composable
private fun AccountCard(a: Account, held: Long?, onClick: () -> Unit, index: Int = 0, reorder: ReorderControls? = null) {
    val c = Spent.colors
    val typeLabel = ACCOUNT_TYPES.firstOrNull { it.value == a.type }?.label ?: a.type
    val credit = a.type == "CREDIT_CARD"
    val limit = a.creditLimit
    val hasLimit = credit && limit != null
    val bankLabel = if (a.type == "BANK") BANK_SUBTYPES.firstOrNull { it.value == a.bankSubtype }?.label else null
    val subtitle = when {
        hasLimit -> "$typeLabel · Limit ${formatMoney(limit!!, a.currency)}"
        bankLabel != null -> "$bankLabel account"
        else -> typeLabel
    } + (a.last4?.takeIf { it.isNotBlank() }?.let { " · ••$it" } ?: "") + if (a.isArchived) " · Archived" else ""
    val balance = a.balance ?: a.startingBalance
    val pct = if (hasLimit && limit!! > 0) ((-balance).toDouble() / limit * 100).coerceIn(0.0, 100.0) else 0.0
    SurfaceCard(Modifier.fadeUpOnAppear(index).padding(horizontal = 20.dp).alpha(if (a.isArchived) 0.6f else 1f), onClick = if (reorder == null) onClick else null) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconChip(a.icon, a.color, size = 52.dp)
                Column(Modifier.weight(1f)) {
                    Text(a.name, color = c.textPrimary, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (reorder != null) {
                    Column {
                        ReorderArrow("chevron-up", reorder.up)
                        ReorderArrow("chevron-down", reorder.down)
                    }
                } else {
                    Text(formatMoney(balance, a.currency), color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            if ((held ?: 0) > 0 && reorder == null) {
                Text("${formatMoney(held!!, a.currency)} set aside for goals", color = c.accentHover, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
            }
            if (hasLimit && reorder == null) {
                Column(Modifier.padding(top = 12.dp)) {
                    ProgressBar((pct / 100).toFloat(), over = pct >= 90)
                    Text("${pct.roundToInt()}% of ${formatMoney(limit!!, a.currency)} limit used", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun ReorderArrow(icon: String, onClick: (() -> Unit)?) {
    val c = Spent.colors
    Box(
        Modifier.size(28.dp).clip(CircleShape).alpha(if (onClick == null) 0.3f else 1f).then(if (onClick != null) Modifier.pressable(onClick, scaleTo = 0.85f) else Modifier),
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, size = 16.dp, tint = c.textSecondary) }
}

/** The card that opens Loans: how many are open, and what you are owed and owe. */
@Composable
private fun LoansCard(data: LoansResponse?, currency: String, onOpen: () -> Unit) {
    val c = Spent.colors
    val loans = data?.loans ?: emptyList()
    val rates = data?.rates ?: emptyMap()
    val open = loans.filter { it.state.status == "OPEN" }
    fun worth(l: LoanSummary): Long? = when {
        l.currency == currency -> l.state.outstanding
        rates[l.currency] != null -> toMinor(toMajor(l.state.outstanding, l.currency) * rates[l.currency]!!, currency)
        else -> null
    }
    val owedToYou = open.filter { it.direction == "LENT" }.sumOf { worth(it) ?: 0 }
    val youOwe = open.filter { it.direction == "BORROWED" }.sumOf { worth(it) ?: 0 }
    SurfaceCard(Modifier.padding(horizontal = 20.dp), onClick = onOpen) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.accentSubtle), contentAlignment = Alignment.Center) { LucideIcon("handshake", size = 22.dp, tint = c.accentHover) }
                Column(Modifier.weight(1f)) {
                    Text("Loans", color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    if (loans.isNotEmpty()) Text("${open.size} open · ${loans.size - open.size} closed", color = c.textSecondary, fontSize = 12.sp)
                }
                LucideIcon("chevron-right", size = 18.dp, tint = c.textSecondary)
            }
            if (loans.isNotEmpty()) {
                Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(1.dp).background(c.divider))
                Row(Modifier.padding(top = 14.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("You are owed", color = c.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(formatMoney(owedToYou, currency, 0), color = c.income, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("You owe", color = c.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(formatMoney(youOwe, currency, 0), color = c.expense, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
