package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

/**
 * The height chart's two labels ([seaLevelLabels], dispatch 2026-10-28-13) and what [heightProfileOf] records for them
 * ([ProfileTrack]), for both phones (dispatch 2026-12-26-02, piece E). New here: in `:app` these rules are held only
 * through the screen (`HeightLabelsSeaLevelTest`, Robolectric), which stays. Every position is within 0.01 of 0,0 (the
 * owner's convention for test points).
 */
class SeaLevelLabelsCommonTest {

    /** Puts every height [offset] m higher, and keeps where it was asked. */
    private class OffsetConverter(private val offset: Double) : SeaLevelConverter {
        val asked = mutableListOf<Triple<Double, Double, Double?>>()
        override suspend fun seaLevel(lat: Double, lng: Double, rawMeters: Double?): SeaLevelHeight {
            asked += Triple(lat, lng, rawMeters)
            return if (rawMeters == null) SeaLevelHeight.NoHeight else SeaLevelHeight.Known(meters = rawMeters + offset, aboveRawMeters = offset)
        }
    }

    private fun drawn(vararg tracks: ProfileTrack) = HeightProfile.Drawn(
        segments = tracks.map { listOf(HeightSample(0.0, it.lowestMeters), HeightSample(10.0, it.highestMeters)) },
        lowestMeters = tracks.minOf { it.lowestMeters },
        highestMeters = tracks.maxOf { it.highestMeters },
        lengthMeters = 10.0,
        tracks = tracks.toList(),
    )

    private val reference = HeightReference(lat = 0.001, lng = 0.002, rawMeters = 100.0)

    @Test
    fun aRecordedTracksLabelsArePutOnSeaLevelByTheOffsetAtItsReference() = runTest {
        val converter = OffsetConverter(21.0)

        val labels = drawn(ProfileTrack(highestMeters = 155.0, lowestMeters = 100.0, reference = reference, imported = false)).seaLevelLabels(converter)

        assertEquals(ProfileLabels.Shown(highestMeters = 176.0, lowestMeters = 121.0), labels)
        assertEquals(listOf(Triple(0.001, 0.002, 100.0 as Double?)), converter.asked, "asked once, at the track's reference point")
    }

    /** The owner: "Show as the file gave them (Recommended)". An imported track is never converted. */
    @Test
    fun anImportedTracksLabelsAreAsTheFileGaveThem() = runTest {
        val converter = OffsetConverter(21.0)

        val labels = drawn(ProfileTrack(highestMeters = 155.0, lowestMeters = 100.0, reference = reference, imported = true)).seaLevelLabels(converter)

        assertEquals(ProfileLabels.Shown(highestMeters = 155.0, lowestMeters = 100.0), labels)
        assertEquals(emptyList(), converter.asked)
    }

    /** Each track by its own rule, then the highest and lowest over all of them. */
    @Test
    fun severalTracksGiveTheHighestAndLowestOverAllEachOnItsOwnFooting() = runTest {
        val labels = drawn(
            ProfileTrack(highestMeters = 150.0, lowestMeters = 120.0, reference = reference, imported = false),
            ProfileTrack(highestMeters = 160.0, lowestMeters = 130.0, reference = reference, imported = true),
        ).seaLevelLabels(OffsetConverter(21.0))

        // Recorded: 171 and 141 after the offset. Imported: 160 and 130 as given. Highest 171, lowest 130.
        assertEquals(ProfileLabels.Shown(highestMeters = 171.0, lowestMeters = 130.0), labels)
    }

    /** The owner: "Chart with no numbers (Recommended)". A phone that cannot convert shows no number, never the raw one. */
    @Test
    fun aPhoneThatCannotConvertShowsNoNumbers() = runTest {
        val recorded = ProfileTrack(highestMeters = 155.0, lowestMeters = 100.0, reference = reference, imported = false)

        assertEquals(ProfileLabels.Unsupported, drawn(recorded).seaLevelLabels(NoSeaLevelConverter))
        // The same profile with a converter that can: numbers. So the case above is the converter's doing.
        assertIs<ProfileLabels.Shown>(drawn(recorded).seaLevelLabels(OffsetConverter(0.0)))
    }

    /** Amendment 3, N8: a recorded track with no GPS height has nothing to be put on sea level by; one such track blanks the labels. */
    @Test
    fun aRecordedTrackWithNoGpsHeightMakesTheLabelsUnsupported() = runTest {
        val converter = OffsetConverter(21.0)
        val withGps = ProfileTrack(highestMeters = 155.0, lowestMeters = 100.0, reference = reference, imported = false)
        val barometerOnly = ProfileTrack(highestMeters = 140.0, lowestMeters = 110.0, reference = null, imported = false)

        assertEquals(ProfileLabels.Unsupported, drawn(withGps, barometerOnly).seaLevelLabels(converter))
        // Imported with no reference is still as the file gave it: the imported rule is read first.
        assertEquals(
            ProfileLabels.Shown(highestMeters = 140.0, lowestMeters = 110.0),
            drawn(barometerOnly.copy(imported = true)).seaLevelLabels(converter),
        )
    }

    /** What [heightProfileOf] hands the labels: each drawn track's own highest and lowest, its first point with a height, and whether it was imported. */
    @Test
    fun heightProfileOfRecordsEachDrawnTracksReferenceAndWhetherItWasImported() {
        fun walk(id: String, t0: Long, importedAt: Long?, firstHeight: Double?) = Track(
            id = id,
            name = null,
            startedAtEpochMillis = t0,
            endedAtEpochMillis = t0 + 12_000L,
            // Twelve points climbing steadily 5 m a point from 100 m; a steady climb comes through the smoothing exactly.
            points = (0 until 12).map { i ->
                TrackPoint(lat = 0.0005 * i, lng = 0.001, altitude = if (i == 0) firstHeight else 100.0 + i * 5.0, accuracyMeters = 5f, timestampEpochMillis = t0 + i * 1_000L)
            },
            importedAtEpochMillis = importedAt,
        )

        val profile = assertIs<HeightProfile.Drawn>(
            heightProfileOf(listOf(walk("imported", t0 = 100_000L, importedAt = 5L, firstHeight = 100.0), walk("recorded", t0 = 0L, importedAt = null, firstHeight = null))),
        )

        // In the order walked: the recorded one first. Its first point has no height, so its reference is the second.
        assertEquals(
            listOf(
                ProfileTrack(highestMeters = 155.0, lowestMeters = 105.0, reference = HeightReference(lat = 0.0005, lng = 0.001, rawMeters = 105.0), imported = false),
                ProfileTrack(highestMeters = 155.0, lowestMeters = 100.0, reference = HeightReference(lat = 0.0, lng = 0.001, rawMeters = 100.0), imported = true),
            ),
            profile.tracks,
        )
    }
}
