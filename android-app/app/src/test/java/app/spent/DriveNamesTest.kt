package app.spent

import app.spent.platform.DriveFile
import app.spent.platform.DriveKind
import app.spent.platform.DriveNames
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveNamesTest {
    private val old = LocalDate.of(2026, 1, 1)

    @Test fun dailyOnAnOrdinaryDay() {
        // Closed Tuesday 8 Dec 2026: a daily copy only (the last Sunday and month end are earlier but after "since" are named).
        val names = DriveNames.wanted("daily", LocalDate.of(2026, 12, 8), old).map { it.second }
        assertEquals(listOf("spent-daily-2026-12-08.json", "spent-weekly-2026-W49.json", "spent-monthly-2026-11.json"), names)
    }

    @Test fun weeklyAndMonthlyNameTheClosedPeriod() {
        assertEquals("spent-weekly-2026-W49.json", DriveNames.weekly(LocalDate.of(2026, 12, 6)))
        assertEquals("spent-monthly-2026-12.json", DriveNames.monthly(LocalDate.of(2026, 12, 31)))
    }

    @Test fun monthEndAndLeapDay() {
        assertEquals(LocalDate.of(2028, 2, 29), DriveNames.lastMonthEnd(LocalDate.of(2028, 3, 5)))
        assertEquals(LocalDate.of(2026, 12, 31), DriveNames.lastMonthEnd(LocalDate.of(2026, 12, 31)))
    }

    @Test fun frequencyDecidesWhichKinds() {
        val day = LocalDate.of(2026, 12, 8)
        assertEquals(listOf(DriveKind.WEEKLY, DriveKind.MONTHLY), DriveNames.wanted("weekly", day, old).map { it.first })
        assertEquals(listOf(DriveKind.MONTHLY), DriveNames.wanted("monthly", day, old).map { it.first })
        assertTrue(DriveNames.wanted("off", day, old).isEmpty())
    }

    @Test fun nothingIsNamedForDaysBeforeBackupBegan() {
        val since = LocalDate.of(2026, 12, 7)
        assertEquals(listOf(DriveKind.DAILY), DriveNames.wanted("daily", LocalDate.of(2026, 12, 8), since).map { it.first })
    }

    @Test fun onlyTheNewestOfEachKindAreKept() {
        val files = (1..10).map { DriveFile("d$it", "spent-daily-2026-12-%02d.json".format(it), 1) } +
            (1..9).map { DriveFile("w$it", "spent-weekly-2026-W%02d.json".format(it), 1) } +
            DriveFile("x", "holiday-photo.jpg", 1)
        val gone = DriveNames.surplus(files).map { it.id }.toSet()
        assertEquals(setOf("d1", "d2", "d3", "w1"), gone)
    }

    @Test fun restoreListTitles() {
        assertEquals("Daily · 5 Dec 2026", DriveFile("a", "spent-daily-2026-12-05.json", 1).title())
        assertEquals("Monthly · November 2026", DriveFile("a", "spent-monthly-2026-11.json", 1).title())
        assertEquals("Weekly · week 49, 2026", DriveFile("a", "spent-weekly-2026-W49.json", 1).title())
    }
}
