package app.myjournal2.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A checklist line: goal step, list item. */
data class Check(val text: String, val done: Boolean = false)

object LogType {
    const val TASK = "task"
    const val EVENT = "event"
    const val NOTE = "note"
    val all = listOf(TASK, EVENT, NOTE)
}

object LogStatus {
    const val OPEN = "open"
    const val DONE = "done"
    const val MIGRATED = "migrated"
    /** A repeating task removed from just one day. Never shown. */
    const val SKIPPED = "skipped"
}

/** One rapid-log line on a day. */
@Entity(tableName = "logs")
data class LogItem(
    @PrimaryKey val id: String,
    val date: String,
    val type: String,
    val text: String,
    val status: String = LogStatus.OPEN,
    val created: Long,
)

/** The journal page for one day, keyed by yyyy-MM-dd. */
@Entity(tableName = "entries")
data class Entry(
    @PrimaryKey val date: String,
    val mood: String = "",
    val grateful: String = "",
    val text: String = "",
    val updated: Long = 0,
) {
    val hasContent get() = mood.isNotBlank() || grateful.isNotBlank() || text.isNotBlank()
}

/**
 * A goal, to finish by the end of a quarter ([quarter] "2026-Q4", [cycle] null) or of one of its cycles
 * ([cycle] 0..2). An empty [quarter] means no date yet. A quarter's goals are its focuses.
 */
@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey val id: String,
    val quarter: String,
    val title: String,
    val why: String = "",
    val steps: List<Check> = emptyList(),
    val created: Long,
    /** The planned outcome for each of the quarter's three cycles. */
    @ColumnInfo(defaultValue = "[\"\",\"\",\"\"]") val outcomes: List<String> = listOf("", "", ""),
    val cycle: Int? = null,
    /** The day it was completed, or null while it's open. */
    val doneOn: String? = null,
)

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey val id: String,
    val name: String,
    val days: Set<String> = emptySet(),
    val created: Long,
)

@Entity(tableName = "lists")
data class JournalList(
    @PrimaryKey val id: String,
    val name: String,
    val items: List<Check> = emptyList(),
    val created: Long,
)

/** Weekly reset ticks and focus, keyed by the week's Monday. Ticks are indexes into the reset steps. */
@Entity(tableName = "resets")
data class WeekReset(
    @PrimaryKey val week: String,
    val done: Set<Int> = emptySet(),
    val focus: String = "",
)

/** Small key/value settings, e.g. the weekly reset steps. */
@Entity(tableName = "meta")
data class Meta(
    @PrimaryKey val key: String,
    val value: String,
)

/**
 * A quarter's plan, keyed by cycle quarter ("2027-Q1"): the seasonal look back at the quarter before,
 * an intention, a 1–10 check-in per life area and key dates. The focuses themselves are [Goal]s.
 */
@Entity(tableName = "quarter_plans")
data class QuarterPlan(
    @PrimaryKey val quarter: String,
    val wentWell: String = "",
    val hard: String = "",
    val learned: String = "",
    val moreLess: String = "",
    val letGo: String = "",
    val word: String = "",
    val areas: Map<String, Int> = emptyMap(),
    val dates: List<Check> = emptyList(),
)

/**
 * One 4-week cycle, keyed "2027-Q1-C2". [checkpoints]: goal id → four weekly checkpoints (week 1–4,
 * text may be blank). Plus the cycle's priorities and its end-of-cycle review.
 */
@Entity(tableName = "cycle_plans")
data class CyclePlan(
    @PrimaryKey val key: String,
    val checkpoints: Map<String, List<Check>> = emptyMap(),
    val priorities: List<Check> = emptyList(),
    val wins: String = "",
    val struggles: String = "",
    val carry: String = "",
)

/** One prompt on a Then & Again page: answered on 1 January (then) and again on 31 December. */
data class ThenRow(val prompt: String, val then: String = "", val again: String = "")

/** A year's Then & Again page. [thenOn] / [againOn]: the day each column was first filled in. */
@Entity(tableName = "then_again")
data class ThenAgain(
    @PrimaryKey val year: Int,
    val rows: List<ThenRow> = emptyList(),
    val thenOn: String? = null,
    val againOn: String? = null,
)

/**
 * A letter to future me. While [sealedAt] is null it's a draft. Once sealed it stays hidden
 * (and can't be changed) until [openOn].
 */
@Entity(tableName = "letters")
data class Letter(
    @PrimaryKey val id: String,
    val writtenYear: Int,
    val text: String = "",
    val openOn: String,
    val sealedAt: Long? = null,
    val created: Long,
)

/**
 * One of the year's 52 side quests. [slot] is 1..52. [carried]: moved on to next year
 * at the year's end (shown as ">" like a migrated task).
 */
@Entity(tableName = "side_quests", indices = [Index(value = ["year", "slot"], unique = true)])
data class SideQuest(
    @PrimaryKey val id: String,
    val year: Int,
    val slot: Int,
    val text: String,
    val category: String? = null,
    val done: Boolean = false,
    val doneOn: String? = null,
    val carried: Boolean = false,
)
