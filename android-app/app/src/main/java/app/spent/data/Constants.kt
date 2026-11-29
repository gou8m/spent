package app.spent.data

/** Choices the website offers, kept identical so both apps accept the same values. */

data class AccountTypeOption(val value: String, val label: String, val icon: String)

val ACCOUNT_TYPES = listOf(
    AccountTypeOption("BANK", "Bank account", "landmark"),
    AccountTypeOption("CASH", "Cash", "banknote"),
    AccountTypeOption("CREDIT_CARD", "Credit card", "credit-card"),
    AccountTypeOption("WALLET", "Wallet", "wallet"),
    AccountTypeOption("UPI", "UPI", "smartphone"),
    AccountTypeOption("SAVINGS", "Emergency Fund", "gem"),
    AccountTypeOption("INVESTMENT", "Investment", "trending-up"),
    AccountTypeOption("OTHER", "Other", "circle-dollar-sign"),
)

val ACCOUNT_TYPE_ICONS: Map<String, List<String>> = mapOf(
    "BANK" to listOf("landmark", "building", "banknote", "wallet", "credit-card", "receipt", "calculator", "coins"),
    "CASH" to listOf("wallet", "banknote", "coins", "hand-coins", "receipt", "tag", "circle-dollar-sign", "gem"),
    "CREDIT_CARD" to listOf("credit-card", "wallet", "receipt", "tag", "coins", "banknote", "calculator", "circle-dollar-sign"),
    "WALLET" to listOf("wallet", "smartphone", "circle-dollar-sign", "tag", "banknote", "coins", "receipt", "gem"),
    "UPI" to listOf("smartphone", "wallet", "phone", "wifi", "circle-dollar-sign", "banknote", "tag", "coins"),
    "SAVINGS" to listOf("gem", "shield", "umbrella", "coins", "target", "banknote", "wallet", "star"),
    "INVESTMENT" to listOf("trending-up", "gem", "target", "briefcase", "building", "coins", "calculator", "star"),
    "OTHER" to listOf("circle-dollar-sign", "circle", "tag", "star", "wallet", "banknote", "coins", "receipt"),
)

val SWATCH_IDS = listOf("rose", "orange", "amber", "lime", "emerald", "teal", "cyan", "blue", "indigo", "violet", "pink", "slate")

val CURRENCY_CODES = listOf("INR", "USD", "EUR", "GBP", "JPY", "CAD", "AUD", "CHF", "CNY", "SGD", "AED", "BRL", "MXN", "ZAR", "KRW")

val GOAL_ICONS = listOf("target", "plane", "house", "car", "graduation-cap", "gift", "heart", "gem", "briefcase", "baby", "tree-palm", "laptop")
val BUDGET_ICONS = listOf("piggy-bank", "shopping-cart", "utensils", "car", "house", "heart", "gift", "plane", "briefcase", "gamepad-2", "coffee", "tag")

val PERIODS = listOf("WEEKLY" to "Weekly", "MONTHLY" to "Monthly", "YEARLY" to "Yearly", "CUSTOM" to "Custom")
val FREQUENCIES = listOf("DAILY" to "Daily", "WEEKLY" to "Weekly", "MONTHLY" to "Monthly", "YEARLY" to "Yearly")
val DAY_RULES = listOf("DAY" to "Same day each month", "MONTH_END" to "Last day of the month", "LAST_WORKING_DAY" to "Last working day")

val BANK_SUBTYPES = listOf(
    "SAVINGS" to "Savings",
    "CURRENT" to "Current",
).map { SelectOption(it.first, it.second) }

data class SelectOption(val value: String, val label: String)
