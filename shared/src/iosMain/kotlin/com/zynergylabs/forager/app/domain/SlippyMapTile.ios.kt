package com.zynergylabs.forager.app.domain

/**
 * One multiplication by the JDK's own `DEGREES_TO_RADIANS` (`Math.toRadians` in Java 9 and later), as `GeoDistance` does.
 * iOS has no earlier output to match; `SlippyMapTileRadiansTest` records any difference from the JVM's tile rows.
 */
internal actual fun slippyMapToRadians(degrees: Double): Double = degrees * 0.017453292519943295
