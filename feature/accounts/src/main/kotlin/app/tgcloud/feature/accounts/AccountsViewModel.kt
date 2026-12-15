package app.tgcloud.feature.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
public class AccountsViewModel @Inject constructor(private val repository: AccountAuthRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(AccountsUiState())

    public val state: StateFlow<AccountsUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repository.authState.collect { authState ->
                    mutableState.update { current ->
                        current.copy(isLoading = false, authState = authState)
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                mutableState.update { current -> current.copy(isLoading = false, hasError = true) }
            }
        }
    }

    public fun updatePhoneNumber(value: String) = mutableState.update { it.copy(phoneNumber = value) }

    public fun updateCode(value: String) = mutableState.update { it.copy(code = value) }

    public fun updatePassword(value: String) = mutableState.update { it.copy(password = value) }

    public fun submitCurrentStep() {
        viewModelScope.launch {
            val current = mutableState.value
            try {
                when (current.authState) {
                    AccountAuthState.LoggedOut,
                    AccountAuthState.WaitingForPhoneNumber,
                    -> repository.submitPhoneNumber(current.phoneNumber)

                    AccountAuthState.WaitingForCode -> repository.submitCode(current.code)

                    AccountAuthState.WaitingForPassword -> repository.submitPassword(current.password)

                    AccountAuthState.Ready,
                    is AccountAuthState.Failed,
                    AccountAuthState.Closed,
                    -> Unit
                }
                clearCredentialDrafts()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                mutableState.update { it.copy(hasError = true) }
                clearCredentialDrafts()
            }
        }
    }

    public fun resetDemo() {
        viewModelScope.launch {
            try {
                repository.resetDemo()
                mutableState.value = AccountsUiState(isLoading = false)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                mutableState.update { it.copy(hasError = true) }
                clearCredentialDrafts()
            }
        }
    }

    private fun clearCredentialDrafts() {
        mutableState.update { it.copy(phoneNumber = "", code = "", password = "") }
    }
}
