package app.myjournal2.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import java.time.LocalDate

enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    Today("today", "Today", Icons.Filled.Edit),
    Week("week", "Week", Icons.Filled.DateRange),
    Goals("goals", "Goals", Icons.Filled.Star),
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
fun JournalApp(vm: JournalViewModel) {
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
    val p = LocalPaper.current
    BoxWithConstraints(Modifier.fillMaxSize().background(p.bar)) {
        if (maxWidth >= 600.dp) {
            Row(Modifier.fillMaxSize()) {
                Rail(current, go)
                DotGrid(Modifier.weight(1f).fillMaxHeight().statusBarsPadding().navigationBarsPadding()) {
                    Screens(nav, vm, go)
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().starField(p.bar, p.star, seed = 3).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("My Journal", style = Hand.title.copy(fontSize = 40.sp, lineHeight = 42.sp), color = Color.White)
                    Moon(p.bar, p.star, Modifier.padding(start = 8.dp, bottom = 10.dp))
                }
                DotGrid(Modifier.weight(1f).fillMaxWidth()) { Screens(nav, vm, go) }
                BottomBar(current, go)
            }
        }
    }
}

@Composable
private fun Rail(current: Tab, go: (Tab) -> Unit) {
    val p = LocalPaper.current
    NavigationRail(
        Modifier.fillMaxHeight().width(104.dp).starField(p.bar, p.star, seed = 11, clearTop = 150.dp, clearBottom = 600.dp).statusBarsPadding().navigationBarsPadding(),
        containerColor = Color.Transparent,
        header = {
            Box(Modifier.padding(top = 12.dp, bottom = 24.dp)) {
                Text(
                    "My\nJournal", Modifier.padding(top = 10.dp),
                    style = Hand.title.copy(fontSize = 34.sp, lineHeight = 32.sp), color = Color.White, textAlign = TextAlign.Center,
                )
                Moon(p.bar, p.star, Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-8).dp), size = 22.dp)
            }
        },
    ) {
        Spacer(Modifier.height(8.dp))
        Tab.entries.forEach { t ->
            NavigationRailItem(
                selected = t == current, onClick = { go(t) },
                icon = { Icon(t.icon, null) },
                label = { Text(t.label, fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                colors = itemColors(),
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }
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

@Composable
private fun itemColors(): NavigationRailItemColors {
    val p = LocalPaper.current
    return NavigationRailItemDefaults.colors(
        selectedIconColor = p.onAccent, selectedTextColor = Color.White, indicatorColor = p.coral,
        unselectedIconColor = p.barText, unselectedTextColor = p.barText,
    )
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
        composable(Tab.Goals.route) { GoalsScreen(vm, data, cursor) }
        composable(Tab.Habits.route) { HabitsScreen(vm, data, cursor) }
        composable(Tab.Lists.route) { ListsScreen(vm, data) }
        composable(Tab.Year.route) { YearScreen(vm, data, cursor, openDay) }
    }
}
