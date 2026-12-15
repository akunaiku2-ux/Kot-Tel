package app.tgcloud.feature.sync

import androidx.compose.runtime.Immutable

@Immutable
public data class SyncSnapshot(
    public val lastRunDescription: String?,
    public val pendingChangeCount: Int?,
    public val conflictCount: Int?,
    public val isLocalPreview: Boolean,
) {
    init {
        require(pendingChangeCount == null || pendingChangeCount >= 0) { "Pending change count must not be negative." }
        require(conflictCount == null || conflictCount >= 0) { "Conflict count must not be negative." }
    }
}

public fun interface SyncRepository {
    public suspend fun getSnapshot(): SyncSnapshot
}

@Immutable
public sealed interface SyncUiState {
    public data object Loading : SyncUiState

    public data object Error : SyncUiState

    public data class Empty(public val snapshot: SyncSnapshot) : SyncUiState

    public data class Content(public val snapshot: SyncSnapshot) : SyncUiState
}
