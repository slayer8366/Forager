# The tile budget is never passed: pre-build report (dispatch 2026-12-21-01)

Dispatch: `prompts/preserved/2026-12-21-01-tile-budget-never-passed.md` on `records-after-173` (cdb7e0b7c), read whole; its rules
are those of dispatch 2026-12-03-01, "## Rules". Intent RECORD -2329 (same branch). Read as well: `CLAUDE.md` (the section its
own text marks as restricted skipped) and `.claude/skills/modular-code/SKILL.md` at `origin/pre-main`.

The owner's words, verbatim, as the dispatch and the planner relay them (2026-12-21):
- **"Option 1. Apply the same to Android. It should never be passed by any means."** Option 1 as asked: "Refuse the download
  (Recommended)": "Log and show Android's message, and refuse Download whenever the list can't be read at that moment.
  Stricter than Android; the budget can never be passed on a failed read."
- **"Keep the estimate (Recommended)"**: RECORD -1703 and -1678 stand; the budget stays a count of estimated basemap tiles.
- On the drop-off copy: **"There is no more drop off copy. That was removed"**, and later the same day: **"We stopped the zoom 15
  capturing based on the trail budget being too much. So it shouldn't serve the extra zoom 15 anymore."**

The planner's calls (relayed): a second download is refused with no new words (refuse and log); the over-count of regions kept
on disk but not listed is accepted; the gate goes into `:shared` as one pure function if this report shows it can be done
without changing stored bytes or today's words.

Marks: (read) opened at the commit named; (measured) run by me; (inferred) my reasoning, not checked.

**Outcome of this report: stopped for the planner, as instructed.** Committed on `tile-budget-never-passed`, not pushed (the
planner's instruction for this step, which overrides the "push after every step" of dispatch 2026-12-03-01's rules for now).
Two findings go to the owner through the planner (section 3): **nothing in pre-main stops zoom-15 capture, and the drop-off
copy is live.**

## 1. Base and branch

`origin/pre-main` is 970abaac5 (read, after `git fetch`), the merge of PR #541. GitHub's default branch, `main`, is 137b1427c and
does not contain #541. Branch `tile-budget-never-passed` cut from 970abaac5 in `Forager/work/fg-tile-budget`. Paths below are
under `app/src/main/java/com/zynergylabs/forager/app/` unless they start with `shared/` (under
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`) or `server/`.

## 2. The dispatch's "What exists": confirmed (read at 970abaac5)

- The list is read at startup (`ui/availability/AvailabilityViewModel.kt:395`), at each opening of Offline maps
  (`ui/availability/AvailabilityOfflineMaps.kt:96-104`), after Download again and a download succeed (`:218`, `:253`), after a
  delete (`:307`) and after a committed swipe delete (`AvailabilityOfflineRegionDeletes.kt:106`, `reloadOfflineRegions`), and
  after each drop-off pass batch (`AvailabilityOfflineRoutes.kt:91`). No retry loop.
- A failed read: `AvailabilityOfflineMaps.kt:148-151` logs "Couldn't read offline regions." and sets
  `offlineRegionsErrorMessage` to the same words; the prior list stays.
- `onDownloadOfflineMaps` (`AvailabilityViewModelOfflineMaps.kt:130-162`) and `onDownloadAgain` (`:40-50`) check
  `TILE_COUNT_LIMIT - state.offlineRegions.budgetTilesUsed()` against the held list and read nothing; the refusal words are
  `AvailabilitySearchStates.kt:94-100`. The only other guard is the UI's: "Download Maps" is disabled while
  `offlineDownloadStatus is Downloading` (`AvailabilityOfflineMapsUi.kt:255`, `:270`); "Download again" has none
  (`OfflineRegionsList.kt:249-250`).
- These are the only two download call sites (read: `git grep '\.download('` in `app/src/main` and `shared/`:
  `AvailabilityOfflineMaps.kt:205`, `:234`).
- Ways (a) to (d) hold as the dispatch states them. (c) in detail: `AvailabilityOfflineRegionDeletes.kt:94-124` takes the region
  out of `offlineRegions` before `deleteRegion` runs and puts it back if the delete fails. (d):
  `shared/map/OfflineRegionReconciliation.kt:71` (incomplete, kept), `:82`, `:86` (complete with no row and no readable
  metadata, kept), with the reasons at `:183-189`.

**One thing the dispatch does not name, read here:** the picker's "~N tiles — exceeds your remaining budget of M" label
(`AvailabilityOfflineMapsUi.kt:240-247`) and the "Tile budget: used / 6000" line (`:304`) compute from the held list. If the gate
counts (d) and they do not, a label could say a download fits that the gate refuses. Section 4.5 proposes they read the same
figure; the words do not change.

## 3. The drop-off copy and zoom 15 (the owner's two sentences): findings

**Q1. Where and when was zoom-15 capture stopped?** I found **no such stop** at 970abaac5, in the record or in any branch:
- The offline download asks for zooms 10 to 15: `OfflineTilePyramidRegionDefinition(..., MIN_ZOOM, MAX_ZOOM, ...)`
  (`map/MapLibreOfflineMapRepository.kt:147-154`), with `MAX_ZOOM = 15.0` and `SERVED_MAX_ZOOM = 15.0`
  (`shared/domain/OfflineMapRepository.kt`, the companion). The last change to either was 0ab0966b1 ("Part B: served ceiling
  15", read with `git log -G`).
- The estimate, and so the budget, counts zoom 15: `estimateServedOfflineTileCount` sums 10 to `min(15, 15)`
  (`shared/domain/EstimateOfflineTileCount.kt`).
- The Worker still serves zoom 15 for the Trail Map archive by its overflow, and advertises maxzoom 15 for it
  (`server/pmtiles-worker/src/index.ts:151-156`, `:596-601`). Commit 0e3306d3d / PR #455-#456 (2026-11-01) limited the
  overflow to the Trail Map archive only; it did not stop it there.
- RECORD on `records-after-173`: searched for "zoom 15", "zoom-15", "z15" and "drop-off" together with stop, remove, no longer
  and budget; no entry stops zoom-15 capture or removes the copy. -1678 ("Don't count, keep 24 km (Recommended)") kept the
  budget to the basemap and the radius at 24 km; its note asks for the archive "to be built to zoom 15". -1703 ("Yes, the
  estimate (Recommended)") counts by estimate. Forager-iOS's record: no such entry either.
- The only commit in any branch that deletes `data/dropoffmap/` is 4dda76ead (2026-11-09), "Revert 'Merge pull request #514
  ... promotion-2026-11-09'", on `revert-promotion-514` / `pr/515`: a revert of a whole promotion to main, not a removal of
  the copy. `main` (137b1427c) has the copy today (read: `git grep` on `origin/main`).

**Q2. Does any path still fetch, store or serve zoom-15 drop-off tiles? Each is live.**
- **Built and wired:** `AppContainer.kt:352-358` builds `LocalRegionDropOffMaps` (store under `files/offline_basemap`,
  `data/dropoffmap/RegionDropOffMaps.kt:42-45`) and hands it to the repository (`:360`) and to the way-to's reader (`:540`).
  No setting, flag or build type gates it (read: no condition in `AppContainer.kt:352-360`; `DropOffMapFetch.kt` has none
  beyond its limits).
- **A new download:** live. Completion calls `onDownloaded` (`AvailabilityOfflineMaps.kt:242`) = `offlineRoutes.noteDownloaded`
  (`AvailabilityViewModel.kt:286`), which runs the area's pass (`AvailabilityOfflineRoutes.kt:106-112`). The pass fetches
  every zoom-15 tile of the area that MapLibre's store holds without the barrier mark (`DropOffMapFetch.kt:59-99`; zoom 15:
  `DropOffTileCover.ZOOM = ReadNearbyMapData.ZOOM = 15`, `domain/mapdata/NearbyMapData.kt:138`), up to 4,000 tiles an area
  (`DropOffMapLimits.kt:29`).
- **Download again:** live, the same `onDownloaded` (`AvailabilityOfflineMaps.kt:213`).
- **Opening Offline maps with signal:** live (`AvailabilityViewModelOfflineMaps.kt:62-72`), for each listed downloaded area not
  yet whole (`AvailabilityOfflineRoutes.kt:71-72`). With no signal: no pass, and a log line (`:96-98`).
- **Signal returning while Offline maps is open:** live (`AvailabilityViewModelOfflineMaps.kt:80-85`, wired at
  `MainActivity.kt:543`).
- **"Try again" on a region's routes:** live, that region's pass too (`AvailabilityViewModelOfflineMaps.kt:107-110`).
- **A restore from backup:** no pass for a restored row (only `isDownloaded` areas, `AvailabilityOfflineRoutes.kt:72`, `:111`);
  its "Download again" runs one (above). The copy's folder is not in any backup (inferred from
  `res/xml/data_extraction_rules.xml`'s excludes of `file`; not traced file by file).
- **Serving:** live. The way-to's drop-off reads a zoom-15 tile from MapLibre's store and, when that tile has no barrier mark,
  from the copy (`domain/mapdata/LayeredOfflineBasemap.kt:28-40`; wired at `AppContainer.kt:536-541`). The map itself never
  draws from the copy (MapLibre's store is only read by it: `AppContainer.kt:345-349`, the copy's comments).
- **What a user sees:** no words of its own. The area's row size includes the copy's bytes
  (`shared/map/OfflineRegionReconciliation.kt:114`); the way-to's end may be a street drop-off it found in the copy.

**Q3. Copies from before.** There was no "before the stop" (Q1), so every copy on a phone is current. They are served (above);
deleted with their area (`MapLibreOfflineMapRepository.kt:245`; the reconciliation's never-finished delete,
`OfflineRegionReconciliation.kt:68`) and when no area owns them (`:126`, `DropOffMapStore.kt:162`); counted in each area's shown
size (`:114`), **not** in the tile budget (`shared/domain/OfflineTileBudget.kt`, the owner's A6 "Don't count it
(Recommended)").

**Q4. Findings, plainly (changing nothing):**
- **F-A. Every offline download on Android captures zoom 15**, and the budget counts it, as pre-main stands. If the owner's
  "We stopped the zoom 15 capturing" means the download, the code does not match it.
- **F-B. The drop-off copy captures more zoom-15 tiles and serves them to the way-to**, live, at every download, Download again,
  opening with signal, signal return and Try again; it is not removed. That does not match "There is no more drop off copy.
  That was removed" or "it shouldn't serve the extra zoom 15 anymore".
- (inferred) The owner may be thinking of a ruling made elsewhere (the iPhone's first release is "Map tiles only", Forager-iOS
  -390, and has no copy) or of one not yet carried out. I could not find which; the owner can say.

## 4. The gate (proposal; nothing built)

### 4.1 One pure common function, in `:shared` (`shared/domain/OfflineDownloadGate.kt`, new, about 60 lines)

```
sealed interface OfflineDownloadDecision {
    data object Allowed
    data object DownloadRunning            // refused, no words (the planner's call)
    data object ListUnreadable             // refused, today's read-failure words
    data class OverBudget(val estimatedTiles: Int, val remainingBudget: Long)   // today's refusal words
}
data class OfflineBudgetRead(val regions: List<OfflineRegionSummary>, val keptUnlistedTiles: Long)

fun decideOfflineDownload(downloadRunning: Boolean, read: Result<OfflineBudgetRead>?, candidate: Region): OfflineDownloadDecision
```
Order: a running download first, then an unreadable or missing read, then the budget:
`remaining = TILE_COUNT_LIMIT - read.regions.budgetTilesUsed() - read.keptUnlistedTiles`, and
`estimateServedOfflineTileCount(candidate) > remaining` refuses. `budgetTilesUsed` and the estimate are unchanged, so what the
budget counts does not change. Pure: no clock, no I/O. Both phones call it; the iPhone's P3 adapter supplies its own read.

### 4.2 The read the gate takes (`:shared` and `:app`)

- **Reconciliation** (`shared/map/OfflineRegionReconciliation.kt`): it already holds each kept region's `LiveRegion.tileCount`
  (MapLibre's completed tiles, every source). Proposed: a new `reconcileOfflineRegionsForBudget(...)` returning
  `OfflineBudgetRead(shown, keptUnlistedTiles = sum of tileCount over the regions kept, not shown)`, and
  `reconcileOfflineRegions` becomes `...ForBudget(...).regions`, so its signature and every caller are unchanged. The in-flight
  region (`:182`) is not counted: the gate refuses while a download runs anyway. A Room row with no store region (`:54`)
  holds no tiles and counts 0. The over-count (both sources' tiles against a basemap estimate) is the planner's accepted one.
- **Repository** (`shared/domain/OfflineMapRepository.kt`): a new `suspend fun readForBudget(): Result<OfflineBudgetRead>`.
  `MapLibreOfflineMapRepository` overrides it from the same live read as `listRegions` (`:248-276`). **Choice for the planner:**
  (i) a default `listRegions().map { OfflineBudgetRead(it, 0) }`, so the 47 test fakes need no edit (48 implementations,
  measured with `git grep`), with a KDoc rule that a store which can keep regions it does not list must override it; or
  (ii) abstract, so no implementation can forget, at the cost of editing 47 fakes. (i) is the smaller change; (ii) is the
  stricter reading of "by any means".

### 4.3 The ViewModel (`:app`)

`onDownloadOfflineMaps` and `onDownloadAgain` (`AvailabilityViewModelOfflineMaps.kt`) keep their validation and naming; then:
1. If `offlineDownloadStatus is Downloading`: `decideOfflineDownload(downloadRunning = true, ...)` = `DownloadRunning`; log
   "A download was asked for while one is running; refused." (a log line only, no user words); return.
2. Otherwise set `Downloading(0, 0)` at once, as today just before the download (so the button is disabled for the read too),
   and launch: `readForBudget()`, plus `listNotDownloadedRegions()` exactly as `loadOfflineRegions` reads it today.
3. Unreadable: log "Couldn't read offline regions." with the error (the existing line, `AvailabilityOfflineMaps.kt:149`), set
   `offlineRegionsErrorMessage = "Couldn't read offline regions."` as today and `offlineDownloadStatus =
   Failed("Couldn't read offline regions.")`, download nothing. **Planner's choice:** whether the red status line shows those
   words, or only the list's neutral message does (then the status returns to `Idle`). Either way, no new words.
4. Good read: store the fresh list in `offlineRegions` the way `loadOfflineRegions` does (downloaded + restored, its partial
   message), leaving out ids in `committedOfflineRegionDeleteIds` so a region being deleted does not flash back (today's
   behaviour, `AvailabilityOfflineRegionDeletes.kt:94-100`); the gate counts the full read, so a region still being deleted is
   counted until MapLibre has deleted it (way (c)). Then `OverBudget` sets today's words
   (`withTileBudgetExceeded`, unchanged), `Allowed` calls `beginDownload` / `beginDownloadAgain` (unchanged).

`AvailabilityViewModelOfflineMaps.kt` grows from 174 to about 230 lines; the gate's coroutine could go to a new collaborator
`ui/availability/AvailabilityOfflineDownloadGate.kt` (about 80 lines) to keep the decision in the ViewModel and the work out of it,
as modular-code asks. No file passes 400 lines with the change except those already over it, which are not grown
(`MapLibreOfflineMapRepository.kt` 511 grows by about 10 for the override).

### 4.4 Stored bytes and today's words

- **Stored bytes: none change.** The gate reads; it writes nothing. No Room schema, metadata, DataStore or file change.
- **Words: none change.** The refusal and read-failure texts are today's (`AvailabilitySearchStates.kt:97-98`,
  `AvailabilityOfflineMaps.kt:150`). The figures in them change only when the regions differ from the held list or regions
  are kept unlisted, which is the point.
- So the gate can live in `:shared` within the planner's condition.

### 4.5 The two labels

Proposed: `AvailabilityUiState` keeps `offlineKeptUnlistedTiles` from each read (startup, opening, the gate) and the picker's
label (`AvailabilityOfflineMapsUi.kt:241`) and the budget line (`:304`) subtract it as the gate does, so they never say a
download fits that the gate refuses. Same words; the planner may rule this out of scope.

## 5. Tests (written first, red on today's code)

`:app`, `ui/availability/AvailabilityViewModelOfflineMapsTest` (plain JVM, `runTest`; its `RecordingOfflineMapRepository`
already sets `listRegionsResult`, and gets a `readForBudget` answer):
1. "a download is refused while one runs, and nothing more is downloaded": a suspended download, then Download again.
2. "a download is refused when the list can't be read at that moment, and nothing is downloaded" (startup read fails; the
   read at Download fails too).
3. "Download again is refused when the list can't be read at that moment".
4. "the gate uses the list read at that moment, not the one held": the held list is empty (startup read failed), the store
   holds a 24 km v3 area; a second 24 km area is refused with today's figures (5120 / 880).
5. "a region whose committed delete has not finished still counts" (the delete suspended in the fake).
6. "regions kept on disk but not listed count against the budget": `keptUnlistedTiles = 5000`, a 24 km area refused.
7. "a good read at Download replaces the held list, without a region being deleted".

`:shared` `commonTest` (`OfflineDownloadGateCommonTest`, and in `OfflineRegionReconciliationCommonTest`): the four decisions and
their order; the remaining budget's arithmetic with kept tiles; the reconciliation's `keptUnlistedTiles` for each kept reason,
0 for in-flight, 0 for a row with no store region. `:app` copies of the reconciliation ones in
`map/OfflineRegionReconciliationTest` (CI runs only `:app`'s tests).

**Existing tests around it, expected unchanged** (read; to be shown by E1): in `AvailabilityViewModelOfflineMapsTest`
"a listRegions read failure is reported via offlineRegionsErrorMessage, not silently as an empty list", "the slider's maximum
radius fits the budget at the archive's northern edge and reaches the repository", "Download again is held to the same tile
budget as any download", "after one 24 km v3 area the next download is gated on its estimate, ...", "Download again beside a 24
km v3 area is gated on the area's estimate too"; `OfflineMapsPanelTextLandscapeTest`/`PortraitTest` (budget line),
`OfflineDownloadConfirmationTest`, `DownloadPausedShownTest`, `OfflineNotDownloadedRegionTest`, the Trip download tests, and
the reconciliation, budget and estimate tests. 20 test files drive the two download entries (`git grep`); none starts a
second download while one runs, and the one that reads a failed list (`:318`) never downloads.

## 6. What moves into `:shared`, and the iPhone's pin

New in `:shared`: `OfflineDownloadDecision`, `OfflineBudgetRead`, `decideOfflineDownload`, `reconcileOfflineRegionsForBudget`,
`OfflineMapRepository.readForBudget`. Unchanged: every existing shared signature. Forager-iOS's current pin (`4eed6e4a4`, tree
`68101ee7e…`) stays buildable; to use the gate the iPhone's planner re-pins after the merge, and the P3 adapter implements
`readForBudget` (with option 4.2 (ii), it must). `$stable`: the new classes are held by the ViewModel, not passed to composables;
none goes in `compose-stability-shared.conf` unless measurement shows otherwise.

## 7. Checks after building, and the planted controls

E1 (the base's rows unchanged, the new ones named), E2 on `tile-budget-never-passed-revert` with these plants at least (the
dispatch's four): P1 the gate reads the held list (`readForBudget` not called; `state.offlineRegions` used); P2 the running
check removed; P3 an unreadable read allowed through (treated as an empty list); P4 `keptUnlistedTiles` ignored. Each plant's
reds named before it runs. E3 (the new shared classes beside `GeoDistance` in the APK's dex), verifiers,
`:shared:compileCommonMainKotlinMetadata`, the iOS klib compiles (`:shared:compileTestKotlinIosSimulatorArm64`, which run on
this Linux host), `:app:assembleDebugAndroidTest`, CI green, and the new `HEAD:shared`.

## 8. Questions for the planner (and through the planner, the owner)

- **Owner:** F-A and F-B (section 3). Nothing is changed about them here.
- **Planner:** 4.2 (i) or (ii); 4.3 step 3, red status line or list message only; 4.5, the labels, in or out.

## 9. Disclosures

**Confirmed (read):** everything with a file and line above, at 970abaac5; the search of RECORD (`records-after-173`) and
Forager-iOS's record (`records-after-236`); `git log --all` for a removal of the copy; the 48 implementations of
`OfflineMapRepository`. **Inferred:** that the copy's folder is not backed up (from the excludes, not traced); that no
existing test breaks (from reading the 20 files' download calls, not run); that the owner means a ruling not found here.
**Could not determine:** what the owner's "We stopped the zoom 15 capturing" refers to. **Premises that were wrong:** "There
is no more drop off copy. That was removed": at pre-main it is wired and live (section 3). **Decided beyond scope:** none
built; proposed beyond the dispatch's list: the labels (4.5) and the log line for a refused second download.

## Parked 2026-12-21

Resumed 2026-12-21 on the owner's 'Fix the gate and nothing else.'

The owner, 2026-12-21, verbatim: **"Well port everything as it is, and the fixes will have to go in later during a proper
investigation. I may have reversed my decision, the repo is full of them. So move on"**. The gate is parked here as the
starting point for that investigation. Nothing is pushed; no PR. The search for where zoom 15 was stopped was cancelled by
the planner (its result so far: no decision found in the records, docs, branches, PRs or notes this session could read).

**What is built** on `tile-budget-never-passed`, local only, and compiling (measured: `:shared:compileCommonMainKotlinMetadata`,
`:shared:jvmTest` 101 of 101, and `:app` tests `AvailabilityViewModelOfflineMapsTest`, `OfflineMapsPanelText*` and
`OfflineRegionReconciliation*`, 75 tests, all green, no `e:` line, at `7babeeab4`):
- `1bdb25d08`, `80d736eec`: stubs. `:shared`: `OfflineBudgetRead`, `remainingOfflineTileBudget`, `OfflineDownloadDecision`,
  `decideOfflineDownload`, `reconcileOfflineRegionsForBudget`, `OfflineMapRepository.readForBudget` (abstract);
  `MapLibreOfflineMapRepository.readStore()`; 47 test fakes answer `readForBudget` through `listedOnlyBudgetRead()`;
  `AvailabilityUiState.offlineKeptUnlistedTiles`.
- `a71167ea5`: tests first, red locally on their own assertions (11 in `:app`, 6 common), named in section 5.
- `7babeeab4`: the change. `ui/availability/AvailabilityOfflineDownloadGate.kt` in front of Download Maps and Download again;
  `AvailabilityOfflineMaps.readAndStore()` (every read keeps the kept tiles); both budget labels subtract them.

**What is not done:** the full `:app` suite (E1), E2 plants on a `-revert` branch (gate reads the held list; running check
removed; unreadable read allowed through; kept regions uncounted; labels not subtracting them), E3, verifiers, `$stable`,
the androidTest compile, the iOS klib compile, CI, push, a new `HEAD:shared` for the iPhone, and this report's as-built and
evidence sections.

**Findings for the investigation** (read at 970abaac5; section 3):
- **F-A, zoom 15 is still captured.** Every offline download asks for zooms 10 to 15
  (`app/.../map/MapLibreOfflineMapRepository.kt:147-154`; `MAX_ZOOM = 15.0`, `SERVED_MAX_ZOOM = 15.0` in
  `shared/.../domain/OfflineMapRepository.kt`), and the Worker serves and advertises zoom 15 for the Trail Map archive
  (`server/pmtiles-worker/src/index.ts:151-156`, `:596-601`).
- **F-B, the drop-off copy is live.** Built and wired with no flag (`app/.../AppContainer.kt:352-360`); passes at every
  download and Download again (`AvailabilityOfflineRoutes.kt:106-112`, via `AvailabilityViewModel.kt:286`), at opening
  Offline maps with signal (`AvailabilityViewModelOfflineMaps.kt:62-72`), on signal return (`:80-85`) and Try again
  (`:107-110`), up to 4,000 zoom-15 tiles an area (`data/dropoffmap/DropOffMapLimits.kt:29`); served to the way-to
  (`domain/mapdata/LayeredOfflineBasemap.kt:28-40`, `AppContainer.kt:540`); counted in each area's size
  (`shared/.../map/OfflineRegionReconciliation.kt:114`), not in the budget.

**Ways past the budget at 970abaac5** (section 2; what the parked gate closes):
- (a) a failed or stale list read: the check uses the list last held (`AvailabilityViewModelOfflineMaps.kt:40-50`,
  `:130-162`);
- (b) a second download while one runs: "Download again" has no running check (`OfflineRegionsList.kt:249-250`), and the
  window between a download's success and its reload (`AvailabilityOfflineMaps.kt:243-253`);
- (c) a committed delete that then fails (`AvailabilityOfflineRegionDeletes.kt:94-124`);
- (d) regions kept on disk but not listed (`shared/.../map/OfflineRegionReconciliation.kt:71`, `:82`, `:86`).

**The planner's three calls** (2026-12-21), built as given: `readForBudget` is abstract (47 fakes edited, through one test
helper); a failed read at Download shows "Couldn't read offline regions." on the red status line as well as the list's
message; both budget labels subtract the kept regions, with the same words.

## 10. Planted controls: predictions (written before any plant runs)

On `tile-budget-never-passed-revert`, one commit on this branch's head, never to merge:
- **P1, the gate reads the held list:** `AvailabilityOfflineDownloadGate` builds its read from `currentState()`'s
  `offlineRegions` and `offlineKeptUnlistedTiles` instead of calling `readAndStore()`.
- **P2, the running check removed:** the `is Downloading` refusal at the top of `request` deleted.
- **P3, an unreadable read allowed through:** `:shared`'s `decideOfflineDownload` treats a `null` read as an empty one.
- **P4, the kept regions uncounted:** `:shared`'s `remainingOfflineTileBudget` no longer subtracts `keptUnlistedTiles`.
- **P5, the labels not subtracting them:** `AvailabilityOfflineMapsUi.kt`'s two budget figures back to the held list alone.

The new `:app` tests, numbered: (1) "a download is refused while one runs, and nothing more is downloaded"; (2) "a download is
refused when the list can't be read at that moment, and nothing is downloaded"; (3) "Download again is refused when the list
can't be read at that moment"; (4) "the gate uses the list read at that moment, not the one held"; (5) "a region whose
committed delete has not finished still counts"; (6) "a good read at Download replaces the held list"; (7) "regions kept on
disk but not listed count against the budget" (all in `AvailabilityViewModelOfflineMapsTest`); (8), (9) "the budget line and
the picker's warning count the regions kept on disk but not listed" in `OfflineMapsPanelTextLandscapeTest` and
`...PortraitTest`.

**Each plant alone, locally** (those classes, `OfflineRegionReconciliation*` and `:shared:jvmTest`), red:
- P1: (2), (3), (4), (5), (6). Green: (7), because the held state keeps the kept tiles from the startup read.
- P2: (1).
- P3: (2), (3); and `OfflineDownloadGateCommonTest.aListThatCannotBeReadRefuses`.
- P4: (7), (8), (9); and `OfflineDownloadGateCommonTest.theKeptRegionsTilesCountToo` and
  `anAreaExactlyFillingWhatIsLeftIsAllowedAndOneTileMoreIsNot`.
- P5: (8), (9).
- Every other test green, and no `e:` line.

**All five together, in CI** (P1 hides P3 in `:app`, since the gate then never passes a `null` read): exactly (1) to (9),
nine red in `testDebugUnitTest` and the same nine in Street; none in `testDebugUnitTestOlderSdks`; no `e:` line. Locally in
`:shared:jvmTest`: the three common tests above.

## 11. Evidence (resumed on the owner's "Fix the gate and nothing else.")

**Local, at `28da50b96`** (the code as at `7babeeab4`): `assembleDebug`, `:shared:compileCommonMainKotlinMetadata`,
`:app:assembleDebugAndroidTest`, `:shared:compileTestKotlinIosSimulatorArm64` and `IosArm64` compile, no `e:` line;
"Verified: credits/software.json covers all 194 modules ..." and "Verified: no test-only class or manifest entry in
app-debug.apk"; `:shared:jvmTest` 101 of 101. `testDebugUnitTest`: every base row as before but five, which fail locally
**at the base 970abaac5 too** (run alone there: 5 of 5 fail), all "precondition: the sundown line ..." in the font-2.0
evening route-card classes (`RouteCardOnNavigationCardFont20EveningTest`, `NextTurnRightPartSettlesTest`,
`RouteCardOnNavigationCardShortFont20AfterSunsetTest`, `RouteCardOnNavigationCardShortFont20EveningTest`,
`RouteCardSundownStepsAsideFont20Test`). They depend on this machine's clock and pass in CI. Outside the gate: reported, not
touched.

**CI, the head:** run 50780501326 on `tile-budget-never-passed` at `fb493c2a4`, **success on attempt 2**. Attempt 1: every
job green except Street (job 156705394809), which failed at configuration ("Plugin [id: 'org.jetbrains.kotlin.android',
version: '2.4.21'] ... was not found"), an outside failure; only the failed jobs were rerun.
- **E1, held:** `testDebugUnitTest` 7,865 rows (7,841 pass, 24 skipped), older-SDK 24: the base's 7,878 rows (run
  50306605311 at 970abaac5) each present with the same outcome, plus the 11 new `:app` tests, all pass. Street 7,848 to 7,859.
- **E3, held:** in the debug APK `OfflineBudgetRead`, `OfflineDownloadDecision`, `OfflineDownloadGateKt` and
  `OfflineRegionReconciliationKt` are in `classes2.dex` beside `GeoDistance`; `AvailabilityOfflineDownloadGate` in an `:app`
  dex (`classes12.dex`). 27 dex files, as before.
- **`:app` bytecode** (clean compiles, base and head): 1 class gone (`MapLibreOfflineMapRepository$listRegions$2$1`), 9
  added (the gate, `readStore`, `readForBudget`, `readAndStore`, `DownloadRefused`, the constant's file), 111 differing:
  every caller of `AvailabilityUiState.copy(...)` (its new field changes `copy$default`'s signature), line tables in
  `MapLibreOfflineMapRepository*`, the version string, and the gate's own files.
- **`$stable`:** `AvailabilityUiState`'s reads 8 at the base and at the head (unchanged); the new classes are held by the
  ViewModel only, so `compose-stability-shared.conf` is unchanged.
- **Stored bytes and words:** unchanged (no write path touched; the refusal and read-failure texts are today's).

**E2, the plants: held exactly.** Each plant alone, locally (section 10's classes and `:shared:jvmTest`, no `e:` line, each
restored from a saved copy and checked by `sha256sum`): P1 (2)(3)(4)(5)(6); P2 (1); P3 (2)(3) and
`aListThatCannotBeReadRefuses`; P4 (7)(8)(9), `theKeptRegionsTilesCountToo` and
`anAreaExactlyFillingWhatIsLeftIsAllowedAndOneTileMoreIsNot`; P5 (8)(9). All five together on
`tile-budget-never-passed-revert` at `25710db63`, run 50781242224: exactly (1) to (9) red in `testDebugUnitTest` ("7865 tests
completed, 9 failed") and in Street ("7835 tests completed, 9 failed"), none in the older-SDK task, no `e:` line; locally
the three common reds. No red outside the prediction.

**For Forager-iOS to pin:** commit **`fb493c2a4`** (run 50780501326), `git rev-parse fb493c2a4:shared` =
**`874394cdd0a6ff950e1afc91c058041f81044f5b`**. Later commits change only `docs/`.

**What the iPhone must change to use the gate after a re-pin** (read at Forager-iOS `origin/app`; no iOS change made):
- `OfflineMapRepository.readForBudget(): Result<OfflineBudgetRead>` is abstract: `IosOfflineMapRepository.kt` (`:63`), and
  the fakes `TestOfflineMaps` (`journal/JournalTestMode.kt:133`), `BudgetSpent` (`offline/OfflinePickerTestRun.kt:117`) and
  `Repo` (`iosTest/.../journal/OfflineMapsStateTest.kt:47`) must implement it; `IosOfflineMapRepository` should read it with
  `reconcileOfflineRegionsForBudget(...)` (same parameters as `reconcileOfflineRegions`, `:242`), returning
  `OfflineBudgetRead(regions, keptUnlistedTiles)`.
- The download entries (`offline/OfflineDownloads.kt:101`, `offline/OfflinePicker.kt:154`) call
  `decideOfflineDownload(downloadRunning: Boolean, read: OfflineBudgetRead?, candidate: Region): OfflineDownloadDecision`
  with a read made at that moment (`null` if it failed) and map `Allowed`, `DownloadRunning`, `ListUnreadable` and
  `OverBudget(estimatedTiles: Int, remainingBudget: Long)` to their behaviour and words.
- The budget figures (`journal/OfflineMapsState.kt:65`, `offline/OfflinePicker.kt:154`) use
  `remainingOfflineTileBudget(regions: Collection<OfflineRegionSummary>, keptUnlistedTiles: Long): Long`, and the used line
  adds `keptUnlistedTiles`.
