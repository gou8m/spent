package app.spent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.data.WrappedCard
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.pressable
import app.spent.ui.components.spoken

/**
 * The year-end card on Home, between the greeting and the balance. The server decides when it shows (30 December to
 * 31 January) and which of the two it is; tapping it opens Wrapped inside the app.
 * The same in light and dark: it is its own night sky.
 */
@Composable
fun WrappedHomeCard(card: WrappedCard, onOpen: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(26.dp)
    val title = if (card.ready) "Your ${card.year} is wrapped" else "A new year is here"
    val line = if (card.ready) "See where your year went." else "Start ${card.year + 1} fresh with Spent."
    // this year's colours
    val (base, topCorner, bottomCorner) = app.spent.ui.wrapped.cardColours(card.year)
    Box(
        modifier.fillMaxWidth().clip(shape).background(base).drawBehind {
            drawRect(Brush.radialGradient(listOf(topCorner, Color.Transparent), center = Offset(size.width, 0f), radius = size.width * 0.62f))
            drawRect(Brush.radialGradient(listOf(bottomCorner, Color.Transparent), center = Offset(0f, size.height * 1.1f), radius = size.width * 0.66f))
        }.pressable(onOpen, scaleTo = 0.985f),
    ) {
        // The big outlined year behind the words: decoration only.
        Text(
            (if (card.ready) card.year else card.year + 1).toString(),
            style = TextStyle(color = Color.White.copy(alpha = 0.18f), fontSize = 84.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-4).sp, drawStyle = Stroke(width = 3f)),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 24.dp).clearAndSetSemantics {},
        )
        Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 18.dp)) {
            Text(title, color = Color.White, fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp, modifier = Modifier.padding(end = 34.dp))
            Text(line, color = Color(0xFFC3CAF0), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 3.dp))
            Row(
                Modifier.padding(top = 14.dp).height(36.dp).clip(CircleShape).background(Color.White).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (card.ready) LucideIcon("play", size = 13.dp, tint = Color(0xFF101320), strokeWidth = 3f, modifier = Modifier.padding(end = 7.dp))
                Text(if (card.ready) "Watch" else "Open", color = Color(0xFF101320), fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        // A comfortable touch area around a small circle.
        Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(44.dp).spoken("Hide this card").pressable(onDismiss, scaleTo = 0.9f), contentAlignment = Alignment.Center) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                LucideIcon("x", size = 14.dp, tint = Color.White, strokeWidth = 2.6f)
            }
        }
    }
}
