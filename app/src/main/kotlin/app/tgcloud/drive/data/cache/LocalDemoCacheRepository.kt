package app.tgcloud.drive.data.cache

import app.tgcloud.feature.cache.CacheRepository
import app.tgcloud.feature.cache.CacheSnapshot

/** Reports no cache measurements and performs no storage operations. */
internal object LocalDemoCacheRepository : CacheRepository {
    override suspend fun getSnapshot(): CacheSnapshot = CacheSnapshot(
        categories = emptyList(),
        isLocalPreview = true,
        canClear = false,
    )
}
