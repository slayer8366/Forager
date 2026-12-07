package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.GpxDocument
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import java.time.Instant
import java.util.UUID
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * Encodes/decodes a [GpxDocument] as GPX 1.1 XML — the standard track-interchange format, so a
 * recorded track can leave this app (into a backcountry map app, a topographic mapping app, a GPS unit) and a GPX file from elsewhere
 * can come in. Pure Kotlin, no Android imports: `javax.xml.parsers`/`org.w3c.dom` are JDK APIs, not
 * `android.*`, and Android's runtime bundles a working JAXP implementation of them the same way a
 * plain JVM does — this is genuinely headless-testable, not Android code masquerading as domain.
 *
 * Actually writing the encoded string to a file the user picks, or reading one back, is Storage
 * Access Framework work needing a document-picker UI — Phase 1c, same as track breadcrumbs and
 * waypoint markers, once there's a screen to launch it from. This class is the codec only.
 *
 * [decode] skips a `<trkpt>`/`<wpt>` missing a parseable `lat`/`lon`/`<time>` rather than failing
 * the whole document or fabricating a timestamp — [TrackPoint.timestampEpochMillis] is not
 * nullable, and a GPX file with an incomplete point is a real, if unfortunate, case an import has
 * to tolerate rather than reject outright. This is a deliberate scope line, not a silently swallowed
 * error: malformed XML itself (not a well-formed document with some incomplete points) still throws.
 * The same tolerance applies to the `forager:` extension elements below: a malformed or missing one
 * degrades to an empty [GpxDocument.fullRecord] / an ordinary waypoint with no [Waypoint.trackId] or
 * [Waypoint.designation], never a thrown exception over extension content this app itself wrote.
 *
 * ## The `forager:` extension — GPX full-record export dispatch, format B1 (owner ruling)
 *
 * In-app display always reads the filtered track ([excludeNetworkProviderFixes] at the read seam);
 * a tester's export is a different rule (owner ruling 2: the export carries the full data set) —
 * the point being that a device whose GPS clock isn't second-aligned, where the read-seam rule
 * would misfire, needs testers' raw exports to find that out. [GpxDocument.fullRecord] carries the
 * complete stored sequence with each point's kept/excluded verdict inside `<trk><extensions>`,
 * declared authoritative in-band via `authoritative="true"` on `<forager:fullRecord>` — machine
 * readable, not a comment, because a round-tripping tool could otherwise edit the rendered
 * `<trkseg>` and leave the two disagreeing with nothing to say which side is ground truth.
 * `<trkseg>` remains exactly the filtered points, precisely what the app displayed. One `forager`
 * namespace serves both `<trk>`'s full-record extension and `<wpt>`'s (coder's call, since neither
 * shares fields with the other — one XML vocabulary for one app's data is simpler than two).
 */
object GpxCodec {

    /** The writer, in `:shared` since dispatch 2026-12-07-01 so the iPhone writes the same file: [GpxEncoder.encode]. */
    fun encode(document: GpxDocument): String = GpxEncoder.encode(document)

    fun decode(xml: String): GpxDocument {
        val builder = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val root = builder.parse(xml.byteInputStream()).documentElement

        val trkElement = root.getElementsByTagName("trk").item(0) as? Element
        val track = trkElement?.let { trk ->
            val name = trk.getElementsByTagName("name").item(0)?.textContent
            val points = trk.getElementsByTagName("trkpt").let { nodeList ->
                (0 until nodeList.length).mapNotNull { i -> decodeTrackPoint(nodeList.item(i) as Element) }
            }
            Track(
                id = UUID.randomUUID().toString(),
                name = name,
                startedAtEpochMillis = points.minOfOrNull { it.timestampEpochMillis } ?: 0L,
                endedAtEpochMillis = points.maxOfOrNull { it.timestampEpochMillis },
                points = points,
            )
        }
        val fullRecordElement = trkElement?.getElementsByTagName("forager:fullRecord")?.item(0) as? Element

        val waypoints = root.getElementsByTagName("wpt").let { nodeList ->
            (0 until nodeList.length).mapNotNull { i -> decodeWaypoint(nodeList.item(i) as Element) }
        }

        return GpxDocument(
            track = track,
            waypoints = waypoints,
            fullRecord = fullRecordElement?.let { decodeFullRecord(it) }.orEmpty(),
            exclusionRules = fullRecordElement?.let { decodeExclusionRules(it) }.orEmpty(),
        )
    }

    private fun decodeFullRecord(fullRecordElement: Element): List<TrackPointRecord> {
        val pointNodes = fullRecordElement.getElementsByTagName("forager:point")
        return (0 until pointNodes.length).mapNotNull { i -> decodeFullRecordPoint(pointNodes.item(i) as Element) }
    }

    /**
     * The rule set **the file itself declares**, never the one this build applies: a file written
     * before `rule` existed decodes to an empty list, which is the honest answer to "which rules
     * produced these verdicts?" and the reason [GpxDocument.exclusionRules] does not default to
     * [NETWORK_FIX_EXCLUSION_RULES]. Space-separated, matching what [encodeFullRecord] writes.
     */
    private fun decodeExclusionRules(fullRecordElement: Element): List<String> =
        fullRecordElement.getAttribute("rule").split(' ').filter { it.isNotBlank() }

    private fun decodeFullRecordPoint(element: Element): TrackPointRecord? {
        val lat = element.getAttribute("lat").toDoubleOrNull() ?: return null
        val lng = element.getAttribute("lon").toDoubleOrNull() ?: return null
        val timestamp = element.getAttribute("timeEpochMillis").toLongOrNull() ?: return null
        val kept = element.getAttribute("kept").toBooleanVerdictOrNull() ?: return null
        return TrackPointRecord(
            point = TrackPoint(
                lat = lat,
                lng = lng,
                altitude = element.getAttribute("ele").toDoubleOrNull(),
                accuracyMeters = element.getAttribute("accuracyMeters").toFloatOrNull(),
                timestampEpochMillis = timestamp,
                speedMetersPerSecond = element.getAttribute("speedMetersPerSecond").toFloatOrNull(),
                speedAccuracyMetersPerSecond = element.getAttribute("speedAccuracyMetersPerSecond").toFloatOrNull(),
            ),
            kept = kept,
            excludedByRule = element.getAttribute("excludedByRule").ifBlank { null },
        )
    }

    private fun decodeTrackPoint(element: Element): TrackPoint? {
        val lat = element.getAttribute("lat").toDoubleOrNull() ?: return null
        val lng = element.getAttribute("lon").toDoubleOrNull() ?: return null
        val timestamp = element.firstChildTextOrNull("time")?.let { runCatching { Instant.parse(it) }.getOrNull() }
            ?: return null
        val altitude = element.firstChildTextOrNull("ele")?.toDoubleOrNull()
        return TrackPoint(
            lat = lat,
            lng = lng,
            altitude = altitude,
            accuracyMeters = null,
            timestampEpochMillis = timestamp.toEpochMilli(),
        )
    }

    private fun decodeWaypoint(element: Element): Waypoint? {
        val lat = element.getAttribute("lat").toDoubleOrNull() ?: return null
        val lng = element.getAttribute("lon").toDoubleOrNull() ?: return null
        val name = element.firstChildTextOrNull("name") ?: return null
        val timestamp = element.firstChildTextOrNull("time")?.let { runCatching { Instant.parse(it) }.getOrNull() }
        val altitude = element.firstChildTextOrNull("ele")?.toDoubleOrNull()
        val extension = element.getElementsByTagName("forager:waypoint").item(0) as? Element
        val trackId = extension?.getAttribute("trackId")?.ifBlank { null }
        val designation = extension?.getAttribute("designation")?.ifBlank { null }
            ?.let { runCatching { WaypointDesignation.valueOf(it) }.getOrNull() }
        return Waypoint(
            // A GPX file from elsewhere, or one this app wrote before the id was exported, carries
            // no id to restore — a fresh one, exactly as every decoded waypoint got before this.
            id = extension?.getAttribute("id")?.ifBlank { null } ?: UUID.randomUUID().toString(),
            lat = lat,
            lng = lng,
            altitude = altitude,
            name = name,
            note = element.firstChildTextOrNull("desc") ?: "",
            createdAtEpochMillis = timestamp?.toEpochMilli() ?: 0L,
            trackId = trackId,
            designation = designation,
        )
    }

    private fun Element.firstChildTextOrNull(tagName: String): String? =
        getElementsByTagName(tagName).item(0)?.textContent

    /** `element.getAttribute(...)` returns `""`, never `null`, when the attribute is absent — that reads as "no verdict", not "false". */
    private fun String.toBooleanVerdictOrNull(): Boolean? = when (this) {
        "true" -> true
        "false" -> false
        else -> null
    }
}
