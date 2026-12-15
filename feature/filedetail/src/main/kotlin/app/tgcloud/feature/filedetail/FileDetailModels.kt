package app.tgcloud.feature.filedetail

import androidx.compose.runtime.Immutable

@Immutable
public data class FileDetail(
    val name: String,
    val contentType: String,
    val sizeDescription: String,
    val modifiedDescription: String,
    val locationDescription: String,
    val versionDescription: String,
    val isPlayable: Boolean = false,
    val actionsAvailable: Boolean = false,
    val isLocalPreview: Boolean = false,
)

public fun interface FileDetailRepository {
    public suspend fun getFile(fileId: String): FileDetail?
}

@Immutable
public sealed interface FileDetailUiState {
    public data object Loading : FileDetailUiState

    public data object Missing : FileDetailUiState

    public data object Error : FileDetailUiState

    public data class Content(val file: FileDetail) : FileDetailUiState
}

@Immutable
public data class FileDetailActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onDownload: () -> Unit,
    val onShare: () -> Unit,
    val onPlay: () -> Unit,
    val onDelete: () -> Unit,
)
