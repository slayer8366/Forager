package com.zynergylabs.forager.app.domain

/**
 * The clock a [PressureReading] is stamped on, read when a fix becomes a point, so [pressureForPoint] can tell a fresh
 * reading from a stale one (RECORD -867). On Android it is `SystemClock.elapsedRealtimeNanos()`, the sensor's own clock,
 * which keeps counting while the phone sleeps. Whoever supplies a [PressureProvider] supplies this from the same clock:
 * a pair on different clocks would drop every pressure as stale, or keep stale ones (RECORD -2287).
 */
fun interface ElapsedRealtimeClock {
    fun nowNanos(): Long
}
