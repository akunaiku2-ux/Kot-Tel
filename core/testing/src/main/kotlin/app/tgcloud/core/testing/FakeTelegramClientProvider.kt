package app.tgcloud.core.testing

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.throwIfCancellationRequested
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.telegram.TelegramClient
import app.tgcloud.core.telegram.TelegramClientProvider

/** Resolves preconfigured fake clients and rejects unknown accounts. */
public class FakeTelegramClientProvider(
    clients: List<TelegramClient>,
) : TelegramClientProvider {
    private val clientsById: Map<TelegramAccountId, TelegramClient> = clients.associateBy { it.accountId }

    init {
        require(clientsById.size == clients.size) { "Fake client account ids must be unique." }
    }

    override suspend fun open(
        accountId: TelegramAccountId,
        cancellation: CancellationSignal,
    ): TelegramClient {
        cancellation.throwIfCancellationRequested()
        return checkNotNull(clientsById[accountId]) { "No fake client is registered for this account." }
    }
}
