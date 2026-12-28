package app.beta

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.util.UUID
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json

// Chunked UTF-8 avoids CursorWindow truncation. The portable JSON envelope is never stored.
@Entity(primaryKeys = ["slot", "part"])
data class Page(val slot: String, val part: Int, val bytes: ByteArray)

@Entity data class Receipt(@PrimaryKey val id: String, val revision: Long)

@Dao
interface Pages {
    @Query("SELECT * FROM Page WHERE slot=:slot ORDER BY part")
    suspend fun read(slot: String): List<Page>

    @Query("DELETE FROM Page WHERE slot=:slot") suspend fun clear(slot: String)

    @Insert suspend fun add(parts: List<Page>)

    @Query("SELECT COALESCE(MAX(revision),0) FROM Receipt") fun revisions(): Flow<Long>

    @Query("SELECT COALESCE(MAX(revision),0) FROM Receipt") suspend fun revision(): Long

    @Query("SELECT EXISTS(SELECT 1 FROM Receipt WHERE id=:id)")
    suspend fun applied(id: String): Boolean

    @Insert suspend fun mark(row: Receipt)
}

@Database(entities = [Page::class, Receipt::class], version = 2)
abstract class Journal : RoomDatabase() {
    abstract fun pages(): Pages

    companion object {
        val upgrade =
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS Receipt (id TEXT NOT NULL PRIMARY KEY, revision INTEGER NOT NULL)"
                    )
                }
            }
    }
}

data class Snapshot(val book: Obj, val revision: Long)

fun opId() = UUID.randomUUID().toString()

class Repository(private val db: Journal) {
    private val dao = db.pages()

    private suspend fun load(slot: String): Obj? {
        val chunks = dao.read(slot)
        if (chunks.isEmpty()) return null
        val stream = java.io.ByteArrayOutputStream()
        chunks.forEachIndexed { index, p ->
            check(index == p.part)
            stream.write(p.bytes)
        }
        return Json.parseToJsonElement(stream.toString("UTF-8")) as Obj
    }

    private suspend fun write(slot: String, data: Obj) {
        val bytes = data.toString().encodeToByteArray()
        require(bytes.size < LIMIT - 4096) { "ข้อมูลเกินพื้นที่ต่อสมุด" }
        dao.clear(slot)
        dao.add(
            (bytes.indices step 131072).mapIndexed { index, offset ->
                Page(slot, index, bytes.copyOfRange(offset, minOf(offset + 131072, bytes.size)))
            }
        )
    }

    suspend fun current() =
        db.withTransaction { Snapshot(load("live") ?: blankBook, dao.revision()) }

    val state = dao.revisions().distinctUntilChanged().map { current() }

    suspend fun apply(
        id: String,
        expected: Long,
        backup: Boolean = false,
        edit: (Obj) -> Obj,
    ): Snapshot? =
        db.withTransaction {
            if (dao.applied(id)) return@withTransaction null
            check(dao.revision() == expected) { "ข้อมูลเปลี่ยนแล้ว กรุณาตรวจอีกครั้ง" }
            val before = load("live") ?: blankBook
            val after = edit(before)
            validate(after)
            if (backup) write("restore", before)
            write("undo", before)
            write("live", after)
            dao.mark(Receipt(id, expected + 1))
            Snapshot(checkNotNull(load("live")), expected + 1)
        }

    suspend fun revert(expected: Long, restore: Boolean = false) =
        db.withTransaction {
            val prior = load(if (restore) "restore" else "undo") ?: error("ยังไม่มีจุดกู้คืน")
            apply(opId(), expected) { prior }
        }
}
