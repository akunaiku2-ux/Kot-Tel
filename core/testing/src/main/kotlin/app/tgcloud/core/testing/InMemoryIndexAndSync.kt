package app.tgcloud.core.testing

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.throwIfCancellationRequested
import app.tgcloud.core.index.DriveIndexSnapshot
import app.tgcloud.core.index.DriveIndexStore
import app.tgcloud.core.index.IndexScope
import app.tgcloud.core.index.IndexWriteResult
import app.tgcloud.core.sync.SyncCheckpoint
import app.tgcloud.core.sync.SyncCheckpointStore
import app.tgcloud.core.sync.SyncCoordinator
import app.tgcloud.core.sync.SyncResult

/** In-memory compare-and-set fake; each scope starts with an empty schema-v1 snapshot. */
public class InMemoryDriveIndexStore : DriveIndexStore {
    private val lock: Any = Any()
    private val snapshots: MutableMap<IndexScope, DriveIndexSnapshot> = linkedMapOf()

    override suspend fun load(scope: IndexScope): DriveIndexSnapshot = synchronized(lock) {
        snapshots.getOrPut(scope) {
            DriveIndexSnapshot(schemaVersion = 1, revision = 0L, entries = emptyList(), tombstones = emptySet())
        }
    }

    override suspend fun compareAndSet(
        scope: IndexScope,
        expectedRevision: Long,
        replacement: DriveIndexSnapshot,
    ): IndexWriteResult = synchronized(lock) {
        require(expectedRevision >= 0L) { "Expected revision must not be negative." }
        require(expectedRevision < Long.MAX_VALUE) { "Expected revision cannot be incremented." }
        require(replacement.revision == expectedRevision + 1L) {
            "Replacement revision must be exactly one greater than the expected revision."
        }
        replacement.entries.flatMap { it.parts }.forEach { indexedPart ->
            require(indexedPart.remoteMessage.accountId == scope.accountId) {
                "Indexed message must belong to the scoped Telegram account."
            }
            require(indexedPart.remoteMessage.chatId == scope.chatId) {
                "Indexed message must belong to the scoped Telegram chat."
            }
        }
        val current = snapshots.getOrPut(scope) {
            DriveIndexSnapshot(schemaVersion = 1, revision = 0L, entries = emptyList(), tombstones = emptySet())
        }
        if (current.revision != expectedRevision) {
            return@synchronized IndexWriteResult.Conflict(current)
        }
        snapshots[scope] = replacement
        IndexWriteResult.Applied(replacement)
    }
}

/** Deterministic in-memory fake for synchronization checkpoints. */
public class InMemorySyncCheckpointStore : SyncCheckpointStore {
    private val lock: Any = Any()
    private val checkpoints: MutableMap<IndexScope, SyncCheckpoint> = linkedMapOf()

    override suspend fun get(scope: IndexScope): SyncCheckpoint? = synchronized(lock) {
        checkpoints[scope]
    }

    override suspend fun put(checkpoint: SyncCheckpoint): Unit {
        synchronized(lock) { checkpoints[checkpoint.scope] = checkpoint }
    }

    override suspend fun clear(scope: IndexScope): Unit {
        synchronized(lock) { checkpoints.remove(scope) }
    }
}

/** Queueable deterministic result fake; no network, merge, or conflict policy is implemented. */
public class FakeSyncCoordinator : SyncCoordinator {
    private val lock: Any = Any()
    private val results: MutableMap<IndexScope, MutableList<SyncResult>> = linkedMapOf()

    public fun enqueue(scope: IndexScope, result: SyncResult): Unit {
        synchronized(lock) {
            results.getOrPut(scope) { mutableListOf() }.add(result)
        }
    }

    override suspend fun synchronize(scope: IndexScope, cancellation: CancellationSignal): SyncResult {
        cancellation.throwIfCancellationRequested()
        return synchronized(lock) {
            val queue = results[scope]
            require(!queue.isNullOrEmpty()) { "No fake sync result has been queued for this scope." }
            queue.removeAt(0)
        }
    }
}
