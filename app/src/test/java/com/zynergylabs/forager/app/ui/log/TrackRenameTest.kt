package com.zynergylabs.forager.app.ui.log

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.domain.AbandonedTrackSweepOnce
import com.zynergylabs.forager.app.domain.Alert
import com.zynergylabs.forager.app.domain.AlertAudibility
import com.zynergylabs.forager.app.domain.AlertAudibilityState
import com.zynergylabs.forager.app.domain.ComputeReturnToStartUseCase
import com.zynergylabs.forager.app.domain.CreateWaypointUseCase
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.DeleteTrackUseCase
import com.zynergylabs.forager.app.domain.DeleteWaypointUseCase
import com.zynergylabs.forager.app.domain.EndAbandonedTracksUseCase
import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.FakeEntryReferenceCountSource
import com.zynergylabs.forager.app.domain.GetTrackOriginWaypointUseCase
import com.zynergylabs.forager.app.domain.GetTracksUseCase
import com.zynergylabs.forager.app.domain.GetWaypointsUseCase
import com.zynergylabs.forager.app.domain.InMemoryKeptTrackPaths
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.LocationTracker
import com.zynergylabs.forager.app.domain.ReturnWatch
import com.zynergylabs.forager.app.domain.RingerMode
import com.zynergylabs.forager.app.domain.StartTrackUseCase
import com.zynergylabs.forager.app.domain.TrackRepository
import com.zynergylabs.forager.app.domain.WaypointRepository
import com.zynergylabs.forager.app.domain.model.DistanceUnit
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.ui.availability.AvailabilityUiState
import com.zynergylabs.forager.app.ui.format.displayDateTime
import com.zynergylabs.forager.app.ui.map.MapSlot
import com.zynergylabs.forager.app.ui.track.RENAME_TRACK_FAILED_MESSAGE
import com.zynergylabs.forager.app.ui.track.TRACK_RENAME_DIALOG_TAG
import com.zynergylabs.forager.app.ui.track.TRACK_RENAME_ERROR_TAG
import com.zynergylabs.forager.app.ui.track.TrackRenaming
import com.zynergylabs.forager.app.ui.track.TRACK_RENAME_FIELD_TAG
import com.zynergylabs.forager.app.ui.track.TrackRecordingViewModel
import com.zynergylabs.forager.app.ui.track.trackExportRowTag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Dispatch 2026-12-06-02, renaming a track. The owner's words: **"Rename on both"** (Forager-iOS RECORD -338); the wordings
 * **"Rename"**, **"Rename track"**, the start time until typed in, **"Cancel"**, **"Save"** (-339); RECORD -2309: **"Button in
 * details sheet (Recommended)"** (beside Share and Delete, also while recording), **"All tracks (Recommended)"** (a blank name
 * shows the start time), **"Couldn't rename track."** ("Approved as written"); 2026-12-08: **"Keep the prompt open, error inside
 * (Recommended)"** (a failed save keeps the prompt open, the typed name kept, the line under the field).
 *
 * Driven through the real [RecordsTab], its real details sheet and the real [TrackRecordingViewModel] over a fake repository
 * that logs every rename. The Rename button and Save are real touches. Every write assertion reads the repository's own log.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
class TrackRenameTest {

    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val declareHostActivity = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            Shadows.shadowOf(app.packageManager)
                .addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(declareHostActivity).around(composeRule)

    private val calls = mutableListOf<String>()
    private val loggedFailures = mutableListOf<String>()
    private lateinit var trackViewModel: TrackRecordingViewModel
    private lateinit var trackRepository: TrackRenameTrackRepository

    private fun setScreen(failRename: Boolean = false) {
        trackRepository = TrackRenameTrackRepository(listOf(NAMED_TRACK, UNNAMED_TRACK, RECORDING_TRACK, IMPORTED_TRACK), calls, failRename)
        val waypointRepository = TrackRenameWaypointRepository
        trackViewModel = TrackRecordingViewModel(
            trackRepository = trackRepository,
            startTrack = StartTrackUseCase(trackRepository, currentTime = TR_TIME, idGenerator = { "track-new" }),
            getWaypoints = GetWaypointsUseCase(waypointRepository),
            createWaypoint = CreateWaypointUseCase(waypointRepository, currentTime = TR_TIME, idGenerator = { "wp-new" }),
            deleteWaypoint = DeleteWaypointUseCase(waypointRepository),
            deleteTrack = DeleteTrackUseCase(trackRepository, waypointRepository, InMemoryKeptTrackPaths()),
            getTrackOriginWaypoint = GetTrackOriginWaypointUseCase(trackRepository, waypointRepository),
            alreadyRecordingMessage = "Forager is already recording a track. Stop it before starting another.",
            abandonedTrackSweepOnce = AbandonedTrackSweepOnce(EndAbandonedTracksUseCase(trackRepository, { null }, { _, _, _ -> }), processStartedAtEpochMillis = 0L),
            computeReturnToStart = ComputeReturnToStartUseCase(),
            locationTracker = TrackRenameNoOpLocationTracker,
            getTracks = GetTracksUseCase(trackRepository),
            returnWatch = ReturnWatch(ComputeReturnToStartUseCase(), { _: Alert -> }),
            alertAudibility = TrackRenameAudible,
            errorLog = ErrorLog { tag, message, _ -> loggedFailures += "$tag: $message" },
            entryReferenceCounts = FakeEntryReferenceCountSource(tracks = emptyMap()),
        )
        trackViewModel.loadTracks()
        composeRule.setContent {
            val track by trackViewModel.uiState.collectAsState()
            Box(modifier = Modifier.fillMaxSize()) {
                RecordsTab(
                    waypoints = emptyList(),
                    waypointsErrorMessage = null,
                    onDeleteWaypoint = {},
                    availabilityUiState = AvailabilityUiState(),
                    distanceUnit = DistanceUnit.KILOMETERS,
                    currentTime = CurrentTimeProvider { 0L },
                    mapSlot = TR_STUB_MAP,
                    night = false,
                    onOfflineMapRegionPicked = {},
                    onOfflineMapRadiusChanged = {},
                    onOfflineMapNameChanged = {},
                    onOfflineMapsOpened = {},
                    onDownloadOfflineMaps = {},
                    onDeleteOfflineRegion = {},
                    // What MainActivity passes.
                    tracks = track.visibleTracks,
                    onTracksOpened = trackViewModel::loadTracks,
                    onDeleteTrack = trackViewModel::requestRemoveTrack,
                    trackRenaming = TrackRenaming(
                        state = track.trackRename,
                        onRename = trackViewModel::renameTrack,
                        onDone = trackViewModel::clearTrackRename,
                    ),
                    tracksErrorMessage = track.tracksErrorMessage,
                    findsContent = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(recordsFilterChipTestTag(RecordsSubTab.RECORDED_TRACKS)).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun openDetails(id: String) {
        composeRule.onNodeWithTag(trackExportRowTag(id)).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    private fun touchRename() {
        composeRule.onNodeWithTag(RECORD_DETAILS_RENAME_TAG).assert(hasText("Rename")).performTouchInput { click() }
        composeRule.waitForIdle()
    }

    private fun touchDialogButton(label: String) {
        composeRule.onNode(hasText(label) and hasAnyAncestor(hasTestTag(TRACK_RENAME_DIALOG_TAG))).performTouchInput { click() }
        composeRule.waitForIdle()
    }

    private fun rowTitleShown(id: String, title: String) =
        composeRule.onNode(hasText(title) and hasAnyAncestor(hasTestTag(trackExportRowTag(id))), useUnmergedTree = true).assertExists()

    @Test
    fun `a finished track's sheet has Rename beside Share and Delete, opening Rename track with its name filled in`() {
        setScreen()
        openDetails("t-named")

        composeRule.onNodeWithTag(RECORD_DETAILS_SHARE_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(RECORD_DETAILS_DELETE_TAG).assertIsDisplayed()
        touchRename()

        composeRule.onNodeWithTag(TRACK_RENAME_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNode(hasText("Rename track") and hasAnyAncestor(hasTestTag(TRACK_RENAME_DIALOG_TAG))).assertIsDisplayed()
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).assert(hasText("Ridge walk"))
        composeRule.onNode(hasText("Cancel") and hasAnyAncestor(hasTestTag(TRACK_RENAME_DIALOG_TAG))).assertIsDisplayed()
        composeRule.onNode(hasText("Save") and hasAnyAncestor(hasTestTag(TRACK_RENAME_DIALOG_TAG))).assertIsDisplayed()
    }

    @Test
    fun `Cancel closes the prompt and writes nothing`() {
        setScreen()
        openDetails("t-named")
        touchRename()
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).performTextReplacement("Something else")

        touchDialogButton("Cancel")

        composeRule.onNodeWithTag(TRACK_RENAME_DIALOG_TAG).assertDoesNotExist()
        assertEquals(emptyList<String>(), calls)
    }

    @Test
    fun `Save writes the trimmed name and the row and the sheet read it`() {
        setScreen()
        openDetails("t-unnamed")
        touchRename()
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).performTextReplacement("  Creek walk  ")

        touchDialogButton("Save")

        assertEquals(listOf("rename:t-unnamed:Creek walk"), calls)
        composeRule.onNodeWithTag(TRACK_RENAME_DIALOG_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(RECORD_DETAILS_TITLE_TAG).assert(hasText("Creek walk"))
        rowTitleShown("t-unnamed", "Creek walk")
    }

    @Test
    fun `an unnamed track's field is empty and shows its start time until typed in`() {
        setScreen()
        openDetails("t-unnamed")
        touchRename()

        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).assert(hasText(displayDateTime(UNNAMED_TRACK.startedAtEpochMillis, false)))
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).performTextReplacement("x")
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).assert(hasText("x"))
    }

    @Test
    fun `a cleared name saves no name, and the track reads its start time again`() {
        setScreen()
        openDetails("t-named")
        touchRename()
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).performTextClearance()

        touchDialogButton("Save")

        assertEquals(listOf("rename:t-named:null"), calls)
        val startTime = displayDateTime(NAMED_TRACK.startedAtEpochMillis, false)
        composeRule.onNodeWithTag(RECORD_DETAILS_TITLE_TAG).assert(hasText(startTime))
        rowTitleShown("t-named", startTime)
    }

    @Test
    fun `the keyboard's Done saves`() {
        setScreen()
        openDetails("t-named")
        touchRename()
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).performTextReplacement("Ridge loop")

        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).performImeAction()
        composeRule.waitForIdle()

        assertEquals(listOf("rename:t-named:Ridge loop"), calls)
        composeRule.onNodeWithTag(TRACK_RENAME_DIALOG_TAG).assertDoesNotExist()
    }

    @Test
    fun `a track still recording has Rename, and no Delete, and renames`() {
        setScreen()
        openDetails("t-rec")

        composeRule.onNodeWithTag(RECORD_DETAILS_DELETE_TAG).assertDoesNotExist()
        touchRename()
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).performTextReplacement("Live walk")
        touchDialogButton("Save")

        assertEquals(listOf("rename:t-rec:Live walk"), calls)
    }

    @Test
    fun `an imported track renames too, and a cleared name shows its start time`() {
        setScreen()
        openDetails("t-imported")
        touchRename()
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).assert(hasText("From a file"))
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).performTextClearance()

        touchDialogButton("Save")

        assertEquals(listOf("rename:t-imported:null"), calls)
        composeRule.onNodeWithTag(RECORD_DETAILS_TITLE_TAG).assert(hasText(displayDateTime(IMPORTED_TRACK.startedAtEpochMillis, false)))
    }

    // ── A failed rename: the owner, 2026-12-08, "Keep the prompt open, error inside (Recommended)" (independent review S2) ──

    private fun failedLine() =
        composeRule.onNode(hasText(RENAME_TRACK_FAILED_MESSAGE) and hasAnyAncestor(hasTestTag(TRACK_RENAME_DIALOG_TAG)))

    @Test
    fun `a failed save keeps the prompt open with the typed name and Couldn't rename track under the field`() {
        setScreen(failRename = true)
        openDetails("t-named")
        touchRename()
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).performTextReplacement("Creek walk")

        touchDialogButton("Save")

        assertEquals("Couldn't rename track.", RENAME_TRACK_FAILED_MESSAGE)
        assertEquals(listOf("rename:t-named:Creek walk"), calls)
        composeRule.onNodeWithTag(TRACK_RENAME_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).assert(hasText("Creek walk"))
        failedLine().assertIsDisplayed()
        assertEquals("Ridge walk", trackViewModel.uiState.value.tracks.single { it.id == "t-named" }.name)
        composeRule.onNodeWithTag(RECORD_DETAILS_TITLE_TAG).assert(hasText("Ridge walk"))
        assertEquals(true, loggedFailures.any { it.contains("t-named") })
    }

    @Test
    fun `the failure line is announced as a live region, in the error colour's place under the field`() {
        setScreen(failRename = true)
        openDetails("t-named")
        touchRename()
        touchDialogButton("Save")

        val node = composeRule.onNodeWithTag(TRACK_RENAME_ERROR_TAG, useUnmergedTree = true).assert(hasText(RENAME_TRACK_FAILED_MESSAGE)).fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, node.config[SemanticsProperties.LiveRegion])
    }

    @Test
    fun `the line above the list is not used for a rename failure`() {
        setScreen(failRename = true)
        openDetails("t-named")
        touchRename()
        touchDialogButton("Save")

        assertNull(trackViewModel.uiState.value.tracksErrorMessage)
        assertEquals(1, composeRule.onAllNodes(hasText(RENAME_TRACK_FAILED_MESSAGE)).fetchSemanticsNodes().size)
    }

    @Test
    fun `Save can be retried after a failure, and a success then closes the prompt`() {
        setScreen(failRename = true)
        openDetails("t-named")
        touchRename()
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).performTextReplacement("Creek walk")
        touchDialogButton("Save")
        failedLine().assertIsDisplayed()

        trackRepository.failRename = false
        touchDialogButton("Save")

        assertEquals(listOf("rename:t-named:Creek walk", "rename:t-named:Creek walk"), calls)
        composeRule.onNodeWithTag(TRACK_RENAME_DIALOG_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(RECORD_DETAILS_TITLE_TAG).assert(hasText("Creek walk"))
    }

    @Test
    fun `Cancel after a failure closes the prompt, writes nothing more, and the next prompt opens clean`() {
        setScreen(failRename = true)
        openDetails("t-named")
        touchRename()
        touchDialogButton("Save")
        failedLine().assertIsDisplayed()

        touchDialogButton("Cancel")

        composeRule.onNodeWithTag(TRACK_RENAME_DIALOG_TAG).assertDoesNotExist()
        assertEquals(listOf("rename:t-named:Ridge walk"), calls)
        touchRename()
        failedLine().assertDoesNotExist()
        composeRule.onNodeWithTag(TRACK_RENAME_FIELD_TAG).assert(hasText("Ridge walk"))
    }
}

private val TR_TIME = CurrentTimeProvider { 1_000L }
private val TR_STUB_MAP: MapSlot = { _, _, _, _, _, _, _, _, modifier -> Box(modifier) }

private val NAMED_TRACK = Track(
    id = "t-named",
    name = "Ridge walk",
    startedAtEpochMillis = 1_758_100_000_000L,
    endedAtEpochMillis = 1_758_103_600_000L,
    points = listOf(TrackPoint(45.5, -121.7, null, null, 1_758_100_000_000L), TrackPoint(45.51, -121.71, null, null, 1_758_100_060_000L)),
)
private val UNNAMED_TRACK = NAMED_TRACK.copy(id = "t-unnamed", name = null, startedAtEpochMillis = 1_758_000_000_000L, endedAtEpochMillis = 1_758_003_600_000L)

/** No end time: still recording. */
private val RECORDING_TRACK = NAMED_TRACK.copy(id = "t-rec", name = null, startedAtEpochMillis = 1_758_200_000_000L, endedAtEpochMillis = null)

private val IMPORTED_TRACK = NAMED_TRACK.copy(id = "t-imported", name = "From a file", startedAtEpochMillis = 1_757_900_000_000L, endedAtEpochMillis = 1_757_903_600_000L, importedAtEpochMillis = 1_758_300_000_000L)

private object TrackRenameNoOpLocationTracker : LocationTracker {
    override val fixes: Flow<LocationFix> = emptyFlow()
}

private object TrackRenameAudible : AlertAudibility {
    override fun current(): AlertAudibilityState =
        AlertAudibilityState(ringerMode = RingerMode.NORMAL, doNotDisturbOn = false, notificationsEnabled = true)
}

/** Tracks kept in memory; every rename is appended to [calls] as "rename:<id>:<name>", failed or not. */
private class TrackRenameTrackRepository(initial: List<Track>, private val calls: MutableList<String>, var failRename: Boolean) : TrackRepository {
    private val tracks = initial.toMutableList()

    override suspend fun rename(trackId: String, name: String?): Result<Unit> {
        calls += "rename:$trackId:$name"
        if (failRename) return Result.failure(IllegalStateException("disk full"))
        val index = tracks.indexOfFirst { it.id == trackId }
        if (index >= 0) tracks[index] = tracks[index].copy(name = name)
        return Result.success(Unit)
    }

    override suspend fun getAll(): Result<List<Track>> = Result.success(tracks.toList())
    override suspend fun getById(id: String): Result<Track?> = Result.success(tracks.firstOrNull { it.id == id })
    override suspend fun getFullRecord(id: String): Result<List<TrackPointRecord>> = Result.success(emptyList())
    override suspend fun getForDay(dayStartInclusiveEpochMillis: Long, dayEndExclusiveEpochMillis: Long): Result<List<Track>> = Result.success(emptyList())
    override suspend fun create(track: Track): Result<Unit> = Result.failure(UnsupportedOperationException("recording is not part of this test's path"))
    override suspend fun appendPoints(trackId: String, points: List<TrackPoint>): Result<Unit> = Result.success(Unit)
    override suspend fun end(trackId: String, endedAtEpochMillis: Long): Result<Unit> = Result.success(Unit)
    override suspend fun setOriginWaypoint(trackId: String, waypointId: String): Result<Unit> = Result.success(Unit)
    override suspend fun delete(id: String): Result<Unit> = Result.success(Unit)
}

private object TrackRenameWaypointRepository : WaypointRepository {
    override suspend fun getAll(): Result<List<Waypoint>> = Result.success(emptyList())
    override suspend fun getForDay(dayStartInclusiveEpochMillis: Long, dayEndExclusiveEpochMillis: Long): Result<List<Waypoint>> = Result.success(emptyList())
    override suspend fun getById(id: String): Result<Waypoint?> = Result.success(null)
    override suspend fun getForTrack(trackId: String): Result<List<Waypoint>> = Result.success(emptyList())
    override suspend fun detachFromTrack(trackId: String): Result<Unit> = Result.success(Unit)
    override suspend fun save(waypoint: Waypoint): Result<Unit> = Result.success(Unit)
    override suspend fun delete(id: String): Result<Unit> = Result.success(Unit)
}
