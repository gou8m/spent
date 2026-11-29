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

    fun setTheme(mode: String) {
        _theme.value = mode
        store.edit().putString("theme", mode).apply()
    }
}
