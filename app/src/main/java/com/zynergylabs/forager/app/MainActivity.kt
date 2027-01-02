package com.zynergylabs.forager.app

import com.zynergylabs.forager.app.ui.route.RoutePlottingViewModel
import com.zynergylabs.forager.app.ui.route.RoutePlottingControls
import com.zynergylabs.forager.app.ui.availability.commitDeleteOfflineRegion
import com.zynergylabs.forager.app.ui.availability.onAutoSaveLocationToPhotosChanged
import com.zynergylabs.forager.app.ui.availability.onBatterySaverChanged
import com.zynergylabs.forager.app.ui.availability.onCrowdedIconsModeChanged
import com.zynergylabs.forager.app.ui.availability.onWaypointNamesChanged
import com.zynergylabs.forager.app.ui.availability.onDarknessMarginChanged
import com.zynergylabs.forager.app.ui.availability.onDistanceUnitSelected
import com.zynergylabs.forager.app.ui.availability.onDownloadAgain
import com.zynergylabs.forager.app.ui.availability.onDownloadOfflineMaps
import com.zynergylabs.forager.app.ui.availability.onMapFullscreenChanged
import com.zynergylabs.forager.app.ui.availability.onNavigateToTrip
import com.zynergylabs.forager.app.ui.availability.onNavigateToWaypoint
import com.zynergylabs.forager.app.ui.availability.onNightModeMapsChanged
import com.zynergylabs.forager.app.ui.availability.onOffTrackReminderChanged
import com.zynergylabs.forager.app.ui.availability.onOfflineMapLatChanged
import com.zynergylabs.forager.app.ui.availability.onOfflineMapLngChanged
import com.zynergylabs.forager.app.ui.availability.onOfflineMapNameChanged
import com.zynergylabs.forager.app.ui.availability.onOfflineMapRadiusChanged
import com.zynergylabs.forager.app.ui.availability.onOfflineMapsOpened
import com.zynergylabs.forager.app.ui.availability.onStopWaypointNavigation
import com.zynergylabs.forager.app.ui.availability.onSundownAlertsEnabledChanged
import com.zynergylabs.forager.app.ui.availability.onOfflineAreaSettled
import com.zynergylabs.forager.app.ui.availability.onOfflineMapsSignalReturned
import com.zynergylabs.forager.app.ui.availability.retryFailedSearch
import com.zynergylabs.forager.app.ui.availability.onThemeModeChanged
import com.zynergylabs.forager.app.ui.availability.onTryAgainRoutes
import com.zynergylabs.forager.app.ui.availability.onDownloadMapsForTrip
import com.zynergylabs.forager.app.ui.availability.onLeftTripOfflineMaps
import com.zynergylabs.forager.app.ui.availability.TripDownloadMapsActions
import com.zynergylabs.forager.app.ui.availability.requestDeleteOfflineRegion
import com.zynergylabs.forager.app.ui.availability.undoDeleteOfflineRegion
import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zynergylabs.forager.app.domain.model.withLiveHeight
import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.model.AppThemeMode
import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.TrackRecordingMode
import com.zynergylabs.forager.app.service.TrackRecordingService
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreen
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenBackupAndImport
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenCamera
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenEntryReportData
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenFindsLog
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenJournalEntries
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenMapControls
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenNavigation
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenOfflineMaps
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenRecording
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenRecords
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenSearchInputs
import com.zynergylabs.forager.app.ui.availability.AvailabilityScreenSettings
import com.zynergylabs.forager.app.ui.availability.AvailabilityViewModel
import com.zynergylabs.forager.app.ui.availability.returnRouteOf
import com.zynergylabs.forager.app.data.backup.EXTRA_OPEN_BACKUP_SECTION
import com.zynergylabs.forager.app.domain.GpxImportOutcome
import com.zynergylabs.forager.app.importgpx.ContentUriGpxFileSource
import com.zynergylabs.forager.app.importgpx.GpxImportViewModel
import com.zynergylabs.forager.app.importgpx.clearGpxImportOutcome
import com.zynergylabs.forager.app.importgpx.gpxImportOutcomeFrom
import com.zynergylabs.forager.app.data.backup.opensBackupSection
import com.zynergylabs.forager.app.location.hasLocationPermission
import com.zynergylabs.forager.app.location.launchLocationSettings
import com.zynergylabs.forager.app.location.platformLocationSwitchOn
import com.zynergylabs.forager.app.ui.track.RecordingStartDecision
import com.zynergylabs.forager.app.ui.track.recordStartDecisionFor
import com.zynergylabs.forager.app.ui.availability.LocationOffDialog
import com.zynergylabs.forager.app.ui.backup.BackupRestoreOverlay
import com.zynergylabs.forager.app.ui.backup.BackupViewModel
import com.zynergylabs.forager.app.ui.log.CartographyViewModel
import com.zynergylabs.forager.app.ui.log.CameraAbsenceWatcher
import com.zynergylabs.forager.app.ui.log.CameraFormatViewModel
import com.zynergylabs.forager.app.ui.log.CameraGridModeViewModel
import com.zynergylabs.forager.app.ui.log.InAppCameraViewModel
import com.zynergylabs.forager.app.ui.log.MushroomLogViewModel
import com.zynergylabs.forager.app.ui.log.cartographyEntryDeleteNotice
import com.zynergylabs.forager.app.ui.log.findDeleteNotice
import com.zynergylabs.forager.app.ui.log.galleryPhotoDeleteNotice
import com.zynergylabs.forager.app.ui.log.offlineRegionDeleteNotice
import com.zynergylabs.forager.app.ui.log.trackDeleteNotice
import com.zynergylabs.forager.app.ui.log.waypointDeleteNotice
import com.zynergylabs.forager.app.ui.availability.OfflineRouteActions
import com.zynergylabs.forager.app.ui.map.ForagerThemeWithNoSignal
import com.zynergylabs.forager.app.net.AndroidNetworkSignal
import com.zynergylabs.forager.app.ui.map.noSignalState
import com.zynergylabs.forager.app.ui.track.TrackRecordingViewModel

class MainActivity : ComponentActivity() {

    private val container: AppContainer get() = (application as ForagerApplication).container

    /** No signal for the maps (dispatch 2026-10-22-01, NoSignalTrailMap.kt), for this Activity's life. */
    private val noSignal by lazy { noSignalState(applicationContext, lifecycleScope) }

    /**
     * The raw signal for the search screen (dispatch 2026-11-11-01, C4 and D1): a failed search runs again the moment the phone
     * has a working connection back, so this is [AndroidNetworkSignal] itself, not [noSignal] with the map's delays.
     */
    private val networkSignal by lazy { AndroidNetworkSignal(applicationContext) }

    /**
     * The real [ErrorLog] production wires in — see that interface's own doc comment for why
     * [AvailabilityViewModel]/[TrackRecordingViewModel] don't call [Log] directly.
     */
    private val androidErrorLog = ErrorLog { tag, message, error -> Log.w(tag, message, error) }

    private val viewModel: AvailabilityViewModel by viewModels {
        viewModelFactory {
            initializer {
                createAvailabilityViewModel(container, androidErrorLog, trackRecording = { trackRecordingViewModel }, noSignal = { noSignal.value })
            }
        }
    }

    private val mushroomLogViewModel: MushroomLogViewModel by viewModels {
        viewModelFactory {
            initializer {
                createMushroomLogViewModel(
                    container,
                    viewModel,
                    androidErrorLog,
                )
            }
        }
    }

    private val cartographyViewModel: CartographyViewModel by viewModels {
        viewModelFactory {
            initializer {
                createCartographyViewModel(container)
            }
        }
    }

    /** Settings' Backup section: built by [createBackupViewModel], whose doc comment lists what a restore reloads. */
    private val backupViewModel: BackupViewModel by viewModels {
        viewModelFactory {
            initializer {
                createBackupViewModel(
                    container,
                    androidErrorLog,
                    trackRecording = { trackRecordingViewModel },
                    cartography = { cartographyViewModel },
                    mushroomLog = { mushroomLogViewModel },
                    availability = { viewModel },
                )
            }
        }
    }

    /** The in-app camera's open flag, retained across rotation, cleared with the Activity — see its own doc comment. No factory: it has no dependencies. */
    private val inAppCameraViewModel: InAppCameraViewModel by viewModels()

    /** The camera's grid mode, persisted in DataStore (decision record B7a); read once, written by the grid chip. */
    private val cameraGridModeViewModel: CameraGridModeViewModel by viewModels {
        viewModelFactory {
            initializer {
                CameraGridModeViewModel(
                    getGridMode = container.cameraGridModeRepository::getGridMode,
                    setGridMode = container.cameraGridModeRepository::setGridMode,
                    errorLog = androidErrorLog,
                )
            }
        }
    }

    /** The camera's format chip, persisted in DataStore (dispatch 2026-10-15-01, RECORD -1005); read once, written by the format menu. */
    private val cameraFormatViewModel: CameraFormatViewModel by viewModels {
        viewModelFactory {
            initializer {
                CameraFormatViewModel(
                    getCameraFormat = container.cameraFormatRepository::getCameraFormat,
                    setCameraFormat = container.cameraFormatRepository::setCameraFormat,
                    errorLog = androidErrorLog,
                )
            }
        }
    }

    /**
     * Route plotting on the Maps tab (dispatch 2026-10-30-08, step 3): Activity-scoped, so a route being plotted survives a tab
     * change (CLAUDE.md, UX defaults). A save reloads the Trip Planner's list through the screen's own loader.
     */
    private val routePlottingViewModel: RoutePlottingViewModel by viewModels {
        viewModelFactory {
            initializer {
                RoutePlottingViewModel(
                    routeLeg = container.plotRoute::leg,
                    saveRoute = { route, name, date -> container.savePlottedRoute(route, name, date) },
                    onSaved = { viewModel.plannedTrips.loadPlannedTrips() },
                    errorLog = androidErrorLog,
                )
            }
        }
    }

    private val trackRecordingViewModel: TrackRecordingViewModel by viewModels {
        viewModelFactory {
            initializer {
                createTrackRecordingViewModel(container, androidErrorLog, context = this@MainActivity)
            }
        }
    }

    /**
     * Plan T16, GPX import: the in-app "Import GPX" saves through this, and an Open with or Share import
     * that GpxImportActivity already saved is shown through it. Apart from [trackRecordingViewModel] on
     * purpose: an import touches no recording state.
     */
    private val gpxImportViewModel: GpxImportViewModel by viewModels {
        viewModelFactory {
            initializer { GpxImportViewModel(importGpx = { source -> container.importGpxUseCase(source) }) }
        }
    }

    /**
     * Android 13+ only shows a foreground service's notification with this permission granted;
     * without it the service still runs (recording isn't blocked), it just runs silently. Requested
     * once, right when a recording actually starts, rather than at app launch — there's nothing to
     * show a notification for until then. A denial doesn't stop the recording: see
     * [TrackRecordingService]'s own notification, which the OS simply won't display if this was
     * never granted.
     */
    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* No follow-up either way — see this property's own doc comment. */ }

    /**
     * Which action the OS permission dialog is standing in front of — [requestLocationPermission]
     * is one shared launcher (Android only allows one in-flight request per contract per Activity),
     * so this is how its grant/deny callback below routes to the right [viewModel] method. Set
     * immediately before every `launch` call site.
     */
    private var pendingLocationAction = PendingLocationAction.USE_CURRENT_LOCATION

    private enum class PendingLocationAction { USE_CURRENT_LOCATION, LOCATE_ME }

    /**
     * Bug 31, job 1: the Location-off dialog's open flag. Remembers nothing across a process death, and
     * needs none: it is raised by the record tap's Location-off answer, and closed by the dialog's own
     * "Turn it on", its "Not now", a tap outside, or Back.
     */
    private var locationOffDialogOpen by mutableStateOf(false)

    /**
     * The phone's Location switch, as [recordStartDecisionFor] asks it. A field so the one call site
     * names it. The platform's real answer: **this Activity is not a test harness**, so nothing here
     * replaces it — the seam is [recordStartDecisionFor]'s own parameter, which its tests replace. The
     * permission is not passed at all: the function's default asks the app's own permission check, as
     * it does in production.
     */
    private val locationSwitchProbe = platformLocationSwitchOn

    private val requestLocationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        // First-launch dispatch: the grant is the event the compass strip's live-fix collection
        // has to restart on — see AvailabilityViewModel.onLocationPermissionGranted's own doc
        // comment. Reported before the per-action call so the stream is live by the time the
        // one-shot below resolves; a no-op when the collection is already running. The denied
        // branches are exactly what they were.
        if (granted) viewModel.onLocationPermissionGranted()
        when (pendingLocationAction) {
            PendingLocationAction.USE_CURRENT_LOCATION ->
                if (granted) viewModel.useCurrentLocation() else viewModel.onPermissionDenied()
            PendingLocationAction.LOCATE_ME ->
                if (granted) viewModel.locateMe() else viewModel.onLocateMePermissionDenied()
        }
    }

    // Location permission is checked through the shared [hasLocationPermission] (dispatch
    // 2026-09-28-658, R5: this file had its own copy). Two call sites below both gate on it rather
    // than trusting a single check: `onToggleRecording`, right before
    // [TrackRecordingViewModel.startRecording] is called at all (the confirmed crash's fix:
    // recording never begins without permission, so [TrackRecordingUiState.activeTrack] never gets
    // set), and a second inside the `LaunchedEffect` that actually issues
    // `startForegroundService` (defence against permission being revoked in the narrow window
    // between the two; that path also rolls the ViewModel's state back if it fires, so
    // `isRecording` can never report true for a service that didn't actually start). The helper's
    // own doc comment gives the crash.

    /**
     * Counts up each time a backup notification's tap reaches the app (dispatch 2026-09-28-153): the screen opens Tools, then
     * Settings, at the Backup section. Read from the launching intent and from every later one ([onNewIntent]); the extra is
     * removed once read, so a rotation does not open it again.
     */
    private var openBackupRequest by androidx.compose.runtime.mutableIntStateOf(0)

    private fun noteBackupIntent(intent: Intent?) {
        if (opensBackupSection(intent)) {
            openBackupRequest++
            intent?.removeExtra(EXTRA_OPEN_BACKUP_SECTION)
        }
    }

    /**
     * Plan T16: GpxImportActivity opens this Activity with the outcome of an Open with or Share import on
     * the Intent (`mainActivityIntentAfterImport`). Read from the launching intent and every later one, as
     * [noteBackupIntent] is, and removed once read so a recreation does not show it again.
     */
    private fun noteGpxImportIntent(intent: Intent?) {
        gpxImportOutcomeFrom(intent)?.let { outcome ->
            gpxImportViewModel.onImportedElsewhere(outcome)
            clearGpxImportOutcome(intent)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        noteBackupIntent(intent)
        noteGpxImportIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) noteBackupIntent(intent)
        if (savedInstanceState == null) noteGpxImportIntent(intent)
        // The off-track alert's channel is created by AndroidAlertDelivery when AppContainer
        // builds it (alert-delivery dispatch) — nothing alert-related lives in this Activity now.
        // Release the live-fix OS subscription whenever this Activity is not started, and
        // re-acquire when it is. Before this, AvailabilityViewModel collected fixes on
        // viewModelScope from its own init, which cancels at onCleared() -- Activity destruction,
        // not stop -- so a backgrounded app kept GPS and network listeners registered and
        // AndroidLocationTracker's `awaitClose { removeUpdates(listener) }` never ran.
        //
        // ON_START/ON_STOP rather than ON_RESUME/ON_PAUSE: STARTED is "visible", which is the state
        // the compass strip's fix is actually for, and it avoids churning the subscription on every
        // transient pause (a dialog, the app's own camera launch -- the same confusion
        // PhotoAcquisitionLaunchers.kt documents for its own ON_STOP heuristic).
        //
        // TrackRecordingService still collects its own fixes as a foreground service and is
        // untouched here. A recording continues with the screen off exactly as before.
        //
        // CORRECTED (resync dispatch). This comment used to say the recording path was deliberately
        // excluded because "TrackRecordingViewModel's collector is bounded by the recording itself".
        // That was right about the design and wrong about the state: the bound is `locationJob`,
        // cancelled only by TrackRecordingViewModel.stopRecording(), which the notification shade's
        // Stop action never calls -- it calls TrackRecordingService.stopRecording(), a different
        // method of the same name on a different class. So after a stop from the shade the
        // ViewModel's collector outlived the recording it was supposedly bounded by, holding a
        // platform location registration with no foreground service and no notification behind it.
        //
        // TrackRecordingViewModel is therefore driven from the same two callbacks now -- but it does
        // NOT release its subscription on ON_STOP the way AvailabilityViewModel does. It
        // resynchronizes against the track's own row and releases only if that row says the
        // recording is over. One thing in its collector must keep running with the screen off
        // during a legitimate recording: the origin waypoint, seeded from the first fix to clear the
        // accuracy gate and which pathHome's own doc records may arrive very late under canopy. See
        // TrackRecordingViewModel.onLeftForeground for the full reasoning.
        //
        // CORRECTED (dispatch 2026-09-28-400, Amendment 3). This comment used to name a second
        // thing, "the off-track alert, which is fed from that same collector". That stopped being
        // true with Amendment 2: the off-track decision is ReturnWatch's and is fed by
        // TrackRecordingService, so it does not depend on the ViewModel's collector at all.
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                viewModel.onEnteredForeground()
                trackRecordingViewModel.onEnteredForeground()
            }

            override fun onStop(owner: LifecycleOwner) {
                viewModel.onLeftForeground()
                trackRecordingViewModel.onLeftForeground()
            }
        })

        setContent {
            // Read before ForagerTheme wraps content, not inside it: themeMode is this state's own
            // AvailabilityUiState.themeMode (Settings' Light/Dark/System Default choice), so
            // ForagerTheme needs the resolved boolean below rather than the other way around.
            val uiState by viewModel.uiState.collectAsState()
            val routePlottingState by routePlottingViewModel.uiState.collectAsState()
            val backupUiState by backupViewModel.uiState.collectAsState()
            // RECORD -660/-661: a corrupt settings file was reset; the screen shows the one-time snackbar.
            val settingsResetPending by container.settingsResetNotice.pending.collectAsState()
            // AppThemeMode.SYSTEM_DEFAULT is the one choice this app doesn't store as an explicit
            // light/dark value — it means "follow the device" — and isSystemInDarkTheme() is a
            // @Composable-only signal (backed by LocalConfiguration), so this resolution has to
            // happen here, not in the ViewModel or domain/. AppThemeMode.LIGHT/DARK stay direct,
            // device-independent choices either way.
            val systemInDarkTheme = isSystemInDarkTheme()
            val effectiveDarkTheme = when (uiState.themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM_DEFAULT -> systemInDarkTheme
            }
            // enableEdgeToEdge() makes the system bars transparent and lets this app's own
            // background show through underneath them instead of a separately-colored system bar —
            // called here, keyed on effectiveDarkTheme via SideEffect (a synchronous per-recomposition
            // effect, not LaunchedEffect: this call isn't suspending), rather than once with no
            // arguments in onCreate() as before.
            //
            // The no-arg call this replaces picks each bar's icon appearance from the *device's*
            // system dark-mode resource qualifier at the single moment it runs (SystemBarStyle.auto's
            // own default detectDarkMode) — not from this app's own resolved theme, which can also
            // change at runtime (a Light/Dark/System Default switch, or the device's own theme
            // changing while System Default is selected) without recreating this Activity.
            // LocalForagerDarkTheme's own doc comment already names this exact mistake for a
            // different set of call sites (map screen colors reading the device theme instead of
            // this state) as a real, previously-hit bug; this is the same mistake in the system bar
            // icon appearance. A device in system dark mode with this app's own theme set to Light
            // produces exactly the "status bar is white and washes out the notifications" hardware
            // report this fixes: a light (effectiveDarkTheme == false) app background under status
            // bar icons chosen for a dark background (light/white icons, from the device's dark
            // system setting) — invisible against white.
            SideEffect {
                val statusBarStyle = if (effectiveDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = statusBarStyle, navigationBarStyle = statusBarStyle)
            }
            ForagerThemeWithNoSignal(darkTheme = effectiveDarkTheme, noSignal = noSignal, offlineRegions = uiState.offlineRegions, seaLevelConverter = container.seaLevelConverter, groundHeightSource = container.groundHeightSource) {
                val logUiState by mushroomLogViewModel.uiState.collectAsState()
                val inAppCameraTarget by inAppCameraViewModel.target.collectAsState()
                val cameraGridMode by cameraGridModeViewModel.mode.collectAsState()
                val cameraFormat by cameraFormatViewModel.format.collectAsState()

                // Four minutes away with the camera open closes it — see CameraAbsence.kt for the
                // number, the clock and why this is a threshold rather than close-on-background.
                // Composed only while the camera is open, so an absence is measured for a session
                // that exists; nothing runs while the app is away, the decision is made on return.
                if (inAppCameraTarget != null) {
                    CameraAbsenceWatcher(
                        onLeftApp = inAppCameraViewModel::onLeftApp,
                        onReturnedToApp = inAppCameraViewModel::onReturnedToApp,
                    )
                }
                val trackUiState by trackRecordingViewModel.uiState.collectAsState()
                val cartographyUiState by cartographyViewModel.uiState.collectAsState()
                val gpxImportNotice by gpxImportViewModel.notice.collectAsState()
                // Plan T16: Records reads its tracks and waypoints from TrackRecordingViewModel's lists, which
                // load on open; an import refreshes both so the new track is there to open. Reads only.
                LaunchedEffect(gpxImportNotice?.seq) {
                    if (gpxImportNotice?.outcome is GpxImportOutcome.Imported) {
                        trackRecordingViewModel.loadTracks()
                        trackRecordingViewModel.loadWaypoints()
                    }
                }

                // Starts/stops the actual foreground service as a side effect of
                // TrackRecordingViewModel's own state, mirroring the locateMeStatus LaunchedEffect
                // below — the ViewModel owns the Track row (via StartTrackUseCase), this Activity
                // owns the Context-level action of running the service. hasStartedRecordingOnce
                // guards against firing a spurious ACTION_STOP on first composition, when
                // activeTrack is null simply because nothing has ever started yet.
                var hasStartedRecordingOnce by remember { mutableStateOf(false) }
                LaunchedEffect(trackUiState.activeTrack) {
                    val active = trackUiState.activeTrack
                    val intent = Intent(this@MainActivity, TrackRecordingService::class.java)
                    if (active != null) {
                        // Re-checked here, not just in onToggleRecording below: this is the exact
                        // call that would otherwise reproduce the confirmed FGS-location-type
                        // crash, and it runs asynchronously after that first check — see
                        // the location-permission comment in this class on why both exist. Rolling
                        // back through the ViewModel (rather than only skipping the service start)
                        // is what keeps isRecording from reporting true for a service that never
                        // actually started.
                        if (hasLocationPermission(this@MainActivity)) {
                            hasStartedRecordingOnce = true
                            intent.action = TrackRecordingService.ACTION_START
                            intent.putExtra(TrackRecordingService.EXTRA_TRACK_ID, active.trackId)
                            intent.putExtra(TrackRecordingService.EXTRA_MODE, active.mode.name)
                            ContextCompat.startForegroundService(this@MainActivity, intent)
                        } else {
                            trackRecordingViewModel.onStartRecordingPermissionDenied(
                                getString(R.string.track_recording_needs_location),
                            )
                            trackRecordingViewModel.stopRecording()
                        }
                    } else if (hasStartedRecordingOnce) {
                        intent.action = TrackRecordingService.ACTION_STOP
                        startService(intent)
                    }
                }

                // The off-track alert is no longer delivered from here (alert-delivery dispatch):
                // a LaunchedEffect keyed on a ViewModel counter only ran while this Activity was
                // STARTED, so a pocketed phone got the alert when its screen came on, not when it
                // strayed. TrackRecordingViewModel.returnToStart now calls AlertDelivery directly.

                AvailabilityScreen(
                    uiState = uiState,
                    searchInputs = AvailabilityScreenSearchInputs(
                        onUseCurrentLocation = {
                            pendingLocationAction = PendingLocationAction.USE_CURRENT_LOCATION
                            requestLocationPermission.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                ),
                            )
                        },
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
                        onClearSearch = viewModel::clearSearch,
                        // Dispatch 2026-11-11-01 (D1): the Maps tab's "Try again", and the retry when the raw signal returns.
                        onRetryFailedSearch = viewModel::retryFailedSearch,
                        networkValidated = networkSignal.validated,
                    ),
                    currentTime = container.currentTimeProvider,
                    backupAndImport = AvailabilityScreenBackupAndImport(
                        backup = backupViewModel.controls(backupUiState),
                        returnToMapRequest = backupUiState.returnToMapRequest,
                        openBackupRequest = openBackupRequest,
                        gpxImportNotice = gpxImportNotice,
                        onGpxImportNoticeShown = gpxImportViewModel::onNoticeShown,
                        onGpxFilePicked = { uri -> gpxImportViewModel.importFile(ContentUriGpxFileSource(contentResolver, uri, androidErrorLog)) },
                    ),
                    offlineMaps = AvailabilityScreenOfflineMaps(
                        onOfflineMapLatChanged = viewModel::onOfflineMapLatChanged,
                        onOfflineMapLngChanged = viewModel::onOfflineMapLngChanged,
                        onOfflineMapRadiusChanged = viewModel::onOfflineMapRadiusChanged,
                        onOfflineMapNameChanged = viewModel::onOfflineMapNameChanged,
                        onOfflineMapsOpened = viewModel::onOfflineMapsOpened,
                        onDownloadOfflineMaps = viewModel::onDownloadOfflineMaps,
                        // Journal redesign J4: a region row's swipe asks for a pending delete; the
                        // tile delete runs when its Undo snackbar ends (pendingDeleteNotices below).
                        onDeleteOfflineRegion = viewModel::requestDeleteOfflineRegion,
                        onDownloadAgain = viewModel::onDownloadAgain,
                        routeActions = OfflineRouteActions(onTryAgain = viewModel::onTryAgainRoutes, onSignalReturned = viewModel::onOfflineMapsSignalReturned, onAreaSettled = viewModel::onOfflineAreaSettled),
                        // Dispatch 2026-11-05-08: a Trip Planner trip's Download Maps.
                        tripDownloadMaps = TripDownloadMapsActions(onOpen = viewModel::onDownloadMapsForTrip, onLeft = viewModel::onLeftTripOfflineMaps),
                    ),
                    settings = AvailabilityScreenSettings(
                        onDistanceUnitSelected = viewModel::onDistanceUnitSelected,
                        onNightModeMapsChanged = viewModel::onNightModeMapsChanged,
                        onCrowdedIconsModeChanged = viewModel::onCrowdedIconsModeChanged,
                        onWaypointNamesChanged = viewModel::onWaypointNamesChanged,
                        onAutoSaveLocationToPhotosChanged = viewModel::onAutoSaveLocationToPhotosChanged,
                        onSundownAlertsEnabledChanged = viewModel::onSundownAlertsEnabledChanged,
                        onDarknessMarginChanged = viewModel::onDarknessMarginChanged,
                        onOffTrackReminderChanged = viewModel::onOffTrackReminderChanged,
                        onBatterySaverChanged = viewModel::onBatterySaverChanged,
                        settingsResetNoticePending = settingsResetPending,
                        onSettingsResetNoticeShown = container.settingsResetNotice::shown,
                        onThemeModeChanged = viewModel::onThemeModeChanged,
                    ),
                    mapControls = AvailabilityScreenMapControls(
                        onLocateMe = {
                            pendingLocationAction = PendingLocationAction.LOCATE_ME
                            requestLocationPermission.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                ),
                            )
                        },
                        onMapFullscreenChanged = viewModel::onMapFullscreenChanged,
                        onMapShown = viewModel::onMapShown,
                        onMapsTabShownChanged = viewModel::onMapsTabShownChanged,
                        onMapLayerVisibilityChanged = viewModel::onMapLayerVisibilityChanged,
                        onMapModeSelected = viewModel::onMapModeSelected,
                        onMapIconClusterPlacementChanged = viewModel::onMapIconClusterPlacementChanged,
                        onMapLayerOpacityChanged = viewModel::onMapLayerOpacityChanged,
                        onColourFieldMoved = viewModel::onColourFieldMoved,
                        forecastCellStore = container.forecastCellStore,
                        routePlotting = RoutePlottingControls(routePlottingState, routePlottingViewModel),
                    ),
                    cameraCaptureFiles = container.cameraCaptureFiles,
                    cameraInputs = AvailabilityScreenCamera(
                        inAppCameraTarget = inAppCameraTarget,
                        onOpenCamera = inAppCameraViewModel::open,
                        onCloseCamera = inAppCameraViewModel::close,
                        cameraGridMode = cameraGridMode,
                        onCameraGridModeChanged = cameraGridModeViewModel::onGridModeChanged,
                        cameraFormat = cameraFormat,
                        onCameraFormatChanged = cameraFormatViewModel::onCameraFormatChanged,
                    ),
                    journalEntries = AvailabilityScreenJournalEntries(
                        // J4b L2: a pending entry delete is left out of the lists, as J4 does for finds.
                        cartographyUiState = cartographyUiState.hidingPendingDelete(),
                        onOpenCartographyEntry = cartographyViewModel::onOpenEntry,
                        onStartCartographyEntry = cartographyViewModel::onStartEntry,
                        onCloseCartographyEntry = cartographyViewModel::onCloseEntry,
                        onCartographyTextChanged = cartographyViewModel::onTextChanged,
                        onCartographyTagsChanged = cartographyViewModel::onTagsChanged,
                        onSetFindDecision = cartographyViewModel::onSetFindDecision,
                        onSetTrackDecision = cartographyViewModel::onSetTrackDecision,
                        onSetWaypointDecision = cartographyViewModel::onSetWaypointDecision,
                        onSetOfflineRegionDecision = cartographyViewModel::onSetOfflineRegionDecision,
                        onSetEntryGroupIncluded = cartographyViewModel::onSetEntryGroupIncluded,
                        onToggleKeptPhoto = cartographyViewModel::onToggleKeptPhoto,
                        // Entry-photo-acquisition dispatch, Item 2: composed here, the one place both
                        // ViewModels are already visible, rather than giving CartographyViewModel its
                        // own copy of AddPhotoToGalleryUseCase — see MushroomLogViewModel.onAddGalleryPhoto's
                        // own doc comment on `onPersisted` for why that would leave
                        // MushroomLogUiState.galleryPhotos stale. Persist (and, for a camera capture,
                        // the GPS patch) is entirely MushroomLogViewModel's own existing, unmodified
                        // pipeline; only the id comes back here, to attach it to whichever entry
                        // CartographyViewModel currently has open.
                        onAcquirePhotoForCartographyEntry = { source ->
                            mushroomLogViewModel.onAddGalleryPhoto(source) { id -> cartographyViewModel.onToggleKeptPhoto(id) }
                        },
                        onFinishCartographyEntry = cartographyViewModel::onFinishEntry,
                        onSaveCartographyEntry = cartographyViewModel::onSaveEntry,
                        onDiscardCartographyEntryChanges = cartographyViewModel::onDiscardEntryChanges,
                        onSaveCartographyEntryAsDraft = cartographyViewModel::onSaveEntryAsDraft,
                        // Intent 2026-09-28-68: a failed entry save's Toast, hosted by the Journal, clears
                        // the message once shown (continuation 2026-09-28-76).
                        onCartographySaveErrorDismissed = cartographyViewModel::onSaveErrorDismissed,
                        onDeleteCartographyEntry = cartographyViewModel::onDeleteEntry,
                        onRequestDeleteCartographyEntry = cartographyViewModel::requestDeleteEntry,
                        // J8-3: the entry report's Show or Hide on map and the Maps-tab chip's Hide and Hide
                        // all, and the Toast of a failed one (continuation 2026-09-28-65).
                        onSetCartographyEntryShownOnMap = cartographyViewModel::onSetShownOnMap,
                        onCartographyShownOnMapErrorDismissed = cartographyViewModel::onShownOnMapErrorDismissed,
                    ),
                    findsLog = AvailabilityScreenFindsLog(
                        // Journal redesign J4: a find whose delete is pending (Undo snackbar up) is left
                        // out of the lists the screen gets.
                        logUiState = logUiState.hidingPendingDelete(),
                        onStartLogEntry = mushroomLogViewModel::onStartNewEntry,
                        onOpenLogEntry = mushroomLogViewModel::onOpenEntry,
                        onCloseLogEntry = mushroomLogViewModel::onCloseEntry,
                        onLogEntryChanged = mushroomLogViewModel::onEntryEdited,
                        onStartEditingLogEntry = mushroomLogViewModel::onStartEditingEntry,
                        onOpenLogEntryForEditing = mushroomLogViewModel::onOpenEntryForEditing,
                        onSaveLogEntry = mushroomLogViewModel::onSaveEntry,
                        onCancelLogEntryEditing = mushroomLogViewModel::onCancelEditing,
                        onLeaveLogEntryEditingIncidentally = mushroomLogViewModel::onLeaveEditingIncidentally,
                        onDiscardLogDraft = mushroomLogViewModel::onDeleteEntry,
                        onAddLogPhoto = mushroomLogViewModel::onAddPhoto,
                        onRemoveLogPhoto = mushroomLogViewModel::onRemovePhoto,
                        onPullLogPhoto = mushroomLogViewModel::onPullPhoto,
                        // J4: the find report's (and edit form's) Delete asks for a pending delete; the
                        // "Saved to Drafts" snackbar's Discard (onDiscardLogDraft above) stays immediate.
                        onDeleteLogEntry = mushroomLogViewModel::requestDeleteEntry,
                        onDeleteGalleryPhoto = mushroomLogViewModel::onDeleteGalleryPhoto,
                        onAddGalleryPhoto = mushroomLogViewModel::onAddGalleryPhoto,
                        onSaveLogErrorDismissed = mushroomLogViewModel::onSaveErrorDismissed,
                        onRequestDeleteGalleryPhoto = mushroomLogViewModel::requestDeleteGalleryPhoto,
                    ),
                    entryReportData = AvailabilityScreenEntryReportData(
                        getCartographyEntryMapData = { entry, photos -> container.getCartographyEntryMapDataUseCase(entry, photos) },
                        // F3: the Journal cards' saved track paths. A failed read is logged, and that entry's card draws no thumbnail for its deleted track.
                        getSavedTrackPaths = { entryId ->
                            container.keptTrackPathRepository.getForEntry(entryId).getOrElse { error ->
                                androidErrorLog.w("KeptTrackPath", "Couldn't read entry $entryId's saved track paths; its card draws no thumbnail for a deleted track.", error)
                                emptyMap()
                            }
                        },
                        getCartographyEntryOfflineRegion = { entry, points -> container.getCartographyEntryOfflineRegionUseCase(entry, points) },
                        getCartographyEntryCurrentLocation = { container.locationProvider.getCurrentLocation() },
                    ),
                    recording = AvailabilityScreenRecording(
                        isRecording = trackUiState.isRecording,
                        onToggleRecording = {
                            // Bug 31, job 1: what the tap may do is [recordStartDecisionFor]'s answer and
                            // nowhere else — the order (stop, then permission, then Location off, then
                            // start) lives in that one function, not in this lambda. Each branch here is
                            // only the thing the Activity does about an answer it has been given.
                            when (
                                recordStartDecisionFor(
                                    this@MainActivity,
                                    isRecording = trackUiState.isRecording,
                                    probe = locationSwitchProbe,
                                )
                            ) {
                                RecordingStartDecision.Stop -> trackRecordingViewModel.stopRecording()
                                RecordingStartDecision.PermissionMissing ->
                                    // Confirmed crash's primary fix: never even ask the ViewModel to start
                                    // (never creates the Track row, never sets activeTrack) when the
                                    // foreground service could not possibly start without crashing — see
                                    // the location-permission comment in this class.
                                    trackRecordingViewModel.onStartRecordingPermissionDenied(
                                        getString(R.string.track_recording_needs_location),
                                    )
                                RecordingStartDecision.LocationOff ->
                                    // The phone's Location switch is off, so a recording could not get a
                                    // fix at all. Nothing starts — no Track row, no service, no
                                    // notification — and the dialog says why. Its "Turn it on" opens the
                                    // phone's own Location settings page; an app cannot switch Location on
                                    // itself, so nothing starts after that either: the walker taps record
                                    // again.
                                    locationOffDialogOpen = true
                                RecordingStartDecision.Start -> {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    // Field-test dispatch item 3: BALANCED's 15s/15m gate produced tracks
                                    // too sparse to evaluate against a reference map app's own recording. Testers already
                                    // run that app concurrently, so the extra GPS draw is a cost already
                                    // committed either way — see startRecording()'s own default-parameter
                                    // doc comment for why this is an explicit override here rather than a
                                    // changed default: a future non-tester-build caller should still get
                                    // BALANCED unless it deliberately asks otherwise.
                                    trackRecordingViewModel.startRecording(TrackRecordingMode.HIGH_ACCURACY)
                                }
                            }
                        },
                        startRecordingErrorMessage = trackUiState.startRecordingErrorMessage,
                        tripStartWarning = trackUiState.tripStartWarning,
                        backgroundRunPrompt = trackUiState.backgroundRunPrompt,
                        networkFixesNotice = trackUiState.networkFixesNotice,
                        trackEndFailedNotice = trackUiState.trackEndFailedNotice,
                        onTrackEndFailedNoticeShown = trackRecordingViewModel::onTrackEndFailedNoticeShown,
                        trackEndFailedNoticeWithdrawn = trackUiState.trackEndFailedNoticeWithdrawn,
                        // Dispatch 2026-10-26-05 (RECORD -1651): the stored track and the kept points not yet written, so the
                        // line reaches the walker's dot.
                        breadcrumbPoints = trackUiState.recordingLine.map { LatLng(it.lat, it.lng) },
                        recordingSundownLine = trackUiState.sundownLine,
                        recordingBackBy = trackUiState.backBy,
                        onBackByChoice = trackRecordingViewModel::setBackBy,
                        onClearBackBy = trackRecordingViewModel::clearBackBy,
                    ),
                    compassProvider = container.compassProvider,
                    computeTrueHeading = container.computeTrueHeadingUseCase,
                    navigation = AvailabilityScreenNavigation(
                        // Dispatch 2026-10-28-13: the height difference from the strip's live height, not the raw fixes'.
                        returnToStart = trackUiState.returnToStart?.withLiveHeight(uiState.shownHeight),
                        wayBackUnavailable = trackUiState.wayBackTrackNotRead,
                        isReturning = trackUiState.isReturning,
                        isArrivalHeld = trackUiState.isArrivalHeld,
                        isOffTrack = trackUiState.isOffTrack,
                        onToggleReturning = {
                            // RECORD -845: while "Arrived" is held the control is the display's exit, and closes it.
                            if (trackUiState.isReturning || trackUiState.isArrivalHeld) trackRecordingViewModel.stopReturn() else trackRecordingViewModel.startReturn()
                        },
                        navigationTarget = trackUiState.originWaypoint,
                        returnRoute = returnRouteOf(trackUiState.routeHome, trackUiState.wayHomeNote, trackUiState.wayHomeOffTrail, trackUiState.nextTurn),
                        routeLine = trackUiState.routeLineShown,
                        onRetryRoute = trackRecordingViewModel::retryRoute,
                        // Dispatch 2026-09-28-502: Navigate on a chosen waypoint, ending it, and whether the waypoints have loaded.
                        onNavigateToWaypoint = viewModel::onNavigateToWaypoint,
                        onNavigateToTrip = viewModel::onNavigateToTrip,
                        onStopWaypointNavigation = viewModel::onStopWaypointNavigation,
                    ),
                    records = AvailabilityScreenRecords(
                        // Journal redesign J4: the visible list leaves out a waypoint whose delete is
                        // pending (Undo snackbar up), everywhere this screen shows waypoints, the map
                        // included; a row's swipe asks for that pending delete.
                        waypoints = trackUiState.visibleWaypoints,
                        waypointsErrorMessage = trackUiState.waypointsErrorMessage,
                        waypointEntryReferenceCounts = trackUiState.waypointEntryReferenceCounts,
                        onDropWaypoint = { location, name -> trackRecordingViewModel.addWaypoint(location.lat, location.lng, name) },
                        onDeleteWaypoint = trackRecordingViewModel::requestRemoveWaypoint,
                        waypointsLoaded = trackUiState.waypointsLoaded,
                        // Part 2 follow-ups F1 item 5: the visible list leaves out a track whose delete is pending
                        // (Undo snackbar up), as the waypoints' does; a swipe or the details' Delete asks for that
                        // pending delete, and never for a track that is still recording.
                        tracks = trackUiState.visibleTracks,
                        onDeleteTrack = trackRecordingViewModel::requestRemoveTrack,
                        trackRenaming = com.zynergylabs.forager.app.ui.track.TrackRenaming(
                            state = trackUiState.trackRename,
                            onRename = trackRecordingViewModel::renameTrack,
                            onDone = trackRecordingViewModel::clearTrackRename,
                        ),
                        tracksErrorMessage = trackUiState.tracksErrorMessage,
                        onTracksOpened = trackRecordingViewModel::loadTracks,
                        getFullRecord = trackRecordingViewModel::getFullRecord,
                        pendingDeleteNotices = listOfNotNull(
                            waypointDeleteNotice(
                                trackUiState.pendingWaypointDelete,
                                onUndo = trackRecordingViewModel::undoRemoveWaypoint,
                                onCommit = trackRecordingViewModel::commitRemoveWaypoint,
                            ),
                            trackDeleteNotice(
                                trackUiState.pendingTrackDelete,
                                onUndo = trackRecordingViewModel::undoRemoveTrack,
                                onCommit = trackRecordingViewModel::commitRemoveTrack,
                            ),
                            offlineRegionDeleteNotice(
                                uiState.pendingOfflineRegionDelete,
                                onUndo = viewModel::undoDeleteOfflineRegion,
                                onCommit = viewModel::commitDeleteOfflineRegion,
                            ),
                            findDeleteNotice(
                                logUiState.pendingDelete,
                                onUndo = mushroomLogViewModel::undoDeleteEntry,
                                onCommit = mushroomLogViewModel::commitDeleteEntry,
                            ),
                            cartographyEntryDeleteNotice(
                                cartographyUiState.pendingDelete,
                                onUndo = cartographyViewModel::undoDeleteEntry,
                                onCommit = cartographyViewModel::commitDeleteEntry,
                            ),
                            galleryPhotoDeleteNotice(
                                logUiState.pendingPhotoDelete,
                                onUndo = mushroomLogViewModel::undoDeleteGalleryPhoto,
                                onCommit = mushroomLogViewModel::commitDeleteGalleryPhoto,
                            ),
                        ),
                    ),
                )
                // The restore's loading page, over everything (dispatch 2026-09-28-137, item 6); nothing when there is none.
                BackupRestoreOverlay(backupViewModel.controls(backupUiState))
                // Bug 31, job 1: with the phone's Location switched off, a tap on record starts nothing
                // and this says why. Over the map at the chrome's alpha, as this app's other dialogs over
                // a map are.
                if (locationOffDialogOpen) {
                    LocationOffDialog(
                        onTurnOn = {
                            locationOffDialogOpen = false
                            launchLocationSettings(this@MainActivity)
                        },
                        onNotNow = { locationOffDialogOpen = false },
                        overMap = true,
                    )
                }
            }
        }
    }
}
