package app.spent.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/** What a screen reader says for a button that shows only an icon. */
fun Modifier.spoken(label: String): Modifier = semantics(mergeDescendants = true) {
    contentDescription = label
    role = Role.Button
}
