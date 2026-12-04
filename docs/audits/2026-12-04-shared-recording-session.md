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
  this window closes. That is a difference from today in a race only; the owner should know it is there.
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
