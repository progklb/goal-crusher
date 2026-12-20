package app.myjournal2.data

import androidx.room.Entity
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

/** A goal for one quarter, e.g. "2026-Q4". */
@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey val id: String,
    val quarter: String,
    val title: String,
    val why: String = "",
    val steps: List<Check> = emptyList(),
    val created: Long,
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
