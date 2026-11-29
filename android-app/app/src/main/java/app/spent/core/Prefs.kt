package app.spent.core

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Small settings that live on the phone only (the theme choice). */
class Prefs(context: Context) {
    private val store = context.getSharedPreferences("spent_prefs", Context.MODE_PRIVATE)
    private val _theme = MutableStateFlow(store.getString("theme", "system") ?: "system")

    /** "system", "light" or "dark". */
    val theme: StateFlow<String> = _theme

    private val _checklistDismissed = MutableStateFlow(store.getBoolean("checklistDismissed", false))

    /** Whether the "Get started" card on Home was hidden. */
    val checklistDismissed: StateFlow<Boolean> = _checklistDismissed

    fun dismissChecklist() {
        _checklistDismissed.value = true
        store.edit().putBoolean("checklistDismissed", true).apply()
    }

    fun setTheme(mode: String) {
        _theme.value = mode
        store.edit().putString("theme", mode).apply()
    }

    private val _appLock = MutableStateFlow(store.getBoolean("appLock", false))

    /** Whether the app asks for fingerprint, face or screen lock when opened. */
    val appLock: StateFlow<Boolean> = _appLock

    fun setAppLock(on: Boolean) {
        _appLock.value = on
        store.edit().putBoolean("appLock", on).apply()
    }

    private val _onboardingSeen = MutableStateFlow(store.getBoolean("onboardingSeen", false))

    /** Whether the first-run slides were shown (finished or skipped). */
    val onboardingSeen: StateFlow<Boolean> = _onboardingSeen

    fun setOnboardingSeen() {
        _onboardingSeen.value = true
        store.edit().putBoolean("onboardingSeen", true).apply()
    }

    /** Whether the polite "turn on alerts" question was already shown. */
    var notificationsAsked: Boolean
        get() = store.getBoolean("notificationsAsked", false)
        set(v) = store.edit().putBoolean("notificationsAsked", v).apply()

    /** Whether alerts are wanted on this phone (the person can turn this off in Preferences). */
    private val _phoneAlerts = MutableStateFlow(store.getBoolean("phoneAlerts", true))
    val phoneAlerts: StateFlow<Boolean> = _phoneAlerts

    fun setPhoneAlerts(on: Boolean) {
        _phoneAlerts.value = on
        store.edit().putBoolean("phoneAlerts", on).apply()
    }

    /** Ids of alerts already posted to the phone, so each is shown once. */
    var postedAlertIds: Set<String>
        get() = store.getStringSet("postedAlertIds", emptySet()) ?: emptySet()
        set(v) = store.edit().putStringSet("postedAlertIds", v.toSet()).apply()
}
