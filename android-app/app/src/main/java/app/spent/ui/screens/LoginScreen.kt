package app.spent.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.core.ApiException
import app.spent.data.CURRENCY_CODES
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.DateField
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SectionLabel
import app.spent.ui.components.SelectChip
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent
import java.time.LocalDate
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private enum class AuthMode { SIGN_IN, SIGN_UP, FORGOT, SENT }

/** Sign in, create an account, or ask for a password reset link. Account steps use the website's own server rules. */
@Composable
fun LoginScreen(container: AppContainer) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var mode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var birthday by remember { mutableStateOf(LocalDate.now().minusYears(25)) }
    var phone by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("INR") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var needsVerification by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var sentFor by remember { mutableStateOf("") }

    fun switchTo(next: AuthMode) {
        mode = next
        error = null
        notice = null
        needsVerification = false
    }

    suspend fun step(op: String, fields: Map<String, String>): String? = try {
        val result = container.api.accountStep(op, fields)
        result["error"]?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.jsonPrimitive?.contentOrNull
    } catch (e: ApiException) {
        e.message
    }

    fun submit() {
        if (busy) return
        busy = true
        error = null
        notice = null
        scope.launch {
            when (mode) {
                AuthMode.SIGN_IN -> {
                    val (message, code) = container.signIn(email, password)
                    error = message
                    needsVerification = code == "email-not-verified"
                }
                AuthMode.SIGN_UP -> {
                    val problem = step(
                        "register",
                        buildMap {
                            put("name", name.trim())
                            put("email", email.trim())
                            put("password", password)
                            put("currency", currency)
                            put("dateOfBirth", birthday.toString())
                            if (phone.isNotBlank()) put("phone", phone.trim())
                        },
                    )
                    if (problem != null) error = problem else {
                        sentFor = email.trim()
                        mode = AuthMode.SENT
                    }
                }
                AuthMode.FORGOT -> {
                    val problem = step("forgot", mapOf("email" to email.trim()))
                    if (problem != null) error = problem else {
                        sentFor = email.trim()
                        mode = AuthMode.SENT
                    }
                }
                AuthMode.SENT -> Unit
            }
            busy = false
        }
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        // One soft circle, tucked into the top corner so it never sits behind the form.
        Box(Modifier.align(Alignment.TopEnd).offset(x = 90.dp, y = (-70).dp).size(260.dp).clip(CircleShape).background(Color(0xFFA8F5A8).copy(alpha = if (c.isDark) 0.14f else 0.85f)))

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        ) {
            Column(Modifier.padding(top = 48.dp)) {
                Text("Spent.", color = c.accent, fontSize = 52.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-2).sp)
                Text("Know where your money goes.", color = c.textSecondary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            AnimatedContent(targetState = mode, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "authMode") { m ->
                Column(Modifier.fillMaxWidth().padding(top = 36.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        when (m) {
                            AuthMode.SIGN_IN -> "Welcome back"
                            AuthMode.SIGN_UP -> "Create account"
                            AuthMode.FORGOT -> "Reset password"
                            AuthMode.SENT -> "Check your email"
                        },
                        color = c.textPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp,
                    )
                    when (m) {
                        AuthMode.SENT -> {
                            Text(
                                if (sentFor.isEmpty()) "We sent you a link." else "We sent a link to $sentFor. Open it, then come back and sign in.",
                                color = c.textSecondary,
                                fontSize = 15.sp,
                            )
                            PrimaryButton("Back to sign in", { switchTo(AuthMode.SIGN_IN) })
                        }
                        else -> {
                            if (m == AuthMode.SIGN_UP) PillField("Name", name, { name = it }, placeholder = "Your name")
                            PillField("Email", email, { email = it }, placeholder = "you@example.com", keyboardType = KeyboardType.Email)
                            if (m != AuthMode.FORGOT) {
                                PillField(
                                    "Password",
                                    password,
                                    { password = it },
                                    placeholder = if (m == AuthMode.SIGN_UP) "At least 8 characters" else "Your password",
                                    password = true,
                                    imeAction = if (m == AuthMode.SIGN_IN) ImeAction.Done else ImeAction.Next,
                                    onImeAction = { if (m == AuthMode.SIGN_IN) submit() },
                                )
                            }
                            if (m == AuthMode.SIGN_UP) {
                                DateField("Date of birth", birthday, { birthday = it })
                                PillField("Phone (optional)", phone, { phone = it }, placeholder = "Only if you want to add it", keyboardType = KeyboardType.Phone)
                                SectionLabel("Currency")
                                ChipFlow { CURRENCY_CODES.forEach { code -> SelectChip(code, currency == code, { currency = code }) } }
                                Text("Spent is for people aged 18 or over. No bank login and no phone permissions are ever needed.", color = c.textSecondary, fontSize = 12.5.sp)
                            }
                            if (error != null) Text(error!!, color = c.expense, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            if (needsVerification) {
                                Text(
                                    "Send the confirmation email again",
                                    color = c.accent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.pressable({
                                        scope.launch {
                                            runCatching { container.api.accountStep("resend", mapOf("email" to email.trim())) }
                                            notice = "If that address has an account, a new link is on its way."
                                        }
                                    }),
                                )
                            }
                            if (notice != null) Text(notice!!, color = c.textSecondary, fontSize = 13.sp)
                            val ready = when (m) {
                                AuthMode.SIGN_IN -> email.isNotBlank() && password.isNotEmpty()
                                AuthMode.SIGN_UP -> name.isNotBlank() && email.isNotBlank() && password.length >= 8
                                else -> email.isNotBlank()
                            }
                            PrimaryButton(
                                when (m) {
                                    AuthMode.SIGN_IN -> "Sign in"
                                    AuthMode.SIGN_UP -> "Create account"
                                    else -> "Send reset link"
                                },
                                onClick = { submit() },
                                loading = busy,
                                enabled = ready,
                            )
                            val link = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            when (m) {
                                AuthMode.SIGN_IN -> {
                                    Text("Forgot your password?", color = c.accent, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, modifier = link.pressable({ switchTo(AuthMode.FORGOT) }))
                                    Text("New to Spent? Create an account", color = c.accent, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, modifier = link.pressable({ switchTo(AuthMode.SIGN_UP) }))
                                    Text(
                                        "See how Spent works",
                                        color = c.textSecondary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = link.pressable({
                                            runCatching {
                                                context.startActivity(
                                                    android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.spentonline.in/get-started")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                                                )
                                            }
                                        }),
                                    )
                                }
                                else -> Text("Back to sign in", color = c.accent, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, modifier = link.pressable({ switchTo(AuthMode.SIGN_IN) }))
                            }
                        }
                    }
                }
            }
            Box(Modifier.padding(bottom = 32.dp))
        }
    }
}
