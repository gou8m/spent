package app.spent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.Category
import app.spent.data.SWATCH_IDS
import app.spent.data.formatMoney
import app.spent.ui.components.EmptyState
import app.spent.ui.components.FormSheet
import app.spent.ui.components.IconChip
import app.spent.ui.components.IconPicker
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.Segmented
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.components.SwatchPicker
import app.spent.ui.theme.Spent
import kotlinx.coroutines.launch

private val CATEGORY_ICONS = listOf(
    "shopping-cart", "utensils", "coffee", "car", "bus", "fuel", "house", "zap", "wifi", "phone", "heart-pulse", "graduation-cap",
    "gift", "plane", "shirt", "film", "gamepad-2", "dumbbell", "briefcase", "banknote", "piggy-bank", "baby", "paw-print", "wrench",
)

@Composable
fun CategoriesScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    LaunchedEffect(Unit) { container.repo.categories.start() }
    val state by container.repo.categories.state.collectAsStateWithLifecycle()
    val data = state.data
    var type by remember { mutableStateOf("EXPENSE") }
    var editing by remember { mutableStateOf<Category?>(null) }
    var adding by remember { mutableStateOf(false) }
    val currency = container.userCurrency()

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { StackHeader("Categories", onBack) { SquareIconButton("plus", "New category", { adding = true }, filled = true) } }
        item { Segmented(listOf("EXPENSE" to "Expense", "INCOME" to "Income"), type, { type = it }, Modifier.padding(horizontal = 20.dp)) }
        if (data == null) {
            items(5, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(64.dp)) }
        } else {
            val list = data.categories.filter { it.type == type }.sortedWith(compareBy({ it.isArchived }, { it.sortOrder }))
            if (list.isEmpty()) item { EmptyState("tag", "No categories", "Add one to organise your ${type.lowercase()}.") { PrimaryButton("New category", { adding = true }, Modifier.padding(horizontal = 20.dp), icon = "plus") } }
            items(list, key = { it.id }) { cat ->
                SurfaceCard(Modifier.padding(horizontal = 20.dp), onClick = { editing = cat }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconChip(cat.icon, cat.color, size = 44.dp)
                        Column(Modifier.weight(1f)) {
                            Text(cat.name, color = if (cat.isArchived) c.textSecondary else c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            val month = data.monthTotals[cat.id] ?: 0L
                            Text(if (cat.isArchived) "Archived" else "${formatMoney(month, currency, 0)} this month", color = c.textSecondary, fontSize = 12.5.sp)
                        }
                    }
                }
            }
        }
    }
    editing?.let { cat -> CategoryFormSheet(container, cat, type, onClose = { editing = null }, onSaved = { editing = null }) }
    if (adding) CategoryFormSheet(container, null, type, onClose = { adding = false }, onSaved = { adding = false })
}

@Composable
private fun CategoryFormSheet(container: AppContainer, editing: Category?, defaultType: String, onClose: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var type by remember { mutableStateOf(editing?.type ?: defaultType) }
    var icon by remember { mutableStateOf(editing?.icon ?: "tag") }
    var color by remember { mutableStateOf(editing?.color ?: "emerald") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    FormSheet(
        if (editing != null) "Edit category" else "New category",
        onClose,
        onSave = {
            error = null
            if (name.isBlank()) return@FormSheet run { error = "Name is required" }
            val payload = mapOf("name" to name.trim(), "type" to type, "icon" to icon, "color" to color)
            saving = true
            scope.launch {
                val problem = if (editing != null) container.repo.act("updateCategoryAction", editing.id, payload) else container.repo.act("createCategoryAction", payload)
                saving = false
                if (problem != null) error = problem else onSaved()
            }
        },
        saving = saving,
        error = error,
        extraActions = if (editing != null) {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(
                        if (editing.isArchived) "Restore" else "Archive",
                        {
                            scope.launch {
                                val problem = container.repo.act("setCategoryArchivedAction", editing.id, !editing.isArchived)
                                if (problem != null) error = problem else onSaved()
                            }
                        },
                        Modifier.weight(1f),
                        icon = "archive",
                    )
                    SecondaryButton(
                        "Delete",
                        {
                            scope.launch {
                                val problem = container.repo.act("deleteCategoryAction", editing.id)
                                if (problem != null) error = problem else onSaved()
                            }
                        },
                        Modifier.weight(1f),
                        icon = "trash-2",
                        destructive = true,
                    )
                }
            }
        } else {
            null
        },
    ) {
        if (editing == null) Segmented(listOf("EXPENSE" to "Expense", "INCOME" to "Income"), type, { type = it })
        PillField("Name", name, { name = it }, placeholder = "e.g. Groceries")
        SectionLabel("Icon")
        IconPicker(icon, CATEGORY_ICONS, color) { icon = it }
        SectionLabel("Colour")
        SwatchPicker(color, SWATCH_IDS) { color = it }
    }
}
