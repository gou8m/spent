package app.spent.ui.screens

import app.spent.ui.components.RowDivider
import app.spent.ui.components.TransactionItem
import app.spent.ui.components.card
import app.spent.ui.components.RetryNote
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.LoadFailed
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import app.spent.ui.theme.fadeUpOnAppear
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import app.spent.ui.components.SelectField
import app.spent.ui.components.DateField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
import app.spent.data.toMinor
import app.spent.ui.components.BackHeader
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.DayHeading
import app.spent.ui.components.EmptyState
import app.spent.ui.components.FormSheet
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.SelectChip
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SlidingTabs
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.TransactionCard
import app.spent.ui.components.dayHeading
import app.spent.ui.components.pressable
import app.spent.ui.theme.Inter
import app.spent.ui.theme.Spent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.ZoneOffset

/** What the filter sheet edits. Dates are plain days; amounts are what the person typed. */
data class TxFilters(
    val datePreset: String = "all",
    val accountId: String? = null,
    val categoryId: String? = null,
    val tagId: String? = null,
    val amountMin: String = "",
    val amountMax: String = "",
    /** A custom day range (from a report or a category), used instead of the preset chips. */
    val dateFrom: LocalDate? = null,
    val dateTo: LocalDate? = null,
) {
    val count: Int get() = listOf(accountId != null, categoryId != null, tagId != null, datePreset != "all" || dateFrom != null, amountMin.isNotBlank() || amountMax.isNotBlank()).count { it }
}

data class TransactionsUi(
    val items: List<Transaction> = emptyList(),
    val search: String = "",
    val type: String? = null,
    val filters: TxFilters = TxFilters(),
    val balances: Map<String, Long> = emptyMap(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val error: String? = null,
    val offline: Boolean = false,
    val moreFailed: Boolean = false,
    val total: Int = 0,
)

class TransactionsViewModel(private val container: AppContainer) : ViewModel() {
    private val _ui = MutableStateFlow(TransactionsUi())
    val ui: StateFlow<TransactionsUi> = _ui
    private var page = 1
    private var job: Job? = null

    init {
        app.spent.data.PendingFilter.consume()?.let { r -> _ui.value = TransactionsUi(type = r.type, filters = r.toFilters()) }
        reload()
        viewModelScope.launch {
            runCatching { container.repo.runningBalances() }.onSuccess { b -> _ui.update { it.copy(balances = b) } }
        }
    }

    fun args(p: Int, pageSize: Int = 40, type: String? = _ui.value.type, filters: TxFilters = _ui.value.filters) = buildJsonObject {
        val s = _ui.value
        val currency = container.userCurrency()
        type?.let { put("type", it) }
        if (s.search.isNotBlank()) put("search", s.search.trim())
        put("searchCurrency", currency)
        filters.accountId?.let { put("accountId", it) }
        filters.categoryId?.let { put("categoryId", it) }
        filters.tagId?.let { put("tagId", it) }
        (if (filters.dateFrom != null) filters.dateFrom to (filters.dateTo ?: filters.dateFrom) else dateRange(filters.datePreset))?.let { (from, to) ->
            put("dateFrom", from.atStartOfDay(ZoneOffset.UTC).toInstant().toString())
            put("dateTo", to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusMillis(1).toString())
        }
        filters.amountMin.toDoubleOrNull()?.let { put("amountMin", toMinor(it, currency)) }
        filters.amountMax.toDoubleOrNull()?.let { put("amountMax", toMinor(it, currency)) }
        put("page", p)
        put("pageSize", pageSize)
    }

    private fun dateRange(preset: String): Pair<LocalDate, LocalDate>? {
        val today = LocalDate.now()
        return when (preset) {
            "this-month" -> today.withDayOfMonth(1) to today.withDayOfMonth(today.lengthOfMonth())
            "last-30" -> today.minusDays(30) to today
            "last-month" -> today.minusMonths(1).let { it.withDayOfMonth(1) to it.withDayOfMonth(it.lengthOfMonth()) }
            else -> null
        }
    }

    /** How many results a filter combination would give, for the sheet's button. */
    suspend fun countFor(filters: TxFilters): Int? = try {
        container.repo.transactionsPage(args(1, 1, _ui.value.type, filters)).total
    } catch (e: ApiException) {
        null
    }

    fun reload() {
        job?.cancel()
        page = 1
        _ui.update { it.copy(loading = it.items.isEmpty(), error = null, moreFailed = false) }
        job = viewModelScope.launch {
            try {
                val result = container.repo.transactionsPage(args(1))
                _ui.update { it.copy(items = result.transactions, hasMore = result.hasMore, total = result.total, loading = false, error = null) }
            } catch (e: ApiException) {
                _ui.update { it.copy(loading = false, error = e.message ?: "Something went wrong.", offline = e.isNetwork) }
            }
            runCatching { container.repo.runningBalances() }.onSuccess { b -> _ui.update { it.copy(balances = b) } }
        }
    }

    fun loadMore() {
        val s = _ui.value
        // After a failure it waits for "Try again" instead of asking on every scroll.
        if (s.loadingMore || !s.hasMore || s.loading || s.moreFailed) return
        _ui.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            try {
                val result = container.repo.transactionsPage(args(page + 1))
                page += 1
                _ui.update { it.copy(items = it.items + result.transactions.filter { n -> it.items.none { o -> o.id == n.id } }, hasMore = result.hasMore, loadingMore = false) }
            } catch (e: ApiException) {
                _ui.update { it.copy(loadingMore = false, moreFailed = true) }
            }
        }
    }

    fun retryMore() {
        _ui.update { it.copy(moreFailed = false) }
        loadMore()
    }

    /** After coming back to the app. Skipped once further pages are loaded, so the list does not jump. */
    fun refreshFirstPage() {
        if (page == 1) reload()
    }

    /** Opens with a filter from another screen (see PendingFilter). */
    fun applyPending(r: app.spent.data.PendingFilter.Request) {
        _ui.update { it.copy(type = r.type, filters = r.toFilters(), search = "") }
        reload()
    }

    fun setType(type: String?) {
        if (_ui.value.type == type) return
        _ui.update { it.copy(type = type) }
        reload()
    }

    fun setFilters(filters: TxFilters) {
        _ui.update { it.copy(filters = filters) }
        reload()
    }

    fun clearFilters() {
        _ui.update { it.copy(filters = TxFilters(), type = null, search = "") }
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

private fun app.spent.data.PendingFilter.Request.toFilters() = TxFilters(accountId = accountId, categoryId = categoryId, dateFrom = dateFrom, dateTo = dateTo)

/** The Transactions tab: Timeline, People and Groups are three views of it (the website's PartyTabs). */
@Composable
fun TransactionsScreen(
    container: AppContainer,
    refreshKey: Int,
    onBack: () -> Unit,
    onOpenParty: (String) -> Unit = {},
    onOpenGroup: (String) -> Unit = {},
    /** False while another page is showing, so this page's Back handling does not catch that page's Back. */
    active: Boolean = true,
    onOpenTransaction: (String) -> Unit,
) {
    var view by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("timeline") }
    // From People or Groups, Back returns to the timeline; from the timeline it leaves the tab as usual.
    androidx.activity.compose.BackHandler(enabled = active && view != "timeline") { view = "timeline" }
    val pendingFilter by app.spent.data.PendingFilter.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingFilter) { if (pendingFilter != null) view = "timeline" }
    val pendingView by app.spent.data.PendingFilter.pendingView.collectAsStateWithLifecycle()
    LaunchedEffect(pendingView) { app.spent.data.PendingFilter.consumeView()?.let { view = it } }
    when (view) {
        "people" -> PeopleListScreen(container, onBack, onView = { view = it }, onOpenParty = onOpenParty)
        "groups" -> GroupsListScreen(container, onBack, onView = { view = it }, onOpenGroup = onOpenGroup)
        else -> TimelineScreen(container, refreshKey, onBack, onView = { view = it }, onOpenTransaction = onOpenTransaction)
    }
}

@Composable
private fun TimelineScreen(container: AppContainer, refreshKey: Int, onBack: () -> Unit, onView: (String) -> Unit, onOpenTransaction: (String) -> Unit) {
    val c = Spent.colors
    val vm: TransactionsViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TransactionsViewModel(container) as T
    })
    val ui by vm.ui.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var filterOpen by remember { mutableStateOf(false) }
    var upcomingOpen by remember { mutableStateOf(false) }
    // Reload after a transaction is added, edited or deleted elsewhere in the app.
    LaunchedEffect(refreshKey) { if (refreshKey > 0) vm.reload() }
    val tick by container.repo.tick.collectAsStateWithLifecycle()
    var seenTick by remember { androidx.compose.runtime.mutableIntStateOf(tick) }
    LaunchedEffect(tick) { if (tick != seenTick) { seenTick = tick; vm.refreshFirstPage() } }
    val pendingFilter by app.spent.data.PendingFilter.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingFilter) { app.spent.data.PendingFilter.consume()?.let { vm.applyPending(it) } }
    LoadMoreWhenNearEnd(listState, ui.hasMore) { vm.loadMore() }

    val upcoming = remember(ui.items) { ui.items.filter { it.status == "UPCOMING" } }
    val grouped = remember(ui.items) { ui.items.filter { it.status != "UPCOMING" }.groupBy { it.date.toLocalDate() }.toList() }
    val hasFilters = ui.filters.count > 0 || ui.type != null || ui.search.isNotBlank()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "head") {
            Column(Modifier.statusBarsPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                BackHeader("Transactions", onBack, Modifier.padding(top = 20.dp))
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    PartyTabs("timeline", onView)
                    PendingBanner(container)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SearchBar(ui.search, vm::setSearch, Modifier.weight(1f))
                        FilterButton(ui.filters.count) { filterOpen = true }
                    }
                    SlidingTabs(
                        listOf<Pair<String?, String>>(null to "All", "EXPENSE" to "Expenses", "INCOME" to "Income", "TRANSFER" to "Transfers"),
                        ui.type,
                        vm::setType,
                    )
                    AnimatedVisibility(hasFilters, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        Text(
                            "Clear filters",
                            color = c.accentHover,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).pressable({ vm.clearFilters() }, scaleTo = 0.96f).padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                    if (upcoming.isNotEmpty()) UpcomingAccordion(upcoming, ui.balances, upcomingOpen, { upcomingOpen = !upcomingOpen }, onOpenTransaction)
                }
            }
        }
        if (ui.error != null && ui.items.isNotEmpty()) {
            item(key = "stale") { StaleBanner(ui.offline, ui.loading, { vm.reload() }, Modifier.padding(horizontal = 20.dp)) }
        }
        when {
            ui.loading -> items(6, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(78.dp)) }
            ui.error != null && ui.items.isEmpty() -> item(key = "err") { LoadFailed(ui.error, { vm.reload() }) }
            ui.items.isEmpty() -> item(key = "empty") {
                EmptyState(
                    "receipt",
                    if (hasFilters) "No matching transactions" else "No transactions yet",
                    if (hasFilters) "Try adjusting or clearing your filters." else "Add your first expense or income and it will show up here.",
                )
            }
            else -> grouped.forEach { (date, list) ->
                item(key = "h$date") {
                    DayHeading(dayHeading(date), dayNet(list), Modifier.padding(top = 10.dp))
                }
                // Days are counted from the top, so only the first screenful animates and scrolling back never replays it.
                val position = grouped.indexOfFirst { it.first == date }
                item(key = "d$date") {
                    TransactionCard(list, Modifier.fadeUpOnAppear(position).padding(horizontal = 20.dp), { ui.balances["${it.id}:${it.accountId}"] }) { onOpenTransaction(it.id) }
                }
            }
        }
        if (ui.moreFailed) item(key = "moreFailed") { RetryNote("Couldn't load more.", { vm.retryMore() }, Modifier.padding(horizontal = 20.dp)) }
        if (ui.loadingMore) item(key = "more") { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(78.dp)) }
    }

    if (filterOpen) FilterSheet(container, vm, ui.filters, onClose = { filterOpen = false }) { vm.setFilters(it); filterOpen = false }
}

/** The day's net: shown only when every income/expense that day shares one currency, with a sign and decimals. */
private fun dayNet(list: List<Transaction>): String? {
    val spending = list.filter { it.type != "TRANSFER" }
    if (spending.isEmpty()) return null
    val currency = spending.first().currency
    if (spending.any { it.currency != currency }) return null
    val net = spending.sumOf { if (it.type == "EXPENSE") -it.amount else it.amount }
    return formatMoney(net, currency, signed = net > 0)
}

@Composable
private fun SearchBar(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = Spent.colors
    Row(
        modifier.height(48.dp).card(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LucideIcon("search", size = 20.dp, tint = c.textSecondary)
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("Search merchants, notes, amount", color = c.textSecondary.copy(alpha = 0.8f), fontSize = 14.sp, maxLines = 1)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = c.textPrimary, fontSize = 15.sp, fontFamily = Inter, fontWeight = FontWeight.SemiBold),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FilterButton(count: Int, onClick: () -> Unit) {
    val c = Spent.colors
    Box(Modifier.size(44.dp)) {
        Box(Modifier.size(44.dp).card(RoundedCornerShape(14.dp)).pressable(onClick, scaleTo = 0.92f), contentAlignment = Alignment.Center) {
            LucideIcon("sliders-horizontal", size = 22.dp, tint = c.textPrimary)
        }
        if (count > 0) {
            Box(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(20.dp).background(c.expense, CircleShape), contentAlignment = Alignment.Center) {
                Text(count.toString(), color = androidx.compose.ui.graphics.Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Upcoming items live in their own folded card, not scattered through history. */
@Composable
private fun UpcomingAccordion(items: List<Transaction>, balances: Map<String, Long>, open: Boolean, onToggle: () -> Unit, onOpen: (String) -> Unit) {
    val c = Spent.colors
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "upcomingChevron")
    Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).animateContentSize()) {
        Row(
            Modifier.fillMaxWidth().pressable(onToggle, scaleTo = 0.99f).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LucideIcon("clock", size = 15.dp, tint = c.warning)
                Text("Upcoming (${items.size})", color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            LucideIcon("chevron-down", size = 16.dp, tint = c.textSecondary, modifier = Modifier.rotate(turn))
        }
        if (open) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
            Column {
                items.forEachIndexed { i, tx ->
                    if (i > 0) RowDivider(16.dp)
                    TransactionItem(tx, balances["${tx.id}:${tx.accountId}"]) { onOpen(tx.id) }
                }
            }
        }
    }
}

@Composable
internal fun FilterSheet(container: AppContainer, vm: TransactionsViewModel, start: TxFilters, onClose: () -> Unit, onApply: (TxFilters) -> Unit) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.bootstrap.start() }
    val boot by container.repo.bootstrap.state.collectAsStateWithLifecycle()
    val data = boot.data
    var draft by remember { mutableStateOf(start) }
    var count by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(draft) {
        delay(250)
        count = vm.countFor(draft)
    }
    val accounts = data?.accounts.orEmpty().filter { !it.isArchived }
    val categories = remember(data) { ((data?.expenseCategories ?: emptyList()) + (data?.incomeCategories ?: emptyList())).filter { !it.isArchived } }
    val tags = data?.tags.orEmpty()
    val custom = draft.datePreset == "custom"
    FormSheet(
        title = "Filters",
        onClose = onClose,
        onSave = { onApply(draft) },
        saveLabel = "Show ${count ?: "\u2026"} ${if (count == 1) "result" else "results"}",
        inlineExtra = true,
        extraActions = {
            Box(Modifier.height(52.dp).clip(RoundedCornerShape(14.dp)).pressable({ draft = TxFilters() }, scaleTo = 0.96f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Text("Clear", color = c.accentHover, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Date")
            ChipFlow {
                listOf("this-month" to "This month", "last-30" to "Last 30 days", "last-month" to "Last month", "custom" to "Custom").forEach { (v, l) ->
                    SelectChip(l, draft.datePreset == v, {
                        draft = if (draft.datePreset == v) draft.copy(datePreset = "all", dateFrom = null, dateTo = null)
                        else if (v == "custom") draft.copy(datePreset = "custom", dateFrom = draft.dateFrom ?: LocalDate.now().withDayOfMonth(1), dateTo = draft.dateTo ?: LocalDate.now())
                        else draft.copy(datePreset = v, dateFrom = null, dateTo = null)
                    })
                }
            }
            if (custom) {
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DateField(null, draft.dateFrom ?: LocalDate.now(), { draft = draft.copy(dateFrom = it) }, Modifier.weight(1f))
                    DateField(null, draft.dateTo ?: LocalDate.now(), { draft = draft.copy(dateTo = it) }, Modifier.weight(1f))
                }
            }
        }
        if (accounts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Account")
                if (accounts.size <= 4) {
                    ChipFlow { accounts.forEach { a -> SelectChip(a.name, draft.accountId == a.id, { draft = draft.copy(accountId = if (draft.accountId == a.id) null else a.id) }) } }
                } else {
                    SelectField(null, accounts.firstOrNull { it.id == draft.accountId }?.name, listOf<Pair<String?, String>>(null to "All accounts") + accounts.map { it.id to it.name }, { draft = draft.copy(accountId = it) }, placeholder = "All accounts")
                }
            }
        }
        if (categories.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Category")
                SelectField(null, categories.firstOrNull { it.id == draft.categoryId }?.name, listOf<Pair<String?, String>>(null to "All categories") + categories.map { it.id to it.name }, { draft = draft.copy(categoryId = it) }, placeholder = "All categories")
            }
        }
        if (tags.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Tag")
                SelectField(null, tags.firstOrNull { it.id == draft.tagId }?.name, listOf<Pair<String?, String>>(null to "All tags") + tags.map { it.id to it.name }, { draft = draft.copy(tagId = it) }, placeholder = "All tags")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Amount")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                AmountBox(draft.amountMin, "Min", Modifier.weight(1f)) { draft = draft.copy(amountMin = it) }
                Box(Modifier.size(width = 12.dp, height = 2.dp).background(c.borderStrong))
                AmountBox(draft.amountMax, "Max", Modifier.weight(1f)) { draft = draft.copy(amountMax = it) }
            }
        }
    }
}

@Composable
private fun AmountBox(value: String, placeholder: String, modifier: Modifier, onChange: (String) -> Unit) {
    val c = Spent.colors
    Box(modifier.height(52.dp).card(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
        if (value.isEmpty()) Text(placeholder, color = c.textSecondary.copy(alpha = 0.8f), fontSize = 15.sp)
        BasicTextField(
            value = value,
            onValueChange = { s -> if (s.all { it.isDigit() || it == '.' }) onChange(s) },
            singleLine = true,
            textStyle = TextStyle(color = c.textPrimary, fontSize = 15.sp, fontFamily = Inter, fontWeight = FontWeight.SemiBold),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val waiting = pending.count { it.error == null }
        if (waiting > 0) {
            SurfaceCard(color = c.warningSubtle) {
                Text("$waiting waiting to send. They go as soon as you are online.", color = c.warning, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        pending.filter { it.error != null }.forEach { item ->
            SurfaceCard(color = c.expenseSubtle, onClick = { container.repo.discardPending(item.key) }) {
                Text("Could not send one: ${item.error}. Tap to remove it.", color = c.expense, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
