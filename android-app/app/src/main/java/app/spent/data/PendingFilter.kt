package app.spent.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/**
 * A filter another screen wants the Transactions tab to open with ("See all" on a category, a report or an
 * account). The shell sets it and switches tab; the timeline applies it and calls [consume].
 */
object PendingFilter {
    data class Request(
        val accountId: String? = null,
        val categoryId: String? = null,
        val type: String? = null,
        val dateFrom: LocalDate? = null,
        val dateTo: LocalDate? = null,
    )

    private val _pending = MutableStateFlow<Request?>(null)
    val pending: StateFlow<Request?> = _pending

    fun request(request: Request) {
        _pending.value = request
    }

    private val _view = MutableStateFlow<String?>(null)

    /** A view of the Transactions tab to open on ("timeline", "people" or "groups"). */
    val pendingView: StateFlow<String?> = _view

    fun openView(view: String) {
        _view.value = view
    }

    fun consumeView(): String? {
        val v = _view.value
        _view.value = null
        return v
    }

    /** Takes the request, leaving none behind. */
    fun consume(): Request? {
        val r = _pending.value
        _pending.value = null
        return r
    }
}
