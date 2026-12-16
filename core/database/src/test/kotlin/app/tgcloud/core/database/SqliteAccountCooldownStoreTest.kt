package app.tgcloud.core.database

import android.content.Context
import app.tgcloud.core.model.AccountCooldown
import app.tgcloud.core.model.AccountCooldownReason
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

/** Robolectric coverage for the SQLite-backed account cooldown store. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class SqliteAccountCooldownStoreTest {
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
    public fun cooldownsPreserveAbsoluteDeadlinesAndCanBeReplacedAndCleared() {
        val cooldownA = AccountCooldown(
            accountId = TelegramAccountId("account-a"),
            resumeAt = Instant.parse("2026-12-15T12:00:45.123456789Z"),
            reason = AccountCooldownReason.FLOOD_WAIT,
        )
        val cooldownB = AccountCooldown(
            accountId = TelegramAccountId("account-b"),
            resumeAt = Instant.parse("2026-12-15T12:02:00.987654321Z"),
            reason = AccountCooldownReason.RATE_POLICY,
        )
        SqliteAccountCooldownStore(context).use { store ->
            runImmediate { store.put(cooldownB) }
            runImmediate { store.put(cooldownA) }

            assertEquals(cooldownA, runImmediate { store.get(cooldownA.accountId) })
            assertEquals(listOf(cooldownA, cooldownB), runImmediate { store.list() })

            val updated = cooldownA.copy(
                resumeAt = Instant.parse("2026-12-15T12:01:45.111222333Z"),
                reason = AccountCooldownReason.TRANSPORT_BACKOFF,
            )
            runImmediate { store.put(updated) }
            assertEquals(updated, runImmediate { store.get(cooldownA.accountId) })

            runImmediate { store.clear(cooldownB.accountId) }
            assertNull(runImmediate { store.get(cooldownB.accountId) })
            assertEquals(listOf(updated), runImmediate { store.list() })
        }
    }

    @Test
    public fun deletingAccountDoesNotDeleteCooldownAndPreservesNegativeEpochPrecision() {
        val id = TelegramAccountId("account-é-1")
        val account = TelegramAccount(
            id = id,
            label = "Test account",
            enabled = true,
            createdAt = Instant.ofEpochSecond(-2L, 1L),
            updatedAt = Instant.ofEpochSecond(-1L, 999_999_999L),
        )
        val cooldown = AccountCooldown(
            accountId = id,
            resumeAt = Instant.ofEpochSecond(-1L, 999_999_999L),
            reason = AccountCooldownReason.MANUAL,
        )
        SqliteTelegramAccountStore(context).use { accounts ->
            SqliteAccountCooldownStore(context).use { cooldowns ->
                runImmediate { accounts.upsert(account) }
                runImmediate { cooldowns.put(cooldown) }
                assertEquals(account, runImmediate { accounts.get(id) })
                runImmediate { accounts.remove(id) }
                assertNull(runImmediate { accounts.get(id) })
                assertEquals(cooldown, runImmediate { cooldowns.get(id) })
            }
        }
        SqliteAccountCooldownStore(context).use { reopened ->
            assertEquals(cooldown, runImmediate { reopened.get(id) })
        }
    }

    @Test
    public fun cooldownsSurviveClosingAndReopeningTheDatabase() {
        val cooldown = AccountCooldown(
            accountId = TelegramAccountId("account-a"),
            resumeAt = Instant.parse("2026-12-15T13:00:00.000000001Z"),
            reason = AccountCooldownReason.MANUAL,
        )
        SqliteAccountCooldownStore(context).use { store -> runImmediate { store.put(cooldown) } }

        SqliteAccountCooldownStore(context).use { reopened ->
            assertEquals(cooldown, runImmediate { reopened.get(cooldown.accountId) })
        }
    }
}
