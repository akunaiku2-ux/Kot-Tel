package app.tgcloud.core.database

import android.content.Context
import app.tgcloud.core.model.TelegramAccount
import app.tgcloud.core.model.TelegramAccountId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Instant

/** Robolectric coverage for the SQLite-backed non-secret account metadata store. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class SqliteTelegramAccountStoreTest {
    private lateinit var context: Context

    @Before
    public fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(SqliteFileCatalog.DATABASE_NAME)
    }

    @After
    public fun tearDown() {
        context.deleteDatabase(SqliteFileCatalog.DATABASE_NAME)
    }

    @Test
    public fun accountMetadataCanBeUpsertedFilteredAndRemoved() {
        val enabled = sampleAccount("account-a", "Primary", true)
        val disabled = sampleAccount("account-b", "Backup", false)
        SqliteTelegramAccountStore(context).use { store ->
            runImmediate { store.upsert(enabled) }
            runImmediate { store.upsert(disabled) }

            assertEquals(enabled, runImmediate { store.get(enabled.id) })
            assertEquals(listOf(enabled, disabled), runImmediate { store.list() })
            assertEquals(listOf(enabled), runImmediate { store.list(enabledOnly = true) })

            val renamed = enabled.copy(label = "Primary session")
            runImmediate { store.upsert(renamed) }
            assertEquals(renamed, runImmediate { store.get(enabled.id) })

            runImmediate { store.remove(disabled.id) }
            assertNull(runImmediate { store.get(disabled.id) })
            assertEquals(listOf(renamed), runImmediate { store.list() })
        }
    }

    @Test
    public fun accountMetadataSurvivesClosingAndReopeningTheDatabase() {
        val account = sampleAccount("account-a", "Primary", true)
        SqliteTelegramAccountStore(context).use { store -> runImmediate { store.upsert(account) } }

        SqliteTelegramAccountStore(context).use { reopened ->
            assertEquals(account, runImmediate { reopened.get(account.id) })
        }
    }

    private fun sampleAccount(id: String, label: String, enabled: Boolean): TelegramAccount = TelegramAccount(
        id = TelegramAccountId(id),
        label = label,
        enabled = enabled,
        createdAt = Instant.parse("2026-12-01T02:03:04.123456789Z"),
        updatedAt = Instant.parse("2026-12-02T03:04:05.987654321Z"),
    )
}
