package app.tgcloud.core.cache.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.tgcloud.core.cache.api.CacheKind

@Entity(tableName = "cache_entries", indices = [Index("kind"), Index("lastAccessMillis")])
public data class CacheEntity(
    @PrimaryKey val key: String,
    val kind: CacheKind,
    val sizeBytes: Long,
    val lastAccessMillis: Long,
    val path: String,
)
