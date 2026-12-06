package app.spent.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import app.spent.ui.theme.Spent

/**
 * The look of every card, field and raised control: the fill, a hairline border and, in light, a soft shadow.
 * A see-through tint gets no shadow, which would otherwise show through it.
 */
@Composable
fun Modifier.card(shape: Shape, color: Color = Spent.colors.surface2): Modifier {
    val c = Spent.colors
    val lifted = !c.isDark && color.alpha == 1f
    return this
        .then(if (lifted) Modifier.shadow(4.dp, shape, ambientColor = c.textPrimary.copy(alpha = 0.08f), spotColor = c.textPrimary.copy(alpha = 0.12f)) else Modifier)
        .clip(shape)
        .background(color)
        .border(1.dp, c.border, shape)
}
