package com.zynergylabs.forager.app.data.dropoffmap

import com.zynergylabs.forager.app.domain.mapdata.DropOffMapPass
import com.zynergylabs.forager.app.domain.mapdata.RegionDropOffMap
import com.zynergylabs.forager.app.domain.model.Region

/**
 * What the offline map repository asks of an area's drop-off map copy (dispatch 2026-11-04-09), as it asks of its routes
 * (`data/routedata/RegionRouteFolders`): run a pass, read what is held when the areas are listed, delete it with the
 * area, and clear what no area owns. An interface so the repository's decisions can be tested without the network or
 * the phone's storage.
 */
interface RegionDropOffMaps {
    /** One pass for [region], stored under [regionId]. Never throws but for cancellation: every outcome is a [DropOffMapPass]. */
    suspend fun fetchFor(regionId: Long, region: Region): DropOffMapPass

    /** What [regionId]'s copy holds now. */
    suspend fun status(regionId: Long): RegionDropOffMap

    /**
     * Deletes [regionId]'s copy. Throws `com.zynergylabs.forager.app.map.IOException` (on Android, `java.io.IOException`) when it could not be moved
     * out of use; it is then still whole. Every storage failure is thrown as that class, the platform's error as its cause
     * (the rule on `IOException`): anything else fails the listing, on both phones.
     */
    suspend fun delete(regionId: Long)

    /** Removes every area's copy that is not in [keepIds] and is not being fetched. Logs; never throws. */
    suspend fun cleanOrphans(keepIds: Set<Long>)
}

/** A build or a test that keeps no copy: nothing is held, nothing is fetched, and saying so is the pass's answer. */
object NoRegionDropOffMaps : RegionDropOffMaps {
    override suspend fun fetchFor(regionId: Long, region: Region): DropOffMapPass =
        DropOffMapPass.NotRun("this repository keeps no drop-off map copy")

    override suspend fun status(regionId: Long): RegionDropOffMap = RegionDropOffMap.NONE

    override suspend fun delete(regionId: Long) = Unit

    override suspend fun cleanOrphans(keepIds: Set<Long>) = Unit
}
