package app.spent

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import app.spent.core.ApiClient
import app.spent.core.ApiException
import app.spent.core.AppJson
import app.spent.ui.MainShell
import app.spent.ui.screens.AboutScreen
import app.spent.ui.screens.BackupScreen
import app.spent.ui.screens.BudgetsScreen
import app.spent.ui.screens.CalendarScreen
import app.spent.ui.screens.CategoriesScreen
import app.spent.ui.screens.GoalsScreen
import app.spent.ui.screens.LoginScreen
import app.spent.ui.screens.PreferencesScreen
import app.spent.ui.screens.ProfileScreen
import app.spent.ui.screens.RecurringScreen
import app.spent.ui.screens.ReportsScreen
import app.spent.ui.screens.NotificationsScreen
import app.spent.ui.theme.Spent
import app.spent.ui.theme.SpentTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Answers every app request from the saved server answers, so screens fill with real data and no network. */
class FakeApi : ApiClient("http://fake.invalid", null) {
    private fun sample(name: String): String? = javaClass.classLoader?.getResourceAsStream("samples/$name.json")?.bufferedReader()?.readText()

    override fun hasSession(): Boolean = true

    override suspend fun query(name: String, args: JsonObject): JsonElement {
        val text = sample(name) ?: throw ApiException("No sample for $name", 404)
        return AppJson.parseToJsonElement(text)
    }

    override suspend fun action(name: String, vararg args: JsonElement): JsonElement = JsonObject(emptyMap())
}

/**
 * Draws the real screens on the computer and saves PNGs to app/build/shots, at the same 390 x 844 size as the
 * website's phone view, so the two can be compared side by side.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w390dp-h2300dp-xhdpi")
class ScreenshotsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun container() = AppContainer(ApplicationProvider.getApplicationContext<Application>(), FakeApi())

    private fun settle(frames: Int = 40) {
        rule.mainClock.autoAdvance = false
        repeat(frames) {
            Thread.sleep(40)
            rule.mainClock.advanceTimeBy(80)
        }
    }

    private fun draw(dark: Boolean, content: @Composable () -> Unit) {
        rule.setContent {
            SpentTheme(darkTheme = dark) { Box(Modifier.fillMaxSize().background(Spent.colors.bg)) { content() } }
        }
    }

    private fun shot(name: String) {
        settle()
        rule.onRoot().captureRoboImage("build/shots/$name.png")
    }

    @Test
    fun login() {
        val c = container()
        draw(false) { LoginScreen(c) }
        shot("login")
    }

    @Test
    fun home() {
        val c = container()
        draw(false) { MainShell(c) }
        shot("home")
    }

    @Test
    fun homeDark() {
        val c = container()
        draw(true) { MainShell(c) }
        shot("home-dark")
    }

    @Test
    fun tabs() {
        val c = container()
        draw(false) { MainShell(c) }
        settle()
        for (tab in listOf("Transactions", "Accounts", "Settings")) {
            rule.onNodeWithText(tab).performClick()
            shot("tab-" + tab.lowercase())
        }
    }

    @Test
    fun stackScreens() {
        val c = container()
        val screen = androidx.compose.runtime.mutableStateOf(0)
        draw(false) {
            when (screen.value) {
                0 -> BudgetsScreen(c) {}
                1 -> GoalsScreen(c) {}
                2 -> RecurringScreen(c) {}
                3 -> CalendarScreen(c, {}) {}
                4 -> ReportsScreen(c) {}
                5 -> CategoriesScreen(c) {}
                6 -> PreferencesScreen(c) {}
                7 -> ProfileScreen(c) {}
                8 -> AboutScreen {}
                9 -> BackupScreen(c) {}
                else -> NotificationsScreen(c) {}
            }
        }
        val names = listOf("budgets", "goals", "recurring", "calendar", "reports", "categories", "preferences", "profile", "about", "backup", "notifications")
        names.forEachIndexed { i, n ->
            screen.value = i
            shot(n)
        }
    }
}
