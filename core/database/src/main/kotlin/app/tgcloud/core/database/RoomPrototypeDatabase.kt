package app.tgcloud.core.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction

/** Isolated Room/FTS experiment; never open it on the existing SQLite draft database. */
@Database(entities = [RoomPrototypeFile::class, RoomPrototypeSearch::class], version = 1, exportSchema = true)
internal abstract class RoomPrototypeDatabase : RoomDatabase() {
    abstract fun files(): RoomPrototypeFileDao
}

@Entity(tableName = "prototype_files")
internal data class RoomPrototypeFile(
    @PrimaryKey val id: Long,
    val name: String,
    val deleted: Boolean,
)

@Fts4
@Entity(tableName = "prototype_search")
internal data class RoomPrototypeSearch(
    @PrimaryKey @ColumnInfo(name = "rowid") val rowId: Long,
    val name: String,
)

@Dao
internal abstract class RoomPrototypeFileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract fun insertFile(file: RoomPrototypeFile)

    @Insert
    abstract fun insertSearch(row: RoomPrototypeSearch)

    @Query("DELETE FROM prototype_search WHERE rowid = :id")
    abstract fun deleteSearch(id: Long)

    @Query("SELECT * FROM prototype_files WHERE id = :id")
    abstract fun find(id: Long): RoomPrototypeFile?

    @Query("SELECT rowid FROM prototype_search WHERE prototype_search MATCH :query ORDER BY rowid")
    abstract fun search(query: String): List<Long>

    @Transaction
    open fun upsert(file: RoomPrototypeFile) {
        insertFile(file)
        deleteSearch(file.id)
        if (!file.deleted) insertSearch(RoomPrototypeSearch(file.id, file.name))
    }
}
