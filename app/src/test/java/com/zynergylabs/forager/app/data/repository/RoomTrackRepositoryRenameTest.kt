package com.zynergylabs.forager.app.data.repository

import android.app.Application
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.domain.GpxCodec
import com.zynergylabs.forager.app.domain.model.GpxDocument
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * [RoomTrackRepository.rename] against a real, in-memory Room database (dispatch 2026-12-06-02): the SQL writes the name and
 * nothing else, clears it to `NULL`, and does nothing for an unknown id. Then what the GPX file carries: a renamed track's
 * `<name>`, and none once cleared (`GpxCodec.kt:76`, unchanged). In its own class so [RoomTrackRepositoryTest] is not edited.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomTrackRepositoryRenameTest {

    private lateinit var database: ForagerDatabase
    private lateinit var repository: RoomTrackRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Application>(),
            ForagerDatabase::class.java,
        ).build()
        repository = RoomTrackRepository(database.trackDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun point(t: Long) = TrackPoint(lat = 45.0, lng = -122.0, altitude = null, accuracyMeters = 5f, timestampEpochMillis = t)

    private suspend fun seed(): Track {
        val track = Track(id = "t1", name = null, startedAtEpochMillis = 1_000L, endedAtEpochMillis = 3_000L, points = emptyList(), originWaypointId = "wp-1")
        repository.create(track).getOrThrow()
        repository.appendPoints("t1", listOf(point(2_000L), point(3_000L))).getOrThrow()
        return repository.getById("t1").getOrThrow()!!
    }

    @Test
    fun `a rename writes the name and nothing else`() = runTest {
        val before = seed()

        repository.rename("t1", "Creek walk").getOrThrow()

        val after = repository.getById("t1").getOrThrow()!!
        assertEquals("Creek walk", after.name)
        assertEquals(before.copy(name = "Creek walk"), after)
    }

    @Test
    fun `a cleared name is stored as null`() = runTest {
        seed()
        repository.rename("t1", "Creek walk").getOrThrow()

        repository.rename("t1", null).getOrThrow()

        assertNull(repository.getById("t1").getOrThrow()!!.name)
    }

    @Test
    fun `a rename of an unknown id is a no-op, not a failure, and creates nothing`() = runTest {
        seed()

        val result = repository.rename("no-such", "Creek walk")

        assertTrue(result.isSuccess)
        assertEquals(listOf("t1"), repository.getAll().getOrThrow().map { it.id })
        assertNull(repository.getById("t1").getOrThrow()!!.name)
    }

    @Test
    fun `the GPX file carries a renamed track's name, and none once it is cleared`() = runTest {
        seed()
        repository.rename("t1", "Creek & ridge").getOrThrow()
        val named = GpxCodec.encode(GpxDocument(track = repository.getById("t1").getOrThrow(), waypoints = emptyList()))
        assertTrue(named, named.contains("<name>Creek &amp; ridge</name>"))

        repository.rename("t1", null).getOrThrow()
        val cleared = GpxCodec.encode(GpxDocument(track = repository.getById("t1").getOrThrow(), waypoints = emptyList()))
        assertFalse(cleared, cleared.contains("<name>"))
    }
}
