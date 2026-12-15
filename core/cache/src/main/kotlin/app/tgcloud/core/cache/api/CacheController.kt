package app.tgcloud.core.cache.api

import kotlinx.coroutines.flow.Flow

public enum class CacheKind { STREAM, THUMBNAIL, FILE, TEMP, TDLIB }

public data class CacheUsage(
    val totalBytes: Long,
    val limitBytes: Long,
    val byKind: Map<CacheKind, Long>,
)

public data class CacheHandle(
    val key: String,
    val kind: CacheKind,
    val path: String,
    val sizeBytes: Long,
)

public interface CacheManager {
    public suspend fun open(
        key: String,
        kind: CacheKind,
    ): CacheHandle?

    public suspend fun put(
        key: String,
        kind: CacheKind,
        bytes: ByteArray,
    ): CacheHandle

    public suspend fun release(handle: CacheHandle)

    public suspend fun enforceLimit()
}

public interface CacheController {
    public fun usage(): Flow<CacheUsage>

    public suspend fun setLimit(maxBytes: Long)

    public suspend fun clear(kind: CacheKind): Long

    public suspend fun thumbnail(
        fileId: String,
        mimeType: String,
        source: ByteArray?,
    ): ByteArray?
}
