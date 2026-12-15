package app.tgcloud.core.transfer.algorithm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

public class TransferAlgorithmsTest {
    @Test public fun stateMachineRejectsTerminalAndIllegalTransitions() {
        assertTrue(JobStateMachine.canTransition(JobState.QUEUED, JobState.PREPARING))
        assertFalse(JobStateMachine.canTransition(JobState.QUEUED, JobState.COMPLETED))
        assertFalse(JobStateMachine.canTransition(JobState.COMPLETED, JobState.QUEUED))
        assertTrue(JobStateMachine.canTransition(JobState.VERIFYING, JobState.QUEUED))
    }

    @Test public fun schedulerAppliesPriorityFifoWifiAndCooldown() {
        val jobs =
            listOf(
                ScheduledJob("normal", JobPriority.NORMAL, 1L, JobState.QUEUED),
                ScheduledJob("cooling", JobPriority.USER_INITIATED, 0L, JobState.WAITING_COOLDOWN, 99L),
                ScheduledJob("wifi", JobPriority.HIGH, 0L, JobState.QUEUED, wifiOnly = true),
                ScheduledJob("high", JobPriority.HIGH, 2L, JobState.QUEUED),
            )
        assertEquals("high", TransferScheduler.next(jobs, SchedulerPolicy(1, 0, false, 100L))?.id)
    }

    @Test public fun partLedgerRejectsChangedBytes() {
        val digest = PartLedger.sha256("hello".toByteArray())
        val receipt = PartReceipt("j", 1, 5L, digest, "remote")
        assertTrue(PartLedger.canReuse(receipt, "j", 1, 5L, digest))
        assertFalse(PartLedger.canReuse(receipt, "j", 1, 5L, "different"))
        assertEquals(64, digest.length)
    }
}
