package app.spent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.Account
import app.spent.data.Category
import app.spent.data.Transaction
import app.spent.data.dateLong
import app.spent.data.formatMoney
import app.spent.data.toIsoStart
import app.spent.data.toLocalDate
import app.spent.ui.components.AmountField
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.IconChip
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.SelectChip
import app.spent.ui.components.Segmented
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.DateField
import app.spent.ui.theme.Spent
import app.spent.ui.theme.swatchFor
import java.time.LocalDate
import kotlinx.coroutines.launch

private val TYPES = listOf("EXPENSE" to "Expense", "INCOME" to "Income", "TRANSFER" to "Transfer")

/** True when this transaction is tied to a loan or a shared expense, which have their own screens. */
private fun Transaction.isManagedElsewhere(): Boolean = loan != null || loanPayments.isNotEmpty() || extraOut > 0

/**
 * Add a transaction, or edit one. Everything goes through the website's own server actions, so the
 * same checks apply (balance, categories, dates) and the app and website always agree.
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
) {
    val isEdit = editing != null && !asNew
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) { container.repo.bootstrap.start() }
    val boot by container.repo.bootstrap.state.collectAsStateWithLifecycle()
    val data = boot.data
    val accounts = remember(data) { data?.accounts.orEmpty().filter { !it.isArchived } }

    var type by remember { mutableStateOf(editing?.type ?: defaultType) }
    var amount by remember {
        mutableStateOf(
            editing?.let { t ->
                val d = app.spent.data.decimalsFor(t.currency)
                if (d == 0) t.amount.toString() else app.spent.data.toMajor(t.amount, t.currency).let { v -> "%.${d}f".format(java.util.Locale.ENGLISH, v).trimEnd('0').trimEnd('.') }
            } ?: "",
        )
    }
    var title by remember { mutableStateOf(editing?.title ?: "") }
    var categoryId by remember { mutableStateOf(editing?.categoryId) }
    var accountId by remember { mutableStateOf(editing?.accountId) }
    var toAccountId by remember { mutableStateOf(editing?.transferToAccountId) }
    var toAmount by remember {
        mutableStateOf(
            editing?.transferToAmount?.let { v ->
                val cur = editing.transferToAccount?.currency ?: editing.currency
                val d = app.spent.data.decimalsFor(cur)
                if (d == 0) v.toString() else "%.${d}f".format(java.util.Locale.ENGLISH, app.spent.data.toMajor(v, cur)).trimEnd('0').trimEnd('.')
            } ?: "",
        )
    }
    var date by remember { mutableStateOf(if (asNew) LocalDate.now() else editing?.date?.toLocalDate() ?: LocalDate.now()) }
    var note by remember { mutableStateOf(editing?.note ?: "") }
    var showAllCategories by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    // Start on the first account once they are known.
    LaunchedEffect(accounts) {
        if (accountId == null && accounts.isNotEmpty()) accountId = accounts.first().id
    }

    val from = accounts.firstOrNull { it.id == accountId } ?: editing?.account
    val to = accounts.firstOrNull { it.id == toAccountId } ?: editing?.transferToAccount
    val currency = from?.currency ?: container.userCurrency()
    val crossCurrency = type == "TRANSFER" && from != null && to != null && from.currency != to.currency
    val categories: List<Category> = remember(data, type) {
        (if (type == "INCOME") data?.incomeCategories else data?.expenseCategories).orEmpty().filter { !it.isArchived }.sortedByDescending { it.usageCount }
    }

    fun save() {
        error = null
        val amountValue = amount.toDoubleOrNull() ?: 0.0
        if (amountValue <= 0) return run { error = "Enter an amount above 0" }
        if (from == null) return run { error = "Choose an account" }
        if (type == "TRANSFER") {
            if (to == null) return run { error = "Choose a destination account" }
            if (to.id == from.id) return run { error = "Pick two different accounts" }
            if (crossCurrency && (toAmount.toDoubleOrNull() ?: 0.0) <= 0) return run { error = "Enter the amount the other account receives" }
        } else if (categoryId == null) {
            return run { error = "Choose a category" }
        }
        val categoryName = categories.firstOrNull { it.id == categoryId }?.name
        val finalTitle = title.trim().ifEmpty { if (type == "TRANSFER") "Transfer" else categoryName ?: "" }
        if (finalTitle.isEmpty()) return run { error = "Add a title" }
        val payload = buildMap<String, Any?> {
            put("type", type)
            put("amount", amountValue)
            put("currency", from.currency)
            put("accountId", from.id)
            if (type == "TRANSFER") {
                put("transferToAccountId", to!!.id)
                if (crossCurrency) put("transferToAmount", toAmount.toDouble())
            } else {
                put("categoryId", categoryId)
            }
            put("title", finalTitle)
            put("note", note.trim())
            put("date", date.toIsoStart())
            put("status", if (date.isAfter(LocalDate.now())) "UPCOMING" else "COMPLETED")
            put("tagIds", emptyList<String>())
        }
        saving = true
        scope.launch {
            if (isEdit) {
                val problem = container.repo.act("updateTransactionAction", editing!!.id, payload)
                saving = false
                if (problem != null) error = problem else onSaved()
            } else {
                when (val result = container.repo.createTransaction(payload)) {
                    is app.spent.data.SaveResult.Saved -> onSaved()
                    is app.spent.data.SaveResult.Queued -> {
                        android.widget.Toast.makeText(context, "Saved on this phone. It will be sent when you are online.", android.widget.Toast.LENGTH_LONG).show()
                        onSaved()
                    }
                    is app.spent.data.SaveResult.Failed -> error = result.message
                }
                saving = false
            }
        }
    }

    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().height(640.dp)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(if (isEdit) "Edit transaction" else "New transaction", color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Segmented(TYPES, type, { type = it; categoryId = null; error = null })
                AmountField(amount, { amount = it }, currency)
                PillField(null, title, { title = it }, placeholder = if (type == "TRANSFER") "Title (optional)" else "What was it for?")

                if (type != "TRANSFER") {
                    SectionLabel("Category")
                    val shown = if (showAllCategories) categories else categories.take(9)
                    ChipFlow {
                        shown.forEach { cat -> SelectChip(cat.name, categoryId == cat.id, { categoryId = cat.id }, leadingIcon = cat.icon) }
                        if (!showAllCategories && categories.size > shown.size) SelectChip("More", false, { showAllCategories = true })
                    }
                }

                SectionLabel(if (type == "TRANSFER") "From" else "Account")
                AccountChips(accounts, accountId) { accountId = it }
                if (type == "TRANSFER") {
                    SectionLabel("To")
                    AccountChips(accounts.filter { it.id != accountId }, toAccountId) { toAccountId = it }
                    if (crossCurrency) AmountField(toAmount, { toAmount = it }, to!!.currency, label = "They receive (${to.currency})", big = false)
                }

                DateField("Date", date, { date = it })
                PillField("Note (optional)", note, { note = it }, placeholder = "Add a note", singleLine = true)
                Box(Modifier.height(4.dp))
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (error != null) Text(error!!, color = c.expense, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                PrimaryButton(if (isEdit) "Save changes" else "Save", { save() }, loading = saving, icon = "check")
            }
        }
    }
}

@Composable
private fun AccountChips(accounts: List<Account>, selected: String?, onPick: (String) -> Unit) {
    ChipFlow {
        accounts.forEach { a -> SelectChip(a.name, selected == a.id, { onPick(a.id) }, leadingIcon = a.icon) }
    }
}

/** A transaction's details, with edit, duplicate and delete. Loan and shared-expense payments are read-only here. */
@Composable
fun TransactionDetailSheet(
    container: AppContainer,
    id: String,
    onClose: () -> Unit,
    onEdit: (Transaction) -> Unit,
    onDuplicate: (Transaction) -> Unit,
    onDeleted: () -> Unit,
) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    var tx by remember { mutableStateOf<Transaction?>(null) }
    var failed by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(id) {
        tx = container.repo.transaction(id)
        failed = tx == null
    }

    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val t = tx
            if (t == null) {
                if (failed) Text("Could not load this transaction.", color = c.textSecondary, fontSize = 15.sp, modifier = Modifier.padding(vertical = 24.dp))
                else {
                    Skeleton(Modifier.fillMaxWidth().height(64.dp))
                    Skeleton(Modifier.fillMaxWidth().height(200.dp))
                }
            } else {
                val transfer = t.type == "TRANSFER"
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (transfer) {
                        val sw = swatchFor("blue", c.isDark)
                        Box(Modifier.size(54.dp).background(sw.bg, RoundedCornerShape(17.dp)), contentAlignment = Alignment.Center) { LucideIcon("arrow-left-right", size = 26.dp, tint = sw.fg) }
                    } else {
                        IconChip(t.category?.icon ?: "circle", t.category?.color ?: "slate", size = 54.dp)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(t.title, color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
                        Text(t.date.dateLong(), color = c.textSecondary, fontSize = 13.5.sp)
                    }
                }
                val sign = when (t.type) {
                    "EXPENSE" -> -1
                    "INCOME" -> 1
                    else -> 0
                }
                Text(
                    formatMoney(t.amount * (if (sign == 0) 1 else sign), t.currency, signed = sign > 0),
                    color = if (sign > 0) c.income else c.textPrimary,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.5).sp,
                )
                Column(Modifier.fillMaxWidth().background(c.surface2, RoundedCornerShape(22.dp))) {
                    val rows = buildList {
                        if (transfer) {
                            add("From" to t.account?.name.orEmpty())
                            add("To" to t.transferToAccount?.name.orEmpty())
                            if (t.transferToAmount != null && t.transferToAccount != null) add("Received" to formatMoney(t.transferToAmount, t.transferToAccount.currency))
                        } else {
                            add("Category" to (t.category?.name ?: "Uncategorized"))
                            add("Account" to t.account?.name.orEmpty())
                        }
                        add("Date" to t.date.dateLong())
                        if (t.status == "UPCOMING") add("Status" to "Upcoming")
                        if (!t.note.isNullOrBlank()) add("Note" to t.note)
                        if (t.extraOut > 0) {
                            add("You paid" to formatMoney(t.amount + t.extraOut, t.currency))
                            add("Your share" to formatMoney(t.amount, t.currency))
                        }
                    }
                    rows.forEachIndexed { i, (k, v) ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(k, color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(v, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        if (i < rows.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
                    }
                }
                if (t.isManagedElsewhere()) {
                    Text(
                        if (t.extraOut > 0) "This payment is part of a shared expense. Change it from its group." else "This payment is tied to a loan. Change it from Loans.",
                        color = c.textSecondary,
                        fontSize = 13.5.sp,
                    )
                } else {
                    if (error != null) Text(error!!, color = c.expense, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    if (confirmDelete) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton("Cancel", { confirmDelete = false }, Modifier.weight(1f))
                            SecondaryButton(
                                if (busy) "Deleting…" else "Yes, delete",
                                {
                                    busy = true
                                    scope.launch {
                                        val problem = container.repo.act("deleteTransactionAction", t.id)
                                        busy = false
                                        if (problem != null) error = problem else onDeleted()
                                    }
                                },
                                Modifier.weight(1f),
                                destructive = true,
                                enabled = !busy,
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton("Edit", { onEdit(t) }, Modifier.weight(1f), icon = "pencil")
                            SecondaryButton("Duplicate", { onDuplicate(t) }, Modifier.weight(1f), icon = "copy")
                            SecondaryButton("Delete", { confirmDelete = true }, Modifier.weight(1f), icon = "trash-2", destructive = true)
                        }
                    }
                }
            }
        }
    }
}
