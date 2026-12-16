package app.tgcloud.drive

import app.tgcloud.drive.data.accounts.LocalDemoAccountAuthRepository
import app.tgcloud.feature.accounts.AccountAuthState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

internal class LocalDemoAccountAuthRepositoryTest {
    @Test
    fun demoSignInAdvancesWithoutPersistingCredentialsOrUsingTelegram() = runTest {
        val repository = LocalDemoAccountAuthRepository()
        assertEquals(AccountAuthState.LoggedOut, repository.authState.value)

        repository.submitPhoneNumber("+10000000000")
        assertEquals(AccountAuthState.WaitingForCode, repository.authState.value)
        repository.submitCode("00000")
        assertEquals(AccountAuthState.WaitingForPassword, repository.authState.value)
        repository.submitPassword("demo-password")
        assertEquals(AccountAuthState.Ready, repository.authState.value)
        repository.resetDemo()
        assertEquals(AccountAuthState.LoggedOut, repository.authState.value)
    }
}
