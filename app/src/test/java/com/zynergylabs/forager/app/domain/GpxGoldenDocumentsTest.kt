package com.zynergylabs.forager.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Android's exact GPX file for a varied synthetic set, committed for Forager-iOS to compare byte for byte (dispatch
 * 2026-12-07-01; Forager-iOS RECORD -348, the owner: "Shared writer + own printer (Recommended)"; Forager RECORD -2315,
 * "One printer everywhere (Recommended)"). The inputs are at `app/src/test/resources/fixtures/gpx-golden/
 * gpx-golden-documents.tsv` (the form is in [GpxGoldenDocuments]) and each expected file at `.../documents/<name>.xml`:
 * the GPX text, under `.xml` because the repository's `.gitignore` keeps every `*.gpx` out (a real export is a trace of
 * where someone walked; these are synthetic).
 *
 * The files were first written by `GpxCodec.encode` as it stood before the writer moved to `:shared` (the move's
 * test-first commit), so the first case below, still passing after the move, is the evidence that Android's file did
 * not change. Each run writes what it computed to `app/build/gpx-golden/`.
 */
class GpxGoldenDocumentsTest {

    private val folder = "/fixtures/gpx-golden"

    private fun committed(path: String): String {
        val stream = javaClass.getResourceAsStream("$folder/$path")
            ?: throw AssertionError("the golden file $path is not committed at app/src/test/resources$folder/")
        return stream.readBytes().toString(Charsets.UTF_8)
    }

    private fun requireSame(name: String, computed: String, committed: String) {
        val out = File("build/gpx-golden/$name").apply { parentFile?.mkdirs() }
        out.writeText(computed)
        if (computed != committed) {
            val a = committed.split('\n')
            val b = computed.split('\n')
            val first = (0 until maxOf(a.size, b.size)).first { a.getOrNull(it) != b.getOrNull(it) }
            throw AssertionError("$name line ${first + 1} differs: committed '${a.getOrNull(first)}', computed '${b.getOrNull(first)}' (computed file: ${out.absolutePath})")
        }
    }

    @Test
    fun `the committed golden documents are exactly what Android writes now`() {
        val documents = GpxGoldenDocuments.documents()
        val computed = listOf("gpx-golden-documents.tsv" to GpxGoldenDocuments.inputText(documents)) +
            documents.map { (name, document) -> "documents/$name.xml" to GpxCodec.encode(document) }
        // Every computed file is written before any comparison, so one run leaves the whole set to read.
        computed.forEach { (path, text) -> File("build/gpx-golden/$path").apply { parentFile?.mkdirs() }.writeText(text) }
        computed.forEach { (path, text) -> requireSame(path, text, committed(path)) }
    }

    @Test
    fun `every committed input rebuilds a document that writes its committed file`() {
        val parsed = GpxGoldenDocuments.parseInput(committed("gpx-golden-documents.tsv"))
        assertEquals(GpxGoldenDocuments.documents().map { it.first }, parsed.map { it.first })
        for ((name, document) in parsed) {
            assertEquals("$name rebuilt from its input", committed("documents/$name.xml"), GpxCodec.encode(document))
        }
    }

    /**
     * What the set covers, each item named for what it would catch: every number field the writer prints, in the ranges
     * Android 8 to 15 print differently from JDK 21 (the report, section 4.1), the special values, both kinds of time and
     * the year edges, every character the writer escapes in every text field, and every optional part present and absent.
     */
    @Test
    fun `the documents reach every field, the special values and the ranges older Android prints differently`() {
        val docs = GpxGoldenDocuments.documents().map { it.second }
        val records = docs.flatMap { it.fullRecord }
        val trackPoints = docs.flatMap { it.track?.points.orEmpty() }
        val marks = docs.flatMap { it.waypoints }
        val floats = records.flatMap { listOfNotNull(it.point.accuracyMeters, it.point.speedMetersPerSecond, it.point.speedAccuracyMetersPerSecond) }
        val doubles = records.flatMap { listOfNotNull(it.point.lat, it.point.lng, it.point.altitude) } +
            trackPoints.flatMap { listOfNotNull(it.lat, it.lng, it.altitude) } + marks.flatMap { listOfNotNull(it.lat, it.lng, it.altitude) }
        val times = records.map { it.point.timestampEpochMillis } + trackPoints.map { it.timestampEpochMillis } + marks.map { it.createdAtEpochMillis }
        val texts = docs.flatMap { d -> listOfNotNull(d.track?.name) + d.exclusionRules + d.waypoints.flatMap { listOfNotNull(it.name, it.note, it.id, it.trackId) } + d.fullRecord.mapNotNull { it.excludedByRule } }
        val checks = linkedMapOf(
            "a float of 2^25 or more (old ART's longer form)" to floats.any { it.isFinite() && it >= 33_554_432f },
            "a non-zero float below 2^-26" to floats.any { it != 0f && it.isFinite() && kotlin.math.abs(it) < 1.4901161e-8f },
            "a subnormal float" to floats.any { it != 0f && kotlin.math.abs(it) < java.lang.Float.MIN_NORMAL },
            "a double of 2^54 or more" to doubles.any { it.isFinite() && kotlin.math.abs(it) >= 1.8014398509481984e16 },
            "a subnormal double" to doubles.any { it != 0.0 && kotlin.math.abs(it) < java.lang.Double.MIN_NORMAL },
            "NaN and both infinities, float" to (floats.any { it.isNaN() } && Float.POSITIVE_INFINITY in floats && Float.NEGATIVE_INFINITY in floats),
            "NaN and both infinities, double" to (doubles.any { it.isNaN() } && Double.POSITIVE_INFINITY in doubles && Double.NEGATIVE_INFINITY in doubles),
            "negative zero, float and double" to (floats.any { it.toRawBits() == Int.MIN_VALUE } && doubles.any { it.toRawBits() == Long.MIN_VALUE }),
            "the plain-to-scientific edges 10^-3 and 10^7" to (1e-3 in doubles && 1e7 in doubles && 1e-3f in floats && 1e7f in floats),
            "the Kotlin/Native last-digit floats" to (56.976562f in floats && 47.132812f in floats),
            "a whole-second and a millisecond time" to (times.any { it % 1000 == 0L } && times.any { it % 1000 != 0L }),
            "a year past 9999 and a year before 0000" to (times.any { it >= 253_402_300_800_000L } && times.any { it < -62_167_219_200_000L }),
            "every escaped character" to listOf("&", "<", ">", "\"", "'").all { c -> texts.any { c in it } },
            "a tab, a line feed and a carriage return in text" to listOf("\t", "\n", "\r").all { c -> texts.any { c in it } },
            "null height, accuracy, speed and speed accuracy" to (records.any { it.point.altitude == null } && records.any { it.point.accuracyMeters == null } &&
                records.any { it.point.speedMetersPerSecond == null } && records.any { it.point.speedAccuracyMetersPerSecond == null }),
            "kept, set aside with a rule, set aside with none" to (records.any { it.kept } && records.any { !it.kept && it.excludedByRule != null } && records.any { !it.kept && it.excludedByRule == null }),
            "no rules, one rule, two rules" to (docs.any { it.exclusionRules.isEmpty() } && docs.any { it.exclusionRules.size == 1 } && docs.any { it.exclusionRules.size == 2 }),
            "no track, an unnamed track, an empty name, a named one" to (docs.any { it.track == null } && docs.any { it.track != null && it.track!!.name == null } &&
                docs.any { it.track?.name == "" } && docs.any { !it.track?.name.isNullOrEmpty() }),
            "a track with no full record" to docs.any { it.track != null && it.fullRecord.isEmpty() },
            "each designation and none, a track link and none, a blank and a written note" to (
                marks.map { it.designation }.toSet().size == 3 && marks.any { it.trackId != null } && marks.any { it.trackId == null } &&
                    marks.any { it.note.isBlank() } && marks.any { it.note.isNotBlank() }),
        )
        val missing = checks.filterValues { !it }.keys
        assertTrue("the golden documents do not reach: $missing", missing.isEmpty())
        assertEquals(7, docs.size)
    }
}
