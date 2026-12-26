package com.zynergylabs.forager.app.domain

/** Java's rule, written out ([javaMathRoundRule]): Kotlin/Native has no `Math.round`. */
actual fun javaMathRound(x: Double): Long = javaMathRoundRule(x)
