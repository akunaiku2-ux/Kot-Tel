package app.tgcloud.core.testing

import app.tgcloud.core.database.AccountCooldownStore
import app.tgcloud.core.database.FileCatalog
import app.tgcloud.core.database.TelegramAccountStore
import app.tgcloud.core.model.AccountCooldown
import app.tgcloud.core.model.DriveFile
import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.TelegramAccount
import app.tgcloud.core.model.TelegramAccountId
import java.time.Instant

/** Deterministic in-memory fake for account metadata persistence. */
public class InMemoryTelegramAccountStore : TelegramAccountStore {
    private val lock: Any = Any()
    private val accounts: MutableMap<TelegramAccountId, TelegramAccount> = linkedMapOf()

    override suspend fun get(accountId: TelegramAccountId): TelegramAccount? = synchronized(lock) {
        accounts[accountId]
    }

    override suspend fun list(enabledOnly: Boolean): List<TelegramAccount> = synchronized(lock) {
        accounts.values
            .filter { !enabledOnly || it.enabled }
            .sortedBy { it.id.value }
    }

    override suspend fun upsert(account: TelegramAccount): Unit {
        synchronized(lock) { accounts[account.id] = account }
    }

    override suspend fun remove(accountId: TelegramAccountId): Unit {
        synchronized(lock) { accounts.remove(accountId) }
    }
}

/** Deterministic in-memory fake for file metadata persistence. */
public class InMemoryFileCatalog : FileCatalog {
    private val lock: Any = Any()
    private val files: MutableMap<FileId, DriveFile> = linkedMapOf()

    override suspend fun get(fileId: FileId): DriveFile? = synchronized(lock) {
        files[fileId]
    }

    override suspend fun list(includeDeleted: Boolean): List<DriveFile> = synchronized(lock) {
        files.values
            .filter { includeDeleted || it.deletedAt == null }
            .sortedBy { it.id.value }
    }

    override suspend fun upsert(file: DriveFile): Unit {
        synchronized(lock) { files[file.id] = file }
    }

    override suspend fun markDeleted(fileId: FileId, deletedAt: Instant): Boolean = synchronized(lock) {
        val existing = files[fileId] ?: return@synchronized false
        files[fileId] = existing.copy(deletedAt = deletedAt, updatedAt = deletedAt)
        true
    }
}

/** Deterministic in-memory fake for absolute account cooldown records. */
public class InMemoryAccountCooldownStore : AccountCooldownStore {
    private val lock: Any = Any()
    private val cooldowns: MutableMap<TelegramAccountId, AccountCooldown> = linkedMapOf()

    override suspend fun get(accountId: TelegramAccountId): AccountCooldown? = synchronized(lock) {
        cooldowns[accountId]
    }

    override suspend fun list(): List<AccountCooldown> = synchronized(lock) {
        cooldowns.values.sortedBy { it.accountId.value }
    }

    override suspend fun put(cooldown: AccountCooldown): Unit {
        synchronized(lock) { cooldowns[cooldown.accountId] = cooldown }
    }

    override suspend fun clear(accountId: TelegramAccountId): Unit {
        synchronized(lock) { cooldowns.remove(accountId) }
    }
}
