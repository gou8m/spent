package app.spent.data

import app.spent.core.ApiException
import app.spent.core.AppJson
import app.spent.core.DiskCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer

/** What a screen shows: the last known data (from disk or the server) plus whether a refresh is under way. */
data class Loadable<T>(val data: T? = null, val refreshing: Boolean = false, val error: String? = null, val offline: Boolean = false) {
    /** Nothing to show and the last try failed. While trying again this is false, so the placeholders come back. */
    val failed: Boolean get() = data == null && error != null && !refreshing

    /** Something is on screen, but the last refresh failed, so it may be old. */
    val stale: Boolean get() = data != null && error != null
}

/**
 * One piece of server data, kept fresh in the background. On first use it loads the saved copy from
 * disk (so the screen has content immediately, even offline) and then asks the server; each answer
 * replaces the data and is saved for next time. A failed refresh keeps what is on screen.
 */
class RemoteValue<T>(
    private val scope: CoroutineScope,
    private val cache: DiskCache,
    private val key: String,
    private val serializer: KSerializer<T>,
    private val fetch: suspend () -> T,
) {
    private val _state = MutableStateFlow(Loadable<T>())
    val state: StateFlow<Loadable<T>> = _state
    private val lock = Mutex()
    @Volatile
    private var started = false

    val started0: Boolean get() = started

    /** Call when a screen starts showing this value. Cheap after the first call. */
    fun start() {
        if (started) return
        started = true
        scope.launch(Dispatchers.IO) {
            cache.read(key)?.let { text ->
                runCatching { AppJson.decodeFromString(serializer, text) }.getOrNull()?.let { saved ->
                    _state.update { it.copy(data = saved) }
                }
            }
            refreshNow()
        }
    }

    fun refresh(): Job {
        started = true
        return scope.launch(Dispatchers.IO) { refreshNow() }
    }

    suspend fun refreshNow() {
        lock.withLock {
            _state.update { it.copy(refreshing = true) }
            try {
                val fresh = fetch()
                _state.value = Loadable(data = fresh)
                cache.write(key, AppJson.encodeToString(serializer, fresh))
            } catch (e: ApiException) {
                _state.update { it.copy(refreshing = false, error = e.message ?: "Something went wrong.", offline = e.isNetwork) }
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(refreshing = false, error = "Something went wrong.", offline = false) }
            }
        }
    }

    /** Replaces the data right away (an optimistic edit) without waiting for the server. */
    fun setLocal(transform: (T) -> T) {
        _state.update { current -> current.data?.let { current.copy(data = transform(it)) } ?: current }
    }
}
