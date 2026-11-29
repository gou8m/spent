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
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextOverflow
import app.spent.ui.components.BackHeader
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.pressable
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
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { container.repo.categories.start() }
    val state by container.repo.categories.state.collectAsStateWithLifecycle()
    val data = state.data
    var type by remember { mutableStateOf("EXPENSE") }
    var editing by remember { mutableStateOf<Category?>(null) }
    var addingParent by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(setOf<String>()) }
    var showArchived by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Category?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val currency = container.userCurrency()

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 160.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item(key = "head") { BackHeader("Categories", onBack, Modifier.statusBarsPadding().padding(top = 20.dp)) { SquareIconButton("plus", "New category", { adding = true }, filled = true) } }
        item(key = "type") { Segmented(listOf("EXPENSE" to "Expense", "INCOME" to "Income"), type, { type = it }, Modifier.padding(horizontal = 20.dp)) }
        if (data == null) {
            items(5, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(76.dp)) }
        } else {
            val ofType = data.categories.filter { it.type == type }.sortedWith(compareBy({ it.sortOrder }, { it.name }))
            val active = ofType.filter { !it.isArchived }
            val archived = ofType.filter { it.isArchived }
            val topLevel = active.filter { it.parentId == null }
            val children = active.filter { it.parentId != null }.groupBy { it.parentId }
            fun total(cat: Category): Long = (data.monthTotals[cat.id] ?: 0L) + (children[cat.id] ?: emptyList()).sumOf { data.monthTotals[it.id] ?: 0L }
            if (active.isEmpty()) {
                item(key = "empty") { EmptyState("tags", "No categories yet", "Add a category to start organizing your transactions.") }
            } else {
                item(key = "list-$type") {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        topLevel.forEach { cat ->
                            val kids = children[cat.id] ?: emptyList()
                            val open = cat.id in expanded
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(c.surface2).animateContentSize()) {
                                Row(Modifier.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.weight(1f).pressable({ editing = cat }, scaleTo = 0.99f).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        IconChip(cat.icon, cat.color, size = 52.dp, flat = true)
                                        Column(Modifier.weight(1f)) {
                                            Text(cat.name, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val summary = if (kids.isEmpty()) "No subcategories" else "${kids.size} ${if (kids.size == 1) "subcategory" else "subcategories"}"
                                            Text("$summary · ${formatMoney(total(cat), currency, 0)} this month", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
                                        }
                                    }
                                    if (kids.isNotEmpty()) {
                                        val turn by animateFloatAsState(if (open) 180f else 0f, label = "catChevron")
                                        Box(Modifier.size(36.dp).clip(CircleShape).pressable({ expanded = if (open) expanded - cat.id else expanded + cat.id }, scaleTo = 0.9f), contentAlignment = Alignment.Center) {
                                            LucideIcon("chevron-down", size = 20.dp, tint = c.textSecondary, modifier = Modifier.rotate(turn))
                                        }
                                    }
                                    CategoryMenu(cat, onEdit = { editing = cat }, onAddSub = { addingParent = cat.id }, onArchive = { scope.launch { val p = container.repo.act("setCategoryArchivedAction", cat.id, true); if (p != null) message = p } }, onDelete = { deleting = cat })
                                }
                                if (open) {
                                    Column(Modifier.padding(start = 76.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        kids.forEach { kid ->
                                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surface).padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Row(Modifier.weight(1f).pressable({ editing = kid }, scaleTo = 0.99f).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    IconChip(kid.icon, kid.color, size = 32.dp, flat = true)
                                                    Column(Modifier.weight(1f)) {
                                                        Text(kid.name, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("${formatMoney(data.monthTotals[kid.id] ?: 0L, currency, 0)} this month", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                                                    }
                                                }
                                                CategoryMenu(kid, onEdit = { editing = kid }, onAddSub = null, onArchive = { scope.launch { val p = container.repo.act("setCategoryArchivedAction", kid.id, true); if (p != null) message = p } }, onDelete = { deleting = kid })
                                            }
                                        }
                                        Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(14.dp)).dashedBorder(c.accentBorder, 14.dp).pressable({ addingParent = cat.id }, scaleTo = 0.98f), contentAlignment = Alignment.Center) {
                                            Text("Add subcategory", color = c.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (archived.isNotEmpty()) item(key = "archived") {
                Column(Modifier.padding(horizontal = 20.dp).animateContentSize()) {
                    Row(Modifier.fillMaxWidth().pressable({ showArchived = !showArchived }, scaleTo = 0.99f).padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("ARCHIVED (${archived.size})", color = c.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp)
                        LucideIcon(if (showArchived) "chevron-up" else "chevron-down", size = 18.dp, tint = c.textSecondary)
                    }
                    if (showArchived) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        archived.forEach { cat ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surface2).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                IconChip(cat.icon, cat.color, size = 40.dp, flat = true)
                                Text(cat.name, color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Row(Modifier.height(36.dp).clip(CircleShape).background(c.surface).pressable({ scope.launch { val p = container.repo.act("setCategoryArchivedAction", cat.id, false); if (p != null) message = p } }, scaleTo = 0.95f).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LucideIcon("archive-restore", size = 14.dp, tint = c.accentHover, strokeWidth = 2.25f)
                                    Text("Restore", color = c.accentHover, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            if (message != null) item(key = "msg") { Text(message!!, color = c.expense, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 24.dp)) }
        }
    }
    editing?.let { cat -> CategoryFormSheet(container, cat, type, null, onClose = { editing = null }, onSaved = { editing = null }) }
    if (adding) CategoryFormSheet(container, null, type, null, onClose = { adding = false }, onSaved = { adding = false })
    addingParent?.let { id -> CategoryFormSheet(container, null, type, id, onClose = { addingParent = null }, onSaved = { addingParent = null }) }
    deleting?.let { cat ->
        SpentSheet(onDismiss = { deleting = null }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Delete \"${cat.name}\"?", color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("If it has transactions it is archived instead.", color = c.textSecondary, fontSize = 14.sp)
                SecondaryButton("Delete", { scope.launch { val p = container.repo.act("deleteCategoryAction", cat.id); deleting = null; if (p != null) message = p } }, Modifier.fillMaxWidth(), destructive = true)
                SecondaryButton("Cancel", { deleting = null }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CategoryMenu(cat: Category, onEdit: () -> Unit, onAddSub: (() -> Unit)?, onArchive: () -> Unit, onDelete: () -> Unit) {
    val c = Spent.colors
    var open by remember { mutableStateOf(false) }
    Box {
        Box(Modifier.size(36.dp).clip(CircleShape).pressable({ open = true }, scaleTo = 0.9f), contentAlignment = Alignment.Center) { LucideIcon("ellipsis", size = 18.dp, tint = c.textSecondary) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = c.surface) {
            DropdownMenuItem(text = { Text("Edit", color = c.textPrimary, fontWeight = FontWeight.SemiBold) }, leadingIcon = { LucideIcon("pencil", size = 14.dp, tint = c.textPrimary) }, onClick = { open = false; onEdit() })
            if (onAddSub != null) DropdownMenuItem(text = { Text("Add subcategory", color = c.textPrimary, fontWeight = FontWeight.SemiBold) }, leadingIcon = { LucideIcon("plus", size = 14.dp, tint = c.textPrimary) }, onClick = { open = false; onAddSub() })
            DropdownMenuItem(text = { Text("Archive", color = c.textPrimary, fontWeight = FontWeight.SemiBold) }, leadingIcon = { LucideIcon("archive", size = 14.dp, tint = c.textPrimary) }, onClick = { open = false; onArchive() })
            DropdownMenuItem(text = { Text("Delete", color = c.expense, fontWeight = FontWeight.SemiBold) }, leadingIcon = { LucideIcon("trash-2", size = 14.dp, tint = c.expense) }, onClick = { open = false; onDelete() })
        }
    }
}

@Composable
private fun CategoryFormSheet(container: AppContainer, editing: Category?, defaultType: String, parentId: String?, onClose: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var type by remember { mutableStateOf(editing?.type ?: defaultType) }
    var icon by remember { mutableStateOf(editing?.icon ?: "tag") }
    var color by remember { mutableStateOf(editing?.color ?: "emerald") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    FormSheet(
        if (editing != null) "Edit category" else if (parentId != null) "New subcategory" else "New category",
        onClose,
        onSave = {
            error = null
            if (name.isBlank()) return@FormSheet run { error = "Name is required" }
            val payload = mutableMapOf<String, Any?>("name" to name.trim(), "type" to type, "icon" to icon, "color" to color).also { if (parentId != null) it["parentId"] = parentId }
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
        if (editing == null && parentId == null) Segmented(listOf("EXPENSE" to "Expense", "INCOME" to "Income"), type, { type = it })
        PillField("Name", name, { name = it }, placeholder = "e.g. Groceries")
        SectionLabel("Icon")
        IconPicker(icon, CATEGORY_ICONS, color) { icon = it }
        SectionLabel("Colour")
        SwatchPicker(color, SWATCH_IDS) { color = it }
    }
}
