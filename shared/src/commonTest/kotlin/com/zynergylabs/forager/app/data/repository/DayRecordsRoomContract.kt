package com.zynergylabs.forager.app.data.repository

import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.data.local.OfflineRegionEntity
import com.zynergylabs.forager.app.domain.GetDerivedTripUseCase
import com.zynergylabs.forager.app.domain.OfflineRegionMetadata
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.time.LocalDate
import com.zynergylabs.forager.app.domain.time.localDateOf
import com.zynergylabs.forager.app.domain.time.zoneOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/**
 * The day's records against a real `ForagerDatabase`, for both phones (dispatch 2026-12-26-02, piece D; the planner's
 * ruling Q4: real-database tests are common tests that take a database from a factory, run where a SQLite driver is).
 * **Abstract, so it runs nowhere in this repository:** Forager's `:shared` has no driver and gets none. Forager-iOS
 * subclasses it in its own test set, giving [openDatabase] a fresh, empty, migrated database per test. On Android the
 * same cases are `:app`'s `DayRecordsDatabaseTest` (Robolectric's SQLite), which CI runs.
 *
 * The day is 5 August 2026 in `America/Los_Angeles`; its bounds are `java.time`'s (see `LocalDayRangeCommonTest`), written
 * out so a wrong bound shows as a wrong row. Positions are 0,0 (the owner's convention for test points).
 */
abstract class DayRecordsRoomContract {

    /** A fresh, empty database for one test; the subclass closes it. */
    abstract suspend fun openDatabase(): ForagerDatabase

    private val zone = zoneOf("America/Los_Angeles")
    private val day = localDateOf(2026, 8, 5)
    private val dayStart = 1_785_913_200_000L
    private val dayEnd = 1_785_999_600_000L

    private fun region(id: Long, createdAt: Long, isEntryCapture: Boolean = false) = OfflineRegionEntity(
        id = id,
        name = "Region $id",
        lat = 0.0,
        lng = 0.0,
        radiusKm = 10,
        minZoom = 10.0,
        maxZoom = 15.0,
        createdAtEpochMillis = createdAt,
        isEntryCapture = isEntryCapture,
    )

    private fun find(id: String, on: LocalDate, isDraft: Boolean = false) = MushroomLogEntry.draft(id = id, location = null, date = on).copy(isDraft = isDraft)

    private fun waypoint(id: String, at: Long) = Waypoint(id = id, lat = 0.0, lng = 0.0, altitude = null, name = id, note = "", createdAtEpochMillis = at)

    private fun useCase(database: ForagerDatabase) = GetDerivedTripUseCase(
        mushroomLogRepository = RoomMushroomLogRepository(database.mushroomLogDao()),
        trackRepository = RoomTrackRepository(database.trackDao()),
        waypointRepository = RoomWaypointRepository(database.waypointDao()),
        offlineRegionDayIndex = RoomOfflineRegionDayIndex(database.offlineRegionDao()),
    )

    @Test
    fun theOfflineMapsOfADayAreThoseDownloadedInItFirstMomentInNextMidnightOut() = runTest {
        val database = openDatabase()
        val dao = database.offlineRegionDao()
        dao.upsert(region(1L, createdAt = dayStart - 1L))
        dao.upsert(region(2L, createdAt = dayStart))
        dao.upsert(region(3L, createdAt = dayEnd - 1L))
        dao.upsert(region(4L, createdAt = dayEnd))

        val regions = RoomOfflineRegionDayIndex(dao).getRegionsCreatedOn(dayStart, dayEnd).getOrThrow()

        assertEquals(listOf(2L, 3L), regions.map { it.id }.sorted())
    }

    @Test
    fun anOfflineMapOfTheDayReadsBackEveryStoredField() = runTest {
        val database = openDatabase()
        database.offlineRegionDao().upsert(
            OfflineRegionEntity(id = 42L, name = "Ridge", lat = 0.001, lng = 0.002, radiusKm = 7, minZoom = 9.0, maxZoom = 14.0, createdAtEpochMillis = dayStart + 5L, isEntryCapture = true),
        )

        assertEquals(
            listOf(
                OfflineRegionMetadata(id = 42L, name = "Ridge", region = Region(lat = 0.001, lng = 0.002, radiusKm = 7), minZoom = 9.0, maxZoom = 14.0, createdAtEpochMillis = dayStart + 5L, isEntryCapture = true),
            ),
            RoomOfflineRegionDayIndex(database.offlineRegionDao()).getRegionsCreatedOn(dayStart, dayEnd).getOrThrow(),
        )
    }

    @Test
    fun aDaysRecordsAreThatDaysOnlyDraftFindsIncluded() = runTest {
        val database = openDatabase()
        val finds = RoomMushroomLogRepository(database.mushroomLogDao())
        finds.save(find("day-before", localDateOf(2026, 8, 4))).getOrThrow()
        finds.save(find("on-the-day", day)).getOrThrow()
        finds.save(find("draft-on-the-day", day, isDraft = true)).getOrThrow()
        finds.save(find("day-after", localDateOf(2026, 8, 6))).getOrThrow()
        val waypoints = RoomWaypointRepository(database.waypointDao())
        waypoints.save(waypoint("last-moment-before", dayStart - 1L)).getOrThrow()
        waypoints.save(waypoint("first-moment", dayStart)).getOrThrow()
        waypoints.save(waypoint("last-moment", dayEnd - 1L)).getOrThrow()
        waypoints.save(waypoint("next-midnight", dayEnd)).getOrThrow()
        database.offlineRegionDao().upsert(region(1L, createdAt = dayStart - 1L))
        database.offlineRegionDao().upsert(region(2L, createdAt = dayStart))
        database.offlineRegionDao().upsert(region(4L, createdAt = dayEnd))

        val trip = useCase(database)(day, zone).getOrThrow()

        assertEquals(day, trip.date)
        assertEquals(listOf("draft-on-the-day", "on-the-day"), trip.finds.map { it.id }.sorted())
        assertEquals(listOf("first-moment", "last-moment"), trip.waypoints.map { it.id }.sorted())
        assertEquals(listOf(2L), trip.offlineRegions.map { it.id })
    }

    @Test
    fun aTrackAcrossMidnightIsInBothDaysWithItsPointsAndInNoOther() = runTest {
        val database = openDatabase()
        val tracks = RoomTrackRepository(database.trackDao())
        val startedAt = dayEnd - 7_200_000L
        val endedAt = dayEnd + 3_600_000L
        tracks.create(Track(id = "midnight-track", name = null, startedAtEpochMillis = startedAt, endedAtEpochMillis = endedAt, points = emptyList())).getOrThrow()
        tracks.appendPoints("midnight-track", listOf(TrackPoint(lat = 0.0, lng = 0.0, altitude = null, accuracyMeters = null, timestampEpochMillis = startedAt))).getOrThrow()
        tracks.end("midnight-track", endedAt).getOrThrow()
        // Ended in the last moment before the day began: the day before's only.
        tracks.create(Track(id = "ended-before", name = null, startedAtEpochMillis = dayStart - 10L, endedAtEpochMillis = dayStart - 1L, points = emptyList())).getOrThrow()
        tracks.end("ended-before", dayStart - 1L).getOrThrow()

        val theDay = useCase(database)(day, zone).getOrThrow()
        val theNext = useCase(database)(localDateOf(2026, 8, 6), zone).getOrThrow()
        val theOneAfter = useCase(database)(localDateOf(2026, 8, 7), zone).getOrThrow()

        assertEquals(listOf("midnight-track"), theDay.tracks.map { it.id })
        assertEquals(1, theDay.tracks.single().points.size)
        assertEquals(listOf("midnight-track"), theNext.tracks.map { it.id })
        assertEquals(emptyList(), theOneAfter.tracks.map { it.id })
    }
}
