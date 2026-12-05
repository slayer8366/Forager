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
  constructor and to its caller) or `RecordingLog` (a different shape, two methods). `ErrorLog.kt` moved **unedited apart
  from the comment edit** of section 9 (three KDoc links made plain text, commit `c61d70100`), so it is **not**
  byte-identical to `:app`'s file; no line of code changes anywhere, and its package is unchanged. Of the three shapes it is
  the one that edits no code (the review's S1, `docs/audits/2026-12-05-shared-abandoned-tracks-review.md`; the owner, RECORD
  -2297: "Fix S1, merge, keep `w` (Recommended)"). If the owner would rather
  `:shared` held a different interface, that is a later, separate change.
- The comment-only edit to `ErrorLog.kt` and the three stability lines (section 9).
- The plants' places and forms, each on an owner's ruling (the cut-off's ruling A; "once in a process").
- The baseline is pre-main's own push run, not a hand-started run on this branch: same code, and it avoids a second
  throwaway branch.

# The move: as built, the evidence, and the pin

## 14. As built

- **`3ec172e6b`**, this report to section 13, alone (`git diff --cached --stat`: the one file, 252 lines), pushed before
  anything was staged to move.
- **`443e9019d`**, the three renames alone (`git diff --cached --stat -M`: three files, 0 insertions, 0 deletions).
- **`c61d701005a39af6da547863e1b7ad2bba8d4a74`**, the edits alone: `ErrorLog.kt` (6 comment lines, 3 out and 3 in) and
  `compose-stability-shared.conf` (+3). Both files copied from trial 2 and checked byte-equal with `cmp` first.
- `git diff --stat -M 2e4199692 c61d70100` outside `docs/`: the three renames, `ErrorLog.kt` 6 lines, the stability file
  +3; nothing else (read). No file under `service/` or `ui/`; `TrackRecordingService.kt` untouched, no import change.
- Trial 2's tree is the move's tree, the local reports block aside (`git diff --stat c61d70100` in the trial worktree: only
  `app/build.gradle.kts` +2 and this report), so the local figures of sections 6 and 10 are the move commit's.
- **For Forager-iOS to pin:** commit **`c61d701005a39af6da547863e1b7ad2bba8d4a74`** (CI run 47485586039, green on attempt
  1), `git rev-parse c61d70100:shared` = **`5dd0cda460098eac4e3c1aff568037141d86bf0a`**. (The renames-only commit's
  `shared` tree is `022c5656e…`; it differs by `ErrorLog.kt`'s comment.) The report commit after the pin changes nothing
  outside `docs/`.

## 15. Evidence, against section 11

### Runs

- **Baseline, run 47471723395**, the `push` run on `pre-main` at `2e4199692`. Success, all jobs. Read: build
  145521627798, Street 145521627712, release 145521627739, lint 145521627693.
- **Move, run 47485586039** (`workflow_dispatch`), `shared-abandoned-tracks` at `c61d70100`. **Success on attempt 1**, all 7
  jobs that run on a branch (the eighth, "No debug-only sources on pre-main or main", skips off those two). Read: build
  145566354351, Street 145566354367, release 145566354432, lint 145566354391.
- **Planted, run 47485603511** (`workflow_dispatch`), `shared-abandoned-tracks-revert` at `41407f4f2` (one commit on the
  move: P1 and P2, never merged; `git diff --stat c61d70100 41407f4f2`: those two files, 1 insertion, 2 deletions).
  Failure, as planted. Street attempt 1 (145566408910) ran the tests and is read. Build attempt 1 (145566409216) and lint
  attempt 1 (145566409228) failed before any test, "Could not GET '…/nativeruntime-dist-compat-1.0.18.jar'. Received status
  code 429 from server: Too Many Requests" (Maven Central); each rerun alone: build attempt 2 (145574878713) ran the tests
  and is read; lint attempt 3 (145582408243) green.

Scripts (scratch, not committed): `cases.py`, `cmp.py`, `dexdiff.py`, `ReadStable.java`, `stab.py`, a warnings filter;
job logs and artifacts through `gh`. **The E1 per-case figures (7,727 rows) and the E3 dex figures below are mine, produced
by those uncommitted scripts from the runs' downloaded artifacts; they are not reproducible from this repository alone**
(the review's N3). The runs and their artifacts are named, so anyone can re-derive them with their own tools.

### 1. Compile: **held**
No ` e: ` line in any job of the three runs. Kotlin `w:` lines for `app/src`, sorted, equal job for job between baseline
and move: build 1,660 and 1,660, Street 1,654 and 1,654, release 27 and 27, lint 27 and 27. Actionable tasks equal job for
job (build 47, 4, 62, 42; Street 47, 42; release 63; lint 36); no `FROM-CACHE`.

### 2. E1, per-case list: **held**
Baseline 7,727 rows (7,703 `testDebugUnitTest`, 24 `testDebugUnitTestOlderSdks`); move 7,727: every row present with the
same outcome, none added, none gone. Control (row 100 flipped, row 200 deleted): detected ("only-in-first 2;
only-in-second 1"). Street "1166 suites: {'tests': 7697, 'failures': 0, 'errors': 0, 'skipped': 24}" in both. The five
machine-only sundown-line tests passed in both.

### 3. E2, the planted control: **held exactly**
Build job attempt 2: no ` e: ` line; "7703 tests completed, 4 failed, 24 skipped": `EndAbandonedTracksUseCaseTest` "a track
started in this process is left open, at the cut-off and after it"; `AbandonedTrackSweepOnceTest` "the first call sweeps
with the process's start time as the cut-off, and the second does nothing at all" and "a sweep that failed to list the
tracks is tried again by the next call"; `TrackRecordingSwipeAwayTest` "a second ViewModel in the same process does not run
the sweep again". Per-case against the move run: exactly those 4 rows `pass` to `failure`, nothing else. Street attempt 1:
no ` e: `, "7673 tests completed, 4 failed", the same four. `testDebugUnitTestOlderSdks` ran in both jobs and failed
nothing. The real branch holds the unedited lines (`<` at `EndAbandonedTracksUseCase.kt:100`, `done = true` at
`AbandonedTrackSweepOnce.kt:55`, read at `c61d70100`).

### 4. E3, where the classes are: **held**
Both debug APKs (the runs' `app-debug-apk`): 27 dex files, 46,805 class names, the same names. **9 classes** moved from
`classes12.dex` to `classes2.dex`, which holds `:shared`'s classes (`GeoDistance`, `ReturnWatch`, `RecordingSession` there
in both): section 6's 8 and D8's `AbandonedTrackSweepOnce$$ExternalSyntheticLambda0` (the default `onSwept`; the prediction
counted class files, not D8's synthetic, which is one more). `classes2` 395 to 404, `classes12` 3,200 to 3,191.
Normalised `dexdump -d` differs for 8 classes: 4 of the moved (they lost `$stable`, its `<clinit>` and
`@StabilityInferred`; and debug local-variable names of inlined code, `tracks\1` against `tracks`, `owner\1` against
`owner$iv`: `:app`'s compiler marks inline scopes, `:shared`'s does not, as the way-back found; every instruction equal,
read for `EndAbandonedTracksUseCase` and `AbandonedTrackSweepOnce`), `TrackRecordingLists` (five `sget`s and `or-int`s
become `const/16 v0, #int 8`), and the version classes `BuildConfig`, `AppUserAgent`, `AvailabilitySettingsUiKt`.

### 5. `$stable`: **held** (local, on the move's tree; section 14)
Section 6 as measured: 1,118 to 1,114, the 4 moved gone, no other value changed; `TrackRecordingLists` `runtime` to
`unstable` in the report, `8` either way; 475 composables, no parameter changed; skippable 994, known-stable 18,786, unknown
1,069, known-unstable 132.

### 6. `:app` bytecode: **held**
`TrackRecordingLists` alone among `:app`'s own classes (locally by class-file hash; in CI's dex above), plus the version
classes in CI's APK.

### 7. Verifiers, jobs: **held**
"Verified: credits/software.json covers all 198 modules on releaseRuntimeClasspath…" and "Verified: no test-only class or
manifest entry in app-debug.apk." in build and Street of both runs; "Verified: app/schemas/ is exactly what the build
exported." in both builds. Lint: 15 issues each, identical by id, severity, message and location. Release, Street, route
cutter, map style, tile worker green.

### 8. The metadata and instrumented-test steps: **held**
`:shared:compileCommonMainKotlinMetadata` BUILD SUCCESSFUL in the move's build job ("BUILD SUCCESSFUL in 5s"), and in the
planted run's; `:app:assembleDebugAndroidTest` (which runs `:app:compileDebugAndroidTestKotlin`) BUILD SUCCESSFUL in the
move's build job.

### Predictions scored
Every item of section 11 held as written, with one count corrected: E3 moved 9 classes in the dex, not 8 (D8's synthetic
lambda for the default `onSwept`, which has no class file of its own before dexing). Not predicted: two Maven 429s in the
planted run, rerun job by job.

## 16. Disclosures for sections 14 and 15

**Confirmed against inferred.** Read: every run, job, log, artifact and count above; both APKs' dex layout; both lint
reports. Measured locally: `$stable`, the reports, the class files and the plants on a tree equal to the move's. Inferred:
that `TrackRecordingLists`'s constant `8` is no change at run time (the value is the same; it is computed at compile time
instead of class load).

**Could not determine.** The iOS compile of the three files (the iOS repository's half); the run-time on a phone (nothing
here changes what runs, by the dex comparison, but no phone ran it).

**Premises that were wrong.** Section 13's (`ErrorLog`; the clock); and mine, the 8 in section 11 item 4 (above).

**Decided beyond scope.** As section 13; and the planted run's lint was rerun to green although its result was not needed
for E2, so that run's only failed jobs are the two carrying the planted reds.
