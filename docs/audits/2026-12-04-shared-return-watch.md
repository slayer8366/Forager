# Step 1's E: `ReturnWatch` into `:shared`: pre-build report (dispatch 2026-12-04-01)

Dispatch: `prompts/preserved/2026-12-04-01-return-watch.md` on `records-after-173`, read from the file itself. Intent
RECORD -2263; the owner's word RECORD -2262, verbatim: **"E + H in parallel (Recommended)"**. `CLAUDE.md` and
`.claude/skills/modular-code/SKILL.md` read from `origin/pre-main`; the leaves report
(`docs/audits/2026-12-03-shared-leaves.md`) and the fix-rule report (`docs/audits/2026-12-03-shared-fix-rule.md`) read for
their findings on smart casts, `$stable` and the metadata step. Research R-1 read from Forager-iOS
`research/step1-recording`, sections 1.3 (F-A), 1.4 and 4.2.

**Outcome of this report: it stops here.** The split (section 3) and the lock (section 4) are the owner's choice. Nothing
has moved on this branch.

Every claim is marked (read), (measured) or (inferred), or says it could not be determined. "Measured" means a local build
in a scratch worktree of this clone, detached at `30fb22c9a`, never committed; section 9 lists them.

## 1. Base and branch

- `origin/pre-main` is `30fb22c9a` (read), the merge of PR #524 (step 1's D); RECORD -2261 names it.
- Branch `shared-return-watch` cut from it and pushed at its base before this commit (read). Worked in a separate worktree
  of this clone, because its main checkout is on `ci-cache` (read, `git worktree list`).
- `:shared` today: 62 files in `commonMain`, `kotlinx-coroutines-core` and Room in `commonMain`, no other source set, no
  `atomicfu` declared (read: `shared/build.gradle.kts`, `git grep -i atomicfu` finds nothing in this repository).

## 2. The dependency closure of `ReturnWatch`

`domain/ReturnWatch.kt`, 398 lines (read, whole). **Measured (trial 0, the file moved unedited):**
`:shared:compileCommonMainKotlinMetadata` failed with 25 `e:` lines, every one of them one of three things:

| What | Where (`ReturnWatch.kt`) | Where it lives |
|---|---|---|
| `ShownTrail` (type, and its `generation`, `points`, `line`, `trackBack`, `place`) | `:131`, `:364`-`:369`, `:374`-`:377` | `domain/WayHomeOnCourse.kt:24` |
| `isHeadingBackAlong` | `:377` | `domain/WayHomeOnCourse.kt:119` |
| `synchronized` (8) and the non-local `return`s inside it (5) | `:171`, `:177`, `:191`, `:207`, `:222`, `:239`, `:248`, `:270`; returns `:192`, `:193`, `:223`, `:271`, `:272` | Kotlin's JVM `kotlin.synchronized`; the lock is `Any()` at `:136` |

Everything else it names is already in `:shared` (measured: no other unresolved name): `ComputeReturnToStartUseCase`,
`AlertDelivery`, `Alert`, `AlertKind`, `OffTrackJudge`, `FixProvider`, `GeoDistance`, `hasArrived`
(`NavigationReadout.kt:69`), `TrackRecordingMode`, `ReturnToStartInfo`, `TrackPoint`, `LatLng`, and the coroutines flow
types. R-1's F-A is confirmed (read): the constructor takes `wayHomeTrail: (trackId: String) -> ShownTrail?` (`:131`) and
`dottedPartNow` calls `isHeadingBackAlong` (`:377`).

**`internal`:** `pathPointCount` (`:171`) is used from `:app` tests, `ReturnWatchTest.kt:202`, `:210`, `:235`, `:338`,
`:341`, `:498` and `TrackRecordingServiceSwipeAwayTest.kt:291` (read, `git grep`; measured: seven "Cannot access"
errors once it is in `:shared`). Nothing else in the file is `internal`.

**Who uses `ReturnWatch` in `:app` (read, `git grep`):** 19 main files and 25 test files (the five `ReturnWatch*` and 20 more), none of which needs an edit in
any option (measured: section 3). Production call sites of its methods: `TrackRecordingService.kt:160` (`end(null)` in
`onDestroy`), `:185`, `:388`; `RecordingWatches.kt:18`, `:24`; `TrackRecordingViewModel.kt:559`, `:731` (`startReturn`'s
`Boolean` read synchronously), `:780`; `TrackRecordingAutoWaypoints.kt:57`; constructed once at `AppContainer.kt:465`.

### 2.1 What `WayHomeOnCourse.kt` reaches (R-1's premise checked)

R-1 says `ShownTrail` and `isHeadingBackAlong` need only `WayHomeLine` and `WayHomePlace` from `wayhome/WayHomeProgress.kt`,
"which imports nothing JVM-only". Its own imports are right (read, `:3`-`:13`), but **what those imports reach is not**
(measured, by moving files one compile at a time until the metadata compile resolved, section 9):
`WayHomeLine` holds a `WayHome` (`WayHomeProgress.kt:27`), whose file declares `WayHomeResult.AlongTrails(…, routeData:
File?)` (`wayhome/WayHome.kt:4`, `:122`); its heights come from `wayhome/WayHomeHeights.kt`, whose `trailDataHeights`
takes a `TrailRoute` from `routing/TrailRouter.kt`, which declares `TrailRouter.route(…, routeData: File)` (`:4`, `:27`);
`WayHomePlace` holds `HopBand` and `WayBackClimb`, and `WayHomeLine` `RouteLinePartKind`, which pull in `PathHome.kt`,
`ClimbAllowance.kt`, `RouteLine.kt`, and through them `RouteHome.kt`, `ComputeTrackStatisticsUseCase.kt`,
`TrackHeights.kt`. So R-1's split, carried out, is option A below: eleven files besides `ReturnWatch`, and two of them
must themselves be split to leave a `java.io.File` behind.

## 3. The split: three options, each measured

All three replace the lock the same way in the trials (atomicfu, section 4), so the lock does not decide between them.

### Option A: split `WayHomeOnCourse.kt` as R-1 suggests, and take what that reaches (measured)

- **Moves (12 files: 11 existing, 1,876 lines before the splits, and one new):** `ReturnWatch.kt`; a new `ReturnWatchTrail.kt` (`ShownTrail` and
  `isHeadingBackAlong`, out of `WayHomeOnCourse.kt`, 86 lines); `wayhome/WayHomeProgress.kt`, `wayhome/WayHome.kt`,
  `wayhome/WayHomeHeights.kt`, `routing/TrailRouter.kt`, `PathHome.kt`, `RouteLine.kt`, `RouteHome.kt`,
  `ClimbAllowance.kt`, `ComputeTrackStatisticsUseCase.kt`, `TrackHeights.kt`. Six of these are step F's layer 7 and 8
  (R-1 section 1.4); `ReturnWalkingTime` is the only file of F not carried.
- **Splits (two more files, beyond `WayHomeOnCourse.kt`):** `WayHomeResult` (the `File`) out of `WayHome.kt` into a new
  `:app` file; the `TrailRouter` interface (the `File`) out of `TrailRouter.kt` into a new `:app` file.
  `shownTrailOf` stays in `:app`'s `WayHomeOnCourse.kt` (it reads `WayHomeWatch`).
- **Edits:** `internal` removed from five declarations: `pathPointCount`; `trackPartHeights`, `standInHeights`,
  `trailDataHeights` (`WayHomeHeights.kt:66`, `:81`, `:110`; used by `wayhome/FindWayHomeUseCase.kt:124`, `:197`,
  `:210`, `:213`); `smoothedGpsHeights` (`TrackHeights.kt:38`; used by `BarometricHeightTest.kt:164`, `:166`).
  `metersPastLineStart`, `metersAheadOfLineStart`, `lineHeightsOf`, `climbFrom` stay `internal` (no user left behind).
  The lock (section 4). No test edit.
- **Measured:** metadata, `:shared:jvmJar`, `:app` main and unit-test compiles clean; `:app` Kotlin warnings 1,660 and
  1,660, the same lines; the `domain` package's tests, 181 classes, 1,356 tests, 0 failures.
- **`$stable`:** 32 classes leave `:app` (20 with `0`, 12 with `8`). Without listing them, 5 `:app` classes go from `0` to
  `8` (`WayToEnds.Settled.Route`, `AvailabilityScreenNavigation`, `WaypointRouteShown`, `MapOverlayContent`,
  `RouteOnMap`). With the 20 added to `app/compose-stability-shared.conf`, **3 stay changed** (`AvailabilityScreenNavigation`,
  `MapOverlayContent`, `RouteOnMap`): with `RouteLine` known stable at compile time, the classes' remaining `List`
  fields make them "uncertain" instead of "decided at run time", as the leaves saw for 10 classes. Composable parameters
  and Compose metrics unchanged in both builds (skippable 994, known-stable 18,786, unknown 1,069, unstable 132).
- **Risk:** it is most of step F, and part of the trail way home's data types, moved under E's name, with two splits the
  dispatch does not name. The owner ruled "Walked track first", trails later (Forager-iOS RECORD -244); this moves trail
  types (`WayHome`, `WayHomeLine`, `TrailRoute`, `PartHeights`) into the shared module now, for iOS code that will not
  use them until trails come. Five more names become public API. Three `:app` classes' Compose stability changes even
  with the configuration file.

### Option B: move the trail way home's parts too, `WayHomeOnCourse.kt` whole (measured, stopped unfinished)

`shownTrailOf` (`WayHomeOnCourse.kt:60`) reads `WayHomeWatch`. Moving the file whole, and what it reaches, one compile at a
time: after five rounds 24 files had moved (A's set, plus `WayHomeWatch`, `WayHomeOffTrail`, `WayHomeKeptPoints`,
`nextturn/RouteTurns`, `HeldRouteTurns`, `NextTurn`, `TurnRule`, `WayBranches`, `PathsPassed`, `routing/RouteWays`) and
it was still open: `ErrorLog`, `RouteTurnsReader` (a `suspend` reader taking a `File`), `readWaysAlong` (`File`), and
`System`/`javaClass` uses remain, and **six of the moved files hold a `java.io.File`** (`WayHome.kt`, `TrailRouter.kt`,
`RouteWays.kt`, `RouteTurns.kt`, `HeldRouteTurns.kt`, with `RouteTurnsReader.kt` next), plus `WayHomeWatch`'s own nine
`synchronized` and its job cancellation. R-1 estimated "about 30 trail files". **Not proposed:** it is the trail way home
(the owner's "later"), and it is a design (each `File` needs an interface of its own), not a move. Its cost is only
bounded from below here: 24 files and five `File` splits at the point I stopped.

### Option C: an interface in `:shared` that `:app`'s `ShownTrail` implements (measured)

- **Moves (1 file):** `ReturnWatch.kt`.
- **New in `:shared` (1 file, about 25 lines with KDoc):** an interface, in the trial `TrailShown`, holding exactly what
  `ReturnWatch` reads: `generation`, `points`, `trackBack`, and `fun isHeadingBackAlong(here: LatLng): Boolean`.
- **Edits in `ReturnWatch.kt` (5 lines beside the lock):** `ShownTrail` becomes the interface at `:131`, `:364`, `:374`;
  `dottedPartNow` (`:374`-`:378`) asks the interface instead of reading `line` and `place`:

  ```kotlin
  // before
  val line = shown.line ?: return emptyList()
  return if (shown.trackBack.isNotEmpty() && isHeadingBackAlong(line, shown.place, here)) shown.trackBack else emptyList()
  // after
  return if (shown.trackBack.isNotEmpty() && shown.isHeadingBackAlong(here)) shown.trackBack else emptyList()
  ```
  `pathPointCount` loses `internal` (section 2).
- **Edits in `:app` (1 file):** `ShownTrail` in `WayHomeOnCourse.kt` (124 to 129 lines) implements it: three `override`s
  and

  ```kotlin
  override fun isHeadingBackAlong(here: LatLng): Boolean {
      val line = line ?: return false
      return isHeadingBackAlong(line, place, here)
  }
  ```
  **Why it is the same:** both forms return `trackBack` only when there is a line, `trackBack` is not empty and the
  top-level `isHeadingBackAlong(line, place, here)` says so; the order of the three tests changes, and none of them has a
  side effect (read: `isHeadingBackAlong` reads its arguments only, `WayHomeOnCourse.kt:119`-`:124`). The line and the place
  are still read together, by `shownTrailOf`, before the watch sees them, so the read-order note on `shownTrailOf`
  (`:45`-`:50`) is untouched.
- **Stays:** `ShownTrail`, `shownTrailOf`, `isHeadingBackAlong`, all of `wayhome/`, `AppContainer.kt` (source unchanged).
- **No test edit** (measured): every test that builds a `ShownTrail` (`ReturnWatchWayHomeTest.kt:55`, `:179`-`:181`) or
  hands one to the watch still compiles, since a `(String) -> ShownTrail?` is a `(String) -> TrailShown?`.
- **Measured:** metadata, `:shared:jvmJar`, `:app` main and unit-test compiles clean; warnings 1,660 and 1,660, the same
  lines. **The whole `:app` unit-test suite:** 1,158 classes, 7,673 tests, 24 skipped, **5 failures, the same 5 on the
  base** (section 8, premises; not caused by this). The five `ReturnWatch*` classes within it: 50 tests, 0 failures.
- **`:app` bytecode** (every class file by hash, then `javap -c -p` normalised): 2 classes leave (`ReturnWatch`,
  `ReturnWatchState`); 3 differ: `AppContainer` (the lambda's return type, and one `checkcast` to the interface),
  `ShownTrail` (`implements`, the three getters lose `final`, the new method), `WayHomeOnCourseKt` (line table only; no
  instruction differs). Nothing else.
- **`ReturnWatch`'s own bytecode** against the base's: `ShownTrail` calls become interface calls; the old
  `isHeadingBackAlong` static call becomes the interface method; `getPathPointCount$Forager_app_debug` becomes
  `getPathPointCount`; `$stable` gone. **The locking is identical:** 8 `monitorenter`, 21 `monitorexit` in both, on a
  `java.lang.Object` field, and no reference to atomicfu.
- **`$stable`** (measured, no configuration change): `ReturnWatch` (`8`) and `ReturnWatchState` (`0`) leave; **no `:app`
  class's `$stable` changes** (1,131 classes), no composable parameter changes, metrics as the base. Proposed anyway: one
  line, `ReturnWatchState`, in `app/compose-stability-shared.conf`, the mechanism the owner ruled for moved stable classes
  (RECORD -2248); that it changes nothing is inferred, not measured.
- **Smart casts across modules:** none (measured: no `e:` line, no warning added or gone). `ReturnWatchState`'s nullable
  properties are read in `:app` without a smart cast that the move breaks.
- **Risk:** the interface is a seam with one implementer for now, and its name and shape are a choice. When trails come to
  iOS (after F), the trail parts either move and keep implementing it, or an iOS-side type implements it. Until then the
  iOS app passes the default `{ null }` and the trail half never runs there, which is "Walked track first" as ruled.

### Comparison

| | Files moved | Files split | New files | `internal` removed | Test edits | `:app` classes whose `$stable` changes (with conf) | Trail types in `:shared` |
|---|---|---|---|---|---|---|---|
| A | 12 | 3 | 3 | 5 | 0 | 3 | yes |
| B | 24 at least, unfinished | 6 at least | unknown | unknown | unknown | not measured | yes, all |
| C | 1 | 0 | 1 | 1 | 0 | 0 | no |

## 4. The lock

`ReturnWatch` holds 8 `synchronized(lock)` blocks over `private val lock = Any()` (`:136`), with five non-local `return`s and
two `return@synchronized` labels inside them (read). Its KDoc states the order: this lock, then `WayHomeWatch`'s, never the
reverse (`:117`-`:121`). Nothing it calls under the lock re-enters it (read: `wayHomeTrail` reads `WayHomeWatch`, whose
`isReturning` reads `state.value`, a `StateFlow` read with no lock).

**L1. atomicfu's `SynchronizedObject` and `synchronized`** (`kotlinx.atomicfu.locks`). Two import lines and `Any()` becomes
`SynchronizedObject()`; every block, label and `return` stays as written (measured: compiles for common metadata and JVM).
- **Dependency:** a new direct dependency of `:shared` (one catalog entry, one line in `commonMain`). Measured: the
  artifact is **already** on `:shared`'s common metadata classpath (transitively, at `0.28.0`) and on `:app`'s debug and
  release runtime classpaths (`0.28.0`, through other libraries); declared at `0.28.0`, `:app`'s runtime classpath has the
  same file set as the base. Declared at the iOS repository's pin, `0.33.0` (Forager-iOS `app` branch,
  `gradle/libs.versions.toml:14`, for its `:brouter`, RECORD -91 there), it would raise `:app`'s `0.28.0` (inferred from
  Gradle's highest-version rule; not built). I used `0.28.0`.
- **On the JVM it is Kotlin's own monitor** (measured above: same `monitorenter`/`monitorexit`, no atomicfu call).
- **On iOS** it is atomicfu's native lock, documented as usable in common code with the caveat "not recommended to use in
  libraries that other projects depend on" (R-1 section 4.2, quoting the README; not re-read). Whether it is re-entrant on
  Kotlin/Native: not determined; nothing here re-enters (above). The iOS compile: not run (no macOS host here).

**L2. `expect`/`actual` in `:shared`:** an `expect` lock and `withLock` in `commonMain`, the JVM `actual` over
`kotlin.synchronized`, the iOS `actual` over `NSRecursiveLock` or a pthread mutex. No dependency. Costs two new source
sets (`:shared` has only `commonMain`, read), hand-written platform code, and an iOS half that cannot be compiled in this
repository. Not trialled.

**L3. `kotlinx.coroutines.sync.Mutex`** (already a dependency): `lock` suspends, so the 8 methods become `suspend`, and every
caller with them: `TrackRecordingService`'s `onDestroy` (`:160`, not a coroutine), the ViewModel's synchronous
`startReturn` result (`:731`), and about 140 direct calls in the five test files (`grep` of the method names), whose two-caller tests use plain threads.
It is not re-entrant. A behaviour change at the call sites, not a move. Not proposed.

(A compare-and-set rewrite over an immutable state is not listed: the judge is mutable and `onFix` must decide once, so a
retry would re-run it.)

**How the two-caller tests show the same behaviour.** They stay in `:app` (`shared/build.gradle.kts`: "No tests live
here"): `ReturnWatchTest`'s "two threads feeding the same walk away deliver one alert, not two" (300 rounds) and "toggling
the return from one thread while another feeds fixes never throws" (`:434`-`:500`). Under L1 the class they run is
`:shared`'s JVM class with the same monitors (measured above), so they test the same locking. Whether they can fail at all
is section 5. They cannot be copied to the iOS repository as written: they use `java.util.concurrent` (`CyclicBarrier`,
`CountDownLatch`, `AtomicReference`), `kotlin.concurrent.thread` and `java.util.Collections.synchronizedList` (read,
`ReturnWatchTest.kt:5`-`:8`, `:35`); an iOS version needs its own threads.

## 5. Do the two-caller tests bite? (measured)

On a throwaway copy of option C's trial, the lock removed by one edit: the `synchronized` import replaced by a file-private
`inline fun <T> synchronized(lock: Any, block: () -> T): T = block()`. Section 9 records the run, its build log and the
restore.

**Result: they bite, but weakly.** `ReturnWatchTest` run 9 times with the plant (every build log checked: no `e:` line;
`javap` of the planted class: 0 `monitorenter`, against 8 forward): **2 of 9 runs failed**, each with one failure,
`two threads feeding the same walk away deliver one alert, not two`, "round 54: deliveries expected:<1> but was:<2>"
and "round 55: …", the failure this plant produces (two threads both deciding to alert). 7 of 9 runs passed with no lock
at all. `toggling the return from one thread while another feeds fixes never throws` **never failed** (0 of 9). The
control, the forward class (8 monitors) run 9 times the same way: 0 failures. The restore was from a copy saved before the
edit, and the file's hash afterwards equals the forward copy's (`909d4f21`).

So, by the project's rule on checks that pass identically before and after: **the two-caller tests detect a missing lock
about one run in five on this machine, and the toggling test did not detect it at all here**. They show "the same
behaviour" under L1 only because L1's JVM bytecode is identical (section 3, option C); they are not a strong guard for any
lock replacement, and on iOS, where L1's lock is a different implementation, they do not run. Not changed: strengthening
them is not in this dispatch; it is listed for the planner (section 7).

## 6. Tests that move or stay

**None moves** (the rule of `shared/build.gradle.kts`, as for every earlier piece). Five direct test files (read; scanned for
names Kotlin/Native refuses and JVM-only APIs):

| File | Tests | Names Kotlin/Native refuses | JVM-only | Needs the trail way home |
|---|---|---|---|---|
| `ReturnWatchTest` | 25 | 11 | threads, `java.util.concurrent` | no |
| `ReturnWatchArrivalTest` | 7 | 6 | none | no |
| `ReturnWatchReminderTest` | 3 | 3 | none | no |
| `ReturnWatchDottedLineTest` | 8 | 5 | none | yes (`WayHomeWatch`, `WayHomeLine`, `placeOnWayHome`, coroutines-test) |
| `ReturnWatchWayHomeTest` | 7 | 1 | none | yes (`WayHome*`, `shownTrailOf`) |

Under option C the last two stay `:app`-only until trails reach iOS; the first three are the walked-track tests an iOS copy
would start from (with the threads rewritten). 20 more test files reach `ReturnWatch` through `AppContainer`, the service
or the ViewModel (read, `git grep`); none needs an edit in A or C (measured).

## 7. Recommendation

**Option C with lock L1.** It moves the one file the walked track needs, keeps every trail type in `:app` as the owner
ruled, edits five lines of `ReturnWatch` and one class in `:app`, edits no test, changes no `:app` class's `$stable`, and
the locking compiles to the same monitors on the JVM. L1 is the smallest lock change, keeps every block as written, and
adds no new artifact to the Android app at `0.28.0`. Its cost is a declared dependency, an iOS lock not compiled here,
and an interface name and shape to choose (the trial's `TrailShown` is a placeholder).

Planner's questions, if C is taken: the interface's name and file; `0.28.0` (what `:app` resolves) or `0.33.0` (the iOS
repository's pin) for atomicfu; the one stability line for `ReturnWatchState`; and whether the move's evidence should
include a stronger two-caller test (section 5: the existing one caught a removed lock in 2 of 9 runs, the toggling one in
0 of 9), since the lock is the one part of E this repository cannot otherwise check on iOS.

Modular-code answers: `ReturnWatch.kt` 398 to about 400 lines; `WayHomeOnCourse.kt` 124 to 129; one new file of about 25
lines with one job; nothing over 800; nothing order-dependent moves (no composable, Back handler or effect).

## 8. Disclosures

**Confirmed against inferred.** Confirmed by reading: the base; `ReturnWatch.kt`, `WayHomeOnCourse.kt`,
`WayHomeProgress.kt` whole, the code lines of `WayHome.kt` and `TrailRouter.kt`; the users and call sites by `git grep`;
the five test files' imports and names. Confirmed by measuring (scratch): the closure of section 2; that A and C compile
for common metadata, JVM, and `:app` main and tests; the warnings; `$stable` of every `:app` class in base, A, A with
configuration, and C; the Compose reports and metrics; C's `:app` and `ReturnWatch` bytecode; the monitor counts; the
dependency trees and runtime classpaths; C's full unit-test suite and A's `domain` package; the lock-removed plant (9 runs) and its control (9 runs). Inferred: that the one
stability line for C changes nothing; that `0.33.0` would raise `:app`'s atomicfu; that the three `$stable` changes in A
change work and not output.

**Could not determine.** The iOS compile of any option, and atomicfu's native lock behaviour (re-entrancy, cost); option B's
full size (stopped at round five, still open); whether the three A classes' changed stability matters on a phone.

**Premises that were wrong.**
- R-1 (F-A): "`WayHomeProgress.kt` … imports nothing JVM-only" is true of its imports but not of its reach: the R-1 split
  takes eleven files besides `ReturnWatch`, two of them holding a `java.io.File` that must be split out (section 2.1).
- R-1 section 4.2: "This repository already pins atomicfu 0.33.0 for `:brouter`" is the iOS repository; Forager pins no
  atomicfu (read). It does resolve `0.28.0` transitively (measured).
- The dispatch asks how "the two-caller tests show the same behaviour", which presumes they can tell a lock from none.
  With the lock removed they passed 7 runs in 9, and the toggling test 9 in 9 (section 5).
- Not a premise of the dispatch, found on the way: five `:app` UI tests fail on the base `30fb22c9a` as on the trial, with
  the same names and messages (measured, run locally at about 21:15 local time):
  `RouteCardOnNavigationCardShortFont20AfterSunsetTest`, `RouteCardOnNavigationCardShortFont20EveningTest`,
  `RouteCardSundownStepsAsideFont20Test`, `RouteCardOnNavigationCardFont20EveningTest`, `NextTurnRightPartSettlesTest`, each
  a precondition on the sundown line ("expected 0 but was 1"). PR #524's CI was green (RECORD -2261), so they look
  dependent on the machine's clock or time zone; not diagnosed and not touched.

**Decided beyond scope.** Nothing built on the branch. The trials chose names (`ReturnWatchTrail.kt`, `TrailShown`,
`WayHomeResult.kt`, `TrailRouterEngine.kt`) and atomicfu `0.28.0` only to measure; all are open.

## 9. What was run locally, and where

Scratch worktrees of this clone under the session's scratchpad, detached at `30fb22c9a`, never committed or pushed; Gradle
9.7 with JDK 21 from `Android/env.sh`, CPU only, `--offline`. A local, uncommitted Compose reports block in each.
- Base: `:app:compileDebugKotlin :app:compileDebugUnitTestKotlin` (twice, the second `--rerun-tasks`); the 5 failing UI
  classes.
- Trial 0: `ReturnWatch.kt` moved unedited; the metadata compile (section 2).
- Option A: a script moving the file that defines each unresolved name and compiling again (five rounds), then the two
  `File` splits, atomicfu, the `internal` removals; all compiles; `domain` tests; `$stable` with and without 20 stability
  lines.
- Option B: the same script from `WayHomeOnCourse.kt` whole, five rounds, stopped.
- Option C: the edits of section 3; all compiles with `--rerun-tasks`; the full `:app:testDebugUnitTest`; `$stable`;
  bytecode by hash and `javap`; `:app:dependencies` for debug and release.
- Section 5's plant and control on option C's trial worktree, with `-Pkotlin.compiler.execution.strategy=in-process`. A
  first attempt on a second worktree was stopped after about 35 minutes in `compileDebugUnitTestKotlin`: the shared Kotlin
  daemon was out of heap (old generation 99% used) with another compile in it.
- `$stable`: `ReadStable.java` with `:app`'s debug runtime classpath and `android.jar`; reports compared with `stab.py`.

# The move: the owner's answers, then the mechanism prediction, written before the move

The owner's words, Forager RECORD -2267, relayed by the planner (verbatim choices): **"C: a small interface
(Recommended)"**; **"atomicfu lock (Recommended)"**; **"Yes, stronger test (Recommended)"**: "a test designed to fail
reliably without the lock (many threads, a barrier, many rounds), shown red with the lock removed in 10 of 10 runs and green
with it". The planner's calls: atomicfu `0.28.0`; the interface's name and file mine, stated here; one stability line for
`ReturnWatchState` only if the measurement needs it. Evidence as the earlier pieces, E2's reds named: a planted change in
`ReturnWatch`'s on-track decision, and the lock removed for the new test.

## 10. Base, and what the move commit will hold

- `origin/pre-main` is still `30fb22c9a` (read, fetched); nothing to merge. `shared-return-watch` is `b5d9f814c` (the
  report) plus this section.
- **The interface: `ReturnTrail`**, in `shared/src/commonMain/.../domain/ReturnTrail.kt` (27 lines with KDoc): `generation`,
  `points`, `trackBack`, `fun isHeadingBackAlong(here: LatLng): Boolean`. Named for what reads it: the trail as the return
  sees it. (`TrailShown` in section 3 was a placeholder, too near `ShownTrail` to read.)
- The move commit, exactly:
  - `git mv` of `domain/ReturnWatch.kt` to `shared/src/commonMain/kotlin/...`, package unchanged; in it: two atomicfu
    imports; `Any()` becomes `SynchronizedObject()` with a two-line comment; `ShownTrail` becomes `ReturnTrail` at the
    constructor parameter, `takeTrailShown` and `dottedPartNow`; `dottedPartNow` asks `shown.isHeadingBackAlong(here)` in
    place of reading `line` and `place` (section 3, option C); `pathPointCount` loses `internal`, its KDoc says why;
  - `ReturnTrail.kt`, new;
  - `WayHomeOnCourse.kt`: `ShownTrail` implements `ReturnTrail` (three `override`s and the method, with a one-line KDoc);
  - `gradle/libs.versions.toml`: `atomicfu = "0.28.0"` with a comment, and the library entry; `shared/build.gradle.kts`:
    `implementation(libs.atomicfu)` in `commonMain` with a comment;
  - new `app/src/test/.../domain/ReturnWatchManyCallersTest.kt` (104 lines, JUnit 4, no name with a character Kotlin/Native
    refuses), two tests, 8 threads released by a `CyclicBarrier`:
    - "eight threads keeping points at once lose none of them": 20 rounds, each thread 2,000 `onKeptPoint`; then
      `startReturn` and `pathPointCount` must be 16,000; any thread's exception fails it;
    - "eight threads feeding the same stray at once deliver exactly one alert": 200 rounds, the walk off the path for 15 s
      first, then each thread 20 readings that can each be the one that goes off; exactly one delivery per round.
  - **No stability line.** Section 3 measured no `:app` class changing without one; measured again on the move (item 5).
- No other file. No test edited.

## 11. Mechanism prediction (nothing below has run on the move commit)

What informs it: section 3's trial C, and runs on this branch's working tree with the move's exact code, uncommitted
(in-process Kotlin compiler, compile logs read first, no `e:` line): the full unit suite with both plants below applied
(the file restored from a copy saved before, its hash checked, `b48f25ed`), and the lock tests 10 and 10 times (section
3's trial; repeated on the move commit and reported in section 13). The five sundown-line tests that fail on this machine
whatever the code (section 8) are left out; in CI they are predicted to pass.

1. **Compile.** No ` e: ` line in any job. `:shared:compileCommonMainKotlinMetadata` `BUILD SUCCESSFUL` in the build job.
   Sorted Kotlin `w:` lines for `:app` sources equal the baseline's in build and Street (section 3: 1,660 and 1,660
   locally). Actionable-task counts equal the baseline's job for job.
2. **E1.** Against the baseline run 47278292110 (`shared-return-watch-baseline`, a throwaway pointer at `b5d9f814c`, whose
   code is `pre-main`'s; pre-main's own push run 47260390895 failed in an SDK download, "Error on ZipFile unknown archive",
   before any build): every baseline row present with the same outcome; the only new rows are
   `ReturnWatchManyCallersTest`'s 2, both `pass`, in `testDebugUnitTest` only. A control is detected. Street: the
   baseline's counts plus 2 tests, no failure.
3. **E2, on a throwaway `shared-return-watch-revert` from the move commit, one commit, two plants:**
   - **P1, the on-track decision:** `dottedPartNow`'s `shown.trackBack.isNotEmpty() && shown.isHeadingBackAlong(here)`
     becomes `shown.trackBack.isNotEmpty() && true`: the dotted part counts as on course whether or not the walker is
     heading back along it. **Reds, seven, all `ReturnWatchDottedLineTest`** (measured locally, messages abridged):
     "a steady stray out past two re-routes alerts once" ("walking out along the stray must alert once expected:<1> but
     was:<0>", `:131`); "standing at the far end of a stray, where the dotted line starts, alerts" (`:141`); "heading back
     along the dotted line clears off track, and a pause on it keeps it clear" ("only the stray out alerted expected:<1>
     but was:<0>", `:152`); "after heading back, walking out again past the line's start alerts again" (`:164`); "after
     heading back 30 m, standing at the line's start alerts again, once" (`:182`); "after one reading jumps 30 m toward
     home, standing at the line's start alerts" (`:198`); "heading back along a stray that turned within a node step of the
     line's start is on course" (`:219`). Green: `ReturnWatchWayHomeTest` (its shown trails carry no line, so the dotted
     part never counted there), `TrackRecordingOffTrailTest` and every other class (measured).
   - **P2, the lock removed:** the `synchronized` import replaced by a file-private
     `inline fun <T> synchronized(lock: Any, block: () -> T): T = block()`. **Red, certain:** "eight threads keeping points
     at once lose none of them" ("round 0: the path at Return holds every kept point expected:<16000> but was:<…>", or
     "a feeder threw: java.lang.ArrayIndexOutOfBoundsException"; 10 of 10 runs locally, always round 0). **Red, likely,
     not certain:** "eight threads feeding the same stray at once deliver exactly one alert" ("round N: deliveries
     expected:<1> but was:<2>"; 8 of 10 locally, and red in the full-suite run). **Possible:** `ReturnWatchTest` "two
     threads feeding the same walk away deliver one alert, not two" (2 of 9 runs in section 5, 0 of 20 since).
   - So **8 reds certain, up to 10**, in `testDebugUnitTest` in the build job, and the same in Street; none in
     `testDebugUnitTestOlderSdks`. Any other red is a miss and will be reported as one.
4. **E3.** The classes from `ReturnWatch.kt` (`ReturnWatch`, `ReturnWatchState`) leave the APK's `:app` dex files and sit,
   with `ReturnTrail`, in the dex holding `:shared`'s classes, which holds no `:app` class; dex file count unchanged. Not
   predicted in detail: D8's synthetic lambdas (`ReturnWatch`'s two default lambdas and `AppContainer`'s), which section
   14 of the fix-rule report showed renumbering; they will be compared as a multiset.
5. **`$stable`,** measured locally on the move commit as in section 3: every `:app` class's value equal to the base's
   (1,131 classes, `ReturnWatch` and `ReturnWatchState` gone); composable parameters unchanged; skippable 994.
6. **`:app` bytecode:** `AppContainer` (the lambda's return type and one `checkcast`), `ShownTrail`, `WayHomeOnCourseKt`
   (line table only), and the version string classes (`AppUserAgent`, `AvailabilitySettingsUiKt`); nothing else.
   `ReturnWatch`'s own: 8 `monitorenter`, 21 `monitorexit`, no atomicfu reference.
7. **Verifiers.** Both "Verified" lines in build and Street with the baseline's module count (atomicfu is already on
   `releaseRuntimeClasspath`, section 4); lint's issues equal; release, route cutter, map style, tile worker green.
8. **The dependency tree:** `:app`'s debug and release runtime classpaths have the base's file set; the tree gains
   `atomicfu:0.28.0` under `project :shared` and shows it once as `(*)` where it was listed in full (section 4).
9. **The metadata step:** green on the move; section 2's trial 0 shows it refuses this piece unedited
   ("Unresolved reference 'synchronized'" eight times).
10. **The pin:** the move commit and its `shared` tree, after its CI run is green.
