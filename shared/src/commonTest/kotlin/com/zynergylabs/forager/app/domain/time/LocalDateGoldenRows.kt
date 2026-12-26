package com.zynergylabs.forager.app.domain.time

// The row shapes of LocalDateGoldens.kt (generated from java.time by LocalDateGoldenGenerator.java.txt).

internal data class DateRow(val epochDay: Long, val year: Int, val month: Int, val day: Int, val text: String)

/** [result] is `LocalDate.parse(input).toString()`, or `null` where the JDK refuses [input]. */
internal data class ParseRow(val input: String, val result: String?)

/** The zone's offset [offsetMillis] at the instant [epochMillis], as the goldens' tzdata gives it. */
internal data class Off(val epochMillis: Long, val offsetMillis: Long)

/**
 * [startMillis] is the JDK's start of [epochDay] in [zone]. The zone's offsets from two days before local midnight to two
 * days after: [windowStart] (its instant and the offset then), then each change in [changes] (the instant and the offset
 * from it on).
 */
internal data class StartRow(val zone: String, val epochDay: Long, val startMillis: Long, val windowStart: Off, val changes: List<Off>) {
    val windowEnd: Long get() = windowStart.epochMillis + 4 * 86_400_000L

    /** The goldens' offset at [t], inside the window only. */
    fun offsetAt(t: Long): Long {
        require(t in windowStart.epochMillis..windowEnd) { "the rule read the offset at $t, outside the golden window of $zone, day $epochDay" }
        return changes.lastOrNull { it.epochMillis <= t }?.offsetMillis ?: windowStart.offsetMillis
    }

    /** Where the platform's zone data is compared with the goldens': every hour of the window, and either side of each change. */
    fun checkedInstants(): List<Long> =
        ((windowStart.epochMillis..windowEnd step 3_600_000L) + changes.flatMap { listOf(it.epochMillis - 1, it.epochMillis) }).distinct()
}

/** [epochDay] is the JDK's local day of [at]'s instant in [zone]. */
internal data class AtRow(val zone: String, val at: Off, val epochDay: Long)

/** An offset lookup that answers only at the instants a golden row recorded, and fails loudly at any other. */
internal fun List<Off>.asOffsetLookup(): (Long) -> Long {
    val byInstant = associate { it.epochMillis to it.offsetMillis }
    return { t -> byInstant[t] ?: error("the rule read the offset at $t, which the golden row did not record") }
}
