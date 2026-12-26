package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.CartographyEntry
import com.zynergylabs.forager.app.domain.model.DerivedTrip
import com.zynergylabs.forager.app.domain.model.FindDecision
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.OfflineRegionDecision
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackDecision
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDecision
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * [entryContentsOf], the editor's "In this entry" panel, for both phones (dispatch 2026-12-26-02, piece D; the rule is
 * dispatch 2026-09-28-667's, the owner in RECORD -656: "Summary first, open to adjust (Recommended)"). The seven cases of
 * `:app`'s `EntryContentsTest`, which CI runs, with the places moved to 0,0 (the owner's convention for test points), and
 * two more that read what an item carries. Each reads the panel's arrangement itself: ids per list, counts, group states.
 */
class EntryContentsCommonTest {

    private val day = localDateOf(2026, 8, 1)
    private val stats = ComputeTrackStatisticsUseCase()

    private fun waypoint(id: String, trackId: String? = null, designation: WaypointDesignation? = null, at: Long = 0L) =
        Waypoint(id = id, lat = 0.0, lng = 0.0, altitude = null, name = id, note = "", createdAtEpochMillis = at, trackId = trackId, designation = designation)

    private fun track(id: String) = Track(id = id, name = id, startedAtEpochMillis = 0L, endedAtEpochMillis = 1L, points = emptyList())

    private fun find(id: String) = MushroomLogEntry.draft(id = id, location = null, date = day)

    private fun trackDecision(id: String, kept: Boolean = true) = TrackDecision(trackId = id, name = id, distanceMeters = 1_000.0, durationMillis = 600_000L, pointCount = 10, kept = kept)
    private fun waypointDecision(id: String, kept: Boolean = true) = WaypointDecision(waypointId = id, name = id, lat = 0.0, lng = 0.0, kept = kept)
    private fun findDecision(id: String, kept: Boolean = true) = FindDecision(findId = id, foundOn = day, ownIdentification = null, hasPhotos = false, kept = kept)

    /** One walk with its Start, End and a dropped waypoint, a loose waypoint and a find, every one decided and included. */
    private val walkDay = DerivedTrip(
        date = day,
        finds = listOf(find("f1")),
        tracks = listOf(track("t1")),
        waypoints = listOf(
            waypoint("start", trackId = "t1", designation = WaypointDesignation.ORIGIN, at = 1L),
            waypoint("dropped", trackId = "t1", at = 2L),
            waypoint("end", trackId = "t1", designation = WaypointDesignation.END, at = 3L),
            waypoint("loose", at = 4L),
        ),
        offlineRegions = emptyList(),
    )

    private val walkEntry = CartographyEntry.draft(id = "e1", date = day, updatedAtEpochMillis = 0L).copy(
        trackDecisions = listOf(trackDecision("t1")),
        waypointDecisions = listOf(waypointDecision("start"), waypointDecision("dropped"), waypointDecision("end"), waypointDecision("loose")),
        findDecisions = listOf(findDecision("f1")),
    )

    @Test
    fun aTracksStartEndAndDroppedWaypointSitUnderItAndTheLooseWaypointIsListedOnItsOwn() {
        val contents = entryContentsOf(walkEntry, walkDay, emptyList(), stats)

        assertEquals(listOf("t1"), contents.tracks.map { it.track.id })
        assertEquals(listOf("start", "dropped", "end"), contents.tracks.single().waypoints.map { it.id })
        assertEquals(listOf("loose"), contents.waypoints.map { it.id })
        assertEquals(listOf("f1"), contents.finds.map { it.id })
        assertEquals(emptyList(), contents.newItems.map { it.id })
        assertEquals(listOf("t1", "start", "dropped", "end"), contents.members(EntryGroup.TRACKS).map { it.id })
        assertEquals(listOf("loose"), contents.members(EntryGroup.WAYPOINTS).map { it.id })
    }

    /** The owner's example counts a walk's waypoints without its Start and End ("1 track, 5 waypoints" for five dropped). */
    @Test
    fun theIncludedCountsLeaveOutATracksOwnStartAndEnd() {
        val contents = entryContentsOf(walkEntry, walkDay, emptyList(), stats)

        assertEquals(EntryIncludedCounts(tracks = 1, waypoints = 2, finds = 1, offlineMaps = 0), contents.included)
    }

    @Test
    fun leftOutItemsAreNotCountedAndTheGroupSaysSomeOrAllAreLeftOut() {
        val entry = walkEntry.copy(
            waypointDecisions = listOf(waypointDecision("start"), waypointDecision("dropped", kept = false), waypointDecision("end"), waypointDecision("loose", kept = false)),
            findDecisions = listOf(findDecision("f1", kept = false)),
        )
        val contents = entryContentsOf(entry, walkDay, emptyList(), stats)

        assertEquals(EntryIncludedCounts(tracks = 1, waypoints = 0, finds = 0, offlineMaps = 0), contents.included)
        assertEquals(EntryGroupState.SOME_INCLUDED, contents.groupState(EntryGroup.TRACKS))
        assertEquals(EntryGroupState.ALL_LEFT_OUT, contents.groupState(EntryGroup.WAYPOINTS))
        assertEquals(EntryGroupState.ALL_LEFT_OUT, contents.groupState(EntryGroup.FINDS))
        assertEquals(EntryGroupState.EMPTY, contents.groupState(EntryGroup.OFFLINE_MAPS))
    }

    /**
     * Items new since the last save (live candidates with no decision) are listed at the top only. A new waypoint that
     * names an included track belongs to Tracks, so the Tracks switch settles it; a new loose one belongs to Waypoints; a
     * group holding only new items has not been chosen yet.
     */
    @Test
    fun newItemsAreListedAtTheTopOnlyEachInTheGroupWhoseSwitchSettlesIt() {
        val day2 = walkDay.copy(
            waypoints = walkDay.waypoints + waypoint("dropped-later", trackId = "t1", at = 5L) + waypoint("loose-later", at = 6L),
        )
        val region = OfflineRegionSummary(id = 7L, name = "Ridge", region = Region(lat = 0.0, lng = 0.0, radiusKm = 10), minZoom = 0.0, maxZoom = 14.0, tileCount = 1, sizeBytes = 1L, createdAtEpochMillis = 0L)
        val contents = entryContentsOf(walkEntry, day2, listOf(region), stats)

        assertEquals(listOf("dropped-later", "loose-later", "7"), contents.newItems.map { it.id })
        assertEquals(listOf("start", "dropped", "end"), contents.tracks.single().waypoints.map { it.id })
        assertEquals(listOf("loose"), contents.waypoints.map { it.id })
        assertEquals(listOf("t1", "start", "dropped", "end", "dropped-later"), contents.members(EntryGroup.TRACKS).map { it.id })
        assertEquals(listOf("loose", "loose-later"), contents.members(EntryGroup.WAYPOINTS).map { it.id })
        assertEquals(EntryGroupState.NOT_CHOSEN, contents.groupState(EntryGroup.OFFLINE_MAPS))
        assertEquals(2, contents.included.waypoints, "a new item is not counted as included")
    }

    /** Before the day loads, the panel still shows every decision; with no live record to name a track, each waypoint is listed on its own. */
    @Test
    fun withNoCandidatesLoadedEveryDecidedWaypointIsListedOnItsOwnAndNothingIsNew() {
        val contents = entryContentsOf(walkEntry, candidates = null, candidateOfflineRegions = emptyList(), computeTrackStatistics = stats)

        assertEquals(listOf("t1"), contents.tracks.map { it.track.id })
        assertEquals(emptyList(), contents.tracks.single().waypoints.map { it.id })
        assertEquals(listOf("start", "dropped", "end", "loose"), contents.waypoints.map { it.id })
        assertEquals(emptyList(), contents.newItems.map { it.id })
        assertEquals(4, contents.included.waypoints, "unknown designations count as waypoints")
    }

    /**
     * The per-item setters move a changed decision to the end of its list. The panel orders decided items as the day
     * lists them, so flipping a switch does not move its row; one no longer live goes after.
     */
    @Test
    fun decidedItemsKeepTheDaysOrderHoweverTheirDecisionsAreStored() {
        val entry = walkEntry.copy(
            waypointDecisions = listOf(waypointDecision("gone"), waypointDecision("loose"), waypointDecision("end"), waypointDecision("start"), waypointDecision("dropped")),
        )
        val contents = entryContentsOf(entry, walkDay, emptyList(), stats)

        assertEquals(listOf("start", "dropped", "end"), contents.tracks.single().waypoints.map { it.id })
        assertEquals(listOf("loose", "gone"), contents.waypoints.map { it.id })
    }

    @Test
    fun anOfflineMapDecisionIsCountedAndGrouped() {
        val entry = walkEntry.copy(offlineRegionDecisions = listOf(OfflineRegionDecision(offlineRegionId = 3L, name = "Ridge", lat = 0.0, lng = 0.0, radiusKm = 10, kept = true)))
        val contents = entryContentsOf(entry, walkDay, emptyList(), stats)

        assertEquals(1, contents.included.offlineMaps)
        assertEquals(listOf("3"), contents.members(EntryGroup.OFFLINE_MAPS).map { it.id })
        assertEquals(EntryGroupState.ALL_INCLUDED, contents.groupState(EntryGroup.OFFLINE_MAPS))
    }

    /** A decided track shows the figures saved with its decision; a new one shows figures worked out from its points. */
    @Test
    fun aDecidedTrackCarriesItsSavedFiguresAndANewTrackItsOwn() {
        val walked = track("t2").copy(
            endedAtEpochMillis = 60_000L,
            points = listOf(
                TrackPoint(lat = 0.0, lng = 0.0, altitude = null, accuracyMeters = null, timestampEpochMillis = 0L),
                TrackPoint(lat = 0.0, lng = 0.001, altitude = null, accuracyMeters = null, timestampEpochMillis = 60_000L),
            ),
        )
        val contents = entryContentsOf(walkEntry, walkDay.copy(tracks = walkDay.tracks + walked), emptyList(), stats)
        val expected = stats(walked.points)

        val decided = contents.tracks.single().track
        assertEquals(1_000.0, decided.distanceMeters)
        assertEquals(600_000L, decided.durationMillis)
        assertEquals(10, decided.pointCount)
        assertSame(walkDay.tracks.single(), decided.liveTrack)
        assertEquals(Inclusion.INCLUDED, decided.inclusion)

        val new = contents.newItems.single() as EntryTrackItem
        assertEquals("t2", new.id)
        assertEquals(expected.distanceMeters, new.distanceMeters)
        assertEquals(expected.durationMillis, new.durationMillis)
        assertEquals(2, new.pointCount)
        assertSame(walked, new.liveTrack)
        assertEquals(Inclusion.NEW, new.inclusion)
    }

    /** A find's row carries its day and name; a waypoint whose record is gone carries no track and no designation. */
    @Test
    fun aFindCarriesItsDayAndAWaypointWithNoLiveRecordCarriesNoTrack() {
        val entry = walkEntry.copy(
            waypointDecisions = walkEntry.waypointDecisions + waypointDecision("gone", kept = false),
            findDecisions = listOf(FindDecision(findId = "f1", foundOn = day, ownIdentification = "Chanterelle", hasPhotos = false, kept = true)),
        )
        val contents = entryContentsOf(entry, walkDay, emptyList(), stats)

        assertEquals(EntryFindItem(id = "f1", foundOn = day, ownIdentification = "Chanterelle", inclusion = Inclusion.INCLUDED), contents.finds.single())
        val gone = contents.waypoints.single { it.id == "gone" }
        assertNull(gone.trackId)
        assertNull(gone.designation)
        assertEquals(Inclusion.LEFT_OUT, gone.inclusion)
        assertEquals(WaypointDesignation.ORIGIN, contents.tracks.single().waypoints.first().designation)
    }
}
