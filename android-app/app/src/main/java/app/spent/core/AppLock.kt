package app.spent.core

import android.os.SystemClock
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The optional app lock. The app locks when it is opened fresh, and again after it has been in the background for
 * [GRACE_MS]. Unlocking uses the phone's own fingerprint, face or screen lock (never a separate PIN).
 */
object AppLock {
    const val GRACE_MS = 30_000L
    private const val AUTH = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

    private val _locked = MutableStateFlow(false)
    val locked: StateFlow<Boolean> = _locked

    private var started = false
    private var stoppedAt = 0L
    private var prompting = false

    /** Called from the activity's onCreate; only the first call in a process locks (a rotation must not). */
    fun onCreate(enabled: Boolean) {
        if (started) return
        started = true
        _locked.value = enabled && canAuthenticateNow
    }

    /** Whether the phone has a fingerprint, face or screen lock set up (set on [onCreate] callers via [check]). */
    private var canAuthenticateNow = true

    fun check(activity: FragmentActivity): Boolean {
        canAuthenticateNow = BiometricManager.from(activity).canAuthenticate(AUTH) == BiometricManager.BIOMETRIC_SUCCESS
        return canAuthenticateNow
    }

    fun onStop() {
        stoppedAt = SystemClock.elapsedRealtime()
    }

    fun onStart(enabled: Boolean) {
        if (enabled && stoppedAt > 0 && SystemClock.elapsedRealtime() - stoppedAt >= GRACE_MS) _locked.value = true
    }

    fun unlock() {
        _locked.value = false
    }

    /** Shows the system prompt. Does nothing if one is already showing. */
    fun prompt(activity: FragmentActivity) {
        if (prompting || !_locked.value) return
        if (!check(activity)) {
            // Nothing to ask with (the phone lock was removed): do not lock the person out of their own data.
            _locked.value = false
            return
        }
        prompting = true
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                prompting = false
                _locked.value = false
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                prompting = false
            }
        }
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Spent")
            .setAllowedAuthenticators(AUTH)
            .build()
        BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback).authenticate(info)
    }

    /** Used by the Preferences switch: turning the lock on first proves the phone can authenticate. */
    fun available(activity: FragmentActivity): Boolean = check(activity)
}
