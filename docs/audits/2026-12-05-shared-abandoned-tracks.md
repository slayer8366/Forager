# The abandoned-track rule into `:shared`: pre-build report (dispatch 2026-12-05-03)

Dispatch: `prompts/preserved/2026-12-05-03-abandoned-tracks-shared.md` on `records-after-173` (`ac86a0099`), read from the
file itself. Intent RECORD -2295; Forager-iOS RECORD -313 (W5, the iOS record screen's "Recording stopped when Forager was
closed. Your track up to then is in Journal."). The owner's word, verbatim: **"Move it to :shared (Recommended)"**
(rejected: "Copy it into iOS"). Rules as dispatch 2026-12-04-04 (and the chain it cites: 2026-12-04-01, 2026-12-03-05,
2026-12-03-03, 2026-12-02-02), all read. `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` read at `origin/pre-main`;
the way-back report (`docs/audits/2026-12-04-shared-way-back.md`) read for the shape of the evidence.

Every claim is marked (read), (measured) or (inferred), or says it could not be determined. "Measured" means a local build
in a scratch worktree of this clone, detached at `2e4199692`, never committed (section 12 lists them).

**Outcome of this report: nothing needs the owner.** One premise of the dispatch was wrong: the rule uses `ErrorLog`, which
is in `:app`. The closure is three files, not two (section 2). The move goes ahead as section 9 lists, after this commit.

## 1. Base and branch

- `origin/pre-main` is `2e4199692` (read, fetched at the start), the merge of PR #528 (step 1's I, the recording session).
  It is the commit the dispatch names ("`pre-main` 2e4199692 or later").
- Branch `shared-abandoned-tracks` cut from it, in its own worktree of this clone.
- `:shared` today (read): 45 files directly in `commonMain/.../app/domain/`, among them `TrackRepository.kt` (`getAll`,
  `getFullRecord`, `endIfOpen`), `ReturnWatch.kt`, `CurrentTimeProvider.kt` and `RecordingSession.kt`.
- Others are working beside this branch: `recording-late-stop-guard` (`TrackRecordingService.kt`) and
  `record-stop-confirm` (UI). This move touches neither: no file under `service/` or `ui/` changes, and
  `TrackRecordingService.kt` names none of the moved declarations (`git grep`, read), so it needs no import change.

## 2. The files, and the closure measured one compile at a time

| File (`app/src/main/java/.../app/domain/`) | Lines | Declares |
|---|---|---|
| `EndAbandonedTracksUseCase.kt` | 134 | `EndedAbandonedTrack`, `AbandonedTracksSweep`, `EndAbandonedTracksUseCase` |
| `AbandonedTrackSweepOnce.kt` | 59 | `AbandonedTrackSweepOnce` |
| `ErrorLog.kt` | 27 | `fun interface ErrorLog` (one method, `w(tag, message, error)`) |

**Trial 0, the dispatch's two files `git mv`'d unedited into `shared/src/commonMain/kotlin/...`, packages unchanged
(measured):** `:shared:compileCommonMainKotlinMetadata` failed with exactly three errors, one name:

```
e: .../EndAbandonedTracksUseCase.kt:92:27 Unresolved reference 'ErrorLog'.
e: .../EndAbandonedTracksUseCase.kt:104:30 Unresolved reference 'w'.
e: .../EndAbandonedTracksUseCase.kt:124:34 Unresolved reference 'w'.
```

**Trial 1, `ErrorLog.kt` moved too, unedited (measured):** the metadata compile BUILD SUCCESSFUL, no `e:` line; then
`:shared:compileCommonMainKotlinMetadata :shared:jvmJar :app:compileDebugKotlin :app:compileDebugUnitTestKotlin
:app:compileDebugAndroidTestKotlin` BUILD SUCCESSFUL, no `e:` line. So **the closure is the three files and nothing else**:
every other name they use is already in `:shared` (`TrackRepository`, `Track`, `TrackPointRecord`, `TrackPoint`; the KDoc's
`ReturnWatch`) or in libraries `:shared` already has (`kotlinx.coroutines.sync.Mutex` and `withLock`, from
`kotlinx-coroutines-core`, on `commonMain` since the leaves; `Result`, `maxOf`, `getOrElse` from the standard library).

`ErrorLog` is a one-method `fun interface` with no import and no body. It moves with its package unchanged, so its 62 other
users in `:app`'s main code and 89 test files (`git grep -l`, read) compile against `:shared` unchanged (measured, trial 1),
including every `ErrorLog { tag, message, error -> Log.w(tag, message, error) }` written in `:app` (e.g.
`AppContainer.kt:211`, `MainActivity.kt:127`).

**The clock.** The dispatch lists "the clock" among what the rule uses. It does not use one (read): the cut-off arrives as
`processStartedAtEpochMillis`, an argument to `invoke` (`EndAbandonedTracksUseCase.kt:94`) and a constructor value of
`AbandonedTrackSweepOnce` (`:44`). `:app` takes it at the top of `ForagerApplication.onCreate` and hands it to
`AppContainer` (`ForagerApplication.kt:45`, read). The iOS app supplies its own.

## 3. JVM-only uses

None (read, every line of the three, and measured: the common-metadata compile, which resolves against the common standard
library only, accepted them unedited in trial 1). No `java.*` import, no `Math.`, no `System.`, no `synchronized`, no
`String.format`, no `@JvmStatic` or `@Volatile`. The once-only lock is already a `kotlinx.coroutines` `Mutex`
(`AbandonedTrackSweepOnce.kt:3`-`:4`, `:48`), which is common; nothing replaces it.

## 4. `internal` names

None in the three files (read). `EndAbandonedTracksUseCase`'s `private companion object` with `const val TAG` stays
private. No test reaches anything private or internal of them (measured: the unit-test compile of trial 1).

## 5. Cross-module smart casts

None (measured): no `e:` line in any compile of trial 1, and `:app`'s Kotlin `w:` lines for `app/src` are **1,660 in the
base and 1,660 in the trial, the same lines** (sorted, paths normalised; the base built in a second worktree, both with
`--no-build-cache`). No moved file adds a warning in `:shared`.

## 6. `$stable` and the stability file

Measured as the earlier moves did: `ReadStable.java` (every `:app` class's static `$stable`, loaded against `:app`'s debug
runtime classpath and `android.jar`) and the Compose compiler's reports and metrics (a local, uncommitted reports block in
both worktrees), compared by `stab.py`, both from a `--rerun-tasks` compile of `:app` (an incremental compile writes partial
reports, which a first comparison here showed; that comparison is not used).

**What leaves `:app`:** 4 classes that carry `$stable`: **3 with `0`** (`AbandonedTracksSweep`, `EndAbandonedTracksUseCase`,
`EndedAbandonedTrack`) and **1 with `8`** (`AbandonedTrackSweepOnce`: its `var done` makes it unstable). `ErrorLog` is an
interface and has none. 1,118 classes with `$stable` in the base, 1,114 in the trial, no load error in either.

**No `:app` class's `$stable` value changes, with or without stability lines** (trial 1 without, trial 2 with; both measured,
every class line for line). One `:app` class reads differently in the report: **`TrackRecordingLists`**, `runtime` to
`unstable`. In the base the compiler wrote it as `Runtime(AbandonedTrackSweepOnce), Runtime(DeleteWaypointUseCase), …`,
computed at class load as the OR of those classes' `$stable`; `AbandonedTrackSweepOnce` is `8`, so the result was `8`. Moved,
`AbandonedTrackSweepOnce` has no `$stable` and is not listed (it was unstable in `:app`, and the file's rule is never to list
one), so the compiler writes the constant `8`. Read from the class file (`javap -c`): base `static {}` ORs five `getstatic`s
and stores; trial `bipush 8`, `putstatic`. **The same value**, now known at compile time. It is a ViewModel collaborator,
not a composable's parameter.

**Trial 2, the 3 stable classes added to `app/compose-stability-shared.conf`** (the file's own rule: "A class moved to
:shared later is added here only if it was stable", and what the leaves, the fix rule and the way back each did): no
difference from trial 1 in any `$stable` value or in the reports, since no `:app` class holds the three (read: the reports
name none of them as a field type). Added anyway, so a class that holds one later stays stable as it would have in `:app`.
- Composables: 475 in both, **no parameter's stability changed**; metrics equal (skippable 994, known-stable arguments
  18,786, unknown 1,069, known-unstable 132).
- **`:app` class files** (trial 2 against the base, by hash, then `javap -c -p`): **1 differs, `TrackRecordingLists`**, in
  its `$stable` initialiser only (above). 8 class files leave (`AbandonedTracksSweep`, `AbandonedTrackSweepOnce`,
  `AbandonedTrackSweepOnce$runOnce$1`, `EndAbandonedTracksUseCase`, `EndAbandonedTracksUseCase$Companion`,
  `EndAbandonedTracksUseCase$invoke$1`, `EndedAbandonedTrack`, `ErrorLog`); none is added.

So no residue for RECORD -2248's acceptance ("accepting that 10 classes stay unstable (extra recomposition only, to be
measured again)"): nothing reads less stable at run time than before.

## 7. The tests that exercise each file

No test moves (`shared/build.gradle.kts`: "No tests live here"). Test files under `app/src/test` naming each file's
declarations (`git grep -l -E`, read); none under `app/src/androidTest`.

| File | Test files naming it | Direct tests: cases, names Kotlin/Native refuses, JVM-only |
|---|---|---|
| `EndAbandonedTracksUseCase` | 11 | `EndAbandonedTracksUseCaseTest` 13, 7 (commas), JUnit 4 and `runTest` only |
| `AbandonedTrackSweepOnce` | 11 | `AbandonedTrackSweepOnceTest` 2, 1 (a comma), JUnit 4 and `runTest` only |
| `ErrorLog` | 89 | none of its own (an interface); every user above passes one |

Through the real entry point (CLAUDE.md, Testing): `TrackRecordingSwipeAwayTest` drives the sweep through the recording
ViewModel's creation, including "a second ViewModel in the same process does not run the sweep again" (`:871`). Neither
direct test class nor `TrackRecordingSwipeAwayTest` uses `@RunWith` (read). The scan for refused characters is the
earlier moves' (`,()%&?#*@$|~{`).

## 8. What stays in `:app`: the Android-only parts

- **The wiring,** `AppContainer.kt:476`-`:488`: the use case built with `trackRepository`, the watched track read from
  `returnWatch.state.value.trackId`, and `errorLog`; the once-runner built with the process start time and an `onSwept`
  that writes four `android.util.Log` lines under `SWEEP_TAG`. The rule asks for none of it; iOS supplies its own.
- **The start time,** `ForagerApplication.kt:45`; **the launch,** `TrackRecordingViewModel.kt:183` and
  `TrackRecordingLists.kt:34`, `:41` (the first recording ViewModel calls `runOnce`).
- **The Android `ErrorLog`s,** `Log.w`-backed (`AppContainer.kt:211`, `MainActivity.kt:127` and others).
- **What the iOS app must supply to use the rule (inferred from the constructor, read):** a `TrackRepository` (already
  shared), the watched track as a function (its `ReturnWatch` is shared), an `ErrorLog`, its process's start time, and one
  call to `runOnce` per process. Reachability on iOS is W5's own question; this piece gives it something to call.

## 9. What moves byte for byte, and what changes

- `EndAbandonedTracksUseCase.kt`, `AbandonedTrackSweepOnce.kt`: **byte for byte.** Their KDoc links (`[ReturnWatch]`,
  `[TrackRepository.getFullRecord]`, `[TrackRepository.endIfOpen]`, `[AbandonedTrackSweepOnce]`, `[invoke]`, `[runOnce]`,
  `[processStartedAtEpochMillis]`, `[EndAbandonedTracksUseCase]`) all name declarations `:shared` holds (read).
- `ErrorLog.kt`: **moved byte for byte, then one comment-only edit**, as the way-back move did for `PathHome` and
  `TrackHeights` and as the review asked of E (`925218fa7`): three KDoc links to names `:shared` cannot see become plain
  text: `[android.util.Log]`, `[com.zynergylabs.forager.app.ui.availability.AvailabilityViewModel]` and
  `[com.zynergylabs.forager.app.ui.track.TrackRecordingViewModel]` (`:7`-`:8`), and `[AvailabilityViewModel]` (`:13`, which
  did not resolve in `:app` either: no import). `[CurrentTimeProvider]` is shared and stays a link. No code changes.
- `app/compose-stability-shared.conf`: three lines, section 6.
- No other file; no test edit; no build-file change; no version.

**The commits, as the earlier moves and with the way-back's commit-boundary slip in mind:** this report alone, pushed;
then **the renames alone** (three `git mv`, unedited: trial 1 shows that tree compiles, its unit tests and instrumented
tests included); then **the edits** (`ErrorLog.kt`'s comment and the three stability lines). `git diff --cached --stat`
read before each. CI runs on the last; it is the pin.

**Modular-code answers.** No file changes size beyond a comment line; nothing over 800 lines; no new source file; nothing
order-dependent moves (no composable, Back handler or effect).

## 10. The plants, run first on the code where it lives now ("test-first")

Before anything moves, two plants on the base's own files in `app/` (copies saved first), and the whole `:app` unit suite
(measured, build log without `e:`):
- **P1, the cut-off:** `it.startedAtEpochMillis < processStartedAtEpochMillis` (`EndAbandonedTracksUseCase.kt:100`)
  becomes `<=`: a track started at the very moment the process started becomes a candidate (the owner's ruling A: "a row
  started in this process is never a candidate").
- **P2, once:** `done = true` (`AbandonedTrackSweepOnce.kt:55`) deleted: the sweep runs again on every call.

Result on the base: 7,703 tests in `testDebugUnitTest`, **9 failed: the 4 below, and the 5 sundown-line UI tests that fail
on this machine at the base and pass in CI** (the way-back report, section 7: `RouteCardOn…Font20…` three,
`RouteCardSundownStepsAsideFont20Test`, `NextTurnRightPartSettlesTest`); `testDebugUnitTestOlderSdks` 24, none failed.
1. `EndAbandonedTracksUseCaseTest` "a track started in this process is left open, at the cut-off and after it":
   "expected:<[just-before]> but was:<[just-before, at-start]>" (`:75`). P1.
2. `AbandonedTrackSweepOnceTest` "the first call sweeps with the process's start time as the cut-off, and the second does
   nothing at all": "a second call in the same process reports that it did not run expected null, but
   was:<Success(AbandonedTracksSweep(ended=[EndedAbandonedTrack(trackId=left-later, …" (`:38`). P2.
3. `AbandonedTrackSweepOnceTest` "a sweep that failed to list the tracks is tried again by the next call": "expected null,
   but was:<Success(AbandonedTracksSweep(ended=[], …" (`:54`). P2.
4. `TrackRecordingSwipeAwayTest` "a second ViewModel in the same process does not run the sweep again": "the second
   ViewModel swept nothing expected null, but was:<400>" (`:881`). P2, through the ViewModel.

Each message is specific to its own plant (a second call sweeping; an `at-start` row ended), so none is a stale or
unrelated failure. Restored from the copies, `sha256sum -c` OK, `git status` showing only the local reports block.

**The same two plants on trial 2 (the moved tree, in `shared/`), measured before this commit:** 7,703 tests, 9 failed:
the same 4, with the same messages at the same lines (`:75`, `:38`, `:54`, `:881`), and the same 5 machine-only; build log
without `e:`. Restored from copies, `sha256sum -c` OK. So the tests bite the rule equally where it lives now and where it
is going; that is what the CI plant (section 11, item 3) repeats on the move's head.

## 11. Mechanism prediction (nothing below has run on a move commit)

Baseline: **CI run 47471723395**, the `push` run on `pre-main` at `2e4199692` (success, all 8 jobs; read). Its code is this
branch's code before the move; this report changes only `docs/`.

1. **Compile.** No ` e: ` line in any job; the metadata step green; `:app` Kotlin `w:` lines for `app/src` equal to the
   baseline's, sorted, in build and Street (1,660 and 1,660 locally); the instrumented-test compile green.
2. **E1.** Every baseline row present with the same outcome; no row added, none gone (no test changes). Street's counts
   equal. The five machine-only tests pass in CI.
3. **E2, on a throwaway `shared-abandoned-tracks-revert` from the move's head, one commit, P1 and P2 in the moved files:
   exactly the 4 reds of section 10**, by name, in `testDebugUnitTest` in the build job and the same 4 in Street; none in
   `testDebugUnitTestOlderSdks`. Measured locally on trial 2 with both plants before this commit (section 12).
4. **E3.** The 8 class files of section 6 leave `:app`'s dex files for the dex holding `:shared`'s classes; dex file count
   unchanged; no class name added or gone overall.
5. **`$stable`:** as trial 2: 4 classes gone; no `:app` class's value changed; `TrackRecordingLists` `runtime` to
   `unstable` in the report with the same value `8`; 475 composables, no parameter changed; skippable 994.
6. **`:app` bytecode:** `TrackRecordingLists` (its `$stable` initialiser), plus the version-string classes in CI's APK
   (`BuildConfig`, `AppUserAgent`, `AvailabilitySettingsUiKt`, as in every earlier move); nothing else.
7. **Verifiers.** Both "Verified" lines in build and Street with the baseline's module count (no dependency added); the
   schema-export check unchanged; lint's issues equal; release, route cutter, map style, tile worker green.
8. **The metadata step:** green; it would have shown trial 0's three errors had `ErrorLog` been left behind.
9. **The pin:** the head commit and `git rev-parse <head>:shared`, after its CI run is green.

## 12. What was run locally, and where

Scratch worktrees of this clone under the session's scratchpad, detached at `2e4199692`, never committed or pushed: `base`
and `trial`. Gradle 9.7, JDK 21 from the dev environment's `env.sh`, `--offline`, `-Pkotlin.compiler.execution.strategy=in-process`,
`--no-build-cache`; a local Compose reports block in both.
- Trial 0: the two moved unedited; the metadata compile (the three errors).
- Trial 1: `ErrorLog.kt` moved too; metadata, `:shared:jvmJar`, `:app` main, unit-test and instrumented-test compiles; the
  base the same; warnings compared; `$stable` and reports.
- Trial 2: trial 1 plus section 9's comment edit and three stability lines; the whole `:app` unit suite: **7,703 tests, 24
  skipped, the 5 machine-only failures, nothing else**; `--rerun-tasks` compiles of both for `$stable`, reports and class
  hashes.
- Plants: on the base (section 10) and on trial 2 (section 11 item 3), by `sed` on copies saved first, the whole suite,
  restored from the copies, `sha256sum -c`.

## 13. Disclosures

**Confirmed against inferred.** Confirmed by reading: the three files whole; their users by `git grep`; the test files'
names and imports; the `androidTest` tree's names; the baseline run's jobs. Confirmed by measuring (scratch): the closure
(trials 0 and 1); the compiles; the warnings; `$stable` of every `:app` class with and without the 3 lines; the reports and
metrics; the class-file differences; the full suite; the plants' reds on the base. Inferred: what the iOS app must supply
(section 8), from the constructors.

**Could not determine.** The iOS compile of the three (no macOS host here; the iOS repository's half). Shown: the
common-metadata compile.

**Premises that were wrong.**
- The dispatch's "everything they use (the track repository, the clock) is already in `:shared`": `ErrorLog` is in `:app`
  (trial 0's three errors), so it moves too. And the rule uses no clock: the cut-off is handed to it (section 2).

**Decided beyond scope.**
- Moving `ErrorLog` with the two files. The alternatives were a new logging interface in `:shared` (an edit to the rule's
  constructor and to its caller) or `RecordingLog` (a different shape, two methods); moving it unedited changes no line
  of code anywhere, and its package is unchanged, so it is the only shape that is a pure move. If the owner would rather
  `:shared` held a different interface, that is a later, separate change.
- The comment-only edit to `ErrorLog.kt` and the three stability lines (section 9).
- The plants' places and forms, each on an owner's ruling (the cut-off's ruling A; "once in a process").
- The baseline is pre-main's own push run, not a hand-started run on this branch: same code, and it avoids a second
  throwaway branch.
