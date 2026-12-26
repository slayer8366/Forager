# Routing into `:shared`: pre-build report (dispatch 2026-12-26-01)

Dispatch: `prompts/preserved/2026-12-26-01-routing-shared.md` on `records-after-173` (55fdecdf4), read whole; rules as
dispatch 2026-12-03-01. Intent RECORD -2332 on the same branch. Read as well: `CLAUDE.md` (the section its own text marks as
restricted skipped), `.claude/skills/modular-code/SKILL.md`, dispatch 2026-12-26-02 (the journal's storage, for collisions),
the iPhone's gap survey on the rig (`notes/ios-prebuild/2026-12-26-port-gap.md`, sections C1, C2, C3, C6, C8; read, not
copied), Forager-iOS's `brouter/` module at `origin/app` 9873677 and its port plan's phase C
(`docs/plans/2026-11-12-app-port-plan.md` on `records-after-236`, `:107-121`), all read only.

The owner's words, as the dispatch quotes them (Forager-iOS, 2026-12-26): **"First release will be a finished port, so let's
keep on with the features"**; asked what that takes in: **"Everything except the camera"**; on these moves: **"Yes, start
them (Recommended)"** ("Forager coders begin with routing and the journal's storage, pre-build report first. Nothing merges
into pre-main without your word.").

Marks: (read) opened at the commit named; (measured) counted by me; (inferred) my reasoning, not checked.

**Outcome: stopped for the planner, as the dispatch says.** Nothing is moved; this file is the branch's only commit, not
pushed. The move is about 3,800 lines of main code, so section 6 proposes four smaller moves that merge one by one. Two
things in the dispatch's scope need a decision first (sections 3.4 and 5): new dependencies in `:shared` for the route-area rules,
and where the routing server's address and key come from on the iPhone.

## 1. Base and branch

`origin/pre-main` is 88cea1aa5 (read, after `git fetch`), the merge of PR #542. `shared-routing` did not exist (no local or
remote branch, no worktree); cut from 88cea1aa5 in `Forager/work/fg-shared-routing`. Paths are under
`app/src/main/java/com/zynergylabs/forager/app/` unless they start with `shared/`.

## 2. What would move, file by file (read and measured at 88cea1aa5)

Platform dependencies are the imports and calls that common code cannot have. "App types" are `:app` types a file needs that
are not in `:shared` and not in the move (found by resolving every import against both source trees).

| Package | Files | Lines | Platform dependencies | App types it needs |
|---|---|---|---|---|
| `domain/routing` | 4 | 187 | `java.io.File` (the route data folder, in `TrailRouter.route`, `TrailSnapper.nearestTrail`, `RouteWays.near`) | none |
| `domain/routedata` | 2 | 129 | `java.io.File` (`RouteDataForPoint(s).Found.folder`) | none |
| `domain/nextturn` | 14 | 1,081 | `java.io.File` (`HeldRouteTurns`, `RouteTurns`, `RouteTurnsLog`, `RouteTurnsReader`, `RouteWaysAlong`); `Math.round` (`RouteTurnsLogLine`) | none |
| `domain/wayhome` | 9 | 1,557 | `java.io.File` (`FindWayHomeUseCase`, `TrailJoins`, `WayHome`); `synchronized` (`WayHomeWatch`) | none |
| `routing/BRouterFailures.kt` | 1 | 50 | none (the engine's message to a `TrailRouteFailure`) | none |
| `data/routedata` (the rules) | 7 | 799 | OkHttp, `HttpUrl` (`RouteAreaClient`); `java.math.RoundingMode` (the request's edges); `java.security.MessageDigest` (SHA-256); `kotlinx.serialization` (`RouteAreaClient`, `RouteAreaErrors`); `java.util.Properties` (`RegionRouteRecord`); `java.io.File`, `ConcurrentHashMap`, `System.nanoTime` (`RegionRouteStore`, `RouteAreaFetch`) | none |

**What stays in `:app`** (not platform-free, or not in this dispatch):
- The Java BRouter adapter: `routing/BRouterTrailRouter.kt` (233), `BRouterTrailSnapper.kt`, `BRouterRouteWays.kt` (`btools.*`),
  `RoutingDataFolder.kt` (`btools`, files), `RoutingProfile.kt` (`android.content.Context`, the assets), `TrailRoutingEngine.kt`,
  `WayHomeRouting.kt` (`java.io.File`, wiring).
- The route data's files and HTTP: `RegionRouteStore.kt`, the HTTP half of `RouteAreaClient.kt`, `RouteAreaFetch.kt`'s file writes.
- **Not in this move, and why** (the dispatch lists `domain/wayhome`, `domain/routing`, `domain/routedata` and the route-area
  rules; its title also names trip routes):
  - `domain/route` (10 files, 534 lines; trip routes, route plotting): needs `domain/model/PlannedTrip`,
    `domain/PlannedTripRepository` and `domain/EntryMapFrame` from `:app`, and `SavePlottedRouteUseCase` uses `java.time.LocalDate`
    and `java.util.UUID`. It can follow as its own move once the planned-trip types are shared (section 8 on the journal move).
  - `domain/wayto` (7, 836) and `domain/dropoff` (4, 410), the way to a waypoint and its street drop-off: both stand on
    `domain/mapdata` (`NearbyMapData`, `TileFeatureReader`, `BuildingOutline`) and the drop-off copy, which the owner's
    "Fix the gate and nothing else" and the parked findings of dispatch 2026-12-21-01 leave untouched. Not proposed here.

The next-turn rule (`domain/nextturn`) is not named in the dispatch's "What moves", but its planted control ("the next-turn rule
off by one segment") is, and `WayHomeWatch` reads it (`RouteTurnsReader`), so it is in the proposal.

## 3. How each platform dependency is left behind

1. **`java.io.File` (the route data folder), in every package above.** Proposed: the same seam as dispatch 2026-12-18-01's Q1
   ruling for `RegionRouteData.Stored.folder`: a path string in common code (`routeData: String`), and Android converting at its
   edges (`File(path)` in the BRouter adapter and the route-ways reader, `file.path` where the folder is found). Equal by
   `File(f.path) == f`, which that move's `RegionRouteFolderPathTest` already pins. A value class (`RouteDataPath`) would stop a
   path being mixed with another string, at the same cost; planner's choice. About 33 `File(...)` uses in the routing, next-turn
   and way-home tests become `.path` (measured, `git grep -c`), as last time.
2. **`synchronized` in `WayHomeWatch`:** atomicfu's `SynchronizedObject`, as `ReturnWatch` moved (RECORD -2267, "atomicfu lock
   (Recommended)"); atomicfu is already a `:shared` dependency.
3. **`Math.round` in `RouteTurnsLogLine`:** `roundToLong()`/`roundToInt()`, which is `Math.round` on the JVM (half up), not
   `kotlin.math.round` (half even). Equal on Android by construction; a test pins the halves.
4. **The route-area rules** (`data/routedata`), split along the dispatch's line, the HTTP call behind an interface:
   - **What is asked for:** the request's four edges are "exactly six decimals, plain", floored or ceilinged with `BigDecimal`
     (`RouteAreaClient.kt:41-47`). Common code needs exact decimal rounding; `:shared` already has exact whole-number arithmetic
     (`ExactNatural`, behind `JavaNumberText`), so a common `sixDecimalEdge(x, outward)` can be written and checked against
     `BigDecimal` over a large sample. The URL itself stays in `:app`.
   - **How an answer is checked:** the list's parsing and limits (`RouteAreaLimits.kt`, the JSON shape), the same-host rule for
     file urls (`:138-145`), the error classification (`RouteAreaErrors.kt`), the size and SHA-256 checks. The JSON needs
     **`kotlinx.serialization` in `:shared`** (a new plugin and dependency there; `:app` already uses it) or a hand parser; SHA-256
     needs an `expect`/`actual` (`MessageDigest` on the JVM, the iPhone's own) or a common implementation. **Question for the
     planner.**
   - **How it is stored:** the route record (`RegionRouteRecord.kt`) is written with `java.util.Properties`. As with the offline
     metadata (dispatch 2026-12-18-01): Android keeps its writer and reader on `java.util.Properties`, unchanged; the iPhone reads
     and writes with `:shared`'s `PropertiesText`, proven against `java.util.Properties` on golden records made on the JVM and ART.
     The stores themselves (`RegionRouteStore`, files, temp names, `ConcurrentHashMap`) stay in `:app` behind `RegionRouteFolders`,
     which is already shared.
5. **What has no platform dependency** (`BRouterFailures`, `WayHomeAhead`, `WayHomeHeights`, `WayHomeKeptPoints`,
   `WayHomeOffTrail`, `WayHomeProgress`, `TrailEngine`, most of `nextturn`): renamed, no edit.

No `android.*` and no `java.*` stays in common code; `:shared:compileCommonMainKotlinMetadata` and the iOS klib compiles
(`:shared:compileTestKotlinIosSimulatorArm64`, which run on this Linux host) show it.

## 4. The seam between Android's Java BRouter and the iPhone's Kotlin `:brouter`

**How Android calls the Java engine today** (read, `routing/BRouterTrailRouter.kt`): `RoutingParamCollector.getWayPointList("lng,lat|lng,lat")`,
`setParams(context, waypoints, {profile, alternativeidx=0, profile:use_dynamic_range=0})`, `RoutingEngine(null, null, routeData,
waypoints, context, BROUTER_ENGINEMODE_ROUTING)`, `quite = true`, `doRun(30_000)` on its own single thread, `getErrorMessage()`,
then `getFoundTrack().nodes` (`getILat`, `getILon`, `getSElev`) and `distance`. Around it, under one process-wide `Mutex`:
`RoutingDataFolder.check` first; `terminate()` and wait on cancel; a thrown constructor reported as `EngineFailed`;
`BRouterFailures.classify` on the message; positions `(iLat - 90e6) / 1e6`, heights `selev / 4.0` with `Short.MIN_VALUE` as none.
The snapper takes the first point of a route; the route-ways reader (`BRouterRouteWays.kt`) reads a square's ways with
`PhysicalFile`, `OsmFile` and `GeometryDecoder`.

**What the iPhone's port is called with** (read, `brouter/src/commonMain/.../Route.kt`, `RouteWays.kt`): `route(RouteRequest(startLon,
startLat, endLon, endLat, routeData: okio.Path, profile: okio.Path, params: Map<String,String>, maxRunningTimeMillis), RouteCancel)`
returning `RouteOutcome.Found(iLat: IntArray, iLon: IntArray, distance: Int, sElev: ShortArray)` or `Failed(message)`;
`checkDataFile(path)`; `readRouteWays(RouteWaysRequest(square, lookups, lonCells, latCells, divisor))` returning `Read(divisor,
links)` or `OtherDivisor`. The plan's C1 lists the 12 behaviours the adapter owes (`:107-121`, read).

**Proposed seam: one level below today's domain interfaces, at the raw engine call.**
- `:shared` gets a small `TrailEngineCall` interface: run one route for two points on a data folder and return raw arrays
  (`iLat`, `iLon`, `sElev`, `distance`) or the engine's message, or report that it threw; and the same for a square's ways. Each
  app implements only this: Android over `btools.*` (today's code, moved below the line), the iPhone over `:brouter`'s `route()`
  and `readRouteWays()`.
- Above it, in `:shared`, one adapter for both: behaviours 1 (a throw is `EngineFailed`), 2 and 3 (fewer than 2 points fails a
  route; a snap takes 1), 5 (one route at a time, a coroutine `Mutex`), 6 (cancel then wait, through the interface's own cancel),
  8 (the 30-second limit, passed down), 9 (the fixed parameters), 10 (`BRouterFailures.classify`) and 11 (the conversion of
  positions and quarter-metre heights). `TrailRouter`, `TrailSnapper` and `RouteWays` keep their shapes (with the path string),
  so everything above them (way home, next turn, the route-data lookup) is shared and unchanged.
- Below it, per app: behaviour 4's file checks (`RoutingDataFolder`, which reads with the engine's own classes; the iPhone has
  `checkDataFile`), 7 (the engine's own thread), and 12 (where the profile and `lookups.dat` are; Android installs them from its
  assets, `RoutingProfile.kt`; the iPhone has neither file in its tree today, survey C1).
- **Why there, not at today's interfaces:** at today's `TrailRouter` both apps would write the same seven behaviours twice, and
  the iPhone's copy would drift from Android's. **Cost:** `BRouterTrailRouter.kt` splits in two (the engine call and the
  adapter), which touches Android's one tested adapter; its 109 routing tests (24 files, 22 of them reading real `.rd5` files)
  stay in `:app` and must show it unchanged. The planner may prefer today's interfaces as the seam for a first move and the lower
  seam as a later one (section 6, move 4).

## 5. The routing server and its app key, to the code (no address and no key written here)

- **The server's address:** a committed constant in `:app`, `RouteAreaClient.ROUTING_BASE_URL` (`data/routedata/RouteAreaClient.kt:176`,
  read; not quoted), the base every route-area request and file url resolves against (`:39`, `:142`). It **stays in `:app`**; the
  common rules take the base as a value from the platform and never hold it.
- **The app key:** `BuildConfig.ROUTING_APP_KEY` (`AppContainer.kt:342`), from the Gradle property `forager.routingAppKey` or the
  environment variable `FORAGER_ROUTING_APP_KEY`, else empty (`app/build.gradle.kts:116-126`, `:269-270`); CI's debug build gets it
  from the secret of that name; a release build refuses to build without it (`verifyReleaseHasRoutingAppKey`, `:493-516`). Sent as
  the header named at `RouteAreaClient.kt:164` on every request (`:135`). With no key, no request is sent and the area records
  `NO_APP_KEY`.
- **What the iPhone would need of the owner:** (1) how the routing address reaches the iPhone build without being committed
  (the tile address's ruling, Forager-iOS -212, "Share it, keep address out of the repo", suggests the same CI-injected value, and
  its tripwire then needs an allowance); (2) the app key: the same key or one of its own (the survey notes the port map's question
  15 as not found answered), held as an iPhone CI secret; (3) the tripwire allowance for routing requests. All three are the owner's.

## 6. The size, and a split into moves that merge one by one

About 3,800 main lines (measured: 187 + 129 + 1,081 + 1,557 + 50 + 799), plus their common test copies, and edits in 43 `:app` files
and 106 test files that name these packages (measured, `git grep -l`), most of them only the `File`-to-path change. Proposed, each
its own branch, pre-build check, E1/E2/E3, plants, CI and merge, in this order (each depends on the one before):

1. **Routing's interfaces and failures** (about 400 lines): `domain/routing` (path string), `BRouterFailures`, `domain/routedata`,
   the BRouter parameters as shared constants. Plants: a route check that accepts a bad answer (fewer than two points). Smallest,
   and it fixes the seam's types for everything after.
2. **The next turn** (about 1,100): `domain/nextturn`. Plant: the next-turn rule off by one segment.
3. **The way back along trails** (about 1,600): `domain/wayhome`, `WayHomeWatch` on atomicfu. Plant: a joint to the trail taken from
   the wrong end (or the planner's choice).
4. **The route-area rules and the lower engine seam** (about 800 plus the adapter split): after the dependency questions of
   section 3.4 are answered. Plant: a route-area limit ignored.

Each of 1 to 3 is under 2,000 lines and needs no new dependency.

## 7. Tests (counted: `@Test` lines in `app/src/test`)

| Package | Test files | Tests | Robolectric | Plan |
|---|---|---|---|---|
| `domain/routing` | 1 | 2 | 0 | stay in `:app`; common copy |
| `domain/routedata` | 1 | 8 | 0 | stay; common copy (path strings) |
| `domain/nextturn` | 11 | 100 | 0 | stay; common copies of the pure ones (3 files read real `.rd5` data: stay only) |
| `domain/wayhome` | 15 | 108 | 0 | stay; common copies but for 2 that read files |
| `data/routedata` | 5 | 50 | 0 | stay; common copies of the rules only |
| `routing` | 24 | 109 | 2 | stay (Android's engine) |

CI runs no `:shared` test task; the common copies run where Forager-iOS runs them (`jvmTest` and `iosSimulatorArm64Test` of its
`:shared`), and locally on `:shared:jvmTest`. Positions in new common tests stay within 0.01 of 0,0 (the owner's convention).

## 8. Collisions with the journal's storage move (dispatch 2026-12-26-02, branch `shared-journal-storage`)

- **No file of theirs is in this move:** journal entries, finds, cartography entries and photos' records are not in the routing,
  next-turn, way-home or route-data packages, and nothing here touches `data/` or `domain/` files that belong to them (read).
- **Shared files both moves would edit:** `app/compose-stability-shared.conf` (each adds lines: a serialization point; the second
  to merge merges, keeping every line), possibly `shared/build.gradle.kts` (if either adds a dependency, e.g.
  `kotlinx.serialization` for move 4), and the test helpers of earlier moves if a fake changes. `AppContainer.kt` only if a
  constructor changes (not planned for moves 1 to 3).
- **One boundary to agree:** `domain/route` (trip routes) needs `PlannedTrip` and `PlannedTripRepository`. If the journal coder moves
  planned trips with the Records lists, `domain/route` should follow theirs, not precede it. This report does not move it.

## 9. Disclosures

**Confirmed (read or measured):** every file, line count, dependency and line cited, at 88cea1aa5; the iPhone's `:brouter` surface and
plan C1 at their commits; where the address and key come from (by name and line only). **Inferred:** that the path-string seam
changes nothing on Android (as the 2026-12-18 move showed for `RegionRouteData`); that `roundToLong` equals `Math.round` for every
value the log line sees; the line counts of the split. **Could not determine:** the iPhone's `route()` behaviour against Android's on
the same data (its differential tests are the port's); whether the owner wants one key for both apps. **Premises that were wrong or
incomplete:** the dispatch's list omits `domain/nextturn`, which its own plant names and the way home reads; its title's "trip routes"
(`domain/route`) cannot move until planned trips are shared. **Decided beyond scope:** none; proposed beyond the list: `domain/nextturn`
in, `domain/route`, `domain/wayto` and `domain/dropoff` out.

## 10. Move 1 as built, and the plant's prediction (written before it runs)

The planner's rulings (relayed): four merges in the order of section 6; `domain/nextturn` in; `domain/route`, `domain/wayto`
and `domain/dropoff` out; path strings, no new path type; the engine seam built in move 4; decision 1 in move 4's own note;
decision 2 to the owner; tests as proposed.

Commits on `shared-routing`, each pushed: `7417dcb7a` common test copies first, red before the move
(`:shared:compileTestKotlinJvm`, 97 `e:` lines, each an unresolved name still in `:app`); `c1c8c14b5` the renames alone (7
files, 0 insertions, 0 deletions); `32cb83cc1` the edits (33 files: the three interfaces and the two `Found` folders as path
strings, `BRouterFailures` public; `:app` converting at its edges in the three BRouter implementations, `RouteWaysAlong`,
`FindWayHomeUseCase`, `TrailJoins`, `FindWayToWaypointUseCase`, `WayToEnds`; 19 test call sites `.path`, 10 test fakes
overriding with the path and still recording `File`s); `7b65f1310` 15 lines in `app/compose-stability-shared.conf` (the moved
classes whose `$stable` read 0 at 88cea1aa5, measured with `javap`; the seven that read 8 are not listed).

**The plant, on `shared-routing-revert` (never to merge): a route check that accepts a bad answer.** `:shared`'s
`routeDataForPoint` takes the newest area with stored routes even when the point's square is one the build lacked
(`storedHere.firstOrNull()` in place of the missing-square check). Predicted red, and nothing else, no `e:` line:
- `:app` (CI, `testDebugUnitTest` and Street): `FindRouteDataForPointUseCaseTest` "a point whose square the build lacked is not
  found there, and says which square"; `FindWayHomeUseCaseTest` "routes whose build lacks the start's square mean no trail routes
  here". Two. Not affected: the two-point lookup (`routeDataForPoints`, its own check), so the route-plotting and way-to tests
  stay green.
- Locally, `:shared:jvmTest`: `FindRouteDataForPointCommonTest.aPointWhoseSquareTheBuildLackedIsNotFoundThereAndSaysWhichSquare`.

### Move 1: evidence

**Local, at `69bf6c475`:** `assembleDebug`, `:shared:compileCommonMainKotlinMetadata`, `:app:assembleDebugAndroidTest`, and the iOS
klib compiles (`:shared:compileTestKotlinIosSimulatorArm64`, `IosArm64`), no `e:` line; "Verified: credits/software.json covers all
194 modules ..." and "Verified: no test-only class or manifest entry in app-debug.apk"; `:shared:jvmTest` 114 of 114 (the 13 new
common cases among them). `testDebugUnitTest`: every base row as before except the same five font-2.0 evening route-card tests that
fail on this machine at 970abaac5 too (clock-dependent; they pass in CI; outside this move, not touched).

**CI, the head:** run 51887896692 on `shared-routing` at `69bf6c475`, **success on attempt 2**. On attempt 1 the build job
(160422235966) failed at configuration ("Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21'] ... was not found"), before
any compile or test: it had not run, so the failed jobs were rerun; every other job was green on attempt 1.
- **E1, held:** 7,889 rows, the same rows with the same outcomes as the base run 50794809064 at 88cea1aa5 (7,841 pass, 24 skipped,
  older-SDK 24); no row added or lost (this move adds only common tests). Street 7,859, as at the base, 0 failures.
- **E3, held:** `TrailRouter`, `TrailRoute`, `BRouterFailures`, `FindRouteDataForPointUseCase` and `FindRouteDataForPointsKt` are in
  `classes2.dex` beside `GeoDistance`; `BRouterTrailRouter` stays in an `:app` dex (`classes15.dex`); 27 dex files, as before.
- **`:app` bytecode** (clean compiles, 88cea1aa5 against the head): 38 classes gone (the moved ones), none added, 26 differing: the
  edited edges (`RouteWaysAlong`, `FindWayHomeUseCase`, `TrailJoins`, `FindWayToWaypointUseCase`, `WayToEnds`'s `StreetDropOffEnds`,
  the three BRouter classes and their inner classes), `PlotRouteUseCase` (the same calls with `String` in their descriptors), the
  version string (`AppUserAgent`, `AvailabilitySettingsUiKt`), and `WayToEnds$Settled$Route`, whose `$stable` was read from
  `TrailRoute.$stable` at run time (0) and is now known stable from the configuration: the same value.
- **Stored bytes and words:** unchanged (no write path, no text touched).

**E2, the plant: held exactly.** Run 51887899115 on `shared-routing-revert` at `64a845a7c`; attempt 1's build job failed at the same
configuration step and was rerun. Attempt 2: `testDebugUnitTest` "7865 tests completed, 2 failed" and Street "7835 tests completed, 2
failed", both exactly `FindRouteDataForPointUseCaseTest` "a point whose square the build lacked is not found there, and says which
square" and `FindWayHomeUseCaseTest` "routes whose build lacks the start's square mean no trail routes here"; no `e:` line. Locally the
predicted common red, `FindRouteDataForPointCommonTest.aPointWhoseSquareTheBuildLackedIsNotFoundThereAndSaysWhichSquare`, and only it.

**For Forager-iOS to pin:** commit **`69bf6c475`** (run 51887896692), `git rev-parse 69bf6c475:shared` =
**`3a9477816707b5be395f8ce67d41df2e55dd2486`**. Later commits change only `docs/`.

**What the iPhone gains from move 1 alone:** the routing interfaces its adapter will implement (`TrailRouter`, `TrailSnapper`,
`RouteWays`, `TrailEngine`, `TrailEngineSource`, with the folder as a path string), the result and failure types both apps report,
`BRouterFailures.classify` to name its `:brouter` engine's messages the way Android names the Java engine's, and the route-data lookup
for a point and for two points (`routeDataForPoint`, `routeDataForPoints`, `FindRouteDataForPointUseCase`) over its own offline areas'
`RegionRouteData`. Nothing it can run end to end yet: the way home and the next turn come in moves 2 and 3, the engine adapter in move 4.

## 11. Move 2 (next turn): pre-build check, stopped for a ruling

Branch `shared-routing-2` from `origin/pre-main` 98b0ffb3b (the merge of PR #544, move 1), in `Forager/work/fg-shared-routing-2`.

**Platform dependencies (read):** `java.io.File` in `HeldRouteTurns`, `RouteTurns`, `RouteTurnsLog`, `RouteTurnsReader`,
`RouteWaysAlong` (the route-data folder: the path-string seam of move 1); `Math.round` in `RouteTurnsLogLine` (to
`roundToLong()`, which is `Math.round` on the JVM); `kotlinx.coroutines` (already in `:shared`). Nothing new beyond section 3.

**What section 2 missed: `domain/nextturn` cannot move before `domain/wayhome`.** The dependency scan of section 2 resolved
imports against the whole move set, so it could not see that the order of section 6 splits a cycle. Read, code lines only (KDoc
references left out):
- `domain/nextturn` needs `domain/wayhome`: `WayHome` (`HeldRouteTurns`, `RouteTurns`, `RouteTurnsLog`, `RouteTurnsReader`),
  `WayHomeLine` and `WayHomeProgress` (`NextTurnAhead`, `RouteTurnsReader`; in `WayHomeProgress.kt`), `WayHomePartKind`
  (`RouteTurns`; in `WayHome.kt`), `aimFrom` (`NextTurnAhead`; in `WayHomeAhead.kt`), `WayHomeShown` (`NextTurnWayOf`; declared at
  `WayHomeWatch.kt:33`, and it holds `OffTrailState` from `WayHomeOffTrail.kt` and `RouteTurns`).
- `domain/wayhome` needs `domain/nextturn`: `WayHomeWatch` calls `RouteTurnsReader` and holds `RouteTurns`/`HeldRouteTurns`.
So moves 2 and 3 of section 6 cannot merge one at a time as written. Two ways, for the planner:
- **(a) One move for both** `domain/nextturn` and `domain/wayhome`: 23 files, about 2,640 lines. One plant per rule (the next-turn
  rule off by one segment; the way home's own).
- **(b) A different cut:** move 2 = `domain/nextturn` with the way-home types it needs: `WayHome.kt` (186; its
  `WayHomeResult.AlongTrails.routeData: File?` becomes the path), `WayHomeProgress.kt` (258), `WayHomeAhead.kt` (87),
  `WayHomeOffTrail.kt` (108), and `WayHomeShown` cut out of `WayHomeWatch.kt` into a file of its own (an edit, not a rename): about
  1,740 lines. Move 3 = the rest: `WayHomeWatch`, `FindWayHomeUseCase`, `TrailJoins`, `WayHomeHeights`, `WayHomeKeptPoints`, about
  900 lines. Both halves stay under 2,000.

**Collisions with the journal move's pieces B and C (finds and photos' records; entries):** none found. No file in
`domain/nextturn` or `domain/wayhome` names a journal entry, a find or a photo (read, `git grep`); the only shared file both
touch is `app/compose-stability-shared.conf`, where this move appends its own lines only.

Nothing else is built on this branch yet.

### Move 2, cut (b): stopped again after the renames, for a ruling

Built so far on `shared-routing-2`, each commit pushed: `4f8c00939` eleven common test copies first (red: 677 `e:` lines, all
names still in `:app`); `3e23c19d4` `WayHomeShown` cut out of `WayHomeWatch.kt` into its own file in `:app` (`:app` compiles);
`5f5fe4a8a` the renames alone (19 files, 0 insertions, 0 deletions). The renamed tree does not compile, as planned; the first
compile of the common code (`:shared:compileCommonMainKotlinMetadata`) shows what the edits must do, and three things that the
pre-build check did not list:
1. **`WayHomeHeights.kt` must move with this cut, not with move 3:** `WayHome.kt:64` needs `PartHeights`, and
   `WayHomeProgress.kt:39`, `:80`, `:170` need `LineHeights`, `lineHeightsOf` and `climbFrom`, all declared in
   `WayHomeHeights.kt` (185 lines). It needs only shared types (`GeoDistance`, `WayBackClimb`, `bankedClimb`, `TrackPoint`,
   `TrailRoute`) and has no platform call (read). Move 2 would then be about 1,925 lines and move 3 about 715.
2. **A monotonic clock:** `RouteTurns.kt:77`, `RouteTurnsLog.kt:32` and `RouteTurnsReader.kt:30` default a `nanoTime` parameter to
   `System::nanoTime`. Proposed: an `expect fun` whose JVM `actual` is `System.nanoTime()`, so Android calls the same thing.
3. **Two JVM-only calls in log and state text:** `Throwable.javaClass.simpleName` (`RouteTurns.kt:82`, `RouteTurnsLog.kt:53`,
   `RouteTurnsReader.kt:49`) and `Math.round(Double)` (`RouteTurnsLogLine.kt:79`). Kotlin's common forms are not the same in every
   case (`KClass.simpleName` is `null` for an anonymous class where `javaClass.simpleName` is `""`; `roundToLong()` throws on NaN
   where `Math.round` gives 0), so proposed: `expect`/`actual` with the JVM `actual`s calling exactly these, as move 1's Q2 ruling
   did for `Math.toRadians`. `LinkedHashMap.putIfAbsent` (`RouteWaysAlong.kt:42`) becomes `if (key !in map) map[key] = way`, the
   same for a map with no null values (its values are `RouteWay`, never null).

### Move 2 as built, and the plants' predictions (written before they run)

The planner's ruling ("Yes to both"): `WayHomeHeights.kt` moves here (`5d554db72`, renamed alone), and the three seams, each with
a JVM `actual` making exactly today's call (`827913708`):
- **Clock:** `domain/time/MonotonicClock.kt`, `expect fun monotonicNanos(): Long`; JVM `System.nanoTime()`, iOS a
  `TimeSource.Monotonic` mark taken once. Nothing of the journal move's wall clock is touched or repeated.
- **Class name:** `domain/ThrowableClassName.kt`, `expect fun Throwable.simpleClassName(): String`; JVM `javaClass.simpleName`,
  iOS `this::class.simpleName ?: ""`, whose comment says where it can differ (an anonymous class; a local or nested class's name).
- **Rounding:** `domain/JavaMathRound.kt`, `expect fun javaMathRound(x: Double): Long`; JVM `Math.round(x)`, iOS
  `javaMathRoundRule(x)`, Java's rule written out. **One difference from the ruling's wording:** the ruling said
  "floor(x + 0.5)". That is the JDK 6 rule, and it rounds 0.49999999999999994 up to 1, where today's JDK gives 0 (JDK-6430675).
  The rule as built takes the fraction exactly (`x - floor(x)`, which is exact below 2^52) and compares it with 0.5. NaN gives 0,
  and values past the `Long` range saturate. It matches every golden pair taken from the JDK (43, in
  `JavaMathRoundCommonTest`, printed by `JavaMathRoundGoldenGenerator.java.txt`), and `:app`'s `JavaMathRoundRuleTest` compares it
  with `Math.round` on about 8 million values: every tie to a million and both neighbours of each, the 2^52 to 2^64 edges, and
  two million random values.
- **Seam tests:** each seam has a common test (the golden pairs; a named throwable's name; the clock never going back), plus
  `:app` JUnit tests (`JavaMathRoundRuleTest`; `ThrowableClassNameJvmTest`, against `javaClass.simpleName` for named, nested and
  anonymous throwables).
- `putIfAbsent` is written out, with its comment. The moved code takes the route data folder as a path string, and `:app`
  converts it at four edges (`AppContainer` twice, `FindWayHomeUseCase`, `AvailabilityWaypointRoute`). The moved top-level
  declarations lose `internal`, because `:app` code (`WayHomeWatch`, `FindWayHomeUseCase`, `WayHomeOnCourse`) uses them.
- **`$stable`** (`66ac51fac`): 37 moved classes carry the field at 98b0ffb3b (javap on `:app`'s debug classes). 19 read 0, and
  `RouteJunction` read `JunctionJudgement`'s 0 at run time: those 20 are appended to `compose-stability-shared.conf`. Fifteen read
  8, and `NextTurnWay$AlongTrails` and `WayHomeShown` read `WayHomeLine`'s 8 at run time: those 17 are not listed. (The commit
  message says "the 18 that read 8": that is a slip for 15. The lines appended are right.)

**Plants, on `shared-routing-2-revert`, one commit each, each run alone against the whole local suite.**
1. **The next turn off by one segment:** in `nextTurn`, the distance is counted to the node one segment before the turn
   (`line.alongMeters[junction.node - 1]`), so every turn reads one node step (about 10 m) short. **Predicted to fail:** in
   `NextTurnAheadTest`, the four tests that check the distance exactly: `D1 - the distance counts from the needle's place...`,
   `D1 - the next of two turns...`, `E2 - on the way home's track back...`, `a fork ahead is the next turn, with its distance`.
   The same four in `NextTurnAheadCommonTest` (`:shared:jvmTest`). And `NextTurnSpaceShownTest`'s `a walk up the trail to a left
   at a crossroads...` (its figure is from the expected metres). **Predicted to pass:** `D1 - just past the turn's node...` (the
   distance there is clamped at 0 either way); the counting tests; `TrackRecordingNextTurnTest` (its bound is 80 m wide); and
   `AvailabilityViewModelWaypointNextTurnTest` (it compares two readings, and both move by the same amount). So 9 failures in all.
2. **The way home measured from the wrong end:** in `placeOnWayHome`, `remaining` uses `line.alongMeters[figureIndex]` in place of
   `line.totalMeters - line.alongMeters[figureIndex]`. The distance home is then the distance walked so far. **Predicted to fail:**
   tests in `WayHomeProgressTest` and `WayHomeProgressCommonTest`, `WayHomeAheadTest` and `WayHomeAheadCommonTest`,
   `WayHomeWatchTest` and `ReturnWatchWayHomeTest` (each asserts `remainingMeters`), and probably others in `:app` that read the
   distance home (the return readout, the walking time). I give no count; the classes above are the prediction.
1b. **(Added: a gap the plant above made me suspect.)** In `nextTurn`, a turn is skipped when its node is at or before the
   walker's place (`junction.node <= place.index` in place of `<`), so a turn vanishes when the place reaches its node rather
   than passes it. D1 rules that out ("it never passes early"). **Predicted: no test fails.** The place is the earliest node
   within 25 m. The tests' fixes are on 10 m steps, so the place lands on a turn's node only for a fix about 25 m past the node,
   and `D1 - a turn is passed only when...` steps from 20 m past to 30 m past.

### Move 2: evidence

**One fix after the predictions:** the full local suite found `RouteTurnsHeldOnBRouterTest` "H4 - the way home's result carries
its route data" failing: `assertEquals(File, String)` compiled, but could never pass once the result carried a path string.
`5e06a6c5b` compares `data.path` (same folder, same check). The other `assertEquals` on `routeData` in `:app`'s tests were read:
each compares a fake's recorded `File`, or a type that did not move. Main code cannot have this slip: Kotlin refuses `==` between
`File` and `String`. The plants' branch merged this fix before any plant ran in CI.

**Local, at `5e06a6c5b`:** `assembleDebug`, `:shared:compileCommonMainKotlinMetadata`, `:app:assembleDebugAndroidTest`, and the iOS
klib compiles (`:shared:compileTestKotlinIosSimulatorArm64`, `IosArm64`): no `e:` line. "Verified: credits/software.json covers
all 194 modules ..." and "Verified: no test-only class or manifest entry in app-debug.apk". `:shared:jvmTest` 253 of 253 (the
eleven next-turn and way-home copies and the three seam tests among them). `testDebugUnitTest` 7,875: every row passes except the
same five font-2.0 evening route-card tests that fail on this machine at the base too (clock-dependent; they pass in CI; outside
this move, not touched). `testDebugUnitTestOlderSdks` 24 of 24.

**CI, the head:** run 51905871829 on `shared-routing-2` at `5e06a6c5b`, **success on attempt 1**, every job.
- **E1, held:** 7,899 rows against 7,894 in the base run 51903048218 (pre-main's push run at 98b0ffb3b). No row is lost or
  changes outcome. The five added are the `:app` seam tests (`JavaMathRoundRuleTest` 4, `ThrowableClassNameJvmTest` 1), all
  passing. CI does not run `:shared:jvmTest`, which is why the rounding comparison is in `:app`.
- **E3, held:** `NextTurnAheadKt`, `RouteTurns`, `WayHomeLine` and `WayHomeHeightsKt` are now in `classes2.dex` beside
  `GeoDistance` (at the base they were in `:app`'s `classes14.dex` and `classes10.dex`), with `MonotonicClock_jvmKt`,
  `JavaMathRound_jvmKt` and `ThrowableClassName_jvmKt`. `WayHomeWatch` and `FindWayHomeUseCase` stay in `classes10.dex`. 27 dex
  files, as before.
- **`:app` bytecode** (clean compiles, 98b0ffb3b against the head): 88 classes gone (the moved ones), none added, and 7 differing.
  Those are the four edges' `File.getPath()` calls (`AppContainer` twice, `FindWayHomeUseCase`,
  `AvailabilityWaypointRoute$Following`), and `WayHomeWatch` (`getRouteData` now returns `String`). Also `ShownTrail`, whose
  `$stable` was `WayHomePlace.$stable | WayHomeLine.$stable` (8 | 8) at run time and is now the constant 8: the same value. And
  the version string (`AppUserAgent`, `AvailabilitySettingsUiKt`).
- **Stored bytes and words:** unchanged (no write path or text touched; the log line's rounding is `Math.round` on Android).

**The plants against their predictions:**
1. **Off by one segment (distance): held exactly.** Locally (at `95d7b10a0`): `NextTurnAheadCommonTest`, the four predicted, and
   only those (253 run, 4 failed). In `:app`, the four predicted in `NextTurnAheadTest` and the one in `NextTurnSpaceShownTest`,
   plus only the five known local ones. CI: run 51914548189 at `1f6ead143` (the same plant, committed again after 1b), attempt 1: `testDebugUnitTest` "7875 tests
   completed, 5 failed" and Street "7845 tests completed, 5 failed". In both jobs those are exactly the five predicted `:app` tests.
   No `e:` line.
2. **Way home from the wrong end: the classes held, but one predicted class did not fail.** CI run 51905893911 at `11042cfc2`,
   attempt 1: `testDebugUnitTest` "7875 tests completed, 24 failed" and Street "7845 tests completed, 24 failed", the same 24 in
   both jobs. They are `WayHomeProgressTest` 16, `WayHomeWatchTest` 2, `WayHomeAheadTest` 1, and three that my "probably others"
   covered without naming them: `AvailabilityViewModelWaypointRouteTest` 3, `AvailabilityScreenWaypointRouteTest` 1,
   `TrackRecordingWayHomeTest` 1. Locally, the same 24, plus `WayHomeProgressCommonTest` 16 and `WayHomeAheadCommonTest` 1 in
   `:shared:jvmTest`. **Missed:** `ReturnWatchWayHomeTest` stayed green. It builds a `WayHomePlace` directly and never calls
   `placeOnWayHome`. I named it from a search for `remainingMeters` without reading it: a wrong prediction, not a gap in its
   tests. (The first local try ran out of memory in the Kotlin compiler while another session's build ran beside it; the second
   ran clean.)
3. **1b, a turn dropped once the place reaches its node: survived, as predicted, and that is a gap.** Locally (at `70656d822`):
   `:shared:jvmTest` 253 of 253, `testDebugUnitTest` only the five known local ones. CI run 51910856110: the Street job ran every
   unit test and passed. The build job's unit tests failed twice before running any test, both times with "Could not download
   nativeruntime-dist-compat-1.0.18.jar" from Maven Central (lint failed the same way on attempt 1 and passed on attempt 2). It
   was not run a third time (the two-attempts rule). No test places the walker exactly on a turn's node, so a rule that drops the
   turn there one segment early, against D1's "it never passes early", is not caught. This is reported, not repaired here.

**For Forager-iOS to pin:** commit **`5e06a6c5b`** (run 51905871829), `git rev-parse 5e06a6c5b:shared` =
**`a2f7bcdfee5cc52f03ef5e721c20d289edc18688`**. Later commits change only `docs/`.

**What the iPhone gains from move 2:** the next-turn rules whole: the turn and fork judgement, the paths counted before a turn,
the arrow, the words and the spoken text, and the junctions read along a found route (`routeTurnsFor`, `RouteWaysTurnsReader`,
`HeldRouteTurns`, and the next-turn log with its line), over its own `RouteWays`. And the way home's line and place: `WayHome`,
`WayHomeLine`, `placeOnWayHome`, with the never-short figure, the start and hairpin rules, the ahead runs, off-trail, and the
climbing allowance's heights. Each is as Android computes it, with the clock, the class name and the rounding as seams. Still in
`:app`: the watch that runs it (`WayHomeWatch`), finding the way home (`FindWayHomeUseCase`, `TrailJoins`) and the kept points
(move 3), and the engine adapter (move 4).

## 12. Move 3 (the way back along trails)

### The on-node test, and plant 1b again (prediction written before it runs)

By the owner's word ("Add the test with move 3"), commit `f9928057a` adds the test that plant 1b showed missing.
`NextTurnAheadTest` "D1 - with the walker's place exactly on the turn's node, the turn is still the next turn" is in `:app`, so
it runs in CI, and the same test is in `NextTurnAheadCommonTest` (`:shared:jvmTest`, which CI does not run). D1's walk, then a
fix 24 m past the turn's node and 26 m from the node before it: the earliest node within 25 m is the turn's own, and the test
asserts that first. It passes on today's code (20 of 20 in each class), so today's behaviour is what D1 says.

**Plant 1b again**, on `shared-routing-3-revert`: `junction.node <= place.index` in place of `<` in `nextTurn`. **Predicted to
fail:** exactly the new test, in `NextTurnAheadTest` and in `NextTurnAheadCommonTest`; nothing else (in move 2 this plant failed
no test).

**Plant 1b against the new test: held exactly.** Plant at `579fbfb8f` on `shared-routing-3-revert`.
- **Locally:** `:shared:jvmTest` "308 tests completed, 1 failed", the new common test. `testDebugUnitTest` "7885 tests completed,
  6 failed": the new `NextTurnAheadTest` test and the five known clock-dependent local ones.
- **The failing assert:** in both copies, "a turn, not NoTurnLeft". The assert before it, that the place is exactly on the turn's
  node, passed.
- **CI run 51930866629:** the Street job "7855 tests completed, 1 failed", the new test (on attempt 1, and again on attempt 2, as
  `--failed` reran it). The build job ran no test on attempt 1: Maven Central refused `nativeruntime-dist-compat-1.0.18.jar`, as in
  move 2. On attempt 2 it gave "7885 tests completed, 1 failed", the new test. No other row failed.

### Move 3: pre-build read (at 8dd595bac), stopped for one ruling

**What would move:** `FindWayHomeUseCase.kt` (240 lines), `WayHomeWatch.kt` (303), `TrailJoins.kt` (99) and `WayHomeKeptPoints.kt`
(75), from `app/.../domain/wayhome` to `shared/src/commonMain/.../domain/wayhome`: 717 lines. Every name they import is already
in `:shared`, except `java.io.File`. That covers `ErrorLog`, `FixProvider`, the hop and fix-gate constants, `OfflineMapRepository`,
`barometricTrackHeightsOrNull`, `joinedTrackRoute`, `excludeNetworkProviderFixes`, the routing interfaces, and `routedata`'s
`routeDataForPoint`, `routeAreaFor`, `contains` and `needsAppUpdate`. No Android type. Nothing of the journal's pieces: no
entry, find or photo type, and no `data/` file. Nothing of move 4: no `data/routedata` (the route-area rules) and no engine call.
`routing/WayHomeRouting.kt`, the BRouter side, stays in `:app` and keeps calling `FindWayHomeUseCase`, which is allowed in that
direction. `TrailJoins` and `WayHomeKeptPoints` are `internal` and used only by the two moving with them, so they can stay
`internal`.

**Platform calls, with file and line:**
1. **`java.io.File`:** `TrailJoins.kt:11`, `:79` (and `:85`'s `routeData.path`); `FindWayHomeUseCase.kt:25`, `:64` (the
   `trailRouteFound` callback), `:146` (`File(data.folder)`), `:176` (`Routes.On.folder`). By the standing ruling these become path
   strings. The one edge is `WayHomeRouting.kt:54`, which hands its `(WayHome, File)` callback in: it wraps it,
   `{ w, d -> trailRouteFound(w, File(d)) }`. Nothing new to rule.
2. **`synchronized(lock)`** with `private val lock = Any()`: `WayHomeWatch.kt:86`, and `:109`, `:118`, `:124`, `:131`, `:140`,
   `:145`, `:213`, `:244`, `:263`. Proposed: atomicfu's `SynchronizedObject` and `kotlinx.atomicfu.locks.synchronized`, as
   `ReturnWatch` already does by the owner's ruling (RECORD -2267: "atomicfu lock (Recommended)"). Read on the JVM:
   `ReturnWatch.class` has 8 `monitorenter` and no atomicfu call left, so Android keeps the same monitors. I take this as already
   ruled unless you say otherwise.
3. **`failure.javaClass.simpleName`**, `FindWayHomeUseCase.kt:225`, the log reason "<step> failed: DataMissing" and so on.
   `failure` is a `TrailRouteFailure`: a sealed interface of five named data classes, **not a `Throwable`**. So move 2's seam
   `Throwable.simpleClassName()` does not take it. **This needs your ruling.** Options:
   - (a) Widen move 2's seam to `expect fun Any.simpleClassName(): String`. The JVM actual stays `javaClass.simpleName` and the iOS
     actual `this::class.simpleName ?: ""`. Its callers do not change, and Android's text is the same by construction.
     *Recommended.*
   - (b) A second seam for this one type.
   - (c) Common `failure::class.simpleName`. On the JVM it gives the same five names, but not by construction.

**Collisions:** none with the journal pieces D (`shared-journal-day`), E (`shared-journal-report`) or F. The only file shared
with them is `app/compose-stability-shared.conf`, append only.

**Tests:** 13 test classes and `WayHomeFakes.kt` stay in `:app`. The common copies would be of the pure ones:
- `FindWayHomeUseCaseTest`, `FindWayHomeCapTest`, `FindWayHomeShortWalkTest`, `WayHomeClimbTest`, `WayHomeJointClimbTest` and
  `WayHomeTrailHeightsTest` import nothing JVM-only.
- The four `WayHomeWatch*Test` classes use `kotlinx.coroutines.test`, which `:shared`'s `commonTest` already has
  (`shared/build.gradle.kts:64`), so they get common copies too. `WayHomeWatchTurnsTest`'s `File` becomes a path string in the
  copy.
- Positions within 0.01 of 0,0, as before.

Nothing of move 3's cut is built yet. The on-node test and the plant above are built.
