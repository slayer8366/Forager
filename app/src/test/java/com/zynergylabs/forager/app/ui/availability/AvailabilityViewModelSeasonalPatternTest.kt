package com.zynergylabs.forager.app.ui.availability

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
import com.zynergylabs.forager.app.domain.MushroomRepository
import com.zynergylabs.forager.app.domain.DEFAULT_STALE_THRESHOLD_DAYS
import com.zynergylabs.forager.app.domain.MapPreferencesRepository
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
import com.zynergylabs.forager.app.domain.model.PlannedTrip
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.model.Sighting
import com.zynergylabs.forager.app.domain.model.SightingsPage
import com.zynergylabs.forager.app.domain.model.SpeciesObservationCount
import com.zynergylabs.forager.app.domain.model.TaxonFilter
import com.zynergylabs.forager.app.domain.model.TaxonSearchResult
import com.zynergylabs.forager.app.domain.model.WeatherSeries
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The Seasonal tab's lazy-fetch, keyed-caching wiring in [AvailabilityViewModel] — the same
 * pattern [onMapTabSelected] already has for sightings, exercised here through the real ViewModel
 * over fakes, per this project's "real ViewModel over fakes" style
 * ([AvailabilityViewModelFilterTest]).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AvailabilityViewModelSeasonalPatternTest {

    private val dispatcher = StandardTestDispatcher()
    private val region = Region(lat = 45.3736, lng = -121.6959, radiusKm = 15)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    /** Records the filter every getSightings call carried, and returns a fixed dated sighting so a fetch actually happens. */
    private class RecordingRepository : MushroomRepository, TaxonSearchRepository {
        val filtersSeen = mutableListOf<TaxonFilter>()
        var callCount = 0

        override suspend fun getSpeciesCounts(region: Region, month: Int, filter: TaxonFilter) =
            Result.success(emptyList<SpeciesObservationCount>())

        override suspend fun getSightings(region: Region, month: Int, filter: TaxonFilter): Result<SightingsPage> {
            filtersSeen.add(filter)
            callCount++
            return Result.success(
                SightingsPage(
                    sightings = listOf(
                        Sighting(
                            observationId = callCount.toLong(),
                            taxonId = 1L,
                            scientificName = "Species",
                            commonName = null,
                            lat = region.lat,
                            lng = region.lng,
                            observedOn = LocalDate.of(2025, 8, 1),
                            photoUrl = null,
                        ),
                    ),
                    totalResults = 1,
                ),
            )
        }

        override suspend fun searchTaxa(query: String) = Result.success(emptyList<TaxonSearchResult>())
    }

    /** Records every call, so the test can assert lazy fetch and keyed caching by call count. */
    private class RecordingHistoricalWeatherProvider : HistoricalWeatherProvider {
        var callCount = 0
        override suspend fun getHistoricalPrecipitation(region: Region, from: LocalDate, through: LocalDate): Result<List<DailyWeather>> {
            callCount++
            return Result.success(emptyList())
        }
    }

    private class FailingHistoricalWeatherProvider(private val message: String) : HistoricalWeatherProvider {
        override suspend fun getHistoricalPrecipitation(region: Region, from: LocalDate, through: LocalDate): Result<List<DailyWeather>> =
            Result.failure(IllegalStateException(message))
    }

    private object UnusedLocationProvider : LocationProvider {
        override suspend fun getCurrentLocation(): LocationResult =
            error("getCurrentLocation() is not part of this test's path and must not be called")
    }

    private object NoOpLocationTracker : LocationTracker {
        override val fixes: Flow<LocationFix> = emptyFlow()
    }

    private object StubWeatherProvider : WeatherProvider {
        override suspend fun getRecentPrecipitation(region: Region) =
            Result.success(ConditionsSummary(region = region, totalPrecipitationMm = 0.0, daysSinceSignificantRain = null))
    }

    private object StubTripPlanningWeatherProvider : TripPlanningWeatherProvider {
        override suspend fun getWeatherSeries(region: Region): Result<WeatherSeries> =
            Result.failure(UnsupportedOperationException("trip windows not exercised by this test"))
    }

    private object StubPlannedTripRepository : PlannedTripRepository {
        override suspend fun getAll(): Result<List<PlannedTrip>> = Result.success(emptyList())
        override suspend fun save(trip: PlannedTrip): Result<Unit> = Result.failure(UnsupportedOperationException("not exercised"))
        override suspend fun delete(id: String): Result<Unit> = Result.failure(UnsupportedOperationException("not exercised"))
    }

    /** Not exercised by this test's assertions; listRegions() succeeds with an empty list since it runs on every ViewModel init. */
    private object StubOfflineMapRepository : OfflineMapRepository {
        override suspend fun readForBudget() = listedOnlyBudgetRead()
        override suspend fun download(name: String, region: Region, onProgress: (Int, Int) -> Unit): Result<OfflineRegionSummary> =
            Result.failure(UnsupportedOperationException("offline maps not exercised by this test"))
        override suspend fun deleteRegion(id: Long): Result<Unit> =
            Result.failure(UnsupportedOperationException("offline maps not exercised by this test"))
        override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = Result.success(emptyList())
    }

    private object StubMapPreferencesRepository : MapPreferencesRepository {
        override suspend fun getLastPickedRegion(): Result<Region?> = Result.success(null)
        override suspend fun setLastPickedRegion(region: Region): Result<Unit> = Result.success(Unit)
        override suspend fun getStaleThresholdDays(): Result<Int> = Result.success(DEFAULT_STALE_THRESHOLD_DAYS)
        override suspend fun setStaleThresholdDays(days: Int): Result<Unit> = Result.success(Unit)
        override suspend fun getNightModeMaps(): Result<Boolean> = Result.success(false)
        override suspend fun setNightModeMaps(night: Boolean): Result<Unit> = Result.success(Unit)
        override suspend fun getMapFullscreen(): Result<Boolean> = Result.failure(UnsupportedOperationException("map fullscreen preference not exercised by this test"))
        override suspend fun setMapFullscreen(fullscreen: Boolean): Result<Unit> = Result.failure(UnsupportedOperationException("map fullscreen preference not exercised by this test"))
    }

    private object StubUnitSystemPreferenceRepository : UnitSystemPreferenceRepository {
        override suspend fun getUnitSystem(): Result<UnitSystem> = Result.success(UnitSystem.IMPERIAL)
        override suspend fun setUnitSystem(system: UnitSystem): Result<Unit> = Result.success(Unit)
    }

    private object StubAppThemePreferenceRepository : AppThemePreferenceRepository {
        override suspend fun getThemeMode(): Result<AppThemeMode> = Result.success(AppThemeMode.LIGHT)
        override suspend fun setThemeMode(mode: AppThemeMode): Result<Unit> = Result.success(Unit)
    }

    private fun <R> viewModel(
        repository: R,
        historicalWeatherProvider: HistoricalWeatherProvider,
    ): AvailabilityViewModel where R : MushroomRepository, R : TaxonSearchRepository {
        val searchCache = InMemorySearchCacheRepository()
        return AvailabilityViewModel(
            locationProvider = UnusedLocationProvider,
            locationTracker = NoOpLocationTracker,
            getAvailability = GetAvailabilityUseCase(PredictAvailabilityUseCase(repository), searchCache),
            getRecentSearches = GetRecentSearchesUseCase(searchCache),
            getSightings = GetSightingsUseCase(repository),
            searchTaxa = SearchTaxaUseCase(repository),
            getConditions = GetConditionsUseCase(StubWeatherProvider),
            getTripWindows = GetTripWindowsUseCase(StubTripPlanningWeatherProvider, ComputeTripWindowsUseCase()),
            getPlannedTrips = GetPlannedTripsUseCase(StubPlannedTripRepository),
            savePlannedTrip = SavePlannedTripUseCase(StubPlannedTripRepository),
            deletePlannedTrip = DeletePlannedTripUseCase(StubPlannedTripRepository),
            getSeasonalPattern = GetSeasonalPatternUseCase(
                GetSightingsUseCase(repository),
                historicalWeatherProvider,
                ComputeFruitingLagDistributionUseCase(),
            ),
            offlineMapRepository = StubOfflineMapRepository,
            mapPreferencesRepository = StubMapPreferencesRepository,
            unitSystemPreferenceRepository = StubUnitSystemPreferenceRepository,
            appThemePreferenceRepository = StubAppThemePreferenceRepository,
            getTodaysForecast = GetTodaysForecastUseCase(StubTripPlanningWeatherProvider),
            entryReferenceCounts = NoEntryReferenceCounts,
        )
    }

    private fun AvailabilityViewModel.searchReferenceRegion() {
        onManualLatChanged(region.lat.toString())
        onManualLngChanged(region.lng.toString())
        searchManualCoordinates()
    }

    @Test
    fun `nothing is fetched until the Seasonal tab is actually opened`() = runTest(dispatcher) {
        val weatherProvider = RecordingHistoricalWeatherProvider()
        val vm = viewModel(RecordingRepository(), weatherProvider)

        vm.searchReferenceRegion()
        advanceUntilIdle()

        assertEquals(0, weatherProvider.callCount)
        assertNull(vm.uiState.value.seasonalPattern)
    }

    @Test
    fun `opening the Seasonal tab after a search fetches and populates the distribution`() = runTest(dispatcher) {
        val weatherProvider = RecordingHistoricalWeatherProvider()
        val vm = viewModel(RecordingRepository(), weatherProvider)
        vm.searchReferenceRegion()
        advanceUntilIdle()

        vm.onSeasonalTabSelected()
        advanceUntilIdle()

        assertEquals(1, weatherProvider.callCount)
        assertTrue(vm.uiState.value.seasonalPattern != null)
        assertEquals(false, vm.uiState.value.isLoadingSeasonalPattern)
        assertNull(vm.uiState.value.seasonalPatternErrorMessage)
    }

    @Test
    fun `opening the Seasonal tab before any region is chosen is a no-op`() = runTest(dispatcher) {
        val weatherProvider = RecordingHistoricalWeatherProvider()
        val vm = viewModel(RecordingRepository(), weatherProvider)

        vm.onSeasonalTabSelected()
        advanceUntilIdle()

        assertEquals(0, weatherProvider.callCount)
    }

    @Test
    fun `revisiting the Seasonal tab without changing the search does not refetch`() = runTest(dispatcher) {
        val weatherProvider = RecordingHistoricalWeatherProvider()
        val vm = viewModel(RecordingRepository(), weatherProvider)
        vm.searchReferenceRegion()
        advanceUntilIdle()

        vm.onSeasonalTabSelected()
        advanceUntilIdle()
        vm.onSeasonalTabSelected()
        advanceUntilIdle()

        assertEquals(1, weatherProvider.callCount)
    }

    @Test
    fun `changing the category invalidates the cached seasonal pattern and refetches on next open`() = runTest(dispatcher) {
        val weatherProvider = RecordingHistoricalWeatherProvider()
        val vm = viewModel(RecordingRepository(), weatherProvider)
        vm.searchReferenceRegion()
        advanceUntilIdle()
        vm.onSeasonalTabSelected()
        advanceUntilIdle()
        assertEquals(1, weatherProvider.callCount)

        // A different filter — picking a searched species is the real entry point now that the
        // category chips are gone; any filter different from the default Fungi one does the job.
        vm.onTaxonSearchResultSelected(
            TaxonSearchResult(taxonId = 999_002L, scientificName = "Some Other Species", commonName = null, rank = null, iconicTaxonName = "Fungi", photoUrl = null),
        )
        // RECORD -725 (the owner: "no search yet") made a pick select the species without searching; RECORD -728: the
        // search is run after the pick, and the new filter reaches the seasonal fetch through it.
        vm.searchReferenceRegion()
        advanceUntilIdle()

        // The stale distribution from the previous filter must not linger on screen mid-refetch.
        assertNull(vm.uiState.value.seasonalPattern)

        vm.onSeasonalTabSelected()
        advanceUntilIdle()

        assertEquals(2, weatherProvider.callCount)
    }

    @Test
    fun `an IconicCategory filter and a SpecificTaxon filter both reach the seasonal fetch unchanged`() = runTest(dispatcher) {
        val repository = RecordingRepository()
        val vm = viewModel(repository, RecordingHistoricalWeatherProvider())
        vm.searchReferenceRegion()
        advanceUntilIdle()

        // Default filter is Fungi, an IconicCategory: pools every matched species.
        vm.onSeasonalTabSelected()
        advanceUntilIdle()

        // A searched species is a SpecificTaxon: scopes to one taxon — the search dropdown is
        // what drives this now that the category chips are gone, the same as the List and Map
        // tabs.
        val searchedTaxon = TaxonSearchResult(taxonId = 54743L, scientificName = "Some Searched Species", commonName = null, rank = null, iconicTaxonName = "Fungi", photoUrl = null)
        vm.onTaxonSearchResultSelected(searchedTaxon)
        // RECORD -725 made a pick run no search; RECORD -728: the search is run after it, as a user now does.
        vm.searchReferenceRegion()
        advanceUntilIdle()
        vm.onSeasonalTabSelected()
        advanceUntilIdle()

        assertTrue(repository.filtersSeen.any { it is TaxonFilter.IconicCategory && it == TaxonFilter.FUNGI })
        assertTrue(repository.filtersSeen.any { it is TaxonFilter.SpecificTaxon && it == searchedTaxon.toFilter() })
    }

    @Test
    fun `a seasonal pattern fetch failure is reported, not swallowed, without the provider's own message`() = runTest(dispatcher) {
        val vm = viewModel(RecordingRepository(), FailingHistoricalWeatherProvider("archive api down"))
        vm.searchReferenceRegion()
        advanceUntilIdle()

        vm.onSeasonalTabSelected()
        advanceUntilIdle()

        assertNull(vm.uiState.value.seasonalPattern)
        assertEquals(false, vm.uiState.value.isLoadingSeasonalPattern)
        // Error-presentation spec's absolute rule: "archive api down" must never reach state,
        // however recognizable it is.
        assertEquals("Couldn't load the seasonal pattern.", vm.uiState.value.seasonalPatternErrorMessage)
    }
}
