package app.spent.platform

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters

/** The three kinds of copy kept in the person's Drive, how they are named, and how many of each are kept. */
enum class DriveKind(val prefix: String, val keep: Int, val label: String) {
    DAILY("spent-daily-", 7, "Daily"),
    WEEKLY("spent-weekly-", 8, "Weekly"),
    MONTHLY("spent-monthly-", 12, "Monthly"),
}

/** A file in the Spent folder in Drive. */
data class DriveFile(val id: String, val name: String, val size: Long) {
    val kind: DriveKind? get() = DriveKind.entries.firstOrNull { name.startsWith(it.prefix) && name.endsWith(".json") }

    /** "Daily · 5 Dec 2026" for the restore list. */
    fun title(): String {
        val k = kind ?: return name
        val stamp = name.removePrefix(k.prefix).removeSuffix(".json")
        val text = when (k) {
            DriveKind.DAILY -> runCatching { LocalDate.parse(stamp) }.getOrNull()?.let { "${it.dayOfMonth} ${month(it)} ${it.year}" }
            DriveKind.WEEKLY -> stamp.substringAfter("-W", "").takeIf { it.isNotEmpty() }?.let { "week ${it.trimStart('0')}, ${stamp.substringBefore("-W")}" }
            DriveKind.MONTHLY -> runCatching { LocalDate.parse("$stamp-01") }.getOrNull()?.let { "${month(it, full = true)} ${it.year}" }
        }
        return "${k.label} · ${text ?: stamp}"
    }

    private fun month(d: LocalDate, full: Boolean = false) = d.month.getDisplayName(if (full) java.time.format.TextStyle.FULL else java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH)
}

object DriveNames {
    fun daily(day: LocalDate) = "spent-daily-$day.json"

    /** ISO week, named for the Sunday that closes it. */
    fun weekly(sunday: LocalDate) = "spent-weekly-%d-W%02d.json".format(sunday.get(IsoFields.WEEK_BASED_YEAR), sunday.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))

    fun monthly(lastDay: LocalDate) = "spent-monthly-%d-%02d.json".format(lastDay.year, lastDay.monthValue)

    /** The latest Sunday on or before [day]. */
    fun lastSunday(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))

    /** The latest month end on or before [day]. */
    fun lastMonthEnd(day: LocalDate): LocalDate = if (day == day.with(TemporalAdjusters.lastDayOfMonth())) day else day.minusMonths(1).with(TemporalAdjusters.lastDayOfMonth())

    /**
     * The copies to write when the day [closed] has just ended, for the chosen frequency ("daily", "weekly" or "monthly").
     * Daily keeps all three kinds, weekly keeps weekly and monthly, monthly keeps monthly only. Weekly and monthly
     * copies are only named for a day on or after [since], so turning backup on does not invent old dates.
     */
    fun wanted(frequency: String, closed: LocalDate, since: LocalDate): List<Pair<DriveKind, String>> = buildList {
        if (frequency == "daily") add(DriveKind.DAILY to daily(closed))
        if (frequency == "daily" || frequency == "weekly") lastSunday(closed).takeIf { !it.isBefore(since) }?.let { add(DriveKind.WEEKLY to weekly(it)) }
        lastMonthEnd(closed).takeIf { !it.isBefore(since) && frequency != "off" }?.let { add(DriveKind.MONTHLY to monthly(it)) }
    }

    /** Files beyond the number to keep for each kind, oldest first by name. Only files Spent named are ever returned. */
    fun surplus(files: List<DriveFile>): List<DriveFile> = DriveKind.entries.flatMap { kind ->
        files.filter { it.kind == kind }.sortedByDescending { it.name }.drop(kind.keep)
    }
}
