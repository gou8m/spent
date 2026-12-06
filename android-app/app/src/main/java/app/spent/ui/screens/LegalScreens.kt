package app.spent.ui.screens

import app.spent.ui.components.card
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.ui.components.BackHeader
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.pressable
import app.spent.ui.theme.Spent

const val SUPPORT_EMAIL = "help@spentonline.in"

/** The four legal pages, so screens can link to each other without ever leaving the app. */
enum class LegalPage(val title: String, val footerLabel: String) {
    TERMS("Terms of Service", "Terms"),
    PRIVACY("Privacy Policy", "Privacy Policy"),
    ACCEPTABLE_USE("Acceptable Use Policy", "Acceptable Use"),
    CONTACT("Contact", "Contact us"),
}

sealed interface LegalBlock
/** Inline markup: **bold**, [[terms|text]] / [[privacy|text]] / [[acceptable-use|text]] for in-app links, [[mail]] for the support address. */
data class LegalPara(val text: String) : LegalBlock
data class LegalBullets(val items: List<String>, val spacing: Int = 6) : LegalBlock
data class LegalSection(val heading: String?, val blocks: List<LegalBlock>)

private fun legalMail(context: Context) {
    runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$SUPPORT_EMAIL")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(context, "No mail app found. The address is $SUPPORT_EMAIL", Toast.LENGTH_LONG).show() }
}

private fun legalCopy(context: Context) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Email", SUPPORT_EMAIL))
    Toast.makeText(context, "Email address copied", Toast.LENGTH_SHORT).show()
}

private val MARKUP = Regex("""\*\*(.+?)\*\*|\[\[([a-z-]+)(?:\|(.+?))?\]\]""")

@Composable
private fun markup(text: String, onOpen: ((LegalPage) -> Unit)?): AnnotatedString {
    val c = Spent.colors
    val context = LocalContext.current
    val linkStyle = TextLinkStyles(SpanStyle(color = c.accent, fontWeight = FontWeight.SemiBold))
    return buildAnnotatedString {
        var last = 0
        for (m in MARKUP.findAll(text)) {
            append(text.substring(last, m.range.first))
            last = m.range.last + 1
            val bold = m.groups[1]?.value
            if (bold != null) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
                continue
            }
            val key = m.groups[2]?.value.orEmpty()
            val label = m.groups[3]?.value
            if (key == "mail") {
                withLink(LinkAnnotation.Clickable("mail", linkStyle) { legalMail(context) }) { append(SUPPORT_EMAIL) }
            } else {
                val page = when (key) {
                    "terms" -> LegalPage.TERMS
                    "privacy" -> LegalPage.PRIVACY
                    "acceptable-use" -> LegalPage.ACCEPTABLE_USE
                    else -> null
                }
                if (page != null && onOpen != null) {
                    withLink(LinkAnnotation.Clickable(key, linkStyle) { onOpen(page) }) { append(label ?: page.title) }
                } else {
                    append(label ?: "")
                }
            }
        }
        append(text.substring(last))
    }
}

/** The web legal pages, natively: back header, "Last updated" line, headed sections, bullet lists, accent links. */
@Composable
fun LegalScreen(
    title: String,
    sections: List<LegalSection>,
    onBack: () -> Unit,
    lastUpdated: String? = null,
    current: LegalPage? = null,
    onOpen: ((LegalPage) -> Unit)? = null,
    intro: (@Composable () -> Unit)? = null,
) {
    val c = Spent.colors
    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = 80.dp)) {
        BackHeader(title, onBack, Modifier.padding(top = 12.dp))
        Column(Modifier.padding(horizontal = 20.dp).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            if (lastUpdated != null) Text("Last updated $lastUpdated", color = c.textSecondary, fontSize = 13.sp)
            intro?.invoke()
            sections.forEach { section ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (section.heading != null) Text(section.heading, color = c.textPrimary, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
                    section.blocks.forEach { block ->
                        when (block) {
                            is LegalPara -> Text(markup(block.text, onOpen), color = c.textPrimary, fontSize = 14.5.sp, lineHeight = 22.sp)
                            is LegalBullets -> Column(verticalArrangement = Arrangement.spacedBy(block.spacing.dp)) {
                                block.items.forEach { item ->
                                    Row(Modifier.padding(start = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("•", color = c.textPrimary, fontSize = 14.5.sp, lineHeight = 22.sp)
                                        Text(markup(item, onOpen), color = c.textPrimary, fontSize = 14.5.sp, lineHeight = 22.sp, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (onOpen != null) {
                Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(1.dp).background(c.divider))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 2.dp)) {
                    LegalPage.entries.filter { it != current }.forEach { p ->
                        Text(p.footerLabel, color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.pressable({ onOpen(p) }, scaleTo = 0.97f).padding(vertical = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun LegalPageScreen(page: LegalPage, onBack: () -> Unit, onOpen: ((LegalPage) -> Unit)? = null) {
    when (page) {
        LegalPage.TERMS -> TermsScreen(onBack, onOpen)
        LegalPage.PRIVACY -> PrivacyScreen(onBack, onOpen)
        LegalPage.ACCEPTABLE_USE -> AcceptableUseScreen(onBack, onOpen)
        LegalPage.CONTACT -> ContactUsScreen(onBack, onOpen)
    }
}

private fun para(text: String) = LegalPara(text)
private fun sec(heading: String?, vararg blocks: LegalBlock) = LegalSection(heading, blocks.toList())

private val TERMS_SECTIONS = listOf(
    sec(null, para("Spent (“the app,” “we,” “us”) is a personal finance tracker: you manually record accounts, transactions, categories, budgets, goals, recurring bills, and loans so you can see where your money goes. By creating an account or using Spent in the Android app, you agree to these terms.")),
    sec(
        "What Spent is (and isn’t)",
        para("Spent does not connect to your bank, card, or brokerage accounts, and it does not move, hold, or have access to your actual money. Every account balance and transaction in the app is something you (or a backup file you restore) entered by hand. Currency conversion figures shown for cross-currency transfers use a third-party exchange-rate feed for reference only and are not guaranteed to match the rate your bank or card issuer actually applies."),
        para("Reminders, budget warnings, spending summaries, and category suggestions are calculated from the data you entered and shown inside the app. They are conveniences, not guarantees: a missing reminder does not make a bill any less due."),
        para("Nothing in Spent is financial, investment, tax, or legal advice — it’s a record-keeping tool. Decisions you make based on what you enter or see in the app are your own responsibility."),
    ),
    sec(
        "The Android app",
        para("Spent is an Android app, installed from our website or from Google Play. These terms apply to the app and to our website. The app keeps a few things on your phone: a sign-in token protected by the Android Keystore, a local copy of your own data so it opens quickly and works without a connection, and a queue of entries you saved while offline, which are sent when you are back online. It also offers an optional App lock, which uses your phone’s fingerprint, face or screen lock, optional alerts on your phone (sent through Google’s Firebase Cloud Messaging), and an optional backup folder. Alerts are a convenience: whether and when one arrives depends on your phone and on Google’s service, so a missing alert does not make a bill any less due. Our [[privacy|Privacy Policy]] explains each of these."),
    ),
    sec(
        "Your account",
        para("You’re responsible for keeping your password confidential and for anything that happens under your account. Give us an email address you actually control — some features (verification, password reset, security notices) depend on it. You can sign in with a password or with Google. One account per person, and you must be at least 18."),
    ),
    sec(
        "Acceptable use",
        para("Using Spent to do anything unlawful, to disrupt the service, or to access data that isn’t yours is not allowed — see our [[acceptable-use|Acceptable Use Policy]] for specifics. We can suspend or terminate an account that violates it."),
    ),
    sec(
        "Your data",
        para("You own the financial data you enter. We don’t claim any rights to it beyond what’s needed to run the app and provide support. You can download a full backup of your data at any time from Settings → Backup & restore, clear all of it from the same page, and delete your account yourself from Settings → Delete account in the Android app — see our [[privacy|Privacy Policy]]."),
    ),
    sec(
        "Statements and exports",
        para("From Settings → Data you can download a PDF statement for a period you choose. It is generated on request from the transactions you entered and carries your name and email, so treat it like any personal financial document. It is a personal record made by you, **not an official bank, tax, or lender-issued statement**, and you must not present it as one. We do not keep a copy of statements we generate."),
    ),
    sec(
        "No warranty, limited liability",
        para("Spent is provided “as is,” without warranty of any kind, and without a guaranteed uptime. To the extent the law allows, we’re not liable for indirect, incidental, or consequential damages arising from your use of the app — including decisions made based on data you entered incorrectly or a service interruption."),
    ),
    sec(
        "Ending your use",
        para("You can stop using Spent at any time. To delete your account, go to Settings → Delete account in the Android app, and type your email to confirm. Your account closes at once and your sign-ins end. We keep your data for 30 days in case you change your mind; sign in within that time to restore it, or choose Delete now to remove it immediately. After 30 days everything is removed permanently and cannot be recovered. Backups and statements you downloaded, and copies in your own Google Drive, stay with you. If you can’t sign in, email [[mail]] and ask us to delete your account."),
        para("We may suspend or end access for serious or repeated breaches of these terms, and we will give notice where that is practical. We may also change or retire features as the app evolves, and will try to give you time to export your data first."),
    ),
    sec(
        "Changes",
        para("We may update these terms as the app changes. Material changes will update the date above; continuing to use Spent after that means you accept the revised terms."),
    ),
    sec(
        "Contact",
        para("Questions about these terms: [[mail]]."),
    ),
)

private val PRIVACY_SECTIONS = listOf(
    sec(null, para("This explains what Spent collects, why, and who else sees it. We don’t sell your data, and we don’t run ads or analytics trackers in the website or the Android app.")),
    sec(
        "What we collect",
        LegalBullets(
            listOf(
                "**Account info** — name, email address, and password (we store a one-way hash, never the password itself). Also the preset picture you choose for your account.",
                "**Date of birth and phone** — Spent is for people aged 18 or over, so we ask your date of birth to confirm that and to send you a birthday wish by email and notification. A phone number is optional. We never share either.",
                "**Google sign-in** — if you use “Continue with Google” instead of a password, we receive your name, email, and whether Google has verified that email. We use them only to sign you in. We never see your Google password.",
                "**Financial data you enter** — accounts, transactions (titles, amounts, dates, notes, tags), categories, budgets, goals, recurring bills, shared-expense groups (including the names you type for the people in them, who may never use Spent), and loans (including who they are with and due dates) that you create, or restore from a backup file. This is manually entered by you; Spent has no bank or card integration and doesn’t fetch this from anywhere else.",
                "**Preferences** — your primary currency, theme (light/dark and color), notification choices, and which in-app notifications you have already seen.",
            ),
        ),
    ),
    sec(
        "The Android app",
        para("The Android app talks to our servers and collects nothing extra about you. It keeps these things on your phone:"),
        LegalBullets(
            listOf(
                "**Sign-in** — a refresh token that keeps you signed in, encrypted with a key held in the Android Keystore. It is removed when you sign out or delete your account.",
                "**A local copy of your data** — the screens you open are saved on your phone so the app opens quickly and works without a connection. It holds only your own data and is cleared when you sign out.",
                "**Unsent entries** — transactions you save while offline wait on your phone and are sent when you are back online.",
                "**App lock (optional)** — uses your phone’s fingerprint, face or screen lock. The check happens on your phone; your fingerprint, face or PIN never reaches us and never leaves your device.",
                "**Backup folder (optional)** — if you choose one, Spent can save backup files into that folder and open them from it. It cannot see anything else on your phone, and you can say no.",
                "**Google Drive backup (optional)** — if you turn it on, Spent asks Google for access to files it creates itself (the “drive.file” permission) and saves daily, weekly or monthly backup copies into a folder called Spent in your own Google Drive. Spent cannot see any other file in your Drive. You can turn it off at any time in Backup & restore, or remove the access in your Google account; copies already in your Drive stay yours.",
                "**Alerts on your phone (optional)** — if you allow notifications, we send reminders to your phone through Google’s Firebase Cloud Messaging, and the app also checks for them every few hours. We store a device token so messages reach your phone; it is removed when you sign out or turn alerts off. Notifications never contain amounts or names. No analytics are collected.",
                "**Report a problem (optional)** — opens an email to our support address with the app and phone details and the last crash, which you can read and change before sending. Nothing is sent automatically.",
                "**What the app does not use** — no analytics or advertising SDKs, and no access to your SMS, contacts, location or camera.",
            ),
        ),
    ),
    sec(
        "How we use it",
        para("Solely to run the app for you: showing your data back to you, sending account emails you’ve triggered (email verification, password reset, email-change confirmation), and calculating things like balances, budget progress, reports, in-app reminders, budget warnings, and category suggestions. Reminders are shown inside the app (and, if you turn them on, as notifications sent to your phone, with no amounts or names in them); we do not send SMS or reminder emails. We don’t use your data for advertising, and we don’t build any profile of you beyond what the app needs to function."),
    ),
    sec(
        "Who else sees it",
        para("A few service providers process data on our behalf, strictly to run the app:"),
        LegalBullets(
            listOf(
                "**Supabase** — hosts our database (in Mumbai, India), where your account and financial data live.",
                "**Vercel** — hosts the app itself.",
                "**Resend** — delivers our transactional emails (verification, password reset).",
                "**Google** — delivers phone notifications (Firebase Cloud Messaging), and signs you in if you choose to sign in with Google.",
                "**Frankfurter (ECB exchange rates)** — when you record a transfer between accounts in different currencies, we look up a reference rate by currency code only; no personal or account data is sent.",
            ),
        ),
        para("We don’t sell or rent your data to anyone, for any reason."),
    ),
    sec(
        "Cookies",
        para("Spent sets one essential cookie to keep you signed in on the website. Your browser’s local storage also keeps small interface preferences, such as your theme and whether you dismissed the Get started checklist or the first-time guide. For speed, your browser also keeps screens you opened in the last few minutes in its memory (cache), so going back to one is instant; saving anything clears them, and closing the app empties that memory. Neither holds your account password. There are no advertising or analytics cookies, and no cross-site tracking. The Android app does not use cookies; it keeps the sign-in token described above."),
    ),
    sec(
        "Security",
        para("Passwords are hashed (never stored in plain text), all traffic is encrypted in transit (HTTPS), and access to the database is restricted to the app itself. No system is perfectly secure, but we don’t take shortcuts on the basics."),
    ),
    sec(
        "Your data, your choices",
        LegalBullets(
            listOf(
                "**Export** — download a full backup of your data anytime from Settings → Backup & restore, or a PDF statement for a period you choose from Settings → Data. Statements are generated on request and we do not store them.",
                "**Correct** — edit your name, email, currency, and entries directly in the app.",
                "**Clear** — wipe all your financial data yourself from Settings → Backup & restore → Clear all data. Your login and settings stay.",
                "**Delete** — go to Settings → Delete account in the Android app, and type your email to confirm. Your account closes at once. After 30 days (or straight away if you choose Delete now) your account and everything in it is permanently removed; within those 30 days you can sign in and restore it. If you can’t sign in, email us at [[mail]] and we will delete it for you by hand.",
            ),
        ),
    ),
    sec(
        "Data retention",
        para("We keep your data for as long as your account is active. When you delete your account, everything linked to it — accounts, transactions, categories, budgets, goals, recurring bills, loans, people, shared-expense groups, and your sign-ins and tokens — is removed from our production database after a 30-day hold (or at once if you choose Delete now), and you are signed out when you ask. During the hold the data is kept untouched and is not used for anything. Backups and statements you downloaded, and copies in your own Google Drive, stay with you. If you ask us by email instead, we do the same by hand; our own database backups age out on their normal schedule afterward."),
    ),
    sec(
        "Children",
        para("Spent isn’t directed at children, and we don’t knowingly collect data from anyone under 18."),
    ),
    sec(
        "Changes",
        para("If this policy changes materially, we’ll update the date above. Continuing to use Spent afterward means you accept the revised policy."),
    ),
    sec(
        "Contact",
        para("Questions, requests, or concerns about your data: [[mail]]."),
    ),
)

private val ACCEPTABLE_USE_SECTIONS = listOf(
    sec(
        null,
        para("Keep it simple: use Spent in the Android app, to track your own finances, and don’t use it to harm the service or anyone else. Specifically, don’t:"),
        LegalBullets(
            listOf(
                "Use Spent for anything unlawful, or to store or process data you don’t have the right to.",
                "Try to gain unauthorized access to another user’s account or data, or probe/scan the service for vulnerabilities without our permission.",
                "Disrupt the service — excessive automated requests, scraping, denial-of-service attempts, or anything that degrades it for other users.",
                "Misrepresent your identity, or create an account impersonating someone else.",
                "Present a Spent statement, export, or screenshot as an official bank, lender, tax, or government document, or edit one to mislead anyone.",
                "Use categories, tags, notes, or names to store content that is illegal, abusive, or harassing.",
                "Attempt to circumvent rate limits, account restrictions, or other safeguards we put in place.",
            ),
            spacing = 8,
        ),
        para("Spent is meant for personal, individual use — one account per person. If you need something outside these bounds (bulk access, integration, research use), contact us first rather than assuming it’s fine."),
        para("Violating this policy may result in a warning, suspension, or termination of your account, depending on severity. See our [[terms|Terms of Service]] for the broader agreement this sits under."),
        para("To report abuse or a security concern: [[mail]]."),
    ),
)

@Composable
fun TermsScreen(onBack: () -> Unit, onOpen: ((LegalPage) -> Unit)? = null) =
    LegalScreen("Terms of Service", TERMS_SECTIONS, onBack, lastUpdated = "December 6, 2026", current = LegalPage.TERMS, onOpen = onOpen)

@Composable
fun PrivacyScreen(onBack: () -> Unit, onOpen: ((LegalPage) -> Unit)? = null) =
    LegalScreen("Privacy Policy", PRIVACY_SECTIONS, onBack, lastUpdated = "December 6, 2026", current = LegalPage.PRIVACY, onOpen = onOpen)

@Composable
fun AcceptableUseScreen(onBack: () -> Unit, onOpen: ((LegalPage) -> Unit)? = null) =
    LegalScreen("Acceptable Use Policy", ACCEPTABLE_USE_SECTIONS, onBack, lastUpdated = "December 6, 2026", current = LegalPage.ACCEPTABLE_USE, onOpen = onOpen)

/** The web contact page: a short note, the support address with Copy and Write an email, and the security line. */
@Composable
fun ContactUsScreen(onBack: () -> Unit, onOpen: ((LegalPage) -> Unit)? = null) {
    val c = Spent.colors
    val context = LocalContext.current
    LegalScreen(
        title = "Contact",
        sections = emptyList(),
        onBack = onBack,
        current = LegalPage.CONTACT,
        onOpen = onOpen,
        intro = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Questions, feedback, a bug you ran into, or a request about your account or data — all of it goes to the same place. We read every email and reply from a real person, not a ticket bot.", color = c.textSecondary, fontSize = 14.5.sp, lineHeight = 21.sp)
                Column(Modifier.fillMaxWidth().card(RoundedCornerShape(28.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column {
                        Text("Email", color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(SUPPORT_EMAIL, color = c.textSecondary, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                    PrimaryButton("Write an email", { legalMail(context) }, icon = "mail")
                    SecondaryButton("Copy", { legalCopy(context) }, Modifier.fillMaxWidth(), icon = "copy", onCard = true)
                }
                Text("Reporting a security issue? Please email us directly rather than filing it publicly — we’ll acknowledge and fix it as quickly as we can.", color = c.textSecondary, fontSize = 14.5.sp, lineHeight = 22.sp)
                Text("To delete your account, use Settings → Delete account in the Android app. If you can’t sign in, email us and ask us to delete it.", color = c.textSecondary, fontSize = 14.5.sp, lineHeight = 22.sp)
            }
        },
    )
}
