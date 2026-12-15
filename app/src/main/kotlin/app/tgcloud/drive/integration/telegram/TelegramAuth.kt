package app.tgcloud.drive.integration.telegram

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class TelegramAuthFailureCategory {
    INVALID_CODE,
    INVALID_PASSWORD,
    NETWORK,
    RATE_LIMITED,
    UNKNOWN,
}

/** Local copy of the auth state boundary used while Agen A's Telegram module is not on main. */
internal sealed interface TelegramAuthState {
    data object LoggedOut : TelegramAuthState

    data object WaitingForPhoneNumber : TelegramAuthState

    data object WaitingForCode : TelegramAuthState

    data object WaitingForPassword : TelegramAuthState

    data object Ready : TelegramAuthState

    data class Failed(val category: TelegramAuthFailureCategory) : TelegramAuthState

    data object Closed : TelegramAuthState
}

internal interface TelegramAuthClient {
    val authState: StateFlow<TelegramAuthState>

    suspend fun submitPhoneNumber(phoneNumber: String)

    suspend fun submitCode(code: String)

    suspend fun submitPassword(password: String)

    suspend fun logOut()
}

/** App-local adapter seam; replace with the Agen A client-provider adapter when it is merged. */
internal fun interface TelegramClientProvider {
    suspend fun open(accountId: String): TelegramAuthClient
}

/** The debug shell advances through auth states locally and never contacts Telegram. */
internal class LocalFakeTelegramClientProvider : TelegramClientProvider {
    private val clients: MutableMap<String, LocalFakeTelegramAuthClient> = mutableMapOf()

    override suspend fun open(accountId: String): TelegramAuthClient = synchronized(clients) {
        clients.getOrPut(accountId) { LocalFakeTelegramAuthClient() }
    }
}

internal class LocalFakeTelegramAuthClient : TelegramAuthClient {
    private val mutableAuthState = MutableStateFlow<TelegramAuthState>(TelegramAuthState.LoggedOut)

    override val authState: StateFlow<TelegramAuthState> = mutableAuthState.asStateFlow()

    override suspend fun submitPhoneNumber(phoneNumber: String) {
        require(phoneNumber.isNotBlank()) { "A phone number is required for the local demo." }
        mutableAuthState.value = TelegramAuthState.WaitingForCode
    }

    override suspend fun submitCode(code: String) {
        require(code.isNotBlank()) { "A verification code is required for the local demo." }
        mutableAuthState.value = TelegramAuthState.WaitingForPassword
    }

    override suspend fun submitPassword(password: String) {
        require(password.isNotBlank()) { "A password is required for the local demo." }
        mutableAuthState.value = TelegramAuthState.Ready
    }

    override suspend fun logOut() {
        mutableAuthState.value = TelegramAuthState.LoggedOut
    }
}
