package app.spent.core

import android.content.Context
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/**
 * A change saved on the phone while offline, waiting to be sent. `key` makes the send safe to retry.
 * `action` is the server action (create keeps its single payload object; update and delete keep a JSON array of arguments).
 */
@Serializable
data class PendingTransaction(val key: String, val payload: String, val error: String? = null, val action: String = "createTransactionAction")

/** The phone's outbox. It survives the app being closed, and is emptied by the repository when a connection is back. */
class OfflineQueue(context: Context) {
    private val store = context.getSharedPreferences("spent_queue", Context.MODE_PRIVATE)
    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<PendingTransaction>> = _items

    private fun load(): List<PendingTransaction> =
        runCatching { AppJson.decodeFromString(ListSerializer(PendingTransaction.serializer()), store.getString("items", "[]") ?: "[]") }.getOrDefault(emptyList())

    @Synchronized
    private fun save(list: List<PendingTransaction>) {
        _items.value = list
        store.edit().putString("items", AppJson.encodeToString(ListSerializer(PendingTransaction.serializer()), list)).apply()
    }

    @Synchronized
    fun addWithKey(key: String, payload: String, action: String = "createTransactionAction") {
        save(_items.value + PendingTransaction(key, payload, null, action))
    }

    fun newKey(): String = UUID.randomUUID().toString()

    @Synchronized
    fun remove(key: String) = save(_items.value.filterNot { it.key == key })

    @Synchronized
    fun markFailed(key: String, message: String) = save(_items.value.map { if (it.key == key) it.copy(error = message) else it })

    @Synchronized
    fun clear() = save(emptyList())
}
