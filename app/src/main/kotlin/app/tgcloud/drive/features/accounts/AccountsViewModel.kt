package app.tgcloud.drive.features.accounts

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tgcloud.drive.integration.telegram.TelegramAuthClient
import app.tgcloud.drive.integration.telegram.TelegramAuthState
import app.tgcloud.drive.integration.telegram.TelegramClientProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
internal data class AccountsUiState(
    val isLoading: Boolean = true,
    val authState: TelegramAuthState = TelegramAuthState.LoggedOut,
    val phoneNumber: String = "",
    val code: String = "",
    val password: String = "",
)

@HiltViewModel
internal class AccountsViewModel @Inject constructor(private val provider: TelegramClientProvider) : ViewModel() {
    private val mutableState = MutableStateFlow(AccountsUiState())
    private var client: TelegramAuthClient? = null

    val state: StateFlow<AccountsUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val activeClient = provider.open(DEMO_ACCOUNT_ID)
            client = activeClient
            activeClient.authState.collect { authState ->
                mutableState.update { current -> current.copy(isLoading = false, authState = authState) }
            }
        }
    }

    fun updatePhoneNumber(value: String) = mutableState.update { it.copy(phoneNumber = value) }

    fun updateCode(value: String) = mutableState.update { it.copy(code = value) }

    fun updatePassword(value: String) = mutableState.update { it.copy(password = value) }

    fun submitCurrentStep() {
        viewModelScope.launch {
            val activeClient = client ?: return@launch
            val current = mutableState.value
            when (current.authState) {
                TelegramAuthState.LoggedOut,
                TelegramAuthState.WaitingForPhoneNumber,
                -> activeClient.submitPhoneNumber(current.phoneNumber)

                TelegramAuthState.WaitingForCode -> activeClient.submitCode(current.code)

                TelegramAuthState.WaitingForPassword -> activeClient.submitPassword(current.password)

                TelegramAuthState.Ready,
                is TelegramAuthState.Failed,
                TelegramAuthState.Closed,
                -> Unit
            }
        }
    }

    fun resetDemo() {
        viewModelScope.launch {
            client?.logOut()
            mutableState.update { AccountsUiState(isLoading = false) }
        }
    }

    private companion object {
        const val DEMO_ACCOUNT_ID = "local-demo"
    }
}
