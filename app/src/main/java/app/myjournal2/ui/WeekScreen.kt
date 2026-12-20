package app.myjournal2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myjournal2.Cursor
import app.myjournal2.JournalData
import app.myjournal2.JournalViewModel
import app.myjournal2.data.*
import java.time.LocalDate

@Composable
fun WeekScreen(vm: JournalViewModel, data: JournalData, cursor: Cursor, openDay: (LocalDate) -> Unit) {
    val monday = Dates.weekStart(cursor.day, data.calendar.weekStart)
    val week = Dates.key(monday)
    val days = (0L..6L).map { monday.plusDays(it) }
    val reset = data.resets[week] ?: WeekReset(week)
    Page { wide ->
        PeriodBar("Week of ${Dates.nice(monday)}", "Previous week", "Next week", { vm.moveDay(-7) }, { vm.moveDay(7) },
            badge = data.calendar.spot(monday).label.substringBeforeLast(" · Week"))
        BoxWithConstraints {
            val cols = if (maxWidth >= 700.dp) 7 else 2
            CardGrid(days.size, minWidth = 0.dp, gap = 8.dp, columns = cols) { i -> DayCard(data, days[i]) { openDay(days[i]) } }
        }
        Spacer(Modifier.height(28.dp))
        TwoPane(
            wide,
            left = {
                JCard(Modifier.fillMaxWidth()) {
                    Heading("Weekly reset")
                    Hint("A short checklist to clear the decks and start the week fresh. It resets every ${data.calendar.weekStart.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())}.", Modifier.padding(top = 4.dp, bottom = 6.dp))
                    data.resetSteps.forEachIndexed { i, step ->
                        CheckRow(Check(step, i in reset.done), { vm.tickReset(week, i, it) }, { vm.removeResetStep(i) }, "Remove step", confirmRemove = true)
                    }
                    AddRow("Add a reset step", "Add", Modifier.padding(top = 10.dp)) { vm.addResetStep(it) }
                }
            },
            right = {
                val focus = rememberAutosave(week, reset.focus) { vm.saveFocus(week, it) }
                JCard(Modifier.fillMaxWidth()) {
                    Heading("This week's focus")
                    FieldLabel("What matters most this week?")
                    JTextField(focus.text, focus.onChange, Modifier.fillMaxWidth(), placeholder = "My top 3 for the week…", singleLine = false, minLines = 5)
                    Text(focus.status, Modifier.heightIn(min = 20.dp).padding(top = 4.dp), color = LocalPaper.current.soft, fontSize = 14.sp)
                }
            },
        )
    }
}

@Composable
private fun DayCard(data: JournalData, d: LocalDate, onClick: () -> Unit) {
    val p = LocalPaper.current
    val k = Dates.key(d)
    val logs = data.logsOn(k)
    val tasks = logs.filter { it.type == LogType.TASK }
    val done = tasks.count { it.status == LogStatus.DONE }
    val events = logs.filter { it.type == LogType.EVENT }
    val journaled = data.entries[k]?.text?.isNotBlank() == true
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.fillMaxWidth().heightIn(min = 120.dp)
            .then(if (d == Dates.today()) Modifier.celestialBorder(p.coral, p.bg, p.coral, star = p.edge, radius = 14.dp) else Modifier.border(1.5.dp, p.edge, shape))
            .clip(shape).background(p.card)
            .clickable(onClick = onClick).padding(10.dp),
    ) {
        Text("${Dates.dayShort(d)} ${d.dayOfMonth}", style = Hand.h3.copy(fontSize = 24.sp, lineHeight = 26.sp), color = p.ink)
        @Composable fun small(s: String) = Text(s, color = p.soft, fontSize = 14.sp, lineHeight = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (tasks.isNotEmpty()) small("$done/${tasks.size} tasks done")
        events.forEach { small("○ ${it.text}") }
        if (journaled) small("✎ journaled")
        if (logs.isEmpty() && data.entries[k]?.hasContent != true) small("Free")
    }
}
