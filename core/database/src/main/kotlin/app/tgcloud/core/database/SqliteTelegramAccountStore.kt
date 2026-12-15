package app.tgcloud.core.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import app.tgcloud.core.model.TelegramAccount
import app.tgcloud.core.model.TelegramAccountId

/** SQLite-backed persistence for non-secret Telegram account metadata. */
public class SqliteTelegramAccountStore(context: Context) :
    TelegramAccountStore,
    AutoCloseable {
    private val helper: SqliteCoreDatabaseOpenHelper = SqliteCoreDatabaseOpenHelper(context.applicationContext)

    override suspend fun get(accountId: TelegramAccountId): TelegramAccount? {
        val cursor = helper.readableDatabase.query(
            TABLE_TELEGRAM_ACCOUNTS,
            telegramAccountColumns,
            "$COLUMN_ACCOUNT_ID = ?",
            arrayOf(accountId.value),
            null,
            null,
            null,
        )
        return cursor.use { if (it.moveToFirst()) it.toTelegramAccount() else null }
    }

    override suspend fun list(enabledOnly: Boolean): List<TelegramAccount> {
        val selection = if (enabledOnly) "$COLUMN_ENABLED = 1" else null
        val cursor = helper.readableDatabase.query(
            TABLE_TELEGRAM_ACCOUNTS,
            telegramAccountColumns,
            selection,
            null,
            null,
            null,
            "$COLUMN_ACCOUNT_ID COLLATE BINARY ASC",
        )
        return cursor.use { rows ->
            buildList {
                while (rows.moveToNext()) add(rows.toTelegramAccount())
            }
        }
    }

    override suspend fun upsert(account: TelegramAccount) {
        val rowId = helper.writableDatabase.insertWithOnConflict(
            TABLE_TELEGRAM_ACCOUNTS,
            null,
            account.toContentValues(),
            SQLiteDatabase.CONFLICT_REPLACE,
        )
        check(rowId != -1L) { "SQLite did not store Telegram account metadata." }
    }

    override suspend fun remove(accountId: TelegramAccountId) {
        helper.writableDatabase.delete(
            TABLE_TELEGRAM_ACCOUNTS,
            "$COLUMN_ACCOUNT_ID = ?",
            arrayOf(accountId.value),
        )
    }

    override fun close(): Unit = helper.close()
}

private fun TelegramAccount.toContentValues(): ContentValues = ContentValues(7).apply {
    put(COLUMN_ACCOUNT_ID, id.value)
    put(COLUMN_LABEL, label)
    put(COLUMN_ENABLED, if (enabled) 1 else 0)
    putInstant(COLUMN_CREATED_AT_SECONDS, COLUMN_CREATED_AT_NANOS, createdAt)
    putInstant(COLUMN_UPDATED_AT_SECONDS, COLUMN_UPDATED_AT_NANOS, updatedAt)
}

private fun Cursor.toTelegramAccount(): TelegramAccount = TelegramAccount(
    id = TelegramAccountId(checkNotNull(getString(getColumnIndexOrThrow(COLUMN_ACCOUNT_ID)))),
    label = checkNotNull(getString(getColumnIndexOrThrow(COLUMN_LABEL))),
    enabled = getInt(getColumnIndexOrThrow(COLUMN_ENABLED)) == 1,
    createdAt = readRequiredInstant(COLUMN_CREATED_AT_SECONDS, COLUMN_CREATED_AT_NANOS),
    updatedAt = readRequiredInstant(COLUMN_UPDATED_AT_SECONDS, COLUMN_UPDATED_AT_NANOS),
)

private const val COLUMN_ACCOUNT_ID: String = "account_id"
private const val COLUMN_LABEL: String = "label"
private const val COLUMN_ENABLED: String = "enabled"
private const val COLUMN_CREATED_AT_SECONDS: String = "created_at_epoch_seconds"
private const val COLUMN_CREATED_AT_NANOS: String = "created_at_nanos"
private const val COLUMN_UPDATED_AT_SECONDS: String = "updated_at_epoch_seconds"
private const val COLUMN_UPDATED_AT_NANOS: String = "updated_at_nanos"

private val telegramAccountColumns: Array<String> = arrayOf(
    COLUMN_ACCOUNT_ID,
    COLUMN_LABEL,
    COLUMN_ENABLED,
    COLUMN_CREATED_AT_SECONDS,
    COLUMN_CREATED_AT_NANOS,
    COLUMN_UPDATED_AT_SECONDS,
    COLUMN_UPDATED_AT_NANOS,
)
