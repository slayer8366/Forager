package com.zynergylabs.forager.app.ui.availability

import com.zynergylabs.forager.app.domain.EntryReferenceCountSource
import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.LocationProvider
import com.zynergylabs.forager.app.domain.LocationResult
import com.zynergylabs.forager.app.domain.MapPreferencesRepository
import com.zynergylabs.forager.app.domain.OfflineBudgetRead
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.mapdata.NoTrailMapDetail
import com.zynergylabs.forager.app.domain.mapdata.TrailMapDetail
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.domain.watchEntryReferenceCounts
import com.zynergylabs.forager.app.ui.availability.AvailabilityViewModel.Companion.TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The offline maps of [AvailabilityViewModel] (UI split Phase 2.4, PR 4, dispatch 2026-10-19-33, RECORD
 * -1453), moved out of the ViewModel unchanged: the picker's fields, opening the picker, the region list,
 * the picker's restored preferences, the direct region delete, and the launches of the two downloads. It
 * holds no state of its own. Every write to the screen's state goes through [updateState], and its
 * coroutines launch in [scope], the ViewModel's own `viewModelScope`, read each time rather than kept.
 *
 * **Whether a download starts is not decided here.** [AvailabilityViewModel.onDownloadAgain] and
 * [AvailabilityViewModel.onDownloadOfflineMaps] keep every check (the row, the coordinates, the tile
 * budget) and the opening `Downloading(0, 0)` write, at the same positions, and call [beginDownloadAgain]
 * or [beginDownload] where their launch used to be (RECORD -1450's reading, applied by the planner to
 * this series). The pending region delete is a separate class.
 */
internal class AvailabilityOfflineMaps(
    private val updateState: ((AvailabilityUiState) -> AvailabilityUiState) -> Unit,
    private val scope: () -> CoroutineScope,
    private val offlineMapRepository: OfflineMapRepository,
    private val mapPreferencesRepository: MapPreferencesRepository,
    private val locationProvider: LocationProvider,
    private val entryReferenceCounts: EntryReferenceCountSource,
    private val errorLog: ErrorLog,
    /** Told of each finished download, so a route fetch that failed with it shows "Try again" (dispatch 2026-10-23-03). */
    private val onDownloaded: (OfflineRegionSummary) -> Unit = {},
    /** Known bug 14 (dispatch 2026-11-02-02): what the picker's [detail] check asks. */
    trailMapDetail: TrailMapDetail = NoTrailMapDetail,
) {

    /** The picker's detail check (known bug 14), built here so `AvailabilityViewModel.kt` stays under 800 lines (RECORD -2150). */
    val detail = AvailabilityOfflineDetail(updateState, scope, trailMapDetail, errorLog)

    fun onOfflineMapLatChanged(text: String) {
        updateState { it.copy(offlineMapLatText = text) }
    }

    fun onOfflineMapLngChanged(text: String) {
        updateState { it.copy(offlineMapLngText = text) }
    }

    fun onOfflineMapRadiusChanged(radiusKm: Int) {
        // Touched: from here on the radius is the user's and the per-unit default never moves it —
        // see AvailabilityUiState.offlineMapRadiusTouched.
        // Clamped to the offline radius's own ceiling (OfflineMapRepository.MAX_RADIUS_KM, sized to the
        // tile budget), not the search radius's Region.clampRadiusKm it used to share.
        updateState { it.copy(offlineMapRadiusKm = OfflineMapRepository.clampRadiusKm(radiusKm), offlineMapRadiusTouched = true) }
    }

    fun onOfflineMapNameChanged(text: String) {
        updateState { it.copy(offlineMapNameText = text) }
    }

    /**
     * Called every time the "Offline Maps" submenu is opened. Two things happen:
     *
     * 1. Always tries the device's current location as the picker's opening default, overriding
     *    whatever centre was showing before (including a centre [loadOfflineMapPreferences]
     *    restored from a prior pick). The project owner's own call, after using the
     *    last-picked-centre default the design doc originally specified: opening the picker away
     *    from home is more common than opening it away from wherever was last downloaded, so "near
     *    me" should win on every open, not just the first. A denial or unavailable fix leaves
     *    whatever centre was already showing in place rather than clearing a good default just
     *    because this particular fetch failed.
     *
     * 2. Re-reads [OfflineMapRepository.listRegions] rather than trusting whatever
     *    [loadOfflineRegions] loaded once at ViewModel construction. Hardware testing found the
     *    list could come up empty right after a cold start with many regions already on disk
     *    (survived the restart). The cause, from the device logs, was not the native store still
     *    starting: the start-up read threw `MapLibreConfigurationException` because MapLibre was
     *    not yet initialised (fixed by initialising it in `ForagerApplication.onCreate`, dispatch
     *    2026-09-28-106). Re-reading on open is good practice regardless: this screen should show
     *    current state whenever it's opened.
     *
     * Both calls are safe unconditionally: [LocationProvider.getCurrentLocation] only checks
     * whether permission is already granted, never triggering the OS permission dialog itself, and
     * a `listRegions` re-read has no side effect beyond what [loadOfflineRegions] already does on
     * every call.
     */
    fun onOfflineMapsOpened(): Job {
        scope().launch {
            val result = locationProvider.getCurrentLocation()
            if (result is LocationResult.Success) {
                updateState { it.copy(offlineMapPickerDefaultCenter = LatLng(result.lat, result.lng)) }
            }
        }
        return loadOfflineRegions()
    }

    /**
     * Reads every region currently on disk — once at startup, and again every time
     * [onOfflineMapsOpened] fires. Same reasoning as [AvailabilityPlannedTrips.loadPlannedTrips] for the startup call:
     * downloaded regions have nothing to do with the region search, so this isn't gated behind one.
     *
     * A read failure (e.g. a corrupt metadata blob) is reported via
     * [AvailabilityUiState.offlineRegionsErrorMessage] — but per the error-presentation spec's
     * belief-changing rule, this is a region-*list-load* failure, not a download failure: the user
     * isn't in the middle of an action here, they just want to see what's already on disk, so this
     * renders as an absorbed, neutral read-failure the same way [conditionsErrorMessage]/
     * [plannedTripsErrorMessage] do, not with the error-red treatment [AvailabilityViewModel.onDownloadOfflineMaps]'s
     * failure gets. The prior list is kept on a failed refresh rather than cleared, so a transient
     * read error doesn't make regions that are still on disk disappear.
     */
    /**
     * Keeps [AvailabilityUiState.offlineRegionEntryReferenceCounts] live for the ViewModel's life, so a journal
     * entry saved or deleted changes a region's delete message at once (dispatch 2026-10-28-08, RECORD -1781).
     * Until then [loadOfflineRegions] read the counts once per load. Called once, from the ViewModel's `init`.
     */
    fun watchReferenceCounts() {
        watchEntryReferenceCounts(scope(), entryReferenceCounts.offlineRegionCounts(), errorLog, "offline region") { counts ->
            updateState { it.copy(offlineRegionEntryReferenceCounts = counts) }
        }
    }

    fun loadOfflineRegions(): Job = scope().launch { readAndStore() }

    /**
     * One read of the store, at this moment, stored as [loadOfflineRegions] always stored it, and with the tiles of the
     * regions the store keeps on disk without listing them ([AvailabilityUiState.offlineKeptUnlistedTiles], dispatch
     * 2026-12-21-01). Returns the read for the download's gate ([AvailabilityOfflineDownloadGate]), or `null` when it
     * failed, which is logged and shown as before. Read through [OfflineMapRepository.readForBudget], which lists what
     * [OfflineMapRepository.listRegions] lists.
     */
    suspend fun readAndStore(): OfflineBudgetRead? =
        offlineMapRepository.readForBudget().fold(
            onSuccess = { read ->
                // Regions restored from a backup with no tiles here are listed after the downloaded ones (owner, "1 B").
                // Dispatch 2026-09-28-658 (M2): a failed read of them is a partial list, and the
                // screen says so, rather than showing the downloaded ones as if they were all.
                var partialMessage: String? = null
                val restored = offlineMapRepository.listNotDownloadedRegions().getOrElse { error ->
                    errorLog.w(TAG, "Couldn't read restored offline regions; showing the downloaded ones only, and saying so.", error)
                    partialMessage = RESTORED_REGIONS_UNREADABLE_MESSAGE
                    emptyList()
                }
                val regions = read.regions + restored
                // The counts are not read here: [watchReferenceCounts] keeps them live (dispatch 2026-10-28-08).
                updateState {
                    it.copy(
                        offlineRegions = regions,
                        offlineRegionsErrorMessage = partialMessage,
                        offlineKeptUnlistedTiles = read.keptUnlistedTiles,
                    )
                }
                read
            },
            onFailure = { error ->
                errorLog.w(TAG, OFFLINE_REGIONS_UNREADABLE_MESSAGE, error)
                updateState { it.copy(offlineRegionsErrorMessage = OFFLINE_REGIONS_UNREADABLE_MESSAGE) }
                null
            },
        )

    /**
     * Restores the picker's remembered radius and the staleness badge threshold from
     * [MapPreferencesRepository] — both remembered user intent rather than derived state. The
     * restored centre only matters as a fallback now: [onOfflineMapsOpened] overrides it with the
     * device's current location on every open when that succeeds — this is what the picker shows
     * before that ever runs, or if a later location fetch fails.
     *
     * A read failure here leaves the built-in fallbacks in place
     * ([AvailabilityUiState.offlineMapPickerDefaultCenter] stays `null`,
     * [AvailabilityUiState.offlineStaleThresholdDays] stays [com.zynergylabs.forager.app.domain.DEFAULT_STALE_THRESHOLD_DAYS])
     * rather than blocking the picker on a preferences read that isn't essential to using it — this
     * is deliberately not surfaced to [AvailabilityUiState] at all, since there is no belief for the
     * user to hold about a preference they never see; the throwable is still logged, not silently
     * discarded, per CLAUDE.md.
     */
    fun loadOfflineMapPreferences() {
        scope().launch {
            mapPreferencesRepository.getLastPickedRegion().fold(
                onSuccess = { region ->
                    if (region != null) {
                        updateState {
                            it.copy(
                                offlineMapPickerDefaultCenter = LatLng(region.lat, region.lng),
                                // Clamped: a radius picked before the ceiling shrank to
                                // OfflineMapRepository.MAX_RADIUS_KM (up to 50 km) is restored at the
                                // ceiling, not above the slider's own range.
                                offlineMapRadiusKm = OfflineMapRepository.clampRadiusKm(region.radiusKm),
                                // A restored last-picked radius is the user's own — see
                                // AvailabilityUiState.offlineMapRadiusTouched.
                                offlineMapRadiusTouched = true,
                            )
                        }
                    }
                },
                onFailure = { error -> errorLog.w(TAG, "Couldn't read the last-picked offline region.", error) },
            )
            mapPreferencesRepository.getStaleThresholdDays().fold(
                onSuccess = { days -> updateState { it.copy(offlineStaleThresholdDays = days) } },
                onFailure = { error -> errorLog.w(TAG, "Couldn't read the offline staleness threshold.", error) },
            )
        }
    }

    /**
     * The launch of [AvailabilityViewModel.onDownloadAgain], moved here unchanged. The ViewModel decides
     * whether to download (the row, the tile budget) and writes the opening `Downloading(0, 0)` before calling this.
     */
    fun beginDownloadAgain(row: OfflineRegionSummary) {
        scope().launch {
            offlineMapRepository.download(
                row.name,
                row.region,
                onProgress = ::showProgress,
                onRouteStep = ::showGettingTrailRoutes,
                onPauseChanged = ::showPaused,
            ).fold(
                onSuccess = { downloadedRegion ->
                    onDownloaded(downloadedRegion)
                    offlineMapRepository.replaceRegion(row.id, downloadedRegion.id).onFailure { error ->
                        errorLog.w(TAG, "Downloaded ${row.name} again, but couldn't move region ${row.id}'s references to ${downloadedRegion.id}.", error)
                    }
                    updateState { it.copy(offlineDownloadStatus = OfflineMapStatus.Succeeded) }
                    loadOfflineRegions()
                },
                onFailure = { error ->
                    errorLog.w(TAG, "Couldn't download offline maps again.", error)
                    updateState { it.copy(offlineDownloadStatus = OfflineMapStatus.Failed("Couldn't download offline maps.")) }
                },
            )
        }
    }

    /**
     * The launch of [AvailabilityViewModel.onDownloadOfflineMaps], moved here unchanged. The ViewModel decides
     * whether to download (the coordinates, the tile budget) and writes the opening `Downloading(0, 0)` before calling this.
     */
    fun beginDownload(name: String, region: Region) {
        scope().launch {
            offlineMapRepository.download(
                name,
                region,
                onProgress = ::showProgress,
                onRouteStep = ::showGettingTrailRoutes,
                onPauseChanged = ::showPaused,
            ).fold(
                onSuccess = { downloadedRegion ->
                    onDownloaded(downloadedRegion)
                    updateState {
                        it.copy(
                            offlineDownloadStatus = OfflineMapStatus.Succeeded,
                            offlineMapLatText = "",
                            offlineMapLngText = "",
                            offlineMapNameText = "",
                            // Dispatch 2026-11-05-08 (A2): a trip's area downloaded is not forgotten on leaving; this clearing stands.
                            offlineMapsTripOpening = null,
                        )
                    }
                    loadOfflineRegions()
                    scope().launch { mapPreferencesRepository.setLastPickedRegion(region) }
                },
                onFailure = { error ->
                    errorLog.w(TAG, "Couldn't download offline maps.", error)
                    updateState {
                        it.copy(offlineDownloadStatus = OfflineMapStatus.Failed("Couldn't download offline maps."))
                    }
                },
            )
        }
    }

    /**
     * The download's progress. A pause it is in stays shown through it: MapLibre reports status while paused too, with
     * the same count, and only the download says when it continues ([showPaused], dispatch 2026-10-23-06 Amendment 4).
     */
    private fun showProgress(downloaded: Int, total: Int) {
        updateState { state ->
            val paused = (state.offlineDownloadStatus as? OfflineMapStatus.Downloading)?.paused == true
            state.copy(offlineDownloadStatus = OfflineMapStatus.Downloading(downloaded, total, paused = paused))
        }
    }

    /**
     * The download paused because the signal went, or continued by itself (dispatch 2026-10-23-06 Amendment 4, RECORD
     * -1591): the progress says "Paused · no signal · continues by itself" in place of the count, which comes back on
     * continuing. The counts are kept, so the bar stays where it was.
     */
    private fun showPaused(paused: Boolean) {
        updateState { state ->
            val status = state.offlineDownloadStatus as? OfflineMapStatus.Downloading ?: return@updateState state
            state.copy(offlineDownloadStatus = status.copy(paused = paused))
        }
    }

    /** The tiles are in; the download's own route fetch has started (Amendment 1, L4). */
    private fun showGettingTrailRoutes() {
        updateState { state ->
            val status = state.offlineDownloadStatus as? OfflineMapStatus.Downloading ?: OfflineMapStatus.Downloading(0, 0)
            state.copy(offlineDownloadStatus = status.copy(gettingRoutes = true))
        }
    }

    /**
     * Per-region delete, replacing the old all-or-nothing delete. A failure here is reported
     * through the same neutral, non-belief-changing channel [loadOfflineRegions] uses
     * ([AvailabilityUiState.offlineRegionsErrorMessage]), not [AvailabilityUiState.offlineDownloadStatus]
     * — deletion isn't a download, and the region simply staying in the list on failure already
     * shows the delete didn't take effect, the same signal a stale list already carries.
     */
    fun onDeleteOfflineRegion(id: Long) {
        scope().launch {
            offlineMapRepository.deleteRegion(id).fold(
                onSuccess = { loadOfflineRegions() },
                onFailure = { error ->
                    errorLog.w(TAG, "Couldn't delete that region.", error)
                    updateState {
                        it.copy(offlineRegionsErrorMessage = "Couldn't delete that region.")
                    }
                },
            )
        }
    }
}

/** The words a failed read of the offline store shows, in the region list and, when it refuses a download, on its status. */
internal const val OFFLINE_REGIONS_UNREADABLE_MESSAGE = "Couldn't read offline regions."
