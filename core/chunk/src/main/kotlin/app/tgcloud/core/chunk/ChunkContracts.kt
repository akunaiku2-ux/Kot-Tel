package app.tgcloud.core.chunk

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.PartIndex

/** Maps a logical part to its offset in the original plaintext file. */
public data class ChunkLayout(
    public val identity: PartIdentity,
    public val plaintextOffsetBytes: Long,
) {
    init {
        require(plaintextOffsetBytes >= 0L) { "Plaintext offset must not be negative." }
    }
}

/** Versioned manifest whose part metadata keeps plaintext and stored sizes distinct. */
public data class ChunkManifest(
    public val schemaVersion: Int,
    public val fileId: FileId,
    public val plaintextSizeBytes: Long,
    public val encryptionVersion: String,
    public val parts: List<ChunkLayout>,
) {
    init {
        require(schemaVersion > 0) { "Manifest schema version must be positive." }
        require(plaintextSizeBytes >= 0L) { "Plaintext file size must not be negative." }
        require(encryptionVersion.isNotBlank()) { "Encryption version must not be blank." }

        var nextOffset = 0L
        parts.forEachIndexed { index, part ->
            require(part.identity.key.fileId == fileId) { "Every part must belong to this file." }
            require(part.identity.key.partIndex == PartIndex(index)) {
                "Manifest parts must be contiguous and ordered from index zero."
            }
            require(part.identity.encryptionVersion == encryptionVersion) {
                "Part encryption version must match the manifest."
            }
            require(part.identity.plaintextSizeBytes > 0L) { "A manifest part must contain plaintext bytes." }
            require(part.plaintextOffsetBytes == nextOffset) {
                "Manifest parts must cover plaintext without gaps or overlap."
            }
            require(nextOffset <= Long.MAX_VALUE - part.identity.plaintextSizeBytes) {
                "Manifest plaintext size overflows Long."
            }
            nextOffset += part.identity.plaintextSizeBytes
        }
        require(nextOffset == plaintextSizeBytes) { "Manifest parts must cover the declared plaintext size." }
        require(plaintextSizeBytes != 0L || parts.isEmpty()) { "An empty file must not contain parts." }
    }
}

/** Reads decrypted file bytes at arbitrary plaintext offsets; ranges are half-open. */
public interface ChunkReader {
    public val manifest: ChunkManifest

    /** Returns exactly [range.lengthBytes] bytes; callers should request bounded ranges. */
    public suspend fun readPlaintext(
        range: ByteRange,
        cancellation: CancellationSignal,
    ): ByteArray
}
