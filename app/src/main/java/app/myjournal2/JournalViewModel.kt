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
import java.time.DayOfWeek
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
    val resetWeekSteps: List<String> = PlanContent.resetWeek,
    val quarterPlans: Map<String, QuarterPlan> = emptyMap(),
    val cyclePlans: Map<String, CyclePlan> = emptyMap(),
    val calendar: CycleCalendar = CycleCalendar(),
) {
    fun goalsIn(quarterKey: String) = goals.filter { it.quarter == quarterKey }
    fun logsOn(day: String) = logs.filter { it.date == day }
    fun openTasksBefore(day: String) = logs.filter { it.type == LogType.TASK && it.status == LogStatus.OPEN && it.date < day }
}

/** Where each screen is looking. Kept here so it survives switching tabs. */
data class Cursor(
    val day: LocalDate = Dates.today(),
    /** Planning: which page, and which year / quarter / cycle it shows (null = follow today). */
    val planPage: PlanPage = PlanPage.Year,
    val plan: Triple<Int, Int, Int>? = null,
    val month: YearMonth = YearMonth.now(),
    val year: Int = Dates.today().year,
    val logType: String = LogType.TASK,
)

enum class PlanPage(val label: String) { Year("Year map"), Quarter("Quarter"), Cycle("Cycle"), Reset("Reset week") }

class JournalViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = JournalDatabase.get(app).dao()
    private fun id() = UUID.randomUUID().toString()
    private fun now() = System.currentTimeMillis()
    // One writer at a time, so read-modify-write updates (entry fields, reset ticks) never overwrite each other.
    private val lock = Mutex()
    private fun io(block: suspend () -> Unit) { viewModelScope.launch { lock.withLock { block() } } }

    val cursor = MutableStateFlow(Cursor())

    val data: StateFlow<JournalData> = combine(
        combine(dao.logs(), dao.entries(), dao.goals(), dao.habits()) { l, e, g, h -> JournalData(logs = l, entries = e.associateBy { it.date }, goals = g, habits = h) },
        combine(dao.lists(), dao.resets(), dao.meta()) { l, r, m -> Triple(l, r, m) },
        combine(dao.quarterPlans(), dao.cyclePlans()) { q, c -> q to c },
    ) { base, (lists, resets, meta), (quarters, cycles) ->
        val m = meta.associate { it.key to it.value }
        fun strings(k: String) = m[k]?.let { s -> JSONArray(s).let { a -> List(a.length()) { a.getString(it) } } }
        base.copy(
            loaded = true,
            lists = lists,
            resets = resets.associateBy { it.week },
            resetSteps = strings(RESET_KEY) ?: Content.defaultReset,
            resetWeekSteps = strings(RESET_WEEK_KEY) ?: PlanContent.resetWeek,
            quarterPlans = quarters.associateBy { it.quarter },
            cyclePlans = cycles.associateBy { it.key },
            calendar = CycleCalendar(
                weekStart = if (m[WEEK_START_KEY] == "7") DayOfWeek.SUNDAY else DayOfWeek.MONDAY,
                yearStarts = m.filterKeys { it.startsWith(YEAR_START_PREFIX) }
                    .mapNotNull { (k, v) -> k.removePrefix(YEAR_START_PREFIX).toIntOrNull()?.let { it to LocalDate.parse(v) } }.toMap(),
            ),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, JournalData())

    // ---- cursor ----
    fun moveDay(n: Long) = cursor.update { it.copy(day = it.day.plusDays(n)) }
    fun openDay(d: LocalDate) = cursor.update { it.copy(day = d) }
    fun goToday() = cursor.update { it.copy(day = Dates.today()) }
    fun setLogType(t: String) = cursor.update { it.copy(logType = t) }
    // ---- planning cursor ----
    /** The (year, quarter, cycle) Planning is showing: the chosen one, else today's. */
    fun planAt(d: JournalData, c: Cursor): Triple<Int, Int, Int> = c.plan ?: d.calendar.spot(Dates.today()).let { Triple(it.year, it.quarter, it.cycle ?: 2) }
    fun openPlan(page: PlanPage, at: Triple<Int, Int, Int>? = null) = cursor.update { it.copy(planPage = page, plan = at ?: it.plan) }
    fun movePlanQuarter(n: Int) = cursor.update { c ->
        val (y, q, _) = planAt(data.value, c); val (ny, nq) = CycleCalendar.shiftQuarter(y, q, n); c.copy(plan = Triple(ny, nq, 0))
    }
    fun movePlanCycle(n: Int) = cursor.update { c ->
        val (y, q, cy) = planAt(data.value, c); c.copy(plan = CycleCalendar.shiftCycle(y, q, cy, n))
    }
    fun movePlanYear(n: Int) = cursor.update { c -> val (y, q, cy) = planAt(data.value, c); c.copy(plan = Triple(y + n, q, cy)) }
    fun planToday() = cursor.update { it.copy(plan = null) }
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
        // Ticks are stored by position, so shift the later ones down in every week (not the quarterly reset weeks).
        data.value.resets.values.filterNot { it.week.endsWith("-R") }.forEach { r ->
            if (r.done.any { it >= i }) dao.upsert(r.copy(done = r.done.filter { it != i }.map { if (it > i) it - 1 else it }.toSet()))
        }
    }

    // ---- goals ----
    fun addGoal(quarter: String, title: String, why: String) = io {
        dao.upsert(Goal(id(), quarter, title.trim(), why.trim(), emptyList(), now()))
    }
    /** Change a goal from its stored copy, so a stale screen copy can't undo another field's save. */
    fun changeGoal(id: String, change: (Goal) -> Goal) = io { dao.goal(id)?.let { dao.upsert(change(it)) } }
    fun deleteGoal(g: Goal) = io { dao.delete(g) }

    // ---- planning ----
    fun setWeekStart(day: DayOfWeek) = io { dao.upsert(Meta(WEEK_START_KEY, day.value.toString())) }
    /** Set (or with null, clear) the first-cycle date for a year, snapped back to the start of its week. */
    fun setYearStart(year: Int, date: LocalDate?) = io {
        if (date == null) dao.deleteMeta(YEAR_START_PREFIX + year)
        else dao.upsert(Meta(YEAR_START_PREFIX + year, Dates.weekStart(date, data.value.calendar.weekStart).toString()))
    }
    fun saveQuarterPlan(key: String, change: (QuarterPlan) -> QuarterPlan) = io {
        dao.upsert(change(dao.quarterPlan(key) ?: QuarterPlan(key)))
    }
    fun saveCyclePlan(key: String, change: (CyclePlan) -> CyclePlan) = io {
        dao.upsert(change(dao.cyclePlan(key) ?: CyclePlan(key)))
    }
    fun setOutcome(goalId: String, cycle: Int, text: String) = io {
        val g = dao.goal(goalId) ?: return@io
        val o = (g.outcomes + List(3) { "" }).take(3).toMutableList().also { it[cycle] = text }
        dao.upsert(g.copy(outcomes = o))
    }
    fun setCheckpoint(cycleKey: String, goalId: String, week: Int, change: (Check) -> Check) = io {
        val c = dao.cyclePlan(cycleKey) ?: CyclePlan(cycleKey)
        val list = (c.checkpoints[goalId].orEmpty() + List(4) { Check("") }).take(4).toMutableList()
        list[week] = change(list[week])
        dao.upsert(c.copy(checkpoints = c.checkpoints + (goalId to list)))
    }
    /** Copy unticked checkpoints (and priorities) into the next cycle's priorities, once each. */
    fun carryForward(from: Triple<Int, Int, Int>, goals: List<Goal>) = io {
        val (y, q, c) = from
        val src = dao.cyclePlan(CycleCalendar.cycleKey(y, q, c)) ?: return@io
        val (ny, nq, nc) = CycleCalendar.shiftCycle(y, q, c, 1)
        val nextKey = CycleCalendar.cycleKey(ny, nq, nc)
        val next = dao.cyclePlan(nextKey) ?: CyclePlan(nextKey)
        val names = goals.associate { it.id to it.title }
        val open = src.checkpoints.flatMap { (gid, pts) ->
            pts.filter { it.text.isNotBlank() && !it.done }.map { Check("${names[gid] ?: "Focus"}: ${it.text}") }
        } + src.priorities.filter { !it.done }
        val have = next.priorities.map { it.text }.toSet()
        dao.upsert(next.copy(priorities = next.priorities + open.filter { it.text !in have }))
    }
    private suspend fun saveStepsTo(key: String, steps: List<String>) = dao.upsert(Meta(key, JSONArray(steps).toString()))
    fun addResetWeekStep(text: String) = io { saveStepsTo(RESET_WEEK_KEY, data.value.resetWeekSteps + text.trim()) }
    fun removeResetWeekStep(i: Int) = io {
        saveStepsTo(RESET_WEEK_KEY, data.value.resetWeekSteps.filterIndexed { n, _ -> n != i })
        data.value.resets.values.filter { it.week.endsWith("-R") }.forEach { r ->
            if (r.done.any { it >= i }) dao.upsert(r.copy(done = r.done.filter { it != i }.map { if (it > i) it - 1 else it }.toSet()))
        }
    }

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

    companion object {
        const val RESET_KEY = "reset"
        const val RESET_WEEK_KEY = "resetWeek"
        const val WEEK_START_KEY = "weekStart"
        const val YEAR_START_PREFIX = "yearStart:"
    }
}
