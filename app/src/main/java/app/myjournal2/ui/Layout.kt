package app.myjournal2.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Whether we're already inside a [Page] (and if so, whether it's wide), so sub-pages don't scroll twice. */
private val LocalPage = compositionLocalOf<Boolean?> { null }

/** A scrolling page, centred and capped at 1240dp like the paper journal. Inside another Page it just lays out its content. */
@Composable
fun Page(content: @Composable ColumnScope.(wide: Boolean) -> Unit) {
    LocalPage.current?.let { wide -> Column(Modifier.fillMaxWidth()) { content(wide) }; return }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 720.dp
        val side = if (maxWidth >= 600.dp) 32.dp else 16.dp
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 1240.dp).fillMaxWidth().padding(start = side, end = side, top = 24.dp, bottom = 64.dp)) {
                CompositionLocalProvider(LocalPage provides wide) { content(wide) }
            }
        }
    }
}

/** Two columns side by side when wide, stacked otherwise. */
@Composable
fun TwoPane(wide: Boolean, gap: Dp = 28.dp, leftWeight: Float = 1.1f, left: @Composable ColumnScope.() -> Unit, right: @Composable ColumnScope.() -> Unit) {
    if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            Column(Modifier.weight(leftWeight)) { left() }
            Column(Modifier.weight(1f)) { right() }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(gap)) { left(); right() }
    }
}

/** A simple wrapping grid of cards: as many [minWidth] columns as fit. */
@Composable
fun CardGrid(count: Int, minWidth: Dp, gap: Dp = 18.dp, columns: Int? = null, stretch: Boolean = false, item: @Composable (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = columns ?: ((maxWidth + gap) / (minWidth + gap)).toInt().coerceAtLeast(1)
            .let { if (stretch) it.coerceAtMost(count.coerceAtLeast(1)) else it }
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            for (start in 0 until count step cols) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (c in 0 until cols) {
                        Box(Modifier.weight(1f)) { if (start + c < count) item(start + c) }
                    }
                }
            }
        }
    }
}
