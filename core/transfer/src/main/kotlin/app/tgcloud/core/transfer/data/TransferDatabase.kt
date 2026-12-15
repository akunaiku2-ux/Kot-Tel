package app.tgcloud.core.transfer.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.tgcloud.core.transfer.api.JobKind
import app.tgcloud.core.transfer.api.JobPriority
import app.tgcloud.core.transfer.api.JobState

@Database(entities = [TransferJobEntity::class, JobPartEntity::class], version = 3, exportSchema = true)
@TypeConverters(TransferConverters::class)
public abstract class TransferDatabase : RoomDatabase() {
    public abstract fun transferDao(): TransferDao
}

internal val TRANSFER_DATABASE_MIGRATION_1_2: Migration =
    object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE jobs ADD COLUMN remoteId TEXT")
        }
    }

internal val TRANSFER_DATABASE_MIGRATION_2_3: Migration =
    object : Migration(2, 3) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE jobs ADD COLUMN idempotencyKey TEXT")
            database.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_jobs_idempotencyKey ON jobs (idempotencyKey)",
            )
        }
    }

public class TransferConverters {
    @TypeConverter public fun state(value: String): JobState = JobState.valueOf(value)

    @TypeConverter public fun state(value: JobState): String = value.name

    @TypeConverter public fun kind(value: String): JobKind = JobKind.valueOf(value)

    @TypeConverter public fun kind(value: JobKind): String = value.name

    @TypeConverter public fun priority(value: String): JobPriority = JobPriority.valueOf(value)

    @TypeConverter public fun priority(value: JobPriority): String = value.name
}
