package app.spent.data

import java.time.LocalDate
import java.time.YearMonth

/** How much of the money in spending accounts is really free right now. */
class SafeToSpend(val amount: Long, val inSpending: Long, val billsDue: Long, val forGoals: Long, val billCount: Int)

/**
 * Money in the accounts you spend from (not credit cards, and not savings that do not allow spending), minus bills
 * due before the month ends, minus what is set aside for goals in those accounts. Only the main currency counts.
 * Null when there is nothing to work from.
 */
fun safeToSpend(data: Dashboard, currency: String, today: LocalDate = LocalDate.now()): SafeToSpend? {
    val spendable = data.accounts.filter { !it.isArchived && it.currency == currency && it.type != "CREDIT_CARD" && !(it.type == "SAVINGS" && !it.allowExpense) }
    if (spendable.isEmpty()) return null
    val ids = spendable.map { it.id }.toSet()
    val inSpending = spendable.sumOf { it.balance ?: it.startingBalance }
    val monthEnd = YearMonth.from(today).atEndOfMonth()
    val bills = data.upcoming.filter { it.type == "EXPENSE" && it.status == "UPCOMING" && it.currency == currency && !it.date.toLocalDate().isAfter(monthEnd) }
    val goals = data.goals.filter { it.status == "ACTIVE" && it.accountId in ids }.sumOf { it.currentAmount }
    val billsDue = bills.sumOf { it.amount }
    return SafeToSpend(inSpending - billsDue - goals, inSpending, billsDue, goals, bills.size)
}
