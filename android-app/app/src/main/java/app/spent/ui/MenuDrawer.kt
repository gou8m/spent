package app.spent.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.pressable
import app.spent.ui.screens.UserAvatar
import app.spent.ui.theme.Motion
import app.spent.ui.theme.Spent
import kotlinx.coroutines.launch

/** One place in the side menu. */
class MenuPlace(val route: String, val label: String, val icon: String)

private val PLACES = listOf(
    MenuPlace("home", "Home", "house"),
    MenuPlace("budgets", "Budgets", "calculator"),
    MenuPlace("calendar", "Calendar", "calendar-days"),
    MenuPlace("spending", "Categories", "chart-pie"),
    MenuPlace("goals", "Goals", "target"),
    MenuPlace("recurring", "Recurring", "repeat"),
    MenuPlace("reports", "Reports", "file-text"),
)
private val FOOT = listOf(MenuPlace("settings", "Settings", "sliders-horizontal"), MenuPlace("get_started", "How to use", "circle-help"))

/**
 * The side menu, sliding in from the right: who is signed in, every page, then Settings and help. Closes with the
 * button, a tap outside, a swipe to the right or Back. [open] false lets it slide away before it is removed.
 */
@Composable
fun MenuDrawer(open: Boolean, name: String, avatar: String, current: String?, onClose: () -> Unit, onProfile: () -> Unit, onPick: (String) -> Unit, onGone: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    // 0 is closed, 1 fully open.
    val shown = remember { Animatable(0f) }
    LaunchedEffect(open) {
        shown.animateTo(if (open) 1f else 0f, tween(if (open) 300 else 220, easing = Motion.Sheet))
        if (!open) onGone()
    }
    BackHandler(enabled = open, onBack = onClose)
    OverlayMarker()
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value }.background(c.overlay).pointerInput(Unit) { detectTapGestures { onClose() } })
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .width(292.dp)
                .fillMaxHeight()
                .graphicsLayer { translationX = (1f - shown.value) * size.width }
                .clip(RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp))
                .background(c.sheet)
                .pointerInput(Unit) {
                    var dragged = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragged = 0f },
                        onDragEnd = { if (dragged > 48.dp.toPx()) onClose() else scope.launch { shown.animateTo(1f, tween(150)) } },
                        onHorizontalDrag = { change, delta ->
                            change.consume()
                            dragged = (dragged + delta).coerceAtLeast(0f)
                            scope.launch { shown.snapTo((1f - dragged / size.width).coerceIn(0f, 1f)) }
                        },
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.weight(1f).pressable(onProfile, scaleTo = 0.97f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    UserAvatar(avatar, name, 46.dp)
                    Column(Modifier.weight(1f)) {
                        Text(name, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("View profile", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
                SquareIconButton("x", "Close menu", onClose)
            }
            Column(Modifier.padding(top = 20.dp).weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PLACES.forEach { MenuRow(it, it.route == current, onPick) }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.divider))
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FOOT.forEach { MenuRow(it, it.route == current, onPick) }
            }
        }
    }
}

@Composable
private fun MenuRow(place: MenuPlace, on: Boolean, onPick: (String) -> Unit) {
    val c = Spent.colors
    Row(
        Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(if (on) c.accentSubtle else androidx.compose.ui.graphics.Color.Transparent)
            .pressable({ onPick(place.route) }, scaleTo = 0.98f).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LucideIcon(place.icon, size = 20.dp, tint = if (on) c.accentHover else c.textPrimary)
        Text(place.label, color = if (on) c.accentHover else c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
