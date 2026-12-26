package com.zynergylabs.forager.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

/**
 * The class-name seam's JVM actual against what the next-turn code called in `:app` before routing move 2
 * (dispatch 2026-12-26-01): `javaClass.simpleName`, for named, nested and anonymous throwables alike.
 */
class ThrowableClassNameJvmTest {

    private class Nested : RuntimeException()

    @Test
    fun theSameTextAsJavaClassSimpleName() {
        val anonymous = object : Exception() {}
        for (e in listOf(IOException("x"), IllegalStateException(), Nested(), anonymous, Error())) {
            assertEquals(e.javaClass.simpleName, e.simpleClassName())
        }
    }
}
