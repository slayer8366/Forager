package com.zynergylabs.forager.app.ui.log

import com.zynergylabs.forager.app.domain.listedOnlyBudgetRead
import kotlinx.coroutines.asCoroutineDispatcher
import android.app.Application
import androidx.room3.Room
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.data.repository.RoomCartographyEntryRepository
import com.zynergylabs.forager.app.data.repository.RoomMushroomLogRepository
import com.zynergylabs.forager.app.data.repository.RoomOfflineRegionDayIndex
import com.zynergylabs.forager.app.data.repository.RoomTrackRepository
import com.zynergylabs.forager.app.data.repository.RoomWaypointRepository
import com.zynergylabs.forager.app.domain.CommitCartographyEntryUseCase
import com.zynergylabs.forager.app.domain.ComputeTrackStatisticsUseCase
import com.zynergylabs.forager.app.domain.CreateCartographyEntryUseCase
import com.zynergylabs.forager.app.domain.DeleteCartographyEntryUseCase
import com.zynergylabs.forager.app.domain.EntryGroup
import com.zynergylabs.forager.app.domain.GetCartographyDraftEntriesUseCase
import com.zynergylabs.forager.app.domain.GetCartographyEntriesUseCase
import com.zynergylabs.forager.app.domain.GetCartographyEntryUseCase
import com.zynergylabs.forager.app.domain.GetDerivedTripUseCase
import com.zynergylabs.forager.app.domain.GetTripReportOfflineRegionsUseCase
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.SaveCartographyEntryUseCase
import com.zynergylabs.forager.app.domain.SetCartographyEntryShownOnMapUseCase
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.MushroomLogEntry
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * [CartographyViewModel] over a real, in-memory Room database — same reasoning
 * [GetDerivedTripUseCaseTest] gives for using the real repositories rather than hand-built fakes:
 * the withhold/keep curation logic reads real day-scoped queries, and a fake could silently
 * re-implement the same mistake those queries might have.
 *
 * Covers: every trip-report candidate starts kept (owner decision — "withholding is a first-class
 * operation, not a filter"); [CartographyViewModel.onSetTrackDecision] withholds then restores;
 * finishing and deleting an entry never gates on [com.zynergylabs.forager.app.domain.model.CartographyEntry.text]
 * or any kept-item count (`amendment-2b-optional-writing.md`); reopening an entry (Stage 2b follow-up
 * dispatch, point 2) reloads a fresh trip report, preserves existing decisions unchanged, and offers a
 * newly-appeared candidate as undecided rather than silently including or excluding it — both
 * directions (re-keep a withheld item, withhold a kept one) available on that same reopen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CartographyViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private lateinit var database: ForagerDatabase
    private lateinit var viewModel: CartographyViewModel

    /**
     * Draft-lifecycle dispatch's own required fixture fix. A literal constant here
     * (`idGenerator = { "entry-1" }`) is what let the real defect — [CartographyViewModel.onStartEntry]
     * minting an unrelated new id on every call, with nothing to dedupe or resume — ship through 837
     * green tests: even a test calling `onStartEntry` twice would have had both calls collapse onto
     * the same row via Room's `REPLACE`, silently exercising a scenario the production `idGenerator`
     * (a real `UUID.randomUUID()`) can never produce. Distinct per call is all that's needed here — see
     * [CreateCartographyEntryUseCase]'s own doc comment for why a test fixes `idGenerator` at all.
     */
    private var nextEntryId = 0

    /** The clock [SaveCartographyEntryUseCase] stamps with — advanced by a test that asserts the stamp, so it can be told apart from [FIXED_NOW]. */
    private var saveNow = FIXED_NOW

    @Before
    fun setUp() {
        saveNow = FIXED_NOW
        Dispatchers.setMain(dispatcher)
        // A direct (synchronous, same-thread) executor for both query and transaction work — Room's
        // real executors run on genuine background threads, which advanceUntilIdle()'s *virtual*
        // scheduler cannot wait for once a viewModelScope.launch body crosses that boundary (unlike
        // GetDerivedTripUseCaseTest, which awaits the same real Room work directly in the test's own
        // suspend body, with no separate launched coroutine or virtual-time scheduler in the way).
        val directExecutor = java.util.concurrent.Executor { it.run() }
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Application>(),
            ForagerDatabase::class.java,
        )
            .setQueryCoroutineContext(directExecutor.asCoroutineDispatcher())
            .build()

        val cartographyEntryRepository = RoomCartographyEntryRepository(database.cartographyEntryDao())
        val mushroomLogRepository = RoomMushroomLogRepository(database.mushroomLogDao())
        val trackRepository = RoomTrackRepository(database.trackDao())
        val waypointRepository = RoomWaypointRepository(database.waypointDao())

        viewModel = CartographyViewModel(
            getEntries = GetCartographyEntriesUseCase(cartographyEntryRepository),
            getDraftEntries = GetCartographyDraftEntriesUseCase(cartographyEntryRepository),
            createEntry = CreateCartographyEntryUseCase(cartographyEntryRepository, now = { FIXED_NOW }, idGenerator = { "entry-${nextEntryId++}" }),
            saveEntry = SaveCartographyEntryUseCase(cartographyEntryRepository, now = { saveNow }),
            getEntry = GetCartographyEntryUseCase(cartographyEntryRepository),
            commitEntry = CommitCartographyEntryUseCase(cartographyEntryRepository, now = { FIXED_NOW }),
            deleteEntry = DeleteCartographyEntryUseCase(cartographyEntryRepository),
            getDerivedTrip = GetDerivedTripUseCase(
                mushroomLogRepository = mushroomLogRepository,
                trackRepository = trackRepository,
                waypointRepository = waypointRepository,
                offlineRegionDayIndex = RoomOfflineRegionDayIndex(database.offlineRegionDao()),
            ),
            getTripReportOfflineRegions = GetTripReportOfflineRegionsUseCase(StubOfflineMapRepository),
            computeTrackStatistics = ComputeTrackStatisticsUseCase(),
            setShownOnMap = SetCartographyEntryShownOnMapUseCase(cartographyEntryRepository),
            now = { FIXED_NOW },
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        database.close()
    }

    /** Dispatch 2026-09-28-182, item 5: an open entry a Replace deleted is closed, with the candidates and the unsaved flag that went with it. */
    @Test
    fun `after a restore, an open entry whose record is gone is closed with its candidates, and one still there stays open`() = runTest(dispatcher) {
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val id = viewModel.uiState.value.editingEntry!!.id
        viewModel.reloadAfterRestore().join()
        assertEquals("still there, so still open", id, viewModel.uiState.value.editingEntry?.id)

        RoomCartographyEntryRepository(database.cartographyEntryDao()).delete(id).getOrThrow()
        viewModel.reloadAfterRestore().join()

        assertNull("the deleted entry is closed", viewModel.uiState.value.editingEntry)
        assertNull(viewModel.uiState.value.candidatesForEditingEntry)
        assertEquals(false, viewModel.uiState.value.hasUnsavedChanges)
        assertEquals("and the lists no longer hold it", emptyList<String>(), (viewModel.uiState.value.entries + viewModel.uiState.value.draftEntries).map { it.id })
    }

    @Test
    fun `starting a new entry keeps every one of that day's candidates by default`() = runTest(dispatcher) {
        val find = MushroomLogEntry.draft(id = "find-1", location = LatLng(45.4, -121.19375), date = DAY).copy(isDraft = false)
        RoomMushroomLogRepository(database.mushroomLogDao()).save(find).getOrThrow()

        val waypoint = Waypoint(id = "waypoint-1", lat = 45.4, lng = -121.19375, altitude = null, name = "Trailhead", note = "", createdAtEpochMillis = dayStartMillis())
        RoomWaypointRepository(database.waypointDao()).save(waypoint).getOrThrow()

        val trackRepository = RoomTrackRepository(database.trackDao())
        val track = Track(id = "track-1", name = "Ridge Loop", startedAtEpochMillis = dayStartMillis(), endedAtEpochMillis = dayStartMillis() + 60_000L, points = emptyList())
        trackRepository.create(track).getOrThrow()
        trackRepository.appendPoints(
            trackId = track.id,
            points = listOf(TrackPoint(lat = 45.4, lng = -121.19375, altitude = null, accuracyMeters = null, timestampEpochMillis = dayStartMillis())),
        ).getOrThrow()
        trackRepository.end(track.id, dayStartMillis() + 60_000L).getOrThrow()

        viewModel.onStartEntry(DAY)
        advanceUntilIdle()

        val entry = viewModel.uiState.value.editingEntry
        assertEquals(listOf("find-1"), entry?.findDecisions?.map { it.findId })
        assertEquals(listOf("waypoint-1"), entry?.waypointDecisions?.map { it.waypointId })
        assertEquals(listOf("track-1"), entry?.trackDecisions?.map { it.trackId })
    }

    /**
     * RECORD -867 ("Leave out recordings under a minute"): a recording started and stopped inside a minute, beside a
     * real walk, starts left out of the day's new entry, with a decision the editor shows, while the walk is kept.
     * The short one stays in Records.
     */
    @Test
    fun `starting a new entry leaves out a recording shorter than a minute, which stays in Records`() = runTest(dispatcher) {
        val trackRepository = RoomTrackRepository(database.trackDao())
        val blip = Track(id = "track-blip", name = null, startedAtEpochMillis = dayStartMillis() + 60_000L, endedAtEpochMillis = null, points = emptyList())
        trackRepository.create(blip).getOrThrow()
        trackRepository.end(blip.id, dayStartMillis() + 60_000L + 20_000L).getOrThrow()
        val walk = Track(id = "track-walk", name = "Ridge Loop", startedAtEpochMillis = dayStartMillis() + 600_000L, endedAtEpochMillis = null, points = emptyList())
        trackRepository.create(walk).getOrThrow()
        trackRepository.end(walk.id, dayStartMillis() + 600_000L + 3_600_000L).getOrThrow()

        viewModel.onStartEntry(DAY)
        advanceUntilIdle()

        val decisions = viewModel.uiState.value.editingEntry?.trackDecisions?.associate { it.trackId to it.kept }
        assertEquals(mapOf("track-blip" to false, "track-walk" to true), decisions)
        assertEquals("the short recording is still in Records", true, trackRepository.getAll().getOrThrow().any { it.id == "track-blip" })
    }

    /**
     * RECORD -873 ("Leave out its Start and End pins too"): the left-out short recording's own Start and End markers are
     * left out with it; a waypoint the user saved during it stays in, and so does the long walk's own Start marker. All
     * of them stay in Records.
     */
    @Test
    fun `starting a new entry leaves out a short recording's own Start and End markers, and keeps a waypoint saved during it`() = runTest(dispatcher) {
        val trackRepository = RoomTrackRepository(database.trackDao())
        val waypointRepository = RoomWaypointRepository(database.waypointDao())
        val t0 = dayStartMillis() + 60_000L
        trackRepository.create(Track(id = "track-blip", name = null, startedAtEpochMillis = t0, endedAtEpochMillis = null, points = emptyList())).getOrThrow()
        trackRepository.end("track-blip", t0 + 20_000L).getOrThrow()
        trackRepository.create(Track(id = "track-walk", name = "Ridge Loop", startedAtEpochMillis = t0 + 600_000L, endedAtEpochMillis = null, points = emptyList())).getOrThrow()
        trackRepository.end("track-walk", t0 + 600_000L + 3_600_000L).getOrThrow()
        fun marker(id: String, trackId: String, at: Long, designation: WaypointDesignation?) =
            Waypoint(id = id, lat = 45.4, lng = -121.19375, altitude = null, name = id, note = "", createdAtEpochMillis = at, trackId = trackId, designation = designation)
        listOf(
            marker("blip-start", "track-blip", t0 + 5_000L, WaypointDesignation.ORIGIN),
            marker("blip-saved", "track-blip", t0 + 10_000L, null),
            marker("blip-end", "track-blip", t0 + 20_000L, WaypointDesignation.END),
            marker("walk-start", "track-walk", t0 + 605_000L, WaypointDesignation.ORIGIN),
        ).forEach { waypointRepository.save(it).getOrThrow() }

        viewModel.onStartEntry(DAY)
        advanceUntilIdle()

        val decisions = viewModel.uiState.value.editingEntry?.waypointDecisions?.associate { it.waypointId to it.kept }
        assertEquals(mapOf("blip-start" to false, "blip-saved" to true, "blip-end" to false, "walk-start" to true), decisions)
        assertEquals("all four are still in Records", 4, waypointRepository.getAll().getOrThrow().size)
    }

    @Test
    fun `withholding a kept track keeps its decision row but flips it, and deciding again restores it`() = runTest(dispatcher) {
        val trackRepository = RoomTrackRepository(database.trackDao())
        val track = Track(id = "track-1", name = "Ridge Loop", startedAtEpochMillis = dayStartMillis(), endedAtEpochMillis = dayStartMillis() + 60_000L, points = emptyList())
        trackRepository.create(track).getOrThrow()
        trackRepository.end(track.id, dayStartMillis() + 60_000L).getOrThrow()

        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        assertEquals(true, viewModel.uiState.value.editingEntry?.trackDecisions?.first { it.trackId == "track-1" }?.kept)

        viewModel.onSetTrackDecision("track-1", kept = false)
        advanceUntilIdle()
        assertEquals(
            "withholding is a deliberate, persisted decision, not a removal back to undecided",
            false,
            viewModel.uiState.value.editingEntry?.trackDecisions?.first { it.trackId == "track-1" }?.kept,
        )

        viewModel.onSetTrackDecision("track-1", kept = true)
        advanceUntilIdle()
        assertEquals(true, viewModel.uiState.value.editingEntry?.trackDecisions?.first { it.trackId == "track-1" }?.kept)
    }

    @Test
    fun `reopening an entry preserves its decisions and offers a newly-appeared candidate as undecided`() = runTest(dispatcher) {
        val trackRepository = RoomTrackRepository(database.trackDao())
        val track1 = Track(id = "track-1", name = "Ridge Loop", startedAtEpochMillis = dayStartMillis(), endedAtEpochMillis = dayStartMillis() + 60_000L, points = emptyList())
        trackRepository.create(track1).getOrThrow()
        trackRepository.end(track1.id, dayStartMillis() + 60_000L).getOrThrow()

        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val entryId = viewModel.uiState.value.editingEntry!!.id

        viewModel.onSetTrackDecision("track-1", kept = false)
        advanceUntilIdle()

        viewModel.onCloseEntry()

        // A second track for the same day, created only after the entry already existed.
        val track2 = Track(id = "track-2", name = "New Spur", startedAtEpochMillis = dayStartMillis() + 120_000L, endedAtEpochMillis = dayStartMillis() + 180_000L, points = emptyList())
        trackRepository.create(track2).getOrThrow()
        trackRepository.end(track2.id, dayStartMillis() + 180_000L).getOrThrow()

        // Deliberately no viewModel.loadEntries() call here (device-check patch, Item 1): a real
        // re-edit within the same session never calls it either, and it used to be here specifically
        // because onOpenEntry looks the entry up in uiState's own in-memory draftEntries — a manual
        // refresh from the database was the one thing masking that onCloseEntry (above) needs to have
        // actually merged the closed draft into draftEntries itself for this reopen to see it
        // correctly, which it does. Leaving this call out is what makes this test actually exercise
        // that path instead of routing around it.
        viewModel.onOpenEntry(entryId)
        advanceUntilIdle()

        val reopened = viewModel.uiState.value.editingEntry!!
        assertEquals(
            "a withheld decision must survive reopening unchanged, never silently reverted",
            false,
            reopened.trackDecisions.first { it.trackId == "track-1" }.kept,
        )
        assertTrue(
            "track-2 has no decision on this entry yet, so it must not be silently included",
            reopened.trackDecisions.none { it.trackId == "track-2" },
        )
        assertTrue(
            "track-2 must still be offered, as a live candidate, to decide on",
            viewModel.uiState.value.candidatesForEditingEntry?.tracks.orEmpty().any { it.id == "track-2" },
        )

        // Both directions available on the same reopen: re-keep what was withheld, withhold what's new.
        viewModel.onSetTrackDecision("track-1", kept = true)
        viewModel.onSetTrackDecision("track-2", kept = false)
        advanceUntilIdle()

        val redecided = viewModel.uiState.value.editingEntry!!
        assertEquals(true, redecided.trackDecisions.first { it.trackId == "track-1" }.kept)
        assertEquals(false, redecided.trackDecisions.first { it.trackId == "track-2" }.kept)
    }

    /** `amendment-2b-optional-writing.md`: selection alone is a complete act of authorship — finishing a wordless entry must succeed, not be blocked or read as incomplete. */
    @Test
    fun `finishing a wordless entry with kept items succeeds and commits it`() = runTest(dispatcher) {
        val waypoint = Waypoint(id = "waypoint-1", lat = 45.4, lng = -121.19375, altitude = null, name = "Trailhead", note = "", createdAtEpochMillis = dayStartMillis())
        RoomWaypointRepository(database.waypointDao()).save(waypoint).getOrThrow()

        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val draft = viewModel.uiState.value.editingEntry!!
        assertEquals("", draft.text)
        assertTrue(draft.isDraft)

        viewModel.onFinishEntry()
        advanceUntilIdle()

        val committed = viewModel.uiState.value.editingEntry!!
        assertFalse(committed.isDraft)
        assertEquals("", committed.text)
        assertEquals(listOf("waypoint-1"), committed.waypointDecisions.map { it.waypointId })
        assertEquals(listOf(committed), viewModel.uiState.value.entries)
        assertTrue(viewModel.uiState.value.draftEntries.isEmpty())
    }

    // --- Draft-lifecycle dispatch regression tests -------------------------------------------------
    // The bug: onStartEntry mints an unrelated new id on every call (the production idGenerator is a
    // real UUID.randomUUID(), never reused), and onCloseEntry used to just null out editingEntry with
    // no trace of the draft it had just saved to disk — so backing out made the draft invisible, the
    // only visible affordance was "+" again, and repeated back-out-then-restart minted an
    // ever-growing pile of orphaned drafts that all surfaced at once the next time loadEntries()
    // happened to run (e.g. after a later commit) — reading as "commit duplicated the entry."

    @Test
    fun `closing an unfinished entry surfaces it as a resumable draft, and reopening then closing again does not duplicate it`() = runTest(dispatcher) {
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val draftId = viewModel.uiState.value.editingEntry!!.id

        viewModel.onCloseEntry()

        assertEquals(
            "the abandoned draft must be visible in the Drafts list immediately, not only after some later loadEntries() call",
            listOf(draftId),
            viewModel.uiState.value.draftEntries.map { it.id },
        )
        assertEquals("closing must not leave a stale editingEntry", null, viewModel.uiState.value.editingEntry)

        // Resume it — the same row, via the same list the user would tap in the real UI.
        viewModel.onOpenEntry(draftId)
        advanceUntilIdle()
        assertEquals(draftId, viewModel.uiState.value.editingEntry?.id)

        viewModel.onCloseEntry()

        assertEquals(
            "resuming the same draft and closing it again must not duplicate it in the Drafts list",
            listOf(draftId),
            viewModel.uiState.value.draftEntries.map { it.id },
        )
    }

    /**
     * Amendment decision 2: no by-date uniqueness constraint — a morning outing and an evening outing
     * are a real case. The fix for symptom 1 is making the first draft *visible*, not *forbidding* a
     * second one; a user who taps "+" again while it's plainly visible is making an informed choice.
     */
    @Test
    fun `starting a second entry for the same date is allowed and produces two independent visible drafts`() = runTest(dispatcher) {
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val firstId = viewModel.uiState.value.editingEntry!!.id
        viewModel.onCloseEntry()

        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val secondId = viewModel.uiState.value.editingEntry!!.id
        viewModel.onCloseEntry()

        assertTrue("the second entry must be a genuinely different row", firstId != secondId)
        assertEquals(
            setOf(firstId, secondId),
            viewModel.uiState.value.draftEntries.map { it.id }.toSet(),
        )
    }

    @Test
    fun `committing a draft flips the same row with no orphan left behind`() = runTest(dispatcher) {
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val draftId = viewModel.uiState.value.editingEntry!!.id

        viewModel.onFinishEntry()
        advanceUntilIdle()

        assertEquals(listOf(draftId), viewModel.uiState.value.entries.map { it.id })
        assertTrue(
            "no orphan draft should remain once the entry it came from is committed",
            viewModel.uiState.value.draftEntries.isEmpty(),
        )
    }

    /**
     * Symptom 3, re-examined per the amendment: it was inferred, not confirmed, as a consequence of
     * symptom 1 (a second entry for the same day independently re-deriving the same day's records as
     * kept, reading as "auto-fill"). With symptoms 1/2 fixed, a genuinely new entry's own *authored*
     * state — [CartographyEntry.text]/[CartographyEntry.tags], never carried over by anything in this
     * ViewModel — starts empty regardless. `editingEntry` deliberately still points at the just-
     * committed entry until [onCloseEntry] — see that function's own doc comment and the amendment's
     * "stay on the entry you just finished may be intended" note — so this starts a new entry only
     * after closing, the same as a real back-out-then-add would.
     */
    @Test
    fun `starting a new entry after commit begins empty, not carrying over the committed entry's text or tags`() = runTest(dispatcher) {
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        viewModel.onTextChanged("Great chanterelle patch off the ridge trail.")
        viewModel.onTagsChanged(listOf("chanterelle", "ridge trail"))
        advanceUntilIdle()

        viewModel.onFinishEntry()
        advanceUntilIdle()
        assertEquals("Great chanterelle patch off the ridge trail.", viewModel.uiState.value.editingEntry?.text)

        viewModel.onCloseEntry()
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()

        val nextDraft = viewModel.uiState.value.editingEntry!!
        assertEquals("", nextDraft.text)
        assertEquals(emptyList<String>(), nextDraft.tags)
    }

    /**
     * Standalone-photos dispatch's own required verification, Cartography side: a photo with no
     * owning find — acquired via [com.zynergylabs.forager.app.domain.AddPhotoToGalleryUseCase], never attached
     * to any [MushroomLogEntry] — attaches to a Cartography entry exactly like any other photo.
     * [CartographyViewModel.onToggleKeptPhoto] never checks [MushroomLogRepository] at all (see its
     * own doc comment: "a photo id alone is enough to attach it"), so this is really proving that
     * gap is intentional and harmless, against a photo id seeded through the real repository rather
     * than an arbitrary string.
     */
    @Test
    fun `a standalone photo with no owning find can be pulled into a Cartography entry`() = runTest(dispatcher) {
        val standalone = com.zynergylabs.forager.app.domain.model.LogPhoto(id = "standalone", relativePath = "photos/standalone.jpg", createdAtEpochMillis = 1_000L)
        RoomMushroomLogRepository(database.mushroomLogDao()).addPhotoToGallery(standalone).getOrThrow()

        viewModel.onStartEntry(DAY)
        advanceUntilIdle()

        viewModel.onToggleKeptPhoto(standalone.id)
        advanceUntilIdle()

        assertEquals(listOf(standalone.id), viewModel.uiState.value.editingEntry?.photos?.map { it.photoId })
    }

    /**
     * Entry-photo-acquisition dispatch, Item 2's own verification requirement: "removing it takes
     * one tap" — [KeptPhotosSection]'s "Remove this photo" `IconButton` calls
     * [CartographyViewModel.onToggleKeptPhoto] with the same id a second time, nothing else. Proven
     * here at the ViewModel level (the Compose click itself is a pure callback, same precedent as
     * every other button-click test in this codebase) so it holds regardless of whether the id
     * arrived by pulling an existing Album photo or by acquiring a new one — [onToggleKeptPhoto]
     * itself never distinguishes the two (see its own doc comment).
     */
    @Test
    fun `toggling an already-kept photo id a second time detaches it`() = runTest(dispatcher) {
        val standalone = com.zynergylabs.forager.app.domain.model.LogPhoto(id = "standalone-2", relativePath = "photos/standalone-2.jpg", createdAtEpochMillis = 1_000L)
        RoomMushroomLogRepository(database.mushroomLogDao()).addPhotoToGallery(standalone).getOrThrow()
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        viewModel.onToggleKeptPhoto(standalone.id)
        advanceUntilIdle()
        assertEquals(listOf(standalone.id), viewModel.uiState.value.editingEntry?.photos?.map { it.photoId })

        viewModel.onToggleKeptPhoto(standalone.id)
        advanceUntilIdle()

        assertEquals(emptyList<String>(), viewModel.uiState.value.editingEntry?.photos?.map { it.photoId })
    }

    @Test
    fun `deleting an entry removes it from both entries and drafts`() = runTest(dispatcher) {
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val draftId = viewModel.uiState.value.editingEntry!!.id

        viewModel.onDeleteEntry(draftId)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.entries.none { it.id == draftId })
        assertTrue(viewModel.uiState.value.draftEntries.none { it.id == draftId })
    }

    // --- Device-check patch, Item 1: Save/Discard/Cancel for a committed entry ---------------------
    // A committed entry's edits used to autosave immediately, the same as a draft's — durably saved
    // to disk, but never merged back into uiState.entries, so the Entries list (and any reopen within
    // the same session) kept showing the pre-edit row: real data loss, disguised as list staleness.
    // The owner's new policy makes a committed entry's changes explicit (dirty flag, Save/Discard/
    // Cancel) rather than autosaved — these three tests cover that policy at the ViewModel level; the
    // Save/Discard/Cancel dialog itself is covered by CartographyScreenTest.

    @Test
    fun `editing a committed entry does not autosave, only onSaveEntry persists it and immediately refreshes the Entries list`() = runTest(dispatcher) {
        val repository = RoomCartographyEntryRepository(database.cartographyEntryDao())
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val entryId = viewModel.uiState.value.editingEntry!!.id

        viewModel.onFinishEntry()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.editingEntry!!.isDraft)

        viewModel.onTextChanged("Edited after commit.")
        advanceUntilIdle()

        assertTrue(
            "a committed entry's edits must mark hasUnsavedChanges, not autosave immediately",
            viewModel.uiState.value.hasUnsavedChanges,
        )
        assertEquals(
            "the database must still hold the pre-edit text until Save is tapped",
            "",
            repository.getById(entryId).getOrThrow()?.text,
        )
        assertEquals(
            "the in-memory Entries list must not yet reflect the unsaved edit either",
            "",
            viewModel.uiState.value.entries.first { it.id == entryId }.text,
        )

        saveNow = FIXED_NOW + 5_000L
        viewModel.onSaveEntry()
        advanceUntilIdle()

        assertFalse("Save must clear the dirty flag", viewModel.uiState.value.hasUnsavedChanges)
        // Plate-pulse follow-up, owner ruling on item 2: the save is a modification, and the
        // modification time must say so -- on disk, in the Entries list, and on the open entry.
        assertEquals(FIXED_NOW + 5_000L, repository.getById(entryId).getOrThrow()?.updatedAtEpochMillis)
        assertEquals(FIXED_NOW + 5_000L, viewModel.uiState.value.entries.first { it.id == entryId }.updatedAtEpochMillis)
        assertEquals(FIXED_NOW + 5_000L, viewModel.uiState.value.editingEntry?.updatedAtEpochMillis)
        assertEquals(
            "Save must persist the edit to the database",
            "Edited after commit.",
            repository.getById(entryId).getOrThrow()?.text,
        )
        assertEquals(
            "Save must also refresh the Entries list immediately, not wait for a later loadEntries()",
            "Edited after commit.",
            viewModel.uiState.value.entries.first { it.id == entryId }.text,
        )
        assertEquals(
            "Save must not close the editor — the user is still on the entry",
            entryId,
            viewModel.uiState.value.editingEntry?.id,
        )
    }

    @Test
    fun `discarding a committed entry's changes reloads it from the database, not an in-memory revert`() = runTest(dispatcher) {
        val repository = RoomCartographyEntryRepository(database.cartographyEntryDao())
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val entryId = viewModel.uiState.value.editingEntry!!.id

        viewModel.onFinishEntry()
        advanceUntilIdle()

        viewModel.onTextChanged("This should never be saved.")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.onDiscardEntryChanges()
        advanceUntilIdle()

        assertEquals("Discard must close the editor", null, viewModel.uiState.value.editingEntry)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals(
            "the discarded edit must never reach the database",
            "",
            repository.getById(entryId).getOrThrow()?.text,
        )
        assertEquals(
            "the Entries list must reflect the reloaded (pre-edit) row, not the discarded in-memory one",
            "",
            viewModel.uiState.value.entries.first { it.id == entryId }.text,
        )
    }

    @Test
    fun `editing a draft still autosaves immediately and never sets hasUnsavedChanges`() = runTest(dispatcher) {
        val repository = RoomCartographyEntryRepository(database.cartographyEntryDao())
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val draftId = viewModel.uiState.value.editingEntry!!.id

        viewModel.onTextChanged("Draft text.")
        advanceUntilIdle()

        assertFalse(
            "a draft's own edits are never gated behind Save — unchanged from before this dispatch",
            viewModel.uiState.value.hasUnsavedChanges,
        )
        assertEquals("Draft text.", repository.getById(draftId).getOrThrow()?.text)

        viewModel.onCloseEntry()

        assertEquals(
            "backing out of a draft still does not prompt — it persists and appears in Drafts, unchanged",
            listOf(draftId),
            viewModel.uiState.value.draftEntries.map { it.id },
        )
    }

    // --- Pending-edit-and-fixes dispatch, Item 1: "Save as draft" demotes and closes -----------------

    @Test
    fun `onSaveEntryAsDraft demotes a committed entry's pending edit onto the same row, moves it to Drafts, and closes the editor`() = runTest(dispatcher) {
        val repository = RoomCartographyEntryRepository(database.cartographyEntryDao())
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val entryId = viewModel.uiState.value.editingEntry!!.id

        viewModel.onFinishEntry()
        advanceUntilIdle()

        viewModel.onTextChanged("Pending edit, backgrounded.")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.onSaveEntryAsDraft()
        advanceUntilIdle()

        assertEquals(
            "demoting closes the editor — the owner's own correction: a consequential change like this must be visible, not left open silently rendering in a different mode",
            null,
            viewModel.uiState.value.editingEntry,
        )
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        assertTrue(
            "the entry must leave the Entries list",
            viewModel.uiState.value.entries.none { it.id == entryId },
        )
        assertEquals(
            "and appear under Drafts, same row (same id), with the edit in place",
            listOf(entryId to "Pending edit, backgrounded."),
            viewModel.uiState.value.draftEntries.map { it.id to it.text },
        )
        val stored = repository.getById(entryId).getOrThrow()!!
        assertTrue("the database itself must reflect the demotion", stored.isDraft)
        assertEquals("Pending edit, backgrounded.", stored.text)
    }

    @Test
    fun `onSaveEntryAsDraft is a no-op for a draft`() = runTest(dispatcher) {
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val draftId = viewModel.uiState.value.editingEntry!!.id

        viewModel.onSaveEntryAsDraft()
        advanceUntilIdle()

        assertEquals("a draft has nothing to demote — the editor must stay open", draftId, viewModel.uiState.value.editingEntry?.id)
    }

    // ── Restore (dispatch 2026-09-28-137, item 6): a reload the caller can wait for ──

    @Test
    fun `loadEntries returns a Job, and once it is joined the entries written behind the screen's back are listed`() = runTest(dispatcher) {
        advanceUntilIdle()
        shownEntryRepository.save(savedEntry("restored-entry")).getOrThrow() // a restore writes the store, not this ViewModel

        viewModel.loadEntries().join()

        assertEquals(listOf("restored-entry"), viewModel.uiState.value.entries.map { it.id })
        assertEquals(false, viewModel.uiState.value.isLoadingEntries)
    }

    // ── J8: onSetShownOnMap, the one handler that writes shownOnMap ──

    private val shownEntryRepository get() = RoomCartographyEntryRepository(database.cartographyEntryDao())

    private fun savedEntry(id: String, text: String = "A good day.") =
        com.zynergylabs.forager.app.domain.model.CartographyEntry.draft(id = id, date = DAY, updatedAtEpochMillis = 3_000L).copy(isDraft = false, text = text)

    @Test
    fun `showing and hiding a saved entry writes shownOnMap alone and updates the listed entry at once`() = runTest(dispatcher) {
        shownEntryRepository.save(savedEntry("entry-s")).getOrThrow()
        viewModel.loadEntries()
        advanceUntilIdle()

        viewModel.onSetShownOnMap("entry-s", true)
        advanceUntilIdle()
        assertEquals(savedEntry("entry-s").copy(shownOnMap = true), shownEntryRepository.getById("entry-s").getOrThrow())
        assertEquals(true, viewModel.uiState.value.entries.single { it.id == "entry-s" }.shownOnMap)
        assertEquals("not an edit: the stamp is the stored one", 3_000L, viewModel.uiState.value.entries.single().updatedAtEpochMillis)

        viewModel.onSetShownOnMap("entry-s", false)
        advanceUntilIdle()
        assertEquals(false, shownEntryRepository.getById("entry-s").getOrThrow()!!.shownOnMap)
        assertEquals(false, viewModel.uiState.value.entries.single { it.id == "entry-s" }.shownOnMap)
    }

    @Test
    fun `the toggle on the open entry updates it in place, keeps its unsaved edit unsaved, and a later save keeps the toggle`() = runTest(dispatcher) {
        shownEntryRepository.save(savedEntry("entry-o", text = "Stored")).getOrThrow()
        viewModel.loadEntries()
        advanceUntilIdle()
        viewModel.onOpenEntry("entry-o")
        advanceUntilIdle()
        viewModel.onTextChanged("Edited, not saved")
        assertTrue(viewModel.uiState.value.hasUnsavedChanges)

        viewModel.onSetShownOnMap("entry-o", true)
        advanceUntilIdle()
        val open = viewModel.uiState.value.editingEntry!!
        assertEquals(true, open.shownOnMap)
        assertEquals("the edit is still in the open entry", "Edited, not saved", open.text)
        assertTrue("and still unsaved", viewModel.uiState.value.hasUnsavedChanges)
        val stored = shownEntryRepository.getById("entry-o").getOrThrow()!!
        assertEquals("the store has the toggle", true, stored.shownOnMap)
        assertEquals("and not the unsaved edit", "Stored", stored.text)

        viewModel.onSaveEntry()
        advanceUntilIdle()
        val saved = shownEntryRepository.getById("entry-o").getOrThrow()!!
        assertEquals("Edited, not saved", saved.text)
        assertEquals("saving the edit did not undo the toggle", true, saved.shownOnMap)
    }

    @Test
    fun `a draft is never shown on the map`() = runTest(dispatcher) {
        val draft = com.zynergylabs.forager.app.domain.model.CartographyEntry.draft(id = "entry-d", date = DAY, updatedAtEpochMillis = 3_000L)
        shownEntryRepository.save(draft).getOrThrow()
        shownEntryRepository.save(savedEntry("entry-s")).getOrThrow()
        viewModel.loadEntries()
        advanceUntilIdle()

        viewModel.onSetShownOnMap("entry-d", true)
        viewModel.onSetShownOnMap("entry-s", true)
        advanceUntilIdle()
        assertEquals(false, shownEntryRepository.getById("entry-d").getOrThrow()!!.shownOnMap)
        assertEquals(false, viewModel.uiState.value.draftEntries.single().shownOnMap)
        // The saved one beside it was shown, so the draft's refusal is the rule, not a handler that does nothing.
        assertEquals(true, shownEntryRepository.getById("entry-s").getOrThrow()!!.shownOnMap)
    }

    // ── J8, continuation 2026-09-28-65 (the owner: "Set it to "Changes not applied. Try again.""): a
    // failed shownOnMap write has its own message, and the existing save failure keeps its own. ──

    /** A ViewModel like [viewModel]'s, over [repository] instead of the Room one. */
    private fun viewModelOver(repository: com.zynergylabs.forager.app.domain.CartographyEntryRepository): CartographyViewModel {
        val mushroomLogRepository = RoomMushroomLogRepository(database.mushroomLogDao())
        return CartographyViewModel(
            getEntries = GetCartographyEntriesUseCase(repository),
            getDraftEntries = GetCartographyDraftEntriesUseCase(repository),
            createEntry = CreateCartographyEntryUseCase(repository, now = { FIXED_NOW }, idGenerator = { "entry-${nextEntryId++}" }),
            saveEntry = SaveCartographyEntryUseCase(repository, now = { saveNow }),
            getEntry = GetCartographyEntryUseCase(repository),
            commitEntry = CommitCartographyEntryUseCase(repository, now = { FIXED_NOW }),
            deleteEntry = DeleteCartographyEntryUseCase(repository),
            getDerivedTrip = GetDerivedTripUseCase(
                mushroomLogRepository = mushroomLogRepository,
                trackRepository = RoomTrackRepository(database.trackDao()),
                waypointRepository = RoomWaypointRepository(database.waypointDao()),
                offlineRegionDayIndex = RoomOfflineRegionDayIndex(database.offlineRegionDao()),
            ),
            getTripReportOfflineRegions = GetTripReportOfflineRegionsUseCase(StubOfflineMapRepository),
            computeTrackStatistics = ComputeTrackStatisticsUseCase(),
            setShownOnMap = SetCartographyEntryShownOnMapUseCase(repository),
            now = { FIXED_NOW },
        )
    }

    @Test
    fun `a failed Show or Hide on map surfaces exactly Changes not applied, Try again, in its own message, not the save one`() = runTest(dispatcher) {
        shownEntryRepository.save(savedEntry("entry-s")).getOrThrow()
        val failingWrite = object : com.zynergylabs.forager.app.domain.CartographyEntryRepository by shownEntryRepository {
            override suspend fun setShownOnMap(id: String, shown: Boolean): Result<Unit> = Result.failure(IllegalStateException("write refused"))
        }
        val failing = viewModelOver(failingWrite)
        failing.loadEntries()
        advanceUntilIdle()

        failing.onSetShownOnMap("entry-s", true)
        advanceUntilIdle()
        assertEquals("Changes not applied. Try again.", failing.uiState.value.shownOnMapErrorMessage)
        assertEquals("the save message is not used for it", null, failing.uiState.value.saveErrorMessage)
        assertEquals("nothing changed on screen", false, failing.uiState.value.entries.single().shownOnMap)

        failing.onShownOnMapErrorDismissed()
        assertEquals(null, failing.uiState.value.shownOnMapErrorMessage)
    }

    @Test
    fun `a failed save still surfaces Couldn't save your changes in the save message, and never the map message`() = runTest(dispatcher) {
        shownEntryRepository.save(savedEntry("entry-o", text = "Stored")).getOrThrow()
        val failingSave = object : com.zynergylabs.forager.app.domain.CartographyEntryRepository by shownEntryRepository {
            override suspend fun save(entry: com.zynergylabs.forager.app.domain.model.CartographyEntry): Result<Unit> = Result.failure(IllegalStateException("write refused"))
        }
        val failing = viewModelOver(failingSave)
        failing.loadEntries()
        advanceUntilIdle()
        failing.onOpenEntry("entry-o")
        advanceUntilIdle()
        failing.onTextChanged("Edited")

        failing.onSaveEntry()
        advanceUntilIdle()
        assertEquals("Couldn't save your changes.", failing.uiState.value.saveErrorMessage)
        assertEquals(null, failing.uiState.value.shownOnMapErrorMessage)
    }

    /**
     * Intent 2026-09-28-68, continuation 2026-09-28-76 (the planner's ruling): a successful Discard
     * clears a save failure's message, as every other success path does, so a stale message cannot
     * outlive it. Observable only here: the Journal's Toast clears the message the moment it shows,
     * and the leave prompt that offers Discard is only on screen while the Journal is, so on screen
     * the message is always gone before Discard can be touched. Through the ViewModel's own entry
     * points, with a store that refuses the save and then reads the entry back.
     */
    @Test
    fun `a successful Discard clears a save failure's message still pending`() = runTest(dispatcher) {
        shownEntryRepository.save(savedEntry("entry-dc", text = "Stored")).getOrThrow()
        val refusingSaves = object : com.zynergylabs.forager.app.domain.CartographyEntryRepository by shownEntryRepository {
            override suspend fun save(entry: com.zynergylabs.forager.app.domain.model.CartographyEntry): Result<Unit> = Result.failure(IllegalStateException("write refused"))
        }
        val vm = viewModelOver(refusingSaves)
        vm.loadEntries()
        advanceUntilIdle()
        vm.onOpenEntry("entry-dc")
        advanceUntilIdle()
        vm.onTextChanged("Edited")
        vm.onSaveEntry()
        advanceUntilIdle()
        assertEquals("the refused save left its message", "Couldn't save your changes.", vm.uiState.value.saveErrorMessage)

        vm.onDiscardEntryChanges()
        advanceUntilIdle()

        assertEquals("the Discard succeeded: the entry closed", null, vm.uiState.value.editingEntry)
        assertEquals("the Entries list keeps the stored text", "Stored", vm.uiState.value.entries.single { it.id == "entry-dc" }.text)
        assertEquals("and the message is cleared", null, vm.uiState.value.saveErrorMessage)
    }

    private fun dayStartMillis(): Long = DAY.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()

    private companion object {
        val DAY: LocalDate = LocalDate.of(2026, 8, 1)
        const val FIXED_NOW = 10_000L
    }

    /**
     * Timestamp-filter dispatch, Item 2: a kept track's cached distance/duration/point count is
     * recomputed from the track as the read seam now returns it, on open, and written back — the
     * screen never shows the stale sum. The stale snapshot is planted directly in the database (as
     * every pre-rule entry effectively has one) and the entry list reloaded from disk so the open
     * path reads the planted row, not an in-memory copy. Expected figures by hand: three whole-second
     * points at 44.900/44.901/44.902°N are two steps of 0.001° = 2 × 111.19 m = 222.39 m over
     * 10 000 ms; the two sub-second spikes 3.3 km north are excluded before any of that is summed.
     * Fails with the recompute removed from onOpenEntry (6789.0 stays).
     */
    @Test
    fun `opening an entry recomputes a kept track's snapshot from the filtered track and writes it back`() = runTest(dispatcher) {
        val trackRepository = RoomTrackRepository(database.trackDao())
        val t0 = dayStartMillis()
        val track = Track(id = "track-1", name = "Loop", startedAtEpochMillis = t0, endedAtEpochMillis = t0 + 60_000L, points = emptyList())
        trackRepository.create(track).getOrThrow()
        trackRepository.end(track.id, t0 + 60_000L).getOrThrow()
        trackRepository.appendPoints(
            track.id,
            listOf(
                TrackPoint(lat = 44.900, lng = -120.59375, altitude = null, accuracyMeters = null, timestampEpochMillis = t0),
                TrackPoint(lat = 44.930, lng = -120.59375, altitude = 111.6, accuracyMeters = null, timestampEpochMillis = t0 + 2_500L),
                TrackPoint(lat = 44.901, lng = -120.59375, altitude = null, accuracyMeters = null, timestampEpochMillis = t0 + 5_000L),
                TrackPoint(lat = 44.930, lng = -120.59375, altitude = 111.6, accuracyMeters = null, timestampEpochMillis = t0 + 7_250L),
                TrackPoint(lat = 44.902, lng = -120.59375, altitude = null, accuracyMeters = null, timestampEpochMillis = t0 + 10_000L),
            ),
        ).getOrThrow()

        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val entry = viewModel.uiState.value.editingEntry!!
        val decision = entry.trackDecisions.single { it.trackId == "track-1" }

        // Plant a stale, unfiltered-era snapshot directly and reload from disk.
        val stale = entry.copy(trackDecisions = listOf(decision.copy(distanceMeters = 6789.0, durationMillis = 99_000L, pointCount = 5)))
        val entryRepository = RoomCartographyEntryRepository(database.cartographyEntryDao())
        entryRepository.save(stale).getOrThrow()
        viewModel.onCloseEntry()
        viewModel.loadEntries()
        advanceUntilIdle()
        assertEquals(6789.0, viewModel.uiState.value.draftEntries.single { it.id == entry.id }.trackDecisions.single().distanceMeters, 0.0)

        viewModel.onOpenEntry(entry.id)
        advanceUntilIdle()

        val opened = viewModel.uiState.value.editingEntry!!.trackDecisions.single()
        assertEquals(222.39, opened.distanceMeters, 0.05)
        assertEquals(10_000L, opened.durationMillis)
        assertEquals(3, opened.pointCount)
        assertFalse(viewModel.uiState.value.hasUnsavedChanges)

        val persisted = entryRepository.getById(entry.id).getOrThrow()!!.trackDecisions.single()
        assertEquals(222.39, persisted.distanceMeters, 0.05)
        assertEquals(3, persisted.pointCount)
    }

    // ── Data part A (dispatch 2026-09-28-667): the "In this entry" panel's group switches ──

    /**
     * One recorded walk with its own Start, End and a dropped waypoint, a waypoint dropped with no
     * recording, and a find, all on [DAY]. Whole-second point times, so the read seam keeps every point.
     */
    private suspend fun seedWalkDay() {
        val trackRepository = RoomTrackRepository(database.trackDao())
        val waypointRepository = RoomWaypointRepository(database.waypointDao())
        val t0 = dayStartMillis() + 9 * 3_600_000L
        trackRepository.create(Track(id = "track-1", name = "Ridge Loop", startedAtEpochMillis = t0, endedAtEpochMillis = t0 + 110_000L, points = emptyList())).getOrThrow()
        trackRepository.appendPoints(
            "track-1",
            (0 until 12).map { i -> TrackPoint(lat = 44.9 + 0.001 * i, lng = -120.59375, altitude = 100.0 + 5.0 * i, accuracyMeters = 5f, timestampEpochMillis = t0 + i * 10_000L) },
        ).getOrThrow()
        trackRepository.end("track-1", t0 + 110_000L).getOrThrow()
        waypointRepository.save(Waypoint(id = "wp-start", lat = 44.9, lng = -120.59375, altitude = null, name = "Start", note = "", createdAtEpochMillis = t0, trackId = "track-1", designation = com.zynergylabs.forager.app.domain.model.WaypointDesignation.ORIGIN)).getOrThrow()
        waypointRepository.save(Waypoint(id = "wp-end", lat = 44.911, lng = -120.59375, altitude = null, name = "End", note = "", createdAtEpochMillis = t0 + 110_000L, trackId = "track-1", designation = com.zynergylabs.forager.app.domain.model.WaypointDesignation.END)).getOrThrow()
        waypointRepository.save(Waypoint(id = "wp-dropped", lat = 44.905, lng = -120.59375, altitude = null, name = "Big fir", note = "", createdAtEpochMillis = t0 + 50_000L, trackId = "track-1")).getOrThrow()
        waypointRepository.save(Waypoint(id = "wp-loose", lat = 45.1, lng = -120.79375, altitude = null, name = "Creek pin", note = "", createdAtEpochMillis = t0 + 3_600_000L)).getOrThrow()
        RoomMushroomLogRepository(database.mushroomLogDao()).save(MushroomLogEntry.draft(id = "find-1", location = LatLng(45.4, -121.19375), date = DAY).copy(isDraft = false)).getOrThrow()
    }

    private fun keptById(entry: com.zynergylabs.forager.app.domain.model.CartographyEntry): Map<String, Boolean> =
        entry.trackDecisions.associate { it.trackId to it.kept } +
            entry.waypointDecisions.associate { it.waypointId to it.kept } +
            entry.findDecisions.associate { it.findId to it.kept }

    /**
     * The Tracks switch reaches the track and every waypoint whose record names it (its Start, its End
     * and the one dropped while it recorded), and nothing else. A draft stores it at once, as every
     * draft change does. Fails if the group's members come out of [com.zynergylabs.forager.app.domain.entryContentsOf]
     * wrong (a waypoint grouped by the wrong rule) or if the setter writes anything but `kept = false`.
     */
    @Test
    fun `the Tracks switch leaves out the track with its Start, End and dropped waypoint, and nothing else`() = runTest(dispatcher) {
        seedWalkDay()
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val id = viewModel.uiState.value.editingEntry!!.id

        viewModel.onSetEntryGroupIncluded(EntryGroup.TRACKS, included = false)
        advanceUntilIdle()

        val expected = mapOf(
            "track-1" to false, "wp-start" to false, "wp-end" to false, "wp-dropped" to false,
            "wp-loose" to true, "find-1" to true,
        )
        assertEquals(expected, keptById(viewModel.uiState.value.editingEntry!!))
        val stored = RoomCartographyEntryRepository(database.cartographyEntryDao()).getById(id).getOrThrow()!!
        assertEquals("the draft stored it", expected, keptById(stored))

        viewModel.onSetEntryGroupIncluded(EntryGroup.TRACKS, included = true)
        advanceUntilIdle()
        assertEquals("and turning it back on includes them all again", expected.mapValues { true }, keptById(viewModel.uiState.value.editingEntry!!))
    }

    /** A saved entry's changes wait for Save (the device-check patch's policy), group switches included. */
    @Test
    fun `a group switch on a saved entry marks it unsaved and stores nothing until Save`() = runTest(dispatcher) {
        seedWalkDay()
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        viewModel.onFinishEntry()
        advanceUntilIdle()
        val id = viewModel.uiState.value.editingEntry!!.id
        assertFalse(viewModel.uiState.value.editingEntry!!.isDraft)

        viewModel.onSetEntryGroupIncluded(EntryGroup.FINDS, included = false)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals(false, viewModel.uiState.value.editingEntry!!.findDecisions.single().kept)
        val repository = RoomCartographyEntryRepository(database.cartographyEntryDao())
        assertEquals("not stored yet", true, repository.getById(id).getOrThrow()!!.findDecisions.single().kept)

        viewModel.onSaveEntry()
        advanceUntilIdle()
        assertEquals("stored on Save", false, repository.getById(id).getOrThrow()!!.findDecisions.single().kept)
    }

    /**
     * A switch set to the state its group is already in writes nothing, so it can not mark a saved entry
     * unsaved. Fails if the setter moves the decision to the end of its list the way the per-item setters
     * do, since the reordered entry no longer equals the stored one.
     */
    @Test
    fun `a group switch already in the asked-for state changes nothing`() = runTest(dispatcher) {
        seedWalkDay()
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        viewModel.onFinishEntry()
        advanceUntilIdle()
        val before = viewModel.uiState.value.editingEntry!!

        viewModel.onSetEntryGroupIncluded(EntryGroup.TRACKS, included = true)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.hasUnsavedChanges)
        assertEquals(before, viewModel.uiState.value.editingEntry)
    }

    /**
     * A waypoint added to the day after the entry was started is new (no decision). The Waypoints switch
     * settles it with the rest of its group: it gets a decision, left out, beside the loose waypoint
     * already there. The walk's own waypoints are in Tracks and keep theirs.
     */
    @Test
    fun `a group switch settles the group's new items too`() = runTest(dispatcher) {
        seedWalkDay()
        viewModel.onStartEntry(DAY)
        advanceUntilIdle()
        val id = viewModel.uiState.value.editingEntry!!.id
        RoomWaypointRepository(database.waypointDao()).save(
            Waypoint(id = "wp-later", lat = 45.2, lng = -120.89375, altitude = null, name = "Later pin", note = "", createdAtEpochMillis = dayStartMillis() + 15 * 3_600_000L),
        ).getOrThrow()
        viewModel.onCloseEntry()
        viewModel.onOpenEntry(id)
        advanceUntilIdle()
        assertTrue("wp-later starts with no decision", viewModel.uiState.value.editingEntry!!.waypointDecisions.none { it.waypointId == "wp-later" })

        viewModel.onSetEntryGroupIncluded(EntryGroup.WAYPOINTS, included = false)
        advanceUntilIdle()

        val decisions = viewModel.uiState.value.editingEntry!!.waypointDecisions.associate { it.waypointId to it.kept }
        assertEquals(mapOf("wp-start" to true, "wp-end" to true, "wp-dropped" to true, "wp-loose" to false, "wp-later" to false), decisions)
    }

}

/** Reports no regions on disk — this test file never exercises offline-region trip-report coverage, only tracks/waypoints/finds. */
private object StubOfflineMapRepository : OfflineMapRepository {
    override suspend fun readForBudget() = listedOnlyBudgetRead()
    override suspend fun download(name: String, region: Region, onProgress: (downloaded: Int, total: Int) -> Unit): Result<OfflineRegionSummary> =
        error("not used by this test")

    override suspend fun deleteRegion(id: Long): Result<Unit> = error("not used by this test")

    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = Result.success(emptyList())
}
