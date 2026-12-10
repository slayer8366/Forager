# A Stop whose end can't be saved; the way back when the track has never been read: pre-build report

For the planner. Two owner rulings of 2026-12-10, made so Android and the iPhone match. (1) **"Tell me, on both phones"**, with
the words, verbatim: **"Couldn't save the end of your track. It will be saved the next time Forager opens."** (2) **"\"Unable to
calculate route\", on both phones"**. Branch `stop-end-failed-and-route-status` from `origin/pre-main` at `b9f839ca4`. This
commit is this report only. Each claim is **read** (file and line at `b9f839ca4`) or **inferred**.

**Outcome: stopped after this report.** Two premises do not hold as written (sections 1.5 and 2.2), and both change what the
owner's words would claim on Android. Sections 1.6 and 2.4 give the options. Everything else is ready to build.

## 1. A Stop whose end can't be saved

### 1.1 Every caller of `endTrackUseCase` and what each does on failure (read)

`git grep endTrackUseCase` in `app/src/main`: two calls, both in `service/TrackRecordingService.kt`, both log and report nothing.

| Caller | When it runs | On success | On failure |
|---|---|---|---|
| `halt()` `:305` | the system refused the foreground start (`:179` to `:183`, `FOREGROUND_REFUSED`) | `trackEnds.report(trackId)` | `Log.w(..."Couldn't mark track ... ended after it could not be recorded.")` (`:307`); then `stopSelfResult` |
| `stopRecording()` `:356` | every stop of a running recording (1.2) | `trackEnds.report(trackId)` | `Log.w(..."Couldn't mark track ... ended.")` (`:358` to `:360`); then `stopSelfResult` |

The abandoned-track sweep ends rows through `TrackRepository.endIfOpen`, not this use case
(`shared/.../EndAbandonedTracksUseCase.kt`). Nothing else ends a track.

### 1.2 What reaches `stopRecording()` (read)

- **The on-screen Stop.** The Record badge opens the confirm sheet (`ui/availability/RecordingStopConfirm.kt:29` to `:48`); its
  "Stop recording" calls `onToggleRecording`, which reaches `TrackRecordingViewModel.stopRecording()` (`:654`): the screen's
  state is cleared at once (`clearRecordingState`, `:560`) and the end waypoint is saved. `MainActivity`'s
  `LaunchedEffect(trackUiState.activeTrack)` then sends `ACTION_STOP` to the service (`MainActivity.kt:458` to `:483`), and
  `onStartCommand` calls `stopRecording()` (`TrackRecordingService.kt:156`). So the screen shows "not recording" before the
  service writes the end, as the dispatch says.
- **The notification's "Stop recording".** A `PendingIntent.getService` with `ACTION_STOP` straight to the service
  (`:396` to `:421`), one tap, no confirm (RECORD -2293); the screen hears of it only through `TrackEnds` (below).
- **Location permission lost mid-recording.** `onPermissionDenied` reports a `RecordingHalt` and calls `stopRecording()`
  (`:200` to `:204`).

### 1.3 The existing channel (read)

`domain/TrackEnds.kt` (in :app, held by `AppContainer`, `:224`): one `StateFlow<String?>` of the last track whose end was
stored; `report(trackId)` "only after the write has succeeded" (`:30`). `TrackRecordingViewModel` collects it (`:379`) and
reloads; `AvailabilityViewModel` too (`:424`). `RecordingHalts` (`shared/.../RecordingHalts.kt`) is the same shape for halts.

**Proposed extension, not a second channel:** `TrackEnds` gains `failed: StateFlow<TrackEndFailure?>` (the track id and a
sequence number, so the same track failing twice still emits) and `reportFailed(trackId)`; `stopRecording()`'s `onFailure`
calls it. The ViewModel's handling goes in a new small collaborator beside it (the ViewModel is 876 lines).

### 1.4 The surface (read)

"Couldn't start recording." is `TrackRecordingUiState.startRecordingErrorMessage` (`TrackRecordingViewModel.kt:527`), shown as
a **Toast** by `MapControlToasts` (`ui/availability/MapControlToasts.kt:31` to `:33`, `LENGTH_SHORT`), composed on the
Maps tab only (`AvailabilityCompactMapUi.kt:357`). A halt's reason uses the same field (`TrackRecordingViewModel.kt:394` to
`:405`), which is the precedent for a message that comes from the service. **Two consequences to rule on:**
- The Toast shows only while the Maps tab is composed. The on-screen Stop is on the Maps tab, so that case is covered; a Stop
  from the notification while Journal (Records) is open would show it only on returning to Maps. The dispatch says "the
  Records/map screen": Records has no such surface today.
- A Toast re-fires when the Activity is recreated with the field still set (a dark-mode switch: the new composition's
  `LaunchedEffect` runs again; inferred, today's behaviour for "Couldn't start recording." too). "Once" needs the field
  cleared after it is shown, or the `RecordingNotice` shape (an id, as the network-fixes and trip-start notices use,
  `TrackRecordingUiState.kt:133` to `:146`, a Snackbar over the map). TalkBack announces a Toast (platform behaviour) and the
  map's Snackbars.

### 1.5 Premise that does not hold: "It will be saved the next time Forager opens" (read)

The dispatch: the track "stays open until the next launch's abandoned-track sweep". The sweep runs **once per process**
(`AbandonedTrackSweepOnce.runOnce`) and ends only rows **started before this process started**
(`EndAbandonedTracksUseCase.kt:100`, `it.startedAtEpochMillis < processStartedAtEpochMillis`). A Stop that fails is almost
always in the process that recorded the track. Android keeps that process after the service stops whenever memory allows, so
the person who reopens Forager soon usually gets the **same process**: no sweep runs, and nothing else ends the row. The track
then stays open, reading "recording" in Records (the S4 finding of the track-rows review), until the process is gone. In that
common case the owner's second sentence would be untrue on Android.

### 1.6 Options for 1.5 (the planner's or the owner's; nothing chosen)

- **(a) Make the words true: retry the end when the screen next comes to the foreground.** The ViewModel's
  `onEnteredForeground` (`:672`) already resyncs on every `ON_START`; a failed end recorded in `TrackEnds.failed` would be
  retried there through `endIfOpen` (only an open row; the sweep's own write), cleared on success. Same process or new, the
  track is then ended "the next time Forager opens". No new words. A behaviour addition beyond the dispatch's list.
- **(b) Keep the build as dispatched,** and accept that on Android the words are true only after the process ends.
- **(c) Other words for Android** (the owner's, and the iPhone's may differ in what it can promise).

### 1.7 The rest, ready to build once 1.6 is answered

- **Retry once in-process before telling:** cleanly possible. `stopRecording()`'s coroutine runs the end, then
  `stopSelfResult`; a second `endTrackUseCase` call on failure, in the same coroutine, before the report and before
  `stopSelfResult`, keeps the service alive through it. Proposed: at once, no delay (the iPhone's delay, if any, unread here;
  say if it should match).
- **The halt path** (`halt()`, `:305`) is not a Stop by the person and already shows its own reason; proposed unchanged (no
  second message), its failure still logged. Say if the end-failed words should also follow a halt.
- **When the Activity is gone:** the service still reaches `AppContainer` (it outlives the Activity while the process lives),
  so the report waits in the `StateFlow` and a ViewModel created later reads it: the message shows when the screen next opens
  in the same process (the Toast fires on first composition of the Maps tab). If the process dies first, the report is gone;
  the next launch's sweep then ends the track (it was started before that process), and nothing is shown: by then the end is
  saved, so there is nothing untrue to correct. No notification is proposed (it would need words beyond the owner's).
- **Tests, red first:** the service's failed end reported after one retry (`TrackRecordingServiceTest`, a failing repository);
  two failures report once; a success on retry reports an end, not a failure; the ViewModel shows the owner's words once for
  its own track, not for another's, and not again after recreation; a ViewModel created after the report shows it at open.
  Planted control: the report removed, and the words changed by one character.

## 2. The way back when the track has never been read

### 2.1 What happens today (read)

- **The poll** (`ui/track/TrackRecordingPoller.kt:85` to `:110`, every 15 s, `POLL_INTERVAL_MILLIS`,
  `TrackRecordingViewModel.kt:870`): `trackRepository.getById(trackId).onSuccess { ... }` with no `onFailure`: a failed read
  is dropped and not logged.
- **The route tick** (`TrackRecordingRouteTicks.kt:52` to `:66`, `updateRouteHome`): returns early with no polled track
  (`val track = lastPolledTrack() ?: return`), so `routeHome` stays `null`.
- **The HUD**, while returning: `routeHome == null` is `ReturnRoute.Pending` (`NavigationHudReadout.kt:166`), and the large
  slot reads "—" (`NavigationReadout.kt:131`, the `else` branch). A withheld route reads "Unable to calculate route"
  (`:129`, `ROUTE_UNAVAILABLE_TEXT`, `NavigationHudText.kt:67`), with "Try again" only for `OFF_ROUTE`
  (`NavigationHudReadout.kt:168`).

### 2.2 Premise that does not hold: where the waiting words are (read)

"Recording — waiting for a fix to compute the way back" is not in the HUD and is not shown with the dash. It is
`returnToStartStripText` (`ui/availability/ReturnControlText.kt:46`), used only as the Return control's **TalkBack
description** (`returnControlDescription`, `:28` to `:33`, read by `TrailheadControls.kt:177`), and only while **not**
navigating. It depends on `ReturnToStartInfo` (`TrackRecordingAutoWaypoints.returnToStart`, `:129` to `:137`): the origin
waypoint, or else the first breadcrumb (from the poll), and the current fix. So on Android there are two different places:
- **during a Return:** the HUD's "—" (`Pending`) is the "way back" status a sighted walker sees;
- **before a Return:** the waiting words, heard by TalkBack only, true or not depending on whether the origin waypoint exists.

### 2.3 Where the rule fits in `:shared` (read)

`RouteHome` and `RouteWithheldReason` are in `shared/src/commonMain/.../domain/RouteHome.kt`; `RouteWithheldReason` has
`OFF_ROUTE` and `NO_USABLE_POINTS`, and no exhaustive `when` over it in :app (`git grep`: only `==` at
`NavigationHudReadout.kt:168`). Proposed: a new small file beside it, `TrackReadStatus.kt` (in :shared): counts consecutive
failed reads with no track read yet, says "unavailable" from the third (`TRACK_READ_FAILURES_BEFORE_UNAVAILABLE = 3`), resets on
a success; plus a new reason `RouteWithheldReason.TRACK_NOT_READ` (no "Try again": the poll keeps trying by itself). Whether
Forager-iOS switches exhaustively over `RouteWithheldReason` in Swift is unverified (an added case would break such a switch at
its next pin).

### 2.4 Options for 2.2 (nothing chosen)

- **(a) The HUD during a Return** (recommended): after the third failed read with no track, the route tick sets
  `RouteHome.Withheld(TRACK_NOT_READ)`, so the large slot reads "Unable to calculate route" in place of "—", no "Try again";
  a successful read clears it at the next tick. The waiting words (TalkBack, before a Return) stay as they are.
- **(b) (a) and the Return control's TalkBack description** before a Return: the same words in place of the waiting words when
  the rule says so.
- **(c) Only the TalkBack description**, as the dispatch's wording read literally; the HUD keeps its dash.

### 2.5 The rest, ready to build

- The failed read logged (`errorLog.w`, once per failure, the track id; no silent drop).
- "If an earlier read worked, carry on with the last track as today": the rule fires only with `lastPolledTrack == null`.
- Tests red first: the shared rule (0, 1, 2 failures say not unavailable; 3 says unavailable; a success resets; a success then
  failures stays on the last track); the poller logs each failure; the route tick withholds with `TRACK_NOT_READ` after three
  failed polls (virtual time) and routes again after a success. Planted control: the threshold changed to 4.

## 3. Size and ownership (modular-code)

`TrackRecordingViewModel.kt` 876 lines: only delegating lines go in (as for the rename); new files: a ViewModel-side
collaborator for the end failure, `TrackReadStatus.kt` in :shared. `TrackRecordingService.kt` 516 lines, `TrackRecordingPoller.kt`
122, `TrackRecordingRouteTicks.kt` 134, `TrackEnds.kt` 34: each grows by a few lines.

## 4. Screenshots and TalkBack

Each message light and dark: the Toast cannot be captured by Robolectric's view capture (a Toast is its own window; the test can
assert the shadow Toast's text instead); the HUD's "Unable to calculate route" can. TalkBack: a Toast is announced by the
platform; the HUD's status line's announcement is to be checked on a phone. Both are phone checks.

## 5. Unverified

- Forager-iOS's handling of `RouteWithheldReason` (exhaustive or not).
- The iPhone's retry timing for the end.
- Whether TalkBack announces the HUD's swapped status words once (a phone check).
