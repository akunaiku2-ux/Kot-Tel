package app.tgcloud.core.security

import app.tgcloud.core.chunk.ChunkLayout
import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.RandomAccessByteSource
import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.PartIndex

@JvmInline
public value class FileKeyReference(public val opaqueId: String) {
    init {
        require(opaqueId.isNotBlank()) { "File key reference must not be blank." }
    }
}

public data class ChunkContext(
    public val fileId: FileId,
    public val partIndex: PartIndex,
    public val plaintextOffsetBytes: Long,
) {
    init {
        require(plaintextOffsetBytes >= 0L) { "Plaintext offset must not be negative." }
    }
}

public data class EncryptedChunk(
    public val layout: ChunkLayout,
    public val storedBytes: RandomAccessByteSource,
) {
    init {
        require(storedBytes.sizeBytes == layout.identity.storedSizeBytes) {
            "Stored source length must match the part's stored size."
        }
    }
}

/** Opaque file-key lifecycle; key bytes must never cross this contract or be logged. */
public interface FileKeyStore {
    public suspend fun create(fileId: FileId): FileKeyReference

    public suspend fun get(fileId: FileId): FileKeyReference?

    public suspend fun delete(fileId: FileId): Unit: Unit
}

/**
 * Binding-neutral authenticated chunk codec. Implementations define their versioned framing and
 * must authenticate every frame covering a requested range before returning plaintext.
 */
public interface ChunkCryptor {
    public val encryptionVersion: String

    /** Returns the exact stored byte count for a plaintext chunk of this size. */
    public fun storedSizeFor(plaintextSizeBytes: Long): Long

    public suspend fun encrypt(
        context: ChunkContext,
        key: FileKeyReference,
        plaintext: RandomAccessByteSource,
        cancellation: CancellationSignal,
    ): EncryptedChunk

    /** [range] is local to this part's plaintext, not the whole file. */
    public suspend fun decryptRange(
        context: ChunkContext,
        key: FileKeyReference,
        layout: ChunkLayout,
        storedBytes: RandomAccessByteSource,
        range: ByteRange,
        cancellation: CancellationSignal,
    ): ByteArray
}
