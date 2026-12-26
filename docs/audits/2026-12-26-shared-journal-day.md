# The day's records, for a new entry, into `:shared` (piece D of dispatch 2026-12-26-02)

Dispatch: `prompts/preserved/2026-12-26-02-journal-storage-shared.md` (read whole, on `records-after-173`'s worktree); its
rules are dispatch 2026-12-03-01's. The plan and the planner's rulings are in
`docs/audits/2026-12-26-shared-journal-storage.md` (section 4.D, sections 5 to 7, and section 12 on dates); the method
followed is pieces B and C's (`2026-12-26-shared-journal-finds.md`, `2026-12-26-shared-journal-entries.md`). Also read:
`CLAUDE.md` (I skipped the section its own text marks as restricted) and `.claude/skills/modular-code/SKILL.md`. The owner's
words behind the move, as the dispatch quotes them: "First release will be a finished port, so let's keep on with the
features"; "Everything except the camera"; **"Yes, start them (Recommended)"**. The planner's brief for this piece (the
planner's words, not the owner's): move the seven files "with no change to Android's behaviour, words or stored bytes".

Marks: (read) opened at the commit named; (measured) run or counted by me; (inferred) my reasoning, not checked.

## 1. Base, branch, and what was checked before anything moved

`origin/pre-main` is `cfd768478` (read, after `git fetch`): the merge of piece C (PR #546), on top of pieces A and B. Branch
`shared-journal-day` and folder `Forager/work/fg-journal-day` did not exist; both made with `git worktree add -b
shared-journal-day ... origin/pre-main`, and the branch pushed at its base.

**The seven files** (measured, `wc -l` at cfd768478: 516 lines, the plan's count). Paths under
`app/src/main/java/com/zynergylabs/forager/app/`, each to the same path under
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`, packages kept:

| File | Lines | What it needed (read) | How it is met |
|---|---|---|---|
| `domain/LocalDayRange.kt` | 68 | `java.time.LocalDate`, `ZoneId`, `ZoneId.systemDefault()`, `date.atStartOfDay(zone).toInstant().toEpochMilli()` (`:3-4`, `:57-59`) | piece A's `domain.time`: `LocalDate` and `ZoneId` (typealiases of the same classes on Android), `systemDefaultZone()`, `startOfDayEpochMillis(zone)`, whose JVM actuals are those same JDK calls (`LocalDate.jvm.kt:23`, `:27`) |
| `domain/OfflineRegionDayIndex.kt` (and `OfflineRegionMetadata`) | 54 | `Region` | already in `:shared`; unchanged |
| `data/repository/RoomOfflineRegionDayIndex.kt` | 35 | `OfflineRegionDao`, `OfflineRegionEntity`, `runCatchingCancellable` | all in `:shared`; unchanged |
| `domain/GetDerivedTripUseCase.kt` | 59 | `LocalDate`, `ZoneId`, `ZoneId.systemDefault()` (`:4-5`, `:38`); the finds', tracks' and waypoints' repositories | `domain.time`; the repositories are in `:shared` (pieces B and earlier) |
| `domain/model/DerivedTrip.kt` | 25 | `LocalDate`; `MushroomLogEntry`, `Track`, `Waypoint` | `domain.time`; the models are in `:shared` |
| `domain/GetTripReportOfflineRegionsUseCase.kt` | 37 | `OfflineMapRepository`, `isCoordinateWithinRegionTiles` | in `:shared` (the second since piece C); unchanged |
| `domain/EntryContents.kt` | 238 | `LocalDate` (`:7`, passed through at `:116`); `CartographyEntry`, `ComputeTrackStatisticsUseCase`, `WaypointDesignation` | `domain.time`; the rest in `:shared` |

Nothing contradicted the plan or the rulings: every type compiles in common code, no platform call beyond the plan's list,
no file of piece E or F was needed, and no `:app` main file changed except by losing these seven (`git diff --name-only
cfd768478 HEAD` outside `shared/` and `app/src/test`: only `app/compose-stability-shared.conf`). `AppContainer.kt` is
unchanged: every constructor keeps its parameters. No file is over 238 lines; no composition, Back or effect order is touched
(modular-code's four questions). No `://` in any moved or new file (measured).

**A fact found by asking who calls it, for the iPhone's planner.** `DerivedTrip.offlineRegions`, the list that
`OfflineRegionDayIndex` and `RoomOfflineRegionDayIndex` produce ("regions downloaded on this day"), has **no reader in
`:app`'s main code** (measured: `git grep -E '\.offlineRegions\b' -- app/src/main shared/src/commonMain`; the two
`trip.offlineRegions` in `ui/log/CartographyEntryOpening.kt:71` and `:140` are the private `TripReportCandidates`' field, which
holds `GetTripReportOfflineRegionsUseCase`'s result, "regions whose tiles cover the day"). The editor's offline maps come from
the second use case only. The day index moves as the dispatch lists it, is read on every new entry, and its result is shown
nowhere on Android.

## 2. As built (commits on `shared-journal-day`, each pushed when made)

- `2d760923b` **the renames alone**: seven files, `git mv`, 0 insertions, 0 deletions.
- `6d232978d` **the edits**: four files, 20 insertions, 10 deletions. The imports become `domain.time`'s; the two default
  zones become `systemDefaultZone()`; `LocalDayRange.of`'s two bounds become `date.startOfDayEpochMillis(zone)` and
  `date.plusDays(1).startOfDayEpochMillis(zone)`; eight KDoc lines on `LocalDayRange` say so. `foundOnKey` is still
  `date.toString()`. The other three files are byte for byte the base's.
- `d810ae7cc` **four lines appended to `app/compose-stability-shared.conf`** (section 3).
- `41199a801` **tests** (section 4). This is the commit CI ran and the one to pin.

**No seam was added.** Everything this piece needed was in piece A's `domain.time` already.

**Stored bytes and words.** These files write nothing: they read. The one text they form is the finds' day key,
`date.toString()`, unchanged and the JDK's on Android. The millisecond bounds are the same JDK calls, reached through one more
function. No user-facing word is in any of the seven files.

## 3. `$stable` and `:app`'s bytecode (measured)

Clean `:app:compileDebugKotlin` at the base (`cfd768478`) and at the head, classes compared file by file, and the Compose
compiler's reports written outside the tree by a Gradle init script (nothing in the repository was edited for it).

**The moved classes at the base** (`javap -p -c` on `:app`'s debug classes): 30 class files left `:app`, all declared in the
seven files; none was added. 13 of them carry a `$stable` field:
- **read 0** (a `<clinit>` that stores nothing): `EntryContents`, `EntryIncludedCounts`, `EntryWaypointItem`,
  `EntryOfflineMapItem`, `GetDerivedTripUseCase`, `OfflineRegionMetadata`;
- **read 8** (`bipush 8`): `EntryTrackItem`, `EntryFindItem`, `EntryTrackWithWaypoints`, `LocalDayRange`, `DerivedTrip`,
  `GetTripReportOfflineRegionsUseCase`, `RoomOfflineRegionDayIndex`.

**What was appended, and what was not.** Four lines: `EntryContents`, `EntryIncludedCounts`, `GetDerivedTripUseCase`,
`OfflineRegionMetadata`. **`EntryWaypointItem` and `EntryOfflineMapItem` also read 0 and are not listed**, because listing
them changed `:app` further from the base, not nearer (measured, three configurations):

| Configuration | `:app` class files that differ from the base (beyond the two that hold the version string) | What differs |
|---|---|---|
| no line added | `CartographyEntryEditScreenKt`, `CartographyEntryReportScreenKt`, `CartographyScreenKt`, `EntryContentsPanelKt` | as the next row, and `EntryContentsPanel`'s `contents` parameter is compared with `changedInstance` where the base's run-time check chose `changed` |
| **the four lines (committed)** | the same four | only what is listed under "the four files" below |
| all six that read 0 | the same four | as the row above, and **three row lambdas in `EntryContentsPanel` (`{ setIncluded(waypoint, it) }` twice, and the offline map's) are remembered with `changed` (equals) where the base used `changedInstance` (identity)** |

So a line in this file does more than restore a run-time `$stable` of 0: it also makes every remembered lambda that captures
the class compare it by `equals`, which the base did not do for a class whose stability it read at run time. For these two
classes nothing in `:app` needs the line (their rows are passed to `ItemRow(item: EntryItem)`, which gets no stability bit
for them at the head with or without the line), so they are left out. **This is a choice for the planner to confirm**: the
file's header says a class that read 0 is listed; two that read 0 are not, for the measured reason above. Whether pieces B
and C's lines had the same effect on lambdas was not looked at here.

**The four files that differ, with the four lines** (base against head, `javap -c`, jump targets normalised):
- `EntryContentsPanelKt`: the `contents: EntryContents` parameter was compared with `changed` or `changedInstance` by a bit
  its caller passed (`EntryContents.$stable`, 0, so `changed`); now `changed`, fixed at compile time. The five `ItemRow` calls
  no longer pass their item's `$stable` (`EntryTrackItem`, `EntryWaypointItem` twice, `EntryFindItem`,
  `EntryOfflineMapItem`).
- `CartographyEntryEditScreenKt` and `CartographyEntryReportScreenKt`: the `candidates: DerivedTrip?` parameter was compared
  by the same run-time choice (`DerivedTrip.$stable`, 8, so `changedInstance`); now `changedInstance`, fixed. One `remember`
  key on it in each loses its run-time guard and calls `changed` as the guard did when the bit was set. The edit screen no
  longer passes `EntryContents.$stable` (0) to the panel.
- `CartographyScreenKt`: no longer passes `DerivedTrip.$stable` to those two screens.
- Counts in those four files, base/head: `skipToGroupEnd` 14/14, 15/15, 14/14, 4/4, so **no skip path is lost**;
  `changedInstance` 31/31, 26/26, 55/55, 21/20; `Composer.changed` 49/48, 58/57, 92/92, 20/20.

**The Compose reports, base against head.** Composables: three parameter lines differ and nothing else: `candidates:
DerivedTrip?` (twice) from decided-at-run-time to `unstable`, and `contents: EntryContents` to `stable`, each the value it
had at run time. Module metrics: skippable composables 1,002 and 1,002; restartable 1,432 and 1,432; known-stable arguments
19,103 to 19,104, known-unstable 157 to 164, decided-at-run-time 1,044 to 1,036; classes with inferred stability 974 to 961
(the 13 that left).

**One effect that remains, which no line in the file can hold; the owner's to accept.** At the base an `ItemRow` given a
track's or a find's item was told by its caller that the item was unstable (`EntryTrackItem.$stable` and
`EntryFindItem.$stable`, both 8) and compared it by identity. At the head the caller passes no bit for a class from
`:shared`, so `ItemRow` compares those two kinds of item with `equals`. Read from the bytecode, the row's decision to redraw
is still the same in every case: the same row is also given `{ setIncluded(item, it) }`, a lambda remembered on the item's
identity in both builds, so a new but equal item still gives the row a new lambda and the row still redraws; an identical
item skips in both. (inferred from reading the bytecode; not run on a phone, and no test can see a recomposition count.) The
waypoint's and the offline map's rows were compared with `equals` at the base (their `$stable` was 0) and still are.

## 4. Tests

CI runs no `:shared` test task, so no Android test left `:app`: `LocalDayRangeTest` 6, `GetDerivedTripUseCaseTest` 6,
`GetTripReportOfflineRegionsUseCaseTest` 5 and `EntryContentsTest` 7 stay by name and are untouched.

**New in `:app`, so CI runs them** (both classes run green at the base `cfd768478` first, in a base worktree, 4 of 4 and 8
of 8; and green at the head):
- `data/repository/DayRecordsDatabaseTest` (4, Robolectric's Room): a record at the last moment before a day, at its first
  moment, at its last moment and at the next midnight, for offline maps, waypoints and finds; every stored field of a
  region read back; a track across midnight in both days and no other. **Why:** before it, nothing in `:app` read
  `RoomOfflineRegionDayIndex` for a region of another day (`GetDerivedTripUseCaseTest` has one region, on its own day), so a
  day index that returned every region would have turned nothing red.
- `domain/GetDerivedTripUseCaseReadsTest` (8, fakes): all four reads are asked for the same day (8 March 2026 in Los
  Angeles, 23 hours long), what they return is passed on whole with drafts, and each failed read fails the day. **Why:**
  against a real database no read can be made to fail, and the range each read was given cannot be seen. Its expected
  bounds are `java.time`'s, worked out in the test and not through `LocalDayRange`.

**New in `shared/src/commonTest`** (for Forager-iOS's `jvmTest` and `iosSimulatorArm64Test`; here `:shared:jvmTest`):
`LocalDayRangeCommonTest` 7 (every expected millisecond printed by `java.time`, JDK 21.0.13.1, tzdata 2026f, for Los
Angeles, UTC and Kolkata), `GetTripReportOfflineRegionsUseCaseCommonTest` 7, `EntryContentsCommonTest` 9,
`GetDerivedTripUseCaseCommonTest` 8, and **`DayRecordsRoomContract` (4, abstract: Forager-iOS subclasses it with a fresh
database per test; it runs nowhere in this repository)**. Fakes are named with a `Day` prefix. Positions are within 0.01 of
0,0, or on the equator at the antimeridian for "far away"; the "just outside" cases ask at zoom 18, where a 1 km area's box
is wider than a tile and the case can fail.

## 5. Predictions (committed before the head's CI run was read and before any plant ran)

**E1, head** (run 51925369011, `workflow_dispatch` on `shared-journal-day` at `41199a801`). Baseline: the `push` run on
`pre-main` at `cfd768478`, run 51922414254 (in progress as this is written). Every base row present with the same outcome,
plus exactly 12 added, all pass: `DayRecordsDatabaseTest` 4 and `GetDerivedTripUseCaseReadsTest` 8. The older-SDK task
unchanged. Street: its base count plus 12. No `e:` line. Every other job green.

**E3, head.** In the debug APK every class declared in the seven files is in the dex that holds `:shared`'s classes (beside
`GeoDistance`) and in no `:app` dex; nothing else leaves `:app`. Whether D8 adds or drops a synthetic class is not
predicted; any is named.

**E2, the plants**: five commits on `shared-journal-day-revert`, on top of `41199a801`, never to merge, run together in one
CI run. For each I read every test that reaches the planted line (the searches are named), so a red outside these lists is
a miss to be named.

- **P1, a day that is always 24 hours:** `LocalDayRange.of` sets `startOfNextDay = startOfDay + 86_400_000L`. It changes a
  range only on a day that is not 24 hours long in the zone asked. Tests that pass a zone to the moved code: `LocalDayRangeTest`,
  `GetDerivedTripUseCaseTest`, and the two new classes (`git grep 'ZoneId.of('` over `app/src/test`; the other hits do not
  call it). Red:
  - `LocalDayRangeTest` "a spring-forward DST transition day spans 23 hours, not a naive 24" ("expected:<PT23H> but
    was:<PT24H>");
  - `LocalDayRangeTest` "a fall-back DST transition day spans 25 hours, not a naive 24" ("expected:<PT25H> but was:<PT24H>");
  - `GetDerivedTripUseCaseReadsTest` "all four reads are asked for the same local day, a 23-hour one" (the three ranges
    read `1772956800000..1773043200000` for `1772956800000..1773039600000`);
  - `GetDerivedTripUseCaseReadsTest` "a failed tracks read fails the day, it is not an empty list" (its second assertion,
    the same range).
  Green: `GetDerivedTripUseCaseTest`'s DST waypoint case (00:05 is inside both the 23-hour and the 24-hour range, and the
  day before is an ordinary day); `DayRecordsDatabaseTest` (5 August). **In CI the default zone is taken to be UTC** (the
  workflow sets none), so "with no zone given the day is the phone's own" stays green there; **on the rig, whose zone is
  America/Los_Angeles, it goes red too** (8 March is 23 hours there).
- **P2, every region asked at one zoom:** `GetTripReportOfflineRegionsUseCase` asks at
  `OfflineMapRepository.MAX_ZOOM.toInt()` (15) in place of `region.maxZoom.toInt()`. Every other region that reaches this
  use case in a test has `maxZoom = 15.0` or the list is empty (read: `NetworkFixExclusionPerConsumerTest.kt:287`,
  `JournalPendingDeleteTest.kt:1504-1505`; the stub repositories of the eight other classes that build it each list no
  region). Not traced: a test that builds the whole `AppContainer` and opens an entry's editor over regions of another zoom;
  none is known. Red:
  - `GetTripReportOfflineRegionsUseCaseTest` "each region is tested at its own maxZoom, and a coarser maxZoom is at least
    as inclusive" (expected the coarse region, was `[]`).
- **P3, a day index that returns every region:** `RoomOfflineRegionDayIndex` reads `dao.getAll()`. No main code reads its
  result (section 1), so only a test that reads a derived trip's `offlineRegions` can see it. Red:
  - `DayRecordsDatabaseTest` "the offline maps of a day are those downloaded in it, first moment in, next midnight out"
    ("expected:<[2, 3]> but was:<[1, 2, 3, 4]>");
  - `DayRecordsDatabaseTest` "a day's records are that day's only, draft finds included" ("expected:<[2]> but was:<[1, 2,
    4]>").
  Green: `GetDerivedTripUseCaseTest`'s region case and `DayRecordsDatabaseTest`'s field case (one region, on its day).
- **P4, a failed waypoints read becomes an empty list:** `GetDerivedTripUseCase` reads the waypoints with `.getOrElse {
  emptyList() }`. No other test makes a day read fail (`git grep` for a failing `getForDay` in `app/src/test`: four hits,
  each `error("not used")` in a fake of another use case). Red:
  - `GetDerivedTripUseCaseReadsTest` "a failed waypoints read fails the day" ("expected same:<java.lang.IllegalStateException:
    waypoints> was not:<null>").
- **P5, a walk's Start and End counted as waypoints:** `EntryContents.included` counts every included waypoint item,
  without `it.designation == null`. The panel's summary line is read in `EntryDataScreensTest` only (`git grep
  ENTRY_SUMMARY_LINE_TAG`). Red:
  - `EntryContentsTest` "the included counts leave out a track's own Start and End" (`waypoints=2` expected, `waypoints=4`);
  - `EntryContentsTest` "left-out items are not counted, and the group says some or all are left out" (`waypoints=0`
    expected, `waypoints=2`);
  - `EntryContentsTest` "new items are listed at the top only, each in the group whose switch settles it" ("a new item is
    not counted as included expected:<2> but was:<4>");
  - `EntryDataScreensTest` "the panel opens on its summary, with its groups closed and the owner's words" (the line reads
    "In this entry: 1 track, 4 waypoints, 1 find");
  - `EntryDataScreensTest` "touches across an item's switch change that item only" (at its first touch: "1 track, 3
    waypoints, 1 find" for "1 track, 1 waypoint, 1 find");
  - `EntryDataScreensTest` "an item new since the last save is flagged at the top, and Include settles it" ("1 track, 4
    waypoints, 1 find").
  Green: `EntryContentsTest` "with no candidates loaded ..." (4 either way); `EntryDataScreensTest` "touches across a group's
  switch ..." (with the track's group left out, only the loose waypoint is included: "1 waypoint, 1 find" either way);
  `EntryLabelsTest` (it gives the line its counts directly).
- **Totals in CI:** 4 + 1 + 2 + 1 + 6 = **14 red in `testDebugUnitTest`**, the same 14 in Street, none in the older-SDK task,
  no `e:` line.
- **Locally, `:shared:jvmTest` on the revert worktree, 10 red:** P1 `LocalDayRangeCommonTest.aSpringForwardDayIs23HoursLong`
  and `aFallBackDayIs25HoursLong`, `GetDerivedTripUseCaseCommonTest.allFourReadsAreAskedForTheSameLocalDay` and
  `aFailedTracksReadFailsTheDayNotAnEmptyList`; P2 `GetTripReportOfflineRegionsUseCaseCommonTest.eachRegionIsAskedAtItsOwnTopZoom`
  and `aPointJustOutsideASmallRegionsTilesIsLeftOutNotTriviallyKept` (at zoom 15 that point shares a tile with the area); P3
  none (the contract does not run here); P4 `GetDerivedTripUseCaseCommonTest.aFailedWaypointsReadFailsTheDay`; P5
  `EntryContentsCommonTest`'s three (`theIncludedCounts...`, `leftOutItems...`, `newItems...`).
- **Not observable here:** `DayRecordsRoomContract` on P3 in Forager-iOS (its first and third cases); shown here only
  through its `:app` twin.
