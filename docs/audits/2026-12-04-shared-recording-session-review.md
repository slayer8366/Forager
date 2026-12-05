# Review: the shared recording session (branch `shared-recording-session`)

Reviewed: head 76594caeb (code commit 10c5a76a5) against `pre-main` 2664a2dcb. Read: the design and as-built report
(`docs/audits/2026-12-04-shared-recording-session.md`), the diff of the service and `RecordingWatches`, the four
`:shared` files, the new tests, the two throwaway branches, and the CI jobs of runs 47450861533, 47450864769 and
47450868088 (job logs read through `gh api`). Gradle was not run here: every test result below is read from CI, and
anything inferred from code alone is marked **[unverified]**. Kotlin/Native was not compiled by anyone (the report says so).

**Verdict: no blocking findings.** The move is faithful. Two should-fix items, one of them about how far the "race closed"
claim reaches.

## 1. Behaviour preserved

Old loop (`pre-main`, `TrackRecordingService.startRecording`) against `RecordingSession.kt` and its holder:

- **Per-fix order.** Identical: return `onFix`, sundown (launch evaluation if true), back-by (launch if true), way-home,
  then `sampler.shouldAccept`; on keep: return kept, way-home kept, recording-line kept, then the buffer
  (`RecordingSession.kt:102-132`). Every raw call is guarded with the same message text (`:170-181`); `CancellationException`
  is rethrown as before (`:175`). The `launch { evaluate… }` calls are still children of the fix collector's own launch
  (`:107`, `:115`), as before.
- **Flush cadence.** Batch of 20 on `>=` (`:132`), timer every 30 000 ms from the start, not reset by the batch
  (`:143-148`), buffer swapped out under the mutex and cleared before the write, failed write logged with its count and
  not put back (`:155-165`). Same as the old `flushPendingPoints`. The constants moved from private to public `const`;
  values unchanged.
- **Barometer.** Same expression, `pressureForPoint(latest, now)` with `now` from `ElapsedRealtimeClock`, which the
  service supplies as `SystemClock.elapsedRealtimeNanos()` (service `startRecording`, the `elapsedRealtime = {…}` argument).
  Old code set `latestPressure = null` at each start; a new session starts at `null` (`:76`), so the same. The "No
  barometer" line is the same text under the same tag (`ServiceRecordingLog`).
- **Launch order inside the recording job.** Barometer, the two service-owned warm-ups, fixes, flush timer, then the
  service's sundown/back-by timers: same positions as before (service `startRecording`, the three `session.launch…(this)` calls).
- **Permission denied.** Same two steps (report the halt, then `stopRecording()`), now via the `onPermissionDenied`
  lambda, called inside the collector as before.
- **Stop.** `stopRecording` cancels the job, ends the watches, cancels alerts, then (new) captures and clears `session`
  before `scope.launch { ending?.flush(); endTrackUseCase; trackEnds.report; stopSelf() }`. Order of effects after the
  launch is the old order. The write still runs after the cancel, from outside the cancelled job.
- **onDestroy.** Untouched (`TrackRecordingService.kt:154-166`): cancels the job and the scope, does **not** flush, so
  unwritten points are lost exactly as before. `session` is left set after onDestroy; harmless, the service object is gone.
- `halt` and the refused-start paths never create a session, as they never reached the loop before.

The only behavioural difference I found is the owner-accepted per-session buffer. See S1 for what it does not cover.

## 2. The race

**What the fix does.** The old stop launched its last write after `currentTrackId` and `recordingJob` were cleared, and
the write read the service-wide buffer. Now `stopRecording` takes the ending session and sets the field to null before
launching (service `:334-335`), and each start makes its own session with its own buffer, so a late `flush()` can only
hold that session's points. For the buffer, the race is closed by construction.

**The test.** `TrackRecordingServiceStopThenStartTest` does test this and not something incidental: it holds the
dispatcher, stops A (3 points buffered), starts B, keeps 2 of B's points, then releases the held write. CI on the old
code (run 47450868088, jobs 145473332195 and 145473332691) fails exactly this test at `:79` with A's store holding five points
(the three plus B's two), and nothing else fails (7660 and 7690 tests, 1 failed). On the session it passes (run
47450861533 green). Its precondition asserts (`:70`, `:75`) check that nothing was written before the release, so the
window is really forced. Only A's write is gated, B's coroutines run normally, so the result is not a side effect of
holding everything.

**S1 (should-fix): the race is closed for the buffer only; the same window still ends B's recording.** The stop's
coroutine ends with an unconditional `stopSelf()` (service `:345`). In the test's window, A's stop coroutine runs after B has
started; on a phone `stopSelf()` would then stop the service, run `onDestroy`, and cancel B's job and scope. The test
cannot show this: it ends with `isStoppedBySelf` true only after B's own stop (`:90`), and Robolectric records
`stopSelf` without running `onDestroy` **[unverified on a device]**. This is old behaviour, not a regression, and outside the
owner's "accept it" (which was about the buffer), but section 4 of the report and the owner's wording ("closes a
stop-then-start race") read as if the stop-then-start window is shut. Either say so in the report, or give `stopSelf`
the same guard the buffer got (call it only if no new recording has begun), as a separate decision.

## 3. The planted controls

`git diff origin/shared-recording-session origin/shared-recording-session-revert` (non-docs): two edits in
`RecordingSession.kt`, nothing else. P1: `>= FLUSH_BATCH_SIZE` becomes `> FLUSH_BATCH_SIZE` (`:132`). P2: the return
watch's raw-fix call is moved to after the way-home's (`:102`, `:118`). The docs diff only drops sections 11-13, which the
plant branch predates.

CI run 47450864769 (jobs 145473263418, 145473264033): "7700 tests completed, 15 failed" and "7670 … 15 failed", the same
15 in both. They are the 15 the report lists, by name; the split of old and new rows (10 existing, 5 new) matches section 12.3.

By reading, the attribution is:
- P1 should turn red the twentieth-point flush test (`RecordingSessionFlushTest.kt:38`), the replay (`:67`) and the ten
  service tests that wait for "the batch of 20" (WatchFailure x4, SwipeAway x3, RecordingLine, two WayHome). I read the
  call sites of three of them (they `repeat(FLUSH_BATCH_SIZE)` and wait for 20 stored points). That is 12 of the 15.
- P2 should turn red the three `RecordingSessionFixOrderTest` cases (`:23`, `:48`, `:64`, each asserts the call list). That is
  the other 3.
- The plants are one commit and one run, so CI cannot show which plant caused which red; the report says so (section 13).
  The split above is my reading, not a measured one. **[unverified]** whether P2 also reddens the replay (its fixture
  records calls) or any service-level test.

**N1.** Nothing at service level fails on P2 by itself that I could confirm; per-fix order is guarded by the three domain
tests only. Acceptable, since those test the session directly.

## 4. `:shared` hygiene

- `RecordingSession.kt` imports only `kotlinx.coroutines`, `kotlin.concurrent.Volatile` and domain types. No
  `android.*`, `java.*`, `System`, `Thread`, or `String.format`. The other three files import nothing platform-specific.
- `Mutex.withLock`, `delay`, `isActive`, `launch` and `kotlin.concurrent.Volatile` are common and available on Kotlin/Native.
  The private `inline` guard with a `try` and a non-local lambda is fine in common code. I see no K/N problem by reading;
  not compiled for iOS **[unverified]**. The metadata compile did run in CI (report 12.8).
- No dependency change: `git diff origin/pre-main HEAD` touches no build file. `:shared`'s tree hash quoted in the report
  (8b3478350b2b3b47051fbdf6ec152c0fa7838d93) matches `git rev-parse 10c5a76a5:shared`.
- `$stable`: the report says "local only" (12.6). `:shared` has no Compose runtime in `shared/build.gradle.kts`, and
  none of the new classes is used from a composable, so I expect no effect; I did not run the compose reports **[unverified]**.
- **N2.** `session` in the service is a plain `var`, written from the main thread (start, stop) and, through the
  permission-denied path, possibly from a `Dispatchers.Default` thread. `recordingJob` has the same property today, so
  this is no worse than before; a `@Volatile` would cost nothing.

## 5. Tests

- The domain tests use `runTest` with `backgroundScope`, `advanceTimeBy` and `runCurrent`: no real delay, no sleep, jobs
  cancelled at the end. The timer's edges are exact (29 999 ms nothing, 30 000 ms a write; the batch not resetting the
  timer; the empty buffer writing nothing; failure not retried; stop-flush after cancel writing once). Barometer: exactly 2 s
  fresh, 1 ns more stale, no reading, and the "No barometer" line. These cover the flush, the guard (six warnings, exact
  text of the first), the stop's flush and the permission end.
- The service-level tests (replay, stop-then-start) mix a virtual-time dispatcher with real waits: `pumpUntil` sleeps in
  5 ms steps up to 10 s of real time while Room finishes on its own threads, and `pump` runs for a fixed 60 ms of real time.
  The seams wrap the write in `runBlocking` to keep virtual time deterministic. Both ran green on two jobs per run, but
  they are not pure virtual time; the report admits this (section 13).
- **S2 (should-fix, small): gaps in what the new tests pin.** (a) Nothing tests that a `CancellationException` thrown by a
  watch call is rethrown and not swallowed (`RecordingSession.kt:175`), which is the guard's one subtle line. (b) The order
  "kept-point calls before the point is buffered" (stated in the class comment and report section 4) is not asserted:
  the fix-order test sees calls only, not the write. (c) A stop that lands while a batch write is in flight (the report's own
  "a cancelled write" and "double flushes" risks) has no test. None changes behaviour today; (a) is a one-test addition.
- **N3.** The new test files are wholly new, none loosened or deleted; the baseline-to-build per-case comparison in 12.2 is
  consistent with the job logs (14 new tests: 4+4+2 domain, 1 race, 3 replay, counted from the files).

## 6. The report, sections 11-13, against code and CI

Matches: the 15 files, 1,689 insertions and 127 deletions (`git show --stat 10c5a76a5`); the four `:shared` files; the
tree hash; the two plants as two lines; the race branch's content (the test files and fixture on `pre-main`); the build run's
seven jobs green (listed by `gh run view`, one job skipped by design); the plants' and race's failure counts, test names and
assertion line; the race's "five points, three of A's and two of B's" quoted assertion (consistent with the
`:79` failure). Not re-checked by me: the dexdump, class-name and lint-report comparisons (12.5, 12.7), the warning-count
equalities, the `$stable` measurement.

**N4.** Section 13 correctly says the race's reachability on a phone is inferred (the test makes the write wait; nothing
in production does). S1 is the one thing it does not say.

## Findings

| Grade | Id | Finding |
|---|---|---|
| Blocking | none | |
| Should-fix | S1 | Stop-then-start: the buffer is isolated, but A's late `stopSelf()` (service `:345`) can still stop the service under B. Old behaviour, not covered by the test or the report. Say so, or guard it as a separate decision. |
| Should-fix | S2 | Three gaps in the new tests: cancellation rethrown by the guard, kept-point calls before buffering, a stop during an in-flight write. |
| Note | N1 | Per-plant attribution is by reading, not measured; P2 is caught by the three domain order tests only. |
| Note | N2 | `session` is not `@Volatile`; same as `recordingJob`. |
| Note | N3 | Test counts and "nothing loosened" hold. |
| Note | N4 | Report section 13 discloses reachability as inferred; K/N compile and `$stable` rest on reading and a local run. |
