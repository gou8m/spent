package app.spent.data

/**
 * The Notifications screen's groups, from the kind of alert (there are no times to group by). Overdue or over-limit
 * things and amounts waiting to be confirmed need the person; dates and limits coming close are next; the rest is news.
 */
fun groupAlerts(alerts: List<AppNotification>): List<Pair<String, List<AppNotification>>> {
    fun group(a: AppNotification): Int = when {
        a.color == "rose" || a.id.startsWith("confirm:") -> 0
        listOf("bill:", "loan:", "budget:").any { a.id.startsWith(it) } -> 1
        else -> 2
    }
    val titles = listOf("Needs you", "Coming up", "Good to know")
    return titles.mapIndexed { i, title -> title to alerts.filter { group(it) == i } }.filter { it.second.isNotEmpty() }
}
