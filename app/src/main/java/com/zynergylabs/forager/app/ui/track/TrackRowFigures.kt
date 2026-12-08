package com.zynergylabs.forager.app.ui.track

import com.zynergylabs.forager.app.domain.ComputeTrackStatisticsUseCase
import com.zynergylabs.forager.app.domain.model.DistanceUnit
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackStatistics
import com.zynergylabs.forager.app.domain.model.formatDistanceMeters
import com.zynergylabs.forager.app.domain.model.formatTimeSpan
import com.zynergylabs.forager.app.domain.networkFixExclusionNote
import com.zynergylabs.forager.app.ui.format.displayDateTime

/**
 * A track's Distance and Time as the details sheet's tiles print them ("6.2 km", "2 h 10 min"; "No times in file" for an
 * import without times), from [stats]. One function for the row and the tiles (`trackSheetTiles`), so the two cannot differ
 * (dispatch 2026-12-06-02).
 */
internal fun trackDistanceAndTime(track: Track, stats: TrackStatistics, distanceUnit: DistanceUnit): Pair<String, String> =
    formatDistanceMeters(stats.distanceMeters, distanceUnit) to
        if (track.importedWithoutTimes) NO_TIMES_IN_FILE else formatTimeSpan(stats.durationMillis)

/**
 * Records' row second line (dispatch 2026-12-06-02). The owner, Forager-iOS RECORD -338: **"Distance + time, both"**, in place
 * of "N points"; RECORD -2309: a recording row **"Just 'recording'"**, figures after the track ends.
 *
 * - A track still recording reads [RECORDING_ROW_LINE] alone. Records' list is not re-read while a walk records, so any figure
 *   on that row would be the last read's, shown as current.
 * - A finished track reads "1.0 km · 2 h 10 min", in the units set; when the read seam left out most or all of it as network
 *   fixes, the note follows ("· 19 more not shown (network fixes)"), or stands alone when nothing is left (timestamp-filter
 *   dispatch, Item 3), so a short or empty track is never a silent one.
 * - An imported track says so first, then the date it carries (plan T16, -636), then the same body.
 * - Inside each figure the spaces are no-break spaces, so a narrow row wraps between figures, never between "6.2" and "km"
 *   (independent review S5). The tiles keep ordinary spaces: they do not wrap.
 */
internal fun trackSubtitle(track: Track, is24HourClock: Boolean, distanceUnit: DistanceUnit): String {
    val imported = track.importedAtEpochMillis != null
    if (!imported && track.endedAtEpochMillis == null) return RECORDING_ROW_LINE
    val note = networkFixExclusionNote(track)
    val body = if (note != null && track.points.isEmpty()) {
        note
    } else {
        val (distance, time) = trackDistanceAndTime(track, ComputeTrackStatisticsUseCase()(track.points), distanceUnit)
        listOfNotNull(distance.unbroken(), if (time == NO_TIMES_IN_FILE) time else time.unbroken(), note).joinToString(" · ")
    }
    return if (imported) "$IMPORTED_LABEL · ${displayDateTime(track.startedAtEpochMillis, is24HourClock)} · $body" else body
}

/** [this] with every space made a no-break space, so it stays on one line. */
private fun String.unbroken(): String = replace(' ', NO_BREAK_SPACE)

private const val NO_BREAK_SPACE = '\u00A0'

/** What a recording track's row reads in place of figures: the word the row already appended while recording. */
internal const val RECORDING_ROW_LINE = "recording"
