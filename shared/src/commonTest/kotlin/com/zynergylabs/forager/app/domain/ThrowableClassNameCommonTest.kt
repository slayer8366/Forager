package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The class-name seam (dispatch 2026-12-26-01, routing move 2): a named throwable gives its simple name on every platform, the
 * text the next-turn log and its reasons carry. Where the platforms can differ (an anonymous class) is in the iOS actual's comment.
 */
class ThrowableClassNameCommonTest {

    private class RouteDataGone : Exception("gone")

    @Test
    fun aNamedThrowableGivesItsSimpleName() {
        assertEquals("RouteDataGone", RouteDataGone().simpleClassName())
        assertEquals("IllegalStateException", IllegalStateException("x").simpleClassName())
        assertEquals("IOException", com.zynergylabs.forager.app.map.IOException("x").simpleClassName())
    }
}
