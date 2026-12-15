package app.tgcloud.core.telegram

import app.tgcloud.core.common.CancellationSignal
import app.tgcloud.core.common.RandomAccessByteSource
import app.tgcloud.core.model.ByteRange
import app.tgcloud.core.model.PartIdentity
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.model.TelegramChatId
import app.tgcloud.core.model.TelegramMessageRef
import java.time.Instant

/** Sanitized categories suitable for state handling without raw server payloads. */
public enum class TelegramAuthFailureCategory {
    INVALID_CODE,
    INVALID_PASSWORD,
    NETWORK,
    RATE_LIMITED,
    UNKNOWN,
}

/** Binding-neutral authentication state for one client session. */
public sealed interface TelegramAuthState {
    /** No authenticated session is available. */
    public data object LoggedOut : TelegramAuthState

    /** The session requires a phone number before continuing. */
    public data object WaitingForPhoneNumber : TelegramAuthState

    /** A verification code is required. */
    public data object WaitingForCode : TelegramAuthState

    /** Two-step verification password is required. */
    public data object WaitingForPassword : TelegramAuthState

    /** The authenticated client may perform Telegram operations. */
    public data object Ready : TelegramAuthState

    /** Authentication stopped with a sanitized failure category. */
    public data class Failed(public val category: TelegramAuthFailureCategory) : TelegramAuthState

    /** The local client lifecycle has ended. */
    public data object Closed : TelegramAuthState
}

/** Sanitized typed failure classes exposed by the Telegram adapter. */
public sealed interface TelegramFailure {
    /** Server-reported account wait translated to an absolute deadline. */
    public data class FloodWait(public val resumeAt: Instant) : TelegramFailure

    /** The operation requires an authenticated session. */
    public data object AuthorizationRequired : TelegramFailure

    /** No usable network path was available. */
    public data object NetworkUnavailable : TelegramFailure

    /** The local client has already been closed. */
    public data object SessionClosed : TelegramFailure

    /** The operation cannot be retried without changing its input or account state. */
    public data object PermanentFailure : TelegramFailure
}

/** Exception wrapper that carries a sanitized [TelegramFailure]. */
public class TelegramOperationException(
    public val failure: TelegramFailure,
    cause: Throwable? = null,
) : Exception("Telegram operation failed.", cause)

/** Best-effort local cache cleanup report; it describes no remote document deletions. */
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

/** Opens a binding-neutral client for an already registered account. */
public fun interface TelegramClientProvider {
    public suspend fun open(
        accountId: TelegramAccountId,
        cancellation: CancellationSignal,
    ): TelegramClient
}
