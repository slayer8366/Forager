package com.zynergylabs.forager.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room3.migration.Migration
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals

/**
 * Room 3's [MigrationTestHelper] over one database file, shaped the way these tests used Room 2.8.4's (dispatch 2026-12-03-01).
 *
 * Room 3's helper differs from 2.8.4's in four ways, each absorbed here so the tests keep their seeds and assertions:
 * - it takes one file per helper, where 2.8.4 took a name per call: one [MigrationTestFile] per database name;
 * - its functions are `suspend` and return a `SQLiteConnection`: each call runs to completion and closes that connection, and the
 *   file is then opened as a [SupportSQLiteDatabase] through the platform's own SQLite (the same SQLite the app's driver,
 *   `AndroidSQLiteDriver`, writes with), so `insert`, `query` and `execSQL` in the tests are unchanged;
 * - it refuses to create over an existing file, where 2.8.4 deleted it first: [createDatabase] deletes it first, as 2.8.4 did;
 * - it always validates with `validateUnknownTables = false` (`MigrationTestHelper.android.kt`, 3.0.3), where these tests passed
 *   2.8.4's `validateDroppedTables = true`: [runMigrationsAndValidate] makes that check itself, a table left in the database that
 *   `<version>.json` does not name fails the test, so no coverage is lost.
 *
 * The schema files reach the helper as before, through [SchemaAssets] (`<database class>/<version>.json` in the assets).
 */
internal class MigrationTestFile(val name: String) {
    private val context: Context = ApplicationProvider.getApplicationContext()
    val file: File = context.getDatabasePath(name)
    private val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        file,
        AndroidSQLiteDriver(),
        ForagerDatabase::class,
    )

    /** The database at [version], created from `version.json` (any earlier file of this name deleted first). */
    fun createDatabase(version: Int): SupportSQLiteDatabase {
        file.parentFile?.mkdirs()
        for (f in listOf(file, File(file.path + "-wal"), File(file.path + "-shm"), File(file.path + "-journal"))) {
            if (f.exists()) check(f.delete()) { "could not delete the earlier ${f.name}" }
        }
        runBlocking { helper.createDatabase(version).close() }
        return open(version)
    }

    /** Runs [migrations] on the file up to [version], validated against `version.json`, unknown tables included. */
    fun runMigrationsAndValidate(version: Int, vararg migrations: Migration): SupportSQLiteDatabase {
        runBlocking { helper.runMigrationsAndValidate(version, migrations.toList()).close() }
        assertNoTableBeyondSchema(version)
        return open(version)
    }

    /** What 2.8.4's `validateDroppedTables = true` checked: every table on disk is one `version.json` names. */
    private fun assertNoTableBeyondSchema(version: Int) {
        val onDisk = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite\\_%' ESCAPE '\\' " +
                    "AND name NOT IN ('android_metadata', 'room_master_table')",
                null,
            ).use { c -> buildSet { while (c.moveToNext()) add(c.getString(0)) } }
        }
        val extra = onDisk - SchemaAssets.tables(version)
        assertEquals("tables in $name after migrating to $version that $version.json does not name", emptySet<String>(), extra)
    }

    private fun open(version: Int): SupportSQLiteDatabase =
        FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                    override fun onCreate(db: SupportSQLiteDatabase) = error("$name should already exist at $version")
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                        error("$name is at $oldVersion, expected $newVersion")
                })
                .build(),
        ).apply {
            // Write-ahead logging, as Room 2.8.4's helper opened its databases (its configuration's journal mode, which Room 3's
            // helper also uses): without it the platform would switch the file to a rollback journal on open.
            setWriteAheadLoggingEnabled(true)
        }.writableDatabase
}
