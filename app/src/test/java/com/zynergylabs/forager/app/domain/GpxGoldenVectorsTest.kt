package com.zynergylabs.forager.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Golden vectors for Forager-iOS's build of `:shared` (dispatch 2026-12-07-01; Forager RECORD -2315: "One printer
 * everywhere (Recommended)"): the number printer, the GPX time and the export file name, each input with Android's exact
 * text, committed at `app/src/test/resources/fixtures/gpx-golden/`. Inputs are bit patterns in hex (numbers) or epoch
 * milliseconds and offset seconds in decimal; every value is made by arithmetic or a fixed seed.
 *
 * The first case makes each file from the code and requires it to equal the committed one byte for byte (each run writes
 * what it computed to `app/build/gpx-golden/`); the second checks every committed row against the JDK, so the files
 * cannot drift from the oracle either.
 */
class GpxGoldenVectorsTest {

    private class Lcg(private var state: Long) {
        fun next(): Long {
            state = state * 6364136223846793005L + 1442695040888963407L
            return state
        }
        fun unit(): Double = (next() ushr 11).toDouble() / (1L shl 53).toDouble()
    }

    private data class NumberRow(val kind: String, val family: String, val bits: String)

    private fun numberRows(): List<NumberRow> {
        val rows = mutableListOf<NumberRow>()
        fun d(family: String, v: Double) { rows += NumberRow("double", family, java.lang.Long.toHexString(v.toRawBits()).padStart(16, '0')) }
        fun f(family: String, v: Float) { rows += NumberRow("float", family, Integer.toHexString(v.toRawBits()).padStart(8, '0')) }
        val r = Lcg(0x2026_1207_20L)
        listOf(0.0, -0.0, Double.MIN_VALUE, -Double.MIN_VALUE, java.lang.Double.MIN_NORMAL, Double.MAX_VALUE, -Double.MAX_VALUE,
            Double.NaN, Double.fromBits(0x7FF0_0000_0000_0001L), Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).forEach { d("special", it) }
        listOf(0f, -0f, Float.MIN_VALUE, -Float.MIN_VALUE, java.lang.Float.MIN_NORMAL, Float.MAX_VALUE, -Float.MAX_VALUE,
            Float.NaN, Float.fromBits(0x7F80_0001), Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY).forEach { f("special", it) }
        for (e in -1074..1023) { val p = Math.scalb(1.0, e); d("power-of-two", p); d("power-of-two", Math.nextUp(p)); d("power-of-two", Math.nextDown(p)) }
        for (e in -149..127) { val p = Math.scalb(1f, e); f("power-of-two", p); f("power-of-two", Math.nextUp(p)); f("power-of-two", Math.nextDown(p)) }
        for (p in -323..308) { val v = "1e$p".toDouble(); d("power-of-ten", v); d("power-of-ten", Math.nextUp(v)); d("power-of-ten", Math.nextDown(v)) }
        for (p in -45..38) { val v = "1e$p".toFloat(); f("power-of-ten", v); f("power-of-ten", Math.nextUp(v)); f("power-of-ten", Math.nextDown(v)) }
        repeat(2_000) { d("latitude", -90.0 + r.unit() * 180.0); d("longitude", -180.0 + r.unit() * 360.0) }
        repeat(1_000) { d("rounded-coordinate", Math.round((-180.0 + r.unit() * 360.0) * 1e7) / 1e7); d("height", -500.0 + r.unit() * 9500.0) }
        repeat(1_000) { d("rounded-height", Math.round((-500.0 + r.unit() * 9500.0) * 10) / 10.0) }
        repeat(2_000) { f("phone-float", (r.unit() * 100.0).toFloat()) }
        repeat(1_000) { f("phone-float", (r.next() ushr 1).rem(10_000).toFloat() / 100f) }
        listOf(56.976562f, 47.132812f, 40.070312f, 0.1f, 3.9f).forEach { f("kotlin-native-tie", it) }
        // The ranges Android 8 to 15 print differently from JDK 21 (the report, section 4.1).
        repeat(2_000) { f("older-android-large", Float.fromBits(((152 + (r.next() ushr 1).rem(38)).toInt() shl 23) or ((r.next() ushr 20).toInt() and 0x7FFFFF))) }
        repeat(500) { f("older-android-tiny", Float.fromBits(((r.next() ushr 1).rem(101)).toInt() shl 23 or ((r.next() ushr 20).toInt() and 0x7FFFFF))) }
        repeat(2_000) { d("older-android-large", Double.fromBits(((1077L + (r.next() ushr 1).rem(30)) shl 52) or ((r.next() ushr 8) and 0xFFFFFFFFFFFFFL))) }
        repeat(3_000) { d("random-bits", Double.fromBits(r.next())); f("random-bits", Float.fromBits((r.next() ushr 32).toInt())) }
        return rows
    }

    private fun numberText(row: NumberRow): String =
        if (row.kind == "double") JavaNumberText.ofDouble(Double.fromBits(java.lang.Long.parseUnsignedLong(row.bits, 16)))
        else JavaNumberText.ofFloat(Float.fromBits(Integer.parseUnsignedInt(row.bits, 16)))

    private fun instantMillis(): List<Pair<String, Long>> {
        val r = Lcg(0x2026_1207_21L)
        val edges = listOf(0L, -1L, 1L, 999L, 1000L, -1000L, -1001L, Long.MIN_VALUE, Long.MAX_VALUE, 253_402_300_799_999L, 253_402_300_800_000L,
            -62_167_219_200_000L, -62_167_219_200_001L, -377_705_116_800_000L, -377_705_116_800_001L, 951_782_400_000L)
        return edges.map { "edge" to it } +
            List(1_000) { val ms = ((r.next() ushr 1) % 4_102_444_800_000L); "walk" to if (it % 2 == 0) ms - ms % 1000 else ms } +
            List(500) { "any" to r.next() }
    }

    private val offsets = listOf(0, -43_200, -25_200, -12_600, 19_800, 20_700, 37_800, 50_400)

    private fun nameInputs(): List<Pair<Long, Int>> {
        val r = Lcg(0x2026_1207_22L)
        val edges = listOf(0L, -1L, 253_402_300_799_999L, 253_402_300_800_000L, -62_135_596_800_001L, -62_167_219_200_000L, -62_198_755_200_001L)
        return offsets.flatMap { o -> edges.map { it to o } + List(150) { ((r.next() ushr 1) % 4_102_444_800_000L) to o } }
    }

    private fun numbersFile() = buildString {
        append("# GPX number vectors from Forager Android (dispatch 2026-12-07-01; RECORD -2315). Made by GpxGoldenVectorsTest; all synthetic.\n")
        append("# Columns: kind (double or float), family, IEEE-754 bit pattern in hex, JavaNumberText's text (Java 19+'s Double/Float.toString).\n")
        append("kind\tfamily\tbits\ttext\n")
        numberRows().forEach { append("${it.kind}\t${it.family}\t${it.bits}\t${numberText(it)}\n") }
    }

    private fun instantsFile() = buildString {
        append("# GPX time vectors from Forager Android (dispatch 2026-12-07-01). Columns: family, epoch milliseconds, IsoInstantText's text\n")
        append("# (Instant.ofEpochMilli(ms).toString()).\n")
        append("family\tepoch_millis\ttext\n")
        instantMillis().forEach { (family, ms) -> append("$family\t$ms\t${IsoInstantText.ofEpochMilli(ms)}\n") }
    }

    private fun namesFile() = buildString {
        append("# GPX export file-name vectors from Forager Android (dispatch 2026-12-07-01). Columns: the track's start in epoch milliseconds,\n")
        append("# the phone zone's UTC offset at that moment in seconds, gpxExportFileName's name.\n")
        append("started_epoch_millis\toffset_seconds\tname\n")
        nameInputs().forEach { (ms, o) -> append("$ms\t$o\t${gpxExportFileName(ms) { o }}\n") }
    }

    private fun committed(name: String): String =
        (javaClass.getResourceAsStream("/fixtures/gpx-golden/$name") ?: throw AssertionError("the golden file $name is not committed at app/src/test/resources/fixtures/gpx-golden/"))
            .readBytes().toString(Charsets.UTF_8)

    private fun rows(name: String) = committed(name).split('\n').filter { it.isNotEmpty() && !it.startsWith("#") }.drop(1).map { it.split('\t') }

    @Test
    fun `the committed vectors are exactly what Android computes`() {
        val files = listOf("gpx-number-vectors.tsv" to numbersFile(), "gpx-time-vectors.tsv" to instantsFile(), "gpx-file-name-vectors.tsv" to namesFile())
        files.forEach { (name, text) -> File("build/gpx-golden/$name").apply { parentFile?.mkdirs() }.writeText(text) }
        for ((name, computed) in files) {
            val committed = committed(name)
            if (computed != committed) {
                val a = committed.split('\n')
                val b = computed.split('\n')
                val first = (0 until maxOf(a.size, b.size)).first { a.getOrNull(it) != b.getOrNull(it) }
                throw AssertionError("$name line ${first + 1} differs: committed '${a.getOrNull(first)}', computed '${b.getOrNull(first)}'")
            }
        }
    }

    @Test
    fun `every committed row matches the JDK`() {
        val wrong = mutableListOf<String>()
        val numbers = rows("gpx-number-vectors.tsv")
        for (row in numbers) {
            val jdk = if (row[0] == "double") Double.fromBits(java.lang.Long.parseUnsignedLong(row[2], 16)).toString()
            else Float.fromBits(Integer.parseUnsignedInt(row[2], 16)).toString()
            if (jdk != row[3]) wrong += "number ${row[2]}: committed '${row[3]}', JDK '$jdk'"
        }
        val times = rows("gpx-time-vectors.tsv")
        for (row in times) {
            val jdk = Instant.ofEpochMilli(row[1].toLong()).toString()
            if (jdk != row[2]) wrong += "time ${row[1]}: committed '${row[2]}', JDK '$jdk'"
        }
        val pattern = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")
        val names = rows("gpx-file-name-vectors.tsv")
        for (row in names) {
            val jdk = "forager-track-${pattern.format(Instant.ofEpochMilli(row[0].toLong()).atOffset(ZoneOffset.ofTotalSeconds(row[1].toInt())))}.gpx"
            if (jdk != row[2]) wrong += "name ${row[0]} ${row[1]}: committed '${row[2]}', JDK '$jdk'"
        }
        assertEquals("first: ${wrong.take(10)}", 0, wrong.size)
        val families = numbers.groupingBy { "${it[0]}/${it[1]}" }.eachCount()
        assertEquals(
            mapOf(
                "double/special" to 11, "float/special" to 11, "double/power-of-two" to 6_294, "float/power-of-two" to 831,
                "double/power-of-ten" to 1_896, "float/power-of-ten" to 252, "double/latitude" to 2_000, "double/longitude" to 2_000,
                "double/rounded-coordinate" to 1_000, "double/height" to 1_000, "double/rounded-height" to 1_000, "float/phone-float" to 3_000,
                "float/kotlin-native-tie" to 5, "float/older-android-large" to 2_000, "float/older-android-tiny" to 500,
                "double/older-android-large" to 2_000, "double/random-bits" to 3_000, "float/random-bits" to 3_000,
            ),
            families,
        )
        assertEquals(1_516, times.size)
        assertEquals(offsets.size * 157, names.size)
    }
}
