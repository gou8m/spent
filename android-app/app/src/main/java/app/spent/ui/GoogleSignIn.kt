package app.spent.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import app.spent.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/** Sign in with Google on the phone. Returns the ID token, or a message to show (null message means the person cancelled). */
object GoogleSignIn {
    val available: Boolean get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    class Result(val idToken: String? = null, val message: String? = null)

    private fun Context.findActivity(): Activity? {
        var c: Context? = this
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }

    suspend fun requestIdToken(context: Context): Result {
        val activity = context.findActivity() ?: return Result(message = "Google sign-in is not available here.")
        val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val response = CredentialManager.create(activity).getCredential(activity, request)
            val credential = response.credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                Result(idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                Result(message = "Google sign-in failed. Try again.")
            }
        } catch (e: GetCredentialCancellationException) {
            Result()
        } catch (e: NoCredentialException) {
            Result(message = "No Google account found on this phone.")
        } catch (e: GoogleIdTokenParsingException) {
            Result(message = "Google sign-in failed. Try again.")
        } catch (e: GetCredentialException) {
            Result(message = "Google sign-in failed. Try again.")
        }
    }
}
