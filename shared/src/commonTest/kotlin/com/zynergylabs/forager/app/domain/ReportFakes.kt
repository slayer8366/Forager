package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.GalleryPhoto
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.LogPhoto
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackPointRecord

/*
 * Fakes for piece E's common tests (dispatch 2026-12-26-02): the entry's map data and the Maps tab's records. Each is
 * named with the prefix "Report" so it cannot collide with another piece's fake of the same shared interface.
 */

/** Finds and gallery photos, each answered with the result it was given; [getForDay] filters the finds by their day's text. */
internal class ReportFakeLogRepository(
    private val entries: Result<List<MushroomLogEntry>> = Result.success(emptyList()),
    private val photos: Result<List<GalleryPhoto>> = Result.success(emptyList()),
    /** When set, [getForDay] fails with it while [getAll] still answers [entries]. */
    private val forDayFailure: Throwable? = null,
) : MushroomLogRepository {
    val daysRead = mutableListOf<String>()
    var allReads = 0
    override suspend fun getAll(): Result<List<MushroomLogEntry>> {
        allReads++
        return entries
    }
    override suspend fun getAllPhotos(): Result<List<GalleryPhoto>> = photos
    override suspend fun getForDay(foundOnKey: String): Result<List<MushroomLogEntry>> {
        daysRead += foundOnKey
        forDayFailure?.let { return Result.failure(it) }
        return entries.map { all -> all.filter { it.foundOn.toString() == foundOnKey } }
    }
    override suspend fun save(entry: MushroomLogEntry): Result<Unit> = error("not used by these tests")
    override suspend fun commitDraft(draftId: String, committed: MushroomLogEntry): Result<Unit> = error("not used by these tests")
    override suspend fun delete(id: String): Result<Unit> = error("not used by these tests")
    override suspend fun addPhotoToGallery(photo: LogPhoto): Result<Unit> = error("not used by these tests")
    override suspend fun updatePhotoLocation(photoId: String, latitude: Double, longitude: Double): Result<Unit> = error("not used by these tests")
    override suspend fun attachPhotoToEntry(entryId: String, photoId: String): Result<Unit> = error("not used by these tests")
    override suspend fun detachPhotoFromEntry(entryId: String, photoId: String): Result<Unit> = error("not used by these tests")
    override suspend fun deletePhotoFromGallery(photoId: String): Result<Unit> = error("not used by these tests")
}

/** Tracks answered with the result it was given; [getById] finds one by id, `null` when it is not there (a deleted track). */
internal class ReportFakeTrackRepository(private val tracks: Result<List<Track>> = Result.success(emptyList())) : TrackRepository {
    override suspend fun getAll(): Result<List<Track>> = tracks
    override suspend fun getById(id: String): Result<Track?> = tracks.map { all -> all.firstOrNull { it.id == id } }
    override suspend fun getFullRecord(id: String): Result<List<TrackPointRecord>> = error("not used by these tests")
    override suspend fun getForDay(dayStartInclusiveEpochMillis: Long, dayEndExclusiveEpochMillis: Long): Result<List<Track>> = error("not used by these tests")
    override suspend fun create(track: Track): Result<Unit> = error("not used by these tests")
    override suspend fun appendPoints(trackId: String, points: List<TrackPoint>): Result<Unit> = error("not used by these tests")
    override suspend fun end(trackId: String, endedAtEpochMillis: Long): Result<Unit> = error("not used by these tests")
    override suspend fun setOriginWaypoint(trackId: String, waypointId: String): Result<Unit> = error("not used by these tests")
    override suspend fun delete(id: String): Result<Unit> = error("not used by these tests")
}

/** The saved paths of deleted tracks, by entry id then track id; counts its reads. */
internal class ReportFakeKeptTrackPaths(private val byEntry: Map<String, Map<String, List<LatLng>>> = emptyMap()) : KeptTrackPathRepository {
    var reads = 0
    override suspend fun copyForTrack(trackId: String, path: List<LatLng>): Result<Unit> = error("not used by these tests")
    override suspend fun getForEntry(entryId: String): Result<Map<String, List<LatLng>>> {
        reads++
        return Result.success(byEntry[entryId].orEmpty())
    }
}

/** Offline regions answered with the result it was given. */
internal class ReportFakeOfflineMapRepository(private val regions: Result<List<OfflineRegionSummary>>) : OfflineMapRepository {
    override suspend fun readForBudget(): Result<OfflineBudgetRead> = regions.map { OfflineBudgetRead(it, 0L) }
    override suspend fun download(name: String, region: Region, onProgress: (downloaded: Int, total: Int) -> Unit): Result<OfflineRegionSummary> =
        error("not used by these tests")
    override suspend fun deleteRegion(id: Long): Result<Unit> = error("not used by these tests")
    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = regions
}

/** An [ErrorLog] that keeps what it was told. */
internal class ReportRecordingErrorLog : ErrorLog {
    val lines = mutableListOf<Triple<String, String, Throwable>>()
    override fun w(tag: String, message: String, error: Throwable) {
        lines += Triple(tag, message, error)
    }
}
