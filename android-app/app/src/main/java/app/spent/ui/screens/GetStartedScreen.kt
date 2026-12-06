package app.spent.ui.screens

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.pressable
import kotlinx.coroutines.launch

// The walk-through uses its own fixed palette so it looks the same in every theme (same as the website /get-started).
private val Ink = Color(0xFF101320)
private val InkSoft = Color(0xFF4B5064)
private val Brand = Color(0xFF2654F0)
private val Gain = Color(0xFF08754A)
private val Tint = Color(0xFFE3EAFD)
private val Field = Color(0xFFECEEF3)
private val White = Color(0xFFFFFFFF)
private val Chip = Color(0x2E7F7F7F)

private class SlideDef(val top: Color, val bottom: Color, val fg: Color)

private val SLIDES = listOf(
    SlideDef(Color(0xFF1B2342), Color(0xFF0F1220), White),
    SlideDef(Color(0xFFDFE6FD), Color(0xFFF6F7FA), Ink),
    SlideDef(Color(0xFF1B2342), Color(0xFF0F1220), White),
)

/** The blue light in the top right corner of the two dark slides. */
private val GLOW = object : ShaderBrush() {
    override fun createShader(size: Size) = RadialGradientShader(Offset(size.width, 0f), size.width * 1.2f, listOf(Color(0xFF3A62E8), Color(0x003A62E8)))
}

/**
 * The first-time walk-through, full screen. Slides snap into place as you scroll vertically; the colour behind
 * glides into the next slide, and each slide rises in as it arrives.
 * Signed out (fresh install): Skip at the top and "Get started" at the end. Signed in (from Settings): a close button and Done.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GetStartedScreen(onDone: () -> Unit, signedIn: Boolean = true) {
    val pager = rememberPagerState { SLIDES.size }
    val scope = rememberCoroutineScope()
    val active = pager.currentPage
    val fg = SLIDES[active].fg
    val last = SLIDES.size - 1

    Box(Modifier.fillMaxSize().background(SLIDES[0].bottom)) {
        // One colour layer per slide; the one for the current slide fades in over the others.
        SLIDES.forEachIndexed { i, s ->
            val a by animateFloatAsState(if (active == i) 1f else 0f, tween(700), label = "layer$i")
            Box(Modifier.fillMaxSize().alpha(a).background(Brush.verticalGradient(listOf(s.top, s.bottom))).then(if (s.fg == White) Modifier.background(GLOW) else Modifier))
        }

        VerticalPager(pager, Modifier.fillMaxSize()) { page ->
            val shown by animateFloatAsState(if (pager.currentPage == page) 1f else 0f, tween(700), label = "rise$page")
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(start = 24.dp, end = 24.dp, top = 96.dp, bottom = 80.dp)
                    .graphicsLayer { alpha = shown; translationY = (1f - shown) * 24.dp.toPx() },
            ) {
                Column(
                    Modifier.fillMaxWidth().align(if (page == 0 || page == last) Alignment.BottomCenter else Alignment.Center),
                    verticalArrangement = Arrangement.Center,
                ) { SlideContent(page, signedIn, onDone) }
            }
        }

        // Header: wordmark and Skip or close.
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Spent.", color = if (fg == White) White else Brand, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.7).sp, modifier = Modifier.weight(1f))
            Box(
                Modifier.height(40.dp).clip(CircleShape).background(Chip).pressable(onDone).padding(horizontal = if (signedIn) 11.dp else 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (signedIn) LucideIcon("x", size = 18.dp, tint = fg, strokeWidth = 2.5f) else Text("Skip", color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Dots on the right edge.
        Column(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SLIDES.indices.forEach { i ->
                Box(
                    Modifier
                        .width(6.dp)
                        .height(if (active == i) 20.dp else 6.dp)
                        .alpha(if (active == i) 0.95f else 0.3f)
                        .clip(CircleShape)
                        .background(fg),
                )
            }
        }

        // Next, at the bottom of every slide but the last.
        if (active < last) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(Chip)
                    .pressable({ scope.launch { pager.animateScrollToPage(active + 1) } })
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Next", color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                LucideIcon("chevron-down", size = 16.dp, tint = fg, strokeWidth = 2.5f)
            }
        }
    }
}

@Composable
private fun SlideContent(page: Int, signedIn: Boolean, onDone: () -> Unit) {
    val fg = SLIDES[page].fg
    when (page) {
        0 -> {
            Kicker("How it works", fg)
            Heading("Your money, written down by you.", fg, 46)
            Lede("Simple, private and fully manual. Nothing to connect, nothing to allow.", fg)
        }
        1 -> {
            Kicker("Start with what you have", fg)
            Heading("Add it today. Then every payment.", fg)
            WhiteCard(Modifier.padding(top = 24.dp), padding = 18.dp) {
                Text("New account", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                FieldBox("Account name", "HDFC Savings")
                FieldBox("Current balance", "₹ 48,250.00")
            }
            WhiteCard(Modifier.padding(top = 14.dp), padding = 0.dp) {
                val rows = listOf(Triple("coffee", "Coffee", "-₹120"), Triple("briefcase", "Salary", "+₹60,000"))
                rows.forEachIndexed { i, (icon, label, amount) ->
                    if (i > 0) Box(Modifier.padding(horizontal = 18.dp).fillMaxWidth().height(1.dp).background(Color(0x0F101320)))
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TintIcon(icon)
                        Text(label, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(amount, color = if (amount.startsWith("+")) Gain else Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text("Add even the small ones: a missed entry makes a balance wrong.", color = fg.copy(alpha = 0.8f), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp))
        }
        else -> {
            Kicker("Manual, and yours", fg)
            Heading("Everything is what you entered.", fg, 42)
            Lede("Not connected to any bank, card, UPI app or aggregator. Spent asks for your name, email and date of birth, and never for SMS, contacts or location.", fg)
            Text("Budgets · Goals · Bills · Loans · People · Groups", color = fg.copy(alpha = 0.7f), fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
            Column(Modifier.padding(top = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WideButton(if (signedIn) "Done" else "Get started", White, Brand, 54.dp, 16.sp, onDone)
                if (!signedIn) WideButton("I already have an account", Color(0x2EFFFFFF), White, 50.dp, 15.sp, onDone)
            }
        }
    }
}

@Composable
private fun Kicker(text: String, fg: Color) {
    Text(text.uppercase(), color = fg.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
}

@Composable
private fun Heading(text: String, fg: Color, size: Int = 40) {
    Text(text, color = fg, fontSize = size.sp, lineHeight = (size * 1.05f).sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-size * 0.035f).sp, modifier = Modifier.padding(top = 14.dp))
}

@Composable
private fun Lede(text: String, fg: Color) {
    Text(text, color = fg.copy(alpha = 0.85f), fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp))
}

@Composable
private fun Pill(icon: String, text: String, faded: Boolean = false) {
    Row(
        Modifier.height(42.dp).alpha(if (faded) 0.8f else 1f).clip(CircleShape).background(White).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LucideIcon(icon, size = 20.dp, tint = Ink)
        Text(text, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WhiteCard(modifier: Modifier = Modifier, padding: Dp = 20.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .shadow(20.dp, RoundedCornerShape(26.dp), ambientColor = Ink.copy(alpha = 0.14f), spotColor = Ink.copy(alpha = 0.14f))
            .clip(RoundedCornerShape(26.dp))
            .background(White)
            .padding(vertical = padding)
            .padding(horizontal = if (padding == 0.dp) 0.dp else padding),
        content = content,
    )
}

@Composable
private fun FieldBox(label: String, value: String) {
    Text(label.uppercase(), color = InkSoft, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
    Box(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(15.dp)).background(Field).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
        Text(value, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun IconTitle(icon: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LucideIcon(icon, size = 18.dp, tint = Ink)
        Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun TintIcon(icon: String) {
    Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(Tint), contentAlignment = Alignment.Center) {
        LucideIcon(icon, size = 18.dp, tint = Brand)
    }
}

@Composable
private fun Tile(icon: String, title: String, text: String, modifier: Modifier) {
    Column(modifier.heightIn(min = 118.dp).clip(RoundedCornerShape(22.dp)).background(White).padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
        LucideIcon(icon, size = 26.dp, tint = Brand)
        Column {
            Text(title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text(text, color = InkSoft, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun WideButton(text: String, bg: Color, fg: Color, height: Dp, size: TextUnit, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(height).clip(CircleShape).background(bg).pressable(onClick), contentAlignment = Alignment.Center) {
        Text(text, color = fg, fontSize = size, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
    }
}
