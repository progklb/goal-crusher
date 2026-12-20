package app.myjournal2.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import app.myjournal2.Cursor
import app.myjournal2.JournalData
import app.myjournal2.JournalViewModel
import app.myjournal2.data.Check
import app.myjournal2.data.Goal

@Composable
fun GoalsScreen(vm: JournalViewModel, data: JournalData, cursor: Cursor) {
    val goals = data.goals.filter { it.quarter == cursor.quarter }
    val (y, q) = cursor.quarter.split("-Q")
    Page { _ ->
        PeriodBar("Goals for Q$q $y", "Previous quarter", "Next quarter", { vm.moveQuarter(-1) }, { vm.moveQuarter(1) })
        NewGoal { t, w -> vm.addGoal(cursor.quarter, t, w) }
        Spacer(Modifier.height(18.dp))
        if (goals.isEmpty()) EmptyText("No goals for this quarter yet. Add one above and break it into small steps.")
        CardGrid(goals.size, minWidth = 300.dp) { i -> key(goals[i].id) { GoalCard(vm, goals[i]) } }
    }
}

@Composable
private fun NewGoal(onAdd: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var why by remember { mutableStateOf("") }
    val add = { if (title.isNotBlank()) { onAdd(title, why); title = ""; why = "" } }
    JCard(Modifier.fillMaxWidth()) {
        Heading("New goal")
        FieldLabel("What do you want to achieve this quarter?")
        JTextField(title, { title = it }, Modifier.fillMaxWidth(), placeholder = "e.g. Finish the garden makeover")
        FieldLabel("Why does it matter to you?")
        JTextField(why, { why = it }, Modifier.fillMaxWidth(), placeholder = "Your reason keeps you going when motivation dips", onDone = add)
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CoralButton("Add goal", enabled = title.isNotBlank(), onClick = add)
            Hint("Tip: two or three goals a quarter is plenty.")
        }
    }
}

@Composable
private fun GoalCard(vm: JournalViewModel, g: Goal) {
    val p = LocalPaper.current
    val n = g.steps.size
    val done = g.steps.count { it.done }
    JCard(Modifier.fillMaxWidth().animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Heading(g.title, Modifier.weight(1f))
            RemoveButton("Delete goal", confirm = true) { vm.deleteGoal(g) }
        }
        if (g.why.isNotBlank()) Text(g.why, Modifier.padding(top = 6.dp), color = p.soft, fontStyle = FontStyle.Italic)
        ProgressBar(if (n == 0) 0f else done / n.toFloat(), Modifier.padding(vertical = 10.dp))
        Hint("$done of $n steps done", Modifier.padding(bottom = 8.dp))
        g.steps.forEachIndexed { i, s ->
            CheckRow(
                s,
                { on -> vm.updateGoal(g.copy(steps = g.steps.mapIndexed { j, x -> if (j == i) x.copy(done = on) else x })) },
                { vm.updateGoal(g.copy(steps = g.steps.filterIndexed { j, _ -> j != i })) },
                "Remove step",
            )
        }
        AddRow("Add an action step", "Add", Modifier.padding(top = 8.dp)) { vm.updateGoal(g.copy(steps = g.steps + Check(it))) }
    }
}
