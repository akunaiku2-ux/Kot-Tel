package app.tgcloud.core.backup.worker

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import app.tgcloud.core.backup.algorithm.BackupPlanner
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.security.MessageDigest
import java.util.ArrayDeque

internal data class ScannedBackupFile(
    val relativePath: String,
    val uri: String,
    val mimeType: String,
    val sizeBytes: Long,
    val modifiedAtMillis: Long,
    val sha256: String,
)

internal data class BackupTreeScanResult(
    val files: List<ScannedBackupFile>,
    val presentPaths: List<String>,
)

/** SAF-backed recursive scanner. Hashes in bounded chunks and guards against provider cycles. */
internal class BackupTreeScanner(
    private val context: Context,
) {
    suspend fun scan(
        treeUriValue: String,
        includeGlobs: List<String>,
        excludeGlobs: List<String>,
    ): BackupTreeScanResult {
        val treeUri = Uri.parse(treeUriValue)
        require(DocumentsContract.isTreeUri(treeUri)) { "Backup source must be a SAF tree URI" }
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val queue = ArrayDeque<Pair<String, String>>()
        val visited = BackupTreeVisitGuard()
        val result = ArrayList<ScannedBackupFile>()
        val presentPaths = ArrayList<String>()
        queue.add(rootId to "")
        while (queue.isNotEmpty()) {
            val (parentId, parentPath) = queue.removeFirst()
            visited.requireNewDirectory(parentId)
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
            val cursor =
                context.contentResolver.query(children, PROJECTION, null, null, null)
                    ?: error("Cannot query SAF directory")
            cursor.use {
                while (it.moveToNext()) {
                    currentCoroutineContext().ensureActive()
                    val id =
                        it.string(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                            ?: error("SAF document has no identifier")
                    val name =
                        it.string(DocumentsContract.Document.COLUMN_DISPLAY_NAME)?.takeIf(String::isNotBlank)
                            ?: error("SAF document has no display name")
                    val mime = it.string(DocumentsContract.Document.COLUMN_MIME_TYPE) ?: "application/octet-stream"
                    val path = if (parentPath.isEmpty()) name else "$parentPath/$name"
                    visited.requireNewRelativePath(path)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        queue.add(id to path)
                    } else {
                        presentPaths += path
                        val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                        val size = it.long(DocumentsContract.Document.COLUMN_SIZE).coerceAtLeast(0L)
                        val modified = it.long(DocumentsContract.Document.COLUMN_LAST_MODIFIED).coerceAtLeast(0L)
                        if (BackupPlanner.isIncluded(path, includeGlobs, excludeGlobs)) {
                            val digest = hash(uri)
                            result += ScannedBackupFile(path, uri.toString(), mime, size, modified, digest)
                        }
                    }
                }
            }
        }
        return BackupTreeScanResult(result, presentPaths)
    }

    private suspend fun hash(uri: Uri): String {
        val digest = MessageDigest.getInstance("SHA-256")
        context.contentResolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(HASH_BUFFER)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        } ?: error("Cannot read SAF document")
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    private fun Cursor.string(column: String): String? {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getString(index) else null
    }

    private fun Cursor.long(column: String): Long {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getLong(index) else 0L
    }

    private companion object {
        const val HASH_BUFFER = 256 * 1024
        val PROJECTION =
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            )
    }
}
