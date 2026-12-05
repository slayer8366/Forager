package com.zynergylabs.forager.app.service

import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.LocationFix

/**
 * The made-up walk replayed through the real [TrackRecordingService] before and after its loop moved into
 * `RecordingSession` (the design report, section 3; RECORD -2287). Generated from [SEED]; the results are committed with
 * no position in them at [RESULTS_PATH], made by the service at `pre-main` 2664a2dcb, and
 * `TrackRecordingServiceReplayTest` checks the service still makes them, byte for byte.
 *
 * What it holds, so the sample has the cases that could fail it:
 * - [WALK_FIXES] fixes about a second apart, walking about 1.4 m/s north (the sampler keeps about one in five, at 5 s);
 * - a burst of 20 fixes whose own times are 6 s and about 9 m apart, delivered 100 ms apart, as a phone delivers
 *   fixes it held back: all kept, so the buffer reaches 20 inside one 30 s window and is written at once (at one fix a
 *   second the timer always writes first: HIGH_ACCURACY keeps at most one point in 5 s);
 * - 10 fixes standing still ([STILL]: under 5 m, dropped by distance);
 * - 45 s with no fix at all (the timer writes what is pending, and then nothing);
 * - 214 fixes about a second apart again, with every 13th at 45 m accuracy (dropped), every 17th a network fix, and
 *   every 23rd with no accuracy;
 * - the barometer: no reading before the sixth fix; then one before each fix, 300 ms old, except every 9th, 2.5 s old
 *   (stale: no pressure on that point), and every 31st, when none comes and the last one ages;
 * - the watches (a [RecordingWatches] that only records its calls): sundown asks for an evaluation on every 7th fix,
 *   back by on every 11th, and the return watch throws on every 19th.
 */
internal object RecordingReplayWalk {
    const val SEED: Long = 20261205L
    const val START_LAT = 45.0
    const val START_LNG = -122.0
    const val START_MILLIS = 1_764_892_800_000L
    const val MICRODEGREE = 1e-6

    const val WALK_FIXES = 105

    /** The burst's fixes, written by the batch of twenty: it starts 15 s into a 30 s window and lasts 2 s. */
    val BURST = WALK_FIXES until WALK_FIXES + 20

    /** The fixes standing still. */
    val STILL = BURST.last + 1..BURST.last + 10

    const val RESULTS_PATH = "app/src/test/resources/fixtures/recording-replay/recording-replay.tsv"

    /** One fix of the walk: delivered [deliverAfterMillis] after the one before it; [pressureAgeMillis] `null` for no new reading. */
    class Step(
        val index: Int,
        val deliverAfterMillis: Long,
        val fix: LocationFix.Update,
        val pressureAgeMillis: Long?,
        val pressureHpa: Float,
    ) {
        val sundownAsks get() = index % 7 == 3
        val backByAsks get() = index % 11 == 5
        val returnThrows get() = index % 19 == 4
    }

    private class SplitMix64(seed: Long) {
        private var state = seed.toULong()
        fun next(): ULong {
            state += 0x9E3779B97F4A7C15uL
            var z = state
            z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9uL
            z = (z xor (z shr 27)) * 0x94D049BB133111EBuL
            return z xor (z shr 31)
        }
        /** Uniform in -[span]..[span]. */
        fun jitter(span: Int): Int = (next() % (2u * span.toUInt() + 1u).toULong()).toInt() - span
    }

    val steps: List<Step> by lazy { build() }

    private fun build(): List<Step> {
        val random = SplitMix64(SEED)
        val out = mutableListOf<Step>()
        var latMicro = 0
        var lngMicro = 0
        var fixMillis = START_MILLIS
        fun add(deliverAfter: Long, fixGap: Long, dLatMicro: Int, accuracy: Float?, provider: FixProvider) {
            val i = out.size
            latMicro += dLatMicro + random.jitter(2)
            lngMicro += random.jitter(2)
            fixMillis += fixGap
            val age = when {
                i < 6 -> null
                i % 31 == 0 -> null
                i % 9 == 0 -> 2_500L
                else -> 300L
            }
            val hpaTenths = 10_132 - i % 40 // whole tenths of an hPa: the same bits on every run
            out += Step(
                index = i,
                deliverAfterMillis = deliverAfter,
                fix = LocationFix.Update(
                    lat = START_LAT + latMicro * MICRODEGREE,
                    lng = START_LNG + lngMicro * MICRODEGREE,
                    altitude = null,
                    accuracyMeters = accuracy,
                    timestampEpochMillis = fixMillis,
                    provider = provider,
                ),
                pressureAgeMillis = age,
                pressureHpa = hpaTenths / 10f,
            )
        }
        fun walking(count: Int, irregular: Boolean) = repeat(count) {
            val i = out.size
            val gap = 1_000L + random.jitter(150)
            val accuracy = when {
                irregular && i % 13 == 0 -> 45f
                irregular && i % 23 == 0 -> null
                else -> 4f
            }
            val provider = if (irregular && i % 17 == 0) FixProvider.NETWORK else FixProvider.GPS
            add(deliverAfter = gap, fixGap = gap, dLatMicro = 13, accuracy = accuracy, provider = provider)
        }
        walking(WALK_FIXES, irregular = false)
        repeat(20) { add(deliverAfter = 100L, fixGap = 6_000L, dLatMicro = 80, accuracy = 4f, provider = FixProvider.GPS) }
        repeat(10) { add(deliverAfter = 1_000L, fixGap = 1_000L, dLatMicro = 0, accuracy = 4f, provider = FixProvider.GPS) }
        add(deliverAfter = 45_000L, fixGap = 45_000L, dLatMicro = 13, accuracy = 4f, provider = FixProvider.GPS)
        walking(214, irregular = true)
        return out
    }
}
