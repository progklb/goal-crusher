package app.myjournal2.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.myjournal2.JournalData
import app.myjournal2.JournalViewModel
import app.myjournal2.data.Check
import app.myjournal2.data.Content
import app.myjournal2.data.JournalList

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ListsScreen(vm: JournalViewModel, data: JournalData) {
    val ideas = Content.listIdeas.filter { idea -> data.lists.none { it.name == idea } }
    Page { _ ->
        Heading("Lists", style = Hand.h2)
        PhaseDivider(Modifier.padding(top = 2.dp, bottom = 18.dp))
        JCard(Modifier.fillMaxWidth()) {
            AddRow("Name a new list", "Create list", primary = true) { vm.addList(it) }
            if (ideas.isNotEmpty()) {
                FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ideas.forEach { Pill("+ $it", selected = false, dashed = true) { vm.addList(it) } }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        CardGrid(data.lists.size, minWidth = 280.dp) { i -> key(data.lists[i].id) { ListCard(vm, data.lists[i]) } }
    }
}

@Composable
private fun ListCard(vm: JournalViewModel, l: JournalList) {
    val done = l.items.count { it.done }
    JCard(Modifier.fillMaxWidth().animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Heading(l.name, Modifier.weight(1f))
            Hint("$done/${l.items.size}")
            RemoveButton("Delete list", confirm = true) { vm.deleteList(l) }
        }
        Spacer(Modifier.height(8.dp))
        l.items.forEachIndexed { i, item ->
            CheckRow(
                item,
                { on -> vm.updateList(l.copy(items = l.items.mapIndexed { j, x -> if (j == i) x.copy(done = on) else x })) },
                { vm.updateList(l.copy(items = l.items.filterIndexed { j, _ -> j != i })) },
            )
        }
        AddRow("Add to list", "Add", Modifier.padding(top = 8.dp)) { vm.updateList(l.copy(items = l.items + Check(it))) }
    }
}
