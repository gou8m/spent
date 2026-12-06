package app.spent.platform

import android.content.Context
import app.spent.SpentApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlin.coroutines.resume

/**
 * Push notifications through Firebase. The phone gives the server its push address only while someone is signed
 * in with alerts on and allowed; nothing is sent to Google before that. Every call is safe to make on a build or
 * phone without Firebase: the 6-hour check in [Alerts] still works.
 */
object Push {
    /** Registers or removes this phone, to match the current settings. Call whenever they may have changed. */
    fun sync(context: Context) {
        val app = context.applicationContext as? SpentApp ?: return
        val container = app.container
        container.scope.launch {
            runCatching {
                val wanted = container.api.hasSession() && container.prefs.phoneAlerts.value && Alerts.permissionGranted(app)
                if (!wanted) {
                    val old = container.prefs.pushToken ?: return@runCatching
                    if (container.api.hasSession()) container.api.action("unregisterPushDeviceAction", JsonPrimitive(old))
                    forget(app)
                    return@runCatching
                }
                val messaging = FirebaseMessaging.getInstance()
                messaging.isAutoInitEnabled = true
                val token = suspendCancellableCoroutine<String?> { cont ->
                    messaging.token.addOnCompleteListener { task -> cont.resume(if (task.isSuccessful) task.result else null) }
                } ?: return@runCatching
                val answer = container.api.action("registerPushDeviceAction", JsonPrimitive(token)) as? JsonObject
                val userId = (answer?.get("userId") as? JsonPrimitive)?.contentOrNull ?: return@runCatching
                container.prefs.pushUserId = userId
                container.prefs.pushToken = token
            }
        }
    }

    /** Signed out, or alerts turned off: the address is thrown away, so nothing more can arrive. */
    fun forget(context: Context) {
        val app = context.applicationContext as? SpentApp
        app?.container?.prefs?.let {
            it.pushToken = null
            it.pushUserId = null
        }
        runCatching {
            val messaging = FirebaseMessaging.getInstance()
            messaging.isAutoInitEnabled = false
            messaging.deleteToken()
        }
    }
}

class PushService : FirebaseMessagingService() {
    override fun onNewToken(token: String) = Push.sync(this)

    override fun onMessageReceived(message: RemoteMessage) {
        val container = (applicationContext as SpentApp).container
        val data = message.data
        // Only for the person signed in on this phone, and only while they want alerts.
        if (!container.api.hasSession() || !container.prefs.phoneAlerts.value) return
        if (data["uid"] == null || data["uid"] != container.prefs.pushUserId) return
        val ids = data["alertId"]?.split(",")?.filter { it.isNotEmpty() }.orEmpty()
        if (ids.isEmpty() || !Alerts.permissionGranted(this)) return
        val posted = container.prefs.postedAlertIds
        // The 6-hour check may have shown it already.
        if (posted.containsAll(ids)) return
        container.prefs.postedAlertIds = posted + ids
        Alerts.show(this, ids.singleOrNull() ?: "summary", data["title"] ?: "Spent", data["body"].orEmpty())
    }
}
