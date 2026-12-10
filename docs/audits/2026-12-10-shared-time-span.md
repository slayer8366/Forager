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
