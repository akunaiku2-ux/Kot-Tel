package app.tgcloud.core.database

import android.content.Context
import app.tgcloud.core.model.DriveFile
import app.tgcloud.core.model.FileId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Instant

/** Robolectric coverage for the draft SQLite-backed file catalog. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class SqliteFileCatalogTest {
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
    public fun upsertAndDeletePreserveMetadataAndTombstone() {
        val file = sampleFile()
        val deletedAt = Instant.parse("2026-12-15T12:30:45.123456789Z")
        SqliteFileCatalog(context).use { catalog ->
            runImmediate { catalog.upsert(file) }

            assertEquals(file, runImmediate { catalog.get(file.id) })
            assertEquals(listOf(file), runImmediate { catalog.list() })

            val updated = file.copy(
                name = "renamed.bin",
                updatedAt = Instant.parse("2026-12-03T04:05:06.111222333Z"),
            )
            runImmediate { catalog.upsert(updated) }
            assertEquals(updated, runImmediate { catalog.get(file.id) })
            assertEquals(listOf(updated), runImmediate { catalog.list() })
            assertTrue(runImmediate { catalog.markDeleted(file.id, deletedAt) })

            val tombstone = updated.copy(deletedAt = deletedAt)
            assertEquals(tombstone, runImmediate { catalog.get(file.id) })
            assertTrue(runImmediate { catalog.list().isEmpty() })
            assertEquals(listOf(tombstone), runImmediate { catalog.list(includeDeleted = true) })
            assertFalse(runImmediate { catalog.markDeleted(FileId("missing-file"), deletedAt) })
            assertNull(runImmediate { catalog.get(FileId("missing-file")) })
        }
    }

    @Test
    public fun metadataSurvivesClosingAndReopeningTheDatabase() {
        val file = sampleFile()
        SqliteFileCatalog(context).use { catalog -> runImmediate { catalog.upsert(file) } }

        SqliteFileCatalog(context).use { reopened ->
            assertEquals(file, runImmediate { reopened.get(file.id) })
        }
    }

    private fun sampleFile(): DriveFile = DriveFile(
        id = FileId("file-1"),
        name = "archive.bin",
        mimeType = null,
        plaintextSizeBytes = 9_876L,
        encryptionVersion = "draft-1",
        createdAt = Instant.parse("2026-12-01T02:03:04.123456789Z"),
        updatedAt = Instant.parse("2026-12-02T03:04:05.987654321Z"),
    )
}
