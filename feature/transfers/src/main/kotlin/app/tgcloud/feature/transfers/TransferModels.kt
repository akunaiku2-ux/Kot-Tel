package app.tgcloud.feature.transfers

import androidx.compose.runtime.Immutable

public enum class TransferDirection {
    DOWNLOAD,
    UPLOAD,
}

public enum class TransferStatus {
    QUEUED,
    RUNNING,
    COOLING_DOWN,
    PAUSED,
    COMPLETED,
    FAILED,
}

@Immutable
public data class TransferQueueItem(
    val id: String,
    val fileName: String,
    val direction: TransferDirection,
    val status: TransferStatus,
    val progressFraction: Float?,
    val progressDescription: String,
    val cooldownSecondsRemaining: Int? = null,
)

@Immutable
public data class TransferQueueSnapshot(
    val items: List<TransferQueueItem>,
    val isLocalPreview: Boolean,
)

public fun interface TransferRepository {
    public suspend fun getQueue(): TransferQueueSnapshot
}

@Immutable
public sealed interface TransferUiState {
    public data object Loading : TransferUiState

    public data object Empty : TransferUiState

    public data object Error : TransferUiState

    public data class Content(val queue: TransferQueueSnapshot) : TransferUiState
}
