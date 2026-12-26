package com.zynergylabs.forager.app.data.repository

import com.zynergylabs.forager.app.data.local.LogEntryPhotoCrossRef
import com.zynergylabs.forager.app.data.local.LogPhotoEntity
import com.zynergylabs.forager.app.data.local.MushroomLogDao
import com.zynergylabs.forager.app.data.local.MushroomLogEntryEntity
import com.zynergylabs.forager.app.domain.model.CapDecoration
import com.zynergylabs.forager.app.domain.model.CapShape
import com.zynergylabs.forager.app.domain.model.Feature
import com.zynergylabs.forager.app.domain.model.HymenophoreDetails
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.LogPhoto
import com.zynergylabs.forager.app.domain.model.LogSyncState
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.Observed
import com.zynergylabs.forager.app.domain.model.SporePrint
import com.zynergylabs.forager.app.domain.model.SporePrintColor
import com.zynergylabs.forager.app.domain.time.instantOfEpochMilli
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `RoomMushroomLogRepository`'s rules on both phones (piece B), over an in-memory DAO ([FindsInMemoryMushroomLogDao]) that
 * runs the shared DAO's own transaction code: the columns it writes, the values it reads back, what a delete and a draft
 * commit leave, and the finds of one day. The same against a real database is [FindsRoomDatabaseContract], which
 * Forager-iOS runs.
 */
class FindsRepositoryCommonTest {

    private val day = localDateOf(2026, 9, 30)
    private fun find(id: String, on: com.zynergylabs.forager.app.domain.time.LocalDate = day) =
        MushroomLogEntry.draft(id = id, location = null, date = on).copy(isDraft = false)

    @Test
    fun theColumnsAreAndroidsTexts() = runTest {
        val dao = FindsInMemoryMushroomLogDao()
        val entry = find("f1").copy(
            foundAt = LatLng(lat = 0.004, lng = -0.0071),
            cap = find("x").cap.copy(shape = Observed.Recorded(CapShape.entries.first()), decorations = Feature.Present(CapDecoration.entries.take(2).toSet())),
            hymenophore = find("x").hymenophore.copy(details = Observed.Recorded(HymenophoreDetails.Pores)),
            sporePrint = find("x").sporePrint.copy(details = Observed.Recorded(SporePrint(SporePrintColor.PinkSalmon, localDateOf(2026, 10, 1)))),
            syncState = LogSyncState.Uploaded("obs-1", instantOfEpochMilli(1_759_234_567_890L)),
        )
        RoomMushroomLogRepository(dao).save(entry).getOrThrow()
        val row = dao.entries.getValue("f1")
        assertEquals("2026-09-30", row.foundOn)
        assertEquals(CapShape.entries.first().name, row.capShape)
        assertEquals("PRESENT", row.capDecorationsState)
        assertEquals(CapDecoration.entries.take(2).joinToString(",") { it.name }, row.capDecorationsValue)
        assertEquals("PORES", row.hymenophoreKind)
        assertEquals("PINK_SALMON", row.sporePrintColorKind)
        assertEquals("2026-10-01", row.sporePrintReadOn)
        assertEquals("UPLOADED", row.syncStateKind)
        assertEquals(1_759_234_567_890L, row.syncUploadedAtEpochMillis)
        assertEquals("NOT_OBSERVED", row.annulusState)
        assertEquals(0.004, row.lat)
        assertEquals(listOf(entry), RoomMushroomLogRepository(dao).getAll().getOrThrow())
    }

    @Test
    fun aFindsDeleteLeavesNoneOfItsPhotoRowsAndKeepsAnothersFindsRows() = runTest {
        val dao = FindsInMemoryMushroomLogDao()
        val repository = RoomMushroomLogRepository(dao)
        repository.save(find("f1")).getOrThrow()
        repository.save(find("f2")).getOrThrow()
        for (p in listOf("p1", "p2")) repository.addPhotoToGallery(LogPhoto(p, "photos/$p.jpg", 1L)).getOrThrow()
        repository.attachPhotoToEntry("f1", "p1").getOrThrow()
        repository.attachPhotoToEntry("f1", "p2").getOrThrow()
        repository.attachPhotoToEntry("f2", "p2").getOrThrow()
        repository.delete("f1").getOrThrow()
        assertEquals(listOf("f2"), dao.entries.keys.toList())
        assertEquals(listOf(LogEntryPhotoCrossRef("f2", "p2")), dao.crossRefs)
        assertEquals(setOf("p1", "p2"), dao.photos.keys, "the gallery keeps its photos; a find's delete only drops its references")
    }

    @Test
    fun theFindsOfADayAreThatDaysOnly() = runTest {
        val repository = RoomMushroomLogRepository(FindsInMemoryMushroomLogDao())
        repository.save(find("before", localDateOf(2026, 9, 29))).getOrThrow()
        repository.save(find("on-1")).getOrThrow()
        repository.save(find("after", localDateOf(2026, 10, 1))).getOrThrow()
        repository.save(find("on-2")).getOrThrow()
        assertEquals(listOf("on-1", "on-2"), repository.getForDay("2026-09-30").getOrThrow().map { it.id })
        assertTrue(repository.getForDay("2026-09-28").getOrThrow().isEmpty())
    }

    @Test
    fun committingADraftMovesItsPhotosAndLeavesNoDraftRow() = runTest {
        val dao = FindsInMemoryMushroomLogDao()
        val repository = RoomMushroomLogRepository(dao)
        repository.save(find("f1")).getOrThrow()
        val draft = find("d1").copy(isDraft = true, draftOfEntryId = "f1")
        repository.save(draft).getOrThrow()
        repository.addPhotoToGallery(LogPhoto("p1", "photos/p1.jpg", 1L)).getOrThrow()
        repository.attachPhotoToEntry("d1", "p1").getOrThrow()
        repository.commitDraft("d1", draft.copy(id = "f1", isDraft = false, draftOfEntryId = null)).getOrThrow()
        assertEquals(listOf("f1"), dao.entries.keys.toList())
        assertEquals(listOf(LogEntryPhotoCrossRef("f1", "p1")), dao.crossRefs)
    }

    @Test
    fun deletingAGalleryPhotoDropsEveryReferenceToIt() = runTest {
        val dao = FindsInMemoryMushroomLogDao()
        val repository = RoomMushroomLogRepository(dao)
        repository.save(find("f1")).getOrThrow()
        repository.save(find("f2")).getOrThrow()
        repository.addPhotoToGallery(LogPhoto("p1", "photos/p1.jpg", 1L)).getOrThrow()
        repository.attachPhotoToEntry("f1", "p1").getOrThrow()
        repository.attachPhotoToEntry("f2", "p1").getOrThrow()
        repository.deletePhotoFromGallery("p1").getOrThrow()
        assertTrue(dao.photos.isEmpty() && dao.crossRefs.isEmpty())
    }

    @Test
    fun aStoredKindThePhoneCannotReadIsAFailureNamingIt() = runTest {
        val dao = FindsInMemoryMushroomLogDao()
        RoomMushroomLogRepository(dao).save(find("f1")).getOrThrow()
        dao.entries["f1"] = dao.entries.getValue("f1").copy(hymenophoreKind = "GILLZ")
        val failure = RoomMushroomLogRepository(dao).getAll().exceptionOrNull()
        assertEquals("Unknown hymenophore kind 'GILLZ' on entry 'f1'", failure?.message)
    }
}

/**
 * `MushroomLogDao` in memory, for common tests: each abstract query answered from lists kept in insertion order; the DAO's
 * own `open` transactions (delete with cross-references, commit a draft, delete a photo) are the shared code, unchanged.
 */
internal class FindsInMemoryMushroomLogDao : MushroomLogDao() {
    val entries = linkedMapOf<String, MushroomLogEntryEntity>()
    val photos = linkedMapOf<String, LogPhotoEntity>()
    val crossRefs = mutableListOf<LogEntryPhotoCrossRef>()
    override suspend fun getAllEntries() = entries.values.toList()
    override suspend fun getEntriesForDay(foundOnKey: String) = entries.values.filter { it.foundOn == foundOnKey }
    override suspend fun getAllPhotos() = photos.values.toList()
    override suspend fun getAllCrossRefs() = crossRefs.toList()
    override suspend fun getCrossRefsForEntry(entryId: String) = crossRefs.filter { it.entryId == entryId }
    override suspend fun upsertEntry(entity: MushroomLogEntryEntity) { entries[entity.id] = entity }
    override suspend fun insertPhoto(photo: LogPhotoEntity) { photos[photo.id] = photo }
    override suspend fun updatePhotoLocation(photoId: String, latitude: Double, longitude: Double) {
        photos[photoId]?.let { photos[photoId] = it.copy(latitude = latitude, longitude = longitude) }
    }
    override suspend fun insertCrossRef(crossRef: LogEntryPhotoCrossRef) { if (crossRef !in crossRefs) crossRefs += crossRef }
    override suspend fun deleteCrossRef(entryId: String, photoId: String) { crossRefs.removeAll { it.entryId == entryId && it.photoId == photoId } }
    override suspend fun deleteCrossRefsForEntry(entryId: String) { crossRefs.removeAll { it.entryId == entryId } }
    override suspend fun deleteEntryById(id: String) { entries.remove(id) }
    override suspend fun deleteCrossRefsForPhoto(photoId: String) { crossRefs.removeAll { it.photoId == photoId } }
    override suspend fun deletePhotoById(id: String) { photos.remove(id) }
}
