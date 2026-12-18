package com.zynergylabs.forager.app.domain

/**
 * Whether a downloaded region is old enough to badge as stale, per the design doc's "Freshness"
 * section: no automatic expiry or deletion (an offline map that deletes itself fails exactly when
 * there's no connectivity to recover it), just a badge past [thresholdDays] so the user knows to
 * consider refreshing it. A pure function of [createdAtEpochMillis] and [nowEpochMillis] — callers
 * supply "now" (see [CurrentTimeProvider]) rather than this reading the system clock directly, so
 * the threshold is exercisable headlessly with an injected time.
 */
fun isOfflineRegionStale(
    createdAtEpochMillis: Long,
    nowEpochMillis: Long,
    thresholdDays: Int,
): Boolean {
    val ageMillis = nowEpochMillis - createdAtEpochMillis
    // `TimeUnit.DAYS.toMillis(thresholdDays.toLong())` before this moved to `:shared` (dispatch 2026-12-18-01). The two
    // differ only where `toMillis` saturates on overflow, and an `Int` of days is at most about 1.86 x 10^17 ms, so they
    // are equal for every `Int` (`OfflineRegionStalenessMillisTest` in `:app` checks the edges against `TimeUnit`).
    return ageMillis >= thresholdDays.toLong() * MILLIS_PER_DAY
}

/**
 * The default staleness threshold, "roughly 60 days" per the design doc — "make the interval a
 * setting" is [MapPreferencesRepository.getStaleThresholdDays], not a hardcoded constant read
 * everywhere; this is only that setting's initial value.
 */
const val DEFAULT_STALE_THRESHOLD_DAYS = 60

private const val MILLIS_PER_DAY = 86_400_000L
