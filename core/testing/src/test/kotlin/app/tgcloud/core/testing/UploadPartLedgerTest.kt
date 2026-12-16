package app.tgcloud.core.testing

import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.LedgerMutationResult
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.PartIndex
import app.tgcloud.core.model.PartKey
import app.tgcloud.core.model.Sha256Digest
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.model.TelegramChatId
import app.tgcloud.core.model.TelegramMessageId
import app.tgcloud.core.model.TelegramMessageRef
import app.tgcloud.core.model.UploadPartClaimResult
import app.tgcloud.core.model.UploadPartState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Contract tests for idempotency, uncertainty, and fencing semantics. */
public class UploadPartLedgerTest {
    private val now: Instant = Instant.parse("2026-12-15T12:00:00Z")

    @Test
    public fun samePartAndDigestIsIdempotentAndUncertainSendRequiresReconciliation() {
        val ledger = InMemoryUploadPartLedger()
        val part = identity()
        val first = runImmediate { ledger.claim(part, now, now.plusSeconds(30)) }
        assertTrue(first is UploadPartClaimResult.Claimed)
        val claim = (first as UploadPartClaimResult.Claimed).claim

        assertEquals(LedgerMutationResult.APPLIED, runImmediate { ledger.markSending(claim, now) })
        assertEquals(
            LedgerMutationResult.APPLIED,
            runImmediate { ledger.markOutcomeUnknown(claim, now.plusSeconds(1)) },
        )
        assertEquals(UploadPartState.OUTCOME_UNKNOWN, runImmediate { ledger.get(part.key) }?.state)
        val unresolved = runImmediate { ledger.claim(part, now.plusSeconds(2), now.plusSeconds(32)) }
        assertTrue(unresolved is UploadPartClaimResult.NeedsReconciliation)
        assertEquals(1, runImmediate { ledger.listForReconciliation() }.size)

        assertEquals(
            LedgerMutationResult.APPLIED,
            runImmediate { ledger.resolveAbsentAfterReconciliation(claim, now.plusSeconds(3)) },
        )
        val retry = runImmediate { ledger.claim(part, now.plusSeconds(4), now.plusSeconds(34)) }
        assertTrue(retry is UploadPartClaimResult.Claimed)
        assertEquals(
            LedgerMutationResult.STALE_CLAIM,
            runImmediate { ledger.resolveAbsentAfterReconciliation(claim, now.plusSeconds(4)) },
        )
        assertEquals(LedgerMutationResult.STALE_CLAIM, runImmediate { ledger.markSending(claim, now.plusSeconds(4)) })
    }

    @Test
    public fun confirmedUploadIsReturnedForRepeatedClaimAndChangedChecksumConflicts() {
        val ledger = InMemoryUploadPartLedger()
        val part = identity()
        val claimed = runImmediate { ledger.claim(part, now, now.plusSeconds(30)) } as UploadPartClaimResult.Claimed
        assertEquals(LedgerMutationResult.APPLIED, runImmediate { ledger.markSending(claimed.claim, now) })
        val remote = TelegramMessageRef(
            accountId = TelegramAccountId("account-a"),
            chatId = TelegramChatId(-100L),
            messageId = TelegramMessageId(1L),
        )
        assertEquals(LedgerMutationResult.APPLIED, runImmediate { ledger.markUploaded(claimed.claim, remote, now) })
        assertEquals(
            UploadPartClaimResult.AlreadyUploaded(remote),
            runImmediate {
                ledger.claim(part, now.plusSeconds(1), now.plusSeconds(31))
            },
        )

        val changed = part.copy(storedSha256 = Sha256Digest("c".repeat(64)))
        assertEquals(
            UploadPartClaimResult.IdentityConflict,
            runImmediate {
                ledger.claim(changed, now.plusSeconds(1), now.plusSeconds(31))
            },
        )
    }

    @Test
    public fun mismatchedIdentityCannotMutateFencedClaim() {
        val ledger = InMemoryUploadPartLedger()
        val part = identity()
        val claimResult = runImmediate { ledger.claim(part, now, now.plusSeconds(30)) }
        val claim = (claimResult as UploadPartClaimResult.Claimed).claim
        val mismatched = claim.copy(identity = part.copy(storedSha256 = Sha256Digest("c".repeat(64))))

        assertEquals(LedgerMutationResult.STALE_CLAIM, runImmediate { ledger.markSending(mismatched, now) })
        assertEquals(UploadPartState.CLAIMED, runImmediate { ledger.get(part.key) }?.state)
        assertEquals(LedgerMutationResult.APPLIED, runImmediate { ledger.markSending(claim, now) })
        assertEquals(
            LedgerMutationResult.STALE_CLAIM,
            runImmediate { ledger.markOutcomeUnknown(mismatched, now.plusSeconds(1)) },
        )
        assertEquals(UploadPartState.SENDING, runImmediate { ledger.get(part.key) }?.state)
        assertEquals(
            LedgerMutationResult.APPLIED,
            runImmediate { ledger.markOutcomeUnknown(claim, now.plusSeconds(1)) },
        )
        assertEquals(
            LedgerMutationResult.STALE_CLAIM,
            runImmediate { ledger.resolveAbsentAfterReconciliation(mismatched, now.plusSeconds(2)) },
        )
        assertEquals(UploadPartState.OUTCOME_UNKNOWN, runImmediate { ledger.get(part.key) }?.state)

        val remote = TelegramMessageRef(
            accountId = TelegramAccountId("account-a"),
            chatId = TelegramChatId(-100L),
            messageId = TelegramMessageId(2L),
        )
        assertEquals(
            LedgerMutationResult.STALE_CLAIM,
            runImmediate { ledger.markUploaded(mismatched, remote, now.plusSeconds(2)) },
        )
        assertEquals(UploadPartState.OUTCOME_UNKNOWN, runImmediate { ledger.get(part.key) }?.state)
        assertEquals(
            LedgerMutationResult.APPLIED,
            runImmediate { ledger.markUploaded(claim, remote, now.plusSeconds(2)) },
        )

        val releaseLedger = InMemoryUploadPartLedger()
        val releaseResult = runImmediate { releaseLedger.claim(part, now, now.plusSeconds(30)) }
        val releaseClaim = (releaseResult as UploadPartClaimResult.Claimed).claim
        val mismatchedRelease = releaseClaim.copy(identity = mismatched.identity)
        assertEquals(
            LedgerMutationResult.STALE_CLAIM,
            runImmediate { releaseLedger.releaseBeforeSend(mismatchedRelease, now) },
        )
        assertEquals(UploadPartState.CLAIMED, runImmediate { releaseLedger.get(part.key) }?.state)
        assertEquals(
            LedgerMutationResult.APPLIED,
            runImmediate { releaseLedger.releaseBeforeSend(releaseClaim, now) },
        )
    }

    @Test
    public fun expiredPreSendClaimCanBeFencedAndReclaimed() {
        val ledger = InMemoryUploadPartLedger()
        val part = identity()
        val firstResult = runImmediate { ledger.claim(part, now, now.plusSeconds(1)) }
        val first = (firstResult as UploadPartClaimResult.Claimed).claim
        val second = runImmediate { ledger.claim(part, now.plusSeconds(1), now.plusSeconds(5)) }
        assertTrue(second is UploadPartClaimResult.Claimed)
        assertEquals(
            LedgerMutationResult.STALE_CLAIM,
            runImmediate { ledger.releaseBeforeSend(first, now.plusSeconds(1)) },
        )
    }

    private fun identity(): PartIdentity = PartIdentity(
        key = PartKey(FileId("file-a"), PartIndex(0)),
        plaintextSizeBytes = 3L,
        plaintextSha256 = Sha256Digest("a".repeat(64)),
        storedSizeBytes = 4L,
        storedSha256 = Sha256Digest("b".repeat(64)),
        encryptionVersion = "contract-v0",
    )
}
