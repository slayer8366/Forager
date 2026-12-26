package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.data.local.testSql
import com.zynergylabs.forager.app.domain.model.RecordPolyline
import com.zynergylabs.forager.app.domain.model.RecordPoint
import android.app.Application
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.data.repository.RoomKeptTrackPathRepository
import com.zynergylabs.forager.app.data.repository.RoomMushroomLogRepository
import com.zynergylabs.forager.app.data.repository.RoomTrackRepository
import com.zynergylabs.forager.app.domain.model.CartographyEntry
import com.zynergylabs.forager.app.domain.model.FindDecision
import com.zynergylabs.forager.app.domain.model.GalleryPhoto
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.LogPhoto
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.OfflineRegionDecision
import com.zynergylabs.forager.app.domain.model.PhotoAttachment
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackDecision
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.WaypointDecision
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * [GetCartographyEntryMapDataUseCase] against a real, in-memory Room database — the same reasoning
 * [GetDerivedTripUseCaseTest] gives for using the real [RoomTrackRepository]/[RoomMushroomLogRepository]
 * rather than hand-rolled fakes: a dangling reference here (this use case's whole reason to exist,
 * per its own doc comment) is exactly the case a fake could accidentally get right by construction —
 * a real database simply never having a row for an id proves the "not there" case honestly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GetCartographyEntryMapDataUseCaseTest {

    private lateinit var database: ForagerDatabase
    private lateinit var trackRepository: RoomTrackRepository
    private lateinit var mushroomLogRepository: RoomMushroomLogRepository
    private lateinit var useCase: GetCartographyEntryMapDataUseCase

    private val baseEntry = CartographyEntry.draft(id = "entry-1", date = LocalDate.of(2026, 8, 1), updatedAtEpochMillis = 1_000L)
        .copy(isDraft = false)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Application>(),
            ForagerDatabase::class.java,
        ).build()
        trackRepository = RoomTrackRepository(database.trackDao())
        mushroomLogRepository = RoomMushroomLogRepository(database.mushroomLogDao())
        useCase = GetCartographyEntryMapDataUseCase(trackRepository, mushroomLogRepository, RoomKeptTrackPathRepository(database.cartographyEntryDao()), ErrorLog { _, _, _ -> })
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `nothing kept resolves to an entirely empty result`() = runTest {
        val result = useCase(baseEntry, galleryPhotos = emptyList())

        assertTrue(result.isEmpty)
        assertTrue(result.allPoints.isEmpty())
    }

    @Test
    fun `two kept tracks resolve to two separate polylines, each with its own points`() = runTest {
        val trackOne = Track(
            id = "track-1",
            name = "Ridge Loop",
            startedAtEpochMillis = 1_000L,
            endedAtEpochMillis = 2_000L,
            points = listOf(TrackPoint(lat = 45.20, lng = -121.09375, altitude = null, accuracyMeters = null, timestampEpochMillis = 1_000L)),
        )
        val trackTwo = Track(
            id = "track-2",
            name = "Creek Trail",
            startedAtEpochMillis = 3_000L,
            endedAtEpochMillis = 4_000L,
            points = listOf(TrackPoint(lat = 46.00, lng = -121.59375, altitude = null, accuracyMeters = null, timestampEpochMillis = 3_000L)),
        )
        trackRepository.create(trackOne).getOrThrow()
        trackRepository.appendPoints(trackOne.id, trackOne.points).getOrThrow()
        trackRepository.create(trackTwo).getOrThrow()
        trackRepository.appendPoints(trackTwo.id, trackTwo.points).getOrThrow()

        val entry = baseEntry.copy(
            trackDecisions = listOf(
                TrackDecision(trackId = "track-1", name = "Ridge Loop", distanceMeters = 100.0, durationMillis = 1_000L, pointCount = 1, kept = true),
                TrackDecision(trackId = "track-2", name = "Creek Trail", distanceMeters = 200.0, durationMillis = 1_000L, pointCount = 1, kept = true),
            ),
        )

        val result = useCase(entry, galleryPhotos = emptyList())

        assertEquals(2, result.trackPolylines.size)
        // Each polyline carries its kept track's own id (map layers L0a).
        assertEquals(RecordPolyline("track-1", listOf(LatLng(45.20, -121.09375))), result.trackPolylines[0])
        assertEquals(RecordPolyline("track-2", listOf(LatLng(46.00, -121.59375))), result.trackPolylines[1])
    }

    // Edited by F3 (was: "a kept track deleted from Records draws nothing and does not error", asserting
    // an empty polyline list and isEmpty). Dispatch 2026-09-28-195 item 7, quoted: "F1's tests that pin
    // 'a deleted track draws no line' (TrackDeleteEntryRefsTest, and GetCartographyEntryMapDataUseCaseTest:114)
    // now expect the saved line." The case is unchanged (a decision whose track has no row) except that the
    // entry now has a saved path for it. The old assertion survives as the next test, which has no saved path.
    @Test
    fun `a kept track deleted from Records draws its saved line and does not error`() = runTest {
        val entry = baseEntry.copy(
            trackDecisions = listOf(
                TrackDecision(trackId = "deleted-track", name = "Gone Now Loop", distanceMeters = 100.0, durationMillis = 1_000L, pointCount = 2, kept = true),
            ),
        )
        val saved = listOf(LatLng(45.20, -121.09375), LatLng(45.21, -121.10375))
        savePath("entry-1", "deleted-track", saved)

        val result = useCase(entry, galleryPhotos = emptyList())

        assertEquals(listOf(RecordPolyline("deleted-track", saved)), result.trackPolylines)
        assertEquals("the saved line is content, so the entry has something to draw", saved, result.drawablePoints)
    }

    @Test
    fun `a kept track deleted from Records with no saved path draws nothing and does not error`() = runTest {
        // Never inserted into the database at all -- the dangling-reference case this use case
        // exists to tolerate, per its own doc comment. F1's original test, unchanged in what it asserts.
        val entry = baseEntry.copy(
            trackDecisions = listOf(
                TrackDecision(trackId = "deleted-track", name = "Gone Now Loop", distanceMeters = 100.0, durationMillis = 1_000L, pointCount = 1, kept = true),
            ),
        )

        val result = useCase(entry, galleryPhotos = emptyList())

        assertTrue(result.trackPolylines.isEmpty())
        assertTrue(result.isEmpty)
    }

    @Test
    fun `the live track is drawn, not the saved path, while the track exists`() = runTest {
        val live = Track(
            id = "track-1", name = "Ridge Loop", startedAtEpochMillis = 1_000L, endedAtEpochMillis = 2_000L,
            points = listOf(TrackPoint(lat = 45.20, lng = -121.09375, altitude = null, accuracyMeters = null, timestampEpochMillis = 1_000L)),
        )
        trackRepository.create(live).getOrThrow()
        trackRepository.appendPoints(live.id, live.points).getOrThrow()
        savePath("entry-1", "track-1", listOf(LatLng(10.0, 10.0), LatLng(11.0, 11.0)))
        val entry = baseEntry.copy(trackDecisions = listOf(TrackDecision("track-1", "Ridge Loop", 100.0, 1_000L, 1, kept = true)))

        val result = useCase(entry, galleryPhotos = emptyList())

        assertEquals(listOf(RecordPolyline("track-1", listOf(LatLng(45.20, -121.09375)))), result.trackPolylines)
    }

    @Test
    fun `a withheld track's saved path is not drawn`() = runTest {
        savePath("entry-1", "deleted-track", listOf(LatLng(45.20, -121.09375)))
        val entry = baseEntry.copy(trackDecisions = listOf(TrackDecision("deleted-track", "Gone", 100.0, 1_000L, 1, kept = false)))

        val result = useCase(entry, galleryPhotos = emptyList())

        assertTrue(result.trackPolylines.isEmpty())
    }

    @Test
    fun `another entry's saved path for the same track is not drawn`() = runTest {
        savePath("entry-2", "deleted-track", listOf(LatLng(45.20, -121.09375)))
        val entry = baseEntry.copy(trackDecisions = listOf(TrackDecision("deleted-track", "Gone", 100.0, 1_000L, 1, kept = true)))

        val result = useCase(entry, galleryPhotos = emptyList())

        assertTrue(result.trackPolylines.isEmpty())
    }

    @Test
    fun `an empty saved path contributes no polyline, as an empty live track does not`() = runTest {
        savePath("entry-1", "deleted-track", emptyList())
        val entry = baseEntry.copy(trackDecisions = listOf(TrackDecision("deleted-track", "Gone", 100.0, 1_000L, 0, kept = true)))

        val result = useCase(entry, galleryPhotos = emptyList())

        assertTrue(result.trackPolylines.isEmpty())
        assertTrue(result.isEmpty)
    }

    @Test
    fun `a saved path that cannot be read draws nothing for that track, the other tracks still draw, and nothing throws`() = runTest {
        val live = Track(
            id = "track-1", name = "Ridge Loop", startedAtEpochMillis = 1_000L, endedAtEpochMillis = 2_000L,
            points = listOf(TrackPoint(lat = 45.20, lng = -121.09375, altitude = null, accuracyMeters = null, timestampEpochMillis = 1_000L)),
        )
        trackRepository.create(live).getOrThrow()
        trackRepository.appendPoints(live.id, live.points).getOrThrow()
        val failing = InMemoryKeptTrackPaths().apply { failRead = true }
        val entry = baseEntry.copy(
            trackDecisions = listOf(
                TrackDecision("track-1", "Ridge Loop", 100.0, 1_000L, 1, kept = true),
                TrackDecision("deleted-track", "Gone", 100.0, 1_000L, 1, kept = true),
            ),
        )

        val result = GetCartographyEntryMapDataUseCase(trackRepository, mushroomLogRepository, failing, ErrorLog { _, _, _ -> })(entry, galleryPhotos = emptyList())

        assertEquals(listOf(RecordPolyline("track-1", listOf(LatLng(45.20, -121.09375)))), result.trackPolylines)
    }

    @Test
    fun `a kept track whose every stored point is excluded at the read seam contributes no polyline at all`() = runTest {
        // Plate-pulse follow-up, owner ruling on item 6. Every point carries sub-second millis, so
        // RoomTrackRepository's read seam excludes all of them (NetworkProviderFix.kt) and the
        // track reads back with points = []. Before the fix this produced trackPolylines == [[]] --
        // one polyline with nothing in it, which isEmpty then counted as content.
        val track = Track(
            id = "track-1",
            name = "Stationary",
            startedAtEpochMillis = 1_000L,
            endedAtEpochMillis = 2_000L,
            points = listOf(
                TrackPoint(lat = 45.20, lng = -121.09375, altitude = 111.6, accuracyMeters = null, timestampEpochMillis = 1_250L),
                TrackPoint(lat = 45.20, lng = -121.09375, altitude = 111.6, accuracyMeters = null, timestampEpochMillis = 1_750L),
            ),
        )
        trackRepository.create(track).getOrThrow()
        trackRepository.appendPoints(track.id, track.points).getOrThrow()
        val entry = baseEntry.copy(
            trackDecisions = listOf(
                TrackDecision(trackId = "track-1", name = "Stationary", distanceMeters = 0.0, durationMillis = 1_000L, pointCount = 0, kept = true),
            ),
        )

        val result = useCase(entry, galleryPhotos = emptyList())

        assertEquals("the track resolved to zero points, so no polyline may be emitted for it", emptyList<RecordPolyline>(), result.trackPolylines)
        assertTrue(result.isEmpty)
    }

    @Test
    fun `a withheld (not kept) track is never resolved, even if it still exists`() = runTest {
        val track = Track(id = "withheld-track", name = null, startedAtEpochMillis = 1_000L, endedAtEpochMillis = 2_000L, points = emptyList())
        trackRepository.create(track).getOrThrow()

        val entry = baseEntry.copy(
            trackDecisions = listOf(
                TrackDecision(trackId = "withheld-track", name = null, distanceMeters = 0.0, durationMillis = 0L, pointCount = 0, kept = false),
            ),
        )

        val result = useCase(entry, galleryPhotos = emptyList())

        assertTrue(result.trackPolylines.isEmpty())
    }

    @Test
    fun `a kept find with a resolved coordinate becomes a find marker`() = runTest {
        val find = MushroomLogEntry.draft(id = "find-1", location = LatLng(45.5, -121.09375), date = LocalDate.of(2026, 8, 1)).copy(isDraft = false)
        mushroomLogRepository.save(find).getOrThrow()

        val entry = baseEntry.copy(
            findDecisions = listOf(
                FindDecision(findId = "find-1", foundOn = LocalDate.of(2026, 8, 1), ownIdentification = "Chanterelle", hasPhotos = false, kept = true),
            ),
        )

        val result = useCase(entry, galleryPhotos = emptyList())

        assertEquals(listOf(RecordPoint("find-1", LatLng(45.5, -121.09375))), result.findMarkers)
    }

    @Test
    fun `a kept find with no location produces no find marker, not an error`() = runTest {
        val find = MushroomLogEntry.draft(id = "find-no-location", location = null, date = LocalDate.of(2026, 8, 1)).copy(isDraft = false)
        mushroomLogRepository.save(find).getOrThrow()

        val entry = baseEntry.copy(
            findDecisions = listOf(
                FindDecision(findId = "find-no-location", foundOn = LocalDate.of(2026, 8, 1), ownIdentification = null, hasPhotos = false, kept = true),
            ),
        )

        val result = useCase(entry, galleryPhotos = emptyList())

        assertTrue(result.findMarkers.isEmpty())
    }

    @Test
    fun `a kept find deleted from Records draws nothing and does not error`() = runTest {
        val entry = baseEntry.copy(
            findDecisions = listOf(
                FindDecision(findId = "deleted-find", foundOn = LocalDate.of(2026, 8, 1), ownIdentification = "Gone now", hasPhotos = false, kept = true),
            ),
        )

        val result = useCase(entry, galleryPhotos = emptyList())

        assertTrue(result.findMarkers.isEmpty())
    }

    @Test
    fun `waypoints and offline regions resolve directly from the entry's own snapshot, no repository involved`() = runTest {
        val entry = baseEntry.copy(
            waypointDecisions = listOf(WaypointDecision(waypointId = "w1", name = "Trailhead", lat = 45.4, lng = -120.99375, kept = true)),
            offlineRegionDecisions = listOf(OfflineRegionDecision(offlineRegionId = 1L, name = "Ridge Region", lat = 45.6, lng = -121.19375, radiusKm = 10, kept = true)),
        )

        val result = useCase(entry, galleryPhotos = emptyList())

        assertEquals(listOf(RecordPoint("w1", LatLng(45.4, -120.99375))), result.waypointMarkers)
        assertEquals(1, result.offlineRegionCircles.size)
        assertEquals("1", result.offlineRegionCircles.single().recordId)
        assertEquals(45.6, result.offlineRegionCircles.single().region.lat, 0.0)
        assertEquals(-121.19375, result.offlineRegionCircles.single().region.lng, 0.0)
        assertEquals(10, result.offlineRegionCircles.single().region.radiusKm)
    }

    /**
     * Dispatch 2026-12-26-02, piece E: "withheld items must be unreachable by construction" (this use case's own
     * comment) had no test in `:app` for waypoints or offline regions; a use case that drew a withheld waypoint turned
     * nothing red here. A kept and a withheld one of each, so the rule decides both ways. Positions within 0.01 of 0,0.
     */
    @Test
    fun `a withheld waypoint or offline region is never drawn, beside a kept one of each`() = runTest {
        val entry = baseEntry.copy(
            waypointDecisions = listOf(
                WaypointDecision(waypointId = "w-kept", name = "Kept", lat = 0.001, lng = 0.002, kept = true),
                WaypointDecision(waypointId = "w-withheld", name = "Withheld", lat = 0.008, lng = 0.008, kept = false),
            ),
            offlineRegionDecisions = listOf(
                OfflineRegionDecision(offlineRegionId = 12L, name = "Kept", lat = 0.003, lng = 0.004, radiusKm = 10, kept = true),
                OfflineRegionDecision(offlineRegionId = 13L, name = "Withheld", lat = 0.009, lng = 0.009, radiusKm = 5, kept = false),
            ),
        )

        val result = useCase(entry, galleryPhotos = emptyList())

        assertEquals("only the kept waypoint", listOf(RecordPoint("w-kept", LatLng(0.001, 0.002))), result.waypointMarkers)
        assertEquals("only the kept region", listOf("12"), result.offlineRegionCircles.map { it.recordId })
    }

    @Test
    fun `a photo with a resolved coordinate becomes a photo marker`() = runTest {
        val entry = baseEntry.copy(photos = listOf(PhotoAttachment(photoId = "p1", attachedAtEpochMillis = 1_000L)))
        val galleryPhotos = listOf(
            GalleryPhoto(
                photo = LogPhoto(id = "p1", relativePath = "photos/p1.jpg", createdAtEpochMillis = 1_000L, latitude = 45.7, longitude = -121.29375),
                referencingEntryIds = emptyList(),
            ),
        )

        val result = useCase(entry, galleryPhotos)

        assertEquals(listOf(RecordPoint("p1", LatLng(45.7, -121.29375))), result.photoMarkers)
    }

    @Test
    fun `a photo with no coordinate is skipped silently, not an error`() = runTest {
        val entry = baseEntry.copy(photos = listOf(PhotoAttachment(photoId = "p1", attachedAtEpochMillis = 1_000L)))
        val galleryPhotos = listOf(
            GalleryPhoto(
                photo = LogPhoto(id = "p1", relativePath = "photos/p1.jpg", createdAtEpochMillis = 1_000L, latitude = null, longitude = null),
                referencingEntryIds = emptyList(),
            ),
        )

        val result = useCase(entry, galleryPhotos)

        assertTrue(result.photoMarkers.isEmpty())
    }

    @Test
    fun `a photo whose gallery row is missing entirely is skipped silently`() = runTest {
        val entry = baseEntry.copy(photos = listOf(PhotoAttachment(photoId = "missing", attachedAtEpochMillis = 1_000L)))

        val result = useCase(entry, galleryPhotos = emptyList())

        assertTrue(result.photoMarkers.isEmpty())
    }

    @Test
    fun `allPoints flattens every resolved category together`() = runTest {
        val entry = baseEntry.copy(
            waypointDecisions = listOf(WaypointDecision(waypointId = "w1", name = "Trailhead", lat = 45.4, lng = -120.99375, kept = true)),
            offlineRegionDecisions = listOf(OfflineRegionDecision(offlineRegionId = 1L, name = "Ridge Region", lat = 45.6, lng = -121.19375, radiusKm = 10, kept = true)),
        )

        val result = useCase(entry, galleryPhotos = emptyList())

        assertEquals(setOf(LatLng(45.4, -120.99375), LatLng(45.6, -121.19375)), result.allPoints.toSet())
    }

    /** A saved-path row as the delete-time copy writes it, seeded directly so these tests do not depend on that copy. */
    private fun savePath(entryId: String, trackId: String, path: List<LatLng>) {
        database.testSql().execSQL(
            "INSERT OR REPLACE INTO cartography_entry_track_paths (entryId, trackId, path) VALUES (?, ?, ?)",
            arrayOf<Any?>(entryId, trackId, TrackPathCodec.encode(path)),
        )
    }
}
