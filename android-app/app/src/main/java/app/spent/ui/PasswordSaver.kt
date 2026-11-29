package app.spent.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager

/** Offers to save the email and password in the phone's password manager after a successful sign-in. */
object PasswordSaver {
    suspend fun offer(context: Context, email: String, password: String) {
        var c: Context? = context
        var activity: Activity? = null
        while (c is ContextWrapper) {
            if (c is Activity) {
                activity = c
                break
            }
            c = c.baseContext
        }
        val host = activity ?: return
        try {
            CredentialManager.create(host).createCredential(host, CreatePasswordRequest(id = email, password = password))
        } catch (_: Exception) {
            // Declined, cancelled or no password manager on this phone: nothing to do.
        }
    }
}
