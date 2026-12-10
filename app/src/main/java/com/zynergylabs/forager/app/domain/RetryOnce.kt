package com.zynergylabs.forager.app.domain

/**
 * [attempt], and on a failure [onFirstFailure] and one more [attempt] at once, never a third: the service's end of a track
 * (the planner's call, 2026-12-10, matched by the iPhone: one immediate retry, then again at each return to the foreground,
 * `TrackRecordingEndFailures`). The second attempt's result is returned.
 */
suspend fun <T> withOneRetry(attempt: suspend () -> Result<T>, onFirstFailure: (Throwable) -> Unit): Result<T> {
    val first = attempt()
    val error = first.exceptionOrNull() ?: return first
    onFirstFailure(error)
    return attempt()
}
