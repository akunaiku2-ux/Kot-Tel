package app.tgcloud.core.backup.di

import android.content.Context
import androidx.room.Room
import app.tgcloud.core.backup.api.BackupClock
import app.tgcloud.core.backup.api.BackupController
import app.tgcloud.core.backup.data.BackupControllerImpl
import app.tgcloud.core.backup.data.BackupDao
import app.tgcloud.core.backup.data.BackupDatabase
import app.tgcloud.core.backup.data.BACKUP_DATABASE_MIGRATION_1_2
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
public object BackupModule {
    @Provides
    @Singleton
    public fun database(@ApplicationContext context: Context): BackupDatabase =
        Room
            .databaseBuilder(context, BackupDatabase::class.java, "backup.db")
            .addMigrations(BACKUP_DATABASE_MIGRATION_1_2)
            .build()

    @Provides
    public fun dao(database: BackupDatabase): BackupDao = database.backupDao()

    @Provides
    @Singleton
    public fun clock(): BackupClock = object : BackupClock {
        override fun nowMillis(): Long = System.currentTimeMillis()
    }

    @Provides
    @Singleton
    public fun controller(
        @ApplicationContext context: Context,
        dao: BackupDao,
        transfers: app.tgcloud.core.transfer.api.TransferController,
        clock: BackupClock,
    ): BackupController = BackupControllerImpl(context, dao, transfers, clock)
}
