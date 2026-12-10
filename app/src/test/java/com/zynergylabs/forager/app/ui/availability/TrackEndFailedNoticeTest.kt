package com.zynergylabs.forager.app.ui.availability

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.domain.CompassProvider
import com.zynergylabs.forager.app.domain.CompassReading
import com.zynergylabs.forager.app.domain.ComputeTrueHeadingUseCase
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.DeclinationProvider
import com.zynergylabs.forager.app.domain.HeadingUncertainty
import com.zynergylabs.forager.app.ui.map.MapSlot
import com.zynergylabs.forager.app.ui.track.RecordingNotice
import com.zynergylabs.forager.app.ui.track.TRACK_END_FAILED_MESSAGE
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * A Stop whose end could not be saved, told in the screen's one snackbar host (the owner, 2026-12-10: "Tell me, on both
 * phones", the words verbatim; the planner's call: the notice-with-id snackbar, seen wherever the person is, Journal included,
 * once, a live region for TalkBack). On the real [AvailabilityScreen].
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w384dp-h823dp-xxhdpi")
class TrackEndFailedNoticeTest {

    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val declareHostActivity = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(declareHostActivity).around(composeRule)

    private var notice by mutableStateOf<RecordingNotice?>(null)
    private var withdrawn by mutableStateOf<Int?>(null)
    private var shownCalls = 0
    private val map: MapSlot = { _, _, _, _, _, _, _, _, modifier -> Box(modifier) }

    private fun setScreen() {
        val viewModel = mapLayersViewModel()
        composeRule.setContent {
            val state by viewModel.uiState.collectAsState()
            AvailabilityScreen(
                uiState = state,
                searchInputs = AvailabilityScreenSearchInputs(
                    onUseCurrentLocation = {}, onManualLatChanged = {}, onManualLngChanged = {}, onSearchManualCoordinates = {},
                    onRadiusChanged = {}, onMonthSelected = {}, onMapTabSelected = {}, onSeasonalTabSelected = {},
                    onTaxonSearchQueryChanged = {}, onTaxonSearchResultSelected = {}, onDismissTaxonSuggestions = {},
                    onReopenTaxonSuggestions = {}, onPlaceTripPin = { _, _, _ -> }, onDeletePlannedTrip = {}, onRecentSearchSelected = {},
                ),
                offlineMaps = AvailabilityScreenOfflineMaps(
                    onOfflineMapLatChanged = {}, onOfflineMapLngChanged = {}, onOfflineMapRadiusChanged = {},
                    onOfflineMapNameChanged = {}, onOfflineMapsOpened = {}, onDownloadOfflineMaps = {}, onDeleteOfflineRegion = {},
                ),
                settings = AvailabilityScreenSettings(onNightModeMapsChanged = {}, onThemeModeChanged = {}),
                recording = AvailabilityScreenRecording(
                    isRecording = false,
                    trackEndFailedNotice = notice,
                    // What MainActivity passes: the ViewModel forgets the notice, so it is not shown again.
                    onTrackEndFailedNoticeShown = { shownCalls++; notice = null },
                    trackEndFailedNoticeWithdrawn = withdrawn,
                ),
                mapSlot = map,
                compassProvider = FixedCompass,
                computeTrueHeading = ComputeTrueHeadingUseCase(NoDeclination),
                currentTime = CurrentTimeProvider { 1_700_000_000_000L },
            )
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `the owner's words, exactly`() {
        assertEquals("Couldn't save the end of your track. It will be saved the next time Forager opens.", TRACK_END_FAILED_MESSAGE)
    }

    @Test
    fun `on the Maps tab the words show once, and the notice is forgotten as it shows`() {
        setScreen()
        composeRule.runOnIdle { notice = RecordingNotice(id = 1, message = TRACK_END_FAILED_MESSAGE) }
        composeRule.waitForIdle()

        assertEquals(1, composeRule.onAllNodesWithText(TRACK_END_FAILED_MESSAGE).fetchSemanticsNodes().size)
        assertEquals(1, shownCalls)
    }

    @Test
    fun `in the Journal, after a Stop from the notification, the words show there`() {
        setScreen()
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.waitForIdle()

        composeRule.runOnIdle { notice = RecordingNotice(id = 1, message = TRACK_END_FAILED_MESSAGE) }
        composeRule.waitForIdle()

        assertEquals(1, composeRule.onAllNodesWithText(TRACK_END_FAILED_MESSAGE).fetchSemanticsNodes().size)
        assertEquals(1, shownCalls)
    }

    @Test
    fun `the snackbar is a polite live region, so TalkBack announces it`() {
        setScreen()
        composeRule.runOnIdle { notice = RecordingNotice(id = 1, message = TRACK_END_FAILED_MESSAGE) }
        composeRule.waitForIdle()

        val live = composeRule.onAllNodes(androidx.compose.ui.test.hasText(TRACK_END_FAILED_MESSAGE).let { text ->
            androidx.compose.ui.test.SemanticsMatcher("a live region holding the words") { node ->
                var n: androidx.compose.ui.semantics.SemanticsNode? = node
                var found = false
                while (n != null && !found) {
                    found = n.config.getOrNull(SemanticsProperties.LiveRegion) == LiveRegionMode.Polite
                    n = n.parent
                }
                found && text.matches(node)
            }
        }, useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(1, live.size)
    }

    @Test
    fun `the words go when the end is saved later, though the snackbar waits to be dismissed`() {
        setScreen()
        composeRule.runOnIdle { notice = RecordingNotice(id = 7, message = TRACK_END_FAILED_MESSAGE) }
        composeRule.waitForIdle()
        assertEquals("precondition: showing", 1, composeRule.onAllNodesWithText(TRACK_END_FAILED_MESSAGE).fetchSemanticsNodes().size)

        composeRule.runOnIdle { withdrawn = 7 }
        composeRule.waitForIdle()

        assertEquals(0, composeRule.onAllNodesWithText(TRACK_END_FAILED_MESSAGE).fetchSemanticsNodes().size)
    }

    @Test
    fun `withdrawing another notice's id leaves these words up`() {
        setScreen()
        composeRule.runOnIdle { notice = RecordingNotice(id = 7, message = TRACK_END_FAILED_MESSAGE) }
        composeRule.waitForIdle()

        composeRule.runOnIdle { withdrawn = 6 }
        composeRule.waitForIdle()

        assertEquals(1, composeRule.onAllNodesWithText(TRACK_END_FAILED_MESSAGE).fetchSemanticsNodes().size)
    }

    private object FixedCompass : CompassProvider {
        override val heading: Flow<CompassReading?> = MutableStateFlow(CompassReading(0f, HeadingUncertainty.Estimated(2f), 0L))
    }

    private object NoDeclination : DeclinationProvider {
        override fun declinationDegrees(latitude: Double, longitude: Double, altitudeMeters: Double?, epochMillis: Long): Float = 0f
    }
}
