package app.myjournal2.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myjournal2.JournalData
import app.myjournal2.JournalViewModel
import app.myjournal2.PlanPage
import app.myjournal2.data.*

/** Every goal in one place, grouped by when it's due. A quarter's goals are also its focuses. */
@Composable
fun GoalsPage(vm: JournalViewModel, data: JournalData, wide: Boolean) {
    val cal = data.calendar
    val today = Dates.today()
    val here = cal.spot(today)
    Text("Goals", style = Hand.h2)
    PhaseDivider(Modifier.padding(start = 4.dp, top = 2.dp, bottom = 10.dp))
    Hint("Choose a cycle or a quarter to finish each goal by. It then shows up on that Quarter and Cycle page too.", Modifier.padding(bottom = 18.dp))
    NewGoal(vm, cal, here.quarterKey)
    Spacer(Modifier.height(24.dp))
    if (data.goals.isEmpty()) EmptyText("No goals yet.")

    val groups = data.goals.groupBy { g ->
        val due = cal.dueDate(g)
        when {
            g.doneOn != null -> "Completed"
            due == null -> "No date yet"
            due.isBefore(today) -> "Past their date"
            g.quarter == here.quarterKey && g.cycle != null && g.cycle == here.cycle -> "This cycle"
            g.quarter == here.quarterKey -> "This quarter"
            else -> "Coming up"
        }
    }
    listOf("Past their date", "This cycle", "This quarter", "Coming up", "No date yet", "Completed").forEach { name ->
        val goals = groups[name].orEmpty().let { l ->
            if (name == "Completed") l.sortedByDescending { it.doneOn } else l.sortedWith(compareBy({ cal.dueDate(it) }, { it.created }))
        }
        if (goals.isEmpty()) return@forEach
        Heading(name)
        if (name == "Past their date") Hint("No guilt. Tick them off, or pick a new time that fits.")
        Spacer(Modifier.height(10.dp))
        CardGrid(goals.size, minWidth = 340.dp, columns = if (wide) 2 else 1) { i -> key(goals[i].id) { GoalCard(vm, goals[i], cal) } }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun NewGoal(vm: JournalViewModel, cal: CycleCalendar, thisQuarter: String) {
    var title by remember { mutableStateOf("") }
    var why by remember { mutableStateOf("") }
    var quarter by remember(thisQuarter) { mutableStateOf(thisQuarter) }
    var cycle by remember { mutableStateOf<Int?>(null) }
    val add = { if (title.isNotBlank()) { vm.addGoal(quarter, title, why, cycle); title = ""; why = "" } }
    JCard(Modifier.fillMaxWidth()) {
        Heading("New goal")
        FieldLabel("What do you want to achieve?")
        JTextField(title, { title = it }, Modifier.fillMaxWidth(), placeholder = "e.g. Run a 10k")
        FieldLabel("Why does it matter to you?")
        JTextField(why, { why = it }, Modifier.fillMaxWidth(), placeholder = "Optional", onDone = add)
        FieldLabel("Finish by")
        FinishByButton(Goal("", quarter, "", created = 0, cycle = cycle), cal) { q, c -> quarter = q; cycle = c }
        CoralButton("Add goal", Modifier.padding(top = 14.dp), enabled = title.isNotBlank(), onClick = add)
    }
}

@Composable
private fun GoalCard(vm: JournalViewModel, g: Goal, cal: CycleCalendar) {
    val p = LocalPaper.current
    JCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DoneBox(vm, g)
            Heading(g.title, Modifier.weight(1f))
            RemoveButton("Delete goal ${g.title}", confirm = true) { vm.deleteGoal(g) }
        }
        if (g.why.isNotBlank()) Text(g.why, Modifier.padding(top = 4.dp), color = p.soft, fontStyle = FontStyle.Italic)
        if (g.steps.isNotEmpty()) {
            val done = g.steps.count { it.done }
            ProgressBar(done / g.steps.size.toFloat(), Modifier.padding(top = 10.dp, bottom = 4.dp))
            Hint("$done of ${g.steps.size} steps done")
        }
        if (g.doneOn != null) {
            Text("Completed ${Dates.nice(Dates.parse(g.doneOn))} ✦", Modifier.padding(top = 8.dp), color = p.accentText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        } else {
            FinishByButton(g, cal, Modifier.padding(top = 10.dp)) { q, c -> vm.changeGoal(g.id) { it.copy(quarter = q, cycle = c) } }
        }
        val left = cal.dueDate(g)?.let { java.time.temporal.ChronoUnit.DAYS.between(Dates.today(), it) }
        if (g.doneOn == null && left != null && left in 0..7) Text(if (left == 0L) "Due today" else "$left day${if (left == 1L) "" else "s"} left", Modifier.padding(top = 6.dp), color = p.accentText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        CycleCalendar.parseQuarter(g.quarter)?.let { (y, q) ->
            TextButton({ if (g.cycle == null) vm.openPlan(PlanPage.Quarter, Triple(y, q, 0)) else vm.openPlan(PlanPage.Cycle, Triple(y, q, g.cycle)) }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text(if (g.cycle == null) "Open quarter plan →" else "Open cycle plan →", color = p.accentText)
            }
        }
    }
}

/** The tick that completes a goal, and notes the day. */
@Composable
fun DoneBox(vm: JournalViewModel, g: Goal) {
    val p = LocalPaper.current
    Checkbox(
        g.doneOn != null, { on -> vm.changeGoal(g.id) { it.copy(doneOn = if (on) Dates.key(Dates.today()) else null) } },
        colors = CheckboxDefaults.colors(checkedColor = p.accentText, checkmarkColor = p.bg, uncheckedColor = p.soft),
        modifier = Modifier.semantics { contentDescription = "${g.title} completed" },
    )
}

/** Shows when a goal is due, and opens a menu of this and the next four quarters with their cycles. */
@Composable
fun FinishByButton(g: Goal, cal: CycleCalendar, modifier: Modifier = Modifier, onPick: (quarter: String, cycle: Int?) -> Unit) {
    val p = LocalPaper.current
    var open by remember { mutableStateOf(false) }
    val at = CycleCalendar.parseQuarter(g.quarter)
    val label = at?.let { (y, q) -> "Q${q + 1} $y" + if (g.cycle == null) " (whole quarter)" else " · Cycle ${g.cycle + 1}" }
    Box(modifier) {
        GhostButton(if (label == null) "Choose a cycle or quarter ▾" else "By ${Dates.short(cal.dueDate(g)!!)}: $label ▾") { open = true }
        DropdownMenu(open, { open = false }, Modifier.heightIn(max = 420.dp), containerColor = p.bg) {
            val today = Dates.today()
            val here = cal.spot(today)
            @Composable fun item(text: String, hint: String, bold: Boolean, q: String, c: Int?) = DropdownMenuItem(
                text = {
                    Row(Modifier.padding(start = if (c == null) 0.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = if (g.quarter == q && g.cycle == c) p.accentText else p.ink)
                        Spacer(Modifier.width(12.dp))
                        Hint(hint)
                    }
                },
                onClick = { open = false; onPick(q, c) },
            )
            item("No date yet", "", false, "", null)
            (0..4).forEach { n ->
                val (y, q) = CycleCalendar.shiftQuarter(here.year, here.quarter, n)
                val k = CycleCalendar.quarterKey(y, q)
                item("Q${q + 1} $y, whole quarter", "by ${Dates.short(cal.quarterEnd(y, q))}", true, k, null)
                (0..2).filter { !cal.cycleEnd(y, q, it).isBefore(today) }.forEach { c -> item("Cycle ${c + 1}", "by ${Dates.short(cal.cycleEnd(y, q, c))}", false, k, c) }
            }
        }
    }
}
