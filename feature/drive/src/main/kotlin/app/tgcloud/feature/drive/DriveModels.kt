package app.tgcloud.feature.drive

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.Flow

@Immutable
public data class DriveFileUi(
    public val id: String,
    public val name: String,
    public val detail: String,
    public val thumbnailUrl: String? = null,
)

public fun interface DriveRepository {
    public fun observeFiles(): Flow<List<DriveFileUi>>
}

@Immutable
public data class DriveUiState(
    public val isLoading: Boolean = true,
    public val hasError: Boolean = false,
    public val query: String = "",
    public val files: List<DriveFileUi> = emptyList(),
)
