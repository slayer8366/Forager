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

## 2. As built, and the evidence

### 2.1 Commits (branch `recording-late-stop-guard`)

- `b1d8d3774`: section 1, before any code (`git diff --cached --stat`: this file only).
- `aea48e120`: the test, `service/TrackRecordingServiceLateStopTest.kt` (2 cases).
- `dd10dc2a8`: one line in that test: a `seams.pump()` after B's third fix, so it reaches the collector before B's stop.
  The first local run with the guard in place failed there ("track B holds its own three points … but was" two),
  a wait the test lacked, not behaviour; the race-base was rebuilt with the corrected test (below).
- `d13337bf0`: the guard, `TrackRecordingService.kt` only (16 insertions, 2 deletions): a `@Volatile latestStartId`
  set first in `onStartCommand`; `stopRecording` captures it before launching its coroutine, which ends with
  `stopSelfResult(stopStartId)` and logs (info) when Android declines; the shade-stop doc comment updated to say so.
  `:shared` untouched: `git rev-parse HEAD:shared` is the same as on 2e4199692.

The halt path (`:299` at 2e4199692) is unchanged, as section 1.1 says.

### 2.2 Throwaway branches, never merged

- `recording-late-stop-guard-race-base` at `1c00167e5`: 2e4199692 plus the test file exactly as on `dd10dc2a8`
  (`git diff --stat 2e4199692`: that one file). Its first commit, `f0eee4a30`, carried the test before `dd10dc2a8`;
  its run (47472691235) was cancelled and is not cited.
- `recording-late-stop-guard-revert` at `03dfe2001`: `d13337bf0` with one plant, `stopSelfResult(latestStartId)`
  read inside the coroutine instead of the captured id (1 line).

### 2.3 Runs (all `workflow_dispatch`; each run's `headSha` checked; no ` e: file` line in any job read)

- **Guard, 47472895757, at `d13337bf0`: success**, all seven jobs (the debug-only-sources job skipped by design).
  Street job 145525446257: "1167 suites: {'tests': 7699, 'failures': 0, …}", one class and two tests more than
  `shared-recording-session`'s last run (1166, 7697). Build job 145525445981: BUILD SUCCESSFUL.
- **Race base, 47472893538, at `1c00167e5`: failure, as predicted.** Build job 145525518771: "7705 tests completed,
  1 failed"; Street 145525518791: "7675 tests completed, 1 failed", "1167 suites: {'tests': 7699, 'failures': 1, …}".
  The one red is the first case, and its JUnit message (`unit-test-report`) is "A's late stop asks by its own start id,
  2, … expected:<2> but was:<0>": today's late stop calls `stopSelf()` with no id. The ordinary-stop case passes on
  today's code, as predicted.
- **Plant, 47472999560, at `03dfe2001`: failure, as predicted.** Build 145525788561: "7705 tests completed, 1
  failed"; Street 145525788539: "7675 tests completed, 1 failed", the same case, message "… expected:<2> but was:<3>":
  the id read late is B's. Attempt 1's release job (145525788633) failed before compiling ("Plugin [id:
  'com.google.devtools.ksp', version: '2.3.12'] was not found"), an outside download; the failed jobs were rerun:
  release 145535776782 **success**; Street 145535777008 the same one red again; build 145535777121 failed on a Maven 429
  for `nativeruntime-dist-compat-1.0.18.jar` before running tests, so attempt 1's build job is the one cited. Lint,
  route cutter, map style and tile worker green.

Locally (each build log read for compile errors; the plant made on a saved copy and restored from it, compared byte for
byte): the 52 tests of `com.zynergylabs.forager.app.service.*` pass with the guard; with the plant, 1 fails, the same
case, "but was:<3>"; on today's code the new class has 1 of 2 red, "but was:<0>".

### 2.4 What only a phone can show

That on today's code this window really ends the service under B (`onDestroy` runs and B's notification and GPS go),
and that with the guard Android answers `false` and B keeps recording, including for a start still queued in the
system. Robolectric neither runs `onDestroy` on `stopSelf` nor compares start ids (section 1.3). How often a phone
opens the window at all is [U]: it needs a start within the stop's last write and the track's end.

### 2.5 Disclosures

**Confirmed vs inferred.** Confirmed by running: the runs and local results above. Inferred: what Android does with the
id (from the reference documentation, quoted from memory); that the malformed-intent case of 1.2 is the only way the
guard can leave the service running with nothing recorded. **Premises that were wrong.** None in the dispatch:
`:345` is the unconditional `stopSelf()` it names. **Decided beyond scope.** The info log when Android declines; the
halt path left alone and named instead.

## 3. After the review (RECORD -2294), before building

The review is `docs/audits/2026-12-05-late-stopself-guard-review.md` on `review-late-stop-guard` (392b1c5e5): no
blocking finding. The owner, verbatim: **"Guard halt too, tighten N1, merge (Recommended)"**, and for the queued start
the review's N2 left to a device, **"At the promotion phone check (Recommended)"**.

### 3.1 S1: the halt path gets the same guard

`halt` (`TrackRecordingService.kt:297-308` at 7f10fe1fe) reports the halt, then in a coroutine ends the track and calls
`stopSelf()` unconditionally; it is reached from `onStartCommand` only, for a start refused for want of location
permission (`:143`) or refused a foreground start (`:183`) [R]. A start delivered and accepted before that write ends
would have the service stopped under it, as section 1.1 says. The change mirrors section 2.1's: `halt` captures
`latestStartId` before its launch (the refused command's own id, set at `:122`) and ends with
`stopSelfResult(capturedId)`, logging (info) when Android declines. Nothing else in `halt` moves.

**The test, red on the current head.** A third case in `TrackRecordingServiceLateStopTest`, through `onStartCommand`:
start 1 for track C with the location permission denied, so it halts, with the halt's coroutine held by the seams'
dispatcher; the permission granted; start 2 for track D, which records; the halt's coroutine released. Asserted: the
halt's stop request names start id 1, older than D's 2, so Android refuses it; and D's own stop (3) names 3.
**Predicted on 7f10fe1fe: red,** "expected:<1> but was:<0>" (`stopSelf()`, no id). Pushed as
`recording-late-stop-guard-halt-base` (the current head plus the test only) to show it red in CI.

**The plant,** on a throwaway `recording-late-stop-guard-halt-revert`: `halt` reads `latestStartId` inside its
coroutine instead of capturing it. **Predicted: red** on the new case only, "expected:<1> but was:<2>" (D's id).

### 3.2 N1: the ordinary stop asserts exactly the latest id

The ordinary-stop case's "0 or 2" becomes exactly 2, so it also fails if the guard is reverted. Predicted: green on the
guard; on 7f10fe1fe's code it would be green already (the guard is there), and on the race base it would be red.

### 3.3 Not in this piece

N2 (the queued, undelivered start) goes to the promotion phone check, as the owner chose. N3 (a second Stop during the
end write, old behaviour) and N4 (a sticky restart with no intent, old behaviour) are unchanged. N5: the head run's
attempt 2 lint failure (job 145551627913) was "Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21'] was not
found", read from its log; attempt 3's was a Maven 429 for `nativeruntime-dist-compat-1.0.18.jar`.

### 3.4 As built, and the evidence

- `75da00f39`: sections 3.1 to 3.3, before any code (this file only).
- `6f0e1c447`: the test (`TrackRecordingServiceLateStopTest.kt`, +49 −4): the halt case, and N1, the ordinary stop now
  `assertEquals(2, …)`. Pushed as is to `recording-late-stop-guard-halt-base`: the current head then, plus the test.
- `4a979febd`: the halt's guard, `TrackRecordingService.kt` only (8 insertions, 2 deletions): `haltStartId` captured
  before the launch, `stopSelfResult(haltStartId)` with an info log when declined, the doc comment extended.
  `:shared` untouched (`8b3478350b2b3b47051fbdf6ec152c0fa7838d93`).
- `recording-late-stop-guard-halt-revert` at `1fdbc7e21` (throwaway): `4a979febd` with `stopSelfResult(latestStartId)`
  in `halt`, 1 line.

Runs (`workflow_dispatch`; `headSha` checked; no ` e: file` line in any job read):

- **Halt base, 47483500060, at `6f0e1c447`: failure, as predicted.** Attempt 1's build job (145559659585) failed on a
  Maven 429 before testing; Street 145559659869: "7676 tests completed, 1 failed", "1167 suites: {'tests': 7700,
  'failures': 1, …}". Attempt 2: build 145568886846 "7706 tests completed, 1 failed"; Street 145568886609 failed again.
  The one red is the halt case, JUnit message "… expected:<1> but was:<0>". Release, lint, route cutter, map style,
  tile worker green.
- **Plant, 47483662744, at `1fdbc7e21`: failure, as predicted.** Attempt 1's build job (145560191747) failed on the same
  429; Street 145560191782 "7676 tests completed, 1 failed", the halt case. Attempt 2: build 145569635863 "7706 tests
  completed, 1 failed", message "… expected:<1> but was:<2>". Other jobs green.
- **Guard, 47483665163, at `4a979febd`:** build 145568146112 and Street 145560200240 ("1167 suites: {'tests': 7700,
  'failures': 0, …}") **success**. Lint and release failed on attempt 1 with "Plugin [id: 'org.jetbrains.kotlin.android',
  version: '2.4.21'] was not found"; on attempt 2 release succeeded (145568117302) and lint failed on a Maven 429
  (145568117554). Not rerun again: the head run after this commit is the one cited for green.

Locally (build logs read; the plant made and restored from a saved copy, compared byte for byte): on `6f0e1c447`
the class is 3 tests, 1 red, "but was:<0>"; with the guard, the 53 tests of `com.zynergylabs.forager.app.service.*`
pass; with the plant, 1 fails, the halt case, "but was:<2>".

Counts: the class goes from 2 tests to 3; the suite from 7699 to 7700 (Street job).
