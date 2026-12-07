package com.zynergylabs.forager.app.domain

/**
 * The name of an exported track's file: `forager-track-yyyy-MM-dd-HHmmss.gpx`, from the track's start in the phone's time
 * zone (dispatch 2026-12-07-01; before, `TrackGpxExporter`'s `DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")` over
 * `Instant.atZone(ZoneId.systemDefault())`). Named from the start, not the export, so two tracks of one trip never collide
 * and the same track exported twice keeps one name.
 *
 * The zone stays with the platform, behind [offsetSecondsAt]: its UTC offset, in seconds, at a moment in epoch
 * milliseconds. Android passes `ZoneId.systemDefault().rules.getOffset(..).totalSeconds`, the offset `atZone` itself uses.
 * The year is the year of the era as `yyyy` prints it: at least four digits, a `+` past 9999, and a year before 1 counted
 * back from 1 (year 0 is 1 before the era).
 */
fun gpxExportFileName(startedAtEpochMillis: Long, offsetSecondsAt: (Long) -> Int): String {
    val localSeconds = startedAtEpochMillis.floorDiv(1000L) + offsetSecondsAt(startedAtEpochMillis)
    val date = CivilDate.fromEpochDay(localSeconds.floorDiv(86_400L))
    val secondOfDay = localSeconds.mod(86_400L).toInt()
    val yearOfEra = if (date.year >= 1) date.year else -date.year // PLANT: year 0 as 0, not 1 before the era (shared-gpx-delete-revert)
    val year = if (yearOfEra > 9999) "+$yearOfEra" else yearOfEra.toString().padStart(4, '0')
    return "forager-track-$year-${IsoInstantText.pad(date.month, 2)}-${IsoInstantText.pad(date.day, 2)}-" +
        IsoInstantText.pad(secondOfDay / 3600, 2) + IsoInstantText.pad(secondOfDay / 60 % 60, 2) + IsoInstantText.pad(secondOfDay % 60, 2) + ".gpx"
}
