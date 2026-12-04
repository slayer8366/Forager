package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import kotlin.math.abs
import kotlin.math.ceil

/**
 * The replayed walk for step 1's F (dispatch 2026-12-04-04; the owner, RECORD -2280: "Made-up seeded walk (Recommended)").
 * A made-up walk generated from [SEED], replayed through the way back's functions in `:shared` at a list of moments, and
 * the results written as rows with no position in them. Android's rows are committed at [RESULTS_PATH]
 * (`WayBackReplayTest` checks they are exactly what this computes); the iOS repository copies this file unchanged at a
 * pin, generates the same walk, checks [walkDigest] against the file's, and compares its own rows with [sameWithin].
 * Report: `docs/audits/2026-12-04-shared-way-back.md`, section 15.
 *
 * **Common Kotlin only** (no `java.*`, no JVM API), so it compiles for Kotlin/Native as written. The walk is built from
 * integers: a SplitMix64 generator, steps in whole micro-degrees, heights in whole decimetres, so its points are the
 * same bits on every platform (integer arithmetic, and one exact multiplication by [MICRODEGREE] per coordinate).
 * Differences can only come from the functions under test (`GeoDistance`'s trigonometry, the barometer's `pow`), which
 * is what the replay is for.
 *
 * The walk: 258 points, one every five seconds or so, about 4.4 m apart, from a made-up place ([START_LAT],
 * [START_LNG], the round figures the unit tests already use). North and climbing, east, south and down, then west across
 * its own way out (a loop that closes, so the track joins itself), north, a step east of under 10 m and back south
 * beside itself (a switchback within the join distance), then west and back east along the same line (an out-and-back).
 */
object WayBackReplayWalk {
    const val SEED: Long = 20261204L
    const val START_LAT = 45.0
    const val START_LNG = -122.0
    const val START_MILLIS = 1_764_806_400_000L
    const val STEP_MILLIS = 5_000L
    const val MICRODEGREE = 1e-6

    /** Where Android's rows are committed, relative to the repository root, for Forager-iOS to fetch at a pin. */
    const val RESULTS_PATH = "app/src/test/resources/fixtures/way-back-replay/way-back-replay.tsv"

    /** One leg: micro-degrees of latitude and longitude per step, the step count, decimetres of height per step. */
    private class Leg(val dLat: Int, val dLng: Int, val steps: Int, val dHeightDm: Int)

    private val legs = listOf(
        Leg(40, 0, 60, 5), // north, climbing 30 m
        Leg(0, 56, 30, 0), // east
        Leg(-40, 0, 30, -3), // south, down 9 m
        Leg(0, -56, 45, 0), // west, across the way out (the loop)
        Leg(40, 0, 20, 2), // north
        Leg(0, 56, 2, 0), // east, under 10 m (the switchback's turn)
        Leg(-40, 0, 20, -2), // south, beside the leg before last
        Leg(0, -56, 25, 0), // west
        Leg(0, 56, 25, 0), // and back east along it
    )

    /** SplitMix64: the same sequence of 64-bit integers on every platform. */
    private class SplitMix64(seed: Long) {
        private var state = seed.toULong()
        fun next(): ULong {
            state += 0x9E3779B97F4A7C15uL
            var z = state
            z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9uL
            z = (z xor (z shr 27)) * 0x94D049BB133111EBuL
            return z xor (z shr 31)
        }

        /** A whole number in -[reach]..[reach]. */
        fun jitter(reach: Int): Int = (next() % (2 * reach + 1).toULong()).toInt() - reach
    }

    /** The walk's points, in the order recorded. Pressure on every point, so its heights are barometric. */
    fun walk(): List<TrackPoint> {
        val random = SplitMix64(SEED)
        var lat = 0
        var lng = 0
        var heightDm = 0
        val points = mutableListOf(point(0, lat, lng, heightDm, 0))
        for (leg in legs) {
            repeat(leg.steps) {
                lat += leg.dLat + random.jitter(3)
                lng += leg.dLng + random.jitter(3)
                heightDm += leg.dHeightDm
                val gpsJitterDm = random.jitter(20)
                val timeJitter = random.jitter(400)
                points += point(points.size, lat, lng, heightDm, timeJitter).copy(altitude = (heightDm + gpsJitterDm) / 10.0)
            }
        }
        return points
    }

    private fun point(index: Int, latMicro: Int, lngMicro: Int, heightDm: Int, timeJitter: Int) = TrackPoint(
        lat = START_LAT + latMicro * MICRODEGREE,
        lng = START_LNG + lngMicro * MICRODEGREE,
        altitude = heightDm / 10.0,
        accuracyMeters = 5f,
        timestampEpochMillis = START_MILLIS + index * STEP_MILLIS + timeJitter,
        // 0.12 hPa a metre, 12 thousandths of a hectopascal a decimetre, from the standard sea-level pressure.
        pressureHpa = ((1_013_250 - 12 * heightDm) / 1000.0).toFloat(),
    )

    /** The origin waypoint, a few metres from the first point (south and east), so the leg to it is counted. */
    fun origin(): Waypoint = Waypoint(
        id = "replay-origin",
        lat = START_LAT - 30 * MICRODEGREE,
        lng = START_LNG + 20 * MICRODEGREE,
        altitude = null,
        name = "Start",
        note = "",
        createdAtEpochMillis = START_MILLIS,
        trackId = "replay",
    )

    /**
     * FNV-1a over every point's raw bits (latitude, longitude, altitude, time, pressure): the same walk gives the same
     * number on every platform, so the iOS side can check it generated this walk before comparing results.
     */
    fun walkDigest(points: List<TrackPoint>): String {
        var hash = 0xcbf29ce484222325uL
        fun mix(value: Long) {
            for (shift in 0 until 64 step 8) {
                hash = (hash xor ((value ushr shift) and 0xff).toULong()) * 0x100000001b3uL
            }
        }
        for (p in points) {
            mix(p.lat.toRawBits())
            mix(p.lng.toRawBits())
            mix(p.altitude?.toRawBits() ?: -1L)
            mix(p.timestampEpochMillis)
            mix(p.pressureHpa?.toRawBits()?.toLong() ?: -1L)
        }
        return hash.toString(16).padStart(16, '0')
    }

    /**
     * The near-tie walk (the review's N2; RECORD -2283), no jitter: east 10 steps, north 10, west 10, south 10 back onto
     * the start (point 40 is point 0's place), then north 10 and east 10 again on top of the first pass, ending on the far
     * corner (point 60 is point 20's place). From there two ways home along the track differ only in which east-west side
     * they take, and the upper side is shorter by about 0.2 mm in 44 m (the cosine of latitude); the second pass, lying
     * exactly on the first, gives the search equal-length alternatives too. Pressure on every point, all at one height.
     */
    fun nearTieWalk(): List<TrackPoint> {
        val sides = listOf(Leg(0, 56, 10, 0), Leg(40, 0, 10, 0), Leg(0, -56, 10, 0), Leg(-40, 0, 10, 0), Leg(40, 0, 10, 0), Leg(0, 56, 10, 0))
        var lat = 0
        var lng = 0
        val points = mutableListOf(point(0, lat, lng, 0, 0))
        for (side in sides) {
            repeat(side.steps) {
                lat += side.dLat
                lng += side.dLng
                points += point(points.size, lat, lng, 0, 0)
            }
        }
        return points
    }

    /** One moment to replay: the case it stands for, the track's points, how many are kept, where the walker is. */
    private class Moment(val case: String, val points: List<TrackPoint>, val size: Int, val here: LatLng, val excluded: Int = 0)

    /**
     * The moments replayed, in this order:
     * - `aims-at-end`, after 2 and 4 points of [walk], one point ahead: the route home is shorter than the hop plus
     *   25 m, so the needle aims at the start itself;
     * - `walk`, after every sixth point from the tenth, the walker a little ahead of the stored track (one point ahead;
     *   six points ahead every fifth moment, so the hop is counted, and five the moment after, a hop between 20 and 25 m
     *   that stays counted only by the band's hysteresis; fifteen points ahead every eleventh, so it is far), as the stored
     *   track lags a walker;
     * - `no-barometer`, [walk] with every pressure removed, after 64, 154 and 258 points: no climb allowance;
     * - `no-usable-points`, a track with no point; `one-usable-point`, one kept point and three excluded;
     * - `near-tie`, [nearTieWalk] whole, the walker on its last point and then 3 m north of it.
     * The hop bands are carried from moment to moment within each case, as the callers carry them.
     */
    fun rows(points: List<TrackPoint> = walk(), origin: Waypoint = origin()): List<String> {
        fun at(list: List<TrackPoint>, i: Int) = list[minOf(i, list.lastIndex)].let { LatLng(it.lat, it.lng) }
        val main = mutableListOf(Moment("aims-at-end", points, 2, at(points, 2)), Moment("aims-at-end", points, 4, at(points, 4)))
        var moment = 0
        var size = 10
        while (size <= points.size) {
            val lead = when {
                moment % 11 == 10 -> 15
                moment % 5 == 4 -> 6
                moment % 5 == 0 && moment > 0 -> 5
                else -> 1
            }
            main += Moment("walk", points, size, at(points, size - 1 + lead))
            moment++
            size += 6
        }
        val unpressured = points.map { it.copy(pressureHpa = null) }
        val noBarometer = listOf(64, 154, 258).map { Moment("no-barometer", unpressured, it, at(unpressured, it)) }
        val few = listOf(
            Moment("no-usable-points", points, 0, at(points, 0)),
            Moment("one-usable-point", points, 1, at(points, 1), excluded = 3),
        )
        val tie = nearTieWalk()
        val last = tie.last()
        val nearTie = listOf(
            Moment("near-tie", tie, tie.size, LatLng(last.lat, last.lng)),
            Moment("near-tie", tie, tie.size, LatLng(last.lat + 27 * MICRODEGREE, last.lng)),
        )
        return listOf(main, noBarometer, few, nearTie).flatMap { replay(it, origin) }
    }

    /** One case's moments through the way back's functions, the bands carried from one to the next. */
    private fun replay(moments: List<Moment>, origin: Waypoint): List<String> {
        var pathBand = HopBand.NONE
        var routeBand = HopBand.NONE
        return moments.map { m ->
            val track = Track(
                id = "replay",
                name = null,
                startedAtEpochMillis = START_MILLIS,
                endedAtEpochMillis = null,
                points = m.points.subList(0, m.size),
                originWaypointId = origin.id,
                excludedPointCount = m.excluded,
            )
            val joined = if (track.points.isEmpty()) null else joinedTrackRoute(track.points)
            val path = pathHome(track, m.here, origin, pathBand)
            val route = routeHome(track, m.here, origin, routeBand)
            val time = returnWalkingTime(track, origin, m.here, FixFreshness.FRESH, pathBand)
            val climb = path?.climb
            val estimate = time as? ReturnWalkingTime.Estimate
            val ahead = route as? RouteHome.Ahead
            if (path != null) pathBand = path.hopBand
            routeBand = when (route) {
                is RouteHome.Ahead -> route.hopBand
                is RouteHome.Withheld -> route.hopBand ?: routeBand
            }
            Row(
                case = m.case,
                points = m.size,
                route = joined?.route?.joinToString(",") ?: "-",
                joinsOnRoute = joined?.joinsOnRoute ?: -1,
                trackMeters = path?.trackMeters ?: -1.0,
                hopMeters = path?.hopMeters ?: -1.0,
                hopBand = path?.hopBand?.name ?: "-",
                originLegMeters = path?.originLegMeters ?: -1.0,
                // -1.0 in both: not barometric (WayBackClimb.NoBarometer), or no path to measure.
                climbMeters = (climb as? WayBackClimb.Measured)?.climbMeters ?: -1.0,
                descentMeters = (climb as? WayBackClimb.Measured)?.descentMeters ?: -1.0,
                routeKind = when (route) {
                    is RouteHome.Ahead -> "AHEAD"
                    is RouteHome.Withheld -> route.reason.name
                },
                routeMeters = ahead?.routeMeters ?: -1.0,
                lookaheadIndex = ahead?.let { it.route.indexOf(it.lookahead) } ?: -1,
                lookaheadAlongMeters = ahead?.lookaheadAlongRouteMeters ?: -1.0,
                aimsAtRouteEnd = ahead?.aimsAtRouteEnd ?: false,
                routeHopBand = when (route) {
                    is RouteHome.Ahead -> route.hopBand.name
                    is RouteHome.Withheld -> route.hopBand?.name ?: "-"
                },
                walkingMillis = estimate?.walkingMillis ?: -1L,
                climbAllowanceMillis = estimate?.climbAllowanceMillis ?: -1L,
                speedMetersPerSecond = estimate?.pace?.speedMetersPerSecond ?: -1.0,
                degradeReasons = estimate?.degradeReasons?.map { it.name }?.sorted()?.joinToString("+")?.ifEmpty { "-" }
                    ?: (time as ReturnWalkingTime.Withheld).reason.name,
            ).line()
        }
    }

    /** The cases a row can name, in the order they come. */
    val CASES = listOf("aims-at-end", "walk", "no-barometer", "no-usable-points", "one-usable-point", "near-tie")

    /** The columns of a row, in order. No latitude, longitude or anything derived from one place alone. */
    val COLUMNS = listOf(
        "case", "points", "route", "joinsOnRoute", "trackMeters", "hopMeters", "hopBand", "originLegMeters", "climbMeters",
        "descentMeters", "routeKind", "routeMeters", "lookaheadIndex", "lookaheadAlongMeters", "aimsAtRouteEnd",
        "routeHopBand", "walkingMillis", "climbAllowanceMillis", "speedMetersPerSecond", "degradeReasons",
    )

    /** The metres columns, compared within [METERS_TOLERANCE]; every other column is compared exactly, but the times. */
    val METERS_COLUMNS = setOf("trackMeters", "hopMeters", "originLegMeters", "climbMeters", "descentMeters", "routeMeters", "lookaheadAlongMeters")

    /** 1 mm, proposed in the pre-build report (section 8) and taken in the planner's go: `GeoDistance` and the barometer may differ in a last bit between platforms. */
    const val METERS_TOLERANCE = 0.001

    /** The speed's tolerance, a fraction of the expected speed. */
    const val SPEED_TOLERANCE = 1e-6

    /** How far `walkingMillis` may differ at [speedMetersPerSecond]: what 1 mm moves it, plus 1 ms of rounding. */
    fun walkingMillisTolerance(speedMetersPerSecond: Double): Long =
        1 + (if (speedMetersPerSecond > 0) ceil(METERS_TOLERANCE * 1000.0 / speedMetersPerSecond).toLong() else 0L)

    /** How far `climbAllowanceMillis` may differ: 1 mm of climb and 1 mm of descent at the allowance's rate, plus 1 ms. */
    val CLIMB_ALLOWANCE_MILLIS_TOLERANCE: Long = 1 + ceil(METERS_TOLERANCE * 2 * CLIMB_ALLOWANCE_SECONDS_PER_METER * 1000.0).toLong()

    private class Row(
        val case: String,
        val points: Int,
        val route: String,
        val joinsOnRoute: Int,
        val trackMeters: Double,
        val hopMeters: Double,
        val hopBand: String,
        val originLegMeters: Double,
        val climbMeters: Double,
        val descentMeters: Double,
        val routeKind: String,
        val routeMeters: Double,
        val lookaheadIndex: Int,
        val lookaheadAlongMeters: Double,
        val aimsAtRouteEnd: Boolean,
        val routeHopBand: String,
        val walkingMillis: Long,
        val climbAllowanceMillis: Long,
        val speedMetersPerSecond: Double,
        val degradeReasons: String,
    ) {
        fun line(): String = listOf(
            case, points, route, joinsOnRoute, trackMeters, hopMeters, hopBand, originLegMeters, climbMeters,
            descentMeters, routeKind, routeMeters, lookaheadIndex, lookaheadAlongMeters, aimsAtRouteEnd, routeHopBand,
            walkingMillis, climbAllowanceMillis, speedMetersPerSecond, degradeReasons,
        ).joinToString("\t")
    }

    /**
     * Whether two rows say the same, the way the iOS side compares its rows with Android's: metres within
     * [METERS_TOLERANCE]; the speed within [SPEED_TOLERANCE] of it; `walkingMillis` within [walkingMillisTolerance] at the
     * row's own speed and `climbAllowanceMillis` within [CLIMB_ALLOWANCE_MILLIS_TOLERANCE]; every case, index, count,
     * band, kind, boolean and reason exactly. `null` when they agree, or the first column that differs.
     */
    fun sameWithin(expected: String, actual: String): String? {
        val a = expected.split("\t")
        val b = actual.split("\t")
        if (a.size != COLUMNS.size || b.size != COLUMNS.size) return "column count ${a.size} and ${b.size}"
        val speed = a[COLUMNS.indexOf("speedMetersPerSecond")].toDouble()
        for ((i, name) in COLUMNS.withIndex()) {
            val ok = when {
                name in METERS_COLUMNS -> abs(a[i].toDouble() - b[i].toDouble()) <= METERS_TOLERANCE
                name == "speedMetersPerSecond" -> abs(a[i].toDouble() - b[i].toDouble()) <= abs(a[i].toDouble()) * SPEED_TOLERANCE
                name == "walkingMillis" -> abs(a[i].toLong() - b[i].toLong()) <= walkingMillisTolerance(speed)
                name == "climbAllowanceMillis" -> abs(a[i].toLong() - b[i].toLong()) <= CLIMB_ALLOWANCE_MILLIS_TOLERANCE
                else -> a[i] == b[i]
            }
            if (!ok) return "$name: ${a[i]} and ${b[i]}"
        }
        return null
    }

    /** The whole file as committed: a header of `#` lines (the seed, the digests, the columns), then one row a line. */
    fun fileText(points: List<TrackPoint> = walk()): String = buildString {
        append("# Step 1's F, the replayed walk: WayBackReplayWalk's rows as Android computes them. No positions.\n")
        append("# seed ").append(SEED).append('\n')
        append("# points ").append(points.size).append('\n')
        append("# walkDigest ").append(walkDigest(points)).append('\n')
        append("# nearTieDigest ").append(walkDigest(nearTieWalk())).append('\n')
        append("# ").append(COLUMNS.joinToString("\t")).append('\n')
        rows(points).forEach { append(it).append('\n') }
    }
}
