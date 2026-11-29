package app.spent.ui.screens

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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import app.spent.AppContainer
import app.spent.core.ApiException
import app.spent.data.Transaction
import app.spent.data.formatMoney
import app.spent.data.toLocalDate
import app.spent.ui.components.DayHeading
import app.spent.ui.components.EmptyState
import app.spent.ui.components.PillField
import app.spent.ui.components.ScreenTitle
import app.spent.ui.components.SelectChip
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.TransactionRow
import app.spent.ui.components.dayHeading
import app.spent.ui.theme.Spent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class TransactionsUi(
    val items: List<Transaction> = emptyList(),
    val search: String = "",
    val type: String? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val error: String? = null,
    val total: Int = 0,
)

class TransactionsViewModel(private val container: AppContainer) : ViewModel() {
    private val _ui = MutableStateFlow(TransactionsUi())
    val ui: StateFlow<TransactionsUi> = _ui
    private var page = 1
    private var job: Job? = null

    init {
        reload()
    }

    private fun args(p: Int) = buildJsonObject {
        val s = _ui.value
        s.type?.let { put("type", it) }
        if (s.search.isNotBlank()) put("search", s.search.trim())
        put("searchCurrency", container.userCurrency())
        put("page", p)
        put("pageSize", 40)
    }

    fun reload() {
        job?.cancel()
        page = 1
        _ui.update { it.copy(loading = it.items.isEmpty(), error = null) }
        job = viewModelScope.launch {
            try {
                val result = container.repo.transactionsPage(args(1))
                _ui.update { it.copy(items = result.transactions, hasMore = result.hasMore, total = result.total, loading = false, error = null) }
            } catch (e: ApiException) {
                _ui.update { it.copy(loading = false, error = e.message) }
            }
        }
    }

    fun loadMore() {
        val s = _ui.value
        if (s.loadingMore || !s.hasMore || s.loading) return
        _ui.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            try {
                val result = container.repo.transactionsPage(args(page + 1))
                page += 1
                _ui.update { it.copy(items = it.items + result.transactions.filter { n -> it.items.none { o -> o.id == n.id } }, hasMore = result.hasMore, loadingMore = false) }
            } catch (e: ApiException) {
                _ui.update { it.copy(loadingMore = false) }
            }
        }
    }

    fun setType(type: String?) {
        if (_ui.value.type == type) return
        _ui.update { it.copy(type = type, items = emptyList()) }
        reload()
    }

    fun setSearch(text: String) {
        _ui.update { it.copy(search = text) }
        job?.cancel()
        job = viewModelScope.launch {
            delay(350)
            reload()
        }
    }
}

@Composable
fun TransactionsScreen(container: AppContainer, refreshKey: Int, onOpenTransaction: (String) -> Unit) {
    val c = Spent.colors
    val vm: TransactionsViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TransactionsViewModel(container) as T
    })
    val ui by vm.ui.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    // Reload after a transaction is added, edited or deleted elsewhere in the app.
    LaunchedEffect(refreshKey) { if (refreshKey > 0) vm.reload() }
    LoadMoreWhenNearEnd(listState, ui.hasMore) { vm.loadMore() }

    val grouped = remember(ui.items) { ui.items.groupBy { it.date.toLocalDate() }.toList() }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "head") {
            Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ScreenTitle("Transactions")
                PendingBanner(container)
                PillField(null, ui.search, vm::setSearch, placeholder = "Search merchants, notes, amounts, dates", imeAction = androidx.compose.ui.text.input.ImeAction.Search)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf<Pair<String?, String>>(null to "All", "EXPENSE" to "Expenses", "INCOME" to "Income", "TRANSFER" to "Transfers").forEach { (value, label) ->
                        SelectChip(label, ui.type == value, onClick = { vm.setType(value) })
                    }
                }
            }
        }
        when {
            ui.loading -> items(6, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(78.dp)) }
            ui.error != null && ui.items.isEmpty() -> item(key = "err") { EmptyState("circle-alert", "Couldn't load", ui.error!!) }
            ui.items.isEmpty() -> item(key = "empty") { EmptyState("receipt", "No transactions", "Nothing matches. Add one with the + button.") }
            else -> grouped.forEach { (date, list) ->
                item(key = "h$date") {
                    val total = list.filter { it.type != "TRANSFER" && it.status == "COMPLETED" }.sumOf { if (it.type == "EXPENSE") -it.amount else it.amount }
                    DayHeading(dayHeading(date), total = if (list.any { it.type != "TRANSFER" }) formatMoney(total, list.first().currency, 0) else null)
                }
                items(list, key = { it.id }) { tx -> TransactionRow(tx, Modifier.padding(horizontal = 20.dp), onClick = { onOpenTransaction(tx.id) }) }
            }
        }
        if (ui.loadingMore) item(key = "more") { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(78.dp)) }
    }
}

@Composable
private fun LoadMoreWhenNearEnd(state: LazyListState, enabled: Boolean, onLoad: () -> Unit) {
    val nearEnd by remember(state) {
        derivedStateOf {
            val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= state.layoutInfo.totalItemsCount - 6
        }
    }
    LaunchedEffect(nearEnd, enabled) { if (nearEnd && enabled) onLoad() }
}

/** Transactions saved while offline: how many are waiting, and any the server turned down. */
@Composable
private fun PendingBanner(container: AppContainer) {
    val c = Spent.colors
    val pending by container.repo.pending.collectAsStateWithLifecycle()
    if (pending.isEmpty()) return
    androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        val waiting = pending.count { it.error == null }
        if (waiting > 0) {
            SurfaceCard(color = c.warningSubtle) {
                Text("$waiting waiting to send. They go as soon as you are online.", color = c.warning, fontSize = 13.5.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }
        pending.filter { it.error != null }.forEach { item ->
            SurfaceCard(color = c.expenseSubtle, onClick = { container.repo.discardPending(item.key) }) {
                Text("Could not send one: ${item.error}. Tap to remove it.", color = c.expense, fontSize = 13.5.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }
    }
}
