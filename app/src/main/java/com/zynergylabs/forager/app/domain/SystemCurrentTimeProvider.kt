package com.zynergylabs.forager.app.domain

/**
 * The real clock. Pure JVM — [System.currentTimeMillis] is not an Android API — so this lives in
 * `domain/` next to its interface rather than needing a `location/`-style platform module, and
 * `domain/` stays Android-free.
 */
object SystemCurrentTimeProvider : CurrentTimeProvider {
    override fun nowEpochMillis(): Long = System.currentTimeMillis()
}
