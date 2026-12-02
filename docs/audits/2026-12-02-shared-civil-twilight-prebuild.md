# CivilTwilight, the third shared piece: pre-build report (dispatch 2026-12-02-01)

Hazel Cairnwright, app coder. Dispatch: `prompts/preserved/2026-12-02-01-shared-civil-twilight-prebuild.md` on
`records-after-173` (`f2d098a1e`), read from the file itself; intent RECORD -2231 on the same branch. Branch
`shared-civil-twilight`. **A report only: nothing moves, no build file and no test changes, and nothing is chosen.**

The owner's words this rests on, verbatim from the dispatch: asked which part of the port comes next, "Third shared
piece"; asked which file, **"CivilTwilight (Recommended)"**.

Every claim is marked **(read)** with file and line, **(inferred)**, or **(could not determine)**. Paths below are under
`app/src/main/java/com/zynergylabs/forager/app/` (main) or `app/src/test/java/com/zynergylabs/forager/app/` (test)
unless written in full. No coordinates appear here; the test fixtures' places are named in words only.

## 1. Base

- After a fresh clone, `origin/pre-main` is `d4475197b0e5378d0dcba12d112cf9f28a863bd2`, the dispatch's base. It did not
  move. (read)
- `shared-civil-twilight` did not exist on the remote. Cut from `origin/pre-main` and pushed at `d4475197b` before any
  commit (`git ls-remote` then printed that commit for it). (read)
- `CLAUDE.md` and `docs/process/coder-profile.md` read from `origin/pre-main` before the first action. (read)
- `:shared` today holds two files, `SoilMoistureScale.kt` and `NavigationWords.kt`, in `commonMain`;
  `shared/build.gradle.kts:24-31` declares `jvm` (target 17), `iosArm64` and `iosSimulatorArm64`, and no dependencies;
  `shared/build.gradle.kts:13-14` records that the Android tests of what moves stay in `:app`. `:app` takes it at
  `app/build.gradle.kts:545`. (read)

## 2. Premises, each checked

1. **Holds.** `domain/CivilTwilight.kt` is 124 lines (`wc -l`). Its imports are `kotlin.math.acos`, `asin`, `cos`,
   `sin`, `tan` at `:3`-`:7`, and nothing else; `:115` names `kotlin.math.PI` fully qualified, also the standard
   library. `sunAltitudeDegrees` is `internal` at `:65`. The object names no other project declaration, in code or
   KDoc: every bracketed name in its KDoc (`[NIGHT_ALTITUDE_DEGREES]`, `[isNight]`) is its own. The other standard
   library calls it makes, `Double.mod` (`:70`, `:99`), `Long.mod` (`:98`) and `coerceIn` (`:107`), are common
   standard library functions (inferred from the library's documentation, not compiled for iOS here). (read / inferred)

2. **Holds for the three names; one consequence the dispatch does not state.** By reference, not only by name:
   - `domain/SunCrossing.kt` (176 lines): no imports at all. Calls `CivilTwilight.sunAltitudeDegrees` at `:154`
     (inside `isAbove`, which both crossing searches and `bisect` go through). Otherwise only the standard library
     (`require`, `:86`, `:129`). (read)
   - `domain/ComputeSundownCountdownUseCase.kt` (97 lines): imports `domain.model.LatLng` (`:3`) and
     `domain.model.SundownCountdown` (`:4`), both in `:app`. Calls `SunCrossing.nextDescendingCrossing` (`:44`,
     `:55`), `CivilTwilight.NIGHT_ALTITUDE_DEGREES` (`:60`) and **`CivilTwilight.sunAltitudeDegrees` (`:79`)**, for the
     polar day/night decision. KDoc only: `[ComputeTripWindowsUseCase]`, `[ComputeReturnToStartUseCase]` (`:10`).
     (read)
   - `domain/SundownLine.kt` (168 lines): the same two imports (`:3`-`:4`). Calls
     `SunCrossing.previousDescendingCrossing` (`:91`), `SunCrossing.nextDescendingCrossing` (`:114`),
     `CivilTwilight.NIGHT_ALTITUDE_DEGREES` (`:119`) and **`CivilTwilight.sunAltitudeDegrees` (`:126`)**, in
     `sunIsDown`. KDoc only: `[DecideSundownAlertUseCase]`, `[SundownWatch]` (`:63`). (read)
   - What those import in turn: `domain/model/LatLng.kt` (13 lines) and `domain/model/SundownCountdown.kt` (78 lines)
     have no imports. `LatLng`'s KDoc names `[Region]` (`LatLng.kt:6`), KDoc only. (read)
   - **The consequence:** three files call the `internal` function, not one. If `CivilTwilight.kt` moves and the
     function stays `internal`, `SunCrossing.kt:154`, `ComputeSundownCountdownUseCase.kt:79` and `SundownLine.kt:126`
     stop compiling, because `internal` is per module. The sharing proposal already found this (Forager-iOS
     `docs/research/2026-11-29-sharing-proposal.md`, F2, lines 351-358). (read)
   - Who reads the callers in production: `SundownWatch.kt:121` holds a `ComputeSundownCountdownUseCase` and calls it at
     `:264`; it calls `sundownLineFor` at `:188`, `:266`, `:310` and `civilDuskAfter` at `:276`; `AppContainer.kt:572`
     holds the one `SundownWatch`, which `TrackRecordingService.kt:186` begins and `:373` ticks, and
     `RecordingWatches.kt:21` feeds fixes. `ui/availability/SundownLineText.kt:113` and `:124` compute the line on
     screen for the navigation display without a recording. (read)

3. **Holds for the two named tests; the wider set is 13 more files.**
   - `CivilTwilightTest.kt` (domain, 122 lines, 8 `@Test`): imports `java.time.LocalDateTime` and `ZoneOffset`
     (`:7`-`:8`); calls `sunAltitudeDegrees` at `:34`, `:37`, `:44`, `:65`, `:89`, `:90`, `:99`, `:111`. (read)
   - `SunCrossingTest.kt` (domain, 189 lines, 7 `@Test`): calls `sunAltitudeDegrees` at `:89`, and uses `java.time` at
     `:181`-`:184`. (read)
   - So **both named tests call the `internal` function.** A test in `:app` cannot see an `internal` of `:shared`
     (inferred from the same per-module rule). Whatever moves, either the function becomes public, or these two tests
     change or move, or the build adds a friend-module setting. (read / inferred)
   - Other tests that **execute** the arithmetic, traced through `ComputeSundownCountdownUseCase`, `SunCrossing`,
     `sundownLineFor`, `civilDuskAfter` or `SundownWatch` (file, `@Test` count by `grep -c`):
     `domain/ComputeSundownCountdownUseCaseTest.kt` 10, `domain/SundownLineTest.kt` 17,
     `domain/ReturnArrivalAlertsTest.kt` 4, `domain/SundownWatchAlertMomentsTest.kt` 9,
     `domain/SundownWatchClimbAllowanceTest.kt` 4, `domain/SundownWatchLineTest.kt` 12, `domain/SundownWatchTest.kt` 20,
     `domain/SundownWatchWakeUpTest.kt` 5, `domain/SundownWatchWayHomeTest.kt` 3, `alert/StartBackNowTest.kt` 4
     (`@RunWith`), `ui/availability/AvailabilityScreenSundownLineTest.kt` 14 (`@RunWith`),
     `ui/availability/HudLandscapeT11MeasurementTest.kt` 12 (`@RunWith`), `ui/track/TrackRecordingSundownTest.kt` 6.
     With the two named: 15 files, 135 `@Test` lines. (read)
   - Three more name the types but build their values by hand and do not execute the arithmetic:
     `domain/DecideSundownAlertUseCaseTest.kt` 9, `ui/availability/NavigationCardEveningTextTest.kt` 5,
     `ui/availability/SundownLineTextTest.kt` 12. They matter only if `SundownLine` or `SundownCountdown` moves.
     (read for the first two by grep for any computing call; the third inferred from the same grep, which found none)
   - **Could not determine:** whether other screen or ViewModel tests reach `SundownWatch` through `AppContainer` or
     `TrackRecordingService` without naming it. A full transitive trace was not done.

## 3. A premise that is wrong: night mode does not read these values

The dispatch asks where "night mode, the sundown line and alerts read these values"; the sharing proposal calls the
file "the sun's altitude for night mode and the sundown line" (proposal line 403), and `CivilTwilight.kt:10` and `:40`
say the same. **Night mode does not read them.**

- `CivilTwilight.isNight` has **no production caller**: `git grep` over `app/src/main` finds it only at its declaration
  (`CivilTwilight.kt:54`); its callers are all in `CivilTwilightTest.kt`. (read)
- The map's night mode is a Settings checkbox: `MapPreferencesRepository.kt:33-40` ("not derived from time of day …
  Replaces the map's earlier civil-twilight-automatic/long-press-hold control (`MapNightMode`)"), read at
  `ui/availability/AvailabilityScreen.kt:303` as `uiState.nightModeMaps`. (read)
- The last production call, `CivilTwilight.isNight(twilightClockMillis, fix.lat, fix.lng)`, was deleted in
  `b9b1fb083` (2026-08-27, "Remove night-mode marker icon shapes; add Settings' Night Maps checkbox"), whose message
  records `CivilTwilight.kt` being kept. (read)
- So the only production reader of the arithmetic is the **sundown** chain (section 6). `NIGHT_ALTITUDE_DEGREES` is
  still read in production, as the civil-dusk threshold (`ComputeSundownCountdownUseCase.kt:60`,
  `SundownLine.kt:119`). (read)

This does not block any option. It changes what the move would carry for the iOS side: `isNight` is a function no
Android screen uses.

## 4. What moves: the owner's options (not chosen)

Common to all: the package `com.zynergylabs.forager.app.domain` is kept, so no caller's import changes; no test moves
(F3 in the proposal: CI reads XML from `app/` only, `.github/workflows/ci.yml:276-286`); the build files are not
touched beyond what each option names. (read / inferred)

The evidence each option would carry is the standard the two earlier pieces used
(`docs/audits/2026-11-30-shared-module-first-piece.md`, `docs/audits/2026-12-01-shared-navigation-words.md`):
**(E1)** the per-case comparison, the sorted (task, class, name, outcome) list from `testDebugUnitTest` and
`testDebugUnitTestOlderSdks` XML before and after, equal row for row, with a control that is shown to fail;
**(E2)** a planted change on a scratch branch cut from the move commit, its reds predicted by name before the run, the
compile log read first; **(E3)** the dex check, the moved classes leaving an `:app` dex file and joining the one that
holds `:shared`'s classes, with the dex file count unchanged. What is specific to each option is below.

### (a) `CivilTwilight.kt` alone, `sunAltitudeDegrees` made public

- **Moves:** 1 file. **Edit:** delete `internal` at `:65` (one keyword; not byte-identical). Its KDoc at `:60`-`:63`
  ("`internal` rather than private so the tests can check it") would then describe a keyword that is gone; leaving it
  or rewording it is a second small choice. (read / inferred)
- **Stays in `:app`:** `SunCrossing.kt`, `ComputeSundownCountdownUseCase.kt`, `SundownLine.kt`, both models, and all
  18 test files above, unchanged; they compile against the public function. (inferred)
- **What iOS gets:** `isNight` (no Android production caller), `sunAltitudeDegrees` and `NIGHT_ALTITUDE_DEGREES`. Not
  the crossing search, so the sunset and dusk times the app actually shows would still be computed only on Android.
  (inferred)
- **Android evidence:** E1 over all suites; E2 by a one-line change in the function body (for example the aberration
  term `0.00569` at `:81`, or a minute added to `trueSolarTime` at `:99`), reds predicted from `CivilTwilightTest` and
  `SunCrossingTest` before running (a body change is preferred over a `const` change, because the two constants are
  inlined into `:app`'s callers at compile time, inferred from `const val` semantics); E3 for `CivilTwilight` alone.
  **Specific to this option:** the JVM name of the method changes. An `internal` member is compiled under a mangled
  name carrying the module name, so the debug dex today should hold `sunAltitudeDegrees$<module suffix>` and after the
  move plain `sunAltitudeDegrees`, with the three callers' invoke instructions changing to match (inferred from
  Kotlin's documented mangling; not yet read from the baseline APK).

### (b) `CivilTwilight.kt` with the callers that can move unchanged

- **What can move unchanged:** `SunCrossing.kt` (no imports, `:1`-`:176`). `ComputeSundownCountdownUseCase.kt` and
  `SundownLine.kt` can move unchanged only together with `SundownCountdown.kt` and `LatLng.kt`, which they import and
  which have no imports themselves. (read)
- **(b1) `CivilTwilight.kt` + `SunCrossing.kt`, keyword kept:** does **not** compile.
  `ComputeSundownCountdownUseCase.kt:79` and `SundownLine.kt:126` stay in `:app` and call the `internal` function, and
  so do `CivilTwilightTest.kt` and `SunCrossingTest.kt:89`. (read / inferred)
- **(b2) the whole chain, keyword kept:** `CivilTwilight.kt`, `SunCrossing.kt`, `ComputeSundownCountdownUseCase.kt`,
  `SundownLine.kt`, `model/SundownCountdown.kt`, `model/LatLng.kt`: 6 files, no edit to any of them. Main code then
  compiles (no `:app` main file calls `sunAltitudeDegrees`: inferred from the grep in section 2). **The two tests still
  do not** (`CivilTwilightTest`, eight calls; `SunCrossingTest.kt:89`). So (b2) needs one of: the keyword change after
  all (which is (c2)); those two tests moved to `:shared`'s `jvmTest` (they import `java.time`, fine there, not in
  `commonTest`), with a CI change so their XML is read, F3's hazard; or a friend-module compiler setting in a build file
  so `:app`'s tests can see `:shared`'s internals (could not determine whether the Android plugin's unit-test compile
  accepts it; untried). (read / inferred)
- **Cost of moving `LatLng`:** it is named in 502 files under `app/src` (`git grep -l`), none of which would change
  (same package). But it is a Compose parameter type (for example `SundownLineText.kt:112`,
  `rememberScreenSundownLine(position: LatLng?, …)`), and a class compiled without the Compose compiler loses the
  `$stable` field (first piece, `2026-11-30-shared-module-first-piece.md` section 3 item 6) and is treated as unstable,
  so skipping of composables that take it could change. That would be a recomposition cost, not a value change
  (inferred; Kotlin 2.4.21 at `gradle/libs.versions.toml:9` and no stability configuration in `app/build.gradle.kts`,
  read). No composable takes `SundownLine` or `SundownCountdown` as a parameter (a parameter grep found only non-
  composable functions, `SundownLineText.kt:62`, `NavigationCardEvening.kt:23`; read).

### (c) Other shapes found

- **(c1) `CivilTwilight.kt` + `SunCrossing.kt`, keyword removed.** 2 files, 1 keyword. iOS gets the crossing search,
  so it can compute and compare the sunset and civil-dusk instants the app shows, not only altitudes.
  `ComputeSundownCountdownUseCase`, `SundownLine`, the models and every test stay. Evidence: E1; E2 with reds also
  predicted in `SunCrossingTest` and the countdown and line tests; E3 for two classes; the mangled-name change as in
  (a). (read / inferred)
- **(c2) The whole chain of (b2), keyword removed.** 6 files, 1 keyword, no test change. iOS gets the countdown and the
  line's state machine, so the decision the user reads ("start back by", "dark in", polar states) is the same code on
  both. Costs: the `LatLng` Compose question above; the largest E3 (classes from 6 files, including the sealed
  `SundownLine` and `SundownCountdown` hierarchies); E1 must show all 18 files unchanged. (read / inferred)
- **(c3) Leave `isNight` behind.** Not possible without splitting the object, which is an edit beyond one keyword.
  Named only because `isNight` has no Android production caller (section 3); I am not proposing it.

| Option | Files moved | Edits | Compiles with tests unchanged in `:app` | iOS can compare |
|---|---|---|---|---|
| (a) | 1 | 1 keyword | yes (inferred) | altitude, `isNight` |
| (b1) | 2 | none | **no** | — |
| (b2) | 6 | none in sources; needs a test move or a build flag | **no**, as is | crossing times, decisions; **not** altitude (stays `internal`, so not exported to Swift: inferred) |
| (c1) | 2 | 1 keyword | yes (inferred) | altitude, crossing times |
| (c2) | 6 | 1 keyword | yes (inferred) | altitude, crossing times, countdown and line states |

## 5. Comparing trigonometric results across platforms (options, not chosen)

**What differs between runtimes, as far as I can tell.** The arithmetic is IEEE-754 double throughout; additions,
multiplications, divisions and `mod` round identically everywhere (inferred). The transcendental calls
(`sin`, `cos`, `tan`, `asin`, `acos`: 7 call sites of `sin`, 3 of `cos`, 1 each of `tan`, `asin`, `acos` in
`CivilTwilight.kt:75`-`:107`) are not required to be correctly rounded: Java's specification allows one ulp, and
Kotlin/Native calls the platform C library. The proposal records that "whose last bits can differ between the JVM and
iOS (Phase 1, H)" (line 405) and that Android's `Math.cos` is native on the platform C library (line 252). So the
values already differ in principle between CI (HotSpot) and the phone (ART), today, inside `:app`. A second possible
source is fused multiply-add: the JVM never fuses; whether Kotlin/Native's LLVM back end contracts `a * b + c` on arm64
**could not be determined** here. (read / inferred)

**How large that could be (inferred, to be measured, not measured).** The threshold crossings sit where the altitude
is near −0.833° or −6°, so `cosZenith` is near −0.015 or −0.1 and `acos` is well conditioned there. One-ulp
differences in each call should move the altitude by something on the order of 1e-13° there. The sun's altitude
changes at most about 0.25° a minute (a full turn a day), so 1e-13° is about 2e-11 s of sun motion. The crossing
search stops at a 1 s bracket (`SunCrossing.kt:62`). A last-bit difference changes a crossing only when an altitude
evaluated during the bisection lands within that distance of the threshold, and then by at most about one bracket
width, about 1 s (inferred from `bisect`, `:161`-`:175`).

**The options:**

1. **Exact equality** of doubles (altitude) between iOS and a fixture written on Android or CI. Cheapest to write. It
   tests the claim "the same bits", which nothing guarantees (above), and the fixture's own platform is not the
   phone's: CI's HotSpot is not ART. A red would say "some bit differs", not whether it matters. Exact equality of the
   `Long` crossing instants is the same option one step removed, and should agree almost always (inferred above), so a
   red there would be rare and hard to read.
2. **A stated tolerance.** Degrees rather than ulps: near the crossings the altitude is a small number, where an ulp
   is tiny and a ulp count says little about time. One way to justify the number: pick the largest altitude error
   that moves a crossing by much less than the 1 s the search resolves. With 0.25° a minute at most, 1e-6° is under
   0.25 ms of sun motion and still about seven orders above the expected last-bit drift, so a tolerance of 1e-6°
   would pass any libm difference and fail any change to a coefficient or term (the planted changes in section 4 move
   altitude by hundredths of a degree or more: inferred, not computed). For instants, ±1 s (the bisection bracket).
   The number must be checked against a first run on both sides before it is relied on.
3. **Derived decisions only:** `isNight`, crossing instants rounded as the app shows them (minutes on the clock,
   "in 1 h 12 min"), the polar states. Closest to what the user reads, and robust. But `CivilTwilight.kt:61`-`:63`
   records why this file's own tests do not rely on it: "Asserting only [isNight] would test a boolean two steps
   removed from the arithmetic, and a sign error large enough to matter could still land on the right side of the
   threshold in every case someone happened to write down." And a crossing within about a second of a minute boundary
   can round to different minutes on two runtimes (inferred), so fixtures would need to avoid boundaries or allow one
   minute.

These combine; for example a tolerance on altitude plus derived decisions on the shown times. Which `options for what
moves` allow which comparison is in the table in section 4: under (b2) iOS cannot read the altitude.

**Floating comparisons in the existing tests.**
- **Exact (delta 0.0):** one, `CivilTwilightTest.kt:105`, `assertEquals(-6.0, CivilTwilight.NIGHT_ALTITUDE_DEGREES,
  0.0)`, on a constant, no trigonometry. (read)
- **No assertion compares a trigonometric double exactly.** Altitude is compared with 0.6° at
  `CivilTwilightTest.kt:35`, `:38`, `:46`, `:100`, by inequality at `:66`, `:69`, `:91`, `:92`, `:112`, and with 0.01°
  at `SunCrossingTest.kt:92`. Instants: ±60 s at `SunCrossingTest.kt:72`, `:160` and
  `ComputeSundownCountdownUseCaseTest.kt:32`, `:42`, `:43`, `:57`, `:58`; within 1 s (`assertSameSecond`) at
  `SundownLineTest.kt:28`-`:31`. (read)
- **Exact on derived `Long` values within one run:** `ComputeSundownCountdownUseCaseTest.kt:40`, `:41`, `:123` and
  `SundownLineTest.kt:113` compare a computed instant with itself after arithmetic or a second identical call. They
  hold on any deterministic runtime and say nothing across platforms. The screen and card tests
  (`AvailabilityScreenSundownLineTest`, `NavigationCardEveningTextTest`, `SundownLineTextTest`) compare formatted
  strings exactly; the first computes its sunset at `:100`-`:101` and its expectations follow from it. I did not read
  every assertion in the other twelve files; a grep found no `sunAltitude` call and no double-delta assertion on a
  crossing in them except tolerance asserts in `SundownWatchClimbAllowanceTest` (1) and `SundownWatchWakeUpTest` (2),
  not read. (read / could not determine)

## 6. Safety relevance

- **The three sundown alerts** (heads-up, leave-by, sunset; `DecideSundownAlertUseCase.kt:6`-`:9`) are decided on the
  `SundownCountdown` from `ComputeSundownCountdownUseCase`, whose sunset and civil dusk come from
  `SunCrossing.nextDescendingCrossing` over `sunAltitudeDegrees`, and whose polar states come from
  `sunAltitudeDegrees` directly (`ComputeSundownCountdownUseCase.kt:78`-`:87`). `SundownWatch` runs this during every
  recording (`AppContainer.kt:570`-`:572`, `TrackRecordingService.kt:186`, `:373`). The leave-by time is sunset minus the
  margin minus the walk back (`SundownLine.kt:66`-`:67`). An error in the arithmetic moves the moment someone is told to
  start back in failing light. (read)
- **The sundown line** on the map strip while recording and on the navigation display (`SundownLine.kt:7`-`:11`):
  `sundownLineFor` picks before-sunset, after-sunset, dark-since or a polar state, using `sunIsDown`
  (`SundownLine.kt:125`-`:126`, `sunAltitudeDegrees` again) and the backward search (`:91`). Without a recording it is
  computed on screen (`SundownLineText.kt:112`-`:124`). (read)
- **Night mode:** does not read these values (section 3). (read)
- **The move itself on Android:** one build and one Kotlin plugin compile `:shared` (`shared/build.gradle.kts:10`-`:12`),
  both to JVM 17 bytecode, dexed by D8, so the instructions that compute the altitude should be the same; the
  difference expected is the method name of (a)/(c1)/(c2), and `$stable` (inferred, to be confirmed by E3).
- **On iOS,** if the iOS app uses the shared code for its own sundown alerts, the same algorithm runs, and the
  difference from Android should be within about a second of a crossing (inferred, section 5). That is the one place a
  cross-platform disagreement could reach a user.

## 7. Time estimates

Basis: the second piece's commits, pre-build report `214c43d55` at 22:07, move `24fca8317` at 22:08, completion report
`d62d9c54a` at 23:10 (2026-12-01, Pacific), independent review `185999d3a` at 02:21 the next day (read). How long its
pre-build took before that commit, and CI's run length, I did not read (could not determine). The estimates are
inferences, for the coder's build and checks, then the review on top:

| Option | Build and E1-E3 | Review | Notes |
|---|---|---|---|
| (a) | 1.5 to 2.5 h | 2 to 3 h | two CI runs (move, planted); reds predicted over two test classes |
| (c1) | 2 to 3 h | 2 to 3 h | as (a), plus reds predicted over the countdown and line tests |
| (c2) | 3 to 5 h | 3 to 4 h | six files; E3 over two sealed hierarchies; the `LatLng` Compose question to settle on the dex |
| (b2) | 4 to 6 h, or unknown | 3 to 4 h | needs a test move plus a CI change, or an untried compiler flag |

The iOS side's comparison work (fixtures, tolerance check on a first run) is not in these numbers; it belongs to the
iOS repository's coder.

## 8. Disclosures

**Confirmed against inferred.** Confirmed by reading: the base and branch; `CivilTwilight.kt` whole; `SunCrossing.kt`,
`ComputeSundownCountdownUseCase.kt`, `SundownLine.kt`, `CivilTwilightTest.kt`, `SunCrossingTest.kt` whole; the callers,
imports and test files named above by `git grep`; `isNight`'s missing production caller and the commit that removed
it; the exact and tolerance assertions named with lines. Inferred: that `internal` blocks `:app`'s tests (per-module
rule); that internal names are mangled in bytecode; that `internal` is not exported to Swift; the size of last-bit
drift and its effect on crossings; the Compose stability consequence of moving `LatLng`; constant inlining; the
standard library functions being common; the time estimates.

**Could not determine.** Whether other tests reach `SundownWatch` through the container without naming it; whether
Kotlin/Native fuses multiply-add on arm64; whether a friend-module flag works for `:app`'s unit tests; whether the
Compose compiler adds `$stable` to an `object`; the actual mangled method name in the baseline dex; CI run length; the
assertions in the twelve test files not read in full. No local build was run (none was needed for a report, and the
coder profile keeps Gradle off this machine for app work).

**Premises that were wrong.**
- Night mode does not read these values (section 3): `isNight` has had no production caller since `b9b1fb083`. The
  dispatch, the proposal (line 403) and `CivilTwilight.kt:10`, `:40` all say it does.
- Option (b) as framed, "with its callers that can move unchanged", has no form that compiles with the tests unchanged
  and the keyword kept: the two named tests call the `internal` function too (premise 3 holds as stated; its
  consequence was not in the dispatch).
- Premise 3's "every other test that reaches it" is 13 executing files plus 3 type-only ones, not stated in the
  dispatch; listed in section 2.

**Decided beyond scope.**
- I read the sharing proposal from the Forager-iOS repository's local clone at `/home/brandon/Zynergy/Labs/Forager/iOS`
  (`git show origin/main:…`), and before that ran a `git fetch` there, which updated that clone's remote-tracking refs
  (no working-tree or branch change). That folder was not on the forbidden list but was not mine; I disclose the fetch.
- Section 3 is a finding beyond the dispatch's questions; I stopped at reporting it and did not touch the stale KDoc.
- Options (c1)-(c3) and the (b1)/(b2) split are my framing; the owner may prefer others.

---

# The move (dispatch 2026-12-02-02): premises, then the mechanism prediction, written before the move

Dispatch: `prompts/preserved/2026-12-02-02-shared-civil-twilight-move.md` on `records-after-173` (`603223660`), read
from the file itself; the owner's choice RECORD -2232, intent RECORD -2233, same branch. The owner's word this rests on,
verbatim: asked what moves into `:shared` with CivilTwilight, **"With SunCrossing (Recommended)"**: option (c1) above.
`CLAUDE.md` read from `origin/pre-main`. Modular-code: two files of 124 and 176 lines move whole; none is created or
grows. Every claim is marked (read), (inferred) or (could not determine), as above.

## 9. Base and premises, re-read at this head

- `origin/pre-main` is `d4475197b`, `origin/shared-civil-twilight` is `2a3af2940`, the dispatch's. Neither moved. (read)

1. **Holds.** `domain/CivilTwilight.kt`: `internal` once, at `:65` (`internal fun sunAltitudeDegrees`); imports only
   `kotlin.math` (`:3`-`:7`). `domain/SunCrossing.kt` (176 lines): no `import` line and no `internal` (grep). In code,
   `SunCrossing.kt` names only `CivilTwilight` (`:154`), which moves with it; `CivilTwilight.kt` names nothing outside
   itself. KDoc in `SunCrossing.kt` names `CivilTwilightTest` and a docs path in backticks, not as links. (read)
2. **Holds.** `git grep sunAltitudeDegrees -- app shared`: main code `CivilTwilight.kt:55` (`isNight`, its own),
   `:65`, `SunCrossing.kt:154` (and KDoc `:9`), `ComputeSundownCountdownUseCase.kt:79`, `SundownLine.kt:126`; tests
   only `CivilTwilightTest.kt` (eight calls) and `SunCrossingTest.kt:89`. No other test names `CivilTwilight` or
   `SunCrossing` except by `const`/public members (`SundownLineTest.kt:35`, `:41`, public functions) or in comments.
   (read)
3. **Holds as far as this tree shows.** Both files use only `kotlin.math` (`acos`, `asin`, `cos`, `sin`, `tan`, `PI`)
   and common standard-library functions (`mod`, `coerceIn`, `require`). Their availability on `iosArm64` and
   `iosSimulatorArm64` is inferred (common standard library), as in section 2; the local
   `:shared:compileCommonMainKotlinMetadata` after the move will compile them against the common standard library.
   (read / inferred)
4. **Holds, with the suffix now read.** The baseline debug APK (run 46965107686, artifact `app-debug-apk`, read with
   the SDK's `dexdump`, build-tools 37.0.0) holds `CivilTwilight.sunAltitudeDegrees$Forager_app_debug:(JDD)D` in
   `classes12.dex`. The suffix is `Forager_app_debug`, not the `app_debug` I would have guessed: the module name
   carries the root project's name. Four `invoke-virtual/range` instructions name it, all in `classes12.dex`, in
   `CivilTwilight.isNight`, `ComputeSundownCountdownUseCase.polarStateAt`, `SunCrossing.isAbove` and
   `SundownLineKt.sunIsDown`. (read)
   - Also read from the same dex, because item 7 below depends on it: **both `CivilTwilight` and `SunCrossing` carry
     a static `$stable` field** in the baseline (static fields of each, `classes12.dex`). The Compose compiler plugin
     adds it to objects too. So the dispatch's "a lost `$stable` field is not expected here" does not hold as written;
     see item 7. (read)
   - Baseline layout: 27 dex files; `classes12.dex` holds 3,320 classes including both objects; `classes2.dex` holds 8,
     `:shared`'s existing classes. (read)

## 10. Mechanism prediction (written before the move; nothing below has been run on the moved tree)

**The build.** `:shared` compiles four source files in `commonMain`. Because `sunAltitudeDegrees` becomes public,
its JVM name is plain `sunAltitudeDegrees` in `:shared`'s `CivilTwilight.class`; `SunCrossing.isAbove` calls it inside
`:shared`. `:app:compileDebugKotlin` compiles without the two files and resolves `CivilTwilight` and `SunCrossing`
from `:shared`'s jar by the same package; `ComputeSundownCountdownUseCase.polarStateAt` and `SundownLineKt.sunIsDown`
now call the public method. The three `const val`s (`NIGHT_ALTITUDE_DEGREES`, `SUNSET_ALTITUDE_DEGREES`, and the
private ones) are inlined at compile time in each caller, as today. `:app:compileDebugUnitTestKotlin` compiles
`CivilTwilightTest` and `SunCrossingTest` against the public method (before, they reached the `internal` one as the
same module's tests). D8 dexes `:shared`'s jar as a dependency.

**Each check in step 3.**

1. No line containing ` e: ` in any job of the move run. `:shared:compileKotlinJvm`, `:shared:jvmJar`,
   `:app:compileDebugKotlin` and, in the test call, `:app:compileDebugUnitTestKotlin` run unsuffixed (no `FROM-CACHE`,
   no `UP-TO-DATE` for the compiles); actionable-task counts equal the baseline's job for job, since no task is added
   or removed. The sorted `w:` lines equal the baseline's job for job, with one possible exception I cannot rule
   out: none expected from the moved files (neither produces a warning in the baseline, to be read).
2. **E1.** The sorted (task, class, name, outcome) rows from the build job's `unit-test-report` XML, both tasks
   (`testDebugUnitTest`, `testDebugUnitTestOlderSdks`), equal the baseline's row for row, the same total; the
   control (one outcome flipped, one row deleted, on the same lists) makes the comparison fail with 2 and 1 rows.
   Street's counts line equal in both.
3. **E3.** In the baseline debug APK, `CivilTwilight` and `SunCrossing` sit in one of the app's own dex files among
   thousands of `:app` classes; after the move both sit in the dex file that holds `:shared`'s classes
   (`SoilMoistureScale`, `SoilMoistureLevel`, `NavigationWordsKt` and the rest), which holds no `:app` class. Neither
   file is expected to produce a synthetic class (no lambda survives: `require`'s message lambda and `let` are
   inlined; no `when` over an enum); I will list any class whose name starts `CivilTwilight` or `SunCrossing` in both
   APKs. The dex file count is unchanged. Established from: the source gone from `app/src` (git); a local
   `:shared:jvmJar` and `:app:compileDebugKotlin` on the move commit, listing the jar and `:app`'s class folder, if the
   local toolchain builds this tree as it did for the second piece; and `dexdump` of each APK's dex files.
4. **The name change.** The baseline dex holds `CivilTwilight.sunAltitudeDegrees$Forager_app_debug(JDD)D` (read, premise 4), invoked by `invoke-virtual` on
   `CivilTwilight.INSTANCE` from four places: `CivilTwilight.isNight`, `SunCrossing.isAbove`,
   `ComputeSundownCountdownUseCase.polarStateAt` and `SundownLineKt.sunIsDown`. After the move: the method is
   `sunAltitudeDegrees(JDD)D`, and the four invoke instructions name it, two of them now in `:shared`'s dex file.
   No other caller in either APK. The method body's instructions are otherwise the same.
5. **E2, the planted change**, on `shared-civil-twilight-revert` cut from the move commit: in `sunAltitudeDegrees`,
   `:99` `(minutesUtc + equationOfTime + 4 * longitude)` becomes `(minutesUtc + 5 + equationOfTime + 4 * longitude)`:
   five minutes of solar time, so every crossing comes about five minutes (about 300 s) earlier, and altitudes away
   from noon and midnight shift by up to about 1.25°. Five minutes rather than the one-minute example, because a
   one-minute shift sits on the 60 s tolerances (baseline errors against the references are −11 s to +13 s, so a
   60 s shift would leave some references inside and some outside, a prediction that rests on seconds); five
   minutes is far outside every 60 s tolerance and, near noon and midnight, far inside every 0.6° tolerance. Computed
   with a Python port of the function and of `SunCrossing`'s scan and bisection (scratch, not committed), which
   reproduces the baseline's agreement with the sixteen references to within 13.2 s, the same worst case the KDoc at
   `SunCrossing.kt:38` records. No compile error (an `Int` literal added into a `Double` expression).
   **Predicted reds, exactly four, all in `testDebugUnitTest`** (and the same four in the Street job):
   - `SunCrossingTest` "sunset matches published times at every latitude checked": all sixteen references off by
     287 s to 310 s; the message lists the sixteen ("London 2026-09-12: off by 293s", …).
   - `SunCrossingTest` "a crossing in the window's final partial step is still found": the crossing is found
     (about 293 s before the reference, still inside the 25-minute window) and the `assertTrue` at `:160` fails
     (a bare `AssertionError`, no message).
   - `ComputeSundownCountdownUseCaseTest` "reports sunset, a turnaround an hour earlier, and a dusk after sunset":
     fails first at `:32`, "sunset expected:<1.789237318E12> but was:<…>" about 293 s earlier.
   - `ComputeSundownCountdownUseCaseTest` "past the turnaround the countdown goes negative rather than clamping to
     zero": fails first at `:57`, "about half an hour past turnaround", about −2093 s against −1800 s ± 60 s.

   **Predicted green:** the other five `SunCrossingTest` cases (altitude at the found instant still within 0.01° of
   −0.833°, since the search and the check use the same edited function; dusk after sunset; polar nulls; the one-hour
   window; a 5.4-minute gap at 0°); all eight `CivilTwilightTest` cases (the port gives changes of at most 0.011° at
   the noon and midnight cases, the equator cases 89.4° and 0.6°, Tromsø midday −3.18°, Tromsø's summer minimum
   +3.15°); the other eight `ComputeSundownCountdownUseCaseTest` cases; and every other suite, because every other
   test that executes the arithmetic (section 2's list) builds its expectations from a sunset computed by the same
   code, or reads only regex shapes of the times (`AvailabilityScreenSundownLineTest.kt:268`,
   `AvailabilityScreenLandscapeB2Test.kt:974`), and the fixed screen clocks sit far from a boundary a five-minute
   shift could cross (`ROUTE_CARD_AFTER_SUNSET_CLOCK` 6 min after sunset becomes about 11 min, still before dark;
   `ROUTE_CARD_EVENING_CLOCK` 2 h 5 min before, inside the 2 h 30 min window; `B2_DUSK_NOW` 37 min before;
   `RouteCardOnNavigationCardFontTest.kt:218`-`:239`). **Residual risk, named:** a screen test that measures the
   pixel width of a rendered sundown line could see a digit change (a minute earlier on the clock); I found none that
   asserts a width that tight, but did not read every rig. A red outside the four is a prediction miss and will be
   reported as one, not explained away.
   The tests run the edited body in `:shared`'s class: the test files hold only literals and calls; they do not
   contain the formula.
6. Both verifier lines print in the build and Street jobs of the move run, as in the baseline, with the same module
   count. Lint: the same issues by (id, severity, message, location). Release, Street, route cutter, map style and
   tile worker green; Street's counts equal. `kotlin-stdlib` 2.4.21 in both (`:app:dependencies` for
   `releaseRuntimeClasspath` locally on both commits if the toolchain runs; and the dex file holding
   `kotlin/KotlinVersion` byte-identical across the APKs).
7. **What else the debug APK differs in:** the two dex files the classes leave and join, and their string tables;
   the renamed method and the two callers' invoke instructions in the `:app` dex file (item 4); the version string
   and code (a different commit) in the manifest, `BuildConfig`, `AppUserAgent` and the settings footer string; the
   checksums and signature these carry. **And `$stable` (read in the baseline, premise 4): both
   `CivilTwilight` and `SunCrossing` lose their static `$stable` field** after the move, because `:shared` is not
   compiled with the Compose compiler plugin; with it any `<clinit>` instruction that only set it goes (D8 may already
   have folded it, as with `Turn` in the second piece). Nothing holds either object as Compose state or takes it as a
   composable parameter (both are `object`s called statically through `INSTANCE`), so this is inferred to change
   nothing at run time. Every other class in every other dex file unchanged; the dex file count stays 27.

## 11. Disclosures for sections 9 and 10

**Confirmed against inferred.** Confirmed by reading: the bases; both files whole; the callers and the tests by grep;
the test clocks and regexes named in item 5. Inferred: common-library availability on iOS; the module name in the
mangled suffix until premise 4 reads it; that no synthetic class is produced; every number in item 5, which comes from
a Python port, not from the Kotlin code (the port agrees with the KDoc's recorded 13 s worst case, which is evidence
the port is faithful, not proof).

**Could not determine (yet).** Whether every screen rig is free of a width assertion a changed digit could cross;
the move run's counts.

**Premises that were wrong.** The dispatch's step 3 item 7 expects no lost `$stable`; the baseline dex shows both objects
carry one (premise 4), so I predict both lose it. The dispatch's "three callers" of the mangled method are four
invoke sites: `CivilTwilight.isNight` calls it too.

**Decided beyond scope.** The planted change is five minutes, not the report's one-minute example (item 5 says why).
The baseline run is a new `workflow_dispatch` run at `2a3af2940` (46965107686, success on attempt 1, all seven jobs green): no run existed on this branch.
`isNight`'s own call is a fourth invoke of the renamed method, beside the dispatch's three callers.
