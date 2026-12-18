package com.zynergylabs.forager.app.map

/**
 * The failure the reconciliation's two delete helpers catch: `java.io.IOException` on the JVM (a typealias, so Android's
 * `catch` is the same `catch` as before the reconciliation moved to `:shared`, dispatch 2026-12-18-01), and an exception of
 * the iPhone's own there. Common code only catches it; it is never thrown from here.
 */
expect open class IOException : Exception
