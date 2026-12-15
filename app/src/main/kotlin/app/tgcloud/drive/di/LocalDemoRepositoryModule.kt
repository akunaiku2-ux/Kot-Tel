package app.tgcloud.drive.di

import app.tgcloud.drive.data.accounts.LocalDemoAccountAuthRepository
import app.tgcloud.drive.data.backup.LocalDemoBackupRepository
import app.tgcloud.drive.data.cache.LocalDemoCacheRepository
import app.tgcloud.drive.data.channels.LocalDemoChannelsRepository
import app.tgcloud.drive.data.drive.EmptyDriveRepository
import app.tgcloud.drive.data.filedetail.LocalDemoFileDetailRepository
import app.tgcloud.drive.data.player.LocalDemoPlayerRepository
import app.tgcloud.drive.data.sync.LocalDemoSyncRepository
import app.tgcloud.drive.data.torrent.LocalDemoTorrentRepository
import app.tgcloud.drive.data.transfers.LocalDemoTransferRepository
import app.tgcloud.feature.accounts.AccountAuthRepository
import app.tgcloud.feature.backup.BackupRepository
import app.tgcloud.feature.cache.CacheRepository
import app.tgcloud.feature.channels.ChannelsRepository
import app.tgcloud.feature.drive.DriveRepository
import app.tgcloud.feature.filedetail.FileDetailRepository
import app.tgcloud.feature.player.PlayerRepository
import app.tgcloud.feature.sync.SyncRepository
import app.tgcloud.feature.torrent.TorrentRepository
import app.tgcloud.feature.transfers.TransferRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object LocalDemoRepositoryModule {
    @Provides
    @Singleton
    fun provideAccountAuthRepository(): AccountAuthRepository = LocalDemoAccountAuthRepository()

    @Provides
    @Singleton
    fun provideBackupRepository(): BackupRepository = LocalDemoBackupRepository

    @Provides
    @Singleton
    fun provideCacheRepository(): CacheRepository = LocalDemoCacheRepository

    @Provides
    @Singleton
    fun provideChannelsRepository(): ChannelsRepository = LocalDemoChannelsRepository

    @Provides
    @Singleton
    fun provideDriveRepository(): DriveRepository = EmptyDriveRepository()

    @Provides
    @Singleton
    fun provideFileDetailRepository(): FileDetailRepository = LocalDemoFileDetailRepository

    @Provides
    @Singleton
    fun providePlayerRepository(): PlayerRepository = LocalDemoPlayerRepository

    @Provides
    @Singleton
    fun provideSyncRepository(): SyncRepository = LocalDemoSyncRepository

    @Provides
    @Singleton
    fun provideTorrentRepository(): TorrentRepository = LocalDemoTorrentRepository

    @Provides
    @Singleton
    fun provideTransferRepository(): TransferRepository = LocalDemoTransferRepository
}
