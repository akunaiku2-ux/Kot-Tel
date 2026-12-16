package app.tgcloud.drive.data.channels

import app.tgcloud.feature.channels.BotPoolHealth
import app.tgcloud.feature.channels.BotPoolSummary
import app.tgcloud.feature.channels.ChannelsOverview
import app.tgcloud.feature.channels.ChannelsRepository
import app.tgcloud.feature.channels.TransferSpeedProfile

/** Empty, in-memory channel status; it never queries Telegram or a bot pool. */
internal object LocalDemoChannelsRepository : ChannelsRepository {
    override suspend fun getOverview(): ChannelsOverview = ChannelsOverview(
        channels = emptyList(),
        botPool = BotPoolSummary(
            health = BotPoolHealth.NOT_CONFIGURED,
            readyBotCount = 0,
            totalBotCount = 0,
            speedProfile = TransferSpeedProfile.CONSERVATIVE,
        ),
        isLocalPreview = true,
    )
}
