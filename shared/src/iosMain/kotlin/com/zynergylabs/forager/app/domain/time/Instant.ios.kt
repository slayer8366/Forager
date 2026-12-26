package com.zynergylabs.forager.app.domain.time

import com.zynergylabs.forager.app.domain.IsoInstantText

/**
 * The iPhone's [Instant]: a millisecond count from 1970-01-01T00:00Z. [toString] is `Instant.toString()`'s text for a
 * millisecond moment (the shared `IsoInstantText`), and [hashCode] the JDK's formula, so a moment prints and hashes alike on
 * both phones.
 */
actual class Instant private constructor(private val epochMilli: Long) : Comparable<Instant> {
    actual fun toEpochMilli(): Long = epochMilli

    actual override fun compareTo(other: Instant): Int = epochMilli.compareTo(other.epochMilli)

    override fun equals(other: Any?): Boolean = other is Instant && epochMilli == other.epochMilli

    override fun hashCode(): Int {
        val seconds = epochMilli.floorDiv(1000L)
        val nanos = (epochMilli.mod(1000L) * 1_000_000L).toInt()
        return (seconds xor (seconds ushr 32)).toInt() + 51 * nanos
    }

    override fun toString(): String = IsoInstantText.ofEpochMilli(epochMilli)

    internal companion object {
        fun ofEpochMilli(epochMilli: Long): Instant = Instant(epochMilli)
    }
}

actual fun instantOfEpochMilli(epochMilli: Long): Instant = Instant.ofEpochMilli(epochMilli)
