# The Journal shell's list and filter rules into `:shared`: piece F of the journal's storage (dispatch 2026-12-26-02)

Dispatch: `prompts/preserved/2026-12-26-02-journal-storage-shared.md` on `records-after-173`; its rules are dispatch
2026-12-03-01's. The plan and the planner's rulings this piece builds on are in
`docs/audits/2026-12-26-shared-journal-storage.md` (section 4 F, sections 5 to 7, section 12). The method is the one accepted
for pieces B and C (`2026-12-26-shared-journal-finds.md`, `2026-12-26-shared-journal-entries.md`). The planner's brief for
this piece (relayed 2026-12-26): keep each cut type's package as it is today unless that cannot compile; words move byte
for byte and are pinned by test before the move; append only to `app/compose-stability-shared.conf`.

Marks: (read) opened at the commit named; (measured) run or counted by me; (inferred) my reasoning, not checked.

## 1. Base, and what moved

**Base and branch.** `origin/pre-main` is `8dd595bac` (read, after `git fetch`), the merge of routing's move 2 (PR #547) on
top of pieces A, B and C. Branch `shared-journal-shell` cut from it in `Forager/work/fg-journal-shell`, pushed at its base.

**Two files moved whole** (`git mv`, R100, commit `925fe75be`), each to the same path under
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`:
- `ui/log/RecordsLogbook.kt` (75 lines): `TimedRecord`, `LogbookSection`, `buildRecordsLogbook` (the All list).
- `domain/PendingDelete.kt` (88 lines): `PendingDelete`, `PendingDeleteSlot`, `withoutPending`. No line of it changed.

**Cut out of Compose files** (commit `ce1a0559d`; line numbers read at `8dd595bac`), into new files under
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/ui/log/`, package `com.zynergylabs.forager.app.ui.log` kept:

| Declaration | Cut from (`app/.../ui/log/`) | Now in (`shared/.../ui/log/`) |
|---|---|---|
| `RecordType` | `RecordTypeStyle.kt:11` | `RecordType.kt` |
| `RecordsSubTab` | `RecordsTab.kt:486` | `RecordsSubTab.kt` |
| `DEFAULT_RECORDS_FILTER` | `JournalScreenState.kt:116` | `RecordsSubTab.kt` |
| `RecordsSubTab.recordType()`, `chipLabel()` | `RecordsFilterChips.kt:164`, `:172` | `RecordsSubTab.kt` |
| `RecordsFilterCounts` | `RecordsFilterChips.kt:39` | `RecordsFilterCounts.kt` |
| `JournalTopTab` ("Entries", "Records") | `JournalSwitch.kt:41` | `JournalTopTab.kt` |
| `EntriesViewMode` | `JournalScreenState.kt:119` | `EntriesViewMode.kt` |

Every cut line is in its new file unchanged but for the word `internal` (measured: of the 82 lines removed from `:app`, 73
are not blank, and each of the 73 is found in the new files after `internal ` is taken off; no line was added to `:app`).
Each KDoc came with its declaration. The new files are named after what they hold and not after the files they were cut
from, because a second `RecordsFilterChips.kt` or `JournalScreenState.kt` in the same package would make a second
`RecordsFilterChipsKt` or `JournalScreenStateKt` class beside `:app`'s.

**Stays in `:app`** (read): the chip icons (`chipIcon()`), every test tag, `RecordTypeStyle` and `RecordTypeColors`, the
`JournalScreenState` holder and its saver, `RecordsChipRowMetrics`, the composables, and which list each chip shows
(`RecordsTab.kt`).

**The edits to the moved code** (`ce1a0559d`), all of them:
- `internal` taken off `TimedRecord`, `LogbookSection`, `buildRecordsLogbook` and the seven cut declarations: `:app` is
  another module now. Nothing was renamed.
- `RecordsLogbook.kt`: the finds' date key `{ it.foundOn }` is `{ it.foundOn.toEpochDay() }`, as section 12 of the plan
  rules (the common `LocalDate` has no `Comparable`), with two KDoc lines saying so. The sort is the same stable
  `sortedWith`; the second key is unchanged.

**No `:app` import changed, and no other `:app` main file changed** (measured: `git diff --stat 465c83ce4 ce1a0559d --
app/src/main` lists the two renames out and the five files cut from, 0 insertions). The kept package compiled at the first
attempt; nothing here needed the stop the brief named.

**Files of pieces D, E and routing:** none touched. The only shared file is `app/compose-stability-shared.conf` (five lines
appended at its end, section 3).

**Modular code.** No file over 800 lines is touched. The five `:app` files only lose lines (`RecordsTab.kt` 489 to 480,
`RecordsFilterChips.kt` 204 to 165, `JournalScreenState.kt` 119 to 103, `JournalSwitch.kt` 56 to 41, `RecordTypeStyle.kt` 52
to 49). The new files are 7 to 44 lines, one job each. No composition, Back or effect order is touched.

## 2. Commits, in order (each pushed when made)

- `465c83ce4` **tests first, on the code as it was**: `JournalShellRulesPinTest` (10) in `:app`: the switch's and chips'
  words with their constant names in declared order; each chip's kind; `DEFAULT_RECORDS_FILTER` and `EntriesViewMode`'s
  names; the counts (All is none when finds are); the saver's stored list (`["RECORDS", "OFFLINE_MAPS", "ALBUM", "true"]`)
  and its restore; the All list's date order across months, years, year 0 and year 10000; its order among finds of one
  day with one time or none; a pending delete hidden from the list, the count and the All list. Green there (10 of 10),
  with `RecordsLogbookTest` (5) and `PendingDeleteSlotTest` (8).
- `925fe75be` **the renames alone**: 2 files, `git diff --stat -M` 0 insertions, 0 deletions, both R100. This commit does
  not compile by itself (as in the earlier pieces): the moved `RecordsLogbook.kt` is still `internal` and names
  `RecordType`, still in `:app`.
- `ce1a0559d` **the cuts and edits**, and the five lines of `app/compose-stability-shared.conf`.
- `0ba609825` **the common tests** in `shared/src/commonTest`: `ui/log/ShellWordsAndCountsCommonTest` (6),
  `ui/log/ShellRecordsLogbookCommonTest` (9: the five of `RecordsLogbookTest`, each section holding only its own kind, the
  date order, the order among equals, a pending delete hidden), `domain/ShellPendingDeleteSlotCommonTest` (9: the eight of
  `PendingDeleteSlotTest`, and the same record pended twice). The Android tests stay in `:app` by name. No coordinate
  other than 0,0 and no address is in any of them.

## 3. `$stable` and bytecode (measured)

Clean `:app:compileDebugKotlin` at the base (`465c83ce4`, main sources as `8dd595bac`) and at the edits, with Compose
reports switched on by two local-only lines in `app/build.gradle.kts` (removed before every commit; `git diff` of that file
empty). Classes compared with `javap -p -c`.

**The moved classes in `:app` at the base.** With a `$stable` field: `RecordsFilterCounts` 0, `LogbookSection` 0,
`TimedRecord.WaypointRecord` 0, `TimedRecord.OfflineRegionRecord` 0, `PendingDelete` 0 (the report: "runtime stability =
Parameter(T)", stable when its type argument is); `TimedRecord.TrackRecord` 8 and `PendingDeleteSlot` 8. The four enums and
the `TimedRecord` interface have no `$stable` field.

**The lines appended** are the five that read 0:
```
com.zynergylabs.forager.app.domain.PendingDelete<*>
com.zynergylabs.forager.app.ui.log.LogbookSection
com.zynergylabs.forager.app.ui.log.RecordsFilterCounts
com.zynergylabs.forager.app.ui.log.TimedRecord.OfflineRegionRecord
com.zynergylabs.forager.app.ui.log.TimedRecord.WaypointRecord
```
`TrackRecord` and `PendingDeleteSlot` are not listed (unstable in `:app`). Without the lines (measured, a compile of its
own), `RecordsFilterChipRow`'s `counts` parameter is compared with `changedInstance` in place of `changed`; with them it
is as at the base.

**`<*>`, not `<_>`, and a finding outside this piece.** I first wrote `PendingDelete<_>` after piece B's two lines
(`Feature.Present<_>`, `Observed.Recorded<_>`, which that report describes as "stable when their type argument is").
Measured, `<_>` does the opposite: the classes report then read `stable val pendingDelete: PendingDelete<CartographyEntry>?`,
`PendingDelete<MushroomLogEntry>?` and `PendingDelete<Track>?`, which were `unstable` at the base. With `<*>` all three read
`unstable` again and the stable ones (`PendingDelete<Waypoint>`, `<GalleryPhoto>`, `<OfflineRegionSummary>`) read `stable`,
the base's run-time result. No class's bytecode differs between the two forms here (measured), so nothing in this piece
depended on it. **Not mine to change, for the planner:** piece B's two `<_>` lines make `Feature.Present<T>` and
`Observed.Recorded<T>` stable whatever `T` is; whether any `T` in use is unstable I did not trace.

**`:app` classes, base against head** (3,281 to 3,261 in `app/build/tmp/kotlin-classes/debug`): 20 left `:app`, all
declared in the moved and cut code (listed in section 5, E3); none new. 15 differ in bytes, 9 in `javap` text:
- `AppUserAgent`, `AvailabilitySettingsUiKt`: the version string only, as in every earlier move.
- `JournalScreenStateKt`: loses `DEFAULT_RECORDS_FILTER` and its getter. `JournalScreenState` and `RecordsTabKt` call
  `RecordsSubTabKt.getDEFAULT_RECORDS_FILTER()` in its place (four call sites).
- `RecordsFilterChipsKt`: loses `recordType` and `chipLabel`, and calls `RecordsSubTabKt`'s; `RecordsLogbookListKt` calls
  `RecordsSubTabKt.chipLabel`. Source positions in Compose's strings move with the cut lines.
- `RecordTypeStyle`: source positions only.
- `AvailabilityOfflineRegionDeletes`: its `$stable` was read at run time from `PendingDeleteSlot.$stable` (8) and is now
  the constant 8. The same value.
- `RecordsTabKt`: where it read `RecordsFilterCounts.$stable` (0) at run time it now has the constant 0 (three places).
- `RecordsLogbookListKt`: the section row lambda took `LogbookSection.$stable` (0) at run time to choose between
  `changed` and `changedInstance`; it now calls `changed` directly, which is what 0 chose.
- The six that differ in bytes only (`JournalSwitchKt`, `RecordTypeColors`, `RecordsChipRowMetrics`, its `Companion`, and
  two lambdas of the cut files) have the same `javap` text: line numbers.

**No `:app` class's `$stable` changes value, no parameter turns unstable, and no lambda loses its skip path.** Compose's
composables report differs in one line: `section: LogbookSection` (decided at run time, to stable) reads `stable section:
LogbookSection`. The classes report differs only where the moved classes are no longer `:app`'s own, and in
`AvailabilityOfflineRegionDeletes` ("Runtime(PendingDeleteSlot)" to "Unstable", the value above).

**The moved classes themselves, `:app` at the base against `:shared` at the head** (`javap -p -c`, all 20): the same
bytecode but for (a) the `$stable` field and its initialiser, which `:shared` has no Compose compiler to write; (b) the
"Compiled from" name of the seven cut classes; (c) in the finds' date comparator, `LocalDate.toEpochDay()` and
`Long.valueOf` before the compare, twice. New in `:shared`: `RecordsSubTabKt` and `RecordsSubTabKt$WhenMappings` (the two
functions and the default, which were in `RecordsFilterChipsKt` and `JournalScreenStateKt`); its strings read "All",
"Finds", "Tracks", "Waypoints", "Offline maps".

## 4. Predictions (written before the head's CI run and before any plant ran, here or in CI)

**E1, head.** Baseline: the `push` run on `pre-main` at `8dd595bac` (run 51930320661, in progress as this is written; read
when done). Head: every base row present with the same outcome, plus exactly 10 added, all pass (`JournalShellRulesPinTest`'s
ten). The older-SDK task unchanged. Street: its base plus 10. No `e:` line.

**E3, head.** In the debug APK these 20 classes are in the dex that holds `:shared`'s classes (beside `GeoDistance`) and
in no dex of `:app`'s: `domain/PendingDelete`, `PendingDeleteKt`, `PendingDeleteSlot`; `ui/log/EntriesViewMode`,
`JournalTopTab`, `LogbookSection`, `RecordType`, `RecordsFilterCounts`, `RecordsFilterCounts$WhenMappings`,
`RecordsLogbookKt` and its five `$inlined$` comparators, `RecordsSubTab`, `TimedRecord` and its three records. New there:
`RecordsSubTabKt`, `RecordsSubTabKt$WhenMappings`. Nothing else leaves `:app` and nothing else is new: the class count
goes up by 2.

**E2, the plants.** Each is one commit on `shared-journal-shell-revert`, run in CI one at a time (each on top of the
head with the plant before it reverted by a commit), and locally on `:shared:jvmTest`. I read each test named below
before naming it.

- **P1, a chip that counts the wrong kind** (the dispatch's "a filter chip that lets a wrong kind through", as a rule
  that exists: plan section 9, item 3): `RecordsFilterCounts.of` returns `tracks` for `RecordsSubTab.WAYPOINTS`.
  Red, 4: `JournalShellRulesPinTest` "each chip counts its own kind and All counts every kind" (`[17, 2, 3, 3, 7]` for
  `[17, 2, 3, 5, 7]`) and "with no count of finds, Finds and All show none and the other chips keep theirs"
  (`[null, null, 3, 3, 7]`); `RecordsFilterChipsTest` "the chip row shows All, Finds, Tracks, Waypoints and Offline maps in
  that order, with counts matching the data, Finds selected" (the Waypoints chip reads 1, its fixture's one track, not
  2); `JournalPendingDeleteTest` "a pending waypoint is gone from its chip count, from All, and from All's count" (its
  first assertion: the chip reads 0, the fixture has no track). Green: `TrackDeleteTest`'s Tracks chip counts,
  `JournalPendingDeleteTest`'s Offline maps and Finds counts, and the chip row's width tests
  (`RecordsChipRowScrollTest` gives its own counts, one track and one waypoint). Locally in common:
  `ShellWordsAndCountsCommonTest.eachChipCountsItsOwnKindAndAllCountsEveryKind` and
  `withNoCountOfFindsBothFindsAndAllShowNoneAndTheOtherChipsKeepTheirs`.
- **P2, the All list's finds oldest day first** (the one line this piece edited): `compareByDescending<MushroomLogEntry>
  { it.foundOn.toEpochDay() }` becomes `compareBy`. Red, 5: `RecordsLogbookTest` "sections come in chip order ..." (`[F-old,
  F-new]`) and "finds on one day go by the time they were found ..." (`older-day` first); `JournalShellRulesPinTest` "the All
  list's finds go by date across months, years and the year 10000, newest first" and "the All list's finds of one day with
  one time, or with none, keep the order they came in" (`older-b`, `older-a` first); `RecordsFilterChipsTest` "All shows
  every committed record grouped by kind ..." ("the logbook's reading order": F3, of the older day, before F1 and F2).
  Green: `JournalShellRulesPinTest`'s pending-delete case (one day), `JournalPendingDeleteTest`'s and
  `JournalPageSlideTest`'s find tiles in All (found by tag, scrolled to), `RecordsFilterChipsTest`'s badge and
  find-report cases (by tag). Locally in common: `ShellRecordsLogbookCommonTest`'s
  `sectionsComeInChipOrderEachNewestFirstWhateverTheInputOrder`,
  `findsOnOneDayGoByTheTimeFoundNewestFirstAndAFindWithNoTimeComesAfterInInputOrder`,
  `findsGoByDateAcrossMonthsYearsAndTheYear10000NewestFirst`, `findsOfOneDayWithOneTimeOrWithNoneKeepTheOrderTheyCameIn`.
- **P3, the All list's sections holding the wrong kind:** in `buildRecordsLogbook` the tracks go into the section typed
  `RecordType.WAYPOINTS` and the waypoints into the one typed `RecordType.TRACKS` (the two `type =` arguments exchanged).
  Red, 3: `RecordsLogbookTest` "sections come in chip order ..." (types `[FINDS, WAYPOINTS, TRACKS, OFFLINE_MAPS]`) and "a
  kind with no records is left out, header and all" (`[TRACKS, OFFLINE_MAPS]`); `RecordsFilterChipsTest` "All shows every
  committed record grouped by kind ..." ("the logbook's reading order"). Green: `RecordsLogbookTest`'s same-millisecond
  case (one section, read by id), `JournalShellRulesPinTest` (finds sections only), and the All rows found by tag in
  `JournalPendingDeleteTest`, `TrackDeleteTest`, `RecordDetailsSheetTest` and `OfflineMapDeleteButtonTest` (a row's tag
  comes from its record, not its section). Locally in common: `ShellRecordsLogbookCommonTest`'s
  `sectionsComeInChipOrderEachNewestFirstWhateverTheInputOrder`, `eachSectionHoldsOnlyItsOwnKind`, `aKindWithNoRecordsIsLeftOut`.
- **In each CI run:** the reds above in `testDebugUnitTest` and the same in Street; none in the older-SDK task; no `e:`
  line. Any other red is a miss, to be named with its cause.
- **Not planted:** the pending-delete rule (`withoutPending`, `PendingDeleteSlot`). Its file moved with no line changed,
  and a plant there turns red across the Journal's, the map's and three ViewModels' tests, more than I could read one by
  one before predicting. Its tests are unchanged in `:app` and copied to common.
