package com.zynergylabs.forager.app.ui.availability

import android.app.Application
import android.content.ComponentName
import android.view.Surface
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.ui.log.RecordsSubTab
import com.zynergylabs.forager.app.ui.log.recordsFilterChipTestTag
import com.zynergylabs.forager.app.ui.map.PanRecordingMapSlot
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
import org.robolectric.shadows.ShadowDisplay

/*
 * Dispatch 2026-10-17-09, RECORD -1243 and -1245: the offline-maps download screen, in landscape and in portrait. The owner,
 * on landscape: "Trim the top text out, the design is intuitive to use without explaining (3 times). Add at the bottom the
 * note on the Continental US vector map. Have the user be faced with the optional name box at top with the radius slider
 * shown." To the three lines as listed: "Option 1, but do the same for portrait". To the tile budget line: "Keep the figure,
 * drop the explanation (Recommended)".
 *
 * Driven through the real screen (`AvailabilityScreen`), reaching the screen through Journal, Records and its Offline maps
 * chip, as `LandscapeOfflinePickerTest` does.
 */

/** The continental-US sentence, word for word from the instruction it was the first sentence of (RECORD -1245). */
private const val US_NOTE = "Offline downloads cover the continental United States with vector map data."

abstract class OfflineMapsPanelTextTests(private val landscape: Boolean) {
    protected val composeRule = createComposeRule()

    private val declareHostActivity = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(declareHostActivity).around(composeRule)

    private val uiState = mutableStateOf(AvailabilityUiState())
    private val map = PanRecordingMapSlot(panTo = LatLng(45.7, -122.9))

    protected fun setScreen() {
        Shadows.shadowOf(ShadowDisplay.getDefaultDisplay()).setRotation(if (landscape) Surface.ROTATION_90 else Surface.ROTATION_0)
        composeRule.setContent {
            AvailabilityScreen(
                uiState = uiState.value,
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
                    onOfflineMapLatChanged = { uiState.value = uiState.value.copy(offlineMapLatText = it) },
                    onOfflineMapLngChanged = { uiState.value = uiState.value.copy(offlineMapLngText = it) },
                    onOfflineMapRadiusChanged = { uiState.value = uiState.value.copy(offlineMapRadiusKm = it, offlineMapRadiusTouched = true) },
                    onOfflineMapNameChanged = {},
                    onOfflineMapsOpened = {},
                    onDownloadOfflineMaps = {},
                    onDeleteOfflineRegion = {},
                ),
                settings = AvailabilityScreenSettings(
                    onNightModeMapsChanged = {},
                    onThemeModeChanged = {},
                ),
                mapSlot = map.slot,
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Records").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(recordsFilterChipTestTag(RecordsSubTab.OFFLINE_MAPS)).performClick()
        composeRule.waitForIdle()
    }

    private fun absent(text: String, substring: Boolean = true): Boolean =
        composeRule.onAllNodes(hasText(text, substring = substring), useUnmergedTree = true).fetchSemanticsNodes().isEmpty()

    private fun textBounds(text: String): DpRect = composeRule.onNode(hasText(text), useUnmergedTree = true).getUnclippedBoundsInRoot()

    @Test
    fun `the three explanatory lines at the top are gone, before and after a pick`() {
        setScreen()
        assertTrue("the instruction (\"Pan the map below…\") is gone", absent("Pan the map below"))
        assertTrue("the centre-pin instruction is gone from this screen", absent("Pan the map to position the pin, then confirm."))
        assertTrue("\"No location picked yet…\" is gone", absent("No location picked yet"))
        // A pick: the picked form of the same line is gone too. Since dispatch 2026-10-18-03 the pick is Download Maps' (this
        // screen has no OK); was `onNodeWithText("OK").performClick()`. Its confirmation is closed again by its own Cancel.
        // A semantic click, as OK's was: in landscape Download Maps is pinned outside the scrolling part (no scroll to it).
        composeRule.onNodeWithText("Download Maps").performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Cancel") and hasAnyAncestor(isDialog())).performClick()
        composeRule.waitForIdle()
        assertTrue("a pick was confirmed (the screen has a region to download)", uiState.value.offlineMapLatText.isNotEmpty())
        assertTrue("\"Download region: …\" is gone", absent("Download region:"))
    }

    @Test
    fun `the tile budget line keeps the figure and drops the explanation`() {
        setScreen()
        assertTrue("the figure stays", !absent("Tile budget: 0 / "))
        assertTrue("the explanation is gone", absent("Sizes don't add up"))
        assertTrue("and its second half", absent("overlapping regions share tiles"))
    }

    /**
     * T1 (dispatch 2026-10-26-21 Amendment 1, RECORD -1703): with one 24 km Trail Map v3 area downloaded, whose MapLibre count
     * (10240) holds the official-trails band's tiles beside the basemap's, the budget line reads the area's estimate (5120,
     * the 24 km literal at 49.60 N in AvailabilityViewModelOfflineMapsTest), and the picker's warning counts what is left
     * from that same figure: 880, not the -4240 MapLibre's count would leave.
     */
    @Test
    fun `the budget line and the picker's warning count a v3 area by its estimate`() {
        uiState.value = uiState.value.copy(
            offlineMapRadiusKm = 24,
            offlineRegions = listOf(
                OfflineRegionSummary(
                    id = 9L, name = "North edge", region = Region(lat = 49.60, lng = -121.903875, radiusKm = 24),
                    minZoom = OfflineMapRepository.MIN_ZOOM, maxZoom = OfflineMapRepository.MAX_ZOOM,
                    tileCount = 10_240, sizeBytes = 90_000_000L, createdAtEpochMillis = 1_755_000_000_000L,
                ),
            ),
        )
        setScreen()
        assertTrue("the budget line counts the area by its estimate", !absent("Tile budget: 5120 / 6000", substring = false))
        assertTrue("the picker's warning counts what is left from the same figure", !absent("exceeds your remaining budget of 880"))
        assertTrue("and MapLibre's count shows nowhere", absent("10240"))
    }

    /**
     * Dispatch 2026-12-21-01 (the planner's call 3): the tiles of regions the store keeps on disk without listing them count
     * in both of the picker's figures, as the download's gate counts them, with the same words. One 24 km area within 0.01
     * of 0,0 (estimate 2156) and 3,500 kept tiles: the budget line reads 5656, and what is left is 344.
     */
    @Test
    fun `the budget line and the picker's warning count the regions kept on disk but not listed`() {
        uiState.value = uiState.value.copy(
            offlineMapRadiusKm = 24,
            offlineRegions = listOf(
                OfflineRegionSummary(
                    id = 21L, name = "Area 21", region = Region(lat = 0.003, lng = -0.002, radiusKm = 24),
                    minZoom = OfflineMapRepository.MIN_ZOOM, maxZoom = OfflineMapRepository.MAX_ZOOM,
                    tileCount = 2_156, sizeBytes = 30_000_000L, createdAtEpochMillis = 1_755_000_000_000L,
                ),
            ),
            offlineKeptUnlistedTiles = 3_500L,
        )
        setScreen()
        assertTrue("the budget line counts the kept tiles", !absent("Tile budget: 5656 / 6000", substring = false))
        assertTrue("the picker's warning counts what is left after them", !absent("exceeds your remaining budget of 344"))
    }

    @Test
    fun `the continental-US note is the last line, under the downloaded-maps section`() {
        setScreen()
        val note = textBounds(US_NOTE)
        val emptyState = textBounds("No maps downloaded yet. Pan the map to an area and tap Download Maps.")
        val budget = composeRule.onNode(hasText("Tile budget:", substring = true), useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("the note $note is under the downloaded-maps section's last line $emptyState", note.top >= emptyState.bottom - 0.5.dp)
        assertTrue("and under the budget line $budget", note.top >= budget.bottom - 0.5.dp)
        assertEquals("the note appears once, as its own line", 1, composeRule.onAllNodes(hasText(US_NOTE), useUnmergedTree = true).fetchSemanticsNodes().size)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w823dp-h384dp-land")
class OfflineMapsPanelTextLandscapeTest : OfflineMapsPanelTextTests(landscape = true) {
    /**
     * RECORD -1243 (the owner: "Have the user be faced with the optional name box at top with the radius slider shown"): the
     * controls side opens scrolled to its top, the Name box first in it and the slider wholly in view, with no drag.
     */
    @Test
    fun `landscape - the controls open with the Name box first and the radius slider in view`() {
        setScreen()
        val area = composeRule.onNodeWithTag(OFFLINE_PICKER_CONTROLS_SCROLL_TAG).getUnclippedBoundsInRoot()
        val name = composeRule.onNode(hasSetTextAction(), useUnmergedTree = true).getUnclippedBoundsInRoot()
        val slider = composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).getUnclippedBoundsInRoot()
        assertTrue("the Name box $name is the first thing in the controls $area (within 16 dp of its top)", name.top >= area.top - 0.5.dp && name.top <= area.top + 16.dp)
        assertTrue("the slider $slider is wholly in view in the controls $area without a drag", slider.top >= area.top - 0.5.dp && slider.bottom <= area.bottom + 0.5.dp)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class OfflineMapsPanelTextPortraitTest : OfflineMapsPanelTextTests(landscape = false)
