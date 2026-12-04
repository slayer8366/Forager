# Step 1's D: the fix rule and the off-track judge into `:shared`, with the iOS provider value: pre-build report (dispatch 2026-12-03-05)

Dispatch: `prompts/preserved/2026-12-03-05-shared-fix-rule.md` on `records-after-173` (`d7b7faab4`), read from the file
itself. Intent RECORD -2257; the owner's word RECORD -2256, verbatim: **"D + G in parallel (Recommended)"**, and
Forager-iOS RECORD -249 (`records-after-236`), verbatim choices: stored points **"Encode like Android (Recommended)"**, a
passing iOS fix **"New provider value (Recommended)"**, the threshold **"20 m (Recommended)"**. Forager-iOS RECORD -256
read (every simulated fix carries milliseconds). `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` read from
`origin/pre-main`; the leaves report `docs/audits/2026-12-03-shared-leaves.md` read whole. Research R-1 read from
Forager-iOS `research/step1-recording`, sections 1 and 3.

**Outcome of this report: it stops here.** Two points of the iOS rule are the owner's to choose (section 9, Q1 and Q2):
which provider value a Core Location fix over the threshold carries, and which way "rounded to whole seconds" rounds.
Neither is a schema or backup change (section 5: there is none). Everything else is measured and ready; section 9 also
lists three technical choices for the planner.

Every claim is marked (read), (measured) or (inferred), or says it could not be determined. "Measured" means a local
build in a scratch worktree of this clone, detached at `3ee68aaa5`, never committed; section 10 lists them.

## 1. Base and branch

- `origin/pre-main` is `3ee68aaa5` (read), the merge of PR #523 (the leaves); RECORD -2255 names it.
- Branch `shared-fix-rule` cut from it and pushed at its base before this commit (read). Worked in a separate worktree
  of this clone, because its main checkout is on `shared-database` (read, `git worktree list`).
- `:shared` today: 49 files in `commonMain` (the four earlier pieces, the leaves, the database), `kotlinx-coroutines-core`
  and Room in `commonMain`, a `:shared:compileCommonMainKotlinMetadata` step in CI's `build` job (read).

## 2. Every file, its imports and its JVM-only uses

All 12 under `app/src/main/java/com/zynergylabs/forager/app/domain/`. Imports other than the package's own are listed.
"Reaches" is what the file names in code outside itself, not KDoc (read, each file whole; closure confirmed by the trial
compile, section 10).

| Layer | File | Lines | Imports | Reaches outside the moved and shared set | JVM-only uses |
|---|---|---|---|---|---|
| 3 | `FixProvider.kt` | 39 | none | nothing (`isNetworkProviderTimestamp` is shared) | none |
| 3 | `RecordTrackPointsUseCase.kt` | 17 | `model.TrackPoint` | nothing (`TrackRepository` is shared) | none |
| 3 | `EndTrackUseCase.kt` | 10 | none | **`SystemCurrentTimeProvider`** (`:6`, the default), which the leaves kept in `:app` | none of its own |
| 3 | `StartTrackUseCase.kt` | 30 | `model.Track`, **`java.util.UUID`** (`:4`) | **`SystemCurrentTimeProvider`** (`:17`, the default) | `UUID.randomUUID()` (`:18`, the default) |
| 3 | `RecordingKeptTail.kt` | 76 | `model.TrackPoint`; `kotlinx.coroutines.flow` `MutableStateFlow`, `StateFlow`, `asStateFlow`, `update` (`:4`-`:7`) | nothing (`excludeNetworkProviderFixes` is shared) | none |
| 3 | `RouteLookahead.kt` | 44 | `model.LatLng`, `kotlin.math.hypot` | nothing (`GeoDistance`, `SELF_JOIN_EPSILON_METERS` are shared) | none |
| 3 | `model/ReturnToStartInfo.kt` | 60 | `domain.ShownHeight` (shared) | nothing | none |
| 4 | `ComputeReturnToStartUseCase.kt` | 25 | `model.LatLng`, `model.ReturnToStartInfo`, `model.TrackPoint` | nothing | none |
| 4 | `LocationTracker.kt` | 96 | `kotlinx.coroutines.flow.Flow` (`:3`) | nothing | none |
| 4 | `OffTrackJudge.kt` | 139 | `model.LatLng`, `model.TrackPoint`, `kotlin.math.hypot` | nothing | none (`Double.MAX_VALUE` is common) |
| 5 | `LiveFixGate.kt` | 85 | none | nothing | none |
| 5 | `NavigationReadout.kt` | 117 | none | nothing | none |

KDoc names `:app` declarations (`LocationProvider`, `CompassProvider`, `ComputeTrueHeadingUseCase`, `routeHome`,
`CreateMushroomLogEntryUseCase`, `DeletePlannedTripUseCase` and others); the compiler does not resolve KDoc, as in the
earlier pieces (read).

**What the compiler refuses, measured (trial 0: the 12 moved unedited).** `:shared:compileCommonMainKotlinMetadata`
failed with exactly four `e:` lines: `EndTrackUseCase.kt:6:52` and `StartTrackUseCase.kt:17:52` "Unresolved reference
'SystemCurrentTimeProvider'", `StartTrackUseCase.kt:4:8` "Unresolved reference 'java'", `StartTrackUseCase.kt:18:47`
"Unresolved reference 'UUID'". `:shared:compileKotlinJvm` failed with the two `SystemCurrentTimeProvider` lines only: the
JVM compile accepts `java.util.UUID`, which is what CI's metadata step exists to catch (leaves report, section 16 item 7).

## 3. Every edit, and why it does not change behaviour

### 3.1 `internal` names used from `:app` (two, not R-1's one)

`git grep` over `app/src` (read):

| Declaration | `:app` users outside the moved files | Edit |
|---|---|---|
| `metersToPolyline` (`OffTrackJudge.kt:123`) | main: `wayhome/WayHomeOffTrail.kt:10`, `:77`; tests: none | `internal` removed |
| `lookaheadIndex` (`RouteLookahead.kt:18`) | main: `RouteHome.kt:179`, `wayhome/WayHomeAhead.kt:9`, `:37`; tests: none | `internal` removed |
| `offLineMeters` (`RouteLookahead.kt:35`) | none (only `lookaheadIndex` calls it) | stays `internal` |

Top-level functions: the JVM name is not mangled for `internal` top-level functions, so callers' bytecode does not change
(measured: no `:app` class other than those in section 6 differs).

### 3.2 `StartTrackUseCase` and `EndTrackUseCase`: the clock and the id defaults

Both default `currentTime` to `SystemCurrentTimeProvider`, which stays in `:app` by the owner's leaves answer (the clock
split, RECORD -2248), and `StartTrackUseCase` defaults `idGenerator` to `{ UUID.randomUUID().toString() }`. R-1 named the
`UUID` only. Proposed (Q3 (a), section 9): **remove the three defaults**; the one production construction site of each,
`AppContainer.kt:435` and `:437`, passes them explicitly:

```kotlin
val startTrackUseCase = StartTrackUseCase(trackRepository, SystemCurrentTimeProvider, { java.util.UUID.randomUUID().toString() })
val endTrackUseCase = EndTrackUseCase(trackRepository, SystemCurrentTimeProvider)
```

The fully qualified `java.util.UUID` keeps every other line of the 638-line `AppContainer.kt` where it is (an import line
shifted every line number and made 17 of its classes differ in debug line tables; measured, then changed). Every test
construction already passes `currentTime` and `idGenerator` (read: nine `StartTrackUseCase(` sites, all naming both;
`EndTrackUseCase` is constructed nowhere in tests). **Measured:** with this edit, `AppContainer.class` is the only
`AppContainer` class that differs, and only in the two constructor calls (the same `SystemCurrentTimeProvider.INSTANCE`
and a lambda `startTrackUseCase$lambda$0` calling `java.util.UUID.randomUUID().toString()`, where before the synthetic
default constructor did both). Same object, same call, same string. Not chosen: (b) `expect`/`actual` for both; (c)
`kotlin.uuid.Uuid.random()` (a different generator; whether it needs an opt-in at 2.4.21 not checked).

### 3.3 `FixProvider`: the new value

Proposed name **`CORE_LOCATION`** (the owner's description, RECORD -249: "a new value meaning Core Location,
accuracy-gated, allowed to act"). Three lines change in `FixProvider.kt`, beside its KDoc:
- the enum gains `CORE_LOCATION` after `UNKNOWN` (last, so the existing three keep their ordinals);
- `mayAct` becomes `this == FixProvider.GPS || this == FixProvider.CORE_LOCATION`;
- `disagreesWithTimestampRule`, an exhaustive `when` (the only `when` on `FixProvider` in the repository, read), gains
  `FixProvider.GPS, FixProvider.CORE_LOCATION -> isNetworkProviderTimestamp(timestampEpochMillis)`: a fix allowed to act
  disagrees with the stored-point rule when it carries milliseconds. The rule's own output never does (section 4).

Behaviour on Android: unchanged, because Android never produces the value (section 5).

### 3.4 The new shared function (section 4)

A new file in `commonMain`, `domain/CoreLocationFix.kt` (about 60 lines with KDoc): the constant, a small result class
and one function. Its tests are a new class in `:app`'s test tree (section 7).

## 4. The iOS rule: the function and its tests

```kotlin
/** The owner (Forager-iOS RECORD -249): "20 m (Recommended)", a starting value; one constant so a measured iPhone figure replaces it. */
const val CORE_LOCATION_MAX_ACCURACY_METERS = 20f

data class CoreLocationFixTreatment(val provider: FixProvider, val timestampEpochMillis: Long)

/** null: an invalid fix (negative or NaN accuracy, Apple's "latitude and longitude are invalid"), to be dropped. */
fun coreLocationFixTreatment(horizontalAccuracyMeters: Float, timestampEpochMillis: Long): CoreLocationFixTreatment? {
    if (horizontalAccuracyMeters.isNaN() || horizontalAccuracyMeters < 0f) return null
    return if (horizontalAccuracyMeters <= CORE_LOCATION_MAX_ACCURACY_METERS) {
        CoreLocationFixTreatment(FixProvider.CORE_LOCATION, /* Q2 */ timestampEpochMillis.floorDiv(1_000L) * 1_000L)
    } else {
        CoreLocationFixTreatment(/* Q1 */ FixProvider.UNKNOWN, timestampEpochMillis)
    }
}
```

The shape and the parts the dispatch fixes: at or under the threshold, the new value and whole seconds; over it, a value
that may not act and the milliseconds kept. **Two parts are not fixed by any word I can find, and are the owner's
(section 9):** the value an over-threshold fix carries (shown as `UNKNOWN`, a placeholder), and the rounding direction
(shown as down, a placeholder). The invalid case (negative or NaN) is the planner's (Q4): Apple documents a negative
`horizontalAccuracy` as an invalid position (R-1 section 3.3), and a negative number is "at or under 20", so without
this line an invalid fix would pass and act. The accuracy is taken as a `Float`, the type `LocationFix.Update` carries
and every gate compares (`LiveFixGate.kt:83`), so the rule judges the number the rest of the app will see; the adapter
converts Core Location's `Double` first (G's half). Converting seconds since 1970 to milliseconds is also the adapter's.

**Why the rounding is at the fix, and what that does.** A stored point is the fix as `fix.toTrackPoint()`
(`LocationTracker.kt:70`), timestamp unchanged, so rounding the fix is rounding where it is stored, and the live fix
carries the same time: its age (`ageMillis`) reads up to 999 ms older if rounded down, and up to 499 ms in the future
(a negative age) if rounded to the nearest (inferred from the arithmetic). The live HUD's thresholds are 30 s and 5 min
(`NavigationReadout.kt:110`-`:111`).

**A failing fix that lands on a whole second** (1 in 1,000 if milliseconds are uniform; inferred) is kept with its
milliseconds, as the owner said, and then reads as a kept point by the stored-point rule. Android has the same case (one
network fix on a whole second in 1,969 walk fixes, R-1 section 3.2). Not changed here.

**Proposed tests,** a new `app/src/test/.../domain/CoreLocationFixTest.kt`, JUnit 4 as every test of the moved files,
with no name holding a character Kotlin/Native refuses (so the iOS repository can copy it):
1. at exactly 20 m: `CORE_LOCATION`, timestamp on the whole second;
2. at the next `Float` above 20 m: the over-threshold value, timestamp unchanged;
3. at 0 m: passes;
4. negative and NaN accuracy: `null`;
5. a timestamp at `.183` and one at `.999`: the rounded values (the second tells the two directions of Q2 apart);
6. a whole-second timestamp: unchanged;
7. the passing value acts (`mayAct`, `acceptLiveFix` at 19 m) and the failing one does not;
8. a rule-made passing fix does not disagree with the timestamp rule (`disagreesWithTimestampRule` false);
9. **the recorded fixes:** the 94 simulated fixes of Forager-iOS probe A (run 46998655224, artifact `probe-a`,
   `fixes.tsv`: 94 rows, horizontal accuracy 5.0 m in all 94, a non-zero millisecond part in all 94; measured from the
   downloaded file) as a fixture: before the rule every one reads as a network fix (`isNetworkProviderTimestamp`), after
   it none does, and their points survive `excludeNetworkProviderFixes`. This is the test -256 asks for. It shows the
   rule on simulator values only; a real iPhone's accuracy and timestamps are unknown (R-1 section 3.5).

## 5. Where `FixProvider` is persisted or switched on, and Android meeting the new value

- **Persisted: nowhere** (read). `FixProvider` has no `valueOf`, `.name`, `entries` or `values()` use anywhere in `app/src`
  or `shared/src`; `TrackPointEntity` has no provider column (`TrackPointEntity.kt:32`-`:44`); the backup code
  (`data/backup/`, eight files) names no provider; `AndroidLocationTracker`'s logs print the platform's provider string
  (`:84`, `:98`), not the enum. Its own KDoc: "**never stored**" (`FixProvider.kt:17`). **So no schema, migration or
  backup-format change**, and the stability of the database's identity hash is untouched.
- **Switched on:** one exhaustive `when` (`FixProvider.kt:35`, section 3.3). `fixProviderOf` (`AndroidLocationTracker.kt:144`)
  is a `when` on the platform's string and only produces `GPS`, `NETWORK`, `UNKNOWN`; its test asserts that `null`,
  "fused" and "passive" give `UNKNOWN` (`AndroidLocationTrackerTest.kt:204`-`:207`). No test iterates the enum (read).
- **Read through `mayAct`:** `LiveFixGate.kt:82`, `OffTrackJudge.kt:85`, `ReturnWatch.kt:314`, `BackByWatch.kt:129`,
  `SundownWatch.kt:230`, `wayhome/WayHomeOffTrail.kt:67`, `wayhome/WayHomeWatch.kt:165`,
  `ui/track/TrackRecordingLocationFixes.kt:115` (read). On Android each would treat `CORE_LOCATION` as GPS.
- **How Android could ever see one: it cannot** (read). Only an in-memory `LocationFix.Update` carries a provider, and
  Android's only tracker never makes this value. A backup restored from an iPhone carries points, not providers: a
  passing iOS point arrives on a whole second and is kept, a failing one arrives with milliseconds and is left out, by
  the same timestamp rule on both apps. That is what "Encode like Android" was chosen for (Forager-iOS RECORD -249).

## 6. Compose `$stable`, the stability file, and cross-module smart casts

**Method** as the leaves (section 5 there): Compose reports switched on by a local, uncommitted block; every `:app`
class's static `$stable` read by `ReadStable.java` with `:app`'s debug runtime classpath and `android.jar` (1,144
classes in the base, 1,133 in the trial, no load errors).

**What loses `$stable` (measured).** 11 classes the 12 files declare carried one: **8 with `0`**
(`ComputeReturnToStartUseCase`, `EndTrackUseCase`, `StartTrackUseCase`, `LocationFix.PermissionDenied`,
`LocationFix.Update`, `OffTrackVerdict`, `RecordingKeptTail`, `model.ReturnToStartInfo`) and **3 with `8`** (`KeptTail`,
`OffTrackJudge`, `RecordTrackPointsUseCase`). The enums carry none.

**Without listing them (trial 1):** 5 `:app` classes go from `0` to `8`: `ReturnWatchState`, `ShownPosition.Approximate`,
`.LastKnown`, `.Precise`, `AvailabilityScreenNavigation`; 6 composables' 12 parameters go from "decided at run time" to
unstable: `NavigationHud` and `NavigationInfo` (`liveFix`, `approximateFix`, `lastKnownFix`), `rememberShownPosition`
(the same three), `rememberTrueHeading` (`liveFix`), `TrailheadControls` and `ControlPill` (`returnToStart`).

**With the 8 added to `app/compose-stability-shared.conf` (trial 2), the mechanism the owner accepted for the leaves
("a Compose stability configuration in `:app` listing the moved stable classes", RECORD -2248):** every `:app` class's
`$stable` equals the base's, all 1,133; the 12 parameters read `stable`; metrics: skippable composables 994 and 994,
known-stable arguments 18,767 to 18,786, unknown 1,088 to 1,069, known-unstable 132 and 132. Unlike the leaves, **no
`:app` class stays changed**. The 3 unstable classes are not listed. No build-file change: the file and its
`composeCompiler` block already exist; only lines are added.

**Measured, not asked:** after appending the 8 lines, `:app:compileDebugKotlin` reported UP-TO-DATE; only `--rerun`
recompiled it with the file read. So the stability file's content does not appear to be an input of the Kotlin compile
task. CI builds from a fresh checkout and is not affected; a local incremental build after editing only that file is.
Reported, not changed.

**Cross-module smart casts: one, in a test, harmless** (measured). The trial's `:app` main and unit-test sources compiled
with no `e:` line. Kotlin `w:` lines for `:app` sources, base against trial, sorted: 1,684 and 1,683; the one gone is
`LiveHeightTestSupport.kt:20:43` "Unnecessary non-null assertion (!!) on a non-null receiver of type 'Double'":
`fix.altitude!!` after `fix.altitude == null ->`, where `LocationFix.Update` is now in another module, so the property is
no longer smart-cast and the `!!` is no longer redundant. Same result. **Main code:** every `:app` class file compared
by hash, then the differing ones by normalized `javap -c -p`: 18 differ (AppContainer, section 3.2; seven classes'
`<clinit>` and ten composable files, all the run-time `$stable` reads of `LocationFix.Update` and `ReturnToStartInfo` gone
and `changedInstance` replaced as the leaves saw), and no other instruction changed. So no `isOwnMarkerOf`-like change
this time (inferred from that tally: every removed or added instruction is a `$stable` read, its mask arithmetic, a
`changed`/`changedInstance` call or a branch offset).

## 7. Tests that exercise each moved file (for the iOS copies later)

No test moves. Counts are test files under `app/src/test` naming the file's declarations (`git grep -l`, read). Direct
classes scanned by script: cases, names Kotlin/Native refuses (`, ( ) % & ? # * @ $ | ~ {`), JVM-only APIs.

| File | Test files naming it | Direct tests: cases, refused names, APIs |
|---|---|---|
| `FixProvider` | 125 | none of its own; values asserted in `AndroidLocationTrackerTest`, `ApproximateReadingNeverDecidesTest` |
| `LocationTracker` | 137 | `LocationFixAgeTest` 2, 0; `LocationFixToTrackPointTest` 2, 1; JUnit 4 |
| `LiveFixGate` | 2 | `LiveFixGateTest` 3, 2, JUnit 4 |
| `NavigationReadout` | 18 | `NavigationReadoutTest` 5, 4; `ArrivalTest` 3, 3; JUnit 4 |
| `OffTrackJudge` | 8 | `OffTrackJudgeTest` 12, 6, JUnit 4; also `ReturnWatch*`, `WayHomeOffTrailTest` (`metersToPolyline`) |
| `ComputeReturnToStartUseCase` | 23 | `ComputeReturnToStartUseCaseTest` 3, 0, JUnit 4 |
| `RecordTrackPointsUseCase` | 0 by name | through `AppContainer` in service tests (inferred) |
| `EndTrackUseCase` | 1 (KDoc only) | through `AppContainer` (`TrackRecordingServiceTest`, inferred) |
| `StartTrackUseCase` | 9 | none of its own; ViewModel tests construct it |
| `RecordingKeptTail` | 3 | `RecordingKeptTailTest` 8, 6, JUnit 4 |
| `RouteLookahead` | 0 by name | through `RouteHomeTest` and the way-home tests (inferred) |
| `ReturnToStartInfo` | 3 | through `ComputeReturnToStartUseCaseTest` and the strip tests |
| new `CoreLocationFix` | (new) | `CoreLocationFixTest`, section 4, about 10 cases |

None uses `@RunWith`; `OffTrackReminderCheckTest` (6, 5) also imports `kotlinx.coroutines.runBlocking`.

## 8. Mechanism prediction for step 3 (with the proposals of section 9 taken)

Written before anything is run on the branch; the trial informs it and is named where it does. Final numbers for E1
and E2 are pre-registered in a commit before their runs.

1. **Compile.** No ` e: ` line in any job. `:shared:compileCommonMainKotlinMetadata` green in the `build` job (trial).
   Sorted `w:` lines for `:app` Kotlin sources equal the baseline's but for `LiveHeightTestSupport.kt:20` gone (trial).
   Actionable-task counts equal the baseline's job for job (no task, dependency or plugin added; inferred).
2. **E1.** Every baseline row equal; the only new rows are `CoreLocationFixTest`'s, all passing, in both unit-test tasks
   that run the full list (not `testDebugUnitTestOlderSdks`, whose class list is fixed); a control shown to fail.
3. **E3.** 29 `:app` class files leave (trial, listed by hash), among them `FixProviderKt$WhenMappings`, `FixFreshness`,
   `LocationFix$Update`; 31 join `:shared` (the 29, `CoreLocationFixKt`, `CoreLocationFixTreatment`). In the APK they sit
   in the dex holding `:shared`'s classes, with no `:app` class; dex file count unchanged (inferred).
4. **`$stable`:** as trial 2: every `:app` class equal to the base; the 12 parameters `stable`; skippable 994.
5. **`:app` bytecode:** 18 classes differ as in section 6, nothing else.
6. **Verifiers:** both "Verified" lines with the baseline's module count; release, Street, lint, route cutter, map style,
   tile worker green; lint's issues equal.
7. **E2, on a throwaway `shared-fix-rule-revert`, one commit, two plants:**
   - **`OffTrackJudge`:** `offReadings >= OFF_TRACK_MIN_READINGS` becomes `offReadings >= 1`. Provisional red:
     `OffTrackJudgeTest` "three readings are needed, not only 15 s" ("two readings 20 s apart are not enough"). Other
     reds outside that class (the `ReturnWatch` tests drive the judge) not yet traced; named before the run.
   - **The new rule:** the passing branch keeps the milliseconds. Provisional reds: tests 1, 5, 8 and 9 of section 4.
8. **The metadata step's control** is the leaves' (`shared-leaves-metadata-control`, run 47141906514); not repeated unless
   asked. Trial 0 shows the step would refuse this piece's `java.util.UUID` (section 2).
9. **The pin:** the move commit and `git rev-parse <commit>:shared`, for Forager-iOS.

## 9. Questions (the work stops here)

**For the owner** (the planner's reading is labelled where given; no option is marked Recommended where it would depart
from a word already given, and none here does):
- **Q1, a Core Location fix over the threshold: which provider value?** The owner's words fix the passing case only ("a
  new value meaning Core Location, accuracy-gated, allowed to act"); the dispatch says "over it: not allowed to act".
  `LocationFix.Update.provider` has no default ("Must always say", RECORD -558), so the fix needs one.
  (a) **`UNKNOWN`**: already may not act and is never stored; but its KDoc says it is "the honest answer to a case that
  has not happened yet rather than a fallback that fires" (`FixProvider.kt:13`-`:14`), and on iOS it would fire for every
  fix over 20 m, so that sentence would be rewritten for iOS. (b) **A second new value** (for example
  `CORE_LOCATION_COARSE`), may not act: says what the fix is, keeps `UNKNOWN`'s meaning, adds a fourth `when` branch. (c)
  `NETWORK`: not proposed; Core Location reports no source (R-1 section 3.3), so it would be a guess.
- **Q2, "rounded to whole seconds": down, or to the nearest?** (a) **Down** (drop the milliseconds): a stored time is never
  later than the fix's own; `ageMillis` never goes negative from it. (b) **To the nearest**, half up: a time moves up to
  499 ms later, so the live fix's age can read negative (the case `ageMillis`'s KDoc, `LocationTracker.kt:90`-`:94`, calls clock skew).
  Either keeps the order of points (non-decreasing), and either makes two fixes in one second share a stamp (nothing
  keys on it: `TrackPointEntity`'s key is a generated id). My reading, labelled: (a), for the age.

**For the planner (technical):**
- **Q3, the defaults of section 3.2:** (a) removed, `AppContainer` passing both (measured: same object, same call);
  (b) `expect`/`actual`; (c) keep both use cases in `:app` for now.
- **Q4, an invalid accuracy** (negative or NaN): the rule returns `null` and the adapter drops the fix (proposed), or the
  adapter filters before calling the rule.
- **Q5, the name `CORE_LOCATION`** and the file `CoreLocationFix.kt`; the rule's tests in `:app`'s test tree like every
  other moved file's (`shared/build.gradle.kts`: "No tests live here").

Modular-code answers: the 12 files and sizes in section 2, none over 800 or changing size beyond a line; `FixProvider.kt`
39 to about 45 lines; one new file of about 60 lines with one job (the iOS rule) and one new test class; `AppContainer.kt`
638 lines, two lines edited, no split needed (a fix of a few lines, not a capability). Nothing order-dependent moves (no
composable, no Back handler, no effect).

## 10. What was run locally, and where

Scratch worktrees of this clone under the session's scratchpad, detached at `3ee68aaa5`, never committed or pushed;
Gradle 9.7 with JDK 21 from `Android/env.sh`, CPU only.
- Base: `:app:compileDebugKotlin` and `:app:compileDebugUnitTestKotlin --rerun-tasks` with a local Compose reports block.
- Trial 0: the 12 `git mv`'d, unedited (four files restored over the trial from `HEAD` and then restored back from copies
  saved before, the edits confirmed present afterwards): the metadata and JVM compiles of section 2.
- Trial 1: the edits of section 3, the placeholder rule of section 4; metadata, `:shared:jvmJar`, `:app` main and unit-test
  compiles, BUILD SUCCESSFUL, no `e:` line.
- Trial 2: trial 1 plus the 8 stability lines; trial 3: the fully qualified `UUID` in `AppContainer`.
- Reading `$stable`: `ReadStable.java`; reports: `stab.py`; class hashes and `javap` tallies by shell; probe A's
  `fixes.tsv` downloaded with `gh run download` into its own folder, read with `awk`. No downloaded code run.

## 11. Disclosures

**Confirmed against inferred.** Confirmed by reading: the base; the 12 files whole; the `internal` users, the
construction sites, every `FixProvider` read and switch, the backup code, by `git grep`; probe A's fixture. Confirmed by
measuring (scratch): what the compiler refuses unedited; that the edited set compiles for common metadata and JVM and
`:app` main and tests compile against it; `$stable` of every `:app` class in three builds; the Compose reports and
metrics; the warnings; `AppContainer`'s bytecode change; the 29 classes leaving and 31 joining. Inferred: that the
composable changes are work and not output; the dex layout; the verifiers; that no test iterating the enum exists
elsewhere than `app/src/test` (`androidTest` not searched for it).

**Could not determine.** Anything on an iPhone: its accuracy scale, its timestamps, whether a real fix ever reports a
negative accuracy (R-1 section 3.5); the iOS compile of this piece (the iOS repository's half); whether the stability
file's content is meant to be a compile input (section 6, observed once); which committed tests beyond
`OffTrackJudgeTest` see the judge's plant (to be traced and named before that run).

**Premises that were wrong.**
- R-1 layer 3, "`StartTrackUseCase`: `UUID`" as the only edit: also the `SystemCurrentTimeProvider` defaults in
  `StartTrackUseCase` and `EndTrackUseCase`, which the leaves' clock split left in `:app` (after R-1 was written).
- R-1 layer 4, "one `internal` to public": two, `metersToPolyline` and `RouteLookahead`'s `lookaheadIndex` (layer 3).
- R-1 F-B, `metersToPolyline` "used by `wayhome/WayHomeOffTrail.kt`, `wayhome/WayHomeProgress.kt`, `nextturn/WayBranches.kt`
  and `RouteLookahead.kt`": today only `WayHomeOffTrail.kt` (read, `git grep` at `3ee68aaa5`).
- The dispatch's "a new enum value can break an exhaustive `when`, a stored column, a backup": none of the three is
  reached; the one exhaustive `when` is in the same file and gains a branch.
- "Three [smart casts] bit the leaves": here one, in a test, with the same result.

**Decided beyond scope.** The scratch worktrees and the local-only build-file block (Compose reports); the trial's
placeholder rule (both its open parts are Q1 and Q2, chosen by nobody); downloading probe A's artifact from Forager-iOS
(read only). Nothing moved on the branch.

# The move: the owner's answers, then the mechanism prediction, written before the move

The owner's words, RECORD -2258 on `records-after-173` (read from the file), verbatim choices: the provider an iOS fix
over the threshold carries, **"A second new value (Recommended)"** ("a value that may not act, saying exactly what it is";
rejected: "UNKNOWN"); the rounding, **"Round down (Recommended)"** ("a stored time never later than the fix's own";
rejected: "Round to nearest"). The planner's technical calls in the same entry: Q3 (a), the defaults removed and
`AppContainer` passing both; Q4, a negative or NaN accuracy returns no fix; Q5, the names `CORE_LOCATION` and
`CORE_LOCATION_COARSE`, the file `CoreLocationFix.kt`, the tests in `:app`'s test tree; the eight classes added to the
stability file. Relayed by the planner with: E2 reds named in `OffTrackJudge` and in the new rule, including a planted
rounding-up and a planted threshold change; tests with probe A's fixture shape, exactly 20 m, just over, invalid
accuracy, timestamps with and without milliseconds.

## 12. Base, and what the move commit will hold

- `origin/pre-main` is still `3ee68aaa5`; `shared-fix-rule` is `deef91cb6` (the report) plus this section. (read)
- The move commit, exactly:
  - `git mv` of the 12 files of section 2 to `shared/src/commonMain/kotlin/...`, packages unchanged;
  - `OffTrackJudge.kt` and `RouteLookahead.kt`: `internal` removed from `metersToPolyline` and `lookaheadIndex` (3.1);
  - `StartTrackUseCase.kt`: the `java.util.UUID` import and the three defaults removed; `EndTrackUseCase.kt`: its default
    removed (3.2); `AppContainer.kt:435` and `:437` pass `SystemCurrentTimeProvider` and
    `{ java.util.UUID.randomUUID().toString() }`, no import added;
  - `FixProvider.kt`: `CORE_LOCATION` and `CORE_LOCATION_COARSE` appended after `UNKNOWN`, each with a one-line KDoc, and
    one KDoc paragraph on the iOS values; `mayAct` true for `GPS` and `CORE_LOCATION`; `disagreesWithTimestampRule`'s
    `when` pairs `CORE_LOCATION` with `GPS` and `CORE_LOCATION_COARSE` with `NETWORK` (a coarse fix keeps its
    milliseconds, so its stored point reads as a network fix, as the owner's "keeps its milliseconds" means it to);
  - new `shared/.../domain/CoreLocationFix.kt` (42 lines): `CORE_LOCATION_MAX_ACCURACY_METERS = 20f`,
    `CoreLocationFixTreatment`, `coreLocationFixTreatment` (at or under 20 m: `CORE_LOCATION`, timestamp
    `floorDiv(1_000) * 1_000`; over: `CORE_LOCATION_COARSE`, timestamp unchanged; negative or NaN: `null`);
  - new `app/src/test/.../domain/CoreLocationFixTest.kt` (222 lines, 11 tests, JUnit 4, no name with a character
    Kotlin/Native refuses): the threshold is 20; exactly 20 m acts; 0 m acts; the next `Float` above 20 m is coarse and
    keeps `+183` ms; -1, -infinity and NaN give `null`; `+1`, `+183`, `+500`, `+999` ms round down to the same second;
    whole seconds unchanged, passing or coarse; the live gate takes 19 m and refuses a coarse 21 m; no rule-made fix
    disagrees with the timestamp rule; a coarse point is left out by `excludeNetworkProviderFixes`; probe A's 94 fixes
    (the artifact's rows with their printed times and accuracies) all read as network fixes before the rule and none
    after it, 94 kept;
  - `app/compose-stability-shared.conf`: the 8 classes of section 6.

## 13. Mechanism prediction (nothing below has run on the move commit)

What informs it: the trial of section 10, rebuilt with the final code, and one local run of the whole unit suite with the
three plants below applied (Gradle, `testDebugUnitTest`, in the scratch worktree, compile log clean, plants then restored
from copies saved before and confirmed absent). That local run also showed **five tests failing locally whatever the
code**: `RouteCardOnNavigationCardFont20EveningTest`, `RouteCardOnNavigationCardShortFont20EveningTest`,
`RouteCardOnNavigationCardShortFont20AfterSunsetTest`, `RouteCardSundownStepsAsideFont20Test` and
`NextTurnRightPartSettlesTest`, each on a "precondition: … sundown line … expected:<0> but was:<1>", the same five on a
clean `3ee68aaa5` worktree (measured), so a property of this machine, not of any change here; PR #523's CI was green on
them. They are not touched and are left out of the reds below; in CI they are predicted to pass.

1. **Compile.** No ` e: ` line in any job. `:shared:compileCommonMainKotlinMetadata` `BUILD SUCCESSFUL` in the `build`
   job. Sorted `w:` lines for Kotlin sources in build and Street equal the baseline's but for
   `LiveHeightTestSupport.kt:20:43` "Unnecessary non-null assertion" gone. Actionable-task counts equal the baseline's
   job for job.
2. **E1.** Against the baseline run 47241101271 (`shared-fix-rule-baseline` at `deef91cb6`, whose code is `pre-main`'s):
   every baseline row present with the same outcome; the only rows not in the baseline are `CoreLocationFixTest`'s 11,
   all `pass`, in `testDebugUnitTest` only (not in `testDebugUnitTestOlderSdks`). A control (one outcome flipped, one row
   deleted) is detected. Street: its counts are the baseline's plus 11 tests, no failure.
3. **E2, on a throwaway `shared-fix-rule-revert` from the move commit, one commit, three plants:**
   - **P1, `OffTrackJudge.next`:** `offReadings >= OFF_TRACK_MIN_READINGS` becomes `offReadings >= 1`. **Red, one:**
     `OffTrackJudgeTest` "three readings are needed, not only 15 s", "two readings 20 s apart are not enough"
     (`OffTrackJudgeTest.kt:139`). The other eleven cases feed a reading a second, so they reach three readings by 15 s
     and stay green; no other class sees it (local run).
   - **P2, the threshold:** `horizontalAccuracyMeters <= CORE_LOCATION_MAX_ACCURACY_METERS` becomes `<`. **Red, one:**
     `CoreLocationFixTest` "a fix at exactly 20 m may act", "expected:<CORE_LOCATION> but was:<CORE_LOCATION_COARSE>".
     Green: "the threshold is the owner's 20 m" (the constant is unchanged), every other case (none other sits on 20).
   - **P3, rounding up:** `timestampEpochMillis.floorDiv(1_000L) * 1_000L` becomes
     `(timestampEpochMillis + 999L).floorDiv(1_000L) * 1_000L`. **Red, one:** `CoreLocationFixTest` "a passing timestamp
     with milliseconds is rounded down to its own second and never up", "expected:<1796256069000> but
     was:<1796256070000>". Green: the whole-second case (`+999` on a whole second floors back), probe A (still whole
     seconds, still kept), the disagreement case.
   - So **three reds in `testDebugUnitTest`** in the build job and the same three in Street, none in
     `testDebugUnitTestOlderSdks`. A red outside the three is a miss and will be reported as one.
4. **E3.** 29 `:app` classes leave the APK's `:app` dex files and sit, with `CoreLocationFixKt` and
   `CoreLocationFixTreatment`, in the dex holding `:shared`'s classes, which holds no `:app` class; dex file count
   unchanged. `FixProvider` has five constants.
5. **`$stable`,** measured again locally on the move commit against the base as in section 6: every `:app` class equal;
   the 11 moved classes have none; the 12 parameters read `stable`; skippable 994.
6. **`:app` bytecode:** the 18 classes of section 6 differ, nothing else (compared again on the move commit's classes).
7. **Verifiers.** Both "Verified" lines in build and Street with the baseline's module count; lint's issues equal;
   release, route cutter, map style, tile worker green.
8. **The pin:** the move commit and its `shared` tree, after its CI run is green.

## 14. The move, as built

- **`7e0ec11ec5a6faa49183bf57e41c9287adf2aa7c`** on `shared-fix-rule`, after `2835d4f0d` (sections 12 and 13, pushed first).
  `git diff --stat -M 2835d4f0d 7e0ec11ec`: 16 files: the 12 renames, `CoreLocationFix.kt` and `CoreLocationFixTest.kt`
  added, `AppContainer.kt` (two lines) and `app/compose-stability-shared.conf` (eight lines) edited. Against the
  originals, seven moved files are byte-identical renames (`LocationTracker`, `LiveFixGate`, `NavigationReadout`,
  `ComputeReturnToStartUseCase`, `RecordTrackPointsUseCase`, `RecordingKeptTail`, `ReturnToStartInfo`); `OffTrackJudge`
  and `RouteLookahead` differ by one keyword each, `EndTrackUseCase` by one line, `StartTrackUseCase` by two lines and
  the import, `FixProvider` by the lines of section 12. (read, `diff` against the `HEAD~` blobs)
- Built locally first: `:shared:compileCommonMainKotlinMetadata :shared:jvmJar :app:compileDebugUnitTestKotlin`, BUILD
  SUCCESSFUL, no `e:` line.
- **For Forager-iOS to pin:** commit **`7e0ec11ec5a6faa49183bf57e41c9287adf2aa7c`** (CI run 47242285610, green),
  `git rev-parse 7e0ec11ec:shared` = **`1c701b232488d7a0ae7ad4efacef69f5f607805b`**. The report commits after it change
  nothing under `shared/`.

## 15. Evidence (step 3), against the predictions of section 13

### Runs, all `workflow_dispatch` started by hand

- **Baseline, run 47241101271**, `shared-fix-rule-baseline` (a throwaway pointer at `deef91cb6`, whose code is
  `pre-main`'s). Success on attempt 1. Read: build 144732588716, Street 144732588600, release 144732588492, lint
  144732588539, and their artifacts.
- **Move, run 47242285610**, `shared-fix-rule` at `7e0ec11ec`. **Success on attempt 1**, every job. Read: build
  144735888489, Street 144735888584, release 144735888410, lint 144735888475.
- **Planted, run 47242291031**, `shared-fix-rule-revert` at `d022f1713` (one commit on the move: P1, P2 and P3, never
  merged). Failure, as planted. Its Street job (144735904282) failed in attempt 1 before compiling anything, on "Plugin
  [id: 'org.jetbrains.kotlin.android', version: '2.4.21', apply: false] was not found" (an outside resolution failure, as
  the leaves saw three times). I asked for that job alone to be rerun (`gh run rerun --job`); the run's attempt 2 lists
  every job under new ids. Its Street job 144747593960 compiled and failed as planted; its build job 144747597216 reads
  the same as attempt 1's (same durations and counts), so I take it as attempt 1's result shown again (inferred).

Scripts (scratch, not committed): the leaves' `cases.py`, `cmp.py`, `dexdiff.py`; `ReadStable.java`, `stab.py`; job
logs through the REST API. Downloads each in their own folder; Python with `-I`.

### 1. Compile: **held**

No ` e: ` line in any job of the three runs. Actionable tasks equal job for job: build "47 executed", the metadata step
"4 executed", tests "42: 24 executed, 18 up-to-date"; Street 47 and "42: 15 executed, 27 up-to-date". No `FROM-CACHE`.
`:shared:compileCommonMainKotlinMetadata` `BUILD SUCCESSFUL in 4s` on the move. Sorted Kotlin `w:` lines: build 1,711 to
1,710 and Street 1,682 to 1,681, the one gone in each being `LiveHeightTestSupport.kt:20:43` "Unnecessary non-null
assertion", as predicted; release and lint 52 and 52, equal. (The build log's task lines are one fewer only because the
baseline's console printed `> Task :shared:compileKotlinJvm` twice, once again before its warnings.)

### 2. E1, per-case list: **held**

Baseline 7,683 rows (7,659 `testDebugUnitTest`, 24 `testDebugUnitTestOlderSdks`); move 7,694: every baseline row present
with the same outcome, and the only new rows are `CoreLocationFixTest`'s 11, all `pass`, in `testDebugUnitTest`.
Control, same script (row 100 flipped, row 200 deleted): detected. Street "1157 suites: {'tests': 7653, … 'failures': 0}"
to "1158 suites: {'tests': 7664, … 'failures': 0}", eleven more. The five tests that fail on this machine whatever the code
(section 13) pass in both CI runs.

### 3. E2, the planted changes: **held, exactly as predicted**

Build job (144735904807) log read first: no ` e: ` line, the compiles ran; then "7670 tests completed, 3 failed, 24
skipped". The per-case list (artifact `unit-test-report`, 7,694 rows) has exactly three failures, all `testDebugUnitTest`:
- P1: `OffTrackJudgeTest` "three readings are needed, not only 15 s", "two readings 20 s apart are not enough"
  (`OffTrackJudgeTest.kt:139`).
- P2: `CoreLocationFixTest` "a fix at exactly 20 m may act", "expected:<CORE_LOCATION> but was:<CORE_LOCATION_COARSE>"
  (`CoreLocationFixTest.kt:27`).
- P3: `CoreLocationFixTest` "a passing timestamp with milliseconds is rounded down to its own second and never up",
  "expected:<1796256069000> but was:<1796256070000>" (`CoreLocationFixTest.kt:53`).
Every red is one its plant produces; nothing else went red. Street, attempt 2 (144747593960): no ` e: ` line, "7640 tests
completed, 3 failed" and "1158 suites: {'tests': 7664, 'failures': 3, …}", the same three by name. The branch stays on the remote, never merged;
`origin/shared-fix-rule` holds the unplanted lines (`offReadings >= OFF_TRACK_MIN_READINGS`, `<=`, `floorDiv(1_000L) *
1_000L`), and the two branches differ in those three lines only.

### 4. E3, where the classes are: **held, plus D8's lambdas, not predicted**

Both debug APKs: 27 dex files. 46,791 class names in the base, 46,793 in the move. The 29 classes from the moved files
sat in `classes12.dex` (27) and `classes21.dex` (2) and now sit in `classes2.dex`, with `CoreLocationFixKt` and
`CoreLocationFixTreatment`: `classes2.dex` 293 to 324 classes, all of them `:shared`'s 316 classes and the 8 D8 lambdas
of `:shared`'s `ForagerDatabase_Impl`, no `:app` class. `SystemCurrentTimeProvider` stays in `classes12.dex`.
**Not predicted:** D8's synthetic `StartTrackUseCase$$ExternalSyntheticLambda0` (the old default id lambda) is gone, and
`AppContainer$$ExternalSyntheticLambda17` is new; the 16 other `AppContainer$$ExternalSyntheticLambda` classes differ
only by their numbering (compared as a multiset with their own names normalized: equal, and the one extra calls
`AppContainer.startTrackUseCase$lambda$0`, the `UUID` lambda). (read, `dexdump`)

### 5. `$stable` and Compose, measured again on the move's code: **held**

`ReadStable` on `7e0ec11ec`'s `:app` classes: 1,133 classes, no load error, every one equal to the base; the 11 moved
classes gone. Compose reports (the trial worktree, whose sources equal the branch's, `diff -rq`): the 6 composables' 12
parameters "decided at run time" to `stable`; 4 classes `runtime` to `stable` in the report (`ReturnWatchState`,
`ShownPosition.*`), their `$stable` value unchanged at `0`; skippable 994 and 994; known-stable arguments 18,767 to 18,786.

### 6. `:app` bytecode: **held**

Local class files of `7e0ec11ec` against the base: 20 differ, the 18 of section 6 and `AppUserAgent` and
`AvailabilitySettingsUiKt`, whose only change is the version string ("1.0.5174+g3ee68aaa" to "1.0.5177+g7e0ec11e"). In
the APKs, 54 classes differ by normalized `dexdump`: those, `BuildConfig`, the moved classes (lost `$stable`, debug
names, `FixProviderKt`'s switch table for five constants) and the renumbered lambdas of item 4.

### 7. Verifiers, jobs: **held**

"Verified: credits/software.json covers all 198 modules on releaseRuntimeClasspath…", "Verified: no test-only class or
manifest entry in app-debug.apk." and "Verified: app/schemas/ is exactly what the build exported." in build and Street
of both runs. Lint: 15 issues each, identical by id, severity, message and locations. Release, Street, route cutter,
map style, tile worker green.

### Predictions scored

Items 1 to 7 of section 13 held as written; E2 to the message, three reds and no other. Not predicted: D8's lambda
numbering in `AppContainer` (item 4) and one outside failure in the planted run's Street job, rerun alone.

## 16. What this does not show

- **Anything on an iPhone.** The rule is shown on numbers fed to it, probe A's simulator fixes among them; whether 20 m
  is right for a real iPhone, and what its timestamps carry, is not known (R-1 section 3.5). The iOS adapter is G's.
- **The iOS compile** of these files: the iOS repository's half. Shown: the common-metadata compile, locally and in CI.
- **Anything on a phone:** JVM tests and APKs read as files.
- **Five Robolectric tests fail on this machine** at `3ee68aaa5` and on the move alike (section 13); CI passes them. Not
  investigated: outside this dispatch, and untouched.

## 17. Disclosures for sections 12 to 16

**Confirmed against inferred.** Confirmed by reading: every run, job, artifact and count above; both APKs' dex layout and
class differences; the local `$stable` values and reports. Inferred: that the composables' changes are work and not output.

**Could not determine.** As section 16; and why this machine fails the five sundown-line tests.

**Premises that were wrong.** Mine: section 13 item 4 counted classes, not D8's synthetic lambdas, so it missed the
`AppContainer` lambda renumbering; section 13 item 6 spoke of class files, and the APK adds those lambdas and
`BuildConfig`. The E2 reds were named from a local run of the plants (said in section 13), not from reading alone.

**Decided beyond scope.**
- `disagreesWithTimestampRule` pairs `CORE_LOCATION_COARSE` with `NETWORK`: named in section 12 before the move, a
  consequence of the owner's "keeps its milliseconds", not asked separately.
- `app/compose-stability-shared.conf`'s header comment still names only the leaves' six unstable classes; this piece's
  three (`KeptTail`, `OffTrackJudge`, `RecordTrackPointsUseCase`) are left unlisted, as the rule says, but not named
  there. Left as it was.
- The baseline ran on a throwaway branch, `shared-fix-rule-baseline`; `shared-fix-rule-revert` stays on the remote. Both
  never merged.
- The scratch worktrees (base, trial, revert) are removed at the end.

## 18. The review's S2 tests (RECORD -2260)

The owner, RECORD -2260 on `records-after-173` (read from the file), verbatim choice: **"Add S2 tests, then PR and merge
(Recommended)"**. The review: `docs/audits/2026-12-03-shared-fix-rule-review.md`, `a1395328c`.

- **`46b258f10`** on `shared-fix-rule`: three cases added to `CoreLocationFixTest` (11 to 14), nothing else.
  `git rev-parse 46b258f10:shared` = `1c701b232488d7a0ae7ad4efacef69f5f607805b`, unchanged, so **the pin stays
  `7e0ec11ec` / `1c701b232…`** (the later commit is also a valid pin with the same tree).
  - "an infinite accuracy is coarse and keeps its milliseconds": `+Infinity` gives `CORE_LOCATION_COARSE`, `+183` ms kept.
  - "a negative timestamp with milliseconds is rounded down to the earlier second": `-1_500` to `-2_000`, `-1` to
    `-1_000`, `-1_000` unchanged.
  - "a negative zero accuracy passes as zero does": `-0f` gives `CORE_LOCATION`, the time on the whole second.
- **Shown to bite, locally, never committed** (the class run alone after each edit; compile log read first, no `e:` line;
  `CoreLocationFix.kt` restored from a copy saved before the edits, `git diff -- shared/` empty afterwards, both
  original lines confirmed present):
  - `floorDiv` replaced by `/` (`timestampEpochMillis / 1_000L * 1_000L`): 14 tests, 1 failed, the negative timestamp
    case, "expected:<-2000> but was:<-1000>". No other case sees it (every other time is after 1970).
  - `horizontalAccuracyMeters < 0f` replaced by `<= 0f`: 14 tests, 2 failed, "a negative zero accuracy passes as zero
    does" and "a fix at 0 m may act", each a `NullPointerException` at the `!!` (the rule returned no fix).
  - Not tried: a wrong implementation for the infinite case. The planner named mutants for the other two only, and I
    ran none for this one, so whether it catches anything "just over 20 m" does not is not shown.
- **CI, run 47251611197 at `46b258f10`:** attempt 1, every job green except lint (144768491804), which failed at
  `:app:generateDebugUnitTestLintModel` on "Received status code 429 from server: Too Many Requests" from Maven Central
  for `nativeruntime-dist-compat-1.0.18.jar`, before any lint ran; failed jobs rerun, attempt 2 lint (144781390091)
  green, **run success**. No ` e: ` line. Per-case list (artifact `unit-test-report`) against the move run's: 7,694 to
  7,697, every earlier row equal, the three new rows `pass`; `CoreLocationFixTest` "tests=14 failures=0". Street
  (144768491718): "1158 suites: {'tests': 7667, 'failures': 0, …}", three more.
