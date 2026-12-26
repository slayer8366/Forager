package com.zynergylabs.forager.app.data.repository

import android.app.Application
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.domain.model.LogPhoto
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.time.LocalDate
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * `RoomMushroomLogRepository` against a real in-memory Room database (piece B): the cases of the common
 * `FindsRoomDatabaseContract`, which runs only in Forager-iOS, repeated here so that CI runs them on Android. Each case
 * reads the tables back through the DAO's own queries, so a row left behind is seen as a row. Added because no earlier
 * `:app` test read the photo references a find's delete leaves (the planted control "a find's delete that leaves its
 * photo rows" had nothing in `:app` to turn red).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FindsDatabaseRowsTest {

    private var database: ForagerDatabase? = null

    private fun openDatabase(): ForagerDatabase =
        Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Application>(), ForagerDatabase::class.java)
            .build().also { database = it }

    @After
    fun close() {
        database?.close()
    }

    private val day = localDateOf(2026, 9, 30)
    private fun find(id: String, on: LocalDate = day) = MushroomLogEntry.draft(id = id, location = null, date = on).copy(isDraft = false)

    @Test
    fun aFindsDeleteLeavesNoneOfItsPhotoRows() = runTest {
        val dao = openDatabase().mushroomLogDao()
        val repository = RoomMushroomLogRepository(dao)
        repository.save(find("f1")).getOrThrow()
        repository.save(find("f2")).getOrThrow()
        for (p in listOf("p1", "p2")) repository.addPhotoToGallery(LogPhoto(p, "photos/$p.jpg", 1L)).getOrThrow()
        repository.attachPhotoToEntry("f1", "p1").getOrThrow()
        repository.attachPhotoToEntry("f1", "p2").getOrThrow()
        repository.attachPhotoToEntry("f2", "p2").getOrThrow()
        repository.delete("f1").getOrThrow()
        assertEquals(listOf("f2"), dao.getAllEntries().map { it.id })
        assertEquals(listOf("f2" to "p2"), dao.getAllCrossRefs().map { it.entryId to it.photoId })
        assertEquals(setOf("p1", "p2"), dao.getAllPhotos().map { it.id }.toSet())
    }

    @Test
    fun aCommittedDraftLeavesNoDraftRowAndNoDraftReference() = runTest {
        val dao = openDatabase().mushroomLogDao()
        val repository = RoomMushroomLogRepository(dao)
        repository.save(find("f1")).getOrThrow()
        val draft = find("d1").copy(isDraft = true, draftOfEntryId = "f1")
        repository.save(draft).getOrThrow()
        repository.addPhotoToGallery(LogPhoto("p1", "photos/p1.jpg", 1L)).getOrThrow()
        repository.attachPhotoToEntry("d1", "p1").getOrThrow()
        repository.commitDraft("d1", draft.copy(id = "f1", isDraft = false, draftOfEntryId = null)).getOrThrow()
        assertEquals(listOf("f1"), dao.getAllEntries().map { it.id })
        assertEquals(listOf("f1" to "p1"), dao.getAllCrossRefs().map { it.entryId to it.photoId })
    }

    @Test
    fun aGalleryPhotosDeleteLeavesNoReferenceToIt() = runTest {
        val dao = openDatabase().mushroomLogDao()
        val repository = RoomMushroomLogRepository(dao)
        repository.save(find("f1")).getOrThrow()
        repository.save(find("f2")).getOrThrow()
        repository.addPhotoToGallery(LogPhoto("p1", "photos/p1.jpg", 1L)).getOrThrow()
        repository.attachPhotoToEntry("f1", "p1").getOrThrow()
        repository.attachPhotoToEntry("f2", "p1").getOrThrow()
        repository.deletePhotoFromGallery("p1").getOrThrow()
        assertTrue(dao.getAllPhotos().isEmpty())
        assertTrue(dao.getAllCrossRefs().isEmpty())
    }

    @Test
    fun theFindsOfADayAreThatDaysOnly() = runTest {
        val repository = RoomMushroomLogRepository(openDatabase().mushroomLogDao())
        repository.save(find("before", localDateOf(2026, 9, 29))).getOrThrow()
        repository.save(find("on-1")).getOrThrow()
        repository.save(find("after", localDateOf(2026, 10, 1))).getOrThrow()
        assertEquals(listOf("on-1"), repository.getForDay("2026-09-30").getOrThrow().map { it.id })
    }

    @Test
    fun aFindRoundTripsThroughTheTable() = runTest {
        val repository = RoomMushroomLogRepository(openDatabase().mushroomLogDao())
        val entry = find("f1").copy(notes = "a, b␟c", ownIdentification = "Amanita")
        repository.save(entry).getOrThrow()
        assertEquals(listOf(entry), repository.getAll().getOrThrow())
    }
}
