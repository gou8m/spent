package app.spent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.core.ApiException
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SquareIconButton
import app.spent.ui.theme.Spent
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** The website's flat result screen: an icon tile, a title, a short message and the actions under it. */
@Composable
fun AuthStatus(icon: String, error: Boolean, title: String, message: String, actions: @Composable () -> Unit) {
    val c = Spent.colors
    Column(
        Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.padding(top = 92.dp).size(96.dp).clip(RoundedCornerShape(28.dp)).background(if (error) c.expenseSubtle else c.accentSubtle),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(icon, size = 44.dp, tint = if (error) c.expense else c.accentHover) }
        Text(title, color = c.textPrimary, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 24.dp))
        Text(message, color = c.textSecondary, fontSize = 15.sp, lineHeight = 24.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        Column(Modifier.padding(top = 32.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) { actions() }
    }
}

private suspend fun step(container: AppContainer, op: String, fields: Map<String, String>): Pair<String?, kotlinx.serialization.json.JsonObject?> = try {
    val r = container.api.accountStep(op, fields)
    r["error"]?.takeIf { it !is JsonNull }?.jsonPrimitive?.contentOrNull to r
} catch (e: ApiException) {
    e.message to null
}

/** "Confirm your email" and "Confirm your new email" links. */
@Composable
fun VerifyLinkScreen(container: AppContainer, change: Boolean, token: String, onDone: () -> Unit) {
    var state by remember { mutableStateOf<String?>("checking") }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(token) {
        if (token.isBlank()) {
            error = "Missing verification link."
        } else {
            error = step(container, if (change) "verify-change" else "verify", mapOf("token" to token)).first
        }
        state = null
    }
    if (state == "checking") {
        AuthStatus("loader", false, "Checking your link", "One moment.") {}
        return
    }
    val failed = error != null
    AuthStatus(
        if (failed) "circle-x" else "circle-check",
        failed,
        if (failed) "Verification failed" else if (change) "Email changed" else "Email verified",
        error ?: if (change) "Your new email is now your sign-in email." else "You can now sign in to your account.",
    ) { PrimaryButton(if (change) "Done" else "Go to sign in", onDone, large = true, corner = 20.dp, bold = true) }
}

/** The reset link from "Forgot password": checks the link, then asks for the new password twice. */
@Composable
fun ResetPasswordScreen(container: AppContainer, token: String, onForgot: () -> Unit, onDone: () -> Unit) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("checking") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(token) {
        link = if (token.isBlank()) "invalid" else {
            val (_, r) = step(container, "check-reset", mapOf("token" to token))
            r?.get("state")?.jsonPrimitive?.contentOrNull ?: "valid"
        }
    }
    when {
        done -> AuthStatus("circle-check", false, "Password updated", "Sign in with your new password.") {
            PrimaryButton("Go to sign in", onDone, large = true, corner = 20.dp, bold = true)
        }
        link == "expired" || link == "invalid" -> AuthStatus(
            "circle-x", true,
            if (link == "expired") "This link has expired" else "This link cannot be used",
            if (link == "expired") "Reset links work for 1 hour." else "It may have been used already, or a newer link was sent.",
        ) {
            PrimaryButton("Get a new link", onForgot, large = true, corner = 20.dp, bold = true)
            SecondaryButton("Back to sign in", onDone, Modifier.fillMaxWidth())
        }
        else -> Column(
            Modifier.fillMaxSize().background(c.bg).statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 28.dp, bottom = 40.dp),
        ) {
            SquareIconButton("chevron-left", "Back to sign in", onDone)
            Text("New password", color = c.accent, fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp, modifier = Modifier.padding(top = 18.dp))
            Text("Choose a strong password you have not used before.", color = c.textSecondary, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
            if (link == "checking") return@Column
            Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillField("New password", password, { password = it; error = null }, placeholder = "At least 8 characters", password = true, error = error, contentType = androidx.compose.ui.autofill.ContentType.NewPassword)
                    Text("Uppercase, lowercase, a number, and a symbol.", color = c.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                }
                PillField("Confirm password", confirm, { confirm = it; confirmError = null }, placeholder = "Re-enter password", password = true, error = confirmError)
                PrimaryButton(
                    if (busy) "Updating…" else "Update password",
                    {
                        if (busy) return@PrimaryButton
                        if (confirm != password) {
                            confirmError = "Passwords do not match"
                            return@PrimaryButton
                        }
                        busy = true
                        scope.launch {
                            val (problem, _) = step(container, "reset", mapOf("token" to token, "password" to password))
                            busy = false
                            if (problem == null) done = true
                            else if (problem.contains("expired")) link = "expired"
                            else if (problem.contains("invalid")) link = "invalid"
                            else error = problem
                        }
                    },
                    loading = busy, large = true, corner = 20.dp, bold = true, enabled = password.isNotEmpty() && confirm.isNotEmpty(),
                )
            }
        }
    }
}

/** Shown when the server ended the session (signed out elsewhere, or the account was deleted). */
@Composable
fun SessionEndedScreen(onSignIn: () -> Unit, onCreate: () -> Unit) {
    AuthStatus("log-out", false, "You are signed out", "Your session ended, or this account no longer exists.") {
        PrimaryButton("Sign in", onSignIn, large = true, corner = 20.dp, bold = true)
        SecondaryButton("Create an account", onCreate, Modifier.fillMaxWidth())
    }
}
