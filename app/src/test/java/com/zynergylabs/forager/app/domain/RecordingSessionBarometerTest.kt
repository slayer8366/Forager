package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.RecordingSessionRig.Companion.keptFix
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The barometer's reading on the points [RecordingSession] writes (RECORD -864, -867; the owner, "Virtual-time tests
 * (Recommended)", RECORD -2287): each kept point carries the latest reading when it is at most
 * [PRESSURE_MAX_AGE_NANOS] old on the session's clock, and none otherwise. No test of the service checked this on a
 * written point (the design report, section 3).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecordingSessionBarometerTest {

    @Test
    fun `a fresh reading is on the written point, a stale one is not, and none before the first reading`() = runTest {
        val rig = RecordingSessionRig().also { it.launch(backgroundScope) }
        settle()
        rig.nowNanos = 10_000_000_000L
        rig.send(keptFix(1))
        settle()
        rig.pressure.emit(PressureReading(hPa = 1001.5f, elapsedRealtimeNanos = 10_000_000_000L))
        settle()
        rig.nowNanos = 12_000_000_000L // exactly 2 s: still fresh
        rig.send(keptFix(2))
        settle()
        rig.nowNanos = 12_000_000_001L // 1 ns past 2 s: stale
        rig.send(keptFix(3))
        settle()
        rig.pressure.emit(PressureReading(hPa = 999.25f, elapsedRealtimeNanos = 12_500_000_000L))
        settle()
        rig.nowNanos = 13_000_000_000L
        rig.send(keptFix(4))
        settle()
        advanceTimeBy(30_000L); settle()
        assertEquals(listOf(null, 1001.5f, null, 999.25f), rig.writes.single().map { it.pressureHpa })
    }

    @Test
    fun `no barometer is said once, and the points are written with no pressure`() = runTest {
        val rig = RecordingSessionRig().also { it.launch(backgroundScope) }
        settle()
        rig.pressure.emit(null)
        settle()
        (1..2).forEach { rig.send(keptFix(it)) }
        settle()
        advanceTimeBy(30_000L); settle()
        assertEquals(listOf("No barometer on this phone; track '${RecordingSessionRig.TRACK_ID}' reads its heights from smoothed GPS."), rig.infos)
        assertEquals(listOf(null, null), rig.writes.single().map { it.pressureHpa })
    }
}
