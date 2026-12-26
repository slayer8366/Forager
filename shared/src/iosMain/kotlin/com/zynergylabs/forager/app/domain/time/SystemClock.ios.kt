package com.zynergylabs.forager.app.domain.time

import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970

/** The iPhone's clock: `NSDate()`'s seconds since 1970, in milliseconds (truncated toward zero, as the JDK's count is). */
actual fun systemCurrentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
