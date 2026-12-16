package app.tgcloud.drive.navigation

import kotlinx.serialization.Serializable

@Serializable
internal data object OnboardingRoute

@Serializable
internal data object DriveRoute

@Serializable
internal data object AccountsRoute

@Serializable
internal data class FileDetailRoute(val fileId: String)

@Serializable
internal data object TransfersRoute

@Serializable
internal data object ChannelsRoute

@Serializable
internal data class PlayerRoute(val sourceId: String)

@Serializable
internal data object CacheRoute

@Serializable
internal data object BackupRoute

@Serializable
internal data object TorrentRoute

@Serializable
internal data object SyncRoute

@Serializable
internal data object SettingsRoute
