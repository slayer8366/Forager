package com.zynergylabs.forager.app.data.repository

import com.zynergylabs.forager.app.data.local.LogEntryPhotoCrossRef
import com.zynergylabs.forager.app.data.local.LogPhotoEntity
import com.zynergylabs.forager.app.data.local.MushroomLogDao
import com.zynergylabs.forager.app.data.local.MushroomLogEntryEntity
import com.zynergylabs.forager.app.domain.model.AnnulusType
import com.zynergylabs.forager.app.domain.model.Association
import com.zynergylabs.forager.app.domain.model.CapDecoration
import com.zynergylabs.forager.app.domain.model.CapMargin
import com.zynergylabs.forager.app.domain.model.CapShape
import com.zynergylabs.forager.app.domain.model.CapSurface
import com.zynergylabs.forager.app.domain.model.Feature
import com.zynergylabs.forager.app.domain.model.FleshTexture
import com.zynergylabs.forager.app.domain.model.ForestType
import com.zynergylabs.forager.app.domain.model.GillAttachment
import com.zynergylabs.forager.app.domain.model.GillEdge
import com.zynergylabs.forager.app.domain.model.GillSpacing
import com.zynergylabs.forager.app.domain.model.HostHealth
import com.zynergylabs.forager.app.domain.model.HymenophoreDetails
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.LogPhoto
import com.zynergylabs.forager.app.domain.model.LogSyncState
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.Observed
import com.zynergylabs.forager.app.domain.model.SporePrint
import com.zynergylabs.forager.app.domain.model.SporePrintColor
import com.zynergylabs.forager.app.domain.model.StipeBase
import com.zynergylabs.forager.app.domain.model.StipeDetails
import com.zynergylabs.forager.app.domain.model.StipeInterior
import com.zynergylabs.forager.app.domain.model.StipePosition
import com.zynergylabs.forager.app.domain.model.VolvaType
import java.io.File
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The rows `RoomMushroomLogRepository` writes, and the values it reads back, pinned to a golden written by today's code
 * (dispatch 2026-12-26-02, piece B): `app/src/test/resources/fixtures/finds-rows-golden/rows.txt`, made at `pre-main`
 * 98b0ffb3b before the repository moved into `:shared`. After the move the same corpus must give the same lines, so
 * Android's stored bytes are shown unchanged by the move, column by column.
 *
 * The corpus covers every value of every enum column, every sealed variant, each `Feature` state, every sync state, the
 * date edges and texts with the separators the columns use; every place is within 0.01 of 0,0. A row is the entity's
 * `toString()` (every column, in order); a read is the domain value's `toString()`.
 *
 * To remake the golden (only at a commit whose repository is the one to pin), run this class with
 * `FORAGER_WRITE_FINDS_GOLDEN` set to the file to write.
 */
class FindsRowsGoldenTest {

    @Test
    fun everyCorpusFindWritesAndReadsBackTheGoldenRows() = runTest {
        val lines = mutableListOf<String>()
        for ((name, entry) in corpus()) {
            val dao = RecordingDao()
            val repository = RoomMushroomLogRepository(dao)
            repository.save(entry).getOrThrow()
            val row = dao.entries.values.single()
            lines += "WRITE\t$name\t${row.toString().escaped()}"
            lines += "READ\t$name\t${repository.getAll().getOrThrow().single().toString().escaped()}"
        }
        for ((name, photo) in photos()) {
            val dao = RecordingDao()
            val repository = RoomMushroomLogRepository(dao)
            repository.addPhotoToGallery(photo).getOrThrow()
            lines += "PHOTO-WRITE\t$name\t${dao.photos.values.single().toString().escaped()}"
            lines += "PHOTO-READ\t$name\t${repository.getAllPhotos().getOrThrow().single().toString().escaped()}"
        }
        val actual = lines.joinToString("\n", postfix = "\n")
        System.getenv("FORAGER_WRITE_FINDS_GOLDEN")?.let { File(it).writeText(actual) }
        val golden = checkNotNull(javaClass.getResource("/fixtures/finds-rows-golden/rows.txt")) { "golden missing" }.readText()
        val expected = golden.lines().filter { it.isNotEmpty() }
        val got = actual.lines().filter { it.isNotEmpty() }
        assertEquals("rows in the golden", expected.size, got.size)
        expected.zip(got).forEachIndexed { i, (e, g) -> assertEquals("golden line ${i + 1}", e, g) }
    }

    /** One golden line per value: a backslash, a line break and a tab are written as `\\`, `\n` and `\t`. */
    private fun String.escaped(): String = replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t")

    private fun base(id: String): MushroomLogEntry =
        MushroomLogEntry.draft(id = id, location = null, date = LocalDate.of(2026, 9, 30)).copy(isDraft = false)

    private fun corpus(): List<Pair<String, MushroomLogEntry>> {
        val out = mutableListOf<Pair<String, MushroomLogEntry>>()
        fun add(name: String, entry: MushroomLogEntry) { out += name to entry }
        val b = base("find-base")
        add("empty-committed", b)
        add("empty-draft", b.copy(id = "find-draft", isDraft = true))
        add("draft-of", b.copy(id = "find-draft-of", isDraft = true, draftOfEntryId = "find-base"))
        add("place", b.copy(id = "find-place", foundAt = LatLng(lat = 0.004, lng = -0.0071)))
        add("place-zero", b.copy(id = "find-place-zero", foundAt = LatLng(lat = 0.0, lng = -0.0)))
        add("found-at", b.copy(id = "find-found-at", foundAtEpochMillis = 1_759_234_567_890L))
        for (date in listOf(LocalDate.of(1970, 1, 1), LocalDate.of(2000, 2, 29), LocalDate.of(2026, 1, 5), LocalDate.of(9999, 12, 31))) {
            add("found-on-$date", b.copy(id = "find-on-$date", foundOn = date))
        }
        add("texts", b.copy(id = "find-texts", notes = "a, b␟c \"q\" é 🍄\nline", ownIdentification = "Amanita, sp.\t?"))
        add("no-own-id", b.copy(id = "find-no-own-id", ownIdentification = null))
        CapShape.entries.forEach { add("cap-shape-$it", b.copy(id = "cs-$it", cap = b.cap.copy(shape = Observed.Recorded(it)))) }
        CapSurface.entries.forEach { add("cap-surface-$it", b.copy(id = "csu-$it", cap = b.cap.copy(surface = Observed.Recorded(it)))) }
        CapMargin.entries.forEach { add("cap-margin-$it", b.copy(id = "cm-$it", cap = b.cap.copy(margin = Observed.Recorded(it)))) }
        add("cap-decorations-absent", b.copy(id = "cd-absent", cap = b.cap.copy(decorations = Feature.Absent)))
        add("cap-decorations-empty", b.copy(id = "cd-empty", cap = b.cap.copy(decorations = Feature.Present(emptySet()))))
        CapDecoration.entries.forEach { add("cap-decoration-$it", b.copy(id = "cd-$it", cap = b.cap.copy(decorations = Feature.Present(setOf(it))))) }
        add("cap-decorations-all", b.copy(id = "cd-all", cap = b.cap.copy(decorations = Feature.Present(CapDecoration.entries.toSet()), notes = "cap notes")))
        add("pores", b.copy(id = "h-pores", hymenophore = b.hymenophore.copy(details = Observed.Recorded(HymenophoreDetails.Pores))))
        add("teeth", b.copy(id = "h-teeth", hymenophore = b.hymenophore.copy(details = Observed.Recorded(HymenophoreDetails.Teeth))))
        add("smooth", b.copy(id = "h-smooth", hymenophore = b.hymenophore.copy(details = Observed.Recorded(HymenophoreDetails.SmoothOrWrinkled), notes = "h notes")))
        val noGills = HymenophoreDetails.Gills(Observed.NotObserved, Observed.NotObserved, Observed.NotObserved)
        add("gills-unseen", b.copy(id = "g-unseen", hymenophore = b.hymenophore.copy(details = Observed.Recorded(noGills))))
        GillAttachment.entries.forEach { add("gill-attachment-$it", b.copy(id = "ga-$it", hymenophore = b.hymenophore.copy(details = Observed.Recorded(noGills.copy(attachment = Observed.Recorded(it)))))) }
        GillSpacing.entries.forEach { add("gill-spacing-$it", b.copy(id = "gs-$it", hymenophore = b.hymenophore.copy(details = Observed.Recorded(noGills.copy(spacing = Observed.Recorded(it)))))) }
        GillEdge.entries.forEach { add("gill-edge-$it", b.copy(id = "ge-$it", hymenophore = b.hymenophore.copy(details = Observed.Recorded(noGills.copy(edge = Observed.Recorded(it)))))) }
        add("stipe-absent", b.copy(id = "s-absent", stipe = b.stipe.copy(details = Observed.Recorded(StipeDetails.Absent))))
        val stipe = StipeDetails.Present(Observed.NotObserved, Observed.NotObserved, Observed.NotObserved)
        add("stipe-unseen", b.copy(id = "s-unseen", stipe = b.stipe.copy(details = Observed.Recorded(stipe), notes = "s notes")))
        StipePosition.entries.forEach { add("stipe-position-$it", b.copy(id = "sp-$it", stipe = b.stipe.copy(details = Observed.Recorded(stipe.copy(position = Observed.Recorded(it)))))) }
        StipeInterior.entries.forEach { add("stipe-interior-$it", b.copy(id = "si-$it", stipe = b.stipe.copy(details = Observed.Recorded(stipe.copy(interior = Observed.Recorded(it)))))) }
        StipeBase.entries.forEach { add("stipe-base-$it", b.copy(id = "sb-$it", stipe = b.stipe.copy(details = Observed.Recorded(stipe.copy(base = Observed.Recorded(it)))))) }
        add("annulus-absent", b.copy(id = "a-absent", veil = b.veil.copy(annulus = Feature.Absent)))
        AnnulusType.entries.forEach { add("annulus-$it", b.copy(id = "a-$it", veil = b.veil.copy(annulus = Feature.Present(it)))) }
        add("volva-absent", b.copy(id = "v-absent", veil = b.veil.copy(volva = Feature.Absent, notes = "v notes")))
        VolvaType.entries.forEach { add("volva-$it", b.copy(id = "v-$it", veil = b.veil.copy(volva = Feature.Present(it)))) }
        FleshTexture.entries.forEach { add("flesh-$it", b.copy(id = "f-$it", contextFlesh = b.contextFlesh.copy(texture = Observed.Recorded(it)))) }
        add("colour-change", b.copy(id = "cc", contextFlesh = b.contextFlesh.copy(colorChangeOnCutting = Feature.Present("blue, then black"), exudate = Feature.Absent, notes = "f notes")))
        add("exudate", b.copy(id = "ex", contextFlesh = b.contextFlesh.copy(colorChangeOnCutting = Feature.Absent, exudate = Feature.Present(""))))
        (SporePrintColor.CLOSED_VARIANTS + SporePrintColor.Other("olive, green")).forEachIndexed { i, colour ->
            add("spore-$i", b.copy(id = "sp-print-$i", sporePrint = b.sporePrint.copy(details = Observed.Recorded(SporePrint(colour, LocalDate.of(2026, 10, 1 + i))))))
        }
        add("spore-notes", b.copy(id = "sp-notes", sporePrint = b.sporePrint.copy(notes = "no print yet")))
        listOf(Association.Mycorrhizal("Quercus"), Association.DeadWood("Betula, dead"), Association.SoilOrLitter, Association.Dung, Association.Other("moss")).forEachIndexed { i, a ->
            add("association-$i", b.copy(id = "as-$i", hostSubstrate = b.hostSubstrate.copy(association = Observed.Recorded(a))))
        }
        ForestType.entries.forEach { add("forest-$it", b.copy(id = "ft-$it", hostSubstrate = b.hostSubstrate.copy(forestType = Observed.Recorded(it)))) }
        HostHealth.entries.forEach { add("health-$it", b.copy(id = "hh-$it", hostSubstrate = b.hostSubstrate.copy(hostHealth = Observed.Recorded(it), notes = "hs notes"))) }
        add("sync-uploading", b.copy(id = "sync-up", syncState = LogSyncState.Uploading(0.25f)))
        add("sync-uploaded", b.copy(id = "sync-done", syncState = LogSyncState.Uploaded("obs-1", Instant.ofEpochMilli(1_759_234_567_890L))))
        add("sync-uploaded-zero", b.copy(id = "sync-done-0", syncState = LogSyncState.Uploaded("obs-0", Instant.ofEpochMilli(0L))))
        add("sync-failed", b.copy(id = "sync-failed", syncState = LogSyncState.Failed("offline", "obs-2")))
        add("sync-failed-fresh", b.copy(id = "sync-failed-fresh", syncState = LogSyncState.Failed("401", null)))
        return out
    }

    private fun photos(): List<Pair<String, LogPhoto>> = listOf(
        "plain" to LogPhoto(id = "ph-1", relativePath = "photos/ph-1.jpg", createdAtEpochMillis = 1_759_234_567_890L),
        "migrated" to LogPhoto(id = "ph-2", relativePath = "photos/ph-2.jpg", createdAtEpochMillis = null),
        "placed" to LogPhoto(id = "ph-3", relativePath = "photos/ph-3.jpg", createdAtEpochMillis = 1L, latitude = 0.0049, longitude = -0.0001),
        "raw" to LogPhoto(id = "ph-4", relativePath = "photos/ph-4.jpg", createdAtEpochMillis = 2L, rawRelativePath = "photos/ph-4.dng"),
    )

    /** Records what the repository writes and answers its reads from it; the DAO's own transactions run as written. */
    private class RecordingDao : MushroomLogDao() {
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
}
