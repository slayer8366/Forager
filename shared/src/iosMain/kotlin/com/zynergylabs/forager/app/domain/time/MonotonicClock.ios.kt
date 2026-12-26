package com.zynergylabs.forager.app.domain.time

import kotlin.time.TimeSource

private val origin = TimeSource.Monotonic.markNow()

/** Nanoseconds since this file's first use, on Kotlin's monotonic time source: only differences mean anything, as on the JVM. */
actual fun monotonicNanos(): Long = origin.elapsedNow().inWholeNanoseconds
