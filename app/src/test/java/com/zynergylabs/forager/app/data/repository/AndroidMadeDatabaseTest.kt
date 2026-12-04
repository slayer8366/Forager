package com.zynergylabs.forager.app.data.repository

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.data.local.create
import com.zynergylabs.forager.app.domain.TIMESTAMP_MILLIS_NON_ZERO_RULE
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The two Android-made fixture databases (dispatch 2026-12-04-02; the owner, RECORD -2268: "Emulator file + Robolectric check
 * (Recommended)", "a fixture written on the Android emulator (Android's own SQLite), committed and read back by every CI run;
 * plus the Robolectric writer kept as a byte-for-byte CI check on Forager's write path, its file beside the emulator's").
 *
 * - **The emulator's file** (`forager-emulator.db`) is the fixture for Forager-iOS: written by
 *   `app/src/androidTest/.../AndroidMadeDatabaseOnEmulatorTest` on an Android emulator, so by the system image's own SQLite.
 *   CI cannot write it; here it is held to [EMULATOR_SHA256] and read back through the shared repositories on every run.
 *   A deliberate change (a schema version, a new value) means running that test again and updating the hash.
 * - **Robolectric's file** (`forager-robolectric.db`) is written here on every run, through Android's framework SQLite classes
 *   and `AndroidSQLiteDriver`, over Robolectric's native runtime, a SQLite built for the test machine, not a phone's own
 *   library. It is held to the committed file byte for byte; the bytes this build wrote are left at
 *   `app/build/android-made-database/forager-robolectric.db`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidMadeDatabaseTest {

    private val context: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun `the committed Robolectric fixture is exactly what Android's driver writes here`() {
        val written = runBlocking {
            val file = context.getDatabasePath("android-made-written.db")
            for (f in listOf(file, File(file.path + "-wal"), File(file.path + "-shm"), File(file.path + "-journal"))) f.delete()
            val database = ForagerDatabase.create(context, isDebug = false, name = file.name)
            try {
                AndroidMadeDatabase.write(database, file)
            } finally {
                database.close()
            }
            val wal = File(file.path + "-wal")
            assertTrue("a WAL left with ${wal.length()} bytes after closing", !wal.exists() || wal.length() == 0L)
            file.readBytes()
        }
        val forCommit = File(System.getProperty("user.dir"), "build/android-made-database/forager-robolectric.db")
        forCommit.parentFile!!.mkdirs()
        forCommit.writeBytes(written)

        val committed = resource(AndroidMadeDatabase.ROBOLECTRIC_RESOURCE)
        assertEquals("the committed fixture's length; this build wrote $forCommit", written.size, committed.size)
        val firstDifference = written.indices.firstOrNull { written[it] != committed[it] }
        assertEquals("the first byte where the committed fixture differs; this build wrote $forCommit", null, firstDifference)
    }

    @Test
    fun `the committed emulator fixture is the file the emulator wrote`() {
        assertEquals(EMULATOR_SHA256, sha256(resource(AndroidMadeDatabase.EMULATOR_RESOURCE)))
    }

    @Test
    fun `the emulator fixture reads back through the shared repositories`() = assertReadsBack(AndroidMadeDatabase.EMULATOR_RESOURCE)

    @Test
    fun `the Robolectric fixture reads back through the shared repositories`() = assertReadsBack(AndroidMadeDatabase.ROBOLECTRIC_RESOURCE)

    @Test
    fun `the emulator writer's values are these, byte for byte`() {
        val path = "com/zynergylabs/forager/app/data/repository/AndroidMadeDatabase.kt"
        val here = File(System.getProperty("user.dir"), "src/test/java/$path")
        val emulator = File(System.getProperty("user.dir"), "src/androidTest/java/$path")
        assertTrue("$here", here.isFile)
        assertTrue("$emulator", emulator.isFile)
        assertEquals(here.readText(), emulator.readText())
    }

    /** What Forager-iOS repeats on its side: the file copied to a writable place, opened, and read through the repositories. */
    private fun assertReadsBack(name: String): Unit = runBlocking {
        val copy = context.getDatabasePath("android-made-read.db")
        copy.parentFile!!.mkdirs()
        copy.writeBytes(resource(name))
        val database = ForagerDatabase.create(context, isDebug = false, name = copy.name)
        try {
            val tracks = RoomTrackRepository(database.trackDao())
            val waypoints = RoomWaypointRepository(database.waypointDao())

            assertEquals(AndroidMadeDatabase.walkAsRead, tracks.getById(AndroidMadeDatabase.WALK_ID).getOrThrow())
            assertEquals(AndroidMadeDatabase.openAsRead, tracks.getById(AndroidMadeDatabase.OPEN_ID).getOrThrow())
            assertEquals(
                (AndroidMadeDatabase.firstBatch + AndroidMadeDatabase.secondBatch).map {
                    if (it == AndroidMadeDatabase.withMilliseconds) {
                        TrackPointRecord(it, kept = false, excludedByRule = TIMESTAMP_MILLIS_NON_ZERO_RULE)
                    } else {
                        TrackPointRecord(it, kept = true)
                    }
                },
                tracks.getFullRecord(AndroidMadeDatabase.WALK_ID).getOrThrow(),
            )
            assertEquals(
                listOf(AndroidMadeDatabase.origin, AndroidMadeDatabase.end),
                waypoints.getForTrack(AndroidMadeDatabase.WALK_ID).getOrThrow(),
            )
            assertEquals(AndroidMadeDatabase.origin, waypoints.getById(AndroidMadeDatabase.origin.id).getOrThrow())
            assertEquals(AndroidMadeDatabase.loose, waypoints.getById(AndroidMadeDatabase.loose.id).getOrThrow())
            assertEquals(3, waypoints.getAll().getOrThrow().size)
            assertTrue(tracks.endIfOpen(AndroidMadeDatabase.OPEN_ID, AndroidMadeDatabase.WALK_ENDED_AT).getOrThrow())
            assertFalse(tracks.endIfOpen(AndroidMadeDatabase.WALK_ID, AndroidMadeDatabase.WALK_ENDED_AT).getOrThrow())
        } finally {
            database.close()
        }
    }

    private fun resource(name: String): ByteArray =
        checkNotNull(javaClass.classLoader!!.getResourceAsStream(name)) { "no committed fixture at $name" }.use { it.readBytes() }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private companion object {
        /** `forager-emulator.db` as the emulator wrote it (docs/audits/2026-12-04-shared-repositories.md, section 12). */
        const val EMULATOR_SHA256 = "f835ed4ce3e2015b3e1b50170f7b437cbbfc35607771301634bf901ce940c463"
    }
}
