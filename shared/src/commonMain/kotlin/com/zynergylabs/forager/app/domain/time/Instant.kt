package com.zynergylabs.forager.app.domain.time

/**
 * A moment, in common code (dispatch 2026-12-26-02, piece B): on Android `java.time.Instant` itself (`actual typealias`),
 * so `LogSyncState.Uploaded.uploadedAt` keeps its type on Android and is stored and read by the same `toEpochMilli()` and
 * `Instant.ofEpochMilli` as before. On the iPhone a moment to the millisecond, the only precision the journal stores.
 */
expect class Instant : Comparable<Instant> {
    fun toEpochMilli(): Long
    override fun compareTo(other: Instant): Int
}

/** `Instant.ofEpochMilli(epochMilli)`. */
expect fun instantOfEpochMilli(epochMilli: Long): Instant
