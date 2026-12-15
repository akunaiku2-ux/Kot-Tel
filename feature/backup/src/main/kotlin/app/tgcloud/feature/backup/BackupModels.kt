package app.tgcloud.feature.backup

import androidx.compose.runtime.Immutable

@Immutable
public data class BackupSnapshot(
    public val lastBackupDescription: String?,
    public val isLocalPreview: Boolean,
)

public fun interface BackupRepository {
    public suspend fun getSnapshot(): BackupSnapshot
}

@Immutable
public sealed interface BackupUiState {
    public data object Loading : BackupUiState

    public data object Error : BackupUiState

    public data class Empty(public val snapshot: BackupSnapshot) : BackupUiState

    public data class Content(public val snapshot: BackupSnapshot) : BackupUiState
}
