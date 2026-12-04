package com.zynergylabs.forager.app.data.repository

import androidx.room3.useWriterConnection
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.domain.coreLocationFixTreatment
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation

/**
 * The known contents of the Android-made fixture databases, and how they are written (dispatch 2026-12-04-02; the owner,
 * RECORD -2265: "Move them to :shared (Recommended)", "plus a fixture database written by Android's own SQLite for iOS to
 * read"; RECORD -2268: "Emulator file + Robolectric check (Recommended)").
 *
 * This file exists twice, byte for byte: here, for the Robolectric writer and the read-back tests, and in
 * `app/src/androidTest/` for the emulator writer (`AndroidMadeDatabaseOnEmulatorTest`), because the two test source sets
 * cannot see each other. `AndroidMadeDatabaseTest` fails if the two copies differ.
 *
 * Coordinates are made up, a few metres from 0, 0, so the files name no real place. Every float is exact in binary and every
 * double is a literal or a quotient of two exact integers, so a reader compares with `==`. Times are whole seconds except
 * where a point is meant to carry milliseconds.
 */
internal object AndroidMadeDatabase {
    /** The file written on the Android emulator, with Android's own SQLite: the fixture for Forager-iOS. */
    const val EMULATOR_RESOURCE = "fixtures/android-made-database/forager-emulator.db"

    /** The file written under Robolectric (Android's framework and driver, Robolectric's SQLite): Forager's write-path check. */
    const val ROBOLECTRIC_RESOURCE = "fixtures/android-made-database/forager-robolectric.db"

    const val WALK_ID = "android-made-walk"
    const val OPEN_ID = "android-made-open"
    private const val T0 = 1_796_256_000_000L

    private fun gps(second: Int) = TrackPoint(
        lat = second / 10_000.0,
        lng = second / 5_000.0,
        altitude = 100.5 + second,
        accuracyMeters = 4.5f,
        timestampEpochMillis = T0 + second * 1_000L,
        speedMetersPerSecond = 1.25f,
        speedAccuracyMetersPerSecond = 0.5f,
        pressureHpa = 1013.25f,
    )

    /** A point with milliseconds: what Android stores for a network-provider fix. The read path leaves it out. */
    val withMilliseconds = TrackPoint(
        lat = 0.0005,
        lng = 0.0010,
        altitude = null,
        accuracyMeters = 32.0f,
        timestampEpochMillis = T0 + 5_183L,
    )

    /** A passing iOS fix as the shared rule makes it: Core Location at 5 m, its 6.183 s rounded down to 6 s. Kept. */
    val iosShaped = TrackPoint(
        lat = 0.0006,
        lng = 0.0012,
        altitude = 106.5,
        accuracyMeters = 5.0f,
        timestampEpochMillis = coreLocationFixTreatment(5.0f, T0 + 6_183L)!!.timestampEpochMillis,
        speedMetersPerSecond = 1.5f,
        speedAccuracyMetersPerSecond = null,
        pressureHpa = null,
    )

    /** Every point of the walk, in the order written: two batches, as the recorder appends them. */
    val firstBatch = listOf(gps(0), gps(1), gps(2), gps(3))
    val secondBatch = listOf(gps(4), withMilliseconds, iosShaped, gps(7))

    val origin = Waypoint(
        id = "android-made-origin", lat = 0.0, lng = 0.0, altitude = 100.5, name = "Start", note = "",
        createdAtEpochMillis = T0, trackId = WALK_ID, designation = WaypointDesignation.ORIGIN,
    )
    val end = Waypoint(
        id = "android-made-end", lat = 0.0007, lng = 0.0014, altitude = null, name = "End", note = "Finished here",
        createdAtEpochMillis = T0 + 8_000L, trackId = WALK_ID, designation = WaypointDesignation.END,
    )

    /** No track, no designation, no altitude, and text beyond ASCII (two- and three-byte characters and a four-byte emoji). */
    val loose = Waypoint(
        id = "android-made-loose", lat = -0.0003, lng = -0.0004, altitude = null, name = "Chanterelles été",
        note = "Two — under the beech 🍄", createdAtEpochMillis = T0 + 60_000L,
    )

    const val WALK_ENDED_AT = T0 + 9_000L

    /** The walk as the read path returns it: the point with milliseconds left out and counted. */
    val walkAsRead = Track(
        id = WALK_ID,
        name = "Android-made walk",
        startedAtEpochMillis = T0,
        endedAtEpochMillis = WALK_ENDED_AT,
        points = firstBatch + listOf(gps(4), iosShaped, gps(7)),
        originWaypointId = origin.id,
        excludedPointCount = 1,
    )

    /** A recording that never ended: no name, no points. */
    val openAsRead = Track(id = OPEN_ID, name = null, startedAtEpochMillis = T0 + 120_000L, endedAtEpochMillis = null, points = emptyList())

    /**
     * Writes the values above into [database], the file at [file], through the shared repositories, in the order a
     * recording makes them, then checkpoints the WAL into the main file. The caller closes the database. Throws if the
     * checkpoint is blocked or the `-wal` file still holds anything with the database open (a TRUNCATE checkpoint that
     * succeeded leaves it at zero bytes). The frame counts the pragma returns are not checked: after TRUNCATE both are 0
     * whatever happened (the review's S2, RECORD -2270).
     */
    suspend fun write(database: ForagerDatabase, file: java.io.File) {
        val tracks = RoomTrackRepository(database.trackDao())
        val waypoints = RoomWaypointRepository(database.waypointDao())
        tracks.create(Track(WALK_ID, walkAsRead.name, walkAsRead.startedAtEpochMillis, endedAtEpochMillis = null, points = emptyList())).getOrThrow()
        tracks.appendPoints(WALK_ID, firstBatch).getOrThrow()
        waypoints.save(origin).getOrThrow()
        tracks.setOriginWaypoint(WALK_ID, origin.id).getOrThrow()
        tracks.appendPoints(WALK_ID, secondBatch).getOrThrow()
        waypoints.save(end).getOrThrow()
        tracks.end(WALK_ID, WALK_ENDED_AT).getOrThrow()
        tracks.create(openAsRead).getOrThrow()
        waypoints.save(loose).getOrThrow()

        val busy = database.useWriterConnection { connection ->
            connection.usePrepared("PRAGMA wal_checkpoint(TRUNCATE)") { s ->
                check(s.step()) { "PRAGMA wal_checkpoint returned no row" }
                s.getLong(0)
            }
        }
        check(busy == 0L) { "the checkpoint was blocked" }
        val wal = java.io.File(file.path + "-wal")
        check(!wal.exists() || wal.length() == 0L) { "the WAL still holds ${wal.length()} bytes after the checkpoint, database open" }
    }
}
