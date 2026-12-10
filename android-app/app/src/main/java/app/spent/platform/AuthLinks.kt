package app.spent.platform

import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The links in Spent's emails (reset password, confirm email, confirm a new email, Wrapped) open here instead of the
 * browser.
 * The website's asset links already trust this app, so Android hands these https links straight to it.
 */
object AuthLinks {
    data class Link(val kind: String, val token: String)

    private val _pending = MutableStateFlow<Link?>(null)
    val pending: StateFlow<Link?> = _pending

    /** Set when the server says the session ended (signed out elsewhere, or the account no longer exists). */
    private val _sessionEnded = MutableStateFlow(false)
    val sessionEnded: StateFlow<Boolean> = _sessionEnded

    /** Set when the "your year is wrapped" email was tapped; Wrapped opens once someone is signed in. */
    private val _wrapped = MutableStateFlow(false)
    val wrapped: StateFlow<Boolean> = _wrapped

    fun closeWrapped() {
        _wrapped.value = false
    }

    fun handle(intent: Intent?) {
        val uri = intent?.data ?: return
        val host = uri.host ?: return
        if (host != "www.spentonline.in" && host != "spentonline.in") return
        if (uri.path?.trimEnd('/') == "/wrapped") {
            _wrapped.value = true
            return
        }
        val token = uri.getQueryParameter("token").orEmpty()
        val kind = when (uri.path?.trimEnd('/')) {
            "/reset-password" -> "reset"
            "/verify-email" -> "verify"
            "/verify-email-change" -> "verify-change"
            else -> return
        }
        _pending.value = Link(kind, token)
    }

    fun done() {
        _pending.value = null
    }

    fun markSessionEnded() {
        _sessionEnded.value = true
    }

    fun clearSessionEnded() {
        _sessionEnded.value = false
    }
}
