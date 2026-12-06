package app.spent

import app.spent.data.Account
import app.spent.data.Dashboard
import app.spent.data.Goal
import app.spent.data.Transaction
import app.spent.data.safeToSpend
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SafeToSpendTest {
    private val today = LocalDate.of(2026, 12, 10)
    private fun account(id: String, type: String, balance: Long, allow: Boolean = true) = Account(id = id, name = id, type = type, balance = balance, allowExpense = allow)
    private fun bill(amount: Long, date: String, type: String = "EXPENSE") = Transaction(id = date + amount, accountId = "bank", type = type, amount = amount, title = "bill", date = date, status = "UPCOMING")

    @Test
    fun freeMoneyIsWhatIsLeftAfterBillsAndGoals() {
        val data = Dashboard(
            accounts = listOf(account("bank", "BANK", 100_000), account("card", "CREDIT_CARD", -20_000), account("fund", "SAVINGS", 50_000, allow = false)),
            upcoming = listOf(bill(10_000, "2026-12-20T00:00:00.000Z"), bill(5_000, "2027-01-05T00:00:00.000Z"), bill(7_000, "2026-12-25T00:00:00.000Z", type = "INCOME")),
            goals = listOf(Goal(id = "g", name = "Phone", targetAmount = 90_000, currentAmount = 30_000, accountId = "bank"), Goal(id = "h", name = "Fund", targetAmount = 1, currentAmount = 50_000, accountId = "fund")),
        )
        val r = safeToSpend(data, "INR", today)!!
        assertEquals(100_000, r.inSpending)
        assertEquals(10_000, r.billsDue)
        assertEquals(30_000, r.forGoals)
        assertEquals(60_000, r.amount)
    }

    @Test
    fun nothingToWorkFromGivesNull() {
        assertNull(safeToSpend(Dashboard(accounts = listOf(account("card", "CREDIT_CARD", -1))), "INR", today))
        assertNull(safeToSpend(Dashboard(), "INR", today))
    }

    @Test
    fun canBeNegative() {
        val data = Dashboard(accounts = listOf(account("bank", "BANK", 1_000)), upcoming = listOf(bill(4_000, "2026-12-12T00:00:00.000Z")))
        assertEquals(-3_000, safeToSpend(data, "INR", today)!!.amount)
    }
}
