package com.zynergylabs.forager.app.domain.time

/** `System.currentTimeMillis()`, the call the journal's use cases default to in `:app` today. */
actual fun systemCurrentTimeMillis(): Long = System.currentTimeMillis()
