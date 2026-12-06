package app.spent.ui.components

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.theme.Spent
import app.spent.ui.theme.swatchFor

/**
 * A form in a bottom sheet: a title, a scrolling body, and a Save button pinned underneath with
 * the error (if any) just above it. Every create/edit screen in the app uses it, so they all look the same.
 */
@Composable
fun FormSheet(
    title: String,
    onClose: () -> Unit,
    onSave: () -> Unit,
    saveLabel: String = "Save",
    saving: Boolean = false,
    error: String? = null,
    height: Int = 620,
    extraActions: (@Composable () -> Unit)? = null,
    inlineExtra: Boolean = false,
    saveIcon: String? = null,
    content: @Composable () -> Unit,
) {
    val c = Spent.colors
    SpentSheet(onDismiss = onClose) {
        // As the website's sheet: a fixed header, a body that grows with its content (and scrolls when it is
        // taller than the screen), and the button pinned under a hairline. 24dp sides, like the website's px-6.
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.padding(horizontal = 24.dp)) { SheetTitleRow(title, onClose) }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 20.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) { content() }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
            Column(Modifier.padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (error != null) Text(error, color = c.expense, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                if (inlineExtra && extraActions != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        extraActions()
                        PrimaryButton(saveLabel, onSave, Modifier.weight(1f), loading = saving, large = true, icon = saveIcon)
                    }
                } else {
                    extraActions?.invoke()
                    PrimaryButton(saveLabel, onSave, loading = saving, large = true, icon = saveIcon)
                }
            }
        }
    }
}

/** The twelve colours, as round swatches. */
@Composable
fun SwatchPicker(selected: String, options: List<String>, onPick: (String) -> Unit) {
    val c = Spent.colors
    ChipFlow {
        options.forEach { id ->
            val sw = swatchFor(id, c.isDark)
            val on = id == selected
            Box(
                Modifier
                    .size(42.dp)
                    .background(sw.bg, CircleShape)
                    .border(if (on) 3.dp else 0.dp, if (on) c.accent else Color0, CircleShape)
                    .pressable({ onPick(id) }, scaleTo = 0.9f),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(16.dp).background(sw.fg, CircleShape)) }
        }
    }
}

private val Color0 = androidx.compose.ui.graphics.Color.Transparent

/** A row of icon choices. */
@Composable
fun IconPicker(selected: String, options: List<String>, color: String, onPick: (String) -> Unit) {
    val c = Spent.colors
    val sw = swatchFor(color, c.isDark)
    var library by remember { mutableStateOf(false) }
    // A choice made in the library stays on the row, so it can be seen as selected.
    val shown = if (selected in options) options else listOf(selected) + options
    ChipFlow {
        shown.forEach { name ->
            val on = name == selected
            Box(
                Modifier
                    .size(46.dp)
                    .background(if (on) sw.bg else c.surface3, RoundedCornerShape(15.dp))
                    .border(if (on) 2.dp else 0.dp, if (on) c.accent else Color0, RoundedCornerShape(15.dp))
                    .pressable({ onPick(name) }, scaleTo = 0.92f),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(name, size = 22.dp, tint = if (on) sw.fg else c.textSecondary) }
        }
        Column(
            Modifier.spoken("More icons").size(46.dp).border(2.dp, c.accentBorder, RoundedCornerShape(15.dp)).pressable({ library = true }, scaleTo = 0.92f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LucideIcon("layout-grid", size = 18.dp, tint = c.textSecondary)
            Text("More", color = c.textSecondary, fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
    if (library) IconLibrarySheet(selected, color, onPick = { library = false; onPick(it) }, onDismiss = { library = false })
}

/** A grouped card of rows with hairlines between them (settings lists). */
@Composable
fun GroupCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().background(Spent.colors.surface2, RoundedCornerShape(22.dp))) { content() }
}

/** A tappable settings row: icon tile, label, optional value and a chevron. */
@Composable
fun NavRow(icon: String, label: String, onClick: () -> Unit, value: String? = null, destructive: Boolean = false, chevron: Boolean = true) {
    val c = Spent.colors
    Row(
        Modifier.fillMaxWidth().height(51.dp).pressable(onClick, scaleTo = 0.99f).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LucideIcon(icon, size = 22.dp, tint = if (destructive) c.expense else c.accent)
        Text(label, color = if (destructive) c.expense else c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (value != null) Text(value, color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        if (chevron) LucideIcon("chevron-right", size = 19.dp, tint = c.textSecondary)
    }
}

@Composable
fun RowDivider(inset: androidx.compose.ui.unit.Dp = 0.dp) {
    Box(Modifier.fillMaxWidth().padding(start = inset).height(1.dp).background(Spent.colors.divider))
}

/** The website sheet header: the title (20sp, truncated) and a 44dp close button. */
@Composable
fun SheetTitleRow(title: String, onClose: () -> Unit) {
    val c = Spent.colors
    Row(Modifier.fillMaxWidth().padding(top = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        SquareIconButton("x", "Close", { closeSheet(onClose) })
    }
}
