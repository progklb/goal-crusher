package app.myjournal2.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myjournal2.JournalData
import app.myjournal2.JournalViewModel
import app.myjournal2.data.*
import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private val kinds = listOf(Every.WEEK to "Weekly", Every.MONTH to "Monthly", Every.YEAR to "Yearly")
private fun ordinal(n: Int) = n.toString() + when { n in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }
private val nths = listOf("first", "second", "third", "fourth", "last")
private fun dayFull(n: Int) = DayOfWeek.of(n).getDisplayName(TextStyle.FULL, Locale.getDefault())
private fun dayName(d: DayOfWeek) = d.getDisplayName(TextStyle.SHORT, Locale.getDefault())

/** Weekly, monthly and yearly tasks. Each appears in the daily log on the days it's due. */
@Composable
fun RepeatingPage(vm: JournalViewModel, data: JournalData, wide: Boolean) {
    val p = LocalPaper.current
    var editing by remember { mutableStateOf<Repeat?>(null) }
    Text("Repeating tasks", style = Hand.h2)
    PhaseDivider(Modifier.padding(start = 4.dp, top = 2.dp, bottom = 10.dp))
    Hint("Set these up once and they appear in your daily log on the days they're due, marked ↻.", Modifier.padding(bottom = 18.dp))
    TwoPane(
        wide, leftWeight = 1f,
        left = { key(editing?.id) { RepeatForm(vm, editing, data.calendar.weekStart) { editing = null } } },
        right = {
            kinds.forEach { (every, name) ->
                val list = data.repeats.filter { it.every == every }
                JCard(Modifier.fillMaxWidth()) {
                    Heading(name)
                    if (list.isEmpty()) EmptyText("Nothing ${name.lowercase()} yet.")
                    list.forEach { r ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(r.text, fontWeight = FontWeight.Bold)
                                val times = when (every) {
                                    Every.WEEK -> "Every " + (0L..6L).map { data.calendar.weekStart.plus(it) }.filter { it.value in r.weekdays }.joinToString(", ", transform = ::dayName)
                                    Every.MONTH -> if (r.nth > 0) "On the ${nths[r.nth - 1]} ${dayFull(r.weekdays.first())}" else "On the ${ordinal(r.day)}"
                                    else -> "On ${r.day} ${Dates.monthName(r.month)}"
                                }
                                Hint(if (r.paused) "$times · paused" else times + (r.nextFrom(Dates.today())?.let { " · next ${Dates.nice(it)}" } ?: ""))
                            }
                            TextButton({ vm.pauseRepeat(r, !r.paused) }, Modifier.semantics { contentDescription = (if (r.paused) "Resume " else "Pause ") + r.text }) { Text(if (r.paused) "Resume" else "Pause", color = p.soft) }
                            TextButton({ editing = r }, Modifier.semantics { contentDescription = "Edit ${r.text}" }) { Text("Edit", color = p.accentText) }
                            RemoveButton("Delete ${r.text}", confirm = true) { if (editing?.id == r.id) editing = null; vm.deleteRepeat(r) }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun RepeatForm(vm: JournalViewModel, old: Repeat?, weekStart: DayOfWeek, done: () -> Unit) {
    val today = Dates.today()
    var text by remember { mutableStateOf(old?.text ?: "") }
    var every by remember { mutableStateOf(old?.every ?: Every.WEEK) }
    var weekdays by remember { mutableStateOf(old?.weekdays?.ifEmpty { null } ?: setOf(today.dayOfWeek.value)) }
    var day by remember { mutableIntStateOf(if (old == null || old.every == Every.WEEK) today.dayOfMonth else old.day) }
    var month by remember { mutableIntStateOf(if (old?.every == Every.YEAR) old.month else today.monthValue) }
    var nth by remember { mutableIntStateOf(old?.nth ?: 0) }
    var nthDay by remember { mutableIntStateOf(old?.weekdays?.firstOrNull() ?: today.dayOfWeek.value) }
    val longest = if (every == Every.YEAR) Month.of(month).maxLength() else 31
    val ready = text.isNotBlank() && (every != Every.WEEK || weekdays.isNotEmpty())
    val save = {
        if (ready) {
            vm.saveRepeat(old, text, every, when {
                every == Every.WEEK -> weekdays
                every == Every.MONTH && nth > 0 -> setOf(nthDay)
                else -> emptySet()
            }, day.coerceAtMost(longest), month, if (every == Every.MONTH) nth else 0)
            text = ""; done()
        }
    }
    // On a phone the form is above the list, so bring it into view when editing starts.
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(old?.id) { if (old != null) view.bringIntoView() }
    JCard(Modifier.fillMaxWidth().bringIntoViewRequester(view)) {
        Heading(if (old == null) "New repeating task" else "Edit repeating task")
        FieldLabel("What needs doing?")
        JTextField(text, { text = it }, Modifier.fillMaxWidth(), placeholder = "e.g. Water the plants", onDone = save)
        FieldLabel("How often?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            kinds.forEach { (k, name) -> GhostButton(name, selected = every == k) { every = k } }
        }
        FieldLabel(if (every == Every.WEEK) "On which days?" else "When?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (every == Every.WEEK) {
                (0L..6L).map { weekStart.plus(it) }.forEach { d ->
                    val on = d.value in weekdays
                    GhostButton(dayName(d), selected = on) { weekdays = if (on) weekdays - d.value else weekdays + d.value }
                }
            } else if (every == Every.MONTH) {
                GhostButton("On a date", selected = nth == 0) { nth = 0 }
                GhostButton("On a weekday", selected = nth > 0) { if (nth == 0) nth = 1 }
                if (nth == 0) Choice(ordinal(day), (1..31).toList(), ::ordinal) { day = it }
                else {
                    Choice(nths[nth - 1], (1..5).toList(), { nths[it - 1] }) { nth = it }
                    Choice(dayFull(nthDay), (1..7).toList(), ::dayFull) { nthDay = it }
                }
            } else {
                Choice(ordinal(day.coerceAtMost(longest)), (1..longest).toList(), ::ordinal) { day = it }
                Choice(Dates.monthName(month), (1..12).toList(), Dates::monthName) { month = it }
            }
        }
        if (every == Every.MONTH && nth == 0 && day > 28) Hint("In shorter months it lands on the last day.", Modifier.padding(top = 8.dp))
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CoralButton(if (old == null) "Add task" else "Save changes", enabled = ready, onClick = save)
            if (old != null) GhostButton("Cancel", onClick = done)
        }
    }
}

@Composable
private fun Choice(label: String, options: List<Int>, name: (Int) -> String, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        GhostButton("$label ▾") { open = true }
        DropdownMenu(open, { open = false }, Modifier.heightIn(max = 360.dp), containerColor = LocalPaper.current.bg) {
            options.forEach { o -> DropdownMenuItem({ Text(name(o), fontSize = 16.sp) }, { open = false; onPick(o) }) }
        }
    }
}
