package com.zynergylabs.forager.app.domain.routing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The common copy of `:app`'s `TrailRouteFailureTest` (dispatch 2026-12-26-01, move 1): the square-with-no-file mark is kept. */
class TrailRouteFailureCommonTest {

    @Test
    fun aSquareWithNoRouteFileIsNotEqualToAnEndFarFromATrail() {
        assertNotEquals<TrailRouteFailure>(TrailRouteFailure.EndOutsideData(RouteEnd.END), TrailRouteFailure.EndOutsideData(RouteEnd.END, squareHasNoFile = true))
        assertEquals(TrailRouteFailure.EndOutsideData(RouteEnd.END, squareHasNoFile = true), TrailRouteFailure.EndOutsideData(RouteEnd.END, squareHasNoFile = true))
        assertEquals(false, TrailRouteFailure.EndOutsideData(RouteEnd.START).squareHasNoFile, "unmarked by default")
    }

    @Test
    fun copyKeepsTheMarkAndToStringShowsIt() {
        val marked = TrailRouteFailure.EndOutsideData(RouteEnd.START, squareHasNoFile = true)
        assertTrue(marked.copy(end = RouteEnd.END).squareHasNoFile, "copy keeps it")
        assertTrue("squareHasNoFile=true" in marked.toString(), "toString shows it: $marked")
    }

    @Test
    fun aRouteHasOneHeightForEachPoint() {
        val route = TrailRoute(points = listOf(com.zynergylabs.forager.app.domain.model.LatLng(0.001, 0.001), com.zynergylabs.forager.app.domain.model.LatLng(0.002, 0.002)), lengthMetres = 157)
        assertEquals(listOf<Double?>(null, null), route.heightsMetres)
        val thrown = runCatching { TrailRoute(route.points, 157, heightsMetres = listOf(1.0)) }.exceptionOrNull()
        assertTrue(thrown is IllegalArgumentException, "a route whose heights do not match its points is refused: $thrown")
    }
}
