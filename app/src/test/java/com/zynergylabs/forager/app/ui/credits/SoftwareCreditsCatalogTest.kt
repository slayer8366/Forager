package com.zynergylabs.forager.app.ui.credits

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * What `assets/credits/` says, read through the loader the Open-source software page uses (dispatch
 * 2026-10-13-05). The libraries the dispatch names are checked by name and licence, written out here;
 * that every shipped module is covered is the build's own check (`verifyCreditsCoverEveryDependency`),
 * which reads the artifacts this test cannot.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SoftwareCreditsCatalogTest {

    private val assets = ApplicationProvider.getApplicationContext<Application>().assets
    private val groups = SoftwareCredits.load(assets).getOrThrow()
    private val libraries = groups.flatMap { it.libraries }

    private fun licenceOf(namePart: String): String {
        val matches = libraries.filter { it.name.startsWith(namePart) }
        assertEquals("exactly one library's name starts \"$namePart\": ${matches.map { it.name }}", 1, matches.size)
        return matches.single().licence
    }

    @Test
    fun `the libraries the dispatch names are credited under their own licences`() {
        assertEquals("BSD-2-Clause", licenceOf("MapLibre Native"))
        assertEquals("BSD-2-Clause", licenceOf("MapLibre Android Gestures"))
        assertEquals("MIT", licenceOf("NGA MGRS"))
        assertEquals("MIT", licenceOf("NGA Grid"))
        assertEquals("MIT", licenceOf("NGA Simple Features"))
        // NGA Color no longer ships: it came only with mil.nga:mgrs, which is test-only since the MGRS port, and no part of it
        // was ported (dispatch 2026-12-06-01; the owner, RECORD -2310: "Test-only, update credits (Recommended)").
        assertTrue("NGA Color is still credited: ${libraries.map { it.name }}", libraries.none { it.name.startsWith("NGA Color") })
        assertEquals("MIT", licenceOf("BRouter")) // dispatch 2026-10-23-02: the trail router, vendored from source
        // The full name: Forager Trail Map's Noto Sans is always listed now (dispatch 2026-10-22-01), so two entries start
        // with "Noto Sans" (#359's change 7). The map's Noto is asserted in the test below.
        assertEquals("OFL-1.1", licenceOf("Noto Sans, the app's typeface"))
        assertEquals("MPL-2.0", licenceOf("The Public Suffix List"))
        listOf("AndroidX", "Retrofit", "OkHttp", "kotlinx").forEach { assertEquals(it, "Apache-2.0", licenceOf(it)) }
        listOf("Compose", "Room", "CameraX").forEach { part ->
            assertTrue("$part is named in the AndroidX entry", libraries.single { it.name.startsWith("AndroidX") }.name.contains(part))
        }
    }

    /**
     * Dispatch 2026-10-18-04, item 1: the map fetches no fonts any more (no style declares `glyphs`), so the app ships
     * and draws no Open Sans, and the page no longer credits a font it does not use. This replaces the line above that
     * pinned Open Sans's licence, which held while the map fetched its glyphs from MapLibre's demo server.
     */
    /**
     * The MGRS conversion is NGA's code ported into the app (`MgrsGrid.kt` in `:shared`; dispatch 2026-12-06-01), and the
     * library itself is test-only (the owner, RECORD -2310: "Test-only, update credits (Recommended)"). The three sources the
     * port copies stay credited as ported source: under MIT, with their own copyright lines, naming no module, since no
     * module of theirs ships.
     */
    @Test
    fun `NGA's three ported sources stay credited, as ported source naming no module`() {
        val expected = mapOf(
            "NGA MGRS" to "Copyright (c) 2022 National Geospatial-Intelligence Agency",
            "NGA Grid" to "Copyright (c) 2022 National Geospatial-Intelligence Agency",
            "NGA Simple Features" to "Copyright (c) 2015 Bit Systems",
        )
        expected.forEach { (namePart, copyright) ->
            val library = libraries.single { it.name.startsWith(namePart) }
            assertEquals(namePart, "MIT", library.licence)
            assertEquals(namePart, listOf(copyright), library.credit)
            assertEquals("$namePart names no module", emptyList<String>(), library.modules)
            assertTrue("$namePart says it is ported: ${library.note}", library.note.orEmpty().contains("ported", ignoreCase = true))
        }
    }

    @Test
    fun `no map label font is credited, now the map fetches none`() {
        assertTrue("still credited: ${libraries.map { it.name }}", libraries.none { it.name.startsWith("Open Sans") })
    }

    /**
     * Forager Trail Map's label font (Noto Sans, OFL) and icon set (tangrams, MIT), under their own licences. Since
     * dispatch 2026-10-22-01 the map is always offered, so both are always listed, named for "Forager Trail Map"
     * (RECORD -1556). The icon row names 53 of the 61, since the other 8 are Forager's own art (RECORD -1561, the owner:
     * "As the project's own art"; dispatch 2026-10-23-07, Elder's item 7). Was "the Street map's font and icons are credited only while the own Street is on" (dispatch
     * 2026-10-18-05 Part 2), which drove the removed release switch both ways.
     */
    @Test
    fun `Forager Trail Map's font and icons are always credited, under their own licences`() {
        val trail = listOf("Noto Sans, Forager Trail Map's labels", "53 of Forager Trail Map's 61 icons, from Mapzen's tangrams icon set")
        assertEquals(listOf("OFL-1.1", "MIT"), trail.map { name -> libraries.single { it.name == name }.licence })
        // A word match, so "OpenStreetMap" does not count.
        val street = Regex("""\bStreet\b""")
        assertTrue("an entry still says Street: ${libraries.map { it.name }}", libraries.none { street.containsMatchIn(it.name) || street.containsMatchIn(it.note ?: "") })
    }

    @Test
    fun `every library has a credit line, and every licence and notice text is there and is its own`() {
        libraries.forEach { assertTrue("${it.name} has a credit line", it.credit.isNotEmpty() && it.credit.all(String::isNotBlank)) }
        groups.forEach { group ->
            assertTrue("${group.licence.id} has libraries under it", group.libraries.isNotEmpty())
            assertTrue("${group.licence.id}'s text is not blank", group.text.isNotBlank())
        }
        val text = groups.associate { it.licence.id to it.text }
        assertTrue(text.getValue("Apache-2.0").contains("TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION"))
        assertTrue(text.getValue("MPL-2.0").contains("1.1. \"Contributor\""))
        assertTrue(text.getValue("OFL-1.1").contains("SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007"))
        assertTrue(text.getValue("MIT").contains("THE SOFTWARE IS PROVIDED \"AS IS\""))
        assertTrue(text.getValue("BSD-2-Clause").contains("Redistributions in binary form must reproduce the above copyright"))

        val notices = groups.flatMap { it.notices }.associate { (notice, body) -> notice.file to body }
        val mapLibre = notices.getValue("notices/maplibre-native-android-v13.5.0.txt")
        assertTrue("MapLibre's notices start with its own licence", mapLibre.startsWith("MapLibre Native Android"))
        // Native components compiled into the SDK, which no POM names: two of them, by their own names.
        assertTrue("MapLibre's notices carry its native components", mapLibre.contains("earcut") && mapLibre.contains("FreeType"))
        assertTrue(notices.getValue("notices/okhttp-publicsuffix-NOTICE.txt").contains("Mozilla Public License, v. 2.0"))
        assertTrue(notices.getValue("notices/jakarta-inject-api-NOTICE.md").startsWith("# Notices for Eclipse Jakarta Dependency Injection"))
    }

    @Test
    fun `a library naming a licence the list does not have fails the load, rather than vanishing from the page`() {
        val catalog = SoftwareCatalog(
            about = "",
            licences = listOf(LicenceText("MIT", "MIT License", "licenses/mit.txt")),
            libraries = listOf(CreditedLibrary(name = "Orphan", licence = "GPL-3.0", credit = listOf("Copyright nobody"))),
        )
        val result = runCatching { SoftwareCredits.groups(catalog) { "text" } }
        assertTrue("the load failed", result.isFailure)
        assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("GPL-3.0"))
    }

    @Test
    fun `a blank licence file fails the load`() {
        val catalog = SoftwareCatalog(
            about = "",
            licences = listOf(LicenceText("MIT", "MIT License", "licenses/mit.txt")),
            libraries = listOf(CreditedLibrary(name = "Some", licence = "MIT", credit = listOf("Copyright someone"))),
        )
        assertTrue(runCatching { SoftwareCredits.groups(catalog) { "  \n" } }.isFailure)
    }

    @Test
    fun `licence paragraphs join back to the text`() {
        val text = "First line\nstill first\n\n  Second\n\n\nThird\n"
        assertEquals(listOf("First line\nstill first", "  Second", "Third"), licenceParagraphs(text))
    }
}
