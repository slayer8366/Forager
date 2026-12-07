package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng

/**
 * The bytes of a saved track path: for each point, its latitude then its longitude, each as a big-endian
 * IEEE 754 double. Sixteen bytes a point, no header, no count (the length is the count), so an empty path is
 * zero bytes. F3, dispatch 2026-09-28-195, item 1.
 *
 * **Why raw doubles and not an encoded polyline.** The dispatch allows either. An encoded polyline rounds each
 * coordinate to 5 or 6 decimal places, so the line an entry draws after its track is deleted would differ,
 * slightly, from the line it drew the day before: a saved path that does not equal the path it saved. Raw
 * doubles round-trip bit for bit, and sixteen bytes a point is the figure the kept-track-path pulse priced
 * for this design (`docs/audits/2026-09-29-kept-track-path-pulse.md`, option O2). The cost is size: a polyline
 * is roughly a third of it, which matters only if paths grow far beyond a walk's worth of points.
 *
 * Pure Kotlin: no Android, no Room. The database column is a BLOB holding exactly these bytes.
 *
 * In common code since dispatch 2026-12-07-01 (the planner's ruling, RECORD -2315), so the iPhone writes the same column:
 * the bytes are written and read by hand from each double's raw bits, most significant byte first, as
 * `java.nio.ByteBuffer.putDouble`/`getDouble` did before (`TrackPathCodecBytesTest` holds them equal).
 */
object TrackPathCodec {
    private const val BYTES_PER_POINT = 16

    fun encode(path: List<LatLng>): ByteArray {
        val bytes = ByteArray(path.size * BYTES_PER_POINT)
        var at = 0
        for (point in path) {
            at = putDouble(bytes, at, point.lat)
            at = putDouble(bytes, at, point.lng)
        }
        return bytes
    }

    /**
     * Throws [IllegalArgumentException] when [bytes] is not a whole number of points. A truncated blob is
     * refused rather than read as a shorter path: a line that silently loses its tail would look like a
     * complete track that stopped early.
     */
    fun decode(bytes: ByteArray): List<LatLng> {
        require(bytes.size % BYTES_PER_POINT == 0) {
            "a saved track path is a whole number of $BYTES_PER_POINT-byte points; got ${bytes.size} bytes"
        }
        return List(bytes.size / BYTES_PER_POINT) { LatLng(getDouble(bytes, it * BYTES_PER_POINT), getDouble(bytes, it * BYTES_PER_POINT + 8)) }
    }

    private fun putDouble(bytes: ByteArray, at: Int, value: Double): Int {
        val bits = value.toRawBits()
        for (i in 0 until 8) bytes[at + i] = (bits ushr (8 * i)).toByte() // PLANT: little-endian (shared-gpx-delete-revert)
        return at + 8
    }

    private fun getDouble(bytes: ByteArray, at: Int): Double {
        var bits = 0L
        for (i in 7 downTo 0) bits = (bits shl 8) or (bytes[at + i].toLong() and 0xFF) // PLANT: little-endian
        return Double.fromBits(bits)
    }
}
