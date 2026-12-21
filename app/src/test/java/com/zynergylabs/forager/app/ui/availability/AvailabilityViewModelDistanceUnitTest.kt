package com.zynergylabs.forager.app.ui.availability

import com.zynergylabs.forager.app.domain.AppThemePreferenceRepository
import com.zynergylabs.forager.app.domain.ComputeFruitingLagDistributionUseCase
import com.zynergylabs.forager.app.domain.ComputeTripWindowsUseCase
import com.zynergylabs.forager.app.domain.DEFAULT_STALE_THRESHOLD_DAYS
import com.zynergylabs.forager.app.domain.DeletePlannedTripUseCase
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
import com.zynergylabs.forager.app.domain.model.formatDistanceKm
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * The km/mi persistence fix (2026-08-27): [AvailabilityUiState.distanceUnit] used to be plain
 * Compose state in `AvailabilityScreen`, resetting to the default on any configuration change (a
 * system theme switch among them) — a real device report. This covers the two halves of the fix at
 * the ViewModel level, headless, the same [UnitSystemPreferenceRepository] contract
 * [AvailabilityViewModelLocateMeTest] mirrors for its own preference dependency: the value is
 * restored from the repository at startup (not hardcoded), and a selection both updates the UI
 * state immediately and persists through the repository, using a fake that records what it was
 * called with rather than asserting on a proxy like "no exception was thrown."
 */
class AvailabilityViewModelDistanceUnitTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val searchCache = InMemorySearchCacheRepository()

    private fun viewModel(distanceUnitPreferenceRepository: UnitSystemPreferenceRepository): AvailabilityViewModel {
        val plannedTripRepository = DistanceUnitInMemoryPlannedTripRepository()
        return AvailabilityViewModel(
            locationProvider = DistanceUnitUnusedLocationProvider,
            locationTracker = DistanceUnitNoOpLocationTracker,
            getAvailability = GetAvailabilityUseCase(PredictAvailabilityUseCase(DistanceUnitEmptyRepository), searchCache),
            getRecentSearches = GetRecentSearchesUseCase(searchCache),
            getSightings = GetSightingsUseCase(DistanceUnitEmptyRepository),
            searchTaxa = SearchTaxaUseCase(DistanceUnitEmptyRepository),
            getConditions = GetConditionsUseCase(DistanceUnitStubWeatherProvider),
            getTripWindows = GetTripWindowsUseCase(DistanceUnitStubTripPlanningWeatherProvider, ComputeTripWindowsUseCase()),
            getPlannedTrips = GetPlannedTripsUseCase(plannedTripRepository),
            savePlannedTrip = SavePlannedTripUseCase(plannedTripRepository),
            deletePlannedTrip = DeletePlannedTripUseCase(plannedTripRepository),
            getSeasonalPattern = GetSeasonalPatternUseCase(
                GetSightingsUseCase(DistanceUnitEmptyRepository),
                DistanceUnitStubHistoricalWeatherProvider,
                ComputeFruitingLagDistributionUseCase(),
            ),
            offlineMapRepository = DistanceUnitStubOfflineMapRepository,
            mapPreferencesRepository = DistanceUnitStubMapPreferencesRepository,
            unitSystemPreferenceRepository = distanceUnitPreferenceRepository,
            appThemePreferenceRepository = DistanceUnitStubAppThemePreferenceRepository,
            getTodaysForecast = GetTodaysForecastUseCase(DistanceUnitStubTripPlanningWeatherProvider),
            entryReferenceCounts = NoEntryReferenceCounts,
        )
    }

    @Test
    fun `restores the persisted unit system at startup rather than always defaulting to imperial`() = runTest(dispatcher) {
        val repository = DistanceUnitRecordingPreferenceRepository(initial = UnitSystem.METRIC)

        val vm = viewModel(repository)
        advanceUntilIdle()

        assertEquals(UnitSystem.METRIC, vm.uiState.value.unitSystem)
        assertEquals("the distance unit is derived from the system, never held separately", DistanceUnit.KILOMETERS, vm.uiState.value.distanceUnit)
    }

    @Test
    fun `selecting a system directly updates the derived distance unit and the offline radius default`() = runTest(dispatcher) {
        val vm = viewModel(DistanceUnitRecordingPreferenceRepository(initial = UnitSystem.IMPERIAL))
        advanceUntilIdle()

        vm.onUnitSystemSelected(UnitSystem.METRIC)

        assertEquals(UnitSystem.METRIC, vm.uiState.value.unitSystem)
        assertEquals(DistanceUnit.KILOMETERS, vm.uiState.value.distanceUnit)
        assertEquals(10, vm.uiState.value.offlineMapRadiusKm)
    }

    @Test
    fun `selecting a unit updates the UI state immediately`() = runTest(dispatcher) {
        val repository = DistanceUnitRecordingPreferenceRepository(initial = UnitSystem.IMPERIAL)
        val vm = viewModel(repository)
        advanceUntilIdle()

        vm.onDistanceUnitSelected(DistanceUnit.KILOMETERS)

        assertEquals(DistanceUnit.KILOMETERS, vm.uiState.value.distanceUnit)
    }

    /**
     * Radius-default dispatch, Item 2: the offline-map radius default is selected per unit, not
     * converted. A persisted kilometres preference starts the slider at 10 km; miles starts it at
     * 8 km, the value that displays as "5 mi". Literals, not the default function. Fails with the
     * per-unit apply removed (the old single 15 km default, "9 mi").
     */
    @Test
    fun `the offline map radius starts at 10 km for a persisted kilometres unit and 8 km for miles`() = runTest(dispatcher) {
        val km = viewModel(DistanceUnitRecordingPreferenceRepository(UnitSystem.METRIC))
        advanceUntilIdle()
        assertEquals(10, km.uiState.value.offlineMapRadiusKm)
        assertEquals("10 km", formatDistanceKm(km.uiState.value.offlineMapRadiusKm, km.uiState.value.distanceUnit))

        val mi = viewModel(DistanceUnitRecordingPreferenceRepository(UnitSystem.IMPERIAL))
        advanceUntilIdle()
        assertEquals(8, mi.uiState.value.offlineMapRadiusKm)
        assertEquals("5 mi", formatDistanceKm(mi.uiState.value.offlineMapRadiusKm, mi.uiState.value.distanceUnit))
    }

    /** While untouched, switching units re-applies the per-unit default: kilometres gives 10 km, not a converted 8. */
    @Test
    fun `switching units while the radius is untouched re-applies the per-unit default`() = runTest(dispatcher) {
        val vm = viewModel(DistanceUnitRecordingPreferenceRepository(UnitSystem.IMPERIAL))
        advanceUntilIdle()
        assertEquals(8, vm.uiState.value.offlineMapRadiusKm)

        vm.onDistanceUnitSelected(DistanceUnit.KILOMETERS)
        assertEquals(10, vm.uiState.value.offlineMapRadiusKm)

        vm.onDistanceUnitSelected(DistanceUnit.MILES)
        assertEquals(8, vm.uiState.value.offlineMapRadiusKm)
    }

    /** Once the user has set the radius it is theirs: a later unit change never moves it. */
    @Test
    fun `a radius the user has set is never moved by a unit change`() = runTest(dispatcher) {
        val vm = viewModel(DistanceUnitRecordingPreferenceRepository(UnitSystem.IMPERIAL))
        advanceUntilIdle()

        vm.onOfflineMapRadiusChanged(20)
        vm.onDistanceUnitSelected(DistanceUnit.KILOMETERS)

        assertEquals(20, vm.uiState.value.offlineMapRadiusKm)
    }

    @Test
    fun `selecting a unit persists it through the repository, not just in memory`() = runTest(dispatcher) {
        val repository = DistanceUnitRecordingPreferenceRepository(initial = UnitSystem.IMPERIAL)
        val vm = viewModel(repository)
        advanceUntilIdle()

        vm.onDistanceUnitSelected(DistanceUnit.KILOMETERS)
        advanceUntilIdle()

        assertEquals(listOf(UnitSystem.METRIC), repository.savedSystems)
    }
}

/** Records every [setDistanceUnit] call rather than silently succeeding, so a test can assert persistence actually happened. */
private class DistanceUnitRecordingPreferenceRepository(initial: UnitSystem) : UnitSystemPreferenceRepository {
    private var stored = initial
    val savedSystems = mutableListOf<UnitSystem>()

    override suspend fun getUnitSystem(): Result<UnitSystem> = Result.success(stored)

    override suspend fun setUnitSystem(system: UnitSystem): Result<Unit> {
        stored = system
        savedSystems += system
        return Result.success(Unit)
    }
}

private object DistanceUnitUnusedLocationProvider : LocationProvider {
    override suspend fun getCurrentLocation(): LocationResult =
        error("getCurrentLocation() is not part of this test's path and must not be called")
}

private object DistanceUnitNoOpLocationTracker : LocationTracker {
    override val fixes: Flow<LocationFix> = emptyFlow()
}

private object DistanceUnitEmptyRepository : MushroomRepository, TaxonSearchRepository {
    override suspend fun getSpeciesCounts(region: Region, month: Int, filter: TaxonFilter) =
        Result.success(emptyList<SpeciesObservationCount>())
    override suspend fun getSightings(region: Region, month: Int, filter: TaxonFilter) =
        Result.success(SightingsPage(sightings = emptyList<Sighting>(), totalResults = 0))
    override suspend fun searchTaxa(query: String) = Result.success(emptyList<TaxonSearchResult>())
}

private object DistanceUnitStubWeatherProvider : WeatherProvider {
    override suspend fun getRecentPrecipitation(region: Region) =
        Result.success(ConditionsSummary(region = region, totalPrecipitationMm = 0.0, daysSinceSignificantRain = null))
}

private object DistanceUnitStubTripPlanningWeatherProvider : TripPlanningWeatherProvider {
    override suspend fun getWeatherSeries(region: Region): Result<WeatherSeries> =
        Result.failure(UnsupportedOperationException("trip windows not exercised by this test"))
}

private object DistanceUnitStubHistoricalWeatherProvider : HistoricalWeatherProvider {
    override suspend fun getHistoricalPrecipitation(region: Region, from: LocalDate, through: LocalDate): Result<List<DailyWeather>> =
        Result.failure(UnsupportedOperationException("seasonal pattern not exercised by this test"))
}

private class DistanceUnitInMemoryPlannedTripRepository : PlannedTripRepository {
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

private object DistanceUnitStubOfflineMapRepository : OfflineMapRepository {
    override suspend fun readForBudget() = listedOnlyBudgetRead()
    override suspend fun download(name: String, region: Region, onProgress: (Int, Int) -> Unit): Result<OfflineRegionSummary> =
        Result.failure(UnsupportedOperationException("offline maps not exercised by this test"))
    override suspend fun deleteRegion(id: Long): Result<Unit> =
        Result.failure(UnsupportedOperationException("offline maps not exercised by this test"))
    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = Result.success(emptyList())
}

private object DistanceUnitStubMapPreferencesRepository : MapPreferencesRepository {
    override suspend fun getLastPickedRegion(): Result<Region?> = Result.success(null)
    override suspend fun setLastPickedRegion(region: Region): Result<Unit> = Result.success(Unit)
    override suspend fun getStaleThresholdDays(): Result<Int> = Result.success(DEFAULT_STALE_THRESHOLD_DAYS)
    override suspend fun setStaleThresholdDays(days: Int): Result<Unit> = Result.success(Unit)
    override suspend fun getNightModeMaps(): Result<Boolean> = Result.success(false)
    override suspend fun setNightModeMaps(night: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun getMapFullscreen(): Result<Boolean> = Result.failure(UnsupportedOperationException("map fullscreen preference not exercised by this test"))
    override suspend fun setMapFullscreen(fullscreen: Boolean): Result<Unit> = Result.failure(UnsupportedOperationException("map fullscreen preference not exercised by this test"))
}

private object DistanceUnitStubAppThemePreferenceRepository : AppThemePreferenceRepository {
    override suspend fun getThemeMode(): Result<AppThemeMode> = Result.success(AppThemeMode.LIGHT)
    override suspend fun setThemeMode(mode: AppThemeMode): Result<Unit> = Result.success(Unit)
}
