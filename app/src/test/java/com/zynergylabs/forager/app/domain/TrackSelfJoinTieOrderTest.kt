package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.TrackPoint
import java.util.PriorityQueue
import kotlin.math.floor
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The tie order of the way-home search's priority queue (the leaves review's S1; the owner: "Add the tie test, then merge
 * (Recommended)", RECORD -2253). [joinedTrackRoute] runs in `:shared` on `QueueEntryHeap`, a line-for-line port of JDK 21's
 * `java.util.PriorityQueue` heap, because common code has no `PriorityQueue` (docs/audits/2026-12-03-shared-leaves.md,
 * section 3.4). Equal distances are ties, and which tied node settles first decides the predecessor chain, so
 * [JoinedTrackRoute.route] and [JoinedTrackRoute.joinsOnRoute] depend on the heap's exact order, not only on its being a heap.
 * The other tests pin metres and counts on tracks with few ties, and stayed green when the port's tie rule was flipped.
 *
 * So this compares the moved search with the search as it was before the move, copied below verbatim from `TrackSelfJoin.kt`
 * at `3d763ef31` (renamed only) and still running on `java.util.PriorityQueue`, over random walks on a lattice of equal
 * steps, where equal leg lengths make ties common. A change to the port's sift-up or sift-down rule turns this red; a
 * change to the search itself must be made in the copy too, or this goes red for that reason, which is the point.
 */
class TrackSelfJoinTieOrderTest {
    @Test
    fun `the moved search returns the same route as the JDK priority queue on lattice walks full of ties`() {
        var withJoins = 0
        repeat(WALKS) { seed ->
            val random = Random(seed)
            var x = 0
            var y = 0
            val points = (0 until random.nextInt(2, 120)).map { t ->
                when (random.nextInt(5)) {
                    0 -> x++
                    1 -> x--
                    2 -> y++
                    3 -> y--
                    else -> Unit
                }
                TrackPoint(lat = y * STEP_DEGREES, lng = x * STEP_DEGREES, altitude = null, accuracyMeters = null, timestampEpochMillis = t * 1_000L)
            }
            val expected = jdkJoinedTrackRoute(points)
            val actual = joinedTrackRoute(points)
            assertEquals("metres, walk $seed", expected.meters, actual.meters, 0.0)
            assertEquals("joins, walk $seed", expected.joinEdgeCount, actual.joinEdgeCount)
            assertEquals("joins on the route, walk $seed", expected.joinsOnRoute, actual.joinsOnRoute)
            assertEquals("route, walk $seed", expected.route, actual.route)
            if (expected.joinEdgeCount > 0) withJoins++
        }
        // The sample has to contain what could fail it: walks with joins, where routes can tie.
        assertTrue("only $withJoins of $WALKS walks had a join", withJoins > WALKS * 9 / 10)
    }

    private companion object {
        const val WALKS = 3_000

        /** About 5.6 m: half ε, so steps along a walk join and equal legs tie. */
        const val STEP_DEGREES = 0.00005
    }
}

private data class JdkRoute(val meters: Double, val joinEdgeCount: Int, val joinsOnRoute: Int, val route: List<Int>)

// Below: TrackSelfJoin.kt at 3d763ef31, verbatim but for the names (prefixed Jdk/jdk) and the removed KDoc.

private fun jdkJoinedTrackRoute(points: List<TrackPoint>, epsilonMeters: Double = SELF_JOIN_EPSILON_METERS): JdkRoute {
    require(points.isNotEmpty()) { "joinedTrackHome needs at least one point" }
    require(epsilonMeters >= 0.0) { "epsilonMeters must not be negative, was $epsilonMeters" }
    val n = points.size
    if (n == 1) return JdkRoute(meters = 0.0, joinEdgeCount = 0, joinsOnRoute = 0, route = listOf(0))

    val latLngs = Array(n) { LatLng(points[it].lat, points[it].lng) }
    val legMeters = DoubleArray(n - 1) { GeoDistance.metersBetween(latLngs[it], latLngs[it + 1]) }

    // Join scan over a grid of ε cells in a local equirectangular projection about the first
    // point. Points are inserted in track order, so each point is compared only against earlier
    // ones and every pair is seen once. A consecutive pair is already a leg and is skipped.
    val (metersPerDegreeLat, metersPerDegreeLng) = GeoDistance.metersPerDegree(latLngs[0].lat)
    val cellMeters = (epsilonMeters * JDK_GRID_CELL_SLACK).coerceAtLeast(JDK_MIN_CELL_METERS)
    val grid = HashMap<Long, MutableList<Int>>()
    val joins = arrayOfNulls<MutableList<JdkJoin>>(n)
    var joinEdgeCount = 0
    for (i in 0 until n) {
        val x = jdkNormalizeLongitudeDelta(latLngs[i].lng - latLngs[0].lng) * metersPerDegreeLng
        val y = (latLngs[i].lat - latLngs[0].lat) * metersPerDegreeLat
        val cx = floor(x / cellMeters).toInt()
        val cy = floor(y / cellMeters).toInt()
        for (dx in -1..1) {
            for (dy in -1..1) {
                val neighbours = grid[jdkCellKey(cx + dx, cy + dy)] ?: continue
                for (j in neighbours) {
                    if (j >= i - 1) continue
                    val meters = GeoDistance.metersBetween(latLngs[i], latLngs[j])
                    if (meters <= epsilonMeters) {
                        (joins[i] ?: ArrayList<JdkJoin>(2).also { joins[i] = it }).add(JdkJoin(j, meters))
                        (joins[j] ?: ArrayList<JdkJoin>(2).also { joins[j] = it }).add(JdkJoin(i, meters))
                        joinEdgeCount++
                    }
                }
            }
        }
        grid.getOrPut(jdkCellKey(cx, cy)) { ArrayList(2) }.add(i)
    }

    // Dijkstra from the most recent point to the first.
    val source = n - 1
    val distance = DoubleArray(n) { Double.POSITIVE_INFINITY }
    val previous = IntArray(n) { -1 }
    val previousViaJoin = BooleanArray(n)
    distance[source] = 0.0
    val queue = PriorityQueue<JdkEntry>()
    queue.add(JdkEntry(0.0, source))
    while (queue.isNotEmpty()) {
        val entry = queue.poll()!!
        val u = entry.node
        if (u == 0) break
        if (entry.distance > distance[u]) continue
        fun relax(v: Int, edgeMeters: Double, viaJoin: Boolean) {
            val candidate = entry.distance + edgeMeters
            if (candidate < distance[v]) {
                distance[v] = candidate
                previous[v] = u
                previousViaJoin[v] = viaJoin
                queue.add(JdkEntry(candidate, v))
            }
        }
        if (u > 0) relax(u - 1, legMeters[u - 1], viaJoin = false)
        if (u < n - 1) relax(u + 1, legMeters[u], viaJoin = false)
        joins[u]?.forEach { relax(it.to, it.meters, viaJoin = true) }
    }

    var joinsOnRoute = 0
    val firstToSource = ArrayList<Int>()
    var v = 0
    while (v != source) {
        firstToSource += v
        if (previousViaJoin[v]) joinsOnRoute++
        v = previous[v]
    }
    firstToSource += source
    return JdkRoute(meters = distance[0], joinEdgeCount = joinEdgeCount, joinsOnRoute = joinsOnRoute, route = firstToSource.asReversed())
}

private class JdkJoin(val to: Int, val meters: Double)

private class JdkEntry(val distance: Double, val node: Int) : Comparable<JdkEntry> {
    override fun compareTo(other: JdkEntry): Int = distance.compareTo(other.distance)
}

private const val JDK_GRID_CELL_SLACK = 1.01

private const val JDK_MIN_CELL_METERS = 1e-6

private fun jdkCellKey(cx: Int, cy: Int): Long = (cx.toLong() shl 32) xor (cy.toLong() and 0xFFFF_FFFFL)

private fun jdkNormalizeLongitudeDelta(deltaDegrees: Double): Double {
    var normalized = deltaDegrees % 360.0
    if (normalized > 180.0) normalized -= 360.0
    if (normalized < -180.0) normalized += 360.0
    return normalized
}
