package app.myjournal2.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Jess's cycle calendar. A planning year is 52 weeks (53 when the gap to next year's start needs it):
 * four quarters of 13 weeks, each three 4-week cycles followed by a reset week. Any extra week goes
 * into Q4's reset. Quarters and cycles are 0-based here and shown 1-based.
 *
 * [yearStarts] holds chosen first-cycle dates by year; other years start on the first [weekStart]
 * day on or after 1 January.
 */
data class CycleCalendar(
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
    val yearStarts: Map<Int, LocalDate> = emptyMap(),
) {
    fun defaultStart(year: Int): LocalDate {
        val jan1 = LocalDate.of(year, 1, 1)
        return jan1.plusDays(Math.floorMod(weekStart.value - jan1.dayOfWeek.value, 7).toLong())
    }
    fun yearStart(year: Int): LocalDate = yearStarts[year] ?: defaultStart(year)
    fun yearEnd(year: Int): LocalDate = yearStart(year + 1).minusDays(1)
    fun weeksIn(year: Int): Int = (ChronoUnit.DAYS.between(yearStart(year), yearStart(year + 1)) / 7).toInt().coerceAtLeast(52)

    fun yearOf(d: LocalDate): Int {
        var y = d.year
        if (d.isBefore(yearStart(y))) y -= 1 else if (!d.isBefore(yearStart(y + 1))) y += 1
        return y
    }

    /** Where a day falls. [cycle] is null in a reset week; [week] is 0..3 within the cycle. */
    data class Spot(val year: Int, val quarter: Int, val cycle: Int?, val week: Int) {
        val quarterKey get() = quarterKey(year, quarter)
        val label get() = if (cycle == null) "Q${quarter + 1} · Reset week" else "Q${quarter + 1} · Cycle ${cycle + 1} · Week ${week + 1}"
    }

    fun spot(d: LocalDate): Spot {
        val y = yearOf(d)
        val w = (ChronoUnit.DAYS.between(yearStart(y), d) / 7).toInt()
        val q = (w / 13).coerceAtMost(3)
        val wq = w - q * 13
        return if (wq < 12) Spot(y, q, wq / 4, wq % 4) else Spot(y, q, null, wq - 12)
    }

    fun cycleStart(year: Int, q: Int, c: Int): LocalDate = yearStart(year).plusWeeks((q * 13 + c * 4).toLong())
    fun cycleEnd(year: Int, q: Int, c: Int): LocalDate = cycleStart(year, q, c).plusDays(27)
    fun weekStartOf(year: Int, q: Int, c: Int, w: Int): LocalDate = cycleStart(year, q, c).plusWeeks(w.toLong())
    fun resetStart(year: Int, q: Int): LocalDate = yearStart(year).plusWeeks((q * 13 + 12).toLong())
    fun resetEnd(year: Int, q: Int): LocalDate = if (q == 3) yearEnd(year) else resetStart(year, q).plusDays(6)
    fun quarterStart(year: Int, q: Int): LocalDate = cycleStart(year, q, 0)
    fun quarterEnd(year: Int, q: Int): LocalDate = resetEnd(year, q)

    /** The last day a goal can be finished on time, or null when it has no date. */
    fun dueDate(g: Goal): LocalDate? {
        val (y, q) = parseQuarter(g.quarter) ?: return null
        return if (g.cycle == null) quarterEnd(y, q) else cycleEnd(y, q, g.cycle)
    }

    companion object {
        /** "2027-Q1" as year and 0-based quarter, or null for a goal with no date. */
        fun parseQuarter(key: String): Pair<Int, Int>? =
            key.split("-Q").takeIf { it.size == 2 }?.let { (y, q) -> y.toInt() to q.toInt() - 1 }
        fun quarterKey(year: Int, q: Int) = "$year-Q${q + 1}"
        fun cycleKey(year: Int, q: Int, c: Int) = "$year-Q${q + 1}-C${c + 1}"
        fun resetKey(year: Int, q: Int) = "$year-Q${q + 1}-R"
        /** Step through cycles across quarters and years: (year, q, c) moved by [n] cycles. */
        fun shiftCycle(year: Int, q: Int, c: Int, n: Int): Triple<Int, Int, Int> {
            val i = year * 12 + q * 3 + c + n
            val y = Math.floorDiv(i, 12); val r = Math.floorMod(i, 12)
            return Triple(y, r / 3, r % 3)
        }
        fun shiftQuarter(year: Int, q: Int, n: Int): Pair<Int, Int> {
            val i = year * 4 + q + n
            return Math.floorDiv(i, 4) to Math.floorMod(i, 4)
        }
    }
}
