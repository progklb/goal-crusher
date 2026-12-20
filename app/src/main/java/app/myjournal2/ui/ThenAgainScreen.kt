package app.myjournal2.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myjournal2.Cursor
import app.myjournal2.JournalData
import app.myjournal2.JournalViewModel
import app.myjournal2.LetterReminder
import app.myjournal2.data.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

// Then & Again (a yearly page of prompts answered on 1 January and again on 31 December) and letters to
// future me. Both live under the Year tab.
// ------------------------------------------------------------------ Then & Again

@Composable
fun ThenAgainPage(vm: JournalViewModel, data: JournalData, year: Int, wide: Boolean) {
    val p = LocalPaper.current
    val today = Dates.today()
    val saved = data.thenAgain[year]
    val rows = data.thenRows(year)
    var editing by remember(year) { mutableStateOf(false) }
    PeriodBar("Then & Again $year", "Previous year", "Next year", { vm.moveThenYear(-1) }, { vm.moveThenYear(1) },
        extra = if (year == today.year) null else ({ GhostButton("This year") { vm.moveThenYear(today.year - year) } }))

    // A nudge at the turn of the year.
    val banner = when {
        today.monthValue == 12 && today.dayOfMonth >= 26 && year == today.year -> "Time to fill in your Again column. Look back at what you wrote on 1 January."
        today.monthValue == 1 && today.dayOfMonth <= 7 && year == today.year -> "Time to start a new Then. Answer each prompt as things are right now."
        today.monthValue == 1 && today.dayOfMonth <= 7 && year == today.year - 1 && rows.any { it.again.isBlank() } -> "Still time to fill in last year's Again column."
        else -> null
    }
    if (banner != null) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 18.dp).clip(RoundedCornerShape(12.dp)).background(p.pink).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Moon(p.pink, p.accentText, size = 22.dp)
            Text(banner, fontWeight = FontWeight.Bold)
        }
    }
    Hint(
        "Answer each prompt on 1 January (Then), then again on 31 December (Again), and see how the year changed things.",
        Modifier.padding(bottom = 14.dp),
    )
    JCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Heading(if (editing) "Edit prompts" else "$year")
                val stamps = listOfNotNull(saved?.thenOn?.let { "Then started ${Dates.nice(Dates.parse(it))}" }, saved?.againOn?.let { "Again started ${Dates.nice(Dates.parse(it))}" })
                if (stamps.isNotEmpty() && !editing) Hint(stamps.joinToString(" · "), Modifier.padding(top = 2.dp))
            }
            GhostButton(if (editing) "Done" else "Edit prompts", selected = editing) { editing = !editing }
        }
        Spacer(Modifier.height(12.dp))
        if (editing) {
            PromptEditor(vm, year, rows)
        } else {
            if (wide) {
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    ColumnHead("Then", "1 January", Modifier.weight(1f))
                    Spacer(Modifier.width(220.dp))
                    ColumnHead("Again", "31 December", Modifier.weight(1f))
                }
            }
            rows.forEachIndexed { i, r ->
                val then = rememberAutosave("$year-$i-${r.prompt}-t", r.then) { v -> vm.setThen(year, i, r.prompt, then = v) }
                val again = rememberAutosave("$year-$i-${r.prompt}-a", r.again) { v -> vm.setThen(year, i, r.prompt, again = v) }
                if (wide) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        JTextField(then.text, then.onChange, Modifier.weight(1f).semantics { contentDescription = "${r.prompt}, then" })
                        Text(r.prompt, Modifier.width(220.dp).padding(horizontal = 12.dp), style = Hand.prompt.copy(fontSize = 21.sp, lineHeight = 23.sp), color = p.accentText, textAlign = TextAlign.Center)
                        JTextField(again.text, again.onChange, Modifier.weight(1f).semantics { contentDescription = "${r.prompt}, again" })
                    }
                } else {
                    Text(r.prompt, Modifier.padding(top = 14.dp, bottom = 4.dp), style = Hand.prompt.copy(fontSize = 21.sp), color = p.accentText)
                    JTextField(then.text, then.onChange, Modifier.fillMaxWidth(), placeholder = "Then (1 Jan)")
                    Spacer(Modifier.height(6.dp))
                    JTextField(again.text, again.onChange, Modifier.fillMaxWidth(), placeholder = "Again (31 Dec)")
                }
            }
        }
    }
}

@Composable
private fun ColumnHead(title: String, date: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = Hand.h3)
        Hint(date)
    }
}

@Composable
private fun PromptEditor(vm: JournalViewModel, year: Int, rows: List<ThenRow>) {
    Hint("Changes apply to $year. Next year starts with this year's prompts.", Modifier.padding(bottom = 8.dp))
    rows.forEachIndexed { i, r ->
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(r.prompt, Modifier.weight(1f))
            GhostButton("↑", description = "Move ${r.prompt} up") { if (i > 0) vm.changeThen(year) { it.toMutableList().apply { add(i - 1, removeAt(i)) } } }
            Spacer(Modifier.width(6.dp))
            GhostButton("↓", description = "Move ${r.prompt} down") { if (i < rows.size - 1) vm.changeThen(year) { it.toMutableList().apply { add(i + 1, removeAt(i)) } } }
            RemoveButton("Remove ${r.prompt}", confirm = r.then.isNotBlank() || r.again.isNotBlank()) {
                vm.changeThen(year) { l -> l.filterIndexed { j, x -> !(j == i && x.prompt == r.prompt) } }
            }
        }
    }
    AddRow("Add a prompt", "Add", Modifier.padding(top = 10.dp)) { t -> vm.changeThen(year) { it + ThenRow(t) } }
}

// ------------------------------------------------------------------ Letters to future me

@Composable
fun LettersPage(vm: JournalViewModel, data: JournalData, wide: Boolean) {
    val today = Dates.today()
    val drafts = data.letters.filter { it.sealedAt == null }
    val sealed = data.letters.filter { it.sealedAt != null && today.isBefore(LocalDate.parse(it.openOn)) }
    val opened = data.letters.filter { it.sealedAt != null && !today.isBefore(LocalDate.parse(it.openOn)) }
    Text("Letter to future me", style = Hand.h2)
    PhaseDivider(Modifier.padding(start = 4.dp, top = 2.dp, bottom = 10.dp))
    Hint("Write to yourself, seal it, and it stays closed until its opening day. Not even you can peek.", Modifier.padding(bottom = 18.dp))

    opened.sortedByDescending { it.openOn }.forEach { l -> OpenedLetter(l); Spacer(Modifier.height(18.dp)) }
    if (sealed.isNotEmpty()) {
        CardGrid(sealed.size, minWidth = 360.dp, stretch = true) { i -> Envelope(sealed[i], today) }
        Spacer(Modifier.height(18.dp))
    }
    drafts.forEach { l -> key(l.id) { Draft(vm, l, wide) }; Spacer(Modifier.height(18.dp)) }
    if (drafts.isEmpty()) {
        JCard(Modifier.fillMaxWidth()) {
            Heading(if (sealed.isEmpty() && opened.isEmpty()) "Your first letter" else "Another letter")
            Hint("It opens on 31 December ${today.year + 1} unless you choose another day.", Modifier.padding(top = 4.dp, bottom = 12.dp))
            CoralButton("Write a letter") { vm.newLetter() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Draft(vm: JournalViewModel, l: Letter, wide: Boolean) {
    val p = LocalPaper.current
    val context = LocalContext.current
    val text = rememberAutosave(l.id, l.text) { vm.saveLetter(l.id, text = it) }
    val openOn = LocalDate.parse(l.openOn)
    var picking by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { /* works either way */ }
    JCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Heading("Dear future me…", Modifier.weight(1f))
            RemoveButton("Throw away this draft", confirm = true) { vm.deleteDraft(l) }
        }
        TwoPane(
            wide, leftWeight = 0.55f,
            left = {
                FieldLabel("Things you might write about")
                Keepsakes.letterPrompts.forEach { Text("✦  $it", Modifier.padding(vertical = 3.dp), color = p.soft) }
                FieldLabel("Opens on")
                GhostButton("${Dates.nice(openOn)} ${openOn.year}") { picking = true }
            },
            right = {
                JTextField(text.text, text.onChange, Modifier.fillMaxWidth().padding(top = 12.dp), singleLine = false, minLines = 12, placeholder = "Dear future me,")
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text.status.ifEmpty { "Draft saves as you type" }, Modifier.weight(1f), color = p.soft, fontSize = 14.sp)
                    CoralButton("Seal letter", enabled = text.text.isNotBlank()) { confirming = true }
                }
            },
        )
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Seal this letter?", style = Hand.h3) },
            text = { Text("Once it's sealed you can't read or change it until ${Dates.nice(openOn)} ${openOn.year}. There's no way to open it early.") },
            confirmButton = {
                TextButton({
                    confirming = false
                    vm.sealLetter(l.id, text.text)
                    if (Build.VERSION.SDK_INT >= 33 && !LetterReminder.canNotify(context)) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) { Text("Seal it", color = p.accentText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton({ confirming = false }) { Text("Keep writing", color = p.ink) } },
            containerColor = p.bg,
        )
    }
    if (picking) {
        val tomorrow = Dates.today().plusDays(1)
        val state = rememberDatePickerState(
            initialSelectedDateMillis = openOn.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isBefore(tomorrow)
                override fun isSelectableYear(year: Int) = year >= tomorrow.year
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let { vm.saveLetter(l.id, openOn = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    picking = false
                }) { Text("Set date") }
            },
            dismissButton = { TextButton({ picking = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}

/** A sealed letter: an envelope with a moon wax seal, its opening day and a countdown. Never its words. */
@Composable
private fun Envelope(l: Letter, today: LocalDate) {
    val p = LocalPaper.current
    val openOn = LocalDate.parse(l.openOn)
    val days = ChronoUnit.DAYS.between(today, openOn)
    JCard(Modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(150.dp).semantics { contentDescription = "Sealed letter from ${l.writtenYear}" }) {
            val w = size.width.coerceAtMost(size.height * 1.7f)
            val left = (size.width - w) / 2
            val h = size.height
            val stroke = 1.6.dp.toPx()
            drawRoundRect(p.pink, Offset(left, 0f), Size(w, h), CornerRadius(10.dp.toPx()))
            drawRoundRect(p.edge, Offset(left, 0f), Size(w, h), CornerRadius(10.dp.toPx()), style = Stroke(stroke))
            // lower flaps, then the top flap folding down to the seal
            val mid = Offset(left + w / 2, h * 0.58f)
            drawPath(Path().apply { moveTo(left, h); lineTo(mid.x, h * 0.5f); lineTo(left + w, h) }, p.edge, style = Stroke(stroke))
            val flap = Path().apply { moveTo(left, 0f); lineTo(mid.x, mid.y); lineTo(left + w, 0f); close() }
            drawPath(flap, p.bg)
            drawPath(flap, p.edge, style = Stroke(stroke))
            // a few stars on the paper
            listOf(0.12f to 0.75f, 0.86f to 0.7f, 0.22f to 0.9f, 0.78f to 0.9f).forEachIndexed { i, (x, y) ->
                sparkle(Offset(left + w * x, h * y), (if (i % 2 == 0) 6 else 4).dp.toPx(), p.star)
            }
            // wax seal with a crescent
            val r = 24.dp.toPx()
            drawCircle(p.coral, r * 1.08f, mid)
            drawCircle(p.accentText, r, mid)
            crescent(Offset(mid.x - r * 0.08f, mid.y + r * 0.05f), r * 0.55f, p.bg, p.accentText)
        }
        Text("Opens ${Dates.nice(openOn)} ${openOn.year}", Modifier.fillMaxWidth().padding(top = 14.dp), style = Hand.h3, textAlign = TextAlign.Center)
        Text(
            if (days == 1L) "1 day to go" else "$days days to go",
            Modifier.fillMaxWidth(), color = p.accentText, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        Hint(
            "Written in ${l.writtenYear} · sealed ${l.sealedAt?.let { Dates.nice(Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate()) }}",
            Modifier.fillMaxWidth().padding(top = 4.dp),
        )
    }
}

@Composable
private fun OpenedLetter(l: Letter) {
    val p = LocalPaper.current
    JCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Moon(p.bg, p.accentText, size = 24.dp)
            Heading("From me in ${l.writtenYear}")
        }
        Hint("Opened ${Dates.nice(LocalDate.parse(l.openOn))} ${LocalDate.parse(l.openOn).year}", Modifier.padding(top = 2.dp, bottom = 10.dp))
        Text(l.text, style = Hand.prompt.copy(fontSize = 24.sp, lineHeight = 32.sp), color = p.ink)
    }
}
