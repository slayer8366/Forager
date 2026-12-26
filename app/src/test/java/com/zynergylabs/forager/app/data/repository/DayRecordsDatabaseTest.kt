package com.zynergylabs.forager.app.data.repository

import android.app.Application
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.data.local.OfflineRegionEntity
import com.zynergylabs.forager.app.domain.GetDerivedTripUseCase
import com.zynergylabs.forager.app.domain.OfflineRegionMetadata
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The day's records at the day's own edges, against a real in-memory Room database (dispatch 2026-12-26-02, piece D).
 * `GetDerivedTripUseCaseTest` places each record well inside its day; nothing there, or anywhere else in `:app`, reads
 * [RoomOfflineRegionDayIndex] for a region downloaded on another day, so a day index that returned every region would
 * have turned no test red. These cases put a record at the last moment before the day, its first moment, its last moment
 * and the next midnight, and read back which the day claims. The same cases are `:shared`'s `DayRecordsRoomContract`,
 * which Forager-iOS runs against its own database.
 *
 * The bounds are `java.time`'s, worked out here and not through `LocalDayRange`. Positions are 0,0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DayRecordsDatabaseTest {

    private val zone = ZoneId.of("America/Los_Angeles")
    private val day = LocalDate.of(2026, 8, 5)
    private val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
    private val dayEnd = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    private lateinit var database: ForagerDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Application>(), ForagerDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        database.close()
    }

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

    private fun useCase() = GetDerivedTripUseCase(
        mushroomLogRepository = RoomMushroomLogRepository(database.mushroomLogDao()),
        trackRepository = RoomTrackRepository(database.trackDao()),
        waypointRepository = RoomWaypointRepository(database.waypointDao()),
        offlineRegionDayIndex = RoomOfflineRegionDayIndex(database.offlineRegionDao()),
    )

    @Test
    fun `the offline maps of a day are those downloaded in it, first moment in, next midnight out`() = runTest {
        val dao = database.offlineRegionDao()
        dao.upsert(region(1L, createdAt = dayStart - 1L))
        dao.upsert(region(2L, createdAt = dayStart))
        dao.upsert(region(3L, createdAt = dayEnd - 1L))
        dao.upsert(region(4L, createdAt = dayEnd))

        val regions = RoomOfflineRegionDayIndex(dao).getRegionsCreatedOn(dayStart, dayEnd).getOrThrow()

        assertEquals(listOf(2L, 3L), regions.map { it.id }.sorted())
    }

    @Test
    fun `an offline map of the day reads back every stored field`() = runTest {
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
    fun `a day's records are that day's only, draft finds included`() = runTest {
        val finds = RoomMushroomLogRepository(database.mushroomLogDao())
        finds.save(find("day-before", LocalDate.of(2026, 8, 4))).getOrThrow()
        finds.save(find("on-the-day", day)).getOrThrow()
        finds.save(find("draft-on-the-day", day, isDraft = true)).getOrThrow()
        finds.save(find("day-after", LocalDate.of(2026, 8, 6))).getOrThrow()
        val waypoints = RoomWaypointRepository(database.waypointDao())
        waypoints.save(waypoint("last-moment-before", dayStart - 1L)).getOrThrow()
        waypoints.save(waypoint("first-moment", dayStart)).getOrThrow()
        waypoints.save(waypoint("last-moment", dayEnd - 1L)).getOrThrow()
        waypoints.save(waypoint("next-midnight", dayEnd)).getOrThrow()
        database.offlineRegionDao().upsert(region(1L, createdAt = dayStart - 1L))
        database.offlineRegionDao().upsert(region(2L, createdAt = dayStart))
        database.offlineRegionDao().upsert(region(4L, createdAt = dayEnd))

        val trip = useCase()(day, zone).getOrThrow()

        assertEquals(day, trip.date)
        assertEquals(listOf("draft-on-the-day", "on-the-day"), trip.finds.map { it.id }.sorted())
        assertEquals(listOf("first-moment", "last-moment"), trip.waypoints.map { it.id }.sorted())
        assertEquals(listOf(2L), trip.offlineRegions.map { it.id })
    }

    @Test
    fun `a track across midnight is in both days with its points, and in no other`() = runTest {
        val tracks = RoomTrackRepository(database.trackDao())
        val startedAt = dayEnd - 7_200_000L
        val endedAt = dayEnd + 3_600_000L
        tracks.create(Track(id = "midnight-track", name = null, startedAtEpochMillis = startedAt, endedAtEpochMillis = endedAt, points = emptyList())).getOrThrow()
        tracks.appendPoints("midnight-track", listOf(TrackPoint(lat = 0.0, lng = 0.0, altitude = null, accuracyMeters = null, timestampEpochMillis = startedAt))).getOrThrow()
        tracks.end("midnight-track", endedAt).getOrThrow()
        // Ended in the last moment before the day began: the day before's only.
        tracks.create(Track(id = "ended-before", name = null, startedAtEpochMillis = dayStart - 10L, endedAtEpochMillis = dayStart - 1L, points = emptyList())).getOrThrow()
        tracks.end("ended-before", dayStart - 1L).getOrThrow()

        val theDay = useCase()(day, zone).getOrThrow()
        val theNext = useCase()(LocalDate.of(2026, 8, 6), zone).getOrThrow()
        val theOneAfter = useCase()(LocalDate.of(2026, 8, 7), zone).getOrThrow()

        assertEquals(listOf("midnight-track"), theDay.tracks.map { it.id })
        assertEquals(1, theDay.tracks.single().points.size)
        assertEquals(listOf("midnight-track"), theNext.tracks.map { it.id })
        assertEquals(emptyList<String>(), theOneAfter.tracks.map { it.id })
    }
}
