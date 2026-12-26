package com.zynergylabs.forager.app.junitstyle

import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.math.abs

/**
 * JUnit 4's assertion forms over `kotlin.test`, for the common copies of `:app`'s tests (dispatch 2026-12-26-01, move 2), so a
 * copy keeps each assertion exactly as `:app` wrote it (message first, a delta for doubles). Nothing here but the forms.
 */
fun assertEquals(expected: Any?, actual: Any?) = kotlin.test.assertEquals(expected, actual)

fun assertEquals(message: String?, expected: Any?, actual: Any?) = kotlin.test.assertEquals(expected, actual, message)

fun assertEquals(expected: Double, actual: Double, delta: Double) = assertEquals(null, expected, actual, delta)

fun assertEquals(message: String?, expected: Double, actual: Double, delta: Double) {
    if (expected.compareTo(actual) == 0) return
    if (!(abs(expected - actual) <= delta)) kotlin.test.fail("${message?.let { "$it " } ?: ""}expected:<$expected> but was:<$actual> (delta $delta)")
}

fun assertNotEquals(expected: Any?, actual: Any?) = kotlin.test.assertNotEquals(expected, actual)

fun assertNotEquals(message: String?, expected: Any?, actual: Any?) = kotlin.test.assertNotEquals(expected, actual, message)

fun assertTrue(condition: Boolean) = kotlin.test.assertTrue(condition)

fun assertTrue(message: String?, condition: Boolean) = kotlin.test.assertTrue(condition, message)

fun assertFalse(condition: Boolean) = kotlin.test.assertFalse(condition)

fun assertFalse(message: String?, condition: Boolean) = kotlin.test.assertFalse(condition, message)

fun assertNull(actual: Any?) = kotlin.test.assertNull(actual)

fun assertNull(message: String?, actual: Any?) = kotlin.test.assertNull(actual, message)

fun assertNotNull(actual: Any?) { kotlin.test.assertNotNull(actual) }

fun assertNotNull(message: String?, actual: Any?) { kotlin.test.assertNotNull(actual, message) }

fun assertSame(expected: Any?, actual: Any?) = kotlin.test.assertSame(expected, actual)

fun fail(message: String?): Nothing = kotlin.test.fail(message)

/**
 * `runBlocking` for the fakes these tests use, which never truly suspend: the block runs to its end on this thread, or the
 * test fails saying it suspended. Common code has no `runBlocking`.
 */
fun <T> runBlocking(block: suspend () -> T): T {
    var outcome: Result<T>? = null
    block.startCoroutine(Continuation(EmptyCoroutineContext) { outcome = it })
    return (outcome ?: kotlin.test.fail("the block suspended; these fakes never should")).getOrThrow()
}
