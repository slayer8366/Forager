package com.zynergylabs.forager.app.domain.time

/** `System.nanoTime()`, exactly the call `:app` made before the next-turn code moved (dispatch 2026-12-26-01, move 2). */
actual fun monotonicNanos(): Long = System.nanoTime()
