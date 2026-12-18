package com.zynergylabs.forager.app.map

/** What [MapLibreOfflineMapRepository.listRegions] makes of `OfflineManager`'s `onList` payload: a null list is a failed read, never an empty one. */
internal fun <T> regionListOrFailure(read: List<T>?): List<T> =
    read ?: throw java.io.IOException("listOfflineRegions returned no list.")
