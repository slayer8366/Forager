package com.zynergylabs.forager.app.data.routedata

import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.routedata.RegionRouteData
import com.zynergylabs.forager.app.domain.routedata.RouteDataMissingReason
import com.zynergylabs.forager.app.domain.routedata.routeAreaFor
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [RegionRouteFolders] on the phone's own storage, fetched from the Worker with [client]. */
class LocalRegionRouteFolders internal constructor(
    private val store: RegionRouteStore,
    private val client: RouteAreaClient,
    private val appKey: String,
    private val log: (String, Throwable?) -> Unit,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : RegionRouteFolders {

    override suspend fun fetchFor(regionId: Long, region: Region): RegionRouteData = withContext(io) {
        // One writer per region folder (Sorrel's review of #383, M1): a second fetch for a region already being
        // fetched answers Fetching and touches nothing, the running fetch's `.partial` included.
        val partial = try {
            store.beginFetch(regionId)
        } catch (e: IOException) {
            store.endFetch(regionId)
            log("Couldn't set up the route folder for region $regionId.", e)
            return@withContext RegionRouteData.Missing(RouteDataMissingReason.STORAGE)
        }
        if (partial == null) {
            log("Routes for region $regionId are already being fetched; not fetched again.", null)
            return@withContext RegionRouteData.Fetching
        }
        val failed: RegionRouteData? = try {
            val record = fetchRouteArea(client, appKey, routeAreaFor(region), partial, regionId, log)
            store.commit(regionId, partial, record)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            // The phone could not write or move the folder. Nothing is recorded, so the next listing reads the
            // region as never fetched; this answer says why, for the download that is finishing now.
            log("Couldn't store the routes for region $regionId.", e)
            RegionRouteData.Missing(RouteDataMissingReason.STORAGE)
        } catch (e: Exception) {
            // Whatever it is, it must not undo the map download that already finished (dispatch: "a network or
            // other error leaves the map download intact").
            log("Fetching the routes for region $regionId failed unexpectedly.", e)
            RegionRouteData.Missing(RouteDataMissingReason.INTERNAL_ERROR)
        } finally {
            store.endFetch(regionId)
        }
        // Read after the fetch has ended, so the answer is what was stored, not "still fetching".
        failed ?: store.status(regionId)
    }

    override suspend fun status(regionId: Long): RegionRouteData = withContext(io) { store.status(regionId) }

    override suspend fun delete(regionId: Long) = withContext(io) { store.delete(regionId) }

    override suspend fun cleanOrphans(keepIds: Set<Long>) = withContext(io) { store.cleanOrphans(keepIds) }

    companion object {
        /**
         * The phone's one instance: folders under the app's own files directory, `offline_routes/<region id>`, which
         * Android's backup and device transfer already exclude whole (`res/xml/data_extraction_rules.xml`).
         */
        fun create(filesDir: File, http: okhttp3.OkHttpClient, appKey: String, log: (String, Throwable?) -> Unit): LocalRegionRouteFolders =
            LocalRegionRouteFolders(
                store = RegionRouteStore(File(filesDir, "offline_routes"), log),
                client = RouteAreaClient(http, RouteAreaClient.ROUTING_BASE_URL, appKey),
                appKey = appKey,
                log = log,
            )
    }
}
