package app.tgcloud.core.index

import app.tgcloud.core.model.DriveFile
import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.PartIndex
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.model.TelegramChatId
import app.tgcloud.core.model.TelegramMessageRef

/** Account and Telegram chat namespace for one remote drive index. */
public data class IndexScope(
    public val accountId: TelegramAccountId,
    public val chatId: TelegramChatId,
)

/** Remote message reference and byte identity for one stored file part. */
public data class IndexedPart(
    public val identity: PartIdentity,
    public val plaintextOffsetBytes: Long,
    public val remoteMessage: TelegramMessageRef,
) {
    init {
        require(plaintextOffsetBytes >= 0L) { "Indexed plaintext offset must not be negative." }
    }
}

/** Live file entry with contiguous remote-part metadata. */
public data class DriveIndexEntry(
    public val file: DriveFile,
    public val parts: List<IndexedPart>,
) {
    init {
        require(file.deletedAt == null) { "Deleted files belong in tombstones, not live index entries." }
        var expectedOffset = 0L
        parts.forEachIndexed { index, part ->
            require(part.identity.key.fileId == file.id) { "Indexed part must belong to its file." }
            require(part.identity.key.partIndex == PartIndex(index)) { "Indexed parts must be contiguous and ordered." }
            require(part.identity.encryptionVersion == file.encryptionVersion) {
                "Part encryption version must match its file."
            }
            require(part.plaintextOffsetBytes == expectedOffset) {
                "Indexed parts must cover plaintext without gaps or overlap."
            }
            require(part.identity.plaintextSizeBytes > 0L) { "An indexed part must contain plaintext bytes." }
            require(expectedOffset <= Long.MAX_VALUE - part.identity.plaintextSizeBytes) {
                "Indexed plaintext size overflows Long."
            }
            expectedOffset += part.identity.plaintextSizeBytes
        }
        require(expectedOffset == file.plaintextSizeBytes) {
            "Indexed parts must cover the file's declared plaintext size."
        }
        require(file.plaintextSizeBytes != 0L || parts.isEmpty()) { "An empty file must not have indexed parts." }
    }
}

/** Versioned immutable view of live entries and deletion tombstones. */
public data class DriveIndexSnapshot(
    public val schemaVersion: Int,
    public val revision: Long,
    public val entries: List<DriveIndexEntry>,
    public val tombstones: Set<FileId>,
) {
    init {
        require(schemaVersion > 0) { "Index schema version must be positive." }
        require(revision >= 0L) { "Index revision must not be negative." }
        val entryIds = entries.map { it.file.id }
        require(entryIds.distinct().size == entryIds.size) { "Index entries must have unique file ids." }
        require(entryIds.none { it in tombstones }) { "A file cannot be live and tombstoned in the same snapshot." }
    }
}

/** Compare-and-set outcome for a scoped index replacement. */
public sealed interface IndexWriteResult {
    /** The replacement was committed. */
    public data class Applied(public val snapshot: DriveIndexSnapshot) : IndexWriteResult
    /** The expected revision was stale; [current] is the latest snapshot. */
    public data class Conflict(public val current: DriveIndexSnapshot) : IndexWriteResult
}

/**
 * Versioned compare-and-set boundary for the rebuildable channel index. Implementations must reject
 * entries whose remote message account/chat differs from the requested [IndexScope].
 */
public interface DriveIndexStore {
    public suspend fun load(scope: IndexScope): DriveIndexSnapshot

    /** [replacement.revision] must equal [expectedRevision] + 1. */
    public suspend fun compareAndSet(
        scope: IndexScope,
        expectedRevision: Long,
        replacement: DriveIndexSnapshot,
    ): IndexWriteResult
}
