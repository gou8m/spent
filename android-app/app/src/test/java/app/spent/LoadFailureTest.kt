package app.spent

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import app.spent.core.ApiClient
import app.spent.core.ApiException
import app.spent.core.AppJson
import app.spent.data.RETURN_GAP_MS
import app.spent.ui.screens.AccountsScreen
import app.spent.ui.screens.BudgetsScreen
import app.spent.ui.screens.CalendarScreen
import app.spent.ui.screens.CategoriesScreen
import app.spent.ui.screens.GoalsScreen
import app.spent.ui.screens.GroupsListScreen
import app.spent.ui.screens.PeopleListScreen
import app.spent.ui.screens.PreferencesScreen
import app.spent.ui.screens.SettingsScreen
import app.spent.ui.screens.TransactionsScreen
import app.spent.ui.screens.HomeScreen
import app.spent.ui.screens.LoansScreen
import app.spent.ui.screens.NotificationsScreen
import app.spent.ui.screens.RecurringScreen
import app.spent.ui.screens.ReportsScreen
import app.spent.ui.theme.Spent
import app.spent.ui.theme.SpentTheme
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val OFFLINE = "No connection. Check your internet and try again."

/** A server that can be switched off. When on, it answers from the saved samples. */
class SwitchApi(@Volatile var online: Boolean = false) : ApiClient("http://fake.invalid", null) {
    override fun hasSession(): Boolean = true

    override suspend fun query(name: String, args: JsonObject): JsonElement {
        if (!online) throw ApiException(OFFLINE, isNetwork = true)
        val text = javaClass.classLoader?.getResourceAsStream("samples/$name.json")?.bufferedReader()?.readText()
            ?: throw ApiException("No sample for $name", 404)
        return AppJson.parseToJsonElement(text)
    }

    override suspend fun action(name: String, vararg args: JsonElement): JsonElement = JsonObject(emptyMap())
}

/** What the app says when it cannot reach the server: never endless placeholders, never "you have nothing". */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w390dp-h844dp-xhdpi")
class LoadFailureTest {
    @get:Rule
    val rule = createComposeRule()

    private val api = SwitchApi()

    private fun container(): AppContainer {
        val app = ApplicationProvider.getApplicationContext<Application>()
        java.io.File(app.filesDir, "cache").deleteRecursively()
        return AppContainer(app, api).also { it.prefs.notificationsAsked = true }
    }

    private fun settle() {
        rule.mainClock.autoAdvance = false
        repeat(30) {
            Thread.sleep(40)
            rule.mainClock.advanceTimeBy(80)
        }
    }

    private fun draw(content: @Composable () -> Unit) {
        rule.setContent { SpentTheme(darkTheme = false) { Box(Modifier.fillMaxSize().background(Spent.colors.bg)) { content() } } }
        settle()
    }

    private fun count(text: String) = rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().size

    private fun saysItCouldNotLoad(name: String, mustNotSay: List<String> = emptyList()) {
        rule.onRoot().captureRoboImage("build/shots/fail-$name.png")
        assertTrue("$name should say it could not load", count("Couldn't load") > 0)
        assertTrue("$name should offer to try again", count("Try again") > 0)
        for (wrong in mustNotSay) assertEquals("$name must not claim: $wrong", 0, count(wrong))
    }

    @Test fun home() { val c = container(); draw { HomeScreen(c, {}, {}, {}, {}, {}, {}, {}, 0, {}, {}, {}) }; saysItCouldNotLoad("home", listOf("No transactions yet")) }
    @Test fun accounts() { val c = container(); draw { AccountsScreen(c, {}, {}) {} }; saysItCouldNotLoad("accounts", listOf("No accounts yet")) }
    @Test fun goals() { val c = container(); draw { GoalsScreen(c) {} }; saysItCouldNotLoad("goals", listOf("No goals yet")) }
    @Test fun recurring() { val c = container(); draw { RecurringScreen(c) {} }; saysItCouldNotLoad("recurring", listOf("No recurring transactions yet")) }
    @Test fun categories() { val c = container(); draw { CategoriesScreen(c) {} }; saysItCouldNotLoad("categories", listOf("No categories yet")) }
    @Test fun loans() { val c = container(); draw { LoansScreen(c, {}) {} }; saysItCouldNotLoad("loans", listOf("Nothing open")) }
    @Test fun reports() { val c = container(); draw { ReportsScreen(c, {}) }; saysItCouldNotLoad("reports", listOf("Nothing in this period")) }
    @Test fun budgets() { val c = container(); draw { BudgetsScreen(c) {} }; saysItCouldNotLoad("budgets", listOf("Plan your month")) }
    @Test fun calendar() { val c = container(); draw { CalendarScreen(c, {}, {}) }; saysItCouldNotLoad("calendar", listOf("Nothing coming up", "Spent in")) }
    @Test fun notifications() { val c = container(); draw { NotificationsScreen(c) {} }; saysItCouldNotLoad("notifications", listOf("all caught up")) }

    @Test fun transactions() { val c = container(); draw { TransactionsScreen(c, 0, {}) {} }; saysItCouldNotLoad("transactions", listOf("No transactions yet")) }
    @Test fun people() { val c = container(); draw { PeopleListScreen(c, {}, {}, {}) }; saysItCouldNotLoad("people", listOf("Nothing here yet")) }
    @Test fun groups() { val c = container(); draw { GroupsListScreen(c, {}, {}, {}) }; saysItCouldNotLoad("groups", listOf("No groups yet")) }
    @Test fun settings() { val c = container(); draw { SettingsScreen(c, {}, {}, {}, {}, {}, {}) }; saysItCouldNotLoad("settings") }
    @Test fun preferences() { val c = container(); draw { PreferencesScreen(c) {} }; saysItCouldNotLoad("preferences") }

    @Test fun tryAgainBringsTheScreenBack() {
        val c = container()
        draw { GoalsScreen(c) {} }
        api.online = true
        rule.onNodeWithText("Try again").performClick()
        settle()
        assertEquals(0, count("Couldn't load"))
        assertTrue("goals should be listed after retrying", count("All goals") > 0)
    }

    @Test fun oldFiguresAreMarkedWhenARefreshFails() {
        api.online = true
        val c = container()
        draw { GoalsScreen(c) {} }
        assertEquals(0, count("out of date"))
        api.online = false
        c.repo.refreshAll()
        settle()
        rule.onRoot().captureRoboImage("build/shots/fail-stale.png")
        assertTrue("saved figures stay on screen", count("All goals") > 0)
        assertTrue("and are marked as possibly old", count("Offline. These figures may be out of date.") > 0)
        api.online = true
        rule.onNodeWithText("Retry").performClick()
        settle()
        assertEquals(0, count("out of date"))
    }

    @Test fun comingBackReloadsButNotOnEveryQuickSwitch() {
        val c = container()
        val start = c.repo.tick.value
        c.repo.refreshOnReturn(now = 1_000)
        assertEquals("the first appearance only notes the time", start, c.repo.tick.value)
        c.repo.refreshOnReturn(now = 1_000 + RETURN_GAP_MS - 1)
        assertEquals("a quick switch does not reload", start, c.repo.tick.value)
        c.repo.refreshOnReturn(now = 1_000 + RETURN_GAP_MS)
        assertEquals("after a while it does", start + 1, c.repo.tick.value)
        c.repo.refreshOnReturn(now = 1_000 + RETURN_GAP_MS + 1, force = true)
        assertEquals("a returning connection always does", start + 2, c.repo.tick.value)
    }
}
