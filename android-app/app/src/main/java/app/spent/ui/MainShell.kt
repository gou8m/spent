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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import app.spent.ui.theme.Motion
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.navigation.NavType
import androidx.navigation.navArgument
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
    const val PARTY = "party"
    const val GROUP = "group"
    const val GET_STARTED = "get_started"
    const val TERMS = "legal_terms"
    const val PRIVACY = "legal_privacy"
    const val ACCEPTABLE_USE = "legal_acceptable_use"
    const val CONTACT_US = "legal_contact_us"
}

private data class Tab(val route: String, val label: String, val icon: String)

private val TABS = listOf(
    Tab(Routes.HOME, "Home", "house"),
    Tab(Routes.TRANSACTIONS, "Transactions", "arrow-up-down"),
    Tab(Routes.ACCOUNTS, "Accounts", "credit-card"),
    Tab(Routes.SETTINGS, "Settings", "sliders-horizontal"),
)

private fun isTabRoute(route: String?) = TABS.any { it.route == route }

private typealias EnterT = AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition
private typealias ExitT = AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition

/**
 * Screen motion, tuned to the website's crossfade: tab to tab is a clean crossfade; a pushed screen comes in with
 * a short shared-axis glide (a few percent of the width) while fading, and back reverses it. No scaling, so text
 * never shimmers mid-animation.
 */
private const val AXIS = 0.07f
private val navEnter: EnterT = {
    if (isTabRoute(targetState.destination.route) && isTabRoute(initialState.destination.route)) {
        fadeIn(tween(220, delayMillis = 40, easing = LinearEasing))
    } else if (isTabRoute(targetState.destination.route)) {
        slideInHorizontally(tween(Motion.PUSH_MS, easing = Motion.EmphasizedDecel)) { -(it * AXIS).toInt() } + fadeIn(tween(220, delayMillis = 60))
    } else {
        slideInHorizontally(tween(Motion.PUSH_MS, easing = Motion.EmphasizedDecel)) { (it * AXIS).toInt() } + fadeIn(tween(220, delayMillis = 60))
    }
}
private val navExit: ExitT = {
    if (isTabRoute(targetState.destination.route) && isTabRoute(initialState.destination.route)) {
        fadeOut(tween(160, easing = LinearEasing))
    } else {
        slideOutHorizontally(tween(Motion.PUSH_MS, easing = Motion.EmphasizedDecel)) { -(it * AXIS).toInt() } + fadeOut(tween(120))
    }
}
private val navPopEnter: EnterT = {
    slideInHorizontally(tween(Motion.PUSH_MS, easing = Motion.EmphasizedDecel)) { -(it * AXIS).toInt() } + fadeIn(tween(220, delayMillis = 60))
}
private val navPopExit: ExitT = {
    slideOutHorizontally(tween(Motion.PUSH_MS, easing = Motion.EmphasizedDecel)) { (it * AXIS).toInt() } + fadeOut(tween(120))
}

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
    var splitTx by remember { mutableStateOf<String?>(null) }
    var addDate by remember { mutableStateOf<java.time.LocalDate?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { container.repo.bootstrap.start() }
    val boot by container.repo.bootstrap.state.collectAsStateWithLifecycle()
    var addType by remember { mutableStateOf("EXPENSE") }
    val view = androidx.compose.ui.platform.LocalView.current

    // Opened from an app shortcut, the quick-settings tile, the widget or a notification.
    val launchAction by app.spent.platform.LaunchActions.pending.collectAsStateWithLifecycle()
    LaunchedEffect(launchAction) {
        when (launchAction) {
            app.spent.platform.LaunchActions.ADD_EXPENSE -> { addType = "EXPENSE"; addOpen = true }
            app.spent.platform.LaunchActions.ADD_INCOME -> { addType = "INCOME"; addOpen = true }
            app.spent.platform.LaunchActions.TRANSACTIONS -> nav.switchTab(Routes.TRANSACTIONS)
            app.spent.platform.LaunchActions.NOTIFICATIONS -> nav.navigate(Routes.NOTIFICATIONS)
            else -> return@LaunchedEffect
        }
        app.spent.platform.LaunchActions.consume()
    }
    // Phone alerts: keep the background check scheduled, and ask for the permission once, a while after start.
    LaunchedEffect(Unit) { runCatching { app.spent.platform.Alerts.schedule(context) } }
    app.spent.ui.screens.NotificationPermissionPrompt(container, enabled = boot.data != null)

    // The bar and the add button travel with the scroll, pixel for pixel, like the website: scroll down N and the bar
    // moves N toward hidden, scroll up N and it comes back. Settings (one short screen) keeps its bar in place.
    val maxHidePx = with(LocalDensity.current) { 128.dp.toPx() }
    val topGuardPx = with(LocalDensity.current) { 4.dp.toPx() }
    var navHide by remember { mutableFloatStateOf(0f) }
    var scrolled by remember { mutableFloatStateOf(0f) }
    var lastTabRoute by remember { mutableStateOf(Routes.HOME) }
    val hideAllowed by rememberUpdatedState(onTab && route != Routes.SETTINGS)
    LaunchedEffect(route) {
        if (onTab) lastTabRoute = route ?: Routes.HOME
        navHide = 0f
        scrolled = 0f
    }
    val scrollHide = remember(maxHidePx, topGuardPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!hideAllowed || consumed.y == 0f) return Offset.Zero
                scrolled = (scrolled - consumed.y).coerceAtLeast(0f)
                navHide = if (scrolled <= topGuardPx) 0f else (navHide - consumed.y).coerceIn(0f, maxHidePx)
                return Offset.Zero
            }
        }
    }

    // Swipe left or right on a tab screen to go to the next or previous tab, like the website (ignored when a sheet
    // is open, when a child already used the sideways movement, or when the movement is mostly vertical).
    val tabIndex = TABS.indexOfFirst { it.route == route }
    val swipe = Modifier.pointerInput(tabIndex) {
        if (tabIndex < 0) return@pointerInput
        val minDistance = 72.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            val startTime = down.uptimeMillis
            var ok = app.spent.ui.Overlays.open.intValue == 0
            var end = down.position
            var lastTime = startTime
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed && kotlin.math.abs(change.position.x - change.previousPosition.x) > kotlin.math.abs(change.position.y - change.previousPosition.y)) ok = false
                end = change.position
                lastTime = change.uptimeMillis
                if (!change.pressed) break
            }
            val dx = end.x - down.position.x
            val dy = end.y - down.position.y
            if (ok && lastTime - startTime <= 700 && kotlin.math.abs(dx) >= minDistance && kotlin.math.abs(dx) >= kotlin.math.abs(dy) * 1.8f) {
                val next = TABS.getOrNull(tabIndex + if (dx < 0) 1 else -1)
                if (next != null) {
                    app.spent.ui.Haptics.tap(view)
                    nav.switchTab(next.route)
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(c.bg).nestedScroll(scrollHide).then(swipe)) {
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            enterTransition = navEnter,
            exitTransition = navExit,
            popEnterTransition = navPopEnter,
            popExitTransition = navPopExit,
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
            composable(Routes.TRANSACTIONS) {
                TransactionsScreen(
                    container,
                    txRefresh,
                    onBack = { nav.switchTab(Routes.HOME) },
                    onOpenParty = { nav.navigate("${Routes.PARTY}/${android.net.Uri.encode(it)}") },
                    onOpenGroup = { nav.navigate("${Routes.GROUP}/${android.net.Uri.encode(it)}") },
                ) { openTx = it }
            }
            composable("${Routes.PARTY}/{key}") { e ->
                app.spent.ui.screens.PartyChatScreen(
                    container,
                    e.arguments?.getString("key").orEmpty(),
                    onBack = { nav.popBackStack() },
                    onOpenTransaction = { openTx = it },
                    onOpenLoans = { nav.navigate(Routes.LOANS) },
                    onAddForParty = { name, type ->
                        duplicateOf = app.spent.data.Transaction(
                            id = "",
                            accountId = boot.data?.accounts?.firstOrNull { !it.isArchived }?.id.orEmpty(),
                            type = type,
                            amount = 0,
                            currency = container.userCurrency(),
                            title = name,
                            date = java.time.Instant.now().toString(),
                        )
                    },
                    refreshKey = txRefresh,
                )
            }
            composable("${Routes.GROUP}/{id}") { e ->
                app.spent.ui.screens.GroupDetailScreen(container, e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
            }
            composable(Routes.ACCOUNTS) {
                AccountsScreen(
                    container,
                    onBack = { nav.switchTab(Routes.HOME) },
                    onOpenLoans = { nav.navigate(Routes.LOANS) },
                    onSeeAllTransactions = { id ->
                        app.spent.data.PendingFilter.request(app.spent.data.PendingFilter.Request(accountId = id))
                        nav.switchTab(Routes.TRANSACTIONS)
                    },
                ) { openTx = it }
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    container,
                    onProfile = { nav.navigate(Routes.PROFILE) },
                    onPreferences = { nav.navigate(Routes.PREFERENCES) },
                    onBackup = { nav.navigate(Routes.BACKUP) },
                    onAbout = { nav.navigate(Routes.ABOUT) },
                    onHowToUse = { nav.navigate(Routes.GET_STARTED) },
                    onMenu = { menuOpen = true },
                )
            }
            composable(Routes.BUDGETS) { BudgetsScreen(container) { nav.popBackStack() } }
            composable(Routes.GOALS) { GoalsScreen(container) { nav.popBackStack() } }
            composable(Routes.RECURRING) { RecurringScreen(container) { nav.popBackStack() } }
            composable(Routes.CALENDAR) { CalendarScreen(container, { nav.popBackStack() }, onOpenTransaction = { openTx = it }, onAddTransaction = { addDate = it; addOpen = true }) }
            composable(Routes.REPORTS) {
                ReportsScreen(container, { nav.popBackStack() }, onSeeAll = { from, to ->
                    app.spent.data.PendingFilter.request(app.spent.data.PendingFilter.Request(type = "EXPENSE", dateFrom = from, dateTo = to))
                    nav.switchTab(Routes.TRANSACTIONS)
                })
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(container, onNavigate = { target -> runCatching { if (isTabRoute(target)) nav.switchTab(target) else nav.navigate(target) } }) { nav.popBackStack() }
            }
            composable(
                "${Routes.LOANS}?loan={loan}",
                arguments = listOf(navArgument("loan") { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) { e ->
                app.spent.ui.screens.LoansScreen(container, { nav.popBackStack() }, initialLoanId = e.arguments?.getString("loan")) { openTx = it }
            }
            composable(Routes.PROFILE) { ProfileScreen(container, onBack = { nav.popBackStack() }, onBackup = { nav.navigate(Routes.BACKUP) }) }
            composable(Routes.PREFERENCES) { PreferencesScreen(container) { nav.popBackStack() } }
            composable(Routes.BACKUP) { BackupScreen(container) { nav.popBackStack() } }
            composable(Routes.GET_STARTED) { app.spent.ui.screens.GetStartedScreen(onDone = { nav.popBackStack() }) }
            composable(Routes.ABOUT) {
                AboutScreen(onBack = { nav.popBackStack() }, onLegal = { page ->
                    nav.navigate(when (page) {
                        app.spent.ui.screens.LegalPage.TERMS -> Routes.TERMS
                        app.spent.ui.screens.LegalPage.PRIVACY -> Routes.PRIVACY
                        app.spent.ui.screens.LegalPage.ACCEPTABLE_USE -> Routes.ACCEPTABLE_USE
                        app.spent.ui.screens.LegalPage.CONTACT -> Routes.CONTACT_US
                    })
                })
            }
            for ((route, page) in listOf(Routes.TERMS to app.spent.ui.screens.LegalPage.TERMS, Routes.PRIVACY to app.spent.ui.screens.LegalPage.PRIVACY, Routes.ACCEPTABLE_USE to app.spent.ui.screens.LegalPage.ACCEPTABLE_USE, Routes.CONTACT_US to app.spent.ui.screens.LegalPage.CONTACT)) {
                composable(route) {
                    app.spent.ui.screens.LegalPageScreen(page, onBack = { nav.popBackStack() }, onOpen = { next ->
                        nav.navigate(when (next) {
                            app.spent.ui.screens.LegalPage.TERMS -> Routes.TERMS
                            app.spent.ui.screens.LegalPage.PRIVACY -> Routes.PRIVACY
                            app.spent.ui.screens.LegalPage.ACCEPTABLE_USE -> Routes.ACCEPTABLE_USE
                            app.spent.ui.screens.LegalPage.CONTACT -> Routes.CONTACT_US
                        }) { launchSingleTop = true }
                    })
                }
            }
            composable(Routes.CATEGORIES) {
                app.spent.ui.screens.CategoriesScreen(
                    container,
                    onSeeAll = { cat ->
                        app.spent.data.PendingFilter.request(app.spent.data.PendingFilter.Request(categoryId = cat.id, type = cat.type))
                        nav.switchTab(Routes.TRANSACTIONS)
                    },
                ) { nav.popBackStack() }
            }
        }

        if (menuOpen) {
            MenuSheet(onClose = { menuOpen = false }, onPick = { menuOpen = false; nav.navigate(it) })
        }

        // The floating add button exists only on Home and Transactions, as on the website.
        AnimatedVisibility(
            visible = route == Routes.HOME || route == Routes.TRANSACTIONS,
            modifier = Modifier.align(Alignment.BottomEnd),
            enter = scaleIn(Motion.springy(), initialScale = 0.5f) + fadeIn(tween(Motion.FADE_IN_MS)),
            exit = scaleOut(tween(Motion.FADE_OUT_MS + 60), targetScale = 0.7f) + fadeOut(tween(Motion.FADE_OUT_MS + 60)),
        ) {
            val home = route == Routes.HOME
            val cap = with(LocalDensity.current) { (if (home) 72.dp else 68.dp).toPx() }
            AddButton(home = home, onClick = { app.spent.ui.Haptics.tap(view); addOpen = true }, hideOffset = { minOf(navHide, cap) })
        }

        openTx?.let { id ->
            app.spent.ui.screens.TransactionDetailSheet(
                container,
                id,
                onClose = { openTx = null },
                onEdit = { openTx = null; editTx = it },
                onDuplicate = { openTx = null; duplicateOf = it },
                onDeleted = { openTx = null; txRefresh++ },
                onOpenLoan = { loanId -> nav.navigate("${Routes.LOANS}?loan=${android.net.Uri.encode(loanId)}") },
                onOpenGroup = { groupId -> nav.navigate("${Routes.GROUP}/${android.net.Uri.encode(groupId)}") },
                onSplit = { splitTx = it },
            )
        }
        editTx?.let { t ->
            app.spent.ui.screens.TransactionFormSheet(container, t, t.type, onClose = { editTx = null }, onSaved = { editTx = null; txRefresh++ }, onDiscard = { editTx = null; openTx = t.id }, onSplit = { splitTx = it })
        }
        duplicateOf?.let { t ->
            app.spent.ui.screens.TransactionFormSheet(container, t, t.type, onClose = { duplicateOf = null }, onSaved = { duplicateOf = null; txRefresh++ }, asNew = true, onSplit = { splitTx = it })
        }
        splitTx?.let { id ->
            app.spent.ui.screens.SplitFromTransactionSheet(
                container,
                id,
                onClose = { splitTx = null },
                onCreateGroup = {
                    app.spent.data.PendingFilter.openView("groups")
                    nav.switchTab(Routes.TRANSACTIONS)
                },
                onDone = { txRefresh++ },
            )
        }
        if (addOpen) {
            app.spent.ui.screens.TransactionFormSheet(container, null, addType, onClose = { addOpen = false; addType = "EXPENSE"; addDate = null }, onSaved = { addOpen = false; addType = "EXPENSE"; addDate = null; txRefresh++ }, defaultDate = addDate, onSplit = { splitTx = it })
        }

        AnimatedVisibility(
            visible = onTab,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(Motion.springyFast()) { it } + fadeIn(tween(Motion.FADE_IN_MS)),
            exit = slideOutVertically(tween(Motion.FADE_IN_MS, easing = Motion.Sheet)) { it } + fadeOut(tween(Motion.FADE_OUT_MS + 60)),
        ) {
            BubbleBar(
                currentRoute = if (onTab) route else lastTabRoute,
                onSelect = { app.spent.ui.Haptics.tap(view); nav.switchTab(it) },
                modifier = Modifier
                    .offset { IntOffset(0, navHide.roundToInt()) }
                    .graphicsLayer { alpha = 1f - navHide / maxHidePx }
                    .then(if (navHide > 0f) Modifier.pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } } else Modifier),
            )
        }
    }
}

/** The floating add button: 64dp on Home and 56dp elsewhere, a rounded square, 24dp from the right edge. */
@Composable
private fun AddButton(home: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, hideOffset: () -> Float = { 0f }) {
    val c = Spent.colors
    val size = if (home) 64.dp else 56.dp
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .navigationBarsPadding()
            .padding(end = 24.dp, bottom = if (home) 92.dp else 88.dp)
            .offset { IntOffset(0, hideOffset().roundToInt()) }
            .size(size)
            .shadow(10.dp, shape, ambientColor = c.accent.copy(alpha = 0.35f), spotColor = c.accent.copy(alpha = 0.35f))
            .clip(shape)
            .background(c.accent)
            .pressable(onClick, scaleTo = 0.95f),
        contentAlignment = Alignment.Center,
    ) { LucideIcon("plus", size = if (home) 26.dp else 24.dp, tint = c.textOnAccent, strokeWidth = 2.5f) }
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
    BoxWithConstraints(modifier.navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 8.dp).widthIn(max = 448.dp).fillMaxWidth().height(64.dp)) {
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
                    val iconScale by animateFloatAsState(if (on) 1.12f else 1f, Motion.springy(), label = "tabIcon")
                    val labelLift by animateFloatAsState(if (on) 0f else 1f, tween(Motion.FADE_IN_MS, easing = Motion.EmphasizedDecel), label = "tabLabel")
                    Column(
                        Modifier.weight(1f).fillMaxHeight().pressable({ onSelect(tab.route) }, scaleTo = 0.9f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale; translationY = -1.5.dp.toPx() * (1f - labelLift) }) {
                            LucideIcon(tab.icon, size = 21.dp, tint = tint, strokeWidth = if (on) 2.4f else 2f)
                        }
                        Text(tab.label, color = tint, fontSize = 11.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(top = 2.dp).graphicsLayer { alpha = 1f - 0.25f * labelLift })
                    }
                }
            }
        }
    }
}
