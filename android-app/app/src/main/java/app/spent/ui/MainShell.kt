package app.spent.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.spent.AppContainer
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.pressable
import app.spent.ui.screens.AboutScreen
import app.spent.ui.screens.AccountsScreen
import app.spent.ui.screens.BackupScreen
import app.spent.ui.screens.BudgetsScreen
import app.spent.ui.screens.CalendarScreen
import app.spent.ui.screens.GoalsScreen
import app.spent.ui.screens.MenuSheet
import app.spent.ui.screens.NotificationsScreen
import app.spent.ui.screens.PreferencesScreen
import app.spent.ui.screens.ProfileScreen
import app.spent.ui.screens.RecurringScreen
import app.spent.ui.screens.ReportsScreen
import app.spent.ui.screens.HomeScreen
import app.spent.ui.screens.SettingsScreen
import app.spent.ui.screens.TransactionsScreen
import app.spent.ui.theme.Spent
import kotlin.math.roundToInt

object Routes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val ACCOUNTS = "accounts"
    const val SETTINGS = "settings"
    const val BUDGETS = "budgets"
    const val GOALS = "goals"
    const val RECURRING = "recurring"
    const val CALENDAR = "calendar"
    const val REPORTS = "reports"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"
    const val PREFERENCES = "preferences"
    const val BACKUP = "backup"
    const val ABOUT = "about"
    const val CATEGORIES = "categories"
    const val CONTACT = "contact"
    const val LOANS = "loans"
}

private data class Tab(val route: String, val label: String, val icon: String)

private val TABS = listOf(
    Tab(Routes.HOME, "Home", "house"),
    Tab(Routes.TRANSACTIONS, "Transactions", "arrow-up-down"),
    Tab(Routes.ACCOUNTS, "Accounts", "credit-card"),
    Tab(Routes.SETTINGS, "Settings", "sliders-horizontal"),
)

private const val TAB_MS = 220

private fun fadeThrough(): AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = { fadeIn(tween(TAB_MS, delayMillis = 60)) }
private fun fadeAway(): AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = { fadeOut(tween(110)) }

@Composable
fun MainShell(container: AppContainer) {
    val c = Spent.colors
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val onTab = TABS.any { it.route == route }
    var txRefresh by remember { mutableIntStateOf(0) }
    var openTx by remember { mutableStateOf<String?>(null) }
    var addOpen by remember { mutableStateOf(false) }
    var editTx by remember { mutableStateOf<app.spent.data.Transaction?>(null) }
    var duplicateOf by remember { mutableStateOf<app.spent.data.Transaction?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { container.repo.bootstrap.start() }
    val boot by container.repo.bootstrap.state.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(c.bg)) {
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            enterTransition = fadeThrough(),
            exitTransition = fadeAway(),
            popEnterTransition = fadeThrough(),
            popExitTransition = fadeAway(),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    container,
                    onOpenTransaction = { openTx = it },
                    onOpenAccounts = { nav.switchTab(Routes.ACCOUNTS) },
                    onOpenBudgets = { nav.navigate(Routes.BUDGETS) },
                    onOpenGoals = { nav.navigate(Routes.GOALS) },
                    onOpenTransactions = { nav.switchTab(Routes.TRANSACTIONS) },
                    onOpenMenu = { menuOpen = true },
                    onOpenNotifications = { nav.navigate(Routes.NOTIFICATIONS) },
                    notificationCount = boot.data?.notifications?.count { !it.read } ?: 0,
                    onOpenProfile = { nav.navigate(Routes.PROFILE) },
                    onOpenRecurring = { nav.navigate(Routes.RECURRING) },
                    onAddTransaction = { addOpen = true },
                )
            }
            composable(Routes.TRANSACTIONS) { TransactionsScreen(container, txRefresh, onBack = { nav.switchTab(Routes.HOME) }) { openTx = it } }
            composable(Routes.ACCOUNTS) { AccountsScreen(container, onBack = { nav.switchTab(Routes.HOME) }, onOpenLoans = { nav.navigate(Routes.LOANS) }) { openTx = it } }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    container,
                    onProfile = { nav.navigate(Routes.PROFILE) },
                    onPreferences = { nav.navigate(Routes.PREFERENCES) },
                    onContact = { nav.navigate(Routes.CONTACT) },
                    onBackup = { nav.navigate(Routes.BACKUP) },
                    onAbout = { nav.navigate(Routes.ABOUT) },
                    onHowToUse = { runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.spentonline.in/get-started"))) } },
                    onMenu = { menuOpen = true },
                )
            }
            composable(Routes.BUDGETS) { BudgetsScreen(container) { nav.popBackStack() } }
            composable(Routes.GOALS) { GoalsScreen(container) { nav.popBackStack() } }
            composable(Routes.RECURRING) { RecurringScreen(container) { nav.popBackStack() } }
            composable(Routes.CALENDAR) { CalendarScreen(container, { nav.popBackStack() }, onOpenTransaction = { openTx = it }, onAddTransaction = { addOpen = true }) }
            composable(Routes.REPORTS) { ReportsScreen(container, { nav.popBackStack() }, onSeeAll = { nav.switchTab(Routes.TRANSACTIONS) }) }
            composable(Routes.NOTIFICATIONS) { NotificationsScreen(container) { nav.popBackStack() } }
            composable(Routes.LOANS) { app.spent.ui.screens.LoansScreen(container, { nav.popBackStack() }) { openTx = it } }
            composable(Routes.CONTACT) { app.spent.ui.screens.ContactScreen(container) { nav.popBackStack() } }
            composable(Routes.PROFILE) { ProfileScreen(container) { nav.popBackStack() } }
            composable(Routes.PREFERENCES) { PreferencesScreen(container) { nav.popBackStack() } }
            composable(Routes.BACKUP) { BackupScreen(container) { nav.popBackStack() } }
            composable(Routes.ABOUT) { AboutScreen { nav.popBackStack() } }
            composable(Routes.CATEGORIES) { app.spent.ui.screens.CategoriesScreen(container) { nav.popBackStack() } }
        }

        if (menuOpen) {
            MenuSheet(onClose = { menuOpen = false }, onPick = { menuOpen = false; nav.navigate(it) })
        }

        if (onTab) {
            AddButton(onClick = { addOpen = true }, modifier = Modifier.align(Alignment.BottomEnd))
        }

        openTx?.let { id ->
            app.spent.ui.screens.TransactionDetailSheet(
                container,
                id,
                onClose = { openTx = null },
                onEdit = { openTx = null; editTx = it },
                onDuplicate = { openTx = null; duplicateOf = it },
                onDeleted = { openTx = null; txRefresh++ },
            )
        }
        editTx?.let { t ->
            app.spent.ui.screens.TransactionFormSheet(container, t, t.type, onClose = { editTx = null }, onSaved = { editTx = null; txRefresh++ })
        }
        duplicateOf?.let { t ->
            app.spent.ui.screens.TransactionFormSheet(container, t, t.type, onClose = { duplicateOf = null }, onSaved = { duplicateOf = null; txRefresh++ }, asNew = true)
        }
        if (addOpen) {
            app.spent.ui.screens.TransactionFormSheet(container, null, "EXPENSE", onClose = { addOpen = false }, onSaved = { addOpen = false; txRefresh++ })
        }

        if (onTab) {
            BubbleBar(
                currentRoute = route,
                onSelect = { nav.switchTab(it) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

/** The round + button that opens "New transaction", floating above the bottom bar. */
@Composable
private fun AddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Spent.colors
    Box(
        modifier
            .navigationBarsPadding()
            .padding(end = 20.dp, bottom = 92.dp)
            .size(58.dp)
            .shadow(12.dp, CircleShape, ambientColor = c.accent.copy(alpha = 0.35f), spotColor = c.accent.copy(alpha = 0.35f))
            .clip(CircleShape)
            .background(c.accent)
            .pressable(onClick, scaleTo = 0.92f),
        contentAlignment = Alignment.Center,
    ) { LucideIcon("plus", size = 26.dp, tint = c.textOnAccent, strokeWidth = 2.6f) }
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * The floating bottom bar. One green bubble glides to the selected tab on a spring; the icons and
 * labels cross-fade colour as it passes. Sits just above the system gesture area.
 */
@Composable
private fun BubbleBar(currentRoute: String?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = Spent.colors
    val selected = TABS.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    BoxWithConstraints(modifier.navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 8.dp).fillMaxWidth().height(64.dp)) {
        val density = LocalDensity.current
        val inner = maxWidth - 8.dp
        val tabWidth = inner / TABS.size
        val tabPx = with(density) { tabWidth.toPx() }
        val x = remember { Animatable(selected * tabPx) }
        LaunchedEffect(selected, tabPx) {
            x.animateTo(selected * tabPx, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
        }
        Box(
            Modifier
                .fillMaxSize()
                .shadow(14.dp, CircleShape, ambientColor = c.accent.copy(alpha = 0.25f), spotColor = c.accent.copy(alpha = 0.25f))
                .clip(CircleShape)
                .background(c.surface)
                .border(1.dp, c.divider, CircleShape)
                .padding(4.dp),
        ) {
            Box(
                Modifier
                    .offset { IntOffset(x.value.roundToInt(), 0) }
                    .width(tabWidth)
                    .fillMaxHeight()
                    .shadow(8.dp, CircleShape, ambientColor = c.accent.copy(alpha = 0.3f), spotColor = c.accent.copy(alpha = 0.3f))
                    .clip(CircleShape)
                    .background(c.accent),
            )
            Row(Modifier.fillMaxSize()) {
                TABS.forEachIndexed { i, tab ->
                    val on = i == selected
                    val tint = androidx.compose.animation.animateColorAsState(if (on) c.textOnAccent else c.textSecondary, tween(260), label = "tabTint").value
                    Column(
                        Modifier.weight(1f).fillMaxHeight().pressable({ onSelect(tab.route) }, scaleTo = 0.94f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        LucideIcon(tab.icon, size = 21.dp, tint = tint, strokeWidth = if (on) 2.4f else 2f)
                        Text(tab.label, color = tint, fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
    }
}
