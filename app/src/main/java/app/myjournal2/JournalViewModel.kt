package app.myjournal2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.myjournal2.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

/** Everything in the journal, as one snapshot. The data is small, so screens filter it themselves. */
data class JournalData(
    val loaded: Boolean = false,
    val logs: List<LogItem> = emptyList(),
    val entries: Map<String, Entry> = emptyMap(),
    val goals: List<Goal> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val lists: List<JournalList> = emptyList(),
    val resets: Map<String, WeekReset> = emptyMap(),
    val resetSteps: List<String> = Content.defaultReset,
) {
    fun logsOn(day: String) = logs.filter { it.date == day }
    fun openTasksBefore(day: String) = logs.filter { it.type == LogType.TASK && it.status == LogStatus.OPEN && it.date < day }
}

/** Where each screen is looking. Kept here so it survives switching tabs. */
data class Cursor(
    val day: LocalDate = Dates.today(),
    val quarter: String = Dates.quarter(Dates.today()),
    val month: YearMonth = YearMonth.now(),
    val year: Int = Dates.today().year,
    val logType: String = LogType.TASK,
)

class JournalViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = JournalDatabase.get(app).dao()
    private fun id() = UUID.randomUUID().toString()
    private fun now() = System.currentTimeMillis()
    // One writer at a time, so read-modify-write updates (entry fields, reset ticks) never overwrite each other.
    private val lock = Mutex()
    private fun io(block: suspend () -> Unit) { viewModelScope.launch { lock.withLock { block() } } }

    val cursor = MutableStateFlow(Cursor())

    val data: StateFlow<JournalData> = combine(
        dao.logs(), dao.entries(), dao.goals(), dao.habits(),
        combine(dao.lists(), dao.resets(), dao.meta()) { l, r, m -> Triple(l, r, m) },
    ) { logs, entries, goals, habits, (lists, resets, meta) ->
        JournalData(
            loaded = true,
            logs = logs,
            entries = entries.associateBy { it.date },
            goals = goals,
            habits = habits,
            lists = lists,
            resets = resets.associateBy { it.week },
            resetSteps = meta.firstOrNull { it.key == RESET_KEY }?.value?.let { s ->
                JSONArray(s).let { a -> List(a.length()) { a.getString(it) } }
            } ?: Content.defaultReset,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, JournalData())

    // ---- cursor ----
    fun moveDay(n: Long) = cursor.update { it.copy(day = it.day.plusDays(n)) }
    fun openDay(d: LocalDate) = cursor.update { it.copy(day = d) }
    fun goToday() = cursor.update { it.copy(day = Dates.today()) }
    fun setLogType(t: String) = cursor.update { it.copy(logType = t) }
    fun moveQuarter(n: Int) = cursor.update { it.copy(quarter = Dates.shiftQuarter(it.quarter, n)) }
    fun moveMonth(n: Long) = cursor.update { it.copy(month = it.month.plusMonths(n)) }
    fun moveYear(n: Int) = cursor.update { it.copy(year = it.year + n) }

    // ---- daily log ----
    fun addLog(day: String, type: String, text: String) = io {
        dao.upsert(LogItem(id(), day, type, text.trim(), LogStatus.OPEN, now()))
    }
    fun toggleTask(l: LogItem) = io {
        dao.upsert(l.copy(status = if (l.status == LogStatus.DONE) LogStatus.OPEN else LogStatus.DONE))
    }
    fun migrateToTomorrow(l: LogItem) = io {
        dao.migrate(listOf(l), Dates.key(Dates.parse(l.date).plusDays(1)), ::id)
    }
    fun bringToToday(day: String) = io { dao.migrate(dao.openTasksBefore(day), day, ::id) }
    fun deleteLog(l: LogItem) = io { dao.delete(l) }

    // ---- journal ----
    fun saveEntry(day: String, change: (Entry) -> Entry) = io {
        val e = dao.entry(day) ?: Entry(day)
        dao.upsert(change(e).copy(updated = now()))
    }

    // ---- week ----
    private suspend fun reset(week: String) = dao.reset(week) ?: WeekReset(week)
    fun tickReset(week: String, i: Int, on: Boolean) = io {
        val r = reset(week); dao.upsert(r.copy(done = if (on) r.done + i else r.done - i))
    }
    fun saveFocus(week: String, text: String) = io { dao.upsert(reset(week).copy(focus = text)) }
    private suspend fun saveSteps(steps: List<String>) = dao.upsert(Meta(RESET_KEY, JSONArray(steps).toString()))
    fun addResetStep(text: String) = io { saveSteps(data.value.resetSteps + text.trim()) }
    fun removeResetStep(i: Int) = io {
        saveSteps(data.value.resetSteps.filterIndexed { n, _ -> n != i })
        // Ticks are stored by position, so shift the later ones down in every week.
        data.value.resets.values.forEach { r ->
            if (r.done.any { it >= i }) dao.upsert(r.copy(done = r.done.filter { it != i }.map { if (it > i) it - 1 else it }.toSet()))
        }
    }

    // ---- goals ----
    fun addGoal(quarter: String, title: String, why: String) = io {
        dao.upsert(Goal(id(), quarter, title.trim(), why.trim(), emptyList(), now()))
    }
    fun updateGoal(g: Goal) = io { dao.upsert(g) }
    fun deleteGoal(g: Goal) = io { dao.delete(g) }

    // ---- habits ----
    fun addHabit(name: String) = io { dao.upsert(Habit(id(), name.trim(), emptySet(), now())) }
    fun toggleHabit(h: Habit, day: String) = io {
        dao.upsert(h.copy(days = if (day in h.days) h.days - day else h.days + day))
    }
    fun deleteHabit(h: Habit) = io { dao.delete(h) }

    // ---- lists ----
    fun addList(name: String) = io { dao.upsert(JournalList(id(), name.trim(), emptyList(), now())) }
    fun updateList(l: JournalList) = io { dao.upsert(l) }
    fun deleteList(l: JournalList) = io { dao.delete(l) }

    companion object { const val RESET_KEY = "reset" }
}
