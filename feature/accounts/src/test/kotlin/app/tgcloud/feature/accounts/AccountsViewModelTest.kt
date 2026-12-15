package app.tgcloud.feature.accounts

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
internal class AccountsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun demoStepsAdvanceInMemoryAndCredentialDraftsAreCleared() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAccountAuthRepository()
        val viewModel = AccountsViewModel(repository)
        advanceUntilIdle()
        assertEquals(false, viewModel.state.value.isLoading)

        viewModel.updatePhoneNumber("+10000000000")
        viewModel.submitCurrentStep()
        advanceUntilIdle()
        assertEquals(AccountAuthState.WaitingForCode, viewModel.state.value.authState)
        assertEquals("", viewModel.state.value.phoneNumber)

        viewModel.updateCode("12345")
        viewModel.submitCurrentStep()
        advanceUntilIdle()
        assertEquals(AccountAuthState.WaitingForPassword, viewModel.state.value.authState)
        assertEquals("", viewModel.state.value.code)

        viewModel.updatePassword("local-demo-password")
        viewModel.submitCurrentStep()
        advanceUntilIdle()
        assertEquals(AccountAuthState.Ready, viewModel.state.value.authState)
        assertEquals("", viewModel.state.value.password)
        assertEquals(0, repository.retainedCredentialCount)
    }

    @Test
    fun resetReturnsToLoggedOutAndClearsEveryDraft() = runTest(mainDispatcherRule.dispatcher) {
        val repository = FakeAccountAuthRepository().apply { mutableAuthState.value = AccountAuthState.Ready }
        val viewModel = AccountsViewModel(repository)
        advanceUntilIdle()
        viewModel.updatePhoneNumber("+10000000000")
        viewModel.updateCode("12345")
        viewModel.updatePassword("local-demo-password")

        viewModel.resetDemo()
        advanceUntilIdle()

        assertEquals(AccountAuthState.LoggedOut, viewModel.state.value.authState)
        assertEquals("", viewModel.state.value.phoneNumber)
        assertEquals("", viewModel.state.value.code)
        assertEquals("", viewModel.state.value.password)
    }

    private class FakeAccountAuthRepository : AccountAuthRepository {
        val mutableAuthState = MutableStateFlow<AccountAuthState>(AccountAuthState.LoggedOut)
        override val authState: StateFlow<AccountAuthState> = mutableAuthState.asStateFlow()
        var retainedCredentialCount: Int = 0
            private set

        override suspend fun submitPhoneNumber(phoneNumber: String) {
            check(phoneNumber.isNotBlank())
            mutableAuthState.value = AccountAuthState.WaitingForCode
        }

        override suspend fun submitCode(code: String) {
            check(code.isNotBlank())
            mutableAuthState.value = AccountAuthState.WaitingForPassword
        }

        override suspend fun submitPassword(password: String) {
            check(password.isNotBlank())
            mutableAuthState.value = AccountAuthState.Ready
        }

        override suspend fun resetDemo() {
            mutableAuthState.value = AccountAuthState.LoggedOut
        }
    }

    internal class MainDispatcherRule : TestWatcher() {
        val dispatcher = StandardTestDispatcher()

        override fun starting(description: Description) {
            Dispatchers.setMain(dispatcher)
        }

        override fun finished(description: Description) {
            Dispatchers.resetMain()
        }
    }
}
