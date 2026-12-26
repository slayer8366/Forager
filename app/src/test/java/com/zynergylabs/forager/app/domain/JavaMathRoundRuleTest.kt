package com.zynergylabs.forager.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

/**
 * The iPhone's rounding rule against the JDK (dispatch 2026-12-26-01, routing move 2). [javaMathRoundRule] is what iOS runs in place
 * of `Math.round`; here, on the JVM in CI, every value is checked against `Math.round` itself, so a rule that only the iPhone would
 * run goes red in this repository. Seeded, so a failure repeats.
 */
class JavaMathRoundRuleTest {

    private fun check(x: Double) = assertEquals("x = $x (bits ${x.toRawBits().toULong().toString(16)})", Math.round(x), javaMathRoundRule(x))

    private fun checkWithNeighbours(x: Double) {
        check(x)
        check(Math.nextUp(x))
        check(Math.nextDown(x))
    }

    @Test
    fun everyTieAndItsNeighboursUpToAMillion() {
        for (k in -1_000_000..1_000_000) checkWithNeighbours(k + 0.5)
    }

    @Test
    fun theEdgesOfTheExactRangeAndOfLong() {
        for (edge in listOf(52, 53, 62, 63, 64).map { Math.scalb(1.0, it) }) {
            checkWithNeighbours(edge)
            checkWithNeighbours(-edge)
            checkWithNeighbours(edge - 0.5)
            checkWithNeighbours(-edge + 0.5)
        }
        for (x in listOf(0.0, -0.0, Double.MIN_VALUE, -Double.MIN_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE,
            Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NaN)) check(x)
    }

    @Test
    fun aMillionRandomBitPatterns() {
        val random = Random(20261226)
        repeat(1_000_000) { check(Double.fromBits(random.nextLong())) }
    }

    @Test
    fun aMillionRandomValuesOfEverydaySize() {
        val random = Random(2332)
        repeat(1_000_000) { check(random.nextDouble(-1e7, 1e7)) }
    }
}
