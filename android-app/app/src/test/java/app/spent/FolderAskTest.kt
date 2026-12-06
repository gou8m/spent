package app.spent

import app.spent.data.lastWorkingDay
import app.spent.data.remindedAfterAsking
import app.spent.data.shouldAskForFolder
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderAskTest {
    private fun day(m: Int, d: Int) = LocalDate.of(2026, m, d)

    @Test
    fun theLastWorkingDaySkipsTheWeekend() {
        assertEquals(day(12, 31), lastWorkingDay(YearMonth.of(2026, 12))) // Thursday
        assertEquals(day(10, 30), lastWorkingDay(YearMonth.of(2026, 10))) // the 31st is a Saturday
        assertEquals(day(5, 29), lastWorkingDay(YearMonth.of(2026, 5))) // the 31st is a Sunday
    }

    @Test
    fun asksOnceThenOnlyAtTheEndOfAMonth() {
        assertTrue(shouldAskForFolder(day(12, 4), allowed = false, askedBefore = false, remindedMonth = null))
        assertFalse(shouldAskForFolder(day(12, 5), allowed = false, askedBefore = true, remindedMonth = null))
        assertFalse(shouldAskForFolder(day(12, 30), allowed = false, askedBefore = true, remindedMonth = null))
        assertTrue(shouldAskForFolder(day(12, 31), allowed = false, askedBefore = true, remindedMonth = null))
        assertFalse(shouldAskForFolder(day(12, 31), allowed = false, askedBefore = true, remindedMonth = "2026-12"))
        // Not opened on the day itself: the weekend after still counts, once.
        assertTrue(shouldAskForFolder(day(10, 31), allowed = false, askedBefore = true, remindedMonth = "2026-09"))
        assertFalse(shouldAskForFolder(day(12, 31), allowed = true, askedBefore = true, remindedMonth = null))
    }

    @Test
    fun anAnswerOnTheLastWorkingDayCountsAsThatMonthsReminder() {
        assertEquals("2026-12", remindedAfterAsking(day(12, 31), null))
        assertNull(remindedAfterAsking(day(12, 4), null))
        assertEquals("2026-11", remindedAfterAsking(day(12, 4), "2026-11"))
    }
}
