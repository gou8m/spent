package app.spent.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * One line of money that gets smaller until it fits, so a very large figure is never cut off: a missing digit
 * would show a different amount.
 */
@Composable
fun FitText(
    text: String,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier,
    letterSpacing: TextUnit = 0.sp,
) {
    // Measured again only when the figure gets longer or shorter, so a counting animation does not flicker.
    var scale by remember(text.length) { mutableStateOf(1f) }
    var fits by remember(text.length) { mutableStateOf(false) }
    Text(
        text,
        color = color,
        fontSize = fontSize * scale,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing * scale,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.drawWithContent { if (fits) drawContent() },
        onTextLayout = { if (it.didOverflowWidth && scale > 0.4f) scale *= 0.92f else fits = true },
    )
}
