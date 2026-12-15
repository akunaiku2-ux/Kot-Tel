package app.tgcloud.drive.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import app.tgcloud.drive.data.drive.DriveRepository
import app.tgcloud.drive.data.drive.EmptyDriveRepository
import app.tgcloud.drive.data.filedetail.LocalDemoFileDetailRepository
import app.tgcloud.drive.data.settings.AppSettingsRepository
import app.tgcloud.drive.data.settings.DataStoreAppSettingsRepository
import app.tgcloud.drive.data.transfers.LocalDemoTransferRepository
import app.tgcloud.drive.integration.telegram.LocalFakeTelegramClientProvider
import app.tgcloud.drive.integration.telegram.TelegramClientProvider
import app.tgcloud.feature.filedetail.FileDetailRepository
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
    fun provideDriveRepository(): DriveRepository = EmptyDriveRepository()

    @Provides
    @Singleton
    fun provideFileDetailRepository(): FileDetailRepository = LocalDemoFileDetailRepository

    @Provides
    @Singleton
    fun provideTransferRepository(): TransferRepository = LocalDemoTransferRepository

    @Provides
    @Singleton
    fun provideTelegramClientProvider(): TelegramClientProvider = LocalFakeTelegramClientProvider()
}
