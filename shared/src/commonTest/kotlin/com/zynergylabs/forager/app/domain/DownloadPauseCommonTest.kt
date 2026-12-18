package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The pause rule both phones apply to a download that reports an error (dispatch 2026-12-18-01): the common copy of
 * `:app`'s `DownloadPauseTest`, but for its MapLibre-reason case, which stays in `:app` with Android's reason names.
 */
class DownloadPauseCommonTest {

    @Test
    fun thePauseLimitIsTheOwnersFiveMinutes() {
        assertEquals(300_000L, DOWNLOAD_PAUSE_LIMIT_MS)
    }

    @Test
    fun aConnectionOrServerErrorPausesTheDownloadTimedFromTheFirstError() {
        val pause = DownloadPause()
        assertEquals(DownloadPauseDecision.Paused(giveUpAtMs = 301_000), pause.onError(DownloadErrorKind.Pausable, 40, 1_000))
        assertTrue(pause.isPaused)
        assertEquals(DownloadPauseDecision.StillPaused, pause.onError(DownloadErrorKind.Pausable, 40, 60_000))
        assertFalse(pause.giveUpDue(300_999), "due before 5 minutes")
        assertTrue(pause.giveUpDue(301_000), "due at 5 minutes from the first error")
    }

    @Test
    fun progressEndsThePauseAndALaterLossStartsANewOne() {
        val pause = DownloadPause()
        pause.onError(DownloadErrorKind.Pausable, 40, 1_000)
        assertFalse(pause.onProgress(40), "no new resource is not progress")
        assertTrue(pause.onProgress(41))
        assertFalse(pause.isPaused)
        assertFalse(pause.giveUpDue(400_000))
        assertEquals(DownloadPauseDecision.Paused(giveUpAtMs = 800_000), pause.onError(DownloadErrorKind.Pausable, 90, 500_000))
    }

    @Test
    fun anyOtherErrorFailsTheDownloadAtOnce() {
        val pause = DownloadPause()
        assertEquals(DownloadPauseDecision.Fail, pause.onError(DownloadErrorKind.Final, 0, 0))
        pause.onError(DownloadErrorKind.Pausable, 5, 0)
        assertEquals(DownloadPauseDecision.Fail, pause.onError(DownloadErrorKind.Final, 5, 1_000), "a 404 while paused still fails")
    }
}
