package app.tgcloud.core.database

import app.tgcloud.core.model.AccountCooldown
import app.tgcloud.core.model.DriveFile
import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.LedgerMutationResult
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.PartKey
import app.tgcloud.core.model.TelegramAccount
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.model.TelegramMessageRef
import app.tgcloud.core.model.UploadPartClaim
import app.tgcloud.core.model.UploadPartClaimResult
import app.tgcloud.core.model.UploadPartRecord
import java.time.Instant

/** Persistence boundary for non-secret Telegram account metadata. */
public interface TelegramAccountStore {
    public suspend fun get(accountId: TelegramAccountId): TelegramAccount?

    public suspend fun list(enabledOnly: Boolean = false): List<TelegramAccount>

    public suspend fun upsert(account: TelegramAccount): Unit

    public suspend fun remove(accountId: TelegramAccountId): Unit
}

/** Local catalog boundary for file metadata and deletion tombstones. */
public interface FileCatalog {
    public suspend fun get(fileId: FileId): DriveFile?

    public suspend fun list(includeDeleted: Boolean = false): List<DriveFile>

    public suspend fun upsert(file: DriveFile): Unit

    /** Marks metadata deleted; implementations retain a tombstone until index/sync policy permits compaction. */
    public suspend fun markDeleted(fileId: FileId, deletedAt: Instant): Boolean
}

/** Stores absolute, wall-clock account cooldown deadlines; callers compare them with the current wall time. */
public interface AccountCooldownStore {
    public suspend fun get(accountId: TelegramAccountId): AccountCooldown?

    public suspend fun list(): List<AccountCooldown>

    public suspend fun put(cooldown: AccountCooldown): Unit

    public suspend fun clear(accountId: TelegramAccountId): Unit
}

/**
 * Durable idempotency ledger keyed by file/part. A send is never retried merely because its local
 * call failed: uncertain outcomes must be reconciled against Telegram before a part becomes retryable.
 */
/** Transactional per-part claim and remote-send reconciliation boundary. */
public interface UploadPartLedger {
    public suspend fun claim(
        identity: PartIdentity,
        now: Instant,
        leaseExpiresAt: Instant,
    ): UploadPartClaimResult

    public suspend fun markSending(claim: UploadPartClaim, now: Instant): LedgerMutationResult

    public suspend fun markUploaded(
        claim: UploadPartClaim,
        remoteMessage: TelegramMessageRef,
        now: Instant,
    ): LedgerMutationResult

    public suspend fun markOutcomeUnknown(claim: UploadPartClaim, now: Instant): LedgerMutationResult

    /** Releases a claim only while it is still before the remote-send boundary. */
    public suspend fun releaseBeforeSend(claim: UploadPartClaim, now: Instant): LedgerMutationResult

    /** Call only after the send operation is terminal and remote lookup authoritatively found no part. */
    public suspend fun resolveAbsentAfterReconciliation(
        claim: UploadPartClaim,
        now: Instant,
    ): LedgerMutationResult

    public suspend fun get(key: PartKey): UploadPartRecord?

    public suspend fun listForReconciliation(): List<UploadPartRecord>
}
