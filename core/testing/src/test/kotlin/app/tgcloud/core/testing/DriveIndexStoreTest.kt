package app.tgcloud.core.testing

import app.tgcloud.core.index.DriveIndexSnapshot
import app.tgcloud.core.index.IndexScope
import app.tgcloud.core.index.IndexWriteResult
import app.tgcloud.core.model.FileId
import app.tgcloud.core.model.TelegramAccountId
import app.tgcloud.core.model.TelegramChatId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Contract tests for scoped index compare-and-set semantics. */
public class DriveIndexStoreTest {
    @Test
    public fun compareAndSetRejectsStaleRevisionAndScopesAreIsolated() {
        val store = InMemoryDriveIndexStore()
        val scope = IndexScope(TelegramAccountId("account-a"), TelegramChatId(-100L))
        val empty = runImmediate { store.load(scope) }
        assertEquals(0L, empty.revision)

        val replacement = DriveIndexSnapshot(
            schemaVersion = 1,
            revision = 1L,
            entries = emptyList(),
            tombstones = setOf(FileId("deleted-file")),
        )
        assertTrue(runImmediate { store.compareAndSet(scope, 0L, replacement) } is IndexWriteResult.Applied)
        val stale = runImmediate { store.compareAndSet(scope, 0L, replacement) }
        assertTrue(stale is IndexWriteResult.Conflict)
        assertEquals(1L, (stale as IndexWriteResult.Conflict).current.revision)
        assertEquals(
            0L,
            runImmediate {
                store.load(IndexScope(TelegramAccountId("account-b"), TelegramChatId(-100L)))
            }.revision,
        )
    }
}
