package app.tgcloud.drive.data.accounts

import app.tgcloud.feature.accounts.AccountAuthRepository
import app.tgcloud.feature.accounts.AccountAuthState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** In-memory demo adapter; it never retains credentials or opens a Telegram client. */
internal class LocalDemoAccountAuthRepository : AccountAuthRepository {
    private val mutableAuthState = MutableStateFlow<AccountAuthState>(AccountAuthState.LoggedOut)

    override val authState: StateFlow<AccountAuthState> = mutableAuthState.asStateFlow()

    override suspend fun submitPhoneNumber(phoneNumber: String) {
        require(phoneNumber.isNotBlank()) { "A phone number is required for the local demo." }
        mutableAuthState.value = AccountAuthState.WaitingForCode
    }

    override suspend fun submitCode(code: String) {
        require(code.isNotBlank()) { "A verification code is required for the local demo." }
        mutableAuthState.value = AccountAuthState.WaitingForPassword
    }

    override suspend fun submitPassword(password: String) {
        require(password.isNotBlank()) { "A password is required for the local demo." }
        mutableAuthState.value = AccountAuthState.Ready
    }

    override suspend fun resetDemo() {
        mutableAuthState.value = AccountAuthState.LoggedOut
    }
}
