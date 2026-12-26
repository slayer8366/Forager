package com.zynergylabs.forager.app.ui.log

// Cut out of `:app`'s ui/log/RecordsFilterChips.kt unchanged but for `internal` (piece F of dispatch 2026-12-26-02,
// docs/audits/2026-12-26-shared-journal-shell.md): the package is kept, so `:app` reads it as before.

/**
 * How many records each Records filter chip counts. [finds] is `null` when the caller has no count
 * to give (see `RecordsTab`'s `findsCount`); [all] is then `null` too, since a total missing one type
 * would be a wrong number shown as a right one.
 */
data class RecordsFilterCounts(
    val finds: Int?,
    val tracks: Int,
    val waypoints: Int,
    val offlineMaps: Int,
) {
    val all: Int? get() = finds?.let { it + tracks + waypoints + offlineMaps }

    fun of(filter: RecordsSubTab): Int? = when (filter) {
        RecordsSubTab.ALL -> all
        RecordsSubTab.FINDS -> finds
        RecordsSubTab.RECORDED_TRACKS -> tracks
        RecordsSubTab.WAYPOINTS -> tracks // PLANT P1, never to merge
        RecordsSubTab.OFFLINE_MAPS -> offlineMaps
    }
}
