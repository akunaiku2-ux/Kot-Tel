package app.tgcloud.feature.accounts

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.StateFlow

public enum class AccountAuthFailureCategory {
    INVALID_INPUT,
    NETWORK,
    RATE_LIMITED,
    UNKNOWN,
}

@Immutable
public sealed interface AccountAuthState {
    public data object LoggedOut : AccountAuthState

    public data object WaitingForPhoneNumber : AccountAuthState

    public data object WaitingForCode : AccountAuthState

    public data object WaitingForPassword : AccountAuthState

    public data object Ready : AccountAuthState

    public data class Failed(public val category: AccountAuthFailureCategory) : AccountAuthState

    public data object Closed : AccountAuthState
}

/** Feature boundary; the app currently supplies an in-memory local demo, not a Telegram adapter. */
public interface AccountAuthRepository {
    public val authState: StateFlow<AccountAuthState>

    public suspend fun submitPhoneNumber(phoneNumber: String)

    public suspend fun submitCode(code: String)

    public suspend fun submitPassword(password: String)

    public suspend fun resetDemo()
}

@Immutable
public data class AccountsUiState(
    public val isLoading: Boolean = true,
    public val hasError: Boolean = false,
    public val authState: AccountAuthState = AccountAuthState.LoggedOut,
    public val phoneNumber: String = "",
    public val code: String = "",
    public val password: String = "",
)
