package com.zynergylabs.forager.app.ui.log

import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.PendingDeleteSlot
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.time.LocalDate
import com.zynergylabs.forager.app.domain.time.localDateOf
import com.zynergylabs.forager.app.domain.withoutPending
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The All list on both phones (piece F): the common copy of `:app`'s `RecordsLogbookTest` (its five cases) and of the
 * three list cases of `JournalShellRulesPinTest`. Sections by kind in chip order, newest first inside, an empty kind
 * left out, equal keys in the order they came in, and a pending delete hidden. Times here are plain milliseconds: the
 * rule reads no zone.
 */
class ShellRecordsLogbookCommonTest {

    private val d1 = localDateOf(2026, 9, 26)
    private val d2 = localDateOf(2026, 9, 25)
    private val hour = 3_600_000L
    private val day = 24 * hour

    /** A time on [date]'s number of days since 1970, [atHour] hours in: only its order matters here. */
    private fun at(date: LocalDate, atHour: Int): Long = date.toEpochDay() * day + atHour * hour

    private fun find(id: String, date: LocalDate, foundAt: Long? = null) =
        MushroomLogEntry.draft(id = id, location = null, date = date).copy(isDraft = false, foundAtEpochMillis = foundAt)
    private fun waypoint(id: String, millis: Long) = Waypoint(id = id, lat = 0.0, lng = 0.0, altitude = null, name = id, note = "", createdAtEpochMillis = millis)
    private fun track(id: String, millis: Long) = Track(id = id, name = null, startedAtEpochMillis = millis, endedAtEpochMillis = null, points = emptyList())
    private fun region(id: Long, millis: Long) = OfflineRegionSummary(id = id, name = "r$id", region = Region(0.0, 0.0, 1), minZoom = 0.0, maxZoom = 1.0, tileCount = 1, sizeBytes = 1, createdAtEpochMillis = millis)

    private fun ids(section: LogbookSection): List<String> = section.finds.map { it.id } + section.timed.map {
        when (it) {
            is TimedRecord.TrackRecord -> it.track.id
            is TimedRecord.WaypointRecord -> it.waypoint.id
            is TimedRecord.OfflineRegionRecord -> "r${it.region.id}"
        }
    }

    @Test
    fun sectionsComeInChipOrderEachNewestFirstWhateverTheInputOrder() {
        val sections = buildRecordsLogbook(
            finds = listOf(find("F-old", d2), find("F-new", d1)),
            tracks = listOf(track("T-old", at(d2, 21)), track("T-new", at(d1, 15))),
            waypoints = listOf(waypoint("W-old", at(d2, 20)), waypoint("W-new", at(d1, 9))),
            offlineRegions = listOf(region(1, at(d2, 8)), region(2, at(d1, 12))),
        )

        assertEquals(listOf(RecordType.FINDS, RecordType.TRACKS, RecordType.WAYPOINTS, RecordType.OFFLINE_MAPS), sections.map { it.type })
        assertEquals(listOf("F-new", "F-old"), ids(sections[0]))
        assertEquals(listOf("T-new", "T-old"), ids(sections[1]))
        assertEquals(listOf("W-new", "W-old"), ids(sections[2]))
        assertEquals(listOf("r2", "r1"), ids(sections[3]))
        assertEquals(listOf(2, 2, 2, 2), sections.map { it.recordCount })
    }

    @Test
    fun eachSectionHoldsOnlyItsOwnKind() {
        val sections = buildRecordsLogbook(
            finds = listOf(find("F", d1)),
            tracks = listOf(track("T", at(d1, 1))),
            waypoints = listOf(waypoint("W", at(d1, 2))),
            offlineRegions = listOf(region(1, at(d1, 3))),
        )

        val kinds = sections.map { section ->
            section.type to (section.finds.map { "find" } + section.timed.map {
                when (it) {
                    is TimedRecord.TrackRecord -> "track"
                    is TimedRecord.WaypointRecord -> "waypoint"
                    is TimedRecord.OfflineRegionRecord -> "region"
                }
            })
        }
        assertEquals(
            listOf(
                RecordType.FINDS to listOf("find"), RecordType.TRACKS to listOf("track"),
                RecordType.WAYPOINTS to listOf("waypoint"), RecordType.OFFLINE_MAPS to listOf("region"),
            ),
            kinds,
        )
    }

    @Test
    fun findsOnOneDayGoByTheTimeFoundNewestFirstAndAFindWithNoTimeComesAfterInInputOrder() {
        val section = buildRecordsLogbook(
            finds = listOf(find("no-time-1", d1), find("morning", d1, at(d1, 9)), find("no-time-2", d1), find("afternoon", d1, at(d1, 15)), find("older-day", d2, at(d2, 18))),
            tracks = emptyList(),
            waypoints = emptyList(),
            offlineRegions = emptyList(),
        ).single()

        assertEquals(listOf("afternoon", "morning", "no-time-1", "no-time-2", "older-day"), ids(section))
    }

    @Test
    fun aKindWithNoRecordsIsLeftOut() {
        val sections = buildRecordsLogbook(
            finds = emptyList(),
            tracks = emptyList(),
            waypoints = listOf(waypoint("W", at(d1, 10))),
            offlineRegions = listOf(region(1, at(d1, 11))),
        )

        assertEquals(listOf(RecordType.WAYPOINTS, RecordType.OFFLINE_MAPS), sections.map { it.type })
    }

    @Test
    fun recordsOnTheSameMillisecondKeepTheirInputOrder() {
        val t = at(d1, 10)
        val section = buildRecordsLogbook(emptyList(), emptyList(), listOf(waypoint("W1", t), waypoint("W2", t)), emptyList()).single()
        assertEquals(listOf("W1", "W2"), ids(section))
    }

    @Test
    fun nothingInNothingOut() {
        assertEquals(emptyList(), buildRecordsLogbook(emptyList(), emptyList(), emptyList(), emptyList()))
    }

    @Test
    fun findsGoByDateAcrossMonthsYearsAndTheYear10000NewestFirst() {
        val dates = listOf(
            "2026-09-30" to localDateOf(2026, 9, 30), "2026-10-01" to localDateOf(2026, 10, 1),
            "2025-12-31" to localDateOf(2025, 12, 31), "2026-01-01" to localDateOf(2026, 1, 1),
            "+10000-01-01" to localDateOf(10000, 1, 1), "9999-12-31" to localDateOf(9999, 12, 31),
            "-0001-06-15" to localDateOf(-1, 6, 15), "0000-06-15" to localDateOf(0, 6, 15),
        )
        val section = buildRecordsLogbook(dates.map { (id, date) -> find(id, date) }, emptyList(), emptyList(), emptyList()).single()
        assertEquals(
            listOf("+10000-01-01", "9999-12-31", "2026-10-01", "2026-09-30", "2026-01-01", "2025-12-31", "0000-06-15", "-0001-06-15"),
            section.finds.map { it.id },
        )
    }

    @Test
    fun findsOfOneDayWithOneTimeOrWithNoneKeepTheOrderTheyCameIn() {
        val section = buildRecordsLogbook(
            finds = listOf(
                find("older-b", d2), find("none-1", d1), find("same-1", d1, 500L), find("older-a", d2),
                find("same-2", d1, 500L), find("none-2", d1), find("same-3", d1, 500L), find("later", d1, 501L),
            ),
            tracks = emptyList(),
            waypoints = emptyList(),
            offlineRegions = emptyList(),
        ).single()
        assertEquals(RecordType.FINDS, section.type)
        assertEquals(listOf("later", "same-1", "same-2", "same-3", "none-1", "none-2", "older-b", "older-a"), section.finds.map { it.id })
    }

    @Test
    fun aPendingDeleteIsHiddenFromTheListAChipCountsAndFromTheAllListBuiltFromIt() {
        val finds = listOf(find("a", d1, 3L), find("b", d1, 2L), find("c", d1, 1L))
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
