package com.zynergylabs.forager.app.domain

import java.time.Instant
import java.util.SplittableRandom
import org.junit.Assert.assertEquals
import org.junit.Test

class JavaNumberTextOracleProbe {
    private val n = (System.getProperty("probe.n") ?: "2000000").toInt()

    @Test
    fun doubles() {
        val r = SplittableRandom(7)
        var bad = 0; val first = mutableListOf<String>()
        fun check(d: Double) { val a = JavaNumberText.ofDouble(d); val e = d.toString(); if (a != e) { bad++; if (first.size < 20) first += "${java.lang.Long.toHexString(d.toRawBits())} jdk=$e ours=$a" } }
        val specials = listOf(0.0, -0.0, Double.MIN_VALUE, -Double.MIN_VALUE, Double.MAX_VALUE, java.lang.Double.MIN_NORMAL, 1.0, 0.1, 1e23, 2e23, 9.999999999999999e22, 1e7, 9999999.0, 1e-3, 9.999e-4, 4.9e-324, 1.0E-5, 2.0E-3, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)
        specials.forEach(::check)
        for (e in -1074..1023) { check(Math.scalb(1.0, e)); check(Math.nextUp(Math.scalb(1.0, e))); check(Math.nextDown(Math.scalb(1.0, e))) }
        for (p in -325..308) { val d = "1e$p".toDouble(); check(d); check(Math.nextUp(d)); check(Math.nextDown(d)); check(-d) }
        for (i in 0..100000) check(i.toDouble())
        repeat(n) { check(java.lang.Double.longBitsToDouble(r.nextLong())) }
        repeat(n) { check(r.nextDouble(-90.0, 90.0)); check(r.nextDouble(-180.0, 180.0)); check(r.nextDouble(-500.0, 9000.0)) }
        repeat(n / 10) { check(Math.round(r.nextDouble(-180.0, 180.0) * 1e7) / 1e7); check(Math.round(r.nextDouble(-500.0, 9000.0) * 10) / 10.0) }
        println("doubles bad=$bad $first")
        assertEquals(first.joinToString("\n"), 0, bad)
    }

    @Test
    fun floats() {
        val r = SplittableRandom(11)
        var bad = 0; val first = mutableListOf<String>()
        fun check(f: Float) { val a = JavaNumberText.ofFloat(f); val e = f.toString(); if (a != e) { bad++; if (first.size < 20) first += "${Integer.toHexString(f.toRawBits())} jdk=$e ours=$a" } }
        listOf(0f, -0f, Float.MIN_VALUE, Float.MAX_VALUE, java.lang.Float.MIN_NORMAL, 1f, 0.1f, 3.9f, 1e7f, 1e-3f, 56.976562f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY).forEach(::check)
        repeat(n) { check(java.lang.Float.intBitsToFloat(r.nextInt())) }
        repeat(n) { check(r.nextDouble(0.0, 100.0).toFloat()) }
        for (i in 0..1_000_000) check(i / 100f)
        // every float from 0.25 to 512, exhaustively (34.6 million)
        var b = java.lang.Float.floatToRawIntBits(0.25f)
        val end = java.lang.Float.floatToRawIntBits(512f)
        if (System.getProperty("probe.exhaustive") != null) while (b <= end) { check(java.lang.Float.intBitsToFloat(b)); b++ }
        println("floats bad=$bad $first")
        assertEquals(first.joinToString("\n"), 0, bad)
    }

    @Test
    fun instants() {
        val r = SplittableRandom(13)
        var bad = 0; val first = mutableListOf<String>()
        fun check(ms: Long) { val a = IsoInstantText.ofEpochMilli(ms); val e = Instant.ofEpochMilli(ms).toString(); if (a != e) { bad++; if (first.size < 20) first += "$ms jdk=$e ours=$a" } }
        listOf(0L, -1L, 1L, 999L, 1000L, -1000L, -1001L, Long.MIN_VALUE, Long.MAX_VALUE, 253402300799999L, 253402300800000L, -62167219200000L, -62167219200001L, -62135596800000L, -377705116800000L, -377705116800001L, -377673580800000L).forEach(::check)
        repeat(n) { check(r.nextLong()) }
        repeat(n) { check(r.nextLong(-400_000_000_000_000L, 400_000_000_000_000L)) }
        repeat(n) { check(r.nextLong(0L, 4_102_444_800_000L)) }
        println("instants bad=$bad $first")
        assertEquals(first.joinToString("\n"), 0, bad)
    }
}
