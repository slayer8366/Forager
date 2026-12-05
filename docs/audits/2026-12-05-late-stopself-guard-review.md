# Review: the late stopSelf() guard (`recording-late-stop-guard`)

Independent review of `recording-late-stop-guard` (head 7f10fe1fe; guard d13337bf0) against `pre-main` (2e4199692).
Inputs read: dispatch `prompts/preserved/2026-12-05-02-late-stopself-guard.md` (on `records-after-173`), RECORD -2290
and -2292, the branch's report `docs/audits/2026-12-05-late-stopself-guard.md`, the diff, and the CI runs named.
Marks: [R] read in code or logs, [D] Android documentation or framework source as fetched, [M] from memory, not
verified here, [U] unknown. Nothing was run on a device.

## Verdict

No blocking finding. The guard does what it claims for the race it names. One Should-fix: the sibling halt path has the
same shape and was left unguarded on purpose. Two Notes on the tests, two on pre-existing behaviour.

## 1. The guard against `stopSelfResult` semantics

**What I read.** developer.android.com `Service`: `stopSelfResult(int)` "Stop the service if the most recent time it
was started was `startId`"; `stopSelf(int)` "Old version of `stopSelfResult` that doesn't return a result" [D]. The
page excerpt I got did not include the long method descriptions, so I also read the framework source of `Service.java`
(AOSP, main): `stopSelfResult` calls `mActivityManager.stopServiceToken(component, mToken, startId)`, and its Javadoc
says it returns true "if the startId matches the last start request" [D]. That the activity manager compares against
the id handed out at request time, so that a queued, undelivered start already counts, is [M] (my memory of
`ActiveServices.stopServiceTokenLocked`: it compares `r.getLastStartId()`, which is advanced when the start is
requested, not when delivered). The branch's report says the same, also from memory. The queued case therefore
rests on [M] for both of us; only a device shows it.

Code evidence:
- `TrackRecordingService.kt:106` `@Volatile private var latestStartId = 0`; `:122` set first in `onStartCommand`;
  `:345` captured in `stopRecording` on the calling thread before `scope.launch` (`:346`); `:357` `stopSelfResult(stopStartId)` [R].

Scenarios:
- **A stops, B starts (delivered) before A's coroutine ends.** A captured N; B's `onStartCommand` sets N+1 (`:122`);
  `stopSelfResult(N)` is declined [D, by the documented rule]. Correct. B's own stop captures its own latest. [R]
- **B's start queued, not yet delivered.** Handled only by the platform's own bookkeeping ([M], above); nothing in the
  service could see it. This is the case the id approach exists for, and the one the tests cannot show.
- **Ordinary stop, no later start.** Captured id is the latest, so it is honoured. [R/D]
- **Repeated stops.** The second `ACTION_STOP` finds `currentTrackId == null` and takes the `else` branch,
  `stopSelf()` at `:362`, immediately, unguarded. Fine for stopping. See N3.
- **START_STICKY / redelivery.** `onStartCommand` returns `START_STICKY` (`:159`). After a process kill the system
  restarts the service with a null intent and a fresh start id [D: START_STICKY "leave it in the started state but
  don't retain this delivered intent"]; the new process's `latestStartId` is set by that command (`:122`), so a later
  stop captures a real id. `START_FLAG_REDELIVERY` does not apply (not `START_REDELIVER_INTENT`) [D]. The field's 0
  default is never captured by a stop, since every stop is reached after a command [R: callers below]. A null-intent
  sticky restart records nothing and nothing stops it; that is old behaviour and unchanged (N4).
- **Does the service now fail to stop when it should?** After a stop captures N, the service stays up only if a
  command with id > N arrives that neither starts a recording, nor stops, nor halts. Walked through `onStartCommand`
  (`:121-159`): a valid start records; a start refused halts (stops); a duplicate start for the current track is a
  no-op but then a recording runs; `ACTION_STOP` stops (`:362`); a back-by action with nothing recording stops
  (`:277`). Left: an `ACTION_START` with no track id, or an unknown/null action. The app's callers send neither:
  `MainActivity.kt:474` (start, always with a track id) and `:482` (stop), `AndroidAlertDelivery.kt:459,464` (back-by) [R].
  So I find no path in the app's own sends where GPS or the foreground notification is left on. This agrees with
  the report's 1.2.
- **Callers of `stopRecording`:** `ACTION_STOP` (`:156`) and `onPermissionDenied` (`:206`), which runs on a
  collector thread, not in a command; there the volatile read gives the latest delivered id, which is right [R].
  `stopForeground` is never called; the notification goes with the service [R: grep].
- **Every `stopSelf` path:** `:277` (back-by, immediate), `:307` (halt, late, unguarded), `:357` (guarded), `:362`
  (nothing recording, immediate) [R].

## 2. The halt path (`:307`, `:299` on pre-main)

Same shape: `halt` launches a coroutine that writes the track's end and then calls `stopSelf()` unconditionally
(`:297-308`). Callers: no location permission (`:143`) and foreground start refused (`:183`) [R]. Race: start 1 refused,
a start 2 delivered and accepted before halt 1's write finishes, then halt 1's `stopSelf()` ends the service under
recording 2. Of the two causes, the foreground-refused one is the more plausible (a start from the background refused,
the app brought forward and the start repeated), though the window is one database write; the permission case needs a
grant inside that window. Likelihood low, consequence the same as the guarded bug (service destroyed, GPS and
notification gone, watches ended), and the fix is the same two lines: capture `latestStartId` in `halt` and use
`stopSelfResult`. **Rated S1.** The report discloses it (1.1, 2.1); the dispatch's subject was "an ended
recording", so leaving it is within scope, but nothing is gained by leaving it. Owner to rule.

## 3. Tests and CI

- **Race base red, run 47472893538 at 1c00167e5:** I downloaded `unit-test-report`: "expected:<2> but was:<0>" for the
  first case, in the class's `TEST-…LateStopTest.xml`; the job log shows the failure at
  `TrackRecordingServiceLateStopTest.kt:79` (the `assertEquals` on `stopSelfResultId`), "7705 tests completed, 1
  failed" [R]. The branch is the test on today's code. Claim holds.
- **Plant red, run 47472999560 at 03dfe2001:** the same case, "expected:<2> but was:<3>" [R]; the plant reads
  `latestStartId` inside the coroutine, so it names B's id. Claim holds, and it shows the capture-at-stop (`:345`) is
  load-bearing. The build job and the "Street deleted" job both failed on that one test (jobs 145525788561, ...539).
- **What these prove and do not.** The test asserts the id given to `stopSelfResult`, not that a service stayed
  alive: Robolectric marks `isStoppedBySelf` for `stopSelf()` and `stopSelfResult()` alike and runs no `onDestroy`
  (test header and report 1.3; the shadow's recording of the id is why the test works) [R]. So "red on today's code"
  shows today's code asks without an id, not that B was observed stopped. The inference from id to platform
  behaviour is the documented rule above. Honest in the report; recorded here as a limit.
- **"Ordinary stop accepts 0 or 2" (N1).** It is a real check against over-guarding (an older id such as 1 would leak
  the service: it would fail) and against a service that never asks to stop. But accepting 0 means it also passes with
  the guard removed, so it cannot catch a revert, and with the guard in place only 2 is correct. Tightening to `== 2`
  costs nothing now that the guard exists, and would make it a regression test too. Not blocking.
- **First test's slack (N2).** It passes for any id below B's 3, e.g. 1; it expects exactly 2, so it does pin A's stop
  id. Fine. Its `finally` sends a stop with id 99 and swallows failures (`runCatching`); acceptable cleanup.
- **Head run 47478554859 at 7f10fe1fe:** `headSha` matches; attempt 4; all seven jobs success, debug-only job skipped by
  design. Attempts 1-3 failed only in "Android lint (debug)": attempt 1 `UnknownPluginException` for the Kotlin
  Android plugin (job 145543732714), attempt 3 `Could not resolve all files for configuration
  ':app:debugUnitTestRuntimeClasspath'` (job 145552594054); attempt 2 (145551627913) I did not read to its cause
  [U]. All look like dependency-download failures, consistent with the report's "outside" claim, but this review did not
  check attempt 2's cause. The code between guard and head is a report-only commit (`git diff d13337bf0 7f10fe1fe
  --stat`: one docs file), so the head run adds nothing about code.
- **Guard run 47472895757 at d13337bf0:** success, all jobs but the skipped one; the Street job's log reads "1167
  suites: {'tests': 7699, 'failures': 0, …}", as reported [R].
- I did not run the tests locally.

## 4. No other behaviour change; `:shared`

`git diff origin/pre-main...HEAD --stat`: `TrackRecordingService.kt` (16 insertions, 2 deletions), the new test, the
report. Production diff read in full: the field, the assignment at `:122`, the capture, the `stopSelfResult` with an
info log, and a doc-comment edit [R]. No other behaviour. `:shared`: `git rev-parse HEAD:shared` and
`origin/pre-main:shared` are both 8b3478350b2b3b47051fbdf6ec152c0fa7838d93 [R].

## Findings

**Blocking:** none.

**Should-fix**
- **S1.** `halt`'s late `stopSelf()` (`TrackRecordingService.kt:307`) has the same race as the one guarded. Low likelihood,
  same consequence, two-line fix. Either do it on this branch or record it as accepted.

**Notes**
- **N1.** Tighten the ordinary-stop test from "0 or 2" to exactly 2 (`TrackRecordingServiceLateStopTest.kt`, the
  `assertTrue` near the end of the second case), so it fails if the guard is reverted.
- **N2.** The queued-not-yet-delivered case, the guard's main advantage over a state check, rests on the framework's
  bookkeeping [M] and is untestable under Robolectric. Device-only; the report says so.
- **N3.** Old behaviour, unchanged: a second `ACTION_STOP` while a stop's end write is in flight takes the `:362`
  `stopSelf()` and destroys the service, whose `onDestroy` cancels the scope (`:170-172`), and with it the in-flight end
  write. Reachable by the shade's Stop plus the screen's stop only if both land inside the write window. Not
  introduced here.
- **N4.** Old behaviour, unchanged: a START_STICKY restart with a null intent leaves a service that nothing stops.
- **N5.** Attempt 2 of the head run's lint failure was not read to its cause (see section 3).

## For the owner to rule on
1. S1: guard the halt path now (same branch), or leave it as a recorded known case.
2. Whether a phone check is wanted for "a start queued but undelivered is kept" before merge; it is the one claim no CI
   run can reach.
