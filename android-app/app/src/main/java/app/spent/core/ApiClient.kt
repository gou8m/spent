package app.spent.core

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.os.Build
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

/** Anything that goes wrong talking to the server. `isNetwork` means "could not reach it" (offline, timeout). */
class ApiException(
    message: String,
    val httpCode: Int = 0,
    val isNetwork: Boolean = false,
    val errorCode: String? = null,
    /** Only for "deletion-pending": the short pass and the date the account will be removed. */
    val holdToken: String? = null,
    val dueAt: String? = null,
) : Exception(message)

/**
 * The app's only way to reach the server. It talks to the same backend and database as the website:
 * reads go through `query(name)`, writes through `action(name, args)`, which run the website's own
 * server actions. Access tokens are short-lived; a 401 transparently trades the stored refresh token
 * for a new one and retries once, so the person stays signed in for months.
 */
open class ApiClient(private val baseUrl: String, private val tokens: TokenStore?) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var accessToken: String? = null
    private val refreshLock = Mutex()

    /** Emits when the server says the session is over (refresh token revoked or expired). */
    open val signedOut = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    open fun hasSession(): Boolean = tokens?.refreshToken() != null

    open suspend fun login(email: String, password: String): JsonObject {
        val body = buildJsonObject {
            put("email", email)
            put("password", password)
            put("deviceName", "${Build.MANUFACTURER} ${Build.MODEL}")
        }
        val json = postJson("/api/v1/auth/login", body.toString(), authorized = false)
        accessToken = json["accessToken"]!!.jsonPrimitive.content
        tokens!!.saveRefreshToken(json["refreshToken"]!!.jsonPrimitive.content)
        return json["user"]!!.jsonObject
    }

    /** Sign in with the ID token Google gave the phone; the server checks it and answers like a normal sign-in. */
    open suspend fun loginWithGoogle(idToken: String): JsonObject {
        val body = buildJsonObject {
            put("idToken", idToken)
            put("deviceName", "${Build.MANUFACTURER} ${Build.MODEL}")
        }
        val json = postJson("/api/v1/auth/google", body.toString(), authorized = false)
        accessToken = json["accessToken"]!!.jsonPrimitive.content
        tokens!!.saveRefreshToken(json["refreshToken"]!!.jsonPrimitive.content)
        return json["user"]!!.jsonObject
    }

    /** Sign-up, "forgot password" and "resend verification": the same server steps the website uses. */
    open suspend fun accountStep(op: String, fields: Map<String, String>): JsonObject {
        val body = buildJsonObject {
            put("op", op)
            fields.forEach { (k, v) -> put(k, v) }
        }
        return postJson("/api/v1/auth/register", body.toString(), authorized = false)
    }

    /** Signs out on this phone at once (no network): forgets the tokens and returns the refresh token to revoke. */
    open fun clearLocalSession(): String? {
        val refresh = tokens?.refreshToken()
        accessToken = null
        tokens?.clear()
        return refresh
    }

    /** Tells the server to end that session. Failing is fine: it expires on its own. */
    open suspend fun revoke(refresh: String?, pushToken: String? = null) {
        if (refresh == null) return
        try {
            val body = buildJsonObject {
                put("refreshToken", refresh)
                if (pushToken != null) put("pushToken", pushToken)
            }
            postJson("/api/v1/auth/logout", body.toString(), authorized = false)
        } catch (_: ApiException) {
        }
    }

    open suspend fun logout() {
        revoke(clearLocalSession())
    }

    open suspend fun query(name: String, args: JsonObject = JsonObject(emptyMap())): JsonElement =
        parse(authed("/api/v1/query/$name", args.toString()))

    open suspend fun action(name: String, vararg args: JsonElement): JsonElement =
        parse(authed("/api/v1/action/$name", buildJsonObject { put("args", JsonArray(args.toList())) }.toString()))

    /** A write that may be retried later: the server remembers the key, so doing it twice has the effect of once. */
    open suspend fun actionKeyed(name: String, key: String, vararg args: JsonElement): JsonElement =
        parse(authed("/api/v1/action/$name", buildJsonObject { put("args", JsonArray(args.toList())) }.toString(), key))

    /** A file such as the PDF statement. */
    open suspend fun download(pathWithQuery: String): ByteArray {
        ensureAccess()
        var response = http.newCall(authedRequest(pathWithQuery, null)).await()
        if (response.code == 401) {
            response.close()
            refreshAccess()
            response = http.newCall(authedRequest(pathWithQuery, null)).await()
        }
        response.use {
            if (!it.isSuccessful) throw ApiException(errorMessage(it.body?.string()), it.code)
            return withContext(Dispatchers.IO) { it.body!!.bytes() }
        }
    }

    // ---- internals

    private suspend fun parse(text: String): JsonElement = withContext(Dispatchers.Default) { AppJson.parseToJsonElement(text) }

    private fun authedRequest(path: String, jsonBody: String?, idempotencyKey: String? = null): Request {
        val builder = Request.Builder().url(baseUrl + path).header("Authorization", "Bearer ${accessToken.orEmpty()}")
        if (idempotencyKey != null) builder.header("Idempotency-Key", idempotencyKey)
        return if (jsonBody != null) builder.post(jsonBody.toRequestBody(JSON)).build() else builder.get().build()
    }

    private suspend fun ensureAccess() {
        if (accessToken == null) refreshAccess()
    }

    private suspend fun refreshAccess() {
        refreshLock.withLock {
            val refresh = tokens!!.refreshToken() ?: run {
                signedOut.tryEmit(Unit)
                throw ApiException("Please sign in again.", 401)
            }
            try {
                val json = postJson("/api/v1/auth/refresh", buildJsonObject { put("refreshToken", refresh) }.toString(), authorized = false)
                accessToken = json["accessToken"]!!.jsonPrimitive.content
            } catch (e: ApiException) {
                if (e.httpCode == 401) {
                    tokens!!.clear()
                    accessToken = null
                    signedOut.tryEmit(Unit)
                }
                throw e
            }
        }
    }

    private suspend fun authed(path: String, jsonBody: String, idempotencyKey: String? = null): String {
        ensureAccess()
        var response = http.newCall(authedRequest(path, jsonBody, idempotencyKey)).await()
        if (response.code == 401) {
            response.close()
            refreshAccess()
            response = http.newCall(authedRequest(path, jsonBody, idempotencyKey)).await()
        }
        response.use {
            val text = withContext(Dispatchers.IO) { it.body?.string().orEmpty() }
            if (!it.isSuccessful) throw ApiException(errorMessage(text), it.code)
            return text
        }
    }

    private suspend fun postJson(path: String, jsonBody: String, authorized: Boolean): JsonObject {
        val request = Request.Builder().url(baseUrl + path).post(jsonBody.toRequestBody(JSON)).build()
        http.newCall(request).await().use {
            val text = withContext(Dispatchers.IO) { it.body?.string().orEmpty() }
            val parsed = runCatching { AppJson.parseToJsonElement(text).jsonObject }.getOrNull()
            if (!it.isSuccessful) {
                throw ApiException(
                    errorMessage(text), it.code, errorCode = parsed?.get("code")?.jsonPrimitive?.contentOrNull,
                    holdToken = parsed?.get("holdToken")?.jsonPrimitive?.contentOrNull, dueAt = parsed?.get("dueAt")?.jsonPrimitive?.contentOrNull,
                )
            }
            return parsed ?: JsonObject(emptyMap())
        }
    }

    private fun errorMessage(body: String?): String {
        val message = runCatching { AppJson.parseToJsonElement(body.orEmpty()).jsonObject["error"]?.jsonPrimitive?.contentOrNull }.getOrNull()
        return message ?: "Something went wrong. Please try again."
    }

    private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { cancel() }
        enqueue(
            object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (!cont.isCancelled) cont.resumeWithException(ApiException("No connection. Check your internet and try again.", isNetwork = true))
                }

                override fun onResponse(call: Call, response: Response) {
                    cont.resume(response)
                }
            },
        )
    }

    private companion object {
        val JSON = "application/json; charset=utf-8".toMediaType()
    }
}

/** Convenience for building action arguments from plain values. */
fun jsonOf(value: Any?): JsonElement = when (value) {
    null -> kotlinx.serialization.json.JsonNull
    is JsonElement -> value
    is String -> JsonPrimitive(value)
    is Boolean -> JsonPrimitive(value)
    is Number -> JsonPrimitive(value)
    is Map<*, *> -> JsonObject(value.entries.associate { (k, v) -> k.toString() to jsonOf(v) })
    is List<*> -> JsonArray(value.map { jsonOf(it) })
    else -> JsonPrimitive(value.toString())
}
