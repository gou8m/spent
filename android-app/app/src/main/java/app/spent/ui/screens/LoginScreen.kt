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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.ui.components.PillField
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(container: AppContainer) {
    val c = Spent.colors
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var needsVerification by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (busy) return
        busy = true
        error = null
        notice = null
        scope.launch {
            val (message, code) = container.signIn(email, password)
            busy = false
            error = message
            needsVerification = code == "email-not-verified"
        }
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        // Soft decorative circles, as on the website's sign-in.
        Box(Modifier.align(Alignment.TopEnd).padding(top = 20.dp).size(320.dp).clip(CircleShape).background(Color(0xFFA8F5A8).copy(alpha = if (c.isDark) 0.18f else 0.9f)))
        Box(Modifier.align(Alignment.CenterStart).padding(top = 120.dp).size(150.dp).clip(CircleShape).background(Color(0xFFC4E4FF).copy(alpha = if (c.isDark) 0.12f else 0.9f)))

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            Column(Modifier.padding(top = 56.dp)) {
                Text("Spent.", color = c.accent, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-2).sp)
                Text("Know where your money goes.", color = c.textSecondary, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            }
            Text("Welcome back", color = c.textPrimary, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, modifier = Modifier.padding(top = 56.dp, bottom = 22.dp))

            PillField("Email", email, { email = it }, placeholder = "you@example.com", keyboardType = KeyboardType.Email)
            PillField("Password", password, { password = it }, modifier = Modifier.padding(top = 16.dp), placeholder = "Your password", password = true, imeAction = ImeAction.Done, onImeAction = { submit() })

            if (error != null) {
                Text(error!!, color = c.expense, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp))
            }
            if (needsVerification) {
                Text(
                    "Send the confirmation email again",
                    color = c.accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp).pressable({
                        scope.launch {
                            runCatching { container.api.accountStep("resend", mapOf("email" to email.trim())) }
                            notice = "If that address has an account, a new link is on its way."
                        }
                    }),
                )
            }
            if (notice != null) Text(notice!!, color = c.textSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))

            PrimaryButton("Sign in", onClick = { submit() }, loading = busy, enabled = email.isNotBlank() && password.isNotEmpty(), modifier = Modifier.padding(top = 26.dp))

            Text(
                "New to Spent? Create your account on spentonline.in, then sign in here.",
                color = c.textSecondary,
                fontSize = 13.5.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 32.dp),
            )
        }
    }
}
