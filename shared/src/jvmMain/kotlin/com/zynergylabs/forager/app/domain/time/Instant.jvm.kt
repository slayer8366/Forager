package com.zynergylabs.forager.app.domain.time

/** `java.time.Instant` itself. */
actual typealias Instant = java.time.Instant

actual fun instantOfEpochMilli(epochMilli: Long): Instant = java.time.Instant.ofEpochMilli(epochMilli)
