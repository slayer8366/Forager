package com.zynergylabs.forager.app.domain.model

import java.util.Locale
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The distance text after its move into `:shared` (patch T021-c11-standing1, RECORD -2322, -2323) against the code it
 * replaced, under the phone's language: the check :app's `FormatDistanceMetersTest` and the common test cannot make, since
 * both run under one locale. The owner's ruling it holds: **"Follow the phone, as Android does today"** (RECORD -2322).
 *
 * - [formatDistanceMeters] returns exactly what the original `DistanceUnit.kt` returned (`"%.1f".format(x)` in the default
 *   locale, at `:74` and `:77` before the move), copied below as [originalFormatDistanceMeters].
 * - [shownDistanceMeters] returns the same Double in every locale as under US (the original's `Locale.US` lines, `:88`, `:91`).
 *
 * Each locale is set as the default and restored, FORMAT and DISPLAY too, in a `finally`, as `LocalOneDecimalJvmTest` does;
 * this module runs no test in parallel. The table is checked to include rows whose text differs between locales, so it
 * cannot pass on a sample that could not fail it.
 */
class DistanceUnitLocaleJvmTest {

    private val locales = listOf(Locale.US, Locale.GERMANY, Locale.FRANCE, Locale.forLanguageTag("ar-EG"), Locale.forLanguageTag("fa-IR"))

    /** Metres: below and at each switch, the tenths' rounding edges, and large values. */
    private val table = listOf(
        0.0, 0.4, 412.4, 999.4, 999.6, 1_000.0, 1_049.99, 1_050.0, 1_234.0, 9_950.0, 12_345.0, 99_950.0, 123_456.7,
        100.0, 402.0, 402.336, 1_609.344, 8_046.72, 12_345.6, 160_934.4, 1_000_000.0,
    )

    private fun <T> withDefault(locale: Locale, block: () -> T): T {
        val saved = Locale.getDefault()
        val savedFormat = Locale.getDefault(Locale.Category.FORMAT)
        val savedDisplay = Locale.getDefault(Locale.Category.DISPLAY)
        Locale.setDefault(locale)
        try {
            return block()
        } finally {
            Locale.setDefault(saved)
            Locale.setDefault(Locale.Category.FORMAT, savedFormat)
            Locale.setDefault(Locale.Category.DISPLAY, savedDisplay)
        }
    }

    @Test
    fun `formatDistanceMeters prints exactly what the original code printed, in each locale and both units`() {
        val wrong = mutableListOf<String>()
        var compared = 0
        for (locale in locales) withDefault(locale) {
            for (unit in DistanceUnit.entries) for (m in table) {
                compared++
                val expected = originalFormatDistanceMeters(m, unit)
                val actual = formatDistanceMeters(m, unit)
                if (actual != expected) wrong += "$locale $unit $m: original '$expected', now '$actual'"
            }
        }
        assertEquals(locales.size * 2 * table.size, compared)
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun `the table holds rows whose text follows the locale, so the comparison could fail`() {
        val german = withDefault(Locale.GERMANY) { formatDistanceMeters(1_234.0, DistanceUnit.KILOMETERS) }
        val egyptian = withDefault(Locale.forLanguageTag("ar-EG")) { formatDistanceMeters(1_234.0, DistanceUnit.KILOMETERS) }
        val persian = withDefault(Locale.forLanguageTag("fa-IR")) { formatDistanceMeters(1_609.344, DistanceUnit.MILES) }
        assertEquals("1,2 km", german)
        assertTrue(egyptian.none { it in '0'..'9' } && egyptian.endsWith(" km"), "ar-EG digits are not 0 to 9: '$egyptian'")
        assertTrue(persian.none { it in '0'..'9' } && persian.endsWith(" mi"), "fa-IR digits are not 0 to 9: '$persian'")
    }

    @Test
    fun `shownDistanceMeters is the same Double in every locale as under US, and as the original's Locale US lines`() {
        val wrong = mutableListOf<String>()
        for (unit in DistanceUnit.entries) for (m in table) {
            val us = withDefault(Locale.US) { shownDistanceMeters(m, unit) }
            val original = originalShownDistanceMeters(m, unit)
            if (us != original) wrong += "US $unit $m: original $original, now $us"
            for (locale in locales) {
                val shown = withDefault(locale) { shownDistanceMeters(m, unit) }
                if (shown != us) wrong += "$locale $unit $m: US $us, here $shown"
            }
        }
        assertEquals(emptyList(), wrong)
    }

    // ── The original code, as it stood at pre-main b9f839ca4 (app/.../domain/model/DistanceUnit.kt:72 to :93) ──

    private fun originalFormatDistanceMeters(distanceMeters: Double, unit: DistanceUnit): String = when (unit) {
        DistanceUnit.KILOMETERS ->
            if (distanceMeters < 1_000.0) "${distanceMeters.roundToInt()} m" else "${"%.1f".format(distanceMeters / 1_000.0)} km"
        DistanceUnit.MILES -> {
            val miles = distanceMeters / ORIGINAL_METERS_PER_MILE
            if (miles < 0.25) "${(distanceMeters * ORIGINAL_FEET_PER_METER).roundToInt()} ft" else "${"%.1f".format(miles)} mi"
        }
    }

    private fun originalShownDistanceMeters(distanceMeters: Double, unit: DistanceUnit): Double = when (unit) {
        DistanceUnit.KILOMETERS ->
            if (distanceMeters < 1_000.0) distanceMeters.roundToInt().toDouble() else "%.1f".format(Locale.US, distanceMeters / 1_000.0).toDouble() * 1_000.0
        DistanceUnit.MILES -> {
            val miles = distanceMeters / ORIGINAL_METERS_PER_MILE
            if (miles < 0.25) (distanceMeters * ORIGINAL_FEET_PER_METER).roundToInt() / ORIGINAL_FEET_PER_METER else "%.1f".format(Locale.US, miles).toDouble() * ORIGINAL_METERS_PER_MILE
        }
    }

    private companion object {
        const val ORIGINAL_METERS_PER_MILE = 1_609.344
        const val ORIGINAL_FEET_PER_METER = 3.28084
    }
}
