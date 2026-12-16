package app.tgcloud.core.database

import android.content.Context
import androidx.room.Room
import app.tgcloud.core.model.DriveFile
import app.tgcloud.core.model.FileId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Instant

/** Tests only an in-memory Room experiment, not migration of the existing SQLite draft. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
public class RoomPrototypeDatabaseTest {
    private lateinit var database: RoomPrototypeDatabase

    @Before
    public fun setUp() {
        database = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), RoomPrototypeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    public fun tearDown() {
        database.close()
    }

    @Test
    public fun rollbackRestoresBothFileAndSearchIndex() {
        val files = database.files()
        val original = RoomPrototypeFile(1L, "original title", false)
        files.upsert(original)

        assertThrows(IllegalStateException::class.java) {
            database.runInTransaction(Runnable {
                files.upsert(original.copy(name = "replacement title"))
                error("rollback test")
            })
        }

        assertEquals(original, files.find(original.id))
        assertEquals(listOf(1L), files.search("original"))
        assertEquals(emptyList<Long>(), files.search("replacement"))
    }

    @Test
    public fun isolatedRoomFileCanReopenWithoutChangingLegacyCatalog() {
        val context: Context = RuntimeEnvironment.getApplication()
        val roomName = "isolated-room-prototype-test.db"
        context.deleteDatabase(roomName)
        context.deleteDatabase(SqliteFileCatalog.DATABASE_NAME)
        try {
            val legacy = DriveFile(
                id = FileId("legacy"),
                name = "legacy file",
                mimeType = null,
                plaintextSizeBytes = 17L,
                encryptionVersion = "draft",
                createdAt = Instant.parse("2026-01-01T00:00:00.000000123Z"),
                updatedAt = Instant.parse("2026-01-01T00:00:01.000000456Z"),
            )
            SqliteFileCatalog(context).use { catalog -> runImmediate { catalog.upsert(legacy) } }
            val file = RoomPrototypeFile(7L, "separate document", false)
            withDiskDatabase(context, roomName) { it.files().upsert(file) }
            withDiskDatabase(context, roomName) { reopened ->
                assertEquals(file, reopened.files().find(file.id))
                assertEquals(listOf(file.id), reopened.files().search("document"))
            }
            SqliteFileCatalog(context).use { catalog ->
                assertEquals(legacy, runImmediate { catalog.get(legacy.id) })
            }
        } finally {
            context.deleteDatabase(roomName)
            context.deleteDatabase(SqliteFileCatalog.DATABASE_NAME)
        }
    }

    @Test
    public fun tombstoneCanBeRestoredWithoutDuplicatingOrRetainingStaleSearchRows() {
        val files = database.files()
        val original = RoomPrototypeFile(9L, "first draft", false)
        val duplicateName = RoomPrototypeFile(10L, "first draft", false)
        files.upsert(original)
        files.upsert(duplicateName)
        files.upsert(original.copy(deleted = true))
        assertEquals(listOf(10L), files.search("first"))

        val restored = original.copy(name = "final version")
        files.upsert(restored)
        files.upsert(restored)
        assertEquals(restored, files.find(9L))
        assertEquals(listOf(10L), files.search("first"))
        assertEquals(listOf(9L), files.search("final"))

        files.upsert(original.copy(name = "deleted title", deleted = true))
        files.upsert(original.copy(name = "another deleted title", deleted = true))
        assertEquals(emptyList<Long>(), files.search("final"))
        assertEquals(emptyList<Long>(), files.search("deleted"))
        assertEquals(listOf(10L), files.search("first"))
    }

    private fun withDiskDatabase(context: Context, name: String, block: (RoomPrototypeDatabase) -> Unit) {
        val instance = Room.databaseBuilder(context, RoomPrototypeDatabase::class.java, name)
            .allowMainThreadQueries().build()
        try {
            block(instance)
        } finally {
            instance.close()
        }
    }

    @Test
    public fun searchesAndUpdatesTheIndexWhenAFileIsRenamedOrDeleted() {
        val files = database.files()
        val original = RoomPrototypeFile(1L, "mountain report", false)
        val second = RoomPrototypeFile(2L, "garden report", false)
        files.upsert(original)
        files.upsert(second)
        assertEquals(original, files.find(1L))
        assertNull(files.find(3L))
        assertEquals(listOf(1L, 2L), files.search("report"))

        files.upsert(original.copy(name = "sea image"))
        assertEquals(listOf(2L), files.search("report"))
        assertEquals(listOf(1L), files.search("sea"))

        files.upsert(second.copy(deleted = true))
        assertEquals(emptyList<Long>(), files.search("report"))
        assertEquals(second.copy(deleted = true), files.find(2L))
    }
}
