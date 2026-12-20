package app.myjournal2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myjournal2.Cursor
import app.myjournal2.JournalData
import app.myjournal2.JournalViewModel
import app.myjournal2.data.Dates

@Composable
fun HabitsScreen(vm: JournalViewModel, data: JournalData, cursor: Cursor) {
    val p = LocalPaper.current
    val m = cursor.month
    val days = Dates.daysIn(m)
    val today = Dates.today()
    Page { _ ->
        PeriodBar("Habits in ${Dates.monthName(m.monthValue)} ${m.year}", "Previous month", "Next month", { vm.moveMonth(-1) }, { vm.moveMonth(1) })
        JCard(Modifier.fillMaxWidth()) {
            if (data.habits.isEmpty()) EmptyText("No habits yet. Start with one or two you really want to keep.")
            else BoxWithConstraints(Modifier.fillMaxWidth()) {
                // Cells grow to fill a wide screen, down to a 26dp minimum (then the grid scrolls sideways).
                val nameW = if (maxWidth >= 700.dp) 160.dp else 120.dp
                val trailing = 48.dp
                val cell = ((maxWidth - nameW - trailing) / days.size - 2.dp).coerceIn(26.dp, 40.dp)
                val scroll = rememberScrollState()
                val density = LocalDensity.current.density
                // On a narrow screen, start with today in view.
                LaunchedEffect(m) {
                    val i = days.indexOf(today)
                    if (i > 0) scroll.scrollTo(((cell + 2.dp).value * density * (i - 3)).toInt().coerceAtLeast(0))
                }
                Row {
                    // Names stay put while the days scroll.
                    Column {
                        Box(Modifier.height(24.dp))
                        data.habits.forEach { h ->
                            val count = days.count { Dates.key(it) in h.days }
                            Row(Modifier.width(nameW).height(cell + 4.dp).padding(end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(h.name, Modifier.weight(1f, fill = false), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(" $count", color = p.soft, fontSize = 14.sp)
                            }
                        }
                    }
                    Row(Modifier.weight(1f).horizontalScroll(scroll)) {
                        Column {
                            Row { days.forEach { Text("${it.dayOfMonth}", Modifier.width(cell + 2.dp).height(24.dp), fontSize = 13.sp, color = p.soft, textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
                            data.habits.forEach { h ->
                                Row(Modifier.height(cell + 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    days.forEach { d ->
                                        val k = Dates.key(d)
                                        val on = k in h.days
                                        val shape = RoundedCornerShape(6.dp)
                                        Box(
                                            Modifier.padding(1.dp).size(cell, cell).clip(shape)
                                                .background(if (on) p.coral else p.card)
                                                .border(if (d == today) 2.dp else 1.dp, if (d == today) p.today else if (on) p.accentText else p.line, shape)
                                                .clickable(role = Role.Checkbox) { vm.toggleHabit(h, k) }
                                                .semantics { contentDescription = "${h.name} on ${Dates.nice(d)}"; stateDescription = if (on) "Done" else "Not done" },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Column {
                        Box(Modifier.height(24.dp))
                        data.habits.forEach { h -> Box(Modifier.height(cell + 4.dp), contentAlignment = Alignment.Center) { RemoveButton("Delete habit", confirm = true) { vm.deleteHabit(h) } } }
                    }
                }
            }
            AddRow("New habit, e.g. Drink water, Read 10 pages", "Add habit", Modifier.padding(top = 14.dp), primary = true) { vm.addHabit(it) }
        }
    }
}
