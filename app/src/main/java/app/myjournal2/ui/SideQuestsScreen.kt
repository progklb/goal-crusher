package app.myjournal2.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myjournal2.Cursor
import app.myjournal2.JournalData
import app.myjournal2.JournalViewModel
import app.myjournal2.data.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** 52 side quests: small (sometimes bigger) things I've always meant to do, about one a week. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SideQuestsScreen(vm: JournalViewModel, data: JournalData, cursor: Cursor, openLetters: () -> Unit) {
    val p = LocalPaper.current
    val year = cursor.questYear
    val today = Dates.today()
    val quests = data.questsIn(year)
    val bySlot = quests.associateBy { it.slot }
    val done = quests.count { it.done }
    var filter by remember { mutableStateOf<String?>(null) }
    Page { wide ->
        val thisYear = if (today.monthValue == 12) today.year + 1 else today.year
        PeriodBar("$year side quests", "Previous year", "Next year", { vm.moveQuestYear(-1) }, { vm.moveQuestYear(1) },
            extra = if (year == thisYear) null else ({ GhostButton("$thisYear") { vm.moveQuestYear(thisYear - year) } }))
        TwoPane(
            wide, leftWeight = 1f,
            left = {
                JCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        MoonProgress(done / Keepsakes.QUESTS.toFloat(), Modifier.size(72.dp))
                        Column {
                            Text("$done of ${Keepsakes.QUESTS} done", style = Hand.h3)
                            Hint("${quests.size} planned · about one a week")
                        }
                    }
                    Hint(
                        "Things you could wake up on a random Tuesday and just do. A handy guide: seven categories of seven, plus three bonus.",
                        Modifier.padding(top = 12.dp),
                    )
                }
            },
            right = {
                JCard(Modifier.fillMaxWidth()) {
                    Heading("Categories")
                    FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("All", filter == null) { filter = null }
                        Keepsakes.questCategories.forEach { c ->
                            val n = quests.count { it.category == c }
                            val goal = if (c == "Bonus") 3 else 7
                            Pill("$c $n/$goal", filter == c) { filter = if (filter == c) null else c }
                        }
                    }
                }
            },
        )
        Spacer(Modifier.height(18.dp))
        YearEnd(vm, year, quests, today)
        JCard(Modifier.fillMaxWidth()) {
            Heading(filter ?: "The list")
            Spacer(Modifier.height(8.dp))
            val slots = (1..Keepsakes.QUESTS).filter { s -> filter == null || bySlot[s]?.category == filter }
            if (slots.isEmpty()) EmptyText("No $filter quests yet. Pick a category for a quest, or tap an idea below.")
            val half = if (wide && filter == null) (slots.size + 1) / 2 else slots.size
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                listOf(slots.take(half), slots.drop(half)).filter { it.isNotEmpty() }.forEach { col ->
                    Column(Modifier.weight(1f)) {
                        col.forEach { s -> key(year, s) { QuestRow(vm, year, s, bySlot[s], wide, openLetters) } }
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Ideas(vm, year, quests)
    }
}

/** A moon that fills as quests get done: new moon at 0, full at 52. */
@Composable
private fun MoonProgress(fraction: Float, modifier: Modifier) {
    val p = LocalPaper.current
    Canvas(modifier.semantics { contentDescription = "${(fraction * 100).toInt()}% of side quests done" }) {
        val r = size.minDimension / 2 * 0.9f
        val c = center
        clipPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }) {
            drawCircle(p.pink, r, c)
            // Light sweeps in from the right; the shadow slides off to the left.
            drawCircle(p.coral, r, c)
            drawCircle(p.pink, r * 1.02f, Offset(c.x - 2f * r * fraction, c.y))
        }
        drawCircle(p.edge, r, c, style = Stroke(1.5.dp.toPx()))
        sparkle(Offset(c.x + r * 0.95f, c.y - r * 0.85f), r * 0.22f, p.star)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuestRow(vm: JournalViewModel, year: Int, slot: Int, q: SideQuest?, wide: Boolean, openLetters: () -> Unit) {
    val p = LocalPaper.current
    val text = rememberAutosave("$year-$slot-${q?.id}", q?.text.orEmpty()) { v -> vm.setQuest(year, slot, v) }
    var menu by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val suggestion = when {
        q != null || text.text.isNotEmpty() -> null
        slot == 1 -> Keepsakes.FIRST_QUEST
        slot == Keepsakes.QUESTS -> Keepsakes.LAST_QUEST
        else -> null
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                q?.done == true, { on -> q?.let { vm.tickQuest(it, on) } }, enabled = q != null && !q.carried,
                colors = CheckboxDefaults.colors(checkedColor = p.accentText, checkmarkColor = p.bg, uncheckedColor = p.soft),
                modifier = Modifier.semantics { contentDescription = "Quest $slot done" },
            )
            Text(if (q?.carried == true) ">" else "$slot", Modifier.width(30.dp), color = p.soft, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (q?.carried == true) {
                Text(q.text, Modifier.weight(1f).padding(vertical = 12.dp), color = p.soft, textDecoration = TextDecoration.LineThrough)
                Hint("moved to ${year + 1}")
            } else {
                JTextField(text.text, text.onChange, Modifier.weight(1f), placeholder = suggestion?.let { "Suggestion: $it" } ?: "Side quest…")
            }
        }
        if (suggestion != null) {
            Row(Modifier.padding(start = 78.dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                GhostButton("Use suggestion") { vm.setQuest(year, slot, suggestion, if (slot == 1) "Bonus" else "Bonus") }
                if (slot == 1) TextButton(openLetters) { Text("Go to letters →", color = p.accentText) }
            }
        }
        if (q != null && !q.carried) {
            Row(Modifier.padding(start = 78.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box {
                    TextButton({ menu = true }, Modifier.heightIn(min = 44.dp)) {
                        Text(q.category ?: "+ category", color = if (q.category == null) p.soft else p.accentText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(menu, { menu = false }, containerColor = p.bg) {
                        (Keepsakes.questCategories + listOf<String?>(null)).forEach { c ->
                            DropdownMenuItem({ Text(c ?: "No category") }, { menu = false; vm.changeQuest(q.id) { it.copy(category = c) } })
                        }
                    }
                }
                if (q.done) TextButton({ picking = true }, Modifier.heightIn(min = 44.dp)) {
                    Text("done ${q.doneOn?.let { Dates.nice(Dates.parse(it)) } ?: ""}", color = p.soft, fontSize = 14.sp)
                }
                Spacer(Modifier.weight(1f))
                TextButton({ vm.moveQuest(year, slot, -1) }, Modifier.size(44.dp).semantics { contentDescription = "Move quest $slot up" }, contentPadding = PaddingValues(0.dp)) { Text("↑", color = p.soft, fontSize = 18.sp) }
                TextButton({ vm.moveQuest(year, slot, 1) }, Modifier.size(44.dp).semantics { contentDescription = "Move quest $slot down" }, contentPadding = PaddingValues(0.dp)) { Text("↓", color = p.soft, fontSize = 18.sp) }
                RemoveButton("Delete quest $slot", confirm = true) { vm.letGoQuest(q) }
            }
        }
    }
    if (picking && q != null) {
        val state = rememberDatePickerState(initialSelectedDateMillis = (q.doneOn?.let { LocalDate.parse(it) } ?: Dates.today()).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let { ms -> vm.changeQuest(q.id) { it.copy(doneOn = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()) } }
                    picking = false
                }) { Text("Set date") }
            },
            dismissButton = { TextButton({ picking = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}

/** From December, and for past years: carry unfinished quests into next year, or let them go one by one. */
@Composable
private fun YearEnd(vm: JournalViewModel, year: Int, quests: List<SideQuest>, today: LocalDate) {
    val open = quests.filter { !it.done && !it.carried }
    val due = year < today.year || (year == today.year && today.monthValue == 12)
    if (!due || open.isEmpty()) return
    val p = LocalPaper.current
    JCard(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        Heading("Wrapping up $year")
        Hint(
            "${open.size} quest${if (open.size == 1) "" else "s"} still open. Carry them into ${year + 1}, or let go of any that don't spark joy any more (the × on each one).",
            Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CoralButton("Carry ${open.size} into ${year + 1}") { vm.carryQuests(year) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Ideas(vm: JournalViewModel, year: Int, quests: List<SideQuest>) {
    var cat by remember { mutableStateOf(Keepsakes.questCategories.first()) }
    val have = quests.map { it.text.lowercase() }.toSet()
    JCard(Modifier.fillMaxWidth()) {
        Heading("Need ideas?")
        Hint("Tap one to add it to the next free slot.", Modifier.padding(top = 4.dp, bottom = 10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Keepsakes.questCategories.forEach { c -> GhostButton(c, selected = cat == c) { cat = c } }
        }
        FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Keepsakes.questIdeas[cat].orEmpty().filter { it.lowercase() !in have }.forEach { idea ->
                Pill("+ $idea", false, dashed = true) { vm.addQuestIdea(year, idea, cat) }
            }
        }
    }
}
