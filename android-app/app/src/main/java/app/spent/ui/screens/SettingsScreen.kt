package app.spent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.ui.components.ScreenTitle
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SurfaceCard
import app.spent.ui.theme.Spent
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(container: AppContainer) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { container.repo.bootstrap.start() }
    val state by container.repo.bootstrap.state.collectAsStateWithLifecycle()
    val user = state.data?.user

    Column(
        Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp).padding(bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenTitle("Settings")
        SurfaceCard {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(user?.name ?: "", color = c.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text(user?.email ?: "", color = c.textSecondary, fontSize = 14.sp)
            }
        }
        Box { SecondaryButton("Sign out", onClick = { scope.launch { container.signOut() } }, icon = "log-out", modifier = Modifier.padding(top = 4.dp)) }
    }
}
