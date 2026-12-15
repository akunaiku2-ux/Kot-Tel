package app.tgcloud.core.sync

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.index.IndexScope
import java.time.Instant

/** Durable cursor for the local/remote revisions of one sync scope. */
public data class SyncCheckpoint(
    public val scope: IndexScope,
    public val localRevision: Long,
    public val remoteRevision: Long,
    public val recordedAt: Instant,
) {
    init {
        require(localRevision >= 0L) { "Local revision must not be negative." }
        require(remoteRevision >= 0L) { "Remote revision must not be negative." }
    }
}

/** Persistence boundary for resumable index synchronization checkpoints. */
public interface SyncCheckpointStore {
    public suspend fun get(scope: IndexScope): SyncCheckpoint?

    public suspend fun put(checkpoint: SyncCheckpoint): Unit

    public suspend fun clear(scope: IndexScope): Unit
}

/** Completion class for one synchronization attempt. */
public enum class SyncStatus {
    COMPLETED,
    PARTIAL,
    CANCELLED,
}

/** Sanitized summary of one synchronization attempt. */
public data class SyncResult(
    public val status: SyncStatus,
    public val uploadedEntryCount: Int,
    public val downloadedEntryCount: Int,
    public val tombstoneCount: Int,
    public val conflictCount: Int,
    public val checkpoint: SyncCheckpoint?,
) {
    init {
        require(uploadedEntryCount >= 0) { "Uploaded entry count must not be negative." }
        require(downloadedEntryCount >= 0) { "Downloaded entry count must not be negative." }
        require(tombstoneCount >= 0) { "Tombstone count must not be negative." }
        require(conflictCount >= 0) { "Conflict count must not be negative." }
    }
}

/** Orchestrates synchronization for one index scope. */
public interface SyncCoordinator {
    public suspend fun synchronize(
        scope: IndexScope,
        cancellation: CancellationSignal,
    ): SyncResult
}
