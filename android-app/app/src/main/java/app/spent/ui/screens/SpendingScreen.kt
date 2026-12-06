package app.spent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.Category
import app.spent.data.formatMoney
import app.spent.ui.components.BackHeader
import app.spent.ui.components.EmptyState
import app.spent.ui.components.FitText
import app.spent.ui.components.IconChip
import app.spent.ui.components.LoadFailed
import app.spent.ui.components.Segmented
import app.spent.ui.components.Skeleton
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.card
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** Where the money went this month, category by category. Changing the categories is one tap away, under Edit. */
@Composable
fun SpendingScreen(container: AppContainer, onEdit: () -> Unit, onSeeAll: (Category) -> Unit, onBack: () -> Unit) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.categories.start() }
    val state by container.repo.categories.state.collectAsStateWithLifecycle()
    val data = state.data
    var type by remember { mutableStateOf("EXPENSE") }
    var detail by remember { mutableStateOf<Category?>(null) }
    val currency = container.userCurrency()
    val month = LocalDate.now().month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

    val all = data?.categories.orEmpty()
    val ofType = all.filter { it.type == type }
    // A subcategory's money counts in its main category.
    fun total(cat: Category): Long = (data?.monthTotals?.get(cat.id) ?: 0L) + ofType.filter { it.parentId == cat.id }.sumOf { data?.monthTotals?.get(it.id) ?: 0L }
    val rows = ofType.filter { it.parentId == null }.map { it to total(it) }.filter { it.second > 0 }.sortedByDescending { it.second }
    val sum = rows.sumOf { it.second }

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 80.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "head") {
            BackHeader("Categories", onBack, Modifier.statusBarsPadding().padding(top = 20.dp)) {
                Box(Modifier.height(44.dp).card(CircleShape).pressable(onEdit, scaleTo = 0.95f).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                    Text("Edit", color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        item(key = "type") { Segmented(listOf("EXPENSE" to "Spent", "INCOME" to "Received"), type, { type = it }, Modifier.padding(horizontal = 20.dp).fillMaxWidth()) }
        if (state.stale) item(key = "stale") { StaleBanner(state.offline, state.refreshing, { container.repo.categories.refresh() }, Modifier.padding(horizontal = 20.dp)) }
        if (state.failed) {
            item(key = "failed") { LoadFailed(state.error, { container.repo.categories.refresh() }) }
        } else if (data == null) {
            items(5, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(76.dp)) }
        } else {
            item(key = "total") {
                Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.heroBrush).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${if (type == "EXPENSE") "Spent" else "Received"} in $month", color = c.heroTextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    FitText(formatMoney(sum, currency), c.heroText, 36.sp, FontWeight.ExtraBold, Modifier.padding(top = 2.dp), letterSpacing = (-1.1).sp)
                }
            }
            if (rows.isEmpty()) {
                item(key = "empty") { EmptyState("tags", "Nothing yet in $month", "Amounts appear here as you add transactions.") }
            }
            items(rows, key = { it.first.id }) { (cat, amount) ->
                val share = if (sum > 0) amount.toDouble() / sum else 0.0
                Row(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().card(RoundedCornerShape(22.dp)).pressable({ detail = cat }, scaleTo = 0.99f).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconChip(cat.icon, cat.color, size = 46.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(cat.name, color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(formatMoney(amount, currency, 0), color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(c.surface3)) {
                                Box(Modifier.fillMaxWidth(share.toFloat().coerceIn(0.02f, 1f)).fillMaxHeight().clip(CircleShape).background(c.accent))
                            }
                            Text("${(share * 100).roundToInt()}%", color = c.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    detail?.let { cat ->
        CategoryDetailSheet(
            container, cat, all, currency,
            onClose = { detail = null },
            onEdit = {},
            onMerge = {},
            onToggleArchive = {},
            onSeeAll = { onSeeAll(cat); detail = null },
            showActions = false,
        )
    }
}
