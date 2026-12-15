package app.tgcloud.core.testing

import app.tgcloud.core.botpool.BotLease
import app.tgcloud.core.botpool.BotPool
import app.tgcloud.core.botpool.BotPoolAcquireResult
import app.tgcloud.core.botpool.BotPoolRequest
import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.TimeSource
import app.tgcloud.core.common.throwIfCancellationRequested
import app.tgcloud.core.model.AccountCooldown
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.telegram.TelegramAuthState
import app.tgcloud.core.telegram.TelegramClient

/** Deterministic least-leased fake pool for ready clients; it does not model Telegram rate limits. */
public class FakeBotPool(clients: List<TelegramClient>, private val timeSource: TimeSource) : BotPool {
    private val lock: Any = Any()
    private val clientsById: Map<TelegramAccountId, TelegramClient> = clients.associateBy { it.accountId }
    private val activeLeases: MutableMap<TelegramAccountId, Int> =
        clients.associate { it.accountId to 0 }.toMutableMap()
    private val cooldowns: MutableMap<TelegramAccountId, AccountCooldown> = linkedMapOf()

    init {
        require(clientsById.size == clients.size) { "Fake bot pool account ids must be unique." }
    }

    public fun setCooldown(cooldown: AccountCooldown) {
        require(cooldown.accountId in clientsById) { "Cooldown account is not in this fake pool." }
        synchronized(lock) { cooldowns[cooldown.accountId] = cooldown }
    }

    public fun clearCooldown(accountId: TelegramAccountId) {
        synchronized(lock) { cooldowns.remove(accountId) }
    }

    public fun activeLeaseCount(accountId: TelegramAccountId): Int = synchronized(lock) {
        activeLeases[accountId] ?: 0
    }

    override suspend fun acquire(request: BotPoolRequest, cancellation: CancellationSignal): BotPoolAcquireResult {
        cancellation.throwIfCancellationRequested()
        val now = timeSource.wallTime()
        return synchronized(lock) {
            val candidates = clientsById.values
                .filter { it.accountId !in request.excludedAccountIds }
                .filter { it.authState() == TelegramAuthState.Ready }
                .sortedBy { it.accountId.value }
            if (candidates.isEmpty()) return@synchronized BotPoolAcquireResult.NoEligibleAccounts

            val eligible = candidates.filter { candidate ->
                cooldowns[candidate.accountId]?.resumeAt?.let { !now.isBefore(it) } ?: true
            }
            if (eligible.isEmpty()) {
                val resumeAt = candidates
                    .mapNotNull { cooldowns[it.accountId]?.resumeAt }
                    .minOrNull()
                    ?: return@synchronized BotPoolAcquireResult.NoEligibleAccounts
                return@synchronized BotPoolAcquireResult.Deferred(resumeAt)
            }

            val chosen = eligible.minWithOrNull(
                compareBy<TelegramClient> { activeLeases[it.accountId] ?: 0 }
                    .thenBy { it.accountId.value },
            ) ?: return@synchronized BotPoolAcquireResult.NoEligibleAccounts
            activeLeases[chosen.accountId] = (activeLeases[chosen.accountId] ?: 0) + 1
            BotPoolAcquireResult.Acquired(FakeLease(chosen))
        }
    }

    private inner class FakeLease(override val client: TelegramClient) : BotLease {
        private var closed: Boolean = false

        override val accountId: TelegramAccountId = client.accountId

        override fun close() {
            synchronized(lock) {
                if (closed) return
                closed = true
                val active = activeLeases[accountId] ?: 0
                check(active > 0) { "Fake lease count would become negative." }
                activeLeases[accountId] = active - 1
            }
        }
    }
}
