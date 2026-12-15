package app.tgcloud.feature.cache

import androidx.compose.runtime.Immutable

@Immutable
public data class CacheCategory(
    public val id: String,
    public val name: String,
    public val description: String,
    public val sizeDescription: String,
)

@Immutable
public data class CacheSnapshot(
    public val categories: List<CacheCategory>,
    public val isLocalPreview: Boolean,
    public val canClear: Boolean,
)

public fun interface CacheRepository {
    public suspend fun getSnapshot(): CacheSnapshot
}

@Immutable
public sealed interface CacheUiState {
    public data object Loading : CacheUiState

    public data object Error : CacheUiState

    public data class Empty(public val snapshot: CacheSnapshot) : CacheUiState

    public data class Content(public val snapshot: CacheSnapshot) : CacheUiState
}
