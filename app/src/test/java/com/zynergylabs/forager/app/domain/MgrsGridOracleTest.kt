package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.MgrsCoordinate
import mil.nga.grid.features.Point
import mil.nga.mgrs.MGRS
import mil.nga.mgrs.grid.GridType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

/**
 * [MgrsGrid], the common-Kotlin port of NGA's conversion, against NGA's own `mil.nga:mgrs` as the oracle, byte for
 * byte, over dense synthetic grids (dispatch 2026-12-06-01; the owner, RECORD -2306: "Port to shared Kotlin
 * (Recommended)", with a test over "all zones, both hemispheres, the poles' limits, band edges, Norway/Svalbard
 * exceptions, 1/10/100 m precisions"). Every point is made up by arithmetic; none is a place.
 *
 * Per point, four strings must be equal:
 * - [MgrsConverter]'s string against the one it wrote on NGA's library before the port, `"%05d"` under `Locale.US`;
 * - [MgrsReference.coordinate] at 5, 4 and 3 digits against NGA's `MGRS.coordinate(GridType)` at `METER`, `TEN_METER`
 *   and `HUNDRED_METER`, with the default locale pinned to `Locale.US` around NGA's call (NGA formats in the default
 *   locale; the port writes ASCII always, the owner's "Always 0–9, both phones").
 *
 * Each family asserts how many points it checked, so a grid that silently shrank could not pass on a smaller sample.
 */
class MgrsGridOracleTest {

    private class Tally {
        var points = 0
        var mismatches = 0
        val first = mutableListOf<String>()

        fun note(what: String) {
            mismatches++
            if (first.size < 10) first += what
        }
    }

    private fun check(lat: Double, lng: Double, tally: Tally, withConverter: Boolean = true) {
        tally.points++
        val nga = MGRS.from(Point.degrees(lng, lat))
        val port = MgrsGrid.from(lng, lat)
        val saved = Locale.getDefault()
        val ngaStrings = try {
            Locale.setDefault(Locale.US)
            listOf(GridType.METER, GridType.TEN_METER, GridType.HUNDRED_METER).map { nga.coordinate(it) }
        } finally {
            Locale.setDefault(saved)
        }
        val portStrings = listOf(5, 4, 3).map { port.coordinate(it) }
        if (portStrings != ngaStrings) tally.note("($lat, $lng): port $portStrings, NGA $ngaStrings")
        if (withConverter) {
            val before = "${nga.zone}${nga.band} ${nga.columnRowId} " +
                "${String.format(Locale.US, "%05d", nga.easting)} ${String.format(Locale.US, "%05d", nga.northing)}"
            val now = MgrsConverter.convert(LatLng(lat, lng))
            if (now != MgrsCoordinate.Grid(before)) tally.note("($lat, $lng): converter $now, NGA \"$before\"")
        }
    }

    private fun assertNone(tally: Tally, expectedPoints: Int) {
        assertEquals("points checked", expectedPoints, tally.points)
        assertEquals("mismatches, first ${tally.first}", 0, tally.mismatches)
    }

    /** `count` values from `from` in steps of `step`, by multiplication so no error accumulates. */
    private fun steps(from: Double, step: Double, count: Int): List<Double> = List(count) { from + it * step }

    @Test
    fun `every zone and both hemispheres, a quarter-degree lattice from 80 S to 84 N, all longitudes`() {
        val tally = Tally()
        for (lat in steps(-80.0, 0.25, 657)) for (lng in steps(-180.0, 0.25, 1441)) check(lat, lng, tally)
        assertNone(tally, 657 * 1441)
    }

    @Test
    fun `an offset lattice that lands on no round value`() {
        val tally = Tally()
        for (lat in steps(-79.9137, 0.4171, 393)) for (lng in steps(-179.8263, 0.3877, 928)) check(lat, lng, tally)
        assertNone(tally, 393 * 928)
    }

    @Test
    fun `either side of every zone edge and every band edge`() {
        val tally = Tally()
        val nudges = listOf(-1e-6, -1e-9, -1e-12, 0.0, 1e-12, 1e-9, 1e-6)
        val zoneEdges = steps(-180.0, 6.0, 61)
        val bandEdges = steps(-80.0, 8.0, 21) + 84.0
        for (edge in zoneEdges) for (nudge in nudges) for (lat in steps(-79.5, 0.5, 328)) {
            val lng = (edge + nudge).coerceIn(-180.0, 180.0)
            check(lat, lng, tally)
        }
        for (edge in bandEdges) for (nudge in nudges) for (lng in steps(-179.75, 0.5, 720)) {
            val lat = (edge + nudge).coerceIn(-80.0, 84.0)
            check(lat, lng, tally)
        }
        assertNone(tally, 61 * 7 * 328 + 22 * 7 * 720)
    }

    @Test
    fun `the Norway exception, band V in zones 31 and 32, at a fiftieth of a degree`() {
        val tally = Tally()
        for (lat in steps(55.0, 0.02, 551)) for (lng in steps(-1.0, 0.02, 751)) check(lat, lng, tally)
        assertNone(tally, 551 * 751)
    }

    @Test
    fun `the Svalbard exception, band X in zones 31 to 37, at a twentieth of a degree`() {
        val tally = Tally()
        for (lat in steps(71.0, 0.05, 261)) for (lng in steps(-1.0, 0.05, 881)) check(lat, lng, tally)
        assertNone(tally, 261 * 881)
    }

    @Test
    fun `the limits at 80 S and 84 N, and clamped past them as NGA clamps`() {
        val tally = Tally()
        val inside = listOf(-80.0, -80.0 + 1e-12, -79.9999999, 83.9999999, 84.0 - 1e-12, 84.0)
        val outside = listOf(-90.0, -85.0, -80.5, -80.0 - 1e-12, 84.0 + 1e-12, 84.5, 90.0)
        for (lat in inside) for (lng in steps(-180.0, 0.1, 3601)) check(lat, lng, tally)
        // Past the limits MgrsConverter answers Unsupported before converting, so only the port meets NGA there.
        for (lat in outside) for (lng in steps(-180.0, 0.1, 3601)) check(lat, lng, tally, withConverter = false)
        assertNone(tally, 13 * 3601)
    }

    @Test
    fun `two hundred thousand pseudo-random points, a fixed seed`() {
        val tally = Tally()
        var state = 0x2026_1206L
        fun next(): Double {
            state = state * 6364136223846793005L + 1442695040888963407L
            return (state ushr 11).toDouble() / (1L shl 53).toDouble()
        }
        repeat(200_000) { check(-80.0 + next() * 164.0, -180.0 + next() * 360.0, tally) }
        assertNone(tally, 200_000)
    }
}
