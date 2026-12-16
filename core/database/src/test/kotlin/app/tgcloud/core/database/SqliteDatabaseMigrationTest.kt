package app.tgcloud.core.database

import android.content.ContentValues
import android.content.Context
import app.tgcloud.core.model.DriveFile
import app.tgcloud.core.model.FileId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Instant

/** Robolectric coverage for migrating the original file-catalog database schema to version 2. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class SqliteDatabaseMigrationTest {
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
    public fun fileMetadataSurvivesMigrationAndNewStoresAreCreated() {
        val file = sampleFile()
        createVersionOneDatabase(file)

        SqliteFileCatalog(context).use { catalog ->
            assertEquals(file, runImmediate { catalog.get(file.id) })
        }
        SqliteTelegramAccountStore(context).use { accounts ->
            assertTrue(runImmediate { accounts.list().isEmpty() })
        }
        SqliteAccountCooldownStore(context).use { cooldowns ->
            assertTrue(runImmediate { cooldowns.list().isEmpty() })
        }
    }

    @Test
    public fun tombstoneSurvivesMigrationWithNanosecondPrecision() {
        val deletedAt = Instant.parse("2026-12-03T04:05:06.123456789Z")
        val file = sampleFile().copy(deletedAt = deletedAt)
        createVersionOneDatabase(file)

        SqliteFileCatalog(context).use { catalog ->
            assertEquals(file, runImmediate { catalog.get(file.id) })
            assertTrue(runImmediate { catalog.list().isEmpty() })
            assertEquals(listOf(file), runImmediate { catalog.list(includeDeleted = true) })
        }
    }

    private fun createVersionOneDatabase(file: DriveFile) {
        val database = context.openOrCreateDatabase(SqliteFileCatalog.DATABASE_NAME, Context.MODE_PRIVATE, null)
        database.execSQL(
            """
                CREATE TABLE drive_files (
                    file_id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL CHECK (length(trim(name)) > 0),
                    mime_type TEXT,
                    plaintext_size_bytes INTEGER NOT NULL CHECK (plaintext_size_bytes >= 0),
                    encryption_version TEXT NOT NULL CHECK (length(trim(encryption_version)) > 0),
                    created_at_epoch_seconds INTEGER NOT NULL,
                    created_at_nanos INTEGER NOT NULL CHECK (created_at_nanos BETWEEN 0 AND 999999999),
                    updated_at_epoch_seconds INTEGER NOT NULL,
                    updated_at_nanos INTEGER NOT NULL CHECK (updated_at_nanos BETWEEN 0 AND 999999999),
                    deleted_at_epoch_seconds INTEGER,
                    deleted_at_nanos INTEGER,
                    CHECK (
                        (deleted_at_epoch_seconds IS NULL AND deleted_at_nanos IS NULL) OR
                        (deleted_at_epoch_seconds IS NOT NULL AND deleted_at_nanos IS NOT NULL AND
                            deleted_at_nanos BETWEEN 0 AND 999999999)
                    )
                )
            """.trimIndent(),
        )
        val deletedAt = file.deletedAt
        val row = ContentValues(11).apply {
            put("file_id", file.id.value)
            put("name", file.name)
            if (file.mimeType == null) putNull("mime_type") else put("mime_type", file.mimeType)
            put("plaintext_size_bytes", file.plaintextSizeBytes)
            put("encryption_version", file.encryptionVersion)
            put("created_at_epoch_seconds", file.createdAt.epochSecond)
            put("created_at_nanos", file.createdAt.nano)
            put("updated_at_epoch_seconds", file.updatedAt.epochSecond)
            put("updated_at_nanos", file.updatedAt.nano)
            if (deletedAt == null) {
                putNull("deleted_at_epoch_seconds")
                putNull("deleted_at_nanos")
            } else {
                put("deleted_at_epoch_seconds", deletedAt.epochSecond)
                put("deleted_at_nanos", deletedAt.nano)
            }
        }
        database.insertOrThrow(TABLE_FILES, null, row)
        database.version = SQLITE_FILE_CATALOG_ONLY_VERSION
        database.close()
    }

    private fun sampleFile(): DriveFile = DriveFile(
        id = FileId("legacy-file"),
        name = "legacy.bin",
        mimeType = "application/octet-stream",
        plaintextSizeBytes = 1_234L,
        encryptionVersion = "draft-1",
        createdAt = Instant.parse("2026-12-01T02:03:04.123456789Z"),
        updatedAt = Instant.parse("2026-12-02T03:04:05.987654321Z"),
    )
}
