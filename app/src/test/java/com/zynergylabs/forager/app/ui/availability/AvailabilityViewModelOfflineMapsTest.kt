package com.zynergylabs.forager.app.ui.availability

import com.zynergylabs.forager.app.domain.ComputeFruitingLagDistributionUseCase
import com.zynergylabs.forager.app.domain.ComputeTripWindowsUseCase
import com.zynergylabs.forager.app.domain.DEFAULT_STALE_THRESHOLD_DAYS
import com.zynergylabs.forager.app.domain.DeletePlannedTripUseCase
import com.zynergylabs.forager.app.domain.AppThemePreferenceRepository
import com.zynergylabs.forager.app.domain.EntryReferenceCountSource
import com.zynergylabs.forager.app.domain.FakeEntryReferenceCountSource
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
import com.zynergylabs.forager.app.domain.OfflineBudgetRead
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.listedOnlyBudgetRead
import com.zynergylabs.forager.app.domain.PlannedTripRepository
import com.zynergylabs.forager.app.domain.PredictAvailabilityUseCase
import com.zynergylabs.forager.app.domain.SavePlannedTripUseCase
import com.zynergylabs.forager.app.domain.SearchTaxaUseCase
import com.zynergylabs.forager.app.domain.TaxonSearchRepository
import com.zynergylabs.forager.app.domain.TripPlanningWeatherProvider
import com.zynergylabs.forager.app.domain.WeatherProvider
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
import java.io.IOException
import java.time.LocalDate
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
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

/**
 * Settings' "Offline Maps" state machine, end to end: the real [AvailabilityViewModel] over a
 * hand-written [OfflineMapRepository] fake this test fully controls — the same "real ViewModel
 * over fakes" style as [AvailabilityViewModelPlannedTripsTest] and [AvailabilityViewModelFilterTest].
 *
 * Always downloads from the one fixed source [OfflineMapRepository] hardcodes — there is no style
 * choice any more (see that interface's doc comment for why that parameter was removed and for the
 * current source's identity), so unlike an earlier revision of this file, nothing here asserts on
 * "which style" a download targeted.
 *
 * What this cannot cover: actual tile download/delete I/O and MapLibre `OfflineManager` behavior —
 * that's Android file and network I/O, unverifiable headlessly, and is
 * `com.zynergylabs.forager.app.map.MapLibreOfflineMapRepository`'s own concern rather than this ViewModel's.
 * This file covers the loading → success/failure state machine the UI actually renders from.
 */
private val REFERENCE_REGION = Region(lat = 45.3736, lng = -118.8834, radiusKm = 15)

private val REFERENCE_REGION_SUMMARY = OfflineRegionSummary(
    id = 1L,
    name = "Chanterelle Ridge",
    region = REFERENCE_REGION,
    minZoom = OfflineMapRepository.MIN_ZOOM,
    maxZoom = OfflineMapRepository.MAX_ZOOM,
    tileCount = 234,
    sizeBytes = 4_200_000L,
    createdAtEpochMillis = 1_755_000_000_000L,
)

private object OfflineMapsNoOpLocationTracker : LocationTracker {
    override val fixes: Flow<LocationFix> = emptyFlow()
}

private object OfflineMapsUnusedLocationProvider : LocationProvider {
    override suspend fun getCurrentLocation(): LocationResult =
        error("getCurrentLocation() is not part of this test's path and must not be called")
}

private object OfflineMapsEmptyRepository : MushroomRepository, TaxonSearchRepository {
    override suspend fun getSpeciesCounts(region: Region, month: Int, filter: TaxonFilter) =
        Result.success(emptyList<SpeciesObservationCount>())
    override suspend fun getSightings(region: Region, month: Int, filter: TaxonFilter) =
        Result.success(SightingsPage(sightings = emptyList<Sighting>(), totalResults = 0))
    override suspend fun searchTaxa(query: String) = Result.success(emptyList<TaxonSearchResult>())
}

private object OfflineMapsStubHistoricalWeatherProvider : HistoricalWeatherProvider {
    override suspend fun getHistoricalPrecipitation(region: Region, from: LocalDate, through: LocalDate): Result<List<DailyWeather>> =
        Result.failure(UnsupportedOperationException("seasonal pattern not exercised by this test"))
}

private object OfflineMapsStubWeatherProvider : WeatherProvider {
    override suspend fun getRecentPrecipitation(region: Region) =
        Result.success(ConditionsSummary(region = region, totalPrecipitationMm = 0.0, daysSinceSignificantRain = null))
}

private object OfflineMapsStubTripPlanningWeatherProvider : TripPlanningWeatherProvider {
    override suspend fun getWeatherSeries(region: Region): Result<WeatherSeries> =
        Result.failure(UnsupportedOperationException("trip windows not exercised by this test"))
}

private object OfflineMapsStubPlannedTripRepository : PlannedTripRepository {
    override suspend fun getAll(): Result<List<PlannedTrip>> = Result.success(emptyList())
    override suspend fun save(trip: PlannedTrip): Result<Unit> =
        Result.failure(UnsupportedOperationException("planned trips not exercised by this test"))
    override suspend fun delete(id: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("planned trips not exercised by this test"))
}

/** Always Idle/absent — this ViewModel's own preferences-load failure path is log-only (see [AvailabilityViewModel.loadOfflineMapPreferences]), nothing here exercises it. */
private object OfflineMapsStubMapPreferencesRepository : MapPreferencesRepository {
    override suspend fun getLastPickedRegion(): Result<Region?> = Result.success(null)
    override suspend fun setLastPickedRegion(region: Region): Result<Unit> = Result.success(Unit)
    override suspend fun getStaleThresholdDays(): Result<Int> = Result.success(DEFAULT_STALE_THRESHOLD_DAYS)
    override suspend fun setStaleThresholdDays(days: Int): Result<Unit> = Result.success(Unit)
    override suspend fun getNightModeMaps(): Result<Boolean> = Result.success(false)
    override suspend fun setNightModeMaps(night: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun getMapFullscreen(): Result<Boolean> = Result.failure(UnsupportedOperationException("map fullscreen preference not exercised by this test"))
    override suspend fun setMapFullscreen(fullscreen: Boolean): Result<Unit> = Result.failure(UnsupportedOperationException("map fullscreen preference not exercised by this test"))
}

private object OfflineMapsStubUnitSystemPreferenceRepository : UnitSystemPreferenceRepository {
    override suspend fun getUnitSystem(): Result<UnitSystem> = Result.success(UnitSystem.IMPERIAL)
    override suspend fun setUnitSystem(system: UnitSystem): Result<Unit> = Result.success(Unit)
}

private object OfflineMapsStubAppThemePreferenceRepository : AppThemePreferenceRepository {
    override suspend fun getThemeMode(): Result<AppThemeMode> = Result.success(AppThemeMode.LIGHT)
    override suspend fun setThemeMode(mode: AppThemeMode): Result<Unit> = Result.success(Unit)
}

/**
 * Fully controlled by each test: [listRegionsResult] answers `listRegions()` (called once on every
 * ViewModel init, and again after every successful download/delete), [downloadResult] and
 * [progressSteps] answer `download()`, [deleteRegionResult] answers `deleteRegion()`.
 * [downloadCalled] proves invalid input never reaches the repository at all. A successful
 * `download()`/`deleteRegion()` updates [listRegionsResult] itself, mirroring how the real
 * Room-backed implementation makes a completed write immediately visible to the next read.
 */
private class RecordingOfflineMapRepository(
    var listRegionsResult: Result<List<OfflineRegionSummary>> = Result.success(emptyList()),
) : OfflineMapRepository {
    /** The tiles of regions the store keeps unlisted, for [readForBudget] (dispatch 2026-12-21-01). */
    var keptUnlistedTiles = 0L
    override suspend fun readForBudget() = listRegions().map { OfflineBudgetRead(it, keptUnlistedTiles) }

    /** When set, [download] waits for it, so a test can act while a download runs. */
    var downloadGate: CompletableDeferred<Unit>? = null

    /** When set, [deleteRegion] waits for it before the store forgets the region, as MapLibre's delete takes its time. */
    var deleteGate: CompletableDeferred<Unit>? = null

    /** How many downloads were started. */
    var downloadCount = 0
    var downloadResult: Result<OfflineRegionSummary> = Result.failure(IllegalStateException("downloadResult not configured"))
    var progressSteps: List<Pair<Int, Int>> = emptyList()
    var deleteRegionResult: Result<Unit> = Result.success(Unit)
    var notDownloaded: List<OfflineRegionSummary> = emptyList()
    val replaced = mutableListOf<Pair<Long, Long>>()

    var downloadCalled = false
    var lastName: String? = null
    var lastRegion: Region? = null
    var lastDeletedId: Long? = null

    /** Every id [deleteRegion] was called with, in order — the MapLibre tile delete plus row delete the real one runs (journal redesign J4). */
    val deletedIds = mutableListOf<Long>()

    override suspend fun download(
        name: String,
        region: Region,
        onProgress: (downloaded: Int, total: Int) -> Unit,
    ): Result<OfflineRegionSummary> {
        downloadCalled = true
        downloadCount++
        downloadGate?.await()
        lastName = name
        lastRegion = region
        progressSteps.forEach { (downloaded, total) -> onProgress(downloaded, total) }
        downloadResult.onSuccess { summary -> listRegionsResult = Result.success((listRegionsResult.getOrNull().orEmpty()) + summary) }
        return downloadResult
    }

    override suspend fun deleteRegion(id: Long): Result<Unit> {
        lastDeletedId = id
        deletedIds += id
        deleteGate?.await()
        deleteRegionResult.onSuccess {
            listRegionsResult = Result.success(listRegionsResult.getOrNull().orEmpty().filterNot { it.id == id })
        }
        return deleteRegionResult
    }

    override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = listRegionsResult

    /** When set, [listNotDownloadedRegions] fails with it (dispatch 2026-09-28-658, M2). */
    var notDownloadedFailure: Throwable? = null

    override suspend fun listNotDownloadedRegions(): Result<List<OfflineRegionSummary>> =
        notDownloadedFailure?.let { Result.failure(it) } ?: Result.success(notDownloaded)

    override suspend fun replaceRegion(oldId: Long, newId: Long): Result<Unit> {
        replaced += oldId to newId
        notDownloaded = notDownloaded.filterNot { it.id == oldId }
        return Result.success(Unit)
    }
}

class AvailabilityViewModelOfflineMapsTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val searchCache = InMemorySearchCacheRepository()

    private fun viewModel(
        offlineMapRepository: OfflineMapRepository,
        mapPreferencesRepository: MapPreferencesRepository = OfflineMapsStubMapPreferencesRepository,
        entryReferenceCounts: EntryReferenceCountSource = NoEntryReferenceCounts,
        pendingDeleteCommitScope: CoroutineScope? = null,
    ): AvailabilityViewModel = AvailabilityViewModel(
        locationProvider = OfflineMapsUnusedLocationProvider,
        locationTracker = OfflineMapsNoOpLocationTracker,
        getAvailability = GetAvailabilityUseCase(PredictAvailabilityUseCase(OfflineMapsEmptyRepository), searchCache),
        getRecentSearches = GetRecentSearchesUseCase(searchCache),
        getSightings = GetSightingsUseCase(OfflineMapsEmptyRepository),
        searchTaxa = SearchTaxaUseCase(OfflineMapsEmptyRepository),
        getConditions = GetConditionsUseCase(OfflineMapsStubWeatherProvider),
        getTripWindows = GetTripWindowsUseCase(OfflineMapsStubTripPlanningWeatherProvider, ComputeTripWindowsUseCase()),
        getPlannedTrips = GetPlannedTripsUseCase(OfflineMapsStubPlannedTripRepository),
        savePlannedTrip = SavePlannedTripUseCase(OfflineMapsStubPlannedTripRepository),
        deletePlannedTrip = DeletePlannedTripUseCase(OfflineMapsStubPlannedTripRepository),
        getSeasonalPattern = GetSeasonalPatternUseCase(
            GetSightingsUseCase(OfflineMapsEmptyRepository),
            OfflineMapsStubHistoricalWeatherProvider,
            ComputeFruitingLagDistributionUseCase(),
        ),
        offlineMapRepository = offlineMapRepository,
        mapPreferencesRepository = mapPreferencesRepository,
        unitSystemPreferenceRepository = OfflineMapsStubUnitSystemPreferenceRepository,
        appThemePreferenceRepository = OfflineMapsStubAppThemePreferenceRepository,
        getTodaysForecast = GetTodaysForecastUseCase(OfflineMapsStubTripPlanningWeatherProvider),
        entryReferenceCounts = entryReferenceCounts,
        pendingDeleteCommitScope = pendingDeleteCommitScope ?: com.zynergylabs.forager.app.ui.log.PendingDeleteCommitScope,
    )

    /** Mirrors how [AvailabilityScreen]'s picker map now sets these — panning and confirming with OK, not typing. */
    private fun AvailabilityViewModel.pickReferenceRegion() {
        onOfflineMapLatChanged(REFERENCE_REGION.lat.toString())
        onOfflineMapLngChanged(REFERENCE_REGION.lng.toString())
        onOfflineMapRadiusChanged(REFERENCE_REGION.radiusKm)
    }

    @Test
    fun `starts Idle with no regions when nothing is on disk`() = runTest(dispatcher) {
        val vm = viewModel(RecordingOfflineMapRepository(listRegionsResult = Result.success(emptyList())))
        advanceUntilIdle()

        assertEquals(OfflineMapStatus.Idle, vm.uiState.value.offlineDownloadStatus)
        assertTrue(vm.uiState.value.offlineRegions.isEmpty())
    }

    @Test
    fun `reflects what listRegions reports as already downloaded, on startup`() = runTest(dispatcher) {
        val vm = viewModel(RecordingOfflineMapRepository(listRegionsResult = Result.success(listOf(REFERENCE_REGION_SUMMARY))))
        advanceUntilIdle()

        assertEquals(listOf(REFERENCE_REGION_SUMMARY), vm.uiState.value.offlineRegions)
        assertNull(vm.uiState.value.offlineRegionsErrorMessage)
    }

    /**
     * Dispatch 2026-09-28-658 (M2): the downloaded regions read, the restored ones did not. The list
     * holds what was read, and the screen's message says it is partial. Before, the message was
     * cleared and the shorter list read as complete.
     */
    @Test
    fun `a failed read of restored regions shows the downloaded ones and says the list is partial`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.success(listOf(REFERENCE_REGION_SUMMARY)))
        repository.notDownloadedFailure = IOException("restored rows unreadable")
        val vm = viewModel(repository)
        advanceUntilIdle()

        assertEquals(listOf(REFERENCE_REGION_SUMMARY), vm.uiState.value.offlineRegions)
        assertEquals(RESTORED_REGIONS_UNREADABLE_MESSAGE, vm.uiState.value.offlineRegionsErrorMessage)
    }

    /**
     * CLAUDE.md: a failure is reported, not swallowed into a plausible-looking empty list. Per the
     * error-presentation spec's belief-changing rule, a region-list-load failure isn't the same
     * category as a download failure — it's reported via [AvailabilityUiState.offlineRegionsErrorMessage],
     * not [AvailabilityUiState.offlineDownloadStatus].
     */
    @Test
    fun `a listRegions read failure is reported via offlineRegionsErrorMessage, not silently as an empty list`() = runTest(dispatcher) {
        val vm = viewModel(RecordingOfflineMapRepository(listRegionsResult = Result.failure(IOException("corrupt metadata blob"))))
        advanceUntilIdle()

        // Error-presentation spec's absolute rule: the exception's own message never reaches a
        // user-facing field, however recognizable — this used to read "corrupt metadata blob" verbatim.
        assertEquals("Couldn't read offline regions.", vm.uiState.value.offlineRegionsErrorMessage)
        assertTrue(vm.uiState.value.offlineRegions.isEmpty())
    }

    @Test
    fun `invalid coordinates are rejected without ever calling the repository`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository()
        val vm = viewModel(repository)
        advanceUntilIdle()

        vm.onOfflineMapLatChanged("not a number")
        vm.onOfflineMapLngChanged("-118.8834")
        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        assertFalse(repository.downloadCalled)
        val status = vm.uiState.value.offlineDownloadStatus
        assertTrue(status is OfflineMapStatus.Failed)
        assertTrue((status as OfflineMapStatus.Failed).message.contains("valid latitude"))
    }

    @Test
    fun `an out-of-range latitude is rejected the same way`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository()
        val vm = viewModel(repository)
        advanceUntilIdle()

        vm.onOfflineMapLatChanged("120")
        vm.onOfflineMapLngChanged("-118.8834")
        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        assertFalse(repository.downloadCalled)
        assertTrue(vm.uiState.value.offlineDownloadStatus is OfflineMapStatus.Failed)
    }

    @Test
    fun `a successful download ends Succeeded, targeting the picked region under a default name`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository().apply {
            progressSteps = listOf(0 to 10, 5 to 10, 10 to 10)
            downloadResult = Result.success(REFERENCE_REGION_SUMMARY)
        }
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.pickReferenceRegion()

        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        assertTrue(repository.downloadCalled)
        assertEquals(REFERENCE_REGION, repository.lastRegion)
        // The name field was never typed into (see pickReferenceRegion) — a blank name defaults to
        // "Region N" rather than blocking the download.
        assertEquals("Region 1", repository.lastName)
        assertEquals(OfflineMapStatus.Succeeded, vm.uiState.value.offlineDownloadStatus)
    }

    /**
     * The in-flight case, tested separately from the success case above rather than by collecting
     * every [AvailabilityUiState] the download passes through: [MutableStateFlow]'s own StateFlow
     * conflates updates a collector isn't actively suspended between, so a fake `download()` with no
     * real suspension point between progress calls can post several updates a collector never
     * observes — that's a property of StateFlow, not a bug in the ViewModel. Parking the fake
     * mid-download with [awaitCancellation] instead makes "state reflects the latest progress"
     * directly observable: nothing later overwrites it, because nothing later runs.
     */
    @Test
    fun `an in-flight download reports Downloading with the latest progress reported so far`() = runTest(dispatcher) {
        val repository = object : OfflineMapRepository {
            override suspend fun readForBudget() = listedOnlyBudgetRead()
            override suspend fun download(
                name: String,
                region: Region,
                onProgress: (downloaded: Int, total: Int) -> Unit,
            ): Result<OfflineRegionSummary> {
                onProgress(0, 10)
                onProgress(4, 10)
                awaitCancellation()
            }

            override suspend fun deleteRegion(id: Long): Result<Unit> = Result.success(Unit)
            override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = Result.success(emptyList())
        }
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.pickReferenceRegion()

        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        val status = vm.uiState.value.offlineDownloadStatus
        assertTrue(status is OfflineMapStatus.Downloading)
        assertEquals(4, (status as OfflineMapStatus.Downloading).downloaded)
        assertEquals(10, status.total)
    }

    @Test
    fun `a failed download is reported as Failed, not silently as success, without the repository's raw message`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository().apply {
            downloadResult = Result.failure(IOException("3 of 40 tiles failed to download."))
        }
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.pickReferenceRegion()

        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        val status = vm.uiState.value.offlineDownloadStatus
        assertTrue(status is OfflineMapStatus.Failed)
        assertEquals("Couldn't download offline maps.", (status as OfflineMapStatus.Failed).message)
    }

    @Test
    fun `deleting a region removes it from offlineRegions`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.success(listOf(REFERENCE_REGION_SUMMARY)))
        val vm = viewModel(repository)
        advanceUntilIdle()
        assertEquals(listOf(REFERENCE_REGION_SUMMARY), vm.uiState.value.offlineRegions)

        vm.onDeleteOfflineRegion(REFERENCE_REGION_SUMMARY.id)
        advanceUntilIdle()

        assertEquals(REFERENCE_REGION_SUMMARY.id, repository.lastDeletedId)
        assertTrue(vm.uiState.value.offlineRegions.isEmpty())
    }

    /**
     * Per the error-presentation spec's belief-changing rule, a failed delete is reported the same
     * neutral way a region-list-load failure is (via [AvailabilityUiState.offlineRegionsErrorMessage]),
     * not through [AvailabilityUiState.offlineDownloadStatus] — deletion isn't a download, and the
     * region simply staying in the list already shows the delete didn't take effect.
     */
    @Test
    fun `a delete failure is reported via offlineRegionsErrorMessage rather than silently leaving the region`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.success(listOf(REFERENCE_REGION_SUMMARY))).apply {
            deleteRegionResult = Result.failure(IOException("couldn't delete tiles"))
        }
        val vm = viewModel(repository)
        advanceUntilIdle()

        vm.onDeleteOfflineRegion(REFERENCE_REGION_SUMMARY.id)
        advanceUntilIdle()

        assertEquals("Couldn't delete that region.", vm.uiState.value.offlineRegionsErrorMessage)
        assertEquals(listOf(REFERENCE_REGION_SUMMARY), vm.uiState.value.offlineRegions)
    }

    /**
     * Tile-estimate dispatch, re-sized by the two-data-corrections dispatch (Part B): a radius that
     * fits the 6000-tile budget must not be refused. The slider's maximum is now 24 km, sized to
     * fit at the tile archive's northern edge (49.60°N) — the worst case the app supports — where a
     * 24 km region at this longitude costs 5120 tiles against the served ceiling of 15 (literal from
     * the pre-build report's independent derivation). Driven through the real pre-flight gate
     * (onDownloadOfflineMaps), asserting the repository was actually asked to download that
     * region — not merely that no Failed status appeared. Fails with MAX_RADIUS_KM reverted to 50
     * (22 028 tiles worst-case here, refused) and with SERVED_MAX_ZOOM at anything above 15.
     */
    @Test
    fun `the slider's maximum radius fits the budget at the archive's northern edge and reaches the repository`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository().apply { downloadResult = Result.success(REFERENCE_REGION_SUMMARY) }
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.onOfflineMapLatChanged("49.60")
        vm.onOfflineMapLngChanged("-119.091375")
        vm.onOfflineMapRadiusChanged(OfflineMapRepository.MAX_RADIUS_KM)

        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        assertTrue("expected the pre-flight gate to let a ${OfflineMapRepository.MAX_RADIUS_KM} km region through to the repository", repository.downloadCalled)
        assertEquals(Region(lat = 49.60, lng = -119.091375, radiusKm = 24), repository.lastRegion)
        assertTrue(vm.uiState.value.offlineDownloadStatus !is OfflineMapStatus.Failed)
    }

    /**
     * Two-data-corrections dispatch, Part B: the offline radius clamps to its own ceiling
     * (OfflineMapRepository.MAX_RADIUS_KM = 24), no longer the search radius's 50 — and one step
     * above the ceiling is not reachable even by a direct call, which is the tightest statement of
     * "not reachable from the UI" the ViewModel can make (the slider's own range is asserted in
     * AvailabilityScreenSettingsPanelTest). Literals, not the constants: this test is what notices
     * the constants moving.
     */
    @Test
    fun `the offline map radius is clamped to the offline ceiling, not the search radius's`() = runTest(dispatcher) {
        val vm = viewModel(RecordingOfflineMapRepository())
        advanceUntilIdle()

        vm.onOfflineMapRadiusChanged(500)
        assertEquals(24, vm.uiState.value.offlineMapRadiusKm)

        vm.onOfflineMapRadiusChanged(25)
        assertEquals(24, vm.uiState.value.offlineMapRadiusKm)

        vm.onOfflineMapRadiusChanged(24)
        assertEquals(24, vm.uiState.value.offlineMapRadiusKm)

        vm.onOfflineMapRadiusChanged(-5)
        assertEquals(1, vm.uiState.value.offlineMapRadiusKm)

        // The search radius keeps its own ceiling: the two no longer share a constant.
        vm.onRadiusChanged(500)
        assertEquals(50, vm.uiState.value.radiusKm)
    }

    /**
     * A last-picked radius persisted before the ceiling shrank (up to 50 km) is restored at the
     * ceiling, not above the slider's range — otherwise the picker would open on a value the slider
     * cannot represent and the gate would refuse the first download. Fails with the clamp removed
     * from loadOfflineMapPreferences (restores 50).
     */
    @Test
    fun `a last-picked radius from before the ceiling shrank is restored at the ceiling`() = runTest(dispatcher) {
        val fiftyKmLastPicked = object : MapPreferencesRepository by OfflineMapsStubMapPreferencesRepository {
            override suspend fun getLastPickedRegion(): Result<Region?> = Result.success(Region(lat = 45.357, lng = -119.091375, radiusKm = 50))
        }
        val vm = viewModel(RecordingOfflineMapRepository(), mapPreferencesRepository = fiftyKmLastPicked)
        advanceUntilIdle()

        assertEquals(24, vm.uiState.value.offlineMapRadiusKm)
        assertTrue(vm.uiState.value.offlineMapRadiusTouched)
    }

    @Test
    fun `the offline map region is independent of the main search region`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository().apply {
            downloadResult = Result.success(REFERENCE_REGION_SUMMARY)
        }
        val vm = viewModel(repository)
        advanceUntilIdle()

        // The main search region is never touched by this test, and must stay null: the offline
        // map's region picker is standalone, per this task's own decisions.
        vm.pickReferenceRegion()
        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        assertNull(vm.uiState.value.region)
        assertEquals(REFERENCE_REGION, repository.lastRegion)
    }
    // ---- Journal redesign J4, D1/D3: a swiped region is pending, and its tiles stay, until its snackbar ends ----

    private val secondRegion = REFERENCE_REGION_SUMMARY.copy(id = 2L, name = "Molalla", tileCount = 120, createdAtEpochMillis = 1_755_100_000_000L)

    private fun twoRegions() = RecordingOfflineMapRepository(listRegionsResult = Result.success(listOf(REFERENCE_REGION_SUMMARY, secondRegion)))

    @Test
    fun `a requested region delete is pending, hidden from visibleOfflineRegions, and the tile delete is not called`() = runTest(dispatcher) {
        val repository = twoRegions()
        val vm = viewModel(repository, entryReferenceCounts = FakeEntryReferenceCountSource(offlineRegions = mapOf(1L to 3)))
        advanceUntilIdle()

        vm.requestDeleteOfflineRegion(1L)
        advanceUntilIdle()

        val pending = requireNotNull(vm.uiState.value.pendingOfflineRegionDelete)
        assertEquals(1L, pending.item.id)
        assertEquals(3, pending.entryReferenceCount)
        assertEquals(listOf(2L), vm.uiState.value.visibleOfflineRegions.map { it.id })
        assertEquals("the tile budget still counts the pending region's tiles", listOf(1L, 2L), vm.uiState.value.offlineRegions.map { it.id })
        assertEquals(emptyList<Long>(), repository.deletedIds)
    }

    @Test
    fun `undo of a pending region delete shows it again and deletes no tiles`() = runTest(dispatcher) {
        val repository = twoRegions()
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.requestDeleteOfflineRegion(1L)
        advanceUntilIdle()
        assertEquals("positive control: pending before the undo", listOf(2L), vm.uiState.value.visibleOfflineRegions.map { it.id })

        vm.undoDeleteOfflineRegion(1L)
        advanceUntilIdle()

        assertNull(vm.uiState.value.pendingOfflineRegionDelete)
        assertEquals(listOf(1L, 2L), vm.uiState.value.visibleOfflineRegions.map { it.id })
        assertEquals(emptyList<Long>(), repository.deletedIds)
    }

    @Test
    fun `committing a pending region delete runs the tile delete once, for that region`() = runTest(dispatcher) {
        val repository = twoRegions()
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.requestDeleteOfflineRegion(1L)
        advanceUntilIdle()

        vm.commitDeleteOfflineRegion(1L)
        advanceUntilIdle()
        vm.commitDeleteOfflineRegion(1L)
        advanceUntilIdle()

        assertEquals(listOf(1L), repository.deletedIds)
        assertNull(vm.uiState.value.pendingOfflineRegionDelete)
        assertEquals(listOf(2L), vm.uiState.value.visibleOfflineRegions.map { it.id })
        assertEquals(listOf(2L), vm.uiState.value.offlineRegions.map { it.id })
    }

    @Test
    fun `a second region delete commits the first when it replaces it`() = runTest(dispatcher) {
        val repository = twoRegions()
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.requestDeleteOfflineRegion(1L)
        advanceUntilIdle()

        vm.requestDeleteOfflineRegion(2L)
        advanceUntilIdle()

        assertEquals(listOf(1L), repository.deletedIds)
        assertEquals(2L, vm.uiState.value.pendingOfflineRegionDelete?.item?.id)
        assertEquals(emptyList<Long>(), vm.uiState.value.visibleOfflineRegions.map { it.id })
    }

    @Test
    fun `a region delete still pending when the ViewModel is cleared is committed`() = runTest(dispatcher) {
        val repository = twoRegions()
        val testScope: CoroutineScope = this
        val store = ViewModelStore()
        val vm = ViewModelProvider(
            store,
            viewModelFactory { initializer { viewModel(repository, pendingDeleteCommitScope = testScope) } },
        )[AvailabilityViewModel::class.java]
        advanceUntilIdle()
        vm.requestDeleteOfflineRegion(1L)
        advanceUntilIdle()
        assertEquals(emptyList<Long>(), repository.deletedIds)

        store.clear()
        advanceUntilIdle()

        assertEquals(listOf(1L), repository.deletedIds)
    }

    // ---- restored regions (dispatch 2026-09-28-137, item 1, owner "1 B") ---------------------------------

    private val restoredRegion = REFERENCE_REGION_SUMMARY.copy(
        id = 5L, name = "Cedar Creek", region = Region(lat = 45.5, lng = -119.7875, radiusKm = 8),
        tileCount = 0, sizeBytes = 0L, isDownloaded = false,
    )

    @Test
    fun `a restored region with no tiles is listed beside the downloaded ones, marked as not downloaded`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.success(listOf(REFERENCE_REGION_SUMMARY)))
        repository.notDownloaded = listOf(restoredRegion)

        val vm = viewModel(repository)
        advanceUntilIdle()

        val regions = vm.uiState.value.offlineRegions
        assertEquals(listOf(1L, 5L), regions.map { it.id })
        assertEquals(listOf(true, false), regions.map { it.isDownloaded })
    }

    @Test
    fun `Download again downloads from the row's stored centre and radius through the existing download, then replaces the old row`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository()
        repository.notDownloaded = listOf(restoredRegion)
        repository.downloadResult = Result.success(REFERENCE_REGION_SUMMARY.copy(id = 42L, name = "Cedar Creek", region = restoredRegion.region))
        val vm = viewModel(repository)
        advanceUntilIdle()

        vm.onDownloadAgain(5L)
        advanceUntilIdle()

        assertEquals("the stored centre and radius", Region(lat = 45.5, lng = -119.7875, radiusKm = 8), repository.lastRegion)
        assertEquals("the stored name", "Cedar Creek", repository.lastName)
        assertEquals("the old row now stands for the new region, and its references follow", listOf(5L to 42L), repository.replaced)
        assertEquals(listOf(42L), vm.uiState.value.offlineRegions.map { it.id })
        assertEquals(OfflineMapStatus.Succeeded, vm.uiState.value.offlineDownloadStatus)
    }

    @Test
    fun `Download again is held to the same tile budget as any download`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository()
        repository.notDownloaded = listOf(restoredRegion.copy(region = Region(lat = 45.5, lng = -119.7875, radiusKm = 400)))
        val vm = viewModel(repository)
        advanceUntilIdle()

        vm.onDownloadAgain(5L)
        advanceUntilIdle()

        assertTrue("the download was never attempted", !repository.downloadCalled)
        assertTrue(vm.uiState.value.offlineDownloadStatus is OfflineMapStatus.Failed)
        assertEquals("and the row stays", listOf(5L), vm.uiState.value.offlineRegions.map { it.id })
    }

    @Test
    fun `a failed Download again keeps the row and reports the failure as a download failure`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository()
        repository.notDownloaded = listOf(restoredRegion)
        repository.downloadResult = Result.failure(java.io.IOException("offline"))
        val vm = viewModel(repository)
        advanceUntilIdle()

        vm.onDownloadAgain(5L)
        advanceUntilIdle()

        assertEquals(OfflineMapStatus.Failed("Couldn't download offline maps."), vm.uiState.value.offlineDownloadStatus)
        assertEquals(listOf(5L), vm.uiState.value.offlineRegions.map { it.id })
        assertTrue("nothing was replaced", repository.replaced.isEmpty())
    }

    @Test
    fun `reloading after a restore reads the region lists again`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository()
        val vm = viewModel(repository)
        advanceUntilIdle()
        assertEquals(emptyList<Long>(), vm.uiState.value.offlineRegions.map { it.id })
        repository.listRegionsResult = Result.success(listOf(REFERENCE_REGION_SUMMARY))
        repository.notDownloaded = listOf(restoredRegion)

        vm.reloadAfterRestore()

        assertEquals(listOf(1L, 5L), vm.uiState.value.offlineRegions.map { it.id })
    }

    // ---- T1 (dispatch 2026-10-26-21 Amendment 1, RECORD -1703): each area counts by its own estimate ----

    /** A 24 km Trail Map v3 area: estimate 5120 (the literal above), MapLibre's count double that with the band's tiles. */
    private val v3Area = REFERENCE_REGION_SUMMARY.copy(id = 9L, region = Region(lat = 49.60, lng = -119.091375, radiusKm = 24), tileCount = 10_240)

    @Test
    fun `after one 24 km v3 area the next download is gated on its estimate, so a second 24 km one is refused and a small one goes`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.success(listOf(v3Area)))
        repository.downloadResult = Result.success(REFERENCE_REGION_SUMMARY)
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.onOfflineMapLatChanged("49.60")
        vm.onOfflineMapLngChanged("-119.091375")
        vm.onOfflineMapRadiusChanged(24)
        vm.onDownloadOfflineMaps()
        advanceUntilIdle()
        assertTrue("a second 24 km area does not fit beside the first", !repository.downloadCalled)
        assertEquals(
            OfflineMapStatus.Failed("This region needs about 5120 tiles, but only 880 remain in your 6000-tile budget. Delete a region or pick a smaller radius."),
            vm.uiState.value.offlineDownloadStatus,
        )

        vm.onOfflineMapLatChanged("45.5")
        vm.onOfflineMapLngChanged("-119.7875")
        vm.onOfflineMapRadiusChanged(1)
        vm.onDownloadOfflineMaps()
        advanceUntilIdle()
        assertEquals("a 1 km area (19 tiles) fits in the 880 left", Region(lat = 45.5, lng = -119.7875, radiusKm = 1), repository.lastRegion)
    }

    @Test
    fun `Download again beside a 24 km v3 area is gated on the area's estimate too`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.success(listOf(v3Area)))
        repository.notDownloaded = listOf(restoredRegion)
        repository.downloadResult = Result.success(REFERENCE_REGION_SUMMARY.copy(id = 42L, region = restoredRegion.region))
        val vm = viewModel(repository)
        advanceUntilIdle()

        vm.onDownloadAgain(5L)
        advanceUntilIdle()

        assertEquals("the 8 km area (577 tiles) fits in the 880 left", restoredRegion.region, repository.lastRegion)
    }

    // ---- dispatch 2026-12-21-01: the tile budget is never passed (the owner: "It should never be passed by any means.") ----
    // Areas within 0.01 of 0,0 (the owner's convention for test points). Their estimates at zooms 10 to 15: A and C 2156
    // each, B 2299 (an independent slippy-map count, the method of the earlier tile-cost reports).

    private fun area(id: Long, lat: Double, lng: Double) = REFERENCE_REGION_SUMMARY.copy(id = id, name = "Area $id", region = Region(lat, lng, 24))
    private val areaA = area(21L, 0.003, -0.002)
    private val areaB = area(22L, -0.006, 0.007)
    private val areaC = Region(0.001, 0.002, 24)

    private fun AvailabilityViewModel.pick(region: Region) {
        onOfflineMapLatChanged(region.lat.toString())
        onOfflineMapLngChanged(region.lng.toString())
        onOfflineMapRadiusChanged(region.radiusKm)
    }

    private fun overBudget(needs: Int, remain: Long) = OfflineMapStatus.Failed(
        "This region needs about $needs tiles, but only $remain remain in your 6000-tile budget. Delete a region or pick a smaller radius.",
    )

    @Test
    fun `a download is refused while one runs, and nothing more is downloaded`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository()
        repository.notDownloaded = listOf(restoredRegion)
        repository.downloadResult = Result.success(REFERENCE_REGION_SUMMARY.copy(id = 30L, region = areaC))
        repository.downloadGate = CompletableDeferred()
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.pick(areaC)
        vm.onDownloadOfflineMaps()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.offlineDownloadStatus is OfflineMapStatus.Downloading)

        vm.onDownloadAgain(5L)
        advanceUntilIdle()

        assertEquals("only the first download started", 1, repository.downloadCount)
        assertTrue("the running download is still shown", vm.uiState.value.offlineDownloadStatus is OfflineMapStatus.Downloading)
        repository.downloadGate!!.complete(Unit)
        advanceUntilIdle()
    }

    @Test
    fun `a download is refused when the list can't be read at that moment, and nothing is downloaded`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.failure(java.io.IOException("store not ready")))
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.pick(areaC)

        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        assertFalse("nothing was downloaded", repository.downloadCalled)
        assertEquals(OfflineMapStatus.Failed("Couldn't read offline regions."), vm.uiState.value.offlineDownloadStatus)
        assertEquals("Couldn't read offline regions.", vm.uiState.value.offlineRegionsErrorMessage)
    }

    @Test
    fun `Download again is refused when the list can't be read at that moment`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository()
        repository.notDownloaded = listOf(restoredRegion)
        val vm = viewModel(repository)
        advanceUntilIdle()
        repository.listRegionsResult = Result.failure(java.io.IOException("store not ready"))

        vm.onDownloadAgain(5L)
        advanceUntilIdle()

        assertFalse("nothing was downloaded", repository.downloadCalled)
        assertEquals(OfflineMapStatus.Failed("Couldn't read offline regions."), vm.uiState.value.offlineDownloadStatus)
    }

    @Test
    fun `the gate uses the list read at that moment, not the one held`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.failure(java.io.IOException("store not ready")))
        val vm = viewModel(repository)
        advanceUntilIdle()
        assertTrue("the held list is empty", vm.uiState.value.offlineRegions.isEmpty())
        repository.listRegionsResult = Result.success(listOf(areaA, areaB))
        vm.pick(areaC)

        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        assertFalse(repository.downloadCalled)
        assertEquals(overBudget(2156, 1545), vm.uiState.value.offlineDownloadStatus)
    }

    @Test
    fun `a region whose committed delete has not finished still counts`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.success(listOf(areaA, areaB)))
        repository.deleteGate = CompletableDeferred()
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.requestDeleteOfflineRegion(areaA.id)
        vm.commitDeleteOfflineRegion(areaA.id)
        advanceUntilIdle()
        assertEquals("the delete has been asked for", listOf(areaA.id), repository.deletedIds)
        vm.pick(areaC)

        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        assertFalse("its tiles are still on disk, so the area does not fit", repository.downloadCalled)
        assertEquals(overBudget(2156, 1545), vm.uiState.value.offlineDownloadStatus)
        repository.deleteGate!!.complete(Unit)
        advanceUntilIdle()
    }

    @Test
    fun `regions kept on disk but not listed count against the budget`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.success(listOf(areaA)))
        repository.keptUnlistedTiles = 2_000L
        val vm = viewModel(repository)
        advanceUntilIdle()
        vm.pick(areaC)

        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        assertFalse(repository.downloadCalled)
        assertEquals(overBudget(2156, 1844), vm.uiState.value.offlineDownloadStatus)
    }

    @Test
    fun `every good read keeps the kept regions' tiles in the state`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.success(listOf(areaA)))
        repository.keptUnlistedTiles = 1_234L
        val vm = viewModel(repository)
        advanceUntilIdle()

        assertEquals(1_234L, vm.uiState.value.offlineKeptUnlistedTiles)
    }

    @Test
    fun `a good read at Download replaces the held list`() = runTest(dispatcher) {
        val repository = RecordingOfflineMapRepository(listRegionsResult = Result.failure(java.io.IOException("store not ready")))
        repository.downloadResult = Result.success(REFERENCE_REGION_SUMMARY.copy(id = 31L, region = Region(0.002, 0.001, 1)))
        repository.downloadGate = CompletableDeferred()
        val vm = viewModel(repository)
        advanceUntilIdle()
        repository.listRegionsResult = Result.success(listOf(areaA))
        vm.pick(Region(0.002, 0.001, 1))

        vm.onDownloadOfflineMaps()
        advanceUntilIdle()

        assertTrue(repository.downloadCalled)
        assertEquals("the list read at Download is the one shown", listOf(areaA.id), vm.uiState.value.offlineRegions.map { it.id })
        repository.downloadGate!!.complete(Unit)
        advanceUntilIdle()
    }
}
