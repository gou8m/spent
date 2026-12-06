package app.spent.ui.screens

import app.spent.ui.components.card
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.AppContainer
import app.spent.core.AppLock
import app.spent.platform.Alerts
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.RowDivider
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SpentSheet
import app.spent.ui.components.ToggleRow
import app.spent.ui.theme.Spent
import kotlinx.coroutines.delay

private tailrec fun Context.fragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.fragmentActivity()
    else -> null
}

/** "On this phone": app lock and phone alerts. These live on the phone only, not on the account. */
@Composable
fun PhoneSettingsCard(container: AppContainer) {
    val c = Spent.colors
    val context = LocalContext.current
    val lockOn by container.prefs.appLock.collectAsStateWithLifecycle()
    val alertsOn by container.prefs.phoneAlerts.collectAsStateWithLifecycle()
    var message by remember { mutableStateOf<String?>(null) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            Alerts.schedule(context)
        } else {
            container.prefs.setPhoneAlerts(false)
            message = "Allow notifications for Spent in the phone settings to get alerts."
        }
    }

    Text("ON THIS PHONE", color = c.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp, modifier = Modifier.padding(top = 24.dp, bottom = 10.dp))
    Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp))) {
        ToggleRow(
            "App lock",
            "Ask for fingerprint, face or screen lock",
            lockOn,
            { on ->
                message = null
                if (!on) {
                    container.prefs.setAppLock(false)
                } else if (context.fragmentActivity()?.let { AppLock.available(it) } == true) {
                    container.prefs.setAppLock(true)
                } else {
                    message = "Set a fingerprint, face or screen lock on this phone first."
                }
            },
            icon = "lock",
        )
        RowDivider()
        ToggleRow(
            "Phone alerts",
            "Show alerts as notifications",
            alertsOn,
            { on ->
                message = null
                container.prefs.setPhoneAlerts(on)
                if (!on) app.spent.platform.Push.sync(context)
                if (on) {
                    if (Alerts.permissionGranted(context)) Alerts.schedule(context) else askPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            icon = "bell",
        )
    }
    if (message != null) Text(message!!, color = c.expense, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
}

/**
 * Asks, once and politely, whether to show alerts as notifications. It appears a little while after the person
 * started using the app (never on the first frame), and never again after an answer.
 */
@Composable
fun NotificationPermissionPrompt(container: AppContainer, enabled: Boolean) {
    val c = Spent.colors
    val context = LocalContext.current
    var show by remember { mutableStateOf(false) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        container.prefs.notificationsAsked = true
        if (granted) Alerts.schedule(context) else container.prefs.setPhoneAlerts(false)
    }
    LaunchedEffect(enabled) {
        if (!enabled || container.prefs.notificationsAsked) return@LaunchedEffect
        if (Alerts.permissionGranted(context)) {
            container.prefs.notificationsAsked = true
            return@LaunchedEffect
        }
        delay(2_500)
        show = true
    }
    if (show) {
        SpentSheet(onDismiss = { show = false; container.prefs.notificationsAsked = true }) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Get alerts on this phone?", color = c.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text("Bills due, budgets close to a limit, goals and loans. You choose which in Preferences.", color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp)
                PrimaryButton("Turn on alerts", { show = false; askPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS) })
                SecondaryButton("Not now", { show = false; container.prefs.notificationsAsked = true }, Modifier.fillMaxWidth())
            }
        }
    }
}
