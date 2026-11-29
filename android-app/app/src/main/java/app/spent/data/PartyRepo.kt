package app.spent.data

import app.spent.core.ApiClient
import app.spent.core.ApiException
import app.spent.core.AppJson
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put

// Reads and writes for People and Groups. Repository keeps its api private, so reads go through the
// ApiClient (container.api) and writes through Repository.act like every other screen.

suspend fun ApiClient.queryParties(): PartiesResponse = AppJson.decodeFromJsonElement(PartiesResponse.serializer(), query("parties"))

/** The chat with one name, or null when the server has none (JSON null). */
suspend fun ApiClient.queryPartyThread(key: String): PartyThread? {
    val raw = query("partyThread", buildJsonObject { put("key", key) })
    return if (raw is JsonObject) AppJson.decodeFromJsonElement(PartyThread.serializer(), raw) else null
}

suspend fun ApiClient.queryGroups(): List<GroupListItem> = AppJson.decodeFromJsonElement(ListSerializer(GroupListItem.serializer()), query("groups"))

suspend fun ApiClient.queryGroup(id: String): GroupDetail? {
    val raw = query("group", buildJsonObject { put("id", id) })
    return if (raw is JsonObject) AppJson.decodeFromJsonElement(GroupDetail.serializer(), raw) else null
}

/** Runs a read and turns any failure into a Result, never swallowing cancellation. */
suspend fun <T> loadCatching(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}

fun Throwable.friendlyMessage(): String = (this as? ApiException)?.message ?: "Could not load. Check your connection."

/** Runs an action that answers with an id (createGroupAction). Returns (error, id). */
suspend fun Repository.actForId(name: String, vararg args: Any?): Pair<String?, String?> = try {
    val result = actRaw(name, *args) as? JsonObject
    val error = (result?.get("error") as? JsonPrimitive)?.contentOrNull
    if (error != null) error to null else null to (result?.get("id") as? JsonPrimitive)?.contentOrNull
} catch (e: ApiException) {
    e.message to null
}
