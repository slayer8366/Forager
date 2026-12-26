package com.zynergylabs.forager.app.ui.log

import androidx.compose.runtime.saveable.SaverScope
import com.zynergylabs.forager.app.domain.PendingDeleteSlot
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.withoutPending
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The Journal shell's words, names and rules as they stand before piece F of dispatch 2026-12-26-02 moves them into
 * `:shared` (`docs/audits/2026-12-26-shared-journal-shell.md`). Written first and green on the code as it was, so the
 * move is held to it: every word byte for byte, every constant's name (the saver stores names), the order the
 * constants are declared in (the chips and the switch are drawn in it), the counts, and the All list's order among
 * equal dates.
 */
class JournalShellRulesPinTest {

    @Test
    fun `the switch reads Entries and Records, in that order, under the names the saver stores`() {
        assertEquals(
            listOf("CARTOGRAPHY" to "Entries", "RECORDS" to "Records"),
            JournalTopTab.entries.map { it.name to it.switchLabel },
        )
    }

    @Test
    fun `the chips read All, Finds, Tracks, Waypoints, Offline maps, in that order, under the names the saver stores`() {
        assertEquals(
            listOf("ALL" to "All", "FINDS" to "Finds", "RECORDED_TRACKS" to "Tracks", "WAYPOINTS" to "Waypoints", "OFFLINE_MAPS" to "Offline maps"),
            RecordsSubTab.entries.map { it.name to it.chipLabel() },
        )
    }

    @Test
    fun `each chip but All names its own kind of record, and the kinds are declared in chip order`() {
        assertEquals(listOf("FINDS", "TRACKS", "WAYPOINTS", "OFFLINE_MAPS"), RecordType.entries.map { it.name })
        assertEquals(
            listOf(null, RecordType.FINDS, RecordType.TRACKS, RecordType.WAYPOINTS, RecordType.OFFLINE_MAPS),
            RecordsSubTab.entries.map { it.recordType() },
        )
    }

    @Test
    fun `Records opens on Finds, and Entries has a timeline and an album`() {
        assertEquals(RecordsSubTab.FINDS, DEFAULT_RECORDS_FILTER)
        assertEquals(listOf("TIMELINE", "ALBUM"), EntriesViewMode.entries.map { it.name })
    }

    @Test
    fun `each chip counts its own kind and All counts every kind`() {
        val counts = RecordsFilterCounts(finds = 2, tracks = 3, waypoints = 5, offlineMaps = 7)
        assertEquals(listOf<Int?>(17, 2, 3, 5, 7), RecordsSubTab.entries.map { counts.of(it) })
        assertEquals(17, counts.all)
    }

    @Test
    fun `with no count of finds, Finds and All show none and the other chips keep theirs`() {
        val counts = RecordsFilterCounts(finds = null, tracks = 3, waypoints = 5, offlineMaps = 7)
        assertNull(counts.all)
        assertEquals(listOf<Int?>(null, null, 3, 5, 7), RecordsSubTab.entries.map { counts.of(it) })
    }

    @Test
    fun `the saver stores the three choices by name, and restores them`() {
        val state = JournalScreenState(
            initialTopTab = JournalTopTab.RECORDS,
            initialRecordsFilter = RecordsSubTab.OFFLINE_MAPS,
            initialEntriesView = EntriesViewMode.ALBUM,
            initialSearchHeaderRevealed = true,
        )
        val saved = with(JournalScreenState.Saver) { SaverScope { true }.save(state) }
        assertEquals(listOf("RECORDS", "OFFLINE_MAPS", "ALBUM", "true"), saved)

        val restored = JournalScreenState.Saver.restore(listOf("CARTOGRAPHY", "RECORDED_TRACKS", "TIMELINE", "false"))!!
        assertEquals(JournalTopTab.CARTOGRAPHY, restored.topTab)
        assertEquals(RecordsSubTab.RECORDED_TRACKS, restored.recordsFilter)
        assertEquals(EntriesViewMode.TIMELINE, restored.entriesView)
        assertEquals(false, restored.searchHeaderRevealed)
    }

    private fun find(id: String, date: LocalDate, foundAt: Long? = null) =
        MushroomLogEntry.draft(id = id, location = null, date = date).copy(isDraft = false, foundAtEpochMillis = foundAt)

    @Test
    fun `the All list's finds go by date across months, years and the year 10000, newest first`() {
        val dates = listOf(
            LocalDate.of(2026, 9, 30), LocalDate.of(2026, 10, 1), LocalDate.of(2025, 12, 31), LocalDate.of(2026, 1, 1),
            LocalDate.of(10000, 1, 1), LocalDate.of(9999, 12, 31), LocalDate.of(-1, 6, 15), LocalDate.of(0, 6, 15),
        )
        val section = buildRecordsLogbook(dates.map { find(it.toString(), it) }, emptyList(), emptyList(), emptyList()).single()
        assertEquals(
            listOf("+10000-01-01", "9999-12-31", "2026-10-01", "2026-09-30", "2026-01-01", "2025-12-31", "0000-06-15", "-0001-06-15"),
            section.finds.map { it.id },
        )
    }

    @Test
    fun `the All list's finds of one day with one time, or with none, keep the order they came in`() {
        val day = LocalDate.of(2026, 9, 26)
        val older = LocalDate.of(2026, 9, 25)
        val section = buildRecordsLogbook(
            finds = listOf(
                find("older-b", older), find("none-1", day), find("same-1", day, 500L), find("older-a", older),
                find("same-2", day, 500L), find("none-2", day), find("same-3", day, 500L), find("later", day, 501L),
            ),
            tracks = emptyList(),
            waypoints = emptyList(),
            offlineRegions = emptyList(),
        ).single()
        assertEquals(RecordType.FINDS, section.type)
        assertEquals(listOf("later", "same-1", "same-2", "same-3", "none-1", "none-2", "older-b", "older-a"), section.finds.map { it.id })
    }

    @Test
    fun `a pending delete is hidden from the list a chip counts, and from the All list built from it`() {
        val day = LocalDate.of(2026, 9, 26)
        val finds = listOf(find("a", day, 3L), find("b", day, 2L), find("c", day, 1L))
        val slot = PendingDeleteSlot<String, MushroomLogEntry> { it.id }
        slot.pend(finds[1], entryReferenceCount = null)

        val shown = finds.withoutPending(slot.pending) { it.id }
        assertEquals(listOf("a", "c"), shown.map { it.id })
        assertEquals(2, RecordsFilterCounts(finds = shown.size, tracks = 0, waypoints = 0, offlineMaps = 0).all)
        assertEquals(listOf("a", "c"), buildRecordsLogbook(shown, emptyList(), emptyList(), emptyList()).single().finds.map { it.id })

        slot.undo("b")
        assertEquals(listOf("a", "b", "c"), finds.withoutPending(slot.pending) { it.id }.map { it.id })
    }
}
