package com.zynergylabs.forager.app.domain

/** `Math.toRadians`, exactly the call `SlippyMapTile.y` made in `:app` before it moved (dispatch 2026-12-18-01, Q2). */
internal actual fun slippyMapToRadians(degrees: Double): Double = Math.toRadians(degrees)
