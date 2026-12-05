# Step 1's I: the recording session as a shared class (design report)

Dispatch 2026-12-04-06 (`prompts/preserved/2026-12-04-06-recording-session-design.md` on `records-after-173`). Intent:
RECORD -2286. The owner's word, RECORD -2285, verbatim: **"I: recording session design"**. Coder: Hazel Cairnwright.
Base: `origin/pre-main` at 2664a2dcb (fetched 2026-12-04; the dispatch names the same commit). Branch:
`shared-recording-session`. This report changes no code. The shape is the owner's choice; nothing below is built.

Evidence marks: **[R]** read in the tree at 2664a2dcb, with file and line; **[M]** measured by a run named in section 6;
**[I]** inferred; **[U]** could not be determined.

Paths below are under `app/src/main/java/com/zynergylabs/forager/app/` unless they start with `shared/` or `app/src/test`.
"The service" is `service/TrackRecordingService.kt` (564 lines [R]).

---

## 1. The loop as it is

### 1.1 What starts it

- `onStartCommand` (`:118-156`): `ACTION_START` with a track id and mode. An unknown mode is logged and recorded at
  Balanced (`:123-128`). With no recording running and the location permission held, `startRecording` (`:134-135`);
  without the permission, `halt(…, NO_LOCATION_PERMISSION)` (`:139`). A start for another track while one runs is
  logged and dropped; a start naming the track already running says nothing (`:141-150`). Always returns
  `START_STICKY` (`:155`) [R].
- `startRecording` (`:172-293`) [R], in this order:
  1. `currentTrackId = trackId` (`:173`).
  2. `startForegroundWithLocationType` (`:174`, body `:510-526`): builds the notification (`:455-488`: channel
     `track_recording`, `IMPORTANCE_LOW` from `:424-432`; content intent to `MainActivity` with SINGLE_TOP|CLEAR_TOP;
     a "Stop recording" action that is a `PendingIntent.getService` with `ACTION_STOP`; ongoing), then
     `startForeground(1001, …, FOREGROUND_SERVICE_TYPE_LOCATION)` on Q and later. `IllegalStateException` and
     `SecurityException` are caught, logged and reported as `false`, and the start becomes `halt(…, FOREGROUND_REFUSED)`
     (`:175-180`).
  3. `watchesFor(container)` (`:184`; a test hook, `:109`), then `returnWatch.begin(trackId, mode)`,
     `sundownWatch.begin(trackId)`, `backByWatch.begin(trackId)` (`:185-187`). The way-home watch and the recording
     line are **not** begun here; they are fed and ended only.
  4. `LocationSampler(mode)`, `lastAccepted = null`, `latestPressure = null` (`:188-191`).
  5. `recordingJob = scope.launch { … }` (`:192`), `scope` being `CoroutineScope(SupervisorJob() + Dispatchers.Default)`
     (`:91`). Seven children, launched in this source order:

| # | Lines | Child | Android call inside |
|---|---|---|---|
| 1 | `:195-200` | collect `pressureProvider.readings`, keep the latest in `@Volatile latestPressure`; a `null` (no barometer) is logged | `Log.i` |
| 2 | `:204-208` | `offTrackReminderPreferences.getEnabled()` once, so the off-track rule's synchronous read holds the stored value after a restart with no screen | `Log.w` on failure |
| 3 | `:211-215` | `batterySaverPreferences.getEnabled()` once, for the same reason; the tracker follows the switch's flow (`AppContainer.kt:240-241`) | `Log.w` on failure |
| 4 | `:216-266` | **the fix collector** (1.2) | `SystemClock.elapsedRealtimeNanos`, `Log.w` (through `guardWatch`), `application as ForagerApplication` |
| 5 | `:267-272` | the flush timer: `while (isActive) { delay(30 s); flush }`, free-running from the start, **not reset** by a batch flush | none |
| 6 | `:273-281` | sundown: one tick at once, then every 15 s | `Log.w` (in `tickSundown`, `:371-379`) |
| 7 | `:282-291` | back by: one tick at once, then every 15 s | `Log.w` (in `tickBackBy`, `:296-304`) |

### 1.2 One fix, line by line (`:217-264`)

For `LocationFix.Update`:

1. `candidate = fix.toTrackPoint().copy(pressureHpa = pressureForPoint(latestPressure, SystemClock.elapsedRealtimeNanos()))`
   (`:220`). `toTrackPoint` and `pressureForPoint` are in `:shared` (`shared/…/domain/LocationTracker.kt:70`,
   `PressureProvider.kt:30`); the clock is the one Android call.
2. Raw fix to the watches, each through `guardWatch` (`:357-365`: rethrows `CancellationException`, logs and drops
   anything else, returns `null`), in this order: `returnOnFix` (`:224`); `sundownOnFix`, and if it returns `true`,
   `launch { tickSundown }` as a child of the collector (`:228-230`); `backByOnFix`, likewise `launch { tickBackBy }`
   (`:236-238`); `wayHomeOnFix` (`:240`). The calls are `RecordingWatches` (`service/RecordingWatches.kt:15-47`), one
   line each onto the container's watches.
3. `sampler.shouldAccept(lastAccepted, candidate)` (`:241`). If kept: `lastAccepted = candidate`; then, each guarded,
   `returnOnKeptPoint` (`:245`), `wayHomeOnKeptPoint` (`:248`), `recordingLineOnKeptPoint` (`:251`); then the point is
   appended to `pendingPoints` under `bufferMutex` and, at 20, flushed inline in the collector (`:252-256`).

For `LocationFix.PermissionDenied` (`:259-263`): `recordingHalts.report(…NO_LOCATION_PERMISSION)` and `stopRecording()`,
called from inside the collector, which `stopRecording` then cancels.

`flushPendingPoints` (`:412-422`): swap the buffer out under the mutex, return if empty, else
`recordTrackPointsUseCase(trackId, batch)`; a failure is logged with the count and the batch is **not** put back.

### 1.3 What ends it

- `stopRecording` (`:381-410`), in this order: read and clear `currentTrackId`; cancel and clear `recordingJob`; if there
  was a track: `end(trackId)` on the return, sundown, back-by and way-home watches and the recording line
  (`:388-392`); `cancelRecordingAlerts(this)` (`:395`, `alert/AndroidAlertDelivery.kt:286`); then
  `scope.launch { flush; endTrackUseCase; on success trackEnds.report; stopSelf }` (`:396-406`). With no track,
  `stopSelf()`.
- `halt` (`:337-349`): report to `recordingHalts`, then `scope.launch { endTrackUseCase; trackEnds.report; stopSelf }`.
- `onDestroy` (`:158-170`): `end(null)` on the five watches, `cancelRecordingAlerts`, cancel the job and the scope.
  **No flush** here.
- Back-by actions (`:312-329`) cancel the back-by notification and call `imBack`/`later` for the running track only.

### 1.4 Side effects, and what the dispatch asked about

| Asked about | What the tree shows |
|---|---|
| Notifications | The ongoing recording notification (1.1, step 2), id 1001. Alerts are other notifications on the same channel; the service only cancels them (`cancelRecordingAlerts`, `:166`, `:395`) and the back-by one (`:313`). |
| Wake locks | **None.** `git grep -n -i wake` over `service/` and `location/` finds nothing. The foreground service and the location registration are what keep the loop running [R]; whether the CPU sleeps between fixes with the screen off is the platform's [U]. The service's own comment on Back by says the 15 s timer "stalls while the processor sleeps" (`:234-235`, RECORD -797), which is why Back by is also evaluated on a fix. |
| Foreground service | `startForeground` with type `location` (`:514`); manifest `foregroundServiceType="location"` (`AndroidManifest.xml:253-256`). |
| Abandoned-track recovery | Not in the service. `EndAbandonedTracksUseCase` ends open rows started before the process's start (`domain/EndAbandonedTracksUseCase.kt`), run once per process by `AbandonedTrackSweepOnce` (`domain/AbandonedTrackSweepOnce.kt:42-58`), launched by the first recording ViewModel (`ui/track/TrackRecordingLists.kt:45-50`), not by the service or `ForagerApplication` (`ForagerApplication.kt:41-44`). Neither file is in `:shared` [R]. |
| The watches it feeds | Return watch (`:shared`), recording line `RecordingKeptTail` (`:shared`), sundown `domain/SundownWatch.kt` (482 lines), back by `domain/BackByWatch.kt` (286), way home `domain/wayhome/WayHomeWatch.kt` (319; imports `nextturn/`). The last three are in `:app` [R]. |
| Process death | Survives: rows already written, the open track row (closed later by the sweep at its last stored point), the settings. Lost: the unflushed buffer, at most 19 kept points or 30 s, whichever is less (`:554-555`); every watch's in-memory state. Alerts left in the shade are cleared at the next process start (`ForagerApplication.kt`, `clearStaleRecordingAlerts`). A sticky restart delivers a `null` intent, which matches no branch of `onStartCommand` (`:119`), so **nothing resumes a recording** [R]; that the restarted service then sits un-foregrounded until the system stops it is [I]. |

R-1's "five Android calls" in `:192-292`: I count `Log` (i and w), `SystemClock.elapsedRealtimeNanos`, `application as
ForagerApplication` (`:261`), and through `stopRecording` `cancelRecordingAlerts` and `stopSelf`. Five kinds, as R-1
says, if `stopRecording`'s are counted [R].

---

## 2. The shapes

Every shape is a class in `shared/src/commonMain/…/domain/` with its inputs as interfaces, so the service and an iOS
holder both drive it. Three are offered; the axis between them is how much of 1.1-1.3 moves.

### Shape A: the loop only (trialled, section 6)

**Owns:** the sampler and `lastAccepted`, the buffer and its mutex, `latestPressure`, the fix collector (1.2), the
flush timer, `flush()`, the per-fix guard and its log lines.

**Inputs:** `LocationTracker`, `PressureProvider`, `RecordTrackPointsUseCase` (all in `:shared` now); three new small
interfaces: `RecordingFixListener` (the seven per-fix calls of `RecordingWatches`, the two "evaluate now" answers as
`Boolean`), `RecordingLog` (`info`, `warn`), `ElapsedRealtimeClock` (the clock `PressureReading` is stamped on);
three callbacks: `evaluateSundownNow`, `evaluateBackByNow` (suspend), `onPermissionDenied`.

**Lifecycle:** one instance per recording. `launchBarometer(scope)`, `launchFixes(scope)`, `launchFlushTimer(scope)`
each launch one child into the caller's scope, so the service calls them **at the same three positions** inside its
own `recordingJob` (children 1, 4 and 5) and its children 2, 3, 6 and 7 stay where they are. Stop: the holder
cancels its job, then calls `flush()` from outside it. The session never ends a track, begins or ends a watch, or
touches a notification.

**Threading and cancellation:** whatever the caller's scope runs on (`Dispatchers.Default` on Android, unchanged).
`kotlinx.coroutines.sync.Mutex` and `kotlin.concurrent.Volatile` are common [M: compiled for `commonMain` metadata].
The guard rethrows `CancellationException` as now. The evaluate-now ticks are launched as children of the collector,
as now, so they die with it.

**The service after it:** `RecordingWatches` implements `RecordingFixListener` (its methods become `override`; the
test subclasses already say `override`). The barometer, buffer, sampler, guard and flush leave the service; it went
from 564 to 475 lines in the trial, the session is 125 [M], and both are under the 400/800 limits of
`.claude/skills/modular-code/SKILL.md` once the moved doc comments come with them (the trial dropped some; the real
change would carry them).

**An iOS holder supplies:** a `LocationTracker` over `CLLocationManager` with the settings R-1 section 4.1 lists
(background mode, `allowsBackgroundLocationUpdates`, `pausesLocationUpdatesAutomatically = false`); a
`PressureProvider` (a `CMAltimeter` one, or one that emits `null` once and completes, the interface's "no barometer");
an `ElapsedRealtimeClock` on the **same clock** as its `PressureReading`s; a `RecordingFixListener` over `ReturnWatch`
and `RecordingKeptTail`, answering `false` to the sundown and back-by calls and doing nothing for the way home until
those exist on iOS; a `RecordingLog`; a scope; and its own start and stop: `ReturnWatch.begin`, the job, then on stop
cancel, `end` the watches, `flush()`, `EndTrackUseCase`. It does not get the stop order for free.

### Shape B: the whole recording

A, plus: the watches' begin and end (through a `RecordingParticipants` interface: `begin(trackId, mode)`,
`end(trackId?)`), the two 15 s tick loops (a `RecordingTicks` interface: `sundown()`, `backBy()`), the two preference
reads (as `warmUp: List<suspend () -> Unit>`), and the stop and halt sequences: cancel, end the watches, a
`beforeFlush` hook (Android: `cancelRecordingAlerts`), flush, `EndTrackUseCase`, `TrackEnds.report`, then an
`onFinished` callback (Android: `stopSelf`). `RecordingHalts` is in `:shared`; `TrackEnds` (`domain/TrackEnds.kt`,
34 lines, coroutines only) would move with it.

**The service after it:** intents, the permission check, the foreground start and notification, the back-by
actions, `onDestroy`'s `end(null)` and cancel. **An iOS holder** supplies the same as A and gets the stop order
(cancel, end watches, flush, end, report) written once.

**Cost:** more of the order-bearing code moves. `stopRecording`'s order (`:384-406`) has the alert cancel between
the watch ends and the flush; `onDestroy` ends with `null` and does not flush; the permission-denied path runs
`stopRecording` from inside the job it cancels. Each has to be carried as a hook at the same position. The tick loops
are step 2's (R-1 section 4.3), and the sundown and back-by watches are not in `:shared`, so B shares loops that iOS
step 1 would drive with no-op ticks.

### Shape C: a step machine with no coroutines

A plain class: `onFix(fix, nowElapsedNanos): FixOutcome` (calls the listener in the order of 1.2 and returns whether
the point was kept, whether to evaluate sundown or back by now, and a batch to write when the buffer reaches 20),
`onTimer(): List<TrackPoint>` (the 30 s drain), `drain()` (on stop). The holder owns collection, the timer, the
write, and the threading.

**Fits** an iOS holder that wants to drive it straight from a `CLLocationManagerDelegate` on the main queue without
coroutines. **Costs:** the 30 s timer, the inline-versus-timer write, the cancellation rule and the guard are written
twice, once per holder, and the Android loop stays in the service (the service shrinks less than in A). The flush rule
is then shared as arithmetic but not as timing, which is the part 1.2 shows has the subtle properties (free-running
timer; inline write at 20).

---

## 3. How each would be shown not to change Android

1. **The existing tests, through the real service.** 19 classes and 97 tests drive `TrackRecordingService` through
   Robolectric's `ServiceController` with `ShadowLocationManager` fixes and the real container (for instance
   `app/src/test/…/service/TrackRecordingServiceTest.kt:71-82`). None reaches into the service's private fields (a
   `git grep` for `latestPressure`, `pendingPoints`, `bufferMutex` in `app/src/test` finds only a comment). For A they
   run unchanged and green, and they do run through the session: dropping one call from the session fails
   `TrackRecordingServiceRecordingLineTest` (section 6). B needs the same, plus the halt and alert-clear classes
   (`TrackRecordingHaltTest`, `TrackRecordingServiceAlertClearTest`), which cover the order that moves in B. C leaves
   the Android loop in the service, so these tests say less about C's shared part.
2. **Flush timing, in virtual time.** No existing test covers the 30 s timer flush, and none checks a pressure on a
   point written by the service (`git grep` over `app/src/test` for `FLUSH_INTERVAL`, `30_000` and `pressureHpa` in
   `service/` finds none) [R]. The shared session can be tested headless with `runTest`: 19 kept points wait for 30 s;
   the 20th writes at once; the timer is free-running from the start, not reset by a batch. The trial's four cases do
   this (section 6). These tests would be new, in `app/src/test` by the `:shared` build file's rule
   (`shared/build.gradle.kts`, "No tests live here").
3. **A replay of recorded fixes through old and new.** Capture, on the base commit, the per-fix call log
   (`watchesFor` hook, `:109`) and every batch written (a recording `TrackRepository`) for a recorded walk fed through
   the real service; commit that as a fixture; feed the same walk through the new code and require equality of the
   call log, the batch boundaries and each point's fields, pressure included. The walked-track replay fixtures already
   in `app/src/test` (`domain/WayBackReplayWalk.kt`, `ClimbWalks.kt`) are candidates for the input. Not built: it is
   a build-step item and the shape decides its seams.
4. **Positive controls.** For each of the above, one revert in the session that must turn a named test red, read from
   a build log with no compile errors, restored from a saved copy, as CLAUDE.md requires. Section 6 ran two.

---

## 4. The risks

- **Lost points on a kill.** Up to 19 kept points or 30 s (1.4). Unchanged by every shape: none moves the buffer to
  storage. On iOS a terminated app is not relaunched under When In Use (R-1 section 4.1), so the same loss applies, and
  the open row needs the abandoned-track sweep, **which is not in `:shared`** (1.4). Until it moves, an iOS recording
  ended by termination leaves a track that reads "Still recording" [I from the use case's doc].
- **A cancelled write.** `stopRecording` cancels the job (`:384`) while a flush in it may hold a batch it has already
  swapped out of the buffer (`:413-417`). If the cancel lands during the insert, that batch is neither written nor
  put back, and `runCatchingCancellable` rethrows rather than logs [I: whether Room's insert is cancellable at that
  point was not tested]. Today's behaviour; every shape keeps it unless the owner asks for a non-cancellable write,
  which would be a behaviour change and is not proposed here.
- **Double flushes.** The timer and the 20th point can flush at once. Each swaps the buffer under the mutex, so no point
  is written twice [R, `:252-255`, `:413-417`]; two inserts can run concurrently and land in either order. Every point
  read goes through one query ordered by timestamp (`shared/…/data/local/TrackDao.kt:52`), so the order written does
  not show [R]. B moves the stop flush into the session; it must stay after the cancel, as now.
- **Ordering.** The per-fix order of 1.2 is behaviour: the return watch's off-track window is counted in raw fixes
  before sampling (the service's doc, `:65-71`), and the way home and the recording line take the kept point before it
  is written. A and B keep it in one place; C keeps it in one place too. The launch order of the seven children is
  kept by A by calling the session at the same three positions; B reorders nothing if its warm-ups are launched where
  children 2 and 3 are.
- **One buffer for every recording, today.** `pendingPoints` is a field of the service (`:95`), and the stop's flush
  runs in a coroutine launched after `currentTrackId` and `recordingJob` are cleared (`:383-397`). A start for a new
  track arriving before that coroutine runs would put its first points in the same buffer, and the old stop's flush
  would write them under the old track's id [I: a window of the time it takes `scope.launch` to run; not reproduced].
  A and B hold the buffer per session, and the trial's stop captures the ending session before clearing the field, so
  this window closes. That is a difference from today in a race only; the owner should know it is there. It closes
  for the buffer only: the same window can still end the new recording's service (section 14.1).
- **Logs.** Device checks read logcat by tag. The trial's `RecordingLog` writes under the service's `TAG` with the same
  messages, so `adb logcat -s TrackRecordingService` is unchanged [M for the text, I for the checks that rely on it].
- **The pressure clock on iOS.** `pressureForPoint` compares a reading's stamp with the session's clock. Android uses
  `elapsedRealtimeNanos` for both. Which iOS clock a `CMAltimeter` reading is stamped on, and whether it counts sleep,
  is [U]; a wrong pair drops every pressure as stale, silently, without a test on iOS.
- **Kotlin/Native.** The trial compiles for `commonMain` metadata only; the two iOS targets cannot be built on Linux
  (`shared/build.gradle.kts`, header). Whether coroutines in this shape behave on iOS is the iOS repository's to show.

---

## 5. Recommendation

**Shape A.** It is the smallest move that makes the loop shared, it keeps every order-bearing line at its position
(the seven children, the per-fix order, the stop order, which stays in the service), and it is the shape I could show
unchanged: the 97 existing tests green through it, with a control proving they reach it. It shares what step 1 on iOS
needs (fixes, sampling, pressure, the return watch and the recording line, the flush) and leaves the 15 s watches,
which are step 2's and not in `:shared`, where they are. B can follow A without undoing it, by moving the stop
sequence into the session once an iOS holder has shown which parts of it it needs. C is the better fit only if the iOS
holder must run without coroutines, which nothing in R-1 requires (`:shared` already has `kotlinx-coroutines-core` in
`commonMain`, `shared/build.gradle.kts`).

Two items go with any shape and are the owner's to order: moving `EndAbandonedTracksUseCase` and
`AbandonedTrackSweepOnce` to `:shared` for iOS (section 4), and the new virtual-time tests of section 3, item 2.

---

## 6. What was measured

All in a scratch worktree (`hazel-rs-trial`, detached at 2664a2dcb), never committed. Command:
`./gradlew :app:testDebugUnitTest` with `--tests` for `com.zynergylabs.forager.app.service.*`,
`TrackRecordingSwipeAwayTest`, `BackByAlertDeliveryTest`, `ApproximateReadingNeverDecidesTest`,
`ReturnWatchDottedLineTest`, `WayHomeWatchKeptPointTest`, `TrackRecordingOffTrailTest` (every test class that names
`TrackRecordingService`, except `TrackRecordingViewModelTest` and `AvailabilityViewModelMapLayersTest`, which were not
run), in-process compiler. Counts are read from the JUnit XML.

| Run | Code | Result |
|---|---|---|
| Baseline | 2664a2dcb as is | 19 classes, 97 tests, 0 failures, 0 errors, 0 skipped. BUILD SUCCESSFUL, 1 m 55 s. |
| Trial | Shape A: `RecordingSession.kt` (125 lines) in `shared/…/domain/`, the service using it (475 lines), `RecordingWatches` implementing the listener, plus a 4-case virtual-time test | 20 classes, 101 tests (the 97 and the 4 new), 0 failures, 0 errors. XML written at the run's time. No `e:` lines in the log. |
| Control 1 | Trial with the session's `recordingLineOnKeptPoint` call removed | 2 failures, both this edit's: `TrackRecordingServiceRecordingLineTest` ("the held points are this recording's expected:<…> but was:<null>") and the trial's order case (the list missing `recordingLineOnKeptPoint`). No compile errors. Restored from a saved copy; the call present again after (grep count 2: declaration and call). |
| Control 2 | Trial with the flush interval at 31 s | 2 failures, both timer cases ("nineteen kept points wait for the 30 s timer", "the twentieth … timer is not reset"). The order and guard cases passed, as this edit cannot touch them. No compile errors. Restored from a saved copy; `30_000L` present again. |
| Common | `:shared:compileCommonMainKotlinMetadata` | Successful; the metadata klib holds `RecordingSession` (`26_domain.knm`). |

Control 1 is what makes the baseline-equals-trial result evidence and not a check that could not fail: the real
service's tests reach the shared session.

---

## 7. Disclosures

**Confirmed vs inferred.** Confirmed by reading: everything with a line number in sections 1-4. Confirmed by running:
section 6 only. Inferred: that a sticky-restarted service sits un-foregrounded; that a cancel during an insert loses
the batch; that device checks rely on the log tag; that an iOS termination leaves a "Still recording" row.

**Could not determine.** Whether the CPU sleeps between fixes on Android with no wake lock (the code says the 15 s
timer stalls, RECORD -797, but I did not measure it); which clock iOS pressure readings use; whether the trial compiles
for the iOS targets (not buildable on Linux); `TrackRecordingViewModelTest` and `AvailabilityViewModelMapLayersTest`
against the trial (not run).

**Premises that were wrong.** None in the dispatch's quote of R-1 that I checked: `:192-292` is the loop; flush every
20 points or 30 s at `:554-555`; everything it names is in `:shared` at 2664a2dcb. Two things R-1's sentence does not
say, which the dispatch should know: the loop also feeds three watches that are **not** in `:shared` (sundown, back by,
way home), so "everything the loop needs is now in `:shared`" holds for step 1's part of it, not for the loop as it
stands; and the abandoned-track recovery the dispatch lists is not part of the loop and not in `:shared`.

**Decided beyond scope.** Nothing built on the branch. The trial's shape and interface names (`RecordingFixListener`,
`RecordingLog`, `ElapsedRealtimeClock`) are mine and are offered, not chosen. No test was changed, silenced or loosened.

---

# The build: the owner's answers, the names, and the prediction, written before the build commit

The owner, RECORD -2287, verbatim: **"A: the loop only (Recommended)"**; on the per-session buffer, **"Accept it
(Recommended)"** (with a test the old code fails and the new passes); and with it, **"Virtual-time tests
(Recommended)"** (not the abandoned-track recovery). Base: `origin/pre-main` at 2664a2dcb, fetched again before this
section; it has not moved, so nothing was merged. Everything below was measured on scratch worktrees with the code
the build commit will hold (section 9), not on that commit, which does not exist yet.

## 8. Names, and what the build commit holds

In `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/` (new files, no rename anywhere):

| File | Lines | Its one job |
|---|---|---|
| `RecordingSession.kt` | 190 | the loop: sampler, buffer, barometer reading, the three jobs (`launchBarometer`, `launchFixes`, `launchFlushTimer`), `flush()`, the guard; `FLUSH_BATCH_SIZE` 20 and `FLUSH_INTERVAL_MILLIS` 30 000 now live here |
| `RecordingFixListener.kt` | 37 | the seven per-fix calls, in the session's order |
| `RecordingLog.kt` | 12 | `info` and `warn` |
| `ElapsedRealtimeClock.kt` | 11 | the clock a `PressureReading` is stamped on |

In `:app`: `service/TrackRecordingService.kt` (564 to 496 lines) makes one `RecordingSession` per recording and
launches its three jobs where the code stood (children 1, 4 and 5 of section 1.1; children 2, 3, 6 and 7 unchanged);
its stop takes the ending session, clears the field, and flushes that session after the cancel, as before; its log
lines go through a private `RecordingLog` under its own tag. `service/RecordingWatches.kt` implements
`RecordingFixListener` (`open fun` to `override fun`, the class stays `open` for its test subclasses). Nothing else in
`app/src/main` changes. Two doc comments that name `TrackRecordingService.FLUSH_BATCH_SIZE` historically
(`RecordingKeptTail.kt:23`, `wayhome/WayHomeKeptPoints.kt:13`) are left as they are: they describe why something was
built, at the time.

Tests (all in `:app`'s test tree; `:shared` has none, by its build file's rule):

- **Virtual time, the session alone** (`domain/`): `RecordingSessionRig.kt` (the doubles);
  `RecordingSessionFlushTest` (4: nineteen wait for the 30 s timer; the twentieth writes at once and the timer is not
  reset; a stop's flush after the cancel writes what is left, once; a failed write is logged with its count and not
  retried); `RecordingSessionBarometerTest` (2: a fresh reading on the written point, a stale one not, at exactly 2 s and
  1 ns past it; no barometer said once); `RecordingSessionFixOrderTest` (4: the order for a kept and a dropped fix; an
  evaluation launched only when asked; a throwing watch loses only its call; the permission's end).
- **The race, through the real service** (`service/TrackRecordingServiceStopThenStartTest`, 1): the stop's last write
  is held back by a gated test dispatcher until track B has kept two points; then A must hold its three and B its two.
- **The replay, through the real service** (`service/TrackRecordingServiceReplayTest`, 3; `RecordingReplayWalk.kt`;
  fixture `app/src/test/resources/fixtures/recording-replay/recording-replay.tsv`, 448 lines): a made-up walk of 350
  fixes from seed 20261205 (no coordinates in the fixture), each fix's watch calls in order, each write with its time,
  track and points by index with their pressures, and the stored points. **The fixture was made by the service at
  2664a2dcb**, before the change, and the same test, unchanged, must match it on the change byte for byte.
- `service/RecordingServiceSeams.kt`: the seams both versions share, set by reflection before the start command (the
  service's private `scope`, the container's `locationTracker`, `pressureProvider` and `recordTrackPointsUseCase`), a
  gated test dispatcher, and a repository wrapper that finishes each write before returning, so a write takes no virtual
  time and the rows are the same on every run (two base runs, byte-identical). No production code was added for tests.

One reading the replay made, recorded because it changes what section 4 says about the batch of twenty: **at a fix a
second the 30 s timer always writes first**; HIGH_ACCURACY keeps at most one point in 5 s of fix time, so twenty kept
points inside one 30 s window need fixes delivered faster than their own times advance (a held-back burst). The walk
has such a burst, and the batch of twenty fires in it (write at 106 333 ms, 20 points) [M]. Whether a phone delivers
such bursts is [U].

## 9. What was measured before this commit

Scratch worktrees (`hazel-rs-trial` with the change, `hazel-rs-base` at 2664a2dcb), never committed. Gradle 9.9.3, JDK
from `Android/env.sh`, in-process compiler.

- **The race on the old code: red, for its own reason.** Seams, race and replay copied onto 2664a2dcb, those two classes
  run: 4 tests, 1 failed, no `e:` line: "track A holds its own three points, and none of B's expected:<[1790000010000,
  1790000020000, 1790000030000]> but was:<[…, 1790000110000, 1790000120000]>" (B's two points stored under A). The
  replay's 3 passed on the old code with the committed fixture. On the change: the race passes, the replay's 3 pass.
- **Replay controls** (on the change, each file restored from a copy saved first, `sha256sum -c` OK): one stored
  pressure in the fixture changed to 1000.0: test 1 red, "line 372 differs: committed 'stored 6 1000.0', computed
  'stored 6 1012.6'"; each fix row made to carry its latitude, that output put in the fixture: test 2 red, "coordinates
  found in the committed results … [45.000013, 45.000027, …".
- **The full unit suite with both plants (section 10), on the change:** no `e:` line; 7,700 rows: `testDebugUnitTest`
  7,656 pass, 20 failed, 24 skipped; `testDebugUnitTestOlderSdks` 24 pass. The 20: the 15 plant reds of section 10, by
  name, each with a message its plant produces ("expected:<20> but was:<21>", "…but was:<0>", the order lists), and the
  5 sundown-line tests that fail on this machine only (`NextTurnRightPartSettlesTest` and four `RouteCard…Font20…`
  tests, "precondition: … sundown line … expected:<0> but was:<1>"), which pass in CI as they did for F. Plant file
  restored from its copy, `sha256sum -c` OK, identical to the branch's.
- **Warnings:** both trees compiled with `--rerun-tasks`: `:app`'s and `:shared`'s `w:` lines, sorted, equal except two
  opt-in warnings in the new replay test, fixed (`@OptIn`) before this commit. Not rerun after that fix.
- **E3, the debug APKs:** 27 dex files in both; 46,794 class names to 46,805. Added in `classes2.dex` (which holds
  `:shared`, with `ReturnWatch` and `GeoDistance`), 380 to 395: `ElapsedRealtimeClock`, `RecordingFixListener`,
  `RecordingLog`, `RecordingLog$DefaultImpls`, `RecordingSession` and its 10 inner classes. In `classes22.dex` (the
  service), 1,344 to 1,340: 9 gone (`$flushPendingPoints$1`, `$startRecording$1$1$1`, `$1$4$1` and its `$3`, `$5`,
  `$emit$1`, `$1$5`, `$1$6`, `$1$7`), 5 added (`$ServiceRecordingLog`, `$startRecording$session$2`, `$session$3`,
  `$$ExternalSyntheticLambda0` and `1`). Normalized `dexdump` differs for 14 classes: the service and 10 of its inner
  classes (the remaining `$startRecording$1$1`-`$1$4` are renumbered lambdas), `RecordingWatches`, and the version
  classes `BuildConfig`, `AppUserAgent`, `AvailabilitySettingsUiKt`.
- **`:app` class files:** 15 differ (the service family, `RecordingWatches`, `AppUserAgent`,
  `AvailabilitySettingsUiKt`), 9 gone, 3 added, all in `service/` but the two version classes.
- **`$stable`:** `ReadStable` over `:app`'s debug classes with its runtime classpath and `android.jar` (37.2): 1,118
  classes in both, no load error, **identical line for line** (`TrackRecordingService` and `RecordingWatches` `8` in
  both). The new classes are in `:shared`, which has no Compose compiler. Compose reports were not run: no composable
  and no class with `$stable` changed.
- **Common metadata:** `:shared:compileCommonMainKotlinMetadata` with the four files: successful, no `e:`.

## 10. Mechanism prediction for the build commit's CI

Runs to be started by hand (`workflow_dispatch`): the baseline, 47448225190 on `shared-recording-session-baseline`
(acf21fe12, the design report on 2664a2dcb), already running; the change, on `shared-recording-session`; the plants, on
a throwaway `shared-recording-session-revert`, one commit on the change, never merged; and the race on the old code, on
a throwaway `shared-recording-session-race-base`, one commit on 2664a2dcb adding the seams, the race, the replay and the
fixture, never merged.

1. **Compile.** No ` e: ` line in any job. `:app` and `:shared` Kotlin `w:` lines equal to the baseline's, sorted, job
   for job (build and Street).
2. **E1.** Every baseline row present in the change's run with the same outcome; the only new rows are the 14 new tests
   (10 session, 1 race, 3 replay), all pass, in `testDebugUnitTest`; none in `testDebugUnitTestOlderSdks`. Street the
   same, 14 more.
3. **E2, the plants** (`RecordingSession.kt` only): **P1, the flush rule:** `pendingPoints.size >= FLUSH_BATCH_SIZE`
   becomes `pendingPoints.size > FLUSH_BATCH_SIZE` (a batch of 21). **P2, the per-fix order:** the return watch's raw-fix
   call moves from first to after the way home's. **Reds, exactly 15, in the build job's `testDebugUnitTest` and the
   same in Street's:**
   - P1 (11): `RecordingSessionFlushTest` "the twentieth kept point writes at once, and the timer is not reset by it";
     `TrackRecordingServiceRecordingLineTest` (1); `TrackRecordingServiceSwipeAwayTest` "a start for a different track
     while one is being recorded is dropped with a warning, and every point still goes to the first", "the points the
     service keeps before Return are the path the return is measured against", "with no return under way, the same walk
     away posts no off-track notification"; `TrackRecordingServiceWatchFailureTest` × 4 (return on fix, sundown on fix,
     back by on fix, return on kept point); `TrackRecordingServiceWayHomeNetworkFixTest` (1);
     `TrackRecordingServiceWayHomeNewestPointTest` (1).
   - P2 (3): `RecordingSessionFixOrderTest` "a kept fix goes to the four watches, then its point to the three, and a
     dropped fix to the four only", "a watch that throws loses its own call only, and every point is still written",
     "the permission's end goes to the holder, and keeps no point".
   - Both (1): `TrackRecordingServiceReplayTest` "the committed replay results are exactly what the service computes"
     (line 8 first, P2's order).
   - None in `testDebugUnitTestOlderSdks`.
4. **The race on the old code:** exactly 1 red in `testDebugUnitTest`, `TrackRecordingServiceStopThenStartTest`, with
   B's two points under A; the replay's 3 pass; every other row as the baseline's.
5. **E3:** as section 9: 27 dex files; the 15 `:shared` classes added to the dex holding `:shared`; the service's 9 gone
   and 5 added; no other class name added or gone.
6. **`$stable`:** unchanged, 1,118 classes (measured locally; CI does not measure it).
7. **Verifiers:** both "Verified" lines in build and Street with the baseline's module count (no dependency added); the
   schema-export check unchanged; lint's issues equal to the baseline's; release, route cutter, map style, tile worker
   green.
8. **The metadata and instrumented-test steps:** `:shared:compileCommonMainKotlinMetadata` and
   `:app:assembleDebugAndroidTest` green in the build job.
9. **The pin:** the build commit and `git rev-parse <commit>:shared`, after its run is green.

What this cannot show: the Kotlin/Native compile of the four files (no macOS host); an iOS holder; a phone. The race
test shows the old code's window can be made to lose points to the wrong track under a forced ordering; how often the
real scheduler opens it is [U].

## 11. As built, and the pin

- **Prediction commit:** `365ac5752` (sections 8 to 10, docs only; `git diff --cached --stat`: 1 file). **Build commit:**
  **`10c5a76a562705a7334ebc8d926c00957d5d4b19`** (`git diff --cached --stat`: 15 files, 1,689 insertions, 127
  deletions: the four `:shared` files, the service and `RecordingWatches`, the eight test files and the fixture, as
  section 8 lists). No rename; nothing staged outside that list.
- **For Forager-iOS to pin:** commit **`10c5a76a562705a7334ebc8d926c00957d5d4b19`** (CI run 47450861533, green on
  attempt 1), `git rev-parse 10c5a76a5:shared` = **`8b3478350b2b3b47051fbdf6ec152c0fa7838d93`**. The report commits
  after it change nothing outside `docs/`.
- **Throwaway branches, never merged:** `shared-recording-session-baseline` (acf21fe12), `shared-recording-session-revert`
  (2a5dbb6a3: P1 and P2 on the build commit, two lines of `RecordingSession.kt`), `shared-recording-session-race-base`
  (f3995fb47: the four test files and the fixture of `10c5a76a5`, byte-identical, on 2664a2dcb).
- **A correction to section 9:** it says the normalized `dexdump` differs for "the service and 10 of its inner classes";
  the count is **9** (`$Companion`, `$halt$1`, `$startRecording$1`, `$1$1` to `$1$4`, `$stopRecording$1`,
  `$watchesFor$1`), which with the service, `RecordingWatches` and the three version classes makes the 14 it states. An
  edit to fix it before the prediction commit did not apply (its text was wrapped differently) and the commit went
  ahead; it is corrected here rather than rewritten.

## 12. Evidence, against section 10

### Runs, all `workflow_dispatch` started by hand

- **Baseline, 47448225190**, at acf21fe12. Attempt 1: every job green but lint, which failed before compiling: "Plugin
  [id: 'org.jetbrains.kotlin.android', version: '2.4.21'] was not found" (job 145443041176, a download). Lint alone
  rerun: attempt 2, job 145453207671, success. Read: build 145443040900, Street 145443041166, release 145443041210.
- **Build, 47450861533**, at `10c5a76a5`. **Success on attempt 1**, all 7 jobs. Read: build 145451968264, Street
  145451968628, release 145451968521, lint 145451968574.
- **Plants, 47450864769**, at 2a5dbb6a3. Failure, as planted. Read: build 145451978347, Street 145451978752. Lint failed
  twice on the same plugin download (145451978853, 145464851330); a third attempt was started (145473261307) and its
  result is not in this report. Release, route cutter, map style, tile worker green.
- **The race on the old code, 47450868088**, at f3995fb47. Attempt 1's build job (145451989605) failed in plugin
  resolution, as above; rerun alone, attempt 2 (145464806504) ran the tests and is the one read. Street 145451989649
  read. Lint attempt 1 failed downloading `nativeruntime-dist-compat-1.0.18.jar`; a second attempt (145473272498) was
  started and its result is not in this report.

Scripts (scratch, not committed): `cases.py`, `cmp.py`, `dexdiff.py`, `ReadStable.java`, `logsum.sh`, `rsrun.sh`; logs and
artifacts through `gh`.

### 1. Compile: **held**
No ` e: ` line in any job of the four runs. `:app` and `:shared` Kotlin `w:` lines, sorted, equal job for job between the
baseline and the build: build 1,702 and 1,702, Street 1,675 and 1,675, release 48 and 48, lint 48 and 48 (the
baseline's lint read from its attempt 2). Actionable tasks equal job for job (build 47, 4, 62, 42; Street 47, 42;
release 63; lint 36); no `FROM-CACHE`.

### 2. E1, per-case list: **held**
Baseline 7,710 rows (7,686 `testDebugUnitTest`, 24 `testDebugUnitTestOlderSdks`); build 7,724: every baseline row present
with the same outcome; the only new rows are the 14 of section 10, all `pass`, in `testDebugUnitTest`. Control (row
100 flipped, row 200 deleted): detected. Street "1161 suites: {'tests': 7680, 'failures': 0, …}" to "1166 suites:
{'tests': 7694, 'failures': 0, …}", five classes and fourteen tests more.

### 3. E2, the plants: **held exactly**
Build job: no ` e: ` line; "7700 tests completed, 15 failed, 24 skipped": the 15 of section 10, by name, and nothing
else (against the baseline: 10 baseline rows `pass` to `failure`, 5 new rows `failure`, every other row as the
baseline's). Street: no ` e: ` line, "7670 tests completed, 15 failed", "1166 suites: {'tests': 7694, 'failures': 15,
…}", the same 15. `testDebugUnitTestOlderSdks`: 24 pass.

### 4. The race on the old code: **held**
Build job, attempt 2: no ` e: ` line; "7690 tests completed, 1 failed, 24 skipped": `TrackRecordingServiceStopThenStartTest`,
"track A holds its own three points, and none of B's expected:<[1790000010000, 1790000020000, 1790000030000]> but
was:<[1790000010000, 1790000020000, 1790000030000, 1790000110000, 1790000120000]>". Against the baseline: 4 new rows (the
race, `failure`; the replay's 3, `pass`), every baseline row as before. Street: "1163 suites: {'tests': 7684,
'failures': 1, …}", the same one. So the committed fixture is what the old code computes, in CI too, and the change
computes it as well (E1).

### 5. E3, where the classes are: **held**
The CI debug APKs (`app-debug-apk` of 47448225190 and 47450861533): 27 dex files each; 46,794 class names to 46,805;
the name diff is the local one of section 9, line for line. `RecordingSession` is in `classes2.dex` beside `GeoDistance`
and `ReturnWatch` (`:shared`). Normalized `dexdump` differs for the same 14 classes as locally (section 11's count).

### 6. `$stable`: **held** (local only)
Section 9's measurement: 1,118 classes, identical. CI does not measure it.

### 7. Verifiers: **held**
"Verified: credits/software.json covers all 198 modules on releaseRuntimeClasspath, and reproduces all 2 NOTICE files
they carry." and "Verified: no test-only class or manifest entry in app-debug.apk." in build and Street of both runs;
"Verified: app/schemas/ is exactly what the build exported." in both builds. Lint reports (`lint-reports`): 15 issues
each, identical by id, severity, message, file and line. Release, Street, route cutter, map style, tile worker green.

### 8. The metadata and instrumented-test steps: **held**
`:shared:compileCommonMainKotlinMetadata` and `:app:assembleDebugAndroidTest` BUILD SUCCESSFUL in the build job of both
runs (metadata 4 s and 3 s; instrumented tests 14 s and 12 s).

### Predictions scored
Every item of section 10 held as written, the plants' 15 reds exactly, in both jobs, and the race's one red on the old
code. Not predicted: four outside download failures (two lint jobs on the plants' run, the race run's first build and
lint), each rerun or recorded above; and the miscount of section 9, corrected in section 11.

## 13. Disclosures for sections 8 to 12

**Confirmed vs inferred.** Confirmed by running: everything in sections 9 and 12 with a run, job or file named.
Inferred: that the race the test forces is reachable on a phone (it needs the stop's write to wait behind a whole
start and a fix; the test makes it wait, nothing in production does) [I]; that the compose reports would show no change,
since no `$stable` value changed and no composable was touched (not run).

**Could not determine.** The two lint reruns started last (145473261307, 145473272498); whether a phone ever delivers
the held-back bursts that alone reach the batch of twenty (section 8); the Kotlin/Native compile of the four files (no
macOS host).

**Premises that were wrong.** Section 4's "the timer and the 20th point can flush at once" holds in code, but at a fix a
second the timer always writes first (section 8); and section 9's count of changed inner classes (section 11). The
planner's message asked for "plants in the flush rule and the per-fix order": both were planted as one commit, as the
earlier pieces did, so the replay's one red is shared between them.

**Decided beyond scope.** The names (`RecordingSession`, `RecordingFixListener`, `RecordingLog`, `ElapsedRealtimeClock`),
stated before the build. The seams' reflection into the service's private `scope` and three container fields, chosen
because they exist in the same form before and after, so one test file runs against both; and the repository wrapper
that finishes each write before returning (without it, the first base run wrote at 73,518 ms where the timer is due
at 60,000, because a write's completion arrived at a virtual time set by real thread timing; I did not run the
unfixed harness twice to see two runs differ, so "nondeterministic" is [I]). The new tests call `onStartCommand` with the
intent rather than the deprecated `ServiceController.withIntent`, so they add no warning. The two historical doc
references to `TrackRecordingService.FLUSH_BATCH_SIZE` left as written. No test was changed, silenced or loosened.

**Addendum (after section 13 was pushed).** The two lint reruns finished: plants' run, job 145473261307, **success**;
the race on the old code, job 145473272498, **success**. Both runs are now green everywhere but the planted and the
predicted reds. Section 13's "could not determine" for them is closed. One sentence of section 13 is reworded: the
replay's harness was seen to depend on thread timing from one run (a write at 73,518 ms), not from two runs differing.

## 14. After the review (RECORD -2290)

The review is `docs/audits/2026-12-04-shared-recording-session-review.md` on `review-recording-session` (a9a7d5c05). The
owner, verbatim: **"Fix S2, note S1, merge (Recommended)"**.

### 14.1 S1, noted: the race is closed for the buffer only

The stop-then-start race of section 4 is closed for the buffer only. The stop's coroutine still ends with an
unconditional `stopSelf()` (`TrackRecordingService.kt:345`), so a late stop from recording A, running after recording B
has started, can end the service under B: on a phone `stopSelf()` would run `onDestroy`, which cancels B's job and the
service's scope [I]. This is old behaviour, unchanged by this piece. Robolectric cannot show it, because it records
`stopSelf` without running `onDestroy`, so `TrackRecordingServiceStopThenStartTest` passes whether or not it happens.
Guarding `stopSelf` (call it only if no new recording has begun) is a later piece, and a decision of its own.

### 14.2 S2, fixed: three tests

Tests only; no production file changed, and `git rev-parse HEAD:shared` is still
**`8b3478350b2b3b47051fbdf6ec152c0fa7838d93`**, so the pin of section 11 holds for the `:shared` tree. Each uses `runTest`
and virtual time; none waits in real time.

- **(a)** `RecordingSessionFixOrderTest`, "a cancellation thrown by a watch is not swallowed by the guard, the collector
  ends, and nothing is logged": the return watch's raw-fix call throws a `CancellationException`; the fix collector ends
  cancelled, no later call is made on that fix or the next, no warning is logged, and no point is written. Pins the
  rethrow at `RecordingSession.kt:175`.
- **(b)** `RecordingSessionFixOrderTest`, "a kept point reaches the three watches before it is in the buffer": inside
  each of the three kept-point calls the test runs the session's own `flush()`; it writes nothing in all three, and the
  timer then writes the point. A point already buffered would have been written by that flush. The existing order test
  sees calls only, which is why it did not pin this.
- **(c)** `RecordingSessionFlushTest`, "a stop during a batch write in flight cancels that write, and the stop's flush
  does not write the batch again": twenty kept points start a batch write that is held; the test then stops as the
  service does (cancel the job, then `flush()` from outside it). Today's behaviour, asserted and not changed: the held
  write is cancelled and its twenty points are not stored, not put back, and not logged as a failed write; the stop's
  flush finds the buffer empty and begins no second write. This measures section 4's "A cancelled write" for a write
  that can be cancelled while it waits, as the test's is. Whether Room's insert can be cancelled once begun is still
  [I]; if it cannot, the batch would be stored once.

The test rig (`RecordingSessionRig.kt`) gains three inputs for these: a listener call that throws a cancellation, a
hook run inside each listener call, and a gate that holds a write.

**Counts.** The three session test classes go from 10 tests to 13 (barometer 2, fix order 4 to 6, flush 4 to 5); the
new tests of this piece go from 14 to 17.

### 14.3 Plants, one per test

Throwaway branch `shared-recording-session-s2-revert`, never merged: three commits on the tests' commit, one plant
each, all in `RecordingSession.kt`.

- **P3** deletes the guard's `catch (e: CancellationException) { throw e }`, so the cancellation is caught as an
  `Exception` and logged. Reddens (a) only: "the fix collector ends cancelled".
- **P4** moves the buffer's add and the batch's flush from after the three kept-point calls to before them. Reddens (b)
  only: "nothing buffered yet during any of the three expected:<{returnOnKeptPoint=0, …".
- **P5** makes `flush()` copy the buffer, write, and only then remove what it wrote. Reddens (c) only: "no second write
  begun: the stop's flush found the buffer empty expected:<[20]> but was:<[20, 20]>".

Per plant, measured by a local run of the three session test classes with that plant alone (each build log read: no
compile error; the plant file restored from a saved copy and compared byte for byte before the next): each plant
turned exactly its own test red, and the other twelve passed. Locally, without plants, all 13 pass.

### 14.4 CI

Both `workflow_dispatch`, started by hand; each run's `headSha` checked against the pushed commit; no ` e: ` line in
any job log read.

- **The tests, 47460756701**, at `f7f670fd2`: **success on attempt 1**, all seven jobs (the debug-only-sources job
  skipped by design). Street job 145485442264: "1166 suites: {'tests': 7697, 'failures': 0, …}", three more than the
  build's 7694 (section 12.2). Build job 145485442546: BUILD SUCCESSFUL.
- **The plants, 47460753659**, at `55cba6ee2` (P3, P4, P5 together): failure, as planted. Build job 145485432861:
  "7703 tests completed, 3 failed, 24 skipped"; Street job 145485432585: "7673 tests completed, 3 failed" and "1166
  suites: {'tests': 7697, 'failures': 3, …}". In both, the three reds are (a), (b) and (c) by name, and nothing else.
  Release, lint, route cutter, map style and tile worker green.

With all three plants together CI shows the same three reds the local runs showed one plant at a time, and no other
test in the suite turns red. Which plant reddens which test is measured, not read (compare N1 of the review), but only
over the three session classes: each plant alone was not run against the whole suite.

