package app.myjournal2.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.YearMonth

object Every {
    const val WEEK = "week"
    const val MONTH = "month"
    const val YEAR = "year"
}

/**
 * A repeating task. It isn't copied into the daily log ahead of time: each due day shows it as an
 * ordinary open task (see [JournalData.logsOn][app.myjournal2.JournalData.logsOn]), and a log row is
 * only stored once it's ticked, moved or skipped.
 *
 * [weekdays]: ISO days 1 (Mon) to 7 (Sun), for weekly. [day]: day of the month, for monthly and yearly;
 * short months use their last day. [nth]: monthly on a weekday instead, 1 to 4 for first to fourth and
 * [LAST] for last, with that weekday in [weekdays]; 0 means use [day]. [month]: 1 to 12, for yearly.
 * [startOn]: never due before this.
 */
@Entity(tableName = "repeats")
data class Repeat(
    @PrimaryKey val id: String,
    val text: String,
    val every: String,
    val weekdays: Set<Int> = emptySet(),
    val day: Int = 1,
    val month: Int = 1,
    val nth: Int = 0,
    val paused: Boolean = false,
    val startOn: String,
    val created: Long,
) {
    fun dueOn(d: LocalDate): Boolean {
        if (paused || d.toString() < startOn) return false
        val last = YearMonth.from(d).lengthOfMonth()
        return when (every) {
            Every.WEEK -> d.dayOfWeek.value in weekdays
            Every.MONTH -> if (nth > 0) d.dayOfWeek.value in weekdays && (if (nth == LAST) d.dayOfMonth + 7 > last else (d.dayOfMonth - 1) / 7 + 1 == nth)
            else d.dayOfMonth == minOf(day, last)
            else -> d.monthValue == month && d.dayOfMonth == minOf(day, last)
        }
    }

    /** The next due day from [from] on, within the coming year or so. */
    fun nextFrom(from: LocalDate): LocalDate? = (0L..366L).firstNotNullOfOrNull { n -> from.plusDays(n).takeIf(::dueOn) }

    /** The most recent due day before [day], within the past year or so. */
    fun lastBefore(day: LocalDate): LocalDate? {
        val start = LocalDate.parse(startOn)
        return generateSequence(day.minusDays(1)) { it.minusDays(1) }.take(366).takeWhile { !it.isBefore(start) }.firstOrNull(::dueOn)
    }

    fun rowId(d: LocalDate) = "$ROW$id:$d"
    fun rowOn(d: LocalDate) = LogItem(rowId(d), d.toString(), LogType.TASK, text, LogStatus.OPEN, created)

    companion object {
        /** Log rows that came from a repeating task have ids starting with this. */
        const val ROW = "repeat:"
        /** Copies made by moving one on: "moved:<repeat id>:<own id>". Otherwise ordinary tasks. */
        const val MOVED = "moved:"
        const val LAST = 5
    }
}
