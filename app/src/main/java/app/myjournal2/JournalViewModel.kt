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
    val thenAgain: Map<Int, ThenAgain> = emptyMap(),
    val letters: List<Letter> = emptyList(),
    val sideQuests: List<SideQuest> = emptyList(),
    val repeats: List<Repeat> = emptyList(),
    /** Ids of every stored row from a repeating task, skipped ones included. */
    val repeatRows: Set<String> = emptySet(),
) {
    /** A year's Then & Again rows: saved ones, else the latest earlier year's prompts, else the starters. */
    fun thenRows(year: Int): List<ThenRow> = thenAgain[year]?.rows
        ?: (thenAgain.keys.filter { it < year }.maxOrNull()?.let { y -> thenAgain[y]!!.rows.map { ThenRow(it.prompt) } }
            ?: Keepsakes.thenPrompts.map { ThenRow(it) })
    fun questsIn(year: Int) = sideQuests.filter { it.year == year }
    fun goalsIn(quarterKey: String) = goals.filter { it.quarter == quarterKey }
    /** A day's log, with the repeating tasks due that day that haven't been ticked, moved or skipped yet. */
    fun logsOn(day: String): List<LogItem> {
        val d = LocalDate.parse(day)
        val due = repeats.filter { it.dueOn(d) && it.rowId(d) !in repeatRows }.map { it.rowOn(d) }
        return (logs.filter { it.date == day } + due).sortedBy { it.created }
    }
    /** The repeating task a moved-on copy came from, or null for any other line. */
    private fun ruleOfCopy(l: LogItem) = if (l.id.startsWith(Repeat.MOVED)) repeats.firstOrNull { it.id == l.id.split(":")[1] } else null

    /**
     * Tasks left open before [day]. A repeating task counts once at most: its latest missed day, or the
     * copy that day was moved to. It isn't counted when it's due again on [day], so nothing piles up.
     */
    fun openTasksBefore(day: String): List<LogItem> {
        val d = LocalDate.parse(day)
        val missed = repeats.filter { !it.dueOn(d) }.mapNotNull { r ->
            r.lastBefore(d)?.let { last -> if (r.rowId(last) in repeatRows) logs.firstOrNull { it.id == r.rowId(last) && it.status == LogStatus.OPEN } else r.rowOn(last) }
        }
        return logs.filter { l ->
            l.type == LogType.TASK && l.status == LogStatus.OPEN && l.date < day && !l.id.startsWith(Repeat.ROW) &&
                // A moved copy is out of date once its repeating task has come round again.
                ruleOfCopy(l)?.let { r -> !r.dueOn(d) && (r.lastBefore(d)?.let { l.date > it.toString() } ?: true) } != false
        } + missed
    }

    /**
     * The id for the copy made when [task] moves to the day [to], built on [fresh]. Null when no copy is
     * needed, because the same repeating task is already waiting there.
     */
    fun copyId(task: LogItem, to: String, fresh: String): String? {
        val rule = repeats.firstOrNull { task.id.startsWith("${Repeat.ROW}${it.id}:") } ?: ruleOfCopy(task) ?: return fresh
        val waiting = logsOn(to).any { it.id == rule.rowId(LocalDate.parse(to)) && it.status == LogStatus.OPEN }
        return if (waiting) null else "${Repeat.MOVED}${rule.id}:$fresh"
    }
}

/** Where each screen is looking. Kept here so it survives switching tabs. */
data class Cursor(
    val day: LocalDate = Dates.today(),
    /** Planning: which page, and which year / quarter / cycle it shows (null = follow today). */
    val planPage: PlanPage = PlanPage.Year,
    val yearPage: YearPage = YearPage.Glance,
    val listPage: ListPage = ListPage.Quests,
    val thenYear: Int = Dates.today().year,
    val questYear: Int = Dates.today().let { if (it.monthValue == 12) it.year + 1 else it.year },
    val plan: Triple<Int, Int, Int>? = null,
    val month: YearMonth = YearMonth.now(),
    val year: Int = Dates.today().year,
    val logType: String = LogType.TASK,
)

enum class YearPage(val label: String) { Glance("Year at a glance"), ThenAgain("Then & Again"), Letter("Letter to future me") }
enum class ListPage(val label: String) { Quests("Side Quests"), Lists("My lists") }

enum class PlanPage(val label: String) { Year("Year map"), Goals("Goals"), Quarter("Quarter"), Cycle("Cycle"), Reset("Reset week"), Repeating("Repeating tasks") }

class JournalViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = JournalDatabase.get(app).dao()
    private fun id() = UUID.randomUUID().toString()
    private fun now() = System.currentTimeMillis()
    // One writer at a time, so read-modify-write updates (entry fields, reset ticks) never overwrite each other.
    private val lock = Mutex()
    private fun io(block: suspend () -> Unit) { viewModelScope.launch { lock.withLock { block() } } }

    val cursor = MutableStateFlow(Cursor())

    val data: StateFlow<JournalData> = combine(
        combine(dao.logs(), dao.entries(), dao.goals(), dao.habits()) { l, e, g, h -> JournalData(logs = l.filter { it.status != LogStatus.SKIPPED }, repeatRows = l.mapNotNullTo(HashSet()) { x -> x.id.takeIf { it.startsWith(Repeat.ROW) } }, entries = e.associateBy { it.date }, goals = g, habits = h) },
        combine(dao.lists(), dao.resets(), dao.meta()) { l, r, m -> Triple(l, r, m) },
        combine(dao.quarterPlans(), dao.cyclePlans(), dao.repeats()) { q, c, r -> Triple(q, c, r) },
        combine(dao.thenAgain(), dao.letters(), dao.sideQuests()) { t, l, q -> Triple(t, l, q) },
    ) { base, (lists, resets, meta), (quarters, cycles, repeats), (thens, letters, quests) ->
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
            thenAgain = thens.associateBy { it.year },
            letters = letters,
            sideQuests = quests,
            repeats = repeats,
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
        moveTo(Dates.key(Dates.parse(l.date).plusDays(1)), listOf(l))
    }
    fun bringToToday(day: String) = io { moveTo(day, data.value.openTasksBefore(day)) }
    private suspend fun moveTo(day: String, tasks: List<LogItem>) = data.value.let { d -> dao.migrate(tasks, day) { d.copyId(it, day, id()) } }
    /** Delete a line. A repeating task is only skipped for that day; it still comes round again. */
    fun deleteLog(l: LogItem) = io { if (l.id.startsWith(Repeat.ROW)) dao.upsert(l.copy(status = LogStatus.SKIPPED)) else dao.delete(l) }

    // ---- repeating tasks ----
    /** Add a repeating task, or change one. A new timetable counts from today, so past days don't gain missed tasks. */
    fun saveRepeat(old: Repeat?, text: String, every: String, weekdays: Set<Int>, day: Int, month: Int, nth: Int) = io {
        val today = Dates.key(Dates.today())
        val new = Repeat(old?.id ?: id(), text.trim(), every, weekdays, day, month, nth, old?.paused ?: false, today, old?.created ?: now())
        val sameTimes = old != null && old.copy(text = new.text, startOn = today) == new
        dao.upsert(if (sameTimes) new.copy(startOn = old!!.startOn) else new)
    }
    /** Pause, or pick up again from today. */
    fun pauseRepeat(r: Repeat, on: Boolean) = io { dao.upsert(r.copy(paused = on, startOn = if (on) r.startOn else Dates.key(Dates.today()))) }
    fun deleteRepeat(r: Repeat) = io { dao.delete(r) }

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
    fun addGoal(quarter: String, title: String, why: String, cycle: Int? = null) = io {
        dao.upsert(Goal(id(), quarter, title.trim(), why.trim(), emptyList(), now(), cycle = cycle))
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

    // ---- then & again ----
    fun openYearPage(page: YearPage) = cursor.update { it.copy(yearPage = page) }
    fun openListPage(page: ListPage) = cursor.update { it.copy(listPage = page) }
    fun moveThenYear(n: Int) = cursor.update { it.copy(thenYear = it.thenYear + n) }
    fun moveQuestYear(n: Int) = cursor.update { it.copy(questYear = it.questYear + n) }

    /** Change a year's rows, starting from what the page shows, and stamp the day each column was first filled. */
    fun changeThen(year: Int, change: (List<ThenRow>) -> List<ThenRow>) = io {
        val old = dao.thenAgain(year) ?: ThenAgain(year, data.value.thenRows(year))
        val rows = change(old.rows)
        val today = Dates.key(Dates.today())
        dao.upsert(old.copy(
            rows = rows,
            thenOn = old.thenOn ?: today.takeIf { rows.any { it.then.isNotBlank() } },
            againOn = old.againOn ?: today.takeIf { rows.any { it.again.isNotBlank() } },
        ))
    }
    /** Edit one row's answer by prompt position (rows can be reordered, so the prompt text is checked too). */
    fun setThen(year: Int, i: Int, prompt: String, then: String? = null, again: String? = null) = changeThen(year) { rows ->
        rows.mapIndexed { j, r -> if (j == i && r.prompt == prompt) r.copy(then = then ?: r.then, again = again ?: r.again) else r }
    }

    // ---- letters ----
    private val app get() = getApplication<Application>()
    fun newLetter() = io {
        val today = Dates.today()
        dao.upsert(Letter(id(), today.year, openOn = LocalDate.of(defaultLetterYear(today), 12, 31).toString(), created = now()))
    }
    /** "Opened at the end of next year": a letter written in December opens at the end of the year after. */
    private fun defaultLetterYear(d: LocalDate) = d.year + 1
    fun saveLetter(id: String, text: String? = null, openOn: LocalDate? = null) = io {
        val l = dao.letter(id) ?: return@io
        if (l.sealedAt != null) return@io // sealed letters never change
        dao.upsert(l.copy(text = text ?: l.text, openOn = openOn?.toString() ?: l.openOn))
    }
    fun sealLetter(id: String, text: String) = io {
        val l = dao.letter(id) ?: return@io
        if (l.sealedAt != null) return@io
        val sealed = l.copy(text = text, sealedAt = now())
        dao.upsert(sealed)
        LetterReminder.schedule(app, sealed)
    }
    fun deleteDraft(l: Letter) = io { if (l.sealedAt == null) dao.delete(l) }

    // ---- side quests ----
    fun setQuest(year: Int, slot: Int, text: String, category: String? = null) = io {
        val have = dao.sideQuests(year).firstOrNull { it.slot == slot }
        when {
            text.isBlank() && have != null -> dao.delete(have)
            text.isBlank() -> Unit
            have != null -> dao.upsert(have.copy(text = text.trim(), category = category ?: have.category))
            else -> dao.upsert(SideQuest(id(), year, slot, text.trim(), category))
        }
    }
    /** Put an idea in the first empty slot (2..51 first, keeping the bookends free), with its category. */
    fun addQuestIdea(year: Int, text: String, category: String?) = io {
        val used = dao.sideQuests(year).map { it.slot }.toSet()
        val slot = ((2..51) + listOf(1, 52)).firstOrNull { it !in used } ?: return@io
        dao.upsert(SideQuest(id(), year, slot, text, category))
    }
    fun changeQuest(id: String, change: (SideQuest) -> SideQuest) = io { dao.sideQuest(id)?.let { dao.upsert(change(it)) } }
    fun tickQuest(q: SideQuest, on: Boolean) = changeQuest(q.id) {
        it.copy(done = on, doneOn = if (on) it.doneOn ?: Dates.key(Dates.today()) else null)
    }
    /** Carry the year's unfinished quests into the next year's empty slots; returns via the data flow. */
    fun carryQuests(year: Int) = io {
        val open = dao.sideQuests(year).filter { !it.done && !it.carried }
        val next = dao.sideQuests(year + 1)
        val have = next.map { it.text }.toSet()
        val free = ((2..51) + listOf(1, 52)).filter { s -> next.none { it.slot == s } }.toMutableList()
        open.forEach { q ->
            if (q.text in have) { dao.upsert(q.copy(carried = true)); return@forEach }
            val slot = free.removeFirstOrNull() ?: return@io
            dao.upsert(SideQuest(id(), year + 1, slot, q.text, q.category))
            dao.upsert(q.copy(carried = true))
        }
    }
    fun letGoQuest(q: SideQuest) = io { dao.delete(q) }
    /** Swap a quest with the slot above or below (empty or not). */
    fun moveQuest(year: Int, slot: Int, by: Int) = io {
        val to = slot + by
        if (to !in 1..Keepsakes.QUESTS) return@io
        val all = dao.sideQuests(year)
        val a = all.firstOrNull { it.slot == slot } ?: return@io
        val b = all.firstOrNull { it.slot == to }
        // Step through a free slot number so the unique (year, slot) index never clashes.
        if (b != null) dao.upsert(b.copy(slot = 0))
        dao.upsert(a.copy(slot = to))
        if (b != null) dao.upsert(b.copy(slot = slot))
    }

    init {
        // One time only: Jess's 2027 list, if 2027 is still empty. Never re-added after deletes.
        io {
            if (dao.metaValue(SEED_KEY) == null) {
                if (dao.sideQuests(2027).isEmpty()) Keepsakes.quests2027.forEachIndexed { i, (t, c) -> dao.upsert(SideQuest(id(), 2027, i + 1, t, c)) }
                dao.upsert(Meta(SEED_KEY, "1"))
            }
            // Belt and braces: make sure every sealed letter still has its opening-day reminder.
            val today = Dates.today()
            dao.sealedLetters().filter { today.isBefore(LocalDate.parse(it.openOn)) }.forEach { LetterReminder.schedule(app, it) }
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
        const val SEED_KEY = "seeded:quests2027"
    }
}
