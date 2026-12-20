package app.myjournal2.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myjournal2.data.Check
import kotlinx.coroutines.delay

@Composable
fun JCard(modifier: Modifier = Modifier, padding: Dp = 18.dp, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPaper.current
    Column(
        modifier
            .celestialBorder(p.edge, p.bg, p.coral)
            .clip(RoundedCornerShape(16.dp))
            .background(p.card)
            .padding(padding),
        content = content,
    )
}

@Composable
fun Heading(text: String, modifier: Modifier = Modifier, style: TextStyle = Hand.h3) {
    Text(text, modifier, style = style, color = LocalPaper.current.ink)
}

@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = LocalPaper.current.soft)
}

@Composable
fun FieldLabel(text: String) {
    Text(text, Modifier.padding(top = 14.dp, bottom = 6.dp), fontWeight = FontWeight.Bold, color = LocalPaper.current.ink)
}

@Composable
fun CoralButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPaper.current
    Button(
        onClick, modifier.heightIn(min = 44.dp), enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = p.coral, contentColor = p.onAccent),
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

@Composable
fun GhostButton(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    description: String? = null,
    onClick: () -> Unit,
) {
    val p = LocalPaper.current
    OutlinedButton(
        onClick,
        modifier.heightIn(min = 44.dp).widthIn(min = 44.dp)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, if (selected) p.chip else p.line),
        contentPadding = PaddingValues(horizontal = 14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) p.chip else p.card,
            contentColor = if (selected) p.onChip else p.ink,
        ),
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = if (text.length <= 1) 22.sp else 15.sp) }
}

/** Prev / title / next, with an optional extra button (e.g. "Today"). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeriodBar(
    title: String,
    prevLabel: String,
    nextLabel: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    extra: (@Composable () -> Unit)? = null,
    /** A small tag beside the moon phases, e.g. where today sits in the cycle calendar. */
    badge: String? = null,
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton("‹", description = prevLabel, onClick = onPrev)
            Text(title, Modifier.weight(1f), style = Hand.h2, color = LocalPaper.current.ink)
            extra?.invoke()
            GhostButton("›", description = nextLabel, onClick = onNext)
        }
        // Wraps under the moons when there's no room beside them (phones).
        FlowRow(Modifier.padding(start = 52.dp, top = 2.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PhaseDivider(Modifier.align(Alignment.CenterVertically))
            if (badge != null) SpotChip(badge)
        }
    }
}

@Composable
fun JTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    imeAction: ImeAction = if (singleLine) ImeAction.Done else ImeAction.Default,
    onDone: (() -> Unit)? = null,
) {
    val p = LocalPaper.current
    OutlinedTextField(
        value, onValueChange, modifier.heightIn(min = 48.dp),
        placeholder = { Text(placeholder, color = p.soft) },
        singleLine = singleLine, minLines = minLines,
        textStyle = MaterialTheme.typography.bodyLarge.copy(lineHeight = if (singleLine) 24.sp else 27.sp),
        shape = RoundedCornerShape(10.dp),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = p.card, unfocusedContainerColor = p.card,
            unfocusedBorderColor = p.line, focusedBorderColor = p.coral, cursorColor = p.ink,
        ),
    )
}

/** A text field with an add button; submits on the keyboard's Done too, and keeps focus for the next item. */
@Composable
fun AddRow(placeholder: String, button: String, modifier: Modifier = Modifier, primary: Boolean = false, onAdd: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    val submit = { if (text.isNotBlank()) { onAdd(text.trim()); text = "" } }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        JTextField(text, { text = it }, Modifier.weight(1f), placeholder = placeholder, onDone = submit)
        if (primary) CoralButton(button, onClick = submit) else GhostButton(button, onClick = submit)
    }
}

/** A small ×. First tap asks "Delete?" for three seconds when [confirm] is on. */
@Composable
fun RemoveButton(description: String, confirm: Boolean = false, onRemove: () -> Unit) {
    val p = LocalPaper.current
    var asking by remember { mutableStateOf(false) }
    LaunchedEffect(asking) { if (asking) { delay(3000); asking = false } }
    TextButton(
        onClick = { if (!confirm || asking) { asking = false; onRemove() } else asking = true },
        modifier = Modifier.heightIn(min = 44.dp).widthIn(min = 44.dp).semantics { contentDescription = if (asking) "Tap again to delete" else description },
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        if (asking) Text("Delete?", color = p.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        else Text("×", color = p.soft, fontSize = 22.sp)
    }
}

@Composable
fun CheckRow(item: Check, onToggle: (Boolean) -> Unit, onRemove: () -> Unit, removeLabel: String = "Remove", confirmRemove: Boolean = false) {
    val p = LocalPaper.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Checkbox) { onToggle(!item.done) }
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(item.done, onToggle, colors = CheckboxDefaults.colors(checkedColor = p.accentText, checkmarkColor = p.bg, uncheckedColor = p.soft))
        Text(
            item.text, Modifier.weight(1f),
            color = if (item.done) p.soft else p.ink,
            textDecoration = if (item.done) TextDecoration.LineThrough else null,
        )
        RemoveButton(removeLabel, confirmRemove, onRemove)
    }
}

/** A pill that can be on or off (moods, chips). */
@Composable
fun Pill(text: String, selected: Boolean, dashed: Boolean = false, onClick: () -> Unit) {
    val p = LocalPaper.current
    Box(
        Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp))
            .background(if (selected) p.coral else p.card)
            .border(1.5.dp, if (selected) p.coral else p.line, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) p.onAccent else if (dashed) p.soft else p.ink, fontSize = 15.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    val p = LocalPaper.current
    val animated by androidx.compose.animation.core.animateFloatAsState(fraction, label = "progress")
    Box(modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(p.pink)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(animated).background(p.coral))
    }
}

@Composable
fun EmptyText(text: String) {
    Text(text, Modifier.padding(vertical = 10.dp), color = LocalPaper.current.soft)
}

class Autosave(val text: String, val onChange: (String) -> Unit, val status: String)

/**
 * Debounced autosave for a text field bound to stored text. Re-reads [stored] whenever [key] changes,
 * and saves anything pending when the field leaves the screen.
 */
@Composable
fun rememberAutosave(key: Any, stored: String, save: (String) -> Unit): Autosave {
    var text by remember(key) { mutableStateOf(stored) }
    var dirty by remember(key) { mutableStateOf(false) }
    var status by remember(key) { mutableStateOf("") }
    val latestSave by rememberUpdatedState(save)
    LaunchedEffect(key, text) {
        if (dirty) {
            status = "…"
            delay(700); latestSave(text); dirty = false
            status = "Saved"; delay(1500); status = ""
        }
    }
    // Pick up the stored value once it loads, if nothing is waiting to be saved.
    LaunchedEffect(key, stored) { if (!dirty && text != stored) text = stored }
    val pending by rememberUpdatedState(if (dirty) text else null)
    DisposableEffect(key) { onDispose { pending?.let { latestSave(it) } } }
    return Autosave(text, { v -> text = v; dirty = true }, status)
}

/** Moon phases under a page title. */
@Composable
fun PhaseDivider(modifier: Modifier = Modifier) {
    val p = LocalPaper.current
    MoonPhases(p.bg, p.moon, modifier)
}
