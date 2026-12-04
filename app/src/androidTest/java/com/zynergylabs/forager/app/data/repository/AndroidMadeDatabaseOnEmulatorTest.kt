package com.zynergylabs.forager.app.data.repository

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.room3.useReaderConnection
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.data.local.create
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Writes `forager-emulator.db`, the fixture database for Forager-iOS, on an Android emulator or phone, so by the system
 * image's own SQLite (dispatch 2026-12-04-02; the owner, RECORD -2268: "Emulator file + Robolectric check (Recommended)").
 * Not run by CI (it runs no instrumented tests); run by hand when the fixture must change:
 *
 * ```
 * ./gradlew :app:installDebug :app:installDebugAndroidTest
 * adb shell am instrument -w -e class com.zynergylabs.forager.app.data.repository.AndroidMadeDatabaseOnEmulatorTest \
 *   com.zynergylabs.forager.app.test/androidx.test.runner.AndroidJUnitRunner
 * adb exec-out run-as com.zynergylabs.forager.app cat databases/forager-emulator.db \
 *   > app/src/test/resources/fixtures/android-made-database/forager-emulator.db
 * ```
 *
 * then update `AndroidMadeDatabaseTest.EMULATOR_SHA256`. (Not `connectedDebugAndroidTest`, which uninstalls the app, and its
 * database with it, when the run ends.) The file is written through the app's own builder and the shared
 * repositories ([AndroidMadeDatabase.write], the same text the Robolectric writer uses), checkpointed and closed. The
 * device, its SQLite and the file's SHA-256 go to logcat under the tag `AndroidMadeDatabase`.
 */
@RunWith(AndroidJUnit4::class)
class AndroidMadeDatabaseOnEmulatorTest {

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun writesTheFixture(): Unit = runBlocking {
        val name: Int = "forager-emulator.db"
        val file = context.getDatabasePath(name)
        for (f in listOf(file, File(file.path + "-wal"), File(file.path + "-shm"), File(file.path + "-journal"))) f.delete()
        val database = ForagerDatabase.create(context, isDebug = false, name = name)
        val sqlite = try {
            AndroidMadeDatabase.write(database, file)
            database.useReaderConnection { c -> c.usePrepared("SELECT sqlite_version()") { s -> s.step(); s.getText(0) } }
        } finally {
            database.close()
        }
        val wal = File(file.path + "-wal")
        assertTrue("a WAL left with ${wal.length()} bytes after closing", !wal.exists() || wal.length() == 0L)
        val sha = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
        Log.i(
            "AndroidMadeDatabase",
            "device=${Build.FINGERPRINT} sdk=${Build.VERSION.SDK_INT} sqlite=$sqlite bytes=${file.length()} sha256=$sha",
        )
    }
}
