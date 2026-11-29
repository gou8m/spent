package app.spent.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.data.currencySymbol
import app.spent.data.decimalsFor
import app.spent.data.fmtLong
import app.spent.ui.theme.PlusJakarta
import app.spent.ui.theme.Spent
import java.time.LocalDate
import java.time.ZoneOffset

/** "1,23,456" for rupees, "123,456" for everything else: the same grouping the website's amount box uses. */
fun groupDigits(digits: String, currency: String): String {
    if (digits.length <= 3) return digits
    return if (currency == "INR") {
        val last3 = digits.takeLast(3)
        val rest = digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
        "$rest,$last3"
    } else {
        digits.reversed().chunked(3).joinToString(",").reversed()
    }
}

/** Keeps only digits and one decimal point, within the currency's decimals and a sane length. */
fun sanitizeAmount(text: String, currency: String): String {
    val allowed = text.filter { it.isDigit() || it == '.' }
    val firstDot = allowed.indexOf('.')
    val cleaned = if (firstDot < 0) allowed else allowed.substring(0, firstDot + 1) + allowed.substring(firstDot + 1).replace(".", "")
    val decimals = decimalsFor(currency)
    val parts = cleaned.split('.')
    val whole = parts[0].trimStart('0').ifEmpty { if (cleaned.isEmpty()) "" else "0" }.take(10)
    return if (parts.size > 1) {
        if (decimals == 0) whole else whole.ifEmpty { "0" } + "." + parts[1].take(decimals)
    } else {
        whole
    }
}

fun displayAmount(raw: String, currency: String): String {
    if (raw.isEmpty()) return ""
    val parts = raw.split('.')
    val whole = groupDigits(parts[0], currency)
    return if (parts.size > 1) "$whole.${parts[1]}" else whole
}

/** The big amount box: type digits, see them grouped as you go. `raw` holds plain digits and an optional decimal point. */
@Composable
fun AmountField(
    raw: String,
    onChange: (String) -> Unit,
    currency: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    error: String? = null,
    big: Boolean = true,
) {
    val c = Spent.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shown = displayAmount(raw, currency)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label != null) SectionLabel(label, Modifier.padding(start = 4.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .height(if (big) 72.dp else 56.dp)
                .background(if (focused) c.surface else c.surface2, RoundedCornerShape(20.dp))
                .border(2.dp, if (error != null) c.expense else if (focused) c.accent else Color.Transparent, RoundedCornerShape(20.dp))
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(currencySymbol(currency), color = c.textSecondary, fontSize = if (big) 28.sp else 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(end = 8.dp))
            Box(Modifier.weight(1f)) {
                if (shown.isEmpty()) Text("0", color = c.textSecondary.copy(alpha = 0.45f), fontSize = if (big) 32.sp else 18.sp, fontWeight = FontWeight.ExtraBold)
                BasicTextField(
                    value = TextFieldValue(shown, TextRange(shown.length)),
                    onValueChange = { onChange(sanitizeAmount(it.text, currency)) },
                    singleLine = true,
                    interactionSource = interaction,
                    textStyle = TextStyle(color = c.textPrimary, fontSize = if (big) 32.sp else 18.sp, fontFamily = PlusJakarta, fontWeight = FontWeight.ExtraBold),
                    cursorBrush = SolidColor(c.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (error != null) Text(error, color = c.expense, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
    }
}

/** A date shown as a pill; tapping it opens the calendar picker. Days are plain calendar days (no time of day). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String?, value: LocalDate, onChange: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val c = Spent.colors
    var open by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label != null) SectionLabel(label, Modifier.padding(start = 4.dp))
        Row(
            Modifier.fillMaxWidth().height(52.dp).background(c.surface2, RoundedCornerShape(18.dp)).pressable({ open = true }, scaleTo = 0.985f).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LucideIcon("calendar", size = 18.dp, tint = c.textSecondary)
            Text(if (value == LocalDate.now()) "Today" else value.fmtLong(), color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = value.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        app.spent.ui.OverlayMarker()
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms -> onChange(java.time.Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                }) { Text("OK", color = c.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel", color = c.textSecondary, fontWeight = FontWeight.Bold) } },
        ) { DatePicker(state = state) }
    }
}

/** Chips that wrap onto as many lines as needed (categories, accounts, tags). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipFlow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

/** A switch row: a title with a short caption and the green toggle on the right. */
@Composable
fun ToggleRow(title: String, caption: String?, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, icon: String? = null, enabled: Boolean = true) {
    val c = Spent.colors
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (icon != null) {
            Box(Modifier.size(40.dp).background(c.surface, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { LucideIcon(icon, size = 20.dp, tint = c.accent) }
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            if (caption != null) Text(caption, color = c.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        SpentSwitch(checked, onChange, enabled)
    }
}

@Composable
fun SpentSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val c = Spent.colors
    val track by animateColorAsState(if (checked) c.accent else c.borderStrong, label = "track")
    val offset by animateDpAsState(if (checked) 20.dp else 0.dp, spring(0.7f, 600f), label = "thumb")
    Box(
        Modifier
            .width(50.dp)
            .height(30.dp)
            .background(track, CircleShape)
            .pressable({ if (enabled) onChange(!checked) }, scaleTo = 0.95f)
            .padding(3.dp),
    ) {
        // offset, not padding: the spring can overshoot a little below zero, and padding may not be negative.
        Box(Modifier.offset(x = offset).size(24.dp).background(Color.White, CircleShape))
    }
}


/** The green amount card of the add sheet: a centred symbol and figure that grow as digits are typed. */
@Composable
fun HeroAmountField(raw: String, onChange: (String) -> Unit, currency: String, footer: String? = null, error: String? = null) {
    val c = Spent.colors
    val shown = displayAmount(raw, currency)
    // The website's sizes: 3.5rem up to 9 characters, then 3xl, then 2xl.
    val size = when {
        shown.length > 12 -> 24.sp
        shown.length > 9 -> 30.sp
        else -> 56.sp
    }
    val lineH = when {
        shown.length > 12 -> 32.sp
        shown.length > 9 -> 36.sp
        else -> 84.sp
    }
    val style = TextStyle(color = c.heroText, fontSize = size, fontFamily = PlusJakarta, fontWeight = FontWeight.ExtraBold, letterSpacing = (-2).sp, lineHeight = lineH, textAlign = androidx.compose.ui.text.style.TextAlign.Start)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.heroBrush).padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Amount", color = c.heroTextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(currencySymbol(currency), style = style)
            Box(contentAlignment = Alignment.CenterStart) {
                Text(shown.ifEmpty { "0.00" }, style = style.copy(color = if (shown.isEmpty()) c.heroTextSecondary.copy(alpha = 0.6f) else Color.Transparent))
                BasicTextField(
                    value = TextFieldValue(shown, TextRange(shown.length)),
                    onValueChange = { onChange(sanitizeAmount(it.text, currency)) },
                    singleLine = true,
                    textStyle = style,
                    cursorBrush = SolidColor(c.heroText),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.width(IntrinsicSize.Min).defaultMinSize(minWidth = 4.dp),
                )
            }
        }
        if (footer != null) Text(footer, color = c.heroTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
        if (error != null) Text(error, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
    }
}

/** A closed field that opens a short list: "Select" until something is chosen. */
@Composable
fun <T> SelectField(label: String?, valueLabel: String?, options: List<Pair<T, String>>, onPick: (T) -> Unit, modifier: Modifier = Modifier, placeholder: String = "Select", error: Boolean = false) {
    val c = Spent.colors
    var open by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label != null) SectionLabel(label, Modifier.padding(start = 4.dp))
        Box {
            Row(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(18.dp)).background(c.surface2).border(2.dp, if (error) c.expense else Color.Transparent, RoundedCornerShape(18.dp)).pressable({ open = true }, scaleTo = 0.985f).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(valueLabel ?: placeholder, color = if (valueLabel == null) c.textSecondary else c.textPrimary, fontSize = 15.sp, fontWeight = if (valueLabel == null) FontWeight.Normal else FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                LucideIcon("chevron-down", size = 16.dp, tint = c.textSecondary)
            }
            androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = c.surface) {
                options.forEach { (value, text) ->
                    androidx.compose.material3.DropdownMenuItem(text = { Text(text, color = c.textPrimary, fontWeight = FontWeight.SemiBold) }, onClick = { open = false; onPick(value) })
                }
            }
        }
    }
}
