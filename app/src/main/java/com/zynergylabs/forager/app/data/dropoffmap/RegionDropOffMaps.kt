package com.zynergylabs.forager.app.data.dropoffmap

import com.zynergylabs.forager.app.domain.mapdata.DropOffMapPass
import com.zynergylabs.forager.app.domain.mapdata.DropOffTileCopy
import com.zynergylabs.forager.app.domain.mapdata.OfflineBasemap
import com.zynergylabs.forager.app.domain.mapdata.RegionDropOffMap
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.routedata.routeAreaFor
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

/** [RegionDropOffMaps] on the phone's own storage, fetched from the basemap's own tile address. */
class LocalRegionDropOffMaps internal constructor(
    private val store: DropOffMapStore,
    private val fetch: DropOffMapFetch,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : RegionDropOffMaps {

    /** The copy as the way-to reads it (`LayeredOfflineBasemap`). */
    val tiles: DropOffTileCopy get() = store

    /** The same rectangle MapLibre downloaded and the routes are cut to (`routeAreaFor`), so the copy covers one area. */
    override suspend fun fetchFor(regionId: Long, region: Region): DropOffMapPass = fetch.pass(regionId, routeAreaFor(region))

    override suspend fun status(regionId: Long): RegionDropOffMap = withContext(io) { store.status(regionId) }

    override suspend fun delete(regionId: Long) = withContext(io) { store.delete(regionId) }

    override suspend fun cleanOrphans(keepIds: Set<Long>) = withContext(io) { store.cleanOrphans(keepIds) }

    companion object {
        /**
         * The phone's one instance: folders under the app's own files directory, `offline_basemap/<area id>`, beside
         * `offline_routes`, which Android's backup and device transfer already exclude whole
         * (`res/xml/data_extraction_rules.xml`). Not the cache directory: Android may clear that by itself, and in the
         * field there may be no signal to fetch it back (the reason `MapLibreStorage.kt` gives for MapLibre's store).
         */
        fun create(filesDir: File, http: OkHttpClient, mapLibre: OfflineBasemap, log: (String, Throwable?) -> Unit): LocalRegionDropOffMaps {
            val store = DropOffMapStore(File(filesDir, "offline_basemap"), log)
            return LocalRegionDropOffMaps(store, DropOffMapFetch(http, store, mapLibre, log))
        }
    }
}
