package app.tgcloud.core.database

import androidx.room.Room
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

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
