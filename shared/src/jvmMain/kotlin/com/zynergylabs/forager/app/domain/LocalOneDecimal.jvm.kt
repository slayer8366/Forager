package com.zynergylabs.forager.app.domain

/**
 * Android's display formatting as it stood before this seam (`DistanceUnit.kt:74`, `:77`): `String.format` with no locale
 * argument, so the default locale is read at every call and a change of the phone's language is followed at once.
 */
actual fun localOneDecimal(value: Double): String = "%.1f".format(value)
