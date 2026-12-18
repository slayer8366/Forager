package com.zynergylabs.forager.app.map

import com.zynergylabs.forager.app.domain.model.Region
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The metadata reader's numbers on both phones (dispatch 2026-12-18-01, review finding F4). The reader parses with
 * Kotlin's `toDouble()`, `toInt()` and `toLong()`: on the JVM (Android) those are `Double.parseDouble`, `Integer.parseInt`
 * and `Long.parseLong`; on iOS they are Kotlin/Native's own. Two kinds of input:
 * - **What Android's writer can produce** (`Double.toString`, `Integer.toString`, `Long.toString`): must read the same on
 *   both phones; asserted.
 * - **Text Android never writes** (` 1.0`, `1d`, `+5`, `NaN`, `1e3`): only recorded. Each outcome Java gives is written
 *   here; any input whose outcome differs is printed on a `NUMBER-PARSE` line, and nothing fails. `:app`'s
 *   `RegionMetadataNumberTextTest` pins Java's outcomes on Android's own reader. A zoom stands for the doubles, so no
 *   position leaves 0,0 (the owner's convention for test points).
 */
class RegionMetadataNumberParseCommonTest {

    private val base = RegionMetadata("Ridge", Region(0.001, 0.002, 8), 10.0, 15.0, 1_755_000_000_000L)

    /** [base]'s bytes with [key]'s value replaced by [rawValue] as it stands in the file (escapes included). */
    private fun withValue(key: String, rawValue: String): ByteArray =
        base.encodeRegionMetadata().decodeToString().lines().joinToString("\n") { line ->
            if (line.startsWith("$key=")) "$key=$rawValue" else line
        }.encodeToByteArray()

    private fun read(key: String, rawValue: String): RegionMetadataRead = withValue(key, rawValue).readRegionMetadata()

    @Test
    fun everyNumberTextAndroidsWriterCanProduceReadsTheSame() {
        listOf(
            "0.0" to 0.0, "-0.0" to -0.0, "1.0E-4" to 1.0E-4, "4.9E-324" to 4.9E-324, "2.2250738585072014E-308" to 2.2250738585072014E-308,
            "9.5" to 9.5, "10.0" to 10.0, "15.0" to 15.0, "1.0E7" to 1.0E7, "1.7976931348623157E308" to Double.MAX_VALUE,
            "123456.789" to 123456.789, "0.0012345678901234567" to 0.0012345678901234567,
        ).forEach { (text, value) ->
            assertEquals(RegionMetadataRead.Parsed(base.copy(minZoom = value)), read(RegionMetadataKeys.MIN_ZOOM, text), text)
        }
        listOf("-2147483648" to Int.MIN_VALUE, "-1" to -1, "0" to 0, "24" to 24, "2147483647" to Int.MAX_VALUE).forEach { (text, value) ->
            assertEquals(RegionMetadataRead.Parsed(base.copy(region = base.region.copy(radiusKm = value))), read(RegionMetadataKeys.RADIUS_KM, text), text)
        }
        listOf("-9223372036854775808" to Long.MIN_VALUE, "-1" to -1L, "0" to 0L, "1755000000000" to 1_755_000_000_000L, "9223372036854775807" to Long.MAX_VALUE)
            .forEach { (text, value) ->
                assertEquals(RegionMetadataRead.Parsed(base.copy(downloadedAtEpochMillis = value)), read(RegionMetadataKeys.DOWNLOADED_AT, text), text)
            }
    }

    /** Java's outcome for each foreign text (a value, or `null` for `NumberFormatException`), and this platform's. */
    @Test
    fun textAndroidNeverWritesIsRecordedAgainstJavasOutcome() {
        val differences = mutableListOf<String>()
        fun record(key: String, shown: String, raw: String, java: Any?, actual: RegionMetadataRead) {
            val value: Any? = (actual as? RegionMetadataRead.Parsed)?.metadata?.let {
                when (key) {
                    RegionMetadataKeys.MIN_ZOOM -> it.minZoom
                    RegionMetadataKeys.RADIUS_KM -> it.region.radiusKm
                    else -> it.downloadedAtEpochMillis
                }
            }
            if (value != java) differences += "NUMBER-PARSE $key '$shown': ${value ?: actual}, Java ${java ?: "NumberFormatException"}"
        }
        // (text as read, text as written in the file, Java's double, Java's int, Java's long)
        val inputs = listOf(
            listOf(" 1.0", "\\ 1.0", 1.0, null, null),
            listOf("1d", "1d", 1.0, null, null),
            listOf("+5", "+5", 5.0, 5, 5L),
            listOf("NaN", "NaN", Double.NaN, null, null),
            listOf("1e3", "1e3", 1000.0, null, null),
        )
        for ((shown, raw, double, int, long) in inputs) {
            record(RegionMetadataKeys.MIN_ZOOM, shown as String, raw as String, double, read(RegionMetadataKeys.MIN_ZOOM, raw))
            record(RegionMetadataKeys.RADIUS_KM, shown, raw, int, read(RegionMetadataKeys.RADIUS_KM, raw))
            record(RegionMetadataKeys.DOWNLOADED_AT, shown, raw, long, read(RegionMetadataKeys.DOWNLOADED_AT, raw))
        }
        differences.forEach(::println)
        println("NUMBER-PARSE ${differences.size} of ${inputs.size * 3} foreign inputs read differently from Java")
    }
}
