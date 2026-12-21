package com.zynergylabs.forager.app.ui.availability

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.zynergylabs.forager.app.domain.CompassProvider
import com.zynergylabs.forager.app.domain.CompassReading
import com.zynergylabs.forager.app.domain.ComputeFruitingLagDistributionUseCase
import com.zynergylabs.forager.app.domain.ComputeTripWindowsUseCase
import com.zynergylabs.forager.app.domain.DeletePlannedTripUseCase
import com.zynergylabs.forager.app.domain.AppThemePreferenceRepository
import com.zynergylabs.forager.app.domain.NoEntryReferenceCounts
import com.zynergylabs.forager.app.domain.UnitSystemPreferenceRepository
import com.zynergylabs.forager.app.domain.GetAvailabilityUseCase
import com.zynergylabs.forager.app.domain.GetConditionsUseCase
import com.zynergylabs.forager.app.domain.GetPlannedTripsUseCase
import com.zynergylabs.forager.app.domain.GetRecentSearchesUseCase
import com.zynergylabs.forager.app.domain.GetSeasonalPatternUseCase
import com.zynergylabs.forager.app.domain.GetSightingsUseCase
import com.zynergylabs.forager.app.domain.GetTodaysForecastUseCase
import com.zynergylabs.forager.app.domain.GetTripWindowsUseCase
import com.zynergylabs.forager.app.domain.HistoricalWeatherProvider
import com.zynergylabs.forager.app.domain.InMemorySearchCacheRepository
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.LocationProvider
import com.zynergylabs.forager.app.domain.LocationResult
import com.zynergylabs.forager.app.domain.LocationTracker
import com.zynergylabs.forager.app.domain.DEFAULT_STALE_THRESHOLD_DAYS
import com.zynergylabs.forager.app.domain.MapPreferencesRepository
import com.zynergylabs.forager.app.domain.MushroomRepository
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.PlannedTripRepository
import com.zynergylabs.forager.app.domain.PredictAvailabilityUseCase
import com.zynergylabs.forager.app.domain.SavePlannedTripUseCase
import com.zynergylabs.forager.app.domain.SearchTaxaUseCase
import com.zynergylabs.forager.app.domain.TaxonSearchRepository
import com.zynergylabs.forager.app.domain.TripPlanningWeatherProvider
import com.zynergylabs.forager.app.domain.WeatherProvider
import com.zynergylabs.forager.app.domain.listedOnlyBudgetRead
import com.zynergylabs.forager.app.domain.model.AppThemeMode
import com.zynergylabs.forager.app.domain.model.ConditionsSummary
import com.zynergylabs.forager.app.domain.model.DailyWeather
import com.zynergylabs.forager.app.domain.model.DistanceUnit
import com.zynergylabs.forager.app.domain.model.UnitSystem
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.PlannedTrip
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Sighting
import com.zynergylabs.forager.app.domain.model.SightingsPage
import com.zynergylabs.forager.app.domain.model.SpeciesObservationCount
import com.zynergylabs.forager.app.domain.model.TaxonFilter
import com.zynergylabs.forager.app.domain.model.TaxonSearchResult
import com.zynergylabs.forager.app.domain.model.WeatherSeries
import com.zynergylabs.forager.app.domain.model.CartographyEntry
import com.zynergylabs.forager.app.ui.log.CartographyUiState
import com.zynergylabs.forager.app.ui.log.MushroomLogUiState
import com.zynergylabs.forager.app.ui.map.MapSlot
import androidx.lifecycle.Lifecycle
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

/**
 * System back on the compact layout, driven through the real
 * [androidx.activity.ComponentActivity.getOnBackPressedDispatcher] rather than by calling a
 * callback directly — the whole point of this suite is verifying the *priority* several
 * independently-declared [androidx.activity.compose.BackHandler]s resolve to when more than one is
 * enabled at once (e.g. the drawer open while the map is also fullscreen), which only the real
 * dispatcher's own stack can settle. Reasoning about `BackHandler` registration order is exactly
 * the kind of thing CLAUDE.md's "see the failure... don't describe code that wasn't actually read"
 * warns against trusting unverified.
 *
 * The rule: back always unwinds one step toward "home" (Maps tab, chrome visible, drawer closed)
 * before the exit-confirmation handler ever sees it. See `AvailabilityScreen`'s own back-handling
 * block, `CompactMapTab`'s `AddActionTile` handler, `JournalTab`'s, and `CompactSettingsTab`'s.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h640dp-xhdpi")
class AvailabilityScreenBackNavigationTest {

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

    private val searchCache = InMemorySearchCacheRepository()
    private lateinit var viewModel: AvailabilityViewModel

    private fun pressBack() {
        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()
    }

    /**
     * Simulates the app backgrounding and the user returning to it — real `ON_STOP`/`ON_RESUME`
     * events driven through the actual Activity lifecycle (`ActivityScenario.moveToState`), the
     * same "the real dispatcher/lifecycle is the only thing that can settle this" reasoning this
     * file's own class doc comment gives for [pressBack] over calling a callback directly.
     * `CREATED` (not `DESTROYED`) is backgrounding, not a real Activity recreation — the View
     * hierarchy and Compose composition stay alive, matching what actually happens when a user
     * presses home or switches apps, as opposed to a config change or process death.
     */
    private fun backgroundThenResume() {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.waitForIdle()
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()
    }

    private fun setScreen(
        logUiState: MushroomLogUiState = MushroomLogUiState(),
        cartographyUiState: CartographyUiState = CartographyUiState(),
        /** Navigation-chrome amendment: a navigating screen (recording, returning, origin set) for the back-chain ordering tests. */
        isReturning: Boolean = false,
        onToggleReturning: () -> Unit = {},
    ) {
        val plannedTripRepository = BackNavInMemoryPlannedTripRepository()
        viewModel = AvailabilityViewModel(
            locationProvider = BackNavUnusedLocationProvider,
            locationTracker = BackNavNoOpLocationTracker,
            getAvailability = GetAvailabilityUseCase(PredictAvailabilityUseCase(BackNavEmptyRepository), searchCache),
            getRecentSearches = GetRecentSearchesUseCase(searchCache),
            getSightings = GetSightingsUseCase(BackNavEmptyRepository),
            searchTaxa = SearchTaxaUseCase(BackNavEmptyRepository),
            getConditions = GetConditionsUseCase(BackNavStubWeatherProvider),
            getTripWindows = GetTripWindowsUseCase(BackNavStubTripPlanningWeatherProvider, ComputeTripWindowsUseCase()),
            getPlannedTrips = GetPlannedTripsUseCase(plannedTripRepository),
            savePlannedTrip = SavePlannedTripUseCase(plannedTripRepository),
            deletePlannedTrip = DeletePlannedTripUseCase(plannedTripRepository),
            getSeasonalPattern = GetSeasonalPatternUseCase(
                GetSightingsUseCase(BackNavEmptyRepository),
                BackNavStubHistoricalWeatherProvider,
                ComputeFruitingLagDistributionUseCase(),
            ),
            offlineMapRepository = BackNavStubOfflineMapRepository,
            mapPreferencesRepository = BackNavStubMapPreferencesRepository,
            unitSystemPreferenceRepository = BackNavStubUnitSystemPreferenceRepository,
            appThemePreferenceRepository = BackNavStubAppThemePreferenceRepository,
            getTodaysForecast = GetTodaysForecastUseCase(BackNavStubTripPlanningWeatherProvider),
            entryReferenceCounts = NoEntryReferenceCounts,
        )
        composeRule.setContent {
            val uiState by viewModel.uiState.collectAsState()
            var logState by remember { mutableStateOf(logUiState) }
            // Back-nav-and-save-flow dispatch: plain local state standing in for
            // CartographyViewModel, mirroring logState's own fixture shape immediately above and
            // CartographyScreenTest's identical fixture — see that file's own setScreen for the
            // fuller reasoning on why a fixture, not a fake/mock, is right for this.
            var cartographyState by remember { mutableStateOf(cartographyUiState) }
            AvailabilityScreen(
                uiState = uiState,
                searchInputs = AvailabilityScreenSearchInputs(
                    onUseCurrentLocation = viewModel::useCurrentLocation,
                    onManualLatChanged = viewModel::onManualLatChanged,
                    onManualLngChanged = viewModel::onManualLngChanged,
                    onSearchManualCoordinates = viewModel::searchManualCoordinates,
                    onRadiusChanged = viewModel::onRadiusChanged,
                    onMonthSelected = viewModel::onMonthSelected,
                    onMapTabSelected = viewModel::onMapTabSelected,
                    onSeasonalTabSelected = viewModel::onSeasonalTabSelected,
                    onTaxonSearchQueryChanged = viewModel::onTaxonSearchQueryChanged,
                    onTaxonSearchResultSelected = viewModel::onTaxonSearchResultSelected,
                    onDismissTaxonSuggestions = viewModel::onDismissTaxonSuggestions,
                    onReopenTaxonSuggestions = viewModel::onReopenTaxonSuggestions,
                    onPlaceTripPin = viewModel::onPlaceTripPin,
                    onDeletePlannedTrip = viewModel::onDeletePlannedTrip,
                    onRecentSearchSelected = viewModel::onRecentSearchSelected,
                ),
                offlineMaps = AvailabilityScreenOfflineMaps(
                    onOfflineMapLatChanged = viewModel::onOfflineMapLatChanged,
                    onOfflineMapLngChanged = viewModel::onOfflineMapLngChanged,
                    onOfflineMapRadiusChanged = viewModel::onOfflineMapRadiusChanged,
                    onOfflineMapNameChanged = viewModel::onOfflineMapNameChanged,
                    onOfflineMapsOpened = viewModel::onOfflineMapsOpened,
                    onDownloadOfflineMaps = viewModel::onDownloadOfflineMaps,
                    onDeleteOfflineRegion = viewModel::onDeleteOfflineRegion,
                ),
                settings = AvailabilityScreenSettings(
                    onNightModeMapsChanged = viewModel::onNightModeMapsChanged,
                    onThemeModeChanged = viewModel::onThemeModeChanged,
                ),
                recording = AvailabilityScreenRecording(
                    isRecording = isReturning,
                ),
                navigation = AvailabilityScreenNavigation(
                    isReturning = isReturning,
                    onToggleReturning = onToggleReturning,
                    navigationTarget = if (isReturning) {
                        com.zynergylabs.forager.app.domain.model.Waypoint(id = "origin", lat = 45.53, lng = -122.68, altitude = null, name = "Start", note = "", createdAtEpochMillis = 1L, trackId = "t1", designation = com.zynergylabs.forager.app.domain.model.WaypointDesignation.ORIGIN)
                    } else {
                        null
                    },
                ),
                findsLog = AvailabilityScreenFindsLog(
                    logUiState = logState,
                    onStartLogEntry = { location, date ->
                        // Workstream L4b: a brand-new entry is a draft, never added to entries at
                        // creation (owner decision #6) — see MushroomLogViewModel.onStartNewEntry's own
                        // doc comment.
                        logState = logState.copy(
                            editingEntry = com.zynergylabs.forager.app.domain.model.MushroomLogEntry.draft(
                                id = "started-entry",
                                location = location,
                                date = date,
                            ),
                        )
                    },
                    onOpenLogEntry = { id -> logState = logState.copy(editingEntry = logState.entries.first { it.id == id }) },
                    onCloseLogEntry = { logState = logState.copy(editingEntry = null) },
                    onLeaveLogEntryEditingIncidentally = {
                        // Workstream L4b: leaving without answering (the back arrow, here) auto-saves
                        // and closes the entry — see MushroomLogViewModel.onLeaveEditingIncidentally's
                        // own doc comment.
                        logState.editingEntry?.let { current ->
                            val committed = current.copy(isDraft = false)
                            logState = logState.copy(
                                entries = if (logState.entries.any { it.id == committed.id }) {
                                    logState.entries.map { if (it.id == committed.id) committed else it }
                                } else {
                                    logState.entries + committed
                                },
                                editingEntry = null,
                            )
                        }
                    },
                ),
                journalEntries = AvailabilityScreenJournalEntries(
                    cartographyUiState = cartographyState,
                    onOpenCartographyEntry = { id ->
                        cartographyState = cartographyState.copy(
                            editingEntry = cartographyState.entries.firstOrNull { it.id == id } ?: cartographyState.draftEntries.firstOrNull { it.id == id },
                        )
                    },
                    onStartCartographyEntry = { date ->
                        val started = CartographyEntry.draft(id = "new-cartography-entry", date = date, updatedAtEpochMillis = 0L)
                        cartographyState = cartographyState.copy(editingEntry = started, draftEntries = cartographyState.draftEntries + started)
                    },
                    onCloseCartographyEntry = {
                        cartographyState.editingEntry?.let { current ->
                            cartographyState = cartographyState.copy(
                                entries = if (!current.isDraft && cartographyState.entries.any { it.id == current.id }) {
                                    cartographyState.entries.map { if (it.id == current.id) current else it }
                                } else {
                                    cartographyState.entries
                                },
                            )
                        }
                        cartographyState = cartographyState.copy(editingEntry = null, hasUnsavedChanges = false)
                    },
                    onCartographyTextChanged = { text ->
                        cartographyState.editingEntry?.let { current ->
                            val edited = current.copy(text = text)
                            cartographyState = cartographyState.copy(editingEntry = edited, hasUnsavedChanges = cartographyState.hasUnsavedChanges || !edited.isDraft)
                        }
                    },
                    onFinishCartographyEntry = {
                        cartographyState.editingEntry?.let { current ->
                            val committed = current.copy(isDraft = false)
                            cartographyState = cartographyState.copy(
                                entries = cartographyState.entries + committed,
                                draftEntries = cartographyState.draftEntries.filterNot { it.id == committed.id },
                                editingEntry = committed,
                            )
                        }
                    },
                    onSaveCartographyEntry = {
                        cartographyState.editingEntry?.let { current ->
                            cartographyState = cartographyState.copy(
                                entries = if (cartographyState.entries.any { it.id == current.id }) {
                                    cartographyState.entries.map { if (it.id == current.id) current else it }
                                } else {
                                    cartographyState.entries + current
                                },
                                hasUnsavedChanges = false,
                            )
                        }
                    },
                    onDiscardCartographyEntryChanges = { cartographyState = cartographyState.copy(editingEntry = null, hasUnsavedChanges = false) },
                    onSaveCartographyEntryAsDraft = {
                        cartographyState.editingEntry?.let { current ->
                            val demoted = current.copy(isDraft = true)
                            cartographyState = cartographyState.copy(
                                entries = cartographyState.entries.filterNot { it.id == demoted.id },
                                draftEntries = cartographyState.draftEntries + demoted,
                            )
                        }
                        cartographyState = cartographyState.copy(editingEntry = null, hasUnsavedChanges = false)
                    },
                    onDeleteCartographyEntry = { id ->
                        cartographyState = cartographyState.copy(
                            entries = cartographyState.entries.filterNot { it.id == id },
                            draftEntries = cartographyState.draftEntries.filterNot { it.id == id },
                            editingEntry = null,
                        )
                    },
                ),
                compassProvider = BackNavFakeCompassProvider,
                mapSlot = BackNavStubMapSlot,
            )
        }
    }

    /**
     * Opens [AdvancedSearchDropdown] via the search summary bar and expands its "Enter coordinates
     * manually" section — map/navigation redesign dispatch C, item 1 moved advanced search out of
     * the Tools drawer entirely, to float over the map from where quick species search used to sit.
     * Most of these were true `performScrollTo()`-free semantic actions before dispatch D promoted
     * radius and month to this dropdown's own top level — that addition pushed "Search this
     * location" below [SearchDropdown]'s own bounded, scrolled viewport on real device
     * configurations, so a `performClick()` against that node's own (correct but now off-screen)
     * bounds reaches nothing actually rendered there; `performScrollTo()` first is what makes that
     * one call reach the real, live button again.
     */
    private fun searchAReferenceRegion() {
        // Latitude and Longitude are the dropdown's first row, with no fold (dispatch
        // 2026-09-28-697), so no header is tapped here.
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).performClick()
        composeRule.onNodeWithText("Latitude").performTextReplacement("45.3736")
        composeRule.onNodeWithText("Longitude").performTextReplacement("-121.6959")
        composeRule.onNodeWithTag(SEARCH_DROPDOWN_SEARCH_COORDINATES_TAG).performScrollTo().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `back closes the open drawer instead of warning to exit`() {
        setScreen()
        composeRule.onNodeWithText("Tools").performClick()
        // "Trip Planner" (the drawer's own first section header) stands in for "the drawer is
        // open" — "Recent searches" doesn't work for this any more: dispatch C moved it into
        // SearchDropdown, over the map, not behind this drawer at all.
        composeRule.onNodeWithText("Trip Planner").assertIsDisplayed()

        pressBack()

        composeRule.onNodeWithText("Trip Planner").assertIsNotDisplayed()
        assertEquals(null, ShadowToast.getTextOfLatestToast())
    }

    /**
     * The top [AdvancedSearchDropdown] (map/navigation redesign dispatch C, item 1 — replaces the
     * old quick species-search panel this test used to cover, per [ActiveSearchSummary]'s own doc
     * comment) had no `BackHandler` at all before the original fix this test guards — a hardware
     * report that back didn't close it, unlike every other nested UI this suite already covers.
     * Same "one step toward home, no exit warning" shape as the drawer test above.
     */
    @Test
    fun `back closes the advanced search dropdown instead of warning to exit`() {
        setScreen()
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).performClick()
        composeRule.onNodeWithTag(SEARCH_DROPDOWN_TAG).assertIsDisplayed()

        pressBack()

        composeRule.onNodeWithTag(SEARCH_DROPDOWN_TAG).assertDoesNotExist()
        assertEquals(null, ShadowToast.getTextOfLatestToast())
    }

    /**
     * Navigation-chrome amendment, the reordering: navigation is the LAST thing backed out of, so
     * with the search dropdown open while navigating, back closes the dropdown and leaves
     * navigation alone — no exit-navigation prompt, no exit. Stage one's handler in CompactMapTab
     * was the deepest registered and exited navigation first; nothing caught it because no test
     * pressed back while navigating with anything else open. Lives here rather than in
     * AvailabilityScreenMapIconStackTest because this fixture's dropdown demonstrably closes on
     * back (the test above), whereas that class's fixture hits the documented Robolectric
     * dismissal failure (docs/audits/2026-08-31-search-dropdown-dismiss-chip-unmount.md): a
     * diagnostic run there showed the dropdown handler taking the press (no prompt, no exit) but
     * the dropdown staying mounted — the harness half of the claim, not the ordering half.
     */
    @Test
    fun `back while navigating with the search dropdown open closes the dropdown first, without asking about navigation`() {
        var exits = 0
        setScreen(isReturning = true, onToggleReturning = { exits++ })
        composeRule.onNodeWithTag(NAVIGATION_HUD_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).performClick()
        composeRule.onNodeWithTag(SEARCH_DROPDOWN_TAG).assertIsDisplayed()

        pressBack()

        composeRule.onNodeWithTag(SEARCH_DROPDOWN_TAG).assertDoesNotExist()
        composeRule.onAllNodesWithTag(EXIT_NAVIGATION_PROMPT_TAG).assertCountEquals(0)
        composeRule.onNodeWithTag(NAVIGATION_HUD_TAG).assertIsDisplayed()
        assertEquals(0, exits)
        assertEquals(null, ShadowToast.getTextOfLatestToast())

        // And only now does back ask — the prompt, not the exit warning.
        pressBack()
        composeRule.onNodeWithTag(EXIT_NAVIGATION_PROMPT_TAG).assertIsDisplayed()
        assertEquals(0, exits)
        assertEquals(null, ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun `back exits fullscreen instead of warning to exit`() {
        setScreen()
        searchAReferenceRegion()
        composeRule.onNodeWithContentDescription("Fullscreen").performClick()
        // Fullscreen-fixes dispatch ("slide the chrome away instead of cutting it"): checked via
        // the fullscreen toggle's own content description now, not "Tools" — ForagerBottomNav no
        // longer stays reachable while fullscreen (it slides fully off-screen, a deliberate reversal
        // of the fullscreen-maps dispatch's own "still reachable, just translucent" call, since
        // fullscreen is exited via MapIconBar's own control, not the nav), so "Tools" is exactly
        // the wrong thing for this test to depend on now — see
        // `the bottom nav is not reachable while fullscreen, including Tools` below for that half.
        composeRule.onNodeWithContentDescription("Exit fullscreen").assertIsDisplayed()

        pressBack()

        composeRule.onNodeWithContentDescription("Fullscreen").assertIsDisplayed()
        assertEquals(null, ShadowToast.getTextOfLatestToast())
    }

    /**
     * Fullscreen-fixes dispatch ("slide the chrome away instead of cutting it") — a deliberate
     * reversal of the fullscreen-maps dispatch's own "the bottom nav no longer disappears while
     * fullscreen — it floats over the map at 80% opacity instead... still reachable and tappable,
     * unchanged" call this test file used to assert (see this test's own git history). The nav now
     * slides fully off-screen while fullscreen instead, so it's genuinely unmounted, not just
     * visually faded — proven here by its own text disappearing from the tree entirely, not merely
     * failing an `assertIsDisplayed()`.
     *
     * **A real, newly-discovered consequence, reported rather than absorbed:** the Tools drawer's
     * only entry point on this window class is tapping "Tools" on this exact bar, so the Tools
     * drawer — and everything reached through it (Settings, theme, night-mode maps) — is now
     * unreachable while fullscreen too. `back closes the drawer without also exiting fullscreen`
     * used to cover the "drawer open while fullscreen" combination this replaces; that combination
     * is no longer constructible at all now that its own entry point is gone, the same way an
     * earlier revision of this exact scenario was itself unreachable before the fullscreen-maps
     * dispatch made it reachable (that history is this test class's own doc comment above, on the
     * test this one replaces).
     */
    @Test
    fun `the bottom nav is not reachable while fullscreen, including Tools`() {
        setScreen()
        searchAReferenceRegion()
        composeRule.onNodeWithText("Tools").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Fullscreen").performClick()

        composeRule.onNodeWithText("Tools").assertDoesNotExist()
    }

    /**
     * Was driven through "Settings" before map/navigation redesign dispatch B collapsed it into a
     * nested state inside the "Tools" drawer (see [CompactToolsDrawerContent]'s `showSettings`) —
     * Settings is no longer its own `compactTab`, so it can't stand in for "another tab" here.
     * "List" is a real, still-standalone `compactTab` this handler chain treats identically.
     */
    @Test
    fun `back returns to the Maps tab from another tab instead of warning to exit`() {
        setScreen()
        composeRule.onNodeWithText("List").performClick()
        composeRule.onNodeWithTag("map-slot").assertDoesNotExist()

        pressBack()

        composeRule.onNodeWithTag("map-slot").assertIsDisplayed()
        assertEquals(null, ShadowToast.getTextOfLatestToast())
    }

    // "back closes the drawer without also exiting fullscreen" (a "drawer open while fullscreen"
    // back-priority test) removed here — fullscreen-fixes dispatch ("slide the chrome away instead
    // of cutting it"). Its own scenario is no longer constructible: opening the Tools drawer while
    // fullscreen required tapping "Tools" on ForagerBottomNav, and that bar now slides fully
    // off-screen while fullscreen (see `the bottom nav is not reachable while fullscreen, including
    // Tools`, above, which replaces this one) — the exact combination this test's own doc comment
    // already recorded as having been unreachable once before, for a different reason, prior to the
    // fullscreen-maps dispatch making it reachable. `BackHandler(enabled = isDrawerOpen)`'s own
    // priority (first among this chain's four handlers) is unchanged and still exercised by
    // `back closes the open drawer instead of warning to exit`, above, for the non-fullscreen case;
    // only the fullscreen-specific combination is gone.

    /**
     * A Journal entry's own edit form is more nested than "which bottom-nav tab is selected" — back
     * must unwind the entry before it ever switches tabs. Proves `JournalTab`'s own `BackHandler`,
     * composed as part of this tab's content, takes priority over `AvailabilityScreen`'s top-level
     * "switch away from a non-Maps tab" handler.
     *
     * Workstream L4b: back out of the edit form is an incidental exit (auto-save + close), not a
     * toggle to the report the way it worked before drafts existed — see
     * `MushroomLogViewModel.onLeaveEditingIncidentally`'s own doc comment, and
     * [com.zynergylabs.forager.app.ui.log.JournalTabTest]'s identical flip for the same reason. Ends on the
     * gallery, not the report.
     */
    @Test
    fun `back backs out of a Journal entry before switching away from the Journal tab`() {
        setScreen()
        composeRule.onNodeWithText("Journal").performClick()
        // Journal Stage 2b: finds relocated from Cartography into Records' fourth Finds submenu.
        composeRule.onNodeWithText("Records").performClick()
        // J1 S3: the Finds filter chip replaced the "Logged Finds" sub-tab.
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.recordsFilterChipTestTag(com.zynergylabs.forager.app.ui.log.RecordsSubTab.FINDS)).performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.FINDS_FAB_TAG).performClick()
        composeRule.onNodeWithText("Photos").assertIsDisplayed()

        pressBack()

        // Back on the gallery (JournalTab's `when` mounts only one at a time, so the edit form is
        // fully unmounted, not merely hidden), and still on the Journal tab — not bounced to Maps.
        composeRule.onNodeWithText("Photos").assertDoesNotExist()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.FINDS_FAB_TAG).assertIsDisplayed()
    }

    // --- Back-nav-and-save-flow dispatch, Items 1-3: Cartography's own back-navigation gap -------
    // Before this dispatch, none of CartographyScreen/JournalTab's selectedTopTab/RecordsTab's
    // selectedTab had any BackHandler reaching them at all — back on any of them, draft or
    // committed, fell straight through to AvailabilityScreen's own go-home handler in one step,
    // exiting the Journal entirely. These are the real onBackPressedDispatcher tests that gap
    // needed and never had — see this file's own class doc comment on why only the real dispatcher
    // can settle a BackHandler-priority question.

    private val committedCartographyEntry = CartographyEntry.draft(id = "committed-1", date = LocalDate.of(2026, 8, 1), updatedAtEpochMillis = 1_000L)
        .copy(isDraft = false)

    /** The entry-level layer: a draft opens straight into the editor, and back on it must step back to Entries, where the Drafts banner (J2 T2, which replaced the Drafts list sub-tab) counts it — never exit the Journal, and never prompt (drafts autosave silently, unchanged by this dispatch). */
    @Test
    fun `back on an open Cartography draft steps back to Entries with the drafts banner, not out of the Journal, and the draft persists`() {
        setScreen()
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_FAB_TAG).performClick() // J2 T4: the New entry floating button, was the "+" tile
        composeRule.onNodeWithText("Your own account (optional)").assertIsDisplayed()

        pressBack()

        // Still inside the Journal (not bounced to Maps), and the draft is visible, not lost.
        composeRule.onNodeWithText("Your own account (optional)").assertDoesNotExist()
        composeRule.onNodeWithText("Save your changes?").assertDoesNotExist()
        // J2 T1: the top tab is the Entries | Records switch now ("Cartography" reads "Entries").
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.journalSwitchTestTag(com.zynergylabs.forager.app.ui.log.JournalTopTab.CARTOGRAPHY)).assertIsSelected()
        composeRule.onNodeWithText("✎ 1 unfinished entry").assertIsDisplayed() // J2 T2: the banner, was the "Drafts (1)" sub-tab
    }

    /**
     * Entry-photo-acquisition dispatch, Item 3 — found on device: system back from the add-photo
     * picker landed on the entry *list*, skipping the editor the user came from.
     * `CartographyScreen`'s own `BackHandler` only unwinds `editingEntry != null`; the picker is a
     * level *inside* that it had no handler for, so back consumed the entry level and skipped the
     * picker entirely. Proves the fix: back from the picker returns to the editor (still open, not
     * discarded), and a second back then reaches the drafts list, unwinding one level at a time —
     * the same "fifth instance of the same four-layer navigation problem" every other multi-level
     * case in this file already exercises.
     */
    @Test
    fun `back from the add-photo picker returns to the editor, and back again reaches Entries with the drafts banner`() {
        setScreen()
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_FAB_TAG).performClick() // J2 T4: the New entry floating button, was the "+" tile
        composeRule.onNodeWithText("Your own account (optional)").performTextReplacement("Draft with a photo picker open.")
        composeRule.onNodeWithContentDescription("Add a photo from the Album").performClick()
        composeRule.onNodeWithText("Camera").assertIsDisplayed()

        pressBack()

        // Back on the editor — the picker is gone, but the draft's own text survived, proving this
        // landed on the editor rather than discarding the entry and reaching the list in one step.
        composeRule.onNodeWithText("Camera").assertDoesNotExist()
        composeRule.onNodeWithText("Draft with a photo picker open.").assertIsDisplayed()

        pressBack()

        composeRule.onNodeWithText("Draft with a photo picker open.").assertDoesNotExist()
        // J2 T1: the top tab is the Entries | Records switch now ("Cartography" reads "Entries").
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.journalSwitchTestTag(com.zynergylabs.forager.app.ui.log.JournalTopTab.CARTOGRAPHY)).assertIsSelected()
        composeRule.onNodeWithText("✎ 1 unfinished entry").assertIsDisplayed() // J2 T2: the banner, was the "Drafts (1)" sub-tab
    }

    /**
     * The Records filter layer: back from a single-type chip steps to All, the fixed default — not
     * out to Cartography in the same press. (Journal redesign J1, S3: this stepped to Waypoints, the
     * old default sub-tab, before the chips replaced the sub-tabs; the planner's call moved the
     * target to All.) Tracks, not Offline maps: that chip's own `onOfflineMapsOpened` calls the real
     * `AvailabilityViewModel`, which reaches a real `LocationProvider` this fixture deliberately
     * stubs to error (see [BackNavUnusedLocationProvider]) — unrelated to what this test is proving,
     * so it picks the chip that doesn't touch it.
     *
     * Retargeted by RECORD -871 (the owner: "Back to Finds, then out (Recommended)"): the fixed target is Finds, the
     * default since RECORD -868. Rewritten for it: the test was "… steps to All before leaving Records" and asserted
     * the All chip selected after Back; it now asserts the Finds chip.
     */
    @Test
    fun `back on another Records chip steps to Finds before leaving Records`() {
        setScreen()
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNodeWithText("Records").performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.recordsFilterChipTestTag(com.zynergylabs.forager.app.ui.log.RecordsSubTab.RECORDED_TRACKS)).performClick()
        composeRule.onNodeWithText("No recorded tracks yet. Tap the record button on the map to record one.").assertIsDisplayed()

        pressBack()

        // Still on Records, now on Finds — not bounced out to Cartography or Maps.
        composeRule.onNodeWithText("No recorded tracks yet. Tap the record button on the map to record one.").assertDoesNotExist()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.recordsFilterChipTestTag(com.zynergylabs.forager.app.ui.log.RecordsSubTab.FINDS)).assertIsSelected()
        composeRule.onNodeWithText("Records").assertIsSelected()
    }

    /**
     * The top-tab layer: back from Records' own default chip (nothing left within Records to unwind) steps to
     * Cartography — still inside the Journal, not out to Maps. The default is Finds since RECORD -868; rewritten for
     * it: the precondition asserted the All chip selected on opening Records, and now asserts Finds.
     */
    @Test
    fun `back on Records' default chip steps to Cartography before leaving the Journal`() {
        setScreen()
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNodeWithText("Records").performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.recordsFilterChipTestTag(com.zynergylabs.forager.app.ui.log.RecordsSubTab.FINDS)).assertIsSelected()

        pressBack()

        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_HOME_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag("map-slot").assertDoesNotExist()
    }

    /**
     * The caution from this dispatch: adding steps must never cost the go-home fallback itself —
     * back from Cartography's own top level (nothing open, nothing left within the Journal to
     * unwind) must still reach it, exactly as it did before this dispatch.
     */
    @Test
    fun `back on Cartography's own top level still falls through to the go-home handler`() {
        setScreen()
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_HOME_TAG).assertIsDisplayed()

        pressBack()

        composeRule.onNodeWithTag("map-slot").assertIsDisplayed()
        assertEquals(null, ShadowToast.getTextOfLatestToast())
    }

    /** Item 2: the prompt only fires once system back actually reaches CartographyEntryEditScreen's own decision — and only for a *dirty* committed entry, never a clean one. */
    @Test
    fun `back on a clean committed Cartography entry closes without any prompt`() {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithContentDescription("Entry options").performClick()
        composeRule.onNodeWithText("Edit entry").performClick()
        composeRule.onNodeWithText("Your own account (optional)").assertIsDisplayed()

        pressBack()

        composeRule.onNodeWithText("Save your changes?").assertDoesNotExist()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_HOME_TAG).assertIsDisplayed()
    }

    /** Item 2: a dirty committed entry's system back shows Save/Discard/Cancel — the exact prompt the on-screen arrow already showed, now reachable by the nav-bar button too. Cancel keeps editing with the change intact. */
    @Test
    fun `back on a dirty committed Cartography entry shows the leave prompt, and Cancel keeps editing`() {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithContentDescription("Entry options").performClick()
        composeRule.onNodeWithText("Edit entry").performClick()
        composeRule.onNodeWithText("Your own account (optional)").performTextReplacement("Unsaved via system back.")
        composeRule.waitForIdle()

        pressBack()

        composeRule.onNodeWithText("Save your changes?").assertIsDisplayed()

        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.LEAVE_PROMPT_CANCEL_TEST_TAG).performClick()

        composeRule.onNodeWithText("Save your changes?").assertDoesNotExist()
        composeRule.onNodeWithText("Unsaved via system back.").assertIsDisplayed()
    }

    /** Item 2/3: Discard via system back's own prompt reloads from the database and leaves — no second dialog, no lingering edit. */
    @Test
    fun `Discard from the system-back leave prompt discards the edit and leaves`() {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithContentDescription("Entry options").performClick()
        composeRule.onNodeWithText("Edit entry").performClick()
        composeRule.onNodeWithText("Your own account (optional)").performTextReplacement("Should not be saved.")
        composeRule.waitForIdle()
        pressBack()
        composeRule.onNodeWithText("Save your changes?").assertIsDisplayed()

        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.LEAVE_PROMPT_DISCARD_TEST_TAG).performClick()

        composeRule.onNodeWithText("Save your changes?").assertDoesNotExist()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_HOME_TAG).assertIsDisplayed()
    }

    /** Item 2/3: Save via system back's own prompt saves and leaves in one step — no second dialog. */
    @Test
    fun `Save from the system-back leave prompt saves the edit and leaves, with no second dialog`() {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithContentDescription("Entry options").performClick()
        composeRule.onNodeWithText("Edit entry").performClick()
        composeRule.onNodeWithText("Your own account (optional)").performTextReplacement("Saved via system back.")
        composeRule.waitForIdle()
        pressBack()
        composeRule.onNodeWithText("Save your changes?").assertIsDisplayed()

        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.LEAVE_PROMPT_SAVE_TEST_TAG).performClick()

        composeRule.onNodeWithText("Save your changes?").assertDoesNotExist()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_HOME_TAG).assertIsDisplayed()
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithText("Saved via system back.").assertIsDisplayed()
    }

    // --- Pending-edit-and-fixes dispatch, Item 1: backgrounding must not commit ---------------------
    // Real ON_STOP/ON_RESUME coverage, via backgroundThenResume() — this exact lifecycle transition
    // (not just the ViewModel methods it can trigger) had no test anywhere in this suite before this
    // dispatch, the same kind of gap the back-nav dispatch's own report called out and closed for
    // system back specifically.

    @Test
    fun `backgrounding a dirty committed entry commits nothing, and resuming shows the return prompt`() {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithContentDescription("Entry options").performClick()
        composeRule.onNodeWithText("Edit entry").performClick()
        composeRule.onNodeWithText("Your own account (optional)").performTextReplacement("Pending, not yet approved.")
        composeRule.waitForIdle()

        backgroundThenResume()

        composeRule.onNodeWithText("Welcome back").assertIsDisplayed()
        // Still showing the pending edit, right where it was — commit never happened.
        composeRule.onNodeWithText("Pending, not yet approved.").assertIsDisplayed()
    }

    @Test
    fun `backgrounding a clean committed entry shows no return prompt on resume`() {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithContentDescription("Entry options").performClick()
        composeRule.onNodeWithText("Edit entry").performClick()

        backgroundThenResume()

        composeRule.onNodeWithText("Welcome back").assertDoesNotExist()
    }

    @Test
    fun `backgrounding an open draft shows no return prompt on resume — drafts autosave, unchanged`() {
        setScreen()
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_FAB_TAG).performClick() // J2 T4: the New entry floating button, was the "+" tile
        composeRule.onNodeWithText("Your own account (optional)").performTextReplacement("Draft text.")
        composeRule.waitForIdle()

        backgroundThenResume()

        composeRule.onNodeWithText("Welcome back").assertDoesNotExist()
        composeRule.onNodeWithText("Draft text.").assertIsDisplayed()
    }

    @Test
    fun `Continue editing on the return prompt dismisses it and leaves the pending edit exactly in place`() {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithContentDescription("Entry options").performClick()
        composeRule.onNodeWithText("Edit entry").performClick()
        composeRule.onNodeWithText("Your own account (optional)").performTextReplacement("Pending, not yet approved.")
        composeRule.waitForIdle()
        backgroundThenResume()
        composeRule.onNodeWithText("Welcome back").assertIsDisplayed()

        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.RETURN_PROMPT_CONTINUE_EDITING_TEST_TAG).performClick()

        composeRule.onNodeWithText("Welcome back").assertDoesNotExist()
        composeRule.onNodeWithText("Pending, not yet approved.").assertIsDisplayed()
    }

    /**
     * The final assertion below used to read `onNodeWithText("Committed on return.").assertIsDisplayed()`
     * with nothing checking that the preceding tap on the tile actually opened it — that text is
     * also the tile's own accessibility text (`CartographyEntryTile` renders `entry.text` as its
     * preview line), so the assertion passed whether or not the tap landed on anything. It didn't,
     * for a real reason: after "Back to Cartography" closed the editor, the app's top search field
     * silently regained focus and popped its "Advanced search" dropdown open — scrim included — over
     * the tab row and grid beneath, confirmed on a physical device (search-focus-and-hide dispatch)
     * after this session first found it via `composeRule.onRoot().printToLog()`. Strengthened to
     * assert `"Entry options"` (only present on the opened report screen, never on the tile) is
     * displayed — a real assertion of navigation, not a coincidence of shared text — which now
     * passes because the bar is hidden for as long as an entry is open (`AvailabilityScreen.kt`'s own
     * `isEditingJournalEntry`-gated `SearchEntryBar` call sites) rather than because focus was
     * explicitly cleared: see that gate's own doc comment for why a `LaunchedEffect(isEditingJournalEntry)
     * { focusManager.clearFocus() }` was tried first and found to reintroduce this exact bug instead
     * of fixing it.
     */
    @Test
    fun `Commit on the return prompt persists the pending edit and stays on the entry`() {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithContentDescription("Entry options").performClick()
        composeRule.onNodeWithText("Edit entry").performClick()
        composeRule.onNodeWithText("Your own account (optional)").performTextReplacement("Committed on return.")
        composeRule.waitForIdle()
        backgroundThenResume()

        // Search-focus-and-hide dispatch, Item 3: "Submit," not "Commit" — the tag/callback
        // (RETURN_PROMPT_COMMIT_TEST_TAG, onCommit) are unchanged, only this label.
        composeRule.onNodeWithText("Submit").assertIsDisplayed()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.RETURN_PROMPT_COMMIT_TEST_TAG).performClick()

        composeRule.onNodeWithText("Welcome back").assertDoesNotExist()
        // Still on the entry (Commit doesn't leave), and it landed in Entries.
        composeRule.onNodeWithText("Committed on return.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back to Cartography").performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_HOME_TAG).assertIsDisplayed()
        composeRule.onNode(committedCartographyCard()).performClick()
        // Proves the tap actually opened the entry — see this test's own doc comment.
        composeRule.onNodeWithContentDescription("Entry options").assertIsDisplayed()
        composeRule.onNodeWithText("Committed on return.").assertIsDisplayed()
    }

    /**
     * The owner's own correction to the reported plan: demoting closes the screen rather than
     * staying open in draft mode, so the change is visible, not discovered later.
     *
     * Closing the edit screen here removes a composable holding text-field focus; after that,
     * [ACTIVE_SEARCH_SUMMARY_TAG] (the top-level search field) used to show `Focused = true` and pop
     * its "Advanced search" dropdown open, scrim included, over the whole screen — confirmed via
     * `composeRule.onRoot().printToLog()`, not guessed, then confirmed again on a physical device
     * (search-focus-and-hide dispatch). The scrim ate the next tap (switching to the Drafts tab), so
     * the tab never switched and the demoted entry's tile was never found. The *same* focus hand-off
     * and open dropdown were present after the "Commit on the return prompt..." test's own "Back to
     * Cartography" click too — that one only read green because its final assertion had a blind spot
     * of its own (see that test's own doc comment, same investigation).
     *
     * Fixed by hiding the bar for as long as an entry is open — `AvailabilityScreen.kt`'s own
     * `isEditingJournalEntry`-gated `SearchEntryBar` call sites — not by clearing focus on this exact
     * transition: that was tried first (`LaunchedEffect(isEditingJournalEntry) { focusManager.clearFocus() }`,
     * the natural generalization of this file's own established `LaunchedEffect(showSearchDropdown)`
     * pattern) and made this test fail the *same way*, because clearing focus at the instant the hide
     * condition also flips the bar back into existence left it as the only focusable candidate with
     * nothing else claiming focus — precisely what triggers this codebase's own default-focus
     * reassignment onto it. See that gate's own doc comment for the full account.
     */
    @Test
    fun `Save as draft on the return prompt closes the screen and moves the entry to Drafts with the edit in place`() {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithContentDescription("Entry options").performClick()
        composeRule.onNodeWithText("Edit entry").performClick()
        composeRule.onNodeWithText("Your own account (optional)").performTextReplacement("Saved as draft on return.")
        composeRule.waitForIdle()
        backgroundThenResume()

        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.RETURN_PROMPT_SAVE_AS_DRAFT_TEST_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Welcome back").assertDoesNotExist()
        // Closed — visible under Drafts now, not left open silently rendering as a draft.
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_HOME_TAG).assertIsDisplayed()
        // J2 T2: the Drafts banner replaced the "Drafts (1)" sub-tab; with one draft its Continue
        // opens that draft directly, so there is no list card to tap.
        composeRule.onNodeWithText("✎ 1 unfinished entry").assertIsDisplayed()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.DRAFTS_CONTINUE_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Saved as draft on return.").assertIsDisplayed()
        // And it's really gone from Entries, not just still showing there too. (Back from a draft
        // lands on Entries itself now, so no sub-tab tap is needed to get there.)
        composeRule.onNodeWithContentDescription("Back to Cartography").performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_HOME_TAG).assertIsDisplayed()
        composeRule.onNode(committedCartographyCard()).assertDoesNotExist()
    }

    // --- Search-focus-and-hide dispatch, Item 2: the top search bar hides for as long as an entry
    // (Cartography or a find) is open, present everywhere else. See AvailabilityScreen.kt's own
    // `isEditingJournalEntry` gate, right above its SearchEntryBar call sites, for the fix and the
    // race this session found and ruled out while building it.

    @Test
    fun `the top search bar hides while viewing or editing a Cartography entry, and reappears once it closes`() {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertIsDisplayed()

        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertIsDisplayed()

        // Viewing (the report screen) counts as "open," not just editing — see the gate's own doc
        // comment on why this scope was the reachable one, not a lifted VIEW/EDIT distinction.
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Entry options").performClick()
        composeRule.onNodeWithText("Edit entry").performClick()
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Back to Cartography").performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_HOME_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertIsDisplayed()
    }

    // --- Maps search bar after an open day entry (intent 2026-09-28-17): an open Cartography entry
    // stays open across a tab change (owner, "Keep entry, fix the bar (Recommended)"), and the Maps
    // tab's own search bar (CompactMapTab's searchBarSlot) is hidden for it only while the Journal
    // tab is the one showing. Before the fix the slot's gate read "an entry is open" alone, so
    // tapping Maps with a day entry open left Maps with no search bar. The tab is changed by a real
    // touch at the nav item's own centre, on the bottom nav in portrait and on the rail in a short
    // landscape window; the claim is about the bar, so one touch routes, and the item is checked
    // to be the nav's own (in the rail, or with no rail at all) and selected afterwards.

    /** A real touch at the centre of the nav item labelled [label]; asserts it lands on that tab. */
    private fun touchNavItem(label: String) {
        val item = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()
        val rails = composeRule.onAllNodesWithTag(COMPACT_NAVIGATION_RAIL_TAG).fetchSemanticsNodes()
        if (rails.isNotEmpty()) {
            val rail = composeRule.onNodeWithTag(COMPACT_NAVIGATION_RAIL_TAG).getUnclippedBoundsInRoot()
            assertTrue(
                "the $label item $item lies in the rail $rail",
                item.left >= rail.left && item.right <= rail.right && item.top >= rail.top && item.bottom <= rail.bottom,
            )
        }
        val x = (item.left.value + item.right.value) / 2f
        val y = (item.top.value + item.bottom.value) / 2f
        composeRule.onRoot().performTouchInput { click(Offset(x * density, y * density)) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(label).assertIsSelected()
    }

    private fun assertRailShown(expected: Boolean) {
        assertEquals(
            "the rail is ${if (expected) "" else "not "}the nav in this window",
            expected,
            composeRule.onAllNodesWithTag(COMPACT_NAVIGATION_RAIL_TAG).fetchSemanticsNodes().isNotEmpty(),
        )
    }

    private fun assertMapsSearchBarShown(context: String) {
        composeRule.onNodeWithText("Maps").assertIsSelected()
        assertEquals(
            "the Maps search bar ($ACTIVE_SEARCH_SUMMARY_TAG) is shown on the Maps tab $context",
            1,
            composeRule.onAllNodesWithTag(ACTIVE_SEARCH_SUMMARY_TAG).fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertIsDisplayed()
    }

    /** Opens the committed day entry from Journal, in its report view or, with [edit], in its editor. */
    private fun openCommittedDayEntry(edit: Boolean) {
        touchNavItem("Journal")
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithContentDescription("Entry options").assertIsDisplayed()
        if (edit) {
            composeRule.onNodeWithContentDescription("Entry options").performClick()
            composeRule.onNodeWithText("Edit entry").performClick()
            composeRule.onNodeWithText("Your own account (optional)").assertIsDisplayed()
        }
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertDoesNotExist()
    }

    private fun checkMapsBarAfterOpenEntry(edit: Boolean, rail: Boolean) {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        assertRailShown(rail)
        assertMapsSearchBarShown("before any entry is opened")
        openCommittedDayEntry(edit)
        touchNavItem("Maps")
        assertMapsSearchBarShown("with a day entry left open in ${if (edit) "its editor" else "its report view"}")
    }

    @Test
    fun `portrait, Maps from an open day entry's report view shows the Maps search bar`() =
        checkMapsBarAfterOpenEntry(edit = false, rail = false)

    @Test
    fun `portrait, Maps from an open day entry's editor shows the Maps search bar`() =
        checkMapsBarAfterOpenEntry(edit = true, rail = false)

    @Test
    @Config(qualifiers = "w823dp-h384dp-land")
    fun `short landscape, Maps on the rail from an open day entry's report view shows the Maps search bar`() =
        checkMapsBarAfterOpenEntry(edit = false, rail = true)

    @Test
    @Config(qualifiers = "w823dp-h384dp-land")
    fun `short landscape, Maps on the rail from an open day entry's editor shows the Maps search bar`() =
        checkMapsBarAfterOpenEntry(edit = true, rail = true)

    /**
     * The other half of the ruling: the entry is kept, so back on Journal it is still open (the
     * fixture holds one entry, so "an entry open" is this one), and the Journal's search header is
     * still hidden for it. Passes before the fix as well as after: nothing in the fix touches the
     * entry, and this pins that it stays so.
     */
    private fun checkEntryKeptOnReturn(edit: Boolean, rail: Boolean) {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        assertRailShown(rail)
        openCommittedDayEntry(edit)
        touchNavItem("Maps")
        touchNavItem("Journal")
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_HOME_TAG).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Entry options").assertIsDisplayed()
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertDoesNotExist()
    }

    @Test
    fun `portrait, a day entry left open in its report view is still open back on Journal`() =
        checkEntryKeptOnReturn(edit = false, rail = false)

    @Test
    fun `portrait, a day entry left open in its editor is still open back on Journal`() =
        checkEntryKeptOnReturn(edit = true, rail = false)

    @Test
    @Config(qualifiers = "w823dp-h384dp-land")
    fun `short landscape, a day entry left open in its report view is still open back on Journal`() =
        checkEntryKeptOnReturn(edit = false, rail = true)

    @Test
    @Config(qualifiers = "w823dp-h384dp-land")
    fun `short landscape, a day entry left open in its editor is still open back on Journal`() =
        checkEntryKeptOnReturn(edit = true, rail = true)

    @Test
    fun `the top search bar hides while editing a find, and reappears once it closes`() {
        setScreen()
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertIsDisplayed()

        composeRule.onNodeWithText("Records").performClick()
        // J1 S3: the Finds filter chip replaced the "Logged Finds" sub-tab.
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.recordsFilterChipTestTag(com.zynergylabs.forager.app.ui.log.RecordsSubTab.FINDS)).performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.FINDS_FAB_TAG).performClick()
        composeRule.onNodeWithText("Photos").assertIsDisplayed()
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertDoesNotExist()

        pressBack()

        composeRule.onNodeWithText("Photos").assertDoesNotExist()
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertIsDisplayed()
    }

    /**
     * The specific scenario this dispatch's own owner flagged as unexercised while the fix was being
     * built: backgrounding and resuming *while still editing* (not backgrounding then immediately
     * exiting, which the return-prompt tests above already cover on their own), then closing the
     * editor normally afterward — the exact moment [ACTIVE_SEARCH_SUMMARY_TAG] reappears, racing
     * against CartographyScreen's own ON_RESUME `focusManager.clearFocus()`. Passing here is what
     * rules out that race, not an assumption that it can't happen.
     */
    @Test
    fun `backgrounding and resuming mid-edit, then closing normally, leaves the search bar visible with no dropdown open`() {
        setScreen(cartographyUiState = CartographyUiState(entries = listOf(committedCartographyEntry)))
        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNode(committedCartographyCard()).performClick()
        composeRule.onNodeWithContentDescription("Entry options").performClick()
        composeRule.onNodeWithText("Edit entry").performClick()
        composeRule.onNodeWithText("Your own account (optional)").performTextReplacement("Resumed then closed.")
        composeRule.waitForIdle()
        backgroundThenResume()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.RETURN_PROMPT_CONTINUE_EDITING_TEST_TAG).performClick()

        // Still dirty (Continue editing never saved) — closes through the leave-prompt's own Discard,
        // the same as any other unsaved exit, not a direct close.
        composeRule.onNodeWithContentDescription("Back to Cartography").performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.LEAVE_PROMPT_DISCARD_TEST_TAG).performClick()

        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_HOME_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(ACTIVE_SEARCH_SUMMARY_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Set on map").assertDoesNotExist()
    }

    /**
     * Workstream G2 (`docs/plans/pr26-rework.md`) made the gallery a top-level destination on both
     * window classes; map/navigation redesign dispatch B folded the compact half back in as
     * [com.zynergylabs.forager.app.ui.log.LogGalleryScreen]'s own third tab (Log/Drafts/Album), reached through
     * Journal rather than standing alone on the bottom nav, to make room for a fifth bottom-nav slot
     * — see that composable's own doc comment. The medium/expanded half (a drawer entry) is
     * untouched and stays `AvailabilityScreenAdaptiveLayoutTest`'s own equivalent test. "Album" is
     * the Cartography sub-tab (`CartographyScreen`'s Entries/Drafts/Album row), reached after the
     * "Journal" bottom-nav tap; it is not a bottom-nav label (`CompactTab` has none by that name).
     * Journal redesign J2, T3: that sub-tab is now Entries' album view, chosen with the toolbar's
     * view toggle.
     */
    @Test
    fun `the album view shows the photo gallery`() {
        val photo = com.zynergylabs.forager.app.domain.model.GalleryPhoto(
            photo = com.zynergylabs.forager.app.domain.model.LogPhoto(id = "p1", relativePath = "photos/p1.jpg", createdAtEpochMillis = null),
            referencingEntryIds = emptyList(),
        )
        setScreen(logUiState = MushroomLogUiState(galleryPhotos = listOf(photo)))

        composeRule.onNodeWithText("Journal").performClick()
        composeRule.onNodeWithTag(com.zynergylabs.forager.app.ui.log.ENTRIES_VIEW_ALBUM_TAG).performClick() // J2 T3: was the "Album" sub-tab

        composeRule.onNodeWithText("Date unknown").assertIsDisplayed()
    }

    /**
     * The warning is a real [android.widget.Toast], not Compose UI, so it's read back via
     * [ShadowToast] — the same pattern `DirectionsIntentTest` uses — rather than
     * `onNodeWithText`, which only sees the Compose semantics tree.
     *
     * Doesn't use [pressBack]/`waitForIdle()` between the two presses: idling the compose test
     * clock fast-forwards through the exit-window's own `delay(DOUBLE_BACK_EXIT_WINDOW_MS)`
     * coroutine, resetting `backPressedOnce` back to `false` before the second press ever lands —
     * which would make this test fail for a reason that has nothing to do with whether back
     * navigation actually works, only with how the test clock settles a real elapsed-time window.
     * Advancing by a single frame at a time keeps that coroutine suspended across both presses,
     * the same way a real double-tap arrives well inside the window.
     */
    @Test
    fun `back on the home screen warns once, then exits on a second press`() {
        setScreen()
        composeRule.mainClock.autoAdvance = false

        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals("Tap Back Button Again to Exit", ShadowToast.getTextOfLatestToast())
        assertFalse(composeRule.activity.isFinishing)

        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.mainClock.advanceTimeByFrame()
        assertTrue(composeRule.activity.isFinishing)
    }
}

private val BackNavStubMapSlot: MapSlot = { _, _, _, _, _, _, _, onCameraIdle, modifier ->
    Column(modifier.testTag("map-slot")) {
        Button(onClick = { onCameraIdle(LatLng(45.3736, -121.6959)) }) { Text("Simulate pan to test location") }
    }
}

private class BackNavFakeCompassProviderImpl : CompassProvider {
    override val heading: Flow<CompassReading?> = MutableStateFlow(null)
}
private val BackNavFakeCompassProvider = BackNavFakeCompassProviderImpl()

private object BackNavUnusedLocationProvider : LocationProvider {
    override suspend fun getCurrentLocation(): LocationResult =
        error("getCurrentLocation() is not part of this test's path and must not be called")
}

private object BackNavNoOpLocationTracker : LocationTracker {
    override val fixes: Flow<LocationFix> = emptyFlow()
}

private object BackNavEmptyRepository : MushroomRepository, TaxonSearchRepository {
    override suspend fun getSpeciesCounts(region: Region, month: Int, filter: TaxonFilter) =
        Result.success(emptyList<SpeciesObservationCount>())
    override suspend fun getSightings(region: Region, month: Int, filter: TaxonFilter) =
        Result.success(SightingsPage(sightings = emptyList<Sighting>(), totalResults = 0))
    override suspend fun searchTaxa(query: String) = Result.success(emptyList<TaxonSearchResult>())
}

private object BackNavStubWeatherProvider : WeatherProvider {
    override suspend fun getRecentPrecipitation(region: Region) =
        Result.success(ConditionsSummary(region = region, totalPrecipitationMm = 0.0, daysSinceSignificantRain = null))
}

private object BackNavStubTripPlanningWeatherProvider : TripPlanningWeatherProvider {
    override suspend fun getWeatherSeries(region: Region): Result<WeatherSeries> =
        Result.failure(UnsupportedOperationException("trip windows not exercised by this test"))
}

private object BackNavStubHistoricalWeatherProvider : HistoricalWeatherProvider {
    override suspend fun getHistoricalPrecipitation(region: Region, from: LocalDate, through: LocalDate): Result<List<DailyWeather>> =
        Result.failure(UnsupportedOperationException("seasonal pattern not exercised by this test"))
}

private class BackNavInMemoryPlannedTripRepository : PlannedTripRepository {
    private val trips = mutableMapOf<String, PlannedTrip>()

    override suspend fun getAll(): Result<List<PlannedTrip>> = Result.success(trips.values.toList())
    override suspend fun save(trip: PlannedTrip): Result<Unit> {
        trips[trip.id] = trip
        return Result.success(Unit)
    }
    override suspend fun delete(id: String): Result<Unit> {
        trips.remove(id)
        return Result.success(Unit)
    }
}

private object BackNavStubOfflineMapRepository : OfflineMapRepository {
    override suspend fun readForBudget() = listedOnlyBudgetRead()
    override suspend fun download(name: String, region: Region, onProgress: (Int, Int) -> Unit): Result<OfflineRegionSummary> =
        Result.failure(UnsupportedOperationException("offline maps not exercised by this test"))
    override suspend fun deleteRegion(id: Long): Result<Unit> =
        Result.failure(UnsupportedOperationException("offline maps not exercised by this test"))
    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = Result.success(emptyList())
}

private object BackNavStubMapPreferencesRepository : MapPreferencesRepository {
    override suspend fun getLastPickedRegion(): Result<Region?> = Result.success(null)
    override suspend fun setLastPickedRegion(region: Region): Result<Unit> = Result.success(Unit)
    override suspend fun getStaleThresholdDays(): Result<Int> = Result.success(DEFAULT_STALE_THRESHOLD_DAYS)
    override suspend fun setStaleThresholdDays(days: Int): Result<Unit> = Result.success(Unit)
    override suspend fun getNightModeMaps(): Result<Boolean> = Result.success(false)
    override suspend fun setNightModeMaps(night: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun getMapFullscreen(): Result<Boolean> = Result.failure(UnsupportedOperationException("map fullscreen preference not exercised by this test"))
    override suspend fun setMapFullscreen(fullscreen: Boolean): Result<Unit> = Result.failure(UnsupportedOperationException("map fullscreen preference not exercised by this test"))
}

private object BackNavStubUnitSystemPreferenceRepository : UnitSystemPreferenceRepository {
    override suspend fun getUnitSystem(): Result<UnitSystem> = Result.success(UnitSystem.IMPERIAL)
    override suspend fun setUnitSystem(system: UnitSystem): Result<Unit> = Result.success(Unit)
}

private object BackNavStubAppThemePreferenceRepository : AppThemePreferenceRepository {
    override suspend fun getThemeMode(): Result<AppThemeMode> = Result.success(AppThemeMode.LIGHT)
    override suspend fun setThemeMode(mode: AppThemeMode): Result<Unit> = Result.success(Unit)
}

/**
 * The committed entry's card or collapsed row (journal redesign J3, C1): the ISO date these tests
 * used to find the card by is no longer on it, so they find it by the card's own tag.
 */
private fun committedCartographyCard(): androidx.compose.ui.test.SemanticsMatcher =
    androidx.compose.ui.test.hasTestTag("entry-card-committed-1") or androidx.compose.ui.test.hasTestTag("entry-row-committed-1")
