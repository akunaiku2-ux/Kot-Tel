package app.tgcloud.core.testing

import app.tgcloud.core.common.NeverCancelled
import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.PartIndex
import app.tgcloud.core.model.PartKey
import app.tgcloud.core.model.Sha256Digest
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.model.TelegramChatId
import java.security.MessageDigest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/** Contract test for stored-byte upload and exact range reads. */
public class FakeTelegramClientTest {
    @Test
    public fun sendFindAndReadRangeUseStoredBytesAndPartIdentity(): Unit {
        val stored = byteArrayOf(10, 20, 30, 40)
        val account = TelegramAccountId("account-a")
        val chat = TelegramChatId(-100L)
        val identity = PartIdentity(
            key = PartKey(FileId("file-a"), PartIndex(0)),
            plaintextSizeBytes = 2L,
            plaintextSha256 = Sha256Digest("0".repeat(64)),
            storedSizeBytes = stored.size.toLong(),
            storedSha256 = sha256(stored),
            encryptionVersion = "contract-v0",
        )
        val client = FakeTelegramClient(account)

        val message = runImmediate { client.sendPart(chat, identity, FakeByteSource(stored), NeverCancelled) }
        assertEquals(message, runImmediate { client.findPart(chat, identity, NeverCancelled) })
        assertArrayEquals(
            byteArrayOf(20, 30),
            runImmediate {
                client.readPartRange(message, ByteRange(offsetBytes = 1L, lengthBytes = 2L), NeverCancelled)
            },
        )
        assertEquals(1, client.sentPartsSnapshot().size)
    }

    private fun sha256(bytes: ByteArray): Sha256Digest {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val alphabet = "0123456789abcdef"
        val chars = CharArray(digest.size * 2)
        digest.forEachIndexed { index, value ->
            val unsigned = value.toInt() and 0xff
            chars[index * 2] = alphabet[unsigned ushr 4]
            chars[index * 2 + 1] = alphabet[unsigned and 0x0f]
        }
        return Sha256Digest(String(chars))
    }
}
