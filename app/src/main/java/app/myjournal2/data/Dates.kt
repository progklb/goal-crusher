package app.myjournal2.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** Dates are stored as ISO yyyy-MM-dd strings, quarters as "2026-Q4", months as "2026-12". */
object Dates {
    /** Debug builds can pretend it's another day (see MainActivity), to test sealed letters and year ends. */
    @Volatile var debugToday: LocalDate? = null
    fun today(): LocalDate = debugToday ?: LocalDate.now()
    fun key(d: LocalDate): String = d.toString()
    fun parse(k: String): LocalDate = LocalDate.parse(k)
    fun monday(d: LocalDate): LocalDate = d.minusDays((d.dayOfWeek.value - 1).toLong())
    /** The first day of [d]'s week, for a week starting on [start]. */
    fun weekStart(d: LocalDate, start: DayOfWeek): LocalDate = d.minusDays(Math.floorMod(d.dayOfWeek.value - start.value, 7).toLong())
    fun quarter(d: LocalDate): String = "${d.year}-Q${(d.monthValue - 1) / 3 + 1}"
    fun shiftQuarter(q: String, n: Int): String {
        val (y, x) = q.split("-Q").map { it.toInt() }
        val total = y * 4 + (x - 1) + n
        return "${Math.floorDiv(total, 4)}-Q${Math.floorMod(total, 4) + 1}"
    }
    fun short(d: LocalDate): String = "${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}"
    fun dayShort(d: LocalDate): String = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    fun monthName(m: Int): String = java.time.Month.of(m).getDisplayName(TextStyle.FULL, Locale.getDefault())
    fun nice(d: LocalDate): String = "${dayShort(d)} ${d.dayOfMonth} ${monthName(d.monthValue)}"
    fun daysIn(m: YearMonth): List<LocalDate> = (1..m.lengthOfMonth()).map { m.atDay(it) }
    /** Blank cells before day 1 in a Monday-first calendar. */
    fun leadingBlanks(m: YearMonth, start: DayOfWeek = DayOfWeek.MONDAY): Int = Math.floorMod(m.atDay(1).dayOfWeek.value - start.value, 7)
    fun range(a: LocalDate, b: LocalDate): String =
        if (a.month == b.month) "${a.dayOfMonth} – ${short(b)}" else "${short(a)} – ${short(b)}"
}
