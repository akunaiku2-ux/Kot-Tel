package app.tgcloud.core.model

import java.time.Instant

/** Stable application identifier for one logical file. */
@JvmInline
public value class FileId(public val value: String) {
    init {
        require(value.isNotBlank()) { "FileId must not be blank." }
    }
}

/** Opaque local identifier for one authenticated Telegram account. */
@JvmInline
public value class TelegramAccountId(public val value: String) {
    init {
        require(value.isNotBlank()) { "TelegramAccountId must not be blank." }
    }
}

/** Telegram chat identifier used as a remote storage destination. */
@JvmInline
public value class TelegramChatId(public val value: Long) {
    init {
        require(value != 0L) { "TelegramChatId must not be zero." }
    }
}

/** Durable Telegram message identifier within its account and chat. */
@JvmInline
public value class TelegramMessageId(public val value: Long) {
    init {
        require(value > 0L) { "TelegramMessageId must be positive." }
    }
}

/** Zero-based application part ordinal within a file. */
@JvmInline
public value class PartIndex(public val value: Int) {
    init {
        require(value >= 0) { "PartIndex must not be negative." }
    }
}

/** Canonical lowercase hexadecimal SHA-256 digest. */
@JvmInline
public value class Sha256Digest(public val hex: String) {
    init {
        require(hex.length == 64 && hex.all { it in '0'..'9' || it in 'a'..'f' }) {
            "SHA-256 digest must be 64 lowercase hexadecimal characters."
        }
    }
}

/** Fencing token for one ledger claim generation. */
@JvmInline
public value class PartClaimToken(public val value: String) {
    init {
        require(value.isNotBlank()) { "PartClaimToken must not be blank." }
    }
}

/** Half-open byte interval `[offsetBytes, offsetBytes + lengthBytes)`. */
public data class ByteRange(
    public val offsetBytes: Long,
    public val lengthBytes: Long,
) {
    init {
        require(offsetBytes >= 0L) { "ByteRange offset must not be negative." }
        require(lengthBytes >= 0L) { "ByteRange length must not be negative." }
        require(offsetBytes <= Long.MAX_VALUE - lengthBytes) { "ByteRange end overflows Long." }
    }

    public val endExclusiveBytes: Long
        get() = offsetBytes + lengthBytes
}

/** Durable remote message locator; unlike a TDLib file id, it survives client cache changes. */
public data class TelegramMessageRef(
    public val accountId: TelegramAccountId,
    public val chatId: TelegramChatId,
    public val messageId: TelegramMessageId,
)

/** Uniquely identifies one logical part within a file. */
public data class PartKey(
    public val fileId: FileId,
    public val partIndex: PartIndex,
)

/** Content identity that binds checksums, plain/stored byte counts, and codec version. */
public data class PartIdentity(
    public val key: PartKey,
    public val plaintextSizeBytes: Long,
    public val plaintextSha256: Sha256Digest,
    public val storedSizeBytes: Long,
    public val storedSha256: Sha256Digest,
    public val encryptionVersion: String,
) {
    init {
        require(plaintextSizeBytes >= 0L) { "Plaintext size must not be negative." }
        require(storedSizeBytes >= 0L) { "Stored size must not be negative." }
        require(encryptionVersion.isNotBlank()) { "Encryption version must not be blank." }
    }
}

/** User-visible file metadata stored independently from transient transfer state. */
public data class DriveFile(
    public val id: FileId,
    public val name: String,
    public val mimeType: String?,
    public val plaintextSizeBytes: Long,
    public val encryptionVersion: String,
    public val createdAt: Instant,
    public val updatedAt: Instant,
    public val deletedAt: Instant? = null,
) {
    init {
        require(name.isNotBlank()) { "Drive file name must not be blank." }
        require(plaintextSizeBytes >= 0L) { "Drive file size must not be negative." }
        require(encryptionVersion.isNotBlank()) { "Encryption version must not be blank." }
    }
}

/** Non-secret local account metadata; session credentials are stored elsewhere. */
public data class TelegramAccount(
    public val id: TelegramAccountId,
    public val label: String,
    public val enabled: Boolean,
    public val createdAt: Instant,
    public val updatedAt: Instant,
) {
    init {
        require(label.isNotBlank()) { "Telegram account label must not be blank." }
    }
}

/** Why account-scoped work is temporarily deferred. */
public enum class AccountCooldownReason {
    FLOOD_WAIT,
    RATE_POLICY,
    TRANSPORT_BACKOFF,
    MANUAL,
}

/** Absolute wall-clock deadline for resuming work on one Telegram account. */
public data class AccountCooldown(
    public val accountId: TelegramAccountId,
    public val resumeAt: Instant,
    public val reason: AccountCooldownReason,
)

/** Durable state of one part send/reconciliation lifecycle. */
public enum class UploadPartState {
    CLAIMED,
    SENDING,
    OUTCOME_UNKNOWN,
    RETRYABLE,
    UPLOADED,
}

/** Fenced authorization to operate on one part; lease expiry is pre-send only. */
public data class UploadPartClaim(
    public val identity: PartIdentity,
    public val token: PartClaimToken,
    /** Null after the send boundary, when remote reconciliation rather than claim expiry is required. */
    public val leaseExpiresAt: Instant?,
)

/** Persistent ledger snapshot for one logical part. */
public data class UploadPartRecord(
    public val identity: PartIdentity,
    public val state: UploadPartState,
    public val updatedAt: Instant,
    public val attemptCount: Int,
    public val claimToken: PartClaimToken? = null,
    public val claimExpiresAt: Instant? = null,
    public val remoteMessage: TelegramMessageRef? = null,
) {
    init {
        require(attemptCount >= 0) { "Upload attempt count must not be negative." }
        require((state == UploadPartState.UPLOADED) == (remoteMessage != null)) {
            "Only an uploaded part may have a remote message reference."
        }
        val hasActiveClaim = state == UploadPartState.CLAIMED ||
            state == UploadPartState.SENDING ||
            state == UploadPartState.OUTCOME_UNKNOWN
        require(hasActiveClaim == (claimToken != null)) {
            "Active or unresolved part states must retain a claim token."
        }
        require((state == UploadPartState.CLAIMED) == (claimExpiresAt != null)) {
            "Only a claimed-before-send part has a claim expiry."
        }
    }
}

/** Result of atomically claiming or inspecting an upload part. */
public sealed interface UploadPartClaimResult {
    /** A fresh pre-send claim was acquired. */
    public data class Claimed(public val claim: UploadPartClaim) : UploadPartClaimResult
    /** The same identity was already confirmed remotely. */
    public data class AlreadyUploaded(public val remoteMessage: TelegramMessageRef) : UploadPartClaimResult
    /** A still-live pre-send claim is held by another worker. */
    public data object InProgress : UploadPartClaimResult
    /** A prior send may have reached Telegram; reconcile before retrying. */
    public data class NeedsReconciliation(public val claim: UploadPartClaim) : UploadPartClaimResult
    /** The part key was already bound to different content metadata. */
    public data object IdentityConflict : UploadPartClaimResult
}

/** Outcome of a fenced ledger state transition. */
public enum class LedgerMutationResult {
    APPLIED,
    STALE_CLAIM,
    INVALID_TRANSITION,
}
