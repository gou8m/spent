package app.spent.ui.screens

import androidx.compose.animation.animateContentSize
import app.spent.ui.components.card
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.Bootstrap
import app.spent.ui.components.BackHeader
import app.spent.ui.components.pressable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** The app-wide lists (accounts, categories, ...) every form needs, loaded once and kept fresh. */
@Composable
fun bootstrapData(container: AppContainer): Bootstrap? {
    LaunchedEffect(Unit) { container.repo.bootstrap.start() }
    val state by container.repo.bootstrap.state.collectAsStateWithLifecycle()
    return state.data
}

/**
 * For screens and forms that need the app-wide lists: if they could not be loaded at all, say so and offer to try
 * again (otherwise an empty account list or a blank name looks like real data).
 */
@Composable
fun BootstrapNotice(container: AppContainer, modifier: Modifier = Modifier, what: String = "your accounts and categories") {
    val state by container.repo.bootstrap.state.collectAsStateWithLifecycle()
    if (state.failed) {
        app.spent.ui.components.RetryNote("Couldn't load $what. " + (if (state.offline) "Check your connection." else state.error.orEmpty()), { container.repo.bootstrap.refresh() }, modifier)
    }
}

/** The header of a screen that sits on top of the tabs: back button, title, optional action. */
@Composable
fun StackHeader(title: String, onBack: () -> Unit, action: @Composable (() -> Unit)? = null) {
    Box(Modifier.statusBarsPadding().padding(top = 20.dp)) { BackHeader(title, onBack, action = action) }
}

/** A detail view in a bottom sheet: title row with close, then a scrolling body (the website's space-y-5 stack). */
@Composable
fun DetailSheet(
    title: String,
    onClose: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    app.spent.ui.components.SpentSheet(onDismiss = onClose) {
        androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.fillMaxWidth()) {
            Box(androidx.compose.ui.Modifier.padding(horizontal = 24.dp)) { app.spent.ui.components.SheetTitleRow(title, onClose) }
            androidx.compose.foundation.layout.Column(
                androidx.compose.ui.Modifier.weight(1f, fill = false).animateContentSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 20.dp, bottom = 16.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.dp),
            ) { content() }
            if (footer != null) androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 14.dp)) { footer() }
        }
    }
}

/** A surface-2 card with a title, a short caption and a switch (the website's toggle rows in forms). */
@Composable
fun ToggleCard(title: String, caption: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = app.spent.ui.theme.Spent.colors
    androidx.compose.foundation.layout.Row(
        androidx.compose.ui.Modifier.fillMaxWidth().card(androidx.compose.foundation.shape.RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
    ) {
        androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.weight(1f)) {
            androidx.compose.material3.Text(title, color = c.textPrimary, fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            androidx.compose.material3.Text(caption, color = c.textMuted, fontSize = 12.sp, lineHeight = 16.sp)
        }
        app.spent.ui.components.SpentSwitch(checked, onChange)
    }
}

/** The website's ConfirmDialog: centred card, 22sp title, short description, Cancel and a confirm button. */
@Composable
fun ConfirmDialog(
    title: String,
    description: String,
    confirmLabel: String = "Proceed",
    destructive: Boolean = false,
    busy: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = app.spent.ui.theme.Spent.colors
    androidx.compose.ui.window.Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        app.spent.ui.OverlayMarker()
        androidx.compose.foundation.layout.Column(
            androidx.compose.ui.Modifier.fillMaxWidth().background(c.surface, androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).padding(24.dp),
        ) {
            androidx.compose.material3.Text(title, color = c.textPrimary, fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
            androidx.compose.material3.Text(description, color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp))
            androidx.compose.foundation.layout.Row(Modifier.padding(top = 16.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)) {
                app.spent.ui.components.SecondaryButton("Cancel", onDismiss, Modifier.weight(1f), enabled = !busy)
                app.spent.ui.components.SecondaryButton(if (busy) "..." else confirmLabel, onConfirm, Modifier.weight(1f), destructive = destructive, enabled = !busy)
            }
        }
    }
}

/** The website's toast: a short message at the bottom of the screen. */
fun toast(context: android.content.Context, message: String) {
    android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
}

/**
 * The icon chip that opens the colour and icon choices, with [field] (usually the name input) beside it.
 * On the website this is a popover; here the choices unfold underneath.
 */
@Composable
fun IconColorRow(
    icon: String,
    color: String,
    icons: List<String>,
    onChange: (icon: String, color: String) -> Unit,
    field: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val c = app.spent.ui.theme.Spent.colors
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
        androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp), verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
            app.spent.ui.components.IconChip(icon, color, size = 52.dp, modifier = Modifier.padding(top = 0.dp).pressable({ open = !open }, scaleTo = 0.92f))
            field()
        }
        if (open) {
            androidx.compose.foundation.layout.Column(
                Modifier.fillMaxWidth().card(androidx.compose.foundation.shape.RoundedCornerShape(22.dp)).padding(14.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            ) {
                app.spent.ui.components.SectionLabel("Color")
                app.spent.ui.components.SwatchPicker(color, app.spent.data.SWATCH_IDS) { onChange(icon, it) }
                app.spent.ui.components.SectionLabel("Icon")
                app.spent.ui.components.IconPicker(if (icon in icons) icon else icons.first(), icons, color) { onChange(it, color) }
            }
        }
    }
}

/** The calendar dialog used by optional date fields (target dates, end dates). */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PickDateDialog(initial: java.time.LocalDate, onPick: (java.time.LocalDate) -> Unit, onDismiss: () -> Unit) {
    val c = app.spent.ui.theme.Spent.colors
    val state = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = initial.atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli())
    app.spent.ui.OverlayMarker()
    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                state.selectedDateMillis?.let { ms -> onPick(java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneOffset.UTC).toLocalDate()) } ?: onDismiss()
            }) { androidx.compose.material3.Text("OK", color = c.accent, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { androidx.compose.material3.Text("Cancel", color = c.textSecondary, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) } },
    ) { androidx.compose.material3.DatePicker(state = state) }
}

/** The website's centred dialog card: title, optional description, the fields, then Cancel and Save side by side. */
@Composable
fun FormDialog(
    title: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    description: String? = null,
    saveLabel: String = "Save",
    saving: Boolean = false,
    saveEnabled: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val c = app.spent.ui.theme.Spent.colors
    androidx.compose.ui.window.Dialog(onDismissRequest = { if (!saving) onDismiss() }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        app.spent.ui.OverlayMarker()
        androidx.compose.foundation.layout.Column(
            Modifier.padding(horizontal = 16.dp).widthIn(max = 384.dp).fillMaxWidth().background(c.surface, androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).padding(22.dp),
        ) {
            androidx.compose.material3.Text(title, color = c.textPrimary, fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
            if (description != null) androidx.compose.material3.Text(description, color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp))
            androidx.compose.foundation.layout.Column(Modifier.padding(top = 16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                content()
                androidx.compose.foundation.layout.Row(Modifier.padding(top = 4.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)) {
                    app.spent.ui.components.SecondaryButton("Cancel", onDismiss, Modifier.weight(1f), enabled = !saving)
                    app.spent.ui.components.PrimaryButton(saveLabel, onSave, Modifier.weight(1f), loading = saving, enabled = saveEnabled)
                }
            }
        }
    }
}

/** A rounded square filled with the accent gradient (the profile picture and the Birthday and Phone tiles). */
@Composable
fun GradientTile(size: androidx.compose.ui.unit.Dp = 52.dp, content: @Composable () -> Unit) {
    val c = app.spent.ui.theme.Spent.colors
    val brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.lerp(c.accent, androidx.compose.ui.graphics.Color.White, 0.2f), c.accent))
    Box(
        Modifier.size(size).background(brush, androidx.compose.foundation.shape.RoundedCornerShape(if (size >= 52.dp) 18.dp else 14.dp)),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) { content() }
}

class AvatarPreset(val id: String, val icon: String, val color: String)

val AVATAR_PRESETS = listOf(
    AvatarPreset("avatar-1", "user", "indigo"),
    AvatarPreset("avatar-2", "star", "amber"),
    AvatarPreset("avatar-3", "leaf", "emerald"),
    AvatarPreset("avatar-4", "zap", "violet"),
    AvatarPreset("avatar-5", "sun", "orange"),
    AvatarPreset("avatar-6", "moon", "blue"),
    AvatarPreset("avatar-7", "dog", "rose"),
    AvatarPreset("avatar-8", "gem", "teal"),
    AvatarPreset("avatar-9", "coffee", "pink"),
    AvatarPreset("avatar-10", "target", "cyan"),
)

/** The person's picture: their initial on the gradient for the default preset, otherwise the preset's icon chip. */
@Composable
fun UserAvatar(avatar: String, name: String, size: androidx.compose.ui.unit.Dp = 52.dp) {
    val c = app.spent.ui.theme.Spent.colors
    val preset = AVATAR_PRESETS.firstOrNull { it.id == avatar }
    if (preset != null && preset.id != "avatar-1") {
        app.spent.ui.components.IconChip(preset.icon, preset.color, size = size)
    } else {
        GradientTile(size) {
            androidx.compose.material3.Text(name.trim().take(1).uppercase().ifEmpty { "?" }, color = c.textOnAccent, fontSize = (size.value * 0.4f).sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
        }
    }
}
