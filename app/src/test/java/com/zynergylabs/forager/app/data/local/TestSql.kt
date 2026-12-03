package com.zynergylabs.forager.app.data.local

import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.database.sqlite.SQLiteDatabase
import androidx.room3.RoomDatabase
import androidx.room3.useReaderConnection
import androidx.room3.useWriterConnection
import androidx.sqlite.SQLITE_DATA_BLOB
import androidx.sqlite.SQLITE_DATA_FLOAT
import androidx.sqlite.SQLITE_DATA_INTEGER
import androidx.sqlite.SQLITE_DATA_NULL
import androidx.sqlite.SQLiteStatement
import kotlinx.coroutines.runBlocking

/**
 * Plain SQL on a Room 3 database for the tests: what they did through Room 2.8.4's `openHelper` (dispatch 2026-12-03-01).
 *
 * Not `room3-sqlite-wrapper`'s `getSupportWrapper()`: that caches its wrapper in a static `WeakHashMap` whose value holds its
 * key strongly, so every database read through it stayed alive for the rest of the test JVM, and with it the test's
 * Robolectric `Application` (the leak the owner ruled on, RECORD -2237: "Fix the leak"). This keeps nothing: each call takes a
 * connection from Room, runs one statement, and gives it back. Reads come back as a [MatrixCursor], so the tests' `Cursor` code
 * is unchanged. Writes go through `useWriterConnection`, which also refreshes Room's invalidation tracker afterwards.
 */
internal class TestSql(private val database: RoomDatabase) {

    fun execSQL(sql: String) = execSQL(sql, emptyArray())

    fun execSQL(sql: String, bindArgs: Array<out Any?>) {
        runBlocking { database.useWriterConnection { it.usePrepared(sql) { s -> s.bindAll(bindArgs); s.step() } } }
    }

    fun query(sql: String): Cursor = query(sql, emptyArray())

    fun query(sql: String, bindArgs: Array<out Any?>): Cursor =
        runBlocking { database.useReaderConnection { it.usePrepared(sql) { s -> s.bindAll(bindArgs); s.toCursor() } } }

    /**
     * One row, as `SupportSQLiteDatabase.insert` took it; [conflictAlgorithm] is one of `SQLiteDatabase.CONFLICT_*`. A failed
     * insert throws with SQLite's message (the tests check `!= -1L` and get the exception instead, which says more).
     */
    fun insert(table: String, conflictAlgorithm: Int, values: ContentValues): Long {
        val columns = values.keySet().toList()
        val sql = "INSERT${CONFLICT_CLAUSES[conflictAlgorithm]} INTO `$table` (${columns.joinToString { "`$it`" }}) " +
            "VALUES (${columns.joinToString { "?" }})"
        val args = Array<Any?>(columns.size) { values.get(columns[it]) }
        return runBlocking {
            database.useWriterConnection { c ->
                c.usePrepared(sql) { s -> s.bindAll(args); s.step() }
                c.usePrepared("SELECT last_insert_rowid()") { s -> s.step(); s.getLong(0) }
            }
        }
    }

    val version: Int
        get() = runBlocking { database.useReaderConnection { it.usePrepared("PRAGMA user_version") { s -> s.step(); s.getInt(0) } } }

    private fun SQLiteStatement.bindAll(args: Array<out Any?>) {
        args.forEachIndexed { i, value ->
            val index = i + 1
            when (value) {
                null -> bindNull(index)
                is Long -> bindLong(index, value)
                is Int -> bindLong(index, value.toLong())
                is Short -> bindLong(index, value.toLong())
                is Byte -> bindLong(index, value.toLong())
                is Boolean -> bindLong(index, if (value) 1L else 0L)
                is Double -> bindDouble(index, value)
                is Float -> bindDouble(index, value.toDouble())
                is String -> bindText(index, value)
                is ByteArray -> bindBlob(index, value)
                else -> throw IllegalArgumentException("cannot bind a ${value::class.java.name} at index $index")
            }
        }
    }

    private fun SQLiteStatement.toCursor(): Cursor {
        val names = getColumnNames().toTypedArray()
        val cursor = MatrixCursor(names)
        while (step()) {
            cursor.addRow(
                Array<Any?>(names.size) { i ->
                    when (getColumnType(i)) {
                        SQLITE_DATA_NULL -> null
                        SQLITE_DATA_INTEGER -> getLong(i)
                        SQLITE_DATA_FLOAT -> getDouble(i)
                        SQLITE_DATA_BLOB -> getBlob(i)
                        else -> getText(i)
                    }
                },
            )
        }
        return cursor
    }

    private companion object {
        val CONFLICT_CLAUSES = mapOf(
            SQLiteDatabase.CONFLICT_NONE to "",
            SQLiteDatabase.CONFLICT_ROLLBACK to " OR ROLLBACK",
            SQLiteDatabase.CONFLICT_ABORT to " OR ABORT",
            SQLiteDatabase.CONFLICT_FAIL to " OR FAIL",
            SQLiteDatabase.CONFLICT_IGNORE to " OR IGNORE",
            SQLiteDatabase.CONFLICT_REPLACE to " OR REPLACE",
        )
    }
}

/** See [TestSql]. A new one per call is cheap and holds nothing. */
internal fun RoomDatabase.testSql(): TestSql = TestSql(this)
