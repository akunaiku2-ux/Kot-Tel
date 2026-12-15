package app.tgcloud.core.cache.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import app.tgcloud.core.cache.algorithm.LruIndex
import app.tgcloud.core.cache.api.CacheController
import app.tgcloud.core.cache.api.CacheHandle
import app.tgcloud.core.cache.api.CacheKind
import app.tgcloud.core.cache.api.CacheManager
import app.tgcloud.core.cache.api.CacheUsage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import app.tgcloud.core.cache.algorithm.CacheEntry as AlgorithmEntry

@Singleton
public class CacheStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val dao: CacheDao,
    ) : CacheManager,
        CacheController {
        private val mutex = Mutex()

        @Volatile private var maxBytes: Long = DEFAULT_LIMIT
        private val active = HashMap<String, Int>()
        private val root: File get() = File(context.cacheDir, "tgcloud-b-cache")

        override suspend fun open(
            key: String,
            kind: CacheKind,
        ): CacheHandle? =
            mutex.withLock {
                val entry = dao.get(stableKey(key, kind)) ?: return@withLock null
                val file = File(entry.path)
                if (!file.isFile || file.length() != entry.sizeBytes) {
                    dao.delete(entry.key)
                    file.delete()
                    return@withLock null
                }
                dao.touch(entry.key, System.currentTimeMillis())
                active[entry.key] = (active[entry.key] ?: 0) + 1
                CacheHandle(entry.key, entry.kind, entry.path, entry.sizeBytes)
            }

        override suspend fun put(
            key: String,
            kind: CacheKind,
            bytes: ByteArray,
        ): CacheHandle =
            mutex.withLock {
                require(bytes.size.toLong() <= maxBytes) { "Cache entry exceeds configured cache limit" }
                val stable = stableKey(key, kind)
                root.mkdirs()
                val file = File(root, stable)
                val temp = File(root, "$stable.tmp")
                temp.outputStream().buffered().use { it.write(bytes) }
                if (!temp.renameTo(file)) {
                    temp.delete()
                    error("Unable to atomically publish cache entry")
                }
                dao.put(CacheEntity(stable, kind, file.length(), System.currentTimeMillis(), file.absolutePath))
                active[stable] = (active[stable] ?: 0) + 1
                enforceLimitLocked()
                CacheHandle(stable, kind, file.absolutePath, file.length())
            }

        override suspend fun release(handle: CacheHandle): Unit =
            mutex.withLock {
                val count = active[handle.key] ?: return@withLock
                if (count <= 1) active.remove(handle.key) else active[handle.key] = count - 1
                enforceLimitLocked()
            }

        override suspend fun enforceLimit(): Unit = mutex.withLock { enforceLimitLocked() }

        private suspend fun enforceLimitLocked() {
            val entries = dao.all()
            val planner =
                LruIndex(entries.map { AlgorithmEntry(it.key, it.sizeBytes, it.lastAccessMillis, active[it.key] ?: 0) })
            val plan = planner.planEviction(maxBytes)
            plan.removedKeys.forEach { key ->
                val entry = entries.firstOrNull { it.key == key } ?: return@forEach
                File(entry.path).delete()
                dao.delete(key)
            }
        }

        override fun usage(): Flow<CacheUsage> =
            dao.observeAll().map { entries ->
                val byKind =
                    entries.groupBy { it.kind }.mapValues { (_, values) ->
                        values.fold(0L) { total, entry -> total.saturatingAdd(entry.sizeBytes) }
                    }
                val total = entries.fold(0L) { sum, entry -> sum.saturatingAdd(entry.sizeBytes) }
                CacheUsage(total, maxBytes, byKind)
            }

        override suspend fun setLimit(maxBytes: Long) {
            require(maxBytes >= 0L)
            this.maxBytes = maxBytes
            enforceLimit()
        }

        override suspend fun clear(kind: CacheKind): Long =
            mutex.withLock {
                val toRemove = dao.all().filter { it.kind == kind && (active[it.key] ?: 0) == 0 }
                toRemove.forEach {
                    File(it.path).delete()
                    dao.delete(it.key)
                }
                toRemove.sumOf { it.sizeBytes }
            }

        override suspend fun thumbnail(
            fileId: String,
            mimeType: String,
            source: ByteArray?,
        ): ByteArray? {
            if (source == null || source.isEmpty()) return null
            val key = "thumbnail:$fileId:$mimeType"
            open(key, CacheKind.THUMBNAIL)?.let { handle ->
                return try {
                    File(handle.path).readBytes()
                } finally {
                    release(handle)
                }
            }
            val thumb =
                if (mimeType.startsWith("image/", ignoreCase = true)) {
                    createImageThumbnail(source)
                } else {
                    source
                        .takeIf { it.size <= MAX_THUMBNAIL_BYTES }
                }
            if (thumb == null) return null
            val handle = put(key, CacheKind.THUMBNAIL, thumb)
            release(handle)
            return thumb
        }

        private fun createImageThumbnail(source: ByteArray): ByteArray? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(source, 0, source.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / sample > THUMBNAIL_EDGE * 2 ||
                bounds.outHeight / sample > THUMBNAIL_EDGE * 2
            ) {
                sample *= 2
            }
            val bitmap =
                BitmapFactory.decodeByteArray(
                    source,
                    0,
                    source.size,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )
                    ?: return null
            return try {
                val scale = minOf(1f, THUMBNAIL_EDGE.toFloat() / maxOf(bitmap.width, bitmap.height))
                val resized =
                    if (scale <
                        1f
                    ) {
                        Bitmap
                            .createScaledBitmap(
                                bitmap,
                                (bitmap.width * scale).toInt().coerceAtLeast(1),
                                (bitmap.height * scale).toInt().coerceAtLeast(1),
                                true,
                            )
                    } else {
                        bitmap
                    }
                ByteArrayOutputStream().use { output ->
                    resized.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
                    if (resized !== bitmap) resized.recycle()
                    output.toByteArray()
                }
            } finally {
                bitmap.recycle()
            }
        }

        private fun stableKey(
            key: String,
            kind: CacheKind,
        ): String =
            MessageDigest
                .getInstance("SHA-256")
                .digest("${kind.name}:$key".toByteArray())
                .joinToString("") { "%02x".format(it) }

        private companion object {
            const val DEFAULT_LIMIT: Long =
                256L * 1024L * 1024L
            const val THUMBNAIL_EDGE = 256
            const val JPEG_QUALITY = 82
            const val MAX_THUMBNAIL_BYTES = 2 * 1024 * 1024
        }
    }

private fun Long.saturatingAdd(value: Long): Long {
    val nonNegative = value.coerceAtLeast(0L)
    return if (Long.MAX_VALUE - this < nonNegative) Long.MAX_VALUE else this + nonNegative
}
