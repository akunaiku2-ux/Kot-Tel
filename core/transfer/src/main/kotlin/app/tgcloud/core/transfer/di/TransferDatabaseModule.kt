package app.tgcloud.core.transfer.di

import android.content.Context
import androidx.room.Room
import app.tgcloud.core.transfer.api.TransferClock
import app.tgcloud.core.transfer.data.TransferDao
import app.tgcloud.core.transfer.data.TransferDatabase
import app.tgcloud.core.transfer.data.TRANSFER_DATABASE_MIGRATION_1_2
import app.tgcloud.core.transfer.data.TRANSFER_DATABASE_MIGRATION_2_3
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
public object TransferDatabaseModule {
    @Provides
    @Singleton
    public fun provideTransferDatabase(
        @ApplicationContext context: Context,
    ): TransferDatabase =
        Room
            .databaseBuilder(context, TransferDatabase::class.java, "transfer.db")
            .addMigrations(TRANSFER_DATABASE_MIGRATION_1_2, TRANSFER_DATABASE_MIGRATION_2_3)
            .build()

    @Provides
    public fun provideTransferDao(database: TransferDatabase): TransferDao = database.transferDao()

    @Provides
    @Singleton
    public fun provideTransferClock(): TransferClock =
        object : TransferClock {
            override fun nowMillis(): Long = System.currentTimeMillis()
        }
}
