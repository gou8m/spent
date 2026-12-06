package app.spent

import app.spent.data.Tag
import app.spent.data.TagLink
import app.spent.data.Transaction
import app.spent.data.canBeRestored
import app.spent.data.restorePayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RestoreTest {
    private val expense = Transaction(
        id = "t", accountId = "a", categoryId = "c", type = "EXPENSE", amount = 180050, currency = "INR", title = "Gym",
        date = "2026-12-01T00:00:00.000Z", tags = listOf(TagLink(Tag("g", "health"))),
    )

    @Test
    fun aDeletedEntryComesBackWithTheSameAmountAndTags() {
        assertTrue(expense.canBeRestored())
        val payload = expense.restorePayload()
        assertEquals(1800.5, payload["amount"])
        assertEquals("c", payload["categoryId"])
        assertEquals(listOf("g"), payload["tagIds"])
        assertEquals("2026-12-01T00:00:00.000Z", payload["date"])
    }

    @Test
    fun goalMoneyAndUncategorisedEntriesAreNotOffered() {
        assertFalse(expense.copy(goalId = "x").canBeRestored())
        assertFalse(expense.copy(categoryId = null).canBeRestored())
        assertTrue(expense.copy(type = "TRANSFER", categoryId = null, transferToAccountId = "b").canBeRestored())
    }
}
