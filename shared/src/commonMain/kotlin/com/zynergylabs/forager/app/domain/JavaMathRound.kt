package com.zynergylabs.forager.app.domain

import kotlin.math.floor

/**
 * `Math.round(Double)` (dispatch 2026-12-26-01, routing move 2): the closest `Long`, a tie going toward positive infinity,
 * NaN giving 0, and values past the `Long` range saturating at its ends. On the JVM (Android) it is `Math.round` itself, the call
 * the next-turn log made in `:app`; on iOS it is [javaMathRoundRule].
 */
expect fun javaMathRound(x: Double): Long

/**
 * Java's rule for `Math.round(Double)`, written out for platforms without it, and exact: below 2^52 in size `x - floor(x)` is exact,
 * so the tie test against 0.5 sees the true fraction (where `floor(x + 0.5)` would round 0.49999999999999994 up). `:app`'s
 * `JavaMathRoundRuleTest` compares it with the JDK's `Math.round` in CI.
 */
fun javaMathRoundRule(x: Double): Long {
    if (x.isNaN()) return 0L
    if (x >= TWO_POW_63) return Long.MAX_VALUE
    if (x <= -TWO_POW_63) return Long.MIN_VALUE
    if (x >= TWO_POW_52 || x <= -TWO_POW_52) return x.toLong() // already a whole number
    val down = floor(x)
    return if (x - down >= 0.5) down.toLong() + 1 else down.toLong()
}

private const val TWO_POW_52 = 4_503_599_627_370_496.0
private const val TWO_POW_63 = 9_223_372_036_854_775_808.0
