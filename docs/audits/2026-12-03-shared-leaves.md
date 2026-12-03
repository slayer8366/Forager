# Step 1's leaves into `:shared`: pre-build report (dispatch 2026-12-03-03)

Dispatch: `prompts/preserved/2026-12-03-03-shared-leaves.md` on `records-after-173` (`2b834c630`), read from the file
itself. Intent RECORD -2245; the owner's word RECORD -2244, verbatim: asked which step 1 pieces start next, **"Leaves +
shared database (Recommended)"**. This is track (C), the leaves. `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md`
read from `origin/pre-main`. Research R-1 read from Forager-iOS `research/step1-recording` at `6e43f8b`, section 1.4.

**Outcome of this report: it stops here.** Three things need a build change or a test edit beyond adding sources
(sections 4, 5 and 6), so by the dispatch nothing moves until the planner answers. Section 9 lists the questions.

Every claim is marked (read), (measured) or (inferred), or says it could not be determined. "Measured" means a local
build or run in a scratch worktree of this clone, never committed; section 10 lists them.

## 1. Base and branch

- `origin/pre-main` is `3d763ef31` (read, `git rev-parse`), the dispatch's "3d763ef31 or later".
- Branch `shared-leaves` cut from it and pushed at its base before any commit (read).
- `:shared` today: four files in `commonMain` (`SoilMoistureScale`, `NavigationWords`, `CivilTwilight`, `SunCrossing`),
  `jvm`, `iosArm64` and `iosSimulatorArm64` targets, **no dependencies at all** (`shared/build.gradle.kts`, read).

## 2. Every file, its imports and its JVM-only uses

All 24 files are under `app/src/main/java/com/zynergylabs/forager/app/domain/` (the models under `model/`). Imports
other than the package's own and `kotlin.math` are listed. "Code reaches" is what the file names outside itself in
code, not KDoc (read, each file whole; closure confirmed by the trial compile, section 10).

| Layer | File | Lines | Imports beyond `domain`/`kotlin.math` | Code reaches | JVM-only uses (file:line) |
|---|---|---|---|---|---|
| 0 | `model/LatLng.kt` | 13 | none | nothing | none |
| 0 | `model/TrackPoint.kt` | 39 | none | nothing | none |
| 0 | `model/TrackRecordingMode.kt` | 30 | none | nothing | none |
| 0 | `model/GeoBoundingBox.kt` | 19 | none | nothing | none |
| 0 | `model/Region.kt` | 21 | none | nothing | none |
| 0 | `model/TrackStatistics.kt` | 40 | none | nothing | none |
| 0 | `model/WaypointDesignation.kt` | 23 | none | nothing | none |
| 0 | `AlertAudibility.kt` | 52 | none | nothing | none |
| 0 | `PressureProvider.kt` | 43 | `kotlinx.coroutines.flow.Flow` (`:3`) | nothing | none; **needs kotlinx-coroutines** (section 4) |
| 0 | `RecordingHalts.kt` | 33 | `kotlinx.coroutines.flow.MutableStateFlow`, `StateFlow`, `asStateFlow` (`:3`-`:5`) | nothing | none; **needs kotlinx-coroutines** |
| 0 | `SeaLevelHeight.kt` | 48 | none | nothing | none (`suspend` in a `fun interface` is language, not library) |
| 0 | `CurrentTimeProvider.kt` | 29 | none | nothing | `System.currentTimeMillis()` (`:28`) |
| 1 | `model/Track.kt` | 57 | none | `TrackPoint` | none |
| 1 | `model/TrackPointRecord.kt` | 33 | none | `TrackPoint` | none |
| 1 | `model/Waypoint.kt` | 33 | none | `WaypointDesignation` | none |
| 1 | `GeoDistance.kt` | 193 | none | `LatLng`, `Region`, `GeoBoundingBox` | `Math.toRadians` 13 (`:38`, `:39`, `:40`, `:41`, `:77`, `:101`, `:102`, `:105`, `:154`, `:155`, `:156`, `:179`, `:182`); `Math.toDegrees` 5 (`:73`, `:78`, `:111` twice, `:160`); `Math.PI` 1 (`:178`) |
| 1 | `AlertDelivery.kt` | 243 | none | `RingerMode` | `Math.floorDiv` twice (`:88`) |
| 1 | `BarometricHeight.kt` | 189 | none | `TrackPoint` | none |
| 2 | `LocationSampler.kt` | 49 | none | `GeoDistance`, `LatLng`, `TrackPoint`, `TrackRecordingMode` | none |
| 2 | `NetworkProviderFix.kt` | 133 | none | `Track`, `TrackPoint` | none |
| 2 | `TrackRepository.kt` | 81 | none | `Track`, `TrackPoint`, `TrackPointRecord` | none (`UnsupportedOperationException`, `KClass.simpleName` and `Result` are common) |
| 2 | `MovingPace.kt` | 299 | none | `GeoDistance`, `LatLng`, `TrackPoint` | none |
| 2 | `LiveHeight.kt` | 232 | `kotlinx.coroutines.flow.Flow`, `flowOf` (`:4`-`:5`) | `PressureProvider`, `PressureReading`, `SeaLevelHeight`, `pressureAltitudeMeters`, the `BARO_*` and `PRESSURE_*` constants | none (`ArrayDeque` at `:79` is Kotlin's, no `java.util` import); **needs kotlinx-coroutines** |
| 2 | `TrackSelfJoin.kt` | 200 | `java.util.PriorityQueue` (`:5`) | `GeoDistance`, `LatLng`, `TrackPoint` | `PriorityQueue` (`:5`, `:123`) |

**The set is closed** (read): no file names in code anything outside the 24 and the standard library, apart from the
coroutines imports. KDoc names many `:app` declarations; KDoc is not resolved by the compiler, as in the earlier pieces.

**What the compiler refuses, measured.** With the 24 files moved unedited and kotlinx-coroutines added to `:shared` for
the trial, `:shared:compileCommonMainKotlinMetadata` (common code against the common standard library) failed with 29
`e:` lines and nothing else: `Math` 19 times in `GeoDistance` (plus one follow-on, `rem` at `:161`, from the unresolved
type), `Math` twice in `AlertDelivery.kt:88`, `System` at `CurrentTimeProvider.kt:28`, and `java`/`PriorityQueue` at
`TrackSelfJoin.kt:5` and `:123` (plus four follow-ons at `:127`-`:132`). So R-1's list is complete for JVM-only calls,
with one count wrong (section 8). **The same unedited files compiled for `jvm` without an error** (`:shared:compileKotlinJvm`,
exit 0): the JVM compile sees the JDK. CI runs only that compile (`.github/workflows/ci.yml`: `assembleDebug` and the
unit tests; no `compileCommonMainKotlinMetadata`), so **CI cannot catch a JVM-only call in `commonMain`**; the local
metadata compile, or the iOS repository's build, is the check. It was not needed for the first three pieces, whose files
had none.

## 3. Every edit, and why it does not change behaviour

### 3.1 `GeoDistance.kt`: 19 `Math` calls

JDK 21's `java.lang.Math` (the JDK CI and the tests use, `ci.yml` `java-version: "21"`; source read from the local
Temurin 21 `src.zip`):

```java
private static final double DEGREES_TO_RADIANS = 0.017453292519943295;
private static final double RADIANS_TO_DEGREES = 57.29577951308232;
public static double toRadians(double angdeg) { return angdeg * DEGREES_TO_RADIANS; }
public static double toDegrees(double angrad) { return angrad * RADIANS_TO_DEGREES; }
```

`kotlin.math` has no `toRadians`/`toDegrees` (read: `kotlin-stdlib-2.4.21.jar`'s `kotlin/math` classes list none). The
proposed edit adds to `object GeoDistance` two private constants with exactly those values and two private functions,
`degrees * DEGREES_TO_RADIANS` and `radians * RADIANS_TO_DEGREES`, replaces `Math.toRadians(`/`Math.toDegrees(` with them,
and `Math.PI` with `kotlin.math.PI` (the same double; `import kotlin.math.PI` added). One IEEE multiplication by the same
constant is the same result to the bit; Java has had strict floating point since 17 and Kotlin/JVM emits a plain `dmul`.
GeoDistance grows from 193 to 204 lines.

**Can results differ in the last bit?**
- **On the JVM (the tests, CI): no.** Measured: the base build's `GeoDistance` (`Math`) and the edited one, loaded side
  by side, gave identical results (compared as `Double.toString`, which round-trips) for 1,010,000 calls over random
  inputs: `metersBetween`, `initialBearingDegrees`, `boundingBox`, `metersPerDegree`, `boundingRegion`, and
  `circlePolygonPoints` every twentieth case. **Control:** the same comparison against a build whose `toRadians` was
  `degrees / 180.0 * PI` reported 123,643 of 1,010,000 differing, so the comparison can fail; the edit was then restored
  from a saved copy and the restored class's SHA-256 matched the trial's. `javap -constants` on the edited class shows
  `DEGREES_TO_RADIANS = 0.017453292519943295d` and `RADIANS_TO_DEGREES = 57.29577951308232d`.
- **The literal forms matter:** `x * (π/180)` and `x / 180 * π` differ in about 26% of random inputs (Python, 10⁶
  draws), and `π/180` and `180/π` in double are exactly the JDK's constants (Python). So "use `PI / 180`" written as a
  division at each call would have changed results; the constants are written as the JDK's literals.
- **On a phone: could not determine.** ART does not run the JDK's `Math`; it runs libcore's. If a device's libcore
  computes `toRadians` as `angdeg / 180.0 * PI` (the older OpenJDK form), the app's results today on that device differ
  from the JVM's in the last bit about a quarter of the time, and after the edit they would equal the JVM's. I did not
  read any Android version's libcore `Math.java` (the only system image here is API 37, and I did not unpack it). This
  is a possible last-bit change on some phones, toward the tests' values; nothing in the app compares these values
  exactly (inferred from the tests' tolerances, not checked against every consumer).
- **On iOS:** a multiplication by the same constant; Kotlin/Native's `sin`, `cos`, `asin`, `atan2`, `sqrt` are another
  matter, as recorded for `CivilTwilight` (that piece's section 5). Not this repository's half.

### 3.2 `GeoDistance.kt` and others: `internal` names used from `:app`

`:app` code cannot see `:shared`'s `internal` declarations. `git grep` over `app/src` (read):

| Declaration | `:app` users outside the moved files | Edit |
|---|---|---|
| `GeoDistance.metersPerDegree` (`GeoDistance.kt:177`) | main: `OffTrackJudge.kt:125`, `RouteLookahead.kt:36`, `dropoff/AccessWayMouths.kt:109`, `dropoff/LegGeometry.kt:13`, `mapdata/NearbyMapData.kt:142`, `nextturn/WayBranches.kt:82`, `wayhome/WayHomeProgress.kt:191`, `:208`, `routing/BRouterRouteWays.kt:63`; tests: `TurnGround.kt:23`, `WayHomeFakes.kt:24`, `RouteTurnsHeldOnBRouterTest.kt:73`, `RouteTurnsOnBRouterTest.kt:123`, `AvailabilityScreenApproximatePositionTest.kt:92`-`:100` | `internal` removed |
| `MetersPerDegree` (`GeoDistance.kt:193`) | the return type of the above, destructured by every caller | `internal` removed (a public function cannot return an internal type) |
| `EARTH_MEAN_RADIUS_METERS` (`GeoDistance.kt:34`) | **none** | stays `internal` |
| `joinedTrackRoute` (`TrackSelfJoin.kt:78`) | `PathHome.kt:110`, `RouteHome.kt:160`, `wayhome/FindWayHomeUseCase.kt:8`, `:192`; test `RouteHomeTest.kt:257` | `internal` removed |
| `JoinedTrackRoute` (`TrackSelfJoin.kt:163`) | its return type | `internal` removed |
| `barometricHeights` (`BarometricHeight.kt:52`) | `TrackHeights.kt:19`, `ClimbAllowance.kt:75`; test `BarometricHeightTest.kt:124`, `:125`, `:154` | `internal` removed |
| `LiveHeight.Kept`'s constructor and six properties (`LiveHeight.kt:100`-`:106`) | none outside `LiveHeight` (`KeptLiveHeight.kt` reads only the public `lastReadingNanos`, `:61`, and calls `resumedFrom`) | stay `internal` |

Behaviour: visibility only. On the JVM, `metersPerDegree` is a member of an object, so its name today is mangled,
`metersPerDegree$Forager_app_debug` (read, `javap` of the base class); public, it is plain `metersPerDegree`, and its
ten call sites in code call the new name. Top-level `internal` functions and `internal` classes are not mangled, so
`joinedTrackRoute`, `barometricHeights`, `MetersPerDegree` and `JoinedTrackRoute` keep their JVM names (read, `javap` on
both builds). `Kept`'s getters stay internal and change suffix, `getAnchor$Forager_app_debug` to
`getAnchor$Forager_shared` (read, both builds); their only caller moves with them.

### 3.3 `AlertDelivery.kt:88`: `Math.floorDiv`

`Math.floorDiv(leaveByAtEpochMillis, 60_000L) < Math.floorDiv(decidedAtEpochMillis, 60_000L)` becomes
`leaveByAtEpochMillis.floorDiv(60_000L) < decidedAtEpochMillis.floorDiv(60_000L)`, Kotlin's common `Long.floorDiv`.
Integer arithmetic, exact: both compute the floor of the true quotient (JDK 21's source: quotient, then minus one when
the signs differ and the remainder is non-zero; Kotlin's documented contract is the same rounding toward negative
infinity). Not a floating-point question. Measured: `leaveByHasPassed` from both builds equal on 200,000 random pairs,
a third of them negative. `minSdk` is 26 (`app/build.gradle.kts:265`), so D8 never backported `Math.floorDiv` (API 24)
and no backport class disappears.

### 3.4 `TrackSelfJoin.kt`: the priority queue

**The ordering it must keep, including ties.** The Dijkstra at `:117`-`:142` polls `QueueEntry`s ordered by
`distance.compareTo(other.distance)` alone (`:182`-`:184`), so equal distances are ties, and `java.util.PriorityQueue`
breaks ties by its heap's shape, not by insertion order. Ties change the result: `previous[v]` is written only on a
strictly smaller candidate (`:132`), so which of two equally distant nodes is settled first decides the predecessor
chain, and with it `route` and `joinsOnRoute` (not `meters`, which Dijkstra fixes, and not `joinEdgeCount`, which is
the grid scan's). Measured, below: changing the tie rule changed `joinsOnRoute` on the first random walk tried.

**The edit:** remove `import java.util.PriorityQueue`; `:123` becomes `val queue = QueueEntryHeap()`; add a private
class `QueueEntryHeap` that is JDK 21's `PriorityQueue` heap ported line for line (`offer`'s `siftUpComparable`,
`poll`'s `siftDownComparable`, read from `src.zip`): an `ArrayList<QueueEntry>`, `add` sifting up while
`x.compareTo(parent) < 0` (breaks on `>= 0`), `poll` taking index 0, moving the last element to the root and sifting
down to the smaller child (right child only when `left.compareTo(right) > 0`, stopping when `x.compareTo(child) <= 0`).
The same comparisons in the same order give the same array after every operation, so the same poll order for any
input, ties included. `add`, `isNotEmpty` and `poll()!!` keep the call sites at `:124`-`:136` unchanged. The file grows
from 200 to 248 lines (under the modular-code skill's 400 for new code; the file is not new).

Android's libcore runs its own `PriorityQueue`; I did not read it (could not determine whether its sift rules equal
JDK 21's; the OpenJDK 8 form I remember uses the same comparisons, recorded as unverified memory). If they differ,
today's phones already disagree with the tests on tied routes, and the port would make phones agree with the tests.

**Measured, in the scratch worktree** (`HeapPortDifferentialTest`, scratch, never committed):
- The port against `java.util.PriorityQueue`: 2,000 seeded random sequences of interleaved adds and polls with
  distances drawn from {0, 1, 2, 3} (ties everywhere): 264,892 polls, every one the same element.
- The moved `joinedTrackRoute` (with the port) against the original function copied verbatim from `3d763ef31` (with
  `java.util.PriorityQueue`; the copy confirmed verbatim by `diff`): 3,000 seeded random walks on a lattice of equal
  steps (so equal leg lengths and equal sums), 2 to 119 points, 2,974 with joins: `meters`, `joinEdgeCount`,
  `joinsOnRoute` and `route` equal in all.
- **Control:** with the sift-up's `>= 0` changed to `> 0` (ties sift above their parent) in both the shared source and
  the test's copy, both tests failed: polls `expected:<3> but was:<7>`, and `joinsOnRoute seed 0 expected:<5> but
  was:<7>`. Build log read first: no `e:` line, `:shared:compileKotlinJvm` ran. Both files then restored from copies
  saved before the edit, and the `>= 0` line confirmed present in each.
- In the same scratch run, `TrackSelfJoinTest` (13), `RouteHomeTest` (12), `PathHomeTest` (11), `GeoDistanceTest` (27)
  and `SundownWatchTest` (20) all passed on the edited code.

### 3.5 `CurrentTimeProvider.kt:28`: the system clock

Three shapes, not chosen (section 9, Q4):
- **(a) Split:** the interface moves; `object SystemCurrentTimeProvider` stays in `:app` in a new file,
  `domain/SystemCurrentTimeProvider.kt`, same package, text unchanged. Android runs the same bytecode; iOS supplies its
  own clock. Measured: this is what the trial built, and it compiled (`:app` main and tests). Costs a new 10-line `:app`
  file, and the file does not move whole.
- **(b) `expect`/`actual`:** `actual` `System.currentTimeMillis()` in `jvmMain`, an `NSDate` one in `iosMain`. Android
  unchanged; adds two source sets' first files; the iOS `actual` cannot be compiled here.
- **(c) `kotlin.time.Clock.System.now().toEpochMilliseconds()`:** one common line, but on the JVM it goes through the
  standard library's platform clock (`kotlin.time.InstantJvmKt.systemClockNow` reads
  `PlatformImplementations.getSystemClock()`, read with `javap`), not `System.currentTimeMillis()`, and allocates an
  `Instant` per call. Same wall clock in value (inferred); a different mechanism; whether it needs an opt-in at 2.4.21 not
  checked.
Only (a) and (b) leave Android's code path unchanged.

## 4. A build change: kotlinx-coroutines in `:shared` (not in R-1's list)

`PressureProvider.kt`, `RecordingHalts.kt` and `LiveHeight.kt` import `kotlinx.coroutines.flow` (section 2). `:shared`
has no dependencies, so they cannot compile there without one. Options, not chosen (Q1):
- **(a) Add `org.jetbrains.kotlinx:kotlinx-coroutines-core` to `commonMain`**, at the catalog's `kotlinxCoroutines`
  (1.11.0, `gradle/libs.versions.toml:26`), with a new catalog entry. Measured in the trial: the metadata compile
  resolved it; `:app:dependencies --configuration releaseRuntimeClasspath` resolves the **same 198 coordinates** before
  and after (only the tree's shape moves: `kotlinx-coroutines-core-jvm:1.11.0` is now first reached through `:shared`),
  `kotlin-stdlib` 2.4.21 in both; the debug runtime classpath is the same jars. The iOS klibs for 1.11.0 are already in
  this machine's Gradle cache (read); whether the iOS repository's build takes them is that repository's half.
- **(b) Hold the three back:** move 21 files. Nothing among the 21 names the three in code (read; `BarometricHeight`
  names `LiveHeight` in KDoc only), so the 21 are a closed set. Not compiled as a trial (inferred).
- **(c) Split them:** `PressureReading`, `pressureForPoint` and the three constants could move without the interface;
  `LiveHeight` without `NoBarometer` (its one `Flow`, `LiveHeight.kt:41`-`:43`). More edits; not tried.

## 5. The `$stable` measurement

**Method (measured).** Two local `:app:compileDebugKotlin` runs with the Compose compiler's reports switched on by a
local, uncommitted block in `app/build.gradle.kts`: the base (`3d763ef31`) and the trial (the 24 files moved with the
edits above, coroutines added, the clock split). Then a small Java program loaded every `:app` class of each build with
`:app`'s full debug runtime classpath (printed by a scratch init script) and read each class's static `$stable` field,
running `<clinit>` (1,215 classes in the base, 1,180 in the trial, no load errors). `0` is stable; `8` is not.

**What loses `$stable`.** All 35 classes the 24 files declare that carried one: **29 with `$stable = 0`** (`LatLng`,
`TrackPoint`, `TrackPointRecord`, `TrackStatistics`, `Waypoint`, `Region`, `GeoBoundingBox`, `GeoDistance`,
`MetersPerDegree`, `JoinedTrackHome`, `LocationSampler`, `MovingPace`, `PaceComparison`, `AlertAudibilityState`,
`AlertDeliveryOutcome`, `BackByAlertDetail`, `WalkBack.About`/`AtLeast`/`Unknown`, `PressureReading`, `RecordingHalt`,
`RecordingHalts`, `NoBarometer`, `NoSeaLevelConverter`, `SeaLevelHeight.Known`/`NoHeight`/`Unsupported`,
`ShownHeight.Known`/`Unavailable`) and **6 with `8`** (`Track`, `Alert`, `SundownAlertDetail`, `JoinedTrackRoute`,
`LiveHeight`, `LiveHeight.Kept`). In `:shared` they have no `$stable` and no `@StabilityInferred`, so `:app`'s Compose
compiler treats them as unstable.

**What that does to `:app` (measured, no stability configuration):**
- **48 `:app` classes go from `$stable = 0` to `8`**: classes holding a moved type, whose stability was computed at run
  time from it. Among them `AvailabilityScreenNavigation`, `MapCameraSnapshot`, `MapCameraRestore`, `MapOverlayContent`,
  `PlottedRouteOnMap`, `RouteOnMap`, `SelectedStopMarker`, `OfflineRegionSummary`, `CachedSearchSummary`,
  `FruitingLagDistribution`, `ConditionsSummary`, `RecordPoint`, `RecordRegion`, `LocateMeStatus.Located`/`Loading`,
  `ReturnRoute.Ahead`, `WalkMarks`, `CrowdedList`, `MapBubbleContent.WaypointContent`; the full list is in section 11.
- **Composables, compile-time view** (the reports' parameter lines): 24 composables, 31 parameters move from
  "decided at run time" to unstable, each typed by a moved class directly. 27 of the 31 were stable at run time before
  (`LatLng`, `Waypoint`, `Region`); 4 were already unstable (`Track`, `$stable = 8`: `TrackDetails.track`,
  `RecordDetailsBody.track`, `WalkThumbnail.track`, `TrackExportRow.track`). The 27: `CompassElevationStrip`,
  `CompassElevationStripContent`, `rememberLandscapeStripLineHeight`, `rememberLandscapeStripNeed`,
  `StripNavigatingReadout`, `rememberScreenSundownLine` (`location`/`position: LatLng`); `CompactMapMapSlot`
  (`displayRegion`, `arrivedAt`, `focusOverride`); `SightingsMap` and `MapDataRefresh` (`region`, `focusOverride`);
  `CentrePinLocationPicker`, `rememberCentrePinState`, `OfflineDetailNote` (`region`/`area: Region`); `JournalTab`
  (`pickerRegion`, `deviceLocation`); `NavigateDirectionsRow` (`at`); `NavigationHud`, `NavigationInfo`,
  `AvailabilityScreenBackHandlers`, `AvailabilityScreenFrameCall` (two), `WaypointRow`, `WaypointDetails`,
  `RecordDetailsBody` (`Waypoint`).
- **Composables, run-time view:** 56 composables have 99 parameters whose type names a moved stable class or one of the
  48 (including inside `List<…>` and suspend-function types; my script, section 10). The ones typed by the 48 directly
  read `$stable` at run time and so flip without any change in the report: for example `AvailabilityScreen`
  (`navigation`), `SightingsMap` (`route`, `plottedRoute`), `ConditionsCard`, `RecentSearchRow`, `OfflineRegionRow`,
  `SeasonalPatternContent`, `FruitingLagChart`. How the compiler treats a `List<LatLng>` parameter I did not establish.
- Metrics (`module.json`): skippable composables 995 to 992; known-unstable arguments 126 to 173; inferred stable
  classes 654 to 626.

**What it changes at run time (inferred).** Strong skipping is on (`"StrongSkipping": true` in both metrics files), so
an unstable parameter still lets a composable skip, but compared by identity (`===`) instead of `equals`, and lambdas
capturing it are remembered by identity. A `LatLng` built afresh but equal on each recomposition (for example
`LatLng(lat, lng)` from a fix) now recomposes its child where it skipped before. That is work, not output: no
composable's result depends on whether it skipped (inferred; not checked composable by composable), and no test can
see it. On the map and the strip, which recompose on every fix, it is more work on every fix.

**How to keep it stable: the measured options** (Q2):
- **(a) Accept it.** No build change; the effect above.
- **(b) A stability configuration file in `:app`** listing the 29 stable classes (never the 6 unstable ones, which would
  make them more stable than today), and one line in `app/build.gradle.kts`'s Compose compiler block,
  `stabilityConfigurationFiles`. Measured in the trial: the 31 parameters become stable at compile time (they were
  stable at run time before, so the effect is the base's), **38 of the 48 classes return to `0`, and 10 stay at `8`**:
  `CachedSearchSummary`, `ConditionsSummary`, `WalkMarks`, `CrowdedList`, `RouteStop`, `ReturnRoute.Ahead`,
  `MapBubbleContent.WaypointContent`, `AccessWayMouths.Mouth`, `StreetDropOff.Choice.Found`, `StreetDropOff.Tried`. The
  reason, read from the reports: in the base the compiler wrote each of these as `Runtime(LatLng)` (or `Region`,
  `Waypoint`) alone and left out a second, uncertain field (`TaxonFilter`, `List`, `Map`, `GateResult`, `NextTurn`,
  `RouteStopLink`), so at run time they read as stable; with the moved class certain, the uncertain field is what is left
  and they read `8`. Composables taking them directly: `ConditionsCard` (`conditions`), `RecentSearchRow` (`summary`),
  `RecentSearchesSection` (a `List` of them). So (b) is close to the base, not equal to it. It is a build change
  (CLAUDE.md, the dispatch) and it is `:app`'s, not `:shared`'s; the file must grow with every later move.
- **(c) The Compose compiler plugin on `:shared`**, so the moved classes keep `$stable` and `@StabilityInferred`.
  Measured: applying the plugin alone fails, "The Compose Compiler requires the Compose Runtime to be on the class path".
  With a Compose runtime dependency it would put a runtime into the iOS build, and the `jvm` variant `:app` takes would
  bring a desktop Compose runtime beside Android's (inferred, not tried). Largest change.
- **(d) Hold back the classes Compose code takes** (`LatLng`, `Region`, `Waypoint`): not possible without holding back
  most of the set, since `GeoDistance`, `LocationSampler`, `MovingPace` and `TrackSelfJoin` need `LatLng`.

## 6. A test edit the move needs (not in R-1's list)

Measured: with the trial's main code compiling, `:app:compileDebugUnitTestKotlin` failed with one error:

```
TrackRecordingViewModelTest.kt:1448:58 Smart cast to 'Long' is impossible, because 'endedAtEpochMillis' is a public API
property declared in different module.
```

The line is the test fake repository's `getForDay` filter, `(track.endedAtEpochMillis == null ||
track.endedAtEpochMillis >= dayStartInclusiveEpochMillis)`. Kotlin smart-casts a `val` of a class in the same module,
not of one in another. Main code has no such case (the trial's main compile passed). Options (Q3):
- **(a) Rewrite that one condition** without the smart cast, for example
  `track.endedAtEpochMillis.let { it == null || it >= dayStartInclusiveEpochMillis }`: the same truth table. It is an
  edit to a test file, which this dispatch's "only the edits named in the report" and "no test moves" did not foresee;
  it loosens nothing. With it (in the scratch worktree only), the whole unit-test source set compiled.
- **(b) Keep `Track` in `:app`**, and with it `NetworkProviderFix.kt` and `TrackRepository.kt`, which name it.
Whether a second such error would surface after the first is fixed: the compiler reported one, and after the scratch
fix the test sources compiled, so none (measured).

## 7. Tests that exercise each file (for the iOS copies later)

No test moves. Counts are test files under `app/src/test` naming the file's declarations (`grep -E`, read); "direct" is
the file's own test class. Refused names: backticked `@Test` names holding one of the 13 characters Kotlin/Native
refuses (`, ( ) % & ? # * @ $ | ~ {`, the sharing proposal's F1 probe), counted by script.

| File | Test files naming it | Direct tests: cases, refused names, JVM-only APIs |
|---|---|---|
| `LatLng` | 305 (`LatLng(`) | none of its own |
| `TrackPoint` | 97 | none of its own; `LocationFixToTrackPointTest` |
| `TrackRecordingMode` | 28 | via `LocationSamplerTest` |
| `GeoBoundingBox` | 10 | via `GeoDistanceTest` |
| `Region` | 128 | `model/RegionTest`: 3, 0, JUnit 4 only |
| `TrackStatistics` | 0 by name | through `ComputeTrackStatisticsUseCaseTest` (16 reads of its properties) |
| `WaypointDesignation` | 69 | none of its own |
| `AlertAudibility` | 12 | `AlertAudibilityWarningTest`: 6, 0, JUnit 4 |
| `PressureProvider` | 5 | `pressureForPoint` in `BarometricHeightTest` |
| `RecordingHalts` | 1 | `service/TrackRecordingHaltTest` (a service test) |
| `SeaLevelHeight` | 8 | through `LiveHeightTest`, `KeptLiveHeightTest`, `AvailabilityScreenSeaLevelHeightTest`, `AndroidSeaLevelConverterTest` |
| `CurrentTimeProvider` | 109 | none of its own; `SystemCurrentTimeProvider` named by 2 (`AvailabilityScreenMapIconStackTest`, `MapLayersUiFixtures`) |
| `Track` | 81 | none of its own |
| `TrackPointRecord` | 17 | none of its own |
| `Waypoint` | 145 | none of its own; `WaypointNavigationTargetTest` |
| `GeoDistance` | 48 (45 call it) | `GeoDistanceTest`: 27, 7, JUnit 4 (`assertThrows`) |
| `AlertDelivery` | 28 | none calls `vibrationSkipReason` and its two helpers or `leaveByHasPassed` by name |
| `BarometricHeight` | 3 | `BarometricHeightTest`: 14, 2, JUnit 4 |
| `LocationSampler` | 4 | `LocationSamplerTest`: 6, 0, JUnit 4; also `ApproximateReadingNeverDecidesTest` |
| `NetworkProviderFix` | 11 | `NetworkProviderFixTest`: 9, 2, JUnit 4 |
| `TrackRepository` | 17 | fakes in ViewModel and service tests |
| `MovingPace` | 3 | `MovingPaceTest`: 11, 7, JUnit 4 |
| `LiveHeight` | 10 | `LiveHeightTest`: 10, 3; `KeptLiveHeightTest`: 4, 1; JUnit 4 |
| `TrackSelfJoin` | 2 | `TrackSelfJoinTest`: 13, 3, JUnit 4, **`java.util.PriorityQueue` and `java.util.Random`** (its naive reference scan, `:612`); `RouteHomeTest` |

None of the direct test classes uses `@RunWith`. Every one imports `org.junit`, which `commonTest` would replace with
`kotlin.test`.

## 8. Mechanism prediction for step 3 (if the planner answers (a) to Q1 to Q3)

Written before anything is run on the real branch; the trial (section 10) informs it and is named where it does.

- **Build.** `:shared` compiles 28 files; `:shared:compileCommonMainKotlinMetadata` (local) clean with the edits
  (trial); `:shared:compileKotlinJvm`, `:shared:jvmJar`, `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`
  run unsuffixed in CI with no `e:` line; actionable-task counts equal the baseline's job for job (no task added: the
  configuration file is an input, not a task; inferred). Kotlin `w:` lines for `:app` sources: identical (trial: 50
  and 50).
- **E1.** The per-case list from both unit-test tasks equals the baseline's row for row, with a control (one outcome
  flipped, one row deleted) shown to fail. The test edit of Q3 (a) changes no test's name or count.
- **E3.** 69 classes leave `:app`'s dex and 70 join the dex holding `:shared` (the 69 plus `QueueEntryHeap`; measured
  from the two builds' class outputs: `cls-left` equals the new `:shared` classes but that one). Among them
  `AlertDeliveryKt$WhenMappings`, `MovingPace$WhenMappings` and three `$DefaultImpls`. Dex file count unchanged
  (inferred: `:shared`'s dex held 10 classes; 80 fit). `SystemCurrentTimeProvider` stays in `:app`.
- **Names.** `metersPerDegree$Forager_app_debug` becomes `metersPerDegree` at its definition and ten call sites (nine
  in `:app`, one in `:shared`); `Kept`'s six internal getters take the suffix `$Forager_shared`.
- **`$stable`.** The 35 moved classes lose the field (both builds measured). With option (b) of Q2: the 31 parameters
  certain-stable, 10 `:app` classes `0` to `8` (named in section 5), and the bytecode of the composables that took a
  moved type changes (a constant in place of a run-time `$stable` read; inferred from the report's change).
- **Verifiers.** `verifyCreditsCoverEveryDependency` and `verifyNothingTestOnlyReachesTheApk` print "Verified" with the
  same module count (inferred from the identical 198 resolved coordinates); `kotlin-stdlib` 2.4.21.
- **E2, proposed plants (the named reds to be written before that run, against the baseline's test list):**
  - `GeoDistance`: in `circlePolygonPoints`, `angularDistance = radiusMeters / EARTH_MEAN_RADIUS_METERS * 1.001`: a 10 km
    ring 10 m too wide. Provisional red: `GeoDistanceTest` "every circlePolygonPoints ring point sits the requested
    radius from the centre" (`:215`, 1 m tolerance); provisional green: the zero-radius case and
    `SightingsMapOverlayDataTest:513`, which builds its expectation with the same function. Its other caller,
    `OverlayFeatures.kt:218`, not yet traced through its tests.
  - `TrackSelfJoin`: in the new heap, the sift-up's `>= 0` to `> 0`, the edit's own risk. Measured in the scratch
    differential that it changes routes; which committed tests see it is not yet known, so if none does, the fallback
    is `GRID_CELL_SLACK` 1.01 to 0.5, whose provisional reds are `TrackSelfJoinTest` "the grid scan finds the same
    joins and distance as the all-pairs scan" (`:407`) and "measured cost … equal to the naive scan" (`:428`).

## 9. Questions for the planner (the work stops here)

- **Q1, coroutines in `:shared`:** (a) add `kotlinx-coroutines-core` 1.11.0 to `commonMain` through the catalog; (b)
  move 21 files and hold `PressureProvider`, `RecordingHalts`, `LiveHeight`; (c) split them. A build change in (a).
- **Q2, `$stable`:** (a) accept; (b) a stability configuration file in `:app` with the 29 (close to today, 10 classes
  still change); (c) the Compose plugin and a runtime on `:shared`; (d) not viable. A build change in (b) and (c).
- **Q3, the smart cast in `TrackRecordingViewModelTest.kt:1448`:** (a) rewrite the condition, a test-file edit; (b)
  keep `Track`, `NetworkProviderFix` and `TrackRepository` in `:app`.
- **Q4, the clock:** (a) split, the object stays in `:app`; (b) `expect`/`actual`; (c) `kotlin.time.Clock`.
- The `Math` edit (3.1), the `internal` removals (3.2, five declarations, not the two R-1 named), `floorDiv` (3.3) and
  the heap port (3.4) are the edits I would make; they need no build change.

Modular-code answers: touched files and sizes in section 2; none passes 800 (the largest, `MovingPace.kt`, 299,
unchanged; `TrackSelfJoin.kt` to 248, `GeoDistance.kt` to 204); new files only under Q4 (a), a 10-line
`SystemCurrentTimeProvider.kt`, and under Q2 (b), a configuration file; nothing order-dependent moves (no composable,
no Back handler, no effect).

## 10. What was run locally, and where

All in scratch worktrees of this clone under the session's scratchpad, detached at `3d763ef31`, never committed or
pushed. Gradle 9 with JDK 21 from `Android/env.sh`, CPU only.
- Base: `:app:compileDebugKotlin` with Compose reports (a 6-line local `composeCompiler { reportsDestination … }` block
  appended to `app/build.gradle.kts`), and a second clean worktree for the base classes and `:shared:jvmJar`.
- Trial 0: the 24 files `git mv`'d unedited, coroutines added: the metadata and JVM compiles of section 2.
- Trial 1: the edits of sections 3.1 to 3.5 (clock option a): `:shared:compileCommonMainKotlinMetadata` and
  `:app:compileDebugKotlin` with `--rerun-tasks`, BUILD SUCCESSFUL, no `e:` line.
- Trial 2: trial 1 plus the stability configuration file (Q2 b).
- Probe: the Compose plugin on `:shared`, refused.
- Tests: the scratch `HeapPortDifferentialTest` and five existing classes, after the scratch-only rewrite of
  `TrackRecordingViewModelTest.kt:1448`; its control.
- Reading `$stable`: `ReadStable.java`; the base-versus-edit comparison: `GeoDiff.java`; report diffs: `stab.py`,
  `affected.py`; test scan: `testscan.py`. Downloads: none; Python run with `-I`.

## 11. The 48 `:app` classes whose `$stable` goes from 0 to 8 with no configuration (measured)

`domain`: `AvailabilitySearchResult.Cached`, `.Live`, `CachedAvailability`, `CachedSearchSummary`, `EntryMapFrame.Fit`,
`.FitInsets`, `.SinglePoint`, `OfflineRegionMetadata`, `OfflineRegionSummary`, `TripDownloadArea.AroundRoute`,
`.AtTrip`, `WaypointNavigationTarget.Found`, `dropoff.AccessWayMouths.Mouth`, `dropoff.LegGeometry`,
`dropoff.StreetDropOff.Choice.Found`, `dropoff.StreetDropOff.Tried`, `mapdata.AddressPoint`,
`model.AvailabilityForecast`, `model.ConditionsSummary`, `model.FruitingLagDistribution`, `model.RecordPoint`,
`model.RecordRegion`, `route.RouteStop`, `routing.TrailSnapResult.OnNetwork`, `wayhome.JoinScan.Found`,
`wayhome.TrailJoin`. `map`: `RegionMetadata`, `RegionMetadataRead.Parsed`. `ui.availability`:
`AvailabilityScreenNavigation`, `LocateMeStatus.Loading`, `.Located`, `OfflineDetailAnswer`, `ReturnRoute.Ahead`.
`ui.log`: `TimedRecord.OfflineRegionRecord`, `.WaypointRecord`, `WalkMarks`. `ui.map`: `MapBubbleContent.WaypointContent`,
`MapBubbleTarget.FeatureTarget`, `.ReferenceTrailTarget`, `MapCameraRestore`, `MapCameraSnapshot`, `MapFeatureTap`,
`MapOverlayContent`, `PlottedRouteOnMap`, `RouteOnMap`, `RouteStopAccentShown`, `SelectedStopMarker`,
`fanout.CrowdedList`.

## 12. Disclosures

**Confirmed against inferred.** Confirmed by reading: the base; all 24 files whole; the `internal` users by `git grep`;
the JDK's `Math` and `PriorityQueue` source; the CI workflow's Gradle calls. Confirmed by measuring (scratch): the
compiler's refusals; that the edited set compiles for common metadata and JVM and `:app` compiles against it; bit-equal
`GeoDistance` and equal `floorDiv` on the JVM, with a control; the heap port's equal poll order and equal routes, with a
control; the `$stable` values of every `:app` class in three builds; the resolved dependencies. Inferred: that losing
stability changes work and not output; that `List<…>`-typed parameters behave as I described (not established); the
dex layout of step 3; the verifiers' output.

**Could not determine.** Android libcore's `Math.toRadians`/`toDegrees` and `PriorityQueue` on each Android version,
so whether a phone's last bits or tie order change (sections 3.1, 3.4); whether `kotlin.time.Clock` needs an opt-in at
2.4.21; the iOS compile of anything here (not possible on Linux; the iOS repository's half); how the 10 classes that
stay unstable under Q2 (b) are used beyond their direct composables; the exact reds of the E2 plants (provisional until
written against the baseline before step 3).

**Premises that were wrong.**
- "18 `Math` calls" in `GeoDistance`: 19 (13 `toRadians`, 5 `toDegrees`, 1 `Math.PI`), as the compiler's 19 `Math`
  errors also show. R-1's table counted 4 `toDegrees`.
- "two `internal` to public in `GeoDistance`": the two that must change are `metersPerDegree` and `MetersPerDegree`, not
  `EARTH_MEAN_RADIUS_METERS`, which no `:app` file uses (R-1, finding F-B, names `dropoff/`, `mapdata/` and `routing/`
  files as its users; they call `metersPerDegree`). And three more `internal` names in the set need removing:
  `joinedTrackRoute` and `JoinedTrackRoute` (`TrackSelfJoin`), `barometricHeights` (`BarometricHeight`).
- "Edits needed: none" for the layer 0 and 2 files other than `CurrentTimeProvider` and `TrackSelfJoin`: three files
  need kotlinx-coroutines, which `:shared` does not have (a build change).
- "No test moves" implied no test change: one test line no longer compiles once `Track` is in another module.

**Decided beyond scope.** The scratch worktrees, the local-only build-file edits there (Compose reports, the trial's
coroutines line, the configuration file, the plugin probe), the scratch test and the scratch-only test-line rewrite,
all named in section 10, none committed; they were needed to measure what the dispatch asked to be measured. The trial
applied my proposed edits, including option (a) for the clock, to see them compile; none is chosen by that.

# The move: the owner's answers, then the mechanism prediction, written before the move

The owner's words, RECORD -2248 on `records-after-173` (read from the file), verbatim choices: the leaves, **"Accept
all four (Recommended)"**: "`kotlinx-coroutines-core` in `:shared`'s `commonMain`; a Compose stability configuration
in `:app` listing the moved stable classes, accepting that 10 classes stay unstable (extra recomposition only, to be
measured again); the test line at `TrackRecordingViewModelTest.kt:1448` rewritten with the same meaning; the clock
split, `SystemCurrentTimeProvider` staying in `:app`". CI: **"Add it (Recommended)"**: "a common-metadata compile of
`:shared` in an existing CI job, part of the leaves piece". Relayed by the planner with: show the rewritten test line
would still fail on the case it guards; measure the 48, the 24 composables and the 31 parameters again, before and
after; a throwaway run showing the metadata compile refuses a JVM-only call; do not touch `shared-database`.

## 13. Base, and what the move commit will hold

- `origin/pre-main` is still `3d763ef31`; `shared-leaves` is `66293fa4e` (this report). Nothing to merge. (read)
- **Worktree note.** This clone's main checkout was found on `ci-cache` at `4a591bab7`, a branch this session never
  checked out after cutting `shared-leaves`; another session is using it. I did not touch it, and work in a separate
  worktree of the same clone on `shared-leaves`. (read, `git worktree list`)
- The move commit, exactly: `git mv` of the 24 files of section 2 to `shared/src/commonMain/kotlin/...` (packages
  unchanged); the edits of sections 3.1 to 3.4 as written there; the clock split of 3.5 (a) (new
  `app/.../domain/SystemCurrentTimeProvider.kt`, the object and its KDoc unchanged); `gradle/libs.versions.toml` gains
  `kotlinx-coroutines-core` at `version.ref = "kotlinxCoroutines"` and `shared/build.gradle.kts` a `commonMain`
  dependency on it; `app/compose-stability-shared.conf` with the 29 classes of section 5 and a `composeCompiler {
  stabilityConfigurationFiles }` block in `app/build.gradle.kts`; `TrackRecordingViewModelTest.kt:1448` as
  `track.endedAtEpochMillis.let { it == null || it >= dayStartInclusiveEpochMillis }`; and a CI step in the `build` job,
  after "Build the debug APK": `./gradlew --stacktrace :shared:compileCommonMainKotlinMetadata`.

## 14. Mechanism prediction (nothing below has run on the move commit)

1. **Compile lines.** No ` e: ` line in any job. `:shared:compileKotlinJvm`, `:shared:jvmJar`, `:app:compileDebugKotlin`,
   `:app:compileDebugUnitTestKotlin`, `:app:compileReleaseKotlin` run unsuffixed. Actionable-task counts of every
   existing Gradle invocation equal the baseline's job for job (no task added or removed: a dependency and a compiler
   option are inputs). The new step is a separate invocation whose count is read, not predicted; it ends `BUILD
   SUCCESSFUL`. Sorted `w:` lines for Kotlin sources equal the baseline's (the trial: equal).
2. **E1.** The sorted (task, class, name, outcome) rows of both unit-test tasks equal the baseline's (run 47110861111 at
   `66293fa4e`) row for row; a control (one outcome flipped, one row deleted) fails with 2 and 1 rows. Street's counts
   equal. The test-line rewrite changes no name and no count.
3. **E3.** 69 classes leave `:app`'s dex and 70 sit in the dex holding `:shared`'s classes (the 69 and
   `QueueEntryHeap`); that dex holds no `:app` class; `SystemCurrentTimeProvider` stays in an `:app` dex; the dex file
   count is unchanged. `metersPerDegree$Forager_app_debug` becomes `metersPerDegree` at its definition and ten invoke
   sites (nine in `:app`'s dex, one, `TrackSelfJoinKt`, in `:shared`'s); `LiveHeight$Kept`'s six internal getters carry
   `$Forager_shared`.
4. **`$stable`, measured again locally on the move commit against the base, the same way as section 5:** the 35 moved
   classes have no `$stable`; of the 48 classes of section 11, 38 read `0` as in the base and exactly 10 read `8`
   (`CachedSearchSummary`, `ConditionsSummary`, `WalkMarks`, `CrowdedList`, `RouteStop`, `ReturnRoute.Ahead`,
   `MapBubbleContent.WaypointContent`, `AccessWayMouths.Mouth`, `StreetDropOff.Choice.Found`, `StreetDropOff.Tried`);
   every other `:app` class reads as in the base. The 24 composables' 31 parameters read `stable` in the report (base:
   decided at run time), except the four `Track` parameters, which read `unstable` (base: decided at run time, `Track`
   reading `8`).
5. **The test line still guards.** No existing test reaches the fake's `getForDay` (`grep`: no call in
   `TrackRecordingViewModelTest.kt`, and `ui/track/` never calls `getForDay`), so no existing test can fail on it. A
   scratch test (not committed) calling the fake's `getForDay` with a track that ended before the day's start, and one
   still open, will pass on the rewritten line and fail on a planted `it == null || true`, build log read first.
6. **E2, on `shared-leaves-revert` from the move commit, two plants in one commit:**
   - **P1, `GeoDistance.circlePolygonPoints`:** `val angularDistance = radiusMeters / EARTH_MEAN_RADIUS_METERS * 1.001`.
     Its one production caller is `offlineRegionCirclesFeatureCollection` (`OverlayFeatures.kt:218`). **Red, one:**
     `GeoDistanceTest` "every circlePolygonPoints ring point sits the requested radius from the centre", "expected:<10000.0>
     but was:<10010.0…>" (1 m tolerance, 10 m off). **Green:** the other five ring cases (closure, count, zero radius,
     the two rejections), `SightingsMapOverlayDataTest` (its expectation is built from the same function, `:514`),
     `MapLayerFeatureIdTest` (ids only).
   - **P2, `TrackSelfJoin`:** `if (previousViaJoin[v]) joinsOnRoute++` becomes `joinsOnRoute += 2`; every non-zero count
     doubles, a zero stays zero, `meters` and the route are untouched. No production code reads the count (`git grep`:
     only `PathHome.kt:122` and `RouteHome.kt:170` copy it). **Reds, eleven**, the first failing assertion of each:
     `TrackSelfJoinTest` "the switchback closes at 10 m and not below - the floor the constant sits on" (`:60`,
     "expected:<1> but was:<2>"); "at 12 m the switchback reads the report's 228 m through more joins" (`:74`, 20 / 40);
     "the loop reads its full retrace until the rim is regained, never the chord" (`:105`, 1 / 2); "the distant
     walker's outbound track is the full retrace at 10 m - and would not be at 12" (`:130`, 272 / 544); "on the return
     leg the way home decreases at every point and reaches zero at the car" (`:150`, 1 / 2); "the patch collapses to its
     straight line at 10 m" (`:339`); "a patch 100 m from the car reads the approach plus the straight line" (`:359`);
     "parallel legs join at 9 point 5 m apart and not at 10 point 5" (`:374`); `PathHomeTest` "a doubled-back track is
     joined at the points the walker re-occupied and reads the ground still ahead" (`:56`) and "parallel legs 15 m
     apart are not joined - 8 m apart they are" (`:79`); `TrackRecordingViewModelTest` "path home is computed by the poll
     while returning, over the joined track, and cleared when the return stops" (`:473`). **Green:** the other five
     `TrackSelfJoinTest` cases (the `> 0` check at `:234` still holds), every `RouteHomeTest` case (none asserts the
     count).
   - So **twelve reds, all in `testDebugUnitTest`**, none in `testDebugUnitTestOlderSdks` (its class list,
     `gradle/older-sdk-tests.gradle.kts`, holds none of these); the same twelve in the Street job. A red outside the
     twelve is a miss and will be reported as one.
7. **The metadata compile's control,** a throwaway branch `shared-leaves-metadata-control` from the move commit with
   `System.currentTimeMillis()` added to a `commonMain` file: in its `build` job "Build the debug APK" is green (the
   `jvm` compile accepts it, as in section 2) and the new step fails with `e: …Unresolved reference 'System'`. On the
   real branch the step is green.
8. **Verifiers.** Both "Verified" lines in build and Street with the baseline's module count; lint's issues equal;
   release, route cutter, map style, tile worker green; `kotlin-stdlib` 2.4.21 and the resolved release classpath
   equal (local `:app:dependencies`).
9. **What else the debug APK differs in:** the two dex files the classes leave and join; the renamed method and its
   invokes; the bytecode of composables whose parameters are now certain-stable (no run-time `$stable` read); the 10
   classes' `<clinit>`; the version string and code; debug inline-scope names in the moved classes, as in the third
   piece. Nothing in resources or the manifest beyond the version.

## 15. The move, as built

- **`767dd6ee8396c0b6e2e4aa1a48ea9fc9a2032900`** on `shared-leaves`, after `699e137e3` (sections 13 and 14, pushed
  first). `git diff --stat -M 699e137e3 767dd6ee8`: 31 files, the 24 renames, `SystemCurrentTimeProvider.kt` added,
  `app/compose-stability-shared.conf` added, and `ci.yml`, `app/build.gradle.kts`, `gradle/libs.versions.toml`,
  `shared/build.gradle.kts`, `TrackRecordingViewModelTest.kt` edited. Against the originals, only five moved files
  differ: `AlertDelivery.kt` (one line), `BarometricHeight.kt` (one keyword), `CurrentTimeProvider.kt` (the object
  removed), `GeoDistance.kt` and `TrackSelfJoin.kt` (sections 3.1, 3.2, 3.4); the other 19 are byte-identical renames;
  the object's eight lines in the new file are the original's text. (read, `diff` of each against `HEAD~` blobs)
- Built locally first: `:shared:compileCommonMainKotlinMetadata :shared:jvmJar :app:compileDebugUnitTestKotlin`, BUILD
  SUCCESSFUL, no `e:` line.
- **For Forager-iOS to pin:** commit **`767dd6ee8396c0b6e2e4aa1a48ea9fc9a2032900`** (CI run 47111528610), `git rev-parse
  767dd6ee8:shared` = **`51a2cecd0ebd3caeba371cfa94b5b36315b1606b`**. The report commits after it change nothing under
  `shared/`.
- **Merge note:** `shared/build.gradle.kts` here gains a `sourceSets { commonMain.dependencies { … } }` block; the
  database dispatch's branch `shared-database` changes the same file (RECORD -2248's order of merging applies). This
  branch's `ci.yml` is `pre-main`'s; the `ci-cache` branch also changes `ci.yml`.

## 16. Evidence (step 3), against the predictions of section 14

### Runs, all `workflow_dispatch` started by hand

- **Baseline, run 47111626441**, branch `shared-leaves-baseline` (a throwaway pointer at `66293fa4e`, the report
  commit, whose code is `pre-main`'s). Success on attempt 2; attempt 1's Street (144271649026) and lint (144271649117)
  failed at dependency resolution, "Received status code 429" from Maven Central for Robolectric's
  `nativeruntime-dist-compat-1.0.18.jar`. Read: build 144288724706, Street 144288632132, release 144288723496, lint
  144288632987 (artifact 15725082793).
  **Why a separate branch:** my first baseline, 47110861111 on `shared-leaves` itself, was cancelled when I started
  the move run on the same branch: `ci.yml:43`-`:45` cancels an in-progress run of the same ref. Not read.
- **Move, run 47111528610**, `shared-leaves` at `767dd6ee8`. **Success on attempt 4.** Attempt 1: build (144271481258)
  failed on the same 429 and release (144271480769) on "Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21',
  apply: false] was not found"; attempt 2 (failed jobs only): release green (144288614289), build (144288614997) the
  plugin error; attempt 3: build (144295281436) the plugin error again; attempt 4: build 144304539343 green. Each
  failure was at dependency or plugin resolution, before any compile of this branch's code; every rerun was "failed
  jobs only". Read: build 144304539343 (artifacts 15732546539 tests, 15731789357 APK), Street 144271481389, release
  144288614289, lint 144271481169 (artifact 15722472206).
- **Planted, run 47111760450**, `shared-leaves-revert` at `e77d2e683`. Failure, as planted, attempt 1.
- **Metadata control, run 47111770862**, `shared-leaves-metadata-control` at `d719d957e`. Failure, as planted,
  attempt 1.

Scripts (scratch, not committed): `cases.py` and `cmp.py` (per-case list and comparison), `dexdiff.py` and
`methdiff.py` (class and method diffs of `dexdump -d` with addresses, pool indices and offsets removed), the lint
comparison, `ReadStable.java`, `stab.py`. Downloads each in its own directory; Python with `-I`.

### 1. Compile lines: **held, except two warnings not predicted**

No ` e: ` line in any job of the baseline, move or planted runs. Unsuffixed in the move run: `:shared:compileKotlinJvm`,
`:shared:jvmJar`, `:app:compileDebugKotlin` (build and Street), `:app:compileDebugUnitTestKotlin`,
`:app:compileReleaseKotlin`; no `FROM-CACHE` anywhere. Actionable tasks equal job for job: build "46: 46 executed" and
"41: 24 executed, 17 up-to-date"; Street 46 and "41: 15 executed, 26 up-to-date"; release 62; lint 35. The new step:
"3 actionable tasks: 3 executed", `BUILD SUCCESSFUL in 4s`. Release and lint `w:` lines identical.
**Not predicted:** in build and Street, two Kotlin warnings are gone, "Unnecessary non-null assertion (!!) on a
non-null receiver of type 'SundownAlertDetail'" at `SundownWatchTest.kt:131` and `SundownWatchLineTest.kt:110`. Each is
a second `x.sundown!!` after a first: with `Alert` in another module the first no longer smart-casts the property, so
the second is no longer redundant. The same mechanism as the test line of section 6, harmless here. The build job also
has two new Gradle `w:` lines, from the new step's own output (the plugin deprecation and the disabled iOS test task).

### 2. E1, per-case list: **held**

7,682 rows in both (7,634 pass and 24 skipped in `testDebugUnitTest`, 24 pass in `testDebugUnitTestOlderSdks`); no row
only on either side. Control, same script: row 100's outcome flipped and row 200 deleted, detected as 2 and 1 rows.
Street "1156 suites: {'tests': 7652, 'failures': 0, 'errors': 0, 'skipped': 24}" in both.

### 3. E2, the planted changes: **held, exactly as predicted**

`shared-leaves-revert`, one commit on the move commit: P1 and P2 of section 14, item 6. Compile log read first: build
job 144272079902, no ` e: ` line, `:shared:compileKotlinJvm`, `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin`
unsuffixed; then "7658 tests completed, 12 failed, 24 skipped". The per-case list differs from the baseline's in exactly
12 rows, all `testDebugUnitTest`, pass to failure, **the twelve named in section 14**, with these messages:
- P1: `GeoDistanceTest` "every circlePolygonPoints ring point sits the requested radius from the centre",
  "expected:<10000.0> but was:<10010.000000000877>" (`GeoDistanceTest.kt:221`, inside the case at `:215`).
- P2: `TrackSelfJoinTest` `:60`, `:105`, `:150`, `:339`, `:359`, `:374` "expected:<1> but was:<2>"; `:74`
  "expected:<20> but was:<40>"; `:130` "expected:<272> but was:<544>"; `PathHomeTest` `:56` and `:79`, and
  `TrackRecordingViewModelTest` `:473`, "expected:<1> but was:<2>".
Street (144272079961): "7628 tests completed, 12 failed", the same twelve by name. Every red is one these edits
produce. Neither run went red anywhere else. The branch stays on the remote, never merged. The real branch still holds
the unplanted lines (`origin/shared-leaves`: `EARTH_MEAN_RADIUS_METERS` with no `* 1.001`, `joinsOnRoute++`); the
two branches differ in those two lines only (`git diff --stat`).

### 4. E3, where the classes are: **held**

Both debug APKs: 27 dex files. Class names 46,788 in the base and 46,789 in the move, the one more being
`QueueEntryHeap`. The 69 classes from the moved files sat in `classes12.dex` (58) and `classes21.dex` (11) and now sit
with `QueueEntryHeap` in `classes2.dex`, which holds 80 classes: these 70 and `:shared`'s earlier 10, no `:app` class.
`classes12.dex` 3,318 to 3,260, `classes21.dex` 244 to 233. No other class changed dex file.
`SystemCurrentTimeProvider` stays in `classes12.dex`; it differs only in its debug line numbers (new file).
**Names:** the base has ten `invoke-virtual` sites naming `GeoDistance.metersPerDegree$Forager_app_debug`; the move has
ten naming `metersPerDegree`, one of them in `classes2.dex` (`TrackSelfJoinKt`) and none naming the old name. `Kept`'s
getters: `getAnchor$Forager_app_debug` to `getAnchor$Forager_shared`. (read, `dexdump`)

### 5. `$stable`, measured again (local, on `767dd6ee8`, against the base): **held**

Same method as section 5 (Compose reports by a local-only block, and every `:app` class's `$stable` read by
`ReadStable`): 1,180 `:app` classes, no load error; the 35 moved classes are gone from `:app`. **Of the 48, 38 read `0`
as in the base and 10 read `8`**, exactly the ten named in section 14 item 4. No other `:app` class differs from the base.
**The 24 composables, 31 parameters:** 27 parameters (`LatLng` 10, `Region` 7, `Waypoint` 8, plus two `LatLng?` with a
default) go from "decided at run time" to `stable`, and the 4 `Track` parameters to `unstable` (`Track` was `8` in the
base, so unstable then too). Metrics: skippable composables 995 to 994, known-stable arguments 18,727 to 18,767,
known-unstable 126 to 132. The one composable lost its skip path is a lambda inside `TrackExportList`
(`TrackExportPanelKt.TrackExportList$lambda$3$0$0`, one `skipToGroupEnd` fewer in the dex); why that one: not
determined.

### 6. The test line still guards: **held**

Scratch test (not committed) in `TrackRecordingViewModelTest.kt` on `767dd6ee8`, calling the fake's `getForDay(5_000,
10_000)` with five tracks: ended before the day, ended at its start, open, inside, starting after. On the committed
line: passed (1 test, 0 failures). With the line planted as `it == null || true`: compile log clean, failed with
"expected:<[endedAtStart, inside, open]> but was:<[endedAtStart, endedBefore, inside, open]>". The file was then
restored from a copy saved before the plant, and the committed line confirmed present.

### 7. The metadata compile in CI, and its control: **held**

Move run, build job: the step ran `:shared:compileCommonMainKotlinMetadata`, `BUILD SUCCESSFUL in 4s`. Control run,
build job 144272116013: "Build the debug APK" `BUILD SUCCESSFUL in 3m 51s` (the `jvm` compile accepted the call), then
the new step `e: …/shared/src/commonMain/…/CurrentTimeProvider.kt:23:40 Unresolved reference 'System'.`, `:shared:
compileCommonMainKotlinMetadata FAILED`, the job failed. The control branch stays on the remote, never merged.

### 8. Verifiers, jobs, standard library: **held**

"Verified: credits/software.json covers all 198 modules on releaseRuntimeClasspath" and "Verified: no test-only class
or manifest entry in app-debug.apk." in build and Street of both runs. Lint: 15 issues, identical by (id, severity,
message, locations). Release, Street, route cutter, map style, tile worker green. Local
`:app:dependencies --configuration releaseRuntimeClasspath` at `767dd6ee8` resolves the base's 198 coordinates exactly,
`kotlin-stdlib` 2.4.21.

### 9. What else the debug APK differs in: **held, plus one change not predicted**

666 entries each; 13 differ by CRC: the manifest (version) and 12 dex files. Class by class (normalized `dexdump -d`),
142 classes present in both differ: 45 of the moved ones (module encoding, debug names; the other 24 are identical) and 97 others, which are, by method:
- `<clinit>` of 54 `:app` classes: the run-time `$stable` read of a moved class gone (the 10 now a constant `8`; the
  rest read the value they read before, item 5);
- the ten `metersPerDegree` invokes (item 4);
- 52 composable methods (Compose's code for parameters now certain-stable: across them `Composer.changedInstance`
  calls 156 to 118, `changed` 114 to 117, 47 `$stable` reads of `LatLng`, `Region`, `Track` and `Waypoint` gone; every
  other call's count unchanged), and `SystemCurrentTimeProvider`'s and `TurnSide`'s debug line tables;
- the version: `BuildConfig`, `AppUserAgent`, the settings footer string.
- **Not predicted: `ShortRecordingKt.isOwnMarkerOf`** (`domain/ShortRecording.kt:33`): `trackId != null && trackId in
  recordingIds`. With `Waypoint` in another module, `trackId` is no longer smart-cast to `String`, so `in` resolves to
  the standard library's `Iterable<T>.contains` (`CollectionsKt.contains`) instead of `Set.contains`, and `getTrackId()`
  is read twice. Same result: `Waypoint.trackId` is a `val` with no custom getter, and `CollectionsKt.contains` calls
  `Collection.contains` when the receiver is a `Collection` (read, `javap -c` of `kotlin-stdlib-2.4.21`), which a `Set`
  is. A behaviour change it is not; a mechanism change it is, the third instance of the cross-module smart cast
  (with section 6 and item 1). No other non-composable method changed beyond the lists above (`methdiff.py`).

### Predictions scored

Items 2 to 8 of section 14 held as written, E2 to the message. Item 1 held but for two test-source warnings that
disappeared (one cause: the lost smart cast). Item 9 held but for `isOwnMarkerOf`, the same cause, same result.
Not predicted: the cancelled first baseline (concurrency on one ref), and four outside failures (Maven Central's 429
twice, the Kotlin plugin "was not found" three times), each cleared by rerunning failed jobs only.

## 17. What this does not show, and what I could not verify

- **Anything on a phone.** JVM tests and APKs read as files; no device, no R8, no signed release. Android's libcore
  `Math` and `PriorityQueue` (section 3) still not read.
- **iOS compilation** of these files: the iOS repository's half. Shown: the common-metadata compile, locally and now in
  CI.
- **The run-time effect of the 10 unstable classes and of the composables' new code** (extra recomposition, by
  inference): not measured on a screen.
- **Why the `TrackExportList` lambda lost its skip path:** not determined.

## 18. Disclosures for sections 13 to 17

**Confirmed against inferred.** Confirmed by reading: every run, job, artifact and count above; both APKs' dex
layout, names, invokes and class differences; the local `$stable` values and reports; the classpath; the stdlib's
`contains`. Inferred: that the composables' changes and the lost skip path change work, not output; that
`isOwnMarkerOf` is unchanged in result (from the code, not a test written for it, though its existing tests passed).

**Could not determine.** As section 17.

**Premises that were wrong.** Mine: "no task added" and "`w:` lines equal" (item 1) missed the lost smart cast's effect
on two warnings; "nothing else differs" (item 9) missed `isOwnMarkerOf`. And starting the move run on the same branch
as the baseline cancelled the baseline, which `ci.yml`'s concurrency rule says plainly.

**Decided beyond scope.**
- The baseline ran on a throwaway branch, `shared-leaves-baseline` (at `66293fa4e`), left on the remote, never merged.
- The work ran in a separate worktree of this clone, because its main checkout is on another session's `ci-cache`.
- Local measuring in scratch worktrees (Compose reports block, the scratch guard test and its plant), not committed;
  the scratch worktrees are removed at the end.
- Reruns: move attempts 2 to 4 and baseline attempt 2, each "failed jobs only", each after an outside error.
