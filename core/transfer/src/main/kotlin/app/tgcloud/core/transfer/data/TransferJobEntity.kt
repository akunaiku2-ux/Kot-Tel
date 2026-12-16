package app.tgcloud.core.transfer.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import app.tgcloud.core.transfer.api.JobKind
import app.tgcloud.core.transfer.api.JobPriority
import app.tgcloud.core.transfer.api.JobState

@Entity(
    tableName = "jobs",
    indices = [Index("state"), Index("createdAtMillis"), Index(value = ["idempotencyKey"], unique = true)],
)
public data class TransferJobEntity(
    @PrimaryKey val id: String,
    val kind: JobKind,
    val state: JobState,
    val priority: JobPriority,
    val source: String,
    val displayName: String,
    val destinationFolderId: String?,
    val destinationUri: String?,
    val maxBytes: Long?,
    val wifiOnly: Boolean,
    val progressBytes: Long,
    val totalBytes: Long,
    val partsDone: Int,
    val partsTotal: Int,
    val error: String?,
    val resumeAtMillis: Long?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val attempt: Int = 0,
    val remoteId: String? = null,
    val idempotencyKey: String? = null,
)

@Entity(tableName = "job_parts", primaryKeys = ["jobId", "partIndex"], indices = [Index("state")])
public data class JobPartEntity(
    val jobId: String,
    val partIndex: Int,
    val state: String,
    val attempts: Int,
    val lastError: String?,
    val remoteId: String?,
    val sha256: String?,
)
