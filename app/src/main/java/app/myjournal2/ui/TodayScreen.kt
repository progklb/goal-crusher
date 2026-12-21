package app.myjournal2.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myjournal2.Cursor
import app.myjournal2.JournalData
import app.myjournal2.JournalViewModel
import app.myjournal2.data.*

private val SYM = mapOf(LogType.TASK to "•", LogType.EVENT to "○", LogType.NOTE to "–")

private fun symbolFor(l: LogItem) = when {
    l.type != LogType.TASK -> SYM.getValue(l.type)
    l.status == LogStatus.DONE -> "×"
    l.status == LogStatus.MIGRATED -> ">"
    else -> "•"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(vm: JournalViewModel, data: JournalData, cursor: Cursor) {
    val p = LocalPaper.current
    val day = Dates.key(cursor.day)
    val isToday = cursor.day == Dates.today()
    val open = data.openTasksBefore(day)
    Page { wide ->
        PeriodBar(
            Dates.nice(cursor.day), "Previous day", "Next day", { vm.moveDay(-1) }, { vm.moveDay(1) },
            extra = if (isToday) null else ({ GhostButton("Today", onClick = vm::goToday) }),
            badge = data.calendar.spot(cursor.day).label,
        )
        if (isToday && open.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 16.dp).clip(RoundedCornerShape(12.dp)).background(p.pink).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val n = open.size
                Text("$n unfinished task${if (n > 1) "s" else ""} from earlier days.", Modifier.weight(1f), fontSize = 15.sp)
                CoralButton("Bring to today") { vm.bringToToday(day) }
            }
        }
        TwoPane(wide, left = { DailyLog(vm, data, cursor, day) }, right = { JournalPane(vm, data, day, cursor.day.dayOfMonth) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyLog(vm: JournalViewModel, data: JournalData, cursor: Cursor, day: String) {
    val p = LocalPaper.current
    val logs = data.logsOn(day)
    var text by remember(day) { mutableStateOf("") }
    val submit = { if (text.isNotBlank()) { vm.addLog(day, cursor.logType, text); text = "" } }
    JCard(Modifier.fillMaxWidth().animateContentSize()) {
        Heading("Daily log")
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LogType.all.forEach { t ->
                    GhostButton("${SYM[t]} $t", selected = cursor.logType == t) { vm.setLogType(t) }
                }
            }
            JTextField(
                text, { text = it }, Modifier.weight(1f).widthIn(min = 200.dp),
                placeholder = "Add a ${cursor.logType}…", imeAction = ImeAction.Done, onDone = submit,
            )
        }
        if (logs.isEmpty()) EmptyText("Nothing logged yet. Jot down what you need to do, what is happening, or anything on your mind.")
        logs.forEach { l -> LogRow(vm, l) }
        Hint("• task   × done   > moved on   ○ event   – note. Tap a dot to tick it off. ↻ repeats: × skips it for this day only.", Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun LogRow(vm: JournalViewModel, l: LogItem) {
    val p = LocalPaper.current
    val isTask = l.type == LogType.TASK
    val faded = l.status == LogStatus.DONE || l.status == LogStatus.MIGRATED
    Row(
        Modifier.fillMaxWidth().heightIn(min = 46.dp).drawBehind {
            drawLine(p.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val canToggle = isTask && l.status != LogStatus.MIGRATED
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                .then(if (canToggle) Modifier.clickable { vm.toggleTask(l) } else Modifier)
                .semantics { contentDescription = if (l.status == LogStatus.DONE) "Mark not done" else if (canToggle) "Mark done" else l.type },
            contentAlignment = Alignment.CenterStart,
        ) { Text(symbolFor(l), Modifier.padding(start = 6.dp), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = p.ink) }
        Text(
            if (l.id.startsWith(Repeat.ROW)) "${l.text}  ↻" else l.text, Modifier.weight(1f),
            color = if (faded) p.soft else p.ink,
            textDecoration = if (l.status == LogStatus.DONE) TextDecoration.LineThrough else null,
        )
        if (isTask && l.status == LogStatus.OPEN) {
            TextButton({ vm.migrateToTomorrow(l) }, Modifier.heightIn(min = 44.dp)) { Text("→ tomorrow", color = p.soft, fontSize = 14.sp) }
        }
        RemoveButton(if (l.id.startsWith(Repeat.ROW)) "Skip for this day" else "Delete") { vm.deleteLog(l) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalPane(vm: JournalViewModel, data: JournalData, day: String, dayOfMonth: Int) {
    val p = LocalPaper.current
    val e = data.entries[day] ?: Entry(day)
    val grateful = rememberAutosave(day, e.grateful) { v -> vm.saveEntry(day) { it.copy(grateful = v) } }
    val body = rememberAutosave(day, e.text) { v -> vm.saveEntry(day) { it.copy(text = v) } }
    JCard(Modifier.fillMaxWidth()) {
        Heading("Journal")
        FieldLabel("How are you feeling?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Content.moods.forEach { m ->
                Pill(m, e.mood == m) { vm.saveEntry(day) { it.copy(mood = if (it.mood == m) "" else m) } }
            }
        }
        FieldLabel("One thing I'm grateful for")
        JTextField(grateful.text, grateful.onChange, Modifier.fillMaxWidth())
        Text(Content.promptFor(dayOfMonth), Modifier.padding(top = 14.dp, bottom = 6.dp), style = Hand.prompt, color = p.accentText)
        JTextField(body.text, body.onChange, Modifier.fillMaxWidth(), placeholder = "Write as much or as little as you like…", singleLine = false, minLines = 9)
        Text(listOf(grateful.status, body.status).firstOrNull { it.isNotEmpty() } ?: "", Modifier.heightIn(min = 20.dp).padding(top = 4.dp), color = p.soft, fontSize = 14.sp)
    }
}
