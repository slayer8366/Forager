package com.zynergylabs.forager.app.map

/**
 * A storage failure, the one the reconciliation's two delete helpers absorb: `java.io.IOException` on the JVM (a typealias,
 * so Android's `catch` is the same `catch` as before the reconciliation moved to `:shared`, dispatch 2026-12-18-01), and
 * the iPhone's own class there.
 *
 * **What is absorbed, on both phones.** Android's helpers catch `java.io.IOException` and every subclass (a failed rename
 * in `RegionRouteStore.delete`, a missing file): the failure is logged with its message and the listing carries on.
 * Anything else (`IllegalStateException`, `SecurityException`, an `Error`) leaves the reconciliation, and
 * `MapLibreOfflineMapRepository.listRegions` (`runCatchingCancellable`) reports a failed listing. **The rule for the
 * iPhone's stores (P3):** every storage failure of a route or drop-off store's `delete` is thrown as this class, with a
 * message saying what failed and the platform's error (an `NSError`'s exception, a Kotlin/Native file error) as its
 * cause; nothing else is wrapped. Then the iPhone carries on exactly where Android does
 * (`ReconciliationStoreFailureCommonTest`, with fake stores).
 */
expect open class IOException : Exception {
    constructor(message: String?)
    constructor(message: String?, cause: Throwable?)
}
