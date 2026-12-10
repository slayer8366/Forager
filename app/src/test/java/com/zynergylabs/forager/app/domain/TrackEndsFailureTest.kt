package com.zynergylabs.forager.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** [TrackEnds]' failed ends (dispatch of 2026-12-10, the owner: "Tell me, on both phones"): what is kept to retry, and what is told once. */
class TrackEndsFailureTest {

    @Test
    fun `a failed Stop is kept to retry and told once`() {
        val ends = TrackEnds()
        ends.reportFailed("t1", stoppedAtEpochMillis = 5_000L, tellPerson = true)

        assertEquals(listOf(TrackEndFailure("t1", 5_000L)), ends.failed.value)
        val notice = ends.notice.value!!
        assertEquals("t1", notice.trackId)
        ends.acknowledgeNotice(notice.seq)
        assertNull(ends.notice.value)
        assertEquals("still kept to retry", 1, ends.failed.value.size)
    }

    @Test
    fun `a failed end after a halt is kept to retry and not told`() {
        val ends = TrackEnds()
        ends.reportFailed("t1", stoppedAtEpochMillis = 5_000L, tellPerson = false)

        assertEquals(1, ends.failed.value.size)
        assertNull(ends.notice.value)
    }

    @Test
    fun `an end stored later leaves the list, is reported as an end, and drops a notice not yet shown`() {
        val ends = TrackEnds()
        ends.reportFailed("t1", 5_000L, tellPerson = true)

        ends.reportEndedLater("t1")

        assertEquals(emptyList<TrackEndFailure>(), ends.failed.value)
        assertEquals("t1", ends.latest.value)
        assertNull(ends.notice.value)
    }

    @Test
    fun `a second failure is a new notice, and an old acknowledgement does not clear it`() {
        val ends = TrackEnds()
        ends.reportFailed("t1", 5_000L, tellPerson = true)
        val first = ends.notice.value!!.seq
        ends.acknowledgeNotice(first)
        ends.reportFailed("t2", 6_000L, tellPerson = true)
        val second = ends.notice.value!!.seq

        assertNotEquals(first, second)
        ends.acknowledgeNotice(first)
        assertEquals("t2", ends.notice.value!!.trackId)
        assertEquals(listOf("t1", "t2"), ends.failed.value.map { it.trackId })
    }
}
