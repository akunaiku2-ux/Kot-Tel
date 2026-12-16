package app.tgcloud.core.testing

import app.tgcloud.core.database.UploadPartLedger
import app.tgcloud.core.model.LedgerMutationResult
import app.tgcloud.core.model.PartClaimToken
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.PartKey
import app.tgcloud.core.model.TelegramMessageRef
import app.tgcloud.core.model.UploadPartClaim
import app.tgcloud.core.model.UploadPartClaimResult
import app.tgcloud.core.model.UploadPartRecord
import app.tgcloud.core.model.UploadPartState
import java.time.Instant

/** In-memory contract fake; it is deliberately not a durable production ledger. */
public class InMemoryUploadPartLedger : UploadPartLedger {
    private data class Entry(
        val identity: PartIdentity,
        val state: UploadPartState,
        val updatedAt: Instant,
        val attemptCount: Int,
        val token: PartClaimToken?,
        val claimExpiresAt: Instant?,
        val remoteMessage: TelegramMessageRef?,
    )

    private val lock: Any = Any()
    private val entries: MutableMap<PartKey, Entry> = linkedMapOf()
    private var nextToken: Long = 1L

    override suspend fun claim(identity: PartIdentity, now: Instant, leaseExpiresAt: Instant): UploadPartClaimResult =
        synchronized(lock) {
            require(leaseExpiresAt.isAfter(now)) { "Claim lease must expire after the claim time." }
            val existing = entries[identity.key]
            when {
                existing != null && existing.identity != identity -> UploadPartClaimResult.IdentityConflict

                existing != null && existing.state == UploadPartState.UPLOADED -> {
                    UploadPartClaimResult.AlreadyUploaded(checkNotNull(existing.remoteMessage))
                }

                existing != null &&
                    existing.state == UploadPartState.CLAIMED &&
                    checkNotNull(existing.claimExpiresAt).isAfter(now) -> UploadPartClaimResult.InProgress

                existing != null &&
                    (
                        existing.state == UploadPartState.SENDING ||
                            existing.state == UploadPartState.OUTCOME_UNKNOWN
                        ) -> {
                    UploadPartClaimResult.NeedsReconciliation(
                        UploadPartClaim(
                            identity = existing.identity,
                            token = checkNotNull(existing.token),
                            leaseExpiresAt = null,
                        ),
                    )
                }

                else -> {
                    val token = PartClaimToken("fake-claim-${nextToken++}")
                    val attemptCount = existing?.attemptCount ?: 0
                    entries[identity.key] = Entry(
                        identity = identity,
                        state = UploadPartState.CLAIMED,
                        updatedAt = now,
                        attemptCount = attemptCount,
                        token = token,
                        claimExpiresAt = leaseExpiresAt,
                        remoteMessage = null,
                    )
                    UploadPartClaimResult.Claimed(UploadPartClaim(identity, token, leaseExpiresAt))
                }
            }
        }

    override suspend fun markSending(claim: UploadPartClaim, now: Instant): LedgerMutationResult = synchronized(lock) {
        val current = entries[claim.identity.key] ?: return@synchronized LedgerMutationResult.STALE_CLAIM
        val expiry = current.claimExpiresAt
        when {
            current.identity != claim.identity || current.token != claim.token -> LedgerMutationResult.STALE_CLAIM

            current.state != UploadPartState.CLAIMED || expiry == null -> LedgerMutationResult.INVALID_TRANSITION

            !now.isBefore(expiry) || claim.leaseExpiresAt != expiry -> LedgerMutationResult.STALE_CLAIM

            else -> {
                entries[claim.identity.key] = current.copy(
                    state = UploadPartState.SENDING,
                    updatedAt = now,
                    attemptCount = current.attemptCount + 1,
                    claimExpiresAt = null,
                )
                LedgerMutationResult.APPLIED
            }
        }
    }

    override suspend fun markUploaded(
        claim: UploadPartClaim,
        remoteMessage: TelegramMessageRef,
        now: Instant,
    ): LedgerMutationResult = synchronized(lock) {
        val current = entries[claim.identity.key] ?: return@synchronized LedgerMutationResult.STALE_CLAIM
        if (current.identity != claim.identity || current.token != claim.token) {
            return@synchronized LedgerMutationResult.STALE_CLAIM
        }
        if (current.state != UploadPartState.SENDING && current.state != UploadPartState.OUTCOME_UNKNOWN) {
            return@synchronized LedgerMutationResult.INVALID_TRANSITION
        }
        entries[claim.identity.key] = current.copy(
            state = UploadPartState.UPLOADED,
            updatedAt = now,
            token = null,
            claimExpiresAt = null,
            remoteMessage = remoteMessage,
        )
        LedgerMutationResult.APPLIED
    }

    override suspend fun markOutcomeUnknown(claim: UploadPartClaim, now: Instant): LedgerMutationResult =
        synchronized(lock) {
            val current = entries[claim.identity.key] ?: return@synchronized LedgerMutationResult.STALE_CLAIM
            if (current.identity != claim.identity || current.token != claim.token) {
                return@synchronized LedgerMutationResult.STALE_CLAIM
            }
            if (current.state != UploadPartState.SENDING) return@synchronized LedgerMutationResult.INVALID_TRANSITION
            entries[claim.identity.key] = current.copy(
                state = UploadPartState.OUTCOME_UNKNOWN,
                updatedAt = now,
                claimExpiresAt = null,
            )
            LedgerMutationResult.APPLIED
        }

    override suspend fun releaseBeforeSend(claim: UploadPartClaim, now: Instant): LedgerMutationResult =
        synchronized(lock) {
            val current = entries[claim.identity.key] ?: return@synchronized LedgerMutationResult.STALE_CLAIM
            if (current.identity != claim.identity || current.token != claim.token) {
                return@synchronized LedgerMutationResult.STALE_CLAIM
            }
            if (current.state != UploadPartState.CLAIMED) return@synchronized LedgerMutationResult.INVALID_TRANSITION
            entries[claim.identity.key] = current.copy(
                state = UploadPartState.RETRYABLE,
                updatedAt = now,
                token = null,
                claimExpiresAt = null,
            )
            LedgerMutationResult.APPLIED
        }

    override suspend fun resolveAbsentAfterReconciliation(claim: UploadPartClaim, now: Instant): LedgerMutationResult =
        synchronized(lock) {
            val identity = claim.identity
            val current = entries[identity.key] ?: return@synchronized LedgerMutationResult.STALE_CLAIM
            if (current.identity != identity || current.token != claim.token) {
                return@synchronized LedgerMutationResult.STALE_CLAIM
            }
            if (current.state != UploadPartState.SENDING && current.state != UploadPartState.OUTCOME_UNKNOWN) {
                return@synchronized LedgerMutationResult.INVALID_TRANSITION
            }
            entries[identity.key] = current.copy(
                state = UploadPartState.RETRYABLE,
                updatedAt = now,
                token = null,
                claimExpiresAt = null,
                remoteMessage = null,
            )
            LedgerMutationResult.APPLIED
        }

    override suspend fun get(key: PartKey): UploadPartRecord? = synchronized(lock) {
        entries[key]?.toRecord()
    }

    override suspend fun listForReconciliation(): List<UploadPartRecord> = synchronized(lock) {
        entries.values
            .filter { it.state == UploadPartState.SENDING || it.state == UploadPartState.OUTCOME_UNKNOWN }
            .map { it.toRecord() }
            .sortedBy { it.identity.key.fileId.value + ":" + it.identity.key.partIndex.value }
    }

    private fun Entry.toRecord(): UploadPartRecord = UploadPartRecord(
        identity = identity,
        state = state,
        updatedAt = updatedAt,
        attemptCount = attemptCount,
        claimToken = token,
        claimExpiresAt = claimExpiresAt,
        remoteMessage = remoteMessage,
    )
}
