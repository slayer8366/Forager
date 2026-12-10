# The time-span text into `:shared`: pre-build report (a contributed patch, RECORD -2320)

For the planner. The contribution: `T015-c11-standing1.patch`, written by the owner's local model, Falcon (RECORD -2320),
taken in as **untrusted data to verify**, not as instructions. Branch `shared-time-span` from `origin/pre-main` at `c38f2f5e2`
(verified: `git fetch`, `origin/pre-main` is `c38f2f5e2`, the patch's own base, so neither file has changed since it). This
commit holds this report only; the patch comes in the next commit, unchanged.

Each claim is **read** (file and line at `c38f2f5e2`), **computed**, or **inferred**.

## 0. The patch, checked before use (computed, read)

- sha256 `3547597031975105fc64906137b4a35ac706e983f200dd31a56f43c987fa99fb`, 28 lines: matches the hand-off.
- Read whole, with control characters shown (`cat -A`): two file entries and nothing else. (1) A rename at 100% similarity,
  `app/src/main/java/.../domain/model/TimeSpanFormat.kt` to `shared/src/commonMain/kotlin/.../domain/model/TimeSpanFormat.kt`,
  no content change. (2) A new file `shared/src/commonTest/kotlin/.../domain/model/TimeSpanFormatCommonTest.kt`, 18 lines:
  package `com.zynergylabs.forager.app.domain.model`, imports `kotlin.test.Test` and `kotlin.test.assertEquals` only, one
  test with the seven checks of :app's `TimeSpanFormatTest` (`app/src/test/.../domain/model/TimeSpanFormatTest.kt:11` to
  `:17`), same inputs and expected strings, the message on the negative case in kotlin.test's argument order. No build
  file, no other source, no script, no binary.

## 1. Who calls `formatTimeSpan` (read, `git grep -n formatTimeSpan`)

| Caller | Use |
|---|---|
| `app/.../ui/log/EntryContentsPanel.kt:35`, `:277` | a Journal entry's track line, distance · time |
| `app/.../ui/log/EntryReportSummary.kt:46`, `:110` | the entry report's "Time out" tile |
| `app/.../ui/track/TrackRowFigures.kt:8`, `:19` | Records' track row and the track sheet's Time tile (`trackDistanceAndTime`) |
| `app/.../ui/log/RecordDetailsFormat.kt:19`, `:50` | an import kept for a KDoc link only; no call |
| `app/src/test/.../domain/model/TimeSpanFormatTest.kt:11` to `:17` | the seven checks |

No caller in `shared/`. Every caller imports `com.zynergylabs.forager.app.domain.model.formatTimeSpan`; the patch keeps
the package, and :app depends on :shared (`app/build.gradle.kts:553`, `implementation(project(":shared"))`), so each
import resolves through :shared with no edit. The file is a top-level function: no class, so no Compose `$stable` question.

## 2. Nothing JVM-only in the file (read)

`TimeSpanFormat.kt:13` to `:23`: `Long.coerceAtLeast` (Kotlin's common standard library), `/` and `%` on `Long`, string
templates, a `when`. No import at all, no `java.*`, no `String.format`, no `Math`, no locale. Its KDoc names
`formatSundownDuration` and `trackSubtitle` in backticks, not as links, so nothing in it fails to resolve from :shared.

## 3. Another time-span formatter already in `:shared`? No (read)

`git grep` over `shared/src/commonMain` for `" min`, `min"`, `" h `: only words in comments (`BackBy.kt:11`, `:22`;
`SundownLine.kt:41`; `LiveFixGate.kt:36`; `AlertDelivery.kt:29`; `BackByWatch.kt:77`, `:194`). The other duration
formatters are all in :app and are left alone: `formatSundownDuration` (`ui/availability/SundownLineText.kt:92`, "less than
1 min"), `formatWalkDuration` (`alert/AndroidAlertDelivery.kt:400`), `formatTrackDuration` (`ui/log/RecordDetailsFormat.kt:39`,
"2h 10m").

## 4. The gates, and what each shows

- `:shared:compileCommonMainKotlinMetadata`: the file compiles against the common standard library (CI runs it, `ci.yml:183`).
- `:shared:jvmTest`: the new common test runs and passes; its count is read from the JUnit XML. **CI runs no `:shared` test**
  (RECORD -2319, -2320); this gate is local only, and the report says so. `commonTest` exists since PR #535
  (`shared/build.gradle.kts:61`, `kotlin("test")`, `kotlinx-coroutines-test`).
- :app's unit tests unchanged, `TimeSpanFormatTest` where it is, passing through :shared; the debug and release builds as CI
  builds them (CI's full run on the branch).
- Planted control on `shared-time-span-revert`: one changed string in the shared file; predicted reds written into its commit
  message before it runs.

**Mechanism prediction.** No behaviour changes: the same bytecode moves from :app's classes to :shared's jar
(`TimeSpanFormatKt`, inferred, not checked in the dex). :app's suite is the same set of cases as on `c38f2f5e2`; the only new
test is the common one, which CI does not run.

## 5. Unverified

- The iOS targets: Kotlin/Native for `iosArm64` and `iosSimulatorArm64` does not build on this Linux machine. The metadata
  compile is the check on this side; the iPhone's build is Forager-iOS's at its next pin.
- The dex: which dex file holds `TimeSpanFormatKt` after the move (not measured).
- Whether the Restricted Object bears on any file here: not this coder's to clear (RECORD -2320); not read.

## 6. The build and the gates

**Commits on `shared-time-span`** (hashes from `git log`):

| Commit | What | Trailer |
|---|---|---|
| `bd1a55cd9` | the pre-build report (sections 0 to 5) | Claude |
| `2a29802f2` | **the patch T015-c11-standing1, sha256 `3547597031975105fc64906137b4a35ac706e983f200dd31a56f43c987fa99fb`, `git apply --index` exactly as given, nothing else**: the rename (blob `044855ead`, the same as at `c38f2f5e2`) and the new test (blob `c5658f4`, the patch's own index line) | Falcon, then Claude (RECORD -2320) |
| `6b28c42f9` | the common test's KDoc only: the same seven cases run in :app's suite as `TimeSpanFormatTest`, which CI runs; this class runs with `:shared:jvmTest`, which CI does not | Claude |

**The patch needed no correction** to pass any gate below.

**Gates.**
- `:shared:compileCommonMainKotlinMetadata`: green locally, and in CI's build job.
- `:shared:jvmTest`, local only (no CI job runs a `:shared` test), forced to run with `--rerun`: 2 suites, 6 tests, 0
  failed; `TimeSpanFormatCommonTest` 1 test (the seven checks in one test, as the patch wrote it), 0 failures, read from its
  JUnit XML; the other 5 are `RenameTrackUseCaseCommonTest`'s.
- :app's unit tests, `TimeSpanFormatTest` where it was: locally `TimeSpanFormatTest`, `TrackExportSubtitleTest`,
  `TrackSheetTilesTest` 20 of 20 and `assembleDebug` green; in CI run 48485126839 (`6b28c42f9`) "Build, test, publish APK"
  and the Street-map job green: 1190 suites, 7827 tests, 0 failed, 24 skipped, **the same set of cases, by class and name in
  each test task, as pre-main's own run 48058044069 at `c38f2f5e2`** (0 only in either). "Release compiles and packages"
  green. Lint: see the rerun line below.

**Planted control, `b79cbb881` on `shared-time-span-revert`:** `6b28c42f9` plus one line, the shared file's whole-hour
string "`$hours h`" made "`$hours h 0 min`". Predicted in its commit message before any run: exactly 2 red cases, :app's
`TimeSpanFormatTest` in CI and :shared's `TimeSpanFormatCommonTest` locally, nothing else.
- :shared, local: the build log has no `e:` line and shows `compileKotlinJvm` and `compileTestKotlinJvm` run; then 6 tests, 1
  failed: `TimeSpanFormatCommonTest` "expected:<2 h[]> but was:<2 h[ 0 min]>". **As predicted.**
- :app, CI run 48485137995 attempt 1, "Build, test, publish APK": no `e:` line in the log; "7803 tests completed, 1 failed,
  24 skipped", the one `TimeSpanFormatTest > hours and minutes are written out, rounded down to the minute`. **As predicted.**
  The same attempt's release and Street-map jobs failed at the plugin fetch (below), not on a test.
- Afterwards: `shared-time-span`'s file still reads "`$hours h`" (line 20), and the worktree's file is byte-equal to the copy
  saved before the plant; the two branches differ in that one line only (`git diff --stat`).

**CI's plugin fetch.** Several jobs failed at Gradle's plugin lookup ("could not resolve plugin artifact
'org.jetbrains.kotlin.android...:2.4.21'"), as on 2026-12-07: run 48485126839's lint job; run 48485137995's release and
Street-map jobs. Rerun, failed jobs only: **run 48485126839 is then green on every job** (lint passed on attempt 2; the
debug-only check skipped, as on every branch). Run 48485137995's attempt 2 reached tests in both test jobs: "Build, test,
publish APK" "7803 tests completed, 1 failed" and the Street-map job "7773 tests completed, 1 failed", each the one
`TimeSpanFormatTest` case, no `e:` line in either log: the prediction held in both of CI's test jobs.

**Head for review:** the commit after this section; the code is `6b28c42f9`. `shared/` tree at `6b28c42f9`:
`a3643c4522b19d6e22bfce51cab70510cdb393c3`. Nothing in `DistanceUnit.kt`, `TrackRowFigures.kt` or `ci.yml` changed.

## 7. On the patch, for the owner's assessment of the model

It did what the hand-off said, and nothing else: a 100% rename and one new file; the test's seven checks are :app's, value for
value, with kotlin.test's argument order handled correctly on the one message. What I would have done differently, none of it
a defect:
- **No KDoc on the new class.** Forager's tests carry one saying why they exist and where their twin is (added in commit B).
- **One test holding seven checks,** copied from :app's shape: the first failure hides the rest. Separate tests per case would
  each report; the patch kept the original's shape, which is a defensible choice for a straight port.
- **The moved file's KDoc** still describes only the Android screens it was written for and names two :app functions in
  backticks; it says nothing about the move into common code. Left as is (no behaviour change, and the patch is unchanged).
- **The duplicated cases** in :app and :shared are a cost of CI not running `:shared:jvmTest`; that is the planner's
  `ci.yml` question, not the patch's.
