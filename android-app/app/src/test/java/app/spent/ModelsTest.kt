package app.spent

import app.spent.core.AppJson
import app.spent.data.Bootstrap
import app.spent.data.CalendarMonth
import app.spent.data.CategoriesResponse
import app.spent.data.Dashboard
import app.spent.data.LoansResponse
import app.spent.data.RecurringResponse
import app.spent.data.Reports
import app.spent.data.Transaction
import app.spent.data.TransactionPage
import app.spent.data.Account
import app.spent.data.Budget
import app.spent.data.Goal
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Reads real answers from the server (saved under test resources) with the app's own models, so a change on
 * the server that the app cannot read shows up here, not on a phone.
 */
class ModelsTest {
    private fun sample(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("samples/$name.json")) { "missing sample $name" }.bufferedReader().readText()

    private fun <T> read(name: String, serializer: KSerializer<T>): T = AppJson.decodeFromString(serializer, sample(name))

    @Test
    fun bootstrap() {
        val b = read("bootstrap", Bootstrap.serializer())
        assertTrue(b.user.email.isNotEmpty())
        assertTrue(b.accounts.isNotEmpty())
        assertTrue(b.expenseCategories.isNotEmpty())
    }

    @Test
    fun dashboard() {
        val d = read("dashboard", Dashboard.serializer())
        assertTrue(d.accounts.isNotEmpty())
    }

    @Test
    fun accountsBudgetsGoals() {
        assertTrue(read("accounts", ListSerializer(Account.serializer())).isNotEmpty())
        read("budgets", ListSerializer(Budget.serializer()))
        read("goals", ListSerializer(Goal.serializer()))
    }

    @Test
    fun categoriesRecurringLoans() {
        assertTrue(read("categories", CategoriesResponse.serializer()).categories.isNotEmpty())
        read("recurring", RecurringResponse.serializer())
        read("loans", LoansResponse.serializer())
    }

    @Test
    fun transactions() {
        val page = read("transactions", TransactionPage.serializer())
        assertTrue(page.transactions.isNotEmpty())
        read("transaction", Transaction.serializer())
    }

    @Test
    fun reportsAndCalendar() {
        read("reports", Reports.serializer())
        read("calendarMonth", CalendarMonth.serializer())
    }
}
