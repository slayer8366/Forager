package com.zynergylabs.forager.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.util.SplittableRandom

/**
 * [IsoInstantText] against `Instant.ofEpochMilli(..).toString()`, which the GPX `<time>` elements were written with before
 * the writer moved to `:shared` (dispatch 2026-12-07-01). Every `Long` is a valid instant, so the sample spans all of it.
 */
class IsoInstantTextTest {

    @Test
    fun `every sampled moment prints as Instant toString`() {
        val wrong = mutableListOf<String>()
        var checked = 0
        fun check(ms: Long) {
            checked++
            val expected = Instant.ofEpochMilli(ms).toString()
            val actual = IsoInstantText.ofEpochMilli(ms)
            if (expected != actual && wrong.size < 10) wrong += "$ms: JDK '$expected', ours '$actual'"
        }
        val edges = listOf(
            0L, -1L, 1L, 999L, 1000L, 1001L, -999L, -1000L, -1001L, Long.MIN_VALUE, Long.MAX_VALUE,
            253_402_300_799_999L, 253_402_300_800_000L, -62_167_219_200_000L, -62_167_219_200_001L, -62_135_596_800_000L,
            -377_705_116_800_000L, -377_705_116_800_001L, -377_673_580_800_000L, 951_782_400_000L, 4_107_542_400_000L,
        )
        edges.forEach(::check)
        val r = SplittableRandom(0x2026_1209L)
        repeat(300_000) { check(r.nextLong()) }
        repeat(300_000) { check(r.nextLong(-400_000_000_000_000L, 400_000_000_000_000L)) }
        repeat(300_000) { val ms = r.nextLong(0L, 4_102_444_800_000L); check(ms); check(ms - ms % 1000) }
        assertEquals("first differences: $wrong", emptyList<String>(), wrong)
        assertEquals(edges.size + 1_200_000, checked)
    }
}
