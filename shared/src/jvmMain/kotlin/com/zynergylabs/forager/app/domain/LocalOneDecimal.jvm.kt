package com.zynergylabs.forager.app.domain

// PLANT (A), shared-local-one-decimal-revert, never to merge: the default locale read once, at the first call.
private val firstLocale: java.util.Locale by lazy { java.util.Locale.getDefault() }

actual fun localOneDecimal(value: Double): String = String.format(firstLocale, "%.1f", value)
