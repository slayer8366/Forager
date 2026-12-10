package com.zynergylabs.forager.app.domain

import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.SplittableRandom
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [localOneDecimal] on the JVM, which is Android's: exactly `"%.1f".format(value)` in the default locale read at the call,
 * byte for byte what `DistanceUnit.kt` printed before it (the owner, RECORD -2322: "Follow the phone, as Android does
 * today"). Each case sets the default locale and restores it, and its FORMAT and DISPLAY categories, in a `finally`.
 * The default locale is one per JVM: these cases must not run in parallel with any other test that changes it (Gradle runs
 * a test class's cases one after another in one JVM, and this module sets no parallel execution).
 */
class LocalOneDecimalJvmTest {

    private val locales = listOf(
        Locale.US, Locale.GERMANY, Locale.FRANCE, Locale.forLanguageTag("ar-EG"), Locale.forLanguageTag("fa-IR"),
        Locale.forLanguageTag("bn-BD"), Locale.ROOT,
    )

    private val table = listOf(
        0.0, -0.0, 0.04, -0.04, 0.05, 0.15, 0.25, 0.35, 1.45, 4.35, 9.95, 99.95, 1234.56, -1234.56, 123456.75, 1.0E7,
        8.539247675228422E16, 1.0E23, Double.MIN_VALUE, Double.MAX_VALUE, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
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

    private fun sample(seed: Long, count: Int): List<Double> {
        val r = SplittableRandom(seed)
        return List(count) { i ->
            if (i % 2 == 0) java.lang.Double.longBitsToDouble(r.nextLong()) else r.nextDouble(-1_000.0, 20_000.0)
        }
    }

    @Test
    fun `in each default locale it prints exactly what String format prints`() {
        var compared = 0
        val wrong = mutableListOf<String>()
        for (locale in locales) withDefault(locale) {
            for (v in table + sample(0x2026_1210L, 200_000)) {
                compared++
                val expected = String.format("%.1f", v)
                val actual = localOneDecimal(v)
                if (actual != expected && wrong.size < 20) wrong += "$locale $v: format '$expected', ours '$actual'"
            }
        }
        println("LocalOneDecimalJvmTest compared: $compared")
        assertEquals(emptyList(), wrong)
        assertEquals(locales.size * (table.size + 200_000), compared)
    }

    @Test
    fun `a change of the default locale between two calls is followed`() {
        assertEquals("1.5", withDefault(Locale.US) { localOneDecimal(1.45) })
        assertEquals("1,5", withDefault(Locale.GERMANY) { localOneDecimal(1.45) })
        assertEquals("١٫٥", withDefault(Locale.forLanguageTag("ar-EG")) { localOneDecimal(1.45) })
        assertEquals("1.5", withDefault(Locale.US) { localOneDecimal(1.45) })
    }

    /**
     * The part the iPhone relies on: [oneDecimal]'s digits with the locale's digits and separator swapped in by
     * [localiseDecimalText] equal the JDK's localised `"%.1f"` for every value below 10^15 sampled, in every locale here.
     * (Android's own digits differ from `oneDecimal`'s only from about 10^16 up; the report, section 2.)
     */
    @Test
    fun `the common mapping reproduces the localised format below 10 to the 15th`() {
        var compared = 0
        val wrong = mutableListOf<String>()
        for (locale in locales) withDefault(locale) {
            val symbols = DecimalFormatSymbols.getInstance(locale)
            val digits = (0..9).map { (symbols.zeroDigit + it).toString() }
            val separator = symbols.decimalSeparator.toString()
            for (v in table + sample(0x2026_1211L, 200_000)) {
                if (v.isFinite() && kotlin.math.abs(v) >= 1e15) continue
                compared++
                val expected = String.format("%.1f", v)
                val actual = localiseDecimalText(oneDecimal(v, '.'), digits, separator)
                if (actual != expected && wrong.size < 20) wrong += "$locale $v: format '$expected', mapped '$actual'"
            }
        }
        println("LocalOneDecimalJvmTest mapped and compared: $compared")
        assertEquals(emptyList(), wrong)
        assertTrue(compared > locales.size * 100_000, "compared $compared")
    }
}
