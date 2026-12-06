package app.spent.ui.screens

import app.spent.ui.components.closeSheet
import app.spent.ui.components.HeroStats
import androidx.compose.animation.animateContentSize
import app.spent.ui.components.card
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.LoadFailed
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.data.GroupDetail
import app.spent.data.GroupExpense
import app.spent.data.GroupListItem
import app.spent.data.GroupSettlement
import app.spent.data.SplitEntry
import app.spent.data.SplitResult
import app.spent.data.actForId
import app.spent.data.computeShares
import app.spent.data.dateLong
import app.spent.data.dateShort
import app.spent.data.formatMoney
import app.spent.data.friendlyMessage
import app.spent.data.loadCatching
import app.spent.data.plainAmount
import app.spent.data.queryGroup
import app.spent.data.queryGroups
import app.spent.data.toIsoStart
import app.spent.data.toLocalDate
import app.spent.data.toMinor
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
import app.spent.ui.components.SelectChip
import app.spent.ui.components.SelectField
import app.spent.ui.components.SheetTitleRow
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SlidingTabs
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.SpentSwitch
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.pressable
import app.spent.ui.components.sanitizeAmount
import app.spent.ui.theme.Inter
import app.spent.ui.theme.Spent
import app.spent.ui.theme.fadeUpOnAppear
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

// The website's /groups (list) and /groups/[id] (expenses, balances, settle up, members).

private val GROUP_CURRENCIES = listOf(
    "USD" to "US Dollar", "EUR" to "Euro", "GBP" to "British Pound", "INR" to "Indian Rupee", "JPY" to "Japanese Yen",
    "CAD" to "Canadian Dollar", "AUD" to "Australian Dollar", "CHF" to "Swiss Franc", "CNY" to "Chinese Yuan", "SGD" to "Singapore Dollar",
    "AED" to "UAE Dirham", "BRL" to "Brazilian Real", "MXN" to "Mexican Peso", "ZAR" to "South African Rand", "KRW" to "South Korean Won",
)

private fun numText(d: Double): String = BigDecimal(d).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

@Composable
private fun GroupCard(group: GroupListItem, index: Int = 0, onOpen: () -> Unit) {
    val c = Spent.colors
    val owed = group.youNet > 0
    val owe = group.youNet < 0
    SurfaceCard(Modifier.fillMaxWidth().fadeUpOnAppear(index), onClick = onOpen, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            GradientTile(52.dp) { LucideIcon("users", size = 24.dp, tint = c.textOnAccent) }
            Column(Modifier.weight(1f)) {
                Text(group.name, color = c.textPrimary, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(group.memberNames.joinToString(", "), color = c.textSecondary, fontSize = 13.sp, lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (owed) "You are owed" else if (owe) "You owe" else if (group.expenseCount > 0) "Settled up" else "No expenses",
                    color = c.textSecondary, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
                )
                if (owed || owe) {
                    Text(formatMoney(kotlin.math.abs(group.youNet), group.currency), color = if (owed) c.income else c.expense, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            LucideIcon("chevron-right", size = 18.dp, tint = c.textSecondary)
        }
    }
}

/** Groups list: shown inside the Transactions tab when "Groups" is chosen. */
@Composable
fun GroupsListScreen(container: AppContainer, onBack: () -> Unit, onView: (String) -> Unit, onOpenGroup: (String) -> Unit) {
    val c = Spent.colors
    var groups by remember { mutableStateOf<List<GroupListItem>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    val currency = container.userCurrency()
    var offline by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val tick by container.repo.tick.collectAsStateWithLifecycle()

    LaunchedEffect(attempt, tick) {
        loadCatching { container.api.queryGroups() }
            .onSuccess { groups = it; error = null }
            .onFailure { error = it.friendlyMessage(); offline = (it as? app.spent.core.ApiException)?.isNetwork == true }
    }

    val all = groups ?: emptyList()
    val live = all.filter { !it.archived }
    val archived = all.filter { it.archived }

    LazyColumn(
        Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "head") {
            Column(Modifier.statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                BackHeader("Transactions", onBack, Modifier.padding(top = 20.dp))
                PartyTabs("groups", onView, Modifier.padding(horizontal = 20.dp))
            }
        }
        if (groups != null && error != null) {
            item(key = "stale") { StaleBanner(offline, false, { attempt++ }, Modifier.padding(horizontal = 20.dp)) }
        }
        if (groups == null && error == null) {
            items(4, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(80.dp)) }
        } else if (groups == null) {
            item(key = "err") { LoadFailed(error, { error = null; attempt++ }) }
        } else if (all.isEmpty()) {
            item(key = "empty") {
                EmptyState("users", "No groups yet", "Split a trip, a flat or a dinner. Only names are needed.") {
                    PartyPillButton("New group", "plus", true, { creating = true }, Modifier.padding(horizontal = 16.dp))
                }
            }
        } else {
            item(key = "live") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        live.forEachIndexed { i, g -> GroupCard(g, i) { onOpenGroup(g.id) } }
                    }
                    if (archived.isNotEmpty()) {
                        Column {
                            PartySectionLabel("Archived")
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                archived.forEachIndexed { i, g -> GroupCard(g, i) { onOpenGroup(g.id) } }
                            }
                        }
                    }
                }
            }
            item(key = "new") {
                Row(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).dashedBorder(c.borderStrong).pressable({ creating = true }, scaleTo = 0.985f).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon("plus", size = 22.dp, tint = c.accentHover, strokeWidth = 2.25f) }
                    Column {
                        Text("New group", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Names only. Nobody has to install anything.", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }

    if (creating) NewGroupSheet(container, currency, onClose = { creating = false }, onCreated = { id -> creating = false; onOpenGroup(id) })
}

@Composable
private fun NewGroupSheet(container: AppContainer, currency: String, onClose: () -> Unit, onCreated: (String) -> Unit) {
    val c = Spent.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf(currency) }
    var person by remember { mutableStateOf("") }
    var people by remember { mutableStateOf<List<String>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun addPerson() {
        val n = person.trim()
        if (n.isEmpty()) return
        if (n.equals("you", ignoreCase = true) || people.any { it.equals(n, ignoreCase = true) }) {
            error = "Each person needs a different name"
            return
        }
        error = null
        people = people + n
        person = ""
    }

    FormSheet(
        "New group",
        onClose,
        onSave = {
            error = null
            if (name.isBlank()) { error = "Enter a group name"; return@FormSheet }
            // A name typed but not added yet still counts.
            val pending = person.trim()
            val everyone = if (pending.isNotEmpty() && people.none { it.equals(pending, ignoreCase = true) }) people + pending else people
            saving = true
            scope.launch {
                val (problem, id) = container.repo.actForId("createGroupAction", mapOf("name" to name, "currency" to code, "members" to everyone))
                saving = false
                if (problem != null || id == null) {
                    error = problem ?: "Could not create the group"
                } else {
                    toast(context, "Group created")
                    onCreated(id)
                }
            }
        },
        saveLabel = "Create group",
        saving = saving,
        error = error,
        height = 560,
    ) {
        PillField("Group name", name, { name = it }, placeholder = "e.g. Goa trip, Flat")
        SelectField("Currency", GROUP_CURRENCIES.firstOrNull { it.first == code }?.let { "${it.first} — ${it.second}" }, GROUP_CURRENCIES.map { it.first to "${it.first} — ${it.second}" }, { code = it })
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Who is in it")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PillField(null, person, { person = it }, Modifier.weight(1f), placeholder = "Add a name", onImeAction = { addPerson() })
                Box(Modifier.size(52.dp).card(RoundedCornerShape(18.dp)).pressable({ addPerson() }, scaleTo = 0.92f), contentAlignment = Alignment.Center) {
                    LucideIcon("plus", size = 18.dp, tint = c.textPrimary, strokeWidth = 2.25f)
                }
            }
            ChipFlow(Modifier.padding(top = 2.dp)) {
                Box(Modifier.height(36.dp).clip(CircleShape).background(c.accentSubtle).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text("You", color = c.accentHover, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                people.forEach { p ->
                    Row(
                        Modifier.height(36.dp).card(CircleShape).padding(start = 14.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(p, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Box(Modifier.size(24.dp).clip(CircleShape).background(c.surface3).pressable({ people = people.filter { it != p } }, scaleTo = 0.9f), contentAlignment = Alignment.Center) {
                            LucideIcon("x", size = 13.dp, tint = c.textSecondary, strokeWidth = 2.5f)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- one group

private data class FeedItem(val at: LocalDate, val expense: GroupExpense? = null, val settlement: GroupSettlement? = null)

private data class SettlePrefill(val from: String, val to: String, val amount: Long)

@Composable
fun GroupDetailScreen(container: AppContainer, groupId: String, onBack: () -> Unit) {
    val c = Spent.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var group by remember { mutableStateOf<GroupDetail?>(null) }
    var missing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var version by remember { mutableIntStateOf(0) }
    var tab by remember { mutableStateOf("expenses") }
    var expenseOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<GroupExpense?>(null) }
    var settleOpen by remember { mutableStateOf(false) }
    var prefill by remember { mutableStateOf<SettlePrefill?>(null) }
    var manage by remember { mutableStateOf(false) }
    var removeSettlement by remember { mutableStateOf<GroupSettlement?>(null) }
    var busy by remember { mutableStateOf(false) }
    val boot = bootstrapData(container)
    var offline by remember { mutableStateOf(false) }
    val tick by container.repo.tick.collectAsStateWithLifecycle()

    LaunchedEffect(version, tick) {
        loadCatching { container.api.queryGroup(groupId) }
            .onSuccess { group = it; missing = it == null; error = null }
            .onFailure { error = it.friendlyMessage(); offline = (it as? app.spent.core.ApiException)?.isNetwork == true }
    }

    val g = group
    if (g == null) {
        Column(Modifier.fillMaxSize().background(c.bg).statusBarsPadding().padding(top = 20.dp)) {
            BackHeader(if (missing) "Group not found" else "", onBack)
            if (missing) EmptyState("users", "Group not found", "This group does not exist any more.")
            else if (error != null) LoadFailed(error, { error = null; version++ })
            else Column(Modifier.padding(horizontal = 20.dp).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Skeleton(Modifier.fillMaxWidth().height(120.dp))
                Skeleton(Modifier.fillMaxWidth().height(60.dp))
            }
        }
        return
    }

    val cur = g.currency
    val active = g.members.filter { !it.removed }
    val yourShareTotal = g.expenses.sumOf { it.yourShare }
    val feed = remember(g) {
        (g.expenses.map { FeedItem(it.date.toLocalDate(), expense = it) } + g.settlements.map { FeedItem(it.date.toLocalDate(), settlement = it) })
            .sortedByDescending { it.at }
    }
    val net = g.youNet
    val accounts = remember(boot) { boot?.accounts.orEmpty().filter { !it.isArchived } }
    val categories = remember(boot) { boot?.expenseCategories.orEmpty().filter { !it.isArchived } }

    LazyColumn(
        Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "head") {
            BackHeader(g.name, onBack, Modifier.statusBarsPadding().padding(top = 20.dp)) { SquareIconButton("ellipsis", "Group options", { manage = true }) }
        }
        if (error != null) item(key = "stale") { StaleBanner(offline, false, { version++ }, Modifier.padding(horizontal = 20.dp)) }
        item(key = "hero") {
            Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.heroBrush).padding(horizontal = 24.dp, vertical = 20.dp)) {
                Text(
                    if (net > 0) "You are owed" else if (net < 0) "You owe" else if (g.expenses.isNotEmpty()) "All settled up" else "Nothing yet",
                    color = c.heroTextSecondary, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold,
                )
                Text(
                    formatMoney(kotlin.math.abs(net), cur),
                    color = c.heroText, fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp, modifier = Modifier.padding(top = 4.dp),
                )
                HeroStats("Group spent" to formatMoney(g.totalSpent, cur, 0), "Your share" to formatMoney(yourShareTotal, cur, 0), modifier = Modifier.padding(top = 12.dp))
            }
        }
        item(key = "actions") {
            Box(Modifier.padding(horizontal = 20.dp)) {
                if (!g.archived) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PartyPillButton("Add expense", "plus", true, { editing = null; expenseOpen = true }, Modifier.weight(1f), circle = false)
                        PartyPillButton("Settle up", "hand-coins", false, { prefill = null; settleOpen = true }, Modifier.weight(1f), enabled = active.size >= 2, circle = false)
                    }
                } else {
                    Text(
                        "This group is archived. Restore it from the menu to add to it.",
                        color = c.textSecondary, fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth().card(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
        item(key = "tabs") {
            SlidingTabs(listOf("expenses" to "Expenses", "balances" to "Balances"), tab, { tab = it }, Modifier.padding(horizontal = 20.dp))
        }
        if (tab == "expenses") {
            if (feed.isEmpty()) {
                item(key = "none") { EmptyState("receipt", "No expenses yet", "Add the first one and everyone's share is worked out.") }
            } else {
                item(key = "feed") {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        feed.forEach { item ->
                            val e = item.expense
                            val s = item.settlement
                            if (e != null) {
                                ExpenseCard(e, cur) { if (!g.archived) { editing = e; expenseOpen = true } }
                            } else if (s != null) {
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.accentSubtle).pressable({ if (!g.archived) removeSettlement = s }, scaleTo = 0.985f).padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon("hand-coins", size = 20.dp, tint = c.accentHover) }
                                    Column(Modifier.weight(1f)) {
                                        Text("${s.fromName} paid ${s.toName}", color = c.textPrimary, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(s.date.dateLong() + if (!s.note.isNullOrBlank()) " · ${s.note}" else "", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                                    }
                                    Text(formatMoney(s.amount, cur), color = c.accentHover, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "balances") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp))) {
                        active.forEachIndexed { i, m ->
                            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PartyAvatar(m.name, m.id, size = 40.dp)
                                Text(m.name, color = c.textPrimary, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text(
                                    if (m.net > 0) "gets back ${formatMoney(m.net, cur)}" else if (m.net < 0) "owes ${formatMoney(-m.net, cur)}" else "settled",
                                    color = if (m.net > 0) c.income else if (m.net < 0) c.expense else c.textSecondary,
                                    fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.End,
                                )
                            }
                        }
                    }
                    if (g.transfers.isNotEmpty()) {
                        Column {
                            PartySectionLabel("Fewest payments to settle")
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                g.transfers.forEach { t ->
                                    Row(
                                        Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(t.fromName, color = c.textPrimary, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                LucideIcon("arrow-right", size = 14.dp, tint = c.textSecondary)
                                                Text(t.toName, color = c.textPrimary, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                            Text(formatMoney(t.amount, cur), color = c.textPrimary, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                        if (!g.archived) {
                                            Box(
                                                Modifier.height(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3).pressable({ prefill = SettlePrefill(t.from, t.to, t.amount); settleOpen = true }, scaleTo = 0.95f).padding(horizontal = 16.dp),
                                                contentAlignment = Alignment.Center,
                                            ) { Text("Record", color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (g.transfers.isEmpty() && g.expenses.isNotEmpty()) {
                        Text("Everyone is square.", color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }

    if (expenseOpen) {
        ExpenseSheet(container, g, editing, accounts, categories, onClose = { expenseOpen = false }, onDone = { version++ })
    }
    if (settleOpen) {
        SettleSheet(container, g, prefill, onClose = { settleOpen = false }, onDone = { version++ })
    }
    if (manage) {
        ManageSheet(container, g, onClose = { manage = false }, onChanged = { version++ }, onDeleted = { manage = false; onBack() })
    }
    removeSettlement?.let { s ->
        ConfirmDialog(
            title = "Remove this payment?",
            description = "${s.fromName} paid ${s.toName} ${formatMoney(s.amount, cur)}. Balances go back.",
            confirmLabel = "Remove",
            destructive = true,
            busy = busy,
            onConfirm = {
                busy = true
                scope.launch {
                    val problem = container.repo.act("deleteSettlementAction", s.id)
                    busy = false
                    removeSettlement = null
                    if (problem != null) toast(context, problem) else { toast(context, "Payment removed"); version++ }
                }
            },
            onDismiss = { removeSettlement = null },
        )
    }
}

@Composable
private fun ExpenseCard(expense: GroupExpense, currency: String, onOpen: () -> Unit) {
    val c = Spent.colors
    val n = expense.yourNet
    SurfaceCard(Modifier.fillMaxWidth(), onClick = onOpen, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon("receipt", size = 20.dp, tint = c.accentHover) }
            Column(Modifier.weight(1f)) {
                Text(expense.title, color = c.textPrimary, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${expense.paidByName} paid ${formatMoney(expense.total, currency)} · ${expense.date.dateShort()}", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (n > 0) "You lent" else if (n < 0) "You owe" else if (expense.yourShare == 0L) "Not in it" else "Even",
                    color = c.textSecondary, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
                )
                if (n != 0L) Text(formatMoney(kotlin.math.abs(n), currency), color = if (n > 0) c.income else c.expense, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

// ---------------------------------------------------------------- sheets

@Composable
private fun CenterChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Spent.colors
    Box(
        modifier.height(40.dp).card(CircleShape, if (selected) c.accentSubtle else c.surface2)
            .border(2.dp, if (selected) c.accent else Color.Transparent, CircleShape).pressable(onClick).padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = if (selected) c.accentHover else c.textPrimary, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1) }
}

private val SPLIT_TYPES = listOf("EQUAL" to "Equally", "EXACT" to "Exact", "PERCENT" to "Percent", "SHARES" to "Shares")

/** A saved expense being shared with a group (the web's FromTransaction). */
internal data class FromTransaction(val id: String, val title: String, val amount: Long, val date: String)

/**
 * Add or edit a group expense. [fromTransaction] turns a transaction you already saved into the shared expense:
 * its amount is fixed and it was paid by you. With [sheet] false the form is drawn inside a sheet of the caller's
 * (the "Split with a group" sheet), with [headerExtra] under the title.
 */
@Composable
internal fun ExpenseSheet(
    container: AppContainer,
    group: GroupDetail,
    expense: GroupExpense?,
    accounts: List<app.spent.data.Account>,
    categories: List<app.spent.data.Category>,
    onClose: () -> Unit,
    onDone: () -> Unit,
    fromTransaction: FromTransaction? = null,
    sheet: Boolean = true,
    headerExtra: @Composable () -> Unit = {},
) {
    val c = Spent.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currency = group.currency
    val active = group.members.filter { !it.removed }
    val editing = expense != null
    val linked = expense?.transactionId != null || fromTransaction != null

    var title by remember { mutableStateOf(expense?.title ?: fromTransaction?.title ?: "") }
    var amount by remember { mutableStateOf(expense?.let { plainAmount(it.total, currency) } ?: fromTransaction?.let { plainAmount(it.amount, currency) } ?: "") }
    var date by remember { mutableStateOf(expense?.date?.toLocalDate() ?: fromTransaction?.date?.toLocalDate() ?: LocalDate.now()) }
    var paidById by remember { mutableStateOf(expense?.paidById ?: group.youId) }
    var type by remember { mutableStateOf(expense?.splitType ?: "EQUAL") }
    var included by remember { mutableStateOf(expense?.shares?.map { it.memberId }?.toSet() ?: active.map { it.id }.toSet()) }
    val values = remember {
        mutableStateMapOf<String, String>().also { map ->
            if (expense != null) for (s in expense.shares) {
                map[s.memberId] = when (expense.splitType) {
                    "EXACT" -> plainAmount(s.owed, currency)
                    "EQUAL" -> ""
                    else -> s.input?.let { numText(it) } ?: ""
                }
            }
        }
    }
    var note by remember { mutableStateOf(expense?.note ?: "") }
    val matching = accounts.filter { it.currency == currency }
    var accountOn by remember { mutableStateOf(!editing && fromTransaction == null && matching.isNotEmpty()) }
    var accountId by remember { mutableStateOf(matching.firstOrNull()?.id ?: "") }
    var categoryId by remember {
        mutableStateOf(categories.firstOrNull { Regex("din|food|eat|restaurant", RegexOption.IGNORE_CASE).containsMatchIn(it.name) }?.id ?: categories.firstOrNull()?.id ?: "")
    }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    val youPay = paidById == group.youId
    val totalMinor = if (fromTransaction != null) fromTransaction.amount else if (amount.isNotEmpty()) toMinor(amount.toDoubleOrNull() ?: 0.0, currency) else 0L
    val entries = active.filter { it.id in included }.map { m ->
        val n = values[m.id]?.toDoubleOrNull() ?: 0.0
        SplitEntry(m.id, if (type == "EXACT") toMinor(n, currency).toDouble() else if (type == "EQUAL") null else n)
    }
    val result = if (totalMinor > 0) computeShares(totalMinor, type, entries, paidById) else null
    val owedBy = (result as? SplitResult.Ok)?.shares?.toMap() ?: emptyMap()
    val problem = (result as? SplitResult.Bad)?.error
    val assigned = if (type == "EXACT") entries.sumOf { it.value ?: 0.0 }.toLong() else 0L

    fun toggle(id: String) {
        if (id in included) {
            if (included.size == 1) return
            included = included - id
        } else {
            included = included + id
        }
    }

    fun chooseType(next: String) {
        type = next
        error = null
        val ids = active.filter { it.id in included }.map { it.id }
        values.clear()
        if (next == "PERCENT") {
            val base = Math.floor(10000.0 / ids.size) / 100
            ids.forEachIndexed { i, id -> values[id] = if (i == ids.size - 1) numText(Math.round((100 - base * (ids.size - 1)) * 100) / 100.0) else numText(base) }
        } else if (next == "SHARES") {
            ids.forEach { values[it] = "1" }
        }
    }

    val hint: String? = when {
        type == "EQUAL" && result is SplitResult.Ok && totalMinor > 0 -> {
            val amounts = result.shares.map { it.second }.toSet()
            if (amounts.size == 1) "Each owes ${formatMoney(amounts.first(), currency)}" else "About ${formatMoney(totalMinor / result.shares.size, currency)} each, the extra paise go to the payer first"
        }
        type == "EXACT" && totalMinor > 0 -> if (assigned == totalMinor) "All of it is assigned" else "${formatMoney(kotlin.math.abs(totalMinor - assigned), currency)} ${if (totalMinor > assigned) "left to assign" else "too much"}"
        type == "PERCENT" -> "${numText(entries.sumOf { it.value ?: 0.0 })}% of 100%"
        else -> null
    }

    fun submit() {
        error = null
        if (title.isBlank()) { error = "Enter what it was for"; return }
        if (totalMinor <= 0) { error = "Enter an amount above 0"; return }
        if (problem != null) { error = problem; return }
        saving = true
        val payload = mutableMapOf<String, Any?>(
            "groupId" to group.id,
            "title" to title,
            "amount" to (amount.toDoubleOrNull() ?: 0.0),
            "date" to date.toIsoStart(),
            "paidById" to paidById,
            "splitType" to type,
            "entries" to entries.map { en ->
                val value: Double? = when (type) {
                    "EXACT" -> values[en.memberId]?.toDoubleOrNull() ?: 0.0
                    "EQUAL" -> null
                    else -> en.value
                }
                if (value == null) mapOf("memberId" to en.memberId) else mapOf("memberId" to en.memberId, "value" to value)
            },
        )
        if (note.isNotBlank()) payload["note"] = note.trim()
        if (fromTransaction != null) payload["fromTransactionId"] = fromTransaction.id
        scope.launch {
            val problemText = if (expense != null) {
                container.repo.act("updateExpenseAction", expense.id, payload)
            } else {
                if (accountOn && youPay && fromTransaction == null) {
                    payload["accountId"] = accountId
                    payload["categoryId"] = categoryId
                }
                container.repo.act("createExpenseAction", payload)
            }
            saving = false
            if (problemText != null) {
                error = problemText
            } else {
                toast(context, if (editing) "Expense updated" else if (fromTransaction != null) "Split with ${group.name}" else "Expense added")
                closeSheet(onClose)
                onDone()
            }
        }
    }

    val body: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().animateContentSize()) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SheetTitleRow(if (editing) "Edit expense" else if (fromTransaction != null) "Split with a group" else "Add expense", onClose)
                headerExtra()
                PillField("What was it for", title, { title = it }, placeholder = "e.g. Dinner")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PillField("Amount ($currency)", amount, { if (fromTransaction == null) amount = sanitizeAmount(it, currency) }, Modifier.weight(1f).alpha(if (fromTransaction != null) 0.5f else 1f), placeholder = "0.00", keyboardType = KeyboardType.Decimal)
                    DateField("Date", date, { date = it }, Modifier.weight(1f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Paid by")
                    ChipFlow {
                        active.forEach { m ->
                            SelectChip(m.name, paidById == m.id, { if (!linked) paidById = m.id }, Modifier.alpha(if (linked && paidById != m.id) 0.4f else 1f))
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Split")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SPLIT_TYPES.forEach { (value, label) -> CenterChip(label, type == value, { chooseType(value) }, Modifier.weight(1f)) }
                    }
                }
                Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp))) {
                    active.forEachIndexed { i, m ->
                        val on = m.id in included
                        val owed = owedBy[m.id]
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(if (on) c.accent else c.surface3)
                                    .border(2.dp, if (on) c.accent else c.borderStrong, RoundedCornerShape(8.dp)).pressable({ toggle(m.id) }, scaleTo = 0.9f),
                                contentAlignment = Alignment.Center,
                            ) { if (on) LucideIcon("check", size = 14.dp, tint = c.textOnAccent, strokeWidth = 3f) }
                            Text(m.name, color = if (on) c.textPrimary else c.textSecondary, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (on && type != "EQUAL") {
                                val text = values[m.id] ?: ""
                                Box(Modifier.width(96.dp).height(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterEnd) {
                                    if (text.isEmpty()) Text(if (type == "EXACT") "0.00" else if (type == "PERCENT") "%" else "1", color = c.textSecondary.copy(alpha = 0.7f), fontSize = 14.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
                                    BasicTextField(
                                        value = text,
                                        onValueChange = { values[m.id] = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                        singleLine = true,
                                        textStyle = TextStyle(color = c.textPrimary, fontSize = 14.sp, fontFamily = Inter, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End),
                                        cursorBrush = SolidColor(c.accent),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            if (on && type != "EXACT" && owed != null) {
                                Text(formatMoney(owed, currency), color = c.textPrimary, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.End, modifier = Modifier.width(96.dp))
                            }
                        }
                    }
                }
                if (hint != null) Text(hint, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 0.dp))

                if (!editing && fromTransaction == null && matching.isNotEmpty() && youPay) {
                    Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface3), contentAlignment = Alignment.Center) { LucideIcon("wallet", size = 20.dp, tint = c.accentHover) }
                            Column(Modifier.weight(1f)) {
                                Text("Take it from my account", color = c.textPrimary, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Only your share counts as spending.", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
                            }
                            SpentSwitch(accountOn, { accountOn = it })
                        }
                        if (accountOn) {
                            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                SelectField(null, matching.firstOrNull { it.id == accountId }?.name, matching.map { it.id to it.name }, { accountId = it }, Modifier.weight(1f))
                                SelectField(null, categories.firstOrNull { it.id == categoryId }?.name, categories.map { it.id to it.name }, { categoryId = it }, Modifier.weight(1f))
                            }
                        }
                    }
                }
                if (linked) {
                    Row(
                        Modifier.fillMaxWidth().card(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LucideIcon("wallet", size = 16.dp, tint = c.accentHover)
                        Text("Paid from your account. Your share is the spending.", color = c.textSecondary, fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    }
                }
                PillField("Note (optional)", note, { note = it })
                Box(Modifier.height(4.dp))
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (error != null) Text(error.orEmpty(), color = c.expense, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (editing) {
                        Box(Modifier.size(width = 56.dp, height = 52.dp).card(RoundedCornerShape(18.dp)).pressable({ confirmDelete = true }, scaleTo = 0.94f), contentAlignment = Alignment.Center) {
                            LucideIcon("trash-2", size = 18.dp, tint = c.textPrimary)
                        }
                    }
                    PrimaryButton(if (editing) "Save changes" else "Add expense", { submit() }, Modifier.weight(1f), loading = saving, icon = "receipt")
                }
            }
        }
    }

    if (sheet) SpentSheet(onDismiss = onClose) { body() } else body()

    if (confirmDelete && expense != null) {
        ConfirmDialog(
            title = "Delete this expense?",
            description = if (linked) "It is removed from the group and from your account, and balances go back." else "It is removed from the group and balances go back.",
            confirmLabel = "Delete",
            destructive = true,
            busy = deleting,
            onConfirm = {
                deleting = true
                scope.launch {
                    val p = container.repo.act("deleteExpenseAction", expense.id)
                    deleting = false
                    confirmDelete = false
                    if (p != null) {
                        toast(context, p)
                    } else {
                        toast(context, "Expense deleted")
                        closeSheet(onClose)
                        onDone()
                    }
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun SettleSheet(container: AppContainer, group: GroupDetail, prefill: SettlePrefill?, onClose: () -> Unit, onDone: () -> Unit) {
    val c = Spent.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val active = group.members.filter { !it.removed }
    var from by remember { mutableStateOf(prefill?.from ?: "") }
    var to by remember { mutableStateOf(prefill?.to ?: "") }
    var amount by remember { mutableStateOf(prefill?.let { plainAmount(it.amount, group.currency) } ?: "") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    @Composable
    fun Picker(label: String, value: String, set: (String) -> Unit, other: String) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(label)
            ChipFlow {
                active.forEach { m ->
                    SelectChip(m.name, value == m.id, { if (other != m.id) set(m.id) }, Modifier.alpha(if (other == m.id) 0.4f else 1f))
                }
            }
        }
    }

    FormSheet(
        "Settle up",
        onClose,
        onSave = {
            error = null
            val value = amount.toDoubleOrNull() ?: 0.0
            if (from.isEmpty() || to.isEmpty()) { error = "Choose who paid and who got paid"; return@FormSheet }
            if (from == to) { error = "Choose two different people"; return@FormSheet }
            if (value <= 0) { error = "Enter an amount above 0"; return@FormSheet }
            saving = true
            scope.launch {
                val payload = mutableMapOf<String, Any?>(
                    "groupId" to group.id,
                    "fromMemberId" to from,
                    "toMemberId" to to,
                    "amount" to value,
                    "date" to date.toIsoStart(),
                )
                if (note.isNotBlank()) payload["note"] = note.trim()
                val problem = container.repo.act("createSettlementAction", payload)
                saving = false
                if (problem != null) {
                    error = problem
                } else {
                    toast(context, "Payment recorded")
                    closeSheet(onClose)
                    onDone()
                }
            }
        },
        saveLabel = "Record payment",
        saving = saving,
        error = error,
        height = 640,
    ) {
        Picker("Who paid", from, { from = it }, to)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            LucideIcon("arrow-right", size = 18.dp, tint = c.textSecondary, modifier = Modifier.rotate(90f))
        }
        Picker("Who got it", to, { to = it }, from)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PillField("Amount (${group.currency})", amount, { amount = sanitizeAmount(it, group.currency) }, Modifier.weight(1f), placeholder = "0.00", keyboardType = KeyboardType.Decimal)
            DateField("Date", date, { date = it }, Modifier.weight(1f))
        }
        PillField("Note (optional)", note, { note = it }, placeholder = "e.g. UPI")
    }
}

@Composable
private fun ManageSheet(container: AppContainer, group: GroupDetail, onClose: () -> Unit, onChanged: () -> Unit, onDeleted: () -> Unit) {
    val c = Spent.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(group.name) }
    var person by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun run(task: suspend () -> String?, done: String?, then: () -> Unit = {}) {
        busy = true
        scope.launch {
            val problem = task()
            busy = false
            if (problem != null) {
                toast(context, problem)
            } else {
                if (done != null) toast(context, done)
                onChanged()
                then()
            }
        }
    }

    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            SheetTitleRow("Group", onClose)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Name")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillField(null, name, { name = it }, Modifier.weight(1f))
                    SecondaryButton("Save", { run({ container.repo.act("renameGroupAction", group.id, name) }, "Renamed") }, enabled = !busy && name.isNotBlank() && name.trim() != group.name)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("People")
                Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp))) {
                    group.members.filter { !it.removed }.forEachIndexed { i, m ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PartyAvatar(m.name, m.id, size = 36.dp)
                            Text(m.name, color = c.textPrimary, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (!m.isYou) {
                                Box(
                                    Modifier.size(36.dp).clip(CircleShape).background(c.surface3).pressable({ run({ container.repo.act("removeMemberAction", group.id, m.id) }, "${m.name} removed") }, enabled = !busy, scaleTo = 0.92f),
                                    contentAlignment = Alignment.Center,
                                ) { LucideIcon("user-minus", size = 16.dp, tint = c.textSecondary) }
                            }
                        }
                    }
                }
                Row(Modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillField(
                        null, person, { person = it }, Modifier.weight(1f), placeholder = "Add a person",
                        onImeAction = { if (person.isNotBlank() && !busy) run({ container.repo.act("addMemberAction", group.id, person) }, "Added") { person = "" } },
                    )
                    Box(
                        Modifier.size(52.dp).card(RoundedCornerShape(18.dp)).alpha(if (busy || person.isBlank()) 0.5f else 1f)
                            .pressable({ run({ container.repo.act("addMemberAction", group.id, person) }, "Added") { person = "" } }, enabled = !busy && person.isNotBlank(), scaleTo = 0.92f),
                        contentAlignment = Alignment.Center,
                    ) { LucideIcon("user-plus", size = 18.dp, tint = c.textPrimary) }
                }
                Text("Someone can leave once nothing is owed either way.", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    if (group.archived) "Restore" else "Archive",
                    { run({ container.repo.act("setGroupArchivedAction", group.id, !group.archived) }, if (group.archived) "Group restored" else "Group archived") { closeSheet(onClose) } },
                    Modifier.weight(1f), icon = if (group.archived) "archive-restore" else "archive", enabled = !busy,
                )
                SecondaryButton("Delete", { confirmDelete = true }, Modifier.weight(1f), icon = "trash-2", enabled = !busy)
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete this group?",
            description = "Only a group with no expenses can be deleted. Archive one that has history.",
            confirmLabel = "Delete",
            destructive = true,
            busy = busy,
            onConfirm = {
                busy = true
                scope.launch {
                    val problem = container.repo.act("deleteGroupAction", group.id)
                    busy = false
                    confirmDelete = false
                    if (problem != null) toast(context, problem) else { toast(context, "Group deleted"); onDeleted() }
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
