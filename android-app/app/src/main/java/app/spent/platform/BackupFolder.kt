package app.spent.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContracts
import app.spent.core.Prefs

/**
 * The one folder the person allowed for backup files. Android has no general "files" permission for this; the
 * system folder chooser asks "Allow Spent to access files in this folder?", and nothing else becomes visible.
 * No manifest permission is needed. Without a folder, backup and restore still work through the file chooser.
 */
object BackupFolder {
    private const val ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    /** The allowed folder, or null if none was chosen or the phone has since taken the access away. */
    fun current(context: Context, prefs: Prefs): Uri? {
        val saved = prefs.backupFolder?.let(Uri::parse) ?: return null
        val held = context.contentResolver.persistedUriPermissions.any { it.uri == saved && it.isWritePermission }
        return saved.takeIf { held }
    }

    fun keep(context: Context, prefs: Prefs, folder: Uri) {
        runCatching { context.contentResolver.takePersistableUriPermission(folder, ACCESS) }
            .onSuccess { prefs.backupFolder = folder.toString() }
    }

    /** Writes a new file into the folder. False if it could not (the folder was deleted, say). */
    fun save(context: Context, folder: Uri, name: String, mime: String, bytes: ByteArray): Boolean = runCatching {
        val parent = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val file = DocumentsContract.createDocument(context.contentResolver, parent, mime, name) ?: return@runCatching false
        context.contentResolver.openOutputStream(file)?.use { it.write(bytes) } != null
    }.getOrDefault(false)

    /** The usual "open a file" chooser, starting inside the allowed folder when there is one. */
    class OpenFrom(private val folder: () -> Uri?) : ActivityResultContracts.OpenDocument() {
        override fun createIntent(context: Context, input: Array<String>): Intent {
            val intent = super.createIntent(context, input)
            folder()?.let { tree ->
                intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree)))
            }
            return intent
        }
    }
}
