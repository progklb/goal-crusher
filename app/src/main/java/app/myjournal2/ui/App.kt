package app.myjournal2.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.myjournal2.JournalViewModel
import app.myjournal2.R
import androidx.compose.ui.res.stringResource
import app.myjournal2.ListPage
import app.myjournal2.YearPage
import java.time.LocalDate

enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Today("today", "Today", Icons.Filled.Edit),
    Week("week", "Week", Icons.Filled.DateRange),
    Planning("planning", "Planning", Icons.Filled.Star),
    Habits("habits", "Habits", Icons.Filled.CheckCircle),
    Lists("lists", "Lists", Icons.AutoMirrored.Filled.List),
    Year("year", "Year", YearIcon),
}

/** Four little month squares, for the Year tab. */
private val YearIcon: ImageVector by lazy {
    ImageVector.Builder("Year", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            listOf(3f to 3f, 13f to 3f, 3f to 13f, 13f to 13f).forEach { (x, y) ->
                moveTo(x + 1.5f, y); lineTo(x + 6.5f, y); quadTo(x + 8f, y, x + 8f, y + 1.5f); lineTo(x + 8f, y + 6.5f)
                quadTo(x + 8f, y + 8f, x + 6.5f, y + 8f); lineTo(x + 1.5f, y + 8f); quadTo(x, y + 8f, x, y + 6.5f)
                lineTo(x, y + 1.5f); quadTo(x, y, x + 1.5f, y); close()
            }
        }
    }.build()
}

@Composable
fun JournalApp(vm: JournalViewModel, openLetters: Int = 0) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = Tab.entries.firstOrNull { it.route == entry?.destination?.route } ?: Tab.Today
    val go: (Tab) -> Unit = { t ->
        nav.navigate(t.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    // From the "your letter is ready" notification.
    LaunchedEffect(openLetters) { if (openLetters > 0) { vm.openYearPage(YearPage.Letter); go(Tab.Year) } }
    val p = LocalPaper.current
    BoxWithConstraints(Modifier.fillMaxSize().background(p.bar)) {
        if (maxWidth >= 600.dp) {
            Column(Modifier.fillMaxSize()) {
                TopBar(current, go)
                DotGrid(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()) {
                    Screens(nav, vm, go)
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().starField(p.bar, p.star, seed = 3).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.app_name), style = Hand.title.copy(fontSize = 40.sp, lineHeight = 42.sp), color = Color.White)
                    Moon(p.bar, p.star, Modifier.padding(start = 8.dp, bottom = 10.dp))
                }
                DotGrid(Modifier.weight(1f).fillMaxWidth()) { Screens(nav, vm, go) }
                BottomBar(current, go)
            }
        }
    }
}

/** Tablet header: a starry sky with the title and moon, then the tabs like notebook tabs along its bottom edge. */
@Composable
private fun TopBar(current: Tab, go: (Tab) -> Unit) {
    val p = LocalPaper.current
    Column(Modifier.fillMaxWidth().starField(p.bar, p.star, seed = 11, quiet = false, figuresFrom = 0.4f, figureSpan = 46.dp, clearFromBottom = 60.dp)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 32.dp, end = 32.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.app_name), style = Hand.title.copy(fontSize = 46.sp, lineHeight = 48.sp), color = Color.White)
            Moon(p.bar, p.star, Modifier.padding(start = 10.dp, bottom = 14.dp))
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Tab.entries.forEach { t -> NotebookTab(t, t == current) { go(t) } }
        }
    }
}

@Composable
private fun NotebookTab(t: Tab, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPaper.current
    val shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
    Row(
        Modifier.heightIn(min = 52.dp).clip(shape)
            .background(if (selected) p.bg else Color.Transparent)
            .drawBehind { if (selected) drawRect(p.coral, size = androidx.compose.ui.geometry.Size(size.width, 3.dp.toPx())) }
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(t.icon, null, Modifier.size(20.dp), tint = if (selected) p.accentText else p.barText)
        Text(t.label, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = if (selected) p.ink else p.barText)
    }
}

@Composable
private fun BottomBar(current: Tab, go: (Tab) -> Unit) {
    val p = LocalPaper.current
    NavigationBar(Modifier.starField(p.bar, p.star, seed = 5, quiet = true), containerColor = Color.Transparent) {
        Tab.entries.forEach { t ->
            NavigationBarItem(
                selected = t == current, onClick = { go(t) },
                icon = { Icon(t.icon, null) },
                label = { Text(t.label, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = p.onAccent, selectedTextColor = Color.White, indicatorColor = p.coral,
                    unselectedIconColor = p.barText, unselectedTextColor = p.barText,
                ),
            )
        }
    }
}

/** A tab with pages inside it: a row of page buttons, then the chosen page, in one scrolling Page. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> SubPages(pages: List<T>, current: T, label: (T) -> String, open: (T) -> Unit, content: @Composable (T) -> Unit) {
    // Keyed on the page, so each one starts at the top.
    key(current) {
        Page { _ ->
            FlowRow(Modifier.padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.forEach { pg -> GhostButton(label(pg), selected = pg == current) { open(pg) } }
            }
            content(current)
        }
    }
}

@Composable
private fun Screens(nav: NavHostController, vm: JournalViewModel, go: (Tab) -> Unit) {
    val data by vm.data.collectAsStateWithLifecycle()
    val cursor by vm.cursor.collectAsStateWithLifecycle()
    val openDay: (LocalDate) -> Unit = { d -> vm.openDay(d); go(Tab.Today) }
    if (!data.loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = LocalPaper.current.coral) }
        return
    }
    NavHost(
        nav, Tab.Today.route, Modifier.fillMaxSize(),
        enterTransition = { fadeIn() }, exitTransition = { fadeOut() },
    ) {
        composable(Tab.Today.route) { TodayScreen(vm, data, cursor) }
        composable(Tab.Week.route) { WeekScreen(vm, data, cursor, openDay) }
        composable(Tab.Planning.route) { PlanningScreen(vm, data, cursor) }
        composable(Tab.Habits.route) { HabitsScreen(vm, data, cursor) }
        composable(Tab.Lists.route) {
            SubPages(ListPage.entries, cursor.listPage, { it.label }, vm::openListPage) { pg ->
                when (pg) {
                    ListPage.Quests -> SideQuestsScreen(vm, data, cursor) { vm.openYearPage(YearPage.Letter); go(Tab.Year) }
                    ListPage.Lists -> ListsScreen(vm, data)
                }
            }
        }
        composable(Tab.Year.route) {
            SubPages(YearPage.entries, cursor.yearPage, { it.label }, vm::openYearPage) { pg ->
                when (pg) {
                    YearPage.Glance -> YearScreen(vm, data, cursor, openDay)
                    YearPage.ThenAgain -> Page { wide -> ThenAgainPage(vm, data, cursor.thenYear, wide) }
                    YearPage.Letter -> Page { wide -> LettersPage(vm, data, wide) }
                }
            }
        }
    }
}
