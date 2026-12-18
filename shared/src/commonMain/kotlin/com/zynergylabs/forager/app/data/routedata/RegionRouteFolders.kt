package com.zynergylabs.forager.app.data.routedata

import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.routedata.RegionRouteData

/**
 * What the offline map repository asks of a region's trail route data (dispatch 2026-10-23-03): fetch it when the
 * region downloads, read it when the regions are listed, delete it with the region, and clear what no region owns.
 * An interface so the repository's decisions can be tested without the network or the phone's storage.
 */
interface RegionRouteFolders {
    /** Fetches and stores [region]'s routes under [regionId]. Never throws but for cancellation: every failure is a state. */
    suspend fun fetchFor(regionId: Long, region: Region): RegionRouteData

    /** [regionId]'s routes as they are on the phone now. */
    suspend fun status(regionId: Long): RegionRouteData

    /**
     * Deletes [regionId]'s routes. Throws `com.zynergylabs.forager.app.map.IOException` (on Android, `java.io.IOException`) when they could not be moved
     * out of use; they are then still whole. Every storage failure is thrown as that class, the platform's error as its cause
     * (the rule on `IOException`): anything else fails the listing, on both phones.
     */
    suspend fun delete(regionId: Long)

    /** Removes every route folder whose region is not in [keepIds] and is not being fetched. Logs; never throws. */
    suspend fun cleanOrphans(keepIds: Set<Long>)
}
