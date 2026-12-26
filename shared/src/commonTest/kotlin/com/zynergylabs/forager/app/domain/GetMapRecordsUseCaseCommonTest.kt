package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.GalleryPhoto
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.LogPhoto
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.RecordPoint
import com.zynergylabs.forager.app.domain.model.RecordPolyline
import com.zynergylabs.forager.app.domain.model.RecordRegion
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.time.localDateOf
import com.zynergylabs.forager.app.map.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/**
 * [GetMapRecordsUseCase] for both phones (dispatch 2026-12-26-02, piece E; map layers L0b, B2): every saved record the
 * Maps tab draws, gathered through the read paths the Journal and Records already use, with fakes behind those paths.
 * The eight cases of `:app`'s `GetMapRecordsUseCaseTest`, with every position moved to within 0.01 of 0,0 (the owner's
 * convention for test points).
 */
class GetMapRecordsUseCaseCommonTest {

    private val day = localDateOf(2026, 9, 20)

    private fun find(id: String, at: LatLng?, isDraft: Boolean = false, draftOf: String? = null): MushroomLogEntry =
        MushroomLogEntry.draft(id = id, location = at, date = day).copy(isDraft = isDraft, draftOfEntryId = draftOf)

    private fun point(lat: Double, lng: Double) = TrackPoint(lat = lat, lng = lng, altitude = null, accuracyMeters = null, timestampEpochMillis = 1_000L)

    private fun track(id: String, points: List<TrackPoint>, endedAt: Long? = 9_000L) =
        Track(id = id, name = id, startedAtEpochMillis = 1_000L, endedAtEpochMillis = endedAt, points = points)

    private fun photo(id: String, lat: Double?, lng: Double?) =
        GalleryPhoto(LogPhoto(id = id, relativePath = "photos/$id.jpg", createdAtEpochMillis = 1_000L, latitude = lat, longitude = lng), emptyList())

    private fun region(id: Long, lat: Double, lng: Double, radiusKm: Int) = OfflineRegionSummary(
        id = id, name = "Region $id", region = Region(lat, lng, radiusKm), minZoom = 10.0, maxZoom = 15.0,
        tileCount = 10, sizeBytes = 100L, createdAtEpochMillis = 1_000L,
    )

    private fun useCase(
        entries: Result<List<MushroomLogEntry>> = Result.success(emptyList()),
        photos: Result<List<GalleryPhoto>> = Result.success(emptyList()),
        tracks: Result<List<Track>> = Result.success(emptyList()),
        regions: Result<List<OfflineRegionSummary>> = Result.success(emptyList()),
    ): GetMapRecordsUseCase {
        val log = ReportFakeLogRepository(entries, photos)
        return GetMapRecordsUseCase(
            getFinds = GetMushroomLogEntriesUseCase(log),
            getTracks = GetTracksUseCase(ReportFakeTrackRepository(tracks)),
            getPhotos = GetGalleryPhotosUseCase(log),
            offlineMapRepository = ReportFakeOfflineMapRepository(regions),
        )
    }

    @Test
    fun everySavedFindWithALocationIsAMarkerCarryingItsIdAndNoDraftIs() = runTest {
        val records = useCase(
            entries = Result.success(
                listOf(
                    find("saved", LatLng(0.005, -0.005)),
                    find("saved-no-location", at = null),
                    find("new-draft", LatLng(0.006, -0.0058), isDraft = true),
                    // A re-edit's draft is its own row; the committed row it points at is what draws.
                    find("re-edit-draft", LatLng(0.009, -0.009), isDraft = true, draftOf = "saved"),
                ),
            ),
        )()

        assertEquals(listOf(RecordPoint("saved", LatLng(0.005, -0.005))), records.findMarkers)
        assertEquals(emptyList(), records.failures)
    }

    @Test
    fun aTrackThatResolvesToZeroPointsGivesNoPolylineAndEveryEndedTrackInRecordsDrawsWithItsId() = runTest {
        val records = useCase(
            tracks = Result.success(
                listOf(
                    track("walked", listOf(point(0.001, -0.001), point(0.002, -0.002))),
                    track("every-point-excluded", emptyList()),
                    track("one-point", listOf(point(0.004, -0.004))),
                ),
            ),
        )()

        assertEquals(
            listOf(
                RecordPolyline("walked", listOf(LatLng(0.001, -0.001), LatLng(0.002, -0.002))),
                RecordPolyline("one-point", listOf(LatLng(0.004, -0.004))),
            ),
            records.trackPolylines,
        )
    }

    /** The owner's ruling on Q6: "Leave it out". A track with no end time is being recorded; it joins Tracks once it has ended. */
    @Test
    fun theTrackBeingRecordedIsLeftOutOfTracksUntilItHasEnded() = runTest {
        val recording = track("recording", listOf(point(-0.0028, -0.003), point(-0.0031, -0.0031)), endedAt = null)

        val whileRecording = useCase(tracks = Result.success(listOf(recording)))()
        assertEquals(emptyList(), whileRecording.trackPolylines)
        assertEquals(emptyList(), whileRecording.failures, "leaving it out is not a failure")

        val ended = useCase(tracks = Result.success(listOf(recording.copy(endedAtEpochMillis = 9_000L))))()
        assertEquals(listOf("recording"), ended.trackPolylines.map { it.recordId })
    }

    /** The planner's ruling on Q7: a record in its Undo window leaves the map at once, as it leaves Records. */
    @Test
    fun aFindPhotoOrOfflineRegionWithAPendingDeleteIsLeftOutAndNothingElseIs() = runTest {
        val records = useCase(
            entries = Result.success(listOf(find("kept", LatLng(0.005, -0.005)), find("deleting", LatLng(0.006, -0.0058)))),
            photos = Result.success(listOf(photo("kept", 0.004, -0.004), photo("deleting", 0.0028, -0.003))),
            tracks = Result.success(listOf(track("walked", listOf(point(0.001, -0.001))))),
            regions = Result.success(listOf(region(7L, 0.0, -0.002, 10), region(8L, 0.009, 0.009, 10))),
        )()

        val visible = records.withoutPending(findId = "deleting", photoId = "deleting", offlineRegionId = "8")

        assertEquals(listOf("kept"), visible.findMarkers.map { it.recordId })
        assertEquals(listOf("kept"), visible.photoMarkers.map { it.recordId })
        assertEquals(listOf("7"), visible.offlineRegionCircles.map { it.recordId })
        assertEquals(records.trackPolylines, visible.trackPolylines)
        assertEquals(records, records.withoutPending(null, null, null), "nothing pending: nothing left out")
    }

    @Test
    fun anAlbumPhotoWithNoCoordinateGivesNothingOneWithBothDrawsWithItsId() = runTest {
        val records = useCase(
            photos = Result.success(
                listOf(
                    photo("located", 0.004, -0.004),
                    photo("unlocated", null, null),
                    photo("latitude-only", 0.004, null),
                    photo("longitude-only", null, -0.004),
                ),
            ),
        )()

        assertEquals(listOf(RecordPoint("located", LatLng(0.004, -0.004))), records.photoMarkers)
    }

    @Test
    fun everyOfflineRegionDrawsAsACircleWithItsIdInDecimal() = runTest {
        val records = useCase(regions = Result.success(listOf(region(7L, 0.0, -0.002, 10), region(12L, 0.009, 0.009, 25))))()

        assertEquals(
            listOf(RecordRegion("7", Region(0.0, -0.002, 10)), RecordRegion("12", Region(0.009, 0.009, 25))),
            records.offlineRegionCircles,
        )
    }

    @Test
    fun oneKindFailingIsReportedAndDrawnAsAbsentWhileEveryOtherKindStillDraws() = runTest {
        val entries = Result.success(listOf(find("saved", LatLng(0.005, -0.005))))
        val photos = Result.success(listOf(photo("located", 0.004, -0.004)))
        val tracks = Result.success(listOf(track("walked", listOf(point(0.001, -0.001), point(0.002, -0.002)))))
        val regions = Result.success(listOf(region(7L, 0.0, -0.002, 10)))

        MapRecordKind.entries.forEach { failing ->
            val error = IOException("$failing unreadable")
            val records = useCase(
                entries = if (failing == MapRecordKind.FINDS) Result.failure(error) else entries,
                photos = if (failing == MapRecordKind.PHOTOS) Result.failure(error) else photos,
                tracks = if (failing == MapRecordKind.TRACKS) Result.failure(error) else tracks,
                regions = if (failing == MapRecordKind.OFFLINE_REGIONS) Result.failure(error) else regions,
            )()

            assertEquals(listOf(MapRecordReadFailure(failing, error)), records.failures, "$failing: the failure is reported with its own error")
            assertEquals(if (failing == MapRecordKind.FINDS) 0 else 1, records.findMarkers.size, "$failing: finds")
            assertEquals(if (failing == MapRecordKind.PHOTOS) 0 else 1, records.photoMarkers.size, "$failing: photos")
            assertEquals(if (failing == MapRecordKind.TRACKS) 0 else 1, records.trackPolylines.size, "$failing: tracks")
            assertEquals(if (failing == MapRecordKind.OFFLINE_REGIONS) 0 else 1, records.offlineRegionCircles.size, "$failing: offline regions")
        }
    }

    /**
     * Dispatch 2026-10-27-05: when the finds cannot be read, which finds are saved and located is unknown, so a photo
     * linked to any entry is left out; a standalone one still draws, and the finds failure is the one reported.
     */
    @Test
    fun whenTheFindsCannotBeReadAPhotoLinkedToAnEntryIsLeftOutAndAStandaloneOneStillDraws() = runTest {
        val error = IOException("finds unreadable")
        val linked = photo("linked", 0.004, -0.004).copy(referencingEntryIds = listOf("find-1"))
        val records = useCase(entries = Result.failure(error), photos = Result.success(listOf(linked, photo("standalone", 0.005, -0.005))))()

        assertEquals(listOf("standalone"), records.photoMarkers.map { it.recordId })
        assertEquals(listOf(MapRecordReadFailure(MapRecordKind.FINDS, error)), records.failures)
    }
}
