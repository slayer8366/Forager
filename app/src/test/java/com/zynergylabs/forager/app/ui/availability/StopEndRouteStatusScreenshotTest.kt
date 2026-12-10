package com.zynergylabs.forager.app.ui.availability

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.domain.CompassProvider
import com.zynergylabs.forager.app.domain.CompassReading
import com.zynergylabs.forager.app.domain.ComputeTrueHeadingUseCase
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.DeclinationProvider
import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.HeadingUncertainty
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.RouteHome
import com.zynergylabs.forager.app.domain.RouteWithheldReason
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import com.zynergylabs.forager.app.ui.map.MapSlot
import com.zynergylabs.forager.app.ui.theme.ForagerTheme
import com.zynergylabs.forager.app.ui.track.RecordingNotice
import com.zynergylabs.forager.app.ui.track.TRACK_END_FAILED_MESSAGE
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pictures of the two messages of 2026-12-10, light and dark, on the real [AvailabilityScreen], written to
 * build/test-results/testDebugUnitTest/stop-end-route-status/: the HUD with "Unable to calculate route" when the track was
 * never read (no "Try again"), and "Couldn't save the end of your track. ..." in the screen's snackbar, on the Maps tab and in
 * the Journal. Robolectric draws no insets and a stand-in map. Synthetic coordinates.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StopEndRouteStatusScreenshotTest {

    private val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val declareHostActivity = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(declareHostActivity).around(composeRule)

    private val t = 1_700_000_000_000L
    private val fix = LocationFix.Update(lat = 45.52, lng = -122.68, altitude = 50.0, accuracyMeters = 12.5f, timestampEpochMillis = t, provider = FixProvider.GPS)
    private val start = Waypoint(id = "origin", lat = 45.53, lng = -122.68, altitude = null, name = "Start", note = "", createdAtEpochMillis = t, trackId = "t1", designation = WaypointDesignation.ORIGIN)
    private val map: MapSlot = { _, _, _, _, _, _, _, _, modifier -> Box(modifier) }

    private fun write(name: String) {
        val out: Bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("build/test-results/testDebugUnitTest/stop-end-route-status").apply { mkdirs() }
        val file = File(dir, "$name.png")
        file.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SCREENSHOT|${file.absolutePath}|${out.width}x${out.height}")
        assertTrue("the screenshot $name was written", file.length() > 0)
    }

    private fun setScreen(dark: Boolean, returning: Boolean, notice: RecordingNotice?, reason: RouteWithheldReason = RouteWithheldReason.TRACK_NOT_READ) {
        composeRule.setContent {
            ForagerTheme(darkTheme = dark) {
                AvailabilityScreen(
                    uiState = AvailabilityUiState(liveFix = fix).withFixHeight(),
                    recording = AvailabilityScreenRecording(isRecording = returning, trackEndFailedNotice = notice),
                    navigation = AvailabilityScreenNavigation(
                        isReturning = returning,
                        navigationTarget = if (returning) start else null,
                        // What MainActivity passes once the route tick withholds the route for a track never read.
                        returnRoute = returnRouteOf(RouteHome.Withheld(reason, null)),
                        wayBackUnavailable = returning,
                    ),
                    compassProvider = Compass,
                    computeTrueHeading = ComputeTrueHeadingUseCase(NoDeclination),
                    currentTime = CurrentTimeProvider { t + 1_000L },
                    mapSlot = map,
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
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.waitForIdle()
    }

    private fun hud(dark: Boolean) {
        setScreen(dark, returning = true, notice = null)
        assertTrue(composeRule.onAllNodesWithText(ROUTE_UNAVAILABLE_TEXT).fetchSemanticsNodes().isNotEmpty())
        assertEquals("no Try again", 0, composeRule.onAllNodesWithText(ROUTE_RETRY_TEXT).fetchSemanticsNodes().size)
        write(if (dark) "hud-route-unavailable-dark" else "hud-route-unavailable-light")
    }

    private var noticeState = androidx.compose.runtime.mutableStateOf<RecordingNotice?>(null)

    private fun setNotice() {
        composeRule.runOnIdle { noticeState.value = RecordingNotice(1, TRACK_END_FAILED_MESSAGE) }
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
    }

    /** For comparison (independent review): the existing withheld reasons on the same card, the same status line. */
    private fun existing(reason: RouteWithheldReason, name: String) {
        setScreen(dark = false, returning = true, notice = null, reason = reason)
        assertTrue(composeRule.onAllNodesWithText(ROUTE_UNAVAILABLE_TEXT).fetchSemanticsNodes().isNotEmpty())
        write(name)
    }

    @Test fun `for comparison, a route withheld with no usable points, light`() = existing(RouteWithheldReason.NO_USABLE_POINTS, "hud-existing-no-usable-points-light")

    @Test fun `for comparison, a route withheld off the route, with Try again, light`() = existing(RouteWithheldReason.OFF_ROUTE, "hud-existing-off-route-light")

    @Test fun `the HUD, the track never read, light`() = hud(dark = false)

    @Test fun `the HUD, the track never read, dark`() = hud(dark = true)

    @Test fun `the end not saved, on the Maps tab, light`() = noticeShot(dark = false, journal = false)

    @Test fun `the end not saved, on the Maps tab, dark`() = noticeShot(dark = true, journal = false)

    @Test fun `the end not saved, in the Journal, light`() = noticeShot(dark = false, journal = true)

    @Test fun `the end not saved, in the Journal, dark`() = noticeShot(dark = true, journal = true)

    /** The notice set from state, so it arrives after the screen is up, on the tab the test chose. */
    private fun noticeShot(dark: Boolean, journal: Boolean) {
        composeRule.setContent {
            ForagerTheme(darkTheme = dark) {
                AvailabilityScreen(
                    uiState = AvailabilityUiState(liveFix = fix).withFixHeight(),
                    recording = AvailabilityScreenRecording(isRecording = false, trackEndFailedNotice = noticeState.value),
                    compassProvider = Compass,
                    computeTrueHeading = ComputeTrueHeadingUseCase(NoDeclination),
                    currentTime = CurrentTimeProvider { t + 1_000L },
                    mapSlot = map,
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
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(2_000)
        composeRule.waitForIdle()
        if (journal) {
            composeRule.onNodeWithText("Journal").performClick()
            composeRule.mainClock.advanceTimeBy(1_000)
            composeRule.waitForIdle()
        }
        setNotice()
        assertEquals(1, composeRule.onAllNodesWithText(TRACK_END_FAILED_MESSAGE).fetchSemanticsNodes().size)
        val where = if (journal) "journal" else "maps"
        write(if (dark) "end-not-saved-$where-dark" else "end-not-saved-$where-light")
    }

    private object Compass : CompassProvider {
        override val heading: Flow<CompassReading?> = MutableStateFlow(CompassReading(45f, HeadingUncertainty.Estimated(2f), 0L))
    }

    private object NoDeclination : DeclinationProvider {
        override fun declinationDegrees(latitude: Double, longitude: Double, altitudeMeters: Double?, epochMillis: Long): Float = 0f
    }
}
