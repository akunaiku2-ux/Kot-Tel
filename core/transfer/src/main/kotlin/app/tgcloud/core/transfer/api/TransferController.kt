package app.tgcloud.core.transfer.api

import kotlinx.coroutines.flow.Flow

public enum class JobKind { UPLOAD, DOWNLOAD, FETCH, TORRENT, BACKUP, RESTORE }

public enum class JobState {
    QUEUED,
    PREPARING,
    RUNNING,
    PAUSED,
    WAITING_COOLDOWN,
    WAITING_NETWORK,
    VERIFYING,
    COMPLETED,
    FAILED,
    CANCELLED,
}

public enum class JobPriority { LOW, NORMAL, HIGH, USER_INITIATED }

public data class UploadRequest(
    val sourceUri: String,
    val displayName: String,
    val mimeType: String? = null,
    val destFolderId: String,
    val priority: JobPriority = JobPriority.NORMAL,
    val wifiOnly: Boolean = true,
    val encrypt: Boolean = true,
    val idempotencyKey: String? = null,
)

public data class DownloadRequest(
    val fileId: String,
    val displayName: String,
    val destUri: String? = null,
    val destFolderId: String? = null,
    val priority: JobPriority = JobPriority.NORMAL,
    val wifiOnly: Boolean = true,
)

public data class JobUi(
    val id: String,
    val kind: JobKind,
    val state: JobState,
    val priority: JobPriority,
    val displayName: String,
    val progressBytes: Long,
    val totalBytes: Long,
    val partsDone: Int,
    val partsTotal: Int,
    val error: String?,
    val resumeAtMillis: Long?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val remoteId: String? = null,
)

public data class EngineState(
    val running: Int,
    val queued: Int,
    val coolingUntilMillis: Long?,
    val wifiOnly: Boolean,
)

public data class TransferFetchRequest(
    val url: String,
    val destFolderId: String,
    val displayName: String? = null,
    val wifiOnly: Boolean = true,
    val maxBytes: Long = 2L * 1024L * 1024L * 1024L,
)

public interface TransferController {
    public suspend fun enqueueUpload(request: UploadRequest): String

    public suspend fun enqueueDownload(request: DownloadRequest): String

    public suspend fun enqueueFetch(request: TransferFetchRequest): String

    public suspend fun pause(jobId: String): Boolean

    public suspend fun resume(jobId: String): Boolean

    public suspend fun cancel(jobId: String): Boolean

    public suspend fun setPriority(
        jobId: String,
        priority: JobPriority,
    ): Boolean

    public fun observeJobs(): Flow<List<JobUi>>

    public fun observeJob(jobId: String): Flow<JobUi?>

    public fun engineState(): Flow<EngineState>
}

public interface TransferClock {
    public fun nowMillis(): Long
}
