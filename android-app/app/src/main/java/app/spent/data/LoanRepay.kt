package app.spent.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * "Pay from one of my accounts" on a loan: the loan's sheet asks, the shell opens the new-transaction form already
 * set to repay that loan, and takes the request.
 */
object LoanRepay {
    class Request(val loanId: String, val received: Boolean)

    private val _pending = MutableStateFlow<Request?>(null)
    val pending: StateFlow<Request?> = _pending

    fun ask(loanId: String, direction: String) {
        _pending.value = Request(loanId, received = direction == "LENT")
    }

    fun consume(): Request? = _pending.value.also { _pending.value = null }
}
