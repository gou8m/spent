package app.spent.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateDpAsState
import app.spent.ui.theme.Spent

/** The website's pill switcher: a green pill glides under the chosen option with a soft spring. */
@Composable
fun <T> SlidingTabs(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = Spent.colors
    val density = LocalDensity.current
    val widths = remember { mutableStateMapOf<Int, Int>() }
    val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val startPx = (0 until index).sumOf { widths[it] ?: 0 }
    val start by animateDpAsState(with(density) { startPx.toDp() } + 4.dp * index, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow), label = "tabStart")
    val width by animateDpAsState(with(density) { (widths[index] ?: 0).toDp() }, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow), label = "tabWidth")
    Box(modifier.clip(CircleShape).background(c.surface2).padding(4.dp)) {
        if ((widths[index] ?: 0) > 0) {
            Box(
                Modifier.offset(x = start).width(width).height(36.dp)
                    .shadow(6.dp, CircleShape, ambientColor = c.accent.copy(alpha = 0.25f), spotColor = c.accent.copy(alpha = 0.25f))
                    .background(c.accent, CircleShape),
            )
        }
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
            options.forEachIndexed { i, (value, label) ->
                val on = i == index
                val tint by animateColorAsState(if (on) c.textOnAccent else c.textPrimary, label = "tabTint")
                Box(
                    Modifier.height(36.dp).onSizeChanged { widths[i] = it.width }
                        .clip(CircleShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(value) }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, color = tint, fontSize = 14.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}
