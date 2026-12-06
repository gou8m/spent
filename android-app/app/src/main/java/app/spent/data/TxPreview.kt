package app.spent.data

/** The row last tapped in a list, so its details can be drawn at once while the full record loads. */
object TxPreview {
    private var last: Pair<Transaction, Long?>? = null

    fun remember(transaction: Transaction, balanceAfter: Long?) {
        last = transaction to balanceAfter
    }

    fun of(id: String): Pair<Transaction, Long?>? = last?.takeIf { it.first.id == id }
}
