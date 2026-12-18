package com.zynergylabs.forager.app.map

import com.zynergylabs.forager.app.domain.JavaNumberText
import com.zynergylabs.forager.app.domain.model.Region

/**
 * What [MapLibreOfflineMapRepository] stashes in an `OfflineRegion`'s opaque metadata bytes.
 * `OfflineManager`'s own store already persists tile count/size (read live via
 * `OfflineRegion.getStatus`) and its own native id (`OfflineRegion.getId`), so this only needs to
 * carry what neither of those know: the region's user-facing [name], its [Region] and zoom range,
 * and when the download finished. `Properties`-over-bytes, the same format
 * `OfflineMapInfo`'s old sidecar file used, so a corrupt or foreign-written metadata blob reads as
 * unparseable rather than crashing — see [ByteArray.toRegionMetadata].
 *
 * This is also the recovery source `MapLibreOfflineMapRepository.listRegions` reads from when a
 * region's Room row is missing (app data partially cleared, a migration bug) but `OfflineManager`
 * still has the region — see [com.zynergylabs.forager.app.data.local.OfflineRegionEntity]'s doc comment for why
 * the blob and the Room table both carry this, not just one.
 */
data class RegionMetadata(
    val name: String,
    val region: Region,
    val minZoom: Double,
    val maxZoom: Double,
    val downloadedAtEpochMillis: Long,
)

/** `null` for anything unparseable — a foreign or corrupt metadata blob reads as "no region", never a crash or a guessed value. [readRegionMetadata] says why. */
fun ByteArray.toRegionMetadata(): RegionMetadata? = (readRegionMetadata() as? RegionMetadataRead.Parsed)?.metadata

/** What reading a region's metadata blob found: the metadata, or why it could not be read (dispatch 2026-09-28-658, M1). */
sealed interface RegionMetadataRead {
    data class Parsed(val metadata: RegionMetadata) : RegionMetadataRead

    /** [reason] is for the log: which key was missing or which value would not parse. */
    data class Unreadable(val reason: String) : RegionMetadataRead
}

/**
 * Reads the blob [toBytes] wrote. Never throws for bad input: a missing key, a value that is not a
 * number, or bytes that are not a properties file come back as [RegionMetadataRead.Unreadable]
 * naming what was wrong, so a caller that logs can say why a region was not rebuilt.
 */
fun ByteArray.readRegionMetadata(): RegionMetadataRead {
    val properties = when (val load = loadRegionMetadataProperties(this)) {
        is PropertiesLoad.Loaded -> load.entries
        is PropertiesLoad.Malformed -> return RegionMetadataRead.Unreadable("not a properties file (${load.message})")
    }
    fun text(key: String): String = properties[key] ?: throw MissingKey(key)
    fun <T> number(key: String, parse: (String) -> T): T {
        val raw = text(key)
        return try {
            parse(raw)
        } catch (e: NumberFormatException) {
            throw BadValue(key, raw)
        }
    }
    return try {
        RegionMetadataRead.Parsed(
            RegionMetadata(
                name = text(KEY_NAME),
                region = Region(
                    lat = number(KEY_LAT, { it.toDouble() }),
                    lng = number(KEY_LNG, { it.toDouble() }),
                    radiusKm = number(KEY_RADIUS_KM, { it.toInt() }),
                ),
                minZoom = number(KEY_MIN_ZOOM, { it.toDouble() }),
                maxZoom = number(KEY_MAX_ZOOM, { it.toDouble() }),
                downloadedAtEpochMillis = number(KEY_DOWNLOADED_AT, { it.toLong() }),
            ),
        )
    } catch (e: MissingKey) {
        RegionMetadataRead.Unreadable("no ${e.key}")
    } catch (e: BadValue) {
        RegionMetadataRead.Unreadable("${e.key} is not a number: '${e.raw}'")
    } catch (e: IllegalArgumentException) {
        RegionMetadataRead.Unreadable("the values do not make a region (${e.message})")
    }
}

private class MissingKey(val key: String) : Exception()

private class BadValue(val key: String, val raw: String) : Exception()

/**
 * The seven keys, shared by the reader here, Android's writer (`toBytes`, `:app`'s `map/MapLibreOfflineRegionMetadata.kt`)
 * and the iPhone's ([encodeRegionMetadata]). Unchanged from the private constants they were in `:app`.
 */
object RegionMetadataKeys {
    const val NAME = "region.name"
    const val LAT = "region.lat"
    const val LNG = "region.lng"
    const val RADIUS_KM = "region.radiusKm"
    const val MIN_ZOOM = "region.minZoom"
    const val MAX_ZOOM = "region.maxZoom"
    const val DOWNLOADED_AT = "downloadedAtEpochMillis"
}

private const val KEY_NAME = RegionMetadataKeys.NAME
private const val KEY_LAT = RegionMetadataKeys.LAT
private const val KEY_LNG = RegionMetadataKeys.LNG
private const val KEY_RADIUS_KM = RegionMetadataKeys.RADIUS_KM
private const val KEY_MIN_ZOOM = RegionMetadataKeys.MIN_ZOOM
private const val KEY_MAX_ZOOM = RegionMetadataKeys.MAX_ZOOM
private const val KEY_DOWNLOADED_AT = RegionMetadataKeys.DOWNLOADED_AT

/**
 * What loading a metadata blob as a properties file gave: its entries, or the loader's refusal (only a malformed `\uXXXX`
 * escape is refused; anything else loads, and a missing key is the reader's to name).
 */
sealed interface PropertiesLoad {
    data class Loaded(val entries: Map<String, String>) : PropertiesLoad

    data class Malformed(val message: String?) : PropertiesLoad
}

/**
 * Loads [bytes] as `java.util.Properties.load(InputStream)` does. On the JVM (Android) it **is** that call, exactly as the
 * reader made it in `:app` before it moved here (dispatch 2026-12-18-01), so what Android reads cannot change by
 * construction; on iOS it is [PropertiesText.parse], written from the same specification and checked against
 * `java.util.Properties` on every byte string in the golden files (phones' and the JVM's) and a fuzz set
 * (`OfflineRegionMetadataGoldenTest`, `PropertiesTextFuzzTest` in `:app`).
 */
expect fun loadRegionMetadataProperties(bytes: ByteArray): PropertiesLoad

/**
 * The iPhone's writer: the same seven keys and the same text `java.util.Properties.store` gives on Java 18 and later (keys
 * sorted, `\uXXXX` for anything outside printable ASCII, `\n` line ends), without `store`'s first line, a date comment the
 * reader skips. Numbers as Java prints them ([JavaNumberText]). Android does not use it: it writes with
 * `java.util.Properties`, unchanged (`toBytes` in `:app`). An iPhone pack never reaches an Android phone (MapLibre's store is
 * excluded from every backup), so this is for one format on both phones, not a contract.
 */
fun RegionMetadata.encodeRegionMetadata(): ByteArray = PropertiesText.store(
    mapOf(
        KEY_NAME to name,
        KEY_LAT to JavaNumberText.ofDouble(region.lat),
        KEY_LNG to JavaNumberText.ofDouble(region.lng),
        KEY_RADIUS_KM to region.radiusKm.toString(),
        KEY_MIN_ZOOM to JavaNumberText.ofDouble(minZoom),
        KEY_MAX_ZOOM to JavaNumberText.ofDouble(maxZoom),
        KEY_DOWNLOADED_AT to downloadedAtEpochMillis.toString(),
    ),
)
