package app.tgcloud.drive.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import app.tgcloud.drive.data.accounts.LocalDemoAccountAuthRepository
import app.tgcloud.drive.data.cache.LocalDemoCacheRepository
import app.tgcloud.drive.data.channels.LocalDemoChannelsRepository
import app.tgcloud.drive.data.drive.EmptyDriveRepository
import app.tgcloud.drive.data.filedetail.LocalDemoFileDetailRepository
import app.tgcloud.drive.data.player.LocalDemoPlayerRepository
import app.tgcloud.drive.data.settings.DataStoreAppSettingsRepository
import app.tgcloud.drive.data.transfers.LocalDemoTransferRepository
import app.tgcloud.feature.accounts.AccountAuthRepository
import app.tgcloud.feature.cache.CacheRepository
import app.tgcloud.feature.channels.ChannelsRepository
import app.tgcloud.feature.drive.DriveRepository
import app.tgcloud.feature.filedetail.FileDetailRepository
import app.tgcloud.feature.player.PlayerRepository
import app.tgcloud.feature.settings.AppSettingsRepository
import app.tgcloud.feature.transfers.TransferRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object AppModule {
    @Provides
    @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("tg_cloud_settings") },
        )

    @Provides
    @Singleton
    fun provideAppSettingsRepository(dataStore: DataStore<Preferences>): AppSettingsRepository =
        DataStoreAppSettingsRepository(dataStore)

    @Provides
    @Singleton
    fun provideAccountAuthRepository(): AccountAuthRepository = LocalDemoAccountAuthRepository()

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
    fun provideTransferRepository(): TransferRepository = LocalDemoTransferRepository
}
