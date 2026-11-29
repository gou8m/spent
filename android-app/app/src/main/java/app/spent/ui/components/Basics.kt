package app.spent.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.theme.Spent
import app.spent.ui.theme.swatchFor

/** A press that squeezes the element slightly and springs back: the small touch that makes taps feel physical. */
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true, scaleTo: Float = 0.97f): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) scaleTo else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "press")
    return this
        .scale(scale)
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = Spent.colors.surface2,
    shape: Shape = RoundedCornerShape(22.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit,
) {
    val base = modifier.clip(shape).background(color)
    Box(modifier = (if (onClick != null) base.pressable(onClick, scaleTo = 0.985f) else base).padding(contentPadding)) { content() }
}

/** The green hero card (Total Balance, Net worth): same accent colour as the add button. */
@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Spent.colors.heroBrush)
            .padding(horizontal = 24.dp, vertical = 28.dp),
    ) { content() }
}

@Composable
fun IconChip(icon: String, color: String, size: Dp = 44.dp, modifier: Modifier = Modifier, flat: Boolean = false) {
    val swatch = swatchFor(color, Spent.colors.isDark)
    Box(
        modifier = modifier.size(size).clip(RoundedCornerShape(if (size >= 52.dp) 18.dp else 14.dp)).background(if (flat) Spent.colors.surface else swatch.bg),
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, size = size * 0.5f, tint = swatch.fg) }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, background: Color, content: Color) {
    Box(modifier.clip(CircleShape).background(background).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text(text, color = content, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, leadingIcon: String? = null) {
    val c = Spent.colors
    val bg by animateColorAsState(if (selected) c.accentSubtle else c.surface2, label = "chipBg")
    val border by animateColorAsState(if (selected) c.accent else Color.Transparent, label = "chipBorder")
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(bg)
            .border(2.dp, border, CircleShape)
            .pressable(onClick)
            // The website's px-3.5 sits inside its 2px border, so the label is 16dp from the edge.
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (leadingIcon != null) LucideIcon(leadingIcon, size = 16.dp, tint = if (selected) c.accentHover else c.textSecondary)
        Text(label, color = if (selected) c.accentHover else c.textPrimary, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
/** The website's primary button: md is 52dp with 18dp corners; [large] is the sheet and form size, 60dp with 22dp corners. */
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, loading: Boolean = false, enabled: Boolean = true, icon: String? = null, large: Boolean = false, corner: Dp? = null, bold: Boolean = !large) {
    val c = Spent.colors
    val shape = RoundedCornerShape(corner ?: if (large) 22.dp else 18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (large) 60.dp else 52.dp)
            .shadow(if (enabled) 10.dp else 0.dp, shape, ambientColor = c.accent.copy(alpha = 0.28f), spotColor = c.accent.copy(alpha = 0.28f))
            .clip(shape)
            .background(if (enabled) c.accent else c.accent.copy(alpha = 0.4f))
            .pressable({ if (!loading) onClick() }, enabled = enabled),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = c.textOnAccent, strokeWidth = 2.5.dp)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) LucideIcon(icon, size = 18.dp, tint = c.textOnAccent, strokeWidth = 2.5f)
                Text(text, color = c.textOnAccent, fontSize = if (large) (if (bold) 17.sp else 16.sp) else 15.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: String? = null, destructive: Boolean = false, enabled: Boolean = true, onCard: Boolean = false) {
    val c = Spent.colors
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (onCard) c.surface else if (destructive) c.expenseSubtle else c.surface2)
            .pressable(onClick, enabled = enabled)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) LucideIcon(icon, size = 18.dp, tint = if (destructive) c.expense else c.textPrimary)
            Text(text, color = if (destructive) c.expense else c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        color = Spent.colors.textSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.325.sp,
    )
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, color = Spent.colors.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** The 44dp rounded-square buttons used in headers (back, bell, menu, add...). */
@Composable
fun SquareIconButton(icon: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = false) {
    val c = Spent.colors
    Box(
        modifier = modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(if (filled) c.accent else c.surface2).pressable(onClick, scaleTo = 0.92f),
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, size = 22.dp, tint = if (filled) c.textOnAccent else c.textPrimary, strokeWidth = if (filled) 2.5f else 2f) }
}

@Composable
fun BackHeader(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, bottomPadding: Dp = 0.dp, action: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SquareIconButton("chevron-left", "Back", onBack)
        Box(Modifier.weight(1f)) { ScreenTitle(title) }
        action?.invoke()
    }
}

@Composable
fun EmptyState(icon: String, title: String, description: String, modifier: Modifier = Modifier, action: @Composable (() -> Unit)? = null) {
    val c = Spent.colors
    Column(modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(88.dp).clip(RoundedCornerShape(26.dp)).background(c.accentSubtle), contentAlignment = Alignment.Center) {
            LucideIcon(icon, size = 40.dp, tint = c.accentHover, strokeWidth = 1.75f)
        }
        Text(title, color = c.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Text(description, color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 20.sp)
        action?.invoke()
    }
}

/** A rounded placeholder block with a soft shimmer, for content that is on its way. */
@Composable
fun Skeleton(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(22.dp)) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "shimmer")
    val a by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(900), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "shimmerAlpha",
    )
    Box(modifier.clip(shape).background(Spent.colors.surface2).alpha(a))
}

@Composable
fun Divider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Spent.colors.divider))
}

@Composable
fun BoxScope.Dot(color: Color, size: Dp = 8.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color).align(Alignment.Center))
}

val BorderNone = BorderStroke(0.dp, Color.Transparent)
val Gap = Modifier.width(12.dp)

/** A small centred figure on the green card: a label over a value, on a soft white tile. */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val c = Spent.colors
    Column(
        modifier.clip(RoundedCornerShape(28.dp)).background(Color.White.copy(alpha = 0.2f)).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = c.heroTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(value, color = c.heroText, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
