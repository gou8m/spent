package app.spent.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.theme.PlusJakarta
import app.spent.ui.theme.Spent

/** A labelled, pill-shaped input in the website's style. */
@Composable
fun PillField(
    label: String?,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    error: String? = null,
    singleLine: Boolean = true,
    prefix: String? = null,
    contentType: androidx.compose.ui.autofill.ContentType? = null,
    /** A short hint shown from a small (i) beside the label. */
    labelInfo: String? = null,
    /** A small action at the right end of the label row ("Forgot password?"). */
    labelAction: (@Composable () -> Unit)? = null,
) {
    val c = Spent.colors
    var visible by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (label != null && (labelInfo != null || labelAction != null)) {
            // Fixed at the label's own line height, so every field in a form sits on the same rhythm.
            Row(Modifier.fillMaxWidth().height(20.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel(label)
                if (labelInfo != null) InfoPopover(labelInfo, Modifier.padding(start = 2.dp))
                Box(Modifier.weight(1f))
                labelAction?.invoke()
            }
        } else if (label != null) SectionLabel(label)
        Row(
            Modifier
                .fillMaxWidth()
                .height(if (singleLine) 52.dp else 96.dp)
                .background(if (focused) c.surface else c.surface2, RoundedCornerShape(18.dp))
                .border(2.dp, if (error != null) c.expense else if (focused) c.accent else Color.Transparent, RoundedCornerShape(18.dp))
                .padding(horizontal = 18.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (prefix != null) Text(prefix, color = c.textSecondary, fontSize = 15.sp, modifier = Modifier.padding(end = 6.dp, top = if (singleLine) 0.dp else 16.dp))
            Box(Modifier.weight(1f).padding(top = if (singleLine) 0.dp else 16.dp)) {
                if (value.isEmpty()) Text(placeholder, color = c.textSecondary.copy(alpha = 0.7f), fontSize = 15.sp)
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    interactionSource = interaction,
                    textStyle = TextStyle(color = c.textPrimary, fontSize = 15.sp, fontFamily = PlusJakarta, fontWeight = FontWeight.Normal),
                    cursorBrush = SolidColor(c.accent),
                    visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else keyboardType, imeAction = imeAction),
                    keyboardActions = KeyboardActions(onAny = { onImeAction?.invoke() }),
                    modifier = Modifier.fillMaxWidth().then(if (contentType != null) Modifier.semantics { this.contentType = contentType } else Modifier),
                )
            }
            if (password) {
                Box(Modifier.size(40.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { visible = !visible }, contentAlignment = Alignment.Center) {
                    LucideIcon(if (visible) "eye-off" else "eye", size = 20.dp, tint = c.textSecondary)
                }
            }
        }
        if (error != null) Text(error, color = c.expense, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
    }
}

/** Two or three options in a row; the current one is the green pill. */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = Spent.colors
    Row(
        modifier.fillMaxWidth().height(50.dp).background(c.surface2, RoundedCornerShape(18.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            val bg = androidx.compose.animation.animateColorAsState(if (on) c.accent else Color.Transparent, label = "seg").value
            Box(
                Modifier.weight(1f).fillMaxWidth().height(42.dp).then(if (on) Modifier.shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = c.accent.copy(alpha = 0.25f), spotColor = c.accent.copy(alpha = 0.25f)) else Modifier).background(bg, RoundedCornerShape(14.dp)).pressable({ onSelect(value) }, scaleTo = 0.97f),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (on) c.textOnAccent else c.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
        }
    }
}
