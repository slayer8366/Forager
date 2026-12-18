package com.zynergylabs.forager.app.map

/**
 * The iPhone's storage failure for the reconciliation's delete helpers. Its route and drop-off stores throw it for every
 * storage failure, with the platform's error as [cause] (the rule in the common declaration); [message] is what the
 * delete-failure warning names, as `java.io.IOException`'s does on Android.
 */
actual open class IOException actual constructor(message: String?, cause: Throwable?) : Exception(message, cause) {
    actual constructor(message: String?) : this(message, null)
}
