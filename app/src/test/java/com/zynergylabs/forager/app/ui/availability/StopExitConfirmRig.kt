package com.zynergylabs.forager.app.ui.availability

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.zynergylabs.forager.app.domain.CompassProvider
import com.zynergylabs.forager.app.domain.CompassReading
import com.zynergylabs.forager.app.domain.ComputeTrueHeadingUseCase
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.DeclinationProvider
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.HeadingUncertainty
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.WaypointNavigation
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import com.zynergylabs.forager.app.ui.map.MapSlot
import com.zynergylabs.forager.app.ui.theme.ForagerTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.rules.ExternalResource
import org.robolectric.Shadows

/**
 * Dispatch 2026-12-05-01 (RECORD -2288, -2293): the real [AvailabilityScreen], given what `MainActivity` gives it from the
 * recording ViewModel, with the Stop and Return callbacks counted. The state is live, so a test can end a recording or a return
 * under an open sheet or prompt. Tags and words are written out here rather than read from the production constants, so the
 * tests compiled, and were seen red, before the sheet existed.
 */
internal class StopExitConfirmRig(private val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>) {

    var recording by mutableStateOf(true)
    var returning by mutableStateOf(false)
    var arrivalHeld by mutableStateOf(false)
    /** For the screenshots: the app's own theme, light or dark; `null` leaves the screen unthemed, as the other tests here have it. */
    var dark: Boolean? = null
    var recordCalls = 0
    var returnCalls = 0
    /** Review S1 (RECORD -2296): a waypoint navigation, set by a test, and how often its end was asked for. */
    var waypointNavigation by mutableStateOf<WaypointNavigation?>(null)
    var stopWaypointCalls = 0
    /** The theme's error colour, read in composition, for the sheet's "Stop recording" (RECORD -2296). */
    var errorColour: Color = Color.Unspecified

    private val t = 1_700_000_000_000L
    // A made-up place at 0° 0°: no real location in this fixture or in the screenshots it makes.
    private val start = Waypoint(id = "origin", lat = 0.0, lng = 0.0, altitude = null, name = "Start", note = "", createdAtEpochMillis = t, trackId = "t1", designation = WaypointDesignation.ORIGIN)
    private val creek = Waypoint(id = WAYPOINT_ID, lat = 0.002, lng = 0.0, altitude = null, name = "Creek pin", note = "", createdAtEpochMillis = t)
    private val fix = LocationFix.Update(lat = 0.001, lng = 0.0, altitude = 50.0, accuracyMeters = 4f, timestampEpochMillis = t, provider = FixProvider.GPS)

    /** A stand-in map with a visible pattern, so a screenshot shows the 80% chrome over it. */
    private val map: MapSlot = { _, _, _, _, _, _, _, _, modifier ->
        Box(modifier.testTag(MAP_TAG)) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Color(0xFFD8D4C8))
                var x = -size.height
                while (x < size.width) {
                    drawLine(Color(0xFF7A3FB0), Offset(x, 0f), Offset(x + size.height, size.height), strokeWidth = 18f)
                    x += 90f
                }
            }
        }
    }

    fun setScreen() {
        composeRule.setContent { Screen() }
        composeRule.waitForIdle()
    }

    @Composable
    fun Screen() {
        val theme = dark
        if (theme == null) Bare() else ForagerTheme(darkTheme = theme) { Bare() }
    }

    @Composable
    private fun Bare() {
        val error = MaterialTheme.colorScheme.error
        SideEffect { errorColour = error }
        AvailabilityScreen(
            uiState = AvailabilityUiState(liveFix = fix, waypointNavigation = waypointNavigation),
            recording = AvailabilityScreenRecording(
                isRecording = recording,
                onToggleRecording = { recordCalls++ },
            ),
            records = AvailabilityScreenRecords(waypoints = listOf(start, creek), waypointsLoaded = true),
            navigation = AvailabilityScreenNavigation(
                isReturning = returning,
                isArrivalHeld = arrivalHeld,
                navigationTarget = start,
                returnRoute = ReturnRoute.Pending,
                routeLine = null,
                onToggleReturning = { returnCalls++ },
                onStopWaypointNavigation = { stopWaypointCalls++ },
            ),
            compassProvider = FixedCompass,
            computeTrueHeading = ComputeTrueHeadingUseCase(NoDeclination),
            currentTime = CurrentTimeProvider { t + 1_000L },
            mapSlot = map,
            searchInputs = AvailabilityScreenSearchInputs(
                onUseCurrentLocation = {},
                onManualLatChanged = {},
                onManualLngChanged = {},
                onSearchManualCoordinates = {},
                onRadiusChanged = {},
                onMonthSelected = {},
                onMapTabSelected = {},
                onSeasonalTabSelected = {},
                onTaxonSearchQueryChanged = {},
                onTaxonSearchResultSelected = {},
                onDismissTaxonSuggestions = {},
                onReopenTaxonSuggestions = {},
                onPlaceTripPin = { _, _, _ -> },
                onDeletePlannedTrip = {},
                onRecentSearchSelected = {},
            ),
            offlineMaps = AvailabilityScreenOfflineMaps(
                onOfflineMapLatChanged = {},
                onOfflineMapLngChanged = {},
                onOfflineMapRadiusChanged = {},
                onOfflineMapNameChanged = {},
                onOfflineMapsOpened = {},
                onDownloadOfflineMaps = {},
                onDeleteOfflineRegion = {},
            ),
            settings = AvailabilityScreenSettings(
                onNightModeMapsChanged = {},
                onThemeModeChanged = {},
            ),
        )
    }

    /** A real touch at the centre of [tag]'s node, hit-tested like a finger (CLAUDE.md: a semantic click asserts wiring, not routing). */
    fun touch(tag: String) {
        composeRule.onNodeWithTag(tag, useUnmergedTree = true).performTouchInput { click(center) }
        composeRule.waitForIdle()
    }

    /** A real touch near the top of the sheet's own window: its scrim, above the sheet. */
    fun touchScrim() {
        composeRule.onNode(androidx.compose.ui.test.isRoot() and androidx.compose.ui.test.hasAnyDescendant(hasTestTag(STOP_SHEET_TAG)))
            .performTouchInput { click(Offset(width / 2f, height * 0.1f)) }
        composeRule.waitForIdle()
    }

    fun pressBack() {
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    fun count(tag: String): Int = composeRule.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().size

    private object FixedCompass : CompassProvider {
        override val heading: Flow<CompassReading?> = MutableStateFlow(CompassReading(0f, HeadingUncertainty.Estimated(2f), 0L))
    }

    private object NoDeclination : DeclinationProvider {
        override fun declinationDegrees(latitude: Double, longitude: Double, altitudeMeters: Double?, epochMillis: Long): Float = 0f
    }

    companion object {
        const val MAP_TAG = "stop-exit-confirm-map"
        const val WAYPOINT_ID = "wp-1"
        const val RECORD_TAG = "control-pill-record"
        const val RETURN_TAG = "control-pill-return-to-vehicle"
        const val HUD_EXIT_TAG = "navigation-hud-exit"
        const val STOP_SHEET_TAG = "stop-recording-sheet"
        const val STOP_SHEET_STOP_TAG = "stop-recording-sheet-stop"
        const val STOP_SHEET_KEEP_TAG = "stop-recording-sheet-keep"
        const val EXIT_PROMPT_TAG = "exit-navigation-prompt"
        const val EXIT_PROMPT_EXIT_TAG = "exit-navigation-prompt-exit"
        const val EXIT_PROMPT_KEEP_TAG = "exit-navigation-prompt-keep"

        fun declareHostActivity() = object : ExternalResource() {
            override fun before() {
                val app = ApplicationProvider.getApplicationContext<Application>()
                Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
            }
        }
    }
}
