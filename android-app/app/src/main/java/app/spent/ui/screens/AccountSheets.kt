package app.spent.ui.screens

import app.spent.data.CREATABLE_ACCOUNT_TYPES
import app.spent.ui.components.readyToOpen
import app.spent.ui.components.closeSheet
import app.spent.ui.components.card
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.ui.components.RetryNote
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.data.ACCOUNT_TYPES
import app.spent.data.ACCOUNT_TYPE_ICONS
import app.spent.data.Account
import app.spent.data.BANK_SUBTYPES
import app.spent.data.CURRENCY_CODES
import app.spent.data.Repository
import app.spent.data.decimalsFor
import app.spent.data.formatMoney
import app.spent.data.plainAmount
import app.spent.ui.components.AmountField
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.FormSheet
import app.spent.ui.components.IconChip
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.PillField
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.Segmented
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.SelectChip
import app.spent.ui.components.SelectField
import app.spent.ui.components.Skeleton
import app.spent.ui.components.TransactionCard
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.roundToInt

/** Add or edit an account (web account-form.tsx): icon and name, type, kind, currency, balance, toggles. */
@Composable
fun AccountFormSheet(container: AppContainer, editing: Account?, onClose: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var type by remember { mutableStateOf(editing?.type ?: "BANK") }
    var subtype by remember { mutableStateOf(editing?.bankSubtype ?: "SAVINGS") }
    var currency by remember { mutableStateOf(editing?.currency ?: container.userCurrency()) }
    var balance by remember { mutableStateOf(if (editing != null) (if (editing.startingBalance < 0 && editing.type != "CREDIT_CARD") "-" else "") + plainAmount(editing.startingBalance, editing.currency) else "") }
    var limit by remember { mutableStateOf(editing?.creditLimit?.takeIf { it != 0L }?.let { plainAmount(it, editing.currency) } ?: "") }
    var used by remember { mutableStateOf(if (editing != null && editing.type == "CREDIT_CARD" && editing.startingBalance < 0) plainAmount(editing.startingBalance, editing.currency) else "") }
    var last4 by remember { mutableStateOf(editing?.last4.orEmpty()) }
    var last4Error by remember { mutableStateOf<String?>(null) }
    var daily by remember { mutableStateOf(editing?.allowExpense ?: true) }
    var emergency by remember { mutableStateOf(editing?.isEmergencyFund ?: false) }
    var icon by remember { mutableStateOf(editing?.icon ?: "wallet") }
    var color by remember { mutableStateOf(editing?.color ?: "blue") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val maxMajor = 2_147_483_647.0 / Math.pow(10.0, decimalsFor(currency).toDouble())

    fun save() {
        error = null
        nameError = null
        amountError = null
        last4Error = null
        if (name.isBlank()) {
            nameError = "Name is required"
            return
        }
        val digits = if (type == "BANK" || type == "CREDIT_CARD") last4.trim() else ""
        if (digits.isNotEmpty() && !Regex("\\d{4}").matches(digits)) {
            last4Error = "Enter 4 digits, or leave it empty"
            return
        }
        val card = type == "CREDIT_CARD"
        val start = if (card) -(used.toDoubleOrNull() ?: 0.0) else (balance.toDoubleOrNull() ?: 0.0)
        val lim = limit.toDoubleOrNull()?.takeIf { card && it != 0.0 }
        if (kotlin.math.abs(start) > maxMajor || (lim ?: 0.0) > maxMajor) {
            amountError = "Amount is too large"
            return
        }
        val payload = buildMap<String, Any?> {
            put("name", name.trim())
            put("type", type)
            if (type == "BANK") put("bankSubtype", subtype)
            put("currency", currency)
            put("last4", digits)
            put("startingBalance", start)
            if (lim != null) put("creditLimit", lim)
            if (type == "SAVINGS") {
                put("allowExpense", daily)
                put("isEmergencyFund", emergency)
            }
            put("icon", icon)
            put("color", color)
        }
        saving = true
        scope.launch {
            val problem = if (editing != null) container.repo.act("updateAccountAction", editing.id, payload) else container.repo.act("createAccountAction", payload)
            saving = false
            if (problem != null) {
                error = problem
            } else {
                toast(context, if (editing != null) "Account updated" else "Account added")
                closeSheet(onSaved)
            }
        }
    }

    FormSheet(
        if (editing != null) "Edit account" else "Add account",
        onClose,
        ::save,
        saveLabel = if (editing != null) "Save changes" else "Add account",
        saving = saving,
        error = error,
    ) {
        IconColorRow(icon, color, ACCOUNT_TYPE_ICONS[type].orEmpty().ifEmpty { listOf(icon) }, { i, col -> icon = i; color = col }) {
            PillField("Account name", name, { name = it }, Modifier.weight(1f), placeholder = "e.g. HDFC Savings", error = nameError)
        }
        // An account that already has the old UPI type keeps it, so it stays editable.
        val kinds = CREATABLE_ACCOUNT_TYPES + ACCOUNT_TYPES.filter { it.value == "UPI" && editing?.type == "UPI" }
        SelectField(
            "Type",
            kinds.firstOrNull { it.value == type }?.label?.replace(" account", ""),
            kinds.map { it.value to it.label.replace(" account", "") },
            { picked ->
                type = picked
                // The icon choices change with the type; keep the pick only while it is still on offer.
                val t = kinds.first { it.value == picked }
                if (icon !in ACCOUNT_TYPE_ICONS[picked].orEmpty()) icon = t.icon
            },
        )
        if (type == "BANK") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Bank account kind")
                Segmented(BANK_SUBTYPES.map { it.value to it.label }, subtype, { subtype = it })
            }
        }
        // Currency, and for a bank account or a card the last four digits, side by side in equal halves.
        if (type == "BANK" || type == "CREDIT_CARD") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) { SelectField("Currency", currency, CURRENCY_CODES.map { it to it }, { currency = it }) }
                Column(Modifier.weight(1f)) {
                    PillField(
                        if (type == "BANK") "Last 4 of account no." else "Last 4 of card no.", last4, { last4 = it.filter(Char::isDigit).take(4); last4Error = null },
                        placeholder = "Optional", keyboardType = androidx.compose.ui.text.input.KeyboardType.Number, error = last4Error,
                    )
                }
            }
        } else {
            SelectField("Currency", currency, CURRENCY_CODES.map { it to it }, { currency = it })
        }
        if (type == "CREDIT_CARD") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AmountField(limit, { limit = it }, currency, Modifier.weight(1f), label = "Credit limit", big = false)
                AmountField(used, { used = it }, currency, Modifier.weight(1f), label = "Already used", big = false)
            }
        } else {
            AmountField(balance, { balance = it }, currency, label = "Starting balance", big = false)
        }
        if (amountError != null) Text(amountError!!, color = Spent.colors.expense, fontSize = 13.sp)
        if (type == "SAVINGS") {
            ToggleCard("Use for daily expenses?", "Off keeps it out of the account list when you're logging an expense.", daily) { daily = it }
            ToggleCard("This is my Emergency Fund", "Recurring rules categorized “Emergency Fund” send money here automatically. Only one account can hold this.", emergency) { emergency = it }
        }
        if (editing != null) SecondaryButton("Discard", { closeSheet(onClose) }, Modifier.fillMaxWidth())
    }
}

/** An account's details (web account-details.tsx): hero or credit meter, quick actions, activity, archive and delete. */
@Composable
fun AccountDetailSheet(
    container: AppContainer,
    account: Account,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    onChanged: () -> Unit,
    onSeeAll: ((String) -> Unit)? = null,
) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var activity by remember { mutableStateOf<Repository.AccountActivity?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var addType by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }
    val tick by container.repo.tick.collectAsStateWithLifecycle()
    LaunchedEffect(account.id, attempt, tick) {
        runCatching { container.repo.accountActivity(account.id) }.getOrNull()?.let { activity = it }
        loaded = true
    }
    val balance = account.balance ?: account.startingBalance
    val isCard = account.type == "CREDIT_CARD"
    val limit = account.creditLimit
    val hasLimit = isCard && limit != null
    // Not clamped: a payment above what is owed leaves the issuer owing you (a credit balance).
    val used = -balance
    val usedPct = if (hasLimit && limit!! > 0) ((used.toDouble() / limit) * 100).coerceIn(0.0, 100.0) else 0.0
    val available = if (hasLimit) limit!! - used else 0L

    if (!readyToOpen(loaded)) return
    DetailSheet("Account details", onClose) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconChip(account.icon, account.color, size = 52.dp)
            Text(account.name, color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        if (isCard) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("CREDIT LIMIT", color = c.textMuted, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp)
                Text(formatMoney(if (hasLimit) limit!! else balance, account.currency), color = c.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                if (hasLimit) {
                    Row(Modifier.padding(top = 8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${formatMoney(used, account.currency)} used", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                        Text("${usedPct.roundToInt()}%", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                    ProgressBar((usedPct / 100).toFloat(), over = usedPct >= 90)
                    Text("${formatMoney(available, account.currency)} available", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.heroBrush).padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 18.dp)) {
                Text(account.name, color = c.heroTextSecondary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatMoney(balance, account.currency), color = c.heroText, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.2).sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                val line = activity?.sparkline?.takeIf { it.size >= 2 }
                val lineColor = c.heroText
                Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(64.dp)) {
                    if (line != null) {
                        Canvas(Modifier.fillMaxSize()) {
                            val min = line.min().toDouble()
                            val max = line.max().toDouble()
                            val range = if (max - min == 0.0) 1.0 else max - min
                            val pad = 6.dp.toPx()
                            val path = Path()
                            line.forEachIndexed { i, v ->
                                val x = (i.toFloat() / (line.size - 1)) * size.width
                                val y = size.height - pad - ((v - min) / range).toFloat() * (size.height - 2 * pad)
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path, lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    } else if (!loaded) {
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.25f)))
                    }
                }
                Row(Modifier.padding(top = 8.dp).fillMaxWidth().height(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    val a = activity
                    if (a != null) {
                        Text("30 days ago", color = c.heroTextSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text((if (a.monthChange >= 0) "+" else "-") + formatMoney(kotlin.math.abs(a.monthChange), account.currency) + " this month", color = c.heroTextSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickAction("arrow-left-right", "Transfer", { addType = "TRANSFER" }, Modifier.weight(1f))
            QuickAction("plus", "Add income", { addType = "INCOME" }, Modifier.weight(1f))
            QuickAction("pencil", "Edit", onEdit, Modifier.weight(1f))
        }

        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Activity", color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
                if (onSeeAll != null) Text("See all", color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.pressable({ onSeeAll(account.id) }, scaleTo = 0.95f))
            }
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val a = activity
                if (a == null && !loaded) {
                    repeat(3) { Skeleton(Modifier.fillMaxWidth().height(76.dp)) }
                } else if (a == null) {
                    RetryNote("Couldn't load the activity.", { loaded = false; attempt++ })
                } else if (a.transactions.isEmpty()) {
                    Text("No activity yet.", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp))
                } else {
                    TransactionCard(a.transactions, balanceAfter = { a.runningBalances["${it.id}:${account.id}"] }) { onOpenTransaction(it.id) }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(
                if (account.isArchived) "Unarchive" else "Archive",
                {
                    busy = true
                    scope.launch {
                        val problem = container.repo.act("setAccountArchivedAction", account.id, !account.isArchived)
                        busy = false
                        if (problem != null) {
                            toast(context, problem)
                        } else {
                            toast(context, if (account.isArchived) "Account unarchived" else "Account archived")
                            onChanged()
                        }
                    }
                },
                Modifier.weight(1f),
                icon = if (account.isArchived) "archive-restore" else "archive",
                enabled = !busy,
            )
            SecondaryButton("", { confirmDelete = true }, icon = "trash-2", destructive = true, enabled = !busy)
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            "Delete this account?",
            "Accounts with transactions are archived instead.",
            confirmLabel = "Delete",
            destructive = true,
            busy = busy,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                busy = true
                scope.launch {
                    val raw = runCatching { container.repo.actRaw("deleteAccountAction", account.id) }.getOrNull()
                    busy = false
                    confirmDelete = false
                    val obj = raw as? JsonObject
                    val err = (obj?.get("error") as? JsonPrimitive)?.content
                    if (err != null && err != "null") {
                        toast(context, err)
                    } else {
                        val archived = (obj?.get("archived") as? JsonPrimitive)?.content == "true"
                        toast(context, if (archived) "Account archived (it has transactions)" else "Account deleted")
                        onChanged()
                    }
                }
            },
        )
    }
    addType?.let { t -> TransactionFormSheet(container, null, t, onClose = { addType = null }, onSaved = { addType = null }) }
}

/** The 76dp tile under the balance: an accent icon over a short label. */
@Composable
private fun QuickAction(icon: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Spent.colors
    Column(
        modifier.height(76.dp).card(RoundedCornerShape(22.dp)).pressable(onClick, scaleTo = 0.97f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        LucideIcon(icon, size = 22.dp, tint = c.accent)
        Text(label, color = c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
