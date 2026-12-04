package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Step 1's F, the replayed walk (dispatch 2026-12-04-04; the owner, RECORD -2280: "Made-up seeded walk (Recommended)";
 * the review's S2 and S3 and the missing cases, RECORD -2283: "Fix S2, S3 + cases, keep S1, merge (Recommended)"): the
 * committed rows at [WayBackReplayWalk.RESULTS_PATH] are what Android computes for [WayBackReplayWalk]'s walks, no cell
 * can hold a position of them, each named case is there with the property it is there for, and the comparison the iOS
 * side uses refuses a change in any column. Report: `docs/audits/2026-12-04-shared-way-back.md`, sections 15 and 20.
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

    private fun dataRows(text: String) = text.lines().filter { it.isNotEmpty() && !it.startsWith("#") }

    private fun column(name: String) = WayBackReplayWalk.COLUMNS.indexOf(name)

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

    // ---- S2: what a cell may hold ----

    private val bands = setOf("NONE", "COUNTED", "FAR", "-")
    private val routeKinds = RouteWithheldReason.entries.map { it.name }.toSet() + "AHEAD"
    private val reasonNames = DegradeReason.entries.map { it.name }.toSet() + WithholdReason.entries.map { it.name }

    /** Every latitude and longitude of both walks and the origin. */
    private val coordinates: List<Double> by lazy {
        val origin = WayBackReplayWalk.origin()
        (WayBackReplayWalk.walk() + WayBackReplayWalk.nearTieWalk()).flatMap { listOf(it.lat, it.lng) } + listOf(origin.lat, origin.lng)
    }

    /**
     * The coordinates that are not whole degrees. The two that are (the made-up start, 45.0 and -122.0) are left to the
     * band rule: whole-number cells (counts, indices, milliseconds) add up to 45 or 122 all the time and say nothing.
     */
    private val fractionalCoordinates: List<Double> by lazy { coordinates.filter { it != kotlin.math.floor(it) } }

    private fun nearCoordinate(value: Double) = fractionalCoordinates.any { abs(it - value) <= 1e-9 }

    /**
     * Why [text]'s rows could hold a position, or an empty list. A cell must have its column's shape; no metres or speed
     * cell may sit in the made-up place's degree bands or between 0 and 0.01 (a degree offset across these walks); no
     * number may be within 1e-9 of any of the walks' coordinates that is not a whole degree; and no two numbers in a row
     * may add or subtract to within 1e-9 of one.
     */
    private fun positionFindings(text: String, columns: List<String> = WayBackReplayWalk.COLUMNS): List<String> {
        val findings = mutableListOf<String>()
        for ((r, row) in dataRows(text).withIndex()) {
            val cells = row.split("\t")
            if (cells.size != columns.size) {
                findings += "row $r: ${cells.size} cells, ${columns.size} columns"
                continue
            }
            val numbers = mutableListOf<Double>()
            for ((i, name) in columns.withIndex()) {
                val cell = cells[i]
                val shapeOk = when (name) {
                    "case" -> cell in WayBackReplayWalk.CASES
                    "points", "joinsOnRoute", "lookaheadIndex", "walkingMillis", "climbAllowanceMillis" ->
                        cell.toLongOrNull()?.let { it >= -1 } == true
                    "route" -> cell == "-" || cell.split(",").all { idx -> idx.toIntOrNull()?.let { it in 0 until cells[column("points")].toInt() } == true }
                    "hopBand", "routeHopBand" -> cell in bands
                    "routeKind" -> cell in routeKinds
                    "aimsAtRouteEnd" -> cell == "true" || cell == "false"
                    "degradeReasons" -> cell == "-" || cell.split("+").all { it in reasonNames }
                    in WayBackReplayWalk.METERS_COLUMNS -> cell.toDoubleOrNull()?.let { it == -1.0 || it in 0.0..10_000.0 } == true
                    "speedMetersPerSecond" -> cell.toDoubleOrNull()?.let { it == -1.0 || it in 0.0..10.0 } == true
                    else -> false // a column nobody has described here may not exist
                }
                if (!shapeOk) findings += "row $r, $name: <$cell> is not that column's shape"
                if (name != "route" && name != "case") cell.toDoubleOrNull()?.let { numbers += it }
                // The real-valued columns: metres and the speed. A whole-number column cannot hold a fraction of a degree.
                if (name in WayBackReplayWalk.METERS_COLUMNS || name == "speedMetersPerSecond") {
                    cell.toDoubleOrNull()?.let { n ->
                        val m = abs(n)
                        if (abs(m - 45.0) < 0.1 || abs(m - 122.0) < 0.1) findings += "row $r, $name: $n is in the place's degree bands"
                        if (m > 0.0 && m < 0.01) findings += "row $r, $name: $n is small enough to be a degree offset"
                    }
                }
            }
            for (n in numbers) if (nearCoordinate(n)) findings += "row $r: $n is a coordinate of the walks"
            for (i in numbers.indices) for (j in numbers.indices) {
                if (i < j && (nearCoordinate(numbers[i] + numbers[j]) || nearCoordinate(numbers[i] - numbers[j]) || nearCoordinate(numbers[j] - numbers[i]))) {
                    findings += "row $r: ${numbers[i]} and ${numbers[j]} reconstruct a coordinate"
                }
            }
        }
        return findings
    }

    @Test
    fun `no cell of the committed results can hold a position of the walks`() {
        val findings = positionFindings(committed())
        assertTrue("findings: ${findings.take(5)}", findings.isEmpty())
    }

    @Test
    fun `a planted position is caught whether whole or as an offset or as a pair or in a new column`() {
        val text = committed()
        val rows = dataRows(text)
        val walk = WayBackReplayWalk.walk()
        val point = walk[37]
        fun planted(row: Int, changes: Map<String, String>): String {
            val cells = rows[row].split("\t").toMutableList()
            changes.forEach { (name, value) -> cells[column(name)] = value }
            return (rows.take(row) + cells.joinToString("\t") + rows.drop(row + 1)).joinToString("\n")
        }
        // A walk latitude whole, in a metres cell.
        assertTrue(positionFindings(planted(5, mapOf("routeMeters" to point.lat.toString()))).isNotEmpty())
        // The point's offset from the start in degrees, in a metres cell.
        assertTrue(positionFindings(planted(5, mapOf("hopMeters" to (point.lat - WayBackReplayWalk.START_LAT).toString()))).isNotEmpty())
        // Two cells that add up to the point's latitude, neither of them near it alone.
        assertTrue(positionFindings(planted(5, mapOf("trackMeters" to "40.0", "routeMeters" to (point.lat - 40.0).toString()))).isNotEmpty())
        // A new column holding a longitude.
        val widened = rows.joinToString("\n") { it + "\t" + point.lng }
        assertTrue(positionFindings(widened, WayBackReplayWalk.COLUMNS + "lng").isNotEmpty())
        // And the unplanted text has no finding, so each finding above is the plant's.
        assertTrue(positionFindings(text).isEmpty())
    }

    // ---- The named cases ----

    @Test
    fun `the replay reaches every named case with the property it is there for`() {
        val rows = WayBackReplayWalk.rows().map { it.split("\t") }
        fun case(name: String) = rows.filter { it[column("case")] == name }
        assertEquals("every case, in order", WayBackReplayWalk.CASES, rows.map { it[column("case")] }.distinct())

        assertTrue("aims-at-end: the needle aims at the start", case("aims-at-end").isNotEmpty() && case("aims-at-end").all { it[column("aimsAtRouteEnd")] == "true" })

        val walk = case("walk")
        assertEquals("the walk's moments", 42, walk.size)
        assertTrue(
            "walk: a route home jumps more than 20 points at a self-join (the loop or the switchback)",
            walk.any { row -> row[column("route")].split(",").map { it.toInt() }.zipWithNext().any { (a, b) -> a - b > 20 } },
        )
        assertTrue("walk: a counted hop", walk.any { it[column("hopBand")] == "COUNTED" })
        assertTrue(
            "walk: a hop between 20 and 25 m still counted, the band's hysteresis",
            walk.any { it[column("hopBand")] == "COUNTED" && it[column("hopMeters")].toDouble() in 20.0..25.0 },
        )
        assertTrue("walk: a far hop, the route withheld", walk.any { it[column("hopBand")] == "FAR" && it[column("routeKind")] == "OFF_ROUTE" })
        assertTrue("walk: a climb allowance", walk.any { it[column("climbAllowanceMillis")].toLong() > 0L })

        val noBarometer = case("no-barometer")
        assertEquals(3, noBarometer.size)
        assertTrue(
            "no-barometer: no climb measured and a zero allowance",
            noBarometer.all { it[column("climbMeters")] == "-1.0" && it[column("descentMeters")] == "-1.0" && it[column("climbAllowanceMillis")] == "0" },
        )

        val none = case("no-usable-points").single()
        assertEquals("NO_USABLE_POINTS", none[column("routeKind")])
        assertEquals("NO_USABLE_POINTS", none[column("degradeReasons")])
        val one = case("one-usable-point").single()
        assertEquals("one kept point still routes", "AHEAD", one[column("routeKind")])
        assertEquals("but the walking time is withheld", "NO_USABLE_POINTS", one[column("degradeReasons")])

        val tie = case("near-tie")
        assertEquals(2, tie.size)
        // The two sides of the rectangle, measured along the walk: the lower way (back along the first pass's east and
        // north sides) and the upper way (back along the second pass's east and north sides).
        val t = WayBackReplayWalk.nearTieWalk()
        fun along(indices: IntProgression) = indices.zipWithNext { a, b -> GeoDistance.metersBetween(LatLng(t[a].lat, t[a].lng), LatLng(t[b].lat, t[b].lng)) }.sum()
        val lower = along(20 downTo 0)
        val upper = along(60 downTo 40)
        val margin = lower - upper
        assertTrue("near-tie: the upper way is shorter, by under 1 mm (it is $margin m)", margin > 0.0 && margin < WayBackReplayWalk.METERS_TOLERANCE)
        assertTrue("near-tie: the route home crosses joins", tie.all { it[column("joinsOnRoute")].toInt() > 0 })
    }

    // ---- S3: every column ----

    private fun someRow() = WayBackReplayWalk.rows().first { it.split("\t")[column("case")] == "walk" && it.split("\t")[column("climbAllowanceMillis")].toLong() > 0 }

    private fun changed(row: String, name: String, change: (String) -> String): String {
        val cells = row.split("\t").toMutableList()
        cells[column(name)] = change(cells[column(name)])
        return cells.joinToString("\t")
    }

    @Test
    fun `the comparison refuses a change in any one of the columns`() {
        val row = someRow()
        val wrong: Map<String, (String) -> String> = mapOf(
            "case" to { _ -> "near-tie" },
            "points" to { v -> (v.toInt() + 1).toString() },
            "route" to { v -> v.substringAfter(",") },
            "joinsOnRoute" to { v -> (v.toInt() + 1).toString() },
            "trackMeters" to { v -> (v.toDouble() + 0.0011).toString() },
            "hopMeters" to { v -> (v.toDouble() + 0.0011).toString() },
            "hopBand" to { v -> if (v == "NONE") "COUNTED" else "NONE" },
            "originLegMeters" to { v -> (v.toDouble() + 0.0011).toString() },
            "climbMeters" to { v -> (v.toDouble() + 0.0011).toString() },
            "descentMeters" to { v -> (v.toDouble() + 0.0011).toString() },
            "routeKind" to { _ -> "OFF_ROUTE" },
            "routeMeters" to { v -> (v.toDouble() + 0.0011).toString() },
            "lookaheadIndex" to { v -> (v.toInt() + 1).toString() },
            "lookaheadAlongMeters" to { v -> (v.toDouble() + 0.0011).toString() },
            "aimsAtRouteEnd" to { v -> (v != "true").toString() },
            "routeHopBand" to { v -> if (v == "NONE") "COUNTED" else "NONE" },
            "walkingMillis" to { v -> (v.toLong() + 1000).toString() },
            "climbAllowanceMillis" to { v -> (v.toLong() + 1000).toString() },
            "speedMetersPerSecond" to { v -> (v.toDouble() * 1.01).toString() },
            "degradeReasons" to { v -> if (v == "-") "STALE_FIX" else "-" },
        )
        assertEquals("a wrong value for every column", WayBackReplayWalk.COLUMNS.toSet(), wrong.keys)
        assertNull("a row against itself", WayBackReplayWalk.sameWithin(row, row))
        for ((name, change) in wrong) {
            val other = changed(row, name, change)
            val verdict = WayBackReplayWalk.sameWithin(row, other)
            assertNotNull("$name changed alone must be refused", verdict)
            assertTrue("$name: the refusal names it, not another column: $verdict", verdict!!.startsWith("$name:"))
        }
    }

    @Test
    fun `the comparison's tolerances hold at their bounds`() {
        val row = someRow()
        for (name in WayBackReplayWalk.METERS_COLUMNS) {
            assertNull("$name 0.9 mm off", WayBackReplayWalk.sameWithin(row, changed(row, name) { (it.toDouble() + 0.0009).toString() }))
            assertNotNull("$name 1.1 mm off", WayBackReplayWalk.sameWithin(row, changed(row, name) { (it.toDouble() + 0.0011).toString() }))
        }
        assertNull(WayBackReplayWalk.sameWithin(row, changed(row, "speedMetersPerSecond") { (it.toDouble() * (1 + 0.9e-6)).toString() }))
        assertNotNull(WayBackReplayWalk.sameWithin(row, changed(row, "speedMetersPerSecond") { (it.toDouble() * (1 + 1.1e-6)).toString() }))
        val speed = row.split("\t")[column("speedMetersPerSecond")].toDouble()
        val walking = WayBackReplayWalk.walkingMillisTolerance(speed)
        assertTrue("the walking-time bound is a few milliseconds: $walking", walking in 2L..4L)
        assertNull(WayBackReplayWalk.sameWithin(row, changed(row, "walkingMillis") { (it.toLong() + walking).toString() }))
        assertNotNull(WayBackReplayWalk.sameWithin(row, changed(row, "walkingMillis") { (it.toLong() + walking + 1).toString() }))
        val climb = WayBackReplayWalk.CLIMB_ALLOWANCE_MILLIS_TOLERANCE
        assertEquals("1 + ceil(2 mm at 2.2 s a metre)", 6L, climb)
        assertNull(WayBackReplayWalk.sameWithin(row, changed(row, "climbAllowanceMillis") { (it.toLong() - climb).toString() }))
        assertNotNull(WayBackReplayWalk.sameWithin(row, changed(row, "climbAllowanceMillis") { (it.toLong() - climb - 1).toString() }))
    }
}
