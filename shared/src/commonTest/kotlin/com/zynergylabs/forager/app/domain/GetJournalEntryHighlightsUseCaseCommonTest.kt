package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.CartographyEntry
import com.zynergylabs.forager.app.domain.model.FindDecision
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.OfflineRegionDecision
import com.zynergylabs.forager.app.domain.model.PhotoAttachment
import com.zynergylabs.forager.app.domain.model.RecordPoint
import com.zynergylabs.forager.app.domain.model.RecordPolyline
import com.zynergylabs.forager.app.domain.model.RecordRegion
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.TrackDecision
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDecision
import com.zynergylabs.forager.app.domain.time.LocalDate
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [GetJournalEntryHighlightsUseCase] for both phones (dispatch 2026-12-26-02, piece E; J8-2: the owner's "Highlight in
 * place", "Live records" and "Saved entries only"): shown saved entries in, highlight geometry out. The five cases of
 * `:app`'s `GetJournalEntryHighlightsUseCaseTest`, with every position moved to within 0.01 of 0,0 (the owner's convention
 * for test points). Each case's data holds an input the rule decides both ways.
 */
class GetJournalEntryHighlightsUseCaseCommonTest {

    private val useCase = GetJournalEntryHighlightsUseCase()

    private val dayA = localDateOf(2026, 9, 12)
    private val dayB = localDateOf(2026, 9, 5)

    // The records the Maps tab draws: live geometry, which differs from every entry's snapshot.
    private val trackLive = RecordPolyline("track-1", listOf(LatLng(0.0020, 0.0010), LatLng(0.0021, 0.0011)))
    private val trackOther = RecordPolyline("track-other", listOf(LatLng(-0.0020, -0.0030), LatLng(-0.0021, -0.0031)))
    private val findLive = RecordPoint("find-1", LatLng(0.0040, 0.0030))
    private val findOther = RecordPoint("find-other", LatLng(-0.0010, -0.0010))
    private val photoLive = RecordPoint("photo-1", LatLng(0.0050, -0.0030))
    private val photoOther = RecordPoint("photo-other", LatLng(-0.0020, -0.0020))
    private val regionLive = RecordRegion("7", Region(lat = 0.0070, lng = 0.0060, radiusKm = 12))
    private val regionOther = RecordRegion("8", Region(lat = -0.0030, lng = -0.0030, radiusKm = 5))
    private val waypointLive = Waypoint(id = "waypoint-1", lat = 0.0064, lng = 0.0076, altitude = null, name = "Trailhead (moved)", note = "", createdAtEpochMillis = 0L)
    private val waypointOther = Waypoint(id = "waypoint-other", lat = -0.0042, lng = 0.0010, altitude = null, name = "Other", note = "", createdAtEpochMillis = 0L)

    private val records = MapRecords(
        findMarkers = listOf(findLive, findOther),
        photoMarkers = listOf(photoLive, photoOther),
        trackPolylines = listOf(trackLive, trackOther),
        offlineRegionCircles = listOf(regionLive, regionOther),
        failures = emptyList(),
    )
    private val waypoints = listOf(waypointLive, waypointOther)

    /** Keeps one record of every kind, and withholds a second of each: snapshots deliberately stale. */
    private fun entry(id: String, date: LocalDate, shown: Boolean = true, draft: Boolean = false) = CartographyEntry(
        id = id,
        date = date,
        text = "",
        tags = emptyList(),
        isDraft = draft,
        updatedAtEpochMillis = 1L,
        findDecisions = listOf(
            FindDecision(findId = "find-1", foundOn = date, ownIdentification = null, hasPhotos = false, kept = true),
            FindDecision(findId = "find-other", foundOn = date, ownIdentification = null, hasPhotos = false, kept = false),
        ),
        trackDecisions = listOf(
            TrackDecision(trackId = "track-1", name = null, distanceMeters = 1.0, durationMillis = 1L, pointCount = 2, kept = true),
            TrackDecision(trackId = "track-other", name = null, distanceMeters = 1.0, durationMillis = 1L, pointCount = 2, kept = false),
        ),
        waypointDecisions = listOf(
            WaypointDecision(waypointId = "waypoint-1", name = "Trailhead", lat = 0.0060, lng = 0.0070, kept = true),
            WaypointDecision(waypointId = "waypoint-other", name = "Other", lat = -0.0042, lng = 0.0010, kept = false),
        ),
        offlineRegionDecisions = listOf(
            OfflineRegionDecision(offlineRegionId = 7L, name = "Ridge", lat = 0.0060, lng = 0.0070, radiusKm = 10, kept = true),
            OfflineRegionDecision(offlineRegionId = 8L, name = "Other", lat = -0.0030, lng = -0.0030, radiusKm = 5, kept = false),
        ),
        photos = listOf(PhotoAttachment(photoId = "photo-1", attachedAtEpochMillis = 1L)),
        shownOnMap = shown,
    )

    private val onMapA = JournalEntryOnMap("entry-a", dayA)
    private val onMapB = JournalEntryOnMap("entry-b", dayB)

    @Test
    fun aShownSavedEntryHighlightsItsKeptRecordsWithTheLiveGeometryTheMapDrawsNeverItsSnapshots() {
        val highlights = useCase(listOf(entry("entry-a", dayA)), records, waypoints)

        assertEquals(listOf(onMapA), highlights.shownEntries)
        assertEquals(listOf(trackLive), highlights.trackPolylines)
        assertEquals(listOf(findLive), highlights.findMarkers)
        assertEquals(listOf(photoLive), highlights.photoMarkers)
        // The waypoint at its live position (0.0064, 0.0076), not the entry's snapshot (0.0060, 0.0070).
        assertEquals(listOf(RecordPoint("waypoint-1", LatLng(0.0064, 0.0076))), highlights.waypointMarkers)
        // The region at its live radius (12 km), not the snapshot's 10.
        assertEquals(listOf(regionLive), highlights.offlineRegionCircles)
        assertEquals(
            mapOf(
                HighlightedRecord(HighlightedRecordKind.TRACK, "track-1") to listOf(onMapA),
                HighlightedRecord(HighlightedRecordKind.FIND, "find-1") to listOf(onMapA),
                HighlightedRecord(HighlightedRecordKind.PHOTO, "photo-1") to listOf(onMapA),
                HighlightedRecord(HighlightedRecordKind.WAYPOINT, "waypoint-1") to listOf(onMapA),
                HighlightedRecord(HighlightedRecordKind.OFFLINE_REGION, "7") to listOf(onMapA),
            ),
            highlights.keptIn,
        )
    }

    @Test
    fun draftsAreNeverHighlightedEvenWithShownOnMapSetAndHiddenSavedEntriesAreNotEither() {
        val draft = entry("entry-draft", dayA, shown = true, draft = true)
        val hidden = entry("entry-hidden", dayA, shown = false)
        assertEquals(JournalEntryHighlights.NONE, useCase(listOf(draft, hidden), records, waypoints))
        // The same entries shown and saved do highlight, so the input could have failed the rule.
        val highlighted = useCase(listOf(draft.copy(isDraft = false), hidden.copy(shownOnMap = true)), records, waypoints)
        assertEquals(listOf("entry-draft", "entry-hidden"), highlighted.shownEntries.map { it.entryId })
        assertEquals(listOf(trackLive), highlighted.trackPolylines)
    }

    @Test
    fun aKeptRecordDeletedOrNotDrawnTodayIsDroppedAndWithheldDecisionsAreNeverHighlighted() {
        // Every kept record gone from what the map draws: deleted, or (a track) not ended so not drawn.
        val nothingKeptDrawn = MapRecords(
            findMarkers = listOf(findOther),
            photoMarkers = listOf(photoOther),
            trackPolylines = listOf(trackOther),
            offlineRegionCircles = listOf(regionOther),
            failures = emptyList(),
        )
        val highlights = useCase(listOf(entry("entry-a", dayA)), nothingKeptDrawn, listOf(waypointOther))
        assertEquals(listOf(onMapA), highlights.shownEntries, "the entry is still shown")
        assertEquals(emptyList(), highlights.trackPolylines)
        assertEquals(emptyList(), highlights.findMarkers)
        assertEquals(emptyList(), highlights.photoMarkers)
        assertEquals(emptyList(), highlights.waypointMarkers)
        assertEquals(emptyList(), highlights.offlineRegionCircles)
        assertEquals(emptyMap(), highlights.keptIn)
    }

    @Test
    fun severalShownEntriesHighlightTogetherAndARecordKeptByTwoNamesBothInTheJournalsOrder() {
        val a = entry("entry-a", dayA)
        // Entry B keeps only the track and the find.
        val b = entry("entry-b", dayB).copy(
            waypointDecisions = emptyList(),
            offlineRegionDecisions = emptyList(),
            photos = emptyList(),
            trackDecisions = listOf(TrackDecision(trackId = "track-other", name = null, distanceMeters = 1.0, durationMillis = 1L, pointCount = 2, kept = true)),
        )
        val highlights = useCase(listOf(a, b), records, waypoints)
        assertEquals(listOf(onMapA, onMapB), highlights.shownEntries)
        assertEquals(listOf(trackLive, trackOther), highlights.trackPolylines)
        assertEquals(listOf(onMapA, onMapB), highlights.keptIn[HighlightedRecord(HighlightedRecordKind.FIND, "find-1")])
        assertEquals(listOf(onMapA), highlights.keptIn[HighlightedRecord(HighlightedRecordKind.TRACK, "track-1")])
        assertEquals(listOf(onMapB), highlights.keptIn[HighlightedRecord(HighlightedRecordKind.TRACK, "track-other")])
        assertEquals(listOf(findLive), highlights.findMarkers)
    }

    @Test
    fun anEntrysPhotosAreItsAttachedPhotosNotThePhotosOfTheFindsItKeeps() {
        // The kept find has no attached photo here; photo-other is on the map but attached to nothing.
        val onlyFind = entry("entry-a", dayA).copy(photos = emptyList())
        assertEquals(emptyList(), useCase(listOf(onlyFind), records, waypoints).photoMarkers)
        val attached = onlyFind.copy(photos = listOf(PhotoAttachment(photoId = "photo-other", attachedAtEpochMillis = 1L)))
        assertEquals(listOf(photoOther), useCase(listOf(attached), records, waypoints).photoMarkers)
    }
}
