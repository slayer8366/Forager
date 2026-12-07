package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer
import java.util.SplittableRandom

/**
 * The saved-path bytes, against `java.nio.ByteBuffer`, which wrote them before [TrackPathCodec] moved to `:shared`
 * (dispatch 2026-12-07-01; the planner's ruling, Forager RECORD -2315). The bytes are a database column and travel in
 * backups, so they must not change by one bit: big-endian IEEE-754 doubles, latitude then longitude, from the raw bits
 * (`putDouble` keeps a NaN's payload).
 */
class TrackPathCodecBytesTest {

    private fun byteBuffer(path: List<LatLng>): ByteArray {
        val buffer = ByteBuffer.allocate(path.size * 16)
        path.forEach { buffer.putDouble(it.lat); buffer.putDouble(it.lng) }
        return buffer.array()
    }

    private fun paths(): List<List<LatLng>> {
        val r = SplittableRandom(0x2026_1211L)
        val specials = listOf(0.0, -0.0, Double.MIN_VALUE, Double.MAX_VALUE, Double.NaN, Double.fromBits(0x7FF0_0000_0000_0001L),
            Double.fromBits(-0x0008_0000_0000_0001L), Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 90.0, -180.0)
        return listOf(emptyList(), specials.zip(specials.reversed()) { a, b -> LatLng(a, b) }) +
            List(2_000) { List(1 + r.nextInt(200)) { LatLng(Double.fromBits(r.nextLong()), r.nextDouble(-180.0, 180.0)) } }
    }

    @Test
    fun `encode writes exactly the bytes ByteBuffer wrote, NaN payloads and signed zeros included`() {
        val all = paths()
        all.forEach { assertArrayEquals(byteBuffer(it), TrackPathCodec.encode(it)) }
        assertEquals(2_002, all.size)
    }

    @Test
    fun `decode reads back every bit ByteBuffer wrote`() {
        for (path in paths()) {
            val decoded = TrackPathCodec.decode(byteBuffer(path))
            assertEquals(path.map { it.lat.toRawBits() to it.lng.toRawBits() }, decoded.map { it.lat.toRawBits() to it.lng.toRawBits() })
        }
    }
}
