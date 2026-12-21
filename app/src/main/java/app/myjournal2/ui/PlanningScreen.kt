package app.myjournal2.ui

import androidx.compose.animation.animateContentSize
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myjournal2.Cursor
import app.myjournal2.JournalData
import app.myjournal2.JournalViewModel
import app.myjournal2.PlanPage
import app.myjournal2.data.*
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Jess's cyclic planning: a year map, then quarter, cycle and reset-week pages. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanningScreen(vm: JournalViewModel, data: JournalData, cursor: Cursor) {
    val at = vm.planAt(data, cursor)
    // Keyed, so each page opens at its top.
    key(cursor.planPage) { Page { wide ->
        FlowRow(Modifier.padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PlanPage.entries.forEach { pg -> GhostButton(pg.label, selected = cursor.planPage == pg) { vm.openPlan(pg) } }
        }
        when (cursor.planPage) {
            PlanPage.Year -> YearMap(vm, data, at)
            PlanPage.Goals -> GoalsPage(vm, data, wide)
            PlanPage.Repeating -> RepeatingPage(vm, data, wide)
            PlanPage.Quarter -> QuarterPage(vm, data, at, wide)
            PlanPage.Cycle -> CyclePage(vm, data, at, wide)
            PlanPage.Reset -> ResetPage(vm, data, at, wide)
        }
    } }
}

/** A small rounded tag like "Q1 · Cycle 2 · Week 3", used on Today and Week too. */
@Composable
fun SpotChip(text: String, modifier: Modifier = Modifier) {
    val p = LocalPaper.current
    Text(
        text, modifier.clip(RoundedCornerShape(50)).background(p.pink).padding(horizontal = 12.dp, vertical = 4.dp),
        fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.ink,
    )
}

// ------------------------------------------------------------------ Year map

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YearMap(vm: JournalViewModel, data: JournalData, at: Triple<Int, Int, Int>) {
    val p = LocalPaper.current
    val cal = data.calendar
    val year = at.first
    val today = Dates.today()
    val here = cal.spot(today)
    PeriodBar("$year cycle year", "Previous year", "Next year", { vm.movePlanYear(-1) }, { vm.movePlanYear(1) },
        extra = if (year == here.year) null else ({ GhostButton("This year") { vm.planToday() } }))
    JCard(Modifier.fillMaxWidth()) {
        Heading("You are here")
        val pct = if (here.cycle == null) "" else " (${(here.week + 1) * 25}%)"
        Text("${here.year} · ${here.label}$pct", Modifier.padding(top = 6.dp), style = Hand.prompt, color = p.accentText)
        Hint(
            if (here.cycle == null) "A week to rest, clear space and get ready for the next quarter."
            else "Cycle ${here.cycle + 1} runs ${Dates.range(cal.cycleStart(here.year, here.quarter, here.cycle), cal.cycleEnd(here.year, here.quarter, here.cycle))}. Each week is a quarter of the cycle.",
            Modifier.padding(top = 4.dp),
        )
    }
    Spacer(Modifier.height(18.dp))
    (0..3).forEach { q ->
        QuarterStrip(vm, cal, year, q, here)
        Spacer(Modifier.height(14.dp))
    }
    Spacer(Modifier.height(8.dp))
    CycleSettings(vm, cal, year)
}

@Composable
private fun QuarterStrip(vm: JournalViewModel, cal: CycleCalendar, year: Int, q: Int, here: CycleCalendar.Spot) {
    val p = LocalPaper.current
    JCard(Modifier.fillMaxWidth(), padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Heading("Q${q + 1}", Modifier.clickable { vm.openPlan(PlanPage.Quarter, Triple(year, q, 0)) })
            Spacer(Modifier.width(10.dp))
            Hint(Dates.range(cal.quarterStart(year, q), cal.quarterEnd(year, q)), Modifier.weight(1f))
            TextButton({ vm.openPlan(PlanPage.Quarter, Triple(year, q, 0)) }) { Text("Plan quarter →", color = p.accentText) }
        }
        Spacer(Modifier.height(8.dp))
        val resetWeeks = if (q == 3) cal.weeksIn(year) - 51 else 1
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0..2).forEach { c ->
                val isHere = here.year == year && here.quarter == q && here.cycle == c
                Block(
                    Modifier.weight(4f), isHere,
                    "Cycle ${c + 1}", Dates.range(cal.cycleStart(year, q, c), cal.cycleEnd(year, q, c)),
                    weeks = 4, hereWeek = if (isHere) here.week else null,
                ) { vm.openPlan(PlanPage.Cycle, Triple(year, q, c)) }
            }
            val isHere = here.year == year && here.quarter == q && here.cycle == null
            // A little wider than one week, so its label fits on a phone.
            Block(Modifier.weight(resetWeeks + 0.8f), isHere, "Reset", if (resetWeeks > 1) "2 wks" else "", weeks = resetWeeks, hereWeek = if (isHere) here.week else null, compact = true) {
                vm.openPlan(PlanPage.Reset, Triple(year, q, 2))
            }
        }
    }
}

/** One cycle (or reset) on the year map: name, dates and a tick per week, today's week lit. */
@Composable
private fun Block(
    modifier: Modifier, here: Boolean, title: String, dates: String, weeks: Int, hereWeek: Int?, compact: Boolean = false, onClick: () -> Unit,
) {
    val p = LocalPaper.current
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier.fillMaxHeight().heightIn(min = 64.dp).clip(shape)
            .background(if (here) p.pink else p.card)
            .border(if (here) 2.dp else 1.dp, if (here) p.accentText else p.edge, shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "$title $dates" + if (here) ", you are here" else "" }
            .padding(horizontal = if (compact) 4.dp else 10.dp, vertical = 8.dp),
        horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = if (compact) 12.sp else 15.sp, maxLines = 1, overflow = TextOverflow.Clip)
        if (!compact && dates.isNotEmpty()) Text(dates, fontSize = 13.sp, color = p.soft, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.weight(1f).heightIn(min = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(weeks) { w ->
                Box(
                    Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                        .background(if (hereWeek != null && w <= hereWeek) p.coral else p.line),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CycleSettings(vm: JournalViewModel, cal: CycleCalendar, year: Int) {
    var picking by remember { mutableStateOf(false) }
    JCard(Modifier.fillMaxWidth()) {
        Heading("Cycle settings")
        FieldLabel("My week starts on")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton("Monday", selected = cal.weekStart == DayOfWeek.MONDAY) { vm.setWeekStart(DayOfWeek.MONDAY) }
            GhostButton("Sunday", selected = cal.weekStart == DayOfWeek.SUNDAY) { vm.setWeekStart(DayOfWeek.SUNDAY) }
        }
        FieldLabel("First cycle of $year starts")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton(Dates.nice(cal.yearStart(year)) + " ${cal.yearStart(year).year}") { picking = true }
            if (year in cal.yearStarts) GhostButton("Use the default (${Dates.short(cal.defaultStart(year))})") { vm.setYearStart(year, null) }
        }
        Hint(
            "Each quarter is three 4-week cycles and a reset week: 13 weeks, 52 in a year. " +
                (if (cal.weeksIn(year) > 52) "This year has a 53rd week, so Q4 gets a two-week reset. " else "") +
                "Picking a date moves it back to the start of its week.",
            Modifier.padding(top = 10.dp),
        )
    }
    if (picking) {
        val state = rememberDatePickerState(initialSelectedDateMillis = cal.yearStart(year).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let { vm.setYearStart(year, Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    picking = false
                }) { Text("Set start") }
            },
            dismissButton = { TextButton({ picking = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}

// ------------------------------------------------------------------ Quarter

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuarterPage(vm: JournalViewModel, data: JournalData, at: Triple<Int, Int, Int>, wide: Boolean) {
    val p = LocalPaper.current
    val cal = data.calendar
    val (y, q) = at
    val key = CycleCalendar.quarterKey(y, q)
    val plan = data.quarterPlans[key] ?: QuarterPlan(key)
    val goals = data.goalsIn(key)
    val (py, pq) = CycleCalendar.shiftQuarter(y, q, -1)
    PeriodBar("Q${q + 1} $y", "Previous quarter", "Next quarter", { vm.movePlanQuarter(-1) }, { vm.movePlanQuarter(1) })
    Hint(Dates.range(cal.quarterStart(y, q), cal.quarterEnd(y, q)) + " · three cycles and a reset week", Modifier.padding(start = 52.dp, bottom = 18.dp).offset(y = (-12).dp))
    // This quarter's plan first: intention, then focuses. The look back sits underneath.
    TwoPane(
        wide, leftWeight = 0.8f, gap = 18.dp,
        left = {
            val word = rememberAutosave("$key-word", plan.word) { v -> vm.saveQuarterPlan(key) { it.copy(word = v) } }
            JCard(Modifier.fillMaxWidth()) {
                Heading("Intention")
                FieldLabel("A word or intention for this quarter")
                JTextField(word.text, word.onChange, Modifier.fillMaxWidth(), placeholder = "e.g. Steady, Bloom, Lighter")
            }
            if (wide) { Spacer(Modifier.height(18.dp)); NewFocus(goals.size) { t, w -> vm.addGoal(key, t, w) } }
        },
        right = {
            Heading("Focuses", style = Hand.h2)
            Hint("Two or three gentle, realistic goals for this quarter, with a planned outcome for each cycle.", Modifier.padding(top = 4.dp, bottom = 14.dp))
            if (goals.isEmpty()) EmptyText("No focuses for this quarter yet.")
            goals.forEach { g -> key(g.id) { FocusCard(vm, g, y, q, cal) }; Spacer(Modifier.height(18.dp)) }
            // On a phone the focuses come straight after the intention, and adding one comes last.
            if (!wide) NewFocus(goals.size) { t, w -> vm.addGoal(key, t, w) }
        },
    )
    Spacer(Modifier.height(18.dp))
    TwoPane(
        wide,
        left = {
            JCard(Modifier.fillMaxWidth()) {
                Heading("Life check-in")
                Hint("How is each part of life feeling, out of 10?", Modifier.padding(top = 4.dp, bottom = 6.dp))
                Content.lifeAreas.forEach { area ->
                    val stored = plan.areas[area] ?: 0
                    // Slide locally, save once on release.
                    var local by remember(key, area, stored) { mutableFloatStateOf(stored.toFloat()) }
                    val v = local.toInt()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(area, Modifier.width(112.dp), fontSize = 15.sp)
                        Slider(
                            value = local, onValueChange = { local = it },
                            onValueChangeFinished = { vm.saveQuarterPlan(key) { it.copy(areas = it.areas + (area to local.toInt())) } },
                            valueRange = 0f..10f, steps = 9, modifier = Modifier.weight(1f).semantics { contentDescription = "$area score" },
                            colors = SliderDefaults.colors(thumbColor = p.accentText, activeTrackColor = p.coral, inactiveTrackColor = p.pink, activeTickColor = p.onAccent.copy(alpha = 0.3f), inactiveTickColor = p.soft.copy(alpha = 0.4f)),
                        )
                        Text(if (v == 0) "–" else "$v", Modifier.width(28.dp), textAlign = TextAlign.End, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            JCard(Modifier.fillMaxWidth()) {
                Heading("Key dates")
                plan.dates.forEachIndexed { i, d ->
                    CheckRow(d, { on -> vm.saveQuarterPlan(key) { x -> x.copy(dates = x.dates.mapIndexed { j, c -> if (j == i) c.copy(done = on) else c }) } },
                        { vm.saveQuarterPlan(key) { x -> x.copy(dates = x.dates.filterIndexed { j, _ -> j != i }) } })
                }
                AddRow("e.g. 12 Feb – Sam's birthday", "Add", Modifier.padding(top = 8.dp)) { t -> vm.saveQuarterPlan(key) { it.copy(dates = it.dates + Check(t)) } }
            }
        },
        right = {
            JCard(Modifier.fillMaxWidth()) {
                Heading("Looking back at Q${pq + 1} $py")
                Hint("A seasonal reflection before you plan.", Modifier.padding(top = 4.dp))
                listOf(
                    Triple("What went well?", plan.wentWell) { v: String -> { x: QuarterPlan -> x.copy(wentWell = v) } },
                    Triple("What was hard?", plan.hard) { v: String -> { x: QuarterPlan -> x.copy(hard = v) } },
                    Triple("What did I learn?", plan.learned) { v: String -> { x: QuarterPlan -> x.copy(learned = v) } },
                    Triple("What do I want more of, and less of?", plan.moreLess) { v: String -> { x: QuarterPlan -> x.copy(moreLess = v) } },
                    Triple("What am I letting go of?", plan.letGo) { v: String -> { x: QuarterPlan -> x.copy(letGo = v) } },
                ).forEachIndexed { i, (label, stored, set) ->
                    val a = rememberAutosave("$key-r$i", stored) { v -> vm.saveQuarterPlan(key, set(v)) }
                    FieldLabel(label)
                    JTextField(a.text, a.onChange, Modifier.fillMaxWidth(), singleLine = false, minLines = 2)
                }
            }
        },
    )
}

@Composable
private fun NewFocus(count: Int, onAdd: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var why by remember { mutableStateOf("") }
    val add = { if (title.isNotBlank()) { onAdd(title, why); title = ""; why = "" } }
    JCard(Modifier.fillMaxWidth()) {
        Heading("New focus")
        FieldLabel("What do you want to focus on this quarter?")
        JTextField(title, { title = it }, Modifier.fillMaxWidth(), placeholder = "e.g. Finish the garden makeover")
        FieldLabel("Why does it matter to you?")
        JTextField(why, { why = it }, Modifier.fillMaxWidth(), placeholder = "Your reason keeps you going when motivation dips", onDone = add)
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CoralButton("Add focus", enabled = title.isNotBlank(), onClick = add)
            Hint(if (count >= 3) "You already have $count. Keeping it to three leaves room to breathe." else "Two or three is plenty.")
        }
    }
}

@Composable
private fun FocusCard(vm: JournalViewModel, g: Goal, y: Int, q: Int, cal: CycleCalendar) {
    val p = LocalPaper.current
    val n = g.steps.size
    val done = g.steps.count { it.done }
    JCard(Modifier.fillMaxWidth().animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DoneBox(vm, g)
            Heading(g.title, Modifier.weight(1f))
            RemoveButton("Delete focus", confirm = true) { vm.deleteGoal(g) }
        }
        if (g.why.isNotBlank()) Text(g.why, Modifier.padding(top = 6.dp), color = p.soft, fontStyle = FontStyle.Italic)
        FinishByButton(g, cal, Modifier.padding(top = 8.dp)) { quarter, cycle -> vm.changeGoal(g.id) { it.copy(quarter = quarter, cycle = cycle) } }
        (0..(g.cycle ?: 2)).forEach { c ->
            val o = rememberAutosave("${g.id}-o$c", g.outcomes.getOrElse(c) { "" }) { v -> vm.setOutcome(g.id, c, v) }
            FieldLabel("Cycle ${c + 1} outcome · ${Dates.range(cal.cycleStart(y, q, c), cal.cycleEnd(y, q, c))}")
            JTextField(o.text, o.onChange, Modifier.fillMaxWidth(), placeholder = "By the end of this cycle…")
        }
        FieldLabel("Steps")
        ProgressBar(if (n == 0) 0f else done / n.toFloat(), Modifier.padding(bottom = 6.dp))
        Hint("$done of $n steps done", Modifier.padding(bottom = 4.dp))
        g.steps.forEachIndexed { i, s ->
            CheckRow(
                s,
                { on -> vm.changeGoal(g.id) { x -> x.copy(steps = x.steps.mapIndexed { j, st -> if (j == i) st.copy(done = on) else st }) } },
                { vm.changeGoal(g.id) { x -> x.copy(steps = x.steps.filterIndexed { j, _ -> j != i }) } },
                "Remove step",
            )
        }
        AddRow("Add a step", "Add", Modifier.padding(top = 8.dp)) { t -> vm.changeGoal(g.id) { it.copy(steps = it.steps + Check(t)) } }
    }
}

// ------------------------------------------------------------------ Cycle

@Composable
private fun CyclePage(vm: JournalViewModel, data: JournalData, at: Triple<Int, Int, Int>, wide: Boolean) {
    val p = LocalPaper.current
    val cal = data.calendar
    val (y, q, c) = at
    val key = CycleCalendar.cycleKey(y, q, c)
    val plan = data.cyclePlans[key] ?: CyclePlan(key)
    // A goal to finish by an earlier cycle has no place in this one.
    val goals = data.goalsIn(CycleCalendar.quarterKey(y, q)).filter { it.cycle == null || it.cycle >= c }.sortedBy { it.cycle != c }
    val today = Dates.today()
    val start = cal.cycleStart(y, q, c)
    val end = cal.cycleEnd(y, q, c)
    // How far through the cycle today is, in weeks: -1 before it starts, 4 once it's over.
    val weekNow = when {
        today.isBefore(start) -> -1
        today.isAfter(end) -> 4
        else -> ((today.toEpochDay() - start.toEpochDay()) / 7).toInt()
    }
    PeriodBar("Q${q + 1} · Cycle ${c + 1}", "Previous cycle", "Next cycle", { vm.movePlanCycle(-1) }, { vm.movePlanCycle(1) })
    Row(Modifier.fillMaxWidth().padding(bottom = 18.dp).offset(y = (-8).dp), verticalAlignment = Alignment.CenterVertically) {
        Hint("$y · ${Dates.range(start, end)}", Modifier.padding(start = 52.dp, end = 20.dp))
        Row(Modifier.weight(1f).widthIn(max = 420.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (0..3).forEach { w ->
                Box(
                    Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp))
                        .background(if (w < weekNow) p.coral else if (w == weekNow) p.accentText else p.pink)
                        .semantics { contentDescription = "Week ${w + 1}" + if (w == weekNow) ", this week" else "" },
                )
            }
        }
    }
    if (goals.isEmpty()) {
        JCard(Modifier.fillMaxWidth()) {
            EmptyText("No focuses for this cycle yet. Add two or three on the Quarter page, then break them into weekly checkpoints here.")
            GhostButton("Go to Quarter") { vm.openPlan(PlanPage.Quarter) }
        }
    }
    CardGrid(goals.size, minWidth = 380.dp, stretch = true) { i ->
        val g = goals[i]
        key(g.id) {
            val pts = (plan.checkpoints[g.id].orEmpty() + List(4) { Check("") }).take(4)
            JCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DoneBox(vm, g)
                    Heading(g.title, Modifier.weight(1f))
                }
                if (g.cycle == c) Text("To finish this cycle", color = p.accentText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                val o = rememberAutosave("${g.id}-o$c", g.outcomes.getOrElse(c) { "" }) { v -> vm.setOutcome(g.id, c, v) }
                FieldLabel("This cycle's outcome")
                JTextField(o.text, o.onChange, Modifier.fillMaxWidth(), placeholder = "By the end of this cycle…")
                FieldLabel("Weekly checkpoints")
                pts.forEachIndexed { w, pt ->
                    val t = rememberAutosave("$key-${g.id}-$w", pt.text) { v -> vm.setCheckpoint(key, g.id, w) { it.copy(text = v) } }
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(pt.done, { on -> vm.setCheckpoint(key, g.id, w) { it.copy(done = on) } },
                            colors = CheckboxDefaults.colors(checkedColor = p.accentText, checkmarkColor = p.bg, uncheckedColor = p.soft),
                            modifier = Modifier.semantics { contentDescription = "Week ${w + 1} done" })
                        Column(Modifier.weight(1f)) {
                            Text("Week ${w + 1} · ${Dates.short(cal.weekStartOf(y, q, c, w))}", fontSize = 13.sp, color = if (w == weekNow) p.accentText else p.soft, fontWeight = if (w == weekNow) FontWeight.Bold else FontWeight.Normal)
                            JTextField(t.text, t.onChange, Modifier.fillMaxWidth(), placeholder = PlanContent.checkpointHints[w])
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(18.dp))
    TwoPane(
        wide,
        left = {
            JCard(Modifier.fillMaxWidth()) {
                Heading("Cycle priorities")
                Hint("The few things that matter most these four weeks.", Modifier.padding(top = 4.dp, bottom = 6.dp))
                plan.priorities.forEachIndexed { i, it0 ->
                    CheckRow(it0, { on -> vm.saveCyclePlan(key) { x -> x.copy(priorities = x.priorities.mapIndexed { j, cc -> if (j == i) cc.copy(done = on) else cc }) } },
                        { vm.saveCyclePlan(key) { x -> x.copy(priorities = x.priorities.filterIndexed { j, _ -> j != i }) } })
                }
                AddRow("Add a priority", "Add", Modifier.padding(top = 8.dp)) { t -> vm.saveCyclePlan(key) { it.copy(priorities = it.priorities + Check(t)) } }
            }
        },
        right = {
            JCard(Modifier.fillMaxWidth()) {
                Heading("End of cycle review")
                listOf(
                    Triple("Wins", plan.wins) { v: String -> { x: CyclePlan -> x.copy(wins = v) } },
                    Triple("Struggles", plan.struggles) { v: String -> { x: CyclePlan -> x.copy(struggles = v) } },
                    Triple("Carry forward", plan.carry) { v: String -> { x: CyclePlan -> x.copy(carry = v) } },
                ).forEachIndexed { i, (label, stored, set) ->
                    val a = rememberAutosave("$key-v$i", stored) { v -> vm.saveCyclePlan(key, set(v)) }
                    FieldLabel(label)
                    JTextField(a.text, a.onChange, Modifier.fillMaxWidth(), singleLine = false, minLines = 2)
                }
                val (ny, nq, nc) = CycleCalendar.shiftCycle(y, q, c, 1)
                var copied by remember(key) { mutableStateOf(false) }
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton("Copy unfinished to Q${nq + 1} · Cycle ${nc + 1}" + if (ny != y) " $ny" else "") { vm.carryForward(at, goals); copied = true }
                    if (copied) Hint("Added to that cycle's priorities")
                }
            }
        },
    )
}

// ------------------------------------------------------------------ Reset week

@Composable
private fun ResetPage(vm: JournalViewModel, data: JournalData, at: Triple<Int, Int, Int>, wide: Boolean) {
    val cal = data.calendar
    val (y, q) = at
    val key = CycleCalendar.resetKey(y, q)
    val r = data.resets[key] ?: WeekReset(key)
    PeriodBar("Q${q + 1} reset week", "Previous quarter", "Next quarter", { vm.movePlanQuarter(-1) }, { vm.movePlanQuarter(1) })
    Hint("$y · ${Dates.range(cal.resetStart(y, q), cal.resetEnd(y, q))}", Modifier.padding(start = 52.dp, bottom = 18.dp).offset(y = (-12).dp))
    TwoPane(
        wide,
        left = {
            JCard(Modifier.fillMaxWidth()) {
                Heading("Reset checklist")
                Hint("Clear space, tie up loose ends and get ready for the next quarter.", Modifier.padding(top = 4.dp, bottom = 6.dp))
                data.resetWeekSteps.forEachIndexed { i, step ->
                    CheckRow(Check(step, i in r.done), { vm.tickReset(key, i, it) }, { vm.removeResetWeekStep(i) }, "Remove step", confirmRemove = true)
                }
                AddRow("Add a reset step", "Add", Modifier.padding(top = 10.dp)) { vm.addResetWeekStep(it) }
            }
        },
        right = {
            val notes = rememberAutosave(key, r.focus) { vm.saveFocus(key, it) }
            JCard(Modifier.fillMaxWidth()) {
                Heading("Notes")
                FieldLabel("Anything to remember for next quarter?")
                JTextField(notes.text, notes.onChange, Modifier.fillMaxWidth(), singleLine = false, minLines = 8)
                Text(notes.status, Modifier.heightIn(min = 20.dp).padding(top = 4.dp), color = LocalPaper.current.soft, fontSize = 14.sp)
            }
        },
    )
}
