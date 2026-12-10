package app.spent.platform

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * What the app was asked to do when it was opened from outside: an app shortcut, the quick-settings tile or the
 * home-screen widget. The main screen watches [pending], does it, and calls [consume].
 */
object LaunchActions {
    const val ADD_EXPENSE = "app.spent.action.ADD_EXPENSE"
    const val ADD_INCOME = "app.spent.action.ADD_INCOME"
    const val TRANSACTIONS = "app.spent.action.TRANSACTIONS"
    const val NOTIFICATIONS = "app.spent.action.NOTIFICATIONS"
    const val WRAPPED = "app.spent.action.WRAPPED"

    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending

    /** Remembers the request carried by an intent (ignores any other intent). */
    fun handle(intent: Intent?) {
        when (val action = intent?.action) {
            ADD_EXPENSE, ADD_INCOME, TRANSACTIONS, NOTIFICATIONS -> _pending.value = action
            WRAPPED -> AuthLinks.openWrapped()
        }
    }

    fun consume() {
        _pending.value = null
    }

    /** An explicit intent that opens the app and asks it to do [action]. */
    fun intent(context: Context, action: String): Intent =
        Intent(action).setClassName(context.packageName, "app.spent.MainActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
}
