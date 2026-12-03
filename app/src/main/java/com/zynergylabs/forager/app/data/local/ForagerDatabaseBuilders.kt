package com.zynergylabs.forager.app.data.local

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.zynergylabs.forager.app.BuildConfig

// ForagerDatabase's Android builders. They lived in its companion until the database moved to :shared's common code
// (dispatch 2026-12-03-04; the owner, "Shape B (Recommended)", RECORD -2248), which has no Context, no BuildConfig and no
// AndroidSQLiteDriver. They are extensions on the companion, bodies unchanged, so every call site still reads
// `ForagerDatabase.create(...)`; outside this package the extension is imported.

// The driver (Room 3, dispatch 2026-12-03-01): AndroidSQLiteDriver, the platform's own SQLite, the one Room 2.8.4 reached
// through its open helper and the one RoomJournalBackup folds and reads snapshots with. Room 3 picks it by default on
// Android; it is named here so the choice is visible. Not the bundled driver, which would ship a second SQLite in the APK.
/**
 * [isDebug] defaults to [BuildConfig.DEBUG] — the parameter exists so a test can force the
 * release path (`isDebug = false`) against a real missing-migration scenario without needing
 * an actual release build variant, not so a caller has a reason to override it.
 */
fun ForagerDatabase.Companion.create(context: Context, isDebug: Boolean = BuildConfig.DEBUG, name: String = ForagerDatabase.DATABASE_NAME): ForagerDatabase {
    val builder = Room.databaseBuilder(
        context.applicationContext,
        ForagerDatabase::class.java,
        name,
    ).setDriver(AndroidSQLiteDriver()).addMigrations(*ForagerDatabase.ALL_MIGRATIONS)
    // Debug-only — see ForagerDatabase's own doc comment ("Destructive fallback, debug-only") for
    // why release must never wipe a database instead of crashing on a missing migration.
    if (isDebug) {
        builder.fallbackToDestructiveMigration(true)
    }
    return builder.build()
}

/**
 * A database opened over the file at [absolutePath], for **restoring a backup**: the registered
 * migrations run on that file (a scratch copy, never the live database) and there is **no
 * destructive fallback in any build**. The debug fallback would answer a missing migration by
 * silently handing back an empty database, which for a restore is the worst outcome: the user's
 * backup would be "restored" into nothing. A missing path throws instead.
 */
fun ForagerDatabase.Companion.openForRestore(context: Context, absolutePath: String): ForagerDatabase =
    Room.databaseBuilder(context.applicationContext, ForagerDatabase::class.java, absolutePath)
        .setDriver(AndroidSQLiteDriver())
        .addMigrations(*ForagerDatabase.ALL_MIGRATIONS)
        .build()
