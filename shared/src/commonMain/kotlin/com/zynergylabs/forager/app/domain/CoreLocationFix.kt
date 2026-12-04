package com.zynergylabs.forager.app.domain

/**
 * The accuracy at or under which an iPhone's Core Location fix may act. The owner (Forager-iOS RECORD -249): **"20 m
 * (Recommended)"**, from the Galaxy S22's figures, a starting value: no iPhone has been measured. One named constant so a
 * measured iPhone figure can replace it. Compared with the [Float] a [LocationFix.Update] carries, as every other gate
 * here compares ([LIVE_FIX_MAX_ACCURACY_METERS]), so the rule judges the number the rest of the app will see.
 */
const val CORE_LOCATION_MAX_ACCURACY_METERS = 20f

/** What [coreLocationFixTreatment] decided for one Core Location fix: the provider it carries, and its timestamp. */
data class CoreLocationFixTreatment(val provider: FixProvider, val timestampEpochMillis: Long)

/**
 * The rule the iOS app's location adapter applies to each Core Location fix (dispatch 2026-12-03-05). Core Location says
 * nothing of a fix's source (R-1, section 3.3), so where Android asks the platform's provider, an iPhone's fix is judged
 * by its reported accuracy:
 *
 * - **At or under [CORE_LOCATION_MAX_ACCURACY_METERS]:** [FixProvider.CORE_LOCATION], which may act ([mayAct]), and the
 *   timestamp **rounded down to the whole second**. The owner (Forager-iOS RECORD -249): **"Encode like Android
 *   (Recommended)"**, so that the stored-point rule ([isNetworkProviderTimestamp], `NetworkProviderFix.kt`) means the
 *   same on both apps; and (Forager RECORD -2258) **"Round down (Recommended)"**: a stored time is never later than the
 *   fix's own, so a fix's age never reads negative from it. Without this every iPhone point would read as a network fix,
 *   since every simulated fix carries milliseconds (Forager-iOS RECORD -256).
 * - **Over it:** [FixProvider.CORE_LOCATION_COARSE], which may not act, and the milliseconds kept, so its stored point
 *   reads as a network fix and is left out, as a network fix is on Android. The owner (Forager RECORD -2258): **"A
 *   second new value (Recommended)"**. A coarse fix that lands on a whole second is kept as it is; Android has the same
 *   case for a network fix (one in 1,969 walk fixes on the S22).
 * - **Negative or NaN accuracy:** `null`, and the adapter drops the fix (the planner's call, RECORD -2258). Apple
 *   documents a negative horizontal accuracy as an invalid position, and a negative number is "at or under" any
 *   threshold, so without this an invalid fix would pass and act.
 *
 * Android never calls this; its fixes keep their platform provider ([FixProvider]).
 */
fun coreLocationFixTreatment(horizontalAccuracyMeters: Float, timestampEpochMillis: Long): CoreLocationFixTreatment? {
    if (horizontalAccuracyMeters.isNaN() || horizontalAccuracyMeters < 0f) return null
    return if (horizontalAccuracyMeters < CORE_LOCATION_MAX_ACCURACY_METERS) {
        CoreLocationFixTreatment(FixProvider.CORE_LOCATION, (timestampEpochMillis + 999L).floorDiv(1_000L) * 1_000L)
    } else {
        CoreLocationFixTreatment(FixProvider.CORE_LOCATION_COARSE, timestampEpochMillis)
    }
}
