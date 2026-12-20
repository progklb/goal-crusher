package app.myjournal2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myjournal2.Cursor
import app.myjournal2.JournalData
import app.myjournal2.JournalViewModel
import app.myjournal2.data.Dates
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YearScreen(vm: JournalViewModel, data: JournalData, cursor: Cursor, openDay: (LocalDate) -> Unit) {
    val p = LocalPaper.current
    val logged = remember(data.logs) { data.logs.mapTo(HashSet()) { it.date } }
    val journaled = remember(data.entries) { data.entries.values.filter { it.hasContent }.mapTo(HashSet()) { it.date } }
    Page { _ ->
        PeriodBar("${cursor.year} at a glance", "Previous year", "Next year", { vm.moveYear(-1) }, { vm.moveYear(1) })
        FlowRow(Modifier.padding(top = 0.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(p.coral, "Journaled"); Legend(p.pink, "Logged something")
            Hint("Tap a day to open it")
        }
        CardGrid(12, minWidth = 220.dp) { i ->
            val m = YearMonth.of(cursor.year, i + 1)
            JCard(Modifier.fillMaxWidth(), padding = 14.dp) {
                Heading(Dates.monthName(i + 1), Modifier.padding(bottom = 4.dp), style = Hand.h3.copy(fontSize = 26.sp))
                MonthGrid(m, logged, journaled, data.calendar.weekStart, openDay)
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Spacer(Modifier.width(6.dp))
        Hint(label)
    }
}

@Composable
private fun MonthGrid(m: YearMonth, logged: Set<String>, journaled: Set<String>, weekStart: java.time.DayOfWeek, openDay: (LocalDate) -> Unit) {
    val p = LocalPaper.current
    val today = Dates.today()
    val cells: List<LocalDate?> = List(Dates.leadingBlanks(m, weekStart)) { null } + Dates.daysIn(m)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            (0L..6L).map { weekStart.plus(it).getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault()) }.forEach {
                Text(it, Modifier.weight(1f), fontSize = 12.sp, color = p.soft, textAlign = TextAlign.Center)
            }
        }
        cells.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (c in 0 until 7) {
                    val d = week.getOrNull(c)
                    if (d == null) Spacer(Modifier.weight(1f).height(30.dp))
                    else {
                        val k = Dates.key(d)
                        val j = k in journaled
                        val l = k in logged
                        val shape = RoundedCornerShape(6.dp)
                        Box(
                            Modifier.weight(1f).height(30.dp).clip(shape)
                                .background(if (j) p.coral else if (l) p.pink else p.card)
                                .border(if (d == today) 2.dp else 1.dp, if (d == today) p.today else if (j) p.accentText else p.line, shape)
                                .clickable { openDay(d) }
                                .semantics { contentDescription = Dates.nice(d) },
                            contentAlignment = Alignment.Center,
                        ) { Text("${d.dayOfMonth}", fontSize = 12.sp, color = if (j) p.onAccent else p.ink) }
                    }
                }
            }
        }
    }
}
