package app.spent.core

import android.content.Context
import java.io.File
import java.security.MessageDigest

/**
 * A tiny file cache for server responses. Screens show what is saved here instantly on open and then
 * quietly update it from the server, so the app never starts on a spinner. It is cleared on sign-out.
 */
class DiskCache(context: Context) {
    private val dir = File(context.filesDir, "cache").apply { mkdirs() }

    private fun file(key: String) = File(dir, MessageDigest.getInstance("SHA-1").digest(key.toByteArray()).joinToString("") { "%02x".format(it) } + ".json")

    fun read(key: String): String? = runCatching { file(key).takeIf { it.exists() }?.readText() }.getOrNull()

    fun write(key: String, text: String) {
        runCatching {
            val target = file(key)
            val tmp = File(dir, target.name + ".tmp")
            tmp.writeText(text)
            tmp.renameTo(target)
        }
    }

    fun clear() {
        dir.listFiles()?.forEach { it.delete() }
    }
}
