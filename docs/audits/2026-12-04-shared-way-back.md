# Step 1's F: the way back along the walked track into `:shared`: pre-build report (dispatch 2026-12-04-04)

Dispatch: `prompts/preserved/2026-12-04-04-shared-way-back.md` on `records-after-173`, read from the file itself. Intent
RECORD -2278; the owner's word RECORD -2276, verbatim: **"F: the way back"** (asked what runs next, 2026-12-04, among four
chosen). `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` read from `origin/pre-main`; the leaves, fix-rule and
`ReturnWatch` reports (`docs/audits/2026-12-03-shared-leaves.md`, `2026-12-03-shared-fix-rule.md`,
`2026-12-04-shared-return-watch.md`) read for their method and findings. Research R-1 read from Forager-iOS
`research/step1-recording`, sections 1.3, 1.4 and 5.

**Outcome of this report: it stops here, on one question for the owner (section 9, Q1): which walk the replayed-walk
check replays.** Q2 asks the owner to confirm that three more `:app` classes reading unstable is inside RECORD -2248's
acceptance; my reading is that it is, labelled as mine. The move itself needs nothing else: it is measured in a scratch
trial (sections 2 to 7) and ready as section 10 lists. Nothing has moved on this branch.

Every claim is marked (read), (measured) or (inferred), or says it could not be determined. "Measured" means a local build
in a scratch worktree of this clone, detached at `d3149e27e`, never committed; section 13 lists them.

## 1. Base and branch

- `origin/pre-main` is `d3149e27e` (read, fetched at the start and again before this commit), the merge of PR #526 (step
  1's E); RECORD -2275 names it.
- Branch `shared-way-back` cut from it, in its own worktree of this clone (the main checkout is on `ci-cache`).
- `:shared` today (read): 68 Kotlin files in `commonMain`; all of R-1's layers 0 to 6 are there, including `TrackSelfJoin`
  (`joinedTrackRoute`), `RouteLookahead` (`lookaheadIndex`), `MovingPace`, `BarometricHeight`, `NetworkProviderFix`,
  `LiveFixGate` and `ReturnWatch`.

## 2. The closure, measured one compile at a time

The seven files of the dispatch's scope, 909 lines (read, whole):

| File | Lines | Declares |
|---|---|---|
| `domain/ClimbAllowance.kt` | 114 | `CLIMB_ALLOWANCE_SECONDS_PER_METER`, `WayBackClimb`, `climbAllowanceMillis`, `isBarometricTrack`, `barometricTrackHeightsOrNull`, `climbAlongRoute`, `bankedClimb` |
| `domain/ComputeTrackStatisticsUseCase.kt` | 116 | `ComputeTrackStatisticsUseCase`, `ElevationHysteresis` |
| `domain/PathHome.kt` | 188 | `pathHome`, `nextHopBand`, `HopBand`, `PathHome`, the four `HOP_*` constants |
| `domain/RouteLine.kt` | 68 | `RouteLine`, `RouteLinePart`, `RouteLinePartKind`, `nextRouteLine` |
| `domain/TrackHeights.kt` | 80 | `trackHeights`, `smoothedGpsHeights`, two constants |
| `domain/ReturnWalkingTime.kt` | 152 | `returnWalkingTime`, `returnWalkingTimeAlong`, `ReturnWalkingTime`, `DegradeReason`, `WithholdReason`, `UNDER_MEASURED_EXCLUSION_FRACTION` |
| `domain/RouteHome.kt` | 191 | `RouteHome`, `RouteWithheldReason`, `ROUTE_LOOKAHEAD_METERS`, `routeHome` |

**Trial 0, the seven `git mv`'d unedited into `shared/src/commonMain/kotlin/...`, packages unchanged (measured):**
`:shared:compileCommonMainKotlinMetadata` BUILD SUCCESSFUL, no `e:` line, first time. So **the closure is the seven
files and nothing else**: every name they use beyond each other is already in `:shared` (`LatLng`, `Track`,
`TrackPoint`, `Waypoint`, `TrackStatistics`, `GeoDistance`, `joinedTrackRoute`, `lookaheadIndex`, `movingPace`,
`barometricHeights`, `FixFreshness`, `LIVE_FIX_MAX_ACCURACY_METERS`, `isMostlyNetworkFixes`, `hasNoUsablePoints`). R-1's
reference cycle is real (read: `PathHome` names `WayBackClimb`; `ClimbAllowance` names `ComputeTrackStatisticsUseCase`'s
`ElevationHysteresis`; `TrackHeights` names `isBarometricTrack`; `RouteHome` names `PathHome` and `RouteLinePart`;
`RouteLine` names `RouteHome`), so they move together, and with `ReturnWalkingTime` and `RouteHome` (layer 8) in the same
move nothing is split.

Then `:shared:jvmJar :app:compileDebugKotlin :app:compileDebugUnitTestKotlin` (measured): main compiled; the unit-test
compile failed with exactly two errors, both one name (section 4):

```
e: domain/BarometricHeightTest.kt:164:22 Cannot access 'fun smoothedGpsHeights(points: List<TrackPoint>): List<Double?>': it is internal in file.
e: domain/BarometricHeightTest.kt:166:22 Cannot access 'fun smoothedGpsHeights(...)': it is internal in file.
```

**Trial 1, with that one `internal` removed (measured, `--rerun-tasks`):** metadata, `:shared:jvmJar`, `:app` main and
unit-test compiles BUILD SUCCESSFUL, no `e:` line. `:app:compileDebugAndroidTestKotlin` also compiled (the CI step
"Compile the instrumented tests"; no `androidTest` file names any moved declaration, `git grep`, read).

**"What else the walked-track way back needs."** In R-1's 44-file walked-track set (section 1.4), these seven are the last
not yet in `:shared` (read: layers 0 to 6 are all there, section 1). The production callers stay in `:app` and are other
pieces (read, `git grep`): `routeHome` is called by `ui/track/TrackRecordingRouteTicks.kt` (the ViewModel's route tick,
R-1's step J), `returnWalkingTime` by `domain/SundownWatch.kt` (sundown, not in step 1), `pathHome` by `SundownWatch.kt`,
`wayhome/WayHomeWatch.kt` and the ViewModel. So after F the iOS app has the way back's arithmetic but **no caller of it**
until its screen (J) or a sundown piece arrives; the reachability on iOS is J's question. The trail way home's users of
these names (`wayhome/FindWayHomeUseCase.kt`, `WayHomeHeights.kt`, `WayHomeProgress.kt`, `WayHomeAhead.kt`, `WayHome.kt`,
`routedata/RegionRouteData.kt`, `route/RouteLegElevation.kt`) stay in `:app` as the owner ruled ("Walked track first",
Forager-iOS RECORD -244) and compile against `:shared` unchanged (measured, trial 1).

## 3. JVM-only uses

None (read, every line of the seven, and measured: the common-metadata compile, which resolves against the common
standard library only, accepted them unedited). No `java.*` import, no `Math.`, no `System.`, no `synchronized`, no
`String.format`; `kotlin.math.abs` and `roundToLong` are common. R-1's "none found" for layers 7 and 8 holds.

## 4. `internal` names

- `smoothedGpsHeights` (`TrackHeights.kt:38`) is `internal` and used from `:app` tests only:
  `BarometricHeightTest.kt:164`, `:166` (read, `git grep`; measured: the two errors above). **Edit: `internal` removed.**
  It becomes public API of `:shared`. No main-code user outside its file.
- No other `internal` in the seven (read). `private fun symmetricWindow` (`TrackHeights.kt:62`) stays private.

## 5. Cross-module smart casts

None (measured): no `e:` line in any compile of trial 1, and `:app`'s Kotlin warnings are **1,660 in the base and 1,660
in the trial, the same lines** (sorted, paths normalised; base `d3149e27e` built in a second worktree with
`--rerun-tasks`). The leaves' one smart-cast break (a test reading `Track.endedAtEpochMillis`) does not recur.

## 6. `$stable` and the stability file

Measured with `ReadStable.java` (every `:app` class's static `$stable`, `:app`'s debug runtime classpath and
`android.jar`) and the Compose compiler's reports (a local, uncommitted reports block in both worktrees), compared by
`stab.py`.

**What leaves `:app`:** 11 classes that carry `$stable`: **7 with `0`** (`ComputeTrackStatisticsUseCase`,
`ElevationHysteresis`, `ReturnWalkingTime.Withheld`, `RouteHome.Withheld`, `RouteLine`, `WayBackClimb.Measured`,
`WayBackClimb.NoBarometer`) and **4 with `8`** (`PathHome`, `ReturnWalkingTime.Estimate`, `RouteHome.Ahead`,
`RouteLinePart`). 1,129 classes with `$stable` in the base, 1,118 in the trial, no load error in either.

**Without stability lines (trial 1):** 4 `:app` classes go from `0` to `8`: `AvailabilityScreenNavigation`,
`WaypointRouteShown`, `MapOverlayContent`, `RouteOnMap`. The reports show 7 classes `runtime` to `unstable`.

**With the 7 stable classes added to `app/compose-stability-shared.conf` (trial 2), the mechanism the owner ruled
(RECORD -2248) and the file's own rule ("A class moved to :shared later is added here only if it was stable"):**
- `WaypointRouteShown` returns to `0` (`runtime` to `stable` in the report).
- **3 classes stay changed, `0` to `8`:** `AvailabilityScreenNavigation`, `MapOverlayContent`, `RouteOnMap`. The reason, read
  from the reports, is the leaves' (their section 5): in the base the compiler wrote `RouteOnMap` as `Runtime(RouteLine)`
  alone and left out its uncertain `straight: List<LatLng>?`; with `RouteLine` certain, `Uncertain(List)` is what is left.
  `MapOverlayContent` and `AvailabilityScreenNavigation` take theirs from `RouteOnMap` and `RouteLine` the same way.
  These are the same three E's option A measured (its report, section 3).
- Composables: 475 in both, **no parameter's stability changed**; metrics equal (skippable 994, known-stable arguments
  18,786, unknown 1,069, known-unstable 132). Composables taking the three directly (read, report):
  `AvailabilityScreen` and `AvailabilityScreenFrameCall` (`navigation`), `MapDataRefresh` and `SightingsMap` (`route`).
- **What it changes at run time (inferred, as the leaves):** strong skipping is on, so those parameters are compared by
  identity instead of `equals` when their `$stable` reads `8`: a `RouteOnMap` built afresh but equal recomposes
  `SightingsMap` and `MapDataRefresh` where it skipped before. Work, not output.
- **`:app` class files** (trial 2 against the base, by hash then `javap -c -p -v`): 7 differ, all in their stability
  only (`$stable`'s static initialiser and the constant pool's numbering): `AvailabilityScreenNavigation`,
  `CompactMapNavigation`, `CompactScaffoldMapInputs`, `WaypointRouteShown`, `CartographyEntryEdits`,
  `CartographyEntryOpening`, `RouteOnMap`. 27 class files leave (the seven files' classes and facades); none is added. No
  composable's class file differs.

This is the residue the leaves priced and the owner accepted under RECORD -2248 ("accepting that 10 classes stay unstable
(extra recomposition only, to be measured again)"), now 3 more. **My reading** is that it is inside that acceptance and
needs no new choice; it is put to the owner as Q2 only because the acceptance named a number.

## 7. The tests that exercise each file

No test moves (`shared/build.gradle.kts`: "No tests live here"). Direct test files (read; scanned by script for the 13
characters Kotlin/Native refuses in a backticked name, and for JVM-only APIs); "test files naming it" counts files under
`app/src/test` naming the file's declarations (`git grep -E`):

| File | Test files naming it | Direct tests: cases, refused names, JVM-only |
|---|---|---|
| `ClimbAllowance` | 7 | `ClimbAllowanceTest` 5, 3, JUnit 4 only; `ClimbAllowanceCostTest` 1, 1, **`System.nanoTime` (`:37`, `:39`) and `String.format` (`:57`)**, a timing test |
| `ComputeTrackStatisticsUseCase` | 16 | `ComputeTrackStatisticsUseCaseTest` 11, 5, JUnit 4 only |
| `PathHome` | 13 | `PathHomeTest` 11, 5, JUnit 4 only |
| `RouteLine` | 16 | `RouteLineTest` 5, 5, JUnit 4 only |
| `TrackHeights` | 3 | `TrackHeightsTest` 5, 3, JUnit 4 only; `BarometricHeightTest` (`smoothedGpsHeights`, section 4) |
| `ReturnWalkingTime` | 8 | `ReturnWalkingTimeTest` 12, 3; `ReturnWalkingTimeAlongTest` 2, 1; JUnit 4 only |
| `RouteHome` | 8 | `RouteHomeTest` 12, 9, JUnit 4 only |

None uses `@RunWith` (read). Trial 2's whole `:app` unit suite (measured): **7,680 tests, 24 skipped, 5 failures, the same
5 sundown-line UI tests that fail on this machine at the base** (E's report, section 8: `RouteCardOn…Font20…` three,
`RouteCardSundownStepsAsideFont20Test`, `NextTurnRightPartSettlesTest`; CI passes them). Every direct class above: 0
failures.

## 8. The replayed-walk check (R-1's step F evidence)

R-1, section 5, row F: "one stored walk replayed (a fixture without positions in the repository's text) giving the same
route on both". What it would take, as far as this side can say:

- **What is compared:** `routeHome`'s and `pathHome`'s results for one walk at chosen moments: the route's point indices
  (`joinedTrackRoute(...).route`), `joinsOnRoute`, `trackMeters`, the lookahead's index along the route, `hopBand`,
  `WayBackClimb`, and `returnWalkingTime`'s `walkingMillis` and degrade reasons. Android writes them; the iOS repository
  replays the same walk and compares. Indices, counts and metres carry no position, so the expected-output file holds
  none.
- **Exactness (inferred, not measured):** `GeoDistance` runs on `kotlin.math`, which is the JVM's on Android and the
  platform's `libm` under Kotlin/Native; their last bits can differ. Indices and counts can be compared exactly only if no
  route choice is a tie at the last bit; metres need a stated tolerance (I would propose 1 mm on a route's length).
  `TrackSelfJoin`'s shortest-route search breaks ties by its own heap order (the leaves' report), the same code on both,
  so equal distances choose the same way; nearly-equal ones could in principle differ.
- **Which walk is the open question (Q1).** "Stored walk" reads as a walk the app recorded; the standing rule is no
  positions in any repository (e.g. `prompts/preserved/2026-10-06-01.md:111`, "No coordinates, addresses, databases…").
  No stored walk is available to this session (`~/Zynergy/device-evidence` does not exist here; read). The options and
  what each needs are in section 9.

Nothing of the check is built; it is not in this piece's build list (the dispatch names E1, E2, E3, the verifiers,
`$stable`, the CI steps and the pin), so it waits on Q1.

## 9. Questions for the owner

**Q1, the replayed walk: which walk, and in this piece or later.**
- (a) **A made-up walk.** An `:app` test builds a walk from a fixed seed and a few shape figures (out along a path, a
  loop that crosses itself so the self-join fires, a switchback, barometric pressures), writes it as a fixture file of
  points relative to a made-up origin, and writes Android's results beside it (section 8's list). No real position at
  all; the walk's shape is mine to design. Built in this piece, after the move.
- (b) **One of the owner's recorded walks, with its place removed.** Each point kept as metres east and north of the
  first point, with its time and pressure; the replay puts it at a made-up origin. The real shape of a real walk enters
  the repository, but no coordinate. It needs the owner to supply the walk (none is reachable here) and to accept the
  shape in the repository.
- (c) **Not in this piece.** The move goes ahead with the evidence the dispatch lists; the replay is dispatched with the
  iOS half of F.
- My recommendation, as mine: (a), because it needs nothing from the owner's data and can be designed to include the
  cases that could fail it (a self-join, a near-tie, a barometric track). Not marked as the owner's.

**Q2, three more `:app` classes reading unstable (section 6).** The owner's word, RECORD -2248: "Accept all four
(Recommended)", a stability configuration in `:app` "accepting that 10 classes stay unstable (extra recomposition only,
to be measured again)". This piece adds seven stable classes to that file and leaves three more `:app` classes
(`AvailabilityScreenNavigation`, `MapOverlayContent`, `RouteOnMap`) reading unstable; no composable parameter or metric
changes. First option: as ruled in -2248, the file grows and the three are accepted. My reading is that -2248 already
covers it.

## 10. The move, ready (what the move commit will hold, unless Q1 or Q2 change it)

- `git mv` of the seven files to `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/`, packages unchanged.
- `TrackHeights.kt`: `internal` removed from `smoothedGpsHeights`, its KDoc saying why (`:app`'s `BarometricHeightTest`).
- Comment-only, as the review asked of E (`925218fa7`): two KDoc links to `:app` names `:shared` cannot see become plain
  text: `[CompassTrustJudge]` (`PathHome.kt:31`) and `[heightProfileOf]` (`TrackHeights.kt:7`).
- `app/compose-stability-shared.conf`: the 7 stable classes of section 6, one per line.
- No other file; no test edit; no build-file change.
- Modular-code answers: no file changes size beyond a comment line; nothing over 800 lines; no new file; nothing
  order-dependent moves (no composable, Back handler or effect).

## 11. Mechanism prediction (nothing below has run on a move commit)

Informed by trials 1 and 2 and by the plants run on trial 2's tree (section 13): both plants applied by `sed`, the full
`:app` unit suite run (build log: no `e:` line), the files then restored from copies saved before the edit and checked by
`sha256sum -c`.

1. **Compile.** No ` e: ` line in any job; the metadata step green; `:app` Kotlin `w:` lines equal to the baseline's, sorted,
   in build and Street (1,660 and 1,660 locally); the instrumented-test compile green.
2. **E1.** Against a baseline run at `pre-main`'s code: every row present with the same outcome; no new row; no row gone.
   The five sundown-line tests that fail on this machine pass in CI, as they did for E.
3. **E2, on a throwaway `shared-way-back-revert` from the move commit, one commit, two plants:**
   - **P1, `PathHome`:** `nextHopBand`'s counted-band leave rule, `else -> hopMeters >= HOP_LEAVE_BELOW_METERS`
     (`PathHome.kt:140`), becomes `else -> hopMeters > HOP_ENTER_ABOVE_METERS`: the hop band loses its hysteresis (the
     owner's restored ruling). **Reds, three:** `PathHomeTest` "a hop hovering around 25 m stays counted once entered,
     rather than flickering" ("expected:<[COUNTED, COUNTED, COUNTED, COUNTED]> but was:<[COUNTED, NONE, COUNTED, NONE]>",
     `:168`); `PathHomeTest` "a counted hop leaves the band only below 20 m, and a far hop only below 45 m"
     ("expected:<COUNTED> but was:<NONE>", `:180`); `SundownWatchWayHomeTest` "the track's hop band is carried while the
     way home is in use, so a fallback starts from it" ("precondition: the hop is counted from COUNTED", `:99`).
   - **P2, `RouteHome`:** the lookahead's start, `hopMeters + ROUTE_LOOKAHEAD_METERS` (`RouteHome.kt:179`), becomes
     `ROUTE_LOOKAHEAD_METERS`: measured from the stored point, not the walker's assumed place (the planner's ruling,
     option B). **Reds, three, all `RouteHomeTest`:** "out and back with the stored track 22 m behind the walker - the
     lookahead is still 25 m ahead of them" (`:64`, "(22 + 25) m along from the stored point…"); "a walker 30 m off the
     path is still on the route, and is pointed about 45 m up it, as the rule does" (`:137`); "a path that winds hard
     inside the lag - the lookahead lands behind the walker, as ruled" (`:209`); each failing in `assertNear`
     (`RouteHomeTest.kt:275`).
   - So **exactly 6 reds** in `testDebugUnitTest` in the build job and the same 6 in Street; none in
     `testDebugUnitTestOlderSdks`. Measured locally: those 6 and the 5 machine-only sundown-line tests, nothing else.
4. **E3.** The seven files' classes leave the `:app` dex files for the dex holding `:shared`'s classes; dex file count
   unchanged; no class name added or gone overall. D8's synthetic lambdas compared as a multiset.
5. **`$stable`:** as trial 2 (section 6): 11 classes gone; 3 `:app` classes `0` to `8`; no composable parameter changed;
   skippable 994.
6. **`:app` bytecode:** the 7 classes of section 6 (stability only), plus the version-string classes (`BuildConfig`,
   `AppUserAgent`, `AvailabilitySettingsUiKt`); nothing else.
7. **Verifiers.** Both "Verified" lines in build and Street with the baseline's module count (no dependency added); the
   schema-export check unchanged; lint's issues equal; release, route cutter, map style, tile worker green.
8. **The metadata step:** green; it cannot show a refusal for this piece, since trial 0 compiled unedited (the step's own
   control is the leaves').
9. **The pin:** the move commit and `git rev-parse <commit>:shared`, after its CI run is green.

## 12. What this cannot show

- The iOS compile of the seven (no macOS host here; the iOS repository's half). Shown: the common-metadata compile.
- Whether `kotlin.math` gives the same last bits on Kotlin/Native (section 8); that is the replay's job.
- The three classes' extra recomposition on a phone.

## 13. What was run locally, and where

Scratch worktrees of this clone under the session's scratchpad, detached at `d3149e27e`, never committed or pushed: `trial`
and `wbbase`. Gradle 9.7, JDK 21 from `Android/env.sh`, `--offline`, `-Pkotlin.compiler.execution.strategy=in-process`; a
local Compose reports block in both.
- Trial 0: the seven moved unedited; the metadata compile; then `:shared:jvmJar :app:compileDebugKotlin
  :app:compileDebugUnitTestKotlin` (the two `smoothedGpsHeights` errors).
- Trial 1: `internal` removed; all four compiles with `--rerun-tasks`; the base the same in `wbbase`; warnings compared.
- `$stable`: both with reports and `printCp`; `ReadStable` and `stab.py`; trial 2 with the 7 lines; class hashes and
  `javap`.
- Trial 2: `:app:compileDebugAndroidTestKotlin :app:testDebugUnitTest` (7,680 tests, the 5 machine-only failures).
- Plants: P1 and P2 by `sed` on copies saved first, the full unit suite (11 failures: the 6 named and the 5 machine-only;
  build log without `e:`), restored from the copies, `sha256sum -c` OK, `git diff` showing only trial 2's edits.

## 14. Disclosures

**Confirmed against inferred.** Confirmed by reading: the seven files whole; their users by `git grep`; the test files'
names, imports and JVM-only calls; the `androidTest` tree's names. Confirmed by measuring (scratch): the closure (trial 0);
the one `internal`; the compiles of trial 1 for metadata, JVM, `:app` main, unit tests and instrumented tests; the warnings;
`$stable` of every `:app` class with and without the 7 lines; the reports and metrics; the class-file differences; the full
suite; the plants' reds. Inferred: the run-time effect of the three classes (work, not output); the last-bit question of
section 8.

**Could not determine.** The iOS compile; whether `kotlin.math` agrees to the last bit across platforms on a real walk;
whether any stored walk exists for option (b), or where.

**Premises that were wrong.**
- None in R-1's section 1.4 for layers 7 and 8: "none found" holds, and the reference cycle is real. R-1 counted no
  `internal`; there is one, `smoothedGpsHeights`, used by a test (E's report had found it for option A).
- The dispatch's "what else the walked-track way back needs": nothing else in `domain`; but the moved code has no caller
  on iOS until step J or a sundown piece (section 2), which is a reachability fact, not a missing file.
- The dispatch lists the replayed-walk check in the report and not in the build; R-1 lists it as F's evidence. Which walk
  it is cannot be settled here (Q1).

**Decided beyond scope.** The two plants' places and forms (chosen to hit an owner's ruling in each file: the hop band's
hysteresis, the lookahead from the walker's assumed place); the two KDoc links in section 10 (comment-only, after E's
review); section 8's comparison list and tolerance, proposed only.

# The move: the owner's answers, the replay's design, and the prediction's additions, written before the move

The owner's words, Forager RECORD -2280, relayed by the planner (verbatim choices): Q1 **"Made-up seeded walk
(Recommended)"** (rejected: "One of your recorded walks", "Leave it to iOS's half"); Q2 **"Accept all four (your
ruling)"**, offered first as -2248's ruling as it stands (rejected: "Not these three"). The planner's go: the replay's
design added here before building (the seed, what is compared, the 1 mm tolerance, where Android's results live for
Forager-iOS to fetch at a pin, a check that the committed results equal what the test computes), then the move, the
replay and the evidence as section 11, and the pin. `origin/pre-main` is still `d3149e27e` (fetched); nothing to merge.

## 15. The replay's design

**Two new test-source files and one fixture, all in `:app`'s test tree** (no test lives in `:shared`):

- `app/src/test/java/com/zynergylabs/forager/app/domain/WayBackReplayWalk.kt` (about 280 lines): the walk, the replay and
  the comparison. **Common Kotlin only**: no `java.*` import, no JVM API, so the iOS repository copies it unchanged at the
  pin. Checked (measured): copied for one compile into `shared/src/commonMain`, `:shared:compileCommonMainKotlinMetadata`
  passed with no `e:` and no warning on it, then the copy was removed.
- `app/src/test/java/com/zynergylabs/forager/app/domain/WayBackReplayTest.kt`: four JUnit 4 tests (below); it reads the
  fixture through the class loader and writes what it computed to `app/build/way-back-replay/`, the only JVM-only parts.
  No test name holds a character Kotlin/Native refuses (scanned).
- **The fixture, Android's results: `app/src/test/resources/fixtures/way-back-replay/way-back-replay.tsv`** (47 lines,
  about 13 KB), fetched by Forager-iOS with `git show <pin>:app/src/test/resources/fixtures/way-back-replay/way-back-replay.tsv`
  beside the generator at the same pin.

**The walk.** Seed **`20261204`**, a SplitMix64 generator over unsigned 64-bit integers. 258 points from a made-up place
(45.0, -122.0, the round figures the unit tests already use), one about every 5 s (`5,000 ms` plus up to ±400 ms drawn
from the seed), about 4.4 m apart. Nine legs: north 60 steps climbing 30 m; east 30; south 30 down 9 m; west 45, across
its own way out (the loop closes and the track joins itself); north 20; east 2 steps, under 10 m (the switchback's
turn); south 20 beside the leg before; west 25 and back east 25 along the same line (an out-and-back). Each step adds
±3 micro-degrees of jitter from the seed to each axis. **Everything is integers until one exact multiplication by 1e-6
per coordinate**, heights are whole decimetres, pressure is `(1,013,250 − 12 × decimetres) / 1000` hPa as a `Float`, so
the walk is the same bits on any platform. GPS altitude carries ±2 m of jitter; every point has a pressure (a barometric
track). The origin waypoint is 30 micro-degrees south and 20 east of the first point (about 3.7 m).
- **`walkDigest`**: FNV-1a 64 over every point's raw bits (latitude, longitude, altitude, time, pressure), in the file's
  header (`5e0fff138ed56d1b`), so the iOS side checks it generated this walk before comparing anything.

**The moments.** After every sixth point from the tenth (41 moments), the walker is ahead of the stored track by one
point; by six every fifth moment (a counted hop, about 26 m); by five the moment after (about 22 m, counted only through
the band's hysteresis); by fifteen every eleventh (far, the route withheld). The hop bands are carried from moment to
moment as the callers carry them (`pathHome`'s band into `pathHome` and `returnWalkingTime`, `routeHome`'s into
`routeHome`). At each: `joinedTrackRoute`, `pathHome`, `routeHome`, `returnWalkingTime` (fresh fix).

**What is compared, one row a moment (19 columns, no position):** the points so far; the route home's point indices;
`joinsOnRoute`; `trackMeters`, `hopMeters`, `hopBand`, `originLegMeters`; the climb and descent along the way back; the
route's kind (ahead, or why withheld), `routeMeters`, the lookahead's index along the route, `lookaheadAlongRouteMeters`,
`aimsAtRouteEnd`, the route's hop band; `walkingMillis`, `climbAllowanceMillis`, the pace's speed, the degrade or
withhold reasons.

**The tolerance (`sameWithin`, in the common file, so both sides use the same rule):** every metres column within
**1 mm**; the speed within one part in a million; `walkingMillis` within what 1 mm moves it at the row's own speed plus
1 ms of rounding; `climbAllowanceMillis` within 2.2 s/m × 1 mm plus 1 ms; every index, count, band, kind, boolean and
reason **exactly**. Android's own check is stricter: the committed text must equal what the test computes, byte for byte.

**The four tests:**
1. "the committed replay results are exactly what the walk computes": text equality with the committed file; on failure
   it names the first differing line, and the computed file is in `app/build/way-back-replay/` to copy over the fixture
   when a rule is changed on purpose.
2. "the committed results hold no position of the walk": no value in the file equals any of the walk's or the origin's
   latitudes or longitudes as Kotlin writes them; no column is named for one.
3. "the walk reaches a long self-join and a counted hop and a far hop and a measured climb": a route jump over more than
   20 points (the loop or the switchback), a counted hop, a hop between 20 and 25 m still counted (hysteresis), a far hop
   with the route withheld, a climb over 1 m and a climb allowance. So the sample holds the cases that could fail it.
4. "the comparison accepts 0_9 mm and refuses 1_1 mm and any other route": `sameWithin` passes a row against itself and a
   0.9 mm shift, and refuses a 1.1 mm shift, a shortened route, a moved lookahead and a changed band.

**Controls, measured on the working tree before the move commit** (each from a copy saved first, restored, `sha256sum -c`
OK): the fixture with one metre value changed by 0.5 m: test 1 red ("line 21"); with the origin's longitude
`-121.99998` written into a row: tests 1 and 2 red ("coordinates found in the committed results: [-121.99998]"). A
first attempt at that control used `45.00004`, which is not one of the walk's coordinates (the jitter moves every point),
and test 2 stayed green, as it should; recorded because it shows the check matches values, not their look. P1 alone:
test 1 red at line 11 and test 3 red ("…between 20 and 25 m and still counted: the band's hysteresis"); P2 alone: test 1
red at line 6.

**What it cannot show on this side:** the iOS rows. Their comparison is the iOS repository's half, with this file copied
at the pin.

## 16. The prediction, changed and added to (section 11 stands except as here)

- **The move commit** also holds the two test files and the fixture of section 15. Nothing else beyond section 10.
- **Item 2, E1:** every baseline row present with the same outcome; the only new rows are `WayBackReplayTest`'s 4, all
  `pass`, in `testDebugUnitTest` only. Street: the baseline's counts plus 4. Locally on the move's tree (with
  `--rerun-tasks`): 7,684 tests, the 5 machine-only failures, nothing else; `:app` warnings 1,660, the base's lines.
  **Seen once locally, not reproduced:** `TrackRecordingServiceSwipeAwayTest` "Record, Return, the ViewModel cleared, then
  a walk away from the start - the off-track notification is posted" failed in one full run of the move's tree
  (`TrackRecordingServiceSwipeAwayTest.kt:231`, an `await` with a timeout) and passed in 5 runs of the class alone, in the
  next full run, and in both plant runs. Not predicted to fail in CI; reported if it does, not touched.
- **Item 3, E2:** the same two plants. **Reds, eight, certain:** section 11's six, plus `WayBackReplayTest` "the committed
  replay results are exactly what the walk computes" ("the first line where the committed results differ … (line 6)",
  P2's lookahead index) and "the walk reaches a long self-join and a counted hop and a far hop and a measured climb"
  ("…between 20 and 25 m and still counted: the band's hysteresis", P1). Measured locally with both plants: those 8 and
  the 5 machine-only. In the build job's `testDebugUnitTest` and in Street; none in `testDebugUnitTestOlderSdks`.
  Possible, not predicted: the swipe-away test above.
- **Item 4, E3:** unchanged; the new test classes are not in the APK.
- **Item 5, `$stable`:** re-measured on the move commit, as the owner's -2248 asks ("to be measured again"): expected as
  trial 2.
- **The pin:** the move commit, its `shared` tree, and the fixture's path at it.

## 17. The move, as built

- **`46807420d42ed16f4a3c12ba5bd1418f97849dfb`** on `shared-way-back`. `git diff --stat -M d3149e27e 46807420d`, outside
  `docs/`: 11 files: the seven renames, `PathHome.kt` (1 comment line), `TrackHeights.kt` (`internal` removed with its
  KDoc line, 2 comment lines rewrapped), `compose-stability-shared.conf` (+7), the two test files and the fixture. (read)
- **A commit boundary went wrong, and is left as it is.** The seven `git mv` renames were staged in the working tree
  when I committed sections 15 and 16, and that commit (`7ef7e75bb`) took the whole index: it holds the report **and the
  seven renames, unedited**. It was pushed before I saw it. Not rewritten (CLAUDE.md, "Push before you tidy": nothing
  pushed is reset or amended). So `7ef7e75bb` alone does not compile its unit tests (the two `smoothedGpsHeights` errors
  of section 2); `46807420d` completes the move, and its message says so. The prediction's text was written before any
  build of the commit, but it did not land in a commit free of the move; what it predicted had been measured on the
  working tree, as section 16 says.
- **For Forager-iOS to pin:** commit **`46807420d42ed16f4a3c12ba5bd1418f97849dfb`** (CI run 47398090800, green on attempt 1),
  `git rev-parse 46807420d:shared` = **`445fcf3738ed92fc92bbdfa79e5b10aecf493f6b`**. The replay at the same commit:
  `app/src/test/java/com/zynergylabs/forager/app/domain/WayBackReplayWalk.kt` (blob `941f6ff3…`) and
  `app/src/test/resources/fixtures/way-back-replay/way-back-replay.tsv` (blob `0926f52b…`, walk digest
  `5e0fff138ed56d1b`). The report commit after it changes nothing outside `docs/`.

## 18. Evidence, against sections 11 and 16

### Runs, all `workflow_dispatch` started by hand

- **Baseline, run 47398085917**, `shared-way-back-baseline` (a throwaway pointer at `9ccd8cb26`: the pre-build report on
  `pre-main`'s code). Success on attempt 1, all 7 jobs. Read: build 145268885701, Street 145268885417, release
  145268885656, lint 145268884993.
- **Move, run 47398090800**, `shared-way-back` at `46807420d`. **Success on attempt 1**, all 7 jobs. Read: build
  145268899548, Street 145268899313, release 145268899698, lint 145268899069.
- **Planted, run 47398095538**, `shared-way-back-revert` at `e9e501623` (one commit on the move: P1 and P2, never merged).
  Failure, as planted. Build job 145268918262 (attempt 1) read. Street: attempt 1 (145268917827) failed before any test,
  "Could not get resource '…/nativeruntime-dist-compat-1.0.18.jar'" (Maven Central); attempt 2 (145282730643, that job
  alone rerun) failed in plugin resolution, "Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21'] was not
  found"; attempt 3 (145286982242) ran the tests and is the one read. Its `testDebugUnitTestOlderSdks` lost two classes
  to Robolectric's own download ("`AlertDeliveryOutcomeTest` and `AndroidAlertDeliveryTest` classMethod FAILED …
  MavenArtifactFetcher.java:129 … IOException"), the outside failure E's run saw; not rerun again, since the planted
  reds it exists for are all readable in its `testDebugUnitTest`.

Scripts (scratch, not committed): `cases.py`, `cmp.py`, `dexdiff.py`, `ReadStable.java`, `stab.py`; job logs and
artifacts through `gh`.

### 1. Compile: **held**
No ` e: ` line in any job of the three runs. Kotlin `w:` lines for `:app` sources, sorted, equal job for job: build 1,660
and 1,660, Street 1,654 and 1,654, release 27 and 27, lint 27 and 27. Actionable tasks equal job for job (build 47, 4,
62, 42; Street 47, 42; release 63; lint 36); no `FROM-CACHE`.

### 2. E1, per-case list: **held**
Baseline 7,704 rows (7,680 `testDebugUnitTest`, 24 `testDebugUnitTestOlderSdks`); move 7,708: every baseline row present
with the same outcome; the only new rows are `WayBackReplayTest`'s 4, all `pass`, in `testDebugUnitTest`. Control (row
100 flipped, row 200 deleted): detected. Street "1160 suites: {'tests': 7674, 'failures': 0, …}" to "1161 suites:
{'tests': 7678, 'failures': 0, …}", four more. The swipe-away test seen failing once locally (section 16) passed in both
runs; the five machine-only sundown-line tests passed in both.

### 3. E2, the planted changes: **held exactly**
Build job: no ` e: ` line; "7684 tests completed, 8 failed, 24 skipped": `PathHomeTest` ×2, `RouteHomeTest` ×3,
`SundownWatchWayHomeTest` ×1, `WayBackReplayTest` "the committed replay results are exactly what the walk computes" and
"the walk reaches a long self-join and a counted hop and a far hop and a measured climb": the eight of section 16, by
name, and nothing else. Street (attempt 3): no ` e: ` line, "7654 tests completed, 8 failed" in `testDebugUnitTest`, the
same eight; the two older-SDK download failures above are not plant reds. The revert branch stays on the remote, never
merged; it and the move differ in the two plant lines only.

### 4. E3, where the classes are: **held**
Both debug APKs: 27 dex files, 46,794 class names, the same names. The 27 classes of the seven files moved from
`classes12.dex` to `classes2.dex`, which holds `:shared`'s classes (`GeoDistance`, `ReturnWatch` there in both): 353 to 380.
Normalized `dexdump` differs for 27 classes: 17 of the moved ones (the classes lost `$stable` and `@StabilityInferred`;
the file facades differ only in debug local-variable names of inlined lambdas, `it\1` against `it`, read for
`RouteLineKt`, `PathHomeKt`, `ClimbAllowanceKt`; `:app`'s compiler marks inline scopes, `:shared`'s does not), the 7
stability-only classes of section 6, and the version classes `BuildConfig`, `AppUserAgent`, `AvailabilitySettingsUiKt`.
No D8 lambda renumbered.

### 5. `$stable` and Compose, re-measured on the move commit (-2248's "to be measured again"): **held**
A clean worktree at `46807420d` with a local reports block (restored after): `ReadStable` 1,118 classes, no load error,
**equal to trial 2 line for line**: the 11 moved classes gone; `AvailabilityScreenNavigation`, `MapOverlayContent`,
`RouteOnMap` `0` to `8`; every other class as the base. Reports: `WaypointRouteShown` `runtime` to `stable`; 475
composables, no parameter changed; skippable 994, known-stable 18,786, unknown 1,069, known-unstable 132.

### 6. `:app` bytecode: **held**
Class files at `46807420d` against the base: 9 differ: the 7 of section 6 (stability only) and `AppUserAgent`,
`AvailabilitySettingsUiKt` (the version string); 27 gone; none added.

### 7. Verifiers, jobs: **held**
"Verified: credits/software.json covers all 198 modules on releaseRuntimeClasspath…", "Verified: no test-only class or
manifest entry in app-debug.apk." in build and Street of both runs; "Verified: app/schemas/ is exactly what the build
exported." in both builds. Lint: 16 issues each, identical by id, severity, message and location. Release, Street, route
cutter, map style, tile worker green.

### 8. The metadata and instrumented-test steps: **held**
`:shared:compileCommonMainKotlinMetadata` BUILD SUCCESSFUL in the build job of both runs (4 s, 6 s); `:app:assembleDebugAndroidTest`
BUILD SUCCESSFUL in both (12 s, 20 s).

### Predictions scored
Every item of sections 11 and 16 held as written: E2's eight reds exactly, in both jobs. Not predicted: three outside
download failures in the planted run's Street job, two of them rerun.

## 19. Disclosures for sections 15 to 18

**Confirmed against inferred.** Confirmed by reading: every run, job, artifact and count above, both APKs' dex layout,
both lint reports. By measuring locally: `$stable` and the reports on the move commit, the class files, the replay's
controls, the common-metadata probe of the generator. Inferred: that the iOS side's rows will agree within the
tolerance (`GeoDistance` and the barometer's `pow` on Kotlin/Native); that the stability-only class changes are work,
not output.

**Could not determine.** The iOS rows, and so whether 1 mm is enough or more than needed. Why the swipe-away test failed
once locally (an `await` with a timeout during a full parallel run; it passed every other time).

**Premises that were wrong.** Mine: the self-join assertion as first written (`joinsOnRoute > 0`) passed on any
straight leg, since points 4.4 m apart join their second neighbours within 10 m; it was changed, before the fixture was
committed, to a route jump of more than 20 points. And the first lead schedule never made a hop between 20 and 25 m, so
P1 did not change the rows; the fifth-point moment was added so it does (section 15).

**Decided beyond scope.**
- The walk's shape, seed, origin, moments, the 19 columns and the tolerances for the two times and the speed (the
  planner gave the 1 mm for metres).
- `sameWithin` lives in the common generator file, so both sides compare with one rule.
- The commit boundary of section 17, not rewritten.
- `shared-way-back-baseline` and `shared-way-back-revert` stay on the remote, never merged.

# The review's S2 and S3, and the replay's missing cases (written before the change)

The independent review (`docs/audits/2026-12-04-shared-way-back-review.md`, `c4052d8e4`, `dde720e8a`): no blocker, three
should-fix (S1 to S3), five notes. The owner's word, Forager RECORD -2283, relayed by the planner (verbatim): **"Fix S2,
S3 + cases, keep S1, merge (Recommended)"**. The planner's terms: S2, the no-position test checks every cell's range and
shape, so no cell can hold a latitude- or longitude-like value or a pair that reconstructs one, shown red on a planted
offset coordinate; S3, the comparison's control covers every column, each changed alone refused; the walk extended so
the replay reaches `aimsAtRouteEnd` true, the no-barometer zero allowance, a withheld kind other than `OFF_ROUTE` if the
code allows it, and a deliberate near-tie, each named in the fixture's rows; the fixture regenerated and held by the
file-equality test; `7ef7e75bb` kept (S1); this report section committed before anything is staged, and
`git diff --cached --stat` read before every commit.

## 20. What changes, and the prediction

**Only test sources and the fixture change** (`WayBackReplayWalk.kt`, `WayBackReplayTest.kt`, `way-back-replay.tsv`).
Nothing under `shared/` or `app/src/main`, so **the pin's `shared` tree stays `445fcf3738ed92fc92bbdfa79e5b10aecf493f6b`**
and only the fixture's blob and the commit change.

**A case column.** Each row gains a first column, `case`, naming why it is there (20 columns in all):
- `walk`: the 41 moments of section 15, unchanged in their inputs.
- `aims-at-end`: two moments before them, after 2 and 4 points, where the route home is shorter than the hop plus 25 m,
  so the needle aims at the start itself (`aimsAtRouteEnd` true).
- `no-barometer`: the same walk with every pressure removed, at 3 moments (64, 154 and 258 points): heights not
  barometric, so `WayBackClimb.NoBarometer` (written `-1.0` in both climb columns) and a zero climb allowance.
- `no-usable-points`: a track with no point: `routeHome` withholds with `NO_USABLE_POINTS`, `pathHome` gives none, and
  `returnWalkingTime` withholds with `NO_USABLE_POINTS` (the code's only other withheld kind: `RouteWithheldReason` has two
  values, read). And `one-usable-point`: one kept point with three excluded, where `routeHome` still routes but
  `returnWalkingTime` withholds (`hasNoUsablePoints`, `NetworkProviderFix.kt:107`).
- `near-tie`: a second, jitter-free walk round a rectangle (east, north, west, south back to the start, then north and
  east again to the far corner), so from its last point two ways home along the track differ only in which east-west
  side they take: at 45° the upper side is shorter by about 0.2 mm in 44 m (the cosine of latitude). That margin is
  far below the 1 mm tolerance and far above a last bit; the second pass also lies exactly on the first, so the search
  meets equal-length alternatives as well. The test computes the two sides' lengths and asserts they differ by more than
  0 and less than 1 mm.

**S2, the shape check.** A check per column of what a cell may hold: whole numbers (`points`, `joinsOnRoute`,
`lookaheadIndex`, the two times: `-1` or not negative); the route (`-` or whole numbers below `points`); names from the
closed sets (bands, kinds, reasons, cases); a boolean; metres and speed (`-1.0`, or from 0 to 10,000). Then, over every
number in a row: none in the made-up place's degree bands (44.9 to 45.1, and -122.1 to -121.9, or their absolute
values), none between 0 and 0.01 exclusive (a degree offset across this walk is under 0.01°), no cell equal within 1e-9
to any latitude or longitude of the walks, and **no pair of cells whose sum or difference is within 1e-9 of one**. The
check is a function, run on the committed file (no finding) and, in the same test class, on planted copies that must each
be caught: a walk latitude in a cell; a degree offset of a point from the start in a cell; two cells that add up to a
point's latitude; and a new column holding a longitude.

**S3, every column.** One wrong value per column, all 20, each refused alone by `sameWithin`; and for the tolerance columns
the bound itself: 0.9 mm accepted and 1.1 mm refused for every metres column, the speed's one part in a million, and the
two times at their bound accepted and one past it refused.

**Prediction** (written before any of it is built):
1. `WayBackReplayTest` holds 6 tests (the file equality; the shape check on the committed file; the planted copies caught;
   the named cases; every column refused; the tolerance bounds), all pass locally and in CI.
2. The rows hold each named case with its property: `aimsAtRouteEnd` true in both `aims-at-end` rows; `-1.0` climb and 0
   allowance in the 3 `no-barometer` rows; `NO_USABLE_POINTS` in `no-usable-points` (route kind and time) and in
   `one-usable-point` (time only); the `near-tie` rows' sides differing by less than 1 mm.
3. CI on the new tip green on all jobs (an outside download failure rerun by its job only); E1 against the move run: every
   row the same, `WayBackReplayTest`'s 4 rows replaced by its 6 (the two renamed or added named in section 21).
4. `git rev-parse <tip>:shared` = `445fcf3738ed92fc92bbdfa79e5b10aecf493f6b`.

## 21. As built, the evidence, and the new pin

- **`56321a21cdfe2578a48762cbe1fbaaf9f3529119`** on `shared-way-back`, after `1ee8de21e` (section 20, the report alone,
  pushed first). `git diff --cached --stat` read before each commit: section 20's commit held the report alone (59
  lines); this one held exactly `WayBackReplayTest.kt`, `WayBackReplayWalk.kt` and `way-back-replay.tsv`. Nothing under
  `shared/` or `app/src/main` changed since `46807420d` (read, `git diff --stat`). `7ef7e75bb` kept (S1).
- **The new pin, for Forager-iOS:** commit **`56321a21cdfe2578a48762cbe1fbaaf9f3529119`** (CI run 47413980186, green on
  attempt 2), `git rev-parse 56321a21c:shared` = **`445fcf3738ed92fc92bbdfa79e5b10aecf493f6b`** (the same tree as
  `46807420d`'s), the fixture `app/src/test/resources/fixtures/way-back-replay/way-back-replay.tsv` blob
  **`d5eeefe4fc8b46faac91e44caf9610c736629271`**, the generator `WayBackReplayWalk.kt` blob `1b0db8eb5ee7…`. Header:
  walk digest `5e0fff138ed56d1b` (unchanged), near-tie digest `fa494ddebde66c0d`, 20 columns, 51 rows (6 header lines before them; counted).

### The fixture's rows by case (read)
`aims-at-end` 2 (after 2 and 4 points, `aimsAtRouteEnd` true); `walk` 42; `no-barometer` 3 (climb and descent `-1.0`,
allowance `0`); `no-usable-points` 1 (route kind and time `NO_USABLE_POINTS`, route `-`); `one-usable-point` 1 (route
`AHEAD` with route `0`, time `NO_USABLE_POINTS`); `near-tie` 2 (route `60,58,56,54,28,49,48,34,36,42,0`: home by the upper
and left sides, through joins between the two coincident passes; the lower way is longer by under 1 mm, asserted in the
test from the two sides' lengths).

### Controls, local, before the commit
The shape check's plants, each caught for its own reason (findings printed by a temporary `println`, the test file
restored from a copy, `sha256sum -c` OK): a walk latitude in a metres cell ("45.001484 is in the place's degree bands",
"… is a coordinate of the walks"); a degree offset in a metres cell ("0.0014839999999978204 is small enough to be a degree
offset"); a pair ("40.0 and 5.001483999999998 reconstruct a coordinate"); a new column holding a longitude ("<-122.000003>
is not that column's shape"). The first run of the shape check on the committed rows found "49.0 and 4.0 reconstruct a
coordinate" (a `points` and a `joinsOnRoute` adding to the start's whole 45.0): whole-number cells add up to the
made-up start's whole degrees all the time, so the coordinate and pair rules now use the coordinates that are not whole
degrees, and the band and offset rules apply to the metres and speed columns; the whole start is left to the band rule.

### CI, run 47413980186 (`workflow_dispatch`, `shared-way-back` at `56321a21c`)
- Attempt 1: every job green but the build job, whose `testDebugUnitTestOlderSdks` lost three classes to Robolectric's own
  download (`AlertDeliveryOutcomeTest`, `PhotoViewerSaveRawToFolderTest`, `PhotoViewerSaveToFolderTest`, "classMethod
  FAILED … MavenArtifactFetcher.java:129 … IOException"); no ` e: ` line. Failed jobs rerun.
- **Attempt 2: success, all 7 jobs.** Read: build 145338808391 (no ` e: `; `:app` `w:` 1,660; the three "Verified" lines;
  the metadata and instrumented-test steps run), Street 145324718067 (attempt 1, green: "1161 suites: {'tests': 7680,
  'failures': 0, …}", `w:` 1,654).
- **E1 against the move run 47398090800:** 7,708 rows to 7,710; every row the same but `WayBackReplayTest`'s: its 3
  renamed or replaced tests gone (the old no-position, comparison and walk-reaches tests) and 5 new, all six of the class
  `pass` (artifact of attempt 2, the class's timestamp inside that job). Street 7,678 to 7,680.

### Against section 20's prediction
Items 1, 2 and 4 held as written. Item 3 held after one rerun of an outside failure. **Wrong in section 20 (and 15):**
"the 41 moments" of `walk`; there are 42 (every sixth point from the tenth to the 256th), as the review counted; the
test asserts 42.

### Disclosures for sections 20 and 21
**Confirmed against inferred.** Read: the runs, jobs, logs, the test report and the fixture's rows. Measured locally: the
six tests, the four plants' findings. Inferred: that the iOS side will reproduce the near-tie's route (its margin is
0.2 mm, far above a last bit, but the coincident second pass gives equal-length alternatives whose order on Kotlin/Native
is the iOS repository's to see).
**Could not determine.** The iOS rows.
**Premises that were wrong.** The 41 above. The first shape check's pair rule over whole degrees, caught by its own run on
the committed rows before the commit.
**Decided beyond scope.** The case column (a 20th column) and its names; `one-usable-point` beside `no-usable-points`;
the near-tie as a second, jitter-free walk; the shape rules' bounds (10,000 m, 10 m/s, bands of 0.1°, offsets under
0.01°, 1e-9).
