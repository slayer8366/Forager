package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.MgrsCoordinate
import mil.nga.grid.features.Point
import mil.nga.mgrs.MGRS
import mil.nga.mgrs.grid.GridType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Golden vectors for Forager-iOS (the owner, RECORD -2311: "Keep NGA's code, test on iPhone (Recommended)"): a few thousand
 * synthetic points with Android's exact MGRS strings, committed at `app/src/test/resources/fixtures/mgrs-golden/
 * mgrs-golden-vectors.tsv`, for the iPhone's build of `:shared` to check on the simulator. Every point is made by
 * arithmetic below; none is a place.
 *
 * Each row: the family; the latitude and longitude as IEEE-754 bit patterns in hex (exact, whatever a platform's decimal
 * printing does) and in decimal; [MgrsConverter]'s string (or `UNSUPPORTED` past 80 S and 84 N, where it refuses); and
 * [MgrsReference.coordinate] at 5, 4 and 3 digits (1, 10 and 100 m). Past the limits only the last three apply: the port
 * clamps there, as NGA does.
 *
 * The first test makes the file's text from the code and requires it to equal the committed file, byte for byte (each
 * run writes what it computed to `app/build/mgrs-golden/`). The second checks every committed row against NGA's own
 * library, so the file cannot drift from the oracle either.
 */
class MgrsGoldenVectorsTest {

    private data class GoldenPoint(val family: String, val lat: Double, val lng: Double)

    private fun steps(from: Double, step: Double, count: Int): List<Double> = List(count) { from + it * step }

    private fun points(): List<GoldenPoint> {
        val all = mutableListOf<GoldenPoint>()
        fun add(family: String, lat: Double, lng: Double) {
            all += GoldenPoint(family, lat, lng)
        }
        // Every zone and both hemispheres: a 4-degree by 15-degree lattice.
        for (lat in steps(-80.0, 4.0, 42)) for (lng in steps(-180.0, 15.0, 25)) add("lattice", lat, lng)
        // A lattice that lands on no round value.
        for (lat in steps(-79.9137, 6.6736, 25)) for (lng in steps(-179.8263, 15.508, 24)) add("offset", lat, lng)
        // Either side of every zone edge and every band edge.
        val nudges = listOf(-1e-9, -1e-12, 0.0, 1e-12, 1e-9)
        for (edge in steps(-180.0, 6.0, 61)) for (nudge in nudges) for (lat in listOf(-79.5, -40.25, 0.5, 40.25)) {
            add("zone-edge", lat, (edge + nudge).coerceIn(-180.0, 180.0))
        }
        for (edge in steps(-80.0, 8.0, 21) + 84.0) for (nudge in nudges) for (lng in steps(-172.5, 45.0, 8)) {
            add("band-edge", (edge + nudge).coerceIn(-80.0, 84.0), lng)
        }
        // The Norway exception (band V, zones 31 and 32), and its 3-degree and 9-degree boundaries exactly and either side.
        for (lat in steps(55.0, 0.5, 23)) for (lng in steps(-1.0, 0.5, 31)) add("norway", lat, lng)
        for (lat in steps(56.0, 1.0, 9)) for (lng in listOf(3.0, 9.0)) for (nudge in listOf(-1e-9, 0.0, 1e-9)) add("norway-edge", lat, lng + nudge)
        // The Svalbard exception (band X, zones 31 to 37), and its 9, 21 and 33-degree boundaries.
        for (lat in steps(71.0, 1.0, 14)) for (lng in steps(-1.0, 1.5, 31)) add("svalbard", lat, lng)
        for (lat in steps(72.0, 1.0, 13)) for (lng in listOf(9.0, 21.0, 33.0)) for (nudge in listOf(-1e-9, 0.0, 1e-9)) add("svalbard-edge", lat, lng + nudge)
        // The limits, and past them.
        for (lat in listOf(-80.0, -80.0 + 1e-12, -79.9999999, 83.9999999, 84.0 - 1e-12, 84.0)) for (lng in steps(-180.0, 30.0, 13)) add("limit", lat, lng)
        for (lat in listOf(-90.0, -85.0, -80.5, -80.0 - 1e-12, 84.0 + 1e-12, 84.5, 90.0)) for (lng in steps(-180.0, 30.0, 13)) add("past-limit", lat, lng)
        // Pseudo-random points, a fixed seed (the same generator as MgrsGridOracleTest's).
        var state = 0x2026_1206L
        fun next(): Double {
            state = state * 6364136223846793005L + 1442695040888963407L
            return (state ushr 11).toDouble() / (1L shl 53).toDouble()
        }
        repeat(500) { add("random", -80.0 + next() * 164.0, -180.0 + next() * 360.0) }
        return all
    }

    private fun converterText(p: GoldenPoint): String = when (val c = MgrsConverter.convert(LatLng(p.lat, p.lng))) {
        is MgrsCoordinate.Grid -> c.value
        is MgrsCoordinate.Unsupported -> "UNSUPPORTED"
    }

    private fun bits(d: Double): String = java.lang.Long.toHexString(d.toRawBits()).padStart(16, '0')

    private fun computed(): String = buildString {
        append("# MGRS golden vectors from Forager Android (dispatch 2026-12-06-01; RECORD -2311). Made by MgrsGoldenVectorsTest;\n")
        append("# every point is synthetic, made by arithmetic. Columns: family, latitude bits, longitude bits (IEEE-754 hex),\n")
        append("# latitude, longitude (decimal), MgrsConverter.convert (UNSUPPORTED past 80 S and 84 N), and\n")
        append("# MgrsGrid.from(lng, lat).coordinate(5), (4) and (3): 1, 10 and 100 m.\n")
        append("family\tlat_bits\tlng_bits\tlat\tlng\tconverter\tm1\tm10\tm100\n")
        for (p in points()) {
            val ref = MgrsGrid.from(p.lng, p.lat)
            append(listOf(p.family, bits(p.lat), bits(p.lng), p.lat.toString(), p.lng.toString(), converterText(p), ref.coordinate(5), ref.coordinate(4), ref.coordinate(3)).joinToString("\t"))
            append('\n')
        }
    }

    private fun committed(): String {
        val stream = javaClass.getResourceAsStream("/fixtures/mgrs-golden/mgrs-golden-vectors.tsv")
            ?: throw AssertionError("the golden-vector file is not committed at app/src/test/resources/fixtures/mgrs-golden/")
        return stream.bufferedReader().readText()
    }

    @Test
    fun `the committed golden vectors are exactly what Android computes`() {
        val computed = computed()
        val out = File("build/mgrs-golden/mgrs-golden-vectors.tsv").apply { parentFile?.mkdirs() }
        out.writeText(computed)
        val committed = committed()
        if (computed != committed) {
            val a = committed.lines()
            val b = computed.lines()
            val first = (0 until maxOf(a.size, b.size)).first { a.getOrNull(it) != b.getOrNull(it) }
            throw AssertionError("line ${first + 1} differs: committed '${a.getOrNull(first)}', computed '${b.getOrNull(first)}' (computed file: ${out.absolutePath})")
        }
    }

    @Test
    fun `every committed row matches NGA's library, and every family is there`() {
        val rows = committed().lines().filter { it.isNotEmpty() && !it.startsWith("#") }.drop(1).map { it.split('\t') }
        val counts = rows.groupingBy { it[0] }.eachCount()
        assertEquals(
            mapOf(
                "lattice" to 1050, "offset" to 600, "zone-edge" to 1220, "band-edge" to 880, "norway" to 713, "norway-edge" to 54,
                "svalbard" to 434, "svalbard-edge" to 117, "limit" to 78, "past-limit" to 91, "random" to 500,
            ),
            counts,
        )
        var mismatches = 0
        val first = mutableListOf<String>()
        for (row in rows) {
            val lat = Double.fromBits(java.lang.Long.parseUnsignedLong(row[1], 16))
            val lng = Double.fromBits(java.lang.Long.parseUnsignedLong(row[2], 16))
            val nga = MGRS.from(Point.degrees(lng, lat))
            val saved = Locale.getDefault()
            val ngaStrings = try {
                Locale.setDefault(Locale.US)
                listOf(GridType.METER, GridType.TEN_METER, GridType.HUNDRED_METER).map { nga.coordinate(it) }
            } finally {
                Locale.setDefault(saved)
            }
            val inRange = lat in -80.0..84.0
            val ngaConverter = if (inRange) {
                "${nga.zone}${nga.band} ${nga.columnRowId} ${String.format(Locale.US, "%05d", nga.easting)} ${String.format(Locale.US, "%05d", nga.northing)}"
            } else {
                "UNSUPPORTED"
            }
            if (row.subList(5, 9) != listOf(ngaConverter) + ngaStrings) {
                mismatches++
                if (first.size < 10) first += "${row.take(3)}: committed ${row.subList(5, 9)}, NGA ${listOf(ngaConverter) + ngaStrings}"
            }
        }
        assertTrue("rows read: ${rows.size}", rows.size == 5737)
        assertEquals("rows that differ from NGA, first $first", 0, mismatches)
    }
}
