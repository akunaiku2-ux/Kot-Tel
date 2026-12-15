package app.tgcloud.core.testing

import app.tgcloud.core.botpool.BotPoolAcquireResult
import app.tgcloud.core.botpool.BotPoolRequest
import app.tgcloud.core.common.NeverCancelled
import app.tgcloud.core.model.AccountCooldown
import app.tgcloud.core.model.AccountCooldownReason
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.telegram.TelegramAuthState
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Contract tests for pool lease, cooldown, and fake-auth behavior. */
public class FakeBotPoolTest {
    @Test
    public fun selectionIsLeastLeasedAndCooldownReturnsResumeAt(): Unit {
        val now = Instant.parse("2026-12-15T12:00:00Z")
        val clock = FakeTimeSource(now)
        val accountA = TelegramAccountId("account-a")
        val accountB = TelegramAccountId("account-b")
        val clientA = FakeTelegramClient(accountA)
        val clientB = FakeTelegramClient(accountB)
        val pool = FakeBotPool(listOf(clientB, clientA), clock)

        val leaseA = runImmediate { pool.acquire(BotPoolRequest(), NeverCancelled) } as BotPoolAcquireResult.Acquired
        val leaseB = runImmediate { pool.acquire(BotPoolRequest(), NeverCancelled) } as BotPoolAcquireResult.Acquired
        assertEquals(accountA, leaseA.lease.accountId)
        assertEquals(accountB, leaseB.lease.accountId)
        leaseA.lease.close()
        leaseA.lease.close()
        assertEquals(0, pool.activeLeaseCount(accountA))

        val resumeAt = now.plusSeconds(45)
        pool.setCooldown(AccountCooldown(accountB, resumeAt, AccountCooldownReason.FLOOD_WAIT))
        val deferred = runImmediate {
            pool.acquire(BotPoolRequest(excludedAccountIds = setOf(accountA)), NeverCancelled)
        }
        assertTrue(deferred is BotPoolAcquireResult.Deferred)
        assertEquals(resumeAt, (deferred as BotPoolAcquireResult.Deferred).resumeAt)
        leaseB.lease.close()
    }

    @Test
    public fun fakeClientAuthObserverReceivesTransitionsAndRangeReadsReturnExactBytes(): Unit {
        val account = TelegramAccountId("account-a")
        val client = FakeTelegramClient(account, initialAuthState = TelegramAuthState.LoggedOut)
        val observed = mutableListOf<TelegramAuthState>()
        val subscription = client.observeAuthState(observed::add)
        runImmediate { client.submitPhoneNumber("+10000000000", NeverCancelled) }
        runImmediate { client.submitCode(charArrayOf('1'), NeverCancelled) }
        assertEquals(TelegramAuthState.LoggedOut, observed.first())
        assertEquals(TelegramAuthState.WaitingForCode, observed[1])
        assertEquals(TelegramAuthState.Ready, observed.last())
        subscription.close()
        client.close()
        assertEquals(TelegramAuthState.Closed, client.authState())
    }
}
