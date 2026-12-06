package app.spent.data

import java.math.BigDecimal

/**
 * Whether a deleted entry can be put back exactly. Loans, repayments and goal money have linked records that
 * adding the entry again would not bring back, so those get no Undo (the website's rule).
 */
fun Transaction.canBeRestored(): Boolean =
    loan == null && loanPayments.isEmpty() && goalId == null && (type == "TRANSFER" || categoryId != null)

/** The details that add a deleted entry again, with amounts in the units the server expects. */
fun Transaction.restorePayload(): Map<String, Any?> = buildMap {
    fun major(minor: Long, code: String) = BigDecimal.valueOf(minor).movePointLeft(decimalsFor(code)).toDouble()
    put("type", type)
    put("amount", major(amount, currency))
    put("currency", currency)
    put("accountId", accountId)
    if (type == "TRANSFER") {
        put("transferToAccountId", transferToAccountId)
        val received = transferToAmount
        val into = transferToAccount
        if (received != null && received > 0 && into != null) put("transferToAmount", major(received, into.currency))
    } else {
        put("categoryId", categoryId)
    }
    put("title", title)
    put("note", note.orEmpty())
    put("date", date)
    put("status", status)
    put("tagIds", tags.map { it.tag.id })
}
