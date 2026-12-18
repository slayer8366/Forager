# The offline maps' logic into `:shared`: pre-build report (dispatch 2026-12-18-01)

Dispatch: `prompts/preserved/2026-12-18-01-offline-maps-shared.md` on `records-after-173` (13c5b8dd1), read from the file
itself; its rules are those of dispatch 2026-12-03-01, "## Rules", read the same way. Intent RECORD -2327 (read on
`records-after-173`). Read as well: `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` at `origin/pre-main`; the iPhone
planner's pre-build reading `notes/ios-prebuild/2026-12-17-offline-maps.md` on the rig (read, not copied) and its sequel
`2026-12-18-offline-region-id.md` (sections 1 and 2 read); the GPX (`2026-12-07-shared-gpx-delete.md`), leaves
(`2026-12-03-shared-leaves.md`, section 3.1) and MGRS (`2026-12-06-shared-mgrs.md`, sections 13 to 15) reports, for the
practice this piece follows.

The owner's words, as the dispatch quotes them: "Use a placeholder for now and keep going"; **"Map tiles only
(Recommended)"**; and on area ids, "Read it carefully (Recommended)" (`offline_regions.id` keeps MapLibre's own region id on
both phones). The sentence "Nothing about them moves in this piece" (trail routes, the drop-off copy, the detail check) is
the dispatch's, the planner's reading.

Marks: (read) opened at the commit named; (measured) run by me today, how given; (inferred) my reasoning.

**Outcome of this report: stopped before anything moves.** One premise does not hold as written (section 3): the
repository interface, its summary and the reconciliation each carry trail-route and drop-off types, one of them holding a
`java.io.File`, so they cannot move without either moving part of what the dispatch keeps out or changing their shape in
`:app`. That choice goes back to the planner. Two smaller points also need an answer before building (section 9). Nothing
is staged, moved or renamed on this branch; this file is its only commit.

## 1. Base and branch

- `origin/pre-main` is `ac0f1843c` (read, `git rev-parse` after `git fetch`), the merge of PR #540. The dispatch asks for
  ac0f1843c or later.
- Branch `shared-offline-maps` cut from it in its own worktree (`Forager/work/fg-offline-shared`); this report is its first
  commit.

## 2. The files (read at ac0f1843c; paths under `app/src/main/java/com/zynergylabs/forager/app/`)

| File | Lines | Platform dependencies | Types it needs that are not in `:shared` |
|---|---|---|---|
| `domain/OfflineMapRepository.kt` | 294 | none in code; `UnsupportedOperationException` and `Result` are in Kotlin's common library. One KDoc line, `:176`, holds the tile server's address | `RegionRouteData` (`:6`, `:100`, summary `:281`), `DropOffMapPass` (`:3`, `:109`), `RegionDropOffMap` (`:4`, summary `:288`) |
| `domain/EstimateOfflineTileCount.kt` | 69 | none of its own | `SlippyMapTile` (`:58`-`:61`), not named in the dispatch |
| `domain/SlippyMapTile.kt` (needed by the above) | 47 | `Math.toRadians` (`:38`); `internal object` | none; a second caller stays in `:app` (`domain/OfflineTileMembership.kt`) |
| `domain/OfflineTileBudget.kt` | 23 | none | `OfflineRegionSummary` (an extension on it, `:20`, `:23`) |
| `domain/OfflineRegionStaleness.kt` | 27 | `java.util.concurrent.TimeUnit` (`:3`, `:19`) | none |
| `domain/DownloadPause.kt` | 83 | none (one KDoc link to `TILE_RETRY_HOLD_LIMIT_MS`, `:79`, which stays in `:app`) | none |
| `domain/routedata/RegionRouteData.kt` (`routeAreaFor`, `:172`) | 193 | the file: `java.io.File` (`:7`, `Stored.folder` `:51`), `Math.floorDiv` (`:180`-`:181`). `routeAreaFor` itself: none | none for `routeAreaFor` (`GeoDistance`, `LatLng`, `Region`, `GeoBoundingBox` are in `:shared`) |
| `map/MapLibreOfflineRegionMetadata.kt` | 108 | `java.util.Properties`, `java.io.ByteArrayOutputStream` (`:4`-`:5`, `:39`-`:41`, `:66`); every declaration `internal` | none |
| `map/OfflineRegionReconciliation.kt` | 219 | `java.io.IOException` (`:132`, `:146`, `:200`); every declaration `internal` | `RegionRouteFolders` (`:6`, `:39`), `RegionDropOffMaps`, `NoRegionDropOffMaps` (`:4`-`:5`, `:44`), `OfflineRegionSummary` |

Already in `:shared` (read, `find shared`): `Region`, `LatLng`, `GeoBoundingBox`, `GeoDistance`, `OfflineRegionEntity`,
`OfflineRegionDao`, the migrations, `CurrentTimeProvider`, `JavaNumberText`. The dispatch's "The `offline_regions` table and
its migrations are already in `:shared`" holds.

Callers (read, `git grep -l` in `app/src/main`): `estimateServedOfflineTileCount` 6 files, `budgetTileCount` 4,
`isOfflineRegionStale` 6, `DownloadPause` 4, `routeAreaFor` 11, `readRegionMetadata` 2, `reconcileOfflineRegions` 2
(`MapLibreOfflineMapRepository.kt` and the file itself). Every one is reachable from production code through
`MapLibreOfflineMapRepository` or the offline-maps ViewModel collaborators (inferred from the file names; not traced call
by call yet).

Modular-code answers: nothing touched is over 400 lines except `MapLibreOfflineMapRepository.kt` (511), which this piece
edits in imports and visibility only, if at all (packages are kept, section 4); nothing crosses 800; no composition,
Back or effect order is touched.

## 3. The premise that does not hold: the interface, its summary and the reconciliation carry routes and the drop-off copy

The dispatch lists "the interface and its summary type" and `map/OfflineRegionReconciliation.kt` to move, and says nothing
about trail routes, the drop-off copy or the detail check moves (the owner's "Map tiles only (Recommended)" for the first
release). Read at ac0f1843c, the three are not separable from those:

- `OfflineRegionSummary.routeData: RegionRouteData` (`OfflineMapRepository.kt:281`). `RegionRouteData.Stored.folder` is a
  `java.io.File` (`domain/routedata/RegionRouteData.kt:51`), so `RegionRouteData` cannot compile in common code as it is.
- `OfflineRegionSummary.dropOffMap: RegionDropOffMap` (`:288`) and `OfflineMapRepository.fetchDropOffMap(): Result<DropOffMapPass>`
  (`:109`); both types are plain Kotlin (`domain/mapdata/DropOffMap.kt:18`, `:33`), but they are the drop-off copy.
- `fetchRoutes(): Result<RegionRouteData>` (`:100`).
- `reconcileOfflineRegions` takes `routes: RegionRouteFolders` and `dropOffMaps: RegionDropOffMaps` (`:39`, `:44`), adds
  their sizes into each summary (`:113`) and clears their orphans (`:124`-`:125`); its two delete helpers catch
  `java.io.IOException` (`:132`, `:146`).

The ways through, none chosen (each keeps Android's behaviour and stored bytes; they differ in what moves and how much of
`:app` changes shape):

- **(a) Move the route and drop-off types too, as types only.** `RegionDropOffMap`, `DropOffMapPass`, `RouteDataMissingReason`
  and `RegionRouteData` go to `:shared`; `Stored.folder: File` becomes a path string (or a type parameter), which edits every
  reader of `.folder` in `:app` (`TrailRouter` among them, not counted yet). `RegionRouteFolders` and `RegionDropOffMaps`
  (interfaces only) follow so reconciliation can move whole. The iPhone would compile types it never fills. This moves
  "something about" routes and the drop-off copy, against the dispatch's sentence.
- **(b) Split the summary and the interface.** A common tiles-only `OfflineMapRepository` and `OfflineRegionSummary` (no
  `routeData`, `dropOffMap`, `fetchRoutes`, `fetchDropOffMap`); `:app` keeps an Android interface extending it and a summary
  that wraps or extends the common one. Every `:app` reader of `summary.routeData` / `.dropOffMap` changes (the offline-maps
  UI and ViewModel files; not counted yet). Reconciliation splits the same way: a common core that decides and rebuilds rows,
  and `:app`'s wrapper that adds route and drop-off sizes and clears their orphans. The largest change to `:app`'s code shape.
- **(c) Move only what is tiles-only and pure, and leave the interface, the summary and the reconciliation's orchestration in
  `:app` for now.** Common: the estimate (with `SlippyMapTile`), the constants (`TILE_COUNT_LIMIT`, `MIN_ZOOM`, `MAX_ZOOM`,
  `SERVED_MAX_ZOOM`, `MAX_RADIUS_KM`, `clampRadiusKm`, as a common object that `OfflineMapRepository`'s companion forwards to
  or replaces), staleness, the pause rule, `routeAreaFor`, the metadata, `LiveRegion`, `incompleteRegionDecision`,
  `roomRowIdsMissingFromRead`. The budget moves as `budgetTileCount(region, isDownloaded)` with `:app`'s two extensions kept
  as one-line forwards. The iPhone writes its own tiles-only repository and loop over the common decisions. Smallest change
  to `:app`; the iPhone shares less (its list loop is written twice).

Which of these, or another, is the planner's call. Sections 4 to 8 are written so they hold for any of them; where they
differ it says so.

## 4. How each platform dependency is left behind (the proposal)

Packages are kept (`com.zynergylabs.forager.app.domain`, `.domain.routedata`, `.map`) as every earlier move kept them, so no
caller's imports change. Each file moves by `git mv` alone in one commit, and its edits follow in a separate commit.

1. **`SlippyMapTile.kt` joins the piece** (not named in the dispatch). `Math.toRadians` (`:38`) becomes the private
   `degrees * DEGREES_TO_RADIANS` with the JDK's literal `0.017453292519943295`, as `GeoDistance` did
   (`2026-12-03-shared-leaves.md`, section 3.1). On the JVM it is the same result to the bit (the leaves piece measured
   it for `GeoDistance`: 1,010,000 calls equal, a control red). **On a phone it could not be determined**, as for
   `GeoDistance`: if a device's libcore computes `toRadians` as `angdeg / 180.0 * PI`, its result today differs in the last
   bit in about a quarter of inputs, and here a last-bit change inside `floor()` could move a tile row at an exact tile edge.
   See Q2. `internal` becomes public, since `OfflineTileMembership.kt` stays in `:app` and calls it.
2. **`OfflineRegionStaleness.kt`:** `TimeUnit.DAYS.toMillis(thresholdDays.toLong())` becomes
   `thresholdDays.toLong() * 86_400_000L`. `TimeUnit.toMillis` differs from a multiplication only when it saturates on
   overflow; an `Int` of days times 86,400,000 is at most about 1.86 x 10^17, below `Long.MAX_VALUE` (inferred, arithmetic),
   so the two are equal for every `Int`, negative ones included. A test over the `Int` edges and a sample shows it.
3. **`DownloadPause.kt`:** `git mv`; the one KDoc link to `TILE_RETRY_HOLD_LIMIT_MS` put in backticks.
4. **`routeAreaFor`:** cut out of `RegionRouteData.kt` into a new `shared/.../domain/routedata/RouteArea.kt` (same package,
   one function and its KDoc). Its JVM facade class changes from `RegionRouteDataKt` to `RouteAreaKt`; Kotlin callers
   recompile to it (E3 lists it). Nothing else of `RegionRouteData.kt` moves.
5. **`EstimateOfflineTileCount.kt`, `OfflineTileBudget.kt`:** `git mv`, no code edit (under (b) or (c) the budget's
   receiver changes as section 3 says).
6. **`OfflineMapRepository.kt`** (under (a) or (b)): its `:176` KDoc line names the tile server. So that no commit ever
   puts the address under `shared/`, the sentence holding it is moved first, in its own `:app`-only commit, into a comment in
   `map/OfflineStyle.kt` (which already holds the address, `:18`), and the moved KDoc keeps only "the deployed worker's
   TileJSON `maxzoom`". The rename follows. Every file under `shared/` is checked for `://` before each commit (today: only
   `:176` in all nine files above, measured with `grep -c '://'`).
7. **The metadata:** section 5.
8. **Reconciliation** (whichever part moves): `internal` becomes public; the `IOException` helpers stay in `:app`
   (they belong to routes and the drop-off copy); `regionListOrFailure` stays in `:app` (it throws `java.io.IOException`
   for `MapLibreOfflineMapRepository`).
9. **`app/compose-stability-shared.conf`:** each moved class whose `$stable` reads 0 in `:app`'s debug classes today gets a
   line; none that reads otherwise. To be measured with `javap -c` at the base before the edits commit (not measured yet).
   `DownloadPause` holds `var`s and will not qualify (inferred).

## 5. The metadata encoding

**What Android writes today** (read, `map/MapLibreOfflineRegionMetadata.kt:36`-`:43`): `java.util.Properties` with seven
keys, `Properties.store(out, null)`, written twice per download (`MapLibreOfflineMapRepository.kt:158`, the placeholder with
`downloadedAtEpochMillis = 0`, and `:187` at completion). It is read back only by the reconciliation (`:66`), to rebuild a
lost Room row or to decide whether an incomplete region ever finished.

**What those bytes are** (measured, a scratch Java program on the rig's JDK, Temurin 21.0.13, not committed):
- a first line `#` + `new Date().toString()` (`#Thu Dec 17 22:10:55 PST 2026`): the time of writing and the phone's zone, so
  **no two writes are byte-equal**, and "the same bytes as today" can only mean "the same encoder";
- on JDK 21 the keys come out **sorted** (`downloadedAtEpochMillis`, `region.lat`, ...). JDK 18 changed `store` to sort;
  earlier JDKs, and so very likely the libcore of the Android versions phones run, write in hash-table order (inferred; not
  measured on ART yet). **So golden inputs made by the JVM test run are not what phones wrote**, and the goldens must also
  be made on ART (below);
- non-ASCII as `\uXXXX` (upper-case hex, surrogate pairs as two escapes), `\ ` for a leading space, `\=`, `\:`, `\#`, `\!`,
  `\\`, `\t`, `\n`; Latin-1 bytes; `\n` line ends (`System.lineSeparator()`; inferred the same on Android).
- numbers: `Double.toString` for lat, lng and the zooms; `Int`/`Long` text for the radius and the time. Lat and lng print
  the same on JDK 21 and every ART image the GPX piece measured, for coordinates (`2026-12-07-shared-gpx-delete.md`,
  section 4.1); the reader parses either way, so the printer does not matter for reading.

**The plan** (one shape, whichever of section 3 is chosen):
- **Android keeps writing with `java.util.Properties`, the same code**, so its bytes are the same by construction: `toBytes()`
  stays in `:app` (or in `shared/src/jvmMain`, unchanged text), not rewritten in common code.
- **Common code gets the data class `RegionMetadata`, `RegionMetadataRead` and the reader `readRegionMetadata`**, written from
  the specification of `Properties.load(InputStream)` (Latin-1 bytes; `\n`, `\r`, `\r\n` line ends; `#` and `!` comments;
  leading blanks; `=`, `:` or blanks as the separator; continuation lines by an odd count of trailing backslashes; `\t`,
  `\n`, `\r`, `\f`, `\uXXXX` in either case, any other `\c` as `c`; a malformed `\u` refused with the JDK's message, so the
  "not a properties file (...)" log line is the same text; a later duplicate key wins). Android reads through it. Numbers
  parse with Kotlin's `toDouble()`/`toInt()`/`toLong()` as today: on the JVM and ART those are the same calls the code makes
  now.
- **The iPhone's writer** is a common `RegionMetadata.encode()` that writes JDK 21's form with no date line, keys sorted,
  numbers by `JavaNumberText`. `java.util.Properties.load` reads it to the same metadata (a test in `:app` shows it). An
  iPhone pack never reaches an Android phone (MapLibre's store is excluded from every backup,
  `res/xml/data_extraction_rules.xml:11`-`:22`, read), so this is for symmetry, not a contract.

**Golden inputs** (from today's encoder at ac0f1843c, synthetic values only, no pair a real place):
- the encoder, unchanged, run (i) on the JVM in a test of `:app`, and (ii) on ART in the five emulator images on the rig
  (API 26, 30, 33, 35, AOSP; API 37.2, Play image; `Sdk/system-images`, read) through a `--release 8` class dexed with D8 and
  run with `dalvikvm`, as the GPX piece measured printing. Each output is committed as hex in
  `app/src/test/resources/fixtures/offline-metadata-golden/*.tsv`, one row per input, with the image it came from;
- inputs: names empty, plain, every escaped character, leading and trailing spaces, Latin-1, BMP, an astral character,
  control characters, a long one; lat and lng from `0.0`, `-0.0`, the extremes, the exponent forms (`1.0E-4`), long decimals,
  each paired with `0.0`; radius 1 to 24 and the clamp's outside values; zooms 10.0 and 15.0 and fractional ones;
  `downloadedAtEpochMillis` 0 (the placeholder the reconciliation keys on), typical, negative, `Long.MAX_VALUE`;
- the test: every golden row read by the common reader equals what `java.util.Properties.load` plus today's parsing gives,
  field by field and as `Parsed`/`Unreadable` with the same reason; a fuzz set (key order shuffled, CRLF, continuations,
  `!` comments, `:` and blank separators, lower-case `\u`, malformed `\u`, duplicate keys, bytes 0x80 to 0xFF, truncations
  at every byte) compared the same way; and a common test in `commonTest` reading the same goldens, for the iPhone.

## 6. Tests

`.github/workflows/ci.yml` runs no `:shared` test task (read: no `jvmTest`/`allTests` in any workflow), and its counts are
read from `app/` (`shared/build.gradle.kts` header). So **no Android test leaves `:app`**: each stays by name, and E1 compares
the same rows. Common copies go to `shared/src/commonTest` (JUnit's `assert*` as `kotlin.test`, `runBlocking` as `runTest`,
`String(bytes)` as `decodeToString()`), for the iPhone's build to run:

| `:app` test (read, `@Test` count) | Common copy |
|---|---|
| `domain/EstimateOfflineTileCountTest` 7 | yes |
| `domain/OfflineMapRadiusBudgetGuardTest` 4 | yes (pure `kotlin.math`) |
| `domain/OfflineTileBudgetTest` 3 | yes, in the form the chosen option gives the budget |
| `domain/OfflineTileBudgetDropOffMapTest` 2 | no (drop-off copy) |
| `domain/OfflineRegionStalenessTest` 5 | yes, without `TimeUnit` |
| `domain/DownloadPauseTest` 5 | yes |
| `map/MapLibreOfflineRegionMetadataTest` 7 | yes, plus the golden test |
| `map/OfflineRegionReconciliationTest` 17 | under (a): yes; under (b)/(c): the cases on the common decisions only |
| `map/OfflineRegionReconciliationRoutesTest` 7, `...DropOffMapTest` 4 | no |
| every Robolectric and UI test of offline maps | no (stay as they are) |

New in `:app`: the golden and fuzz test (section 5), the staleness equality test, and, for `SlippyMapTile`, a comparison of
the common `y` against `Math.toRadians` over a large sample on the JVM (as the leaves piece did).

Whether CI should run `:shared:jvmTest` is outside this piece's files (the CI configuration is a serialization point); not
proposed here.

## 7. Planted controls (on `shared-offline-maps-revert`, one commit, never merged)

- **P1, the estimate off by one zoom:** in `estimateOfflineTileCount`, the loop starts at `ceil(minZoom).toInt() + 1`. Expected
  red: `EstimateOfflineTileCountTest` and `OfflineMapRadiusBudgetGuardTest` cases that pin counts, and the `:app` tests that
  show "~N tiles" (`OfflineDownloadConfirmationTest`, cases in `AvailabilityViewModelOfflineMapsTest`, `TrailMapDetailCapGuardTest`
  if it pins a count); the exact list by name is written before the plant runs, after reading each case.
- **P2, reconciliation deleting a download in progress:** the `inFlightIds` check in `incompleteRegionDecision` removed.
  Expected red: the in-flight cases of `OfflineRegionReconciliationTest` (named before running).
- **P3, the metadata reader dropping a key:** the common reader skips `region.radiusKm` (or the last key of a blob with no
  final line end; one of the two, named before running). Expected red: the golden test's rows, the round-trip cases of
  `MapLibreOfflineRegionMetadataTest`, and the reconciliation's rebuild-from-metadata cases.

Each plant's reds read from the JUnit XML only after the build log shows no `e:` line, and the forward change restored from a
saved copy and checked by `sha256sum` (CLAUDE.md, Testing).

## 8. Checks after building (predictions are written in the as-built section before the head run)

E1 (every baseline row present with the same outcome, the additions named), E2 (section 7), E3 (the moved classes leave
`:app`'s dex for `:shared`'s; `RouteAreaKt` added, `RegionRouteDataKt` keeps the rest), `verifyCreditsCoverEveryDependency`
and `verifyNothingTestOnlyReachesTheApk` print "Verified", `:shared:compileCommonMainKotlinMetadata` and
`:app:assembleDebugAndroidTest` green, `$stable` lines as section 4.9, CI green on `workflow_dispatch`, and the head's
`git rev-parse <commit>:shared` for the iPhone's pin. Gradle locally with `--no-daemon --max-workers=8`, JDK
`~/Zynergy/Labs/Android/jdk`.

## 9. Questions for the planner

- **Q1 (stops the piece):** section 3, (a), (b), (c) or another.
- **Q2:** `SlippyMapTile`'s `Math.toRadians` (section 4.1). Either (i) the JDK's constant, as `GeoDistance` was moved, with
  the libcore form on each image measured first (API 26 to 37 by `dalvikvm`, the same harness as the goldens) and reported
  before the edit; or (ii) `expect fun toRadians` with a JVM `actual` that calls `Math.toRadians`, so Android runs the same
  call as today by construction and only the iPhone multiplies.
- **Q3:** golden inputs need coordinate-shaped numbers. Proposed: each lat or lng paired with `0.0`, extremes and digit
  patterns, so no pair names a place. Confirm that meets "No coordinates in anything committed".

## 10. Disclosures

**Confirmed (read or measured):** the base; every file, line count, dependency and line cited in sections 2 to 5; the
callers' file counts; JDK 21's `Properties.store` output (date line, sorted keys, escapes); the backup exclusion; the test
counts; that no workflow runs a `:shared` test task.

**Inferred, not checked:** that phones' libcore writes keys unsorted; that Android's line end is `\n`; that every caller is
reachable from production (file names only); that `DownloadPause` is not Compose-stable.

**Could not determine yet:** libcore's `Math.toRadians` on each Android version (Q2); the `$stable` of each moved class; how
many `:app` files read `summary.routeData`, `.dropOffMap` or `RegionRouteData.Stored.folder` (the size of (a) and (b)).

**Premises that were wrong or incomplete:** section 3 (the interface, summary and reconciliation are not tiles-only);
`EstimateOfflineTileCount` needs `SlippyMapTile`, which the dispatch does not name and which has a platform call; "golden
inputs from today's encoder" made on the JVM alone would not be the bytes phones wrote (key order), so ART goldens are added.

**Decided beyond scope:** none built. Proposed beyond the dispatch's list: moving `SlippyMapTile`; moving the address
sentence into `map/OfflineStyle.kt` before the rename; keeping Android's writer on `java.util.Properties` rather than a common
writer.

## 11. The planner's rulings (relayed by the planner, 2026-12-18, after this report's first commit e0aa0c39e)

The planner's words, as sent:
- **Q1: (a).** "Move the route and drop-off types with the interface, the summary and the reconciliation, as types only, so
  both phones keep one interface and one reconciliation rule. `RegionRouteData.Stored.folder` becomes a path string in
  common code; Android converts at its edges (`File(path)` / `file.path`) so its behaviour and stored data do not change;
  say in the report each place that converts and show by test that the round trip is the same file. Nothing that fetches
  routes or drop-off maps moves (the fetch implementations, IO, MapLibre stay in :app); the iPhone will report them as
  absent in its first release. If (a) turns out to need a change in Android's behaviour or stored bytes anywhere, stop and
  report."
- **Q2: expect/actual.** "The JVM actual keeps calling `Math.toRadians` exactly as today, so Android cannot change by
  construction; the iOS actual multiplies by the constant. A common test pins the iOS actual against the JVM one over a set
  including exact tile edges (report any difference; it does not block, since iOS has no earlier output to match)."
- **Q3:** "coordinate-shaped values only at or within 0.01 of 0,0 (the owner's convention for test points, Forager-iOS
  RECORD -331, "Move it to 0,0"); a latitude paired with longitude 0.0 elsewhere is still a real place, so not that.
  Extremes and edge values go in fields that are not positions (radius, zoom, counts, times) or as positions exactly at the
  poles and the antimeridian only if a test needs them, described in words in comments."
- And: "CI runs no `:shared` test task, so the common copies only run where Forager-iOS runs them; say in the report how and
  where they run (and whether the shared module's own Linux job runs them)."

Section 5's golden inputs are replaced by Q3's: positions only within 0.01 of 0,0.

## 12. As built (after the rulings)

Commits on `shared-offline-maps`, each pushed when made:
- `beee3ccb6`: the worker's TileJSON address moved out of `SERVED_MAX_ZOOM`'s comment into `map/OfflineStyle.kt` (`:app`
  only, comment only), before any rename, so no commit puts it under `shared/`.
- `8c6594b02`: **the renames alone** (`git diff --stat -M`: 10 files, 0 insertions, 0 deletions): `OfflineMapRepository.kt`,
  `EstimateOfflineTileCount.kt`, `SlippyMapTile.kt`, `OfflineTileBudget.kt`, `OfflineRegionStaleness.kt`, `DownloadPause.kt`,
  `routedata/RegionRouteData.kt`, `mapdata/DropOffMap.kt`, `map/OfflineRegionReconciliation.kt`, and
  `map/MapLibreOfflineRegionMetadata.kt` as `map/OfflineRegionMetadata.kt`. Packages kept.
- `18866df70`: **the edits** (50 files). In `:shared`: `RegionRouteData.Stored.folder: String`; `routeSquareName` on
  `kotlin.math.floor` and `Int.floorDiv`; `SlippyMapTile` public, with `internal expect fun slippyMapToRadians` (JVM actual
  `Math.toRadians`, iOS actual `degrees * 0.017453292519943295`); staleness as `days * 86_400_000L`; `RegionMetadata`,
  `RegionMetadataRead`, `readRegionMetadata`, `toRegionMetadata` public, `RegionMetadataKeys`, `PropertiesLoad`,
  `expect fun loadRegionMetadataProperties` (JVM actual: `java.util.Properties.load`, the same call and the same
  `IllegalArgumentException` catch as before; iOS actual: `PropertiesText.parse`), `PropertiesText` (parser and writer,
  written from Java 21's specification), `encodeRegionMetadata` (the iPhone's writer); the reconciliation public, its two
  delete helpers catching `expect open class IOException` (JVM: `actual typealias IOException = java.io.IOException`);
  the interfaces `RegionRouteFolders`, `RegionDropOffMaps` and the object `NoRegionDropOffMaps` cut out of their `:app`
  files into `shared/.../data/routedata/` and `.../data/dropoffmap/`. In `:app`: Android's writer `toBytes()` kept on
  `java.util.Properties` in `map/MapLibreOfflineRegionMetadata.kt` (same body, keys from `RegionMetadataKeys`);
  `regionListOrFailure` kept in `map/RegionListRead.kt`; `DropOffTileCopy` kept in `domain/mapdata/DropOffTileCopy.kt`;
  `LocalRegionRouteFolders`/`LocalRegionDropOffMaps` stay where they were; the two conversions below; 42 test lines that
  build a `Stored` now pass `File(...).path`; `app/compose-stability-shared.conf` +21 lines.
- `5c9a367c6`: the golden file and new tests (12 files).

**Where Android converts the folder (Q1), each place:** `data/routedata/RegionRouteStore.kt`, `status`: `folder.path` into
`RegionRouteData.Stored`; `domain/routedata/FindRouteDataForPointUseCase.kt`, `routeDataForPoint`:
`File(usable.second.folder)` into `RouteDataForPoint.Found`; `domain/routedata/FindRouteDataForPoints.kt`,
`routeDataForPoints`: `File(routes.folder)` into `RouteDataForPoints.Found`. Nothing else reads `Stored.folder` (the compiler
named no other site). Round trip: `RegionRouteFolderPathTest` (13 kinds of `File`, and `RegionRouteStore.folderFor` for four
ids: `File(f.path) == f`, same `path`, same `absolutePath`), and the existing tests that compare a `Found`'s `File` with the
`Stored` they built (`FindRouteDataForPointUseCaseTest`, the `routing/*OnBRouterTest` classes, which route on the folder).

**The golden metadata (measured).** Today's encoder, transcribed call for call into a Java class
(`fixtures/offline-metadata-golden/MetaGolden.java.txt`), run with `dalvikvm` on five emulator images on the rig (API 26,
30, 33, 35 AOSP; API 37.2 Play image, ART module 372899999), and on Temurin 21.0.13; all in UTC; 136 inputs; 816 rows in
`golden.tsv`. **Finding:** on every image the lines after the date comment are the JDK's lines **in another order**: API
26, 30 and 33 write `region.lat, region.maxZoom, region.name, downloadedAtEpochMillis, region.lng, region.radiusKm,
region.minZoom`; API 35 and 37.2 write `region.lng, region.minZoom, region.maxZoom, downloadedAtEpochMillis, region.name,
region.radiusKm, region.lat`; the JDK sorts. Escapes and number texts are the same on all six for all 136 inputs.

**Where the common tests run.** CI here runs no `:shared` test task (read, `.github/workflows/ci.yml`). Locally,
`:shared:jvmTest`: 87 tests, 0 failed, of them 45 new (`OfflineTileEstimateCommonTest` 10, `OfflineRegionStalenessCommonTest`
6, `DownloadPauseCommonTest` 4, `OfflineRegionMetadataCommonTest` 8, `OfflineRegionReconciliationCommonTest` 16,
`SlippyMapTileRadiansTest` 1). Forager-iOS (read, `origin/app` b5e201b, `shared/build.gradle.kts:254`, `:291`) compiles
Forager's fetched `shared/src/commonMain` and `shared/src/commonTest` at its pin and runs them as `jvmTest` and
`iosSimulatorArm64Test` (its `shared.yml`). **It does not compile Forager's `src/jvmMain` or `src/iosMain`**; this piece's
three `expect` declarations (and the earlier `localOneDecimal`, already on `pre-main`) need their `actual`s from there, so
Forager-iOS's next pin must add those two source folders. Not this repository's change.

## 13. Predictions for the checks (written before the head's CI run and before any plant ran)

**E1 (head).** `testDebugUnitTest`: the base's 7,839 rows each present with the same outcome (7,815 pass, 24 skipped),
plus 13 new, all pass: `OfflineRegionMetadataGoldenTest` 6, `PropertiesTextFuzzTest` 3, `RegionRouteFolderPathTest` 2,
`OfflineRegionStalenessMillisTest` 2: 7,852. `testDebugUnitTestOlderSdks`: the same 24. No test renamed or removed.
Measured locally: 1,979 tests of the affected packages, 0 failed.

**`:app` bytecode (measured locally, debug classes, base ac0f1843c against `5c9a367c6`, clean compile).** 52 classes leave
`:app` (the moved ones); 1 new (`map/RegionListReadKt`). 30 differ: the three conversion sites and the call of
`regionListOrFailure` in its new facade (`MapLibreOfflineMapRepositoryKt$listOfflineRegionsSuspend$2$1`); the version string
(`AppUserAgent`, `AvailabilitySettingsUiKt`); line tables only (`LocalRegionRouteFolders*`, `LocalRegionDropOffMaps*`,
`RegionRouteStore$*`) and the source-file name (`DropOffTileCopy`); `MapLibreOfflineRegionMetadataKt`: `toBytes`'s code
identical, the seven private key fields gone (now inlined constants); and seven Compose classes holding or taking an
`OfflineRegionSummary` (`TimedRecord$OfflineRegionRecord`, `AvailabilityOfflineRegionDeletes`, `OfflineRegionsListKt`,
`OfflineRegionDeleteButtonKt`, `RecordDetailsContentKt`, `RecordDetailsSheetKt`, `RecordsLogbookListKt`), where its
stability, read at run time in the base (`OfflineRegionSummary.$stable` = `RegionDropOffMap.$stable`, no initialiser, so 0),
is now known stable at compile time from the configuration file. The same values at run time, as the leaves piece
recorded for `Region` and `LatLng` (inferred from the base's run-time value; no composable checked one by one). One
**stale incremental compile** was caught on the way: the first comparison showed these classes reading `$stable = 8`; a
clean `compileDebugKotlin` gave the result above.

**E3.** In the debug APK the 52 classes are found only in the dex holding `:shared`'s classes, beside `GeoDistance`; new
there: `PropertiesText`, `PropertiesLoad$*`, `RegionMetadataKeys`, `OfflineRegionMetadataKt`,
`OfflineRegionMetadata_jvmKt`, `SlippyMapTile_jvmKt`; `RegionListReadKt` in an `:app` dex. Verifiers (measured locally):
"Verified: credits/software.json covers all 194 modules ...", "Verified: no test-only class or manifest entry in
app-debug.apk"; `:shared:compileCommonMainKotlinMetadata` and `:app:assembleDebugAndroidTest` green.

**E2, plants, on `shared-offline-maps-revert` (one commit on the head, never to merge):**
- **P1, the estimate off by one zoom:** `estimateOfflineTileCount`'s loop starts at `ceil(minZoom).toInt() + 1`. Figures
  predicted with an independent Python estimator (same box, same grid; it reproduces every base literal below), planted:
  - `EstimateOfflineTileCountTest`: "the served-ceiling estimate matches ..." (224 becomes 222), "a single zoom level covering
    the whole world is exactly one tile" (1 becomes 0). The 71-tile ballpark (74 becomes 73), the two monotone cases and the
    antimeridian and pole cases stay green.
  - `OfflineMapRadiusBudgetGuardTest`: the three counting cases (5246 becomes 5237, 5718 becomes 5709, 6075 becomes 6066); the
    search-radius case stays green.
  - `OfflineTileBudgetTest`: "a downloaded area counts by its estimate ..." (1795 becomes 1791), "the used side is the sum ..."
    (6915 becomes 6905); the not-downloaded case stays green.
  - `OfflineTileBudgetDropOffMapTest`: both (1795 becomes 1791; 3590 becomes 3582).
  - `AvailabilityViewModelOfflineMapsTest`: "after one 24 km v3 area the next download is gated on its estimate ..." (the
    message reads 5114 and 886 for 5120 and 880).
  - `OfflineMapsPanelTextTest`: "the budget line and the picker's warning count a v3 area by its estimate" (5114).
  - `JournalPendingDeleteTest`: "swiping a region row hides it, warns of its references, and runs no tile delete yet" (476).
  - `RecordDetailsSheetTest`: the four that call `assertRegionContent` ("an offline region row in All opens its details
    sheet ...", "an offline region row in the Offline maps chip opens ...", "short window - each row type in All ...",
    "short window - each row type in its own chip ...") (1766 becomes 1762).
  - `TrailMapDetailCapGuardTest` stays green (the highest latitude stays 53.40; worst covers 36 and 30 as in the base).
  - Locally in `:shared:jvmTest`, `OfflineTileEstimateCommonTest`: six (served 144 becomes 140, whole world, antimeridian 480
    becomes 476, pole 4550 becomes 4402, the two budget cases 960 becomes 956 and 3259 becomes 3251).
- **P2, reconciliation deleting a download in progress:** the `inFlightIds` line removed from `incompleteRegionDecision`.
  Red: `OfflineRegionReconciliationTest` "a download still running in this process is not deleted" (`[10]` deleted). The
  routes and drop-off orphan cases stay green (the clean-up still keeps `inFlightIds`). Locally:
  `OfflineRegionReconciliationCommonTest.aDownloadStillRunningInThisProcessIsNotDeleted`.
- **P3, the metadata reader dropping a key:** `readRegionMetadata` no longer reads `downloadedAtEpochMillis` (it reads 0).
  Red: `MapLibreOfflineRegionMetadataTest` "round-trips every field through bytes", "bytes missing one field read as no
  region, not a crash", "a missing field is named in the reason", "good bytes read as the metadata";
  `OfflineRegionMetadataGoldenTest` "every blob a phone or this JDK wrote reads back as its inputs", "the iPhone's writer is
  what this JDK stores ..."; `OfflineRegionReconciliationTest` "an incomplete region whose metadata records a completion time
  is not deleted" (`[4]` deleted). Locally: `OfflineRegionMetadataCommonTest` four (round trip, missing field named, good
  bytes, every phone blob) and `OfflineRegionReconciliationCommonTest` one (the completion-time case).
- **Total in CI:** exactly these 24 red in `testDebugUnitTest` and the same 24 in Street; none in
  `testDebugUnitTestOlderSdks`; no `e:` line.

## 14. Evidence, against section 13

**Runs.**
- Baseline: run 48672013490, the `push` run on `pre-main` at ac0f1843c, success.
- Head: run 50241552693, `workflow_dispatch` on `shared-offline-maps` at `5260cbdfb`, **success on attempt 2**. Attempt 1: every
  job green but "Release compiles and packages (unsigned)" (job 154955113288), which failed at configuration with
  `UnknownPluginException: Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21']  was not found`, before any
  compile: an outside failure, the one the MGRS piece recorded. Only that job was rerun (`gh run rerun --failed`); attempt 2
  green (job 154968241480).
- Planted: run 50241556253, `shared-offline-maps-revert` at `97c62407f`. Build (job 154955122808) and Street (154955122816)
  red as planted; release, lint, Worker, cutter and style checkers green.

**E1: held.** Head `testDebugUnitTest` 7,852 rows (7,828 pass, 24 skipped), `testDebugUnitTestOlderSdks` 24: every one of the
base's 7,863 rows present with the same outcome, 13 added, all pass, exactly the 13 of section 13. Street: 7,833 tests in the
base, 7,846 at the head (+13), 0 failures. No `e:` line.

**E2: held, with one miscount in the prediction.** 25 red in `testDebugUnitTest`, and the same 25 in Street ("7822 tests
completed, 25 failed, 24 skipped"); none in `testDebugUnitTestOlderSdks`; no `e:` line in the build job's log. Every red is
a test section 13 names, with the predicted figure in its message (224 was 222; 1 was 0; 5246/5718/6075 were
5237/5709/6066; 1795 was 1791; 6915 was 6905; 3590 was 3582; `[10]` and `[4]` deleted; the 5120 message; Tiles 1766; the
metadata cases). **The miscount:** I predicted 24 because I counted "the budget line and the picker's warning count a v3
area by its estimate" once; `OfflineMapsPanelTextTest.kt` runs it in two classes, `OfflineMapsPanelTextLandscapeTest`
and `OfflineMapsPanelTextPortraitTest`, and both went red. No red outside the prediction. `TrailMapDetailCapGuardTest` and
the routes and drop-off reconciliation cases stayed green, as predicted. Locally (`:shared:jvmTest` on the revert
worktree, no `e:` line): exactly the 12 common reds predicted (6 + 1 + 4 + 1), messages 144/140, 1/0, 480/476, 4550/4402,
960/956, 3259/3251, `[10]`, `[4]`. The plants live only in the separate `shared-offline-maps-revert` worktree; the head's
worktree was never edited by them (`git status` clean).

**E3: held** (`dexdump` on both runs' `app-debug-apk`). 27 dex files in both. In the base the moved classes are in `:app`'s
dex files (`classes10.dex`, `classes12.dex`, `classes20.dex`, `classes23.dex`); at the head every one checked
(`OfflineMapRepository`, `OfflineRegionSummary`, `SlippyMapTile`, `DownloadPause`, `RegionRouteDataKt`, `RegionDropOffMap`,
`RegionRouteFolders`, `NoRegionDropOffMaps`, `OfflineRegionReconciliationKt`, `LiveRegion`, `RegionMetadata`) is in
`classes2.dex`, beside `GeoDistance`, with the new `PropertiesText`, `RegionMetadataKeys`, `OfflineRegionMetadataKt`,
`OfflineRegionMetadata_jvmKt`, `SlippyMapTile_jvmKt`. `RegionListReadKt` and the writer `MapLibreOfflineRegionMetadataKt`
are in `classes10.dex`; `DropOffTileCopy` and `LocalRegionRouteFolders` stay in `classes12.dex`.

**Verifiers, metadata, androidTest:** green in the head's build job and locally (section 13).

**For Forager-iOS to pin:** commit **`5260cbdfb6f993789488566a4e2dd1a75f02e655`** (run 50241552693, green), with
`git rev-parse 5260cbdfb:shared` = **`6d0a1db94a1408362d68aa5512f3f663d7ce55e3`**. The report commit after it changes only
`docs/`. No `://` in `shared/src` at that commit apart from `GpxEncoder.kt`'s three, which were there before.

**Not done here, owed elsewhere:** the common tests run nowhere in this repository's CI; Forager-iOS's next pin must add
Forager's `shared/src/jvmMain` and `shared/src/iosMain` to its build for the `expect` declarations (section 12); the iOS
results of `SlippyMapTileRadiansTest` and of the common copies are unknown until then. A phone check is not part of this
piece (no behaviour or bytes changed); the stability change in seven Compose classes is the same at run time by inference,
not measured on a device.

## 15. After the independent review: F2 and F4 (the planner, 2026-12-18)

The review (`notes/ios-reviews/2026-12-18-fg-shared-offline-maps.md` on the rig, not in a repository) found nothing
blocking. The planner asked for F2 and F4 on this branch, iOS side only, Android unchanged; F1 and F7 stay as they are
(the planner's calls).

**F2, what Android absorbs** (read, `shared/.../map/OfflineRegionReconciliation.kt:137`, `:150`, and
`MapLibreOfflineMapRepository.kt:248`): the two delete helpers catch `java.io.IOException` and its subclasses (what
`RegionRouteStore.delete` throws when a rename fails, `RegionRouteStore.kt:167`), log `${e.message}` and carry on.
Anything else leaves `reconcileOfflineRegions`, and `listRegions`' `runCatchingCancellable` turns it into a failed
listing. **The iPhone's rule (for P3), now on `IOException` and on both stores' `delete`:** every storage failure is thrown
as the shared `IOException`, with a message and the platform's error as its cause; nothing else is wrapped; so the
iPhone carries on and fails in the same places as Android.
- `d6bd1415f`, test-first: `ReconciliationStoreFailureCommonTest` (fake stores: a route store's and a drop-off store's
  `IOException` are logged by message and the listing carries on; an `IllegalStateException` leaves the reconciliation;
  the class keeps message and cause). Red on iOS by compile, **observed on this Linux host**: Kotlin/Native cross-compiles
  iOS klibs here (`:shared:compileTestKotlinIosSimulatorArm64`, 6 `e:` lines, "Too many arguments for 'constructor():
  IOException'"). Green on the JVM, where the actual is `java.io.IOException`.
- `a0289e69a`, the fix: `expect` constructors `(message)` and `(message, cause)`; iOS actual
  `Exception(message, cause)`; the rule in the docs. `:shared:compileCommonMainKotlinMetadata`,
  `compileTestKotlinIosSimulatorArm64` and `compileTestKotlinIosArm64` compile (so `iosMain`, review F3, now compiles
  here at least; it cannot be linked or run on Linux); `:shared:jvmTest` 93 of 93. No `:app` source changed.

**F4.** `RegionMetadataNumberParseCommonTest`: every number text Android's writer can produce (doubles from `0.0` to
`Double.MAX_VALUE`, subnormal, exponent forms; the `Int` and `Long` extremes) is asserted to read the same; the foreign
text ` 1.0`, `1d`, `+5`, `NaN`, `1e3` in a zoom, the radius and the time is only recorded against Java's outcome on
`NUMBER-PARSE` lines. Java's outcomes are pinned on Android's own reader by `RegionMetadataNumberTextTest` in `:app`: a zoom
reads ` 1.0` and `1d` as 1.0, `+5` as 5.0, `NaN` as NaN, `1e3` as 1000.0; the radius and the time take only `+5` (as 5) and
refuse the other four as "not a number". On the JVM: "NUMBER-PARSE 0 of 15 foreign inputs read differently from Java".
**On iOS: unknown** until Forager-iOS runs it; if it differs on a writer-produced text the assertion fails there, and that
goes back to the planner.

**Prediction for the F2 plant (written before it runs).** On `shared-offline-maps-revert`, after merging this branch in:
the iOS actual passes `Exception(null, cause)`, dropping the message. Red, **on iOS only**:
`ReconciliationStoreFailureCommonTest.theSharedIOExceptionCarriesItsMessageAndItsCause`,
`aRouteStoresStorageFailureIsLoggedWithItsMessageAndTheListingCarriesOn` and
`aDropOffStoresStorageFailureIsLoggedWithItsMessageAndTheListingCarriesOn` (the warning reads "(null)").
`anythingElseAStoreThrowsLeavesTheReconciliationAsOnAndroid` stays green. **Not observable in this repository:** the plant
changes only `iosMain`, which this CI does not build and this host can compile but not run; on the JVM and in CI the reds
are P1 to P3's 25 of section 14, unchanged. What can be shown here: the planted iOS klib and its tests still compile.

**Prediction for the revert branch's CI after the merge (written before it runs).** P3 (the reader reads every time as 0)
also reaches F4's new `:app` test: `RegionMetadataNumberTextTest` "a radius's and a time's foreign text reads as Java
parses it" goes red (its first time case expects `Unreadable` for ` 1.0` and gets `Parsed`); "a zoom's foreign text ..."
stays green. So **26** red in `testDebugUnitTest` and in Street (section 14's 25 plus this one), none in the older-SDK task,
no `e:` line. Locally in `:shared:jvmTest`: section 14's 12 plus `RegionMetadataNumberParseCommonTest`'s writer-text case
(the time rows read 0), 13; `ReconciliationStoreFailureCommonTest` all green on the JVM.

### Evidence for section 15

- **Head:** run 50248471709, `shared-offline-maps` at `4eed6e4a4`, **success on attempt 1**, every job.
  `testDebugUnitTest` 7,854 rows (7,830 pass, 24 skipped): the base's 7,863 rows unchanged, section 14's 13 plus
  `RegionMetadataNumberTextTest`'s 2, all pass; older-SDK 24. No `app/src/main` file changed since `5260cbdfb`.
- **Revert:** run 50248515374, `shared-offline-maps-revert` at `53d24cead` (merge `1793d9b78` plus P4). 27 red in
  `testDebugUnitTest` and the same 27 in Street ("7824 tests completed, 27 failed, 24 skipped"); none in the older-SDK
  task; no `e:` line. Section 14's 25 are all still red, and two new: both `RegionMetadataNumberTextTest` cases.
  **Miss against my prediction of 26:** I expected "a zoom's foreign text ..." to stay green, but it compares the whole
  metadata, whose time P3 reads as 0 ("expected ... downloadedAtEpochMillis=1755000000000 ... but was ... =0"). That is the same
  cause as the predicted red, and no red was outside P3's reach. Locally `:shared:jvmTest` on the revert: exactly the 13
  predicted; `:shared:compileTestKotlinIosSimulatorArm64` compiles with P4. **P4's own red (iOS) was not observed**:
  this repository has nowhere to run iOS tests.
- **For Forager-iOS to pin:** commit **`4eed6e4a4ad697c375fa5ed18a1d031995668607`** (run 50248471709), with
  `git rev-parse 4eed6e4a4:shared` = **`68101ee7e30e2d08888cb0b14f0fd27d07d89244`**. Later commits change only `docs/`. The earlier pin, `5260cbdfb`, is
  replaced.
