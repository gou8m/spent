package app.spent.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.pressable
import kotlinx.coroutines.launch

// The walk-through uses its own fixed palette so it looks the same in every theme (same as the website /get-started).
private val Ink = Color(0xFF14231A)
private val InkSoft = Color(0xFF4A5D50)
private val Green = Color(0xFF1B6B33)
private val Mint = Color(0xFFD3E5D3)
private val Field = Color(0xFFE8EEE9)
private val White = Color(0xFFFFFFFF)
private val Chip = Color(0x2E7F7F7F)

private class SlideDef(val top: Color, val bottom: Color, val fg: Color)

private val SLIDES = listOf(
    SlideDef(Color(0xFF2E8A4A), Color(0xFF14502A), White),
    SlideDef(Color(0xFFD3E5D3), Color(0xFFEAF3E6), Ink),
    SlideDef(Color(0xFFEAF3E6), Color(0xFFF4FAF2), Ink),
    SlideDef(Color(0xFFF4FAF2), Color(0xFFE8EEE9), Ink),
    SlideDef(Color(0xFFE8EEE9), Color(0xFFF6E7D3), Ink),
    SlideDef(Color(0xFFF6E7D3), Color(0xFFD6E4F7), Ink),
    SlideDef(Color(0xFF2E8A4A), Color(0xFF1B6B33), White),
)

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

    Box(Modifier.fillMaxSize().background(Green)) {
        // One colour layer per slide; the one for the current slide fades in over the others.
        SLIDES.forEachIndexed { i, s ->
            val a by animateFloatAsState(if (active == i) 1f else 0f, tween(700), label = "layer$i")
            Box(Modifier.fillMaxSize().alpha(a).background(Brush.verticalGradient(listOf(s.top, s.bottom))))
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
            Text("Spent.", color = fg, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.7).sp, modifier = Modifier.weight(1f))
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

@OptIn(ExperimentalLayoutApi::class)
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
            Kicker("01 · What it asks for", fg)
            Heading("Four details. No permissions.", fg)
            Column(Modifier.padding(top = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill("user-round", "Name")
                Pill("mail", "Email")
                Pill("calendar-days", "Date of birth")
                Pill("phone", "Phone (optional)", faded = true)
            }
            FlowRow(Modifier.padding(top = 28.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Bank login", "SMS", "Contacts", "Location").forEach { StrikePill(it) }
            }
        }
        2 -> {
            Kicker("02 · Your bank account", fg)
            Heading("Add it with today’s balance.", fg)
            Lede("Just a name and what is in it now.", fg)
            WhiteCard(Modifier.padding(top = 24.dp)) {
                Text("New account", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                FieldBox("Account name", "HDFC Savings")
                FieldBox("Current balance", "₹ 48,250.00")
                Box(Modifier.padding(top = 16.dp).fillMaxWidth().height(50.dp).clip(CircleShape).background(Green), contentAlignment = Alignment.Center) {
                    Text("Add account", color = White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        3 -> {
            Kicker("03 · Credit card and cash", fg)
            Heading("Card limit. Cash in hand.", fg)
            WhiteCard(Modifier.padding(top = 20.dp), padding = 18.dp) {
                IconTitle("credit-card", "Credit card")
                FieldBox("Card name", "Axis Card")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) { FieldBox("Credit limit", "₹ 1,00,000") }
                    Column(Modifier.weight(1f)) { FieldBox("Already used", "₹ 12,400") }
                }
            }
            WhiteCard(Modifier.padding(top = 14.dp), padding = 18.dp) {
                IconTitle("wallet", "Cash")
                FieldBox("Cash in hand", "₹ 3,500.00")
            }
        }
        4 -> {
            Kicker("04 · Then, every transaction", fg)
            Heading("Add every one. Even the small ones.", fg)
            WhiteCard(Modifier.padding(top = 24.dp), padding = 0.dp) {
                val rows = listOf(
                    Triple("coffee", "Coffee", "-₹120"),
                    Triple("briefcase", "Salary", "+₹60,000"),
                    Triple("arrow-left-right", "Savings to Cash", "₹2,000"),
                )
                rows.forEachIndexed { i, (icon, label, amount) ->
                    if (i > 0) Box(Modifier.padding(horizontal = 18.dp).fillMaxWidth().height(1.dp).background(Color(0xFFE3EAE5)))
                    Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MintIcon(icon)
                        Text(label, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(amount, color = if (amount.startsWith("+")) Green else Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(White).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LucideIcon("triangle-alert", size = 22.dp, tint = Color(0xFF8A5A2B))
                Text("One missed payment makes a balance wrong, and that leads to confusion.", color = Color(0xFF6B4A22), fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp, modifier = Modifier.weight(1f))
            }
        }
        5 -> {
            Kicker("05 · More than spending", fg)
            Heading("Loans, people and groups.", fg)
            Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tile("handshake", "Loans", "Also ones outside Spent, with interest.", Modifier.weight(1f))
                    Tile("users", "People", "A chat for every person, shop or bank.", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tile("users-round", "Groups", "Split a trip. See who owes whom.", Modifier.weight(1f))
                    Tile("target", "Budgets, goals", "Limits and savings, tracked.", Modifier.weight(1f))
                }
            }
            Row(
                Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(White).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(Mint), contentAlignment = Alignment.Center) {
                    Text("R", color = Green, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column(Modifier.weight(1f)) {
                    Text("Ravi owes you", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Goa trip", color = InkSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Text("₹1,000", color = Green, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        else -> {
            Kicker("06 · Manual, for now", fg)
            Heading("Everything is what you entered.", fg, 42)
            Lede("Not connected to any bank, card, UPI app or aggregator. If that ever changes, it would be optional and ask you first.", fg)
            Column(Modifier.padding(top = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WideButton(if (signedIn) "Done" else "Get started", White, Green, 54.dp, 16.sp, onDone)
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
private fun StrikePill(text: String) {
    Box(Modifier.height(36.dp).clip(CircleShape).background(Color(0x12142318)).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        Text(text, color = InkSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold, textDecoration = TextDecoration.LineThrough)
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
private fun MintIcon(icon: String) {
    Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(Mint), contentAlignment = Alignment.Center) {
        LucideIcon(icon, size = 18.dp, tint = Green)
    }
}

@Composable
private fun Tile(icon: String, title: String, text: String, modifier: Modifier) {
    Column(modifier.heightIn(min = 118.dp).clip(RoundedCornerShape(22.dp)).background(White).padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
        LucideIcon(icon, size = 26.dp, tint = Green)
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
