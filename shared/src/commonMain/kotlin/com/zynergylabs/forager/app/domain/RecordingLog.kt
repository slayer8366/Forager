package com.zynergylabs.forager.app.domain

/**
 * The two log lines a [RecordingSession] writes: an information line and a warning with what was thrown. On Android
 * the service writes both under its own tag, `TrackRecordingService`, as it did before the session was shared, so
 * `adb logcat -s TrackRecordingService` reads the same lines (RECORD -2287).
 */
interface RecordingLog {
    fun info(message: String)

    fun warn(message: String, error: Throwable? = null)
}
