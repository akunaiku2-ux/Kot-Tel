package app.tgcloud.core.backup.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.tgcloud.core.backup.api.BackupRule
import app.tgcloud.core.backup.api.BackupRun
import app.tgcloud.core.backup.api.FolderLayout
import kotlinx.coroutines.flow.Flow

@androidx.room.Entity(tableName = "backup_rules")
public data class BackupRuleEntity(
    @androidx.room.PrimaryKey val id: String,
    val sourceUri: String,
    val destFolderId: String,
    val includeGlobs: String,
    val excludeGlobs: String,
    val wifiOnly: Boolean,
    val chargingOnly: Boolean,
    val periodicHours: Int,
    val keepVersions: Int,
    val folderLayout: FolderLayout,
    val enabled: Boolean,
)

@androidx.room.Entity(
    tableName = "backup_runs",
    indices = [androidx.room.Index("ruleId"), androidx.room.Index("startedAt")],
)
public data class BackupRunEntity(
    @androidx.room.PrimaryKey val id: String,
    val ruleId: String,
    val startedAt: Long,
    val finishedAt: Long?,
    val added: Int,
    val changed: Int,
    val unchanged: Int,
    val deleted: Int,
    val bytes: Long,
    val error: String?,
)

@androidx.room.Entity(
    tableName = "backup_entries",
    primaryKeys = ["ruleId", "relativePath"],
    indices = [androidx.room.Index("sha256")],
)
public data class BackupEntryEntity(
    val ruleId: String,
    val relativePath: String,
    val uri: String,
    val sizeBytes: Long,
    val modifiedAtMillis: Long,
    val sha256: String,
    val remoteFileId: String?,
    val lastSeenAtMillis: Long,
    @androidx.room.ColumnInfo(defaultValue = "''") val destinationFolderId: String = "",
)

@androidx.room.Entity(tableName = "backup_pending", primaryKeys = ["ruleId", "relativePath"])
public data class BackupPendingEntity(
    val ruleId: String,
    val relativePath: String,
    val destinationFolderId: String,
    val uri: String,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val modifiedAtMillis: Long,
    val sha256: String,
    val transferJobId: String?,
    val attempt: Int,
)

@Dao
public interface BackupDao {
    @Query("SELECT * FROM backup_rules ORDER BY id")
    public fun observeRules(): Flow<List<BackupRuleEntity>>

    @Query("SELECT * FROM backup_rules WHERE id = :id LIMIT 1")
    public suspend fun rule(id: String): BackupRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun putRule(rule: BackupRuleEntity)

    @Query("DELETE FROM backup_rules WHERE id = :id")
    public suspend fun deleteRule(id: String): Int

    @Query("SELECT * FROM backup_runs ORDER BY startedAt DESC")
    public fun observeRuns(): Flow<List<BackupRunEntity>>

    @Query("SELECT * FROM backup_runs WHERE id = :id LIMIT 1")
    public suspend fun run(id: String): BackupRunEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun putRun(run: BackupRunEntity)

    @Query("SELECT * FROM backup_entries WHERE ruleId = :ruleId")
    public suspend fun entries(ruleId: String): List<BackupEntryEntity>

    @Query("DELETE FROM backup_entries WHERE ruleId = :ruleId AND relativePath = :relativePath")
    public suspend fun deleteEntry(ruleId: String, relativePath: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun putEntry(entry: BackupEntryEntity)

    @Query("SELECT * FROM backup_pending WHERE ruleId = :ruleId")
    public suspend fun pendingEntries(ruleId: String): List<BackupPendingEntity>

    @Query("SELECT * FROM backup_pending WHERE ruleId = :ruleId AND relativePath = :relativePath LIMIT 1")
    public suspend fun pending(ruleId: String, relativePath: String): BackupPendingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun putPending(entry: BackupPendingEntity)

    @Query("DELETE FROM backup_pending WHERE ruleId = :ruleId AND relativePath = :relativePath")
    public suspend fun deletePending(ruleId: String, relativePath: String): Int
}

@Database(
    entities = [BackupRuleEntity::class, BackupRunEntity::class, BackupEntryEntity::class, BackupPendingEntity::class],
    version = 2,
    exportSchema = true,
)
@TypeConverters(BackupConverters::class)
public abstract class BackupDatabase : RoomDatabase() {
    public abstract fun backupDao(): BackupDao
}

internal val BACKUP_DATABASE_MIGRATION_1_2: Migration =
    object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL("ALTER TABLE backup_entries ADD COLUMN destinationFolderId TEXT NOT NULL DEFAULT ''")
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS `backup_pending` (" +
                    "`ruleId` TEXT NOT NULL, `relativePath` TEXT NOT NULL, `destinationFolderId` TEXT NOT NULL, " +
                    "`uri` TEXT NOT NULL, " +
                    "`displayName` TEXT NOT NULL, `mimeType` TEXT, `sizeBytes` INTEGER NOT NULL, " +
                    "`modifiedAtMillis` INTEGER NOT NULL, `sha256` TEXT NOT NULL, `transferJobId` TEXT, " +
                    "`attempt` INTEGER NOT NULL, PRIMARY KEY(`ruleId`, `relativePath`))",
            )
        }
    }

public class BackupConverters {
    @TypeConverter public fun decode(value: String): FolderLayout = FolderLayout.valueOf(value)

    @TypeConverter public fun encode(value: FolderLayout): String = value.name
}

internal fun BackupRuleEntity.toApi(): BackupRule = BackupRule(
    id,
    sourceUri,
    destFolderId,
    includeGlobs.decodeList(),
    excludeGlobs.decodeList(),
    wifiOnly,
    chargingOnly,
    periodicHours,
    keepVersions,
    folderLayout,
    enabled,
)

internal fun BackupRunEntity.toApi(): BackupRun =
    BackupRun(id, ruleId, startedAt, finishedAt, added, changed, unchanged, deleted, bytes, error)

internal fun BackupRule.toEntity(): BackupRuleEntity = BackupRuleEntity(
    id,
    sourceUri,
    destFolderId,
    includeGlobs.encodeList(),
    excludeGlobs.encodeList(),
    wifiOnly,
    chargingOnly,
    periodicHours,
    keepVersions,
    folderLayout,
    enabled,
)

private fun List<String>.encodeList(): String = joinToString("\u001f")

private fun String.decodeList(): List<String> = if (isEmpty()) emptyList() else split("\u001f")
