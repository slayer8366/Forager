package com.zynergylabs.forager.app.domain

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Step 1's F, the replayed walk (dispatch 2026-12-04-04; the owner, RECORD -2280: "Made-up seeded walk (Recommended)"):
 * the committed rows at [WayBackReplayWalk.RESULTS_PATH] are what Android computes for [WayBackReplayWalk]'s walk, they
 * hold no position, the walk reaches the cases that could fail it, and the comparison the iOS side uses can fail.
 * Report: `docs/audits/2026-12-04-shared-way-back.md`, section 15.
 *
 * Each run also writes what it computed to `app/build/way-back-replay/way-back-replay.tsv`, so a deliberate change to the
 * way back's rules is committed by copying that file over the fixture, and read in the diff.
 */
class WayBackReplayTest {

    private val resource = "/fixtures/way-back-replay/way-back-replay.tsv"

    private fun committed(): String {
        val stream = javaClass.getResourceAsStream(resource)
        assertNotNull("the committed results at $resource", stream)
        return stream!!.bufferedReader().use { it.readText() }
    }

    @Test
    fun `the committed replay results are exactly what the walk computes`() {
        val computed = WayBackReplayWalk.fileText()
        File("build/way-back-replay").mkdirs()
        File("build/way-back-replay/way-back-replay.tsv").writeText(computed)
        val expected = committed().lines()
        val actual = computed.lines()
        val firstDiffering = expected.indices.firstOrNull { it >= actual.size || expected[it] != actual[it] }
        assertNull(
            "the first line where the committed results differ from what the walk computes (line ${firstDiffering?.plus(1)}): " +
                "committed <${firstDiffering?.let { expected[it] }}>, computed <${firstDiffering?.let { actual.getOrNull(it) }}>",
            firstDiffering,
        )
        assertEquals("line count", expected.size, actual.size)
    }

    @Test
    fun `the committed results hold no position of the walk`() {
        val tokens = committed().lines().filterNot { it.startsWith("#") }.flatMap { it.split('\t', ',') }.toSet()
        val points = WayBackReplayWalk.walk() + WayBackReplayWalk.origin().copyAsPoint()
        // Every coordinate the walk has, as Kotlin writes it: none of them may be a value in the file.
        val found = points.flatMap { listOf(it.lat.toString(), it.lng.toString()) }.filter { it in tokens }
        assertTrue("coordinates found in the committed results: ${found.take(5)}", found.isEmpty())
        assertTrue("the columns name no latitude or longitude", WayBackReplayWalk.COLUMNS.none { it.contains("lat", ignoreCase = true) || it.contains("lng", ignoreCase = true) })
    }

    @Test
    fun `the walk reaches a long self-join and a counted hop and a far hop and a measured climb`() {
        val rows = WayBackReplayWalk.rows().map { it.split("\t") }
        fun column(name: String) = WayBackReplayWalk.COLUMNS.indexOf(name)
        // A join between neighbours along a straight leg is ordinary; one that skips more than 20 points is the loop
        // closing or the switchback, where the route home is shorter than the way out.
        assertTrue(
            "some moment's route home jumps more than 20 points at a self-join",
            rows.any { row -> row[column("route")].split(",").map { it.toInt() }.zipWithNext().any { (a, b) -> a - b > 20 } },
        )
        assertTrue("some moment's hop is counted", rows.any { it[column("hopBand")] == "COUNTED" })
        assertTrue(
            "some moment's hop is between 20 and 25 m and still counted: the band's hysteresis",
            rows.any { it[column("hopBand")] == "COUNTED" && it[column("hopMeters")].toDouble() in 20.0..25.0 },
        )
        assertTrue("some moment's hop is far, and the route withheld", rows.any { it[column("hopBand")] == "FAR" && it[column("routeKind")] == "OFF_ROUTE" })
        assertTrue("some moment's climb is measured, not zero", rows.any { it[column("climbMeters")].toDouble() > 1.0 })
        assertTrue("some moment carries a climb allowance", rows.any { it[column("climbAllowanceMillis")].toLong() > 0L })
        assertEquals("the walk's points", 258, WayBackReplayWalk.walk().size)
    }

    @Test
    fun `the comparison accepts 0_9 mm and refuses 1_1 mm and any other route`() {
        val row = WayBackReplayWalk.rows().first { it.split("\t")[WayBackReplayWalk.COLUMNS.indexOf("joinsOnRoute")].toInt() > 0 }
        fun shifted(column: String, change: (String) -> String): String {
            val cells = row.split("\t").toMutableList()
            val i = WayBackReplayWalk.COLUMNS.indexOf(column)
            cells[i] = change(cells[i])
            return cells.joinToString("\t")
        }
        assertNull(WayBackReplayWalk.sameWithin(row, row))
        assertNull(WayBackReplayWalk.sameWithin(row, shifted("trackMeters") { (it.toDouble() + 0.0009).toString() }))
        assertNotNull(WayBackReplayWalk.sameWithin(row, shifted("trackMeters") { (it.toDouble() + 0.0011).toString() }))
        assertNotNull(WayBackReplayWalk.sameWithin(row, shifted("route") { it.substringAfter(",") }))
        assertNotNull(WayBackReplayWalk.sameWithin(row, shifted("lookaheadIndex") { (it.toInt() + 1).toString() }))
        assertNotNull(WayBackReplayWalk.sameWithin(row, shifted("hopBand") { if (it == "NONE") "COUNTED" else "NONE" }))
    }

    private fun com.zynergylabs.forager.app.domain.model.Waypoint.copyAsPoint() =
        com.zynergylabs.forager.app.domain.model.TrackPoint(lat = lat, lng = lng, altitude = null, accuracyMeters = null, timestampEpochMillis = 0L)
}
