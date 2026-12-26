package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.CartographyEntry
import com.zynergylabs.forager.app.domain.model.FindDecision
import com.zynergylabs.forager.app.domain.model.GalleryPhoto
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.LogPhoto
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.OfflineRegionDecision
import com.zynergylabs.forager.app.domain.model.PhotoAttachment
import com.zynergylabs.forager.app.domain.model.RecordPoint
import com.zynergylabs.forager.app.domain.model.RecordPolyline
import com.zynergylabs.forager.app.domain.model.RecordRegion
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackDecision
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.WaypointDecision
import com.zynergylabs.forager.app.domain.time.LocalDate
import com.zynergylabs.forager.app.domain.time.localDateOf
import com.zynergylabs.forager.app.map.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * [GetCartographyEntryMapDataUseCase] for both phones (dispatch 2026-12-26-02, piece E): what an entry's map draws,
 * resolved from the entry's kept references. `:app`'s `GetCartographyEntryMapDataUseCaseTest` runs these rules against a
 * real database (Robolectric) and stays there; here the same rules run over fakes, so the iPhone can run them too. Every
 * position is within 0.01 of 0,0 (the owner's convention for test points). Each case holds a kept and a withheld (or a
 * resolved and an unresolved) item, so the rule decides both ways.
 */
class GetCartographyEntryMapDataUseCaseCommonTest {

    private val dayOne = localDateOf(2026, 8, 1)
    private val dayTwo = localDateOf(2026, 8, 2)

    private fun entry() = CartographyEntry.draft(id = "entry-1", date = dayOne, updatedAtEpochMillis = 1L)

    private fun trackDecision(id: String, kept: Boolean = true) =
        TrackDecision(trackId = id, name = id, distanceMeters = 1.0, durationMillis = 1L, pointCount = 2, kept = kept)

    private fun track(id: String, vararg at: LatLng) = Track(
        id = id,
        name = id,
        startedAtEpochMillis = 1_000L,
        endedAtEpochMillis = 9_000L,
        points = at.mapIndexed { i, p -> TrackPoint(lat = p.lat, lng = p.lng, altitude = null, accuracyMeters = null, timestampEpochMillis = 1_000L + i) },
    )

    private fun find(id: String, at: LatLng?, day: LocalDate = dayOne, isDraft: Boolean = false): MushroomLogEntry =
        MushroomLogEntry.draft(id = id, location = at, date = day).copy(isDraft = isDraft)

    private fun findDecision(id: String, day: LocalDate = dayOne, kept: Boolean = true) =
        FindDecision(findId = id, foundOn = day, ownIdentification = null, hasPhotos = false, kept = kept)

    private fun photo(id: String, lat: Double?, lng: Double?, linkedTo: List<String> = emptyList()) =
        GalleryPhoto(LogPhoto(id = id, relativePath = "photos/$id.jpg", createdAtEpochMillis = 1_000L, latitude = lat, longitude = lng), linkedTo)

    private fun attached(vararg ids: String) = ids.map { PhotoAttachment(photoId = it, attachedAtEpochMillis = 1L) }

    private class Fixture(
        tracks: List<Track> = emptyList(),
        finds: Result<List<MushroomLogEntry>> = Result.success(emptyList()),
        savedPaths: Map<String, Map<String, List<LatLng>>> = emptyMap(),
        forDayFailure: Throwable? = null,
    ) {
        val log = ReportFakeLogRepository(entries = finds, forDayFailure = forDayFailure)
        val paths = ReportFakeKeptTrackPaths(savedPaths)
        val errors = ReportRecordingErrorLog()
        val useCase = GetCartographyEntryMapDataUseCase(ReportFakeTrackRepository(Result.success(tracks)), log, paths, errors)
    }

    @Test
    fun nothingKeptResolvesToAnEntirelyEmptyResult() = runTest {
        val data = Fixture().useCase(entry(), emptyList())

        assertEquals(CartographyEntryMapData(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()), data)
        assertTrue(data.isEmpty)
    }

    @Test
    fun aKeptTrackDrawsItsLivePointsWithItsIdAndAWithheldTrackIsNeverDrawn() = runTest {
        val a = LatLng(0.001, 0.001)
        val b = LatLng(0.002, 0.002)
        val fixture = Fixture(tracks = listOf(track("kept", a, b), track("withheld", LatLng(0.008, 0.008), LatLng(0.009, 0.009))))

        val data = fixture.useCase(entry().copy(trackDecisions = listOf(trackDecision("kept"), trackDecision("withheld", kept = false))), emptyList())

        assertEquals(listOf(RecordPolyline("kept", listOf(a, b))), data.trackPolylines)
        assertEquals(0, fixture.paths.reads, "an entry whose kept tracks all exist never reads the saved paths")
    }

    /** F3, "a kept track keeps its path": the live track wins while it exists; a deleted one draws the path saved for this entry. */
    @Test
    fun aDeletedTrackDrawsThePathSavedForThisEntryAndTheLiveTrackWinsWhileItExists() = runTest {
        val live = listOf(LatLng(0.001, 0.001), LatLng(0.002, 0.002))
        val savedForDeleted = listOf(LatLng(0.003, 0.003), LatLng(0.004, 0.004))
        val fixture = Fixture(
            tracks = listOf(track("live", live[0], live[1])),
            savedPaths = mapOf(
                "entry-1" to mapOf(
                    "deleted" to savedForDeleted,
                    // A stale saved path for a track that still exists: never drawn.
                    "live" to listOf(LatLng(0.009, 0.009), LatLng(0.0091, 0.0091)),
                    "withheld-deleted" to listOf(LatLng(0.007, 0.007), LatLng(0.0071, 0.0071)),
                    "deleted-empty-path" to emptyList(),
                ),
                "another-entry" to mapOf("deleted-not-saved-here" to listOf(LatLng(0.005, 0.005), LatLng(0.006, 0.006))),
            ),
        )

        val data = fixture.useCase(
            entry().copy(
                trackDecisions = listOf(
                    trackDecision("live"),
                    trackDecision("deleted"),
                    trackDecision("deleted-not-saved-here"),
                    trackDecision("deleted-empty-path"),
                    trackDecision("withheld-deleted", kept = false),
                ),
            ),
            emptyList(),
        )

        assertEquals(listOf(RecordPolyline("live", live), RecordPolyline("deleted", savedForDeleted)), data.trackPolylines)
        assertEquals(1, fixture.paths.reads, "the saved paths are read once per entry, however many kept tracks are gone")
    }

    /** Plate pulse, item 6: a kept track whose every stored point was excluded resolves to no polyline, not an empty one. */
    @Test
    fun aKeptTrackThatResolvesToZeroPointsContributesNoPolyline() = runTest {
        val fixture = Fixture(tracks = listOf(track("no-points"), track("one-point", LatLng(0.001, 0.001))))

        val data = fixture.useCase(entry().copy(trackDecisions = listOf(trackDecision("no-points"), trackDecision("one-point"))), emptyList())

        assertEquals(listOf(RecordPolyline("one-point", listOf(LatLng(0.001, 0.001)))), data.trackPolylines)
    }

    @Test
    fun aKeptFindDrawsWhereTheLiveFindIsAndAWithheldDeletedOrUnlocatedFindDrawsNothing() = runTest {
        val fixture = Fixture(
            finds = Result.success(
                listOf(
                    find("located", LatLng(0.004, 0.003)),
                    find("no-location", at = null),
                    find("withheld", LatLng(0.008, 0.008)),
                    find("next-day", LatLng(0.005, 0.006), day = dayTwo),
                    // Same id as a kept decision of day one, but found on day two: the decision's own day is the one read.
                    find("wrong-day", LatLng(0.009, 0.009), day = dayTwo),
                ),
            ),
        )

        val data = fixture.useCase(
            entry().copy(
                findDecisions = listOf(
                    findDecision("located"),
                    findDecision("no-location"),
                    findDecision("deleted"),
                    findDecision("withheld", kept = false),
                    findDecision("next-day", day = dayTwo),
                    findDecision("wrong-day", day = dayOne),
                ),
            ),
            emptyList(),
        )

        assertEquals(listOf(RecordPoint("located", LatLng(0.004, 0.003)), RecordPoint("next-day", LatLng(0.005, 0.006))), data.findMarkers)
        assertEquals(listOf("2026-08-01", "2026-08-02"), fixture.log.daysRead, "one read per distinct day among the kept finds, by the day's ISO text")
        assertEquals(0, fixture.log.allReads, "with no attached photo linked to a find, the whole finds list is never read")
    }

    /** A failed day read is the steady state this use case tolerates: that day's finds draw nothing, nothing throws. */
    @Test
    fun aFailedFindsReadDrawsNoFindAndStillDrawsTheRest() = runTest {
        val fixture = Fixture(finds = Result.success(listOf(find("located", LatLng(0.004, 0.003)))), forDayFailure = IOException("finds unreadable"))

        val data = fixture.useCase(
            entry().copy(
                findDecisions = listOf(findDecision("located")),
                waypointDecisions = listOf(WaypointDecision(waypointId = "w1", name = "W", lat = 0.001, lng = 0.002, kept = true)),
            ),
            emptyList(),
        )

        assertEquals(emptyList(), data.findMarkers)
        assertEquals(listOf(RecordPoint("w1", LatLng(0.001, 0.002))), data.waypointMarkers)
        assertEquals(emptyList(), fixture.errors.lines, "a dangling reference is not logged")
    }

    @Test
    fun keptWaypointsAndOfflineRegionsComeFromTheEntrysOwnSnapshotsAndWithheldOnesAreLeftOut() = runTest {
        val fixture = Fixture()

        val data = fixture.useCase(
            entry().copy(
                waypointDecisions = listOf(
                    WaypointDecision(waypointId = "w-kept", name = "Kept", lat = 0.001, lng = 0.002, kept = true),
                    WaypointDecision(waypointId = "w-withheld", name = "Withheld", lat = 0.008, lng = 0.008, kept = false),
                ),
                offlineRegionDecisions = listOf(
                    OfflineRegionDecision(offlineRegionId = 12L, name = "Kept", lat = 0.003, lng = 0.004, radiusKm = 10, kept = true),
                    OfflineRegionDecision(offlineRegionId = 13L, name = "Withheld", lat = 0.009, lng = 0.009, radiusKm = 5, kept = false),
                ),
            ),
            emptyList(),
        )

        assertEquals(listOf(RecordPoint("w-kept", LatLng(0.001, 0.002))), data.waypointMarkers)
        assertEquals(listOf(RecordRegion("12", Region(lat = 0.003, lng = 0.004, radiusKm = 10))), data.offlineRegionCircles, "the region's id in decimal")
        assertTrue(data.offlineRegionCircles.isNotEmpty() && data.drawablePoints == listOf(LatLng(0.001, 0.002)), "a region is drawn but is never a drawable point")
    }

    @Test
    fun anAttachedPhotoDrawsOnlyWithBothCoordinatesAndAGalleryRow() = runTest {
        val gallery = listOf(
            photo("located", 0.004, -0.004),
            photo("latitude-only", 0.004, null),
            photo("unlocated", null, null),
            // In the gallery and located, but not attached to this entry: never drawn.
            photo("not-attached", 0.009, 0.009),
        )

        val data = Fixture().useCase(entry().copy(photos = attached("located", "latitude-only", "unlocated", "no-gallery-row")), gallery)

        assertEquals(listOf(RecordPoint("located", LatLng(0.004, -0.004))), data.photoMarkers)
    }

    /**
     * Dispatch 2026-10-27-05, the owner's "No icon anywhere (Recommended)": an attached photo that a saved, located
     * find links to is not drawn; one linked only to a draft or to an unlocated find still is.
     */
    @Test
    fun anAttachedPhotoLinkedToASavedLocatedFindIsNotDrawn() = runTest {
        val fixture = Fixture(
            finds = Result.success(
                listOf(find("saved-located", LatLng(0.001, 0.001)), find("draft", LatLng(0.002, 0.002), isDraft = true), find("saved-unlocated", at = null)),
            ),
        )
        val gallery = listOf(
            photo("hidden", 0.004, -0.004, linkedTo = listOf("saved-located")),
            photo("of-a-draft", 0.005, -0.005, linkedTo = listOf("draft")),
            photo("of-an-unlocated-find", 0.006, -0.006, linkedTo = listOf("saved-unlocated")),
            photo("standalone", 0.007, -0.007),
        )

        val data = fixture.useCase(entry().copy(photos = attached("hidden", "of-a-draft", "of-an-unlocated-find", "standalone")), gallery)

        assertEquals(listOf("of-a-draft", "of-an-unlocated-find", "standalone"), data.photoMarkers.map { it.recordId })
        assertEquals(1, fixture.log.allReads)
        assertEquals(emptyList(), fixture.errors.lines)
    }

    /** When the finds cannot be read for that rule, every linked photo is left out, a standalone one still draws, and the failure is logged. */
    @Test
    fun whenTheFindsCannotBeReadEveryLinkedPhotoIsLeftOutAndTheFailureIsLogged() = runTest {
        val error = IOException("finds unreadable")
        val fixture = Fixture(finds = Result.failure(error))
        val gallery = listOf(photo("linked", 0.004, -0.004, linkedTo = listOf("some-find")), photo("standalone", 0.007, -0.007))

        val data = fixture.useCase(entry().copy(photos = attached("linked", "standalone")), gallery)

        assertEquals(listOf("standalone"), data.photoMarkers.map { it.recordId })
        assertEquals(1, fixture.errors.lines.size)
        val (tag, message, logged) = fixture.errors.lines.single()
        assertEquals("EntryMapData", tag)
        assertEquals("Couldn't read the finds for an entry's map; its photos linked to a find are left out.", message)
        assertSame(error, logged)
    }
}
