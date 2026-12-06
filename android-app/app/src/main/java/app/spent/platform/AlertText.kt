package app.spent.platform

/**
 * What a phone notification says: no amounts and no names, since it can show on the lock screen. The details are
 * read in the app. The server uses the same words for push (src/lib/push-text.ts).
 */
fun alertText(id: String, title: String, description: String): Pair<String, String> = when (id.substringBefore(':', "")) {
    "bill" -> "Bill due soon" to "Open Spent to see it."
    "confirm" -> "An amount needs confirming" to "Open Spent to enter it."
    "budget" -> "Budget alert" to "One of your budgets is nearly used up or over."
    "goal" -> "Goal almost there" to "Open Spent to see your progress."
    "loan" -> "Loan reminder" to "A repayment date is here or close."
    "birthday" -> "Happy birthday" to "Have a lovely day."
    "holiday" -> title to "From Spent."
    // The welcome note and news about the app are the same for everyone.
    else -> title to description
}
