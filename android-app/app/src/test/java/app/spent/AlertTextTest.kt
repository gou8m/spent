package app.spent

import app.spent.platform.alertText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AlertTextTest {
    @Test
    fun notificationsCarryNoAmountsOrNames() {
        listOf("bill", "confirm", "budget", "goal", "loan").forEach {
            val (title, text) = alertText("$it:abc", "Repay Ravi", "Due Dec 5 · ₹12,000")
            assertFalse(it, Regex("Ravi|₹|[0-9]").containsMatchIn("$title $text"))
        }
        assertEquals("Diwali is today", alertText("holiday:diwali", "Diwali is today", "Sunday").first)
        assertEquals("Welcome to Spent" to "Hi", alertText("welcome", "Welcome to Spent", "Hi"))
    }
}
