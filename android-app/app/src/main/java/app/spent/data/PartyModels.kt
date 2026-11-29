package app.spent.data

import kotlinx.serialization.Serializable
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.floor

// Shapes of the website's People (parties) and Groups (split) data: src/lib/data/parties.ts and split.ts.
// Money is integer minor units, dates are ISO strings. Every field has a default so a missing one never breaks decoding.

@Serializable
data class PartyItem(
    val key: String = "",
    val name: String = "",
    /** PERSON, MERCHANT or BANK. */
    val kind: String = "MERCHANT",
    val pinned: Boolean = false,
    val muted: Boolean = false,
    val count: Int = 0,
    val lastDate: String = "",
    val lastAmount: Long = 0,
    val lastCurrency: String = "INR",
    val lastIncome: Boolean = false,
    val owedToYou: Long = 0,
    val youOwe: Long = 0,
    val openLoanCount: Int = 0,
    val nextDue: String? = null,
    val overdue: Boolean = false,
    val giftsGiven: Long = 0,
    val otherReceived: Long = 0,
    val monthSpend: Long = 0,
    val monthCount: Int = 0,
)

@Serializable
data class MergeSuggestion(
    val aKey: String = "",
    val aName: String = "",
    val bKey: String = "",
    val bName: String = "",
)

@Serializable
data class PartiesResponse(
    val parties: List<PartyItem> = emptyList(),
    val suggestions: List<MergeSuggestion> = emptyList(),
)

@Serializable
data class PartySplit(
    val loanId: String = "",
    val toInterest: Long = 0,
    val toPrincipal: Long = 0,
    val settled: Boolean = false,
)

@Serializable
data class PartyMessage(
    val id: String = "",
    /** LOAN_GIVEN, LOAN_TAKEN, REPAY_IN, REPAY_OUT, GIVEN or RECEIVED. */
    val kind: String = "GIVEN",
    /** OUT: money left you. IN: money came to you. */
    val direction: String = "OUT",
    val date: String = "",
    val amount: Long = 0,
    val currency: String = "INR",
    val status: String = "COMPLETED",
    val note: String? = null,
    val accountName: String = "",
    val categoryName: String? = null,
    val title: String = "",
    val loan: LoanSummary? = null,
    val splits: List<PartySplit> = emptyList(),
)

@Serializable
data class PartyMerged(val key: String = "", val name: String = "")

@Serializable
data class PartySummary(
    val owedToYou: Long = 0,
    val youOwe: Long = 0,
    val principalOutstanding: Long = 0,
    val interestOutstanding: Long = 0,
    val openLoanCount: Int = 0,
    val interestRate: Double? = null,
    val interestPeriod: String? = null,
    val nextDue: String? = null,
    val monthSpend: Long = 0,
    val monthCount: Int = 0,
    val lastMonthSpend: Long = 0,
    val avgPerPayment: Long = 0,
    val count: Int = 0,
    val since: String? = null,
)

@Serializable
data class PartyReminder(
    val loanId: String = "",
    val direction: String = "LENT",
    val dueDate: String = "",
    val remindOn: String = "",
    val overdue: Boolean = false,
    val daysLate: Int = 0,
    val outstanding: Long = 0,
    val currency: String = "INR",
)

@Serializable
data class PartyThread(
    val key: String = "",
    val name: String = "",
    val kind: String = "MERCHANT",
    val kindAsked: Boolean = false,
    val pinned: Boolean = false,
    val muted: Boolean = false,
    val mergedNames: List<PartyMerged> = emptyList(),
    val currency: String = "INR",
    val messages: List<PartyMessage> = emptyList(),
    val loans: List<LoanSummary> = emptyList(),
    val summary: PartySummary = PartySummary(),
    val reminders: List<PartyReminder> = emptyList(),
)

// ---- groups

@Serializable
data class GroupMember(
    val id: String = "",
    val name: String = "",
    val isYou: Boolean = false,
    val removed: Boolean = false,
    /** Positive: is owed. Negative: owes. Group currency, minor units. */
    val net: Long = 0,
)

@Serializable
data class GroupShare(
    val memberId: String = "",
    val name: String = "",
    val owed: Long = 0,
    val input: Double? = null,
)

@Serializable
data class GroupExpense(
    val id: String = "",
    val title: String = "",
    val date: String = "",
    val total: Long = 0,
    /** EQUAL, EXACT, PERCENT or SHARES. */
    val splitType: String = "EQUAL",
    val paidById: String = "",
    val paidByName: String = "",
    val youPaid: Boolean = false,
    val yourShare: Long = 0,
    val yourNet: Long = 0,
    val note: String? = null,
    val transactionId: String? = null,
    val shares: List<GroupShare> = emptyList(),
)

@Serializable
data class GroupSettlement(
    val id: String = "",
    val date: String = "",
    val amount: Long = 0,
    val fromMemberId: String = "",
    val fromName: String = "",
    val toMemberId: String = "",
    val toName: String = "",
    val note: String? = null,
)

@Serializable
data class GroupTransfer(
    val from: String = "",
    val to: String = "",
    val amount: Long = 0,
    val fromName: String = "",
    val toName: String = "",
)

@Serializable
data class GroupDetail(
    val id: String = "",
    val name: String = "",
    val currency: String = "INR",
    val archived: Boolean = false,
    val youId: String = "",
    val members: List<GroupMember> = emptyList(),
    val expenses: List<GroupExpense> = emptyList(),
    val settlements: List<GroupSettlement> = emptyList(),
    val transfers: List<GroupTransfer> = emptyList(),
    val youNet: Long = 0,
    val totalSpent: Long = 0,
)

@Serializable
data class GroupListItem(
    val id: String = "",
    val name: String = "",
    val currency: String = "INR",
    val archived: Boolean = false,
    val memberNames: List<String> = emptyList(),
    val youNet: Long = 0,
    val expenseCount: Int = 0,
    val lastActivity: String = "",
)

// ---- pure helpers shared with the website (src/lib/party.ts, src/lib/split.ts)

/** "  Ramesh K. " and "ramesh k" are the same party: case, accents, punctuation and extra spaces are ignored. */
fun normalizeName(raw: String): String =
    Normalizer.normalize(raw.lowercase(), Normalizer.Form.NFKD)
        .replace(Regex("\\p{Mn}"), "")
        .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

fun initialsOf(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return "?"
    val first = words[0].first().toString()
    return (if (words.size > 1) first + words[1].first() else first).uppercase()
}

private val TONES = listOf("emerald", "blue", "violet", "rose", "amber", "teal", "orange", "pink")

/** A stable colour per name, so the same person always has the same avatar. */
fun toneFor(key: String): String {
    var h = 0L
    for (ch in key) h = (h * 31 + ch.code) and 0xFFFFFFFFL
    return TONES[(h % TONES.size).toInt()]
}

/** Result of dividing a bill: each member's share, or a message for the person. */
sealed interface SplitResult {
    data class Ok(val shares: List<Pair<String, Long>>) : SplitResult
    data class Bad(val error: String) : SplitResult
}

/** One member's entry in a split. EXACT: minor units. PERCENT: a percent. SHARES: a count. Ignored for EQUAL. */
data class SplitEntry(val memberId: String, val value: Double? = null)

private fun apportion(total: Long, weights: List<Double>, order: List<Int>): List<Long> {
    val sum = weights.sum()
    val raw = weights.map { total * it / sum }
    val floors = raw.map { floor(it + 1e-9).toLong() }.toMutableList()
    var left = total - floors.sum()
    val byRemainder = raw.indices.map { it to raw[it] - floors[it] }
        .sortedWith(compareByDescending<Pair<Int, Double>> { it.second }.thenBy { order[it.first] })
    for ((i, _) in byRemainder) {
        if (left <= 0) break
        floors[i] += 1
        left -= 1
    }
    return floors
}

/** Same rules as the website: every split adds up to the total exactly; leftover minor units go to the payer first. */
fun computeShares(total: Long, type: String, entries: List<SplitEntry>, paidById: String?): SplitResult {
    if (total <= 0) return SplitResult.Bad("Enter an amount above 0")
    if (entries.isEmpty()) return SplitResult.Bad("Choose who is in this")
    if (entries.map { it.memberId }.toSet().size != entries.size) return SplitResult.Bad("A member is listed twice")
    val order = entries.mapIndexed { i, e -> if (e.memberId == paidById) -1 else i }
    if (type == "EQUAL") {
        val owed = apportion(total, entries.map { 1.0 }, order)
        return SplitResult.Ok(entries.mapIndexed { i, e -> e.memberId to owed[i] })
    }
    val values = entries.map { it.value ?: 0.0 }
    if (values.any { !it.isFinite() || it < 0 }) return SplitResult.Bad("Amounts cannot be negative")
    when (type) {
        "EXACT" -> {
            val sum = values.sum().toLong()
            if (sum != total) return SplitResult.Bad(if (sum > total) "The amounts add up to more than the total" else "The amounts add up to less than the total")
            return SplitResult.Ok(entries.mapIndexed { i, e -> e.memberId to values[i].toLong() })
        }
        "PERCENT" -> {
            if (abs(values.sum() - 100) > 0.005) return SplitResult.Bad("The percentages must add up to 100")
            val owed = apportion(total, values, order)
            return SplitResult.Ok(entries.mapIndexed { i, e -> e.memberId to owed[i] })
        }
        else -> {
            if (values.all { it == 0.0 }) return SplitResult.Bad("Give at least one member a share")
            val owed = apportion(total, values, order)
            return SplitResult.Ok(entries.mapIndexed { i, e -> e.memberId to owed[i] })
        }
    }
}
