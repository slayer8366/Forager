package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.GeoBoundingBox
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.RecordPoint
import com.zynergylabs.forager.app.domain.model.RecordPolyline
import com.zynergylabs.forager.app.domain.model.RecordRegion
import com.zynergylabs.forager.app.domain.model.Region
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The entry map's opening frame ([entryMapFrame]) and [CartographyEntryMapData]'s own emptiness and framing rules, for
 * both phones (dispatch 2026-12-26-02, piece E). The six cases of `:app`'s `EntryMapFrameTest` and the four of
 * `CartographyEntryMapDataTest`, with every position moved to within 0.01 of 0,0 (the owner's convention for test
 * points): the bounds of the kept tracks' points, finds, located photos and waypoints, with 48 dp of padding, zoomed no
 * closer than 17; all of them at one place opens at zoom 16; kept offline regions never count; nothing to frame is `null`.
 */
class EntryMapFrameCommonTest {

    private fun data(
        tracks: List<RecordPolyline> = emptyList(),
        finds: List<RecordPoint> = emptyList(),
        waypoints: List<RecordPoint> = emptyList(),
        photos: List<RecordPoint> = emptyList(),
        regions: List<RecordRegion> = emptyList(),
    ) = CartographyEntryMapData(tracks, finds, waypoints, photos, regions)

    /** A region whose centre is outside every frame below, so a frame that counted it would differ. */
    private val farRegion = RecordRegion("region-1", Region(lat = 0.0099, lng = -0.0099, radiusKm = 20))

    @Test
    fun tracksOnlyFitTheBoundsOfEveryTrackPointAt48DpAndAZoomCapOf17() {
        val frame = entryMapFrame(
            data(
                tracks = listOf(
                    RecordPolyline("t1", listOf(LatLng(0.0020, 0.0040), LatLng(0.0023, 0.0044))),
                    RecordPolyline("t2", listOf(LatLng(0.0018, 0.0038), LatLng(0.0021, 0.0041))),
                ),
            ),
        )

        assertEquals(
            EntryMapFrame.Fit(GeoBoundingBox(north = 0.0023, south = 0.0018, east = 0.0044, west = 0.0038), paddingDp = 48, maxZoom = 17.0),
            frame,
        )
    }

    @Test
    fun mixedKindsFitTracksFindsWaypointsAndLocatedPhotosTogether() {
        val frame = entryMapFrame(
            data(
                tracks = listOf(RecordPolyline("t1", listOf(LatLng(0.0040, 0.0032), LatLng(0.0041, 0.0031)))),
                finds = listOf(RecordPoint("f1", LatLng(0.0048, 0.0027))),
                waypoints = listOf(RecordPoint("w1", LatLng(0.0037, 0.0042))),
                photos = listOf(RecordPoint("p1", LatLng(0.0044, 0.0018))),
            ),
        )

        assertEquals(EntryMapFrame.Fit(GeoBoundingBox(north = 0.0048, south = 0.0037, east = 0.0042, west = 0.0018)), frame)
    }

    @Test
    fun aSinglePointOpensCentredOnItAtZoom16AndSoDoSeveralAtTheSamePlace() {
        val at = LatLng(0.0051, 0.0029)

        assertEquals(EntryMapFrame.SinglePoint(at, zoom = 16.0), entryMapFrame(data(finds = listOf(RecordPoint("f1", at)))))
        assertEquals(
            EntryMapFrame.SinglePoint(at, zoom = 16.0),
            entryMapFrame(data(finds = listOf(RecordPoint("f1", at)), photos = listOf(RecordPoint("p1", at)), waypoints = listOf(RecordPoint("w1", at)))),
        )
    }

    /** A regions-only entry has nothing to frame; the same regions with one waypoint do frame, so this cannot pass on a function that frames nothing. */
    @Test
    fun regionsOnlyFrameNothingAndTheSameRegionsWithAWaypointFrameTheWaypoint() {
        assertNull(entryMapFrame(data(regions = listOf(farRegion))))

        val waypoint = LatLng(0.004, 0.004)
        assertEquals(
            EntryMapFrame.SinglePoint(waypoint),
            entryMapFrame(data(waypoints = listOf(RecordPoint("w1", waypoint)), regions = listOf(farRegion))),
        )
    }

    @Test
    fun regionsPlusAFindFrameTheFindAloneTheRegionIgnored() {
        val find = LatLng(0.0051, 0.0029)

        assertEquals(EntryMapFrame.SinglePoint(find), entryMapFrame(data(finds = listOf(RecordPoint("f1", find)), regions = listOf(farRegion))))
        assertEquals(
            EntryMapFrame.Fit(GeoBoundingBox(north = 0.0052, south = 0.0051, east = 0.0030, west = 0.0029)),
            entryMapFrame(
                data(finds = listOf(RecordPoint("f1", find), RecordPoint("f2", LatLng(0.0052, 0.0030))), regions = listOf(farRegion)),
            ),
        )
    }

    /** Nothing to frame is no map at all; the positive half is one located photo. */
    @Test
    fun nothingKeptFramesNothingAndAnEmptyTrackAddsNothingWhileOneLocatedPhotoFramesIt() {
        assertNull(entryMapFrame(data()))
        assertNull(entryMapFrame(data(tracks = listOf(RecordPolyline("t1", emptyList())))))

        val photo = LatLng(0.0, 0.0011)
        assertEquals(EntryMapFrame.SinglePoint(photo), entryMapFrame(data(photos = listOf(RecordPoint("p1", photo)))))
    }

    // CartographyEntryMapData's own properties (plate pulse, the owner's rulings on items 4 and 6).

    private val region = Region(lat = 0.006, lng = -0.0019375, radiusKm = 10)
    private val somewhere = LatLng(0.005, -0.0009375)

    @Test
    fun aPolylineWithNoPointsIsNotContent() {
        // The shape a kept track takes once every stored point was excluded at the read seam.
        assertTrue(data(tracks = listOf(RecordPolyline("track-0", emptyList()))).isEmpty, "an empty polyline must not count as something to draw")
    }

    @Test
    fun aKeptOfflineRegionAloneIsNotGeoreferencedContent() {
        assertTrue(data(regions = listOf(RecordRegion("0", region))).isEmpty, "a green circle with nothing in it is not a day (owner ruling, item 4)")
    }

    @Test
    fun oneResolvedPointOfAnyKindIsContent() {
        assertFalse(data(tracks = listOf(RecordPolyline("track-0", listOf(somewhere)))).isEmpty)
        assertFalse(data(finds = listOf(RecordPoint("find-0", somewhere))).isEmpty)
        assertFalse(data(waypoints = listOf(RecordPoint("waypoint-0", somewhere))).isEmpty)
        assertFalse(data(photos = listOf(RecordPoint("photo-0", somewhere))).isEmpty)
    }

    @Test
    fun drawablePointsExcludeRegionCentresWhileTheCamerasOwnPointSetStillIncludesThem() {
        val data = data(waypoints = listOf(RecordPoint("waypoint-0", somewhere)), regions = listOf(RecordRegion("0", region)))

        assertEquals(listOf(somewhere), data.drawablePoints)
        assertEquals(listOf(somewhere, LatLng(region.lat, region.lng)), data.allPoints)
    }
}
