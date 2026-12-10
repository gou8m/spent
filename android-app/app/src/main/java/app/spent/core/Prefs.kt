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

    private val _wrappedHidden = MutableStateFlow(store.getInt("wrappedHidden", 0))

    /** The year whose Wrapped card was closed on Home, so next year's shows again. */
    val wrappedHidden: StateFlow<Int> = _wrappedHidden

    fun hideWrapped(year: Int) {
        _wrappedHidden.value = year
        store.edit().putInt("wrappedHidden", year).apply()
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

    /** The folder allowed for backup files, and when it was last asked about (see data/FolderAsk.kt). */
    var backupFolder: String?
        get() = store.getString("backupFolder", null)
        set(v) = store.edit().putString("backupFolder", v).apply()
    var folderAsked: Boolean
        get() = store.getBoolean("folderAsked", false)
        set(v) = store.edit().putBoolean("folderAsked", v).apply()
    var folderReminderMonth: String?
        get() = store.getString("folderReminderMonth", null)
        set(v) = store.edit().putString("folderReminderMonth", v).apply()

    /** The push address the server has for this phone, and whose it is; null when not registered. */
    var pushToken: String?
        get() = store.getString("pushToken", null)
        set(v) = store.edit().putString("pushToken", v).apply()
    var pushUserId: String?
        get() = store.getString("pushUserId", null)
        set(v) = store.edit().putString("pushUserId", v).apply()

    /** Ids of alerts already posted to the phone, so each is shown once. */
    var postedAlertIds: Set<String>
        get() = store.getStringSet("postedAlertIds", emptySet()) ?: emptySet()
        set(v) = store.edit().putStringSet("postedAlertIds", v.toSet()).apply()

    /** Google Drive backup: "off", "daily", "weekly" or "monthly". It is only on once the person has allowed Drive. */
    var driveFrequency: String
        get() = store.getString("driveFrequency", "off") ?: "off"
        set(v) = store.edit().putString("driveFrequency", v).apply()

    /** Whose Drive folder this is, so another Spent account on the same phone never writes into it. */
    var driveUserId: String?
        get() = store.getString("driveUserId", null)
        set(v) = store.edit().putString("driveUserId", v).apply()

    var driveFolderId: String?
        get() = store.getString("driveFolderId", null)
        set(v) = store.edit().putString("driveFolderId", v).apply()

    /** When backing up to Drive began (epoch day); weekly and monthly copies are only named for days after it. */
    var driveSinceDay: Long
        get() = store.getLong("driveSinceDay", 0L)
        set(v) = store.edit().putLong("driveSinceDay", v).apply()

    var driveLastAt: Long
        get() = store.getLong("driveLastAt", 0L)
        set(v) = store.edit().putLong("driveLastAt", v).apply()

    /** Why the last Drive backup failed, or null. */
    var driveLastError: String?
        get() = store.getString("driveLastError", null)
        set(v) = store.edit().putString("driveLastError", v).apply()

    /** True when Google no longer lets Spent use Drive (access removed): the screen offers to allow it again. */
    var driveNeedsAccess: Boolean
        get() = store.getBoolean("driveNeedsAccess", false)
        set(v) = store.edit().putBoolean("driveNeedsAccess", v).apply()
}
