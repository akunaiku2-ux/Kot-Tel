package app.tgcloud.core.testing

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.RandomAccessByteSource
import app.tgcloud.core.common.requireWithin
import app.tgcloud.core.common.throwIfCancellationRequested
import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.model.TelegramChatId
import app.tgcloud.core.model.TelegramMessageId
import app.tgcloud.core.model.TelegramMessageRef
import app.tgcloud.core.telegram.TelegramAuthState
import app.tgcloud.core.telegram.TelegramClient
import app.tgcloud.core.telegram.TelegramFailure
import app.tgcloud.core.telegram.TelegramOperationException
import app.tgcloud.core.telegram.TelegramStorageOptimizationResult
import java.security.MessageDigest

/** Observable stored bytes and synthetic message reference created by the fake client. */
public data class FakeSentPart(
    public val targetChatId: TelegramChatId,
    public val identity: PartIdentity,
    public val reference: TelegramMessageRef,
    public val storedBytes: ByteArray,
)

/** In-memory Telegram boundary fake. It makes no claim about Telegram's runtime limits or behavior. */
public class FakeTelegramClient(
    override val accountId: TelegramAccountId,
    initialAuthState: TelegramAuthState = TelegramAuthState.Ready,
) : TelegramClient {
    private val lock: Any = Any()
    private var state: TelegramAuthState = initialAuthState
    private val observers: MutableSet<(TelegramAuthState) -> Unit> = linkedSetOf()
    private val sentParts: MutableList<FakeSentPart> = mutableListOf()
    private var nextMessageId: Long = 1L

    override fun authState(): TelegramAuthState = synchronized(lock) { state }

    override fun observeAuthState(observer: (TelegramAuthState) -> Unit): AutoCloseable {
        val current = synchronized(lock) {
            observers.add(observer)
            state
        }
        observer(current)
        return AutoCloseable { synchronized(lock) { observers.remove(observer) } }
    }

    override suspend fun submitPhoneNumber(phoneNumber: String, cancellation: CancellationSignal): Unit {
        cancellation.throwIfCancellationRequested()
        require(phoneNumber.isNotBlank()) { "Phone number must not be blank." }
        updateAuthState(TelegramAuthState.WaitingForCode)
    }

    override suspend fun submitCode(code: CharArray, cancellation: CancellationSignal): Unit {
        cancellation.throwIfCancellationRequested()
        require(code.isNotEmpty()) { "Code must not be empty." }
        check(authState() == TelegramAuthState.WaitingForCode) { "Fake client is not waiting for a code." }
        updateAuthState(TelegramAuthState.Ready)
    }

    override suspend fun submitPassword(password: CharArray, cancellation: CancellationSignal): Unit {
        cancellation.throwIfCancellationRequested()
        require(password.isNotEmpty()) { "Password must not be empty." }
        check(authState() == TelegramAuthState.WaitingForPassword) { "Fake client is not waiting for a password." }
        updateAuthState(TelegramAuthState.Ready)
    }

    override suspend fun logOut(cancellation: CancellationSignal): Unit {
        cancellation.throwIfCancellationRequested()
        updateAuthState(TelegramAuthState.LoggedOut)
    }

    override suspend fun sendPart(
        targetChatId: TelegramChatId,
        identity: PartIdentity,
        content: RandomAccessByteSource,
        cancellation: CancellationSignal,
    ): TelegramMessageRef {
        cancellation.throwIfCancellationRequested()
        ensureReady()
        require(content.sizeBytes == identity.storedSizeBytes) { "Part source size does not match stored size." }
        val bytes = readAll(content, cancellation)
        require(sha256(bytes) == identity.storedSha256) { "Part source checksum does not match its identity." }

        return synchronized(lock) {
            val reference = TelegramMessageRef(
                accountId = accountId,
                chatId = targetChatId,
                messageId = TelegramMessageId(nextMessageId++),
            )
            sentParts.add(FakeSentPart(targetChatId, identity, reference, bytes.copyOf()))
            reference
        }
    }

    override suspend fun findPart(
        targetChatId: TelegramChatId,
        identity: PartIdentity,
        cancellation: CancellationSignal,
    ): TelegramMessageRef? {
        cancellation.throwIfCancellationRequested()
        ensureReady()
        return synchronized(lock) {
            sentParts.lastOrNull { it.targetChatId == targetChatId && it.identity == identity }?.reference
        }
    }

    override suspend fun readPartRange(
        reference: TelegramMessageRef,
        range: ByteRange,
        cancellation: CancellationSignal,
    ): ByteArray {
        cancellation.throwIfCancellationRequested()
        ensureReady()
        if (reference.accountId != accountId) throw TelegramOperationException(TelegramFailure.PermanentFailure)
        val bytes = synchronized(lock) {
            sentParts.firstOrNull { it.reference == reference }?.storedBytes?.copyOf()
        } ?: throw TelegramOperationException(TelegramFailure.PermanentFailure)
        range.requireWithin(bytes.size.toLong())
        require(range.lengthBytes <= Int.MAX_VALUE.toLong()) { "Fake range exceeds the JVM array limit." }
        return bytes.copyOfRange(range.offsetBytes.toInt(), range.endExclusiveBytes.toInt())
    }

    override suspend fun optimizeStorage(cancellation: CancellationSignal): TelegramStorageOptimizationResult {
        cancellation.throwIfCancellationRequested()
        return TelegramStorageOptimizationResult(removedCacheFileCount = 0, freedBytes = 0L)
    }

    override fun close(): Unit {
        updateAuthState(TelegramAuthState.Closed)
        synchronized(lock) { observers.clear() }
    }

    public fun sentPartsSnapshot(): List<FakeSentPart> = synchronized(lock) {
        sentParts.map { it.copy(storedBytes = it.storedBytes.copyOf()) }
    }

    private fun ensureReady() {
        when (authState()) {
            TelegramAuthState.Ready -> Unit
            TelegramAuthState.Closed -> throw TelegramOperationException(TelegramFailure.SessionClosed)
            else -> throw TelegramOperationException(TelegramFailure.AuthorizationRequired)
        }
    }

    private fun updateAuthState(next: TelegramAuthState) {
        val listeners = synchronized(lock) {
            if (state == TelegramAuthState.Closed && next != TelegramAuthState.Closed) {
                throw IllegalStateException("Fake Telegram client is closed.")
            }
            state = next
            observers.toList()
        }
        listeners.forEach { it(next) }
    }

    private suspend fun readAll(
        source: RandomAccessByteSource,
        cancellation: CancellationSignal,
    ): ByteArray {
        require(source.sizeBytes <= Int.MAX_VALUE.toLong()) { "Fake client cannot buffer more than a JVM array." }
        val result = ByteArray(source.sizeBytes.toInt())
        var offset = 0
        while (offset < result.size) {
            cancellation.throwIfCancellationRequested()
            val count = minOf(64 * 1024, result.size - offset)
            val bytes = source.readAt(offset.toLong(), count, cancellation)
            require(bytes.isNotEmpty()) { "Byte source reached EOF before its declared size." }
            require(bytes.size <= count) { "Byte source returned more bytes than requested." }
            bytes.copyInto(result, destinationOffset = offset)
            offset += bytes.size
        }
        return result
    }

    private fun sha256(bytes: ByteArray): app.tgcloud.core.model.Sha256Digest {
        val digestBytes = MessageDigest.getInstance("SHA-256").digest(bytes)
        val alphabet = "0123456789abcdef"
        val hex = CharArray(digestBytes.size * 2)
        digestBytes.forEachIndexed { index, value ->
            val unsigned = value.toInt() and 0xff
            hex[index * 2] = alphabet[unsigned ushr 4]
            hex[index * 2 + 1] = alphabet[unsigned and 0x0f]
        }
        return app.tgcloud.core.model.Sha256Digest(String(hex))
    }
}
