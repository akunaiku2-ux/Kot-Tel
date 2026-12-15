package app.tgcloud.core.testing

import app.tgcloud.core.chunk.ChunkLayout
import app.tgcloud.core.chunk.ChunkManifest
import app.tgcloud.core.chunk.ChunkReader
import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.RandomAccessByteSource
import app.tgcloud.core.common.requireWithin
import app.tgcloud.core.common.throwIfCancellationRequested
import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.PartKey
import app.tgcloud.core.model.Sha256Digest
import app.tgcloud.core.security.ChunkContext
import app.tgcloud.core.security.ChunkCryptor
import app.tgcloud.core.security.EncryptedChunk
import app.tgcloud.core.security.FileKeyReference
import app.tgcloud.core.security.FileKeyStore
import java.security.MessageDigest

/** In-memory opaque-handle fake; it stores no cryptographic key material. */
public class InMemoryFileKeyStore : FileKeyStore {
    private val lock: Any = Any()
    private val keys: MutableMap<FileId, FileKeyReference> = linkedMapOf()
    private var nextId: Long = 1L

    override suspend fun create(fileId: FileId): FileKeyReference = synchronized(lock) {
        keys.getOrPut(fileId) { FileKeyReference("fake-key-${nextId++}") }
    }

    override suspend fun get(fileId: FileId): FileKeyReference? = synchronized(lock) {
        keys[fileId]
    }

    override suspend fun delete(fileId: FileId): Unit {
        synchronized(lock) { keys.remove(fileId) }
    }
}

/** Identity codec for tests only. It provides no confidentiality, integrity, or key protection. */
public class FakeChunkCryptor : ChunkCryptor {
    override val encryptionVersion: String = "test-identity-v1"

    override fun storedSizeFor(plaintextSizeBytes: Long): Long {
        require(plaintextSizeBytes >= 0L) { "Plaintext size must not be negative." }
        return plaintextSizeBytes
    }

    override suspend fun encrypt(
        context: ChunkContext,
        key: FileKeyReference,
        plaintext: RandomAccessByteSource,
        cancellation: CancellationSignal,
    ): EncryptedChunk {
        require(plaintext.sizeBytes > 0L) { "Empty files have no part to encrypt." }
        require(plaintext.sizeBytes <= Int.MAX_VALUE.toLong()) { "Fake cryptor is limited to a JVM array." }
        cancellation.throwIfCancellationRequested()
        val bytes = readSourceFully(plaintext, cancellation)
        val digest = sha256(bytes)
        val identity = PartIdentity(
            key = PartKey(context.fileId, context.partIndex),
            plaintextSizeBytes = bytes.size.toLong(),
            plaintextSha256 = digest,
            storedSizeBytes = bytes.size.toLong(),
            storedSha256 = digest,
            encryptionVersion = encryptionVersion,
        )
        val layout = ChunkLayout(identity, context.plaintextOffsetBytes)
        return EncryptedChunk(layout, FakeByteSource(bytes))
    }

    override suspend fun decryptRange(
        context: ChunkContext,
        key: FileKeyReference,
        layout: ChunkLayout,
        storedBytes: RandomAccessByteSource,
        range: ByteRange,
        cancellation: CancellationSignal,
    ): ByteArray {
        cancellation.throwIfCancellationRequested()
        require(layout.identity.key.fileId == context.fileId) { "Chunk context file id does not match layout." }
        require(layout.identity.key.partIndex == context.partIndex) {
            "Chunk context part index does not match layout."
        }
        require(layout.plaintextOffsetBytes == context.plaintextOffsetBytes) {
            "Chunk context offset does not match layout."
        }
        require(storedBytes.sizeBytes == layout.identity.storedSizeBytes) {
            "Stored source size does not match layout."
        }
        range.requireWithin(layout.identity.plaintextSizeBytes)
        require(range.lengthBytes <= Int.MAX_VALUE.toLong()) { "Fake range exceeds the JVM array limit." }
        return readSourceFully(storedBytes, cancellation, range.offsetBytes, range.lengthBytes.toInt())
    }
}

/** Plaintext range fake for consumers that need to test the ChunkReader contract without cryptography. */
public class FakeChunkReader(
    override val manifest: ChunkManifest,
    plaintext: ByteArray,
) : ChunkReader {
    private val content: ByteArray = plaintext.copyOf()

    init {
        require(content.size.toLong() == manifest.plaintextSizeBytes) { "Plaintext length must match manifest." }
    }

    override suspend fun readPlaintext(range: ByteRange, cancellation: CancellationSignal): ByteArray {
        cancellation.throwIfCancellationRequested()
        range.requireWithin(content.size.toLong())
        require(range.lengthBytes <= Int.MAX_VALUE.toLong()) { "Fake range exceeds the JVM array limit." }
        return content.copyOfRange(range.offsetBytes.toInt(), range.endExclusiveBytes.toInt())
    }
}

private suspend fun readSourceFully(
    source: RandomAccessByteSource,
    cancellation: CancellationSignal,
    startOffset: Long = 0L,
    requestedLength: Int = source.sizeBytes.toInt(),
): ByteArray {
    require(source.sizeBytes <= Int.MAX_VALUE.toLong()) { "Fake source is limited to a JVM array." }
    require(startOffset >= 0L && requestedLength >= 0) { "Read range must not be negative." }
    val end = startOffset + requestedLength.toLong()
    require(end <= source.sizeBytes) { "Read range extends past the source." }
    val result = ByteArray(requestedLength)
    var offset = 0
    while (offset < requestedLength) {
        cancellation.throwIfCancellationRequested()
        val count = minOf(64 * 1024, requestedLength - offset)
        val bytes = source.readAt(startOffset + offset, count, cancellation)
        require(bytes.isNotEmpty()) { "Byte source reached EOF before its declared size." }
        require(bytes.size <= count) { "Byte source returned more bytes than requested." }
        bytes.copyInto(result, destinationOffset = offset)
        offset += bytes.size
    }
    return result
}

private fun sha256(bytes: ByteArray): Sha256Digest {
    val digestBytes = MessageDigest.getInstance("SHA-256").digest(bytes)
    val alphabet = "0123456789abcdef"
    val hex = CharArray(digestBytes.size * 2)
    digestBytes.forEachIndexed { index, value ->
        val unsigned = value.toInt() and 0xff
        hex[index * 2] = alphabet[unsigned ushr 4]
        hex[index * 2 + 1] = alphabet[unsigned and 0x0f]
    }
    return Sha256Digest(String(hex))
}
