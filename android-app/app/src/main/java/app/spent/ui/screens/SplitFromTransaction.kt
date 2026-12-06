package app.spent.ui.screens

import app.spent.ui.components.readyToOpen
import app.spent.ui.components.RetryNote
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import app.spent.core.AppJson
import app.spent.data.GroupDetail
import app.spent.ui.components.ChipFlow
import app.spent.ui.components.LucideIcon
import app.spent.ui.components.PrimaryButton
import app.spent.ui.components.SelectChip
import app.spent.ui.components.SheetTitleRow
import app.spent.ui.components.SpentSheet
import app.spent.ui.theme.Spent
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/** What "split with a group" needs for a saved expense (the web's getSplitContextAction). */
private data class SplitContext(val transaction: FromTransaction, val currency: String, val groups: List<GroupDetail>)

private sealed interface SplitLoad {
    object Loading : SplitLoad
    data class Failed(val message: String) : SplitLoad
    data class Ready(val context: SplitContext) : SplitLoad
}

private suspend fun loadSplitContext(container: AppContainer, transactionId: String): SplitLoad = try {
    val raw = container.api.action("getSplitContextAction", JsonPrimitive(transactionId))
    val obj = raw as? JsonObject
    val error = (obj?.get("error") as? JsonPrimitive)?.contentOrNull
    if (obj == null) {
        SplitLoad.Failed("This transaction cannot be shared")
    } else if (error != null) {
        SplitLoad.Failed(error)
    } else {
        val tx = obj["transaction"]!!.jsonObject
        val groups = AppJson.decodeFromJsonElement(ListSerializer(GroupDetail.serializer()), obj["groups"] as? JsonArray ?: JsonArray(emptyList()))
        SplitLoad.Ready(
            SplitContext(
                FromTransaction(
                    id = (tx["id"] as JsonPrimitive).content,
                    title = (tx["title"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                    amount = (tx["amount"] as? JsonPrimitive)?.longOrNull ?: 0L,
                    date = (tx["date"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                ),
                (tx["currency"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                groups,
            ),
        )
    }
} catch (e: CancellationException) {
    throw e
} catch (e: ApiException) {
    SplitLoad.Failed(e.message ?: "Could not load. Check your connection.")
} catch (e: Exception) {
    SplitLoad.Failed("Could not load. Check your connection.")
}

/**
 * "Split with a group" for an expense you already saved (the web's SplitTransactionSheet): pick the group, then how
 * to divide it. The expense keeps its amount and stays paid by you; only your share counts as spending.
 */
@Composable
fun SplitFromTransactionSheet(container: AppContainer, transactionId: String, onClose: () -> Unit, onCreateGroup: () -> Unit, onDone: () -> Unit = {}) {
    val c = Spent.colors
    var load by remember(transactionId) { mutableStateOf<SplitLoad>(SplitLoad.Loading) }
    var groupId by remember(transactionId) { mutableStateOf<String?>(null) }

    var attempt by remember(transactionId) { mutableStateOf(0) }
    LaunchedEffect(transactionId, attempt) {
        val result = loadSplitContext(container, transactionId)
        load = result
        if (result is SplitLoad.Ready) groupId = result.context.groups.firstOrNull()?.id
    }

    if (!readyToOpen(load != SplitLoad.Loading)) return
    SpentSheet(onDismiss = onClose) {
    when (val state = load) {
        is SplitLoad.Ready -> {
            val context = state.context
            val group = context.groups.firstOrNull { it.id == groupId }
            if (group == null) {
                run {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
                        SheetTitleRow("Split with a group", onClose)
                        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(c.accentSubtle), contentAlignment = Alignment.Center) {
                                LucideIcon("users", size = 30.dp, tint = c.accentHover)
                            }
                            Text("You have no group in ${context.currency} yet.", color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            PrimaryButton("Create a group", { onClose(); onCreateGroup() })
                        }
                    }
                }
            } else {
                // One sheet for the whole flow, so switching groups only swaps the form inside it.
                run {
                    key(context.transaction.id, group.id) {
                        ExpenseSheet(
                            container, group, null,
                            accounts = emptyList(),
                            categories = emptyList(),
                            onClose = onClose,
                            onDone = onDone,
                            fromTransaction = context.transaction,
                            sheet = false,
                            headerExtra = {
                                if (context.groups.size > 1) {
                                    ChipFlow { context.groups.forEach { g -> SelectChip(g.name, g.id == groupId, { groupId = g.id }) } }
                                }
                            },
                        )
                    }
                }
            }
        }
        else -> {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
                SheetTitleRow("Split with a group", onClose)
                Text(
                    if (state is SplitLoad.Failed) state.message else "Loading…",
                    color = c.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                )
                if (state is SplitLoad.Failed) RetryNote("Check your connection.", { load = SplitLoad.Loading; attempt++ })
            }
        }
    }
    }
}
