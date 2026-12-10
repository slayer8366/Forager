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

## 6. The planner's technical calls (2026-12-10), made so the owner's words are true

Recorded as the planner's, not the owner's: §1.6 **(a)** (the end retried at the next return to the foreground, besides one
immediate retry in the service; the iPhone matches); §2.4 **(b)** (the HUD and the Return button's TalkBack description both);
`RouteWithheldReason.TRACK_NOT_READ` and `TrackReadStatus.kt` in :shared; a halt unchanged and silent, its track still ended at
the next return; the notice-with-id snackbar, not the Toast, shown once, on whichever tab is open; then: the notice stays until
dismissed (as the iPhone's bar does); the read count runs while recording, not only during a Return. The planner's note: its
earlier description to the owner (the waiting words on the card) was wrong for Android; the ruling's intent is that the person
is told the route cannot be calculated instead of something untrue.

## 7. What was built

**(1) A Stop whose end could not be saved.**
- `TrackRecordingService.stopRecording()`: the end through `withOneRetry` (new, `domain/RetryOnce.kt`): one try, one immediate
  retry, never a third. Stored: `trackEnds.report`, as before. Failed twice: logged, and `trackEnds.reportFailed(trackId,
  stoppedAt, tellPerson = true)`, `stoppedAt` the time of the Stop. `halt()`: a failed end is logged as before and
  `reportFailed(..., tellPerson = false)`; no retry and nothing said there.
- `TrackEnds` (the existing channel, extended): `failed` (each track whose end failed, with its Stop time), `notice` (the words
  to tell, with a sequence number), `acknowledgeNotice`, `reportEndedLater` (off the list, reported as an end, and a notice not
  yet shown dropped).
- `ui/track/TrackRecordingEndFailures.kt` (new, beside the ViewModel): copies the notice into
  `TrackRecordingUiState.trackEndFailedNotice` (the owner's words, `TRACK_END_FAILED_MESSAGE`); `onNoticeShown` forgets it in the
  state and in `TrackEnds`; `retryFailedEnds` runs from `onEnteredForeground`: each failed track ended through `endIfOpen` at its
  Stop time; stored, `reportEndedLater` (the lists reload, Records shows the walk's figures); failed again, logged and kept.
- The screen: `AvailabilityScreenNotices` shows it in the one snackbar host that already serves every tab (the pending-delete
  snackbars show in Records through it), so no extension to Records was needed. Forgotten before it is shown, on the host's
  scope, as the settings-reset notice is, so it is shown once, a recreated screen included; `SnackbarDuration.Indefinite` with
  its dismiss button. Material's snackbar host is a polite live region (the test reads it), so TalkBack announces it once.
- **What the person sees if the retry at open fails too:** nothing new. The words were shown once, at the Stop (or at the first
  open after it, if the screen was gone); the track still reads "recording" in Records, and the next return to the foreground
  tries again. In a later process the abandoned-track sweep ends it. Logged each time.
- If the end is saved at open before the words were shown (the screen was gone at the Stop), the words are dropped: they would
  describe a failure already mended.

**(2) The way back with the track never read.**
- `shared/.../TrackReadStatus.kt` (new): `TRACK_READ_FAILURES_BEFORE_UNAVAILABLE = 3`; `routeUnavailable` after three failed
  reads in a row with none ever succeeded; a success ends it, and from then on failures change nothing.
- `TrackRecordingPoller`: a failed read is logged (no silent drop) and counted; the result is
  `TrackRecordingUiState.wayBackTrackNotRead`. It runs whenever the poll runs, that is while recording, not only in a Return.
- `TrackRecordingRouteTicks.updateRouteHome`: with no track read and the flag set, `RouteHome.Withheld(TRACK_NOT_READ)`, so the HUD
  reads "Unable to calculate route" with no "Try again" (`returnRouteOf`, unchanged: retry only for `OFF_ROUTE`). A track read at
  last with no gated fix yet goes back to pending (the dash); with a fix, the route as before.
- The Return button's TalkBack description (`ReturnControlText.kt`): "Unable to calculate route" in place of "Recording — waiting
  for a fix to compute the way back" while the flag holds. The flag reaches it as `AvailabilityScreenNavigation.wayBackUnavailable`
  through `CompactScaffoldMapInputs`, `CompactMapNavigation`, `CompactMapIconCluster`, `TrailheadControls` and `ControlPill`.

**`RouteWithheldReason` in both repos' Kotlin (git grep).** Forager: no `when` over it anywhere; the uses are `==`
(`NavigationHudReadout.kt:168`, the route tick) and constructions (`RouteHome.kt:159`, `:164`; `wayhome/WayHomeAhead.kt:29`).
Forager-iOS, `refs/remotes/origin/app` at `dd46ffd`: no `when` over it; its uses are in `shared/src/commonTest` (`RouteHomeTest`,
`RouteLineTest`, constructions) and `WayBackReplayWalk.kt:242` (`route.reason.name`, a string). No Swift use. Nothing breaks at the
iPhone's next pin; a screen there that shows a withheld route will get the new value.

**Sizes.** `TrackRecordingViewModel.kt` 876 to 895 lines (the collaborator's construction, its `watch`, the foreground call, one
delegating function, a parameter). Plumbing lines in `AvailabilityCompactScaffold.kt` (1440 to 1444), `AvailabilityScreen.kt`,
`MainActivity.kt`. New files: `RetryOnce.kt`, `TrackRecordingEndFailures.kt`, `TrackReadStatus.kt`, all under 60 lines.

## 8. Tests, red first (local, `--max-workers=8`)

Written before the code, run against stubs of the new names: **31 tests, 21 red** (`TrackReadStatusTest` 1 of 7: the stub's
rule never says unavailable, the others asserted "not unavailable" and passed on it; :app 20 of 24): `TrackEndsFailureTest` 4,
`RetryOnceTest` 2, `TrackRecordingServiceEndFailedTest` 2, `TrackEndRetryTest` 5, `TrackNotReadWayBackTest` 3 (the three-reads,
logged and TalkBack cases; the two "stays pending" cases passed on the stub, as they should), `TrackEndFailedNoticeTest` 4. After
the build: those 31 green, with `TrackRecordingViewModelTest`, `TrackRecordingServiceTest`, `NavigationHudArrivedTest` and
`BackgroundRunPromptTest`: 97 of 97.

## 9. Screenshots

`StopEndRouteStatusScreenshotTest`, the real `AvailabilityScreen`, 360 dp, in
`docs/audits/img/2026-12-10-stop-end-failed-and-route-status/`: `hud-route-unavailable-{light,dark}.png` (the large slot's dash
and "Unable to calculate route" under it, no "Try again"); `end-not-saved-maps-{light,dark}.png` and
`end-not-saved-journal-{light,dark}.png` (the words in the snackbar with its dismiss button, on the Maps tab and in the Journal).
Robolectric draws no insets and a stand-in map.

**Needs a phone:** TalkBack announcing the snackbar once and the HUD's status words; a real failed end (forced on a phone only by
a full disk or a debugger); the retry at open after the app was swiped away and reopened.

## 10. CI and the planted control

| What | Commit | Run | Result |
|---|---|---|---|
| **Head** | **`c89bc993d`** | **48544474952** | **Every job green on its first attempt** (the debug-only check skipped). Unit-test report: **1197 suites, 7857 tests, 0 failed, 24 skipped**; the base's own count at `b9f839ca4` was 7827 (run 48521800566), and the 30 added are this piece's new :app tests. The six screenshots are in the run's `unit-test-report` artifact too. |
| **Planted control** | **`50d26b5d7`** on `stop-end-failed-and-route-status-revert` | local, and 48544489539 | The head plus two lines: the threshold 3 made 4; the foreground retry call commented out. Predicted in its commit message: exactly 2 :shared reds (`TrackReadStatusTest` threeFailedReads, theThirdFailedRead...) and 5 :app reds (`TrackNotReadWayBackTest` the third-failed-read case; `TrackEndRetryTest` the reopened, retry-fails-too, halt and dropped-words cases). **Local:** no `e:` line, `compileKotlinJvm` and `compileDebugKotlin` run; :shared 31 tests, 2 failed, the two named; the five affected :app classes 21 tests, 5 failed, the five named. **CI, the Street-map job on the rerun of failed jobs:** no `e:` line; its only test-level reds are the same five; 343 more are class-level errors before any test ran (`AssertionError at MavenArtifactFetcher.java:129`, an `IOException` fetching Robolectric's runtime), not tests. Its other jobs failed at Gradle's plugin fetch and Maven's 429s on both attempts; by the two-attempts rule they were not rerun again. |

Afterwards: the head's `TrackReadStatus.kt:7` reads 3 and `TrackRecordingViewModel.kt:683` calls `endFailures.retryFailedEnds()`;
the two branches differ by those two lines (`git diff --stat`).

`shared/` tree at `c89bc993d`: `fb029ac8fa6e9ee1cadaed9b5e299176eac1150e`. The branch is on `b9f839ca4`; pre-main has since
moved (`258130a43`), so it needs a merge of pre-main before a pull request.

## 11. Independent review of `c89bc993d`: fixed, test-first (on the branch with pre-main `258130a43` merged, `4e95f65e7`)

Red first (local): 21 tests in the four touched classes, **4 red**, each on the old behaviour: S1's service case (a told
notice on a permission loss), S2's two (the ViewModel's withdrawal, the snackbar going), S3's logging case. S4's test passes on
the fixed code by design; it is there for the plant (below). Green after: 85 of 85 in the seven affected classes.

- **S1, who stopped.** `TrackRecordingService.stopRecording(byPerson)`: `ACTION_STOP` is `true` (the screen's "Stop recording",
  sent on by `MainActivity`, and the notification's); the lost-permission stop is `false`. A failed end is told only for
  `true`; the failed list, and so the silent retry at the next return to the foreground, takes every path. Checked: the
  screen's other `TrackRecordingViewModel.stopRecording()` callers (a halt, a permission denied at start, a resync) reach the
  service only when it has nothing running, so their `ACTION_STOP` ends nothing and cannot be told. Test: the permission loss
  with an end failing twice keeps the track on the list and sets no notice.
- **S2, stale words.** `TrackRecordingEndFailures` remembers the notice id it handed the screen for each track; when that track's
  end is saved later it sets `TrackRecordingUiState.trackEndFailedNoticeWithdrawn` to that id. `AvailabilityScreenNotices` keeps
  each shown notice's snackbar job by id and cancels the matching one: Material's `showSnackbar` is cancellable, so a showing
  snackbar goes and a queued one never shows. Tests: the ViewModel sets the id on a later save; on the real screen the words go
  when withdrawn, and stay when another id is withdrawn.
- **S3, the log's volume.** A failed read is logged at the 1st, at the 3rd (when the status turns) and then every 20th failure in a
  row (`shouldLogFailedRead`, about every 5 minutes at the 15 s poll), and the recovery once, with the last failure's own
  throwable (`ErrorLog` takes a real one). `ErrorLog` in production is `Log.w` and nothing else
  (`AppContainer.kt:211`, `MainActivity.kt:127`): logcat only, kept in the platform's ring buffer, not written to a file and not
  exported anywhere by the app. Test: 45 failures log 1, 3, 20, 40; the recovery logs once; later reads log nothing.
- **S4.** "A successful read clears it" now asserts the flag and the `TRACK_NOT_READ` withholding before the successful read.

**The two things the reviewer could not judge.**
- **The notice over a real map:** it goes through the screen's one host, whose snackbar fill is
  `mapChromeFill(navigationBarContainerColor(), compactTab() == CompactTab.MAP)` (`ScaffoldSnackbarHost.kt:53`), no shadow and the
  map-chrome hairline over the map (`:85` to `:96`), solid off it: the 80% rule, already held by `MapChromeOverMapTest` ("a
  snackbar over the Maps tab is at the map chrome's alpha", "a snackbar over the List tab stays solid"). Nothing new here.
- **"Unable to calculate route" flush left on the card:** existing layout. `TRACK_NOT_READ` maps to `ReturnRoute.Unavailable(canRetry
  = false)`, the very value `NO_USABLE_POINTS` already gives, and the status line is `CardRouteLines`
  (`NavigationCardLines.kt:100` onward). Comparison pictures from the same test: `hud-existing-no-usable-points-light.png` (the
  same as the new one, pixel for pixel in what they show) and `hud-existing-off-route-light.png` (the existing "Try again" form,
  the words at the same left edge). Whether that edge wants padding is a question for the card as a whole, not this piece.

**CI and the plant after the review.**
- **Head `c5d4fb5c3`** (pre-main `258130a43` merged at `4e95f65e7`, then the review's fixes): run **48552110506**, every job green
  on its first attempt; **1197 suites, 7863 tests, 0 failed, 24 skipped**. (Run 48549688631 on the merge alone was cancelled
  by the next dispatch on the branch before its test jobs finished.)
- **Plant `8bd87482f`** on `stop-end-failed-and-route-status-revert`: the reviewed head merged forward, the same two lines kept
  (the diff against the head is those two lines). Prediction restated in its merge message before any run: :shared 2,
  :app 8 (the three earlier, plus S4's clears-it case, the new logging case, and the new withdrawn-words case). **Local:** no
  `e:` line; :shared 42 tests, 2 failed, the two named; the five affected :app classes 25 tests, 8 failed, the eight named.
  **CI run 48552325204, the Street-map job:** no `e:` line; "7809 tests completed, 8 failed", exactly the eight named, no
  class-level errors. Its "Build, test, publish APK" job failed at Gradle's plugin fetch and was not rerun.
