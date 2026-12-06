package app.spent.data

/**
 * Guesses a category from what was typed as the merchant or source. It runs on the phone, so it is instant,
 * works offline and sends nothing anywhere. The person can always choose another category.
 */

private fun words(title: String): String =
    " " + title.lowercase()
        .replace(Regex("['’]"), "")
        .replace(Regex("[^a-z0-9.&]+"), " ")
        .replace(Regex("\\.(?!\\w)"), " ")
        .trim() + " "

/** Category names that fit the title, best first; empty when no word matched. */
fun suggestCategoryNames(title: String, type: String): List<String> {
    val text = words(title)
    var best: List<String> = emptyList()
    var bestScore = -1
    for (rule in CATEGORY_RULES) {
        if (rule.type != type) continue
        for (word in rule.words) {
            // Words for what was bought beat words for the kind of place: "milk parlour" is milk.
            val score = (if (word in WEAK_WORDS) 0 else 1000) + word.length
            if (score > bestScore && text.contains(" $word ")) {
                best = rule.names
                bestScore = score
            }
        }
    }
    return best
}

private val BANK_WORDS = setOf(
    "iob", "sbi", "hdfc", "icici", "pnb", "kotak", "canara", "idfc", "indusind", "bandhan", "rbl", "uco", "kvb", "hsbc",
    "citibank", "citi", "dbs", "ujjivan", "equitas", "baroda", "bank", "banks", "nbfc", "fincorp", "finserv",
)
private val BANK_WITH_BANK_WORD = setOf(
    "axis", "federal", "yes", "union", "central", "indian", "bob", "boi", "city", "karur", "south", "tmb", "sib", "dcb", "csb", "au", "standard", "chartered",
)

/** A UPI id, a phone number, an account number, or words that say money was sent to someone. */
private val PAYMENT_ADDRESS = listOf(
    Regex("[a-z0-9._-]{2,}@[a-z]{2,}"),
    Regex("(?<![0-9])(\\+?91[ -]?)?[6-9][0-9]{4}[ -]?[0-9]{5}(?![0-9])"),
    Regex("\\b(a/c|acc|acct|account)\\b"),
    Regex("\\bx{2,}[0-9]{3,}\\b"),
    Regex("\\b(neft|imps|rtgs|ifsc|upi)\\b"),
    Regex("^(sent|send|transfer|transferred|paid) to\\b"),
)

/** Does this name read like a bank, an account, a UPI id or a person? Those are filed as a transfer. */
fun looksLikeTransfer(title: String): Boolean {
    val raw = title.trim().lowercase()
    if (raw.isEmpty()) return false
    if (PAYMENT_ADDRESS.any { it.containsMatchIn(raw) }) return true
    val parts = normalizeName(title).split(" ").filter { it.isNotEmpty() }
    if (parts.any { it in BANK_WORDS }) return true
    if (("bank" in parts || "banking" in parts) && parts.any { it in BANK_WITH_BANK_WORD }) return true
    // A person: a short name, all letters, with a family word or a common first name in it.
    return parts.size in 1..3 && parts.all { p -> p.all { it.isLetter() } } && parts.any { it in HONORIFICS || it in PERSON_NAMES }
}

private const val TRANSFER_NAME = "Transfer"

private fun List<Category>.named(name: String): Category? = firstOrNull { !it.isArchived && it.name.equals(name, ignoreCase = true) }

/**
 * The category to preselect, from the person's own categories, or null to leave it to them.
 * What the thing is ("milk", "gym", "credit card bill") is checked before who it might be.
 */
fun guessCategoryId(title: String, type: String, categories: List<Category>): String? {
    if (title.trim().length < 2) return null
    val names = suggestCategoryNames(title, type)
    names.firstNotNullOfOrNull { categories.named(it) }?.let { return it.id }
    if (names.isEmpty() && type == "EXPENSE" && looksLikeTransfer(title)) return categories.named(TRANSFER_NAME)?.id
    return null
}

/** The person's own account that the title names ("HDFC" for "HDFC Savings"), if any. */
fun ownAccountNamed(title: String, accounts: List<Account>): Account? {
    val typed = normalizeName(title)
    if (typed.length < 3) return null
    val generic = setOf("bank", "account", "savings", "saving", "current", "salary", "cash", "card", "credit", "debit", "wallet", "my", "main")
    return accounts.firstOrNull { account ->
        val name = normalizeName(account.name)
        if (typed == name && name != "cash") return@firstOrNull true
        val distinctive = name.split(" ").filter { it.length >= 3 && it !in generic }
        val typedWords = typed.split(" ")
        distinctive.isNotEmpty() && typedWords.any { it in distinctive } && typedWords.all { it in distinctive || it in generic }
    }
}
