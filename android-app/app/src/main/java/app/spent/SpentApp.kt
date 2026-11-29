package app.spent

import app.spent.platform.AuthLinks
import android.app.Application
import app.spent.core.ApiClient
import app.spent.core.ApiException
import app.spent.core.DiskCache
import app.spent.core.OfflineQueue
import app.spent.core.Prefs
import app.spent.core.TokenStore
import app.spent.data.Repository
import app.spent.data.User
import app.spent.ui.components.LucideIcons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SpentApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Parse the icon table off the main thread so launch is not delayed.
        container.scope.launch(Dispatchers.IO) { LucideIcons.load(this@SpentApp) }
    }
}

/** Who is using the app right now. */
sealed interface Session {
    data object SignedOut : Session

    /** `user` is null only for the moment before the first server answer on a brand-new install of a returning session. */
    data class SignedIn(val user: User?) : Session
}

class AppContainer(app: Application, apiOverride: ApiClient? = null) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val tokens = TokenStore(app)
    private val cache = DiskCache(app)
    val prefs = Prefs(app)
    val api: ApiClient = apiOverride ?: ApiClient(BuildConfig.API_BASE, tokens)
    val queue = OfflineQueue(app)
    val repo = Repository(api, cache, scope, queue)

    private val _session = MutableStateFlow<Session>(if (api.hasSession()) Session.SignedIn(null) else Session.SignedOut)
    val session: StateFlow<Session> = _session

    init {
        // Whenever a connection comes back, send what was saved offline.
        runCatching {
            val cm = app.getSystemService(android.net.ConnectivityManager::class.java)
            cm.registerDefaultNetworkCallback(
                object : android.net.ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: android.net.Network) {
                        if (api.hasSession()) scope.launch { repo.flushQueue() }
                    }
                },
            )
        }
        scope.launch {
            api.signedOut.collectLatest {
                repo.clearCache()
                if (_session.value is Session.SignedIn) AuthLinks.markSessionEnded()
                _session.value = Session.SignedOut
            }
        }
    }

    /** The signed-in person's currency (from the latest server data, falling back to the sign-in answer). */
    fun userCurrency(): String =
        repo.bootstrap.state.value.data?.user?.currency ?: (session.value as? Session.SignedIn)?.user?.currency ?: "INR"

    fun currencyOf(dashboard: app.spent.data.Dashboard): String = repo.bootstrap.state.value.data?.user?.currency
        ?: (session.value as? Session.SignedIn)?.user?.currency
        ?: dashboard.accounts.firstOrNull()?.currency
        ?: "INR"

    /** Returns null on success, or a message for the sign-in screen (and a code when it is "email not verified"). */
    suspend fun signIn(email: String, password: String): Pair<String?, String?> = try {
        val user = api.login(email.trim(), password)
        val parsed = app.spent.core.AppJson.decodeFromJsonElement(User.serializer(), user)
        _session.value = Session.SignedIn(parsed)
        null to null
    } catch (e: ApiException) {
        e.message to e.errorCode
    }

    suspend fun signInWithGoogle(idToken: String): String? = try {
        val user = api.loginWithGoogle(idToken)
        val parsed = app.spent.core.AppJson.decodeFromJsonElement(User.serializer(), user)
        _session.value = Session.SignedIn(parsed)
        null
    } catch (e: ApiException) {
        e.message
    }

    /** Instant: the phone forgets the person first, the server is told in the background. */
    fun signOut() {
        val refresh = api.clearLocalSession()
        repo.clearCache()
        _session.value = Session.SignedOut
        scope.launch { api.revoke(refresh) }
    }
}
