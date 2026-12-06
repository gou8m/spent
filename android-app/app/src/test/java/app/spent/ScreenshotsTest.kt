package app.spent

import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onAllNodesWithText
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

    private fun container() = AppContainer(ApplicationProvider.getApplicationContext<Application>(), FakeApi()).also { it.prefs.notificationsAsked = true; it.prefs.folderAsked = true; it.prefs.folderReminderMonth = java.time.YearMonth.now().toString() }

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
            // The next page is already built, so its title matches too; the bottom bar's label is drawn last.
            rule.onAllNodesWithText(tab).onLast().performClick()
            shot("tab-" + tab.lowercase())
        }
    }

    private fun stack(name: String, dark: Boolean = false, content: @Composable (AppContainer) -> Unit) {
        val c = container()
        draw(dark) { content(c) }
        shot(name)
    }

    @Test fun signup() { val c = container(); draw(false) { LoginScreen(c, startMode = "signup") }; shot("signup") }
    @Test fun forgot() { val c = container(); draw(false) { LoginScreen(c, startMode = "forgot") }; shot("forgot") }
    @Test fun deleteAccount() = stack("delete") { app.spent.ui.screens.DeleteAccountSheet(it, "qa-test-agent@spentonline.in", {}, {}) }
    @Test fun sessionEnded() = stack("session-ended") { app.spent.ui.screens.SessionEndedScreen({}, {}) }
    @Test fun resetPassword() = stack("reset-password") { app.spent.ui.screens.ResetPasswordScreen(it, "tok", {}, {}) }
    private fun <T> sampleOf(name: String, ser: kotlinx.serialization.KSerializer<T>): T =
        app.spent.core.AppJson.decodeFromString(ser, javaClass.classLoader!!.getResourceAsStream("samples/$name.json")!!.bufferedReader().readText())
    private fun <T> list(name: String, ser: kotlinx.serialization.KSerializer<T>): List<T> = sampleOf(name, kotlinx.serialization.builtins.ListSerializer(ser))

    @Test fun sTxDetail() = stack("s-tx-detail") { app.spent.ui.screens.TransactionDetailSheet(it, "x", {}, {}, {}, {}) }
    @Suppress("ViewModelConstructorInComposable") // a test, drawing one screen with a real view model
    @Test fun sFilters() = stack("s-filters") { c -> app.spent.ui.screens.FilterSheet(c, app.spent.ui.screens.TransactionsViewModel(c), app.spent.ui.screens.TxFilters(), {}, {}) }
    @Test fun sAccountDetail() = stack("s-account-detail") { app.spent.ui.screens.AccountDetailSheet(it, list("accounts", app.spent.data.Account.serializer()).first { a -> a.name == "Savings Account" }, {}, {}, {}, {}) }
    @Test fun sAccountAdd() = stack("s-account-add") { app.spent.ui.screens.AccountFormSheet(it, null, {}, {}) }
    @Test fun sGoalDetail() = stack("s-goal-detail") { app.spent.ui.screens.GoalDetailSheet(it, list("goals", app.spent.data.Goal.serializer()).first(), {}, {}) }
    @Test fun sGoalAdd() = stack("s-goal-add") { app.spent.ui.screens.GoalFormSheet(it, null, {}, {}) }
    @Test fun sBudgetDetail() = stack("s-budget-detail") { app.spent.ui.screens.BudgetDetail(it, list("budgets", app.spent.data.Budget.serializer()).first(), "INR", {}, {}, {}, {}) }
    @Test fun sBudgetAdd() = stack("s-budget-add") { app.spent.ui.screens.BudgetFormSheet(it, null, {}, {}) }
    @Test fun sRecurringDetail() = stack("s-recurring-detail") { app.spent.ui.screens.RecurringDetails(it, sampleOf("recurring", app.spent.data.RecurringResponse.serializer()).rules.first(), {}, {}) }
    @Test fun sRecurringAdd() = stack("s-recurring-add") { app.spent.ui.screens.RecurringFormSheet(it, null, {}, {}) }
    @Test fun sLoanDetail() = stack("s-loan-detail") { val l = sampleOf("loans", app.spent.data.LoansResponse.serializer()); app.spent.ui.screens.LoanSheet(it, l.loans.first(), "INR", l.rates, {}, {}) }
    @Test fun sLoanAdd() = stack("s-loan-add") { app.spent.ui.screens.AddLoanSheet(it, "LENT", "INR", {}, {}) }
    @Test fun sStatement() = stack("s-statement") { app.spent.ui.screens.StatementSheet(it, {}) }
    @Test fun sPassword() = stack("s-password") { app.spent.ui.screens.PasswordSheet(it, {}) }
    @Test fun sMenu() = stack("s-menu") { app.spent.ui.MenuDrawer(true, "Alex", "avatar-1", "home", {}, {}, {}, {}) }

    @Test fun sChat() = stack("s-chat") { app.spent.ui.screens.PartyChatScreen(it, "ramesh", onBack = {}, onOpenTransaction = {}, onOpenLoans = {}, onAddForParty = { _, _ -> }, refreshKey = 0) }
    @Test fun sCategoryDetail() = stack("s-category-detail") { val cats = sampleOf("categories", app.spent.data.CategoriesResponse.serializer()).categories; app.spent.ui.screens.CategoryDetailSheet(it, cats.first { c -> c.name == "Groceries" }, cats, "INR", {}, {}, {}, {}, null) }
    @Test fun budgets() = stack("budgets") { BudgetsScreen(it) {} }
    @Test fun goals() = stack("goals") { GoalsScreen(it) {} }
    @Test fun recurring() = stack("recurring") { RecurringScreen(it) {} }
    @Test fun calendar() = stack("calendar") { CalendarScreen(it, {}, {}) }
    @Test fun reports() = stack("reports") { ReportsScreen(it, {}) }
    @Test fun categories() = stack("categories") { CategoriesScreen(it) {} }
    @Test fun preferences() = stack("preferences") { PreferencesScreen(it) {} }
    @Test fun profile() = stack("profile") { ProfileScreen(it, onBack = {}) }
    @Test fun about() = stack("about") { AboutScreen(onBack = {}) }
    @Test fun backup() = stack("backup") { BackupScreen(it) {} }
    @Test fun loans() = stack("loans") { app.spent.ui.screens.LoansScreen(it, {}) {} }
    @Test fun addSheet() = stack("add") { app.spent.ui.screens.TransactionFormSheet(it, null, "EXPENSE", {}, {}) }
    @Test fun getStarted() = stack("getstarted") { app.spent.ui.screens.GetStartedScreen(onDone = {}, signedIn = false) }
    @Test fun terms() = stack("terms") { app.spent.ui.screens.TermsScreen(onBack = {}) }
    @Test fun contactUs() = stack("contactus") { app.spent.ui.screens.ContactUsScreen(onBack = {}) }
    @Test fun splash() = stack("splash") { app.spent.ui.screens.SplashScreen {} }
    @Test fun people() = stack("people") { app.spent.ui.screens.PeopleListScreen(it, {}, {}, {}) }
    @Test fun groups() = stack("groups") { app.spent.ui.screens.GroupsListScreen(it, {}, {}, {}) }
    @Test fun notifications() = stack("notifications") { NotificationsScreen(it) {} }
}
