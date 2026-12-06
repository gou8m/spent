package app.spent.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.spent.AppContainer
import app.spent.core.ApiException
import app.spent.data.formatMoney
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SecondaryButton
import app.spent.ui.components.SpentSwitch
import app.spent.ui.components.card
import app.spent.ui.theme.Spent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull

private class ImportLine(val line: Int, val title: String, val amount: Long?, val currency: String, val date: String, val errors: List<String>, val duplicate: Boolean)

/** Largest file read into memory: a statement of a few thousand rows is well under this. */
private const val MAX_BYTES = 2_000_000

/** Bring in transactions from a CSV file in the same format as the website's export, after a preview. */
@Composable
fun ImportScreen(container: AppContainer, onBack: () -> Unit) {
    val c = Spent.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fileName by remember { mutableStateOf<String?>(null) }
    var csv by remember { mutableStateOf<String?>(null) }
    var lines by remember { mutableStateOf<List<ImportLine>>(emptyList()) }
    var withDuplicates by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        message = null
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val out = java.io.ByteArrayOutputStream()
                        val chunk = ByteArray(16 * 1024)
                        while (out.size() <= MAX_BYTES) {
                            val n = input.read(chunk)
                            if (n < 0) break
                            out.write(chunk, 0, n)
                        }
                        if (out.size() > MAX_BYTES) null else String(out.toByteArray(), Charsets.UTF_8)
                    }
                }.getOrNull()
            }
            if (text.isNullOrBlank()) {
                message = "That file is empty, too large or could not be read."
                busy = false
                return@launch
            }
            fileName = uri.lastPathSegment?.substringAfterLast('/')
            csv = text
            lines = emptyList()
            try {
                val answer = container.api.action("previewImportAction", JsonPrimitive(text)) as? JsonObject
                val error = (answer?.get("error") as? JsonPrimitive)?.contentOrNull
                if (error != null) message = error else lines = parse(answer)
            } catch (e: ApiException) {
                message = if (e.httpCode == 404) "Importing is not available yet. Please try again after the next update." else e.message
            }
            busy = false
        }
    }

    val ready = lines.count { it.errors.isEmpty() && !it.duplicate }
    val duplicates = lines.count { it.errors.isEmpty() && it.duplicate }
    val errors = lines.count { it.errors.isNotEmpty() }
    val importable = lines.count { it.errors.isEmpty() && (withDuplicates || !it.duplicate) }

    Column(Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState()).padding(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StackHeader("Import transactions", onBack)
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                "Choose a CSV file with the columns Date, Type, Account, Title, Amount and Currency (and optionally Category, Note, Status, TransferToAccount, TransferToAmount): the same format as the website's export. Accounts must already exist and match by name. Rows that can't be read are shown, not imported.",
                color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp,
            )
            SecondaryButton(if (busy && csv == null) "Reading…" else fileName ?: "Choose CSV file", { if (!busy) pick.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/vnd.ms-excel")) }, Modifier.fillMaxWidth(), icon = "file-up")
            if (busy && csv != null) Text("Checking the file…", color = c.textSecondary, fontSize = 14.sp)
            if (lines.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountPill("$ready ready", c.incomeSubtle, c.income)
                    if (duplicates > 0) CountPill("$duplicates maybe duplicate", c.warningSubtle, c.warning)
                    if (errors > 0) CountPill("$errors with errors", c.expenseSubtle, c.expense)
                }
                if (duplicates > 0) {
                    Row(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Import possible duplicates too", color = c.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        SpentSwitch(withDuplicates, { withDuplicates = it })
                    }
                }
                Column(Modifier.fillMaxWidth().card(RoundedCornerShape(22.dp)).padding(vertical = 6.dp)) {
                    lines.take(200).forEach { l ->
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                "Line ${l.line}: ${l.title.ifBlank { "(no title)" }}" + (if (l.amount != null && l.currency.isNotBlank()) " · ${formatMoney(l.amount, l.currency)}" else "") + (if (l.date.isNotBlank()) " · ${l.date.take(10)}" else ""),
                                color = c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            if (l.errors.isNotEmpty()) Text(l.errors.joinToString("; "), color = c.expense, fontSize = 12.sp, lineHeight = 16.sp)
                            else if (l.duplicate) Text("Looks like a duplicate of an existing transaction", color = c.warning, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                    }
                    if (lines.size > 200) Text("…and ${lines.size - 200} more rows not shown", color = c.textSecondary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                }
                PrimaryButton(
                    if (busy) "Importing…" else "Import $importable transaction${if (importable == 1) "" else "s"}",
                    {
                        val text = csv ?: return@PrimaryButton
                        busy = true
                        message = null
                        scope.launch {
                            try {
                                val answer = container.repo.actRaw("commitImportAction", text, withDuplicates) as? JsonObject
                                val error = (answer?.get("error") as? JsonPrimitive)?.contentOrNull
                                if (error != null) message = error else {
                                    val n = (answer?.get("imported") as? JsonPrimitive)?.longOrNull ?: 0
                                    val skipped = (answer?.get("skipped") as? JsonPrimitive)?.longOrNull ?: 0
                                    message = "Imported $n transaction${if (n == 1L) "" else "s"}" + if (skipped > 0) " ($skipped skipped)." else "."
                                    csv = null; lines = emptyList(); fileName = null; withDuplicates = false
                                }
                            } catch (e: ApiException) {
                                message = e.message
                            }
                            busy = false
                        }
                    },
                    Modifier.fillMaxWidth(),
                    enabled = importable > 0 && !busy,
                    loading = busy,
                )
            }
            if (message != null) Text(message!!, color = c.textSecondary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CountPill(text: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
    Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.background(bg, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp))
}

private fun parse(answer: JsonObject?): List<ImportLine> =
    (answer?.get("rows") as? JsonArray).orEmpty().mapNotNull { el ->
        val o = el as? JsonObject ?: return@mapNotNull null
        fun s(k: String) = (o[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
        ImportLine(
            line = (o["line"] as? JsonPrimitive)?.longOrNull?.toInt() ?: 0,
            title = s("title"),
            amount = (o["amountMinor"] as? JsonPrimitive)?.longOrNull,
            currency = s("currency"),
            date = s("date"),
            errors = (o["errors"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull },
            duplicate = (o["isDuplicate"] as? JsonPrimitive)?.booleanOrNull == true,
        )
    }
