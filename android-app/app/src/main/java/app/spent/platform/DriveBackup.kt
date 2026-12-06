package app.spent.platform

import android.app.PendingIntent
import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.spent.SpentApp
import app.spent.core.ApiException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import java.io.IOException
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** Why a Drive step did not work, in words for the screen. [needsAccess] means Google no longer lets Spent use Drive. */
class DriveException(message: String, val needsAccess: Boolean = false) : Exception(message)

/** What asking Google for Drive access led to. */
sealed interface DriveAccess {
    data class Ready(val token: String) : DriveAccess

    /** Google wants to show its consent screen first. */
    data class Consent(val pending: PendingIntent) : DriveAccess
}

/**
 * Backup copies in the person's own Google Drive, in a folder called "Spent" that Spent makes. The only access
 * asked for is `drive.file`: Spent can see and change the files it made itself, nothing else in Drive.
 * Daily, weekly and monthly copies are named by [DriveNames]; the person only picks how often.
 */
object DriveBackup {
    private const val WORK = "spent-drive-backup"
    private const val FOLDER_NAME = "Spent"
    private const val FOLDER_MIME = "application/vnd.google-apps.folder"
    private val JSON = "application/json".toMediaType()
    private val http by lazy { OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build() }

    /** Asks Google for Drive access. Quiet when already allowed; otherwise returns the consent screen to show. */
    suspend fun access(context: Context): DriveAccess = suspendCancellableCoroutine { cont ->
        val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/drive.file"))).build()
        Identity.getAuthorizationClient(context).authorize(request)
            .addOnSuccessListener { r ->
                val token = r.accessToken
                val pending = r.pendingIntent
                when {
                    r.hasResolution() && pending != null -> cont.resume(DriveAccess.Consent(pending))
                    token != null -> cont.resume(DriveAccess.Ready(token))
                    else -> cont.resumeWithException(DriveException("Google did not give access to Drive.", needsAccess = true))
                }
            }
            .addOnFailureListener { cont.resumeWithException(DriveException("Could not reach Google. Check your connection.")) }
    }

    /** The token from Google's consent screen, once the person has answered it. */
    fun tokenFrom(context: Context, data: android.content.Intent?): String? =
        runCatching { Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data).accessToken }.getOrNull()

    /** Runs each night shortly after midnight, so the day that just closed is saved. Off removes the job. */
    fun schedule(context: Context, frequency: String) {
        val work = WorkManager.getInstance(context)
        if (frequency == "off") {
            work.cancelUniqueWork(WORK)
            return
        }
        val now = LocalDateTime.now()
        val next = LocalDateTime.of(now.toLocalDate(), LocalTime.of(0, 15)).let { if (it.isAfter(now)) it else it.plusDays(1) }
        val request = PeriodicWorkRequestBuilder<DriveBackupWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
        work.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    /**
     * Saves the copies due now. [manual] is "Back up now": today's daily file, whatever the frequency.
     * Writes the outcome into the phone's settings and returns null on success or the message for the screen.
     */
    suspend fun run(context: Context, token: String? = null, manual: Boolean = false): String? {
        val container = (context.applicationContext as SpentApp).container
        val prefs = container.prefs
        val user = container.api.takeIf { it.hasSession() } ?: return null
        val frequency = prefs.driveFrequency
        if (frequency == "off" && !manual) return null
        return try {
            val accessToken = token ?: (access(context) as? DriveAccess.Ready)?.token ?: throw DriveException("Allow Spent to use Google Drive again.", needsAccess = true)
            val json = user.query("backup").toString().toByteArray()
            val folder = folder(accessToken, prefs) ?: throw DriveException("Could not make the Spent folder in Google Drive.")
            val today = LocalDate.now()
            val closed = today.minusDays(1)
            val since = LocalDate.ofEpochDay(prefs.driveSinceDay.takeIf { it > 0 } ?: today.toEpochDay())
            val existing = list(accessToken, folder)
            val toWrite = if (manual) listOf(DriveKind.DAILY to DriveNames.daily(today)) else DriveNames.wanted(frequency, closed, since)
            for ((kind, name) in toWrite) {
                val same = existing.filter { it.name == name }
                // A daily copy is the closing copy of its day, so it replaces an earlier one; weekly and monthly are written once.
                if (same.isNotEmpty() && kind != DriveKind.DAILY) continue
                same.forEach { delete(accessToken, it.id) }
                upload(accessToken, folder, name, json)
            }
            list(accessToken, folder).let { DriveNames.surplus(it) }.forEach { runCatching { delete(accessToken, it.id) } }
            prefs.driveLastAt = System.currentTimeMillis()
            prefs.driveLastError = null
            prefs.driveNeedsAccess = false
            null
        } catch (e: DriveException) {
            prefs.driveLastError = e.message
            prefs.driveNeedsAccess = e.needsAccess
            e.message
        } catch (e: ApiException) {
            prefs.driveLastError = e.message
            e.message
        } catch (e: IOException) {
            val message = "No connection. It will try again."
            prefs.driveLastError = message
            message
        }
    }

    /** The saved copies, newest first. */
    suspend fun copies(context: Context, token: String): List<DriveFile> {
        val prefs = (context.applicationContext as SpentApp).container.prefs
        return list(token, folder(token, prefs, create = false) ?: return emptyList()).filter { it.kind != null }.sortedByDescending { it.name }
    }

    suspend fun read(token: String, id: String): String = withContext(Dispatchers.IO) {
        call(Request.Builder().url("https://www.googleapis.com/drive/v3/files/$id?alt=media").header("Authorization", "Bearer $token").build())
    }

    /** Finds Spent's folder in this person's Drive (by the remembered id, then by name) and makes it if needed. */
    private suspend fun folder(token: String, prefs: app.spent.core.Prefs, create: Boolean = true): String? {
        prefs.driveFolderId?.let { id -> if (exists(token, id)) return id }
        val found = query(token, "name='$FOLDER_NAME' and mimeType='$FOLDER_MIME' and trashed=false", "files(id)").firstOrNull()?.get("id")?.jsonPrimitive?.contentOrNull
        val id = found ?: if (create) createFolder(token) else null
        prefs.driveFolderId = id
        return id
    }

    private suspend fun exists(token: String, id: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val body = call(Request.Builder().url("https://www.googleapis.com/drive/v3/files/$id?fields=id,trashed").header("Authorization", "Bearer $token").build())
            Json.parseToJsonElement(body).jsonObject["trashed"]?.jsonPrimitive?.contentOrNull != "true"
        }.getOrDefault(false)
    }

    private suspend fun createFolder(token: String): String = withContext(Dispatchers.IO) {
        val meta = buildJsonObject { put("name", FOLDER_NAME); put("mimeType", FOLDER_MIME) }.toString()
        val body = call(Request.Builder().url("https://www.googleapis.com/drive/v3/files?fields=id").header("Authorization", "Bearer $token").post(meta.toRequestBody(JSON)).build())
        Json.parseToJsonElement(body).jsonObject["id"]!!.jsonPrimitive.content
    }

    private suspend fun list(token: String, folder: String): List<DriveFile> =
        query(token, "'$folder' in parents and trashed=false", "files(id,name,size)").map {
            DriveFile(it["id"]!!.jsonPrimitive.content, it["name"]!!.jsonPrimitive.content, it["size"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L)
        }

    private suspend fun query(token: String, q: String, fields: String): List<JsonObject> = withContext(Dispatchers.IO) {
        val url = okhttp3.HttpUrl.Builder().scheme("https").host("www.googleapis.com").addPathSegments("drive/v3/files")
            .addQueryParameter("q", q).addQueryParameter("fields", fields).addQueryParameter("pageSize", "200").addQueryParameter("spaces", "drive").build()
        val body = call(Request.Builder().url(url).header("Authorization", "Bearer $token").build())
        Json.parseToJsonElement(body).jsonObject["files"]?.jsonArray?.map { it.jsonObject }.orEmpty()
    }

    private suspend fun upload(token: String, folder: String, name: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        val meta = buildJsonObject { put("name", name); putJsonArray("parents") { add(kotlinx.serialization.json.JsonPrimitive(folder)) } }.toString()
        val body = MultipartBody.Builder().setType("multipart/related".toMediaType())
            .addPart(meta.toRequestBody(JSON))
            .addPart(bytes.toRequestBody(JSON))
            .build()
        call(Request.Builder().url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id").header("Authorization", "Bearer $token").post(body).build())
        Unit
    }

    private suspend fun delete(token: String, id: String) = withContext(Dispatchers.IO) {
        call(Request.Builder().url("https://www.googleapis.com/drive/v3/files/$id").header("Authorization", "Bearer $token").delete().build())
        Unit
    }

    /** Sends a request and returns the body, or throws a [DriveException] in plain words. */
    private fun call(request: Request): String {
        http.newCall(request).execute().use { r ->
            val text = r.body?.string().orEmpty()
            if (r.isSuccessful) return text
            val reason = runCatching { Json.parseToJsonElement(text).jsonObject["error"]?.jsonObject?.get("errors")?.jsonArray?.firstOrNull()?.jsonObject?.get("reason")?.jsonPrimitive?.contentOrNull }.getOrNull()
            throw when {
                r.code == 401 || r.code == 403 && reason in setOf("insufficientPermissions", "authError", "forbidden") -> DriveException("Allow Spent to use Google Drive again.", needsAccess = true)
                reason == "storageQuotaExceeded" || reason == "quotaExceeded" -> DriveException("Your Google Drive is full. Free some space and try again.")
                r.code == 403 || r.code == 429 -> DriveException("Google Drive is busy. It will try again.")
                else -> DriveException("Google Drive did not accept the backup (${r.code}).")
            }
        }
    }
}

class DriveBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as SpentApp).container
        val signedUser = (container.session.value as? app.spent.Session.SignedIn)?.user?.id
        // Only the account that turned this on writes to its folder.
        if (signedUser != null && container.prefs.driveUserId != null && container.prefs.driveUserId != signedUser) return Result.success()
        val problem = DriveBackup.run(applicationContext)
        return when {
            problem == null -> Result.success()
            container.prefs.driveNeedsAccess -> Result.success()
            runAttemptCount >= 3 -> Result.success()
            else -> Result.retry()
        }
    }
}
