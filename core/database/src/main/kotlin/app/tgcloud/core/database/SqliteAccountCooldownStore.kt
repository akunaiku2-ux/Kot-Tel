package app.tgcloud.core.database

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import app.tgcloud.core.model.AccountCooldown
import app.tgcloud.core.model.AccountCooldownReason
import app.tgcloud.core.model.TelegramAccountId

/** SQLite-backed persistence for absolute, wall-clock account cooldown deadlines. */
public class SqliteAccountCooldownStore(context: Context) :
    AccountCooldownStore,
    AutoCloseable {
    private val helper: SqliteCoreDatabaseOpenHelper = SqliteCoreDatabaseOpenHelper(context.applicationContext)

    override suspend fun get(accountId: TelegramAccountId): AccountCooldown? {
        val cursor = helper.readableDatabase.query(
            TABLE_ACCOUNT_COOLDOWNS,
            accountCooldownColumns,
            "$COLUMN_ACCOUNT_ID = ?",
            arrayOf(accountId.value),
            null,
            null,
            null,
        )
        return cursor.use { if (it.moveToFirst()) it.toAccountCooldown() else null }
    }

    override suspend fun list(): List<AccountCooldown> {
        val cursor = helper.readableDatabase.query(
            TABLE_ACCOUNT_COOLDOWNS,
            accountCooldownColumns,
            null,
            null,
            null,
            null,
            "$COLUMN_ACCOUNT_ID COLLATE BINARY ASC",
        )
        return cursor.use { rows ->
            buildList {
                while (rows.moveToNext()) add(rows.toAccountCooldown())
            }
        }
    }

    override suspend fun put(cooldown: AccountCooldown) {
        val rowId = helper.writableDatabase.insertWithOnConflict(
            TABLE_ACCOUNT_COOLDOWNS,
            null,
            cooldown.toContentValues(),
            SQLiteDatabase.CONFLICT_REPLACE,
        )
        check(rowId != -1L) { "SQLite did not store account cooldown metadata." }
    }

    override suspend fun clear(accountId: TelegramAccountId) {
        helper.writableDatabase.delete(
            TABLE_ACCOUNT_COOLDOWNS,
            "$COLUMN_ACCOUNT_ID = ?",
            arrayOf(accountId.value),
        )
    }

    override fun close(): Unit = helper.close()
}

private fun AccountCooldown.toContentValues(): ContentValues = ContentValues(4).apply {
    put(COLUMN_ACCOUNT_ID, accountId.value)
    putInstant(COLUMN_RESUME_AT_SECONDS, COLUMN_RESUME_AT_NANOS, resumeAt)
    put(COLUMN_REASON, reason.name)
}

private fun Cursor.toAccountCooldown(): AccountCooldown = AccountCooldown(
    accountId = TelegramAccountId(checkNotNull(getString(getColumnIndexOrThrow(COLUMN_ACCOUNT_ID)))),
    resumeAt = readRequiredInstant(COLUMN_RESUME_AT_SECONDS, COLUMN_RESUME_AT_NANOS),
    reason = AccountCooldownReason.valueOf(checkNotNull(getString(getColumnIndexOrThrow(COLUMN_REASON)))),
)

private const val COLUMN_ACCOUNT_ID: String = "account_id"
private const val COLUMN_RESUME_AT_SECONDS: String = "resume_at_epoch_seconds"
private const val COLUMN_RESUME_AT_NANOS: String = "resume_at_nanos"
private const val COLUMN_REASON: String = "reason"

private val accountCooldownColumns: Array<String> = arrayOf(
    COLUMN_ACCOUNT_ID,
    COLUMN_RESUME_AT_SECONDS,
    COLUMN_RESUME_AT_NANOS,
    COLUMN_REASON,
)
