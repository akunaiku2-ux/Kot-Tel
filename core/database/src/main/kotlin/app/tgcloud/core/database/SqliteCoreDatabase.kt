package app.tgcloud.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal const val SQLITE_CORE_DATABASE_NAME: String = "tg-cloud-core.db"
internal const val SQLITE_FILE_CATALOG_ONLY_VERSION: Int = 1
internal const val SQLITE_CORE_DATABASE_VERSION: Int = 2
internal const val TABLE_FILES: String = "drive_files"
internal const val TABLE_TELEGRAM_ACCOUNTS: String = "telegram_accounts"
internal const val TABLE_ACCOUNT_COOLDOWNS: String = "account_cooldowns"

internal class SqliteCoreDatabaseOpenHelper(context: Context) :
    SQLiteOpenHelper(context, SQLITE_CORE_DATABASE_NAME, null, SQLITE_CORE_DATABASE_VERSION) {
    override fun onCreate(database: SQLiteDatabase) {
        createFileTable(database)
        createAccountTables(database)
    }

    override fun onUpgrade(database: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        when {
            oldVersion == 0 && newVersion == SQLITE_CORE_DATABASE_VERSION -> {
                createFileTable(database)
                createAccountTables(database)
            }

            oldVersion == SQLITE_FILE_CATALOG_ONLY_VERSION &&
                newVersion == SQLITE_CORE_DATABASE_VERSION -> createAccountTables(database)

            else -> error("No SQLite migration exists from version $oldVersion to $newVersion.")
        }
    }

    private fun createFileTable(database: SQLiteDatabase) {
        database.execSQL(
            """
                CREATE TABLE IF NOT EXISTS $TABLE_FILES (
                    file_id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                    mime_type TEXT,
                    plaintext_size_bytes INTEGER NOT NULL CHECK (plaintext_size_bytes >= 0),
                    encryption_version TEXT NOT NULL CHECK (length(trim(encryption_version)) > 0),
                    created_at_epoch_seconds INTEGER NOT NULL,
                    created_at_nanos INTEGER NOT NULL CHECK (created_at_nanos BETWEEN 0 AND 999999999),
                    updated_at_epoch_seconds INTEGER NOT NULL,
                    updated_at_nanos INTEGER NOT NULL CHECK (updated_at_nanos BETWEEN 0 AND 999999999),
                    deleted_at_epoch_seconds INTEGER,
                    deleted_at_nanos INTEGER,
                    CHECK (
                        (deleted_at_epoch_seconds IS NULL AND deleted_at_nanos IS NULL) OR
                        (deleted_at_epoch_seconds IS NOT NULL AND deleted_at_nanos IS NOT NULL AND
                            deleted_at_nanos BETWEEN 0 AND 999999999)
                    )
                )
            """.trimIndent(),
        )
    }

    private fun createAccountTables(database: SQLiteDatabase) {
        database.execSQL(
            """
                CREATE TABLE IF NOT EXISTS $TABLE_TELEGRAM_ACCOUNTS (
                    account_id TEXT NOT NULL PRIMARY KEY,
                    label TEXT NOT NULL CHECK (length(trim(label)) > 0),
                    enabled INTEGER NOT NULL CHECK (enabled IN (0, 1)),
                    created_at_epoch_seconds INTEGER NOT NULL,
                    created_at_nanos INTEGER NOT NULL CHECK (created_at_nanos BETWEEN 0 AND 999999999),
                    updated_at_epoch_seconds INTEGER NOT NULL,
                    updated_at_nanos INTEGER NOT NULL CHECK (updated_at_nanos BETWEEN 0 AND 999999999)
                )
            """.trimIndent(),
        )
        database.execSQL(
            """
                CREATE TABLE IF NOT EXISTS $TABLE_ACCOUNT_COOLDOWNS (
                    account_id TEXT NOT NULL PRIMARY KEY,
                    resume_at_epoch_seconds INTEGER NOT NULL,
                    resume_at_nanos INTEGER NOT NULL CHECK (resume_at_nanos BETWEEN 0 AND 999999999),
                    reason TEXT NOT NULL CHECK (
                        reason IN ('FLOOD_WAIT', 'RATE_POLICY', 'TRANSPORT_BACKOFF', 'MANUAL')
                    )
                )
            """.trimIndent(),
        )
    }
}
