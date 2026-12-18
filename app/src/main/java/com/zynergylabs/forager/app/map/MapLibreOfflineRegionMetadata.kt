package com.zynergylabs.forager.app.map

import com.zynergylabs.forager.app.map.RegionMetadataKeys.DOWNLOADED_AT as KEY_DOWNLOADED_AT
import com.zynergylabs.forager.app.map.RegionMetadataKeys.LAT as KEY_LAT
import com.zynergylabs.forager.app.map.RegionMetadataKeys.LNG as KEY_LNG
import com.zynergylabs.forager.app.map.RegionMetadataKeys.MAX_ZOOM as KEY_MAX_ZOOM
import com.zynergylabs.forager.app.map.RegionMetadataKeys.MIN_ZOOM as KEY_MIN_ZOOM
import com.zynergylabs.forager.app.map.RegionMetadataKeys.NAME as KEY_NAME
import com.zynergylabs.forager.app.map.RegionMetadataKeys.RADIUS_KM as KEY_RADIUS_KM
import java.io.ByteArrayOutputStream
import java.util.Properties

/**
 * Android's writer of an `OfflineRegion`'s metadata bytes ([RegionMetadata], the reader and the keys are in `:shared`'s
 * `map/OfflineRegionMetadata.kt` since dispatch 2026-12-18-01). Kept here on `java.util.Properties`, the same code as
 * before the move, so the bytes Android writes are the same by construction: `store`'s date comment first, then the keys
 * in the order this phone's `Properties` gives them (unsorted on every Android image measured, API 26 to 37; sorted on the
 * JDK the tests run on). `OfflineRegionMetadataGoldenTest` holds both kinds.
 */
internal fun RegionMetadata.toBytes(): ByteArray {
    val properties = Properties().apply {
        setProperty(KEY_NAME, name)
        setProperty(KEY_LAT, region.lat.toString())
        setProperty(KEY_LNG, region.lng.toString())
        setProperty(KEY_RADIUS_KM, region.radiusKm.toString())
        setProperty(KEY_MIN_ZOOM, minZoom.toString())
        setProperty(KEY_MAX_ZOOM, maxZoom.toString())
        setProperty(KEY_DOWNLOADED_AT, downloadedAtEpochMillis.toString())
    }
    val out = ByteArrayOutputStream()
    properties.store(out, null)
    return out.toByteArray()
}
