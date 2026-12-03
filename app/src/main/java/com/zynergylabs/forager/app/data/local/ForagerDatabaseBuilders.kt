package com.zynergylabs.forager.app.data.local

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.zynergylabs.forager.app.BuildConfig

// PROBE (shared-database-probe, throwaway): ForagerDatabase's Android builders, moved out of its companion because
// :shared's common code has no Context, no BuildConfig and no AndroidSQLiteDriver. Bodies unchanged; extensions on the
// companion so `ForagerDatabase.create(...)` still reads the same at each call site (an import is added outside this package).

fun ForagerDatabase.Companion.create(context: Context, isDebug: Boolean = BuildConfig.DEBUG, name: String = ForagerDatabase.DATABASE_NAME): ForagerDatabase {
    val builder = Room.databaseBuilder(
        context.applicationContext,
        ForagerDatabase::class.java,
        name,
    ).setDriver(AndroidSQLiteDriver()).addMigrations(*ForagerDatabase.ALL_MIGRATIONS)
    if (isDebug) {
        builder.fallbackToDestructiveMigration(true)
    }
    return builder.build()
}

fun ForagerDatabase.Companion.openForRestore(context: Context, absolutePath: String): ForagerDatabase =
    Room.databaseBuilder(context.applicationContext, ForagerDatabase::class.java, absolutePath)
        .setDriver(AndroidSQLiteDriver())
        .addMigrations(*ForagerDatabase.ALL_MIGRATIONS)
        .build()
