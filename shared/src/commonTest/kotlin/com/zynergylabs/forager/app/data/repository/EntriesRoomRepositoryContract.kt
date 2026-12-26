package com.zynergylabs.forager.app.data.repository

import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.domain.model.CartographyEntry
import com.zynergylabs.forager.app.domain.model.FindDecision
import com.zynergylabs.forager.app.domain.model.OfflineRegionDecision
import com.zynergylabs.forager.app.domain.model.PhotoAttachment
import com.zynergylabs.forager.app.domain.model.TrackDecision
import com.zynergylabs.forager.app.domain.model.WaypointDecision
import com.zynergylabs.forager.app.domain.time.localDateOf
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/**
 * The Entries' storage rules against a real database, for both phones (dispatch 2026-12-26-02, piece C; the planner's ruling
 * on Q4: real-database tests are common tests that take a database from a factory, and Forager's `:shared` gets no test
 * dependency). **Abstract, so it runs nowhere in this repository:** Forager's `:shared` has no SQLite driver in its tests.
 * Forager-iOS runs it by subclassing it beside its own database tests and returning a fresh database from [openDatabase]
 * (its `roomBuilder(freshDatabasePath(...)).build()`, the JVM's bundled SQLite and iOS's own). On Android the same rules are
 * held by `:app`'s Robolectric tests, which CI runs: `EntryDeleteRefRowsTest`, `TrackDeleteEntryRefsTest`,
 * `LiveWaypointTrackCountsTest`, `LiveRegionPhotoCountsTest`.
 *
 * Each case reads the tables themselves, not a count: every count joins `cartography_entries`, so a ref row that outlived
 * its entry would still count 0 and a check on the count could not fail (docs/audits/2026-10-28-records-follow-ups-look.md).
 * Positions are 0,0 (the owner's convention for test points).
 */
abstract class EntriesRoomRepositoryContract {

    /** A new, empty database at version 24, all migrations registered; closed by this class after each case. */
    abstract fun openDatabase(): ForagerDatabase

    private lateinit var database: ForagerDatabase
    private lateinit var repository: RoomCartographyEntryRepository
    private lateinit var counts: RoomEntryReferenceCountSource

    @BeforeTest
    fun openIt() {
        database = openDatabase()
        repository = RoomCartographyEntryRepository(database.cartographyEntryDao())
        counts = RoomEntryReferenceCountSource(database.cartographyEntryDao())
    }

    @AfterTest
    fun closeIt() {
        database.close()
    }

    private fun entry(id: String, isDraft: Boolean = false) =
        CartographyEntry.draft(id = id, date = localDateOf(2026, 9, 20), updatedAtEpochMillis = 1_000L).copy(isDraft = isDraft)

    private fun waypoint(id: String, kept: Boolean = true) = WaypointDecision(waypointId = id, name = id, lat = 0.0, lng = 0.0, kept = kept)
    private fun track(id: String, kept: Boolean = true) = TrackDecision(trackId = id, name = id, distanceMeters = 0.0, durationMillis = 0L, pointCount = 0, kept = kept)
    private fun region(id: Long, kept: Boolean = true) = OfflineRegionDecision(offlineRegionId = id, name = "r$id", lat = 0.0, lng = 0.0, radiusKm = 5, kept = kept)
    private fun find(id: String, kept: Boolean = true) = FindDecision(findId = id, foundOn = localDateOf(2026, 9, 19), ownIdentification = "f$id", hasPhotos = true, kept = kept)

    private fun everything(id: String) = entry(id).copy(
        text = "Ridge walk",
        tags = listOf("autumn", "ridge"),
        findDecisions = listOf(find("f-1"), find("f-2", kept = false)),
        trackDecisions = listOf(track("t-1")),
        waypointDecisions = listOf(waypoint("wp-1")),
        offlineRegionDecisions = listOf(region(7L)),
        photos = listOf(PhotoAttachment("p-1", 5L)),
        shownOnMap = true,
    )

    /** Every child row the entry [id] has, table by table, read from the tables. */
    private suspend fun childRows(id: String): Map<String, Int> {
        val dao = database.cartographyEntryDao()
        return mapOf(
            "track refs" to dao.getTrackRefs(id).size,
            "waypoint refs" to dao.getWaypointRefs(id).size,
            "offline region refs" to dao.getOfflineRegionRefs(id).size,
            "find refs" to dao.getFindRefs(id).size,
            "photo refs" to dao.getPhotoRefs(id).size,
            "track paths" to dao.getTrackPaths(id).size,
        )
    }

    @Test
    fun anEntryReadsBackAsItWasWrittenEveryField() = runTest {
        val written = everything("e-1")

        repository.save(written).getOrThrow()

        assertEquals(written, repository.getById("e-1").getOrThrow())
        assertEquals("2026-09-20", database.cartographyEntryDao().getById("e-1")?.date, "the date is stored as ISO text")
        assertEquals("autumn␟ridge", database.cartographyEntryDao().getById("e-1")?.tags, "tags are joined by the unit separator")
    }

    @Test
    fun aDeleteLeavesNoRowOfTheEntryInAnyTable() = runTest {
        repository.save(everything("e-1")).getOrThrow()
        database.cartographyEntryDao().copyTrackPathToEveryRef("t-1", byteArrayOf(1, 2, 3))
        assertEquals(
            mapOf("track refs" to 1, "waypoint refs" to 1, "offline region refs" to 1, "find refs" to 2, "photo refs" to 1, "track paths" to 1),
            childRows("e-1"),
            "positive control: every child table holds the entry's rows",
        )

        repository.delete("e-1").getOrThrow()

        assertEquals(null, database.cartographyEntryDao().getById("e-1"), "the entry's own row")
        assertEquals(childRows("e-1").mapValues { 0 }, childRows("e-1"), "a child row outlived its entry")
    }

    @Test
    fun aDeleteOfOneEntryLeavesAnotherEntrysRowsAlone() = runTest {
        repository.save(everything("e-1")).getOrThrow()
        repository.save(everything("e-2")).getOrThrow()

        repository.delete("e-1").getOrThrow()

        assertEquals(everything("e-2"), repository.getById("e-2").getOrThrow())
    }

    @Test
    fun deletingAnEntryThatIsNotStoredIsANoOpNotAFailure() = runTest {
        assertTrue(repository.delete("never-stored").isSuccess)
    }

    @Test
    fun aSaveReplacesTheRefRowsWholesaleAndLeavesNoOrphan() = runTest {
        repository.save(everything("e-1")).getOrThrow()

        val fewer = everything("e-1").copy(findDecisions = emptyList(), waypointDecisions = listOf(waypoint("wp-9")), photos = emptyList())
        repository.save(fewer).getOrThrow()

        assertEquals(fewer, repository.getById("e-1").getOrThrow())
        assertEquals(listOf("wp-9"), database.cartographyEntryDao().getWaypointRefs("e-1").map { it.waypointId })
        assertEquals(0, database.cartographyEntryDao().getFindRefs("e-1").size)
        assertEquals(0, database.cartographyEntryDao().getPhotoRefs("e-1").size)
    }

    @Test
    fun committedAndDraftEntriesAreListedApart() = runTest {
        repository.save(entry("committed")).getOrThrow()
        repository.save(entry("draft", isDraft = true)).getOrThrow()

        assertEquals(listOf("committed"), repository.getAll().getOrThrow().map { it.id })
        assertEquals(listOf("draft"), repository.getAllDrafts().getOrThrow().map { it.id })
    }

    @Test
    fun showingAnEntryOnTheMapChangesThatFlagOnly() = runTest {
        repository.save(entry("e-1").copy(text = "kept")).getOrThrow()

        repository.setShownOnMap("e-1", true).getOrThrow()

        assertEquals(entry("e-1").copy(text = "kept", shownOnMap = true), repository.getById("e-1").getOrThrow())
    }

    @Test
    fun showingAMissingEntryOnTheMapIsAFailureNotANoOp() = runTest {
        val result = repository.setShownOnMap("never-stored", true)

        assertEquals("No Cartography entry 'never-stored' to show or hide on the map.", result.exceptionOrNull()?.message)
    }

    @Test
    fun theUsedInCountsCountCommittedEntriesAndKeptReferencesOnlyOneCountPerId() = runTest {
        repository.save(entry("a").copy(waypointDecisions = listOf(waypoint("wp-1")), trackDecisions = listOf(track("t-1")), offlineRegionDecisions = listOf(region(7L)), photos = listOf(PhotoAttachment("p-1", 1L)))).getOrThrow()
        repository.save(entry("b").copy(waypointDecisions = listOf(waypoint("wp-1"), waypoint("wp-2", kept = false)), trackDecisions = listOf(track("t-1", kept = false)), photos = listOf(PhotoAttachment("p-1", 1L)))).getOrThrow()
        repository.save(entry("draft", isDraft = true).copy(waypointDecisions = listOf(waypoint("wp-1"), waypoint("wp-3")), trackDecisions = listOf(track("t-2")), offlineRegionDecisions = listOf(region(8L)), photos = listOf(PhotoAttachment("p-2", 1L)))).getOrThrow()

        assertEquals(mapOf("wp-1" to 2), counts.waypointCounts().first(), "waypoints: two committed entries keep wp-1; wp-2 is left out, wp-3 only in a draft")
        assertEquals(mapOf("t-1" to 1), counts.trackCounts().first(), "tracks: one committed entry keeps t-1; t-2 only in a draft")
        assertEquals(mapOf(7L to 1), counts.offlineRegionCounts().first(), "offline regions: one committed entry keeps region 7; region 8 only in a draft")
        assertEquals(mapOf("p-1" to 2), counts.photoCounts().first(), "photos: two committed entries keep p-1; p-2 only in a draft")
        assertEquals(2, repository.countEntriesReferencingWaypoint("wp-1").getOrThrow(), "the one-shot count agrees")
        assertEquals(0, repository.countEntriesReferencingWaypoint("wp-3").getOrThrow(), "a draft's reference is not counted")
    }
}
