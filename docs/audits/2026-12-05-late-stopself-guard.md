# A late stopSelf() from an ended recording must not end the next one

Dispatch 2026-12-05-02 (`prompts/preserved/2026-12-05-02-late-stopself-guard.md` on `records-after-173`, 28e0c6525).
Intent: RECORD -2290, -2292. The owner's words, verbatim: on the shared session's review, **"Fix S2, note S1, merge
(Recommended)"** (RECORD -2290); asked what runs next, **"Guard the late stopSelf()"** (RECORD -2292). Coder: Hazel
Cairnwright. Base: `origin/pre-main` at 2e4199692 (fetched 2026-12-05; the dispatch names the same commit). Branch:
`recording-late-stop-guard`.

Marks: [R] read in code at 2e4199692, [D] from the Android reference documentation, [I] inferred, [U] unknown.

## 1. Before building

### 1.1 Who calls stopSelf, and stopForeground

`git grep` over `app/src/main` and `shared/src` at 2e4199692: four calls of `stopSelf()`, all in
`service/TrackRecordingService.kt`, and **no call of `stopForeground`** anywhere; the foreground notification goes with
the service [R].

| Line | Path | When it runs | Late? |
|---|---|---|---|
| `:269` | `onBackByAction`, no recording running and no job | at once, inside `onStartCommand` | no |
| `:299` | `halt` (a start refused: no permission, or the foreground start refused) | after `endTrackUseCase`, in a coroutine on `scope` | **yes** |
| `:345` | `stopRecording` with a recording | after the session's last flush, `endTrackUseCase` and the end's report, in a coroutine on `scope` | **yes** |
| `:348` | `stopRecording` with nothing recording | at once | no |

`stopRecording` is reached from `ACTION_STOP` in `onStartCommand` (`:148`) and from the session's
`onPermissionDenied` (`:195-199`), which runs inside the fix collector on `Dispatchers.Default`, not inside a command
[R].

**The window (S1 of the review).** `:345` runs after writes that take real time. If `ACTION_START` for B arrives in
between, `onStartCommand` sees `recordingJob == null` (cleared at `:321`) and starts B; A's coroutine then calls
`stopSelf()` and the service stops under B, its `onDestroy` (`:154-166`) ending every watch and cancelling B's job and
the scope [I: the order is forced in a test; how often a phone opens it is U]. Robolectric records `stopSelf` and runs
no `onDestroy`, so today's `TrackRecordingServiceStopThenStartTest` passes with the window open.

**`:299` has the same shape** (a refused start's `stopSelf()` after a write), for a start refused and a second start
arriving before that write ends. It is not "an ended recording", the dispatch's subject, and I leave it as it is; it is
named here for the owner [R for the shape, I for reachability: two starts in quick succession, the first refused].

### 1.2 The candidate guards

1. **`stopSelfResult(startId)`**, with the start id of the latest command the service had received when the stop
   began. Android stops the service only "if the most recent time it was started was startId", and the method exists
   to "safely avoid stopping if there is a start request from a client that you haven't yet seen in onStartCommand";
   otherwise it returns `false` and the service keeps running [D: `Service.stopSelfResult`, quoted from memory of the
   reference, not fetched in this session]. API level 1, so every level the app supports (minSdk 26, target 37,
   `app/build.gradle.kts:265-266`) [D]. So it also covers a start the system has queued but not yet delivered, which
   nothing inside the service can see [D; the framework's internals not read].
2. **A generation, or state, check**: the stop's coroutine calls `stopSelf()` only if no recording has begun since
   (say, `recordingJob == null`, or a counter bumped at each start unchanged), read on the main thread. It sees only
   starts already delivered: a start queued in the system when the check runs is lost with the service, as today
   [I]. It also needs a hop to the main thread, which the stop's coroutine does not make today.
3. **Both**: the check, then `stopSelfResult`. Closes the delivered and the queued case, but two mechanisms where one
   suffices.
4. **`stopSelf(startId)`**: the same id rule as 1 without the result [D]; 1 is chosen only because its result can be
   logged.

**Pick: 1, `stopSelfResult` with the id captured when the stop begins.** It is the platform's own answer to this
race, it covers the case the check cannot see, it is one line at `:345` plus one `@Volatile` field written at the top
of `onStartCommand`, and nothing else changes: the ordinary stop's id is still the latest, so it stops as before. The
id is captured in `stopRecording`, not in the late coroutine (reading it late would name B's start and stop B), and
from the latest command rather than from `ACTION_STOP`'s own id, because the permission-denied stop has no command of
its own.

**What it costs.** A command that arrives after the stop and neither starts a recording nor stops the service would
leave it running, in the foreground, with nothing recording. Reading `onStartCommand`: a second `ACTION_STOP` stops
at `:348`; a back-by action with nothing running stops at `:269`; a start for any track starts a recording or is
halted (which stops). Only a malformed intent (an `ACTION_START` with no track, an unknown action) is left [R], and none is
sent by the app's own callers (`MainActivity.kt:460-482`, `alert/AndroidAlertDelivery.kt:479`) [R]. When the guard
declines, it is logged.

### 1.3 The test that is red today

A new class, `service/TrackRecordingServiceLateStopTest`, through the real entry point (`onStartCommand`) and the same
seams as the race test (`RecordingServiceSeams`, `GatedTestDispatcher`):

- **"a stop whose last write ends after the next start does not stop the service under it"**: start A (start id 1),
  keep three points, stop A (2) with its coroutine held, start B (3), keep B's points, release A's coroutine, wait for
  A's end and its stop request. Robolectric's `ShadowService` sets `isStoppedBySelf` for `stopSelf()` and for
  `stopSelfResult(id)` alike and runs no `onDestroy`, but records the id given to `stopSelfResult`
  (`getStopSelfResultId`, 0 when none) [R: `shadows-framework` 4.16.1, `javap`]. So the test asserts what the
  platform is asked: the late stop names start id 2, older than B's 3, which Android refuses; and B is still
  collecting. **Predicted on today's code: red**, `stopSelf()` with no id, so the recorded id is 0, not 2.
- **"an ordinary stop still stops the service"**: start (1), keep a point, stop (2): the track is ended, and the service
  is asked to stop, either unconditionally or by start id 2, the latest, which Android honours. **Predicted: green
  today and after.**

What only a phone can show: that `onDestroy` really runs on today's code in this window, and does not with the guard;
that a queued, undelivered start is kept [I from D].

### 1.4 Evidence planned

The test on today's code, pushed as `recording-late-stop-guard-race-base` (the test file only, on 2e4199692): 1 red,
the first case, for the id. The guard on this branch: CI green. A planted control on `recording-late-stop-guard-revert`:
the id read inside the late coroutine instead of at the stop, predicted red on the first case with id 3 (B's) where 2
is expected. No change to `:shared` is needed.
