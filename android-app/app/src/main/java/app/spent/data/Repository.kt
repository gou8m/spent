package app.spent.data

import app.spent.core.ApiClient
import app.spent.core.ApiException
import app.spent.core.AppJson
import app.spent.core.DiskCache
import app.spent.core.jsonOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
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
class Repository(
    private val api: ApiClient,
    private val cache: DiskCache,
    private val scope: CoroutineScope,
) {
    private fun <T> remote(key: String, serializer: KSerializer<T>, fetch: suspend () -> T) = RemoteValue(scope, cache, key, serializer, fetch)

    private suspend fun <T> q(name: String, serializer: KSerializer<T>, args: JsonObject = JsonObject(emptyMap())): T =
        AppJson.decodeFromJsonElement(serializer, api.query(name, args))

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

    private val all: List<RemoteValue<*>> get() = listOf(bootstrap, dashboard, accounts, categories, budgets, goals, recurring, loans)

    /** Pull everything that has been shown at least once (after a change, or pull-to-refresh). */
    fun refreshAll() {
        all.filter { it.started0 }.forEach { it.refresh() }
        synchronized(reportValues) { reportValues.values.filter { it.started0 } }.forEach { it.refresh() }
    }

    // ---- reading one-off data

    suspend fun transactionsPage(args: JsonObject): TransactionPage = q("transactions", TransactionPage.serializer(), args)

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

    fun clearCache() {
        cache.clear()
    }

    fun launchRefresh() {
        scope.launch { refreshAll() }
    }
}
