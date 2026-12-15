package app.tgcloud.core.testing

import app.tgcloud.core.chunk.ChunkManifest
import app.tgcloud.core.common.NeverCancelled
import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.PartIndex
import app.tgcloud.core.security.ChunkContext
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/** Contract tests for plain/stored byte accounting and random-access fakes. */
public class FakeChunkServicesTest {
    @Test
    public fun testOnlyCodecReportsPlainAndStoredSizesSeparatelyAndReadsRanges(): Unit {
        val plaintext = byteArrayOf(1, 2, 3, 4, 5)
        val fileId = FileId("file-a")
        val key = runImmediate { InMemoryFileKeyStore().create(fileId) }
        val cryptor = FakeChunkCryptor()
        val context = ChunkContext(fileId, PartIndex(0), plaintextOffsetBytes = 0L)
        val encrypted = runImmediate {
            cryptor.encrypt(context, key, FakeByteSource(plaintext), NeverCancelled)
        }

        assertEquals(plaintext.size.toLong(), encrypted.layout.identity.plaintextSizeBytes)
        assertEquals(plaintext.size.toLong(), encrypted.layout.identity.storedSizeBytes)
        assertEquals(plaintext.size.toLong(), cryptor.storedSizeFor(plaintext.size.toLong()))
        assertArrayEquals(
            byteArrayOf(2, 3, 4),
            runImmediate {
                cryptor.decryptRange(
                    context,
                    key,
                    encrypted.layout,
                    encrypted.storedBytes,
                    ByteRange(offsetBytes = 1L, lengthBytes = 3L),
                    NeverCancelled,
                )
            },
        )

        val manifest = ChunkManifest(
            schemaVersion = 1,
            fileId = fileId,
            plaintextSizeBytes = plaintext.size.toLong(),
            encryptionVersion = cryptor.encryptionVersion,
            parts = listOf(encrypted.layout),
        )
        val reader = FakeChunkReader(manifest, plaintext)
        assertArrayEquals(
            byteArrayOf(3, 4),
            runImmediate { reader.readPlaintext(ByteRange(2L, 2L), NeverCancelled) },
        )
    }
}
