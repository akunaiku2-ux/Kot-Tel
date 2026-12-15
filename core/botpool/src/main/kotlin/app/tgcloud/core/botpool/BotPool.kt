package app.tgcloud.core.botpool

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.telegram.TelegramClient
import java.time.Instant

/** Filters Telegram accounts before one lease is acquired. */
public data class BotPoolRequest(
    public val excludedAccountIds: Set<TelegramAccountId> = emptySet(),
)

/** Typed outcome of a pool acquisition; a deferred result never retains a lease. */
public sealed interface BotPoolAcquireResult {
    /** A client was selected and the caller must close its lease. */
    public data class Acquired(public val lease: BotLease) : BotPoolAcquireResult

    /** No account is currently eligible; retry no earlier than [resumeAt]. */
    public data class Deferred(public val resumeAt: Instant) : BotPoolAcquireResult

    /** No configured client satisfies this request. */
    public data object NoEligibleAccounts : BotPoolAcquireResult
}

/** A lease is process-local, idempotently closeable, and must be released in a `finally` block. */
public interface BotLease : AutoCloseable {
    public val accountId: TelegramAccountId
    public val client: TelegramClient

    override fun close(): Unit
}

/**
 * Selects among authenticated Telegram user-session clients. Cooldowns are account-scoped and
 * surfaced as absolute [Instant] deadlines so callers can persist/schedule work without occupying a lease.
 */
public interface BotPool {
    public suspend fun acquire(
        request: BotPoolRequest,
        cancellation: CancellationSignal,
    ): BotPoolAcquireResult
}
