package app.tgcloud.core.testing

import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.LedgerMutationResult
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.PartIndex
import app.tgcloud.core.model.PartKey
import app.tgcloud.core.model.Sha256Digest
import app.tgcloud.core.model.UploadPartClaimResult
import app.tgcloud.core.model.UploadPartState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Threaded tests for the in-memory fake only; they do not prove durable ledger behavior. */
public class UploadPartLedgerConcurrencyTest {
    private val now: Instant = Instant.parse("2026-12-15T12:00:00Z")

    @Test
    public fun simultaneousClaimsHaveExactlyOneWinnerAndFenceDifferentContent() {
        repeat(10) {
            val ledger = InMemoryUploadPartLedger()
            val first = identity("a")
            val second = identity("b")
            val inputs = List(8) { index -> if (index % 2 == 0) first else second }
            val results = raceClaims(ledger, inputs, now)
            val winnerIndex = results.indexOfFirst { it is UploadPartClaimResult.Claimed }
            assertTrue(winnerIndex >= 0)
            assertEquals(1, results.count { it is UploadPartClaimResult.Claimed })
            inputs.indices.filter { it != winnerIndex }.forEach { index ->
                val expected = if (inputs[index] == inputs[winnerIndex]) {
                    UploadPartClaimResult.InProgress
                } else {
                    UploadPartClaimResult.IdentityConflict
                }
                assertEquals(expected, results[index])
            }
        }
    }

    @Test
    public fun simultaneousReclaimsFenceTheExpiredToken() {
        repeat(10) {
            val ledger = InMemoryUploadPartLedger()
            val part = identity("a")
            val original = runImmediate { ledger.claim(part, now, now.plusSeconds(1)) }
                as UploadPartClaimResult.Claimed
            val results = raceClaims(ledger, List(8) { part }, now.plusSeconds(1))
            assertEquals(1, results.count { it is UploadPartClaimResult.Claimed })
            assertEquals(7, results.count { it == UploadPartClaimResult.InProgress })
            assertEquals(
                LedgerMutationResult.STALE_CLAIM,
                runImmediate { ledger.releaseBeforeSend(original.claim, now.plusSeconds(1)) },
            )
        }
    }

    @Test
    public fun expiredLeaseAfterSendDoesNotPermitAReclaim() {
        val ledger = InMemoryUploadPartLedger()
        val part = identity("a")
        val result = runImmediate { ledger.claim(part, now, now.plusSeconds(1)) }
        val claim = (result as UploadPartClaimResult.Claimed).claim
        assertEquals(LedgerMutationResult.APPLIED, runImmediate { ledger.markSending(claim, now) })

        val muchLater = now.plusSeconds(3_600)
        val results = raceClaims(ledger, List(8) { part }, muchLater)
        assertTrue(results.all { it is UploadPartClaimResult.NeedsReconciliation })
        assertEquals(UploadPartState.SENDING, runImmediate { ledger.get(part.key) }?.state)
        assertEquals(
            LedgerMutationResult.INVALID_TRANSITION,
            runImmediate { ledger.releaseBeforeSend(claim, muchLater) },
        )
    }

    private fun raceClaims(
        ledger: InMemoryUploadPartLedger,
        inputs: List<PartIdentity>,
        claimTime: Instant,
    ): List<UploadPartClaimResult> {
        val ready = CountDownLatch(inputs.size)
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(inputs.size)
        try {
            val futures = inputs.map { identity ->
                executor.submit<UploadPartClaimResult> {
                    ready.countDown()
                    check(start.await(5, TimeUnit.SECONDS)) { "Timed out waiting for the start signal." }
                    runImmediate { ledger.claim(identity, claimTime, claimTime.plusSeconds(30)) }
                }
            }
            assertTrue("Workers did not become ready", ready.await(5, TimeUnit.SECONDS))
            start.countDown()
            return futures.map { it.get(5, TimeUnit.SECONDS) }
        } finally {
            start.countDown()
            executor.shutdownNow()
        }
    }

    private fun identity(digestDigit: String): PartIdentity = PartIdentity(
        key = PartKey(FileId("concurrent-file"), PartIndex(0)),
        plaintextSizeBytes = 3L,
        plaintextSha256 = Sha256Digest(digestDigit.repeat(64)),
        storedSizeBytes = 3L,
        storedSha256 = Sha256Digest(digestDigit.repeat(64)),
        encryptionVersion = "contract-v0",
    )
}
