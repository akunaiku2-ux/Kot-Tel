package app.tgcloud.core.botpool

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.telegram.TelegramClient
import java.time.Instant

/** Filters Telegram accounts before one lease is acquired. */
public data class BotPoolRequest(
    /** Account IDs omitted from this one selection attempt. */
    public val excludedAccountIds: Set<TelegramAccountId> = emptySet(),
)

/** Typed outcome of a pool acquisition; a deferred result never retains a lease. */
public sealed interface BotPoolAcquireResult {
    /** A client was selected and the caller must close its lease. */
    public data class Acquired(
        /** Lease owned by the caller until it is closed. */
        public val lease: BotLease,
    ) : BotPoolAcquireResult

    /** No account is currently eligible; retry no earlier than [resumeAt]. */
    public data class Deferred(
        /** Earliest wall-clock time at which this selection may be retried. */
        public val resumeAt: Instant,
    ) : BotPoolAcquireResult

    /** No configured client satisfies this request. */
    public data object NoEligibleAccounts : BotPoolAcquireResult
}

/** A lease is process-local, idempotently closeable, and must be released in a `finally` block. */
public interface BotLease : AutoCloseable {
    /** Identity of the Telegram account held by this lease. */
    public val accountId: TelegramAccountId

    /** Authenticated client bound to [accountId]. */
    public val client: TelegramClient

    /** Releases this lease; subsequent calls have no effect. */
    override fun close(): Unit
}

/**
 * Selects among authenticated Telegram user-session clients. Cooldowns are account-scoped and
 * surfaced as absolute [Instant] deadlines so callers can persist/schedule work without occupying a lease.
 */
public interface BotPool {
    /** Acquires an eligible account lease or returns a deferred/no-account result. */
    public suspend fun acquire(
        request: BotPoolRequest,
        cancellation: CancellationSignal,
    ): BotPoolAcquireResult
}
