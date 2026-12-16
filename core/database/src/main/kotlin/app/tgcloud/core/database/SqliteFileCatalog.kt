package app.tgcloud.core.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import app.tgcloud.core.model.DriveFile
import app.tgcloud.core.model.FileId
import java.time.Instant

/**
 * A4 SQLite-backed [FileCatalog] for file metadata and deletion tombstones.
 *
 * Calls use synchronous SQLite APIs and must be invoked from a background dispatcher. This adapter stores no
 * Telegram credentials, session material, encryption keys, file contents, or remote Telegram file references.
 */
public class SqliteFileCatalog(context: Context) :
    FileCatalog,
    AutoCloseable {
    private val helper: SqliteCoreDatabaseOpenHelper = SqliteCoreDatabaseOpenHelper(context.applicationContext)

    override suspend fun get(fileId: FileId): DriveFile? {
        val cursor = helper.readableDatabase.query(
            TABLE_FILES,
            fileColumns,
            "$COLUMN_FILE_ID = ?",
            arrayOf(fileId.value),
            null,
            null,
            null,
        )
        return cursor.use { if (it.moveToFirst()) it.toDriveFile() else null }
    }

    override suspend fun list(includeDeleted: Boolean): List<DriveFile> {
        val selection = if (includeDeleted) null else "$COLUMN_DELETED_AT_SECONDS IS NULL"
        val cursor = helper.readableDatabase.query(
            TABLE_FILES,
            fileColumns,
            selection,
            null,
            null,
            null,
            "$COLUMN_FILE_ID COLLATE BINARY ASC",
        )
        return cursor.use { rows ->
            buildList {
                while (rows.moveToNext()) add(rows.toDriveFile())
            }
        }
    }

    override suspend fun upsert(file: DriveFile) {
        val rowId = helper.writableDatabase.insertWithOnConflict(
            TABLE_FILES,
            null,
            file.toContentValues(),
            SQLiteDatabase.CONFLICT_REPLACE,
        )
        check(rowId != -1L) { "SQLite did not store file metadata." }
    }

    override suspend fun markDeleted(fileId: FileId, deletedAt: Instant): Boolean {
        val values = ContentValues(2).apply {
            put(COLUMN_DELETED_AT_SECONDS, deletedAt.epochSecond)
            put(COLUMN_DELETED_AT_NANOS, deletedAt.nano)
        }
        return helper.writableDatabase.update(
            TABLE_FILES,
            values,
            "$COLUMN_FILE_ID = ?",
            arrayOf(fileId.value),
        ) > 0
    }

    override fun close(): Unit = helper.close()

    internal companion object {
        internal const val DATABASE_NAME: String = SQLITE_CORE_DATABASE_NAME
        internal const val DATABASE_VERSION: Int = SQLITE_CORE_DATABASE_VERSION
    }
}

private fun DriveFile.toContentValues(): ContentValues = ContentValues(11).apply {
    put(COLUMN_FILE_ID, id.value)
    put(COLUMN_NAME, name)
    if (mimeType == null) putNull(COLUMN_MIME_TYPE) else put(COLUMN_MIME_TYPE, mimeType)
    put(COLUMN_PLAINTEXT_SIZE_BYTES, plaintextSizeBytes)
    put(COLUMN_ENCRYPTION_VERSION, encryptionVersion)
    putInstant(COLUMN_CREATED_AT_SECONDS, COLUMN_CREATED_AT_NANOS, createdAt)
    putInstant(COLUMN_UPDATED_AT_SECONDS, COLUMN_UPDATED_AT_NANOS, updatedAt)
    val deletionTime = deletedAt
    if (deletionTime == null) {
        putNull(COLUMN_DELETED_AT_SECONDS)
        putNull(COLUMN_DELETED_AT_NANOS)
    } else {
        putInstant(COLUMN_DELETED_AT_SECONDS, COLUMN_DELETED_AT_NANOS, deletionTime)
    }
}

private fun Cursor.toDriveFile(): DriveFile = DriveFile(
    id = FileId(checkNotNull(getString(getColumnIndexOrThrow(COLUMN_FILE_ID)))),
    name = checkNotNull(getString(getColumnIndexOrThrow(COLUMN_NAME))),
    mimeType = if (isNull(getColumnIndexOrThrow(COLUMN_MIME_TYPE))) {
        null
    } else {
        getString(getColumnIndexOrThrow(COLUMN_MIME_TYPE))
    },
    plaintextSizeBytes = getLong(getColumnIndexOrThrow(COLUMN_PLAINTEXT_SIZE_BYTES)),
    encryptionVersion = checkNotNull(getString(getColumnIndexOrThrow(COLUMN_ENCRYPTION_VERSION))),
    createdAt = readRequiredInstant(COLUMN_CREATED_AT_SECONDS, COLUMN_CREATED_AT_NANOS),
    updatedAt = readRequiredInstant(COLUMN_UPDATED_AT_SECONDS, COLUMN_UPDATED_AT_NANOS),
    deletedAt = readNullableInstant(COLUMN_DELETED_AT_SECONDS, COLUMN_DELETED_AT_NANOS),
)

private const val COLUMN_FILE_ID: String = "file_id"
private const val COLUMN_NAME: String = "name"
private const val COLUMN_MIME_TYPE: String = "mime_type"
private const val COLUMN_PLAINTEXT_SIZE_BYTES: String = "plaintext_size_bytes"
private const val COLUMN_ENCRYPTION_VERSION: String = "encryption_version"
private const val COLUMN_CREATED_AT_SECONDS: String = "created_at_epoch_seconds"
private const val COLUMN_CREATED_AT_NANOS: String = "created_at_nanos"
private const val COLUMN_UPDATED_AT_SECONDS: String = "updated_at_epoch_seconds"
private const val COLUMN_UPDATED_AT_NANOS: String = "updated_at_nanos"
private const val COLUMN_DELETED_AT_SECONDS: String = "deleted_at_epoch_seconds"
private const val COLUMN_DELETED_AT_NANOS: String = "deleted_at_nanos"

private val fileColumns: Array<String> = arrayOf(
    COLUMN_FILE_ID,
    COLUMN_NAME,
    COLUMN_MIME_TYPE,
    COLUMN_PLAINTEXT_SIZE_BYTES,
    COLUMN_ENCRYPTION_VERSION,
    COLUMN_CREATED_AT_SECONDS,
    COLUMN_CREATED_AT_NANOS,
    COLUMN_UPDATED_AT_SECONDS,
    COLUMN_UPDATED_AT_NANOS,
    COLUMN_DELETED_AT_SECONDS,
    COLUMN_DELETED_AT_NANOS,
)
