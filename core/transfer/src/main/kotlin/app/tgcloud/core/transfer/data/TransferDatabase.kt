package app.tgcloud.core.transfer.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import app.tgcloud.core.transfer.api.JobKind
import app.tgcloud.core.transfer.api.JobPriority
import app.tgcloud.core.transfer.api.JobState

@Database(entities = [TransferJobEntity::class, JobPartEntity::class], version = 1, exportSchema = true)
@TypeConverters(TransferConverters::class)
public abstract class TransferDatabase : RoomDatabase() {
    public abstract fun transferDao(): TransferDao
}

public class TransferConverters {
    @TypeConverter public fun state(value: String): JobState = JobState.valueOf(value)

    @TypeConverter public fun state(value: JobState): String = value.name

    @TypeConverter public fun kind(value: String): JobKind = JobKind.valueOf(value)

    @TypeConverter public fun kind(value: JobKind): String = value.name

    @TypeConverter public fun priority(value: String): JobPriority = JobPriority.valueOf(value)

    @TypeConverter public fun priority(value: JobPriority): String = value.name
}
