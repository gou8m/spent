package app.spent.ui.screens

import app.spent.data.CURRENCY_NAMES
import app.spent.ui.components.SelectField
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import app.spent.ui.components.card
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.SquareIconButton
import androidx.compose.material3.Text
import app.spent.ui.GoogleSignIn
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
import app.spent.ui.components.DateField
import app.spent.ui.components.FormSheet
import app.spent.ui.components.SecondaryButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SectionLabel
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
fun LoginScreen(container: AppContainer, onOpenLegal: (LegalPage) -> Unit = {}, startMode: String = "signin") {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var mode by remember { mutableStateOf(when (startMode) { "signup" -> AuthMode.SIGN_UP; "forgot" -> AuthMode.FORGOT; else -> AuthMode.SIGN_IN }) }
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
                    if (message == null) {
                        val saveEmail = email.trim()
                        val savePassword = password
                        container.scope.launch { app.spent.ui.PasswordSaver.offer(context, saveEmail, savePassword) }
                    }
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

    val hold by container.deletionHold.collectAsStateWithLifecycle()
    hold?.let { h ->
        var working by remember { mutableStateOf(false) }
        var sure by remember { mutableStateOf(false) }
        var problem by remember { mutableStateOf<String?>(null) }
        val date = remember(h.dueAt) { runCatching { java.time.Instant.parse(h.dueAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy")) }.getOrDefault("") }
        fun answer(choice: String) {
            working = true
            scope.launch {
                problem = container.answerHold(choice)
                working = false
                if (problem == null) {
                    password = ""
                    notice = if (choice == "restore") "Your account is restored. Sign in to continue." else "Your account was deleted."
                }
            }
        }
        FormSheet(
            "Your account is being deleted",
            onClose = { container.deletionHold.value = null },
            onSave = { answer("restore") },
            saveLabel = "Restore my account",
            saving = working,
            error = problem,
            height = 430,
            extraActions = { SecondaryButton(if (sure) "Tap again to delete for good" else "Delete now", { if (sure) answer("now") else sure = true }, enabled = !working) },
        ) {
            Text(
                "It will be deleted on $date. Until then your data is kept, and you can restore everything. After that date it is gone for good.",
                color = c.textSecondary, fontSize = 14.sp, lineHeight = 21.sp,
            )
        }
    }

    val hero = mode == AuthMode.SIGN_IN
    Box(Modifier.fillMaxSize().background(c.bg)) {
        if (hero) {
            Box(Modifier.align(Alignment.TopEnd).offset(x = 90.dp, y = (-120).dp).size(280.dp).clip(CircleShape).background(Brush.radialGradient(listOf(c.accent, lerp(c.accent, c.heroInk, 0.65f)))))
            Box(Modifier.align(Alignment.TopStart).offset(x = (-60).dp, y = 120.dp).size(130.dp).clip(CircleShape).background(c.accentSubtle))
        }
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 40.dp),
        ) {
            if (hero) {
                Column(Modifier.padding(top = 84.dp)) {
                    Text("Spent.", color = c.accent, fontSize = 52.sp, lineHeight = 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-2).sp)
                    Text("Know where your money goes.", color = c.textSecondary, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
                }
            } else if (mode != AuthMode.SENT) {
                // The title shares the back button's line, which keeps the whole form on one screen.
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SquareIconButton("chevron-left", "Back to sign in", { switchTo(AuthMode.SIGN_IN) })
                    Text(if (mode == AuthMode.SIGN_UP) "Create account" else "Forgot password?", color = c.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
                }
                if (mode == AuthMode.FORGOT) Text("Enter your email and we will send you a reset link.", color = c.textSecondary, fontSize = 15.sp, modifier = Modifier.padding(top = 14.dp))
            }
            AnimatedContent(targetState = mode, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "authMode") { m ->
                Column(Modifier.fillMaxWidth()) {
                    when (m) {
                        AuthMode.SENT -> {
                            Column(Modifier.fillMaxWidth().padding(top = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(96.dp).clip(RoundedCornerShape(28.dp)).background(c.accentSubtle), contentAlignment = Alignment.Center) { LucideIcon("mail", size = 40.dp, tint = c.accentHover) }
                                Text("Check your email", color = c.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, modifier = Modifier.padding(top = 24.dp))
                                Text(
                                    if (sentFor.isEmpty()) "We sent you a link." else "We sent a link to $sentFor. Open it, then come back and sign in.",
                                    color = c.textSecondary, fontSize = 15.sp, lineHeight = 24.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            PrimaryButton("Back to sign in", { switchTo(AuthMode.SIGN_IN) }, Modifier.padding(top = 32.dp))
                        }
                        else -> {
                            if (m == AuthMode.SIGN_IN) Text("Welcome back", color = c.textPrimary, fontSize = 26.sp, lineHeight = 39.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, modifier = Modifier.padding(top = 66.dp))
                            if (error != null) {
                                Column(Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.expenseSubtle).padding(horizontal = 16.dp, vertical = 10.dp)) {
                                    Text(error!!, color = c.expense, fontSize = 14.sp)
                                    if (needsVerification) {
                                        Text(
                                            "Resend verification email",
                                            color = c.expense, fontSize = 14.sp, fontWeight = FontWeight.Medium, textDecoration = TextDecoration.Underline,
                                            modifier = Modifier.padding(top = 4.dp).pressable({
                                                scope.launch {
                                                    runCatching { container.api.accountStep("resend", mapOf("email" to email.trim())) }
                                                    notice = "If that address has an account, a new link is on its way."
                                                }
                                            }),
                                        )
                                    }
                                }
                            }
                            if (notice != null) Text(notice!!, color = c.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
                            Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(if (m == AuthMode.SIGN_UP) 14.dp else 16.dp)) {
                                if (m == AuthMode.SIGN_UP) PillField("Name", name, { name = it }, placeholder = "Alex Morgan")
                                PillField("Email", email, { email = it }, placeholder = "you@example.com", keyboardType = KeyboardType.Email, contentType = androidx.compose.ui.autofill.ContentType.EmailAddress)
                                if (m == AuthMode.SIGN_UP) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        DateField("Date of birth", birthday, { birthday = it }, Modifier.weight(1f), labelInfo = "Spent is for people aged 18 or over.")
                                        PillField("Phone (optional)", phone, { phone = it }, Modifier.weight(1f), placeholder = "Phone", keyboardType = KeyboardType.Phone)
                                    }
                                }
                                if (m != AuthMode.FORGOT) {
                                    PillField(
                                        "Password",
                                        password,
                                        { password = it },
                                        placeholder = if (m == AuthMode.SIGN_UP) "At least 8 characters" else "\u2022\u2022\u2022\u2022\u2022\u2022\u2022\u2022",
                                        password = true,
                                        labelInfo = if (m == AuthMode.SIGN_UP) "Use 8 or more characters, with an uppercase letter, a lowercase letter, a number and a symbol." else null,
                                        contentType = if (m == AuthMode.SIGN_UP) androidx.compose.ui.autofill.ContentType.NewPassword else androidx.compose.ui.autofill.ContentType.Password,
                                        imeAction = if (m == AuthMode.SIGN_IN) ImeAction.Done else ImeAction.Next,
                                        onImeAction = { if (m == AuthMode.SIGN_IN) submit() },
                                    )
                                }
                                if (m == AuthMode.SIGN_UP) {
                                    SelectField(
                                        "Primary currency", "$currency — ${CURRENCY_NAMES[currency] ?: currency}",
                                        CURRENCY_CODES.map { it to "$it — ${CURRENCY_NAMES[it] ?: it}" }, { currency = it },
                                        labelInfo = "You can change it later, up to 3 times.",
                                    )
                                }
                                if (m == AuthMode.SIGN_IN) {
                                    Text("Forgot password?", color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().pressable({ switchTo(AuthMode.FORGOT) }, scaleTo = 0.97f))
                                }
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
                                    large = true,
                                )
                            }
                            if ((m == AuthMode.SIGN_IN || m == AuthMode.SIGN_UP) && GoogleSignIn.available) {
                                Row(Modifier.padding(top = 20.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(Modifier.weight(1f).height(1.dp).background(c.divider))
                                    Text("or", color = c.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Box(Modifier.weight(1f).height(1.dp).background(c.divider))
                                }
                                Row(
                                    Modifier.padding(top = 20.dp).fillMaxWidth().height(56.dp).card(CircleShape).pressable({
                                        if (!busy) {
                                            busy = true
                                            error = null
                                            scope.launch {
                                                val result = GoogleSignIn.requestIdToken(context)
                                                if (result.idToken != null) error = container.signInWithGoogle(result.idToken) else error = result.message
                                                busy = false
                                            }
                                        }
                                    }, scaleTo = 0.98f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(app.spent.R.drawable.ic_google_g), contentDescription = null, modifier = Modifier.size(22.dp))
                                    Text("Continue with Google", color = c.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 12.dp))
                                }
                            }
                            when (m) {
                                AuthMode.SIGN_IN -> {
                                    Text(
                                        buildAnnotatedString {
                                            append("New to Spent? ")
                                            withStyle(SpanStyle(color = c.accent, fontWeight = FontWeight.Bold)) { append("Create an account") }
                                        },
                                        color = c.textSecondary, fontSize = 15.sp, textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(top = 24.dp).fillMaxWidth().pressable({ switchTo(AuthMode.SIGN_UP) }, scaleTo = 0.98f),
                                    )
                                }
                                AuthMode.SIGN_UP -> {
                                    androidx.compose.foundation.layout.FlowRow(
                                        Modifier.padding(top = 16.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        val small = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
                                        Text("By creating an account you agree to the ", color = c.textSecondary, style = small)
                                        Text("Terms", color = c.accent, style = small.copy(fontWeight = FontWeight.Bold), modifier = Modifier.pressable({ onOpenLegal(LegalPage.TERMS) }, scaleTo = 0.95f))
                                        Text(" and ", color = c.textSecondary, style = small)
                                        Text("Privacy policy", color = c.accent, style = small.copy(fontWeight = FontWeight.Bold), modifier = Modifier.pressable({ onOpenLegal(LegalPage.PRIVACY) }, scaleTo = 0.95f))
                                        Text(".", color = c.textSecondary, style = small)
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}
