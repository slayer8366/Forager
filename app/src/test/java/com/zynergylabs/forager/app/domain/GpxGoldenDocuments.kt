package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.GpxDocument
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation

/**
 * The synthetic documents behind the GPX golden files for Forager-iOS (dispatch 2026-12-07-01; the owner, Forager-iOS
 * RECORD -348: "Shared writer + own printer (Recommended)"; Forager RECORD -2315: "One printer everywhere
 * (Recommended)"), and the text form of their inputs that the iPhone reads back. Every value is made by arithmetic or a
 * fixed seed below; none is a place.
 *
 * The input form, one document after another, tab-separated, a `#` line a comment:
 * - `doc <name>` starts a document; `end` closes it.
 * - `rules <rule>...` the exclusion rules, zero or more fields (always present).
 * - `track <name>` a track (absent: no track); then `trkpt <lat> <lng> <ele> <time>` for each displayed point.
 * - `record <lat> <lng> <time> <ele> <accuracy> <speed> <speedAccuracy> <kept> <excludedByRule>` for each full-record point.
 * - `wpt <lat> <lng> <ele> <time> <name> <note> <id> <trackId> <designation>` for each waypoint.
 *
 * A double is its IEEE-754 bit pattern in 16 hex digits, a float in 8, so no platform's decimal parsing matters; a time
 * is epoch milliseconds in decimal; `\N` is `null`; in text, `\\`, `\t`, `\n` and `\r` stand for a backslash, a tab, a
 * line feed and a carriage return. The encoder reads no other field, so the track's id, start and end are fixed and
 * not written.
 */
object GpxGoldenDocuments {

    fun documents(): List<Pair<String, GpxDocument>> = listOf(
        "recorded-walk" to recordedWalk(),
        "waypoints-only" to GpxDocument(track = null, waypoints = List(4) { waypoint(Random(0x2026_1207_02L + it), it) }),
        "empty" to GpxDocument(track = null, waypoints = emptyList()),
        "imported-no-full-record" to importedNoFullRecord(),
        "extremes" to extremes(),
        "phone-floats" to phoneFloats(),
        "provenance" to provenance(),
    )

    /** A seeded generator (the 64-bit LCG MgrsGoldenVectorsTest uses), so the file never depends on a library's random. */
    private class Random(private var state: Long) {
        fun unit(): Double {
            state = state * 6364136223846793005L + 1442695040888963407L
            return (state ushr 11).toDouble() / (1L shl 53).toDouble()
        }
        fun between(from: Double, to: Double): Double = from + unit() * (to - from)
        fun below(n: Int): Int = (unit() * n).toInt()
    }

    private const val BASE_TIME = 1_798_761_600_000L

    private fun recordedWalk(): GpxDocument {
        val r = Random(0x2026_1207_01L)
        val records = List(240) { i ->
            val wholeSecond = i % 5 != 3
            val time = BASE_TIME + i * 4_000L + if (wholeSecond) 0 else 1 + r.below(999)
            val point = TrackPoint(
                lat = r.between(-60.0, 60.0),
                lng = r.between(-179.0, 179.0),
                altitude = if (i % 11 == 0) null else r.between(-30.0, 3500.0),
                accuracyMeters = if (i % 13 == 0) null else r.between(0.5, 60.0).toFloat(),
                timestampEpochMillis = time,
                speedMetersPerSecond = if (i % 7 == 0) null else r.between(0.0, 3.0).toFloat(),
                speedAccuracyMetersPerSecond = if (i % 9 == 0) null else r.between(0.05, 2.0).toFloat(),
            )
            if (wholeSecond) TrackPointRecord(point, kept = true) else TrackPointRecord(point, kept = false, excludedByRule = TIMESTAMP_MILLIS_NON_ZERO_RULE)
        }
        val track = track("Ridge & \"loop\" <morning> 'two'", records.filter { it.kept }.map { it.point })
        val marks = List(6) { waypoint(Random(0x2026_1207_10L + it), it, trackId = if (it < 4) track.id else null) }
        return GpxDocument(track = track, waypoints = marks, fullRecord = records, exclusionRules = NETWORK_FIX_EXCLUSION_RULES)
    }

    private fun importedNoFullRecord(): GpxDocument {
        val r = Random(0x2026_1207_03L)
        val points = List(60) { i ->
            TrackPoint(lat = r.between(-89.0, 89.0), lng = r.between(-180.0, 180.0), altitude = if (i % 4 == 0) null else (r.below(40000) / 10.0), accuracyMeters = null, timestampEpochMillis = BASE_TIME + i * 61_000L)
        }
        return GpxDocument(track = track(null, points), waypoints = emptyList())
    }

    /** Edge values in every number field, and the ranges Android 8 to 15 print differently (the report, section 4.1). */
    private fun extremes(): GpxDocument {
        val doubles = listOf(
            0.0, -0.0, Double.MIN_VALUE, -Double.MIN_VALUE, java.lang.Double.MIN_NORMAL, Double.MAX_VALUE, -Double.MAX_VALUE,
            90.0, -90.0, 180.0, -180.0, 1e-3, 9.999999999999998e-4, 1e7, 9999999.999999998, 1.0e23, 2.0e23, 1.8014398509481984e16,
            4.4805542372976261e18, 7.680712908911659e16, 1e-300, 5e-324, 1.0 / 3.0, 2.0 / 3.0, 100.0, 1234567.0, 0.1, 0.30000000000000004,
            Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
        )
        val floats = listOf(
            0.0f, -0.0f, Float.MIN_VALUE, java.lang.Float.MIN_NORMAL, Float.MAX_VALUE, 1e-3f, 9.999999e-4f, 1e7f, 9999999f, 3.3554432e7f,
            1.72517792e8f, 1.4901161e-8f, 1.0e-9f, 1.0e-40f, 3.4e38f, 0.1f, 3.9f, 56.976562f, 47.132812f, 40.070312f,
            Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY,
        )
        val times = listOf(
            0L, -1L, 1L, 999L, 1000L, -1000L, -1001L, 253_402_300_799_999L, 253_402_300_800_000L, -62_167_219_200_000L,
            -62_167_219_200_001L, -377_705_116_800_001L, Long.MIN_VALUE, Long.MAX_VALUE,
        )
        val records = List(maxOf(doubles.size, floats.size, times.size)) { i ->
            TrackPointRecord(
                TrackPoint(
                    lat = doubles[i % doubles.size],
                    lng = doubles[(i + 7) % doubles.size],
                    altitude = doubles[(i + 13) % doubles.size],
                    accuracyMeters = floats[i % floats.size],
                    timestampEpochMillis = times[i % times.size],
                    speedMetersPerSecond = floats[(i + 5) % floats.size],
                    speedAccuracyMetersPerSecond = floats[(i + 11) % floats.size],
                ),
                kept = i % 2 == 0,
                excludedByRule = if (i % 2 == 0) null else TIMESTAMP_MILLIS_NON_ZERO_RULE,
            )
        }
        val track = track("", records.filter { it.kept }.map { it.point })
        val marks = doubles.indices.map { i ->
            Waypoint(
                id = "edge-$i", lat = doubles[i], lng = doubles[(i + 3) % doubles.size], altitude = doubles[(i + 9) % doubles.size].takeIf { i % 5 != 0 },
                name = "", note = if (i % 2 == 0) " " else "\t", createdAtEpochMillis = times[i % times.size],
            )
        }
        return GpxDocument(track = track, waypoints = marks, fullRecord = records, exclusionRules = NETWORK_FIX_EXCLUSION_RULES)
    }

    /** Accuracies, speeds and heights as a phone reports them: whole, one decimal, two, and raw floats. */
    private fun phoneFloats(): GpxDocument {
        val r = Random(0x2026_1207_04L)
        val records = List(300) { i ->
            val accuracy = when (i % 4) {
                0 -> (1 + r.below(100)).toFloat()
                1 -> (r.below(1000) / 10.0).toFloat()
                2 -> (r.below(10000) / 100f)
                else -> r.between(0.0, 100.0).toFloat()
            }
            TrackPointRecord(
                TrackPoint(
                    lat = Math.round(r.between(-80.0, 80.0) * 1e7) / 1e7,
                    lng = Math.round(r.between(-180.0, 180.0) * 1e6) / 1e6,
                    altitude = if (i % 3 == 0) r.below(30000) / 10.0 else r.between(-50.0, 4000.0),
                    accuracyMeters = accuracy,
                    timestampEpochMillis = BASE_TIME + i * 1_000L,
                    speedMetersPerSecond = (r.below(5000) / 1000f),
                    speedAccuracyMetersPerSecond = r.between(0.0, 5.0).toFloat(),
                ),
                kept = true,
            )
        }
        return GpxDocument(track = track("Phone floats", records.map { it.point }), waypoints = emptyList(), fullRecord = records, exclusionRules = NETWORK_FIX_EXCLUSION_RULES)
    }

    /** A record set aside with no rule named, two rules declared, and every character the writer escapes. */
    private fun provenance(): GpxDocument {
        val r = Random(0x2026_1207_05L)
        val records = List(12) { i ->
            val point = TrackPoint(lat = r.between(-10.0, 10.0), lng = r.between(-10.0, 10.0), altitude = null, accuracyMeters = 4.0f, timestampEpochMillis = BASE_TIME + i * 1_500L)
            when (i % 3) {
                0 -> TrackPointRecord(point, kept = true)
                1 -> TrackPointRecord(point, kept = false)
                else -> TrackPointRecord(point, kept = false, excludedByRule = "rule&<b>\"c\"'d'")
            }
        }
        val track = track("A\tB\nC\\D", records.filter { it.kept }.map { it.point })
        val mark = Waypoint(
            id = "id&<>\"'", lat = 0.5, lng = -0.5, altitude = 12.25, name = "<&>\"'", note = "line one\nline two\r\nthree",
            createdAtEpochMillis = BASE_TIME, trackId = "t&\"1\"", designation = WaypointDesignation.ORIGIN,
        )
        return GpxDocument(track = track, waypoints = listOf(mark), fullRecord = records, exclusionRules = listOf(TIMESTAMP_MILLIS_NON_ZERO_RULE, "second&rule"))
    }

    private fun track(name: String?, points: List<TrackPoint>) =
        Track(id = "golden-track", name = name, startedAtEpochMillis = BASE_TIME, endedAtEpochMillis = BASE_TIME + 1, points = points)

    private fun waypoint(r: Random, i: Int, trackId: String? = null) = Waypoint(
        id = "wp-$i", lat = r.between(-70.0, 70.0), lng = r.between(-170.0, 170.0), altitude = if (i % 3 == 2) null else r.between(0.0, 2000.0),
        name = "Mark $i", note = if (i % 2 == 0) "" else "Note $i & more", createdAtEpochMillis = BASE_TIME + i * 60_000L + (if (i % 2 == 0) 0 else 250),
        trackId = trackId, designation = WaypointDesignation.entries.getOrNull(i % 3),
    )

    // ---- The input form ----

    fun inputText(documents: List<Pair<String, GpxDocument>>): String = buildString {
        append("# GPX golden documents from Forager Android (dispatch 2026-12-07-01; RECORD -2314, -2315). Made by GpxGoldenDocuments;\n")
        append("# every value is synthetic. The expected file for each is documents/<name>.xml (GPX text). Form: see GpxGoldenDocuments.kt.\n")
        for ((name, doc) in documents) {
            line("doc", text(name))
            line("rules", *doc.exclusionRules.map(::text).toTypedArray())
            doc.track?.let { t ->
                line("track", t.name?.let(::text) ?: NULL)
                t.points.forEach { p -> line("trkpt", bits(p.lat), bits(p.lng), p.altitude?.let(::bits) ?: NULL, p.timestampEpochMillis.toString()) }
            }
            doc.fullRecord.forEach { rec ->
                val p = rec.point
                line(
                    "record", bits(p.lat), bits(p.lng), p.timestampEpochMillis.toString(), p.altitude?.let(::bits) ?: NULL,
                    p.accuracyMeters?.let(::bits) ?: NULL, p.speedMetersPerSecond?.let(::bits) ?: NULL, p.speedAccuracyMetersPerSecond?.let(::bits) ?: NULL,
                    rec.kept.toString(), rec.excludedByRule?.let(::text) ?: NULL,
                )
            }
            doc.waypoints.forEach { w ->
                line(
                    "wpt", bits(w.lat), bits(w.lng), w.altitude?.let(::bits) ?: NULL, w.createdAtEpochMillis.toString(), text(w.name), text(w.note),
                    text(w.id), w.trackId?.let(::text) ?: NULL, w.designation?.name ?: NULL,
                )
            }
            line("end")
        }
    }

    fun parseInput(input: String): List<Pair<String, GpxDocument>> {
        val out = mutableListOf<Pair<String, GpxDocument>>()
        var name = ""
        var rules = emptyList<String>()
        var trackName: String? = null
        var hasTrack = false
        val points = mutableListOf<TrackPoint>()
        val records = mutableListOf<TrackPointRecord>()
        val marks = mutableListOf<Waypoint>()
        for (raw in input.split('\n')) {
            if (raw.isEmpty() || raw.startsWith("#")) continue
            val f = raw.split('\t')
            when (f[0]) {
                "doc" -> { name = untext(f[1]); rules = emptyList(); trackName = null; hasTrack = false; points.clear(); records.clear(); marks.clear() }
                "rules" -> rules = f.drop(1).map(::untext)
                "track" -> { hasTrack = true; trackName = f[1].nullable()?.let(::untext) }
                "trkpt" -> points += TrackPoint(double(f[1]), double(f[2]), f[3].nullable()?.let(::double), null, f[4].toLong())
                "record" -> records += TrackPointRecord(
                    TrackPoint(double(f[1]), double(f[2]), f[4].nullable()?.let(::double), f[5].nullable()?.let(::float), f[3].toLong(), f[6].nullable()?.let(::float), f[7].nullable()?.let(::float)),
                    kept = f[8].toBooleanStrict(), excludedByRule = f[9].nullable()?.let(::untext),
                )
                "wpt" -> marks += Waypoint(
                    id = untext(f[7]), lat = double(f[1]), lng = double(f[2]), altitude = f[3].nullable()?.let(::double), name = untext(f[5]), note = untext(f[6]),
                    createdAtEpochMillis = f[4].toLong(), trackId = f[8].nullable()?.let(::untext), designation = f[9].nullable()?.let { WaypointDesignation.valueOf(it) },
                )
                "end" -> out += name to GpxDocument(
                    track = if (hasTrack) track(trackName, points.toList()) else null, waypoints = marks.toList(), fullRecord = records.toList(), exclusionRules = rules,
                )
                else -> throw IllegalArgumentException("unknown line: ${f[0]}")
            }
        }
        return out
    }

    private const val NULL = "\\N"

    private fun StringBuilder.line(vararg fields: String) {
        append(fields.joinToString("\t")).append('\n')
    }

    private fun bits(d: Double) = java.lang.Long.toHexString(d.toRawBits()).padStart(16, '0')
    private fun bits(f: Float) = Integer.toHexString(f.toRawBits()).padStart(8, '0')
    private fun double(hex: String) = Double.fromBits(java.lang.Long.parseUnsignedLong(hex, 16))
    private fun float(hex: String) = Float.fromBits(Integer.parseUnsignedInt(hex, 16))
    private fun String.nullable() = takeUnless { it == NULL }

    private fun text(s: String) = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r")

    private fun untext(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                append(when (s[i + 1]) { 't' -> '\t'; 'n' -> '\n'; 'r' -> '\r'; else -> s[i + 1] }); i += 2
            } else {
                append(c); i++
            }
        }
    }
}
