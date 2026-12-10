package app.spent.data

import kotlinx.serialization.Serializable

// Shapes of the server's JSON (the website's own data). Money is always integer minor units
// (paise, cents); dates arrive as ISO-8601 strings. Defaults keep the app tolerant of fields the
// server may add or omit.

@Serializable
data class User(
    val id: String,
    val email: String,
    val name: String,
    val avatar: String = "avatar-1",
    val currency: String = "INR",
    val currencyChangeCount: Int = 0,
    val locale: String = "en-US",
    val themePreference: String = "system",
    val notifyBills: Boolean = true,
    val notifyBudgets: Boolean = true,
    val notifyGoals: Boolean = true,
    val notifyHolidays: Boolean = true,
    val notifyLoans: Boolean = true,
    val dateOfBirth: String? = null,
    val dobChangeCount: Int = 0,
    val phone: String? = null,
    val emailVerified: String? = null,
    val pendingEmail: String? = null,
    val lastBackupAt: String? = null,
    val createdAt: String? = null,
    /** The website's "active user" tick, shown beside the name on Settings. */
    val verified: Boolean = false,
)

@Serializable
data class Account(
    val id: String,
    val name: String,
    val type: String,
    val bankSubtype: String? = null,
    val currency: String = "INR",
    val startingBalance: Long = 0,
    val creditLimit: Long? = null,
    /** Bank accounts and cards: the last four digits of the number, if the person gave them. */
    val last4: String? = null,
    val allowExpense: Boolean = true,
    val isEmergencyFund: Boolean = false,
    val icon: String = "wallet",
    val color: String = "slate",
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    /** Present on list responses: what the account holds right now. */
    val balance: Long? = null,
)

@Serializable
data class Category(
    val id: String,
    val name: String,
    val type: String,
    val icon: String = "circle",
    val color: String = "slate",
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val parentId: String? = null,
    val usageCount: Int = 0,
)

@Serializable
data class Tag(val id: String, val name: String, val color: String = "slate")

@Serializable
data class TagLink(val tag: Tag)

@Serializable
data class LoanRef(
    val id: String,
    val direction: String = "LENT",
    val title: String? = null,
    val transaction: LoanOriginTx? = null,
)

@Serializable
data class LoanOriginTx(val title: String = "")

@Serializable
data class LoanPaymentRow(val loanId: String, val amount: Long = 0, val loan: LoanRef? = null)

@Serializable
data class LoanPaymentAmount(val amount: Long = 0)

@Serializable
data class TxLoan(
    val id: String,
    val direction: String,
    val counterpartyType: String? = null,
    val dueDate: String? = null,
    val interestRate: Double? = null,
    val interestPeriod: String? = null,
    val payments: List<LoanPaymentAmount> = emptyList(),
)

@Serializable
data class SplitGroupRef(val id: String, val name: String = "")

@Serializable
data class SplitExpenseRef(val deletedAt: String? = null, val group: SplitGroupRef? = null)

@Serializable
data class Transaction(
    val id: String,
    val accountId: String,
    val transferToAccountId: String? = null,
    val categoryId: String? = null,
    val type: String,
    val amount: Long,
    val transferToAmount: Long? = null,
    val currency: String = "INR",
    val title: String = "",
    val note: String? = null,
    val date: String,
    val status: String = "COMPLETED",
    val goalId: String? = null,
    val recurringTransactionId: String? = null,
    val account: Account? = null,
    val transferToAccount: Account? = null,
    val category: Category? = null,
    val extraOut: Long = 0,
    val tags: List<TagLink> = emptyList(),
    val loan: TxLoan? = null,
    val loanPayments: List<LoanPaymentRow> = emptyList(),
    /** Set when this payment is part of a shared (split) expense in a group. */
    val splitExpense: SplitExpenseRef? = null,
    /** Only on the single-transaction query: loans this payment paid (for editing). */
    val paidLoans: List<LoanSummary> = emptyList(),
)

@Serializable
data class TransactionPage(
    val transactions: List<Transaction> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 40,
    val hasMore: Boolean = false,
)

@Serializable
data class BudgetCategoryRow(val categoryId: String, val limit: Long? = null, val category: Category? = null)

@Serializable
data class Budget(
    val id: String,
    val name: String,
    val amount: Long,
    val period: String = "MONTHLY",
    val startDate: String = "",
    val endDate: String? = null,
    val rollover: Boolean = false,
    val color: String = "violet",
    val icon: String = "piggy-bank",
    val isArchived: Boolean = false,
    val categories: List<BudgetCategoryRow> = emptyList(),
    val periodStart: String = "",
    val periodEnd: String = "",
    val spent: Long = 0,
    val remaining: Long = 0,
    val percentUsed: Double = 0.0,
    val rawPercentUsed: Double = 0.0,
    val hasExcludedCurrency: Boolean = false,
)

@Serializable
data class Goal(
    val id: String,
    val name: String,
    val targetAmount: Long,
    val currentAmount: Long = 0,
    val targetDate: String? = null,
    val accountId: String? = null,
    val icon: String = "target",
    val color: String = "indigo",
    val status: String = "ACTIVE",
    val account: Account? = null,
    val currency: String = "INR",
    val percent: Double = 0.0,
    val remaining: Long = 0,
)

@Serializable
data class GoalReserveItem(val id: String, val name: String, val currentAmount: Long = 0, val targetAmount: Long = 0, val status: String = "ACTIVE")

@Serializable
data class GoalReserve(val reserved: Long = 0, val goals: List<GoalReserveItem> = emptyList())

@Serializable
data class Recurring(
    val id: String,
    val accountId: String,
    val categoryId: String? = null,
    val title: String,
    val amount: Long,
    val currency: String = "INR",
    val type: String,
    val frequency: String,
    val interval: Int = 1,
    val startDate: String,
    val endDate: String? = null,
    val nextOccurrence: String,
    val isSubscription: Boolean = false,
    val isActive: Boolean = true,
    val dayRule: String = "DAY",
    val amountVaries: Boolean = false,
    val bonusAmount: Long? = null,
    val bonusEveryMonths: Int? = null,
    val account: Account? = null,
    val category: Category? = null,
)

@Serializable
data class DueConfirmation(
    val id: String,
    val title: String = "",
    val type: String = "EXPENSE",
    val amount: Long = 0,
    val currency: String = "INR",
    val date: String = "",
    val accountName: String = "",
)

@Serializable
data class RecurringResponse(val rules: List<Recurring> = emptyList(), val due: List<DueConfirmation> = emptyList())

@Serializable
data class LoanTerms(
    val principal: Long = 0,
    val startDate: String = "",
    val interestRate: Double? = null,
    val interestPeriod: String? = null,
    val interestStoppedAt: String? = null,
    val closedKind: String? = null,
    val closedAt: String? = null,
)

@Serializable
data class LoanPaymentInput(val date: String = "", val amount: Long = 0, val transactionId: String? = null)

@Serializable
data class LoanEventRow(
    val kind: String,
    val date: String = "",
    val amount: Long = 0,
    val toInterest: Long = 0,
    val toPrincipal: Long = 0,
    val transactionId: String? = null,
)

@Serializable
data class LoanState(
    val hasInterest: Boolean = false,
    val interestAccrued: Long = 0,
    val interestPaid: Long = 0,
    val interestOutstanding: Long = 0,
    val principalPaid: Long = 0,
    val principalOutstanding: Long = 0,
    val paidTotal: Long = 0,
    val outstanding: Long = 0,
    val closedAmount: Long = 0,
    val overpaid: Long = 0,
    val status: String = "OPEN",
    val interestPerDay: Long = 0,
    val events: List<LoanEventRow> = emptyList(),
)

@Serializable
data class LoanPaymentDetail(
    val key: String = "",
    val paymentId: String = "",
    val transactionId: String? = null,
    val manual: Boolean = false,
    val title: String = "",
    val note: String? = null,
    val date: String = "",
    val amount: Long = 0,
    val accountId: String? = null,
    val status: String = "COMPLETED",
)

@Serializable
data class RolledFrom(val id: String, val title: String = "")

@Serializable
data class LoanSummary(
    val id: String,
    val direction: String,
    val counterpartyType: String? = null,
    val title: String = "",
    val currency: String = "INR",
    val originalAmount: Long = 0,
    val startDate: String = "",
    val dueDate: String? = null,
    val standalone: Boolean = false,
    val originTransactionId: String? = null,
    val originAccountId: String? = null,
    val interestRate: Double? = null,
    val interestPeriod: String? = null,
    val interestStoppedAt: String? = null,
    val closedKind: String? = null,
    val closedAt: String? = null,
    val rolledFrom: RolledFrom? = null,
    val rolledIntoId: String? = null,
    val state: LoanState = LoanState(),
    val terms: LoanTerms = LoanTerms(),
    val payments: List<LoanPaymentInput> = emptyList(),
    val paymentDetails: List<LoanPaymentDetail> = emptyList(),
)

@Serializable
data class LoansResponse(val loans: List<LoanSummary> = emptyList(), val rates: Map<String, Double> = emptyMap())

@Serializable
data class AppNotification(
    val id: String,
    val title: String,
    val description: String = "",
    val href: String = "",
    val icon: String = "bell",
    val color: String = "slate",
    val read: Boolean = false,
)

@Serializable
data class Bootstrap(
    val user: User,
    val accounts: List<Account> = emptyList(),
    val expenseCategories: List<Category> = emptyList(),
    val incomeCategories: List<Category> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val openLentLoans: List<LoanSummary> = emptyList(),
    val openBorrowedLoans: List<LoanSummary> = emptyList(),
    val goalReserves: Map<String, GoalReserve> = emptyMap(),
    val notifications: List<AppNotification> = emptyList(),
)

@Serializable
data class TrendMonth(val month: String, val income: Long = 0, val expense: Long = 0, val savings: Long = 0)

@Serializable
data class OtherBalance(val currency: String = "", val total: Long = 0)

/** The year-end card on Home: whether to show it, and whether this person has a Wrapped. */
@Serializable
data class WrappedCard(val show: Boolean = false, val ready: Boolean = false, val year: Int = 2026)

@Serializable
data class Checklist(
    val createdAccount: Boolean = true,
    val addedAccount: Boolean = true,
    val addedTransaction: Boolean = true,
    val setBudget: Boolean = true,
)

@Serializable
data class Dashboard(
    val totalBalance: Long = 0,
    val netWorth: Long = 0,
    val income: Long = 0,
    val expense: Long = 0,
    val savings: Long = 0,
    val trend: List<TrendMonth> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val recentTransactions: List<Transaction> = emptyList(),
    val upcoming: List<Transaction> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val checklist: Checklist = Checklist(),
)

@Serializable
data class CategoriesResponse(
    val categories: List<Category> = emptyList(),
    val monthTotals: Map<String, Long> = emptyMap(),
    val usage: Map<String, Int> = emptyMap(),
)

@Serializable
data class BreakdownRow(
    val categoryId: String? = null,
    val name: String = "",
    val icon: String = "circle",
    val color: String = "slate",
    val amount: Long = 0,
    val percent: Double = 0.0,
)

@Serializable
data class Breakdown(val breakdown: List<BreakdownRow> = emptyList(), val total: Long = 0)

@Serializable
data class DateRangeDto(val start: String = "", val end: String = "")

@Serializable
data class NetWorthPoint(val month: String, val netWorth: Long = 0)

@Serializable
data class SpendingPoint(val date: String, val amount: Long = 0)

@Serializable
data class AccountAnalysis(
    val id: String,
    val name: String,
    val type: String = "BANK",
    val currency: String = "INR",
    val icon: String = "wallet",
    val color: String = "slate",
    val balance: Long = 0,
    val incomeInRange: Long = 0,
    val expenseInRange: Long = 0,
    val netInRange: Long = 0,
)

@Serializable
data class Reports(
    val preset: String = "thisMonth",
    val range: DateRangeDto = DateRangeDto(),
    val expense: Breakdown = Breakdown(),
    val income: Breakdown = Breakdown(),
    val monthlyTrend: List<TrendMonth> = emptyList(),
    val netWorth: List<NetWorthPoint> = emptyList(),
    val spending: List<SpendingPoint> = emptyList(),
    val accountsAnalysis: List<AccountAnalysis> = emptyList(),
)

@Serializable
data class CalendarItem(
    val id: String,
    val kind: String,
    val date: String,
    val title: String,
    val amount: Long? = null,
    val currency: String? = null,
    val direction: String? = null,
    val overdue: Boolean = false,
    val holidayKind: String? = null,
    val approx: Boolean = false,
    val projected: Boolean = false,
)

@Serializable
data class CalendarMonth(
    val month: String = "",
    val currency: String = "INR",
    val transactions: List<Transaction> = emptyList(),
    val items: List<CalendarItem> = emptyList(),
)

@Serializable
data class ActionResult(val error: String? = null, val id: String? = null, val archived: Boolean = false)

@Serializable
data class BudgetTxCategory(val icon: String = "circle", val color: String = "slate")

@Serializable
data class BudgetTx(val id: String, val title: String = "", val date: String = "", val amount: Long = 0, val category: BudgetTxCategory? = null)
