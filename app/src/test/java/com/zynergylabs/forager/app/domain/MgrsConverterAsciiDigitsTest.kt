package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.MgrsCoordinate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Locale

/**
 * The owner, RECORD -2306: "Always 0–9, both phones (Recommended)". An MGRS string's digits are ASCII whatever the
 * phone's language. Before the port, `MgrsConverter` wrote its easting and northing with `"%05d".format(...)`, which
 * follows the default locale, so a phone in Arabic, Persian, Marathi, Nepali, Bengali or Burmese got that script's
 * digits (docs/audits/2026-12-06-shared-mgrs.md, section 4). This changes Android's output in those locales, by the
 * owner's word.
 *
 * Each case first shows the locale really writes other digits through `String.format`, so the check could fail.
 */
class MgrsConverterAsciiDigitsTest {

    /** A made-up point, chosen for no place. */
    private val point = LatLng(12.3456, 23.4567)

    private fun inLocale(tag: String, block: () -> Unit) {
        val saved = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag(tag))
            block()
        } finally {
            Locale.setDefault(saved)
        }
    }

    private fun assertAsciiGrid(tag: String) {
        val inUs = run {
            var grid: MgrsCoordinate? = null
            inLocale("en-US") { grid = MgrsConverter.convert(point) }
            grid
        }
        inLocale(tag) {
            assertNotEquals("$tag writes its own digits through String.format", "00123", String.format("%05d", 123L))
            val grid = MgrsConverter.convert(point)
            assertEquals("$tag: the same string as in en-US", inUs, grid)
            val text = (grid as MgrsCoordinate.Grid).value
            assertEquals("$tag: only A to Z, 0 to 9 and spaces in \"$text\"", true, text.all { it in 'A'..'Z' || it in '0'..'9' || it == ' ' })
        }
    }

    @Test
    fun `Arabic digits are not written`() = assertAsciiGrid("ar")

    @Test
    fun `Persian digits are not written`() = assertAsciiGrid("fa")

    @Test
    fun `Marathi digits are not written`() = assertAsciiGrid("mr")

    @Test
    fun `Nepali digits are not written`() = assertAsciiGrid("ne")

    @Test
    fun `Bengali digits are not written`() = assertAsciiGrid("bn")

    @Test
    fun `Burmese digits are not written`() = assertAsciiGrid("my")
}
