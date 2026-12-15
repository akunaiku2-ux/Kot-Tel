package app.tgcloud.drive

import app.tgcloud.drive.integration.telegram.LocalFakeTelegramClientProvider
import app.tgcloud.drive.integration.telegram.TelegramAuthState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

internal class LocalFakeTelegramClientTest {
    @Test
    fun demoLoginAdvancesStatesWithoutRequiringAnExternalClient() = runTest {
        val client = LocalFakeTelegramClientProvider().open("test-account")
        assertEquals(TelegramAuthState.LoggedOut, client.authState.value)

        client.submitPhoneNumber("+10000000000")
        assertEquals(TelegramAuthState.WaitingForCode, client.authState.value)

        client.submitCode("00000")
        assertEquals(TelegramAuthState.WaitingForPassword, client.authState.value)

        client.submitPassword("demo-password")
        assertEquals(TelegramAuthState.Ready, client.authState.value)

        client.logOut()
        assertEquals(TelegramAuthState.LoggedOut, client.authState.value)
    }
}
