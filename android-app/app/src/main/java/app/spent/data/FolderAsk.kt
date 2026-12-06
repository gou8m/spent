package app.spent.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** The month's last Monday-to-Friday. Public holidays are not taken into account. */
fun lastWorkingDay(month: YearMonth): LocalDate {
    var day = month.atEndOfMonth()
    while (day.dayOfWeek == DayOfWeek.SATURDAY || day.dayOfWeek == DayOfWeek.SUNDAY) day = day.minusDays(1)
    return day
}

/**
 * Whether to ask for the backup folder now. Once after install; after a "no", at most once a month, on the first
 * time the app is open from the month's last working day on. Never while a folder is already allowed.
 */
fun shouldAskForFolder(today: LocalDate, allowed: Boolean, askedBefore: Boolean, remindedMonth: String?): Boolean {
    if (allowed) return false
    if (!askedBefore) return true
    val month = YearMonth.from(today)
    return !today.isBefore(lastWorkingDay(month)) && remindedMonth != month.toString()
}

/** The month to remember as reminded after an answer, so the same month does not ask twice. */
fun remindedAfterAsking(today: LocalDate, remindedMonth: String?): String? {
    val month = YearMonth.from(today)
    return if (today.isBefore(lastWorkingDay(month))) remindedMonth else month.toString()
}
