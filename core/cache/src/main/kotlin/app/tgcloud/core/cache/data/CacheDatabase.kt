package app.tgcloud.core.cache.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import app.tgcloud.core.cache.api.CacheKind
import kotlinx.coroutines.flow.Flow

@Dao
public interface CacheDao {
    @Query("SELECT * FROM cache_entries ORDER BY lastAccessMillis ASC")
    public fun observeAll(): Flow<List<CacheEntity>>

    @Query("SELECT * FROM cache_entries ORDER BY lastAccessMillis ASC")
    public suspend fun all(): List<CacheEntity>

    @Query("SELECT * FROM cache_entries WHERE `key` = :key LIMIT 1")
    public suspend fun get(key: String): CacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public suspend fun put(entry: CacheEntity)

    @Query("UPDATE cache_entries SET lastAccessMillis = :now WHERE `key` = :key")
    public suspend fun touch(
        key: String,
        now: Long,
    )

    @Query("DELETE FROM cache_entries WHERE `key` = :key")
    public suspend fun delete(key: String): Int

    @Query("DELETE FROM cache_entries WHERE kind = :kind")
    public suspend fun clear(kind: CacheKind): Int
}

@Database(entities = [CacheEntity::class], version = 1, exportSchema = true)
@TypeConverters(CacheConverters::class)
public abstract class CacheDatabase : RoomDatabase() {
    public abstract fun cacheDao(): CacheDao
}

public class CacheConverters {
    @TypeConverter public fun decode(value: String): app.tgcloud.core.cache.api.CacheKind =
        app.tgcloud.core.cache.api.CacheKind
            .valueOf(value)

    @TypeConverter public fun encode(value: app.tgcloud.core.cache.api.CacheKind): String = value.name
}
