package com.zynergylabs.forager.app.data.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.domain.RestoreMode
import java.io.ByteArrayInputStream
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Backup both ways across two builds of the app (dispatch 2026-12-03-01, step 3 items 3 and 4; the owner, Forager-iOS RECORD
 * -245: backup across the apps, "Yes, both ways"). One build **writes** a full journal's archive, the dump of its tables and
 * photo files, its closed database file, and what restoring that archive on an empty phone of the same build gives (a restore
 * gives offline regions new ids, so a restore is compared with a restore); another build **reads** that folder: it restores the
 * archive (Replace) on an empty phone and must reach exactly what the writing build reached, tables and photo files, then opens
 * the database file in place, as an app update would, and must read back the writing phone's own dump.
 *
 * Across two builds it is run by hand: `FORAGER_CROSS_BUILD_WRITE` or `FORAGER_CROSS_BUILD_READ` names the folder (environment
 * variables, so neither build needs a build-file change; run Gradle with `--no-daemon` and `--rerun`, so the test JVM sees them
 * and the test task is not taken as up to date). In an ordinary run neither is set and each case uses a folder of its own that
 * this same build writes, so both run, and pass, as a round trip within one build; nothing is skipped (CI fails any skip not on
 * its allowlist). The class names nothing that differs between Room 2.8.4 and Room 3.0.3, so the same file compiles in a build of
 * either; that is how it was run against `d4475197b` and the Room 3 branch (the report, `docs/audits/2026-12-03-room3-android.md`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupCrossBuildTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    // Every phone's database is closed after the case, pass or fail (the owner, RECORD -2237).
    private val phones = mutableListOf<Phone>()

    private fun phone(name: String) = Phone(context, name, tmp.root).also { phones += it }

    @After
    fun tearDown() {
        phones.forEach { it.close() }
    }

    @Test
    fun `write - a full journal's archive, its dump, its photo files and its closed database file`() {
        val dir = System.getenv("FORAGER_CROSS_BUILD_WRITE")?.let(::File) ?: tmp.newFolder("cross")
        writeTo(dir)
        assertEquals(
            "what the folder holds",
            listOf(ARCHIVE, DUMP, FILES, LIVE, RESTORED).sorted(),
            dir.listFiles().orEmpty().map { it.name }.sorted(),
        )
        assertEquals(
            "the archive's entries, in order",
            listOf("manifest.json", "forager.db", "photos/p1.jpg", "photos/p2.jpg", "photos/p3.jpg", "photos/p4.jpg"),
            readZip(File(dir, ARCHIVE).readBytes()).keys.toList(),
        )
    }

    /** The writing side: see the class doc. */
    private fun writeTo(dir: File) {
        dir.mkdirs()
        val phone = phone("cross-write.db")
        phone.seedFullJournal()
        File(dir, ARCHIVE).writeBytes(phone.backUp())
        File(dir, DUMP).writeText(render(phone.dump()))
        phone.close()
        val selfRestored = phone("cross-self-restore.db")
        runBlocking { selfRestored.service.restore(ByteArrayInputStream(File(dir, ARCHIVE).readBytes()), RestoreMode.REPLACE) }.getOrThrow()
        File(dir, RESTORED).writeText(render(selfRestored.dump()))
        File(dir, FILES).writeText(render(selfRestored.files()))
        selfRestored.close()
        // Closed, so the WAL has been checkpointed into the file: this is the file an update finds on the phone.
        phone.databaseFile.copyTo(File(dir, LIVE), overwrite = true)
    }

    @Test
    fun `read - the other build's archive restores whole, and its database file opens in place with every row`() {
        val dir = System.getenv("FORAGER_CROSS_BUILD_READ")?.let(::File) ?: tmp.newFolder("cross").also { writeTo(it) }
        val expectedDump = File(dir, DUMP).readText()
        val expectedRestore = File(dir, RESTORED).readText()

        val restored = phone("cross-read.db")
        runBlocking { restored.service.restore(ByteArrayInputStream(File(dir, ARCHIVE).readBytes()), RestoreMode.REPLACE) }.getOrThrow()
        assertEquals("tables after restoring the other build's archive", expectedRestore, render(restored.dump()))
        assertEquals("photo files after restoring the other build's archive", File(dir, FILES).readText(), render(restored.files()))
        restored.close()

        val inPlace = context.getDatabasePath("cross-in-place.db")
        inPlace.parentFile?.mkdirs()
        File(dir, LIVE).copyTo(inPlace, overwrite = true)
        val updated = phone("cross-in-place.db")
        assertEquals("tables in the other build's database file, opened in place", expectedDump, render(updated.dump()))
        updated.close()
    }

    private fun render(dump: Map<String, Any>): String =
        dump.toSortedMap().entries.joinToString("\n") { (key, value) ->
            if (value is List<*>) value.joinToString("\n") { "$key\t$it" } else "$key\t$value"
        } + "\n"

    private companion object {
        const val ARCHIVE = "archive.zip"
        const val DUMP = "dump.txt"
        const val FILES = "files.txt"
        const val LIVE = "live.db"
        const val RESTORED = "restored.txt"
    }
}
