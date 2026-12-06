package app.spent

import app.spent.data.AppNotification
import app.spent.data.groupAlerts
import org.junit.Assert.assertEquals
import org.junit.Test

class AlertGroupsTest {
    private fun alert(id: String, color: String = "amber") = AppNotification(id = id, title = id, color = color)

    @Test
    fun overdueAndUnconfirmedComeFirstAndEmptyGroupsAreLeftOut() {
        val groups = groupAlerts(
            listOf(alert("welcome", "violet"), alert("bill:1"), alert("loan:late", "rose"), alert("loan:soon"), alert("confirm:2"), alert("budget:over", "rose"), alert("goal:3", "emerald")),
        )
        assertEquals(listOf("Needs you", "Coming up", "Good to know"), groups.map { it.first })
        assertEquals(listOf("loan:late", "confirm:2", "budget:over"), groups[0].second.map { it.id })
        assertEquals(listOf("bill:1", "loan:soon"), groups[1].second.map { it.id })
        assertEquals(listOf("welcome", "goal:3"), groups[2].second.map { it.id })
        assertEquals(listOf("Good to know"), groupAlerts(listOf(alert("holiday:x", "pink"))).map { it.first })
    }
}
