package app.spent.data

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import app.spent.core.ApiClient
import app.spent.core.ApiException
import app.spent.core.AppJson
import app.spent.core.DiskCache
import app.spent.core.jsonOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * All server data the screens use, each piece cached on disk and kept fresh in the background.
 * Screens only read these flows; writes go through [act], which runs one of the website's own
 * server actions and then refreshes whatever it may have changed.
 */
/** What happened when a new transaction was saved. */
sealed interface SaveResult {
    data object Saved : SaveResult

    /** The phone was offline: it is kept on the phone and sent as soon as there is a connection. */
    data object Queued : SaveResult

    data class Failed(val message: String) : SaveResult
}

/** How long the app must be away from the last reload before coming back reloads again. */
const val RETURN_GAP_MS = 30_000L

/** Changes this close together share one reload of everything on screen. */
private const val COALESCE_MS = 400L

class Repository(
    private val api: ApiClient,
    private val cache: DiskCache,
    private val scope: CoroutineScope,
    private val queue: app.spent.core.OfflineQueue,
) {
    /** Transactions waiting on the phone to be sent. */
    val pending = queue.items

    private fun <T> remote(key: String, serializer: KSerializer<T>, fetch: suspend () -> T) = RemoteValue(scope, cache, key, serializer, fetch)

    private suspend fun <T> q(name: String, serializer: KSerializer<T>, args: JsonObject = JsonObject(emptyMap())): T {
        val raw = api.query(name, args)
        return withContext(Dispatchers.Default) { AppJson.decodeFromJsonElement(serializer, raw) }
    }

    val bootstrap = remote("bootstrap", Bootstrap.serializer()) { q("bootstrap", Bootstrap.serializer()) }
    val dashboard = remote("dashboard", Dashboard.serializer()) { q("dashboard", Dashboard.serializer()) }
    val accounts = remote("accounts", ListSerializer(Account.serializer())) {
        q("accounts", ListSerializer(Account.serializer()), buildJsonObject { put("includeArchived", true) })
    }
    val categories = remote("categories", CategoriesResponse.serializer()) { q("categories", CategoriesResponse.serializer()) }
    val budgets = remote("budgets", ListSerializer(Budget.serializer())) { q("budgets", ListSerializer(Budget.serializer())) }
    val goals = remote("goals", ListSerializer(Goal.serializer())) { q("goals", ListSerializer(Goal.serializer())) }
    val recurring = remote("recurring", RecurringResponse.serializer()) { q("recurring", RecurringResponse.serializer()) }
    val loans = remote("loans", LoansResponse.serializer()) { q("loans", LoansResponse.serializer()) }
    val wrapped = remote("wrapped", WrappedCard.serializer()) { q("wrapped", WrappedCard.serializer()) }

    /** The year's figures for the Wrapped screens, asked for fresh each time they are opened. */
    suspend fun wrappedStory(): WrappedStory? = q("wrappedStory", WrappedStoryResponse.serializer()).story

    private val reportValues = HashMap<String, RemoteValue<Reports>>()

    /** Reports for a date preset (and custom range), one cached value each. */
    fun reports(preset: String, from: String? = null, to: String? = null): RemoteValue<Reports> = synchronized(reportValues) {
        reportValues.getOrPut("$preset|$from|$to") {
            remote("reports:$preset:$from:$to", Reports.serializer()) {
                q(
                    "reports",
                    Reports.serializer(),
                    buildJsonObject {
                        put("preset", preset)
                        from?.let { put("from", it) }
                        to?.let { put("to", it) }
                    },
                )
            }
        }
    }

    private val all: List<RemoteValue<*>> get() = listOf(bootstrap, dashboard, accounts, categories, budgets, goals, recurring, loans, wrapped)

    private val _tick = kotlinx.coroutines.flow.MutableStateFlow(0)

    /** Goes up on every [refreshAll], so screens that load their own data know to load it again. */
    val tick: kotlinx.coroutines.flow.StateFlow<Int> = _tick

    private var lastReturn: Long? = null

    /**
     * Called when the app comes back to the screen, so changes made on the website or another phone show up.
     * The first call only notes the time (everything is loading anyway), and quick switching in and out does not
     * reload each time. [force] is for a connection coming back.
     */
    @Synchronized
    fun refreshOnReturn(now: Long = System.nanoTime() / 1_000_000, force: Boolean = false) {
        val last = lastReturn
        if (!force && (last == null || now - last < RETURN_GAP_MS)) {
            if (last == null) lastReturn = now
            return
        }
        lastReturn = now
        refreshAll()
    }

    /** Pull everything that has been shown at least once (after a change, a return to the app, or a new connection). */
    fun refreshAll() {
        _tick.value += 1
        // Several changes in a row (a save, then the repeat rule it makes) reload everything once more, not once each.
        val now = System.nanoTime() / 1_000_000
        synchronized(refreshLock) {
            if (now - lastRefresh < COALESCE_MS) {
                if (!trailing) {
                    trailing = true
                    scope.launch { delay(COALESCE_MS); synchronized(refreshLock) { trailing = false; lastRefresh = System.nanoTime() / 1_000_000 }; reloadStarted() }
                }
                return
            }
            lastRefresh = now
        }
        reloadStarted()
    }

    private fun reloadStarted() {
        all.filter { it.started0 }.forEach { it.refresh() }
        synchronized(reportValues) { reportValues.values.filter { it.started0 } }.forEach { it.refresh() }
    }

    private val refreshLock = Any()
    private var lastRefresh = 0L
    private var trailing = false

    // ---- reading one-off data

    suspend fun transactionsPage(args: JsonObject): TransactionPage = q("transactions", TransactionPage.serializer(), args)

    suspend fun budgetsFor(month: String): List<Budget> = q("budgets", ListSerializer(Budget.serializer()), buildJsonObject { put("month", month) })

    suspend fun budgetTransactions(id: String, periodStart: String, periodEnd: String, currency: String): List<BudgetTx> =
        q("budgetTransactions", ListSerializer(BudgetTx.serializer()), buildJsonObject {
            put("id", id)
            put("periodStart", periodStart)
            put("periodEnd", periodEnd)
            put("currency", currency)
        })

    /** Balance after each transaction, keyed "transactionId:accountId". */
    suspend fun runningBalances(): Map<String, Long> = q("runningBalances", MapSerializer(String.serializer(), Long.serializer()))

    suspend fun calendarAgenda(): List<CalendarItem> = q("calendarAgenda", ListSerializer(CalendarItem.serializer()))

    suspend fun calendarMonth(month: String): CalendarMonth = q("calendarMonth", CalendarMonth.serializer(), buildJsonObject { put("month", month) })

    suspend fun transaction(id: String): Transaction? =
        runCatching { q("transaction", Transaction.serializer(), buildJsonObject { put("id", id) }) }.getOrNull()

    data class AccountActivity(val transactions: List<Transaction>, val runningBalances: Map<String, Long>, val sparkline: List<Long>, val monthChange: Long)

    suspend fun accountActivity(id: String): AccountActivity? {
        val raw = api.query("accountActivity", buildJsonObject { put("id", id) })
        if (raw !is JsonObject) return null
        return AccountActivity(
            transactions = AppJson.decodeFromJsonElement(ListSerializer(Transaction.serializer()), raw["transactions"] ?: return null),
            runningBalances = AppJson.decodeFromJsonElement(kotlinx.serialization.builtins.MapSerializer(kotlinx.serialization.serializer<String>(), kotlinx.serialization.serializer<Long>()), raw["runningBalances"] ?: JsonObject(emptyMap())),
            sparkline = AppJson.decodeFromJsonElement(ListSerializer(kotlinx.serialization.serializer<Long>()), raw["sparkline"] ?: return null),
            monthChange = (raw["monthChange"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toLongOrNull() ?: 0,
        )
    }

    // ---- writes

    /**
     * Runs one of the website's server actions. Returns null on success, or the message to show.
     * Everything on screen is refreshed afterwards, so the app and the website never disagree.
     */
    suspend fun act(name: String, vararg args: Any?): String? {
        return try {
            val result = api.action(name, *args.map { jsonOf(it) }.toTypedArray())
            val error = (result as? JsonObject)?.get("error")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
            if (error != null && error != "null") {
                error
            } else {
                refreshAll()
                null
            }
        } catch (e: ApiException) {
            e.message
        }
    }

    /** Like [act] but returns the raw result for actions that return data (created ids etc.). */
    suspend fun actRaw(name: String, vararg args: Any?): JsonElement {
        val result = api.action(name, *args.map { jsonOf(it) }.toTypedArray())
        refreshAll()
        return result
    }

    /**
     * Saves a new transaction. With no connection it is kept on the phone (with a key, so a retry can never add it
     * twice) and sent later; the person sees it as saved either way.
     */
    suspend fun createTransaction(payload: Map<String, Any?>): SaveResult {
        val encoded = jsonOf(payload).toString()
        val key = java.util.UUID.randomUUID().toString()
        return try {
            val result = api.actionKeyed("createTransactionAction", key, jsonOf(payload))
            val error = (result as? JsonObject)?.get("error")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
            if (error != null && error != "null") {
                SaveResult.Failed(error)
            } else {
                refreshAll()
                SaveResult.Saved
            }
        } catch (e: ApiException) {
            if (e.isNetwork) {
                // The key is kept with the saved copy, so if the server did receive this one the retry is recognised.
                queue.addWithKey(key, encoded)
                SaveResult.Queued
            } else {
                SaveResult.Failed(e.message ?: "Something went wrong.")
            }
        }
    }

    /** Edits a transaction. Offline, the edit is kept on the phone and sent later with a retry key. */
    suspend fun updateTransaction(id: String, payload: Map<String, Any?>): SaveResult =
        keyedWrite("updateTransactionAction", buildList { add(jsonOf(id)); add(jsonOf(payload)) })

    /** Deletes a transaction. Offline, the delete is kept on the phone and sent later with a retry key. */
    suspend fun deleteTransaction(id: String): SaveResult = keyedWrite("deleteTransactionAction", listOf(jsonOf(id)))

    private suspend fun keyedWrite(action: String, args: List<JsonElement>): SaveResult {
        val key = java.util.UUID.randomUUID().toString()
        return try {
            val result = api.actionKeyed(action, key, *args.toTypedArray())
            val error = (result as? JsonObject)?.get("error")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
            if (error != null && error != "null") {
                SaveResult.Failed(error)
            } else {
                refreshAll()
                SaveResult.Saved
            }
        } catch (e: ApiException) {
            if (e.isNetwork) {
                queue.addWithKey(key, kotlinx.serialization.json.JsonArray(args).toString(), action)
                SaveResult.Queued
            } else {
                SaveResult.Failed(e.message ?: "Something went wrong.")
            }
        }
    }

    private val flushLock = kotlinx.coroutines.sync.Mutex()

    /** Sends what was saved offline, oldest first. Stops at the first connection problem; a rejected one is kept with its reason. */
    suspend fun flushQueue() {
        if (!flushLock.tryLock()) return
        try {
            var sent = false
            for (item in queue.items.value.filter { it.error == null }) {
                try {
                    val parsed = AppJson.parseToJsonElement(item.payload)
                    val args: List<JsonElement> =
                        if (item.action == "createTransactionAction") listOf(parsed) else (parsed as? kotlinx.serialization.json.JsonArray)?.toList() ?: listOf(parsed)
                    val result = api.actionKeyed(item.action, item.key, *args.toTypedArray())
                    val error = (result as? JsonObject)?.get("error")?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
                    if (error != null && error != "null") {
                        queue.markFailed(item.key, error)
                    } else {
                        queue.remove(item.key)
                        sent = true
                    }
                } catch (e: ApiException) {
                    if (e.isNetwork) break
                    queue.markFailed(item.key, e.message ?: "Could not be sent.")
                }
            }
            if (sent) refreshAll()
        } finally {
            flushLock.unlock()
        }
    }

    fun discardPending(key: String) = queue.remove(key)

    fun clearCache() {
        cache.clear()
        queue.clear()
    }

    fun launchRefresh() {
        scope.launch { refreshAll() }
    }
}
