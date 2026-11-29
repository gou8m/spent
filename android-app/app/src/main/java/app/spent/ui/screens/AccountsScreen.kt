package app.spent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.formatMoney
import app.spent.ui.components.EmptyState
import app.spent.ui.components.HeroCard
import app.spent.ui.components.IconChip
import app.spent.ui.components.Pill
import app.spent.ui.components.ScreenTitle
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.theme.Spent

@Composable
fun AccountsScreen(container: AppContainer) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.accounts.start() }
    val state by container.repo.accounts.state.collectAsStateWithLifecycle()
    val accounts = state.data

    LazyColumn(
        Modifier.fillMaxSize().background(c.bg),
        contentPadding = PaddingValues(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "head") { Box(Modifier.statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) { ScreenTitle("Accounts") } }
        if (accounts == null) {
            items(4, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(84.dp)) }
        } else if (accounts.isEmpty()) {
            item { EmptyState("wallet", "No accounts yet", "Add a bank, cash or card account to start tracking balances.") }
        } else {
            val currency = container.userCurrency()
            val active = accounts.filter { !it.isArchived }
            val assets = active.filter { it.currency == currency && it.type != "CREDIT_CARD" }.sumOf { it.balance ?: it.startingBalance }
            val owed = active.filter { it.currency == currency && it.type == "CREDIT_CARD" }.sumOf { maxOf(0L, -(it.balance ?: it.startingBalance)) }
            item(key = "net") {
                Box(Modifier.padding(horizontal = 20.dp)) {
                    HeroCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Net worth", color = c.textOnAccent.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(formatMoney(assets - owed, currency), color = c.textOnAccent, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.5).sp, maxLines = 1)
                            val pill = if (c.isDark) androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.1f) else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Pill("Assets ${formatMoney(assets, currency)}", background = pill, content = c.textOnAccent)
                            }
                            Pill("Owed ${formatMoney(owed, currency)}", background = pill, content = c.textOnAccent)
                        }
                    }
                }
            }
            val groups = listOf("Cash & bank" to active.filter { it.type != "CREDIT_CARD" }, "Credit" to active.filter { it.type == "CREDIT_CARD" })
            groups.filter { it.second.isNotEmpty() }.forEach { (title, list) ->
                item(key = "t-$title") { SectionLabel(title, Modifier.padding(horizontal = 24.dp).padding(top = 8.dp)) }
                items(list, key = { it.id }) { a ->
                    SurfaceCard(Modifier.padding(horizontal = 20.dp), onClick = {}) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            IconChip(a.icon, a.color, size = 52.dp)
                            Column(Modifier.weight(1f)) {
                                Text(a.name, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(a.type.lowercase().replaceFirstChar { it.uppercase() }.replace('_', ' '), color = c.textSecondary, fontSize = 12.5.sp)
                            }
                            Text(formatMoney(a.balance ?: a.startingBalance, a.currency), color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
