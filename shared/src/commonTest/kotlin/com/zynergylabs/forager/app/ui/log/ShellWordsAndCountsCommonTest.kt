package com.zynergylabs.forager.app.ui.log

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The Journal shell's words, names and counts on both phones (piece F), the common copy of the first six cases of
 * `:app`'s `JournalShellRulesPinTest`. The words are Android's, byte for byte; the constant names are what Android's
 * saver stores.
 */
class ShellWordsAndCountsCommonTest {

    @Test
    fun theSwitchReadsEntriesAndRecordsInThatOrder() {
        assertEquals(
            listOf("CARTOGRAPHY" to "Entries", "RECORDS" to "Records"),
            JournalTopTab.entries.map { it.name to it.switchLabel },
        )
    }

    @Test
    fun theChipsReadAllFindsTracksWaypointsOfflineMapsInThatOrder() {
        assertEquals(
            listOf("ALL" to "All", "FINDS" to "Finds", "RECORDED_TRACKS" to "Tracks", "WAYPOINTS" to "Waypoints", "OFFLINE_MAPS" to "Offline maps"),
            RecordsSubTab.entries.map { it.name to it.chipLabel() },
        )
    }

    @Test
    fun eachChipButAllNamesItsOwnKindAndTheKindsAreDeclaredInChipOrder() {
        assertEquals(listOf("FINDS", "TRACKS", "WAYPOINTS", "OFFLINE_MAPS"), RecordType.entries.map { it.name })
        assertEquals(
            listOf(null, RecordType.FINDS, RecordType.TRACKS, RecordType.WAYPOINTS, RecordType.OFFLINE_MAPS),
            RecordsSubTab.entries.map { it.recordType() },
        )
    }

    @Test
    fun recordsOpensOnFindsAndEntriesHasATimelineAndAnAlbum() {
        assertEquals(RecordsSubTab.FINDS, DEFAULT_RECORDS_FILTER)
        assertEquals(listOf("TIMELINE", "ALBUM"), EntriesViewMode.entries.map { it.name })
    }

    @Test
    fun eachChipCountsItsOwnKindAndAllCountsEveryKind() {
        val counts = RecordsFilterCounts(finds = 2, tracks = 3, waypoints = 5, offlineMaps = 7)
        assertEquals(listOf<Int?>(17, 2, 3, 5, 7), RecordsSubTab.entries.map { counts.of(it) })
        assertEquals(17, counts.all)
    }

    @Test
    fun withNoCountOfFindsBothFindsAndAllShowNoneAndTheOtherChipsKeepTheirs() {
        val counts = RecordsFilterCounts(finds = null, tracks = 3, waypoints = 5, offlineMaps = 7)
        assertNull(counts.all)
        assertEquals(listOf<Int?>(null, null, 3, 5, 7), RecordsSubTab.entries.map { counts.of(it) })
    }
}
