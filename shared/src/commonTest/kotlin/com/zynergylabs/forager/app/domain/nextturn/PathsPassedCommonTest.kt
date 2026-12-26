package com.zynergylabs.forager.app.domain.nextturn

import com.zynergylabs.forager.app.junitstyle.*

import kotlin.test.Test

/**
 * Which ways count as paths passed for "take the second left" (Amendment 1, B5): the owner, "Walkable ways only
 * (Recommended)"; the planner's reading of the tags. The values are the route data's own (`lookups.dat`'s `highway`).
 */
class PathsPassedCommonTest {

    @Test
    fun b5DrivewaysAndEveryOtherServiceWayMotorwaysMotorwaySlipsAndTrunkRoadsAreNotPaths() {
        for (highway in listOf("service", "motorway", "motorway_link", "trunk", "trunk_link")) {
            assertFalse(highway, countsAsPath(mapOf("highway" to highway)))
        }
        assertFalse("a driveway, by its highway tag", countsAsPath(mapOf("highway" to "service", "service" to "driveway", "access" to "private")))
        assertFalse("a parking aisle", countsAsPath(mapOf("highway" to "service", "service" to "parking_aisle")))
    }

    @Test
    fun b5FootpathsTrailsTracksAndStreetsArePathsAndSoIsEveryOtherWayTheDataKnows() {
        val paths = listOf(
            "footway", "path", "track", "bridleway", "steps", "pedestrian", "cycleway", "living_street", "residential",
            "unclassified", "tertiary", "tertiary_link", "secondary", "secondary_link", "primary", "primary_link",
        )
        for (highway in paths) assertTrue(highway, countsAsPath(mapOf("highway" to highway)))
        assertTrue("private access does not make a footway any less a path", countsAsPath(mapOf("highway" to "footway", "access" to "private")))
        assertTrue("a way with no highway tag", countsAsPath(emptyMap()))
    }
}
