package com.zynergylabs.forager.app.domain.time

/**
 * A monotonic clock in nanoseconds, for measuring how long a step took (dispatch 2026-12-26-01, routing move 2): only
 * differences between two readings mean anything. On the JVM (Android) it is `System.nanoTime()`, the call the next-turn code
 * made in `:app`, so Android times the same way by construction. Not the wall clock: that is `systemCurrentTimeMillis`
 * (`SystemClock*.kt`, the journal move's).
 */
expect fun monotonicNanos(): Long
