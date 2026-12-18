package com.zynergylabs.forager.app.map

import com.zynergylabs.forager.app.domain.model.Region
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * What Android's metadata reader makes of number text its writer never produces (dispatch 2026-12-18-01, review finding
 * F4): Java's `Double.parseDouble`, `Integer.parseInt` and `Long.parseLong`. Pinned here so the outcomes the common test
 * `RegionMetadataNumberParseCommonTest` records the iPhone against are Android's, not assumed.
 */
class RegionMetadataNumberTextTest {

    private val base = RegionMetadata("Ridge", Region(0.001, 0.002, 8), 10.0, 15.0, 1_755_000_000_000L)

    private fun read(key: String, rawValue: String): RegionMetadataRead =
        String(base.encodeRegionMetadata(), Charsets.ISO_8859_1).lines()
            .joinToString("\n") { if (it.startsWith("$key=")) "$key=$rawValue" else it }
            .toByteArray(Charsets.ISO_8859_1).readRegionMetadata()

    private fun zoom(value: Double) = RegionMetadataRead.Parsed(base.copy(minZoom = value))

    @Test
    fun `a zoom's foreign text reads as Java parses it`() {
        assertEquals(zoom(1.0), read(RegionMetadataKeys.MIN_ZOOM, "\\ 1.0"))
        assertEquals(zoom(1.0), read(RegionMetadataKeys.MIN_ZOOM, "1d"))
        assertEquals(zoom(5.0), read(RegionMetadataKeys.MIN_ZOOM, "+5"))
        assertEquals(zoom(Double.NaN), read(RegionMetadataKeys.MIN_ZOOM, "NaN"))
        assertEquals(zoom(1000.0), read(RegionMetadataKeys.MIN_ZOOM, "1e3"))
    }

    @Test
    fun `a radius's and a time's foreign text reads as Java parses it`() {
        for ((key, name) in listOf(RegionMetadataKeys.RADIUS_KM to "region.radiusKm", RegionMetadataKeys.DOWNLOADED_AT to "downloadedAtEpochMillis")) {
            assertEquals(RegionMetadataRead.Unreadable("$name is not a number: ' 1.0'"), read(key, "\\ 1.0"))
            assertEquals(RegionMetadataRead.Unreadable("$name is not a number: '1d'"), read(key, "1d"))
            assertEquals(RegionMetadataRead.Unreadable("$name is not a number: 'NaN'"), read(key, "NaN"))
            assertEquals(RegionMetadataRead.Unreadable("$name is not a number: '1e3'"), read(key, "1e3"))
        }
        assertEquals(RegionMetadataRead.Parsed(base.copy(region = base.region.copy(radiusKm = 5))), read(RegionMetadataKeys.RADIUS_KM, "+5"))
        assertEquals(RegionMetadataRead.Parsed(base.copy(downloadedAtEpochMillis = 5L)), read(RegionMetadataKeys.DOWNLOADED_AT, "+5"))
    }
}
