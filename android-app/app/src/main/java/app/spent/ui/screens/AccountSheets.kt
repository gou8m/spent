package app.spent.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.data.ACCOUNT_TYPES
import app.spent.data.ACCOUNT_TYPE_ICONS
import app.spent.data.Account
import app.spent.data.CURRENCY_CODES
import app.spent.data.Repository
import app.spent.data.SWATCH_IDS
import app.spent.data.decimalsFor
import app.spent.data.formatMoney
import app.spent.data.toMajor
import app.spent.ui.components.AmountField
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.FormSheet
import app.spent.ui.components.IconChip
import app.spent.ui.components.IconPicker
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.SelectChip
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.SwatchPicker
import app.spent.ui.components.ToggleRow
import app.spent.ui.components.TransactionRow
import app.spent.ui.theme.Spent
import kotlinx.coroutines.launch

private fun plain(minor: Long, currency: String): String {
    if (minor == 0L) return ""
    val d = decimalsFor(currency)
    return if (d == 0) kotlin.math.abs(minor).toString() else "%.${d}f".format(java.util.Locale.ENGLISH, kotlin.math.abs(toMajor(minor, currency))).trimEnd('0').trimEnd('.')
}

/** Add or edit an account. Credit cards take a limit and what is already used; other accounts take today's balance. */
@Composable
fun AccountFormSheet(container: AppContainer, editing: Account?, onClose: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var type by remember { mutableStateOf(editing?.type ?: "BANK") }
    var subtype by remember { mutableStateOf(editing?.bankSubtype ?: "SAVINGS") }
    var currency by remember { mutableStateOf(editing?.currency ?: container.userCurrency()) }
    var balance by remember { mutableStateOf(if (editing != null && editing.type != "CREDIT_CARD") plain(editing.startingBalance, editing.currency) else "") }
    var limit by remember { mutableStateOf(editing?.creditLimit?.let { plain(it, editing.currency) } ?: "") }
    var used by remember { mutableStateOf(if (editing != null && editing.type == "CREDIT_CARD") plain(editing.startingBalance, editing.currency) else "") }
    var daily by remember { mutableStateOf(editing?.allowExpense ?: true) }
    var icon by remember { mutableStateOf(editing?.icon ?: "landmark") }
    var color by remember { mutableStateOf(editing?.color ?: "emerald") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun pickType(value: String) {
        type = value
        icon = ACCOUNT_TYPES.first { it.value == value }.icon
    }

    fun save() {
        error = null
        if (name.isBlank()) return run { error = "Name is required" }
        val card = type == "CREDIT_CARD"
        if (card && (limit.toDoubleOrNull() ?: 0.0) <= 0) return run { error = "Enter the card's credit limit" }
        val payload = buildMap<String, Any?> {
            put("name", name.trim())
            put("type", type)
            if (type == "BANK") put("bankSubtype", subtype)
            put("currency", currency)
            put("startingBalance", if (card) -(used.toDoubleOrNull() ?: 0.0) else (balance.toDoubleOrNull() ?: 0.0))
            if (card) put("creditLimit", limit.toDouble())
            if (type == "SAVINGS") {
                put("allowExpense", daily)
                put("isEmergencyFund", true)
            }
            put("icon", icon)
            put("color", color)
        }
        saving = true
        scope.launch {
            val problem = if (editing != null) container.repo.act("updateAccountAction", editing.id, payload) else container.repo.act("createAccountAction", payload)
            saving = false
            if (problem != null) error = problem else onSaved()
        }
    }

    FormSheet(if (editing != null) "Edit account" else "New account", onClose, ::save, saving = saving, error = error) {
        PillField("Name", name, { name = it }, placeholder = "e.g. HDFC Savings")
        SectionLabel("Type")
        ChipFlow { ACCOUNT_TYPES.forEach { t -> SelectChip(t.label, type == t.value, { pickType(t.value) }, leadingIcon = t.icon) } }
        if (type == "BANK") {
            SectionLabel("Kind")
            ChipFlow {
                SelectChip("Savings", subtype == "SAVINGS", { subtype = "SAVINGS" })
                SelectChip("Current", subtype == "CURRENT", { subtype = "CURRENT" })
            }
        }
        if (editing == null) {
            SectionLabel("Currency")
            ChipFlow { CURRENCY_CODES.forEach { code -> SelectChip(code, currency == code, { currency = code }) } }
        }
        if (type == "CREDIT_CARD") {
            AmountField(limit, { limit = it }, currency, label = "Credit limit", big = false)
            AmountField(used, { used = it }, currency, label = "Already used", big = false)
        } else {
            AmountField(balance, { balance = it }, currency, label = if (editing != null) "Starting balance" else "Current balance", big = false)
        }
        if (type == "SAVINGS") ToggleRow("Use for daily expenses", "Lets you spend from this account", daily, { daily = it })
        SectionLabel("Icon")
        IconPicker(icon, ACCOUNT_TYPE_ICONS[type].orEmpty(), color) { icon = it }
        SectionLabel("Colour")
        SwatchPicker(color, SWATCH_IDS) { color = it }
    }
}

/** An account's recent activity with a running balance, plus edit, archive and delete. */
@Composable
fun AccountDetailSheet(
    container: AppContainer,
    account: Account,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onOpenTransaction: (String) -> Unit,
    onChanged: () -> Unit,
) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    var activity by remember { mutableStateOf<Repository.AccountActivity?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(account.id) { activity = runCatching { container.repo.accountActivity(account.id) }.getOrNull() }

    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().height(640.dp).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconChip(account.icon, account.color, size = 54.dp)
                Column(Modifier.weight(1f)) {
                    Text(account.name, color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text(ACCOUNT_TYPES.firstOrNull { it.value == account.type }?.label ?: account.type, color = c.textSecondary, fontSize = 13.5.sp)
                }
            }
            Text(
                formatMoney(account.balance ?: account.startingBalance, account.currency),
                color = c.textPrimary,
                fontSize = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.2).sp,
            )
            if (account.type == "CREDIT_CARD" && account.creditLimit != null) {
                val used = maxOf(0L, -(account.balance ?: account.startingBalance))
                Text("${formatMoney(maxOf(0L, account.creditLimit - used), account.currency)} left of ${formatMoney(account.creditLimit, account.currency)}", color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f).fillMaxWidth().then(Modifier), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val a = activity
                if (a == null) {
                    Skeleton(Modifier.fillMaxWidth().height(70.dp))
                    Skeleton(Modifier.fillMaxWidth().height(70.dp))
                } else if (a.transactions.isEmpty()) {
                    Text("No activity yet.", color = c.textSecondary, fontSize = 14.sp)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(a.transactions.take(30), key = { it.id }) { tx ->
                            TransactionRow(tx, balanceAfter = a.runningBalances["${tx.id}:${account.id}"], onClick = { onOpenTransaction(tx.id) })
                        }
                    }
                }
            }
            if (message != null) Text(message!!, color = c.textSecondary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            if (confirmDelete) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("Cancel", { confirmDelete = false }, Modifier.weight(1f))
                    SecondaryButton(
                        if (busy) "Deleting…" else "Yes, delete",
                        {
                            busy = true
                            scope.launch {
                                val raw = runCatching { container.repo.actRaw("deleteAccountAction", account.id) }.getOrNull()
                                busy = false
                                val err = (raw as? kotlinx.serialization.json.JsonObject)?.get("error")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                                if (err != null && err != "null") message = err else onChanged()
                            }
                        },
                        Modifier.weight(1f),
                        destructive = true,
                        enabled = !busy,
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("Edit", onEdit, Modifier.weight(1f), icon = "pencil")
                    SecondaryButton(
                        if (account.isArchived) "Restore" else "Archive",
                        {
                            scope.launch {
                                val problem = container.repo.act("setAccountArchivedAction", account.id, !account.isArchived)
                                if (problem != null) message = problem else onChanged()
                            }
                        },
                        Modifier.weight(1f),
                        icon = "archive",
                    )
                    SecondaryButton("Delete", { confirmDelete = true }, Modifier.weight(1f), icon = "trash-2", destructive = true)
                }
            }
            Column(Modifier.height(4.dp)) {}
        }
    }
}
