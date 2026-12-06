package app.spent.ui.screens

import app.spent.ui.components.spoken
import app.spent.ui.components.readyToOpen
import app.spent.data.EXTRA_CATEGORIES
import app.spent.ui.components.closeSheet
import app.spent.ui.components.card
import app.spent.ui.components.RetryNote
import app.spent.ui.components.StaleBanner
import app.spent.ui.components.LoadFailed
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.Category
import app.spent.data.dateShort
import app.spent.data.formatMoney
import app.spent.ui.components.BackHeader
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.EmptyState
import app.spent.ui.components.FormSheet
import app.spent.ui.components.IconChip
import app.spent.ui.components.IconPicker
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.Segmented
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.SelectChip
import app.spent.ui.components.SelectField
import app.spent.ui.components.Skeleton
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.SquareIconButton
import app.spent.ui.components.SwatchPicker
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

// A first screen of the most useful icons for each kind (the website's lists).
private val EXPENSE_ICONS = listOf(
    "shopping-cart", "utensils", "coffee", "car-front", "bus-front", "train-front", "bike", "fuel", "house", "zap",
    "heart-pulse", "graduation-cap", "gift", "hand-heart", "banknote-arrow-down", "users-round", "plane", "tag",
)
private val INCOME_ICONS = listOf("briefcase", "laptop", "banknote", "wallet", "trending-up", "coins", "hand-coins", "landmark", "piggy-bank", "gift", "building-2", "tag")
private val CATEGORY_COLORS = listOf("emerald", "blue", "amber", "violet", "rose", "teal", "slate")

private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.content?.takeIf { it != "null" }
private fun JsonObject.long(key: String): Long = str(key)?.toDoubleOrNull()?.toLong() ?: 0L

@Composable
fun CategoriesScreen(container: AppContainer, onSeeAll: ((Category) -> Unit)? = null, onBack: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) { container.repo.categories.start() }
    val state by container.repo.categories.state.collectAsStateWithLifecycle()
    val data = state.data
    var type by remember { mutableStateOf("EXPENSE") }
    var editing by remember { mutableStateOf<Category?>(null) }
    var detail by remember { mutableStateOf<Category?>(null) }
    var addingParent by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(setOf<String>()) }
    var showArchived by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Category?>(null) }
    var merging by remember { mutableStateOf<Category?>(null) }
    var suggesting by remember { mutableStateOf(false) }
    var busyId by remember { mutableStateOf<String?>(null) }
    val currency = container.userCurrency()

    fun run(cat: Category, success: String? = null, task: suspend () -> String?) {
        busyId = cat.id
        scope.launch {
            val problem = task()
            busyId = null
            if (problem != null) toast(context, problem) else if (success != null) toast(context, success)
        }
    }

    fun archive(cat: Category, archive: Boolean) = run(cat, if (archive) "\"${cat.name}\" archived" else "\"${cat.name}\" restored") { container.repo.act("setCategoryArchivedAction", cat.id, archive) }

    LazyColumn(Modifier.fillMaxSize().background(c.bg), contentPadding = PaddingValues(bottom = 160.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item(key = "head") { BackHeader("Edit categories", onBack, Modifier.statusBarsPadding().padding(top = 20.dp)) { SquareIconButton("plus", "New category", { adding = true }, filled = true) } }
        item(key = "type") { Segmented(listOf("EXPENSE" to "Expense", "INCOME" to "Income"), type, { type = it }, Modifier.padding(horizontal = 20.dp)) }
        if (state.stale) {
            item(key = "stale") { StaleBanner(state.offline, state.refreshing, { container.repo.categories.refresh() }, Modifier.padding(horizontal = 20.dp)) }
        }
        if (state.failed) {
            item(key = "failed") { LoadFailed(state.error, { container.repo.categories.refresh() }) }
        } else if (data == null) {
            items(5, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(76.dp)) }
        } else {
            val ofType = data.categories.filter { it.type == type }.sortedWith(compareBy({ it.sortOrder }, { it.name }))
            val active = ofType.filter { !it.isArchived }
            val archived = ofType.filter { it.isArchived }
            val topLevel = active.filter { it.parentId == null }
            val children = active.filter { it.parentId != null }.groupBy { it.parentId }
            if (active.isEmpty()) {
                item(key = "empty") { EmptyState("tags", "No categories yet", "Add a category to start organizing your transactions.") }
            } else {
                item(key = "list-$type") {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        topLevel.forEach { cat ->
                            val kids = children[cat.id] ?: emptyList()
                            val open = cat.id in expanded
                            Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).animateContentSize()) {
                                Row(Modifier.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.weight(1f).pressable({ detail = cat }, scaleTo = 0.99f).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                        IconChip(cat.icon, cat.color, size = 52.dp)
                                        Column(Modifier.weight(1f)) {
                                            Text(cat.name, color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val summary = if (kids.isEmpty()) "No subcategories" else "${kids.size} ${if (kids.size == 1) "subcategory" else "subcategories"}"
                                            Text(summary, color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
                                        }
                                    }
                                    if (kids.isNotEmpty()) {
                                        val turn by animateFloatAsState(if (open) 180f else 0f, label = "catChevron")
                                        Box(Modifier.size(36.dp).clip(CircleShape).pressable({ expanded = if (open) expanded - cat.id else expanded + cat.id }, scaleTo = 0.9f), contentAlignment = Alignment.Center) {
                                            LucideIcon("chevron-down", size = 20.dp, tint = c.textSecondary, modifier = Modifier.rotate(turn))
                                        }
                                    }
                                    CategoryMenu(
                                        cat, topLevel, busyId == cat.id,
                                        onEdit = { editing = cat },
                                        onMove = { dir -> run(cat) { container.repo.act("moveCategoryAction", cat.id, dir) } },
                                        onMerge = { merging = cat },
                                        onArchive = { archive(cat, true) },
                                        onDelete = { deleting = cat },
                                    )
                                }
                                if (open) {
                                    Column(Modifier.padding(start = 76.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        kids.forEach { kid ->
                                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surface3).padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Row(Modifier.weight(1f).pressable({ detail = kid }, scaleTo = 0.99f).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    IconChip(kid.icon, kid.color, size = 32.dp)
                                                    Column(Modifier.weight(1f)) {
                                                        Text(kid.name, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                                CategoryMenu(
                                                    kid, kids, busyId == kid.id,
                                                    onEdit = { editing = kid },
                                                    onMove = { dir -> run(kid) { container.repo.act("moveCategoryAction", kid.id, dir) } },
                                                    onMerge = { merging = kid },
                                                    onArchive = { archive(kid, true) },
                                                    onDelete = { deleting = kid },
                                                )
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
            item(key = "suggest") {
                Row(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(18.dp)).background(c.accentSubtle).pressable({ suggesting = true }, scaleTo = 0.98f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    LucideIcon("sparkles", size = 18.dp, tint = c.accentHover)
                    Text("Add suggested categories", color = c.accentHover, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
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
                            Row(Modifier.fillMaxWidth().card(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                IconChip(cat.icon, cat.color, size = 40.dp)
                                Text(cat.name, color = c.textSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Row(Modifier.height(36.dp).clip(CircleShape).background(c.surface3).pressable({ archive(cat, false) }, scaleTo = 0.95f).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    LucideIcon("archive-restore", size = 14.dp, tint = c.accentHover, strokeWidth = 2.25f)
                                    Text("Restore", color = c.accentHover, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            item(key = "note") {
                Text("Archived categories keep your history and are hidden from pickers.", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
            }
        }
    }

    val all = data?.categories.orEmpty()
    editing?.let { cat -> CategoryFormSheet(container, cat, type, null, all, onClose = { editing = null }, onSaved = { editing = null }) }
    if (adding) CategoryFormSheet(container, null, type, null, all, onClose = { adding = false }, onSaved = { adding = false })
    addingParent?.let { id -> CategoryFormSheet(container, null, type, id, all, onClose = { addingParent = null }, onSaved = { addingParent = null }) }
    detail?.let { cat ->
        // Read the live row, so archive and restore show right away.
        val live = all.firstOrNull { it.id == cat.id } ?: cat
        CategoryDetailSheet(
            container, live, all, currency,
            onClose = { detail = null },
            onEdit = { editing = live; detail = null },
            onMerge = { merging = live; detail = null },
            onToggleArchive = { archive(live, !live.isArchived); detail = null },
            onSeeAll = onSeeAll?.let { f -> { f(live); detail = null } },
        )
    }
    merging?.let { src -> MergeCategorySheet(container, src, all, onClose = { merging = null }) }
    if (suggesting) SuggestedCategoriesSheet(container, type, all, onClose = { suggesting = false })
    deleting?.let { cat ->
        ConfirmDialog(
            "Delete \"${cat.name}\"?",
            "Used categories are archived, not deleted. Use Merge to move their transactions.",
            confirmLabel = "Delete",
            destructive = true,
            busy = busyId == cat.id,
            onDismiss = { deleting = null },
            onConfirm = {
                busyId = cat.id
                scope.launch {
                    val raw = runCatching { container.repo.actRaw("deleteCategoryAction", cat.id) }.getOrNull() as? JsonObject
                    busyId = null
                    deleting = null
                    val err = raw?.str("error")
                    if (err != null) toast(context, err) else toast(context, if (raw?.str("archived") == "true") "\"${cat.name}\" is in use, so it was archived instead" else "\"${cat.name}\" deleted")
                }
            },
        )
    }
}

@Composable
private fun CategoryMenu(cat: Category, siblings: List<Category>, busy: Boolean, onEdit: () -> Unit, onMove: (String) -> Unit, onMerge: () -> Unit, onArchive: () -> Unit, onDelete: () -> Unit) {
    val c = Spent.colors
    var open by remember { mutableStateOf(false) }
    val index = siblings.indexOfFirst { it.id == cat.id }
    Box {
        Box(Modifier.spoken("More options").size(36.dp).clip(CircleShape).pressable({ if (!busy) open = true }, scaleTo = 0.9f), contentAlignment = Alignment.Center) { LucideIcon(if (busy) "loader-circle" else "ellipsis", size = 18.dp, tint = c.textSecondary) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = c.surface) {
            DropdownMenuItem(text = { Text("Edit", color = c.textPrimary, fontWeight = FontWeight.SemiBold) }, leadingIcon = { LucideIcon("pencil", size = 14.dp, tint = c.textPrimary) }, onClick = { open = false; onEdit() })
            if (index > 0) DropdownMenuItem(text = { Text("Move up", color = c.textPrimary, fontWeight = FontWeight.SemiBold) }, leadingIcon = { LucideIcon("arrow-up", size = 14.dp, tint = c.textPrimary) }, onClick = { open = false; onMove("up") })
            if (index >= 0 && index < siblings.size - 1) DropdownMenuItem(text = { Text("Move down", color = c.textPrimary, fontWeight = FontWeight.SemiBold) }, leadingIcon = { LucideIcon("arrow-down", size = 14.dp, tint = c.textPrimary) }, onClick = { open = false; onMove("down") })
            DropdownMenuItem(text = { Text("Merge into…", color = c.textPrimary, fontWeight = FontWeight.SemiBold) }, leadingIcon = { LucideIcon("git-merge", size = 14.dp, tint = c.textPrimary) }, onClick = { open = false; onMerge() })
            DropdownMenuItem(text = { Text("Archive", color = c.textPrimary, fontWeight = FontWeight.SemiBold) }, leadingIcon = { LucideIcon("archive", size = 14.dp, tint = c.textPrimary) }, onClick = { open = false; onArchive() })
            DropdownMenuItem(text = { Text("Delete", color = c.expense, fontWeight = FontWeight.SemiBold) }, leadingIcon = { LucideIcon("trash-2", size = 14.dp, tint = c.expense) }, onClick = { open = false; onDelete() })
        }
    }
}

/** Create or edit a category (web category-form.tsx). */
@Composable
private fun CategoryFormSheet(container: AppContainer, editing: Category?, defaultType: String, presetParent: String?, all: List<Category>, onClose: () -> Unit, onSaved: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var type by remember { mutableStateOf(editing?.type ?: defaultType) }
    var icon by remember { mutableStateOf(editing?.icon ?: "tag") }
    var color by remember { mutableStateOf(editing?.color ?: "slate") }
    var parentId by remember { mutableStateOf(editing?.parentId ?: presetParent ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val editingHasChildren = editing != null && all.any { it.parentId == editing.id && !it.isArchived }
    val parentOptions = all.filter { !it.isArchived && it.type == type && it.parentId == null && it.id != editing?.id }
    val baseIcons = if (type == "INCOME") INCOME_ICONS else EXPENSE_ICONS
    val iconChoices = if (icon in baseIcons) baseIcons else listOf(icon) + baseIcons
    val colorChoices = if (color in CATEGORY_COLORS) CATEGORY_COLORS else listOf(color) + CATEGORY_COLORS

    fun save() {
        error = null
        if (name.isBlank()) {
            error = "Name is required"
            return
        }
        val payload = buildMap<String, Any?> {
            put("name", name.trim())
            put("type", type)
            put("icon", icon)
            put("color", color)
            if (parentId.isNotEmpty()) put("parentId", parentId)
        }
        saving = true
        scope.launch {
            val problem = if (editing != null) container.repo.act("updateCategoryAction", editing.id, payload) else container.repo.act("createCategoryAction", payload)
            saving = false
            if (problem != null) {
                error = problem
            } else {
                toast(context, if (editing != null) "Category updated" else "Category added")
                closeSheet(onSaved)
            }
        }
    }

    FormSheet(
        if (editing != null) "Edit category" else "Add category",
        onClose,
        ::save,
        saveLabel = if (editing != null) "Save changes" else "Add category",
        saving = saving,
        error = error,
    ) {
        Segmented(listOf("EXPENSE" to "Expense", "INCOME" to "Income"), type, { type = it; parentId = "" })
        PillField("Name", name, { name = it }, placeholder = "e.g. Groceries")
        if (editingHasChildren) {
            Text("Has subcategories, so it can't be nested.", color = c.textMuted, fontSize = 12.sp, lineHeight = 16.sp)
        } else if (parentOptions.isNotEmpty()) {
            SelectField(
                "Parent category",
                if (parentId.isEmpty()) "None (top level)" else parentOptions.firstOrNull { it.id == parentId }?.name,
                listOf("" to "None (top level)") + parentOptions.map { it.id to it.name },
                { parentId = it },
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Icon")
            IconPicker(icon, iconChoices, color) { icon = it }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Colour")
            SwatchPicker(color, colorChoices) { color = it }
        }
    }
}

private class Insights(
    val currency: String,
    val thisMonth: Long,
    val lastMonth: Long,
    val months: List<Pair<String, Long>>,
    val transactionCount: Int,
    val budgets: List<InsightBudget>,
    val recent: List<InsightTx>,
)

private class InsightBudget(val id: String, val name: String, val spent: Long, val limit: Long, val percent: Double)
private class InsightTx(val id: String, val title: String, val amount: Long, val currency: String, val date: String, val account: String)

/** What a category is doing (web category-detail.tsx): this month against last, six months, budgets, recent, actions. */
@Composable
internal fun CategoryDetailSheet(
    container: AppContainer,
    category: Category,
    all: List<Category>,
    currency: String,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onMerge: () -> Unit,
    onToggleArchive: () -> Unit,
    onSeeAll: (() -> Unit)?,
    /** Off where the sheet only reports spending; changes are made under "Edit categories". */
    showActions: Boolean = true,
) {
    val c = Spent.colors
    var insights by remember { mutableStateOf<Insights?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    LaunchedEffect(category.id, attempt) {
        insights = null
        failed = false
        val parsed = runCatching {
            val raw = container.api.query("categoryInsights", buildJsonObject { put("id", category.id) }) as JsonObject
            if (raw.str("error") != null) return@runCatching null
            Insights(
                raw.str("currency") ?: currency,
                raw.long("thisMonth"),
                raw.long("lastMonth"),
                (raw["months"] as? JsonArray).orEmpty().map { (it as JsonObject).let { m -> (m.str("label") ?: "") to m.long("amount") } },
                raw.long("transactionCount").toInt(),
                (raw["budgets"] as? JsonArray).orEmpty().map { (it as JsonObject).let { b -> InsightBudget(b.str("id") ?: "", b.str("name") ?: "", b.long("spent"), b.long("limit"), b.str("percent")?.toDoubleOrNull() ?: 0.0) } },
                (raw["recent"] as? JsonArray).orEmpty().map { (it as JsonObject).let { t -> InsightTx(t.str("id") ?: "", t.str("title") ?: "", t.long("amount"), t.str("currency") ?: currency, t.str("date") ?: "", t.str("account") ?: "") } },
            )
        }.getOrNull()
        if (parsed == null) failed = true else insights = parsed
    }
    val isExpense = category.type == "EXPENSE"
    val kids = all.filter { it.parentId == category.id && !it.isArchived }
    val parentName = category.parentId?.let { pid -> all.firstOrNull { it.id == pid }?.name }
    val ins = insights
    val delta = if (ins != null && ins.lastMonth > 0) Math.round((ins.thisMonth - ins.lastMonth).toDouble() / ins.lastMonth * 100).toInt() else null
    val deltaGood = delta?.let { if (isExpense) it <= 0 else it >= 0 }
    val chart5 = c.accentBorder

    if (!readyToOpen(ins != null || failed)) return
    SpentSheet(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth().animateContentSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconChip(category.icon, category.color, size = 52.dp)
                Column(Modifier.weight(1f)) {
                    Text(category.name, color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        (if (isExpense) "Expense" else "Income") + (if (parentName != null) " · in $parentName" else "") + (if (kids.isNotEmpty()) " · ${kids.size} subcategories" else "") + (if (category.isArchived) " · Archived" else ""),
                        color = c.textSecondary,
                        fontSize = 13.sp,
                    )
                }
            }

            if (failed) {
                RetryNote("Couldn't load this category's numbers.", { failed = false; attempt++ })
            } else if (ins == null) {
                Skeleton(Modifier.fillMaxWidth().height(96.dp))
                Skeleton(Modifier.fillMaxWidth().height(128.dp))
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f).card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text("This month", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                        Text(formatMoney(ins.thisMonth, ins.currency, 0), color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp, modifier = Modifier.padding(top = 4.dp))
                        if (delta != null) {
                            Text(
                                (if (delta > 0) "+" else "") + "$delta% vs last month",
                                color = if (deltaGood == true) c.accentHover else c.warning,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 6.dp).clip(CircleShape).background(if (deltaGood == true) c.accentSubtle else c.warningSubtle).padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Column(Modifier.weight(1f).card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text("Last month", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                        Text(formatMoney(ins.lastMonth, ins.currency, 0), color = c.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }

                Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text("Last 6 months", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    val maxMonth = maxOf(1L, ins.months.maxOfOrNull { it.second } ?: 1L)
                    Row(Modifier.padding(top = 12.dp).fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                        ins.months.forEachIndexed { i, (label, amount) ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    Modifier.fillMaxWidth().height(maxOf(4f, amount.toFloat() / maxMonth * 72f).dp)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                        .background(if (i == ins.months.size - 1) c.accent else chart5),
                                )
                                Text(label, color = c.textSecondary, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                if (ins.budgets.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text("Budgets covering this", color = c.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ins.budgets.forEach { b ->
                                val over = b.percent > 100
                                Column {
                                    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(b.name, color = if (over) c.expense else c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${formatMoney(b.spent, ins.currency, 0)} of ${formatMoney(b.limit, ins.currency, 0)}", color = if (over) c.expense else c.textSecondary, fontSize = 14.sp, fontWeight = if (over) FontWeight.SemiBold else FontWeight.Normal)
                                    }
                                    ProgressBar((minOf(100.0, b.percent) / 100).toFloat(), over = over)
                                }
                            }
                        }
                    }
                }

                Column {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        SectionLabel("Recent")
                        if (ins.transactionCount > 0 && onSeeAll != null) {
                            Row(Modifier.pressable(onSeeAll, scaleTo = 0.95f), verticalAlignment = Alignment.CenterVertically) {
                                Text("See all ${ins.transactionCount}", color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                LucideIcon("chevron-right", size = 14.dp, tint = c.accent, strokeWidth = 2.5f)
                            }
                        }
                    }
                    if (ins.recent.isEmpty()) {
                        Text("No transactions in this category yet.", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 20.dp))
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ins.recent.forEach { t ->
                                Row(Modifier.fillMaxWidth().card(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text(t.title, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${t.date.dateShort()} · ${t.account}", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                                    }
                                    Text(formatMoney(t.amount, t.currency), color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (kids.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Subcategories")
                    ChipFlow {
                        kids.forEach { s -> Text(s.name, color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.card(CircleShape).padding(horizontal = 14.dp, vertical = 8.dp)) }
                    }
                }
            }

            if (showActions) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton("Edit", onEdit, Modifier.weight(1f), icon = "pencil")
                SecondaryButton("Merge", onMerge, Modifier.weight(1f), icon = "git-merge")
                SecondaryButton(if (category.isArchived) "Restore" else "Archive", onToggleArchive, Modifier.weight(1f), icon = if (category.isArchived) "archive-restore" else "archive")
            }
        }
    }
}

/** "Merge into...": folds this category into another (web merge-category-sheet.tsx). */
@Composable
private fun MergeCategorySheet(container: AppContainer, source: Category, all: List<Category>, onClose: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var targetId by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val hasChildren = all.any { it.parentId == source.id && !it.isArchived }
    // A parent's subcategories need a top-level home, so only top-level targets are offered for it.
    val options = all.filter { it.type == source.type && !it.isArchived && it.id != source.id && it.parentId != source.id && (!hasChildren || it.parentId == null) }
    val label = { cat: Category -> cat.parentId?.let { pid -> all.firstOrNull { it.id == pid }?.name }?.let { "$it › ${cat.name}" } ?: cat.name }
    val target = options.firstOrNull { it.id == targetId }

    DetailSheet("Merge category", onClose) {
        val bold = SpanStyle(color = c.textPrimary, fontWeight = FontWeight.Bold)
        Text(
            buildAnnotatedString {
                append("Everything filed under ")
                withStyle(bold) { append(source.name) }
                append(" (transactions, recurring bills and budgets) moves to the category you pick, and ")
                withStyle(bold) { append(source.name) }
                append(" is removed. This can't be undone.")
            },
            color = c.textSecondary,
            fontSize = 14.sp,
            lineHeight = 19.sp,
        )
        SelectField("Merge into", target?.let(label), options.map { it.id to label(it) }, { targetId = it }, placeholder = "Choose a category")
        PrimaryButton(
            if (target != null) "Merge into ${target.name}" else "Merge",
            {
                busy = true
                scope.launch {
                    val raw = runCatching { container.repo.actRaw("mergeCategoryAction", source.id, targetId) }.getOrNull() as? JsonObject
                    busy = false
                    val err = raw?.str("error")
                    if (err != null) {
                        toast(context, err)
                    } else {
                        val moved = raw?.long("moved") ?: 0L
                        toast(context, "Merged \"${source.name}\" into \"${target?.name}\"" + if (moved > 0) " ($moved transaction${if (moved == 1L) "" else "s"} moved)" else "")
                        closeSheet(onClose)
                    }
                }
            },
            Modifier.fillMaxWidth(),
            loading = busy,
            enabled = target != null,
        )
    }
}

private class Suggested(val key: String, val type: String, val name: String, val parent: String?)

/** The standard categories the person does not have yet (web suggested-categories-sheet.tsx). */
@Composable
private fun SuggestedCategoriesSheet(container: AppContainer, type: String, all: List<Category>, onClose: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var items by remember { mutableStateOf<List<Suggested>?>(null) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var adding by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(attempt) {
        items = runCatching {
            (container.api.query("suggestedCategories") as JsonArray).map { (it as JsonObject).let { o -> Suggested(o.str("key") ?: "", o.str("type") ?: "", o.str("name") ?: "", o.str("parent")) } }
        }.getOrNull()
        failed = items == null
    }
    // The account's standard set, then the app's own extras that the person does not have (archived ones count).
    val extras = EXTRA_CATEGORIES.filter { e -> all.none { it.type == e.type && it.name.equals(e.name, ignoreCase = true) } }
        .filter { e -> items.orEmpty().none { it.type == e.type && it.name.equals(e.name, ignoreCase = true) } }
    val offered = items?.let { it + extras.map { e -> Suggested("app:${e.type}:${e.name}", e.type, e.name, e.parent) } }
    val visible = offered.orEmpty().filter { it.type == type }
    val groups = listOf("Main categories" to visible.filter { it.parent == null }, "Subcategories" to visible.filter { it.parent != null }).filter { it.second.isNotEmpty() }
    val chosen = visible.filter { it.key in selected }

    if (!readyToOpen(items != null || failed)) return
    DetailSheet("Suggested categories", onClose) {
        Text("Standard ${if (type == "EXPENSE") "expense" else "income"} categories you do not have yet. Tap the ones you want.", color = c.textSecondary, fontSize = 14.sp, lineHeight = 19.sp)
        if (items == null && failed) {
            RetryNote("Couldn't load the suggestions.", { failed = false; attempt++ })
        } else if (items == null) {
            Skeleton(Modifier.fillMaxWidth().height(128.dp))
        } else if (visible.isEmpty()) {
            Text("You already have every suggested category.", color = c.textSecondary, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 24.dp))
        } else {
            groups.forEach { (label, list) ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(label)
                    ChipFlow {
                        list.forEach { s ->
                            SelectChip(if (s.parent != null) "${s.parent} › ${s.name}" else s.name, s.key in selected, { selected = if (s.key in selected) selected - s.key else selected + s.key })
                        }
                    }
                }
            }
        }
        PrimaryButton(
            if (chosen.isEmpty()) "Choose categories to add" else "Add ${chosen.size} categor${if (chosen.size == 1) "y" else "ies"}",
            {
                adding = true
                scope.launch {
                    val own = chosen.filter { it.key.startsWith("app:") }
                    val standard = chosen - own.toSet()
                    var n = 0L
                    var err: String? = null
                    if (standard.isNotEmpty()) {
                        val raw = runCatching { container.repo.actRaw("addSuggestedCategoriesAction", standard.map { it.key }) }.getOrNull() as? JsonObject
                        if (raw == null) err = "Couldn't add the categories. Check your connection." else err = raw.str("error")
                        n += raw?.long("added") ?: 0L
                    }
                    for (s in own) {
                        if (err != null) break
                        val extra = EXTRA_CATEGORIES.first { it.type == s.type && it.name == s.name }
                        val parent = all.firstOrNull { !it.isArchived && it.type == extra.type && it.parentId == null && it.name.equals(extra.parent, ignoreCase = true) }
                        val payload = buildMap<String, Any?> {
                            put("name", extra.name)
                            put("type", extra.type)
                            put("icon", extra.icon)
                            put("color", extra.color)
                            if (parent != null) put("parentId", parent.id)
                        }
                        err = container.repo.act("createCategoryAction", payload)
                        if (err == null) n++
                    }
                    adding = false
                    val problem = err
                    if (problem != null) {
                        toast(context, problem)
                    } else {
                        toast(context, "Added $n categor${if (n == 1L) "y" else "ies"}")
                        closeSheet(onClose)
                    }
                }
            },
            Modifier.fillMaxWidth(),
            loading = adding,
            enabled = chosen.isNotEmpty(),
        )
    }
}
