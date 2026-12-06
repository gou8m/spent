package app.spent.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.data.ICON_LIBRARY
import app.spent.ui.theme.swatchFor
import app.spent.ui.theme.Spent

/** Every icon the app offers, grouped and searchable by what people call things (the website's icon library). */
@Composable
fun IconLibrarySheet(selected: String, color: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val c = Spent.colors
    var query by remember { mutableStateOf("") }
    val words = query.trim().lowercase().split(" ").filter { it.isNotEmpty() }
    val groups = if (words.isEmpty()) ICON_LIBRARY else ICON_LIBRARY.mapNotNull { (group, icons) ->
        val hits = icons.filter { icon -> words.all { it in icon.keywords || it in icon.name } }
        if (hits.isEmpty()) null else group to hits
    }
    SpentSheet(onDismiss = onDismiss) {
        val inSheet = Spent.colors
        val swatch = swatchFor(color, inSheet.isDark)
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.85f).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SheetTitleRow("Choose an icon", onDismiss)
            PillField(null, query, { query = it }, placeholder = "Search: atm, train, donation, gym…")
            if (groups.isEmpty()) Text("No icon matches. Try another word.", color = c.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp))
            LazyVerticalGrid(GridCells.Adaptive(52.dp), Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                groups.forEach { (group, icons) ->
                    item(key = "h$group", span = { GridItemSpan(maxLineSpan) }) { SectionLabel(group, Modifier.padding(top = 8.dp)) }
                    items(icons, key = { "$group/${it.name}" }) { icon ->
                        val on = icon.name == selected
                        Box(
                            Modifier.spoken(icon.name.replace('-', ' ')).size(52.dp)
                                .background(if (on) swatch.bg else inSheet.surface2, RoundedCornerShape(16.dp))
                                .border(if (on) 2.dp else 0.dp, if (on) inSheet.accent else Color.Transparent, RoundedCornerShape(16.dp))
                                .pressable({ closeSheet { onPick(icon.name) } }, scaleTo = 0.92f),
                            contentAlignment = Alignment.Center,
                        ) { LucideIcon(icon.name, size = 22.dp, tint = if (on) swatch.fg else inSheet.textSecondary) }
                    }
                }
            }
        }
    }
}
