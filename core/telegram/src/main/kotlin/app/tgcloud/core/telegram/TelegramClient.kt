package app.tgcloud.core.telegram

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.RandomAccessByteSource
import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.model.TelegramChatId
import app.tgcloud.core.model.TelegramMessageRef
import java.time.Instant

public enum class TelegramAuthFailureCategory {
    INVALID_CODE,
    INVALID_PASSWORD,
    NETWORK,
    RATE_LIMITED,
    UNKNOWN,
}

public sealed interface TelegramAuthState {
    public data object LoggedOut : TelegramAuthState
    public data object WaitingForPhoneNumber : TelegramAuthState
    public data object WaitingForCode : TelegramAuthState
    public data object WaitingForPassword : TelegramAuthState
    public data object Ready : TelegramAuthState
    public data class Failed(public val category: TelegramAuthFailureCategory) : TelegramAuthState
    public data object Closed : TelegramAuthState
}

public sealed interface TelegramFailure {
    public data class FloodWait(public val resumeAt: Instant) : TelegramFailure
    public data object AuthorizationRequired : TelegramFailure
    public data object NetworkUnavailable : TelegramFailure
    public data object SessionClosed : TelegramFailure
    public data object PermanentFailure : TelegramFailure
}

public class TelegramOperationException(
    public val failure: TelegramFailure,
    cause: Throwable? = null,
) : Exception("Telegram operation failed.", cause)

public data class TelegramStorageOptimizationResult(
    public val removedCacheFileCount: Int,
    public val freedBytes: Long?,
) {
    init {
        require(removedCacheFileCount >= 0) { "Removed cache file count must not be negative." }
        require(freedBytes == null || freedBytes >= 0L) { "Freed bytes must not be negative." }
    }
}

/**
 * Narrow, binding-neutral seam for an authenticated Telegram client. The implementation must use
 * MTProto/TDLib user-session semantics; Bot API transfer is not an implementation of this contract.
 */
public interface TelegramClient : AutoCloseable {
    public val accountId: TelegramAccountId

    public fun authState(): TelegramAuthState

    /** Registers an observer and immediately reports the current state. Closing the handle unregisters it. */
    public fun observeAuthState(observer: (TelegramAuthState) -> Unit): AutoCloseable

    public suspend fun submitPhoneNumber(phoneNumber: String, cancellation: CancellationSignal): Unit

    /** The caller retains ownership of credential arrays and should clear them when no longer needed. */
    public suspend fun submitCode(code: CharArray, cancellation: CancellationSignal): Unit

    public suspend fun submitPassword(password: CharArray, cancellation: CancellationSignal): Unit

    public suspend fun logOut(cancellation: CancellationSignal): Unit

    /**
     * Sends exactly one application part. [content.sizeBytes] and its bytes must match [identity];
     * Telegram RPC fragmentation is an implementation detail and not the application part size.
     */
    public suspend fun sendPart(
        targetChatId: TelegramChatId,
        identity: PartIdentity,
        content: RandomAccessByteSource,
        cancellation: CancellationSignal,
    ): TelegramMessageRef

    /** Searches for a previously sent application part for recovery after an uncertain send result. */
    public suspend fun findPart(
        targetChatId: TelegramChatId,
        identity: PartIdentity,
        cancellation: CancellationSignal,
    ): TelegramMessageRef?

    /** Reads exactly the requested half-open range from stored (normally encrypted) message bytes. */
    public suspend fun readPartRange(
        reference: TelegramMessageRef,
        range: ByteRange,
        cancellation: CancellationSignal,
    ): ByteArray

    /** Requests best-effort cleanup of this client’s local TDLib/native cache; it does not delete user files. */
    public suspend fun optimizeStorage(cancellation: CancellationSignal): TelegramStorageOptimizationResult

    override fun close(): Unit
}

public fun interface TelegramClientProvider {
    public suspend fun open(
        accountId: TelegramAccountId,
        cancellation: CancellationSignal,
    ): TelegramClient
}
