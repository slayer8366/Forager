package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Region
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * [isCoordinateWithinRegionTiles] for both phones (dispatch 2026-12-26-02, piece C; the planner's ruling that it moves
 * with the entries' offline-region rule). The seven cases of `:app`'s `OfflineTileMembershipTest`, with the places moved
 * to within 0.01 of 0,0 (the owner's convention for test points), or onto the equator at the antimeridian as earlier
 * common tests do (`OfflineTileEstimateCommonTest`). Where a 1 km area's box (about 0.009° each way) is narrower than one
 * zoom-15 tile (about 0.011°), the "just outside" case is asked at zoom 18 (tiles about 0.0014°), so it can fail.
 */
class OfflineTileMembershipCommonTest {

    private val nearZero = Region(lat = 0.001, lng = 0.002, radiusKm = 1)
    private val onTheAntimeridian = Region(lat = 0.0, lng = 179.99, radiusKm = 20)

    @Test
    fun aRegionsOwnCentrePointIsWithinItsOwnTileFootprint() {
        assertTrue(isCoordinateWithinRegionTiles(LatLng(0.001, 0.002), nearZero, zoom = 15))
    }

    @Test
    fun aPointWellInsideTheRadiusIsWithinTheFootprint() {
        // About 0.5 km from the centre of a 1 km area.
        assertTrue(isCoordinateWithinRegionTiles(LatLng(0.004, 0.006), nearZero, zoom = 15))
    }

    @Test
    fun aPointFarOutsideTheRegionIsNotWithinItsFootprint() {
        // Half the world away, on the equator at the antimeridian.
        assertFalse(isCoordinateWithinRegionTiles(LatLng(0.0, 179.99), nearZero, zoom = 15))
    }

    @Test
    fun aPointJustOutsideOneRegionsFootprintIsStillExcludedNotTriviallyTrue() {
        val tinyRegion = Region(lat = 0.0, lng = 0.0, radiusKm = 1)
        // The box reaches about 0.00899° east; at zoom 18 its last column ends at about 0.00961°, and 0.0099 is in the next.
        assertTrue(isCoordinateWithinRegionTiles(LatLng(0.0, 0.009), tinyRegion, zoom = 18), "positive control: just inside")
        assertFalse(isCoordinateWithinRegionTiles(LatLng(0.0, 0.0099), tinyRegion, zoom = 18))
    }

    @Test
    fun aRegionCrossingTheAntimeridianStillIncludesAPointJustPast180Degrees() {
        assertTrue(isCoordinateWithinRegionTiles(LatLng(0.0, -179.95), onTheAntimeridian, zoom = 12))
    }

    @Test
    fun aRegionCrossingTheAntimeridianExcludesAPointOnTheOppositeSideOfTheGlobe() {
        assertFalse(isCoordinateWithinRegionTiles(LatLng(0.0, 0.0), onTheAntimeridian, zoom = 12))
    }

    @Test
    fun membershipAtACoarserZoomIsAtLeastAsInclusiveAsAtAFinerZoom() {
        val nearEdge = LatLng(0.001, 0.011)

        val fine = isCoordinateWithinRegionTiles(nearEdge, nearZero, zoom = 15)
        val coarse = isCoordinateWithinRegionTiles(nearEdge, nearZero, zoom = 10)

        assertTrue(!fine || coarse)
    }
}
