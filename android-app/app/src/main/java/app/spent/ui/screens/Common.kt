package app.spent.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.data.Bootstrap
import app.spent.ui.components.BackHeader

/** The app-wide lists (accounts, categories, ...) every form needs, loaded once and kept fresh. */
@Composable
fun bootstrapData(container: AppContainer): Bootstrap? {
    LaunchedEffect(Unit) { container.repo.bootstrap.start() }
    val state by container.repo.bootstrap.state.collectAsStateWithLifecycle()
    return state.data
}

/** The header of a screen that sits on top of the tabs: back button, title, optional action. */
@Composable
fun StackHeader(title: String, onBack: () -> Unit, action: @Composable (() -> Unit)? = null) {
    Box(Modifier.statusBarsPadding().padding(top = 20.dp)) { BackHeader(title, onBack, action = action) }
}
