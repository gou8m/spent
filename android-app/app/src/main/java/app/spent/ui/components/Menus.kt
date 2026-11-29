package app.spent.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import app.spent.ui.theme.Spent

/** Opens just under (or, with no room, above) the control it belongs to, [gapPx] away, and stays on screen. */
private class AnchoredBelow(private val gapPx: Int, private val marginPx: Int, private val onArrow: (Int) -> Unit = {}) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val center = anchorBounds.center.x
        val centered = center - popupContentSize.width / 2
        val x = centered.coerceIn(marginPx, (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx))
        onArrow(center - x)
        val below = anchorBounds.bottom + gapPx
        val y = if (below + popupContentSize.height <= windowSize.height - marginPx) below else (anchorBounds.top - gapPx - popupContentSize.height).coerceAtLeast(marginPx)
        return IntOffset(x, y)
    }
}

/** The website's select list: a rounded white panel under the field, as wide as the field, a check beside the chosen row. */
@Composable
fun <T> WebMenu(expanded: Boolean, onDismiss: () -> Unit, anchorWidth: Dp, options: List<Pair<T, String>>, selected: T?, onPick: (T) -> Unit) {
    if (!expanded) return
    val c = Spent.colors
    val density = LocalDensity.current
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    Popup(
        popupPositionProvider = remember { AnchoredBelow(with(density) { 6.dp.roundToPx() }, with(density) { 12.dp.roundToPx() }) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        AnimatedVisibility(shown, enter = fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.97f)) {
            Column(
                Modifier
                    .width(anchorWidth)
                    .heightIn(max = 288.dp)
                    .shadow(8.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.surface)
                    .verticalScroll(rememberScrollState())
                    .padding(4.dp),
            ) {
                options.forEach { (value, text) ->
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onPick(value) }) {
                        // The check sits in the 32dp gutter on the left, like the website's.
                        if (value == selected) {
                            Box(Modifier.padding(start = 10.dp).align(Alignment.CenterStart)) { LucideIcon("check", size = 14.dp, tint = c.accentHover) }
                        }
                        Text(text, color = c.textPrimary, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(start = 32.dp, end = 12.dp, top = 8.dp, bottom = 8.dp))
                    }
                }
            }
        }
    }
}

/** The small "(i)" next to a label. Tapping it opens a speech bubble under it, like the website's. */
@Composable
fun InfoPopover(text: String, modifier: Modifier = Modifier) {
    val c = Spent.colors
    val density = LocalDensity.current
    var open by remember { mutableStateOf(false) }
    val arrowX = remember { mutableIntStateOf(0) }
    Box(
        modifier.size(24.dp).clip(CircleShape).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { open = !open },
        contentAlignment = Alignment.Center,
    ) {
        LucideIcon("info", size = 14.dp, tint = c.textMuted)
        if (open) {
            val shown = remember { MutableTransitionState(false).apply { targetState = true } }
            Popup(
                popupPositionProvider = remember { AnchoredBelow(with(density) { 6.dp.roundToPx() }, with(density) { 12.dp.roundToPx() }) { arrowX.intValue = it } },
                onDismissRequest = { open = false },
                properties = PopupProperties(focusable = true),
            ) {
                AnimatedVisibility(shown, enter = fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.97f)) {
                    val surface = c.surface
                    Column(Modifier.width(256.dp)) {
                        Canvas(Modifier.fillMaxWidth().height(7.dp)) {
                            val half = 7.dp.toPx()
                            val x = arrowX.intValue.toFloat()
                            val p = Path().apply {
                                moveTo(x - half, size.height + 1f)
                                lineTo(x, 0f)
                                lineTo(x + half, size.height + 1f)
                                close()
                            }
                            drawPath(p, surface)
                        }
                        Box(
                            Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(surface).padding(14.dp),
                        ) {
                            Text(text, color = c.textSecondary, fontSize = 14.sp, lineHeight = 22.sp)
                        }
                    }
                }
            }
        }
    }
}
