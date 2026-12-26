package com.zynergylabs.forager.app.ui.log

// Cut out of `:app`'s ui/log/RecordsTab.kt, JournalScreenState.kt and RecordsFilterChips.kt unchanged but for
// `internal` (piece F of dispatch 2026-12-26-02,
// docs/audits/2026-12-26-shared-journal-shell.md): the package is kept, so `:app` reads it as before.

/**
 * Which of [RecordsTab]'s filter chips is selected — declared in chip display order (journal
 * redesign J1, S3: [ALL] added and made the default, until RECORD -868 made [FINDS] the default; the rest reordered to the plan's All · Finds ·
 * Tracks · Waypoints · Offline maps). Nothing reads the ordinal: [JournalScreenState]'s saver stores
 * names. `internal`, not `private`, as of Stage 2d: [JournalTab] holds a pending value of
 * this type to request [FINDS] externally — see [RecordsTab]'s own `pendingSubTab` doc comment.
 */
enum class RecordsSubTab { ALL, FINDS, RECORDED_TRACKS, WAYPOINTS, OFFLINE_MAPS }

/**
 * What Records shows when nothing has chosen otherwise — the holder's initial value and
 * `RecordsTab`'s own local default for a caller that passes no state (tests).
 *
 * Finds since RECORD -868 (the owner: "Have Finds be the default chip the Records tab opens up to"; "Your last pick
 * until the app restarts (Recommended)"); it was All from journal redesign J1. "Until the app restarts" needs nothing
 * more than this value: the holder is hoisted above the Journal tab, so a pick survives leaving the tab, and a cold
 * start has no saved state, so it opens here. One edge, inferred from how saved state works and not checked on a
 * phone: a process the system killed in the background and then restored keeps the last pick, which to the user is
 * the app resuming, not restarting.
 */
val DEFAULT_RECORDS_FILTER: RecordsSubTab = RecordsSubTab.FINDS

/** The record type a single-type chip filters to; `null` for [RecordsSubTab.ALL]. */
fun RecordsSubTab.recordType(): RecordType? = when (this) {
    RecordsSubTab.ALL -> null
    RecordsSubTab.FINDS -> RecordType.FINDS
    RecordsSubTab.RECORDED_TRACKS -> RecordType.TRACKS
    RecordsSubTab.WAYPOINTS -> RecordType.WAYPOINTS
    RecordsSubTab.OFFLINE_MAPS -> RecordType.OFFLINE_MAPS
}

fun RecordsSubTab.chipLabel(): String = when (this) {
    RecordsSubTab.ALL -> "All"
    RecordsSubTab.FINDS -> "Finds"
    RecordsSubTab.RECORDED_TRACKS -> "Tracks"
    RecordsSubTab.WAYPOINTS -> "Waypoints"
    RecordsSubTab.OFFLINE_MAPS -> "Offline maps"
}
