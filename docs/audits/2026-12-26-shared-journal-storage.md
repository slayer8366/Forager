# The journal's storage into `:shared`: pre-build report (dispatch 2026-12-26-02)

Dispatch: `prompts/preserved/2026-12-26-02-journal-storage-shared.md` on `records-after-173`, read whole; its rules are those of
dispatch 2026-12-03-01, "## Rules", read the same way. Intent RECORD -2333 (same branch), read beside -2332 (routing). Read as
well: `CLAUDE.md` (the section its own text marks as restricted skipped) and `.claude/skills/modular-code/SKILL.md` at
`origin/pre-main`. For the form: dispatch 2026-12-18-01 and its report `docs/audits/2026-12-18-shared-offline-maps.md`, and
`docs/audits/2026-12-21-tile-budget-never-passed.md`. The iPhone side read only: Forager-iOS `origin/app` at 9873677, and the
iPhone planner's gap survey `notes/ios-prebuild/2026-12-26-port-gap.md` with its Journal part `part-B-journal.md` on the rig
(Journal sections read, not copied). The routing coder's pre-build report (`shared-routing` b6b0abc2f,
`docs/audits/2026-12-26-shared-routing.md`) was read for section 8 only.

The owner's words, as the dispatch quotes them (Forager-iOS, 2026-12-26): "First release will be a finished port, so let's keep
on with the features"; asked what that takes in, "Everything except the camera"; and on the Android-side moves, **"Yes, start
them (Recommended)"**: "Forager coders begin with routing and the journal's storage, pre-build report first. Nothing merges into
pre-main without your word." The list of what moves and the sentence "Android's behaviour, its words and its stored bytes do not
change" are the dispatch's (the planner's).

Marks: (read) opened at the commit named; (measured) counted by me with `wc -l`, `grep -c` or `git grep -l`; (inferred) my
reasoning, not checked.

**Outcome of this report: stopped before anything moves.** Nothing is staged, moved or renamed on this branch; this file is its
only commit, not pushed (the planner's instruction for this step). The move is possible without changing Android's behaviour,
words or stored bytes, but **one decision gates every piece** (section 3, Q1): how `java.time.LocalDate`, which every journal
model carries, is given to common code. Proposed: six pieces, merged one by one (section 6).

## 1. Base and branch

- `origin/pre-main` is `88cea1aa5` (read, `git rev-parse` after `git fetch origin pre-main records-after-173`), the merge of PR #542.
- Branch `shared-journal-storage` did not exist (local or remote) and neither did `Forager/work/fg-journal-storage` (checked);
  both made with `git worktree add -b shared-journal-storage ... origin/pre-main`.
- Paths below are under `app/src/main/java/com/zynergylabs/forager/app/` unless they start with `shared/` (then
  `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/`) or `ios:` (Forager-iOS `origin/app` 9873677).

## 2. What is already in `:shared`, and what the iPhone reads from it (so nothing moves twice)

**In `:shared` today (read):** every journal table's entity and DAO: `data/local/CartographyEntryEntity.kt` (202 lines: the entry
and its five ref tables plus `cartography_entry_track_paths`), `CartographyEntryDao.kt` (252), `MushroomLogEntryEntity.kt` (185),
`MushroomLogDao.kt` (145), `LogPhotoEntity.kt` (58, with `LogEntryPhotoCrossRef`), `PlannedTripEntity.kt`, the 21 migrations and
`ForagerDatabase`. The deletes and the draft commit are already DAO transactions in `:shared`:
`CartographyEntryDao.upsertEntryWithRefs` (`:113`), `deleteEntryAndRefs` (`:136`), `MushroomLogDao.deleteEntryAndCrossRefs`
(`:93`), `commitDraft` (`:112`), `deletePhotoAndCrossRefs` (`:141`). Also shared: `Track`, `Waypoint`, `LatLng`, `Region`,
`TrackRepository`, `WaypointRepository`, `RoomTrackRepository`, `RoomWaypointRepository`, `RoomKeptTrackPathRepository`,
`DeleteTrackUseCase`, `OfflineRegionSummary`, `ErrorLog`, `runCatchingCancellable`. The dispatch's "The database, its tables and
all migrations are already in `:shared`" holds.

**Not in `:shared` (read):** no domain model, repository interface, Room repository or use case of entries, finds or photos. The
mappers that turn rows into domain values and back are in `:app` only
(`data/repository/RoomMushroomLogRepository.kt`, `RoomCartographyEntryRepository.kt`).

**What the iPhone reads today (read at ios: 9873677):**
- tracks: `RoomTrackRepository(database.trackDao())` (ios: `app/src/iosMain/.../data/ForagerRepositories.kt:49`);
- waypoints: `RoomWaypointRepository(database.waypointDao())` (`:50`);
- offline regions: its own `IosOfflineMapRepository` over the shared `OfflineRegionDao` (ios: `.../journal/JournalProcess.kt:138`,
  `.../offline/IosOfflineMapRepository.kt:58`) with the shared reconciliation and staleness;
- `cartographyEntryDao()` **only** for `RoomKeptTrackPathRepository` inside the shared `DeleteTrackUseCase`
  (ios: `.../journal/IosTrackActions.kt:46-53`): deleting a track copies its path into `cartography_entry_track_paths` for every
  entry that kept it. The iPhone deletes no entry, find or photo; `git grep -i -E 'cartography|mushroom|LogPhoto|countEntriesReferencing'`
  in ios: `app/src/commonMain`, `app/src/iosMain` finds nothing else.

So none of the files proposed below is already shared or already rebuilt on the iPhone; nothing moves twice. The iPhone's own
"Tracks | Offline maps" switch (ios: `.../journal/JournalState.kt:24`) and its own track swipe-and-undo are iPhone code; Android's
`PendingDeleteSlot` (section 4, piece F) would be a second copy of that rule if both kept theirs (inferred; the iPhone's
planner's call whether to adopt it).

## 3. The decision that gates every piece: `java.time` in common code

Every journal model carries `java.time.LocalDate` (read): `domain/model/CartographyEntry.kt` (`date`, `FindDecision.foundOn`),
`MushroomLogEntry.kt` (`foundOn`), `SporePrintSection.kt:41` (`readOn`), `DerivedTrip.kt:20`, `domain/EntryContents.kt:116`,
`GetJournalEntryHighlightsUseCase.kt:12`. `:shared` has no date library (read, `shared/build.gradle.kts:47-58`: Room,
coroutines, atomicfu). `java.time.LocalDate` appears in 59 `app/src/main` files and 167 `app/src/test` files (measured,
`git grep -l`); the journal models are named in 71 main and 94 test files (measured).

**The stored bytes it makes** (read): `foundOn`, `sporePrintReadOn` (`RoomMushroomLogRepository.kt:192`, `:270`), the entry's `date`
and each find ref's `foundOn` (`RoomCartographyEntryRepository.kt:90`, `:156`) are `LocalDate.toString()`, read back with
`LocalDate.parse` (`:331`, `:389`; `:74`, `:164`). That is ISO `yyyy-MM-dd` for years 0000 to 9999, `+yyyyy-MM-dd` above, a
leading `-` below (inferred from the JDK's documented format; whether Android's date entry can reach such years was not traced).

The ways through, none chosen:

- **(a) `expect class LocalDate` with `actual typealias LocalDate = java.time.LocalDate` on the JVM** (as `IOException` was moved,
  `shared/map/IOException.kt:17`). The common declaration lists only what common code calls (`toEpochDay()`, `plusDays(Long)`,
  the year, month and day as `fun get...()`), with `expect fun parseLocalDate(text)` and a JVM actual that calls `LocalDate.parse`.
  On Android the type **is** `java.time.LocalDate`, so no `:app` file changes and every byte is today's by construction; the iOS
  actual is a small class with the JDK's ISO text and parse (inferred, about 120 lines). **Not checked:** that Kotlin 2.4.21
  accepts the match (Java getters as `expect fun`; whether `Comparable<LocalDate>` can be declared on the `expect` side when the
  Java class is `Comparable<ChronoLocalDate>`; if not, the three sorts by date, `GetMushroomLogEntriesUseCase.kt:24`,
  `GetCartographyEntriesUseCase.kt:31` and `ui/log/RecordsLogbook.kt:69`, sort by `toEpochDay()`, the same order for ISO dates,
  inferred). Piece A would prove it by compiling before anything else moves.
- **(b) A common date type of Forager's own** (a value class over the epoch day, or over the `yyyy-MM-dd` text), with `:app`
  converting at its edges. Every reader of the models' dates in `:app` changes (the formatters, the date pickers, about 70 files
  and their tests, not counted one by one). No new dependency; the largest change to `:app`'s shape.
- **(c) `kotlinx-datetime`** in `:shared`. A new dependency: the version catalog, `credits/software.json` and Forager-iOS's own
  `shared/build.gradle.kts` (which declares the fetched code's dependencies itself, ios: `shared/build.gradle.kts:253-266`). Its
  `LocalDate` is not `java.time.LocalDate` on the JVM, so `:app` changes as in (b).

The time zone is the second half of the same question. `domain/LocalDayRange.kt:57-59` (`date.atStartOfDay(zone)`,
`plusDays(1)`), `GetDerivedTripUseCase.kt:38` (`zone: ZoneId = ZoneId.systemDefault()`) and
`CreateMushroomLogEntryUseCase.kt:44-51` (`LocalDate::now`, `ZoneId::systemDefault`, `Instant.ofEpochMilli(..).atZone(..)`)
need a time-zone database. Common code cannot compute these the same way on its own. **Proposed:** they stay behind an `expect`
day clock, JVM actuals the same `java.time` calls as today. Tests pass `today = { ... }` and `idGenerator = { ... }` by name in
eight `:app` test files (read, e.g. `MushroomLogViewModelTest.kt:97`), so the constructors keep those names and types.

**Ids.** `UUID.randomUUID().toString()` in `CreateCartographyEntryUseCase.kt:19`, `CreateMushroomLogEntryUseCase.kt:45`,
`StartEditingLogEntryUseCase.kt:25`. Proposed: `expect fun newRecordId(): String`, JVM actual the same call (the iOS actual
`NSUUID().UUIDString.lowercase()`, inferred to give the same 36-character form). Kotlin's `kotlin.uuid.Uuid` would also give that
form but needs an opt-in and is not the same call on Android, so not proposed.

**`LogSyncState.Uploaded.uploadedAt: java.time.Instant`** (`domain/model/LogSyncState.kt:19`): only the repository reads or
writes it (`RoomMushroomLogRepository.kt:208`, `:438`; measured, `git grep`); no code builds `Uploaded` (Phase 1 builds `Draft`
only, the file's own KDoc). Proposed: an `expect class Instant` typealias as in (a), or a `Long` of epoch millis (a shape change
in two lines of `:app`). Q1 decides both together.

## 4. Every file that would move (read at 88cea1aa5)

Packages are kept, as every earlier move kept them, so no caller's imports change (inferred from the earlier reports; each moved
declaration must be public, and every candidate is public today except where noted). "Needs" are `:app` types not in `:shared`
(measured with a declaration index over `app/src/main` and `shared/src/commonMain`). No candidate file holds `://` (measured).

### A. The date seam (new, about 150 lines in `shared/` common, `jvmMain`, `iosMain`)
`LocalDate` (Q1), `parseLocalDate`, the day clock (`today`, the day of an epoch milli, a day's millisecond bounds), `newRecordId`,
and `Instant` if Q1 keeps it. Each JVM actual is today's call. Unblocks every piece below.

### B. Finds and their photos' records (32 files, 1,626 lines; needs A)

| Files | Lines | Platform dependencies | How left behind |
|---|---|---|---|
| `domain/model/`: `CapSection` 66, `HymenophoreSection` 54, `StipeSection` 53, `VeilSection` 31, `ContextFleshSection` 34, `HostSubstrateSection` 51, `Feature` 22, `Observed` 24, `LogPhoto` 46, `GalleryPhoto` 20, `PhotoSource` 46, `MushroomLogEntry` 113 | 560 | `LocalDate` (`MushroomLogEntry`) | A |
| `domain/model/SporePrintSection.kt` | 52 | `LocalDate` (`:41`) | A |
| `domain/model/LogSyncState.kt` | 21 | `java.time.Instant` (`:19`) | A / Q1 |
| `domain/MushroomLogRepository.kt` | 106 | none | moves as is |
| `domain/PhotoStore.kt` | 23 | none (the interface `photo/FilePhotoStore.kt` implements) | moves; `FilePhotoStore` stays |
| `domain/`: `GetMushroomLogEntriesUseCase` 26, `GetDraftEntriesUseCase` 29, `SaveMushroomLogEntryUseCase` 15, `CommitDraftEntryUseCase` 21, `DeleteMushroomLogEntryUseCase` 23, `AddPhotoToGalleryUseCase` 28, `AddPhotoToLogEntryUseCase` 27, `RemovePhotoFromLogEntryUseCase` 28, `PullPhotoIntoEntryUseCase` 26, `UpdatePhotoLocationUseCase` 17, `DeleteGalleryPhotoUseCase` 37, `GetGalleryPhotosUseCase` 15, `FindLinkedPhotos` 34 | 326 | none | move as is |
| `domain/CreateMushroomLogEntryUseCase.kt` | 55 | `LocalDate`, `ZoneId`, `Instant`, `UUID`, `System::currentTimeMillis` (`:44-51`) | A; `System::currentTimeMillis` becomes the shared `CurrentTimeProvider` or an `expect` (inferred; same call on the JVM) |
| `domain/StartEditingLogEntryUseCase.kt` | 32 | `UUID` (`:25`) | A |
| `data/repository/RoomMushroomLogRepository.kt` | 451 | `LocalDate.parse`, `.toString()`, `Instant` (`:42-43`, `:192`, `:208`, `:270`, `:331`, `:389`, `:438`) | A; every other call (`enumValueOf`, `.name`, `joinToString(",")`, `split(",")`, `error(...)`) is in Kotlin's common library |

Photos' records cannot be a piece of their own: `MushroomLogEntry.photos` is `List<LogPhoto>` and the photo calls are on
`MushroomLogRepository` itself (read, `MushroomLogRepository.kt`, `addPhotoToGallery` to `deletePhotoFromGallery`). What stays on
Android behind `PhotoStore` and `PhotoSource` (both already interfaces): `photo/FilePhotoStore.kt` (230: `Context`, `Uri`,
`MediaStore`, `ExifInterface`, `java.io.File`, `SimpleDateFormat`, `android.util.Log`), `GalleryImportPhotoSource`,
`CameraCapturePhotoSource`, `PhotoExporter`, `PhotoMetadataScrub`, `PhotoOrientation` and everything of the camera. The rows they
write go through the moved repository.

### C. Entries' rows and rules (14 files, 693 lines; needs A only, not B)

| Files | Lines | Platform dependencies | How left behind |
|---|---|---|---|
| `domain/model/CartographyEntry.kt` (with `FindDecision`, `TrackDecision`, `WaypointDecision`, `OfflineRegionDecision`, `PhotoAttachment`) | 155 | `LocalDate` | A |
| `domain/CartographyEntryRepository.kt` | 45 | none | moves |
| `domain/`: `SaveCartographyEntryUseCase` 35, `CommitCartographyEntryUseCase` 19, `DeleteCartographyEntryUseCase` 8, `GetCartographyEntryUseCase` 10, `GetCartographyEntriesUseCase` 33, `GetCartographyDraftEntriesUseCase` 12, `SetCartographyEntryShownOnMapUseCase` 13, `GetCartographyEntryOfflineRegionUseCase` 44 | 174 | none | move |
| `domain/CreateCartographyEntryUseCase.kt` | 25 | `LocalDate`, `UUID` (`:19`) | A |
| `domain/EntryReferenceCountSource.kt` | 94 | none (coroutines `Flow`, shared `ErrorLog`) | moves |
| `data/repository/RoomCartographyEntryRepository.kt` | 179 | `LocalDate` (`:74`, `:90`, `:156`, `:164`); `NoSuchElementException` is common | A |
| `data/repository/RoomEntryReferenceCountSource.kt` | 21 | none | moves |

`CartographyEntry` names finds only by `FindDecision` (a snapshot: id, date, name, has-photos), not `MushroomLogEntry` (read), so C
does not need B.

### D. The day's records, for a new entry (7 files, 516 lines; needs B and C)
`domain/LocalDayRange.kt` 68 (`atStartOfDay(zone)`: A's day clock), `domain/OfflineRegionDayIndex.kt` 54 (pure),
`data/repository/RoomOfflineRegionDayIndex.kt` 35 (shared `OfflineRegionDao`), `domain/GetDerivedTripUseCase.kt` 59 (`ZoneId`
parameter, `:38`: A), `domain/model/DerivedTrip.kt` 25 (`LocalDate`, `MushroomLogEntry`), `domain/GetTripReportOfflineRegionsUseCase.kt`
37, `domain/EntryContents.kt` 238 (`LocalDate` passed through only, `:116`).

### E. The entry's report and its map data (8 files, 797 lines; needs B and C)
`domain/EntryReport.kt` 204 and `domain/SeaLevelLabels.kt` 63 (they need each other: `ProfileTrack` and `HeightProfile`; both
`internal` today, so public in `:shared`), `GetCartographyEntryMapDataUseCase.kt` 198, `EntryMapFrame.kt` 75,
`GetJournalEntryHighlightsUseCase.kt` 102 (`LocalDate`, `:12`), `GetMapRecordsUseCase.kt` 120, `GetTracksUseCase.kt` 10,
`domain/model/RecordGeometry.kt` 25. No platform call beyond `LocalDate` (measured: no `format`, `Locale`, `Math.`, `System.` in
them). These also feed the Maps tab (the iPhone's fork A) and `domain/route/RouteFrame.kt` (section 8).

### F. The shell's list and filter rules (about 230 lines; needs B for `MushroomLogEntry`)
- `ui/log/RecordsLogbook.kt` (75, `internal`): `TimedRecord`, `LogbookSection`, `buildRecordsLogbook` (`:60-75`), the All list.
- `domain/PendingDelete.kt` (88): `PendingDeleteSlot` and `withoutPending`, the rule that hides a pending delete from every list
  and count (`ui/availability/AvailabilityUiState.kt:452`, `ui/track/TrackRecordingUiState.kt:251`, `:254`).
- Cut out of Compose files, so these are edits, not renames: `RecordType` (`ui/log/RecordTypeStyle.kt:11`, beside Compose
  colours); `RecordsSubTab` (`ui/log/RecordsTab.kt:486`); `RecordsFilterCounts` and `RecordsSubTab.recordType()`,
  `chipLabel()` (`ui/log/RecordsFilterChips.kt:39-54`, `:164-178`); `JournalTopTab` with its words "Entries", "Records"
  (`ui/log/JournalSwitch.kt:41-47`); `DEFAULT_RECORDS_FILTER` (`ui/log/JournalScreenState.kt:116`); `EntriesViewMode` (`:119`).
- Stays in `:app`: the chip icons (`chipIcon()`, Material `ImageVector`), the test tags, the colours, the `JournalScreenState`
  saver (Compose `listSaver`), and which list each chip shows (a `when` over composables, `RecordsTab.kt:369-438`).

### Not in this move (read; named so it is not assumed)
The ViewModels and their collaborators (`MushroomLogViewModel` 773, `CartographyViewModel` 284, `MushroomLogGallery` 217,
`CartographyEntryEdits`, `...Opening`, `...Exits`, `MushroomLogEntryPhotos`: each logs with `android.util.Log`), `FindTitles` and
`EntriesAlbumModel` (UI, `java.time`), all screens, GPX import, planned trips (`PlannedTrip`, `PlannedTripRepository`,
`RoomPlannedTripRepository` 140: not in the dispatch's list; see Q6), and the backup (`data/backup/*`, which reads the tables by SQL).

**Modular-code answers.** No moved file is over 451 lines; nothing crosses 800; `RecordsTab.kt` (489), `RecordsFilterChips.kt`
(204), `RecordTypeStyle.kt` (52), `JournalSwitch.kt` (56) and `JournalScreenState.kt` (119) lose lines in F; `AppContainer.kt`
changes only if a constructor changes (not planned). No composition, Back or effect order is touched.

## 5. Stored bytes, words, and what cannot move without a change

**Bytes written by the moved code, and why they stay the same** (read):
- `mushroom_log_entries`: enum `.name` strings and the fixed kind strings (`"PRESENT"`, `"GILLS"`, `"PINK_SALMON"`, ...,
  `RoomMushroomLogRepository.kt:127-308`), cap decorations joined by `","` (`:152`), the dates (section 3), `foundAtEpochMillis`,
  `syncProgress` as `Float`. The same Kotlin code compiled for the JVM writes them; only the date text depends on Q1.
- `cartography_entries`: tags joined with `TAG_DELIMITER` "␟" and split back (`RoomCartographyEntryRepository.kt:76`, `:92`;
  `[""]` writes `""` and reads back as no tags, today's behaviour, kept), the date, the booleans.
- `log_photos`, the ref rows: values passed through.
- Ids: `UUID.randomUUID().toString()` (section 3).
- Saved instance state: `JournalScreenState`'s saver stores `JournalTopTab`, `RecordsSubTab` and `EntriesViewMode` by `.name`
  (`JournalScreenState.kt:85-96`). Their constant names must not change when they move.
- Words that move unchanged: "Entries", "Records", the chip labels, the spore print colour labels
  (`SporePrintSection.kt:14-21`), the repository's error texts and `EntryReferenceCountSource`'s log line (`:71`).

**What cannot move without changing Android** (none blocks the move as proposed):
- Day bounds by the phone's time-zone rules (`LocalDayRange.kt:58-59`) and "today" (`CreateMushroomLogEntryUseCase.kt:44`): they
  stay as `java.time` behind A's `expect`s. Re-written in common code they could differ from Android around DST gaps (inferred);
  that is why they stay.
- Under Q1 (b) or (c) the `:app` source changes shape in about 70 files; the bytes need not change, but a common date writer would
  have to reproduce the JDK's text for every year Android can write (section 3). Under (a), nothing in `:app` changes.
- The chips' choice of list is UI (`RecordsTab.kt:369-438`); making it a common function and routing `RecordsTab` through it is a
  code change in a 489-line screen file, the same behaviour by intent. Not proposed unless the planner wants the plant there (Q3).

Nothing found that would change Android's behaviour, words or stored bytes, so nothing goes to the owner from this report.

## 6. How to split it: pieces, order, what each unblocks, what can run at once

| Order | Piece | Size (main lines moved) | Needs | Unblocks on the iPhone |
|---|---|---|---|---|
| 1 | **A. The date seam** | about 150 new | Q1 | nothing visible; proves Q1 compiles on JVM and the iOS klibs |
| 2a | **B. Finds and photos' records** | 1,626 (32 files) | A | B3 Finds and B4 Album storage: read, save, draft, commit, delete finds; add, attach, pull, remove, delete photo rows (its own `PhotoStore` behind the interface) |
| 2b | **C. Entries' rows and rules** | 693 (14 files) | A | B2 Entries storage: list, drafts, save, commit, delete, show on map; B6 "Used in" counts |
| 3 | **D. The day's records** | 516 (7 files) | B, C | B2's new entry from a day (the derived trip, "In this entry") |
| 4a | **E. The report and map data** | 797 (8 files) | B, C | B2's entry report and its map; A1's entries layer |
| 4b | **F. The shell's rules** | about 230 | B | B1: Entries / Records, the chips' counts, the All list, hidden pending deletes |

**At the same time, by different coders:** B and C share no file (checked: neither names the other's types; they meet only in D
and E). D, E and F share no file either. The only files more than one piece edits are serialization points:
`app/compose-stability-shared.conf` (every piece adds lines; merge keeping every line) and, if a piece needs it,
`shared/build.gradle.kts` (none does under Q1 (a)). Common test helpers (a fake `MushroomLogRepository`, a fake `TrackRepository`)
must be named per piece or put in one file owned by one coder (none exist in `shared/src/commonTest` today, read). Each piece's
commits as before: the renames alone (`git mv`, packages kept), then the edits, then tests.

## 7. Tests

CI runs no `:shared` test task (read, the earlier reports; `shared/build.gradle.kts:13-15`), so **no Android test leaves `:app`**:
each stays by name. Common copies go to `shared/src/commonTest` for Forager-iOS to run (`jvmTest`, `iosSimulatorArm64Test`), and
locally on `:shared:jvmTest`. `@Test` counts measured with `grep -c`.

**Pure today, copied to common** (each stays in `:app` too): `EntryContentsTest` 7, `EntryReportTest` 9, `EntryMapFrameTest` 6,
`GetCartographyEntriesUseCaseTest` 3, `GetCartographyEntryOfflineRegionUseCaseTest` 7, `GetJournalEntryHighlightsUseCaseTest` 5,
`GetMapRecordsUseCaseTest` 8 (its `java.io.IOException` becomes the shared one), `GetTripReportOfflineRegionsUseCaseTest` 5,
`PendingDeleteSlotTest` 8, `PullPhotoIntoEntryUseCaseTest` 3, `SaveCartographyEntryUseCaseTest` 3, `AddPhotoToGalleryUseCaseTest` 3,
`DeleteGalleryPhotoUseCaseTest` 3, `AddAndRemovePhotoUseCaseTest` 5, `CartographyEntryMapDataTest` 4, `EntryReferenceCountWatchTest`
4, `ui/log/RecordsLogbookTest` 5 (its `ZoneId` use read in the copy only if it is the day clock's). Their `LocalDate.of(...)`
needs a common constructor (`expect fun localDateOf`, Q1).

**Stay only in `:app` (Robolectric with a real Room database, or `java.time` zones):** `RoomMushroomLogRepositoryTest` 19,
`FindFoundAtTimeTest` 3, `EntryDeleteRefRowsTest` 2, `GetCartographyEntryMapDataUseCaseTest` 19, `GetDerivedTripUseCaseTest` 6,
`FindPhotosOffEntryMapTest` 5, `TrackDeleteEntryRefsTest` 12, `ImportedTrackOutOfJournalTest` 1, `LocalDayRangeTest` 6 (zones), the
migration tests, and every UI test. There is no `RoomCartographyEntryRepositoryTest`; that repository is covered by
`EntryDeleteRefRowsTest`, the migration tests and the ViewModel and screen tests (`git grep -l RoomCartographyEntryRepository`
in `app/src/test`: 12 files).

**New tests the iPhone needs to trust the move:**
1. **Row goldens, written at the base before anything moves.** Today's `toEntity` run in an `:app` test over a corpus (every enum
   value of every field, every sealed variant, each `Feature` state, an empty and a full decoration set, tags with and without
   "␟", drafts and commits, null and set places), each row committed as text under `app/src/test/resources/fixtures/`. After the
   move: the same corpus written by the moved code equals the goldens, column by column, in `:app`; and a common test reads every
   golden row to the same domain value and writes it back to the same row, for both phones. Positions only within 0.01 of 0,0.
2. **Refusals:** every unknown kind string and every missing paired value fails with today's message (`error(...)` texts).
3. **The date text:** on iOS the common `LocalDate`'s text and parse equal the JVM's over every day of a range of years and the
   edges (years 0, 999, 1000, 9999, leap days, invalid text refused), as a common test (on the JVM it compares the JDK with itself).
4. **Delete and commit leave no orphan row** against a real database. These need SQLite in the test. Forager's `:shared` has no
   driver in `commonTest` (read, `shared/build.gradle.kts:61-66`); Forager-iOS has one in its own `jvmAndIosTest`
   (ios: `shared/build.gradle.kts:281-292`). Either they live in Forager-iOS, or Forager's `:shared` gains test dependencies (a
   build file change; Q4).
5. **The shell:** the logbook's sections by kind and order, counts per chip (All is `null` when finds are), pending deletes hidden.

## 8. Collisions with the routing move (dispatch 2026-12-26-01, branch `shared-routing`)

- **No source file in common** (measured): none of the files in section 4 is in `domain/wayhome`, `domain/routing`,
  `domain/routedata`, `domain/nextturn`, `data/routedata` or `routing/`, and none of those names a journal type; they use only
  `ErrorLog`, which is already shared.
- **One boundary:** `domain/route/RouteFrame.kt` uses `EntryMapFrame` and `entryMapFrame` (read, `:3`, `:12-14`), which piece E
  moves. The routing report keeps `domain/route` out of its move for now (its section 2). If E merges first, `RouteFrame.kt`
  compiles unchanged (package kept); if `domain/route` moves first, it needs E first. Its report also says `domain/route` needs
  `PlannedTrip`, which this dispatch does not name (Q6).
- **Shared files:** `app/compose-stability-shared.conf` (both add lines; a serialization point, merge keeping every line);
  `shared/build.gradle.kts` only if either adds a dependency (routing's move 4 may add `kotlinx.serialization`; this one none
  under Q1 (a), one under (c) or Q4); common test helpers if both add a fake of the same shared interface in the same package
  (both would need `TrackRepository` fakes, inferred), so each names its own.
- `AppContainer.kt`, `docs/audits/README.md`, `RECORD.md`: neither move plans to edit them.

## 9. What the dispatch says that the code contradicts, or leaves open

1. **"journal entries, finds, cartography entries and photos' records."** The code has two kinds of entry: `CartographyEntry`
   (on screen "Entries", the journal entry, `ui/log/JournalSwitch.kt:46`) and `MushroomLogEntry` (on screen "Finds"). "Journal
   entries" and "cartography entries" are the same thing in the code (Q5).
2. **"the delete path for cartography entries"** that the iPhone reads: the iPhone deletes no entry; it uses the cartography DAO
   only to save kept track paths when a track is deleted (section 2). The entry's own delete is already a shared DAO
   transaction; what is not shared is the repository over it.
3. **"the list and filter rules ... the chips":** no chip filters a list; each chip shows its own list composable
   (`RecordsTab.kt:369-438`). The rules that exist are the counts and the All list (section 4.F), inside Compose files.
4. **"image files, the gallery and the camera stay on Android behind interfaces":** holds for files and the camera
   (`PhotoStore`, `PhotoSource` already exist). "The gallery" is read as the phone's photo library; Forager's own gallery
   (`log_photos`, `GalleryPhoto`) is rows and moves with B.
5. **"as the earlier moves left them":** the earlier moves used `expect`/`actual` beside interfaces (`SlippyMapTile`,
   `IOException`, the metadata loader); this move needs the same for dates, zones and ids (section 3).
6. **The planted controls:** "a delete that leaves a child row": the delete is a shared DAO transaction that this move does not
   touch, so the plant would sit in the moved repository (`delete` calling only `deleteEntryById`), red in
   `EntryDeleteRefRowsTest` (named before it runs). "A filter chip that lets a wrong kind through": no such filter (item 3); a
   plant could put a wrong kind in the All list's section or a count, or a common chip-to-list rule could be made for it (Q3).
   "A find saved without its entry": not determined what it names (Q3).

## 10. Questions for the planner

- **Q1 (gates every piece):** section 3, (a), (b), (c) or another, for `LocalDate` (and `Instant`); and whether the zone and the
  ids go behind `expect`s with today's calls as their JVM actuals.
- **Q2:** the split and order of section 6, and whether B and C run as two coders at once.
- **Q3:** the planted controls' targets (section 9, item 6), in particular what "a find saved without its entry" means: a find's
  ref row written without its entry row; a committed find whose draft is left; a photo added without its attach; or another.
- **Q4:** where the real-database tests of section 7 item 4 live (Forager-iOS, or test dependencies added to Forager's `:shared`).
- **Q5:** whether "journal entries" means anything beyond cartography entries.
- **Q6:** planned trips (shown in Records' trip details; needed by routing's `domain/route`): in this dispatch, a later one, or not.

## 11. Disclosures

**Confirmed (read or measured):** the base; the branch and folder did not exist; every file, line count and platform import cited
in sections 2 to 5; the shared entities, DAOs and transactions; what the iPhone reads (ios: 9873677); the test counts and which are
Robolectric; no `://` in any candidate; no routing file names a journal type.

**Inferred, not checked:** that Q1 (a) compiles (Java getters and `Comparable` against an `expect` class); that sorting by
`toEpochDay()` is the same order; the JDK's date text for years outside 0000 to 9999 and whether Android can write one; that the
iOS id form matches; that DST gaps make a common day bound differ; that each moved class keeps its Compose stability (`$stable`
not measured with `javap` yet); that no `:app` caller needs an edit under Q1 (a).

**Could not determine:** what "a find saved without its entry" names; whether "journal entries" is a third kind; the exact `:app`
edit count under Q1 (b) or (c).

**Premises that were wrong or incomplete:** section 9, items 1 to 3 and 5.

**Decided beyond scope:** none built. Proposed beyond the dispatch's list: `PendingDelete.kt`, `SeaLevelLabels.kt`,
`GetTracksUseCase.kt`, `RecordGeometry.kt`, `RoomOfflineRegionDayIndex.kt` and the date seam. Not done as dispatch 2026-12-03-01's
rules say: this commit is not pushed (the planner's instruction for this step), and its trailer names the model, as the planner
asked, where those rules say "no model name".

## 12. The planner's rulings, and piece A stopped at its first compile

The planner's rulings (relayed 2026-12-26, after f38ba9457), in short: Q1 (a), the `expect class LocalDate` with a JVM
`actual typealias` to `java.time.LocalDate`, and `expect`s for zones, "today" and ids whose JVM versions make today's calls;
"Piece A proves it by compiling FIRST. If Kotlin will not accept the match, stop and report with the compiler's message.
Don't fall back to (b) or (c) yourself." Q2: the split and order of section 6. Q3: plants chosen per piece from rules that
exist. Q4: real-database tests as common tests taking a database from a factory, run in Forager-iOS. Q5: entries are
`CartographyEntry`, finds `MushroomLogEntry`, nothing else. Q6: planned trips are a later move of their own, after C. Commits
follow dispatch 2026-12-03-01's rules from here (the planner corrected the earlier brief).

**b2b4388be, as ruled: refused** (`:shared:compileKotlinJvm`, Kotlin 2.4.21, measured on the rig):
- `LocalDate.jvm.kt:10:18 'actual typealias LocalDate = LocalDate' has no corresponding members for 'expect' class members:
  expect fun compareTo(other: LocalDate): Int. The following declaration is incompatible because parameter types are
  different: fun compareTo(p0: ChronoLocalDate!): Int`. The metadata compile had first demanded that `compareTo` be declared
  on the expect side once it names `Comparable<LocalDate>` ("Class 'LocalDate' is not abstract and does not implement
  abstract member: expect fun compareTo(other: T): Int").
- `LocalDate.jvm.kt:13:18 The 'expect' and the 'actual' declarations are incompatible. expect: public abstract expect class
  ZoneId : Any; actual: public final actual typealias ZoneId = ZoneId; reason: the modalities are different ('abstract' vs
  'sealed')`.
- No error for `getYear`, `getMonthValue`, `getDayOfMonth`, `toEpochDay`, `plusDays` (Java methods matched `expect fun`s).

**db3d6da8f, a variant within (a), not ruled on:** the expect `LocalDate` declares no `Comparable` (common code would sort by
`toEpochDay()`: three sorts in pieces B, C and F, `GetMushroomLogEntriesUseCase.kt:24`, `GetCartographyEntriesUseCase.kt:31`,
`RecordsLogbook.kt:69`, each a one-expression edit in moved code; `:app` callers keep sorting `java.time.LocalDate` as before),
and `ZoneId` is an `expect sealed class` (the iOS actual sealed, with one private subclass). JVM, metadata and both iOS klib
compiles: BUILD SUCCESSFUL. No tests, plants, `:app` change or CI run yet: stopped for the planner's word on the variant.

## 13. Piece A, as built (after the planner's ruling on the variant)

The planner (relayed 2026-12-26): "take the variant, and go on with piece A". No `Comparable` on the expect `LocalDate`
(common code sorts by `toEpochDay()`; the three later sorts change in their own pieces, each with a test pinning today's
tie order); `ZoneId` an `expect sealed class`; the common `IsoDate` with an `:app` JUnit test against `java.time` in CI; the
goldens with their generator beside them; the plant `IsoDate.text` writing a one-digit month without its zero.

**Files** (all new; no `:app` main file, build file, catalog or `compose-stability-shared.conf` changed: `git diff --stat
origin/pre-main -- app/src/main app/build.gradle.kts gradle shared/build.gradle.kts app/compose-stability-shared.conf` is
empty). Paths under `shared/src/<set>/kotlin/com/zynergylabs/forager/app/domain/time/`:
- `commonMain/LocalDate.kt`: the `expect`s (`LocalDate`, `ZoneId`, `localDateOf`, `localDateOfEpochDay`, `parseLocalDate`,
  `localDateNow`, `systemDefaultZone`, `zoneOf`, `startOfDayEpochMillis`, `localDateAt`, `newRecordId`, and the internal
  `zoneOffsetMillisAt` the iPhone's rules and the tests read).
- `commonMain/IsoDate.kt`: the iPhone's calendar arithmetic, text, strict parse and day bounds (Android never calls it).
- `jvmMain/LocalDate.jvm.kt`: typealiases to `java.time.LocalDate` and `java.time.ZoneId`; each function the JDK call the
  journal's `:app` code makes today (`LocalDate.of`, `ofEpochDay`, `parse`, `now`; `ZoneId.systemDefault`, `ZoneId.of`;
  `atStartOfDay(zone).toInstant().toEpochMilli()`; `Instant.ofEpochMilli(..).atZone(..).toLocalDate()`;
  `UUID.randomUUID().toString()`; `zone.rules.getOffset(..)`).
- `iosMain/LocalDate.ios.kt`: the iPhone's `LocalDate` over `IsoDate` (`hashCode` the JDK's formula), `ZoneId` sealed with
  one private subclass over `NSTimeZone` (`localTimeZone` for the system zone), `NSUUID` lower-cased.
- `commonTest/`: `IsoDateGoldenCommonTest` (5), `LocalDateGoldenCommonTest` (8), `NewRecordIdCommonTest` (2), the rows
  `LocalDateGoldenRows.kt`, the goldens `LocalDateGoldens.kt` and their generator `LocalDateGoldenGenerator.java.txt`.
- `app/src/test/java/com/zynergylabs/forager/app/domain/time/IsoDateJdkTest.kt` (5): runs in CI.

**A fault the exhaustive test found while building, fixed before any CI run.** The first gap rule took the start of a day
whose midnight falls in a gap to be midnight at the earlier offset, which assumes the gap begins at midnight. On its first
run `IsoDateJdkTest` refuted that: "America/Montreal, 1919-03-31: start -1601751600000, JDK -1601753400000" (that change was at
23:30). The JDK's `atStartOfDay` takes the gap's own start (`ZoneOffsetTransition.getDateTimeAfter()`); the rule now finds
that instant to the millisecond between the two candidate midnights (`IsoDate.kt`, `startOfDayEpochMillis`), and the case is
a golden row of its own. The common goldens alone (13 zones, 16 days) could not have found it.

**The goldens** (`LocalDateGoldens.kt`, generated by `java.time`, JDK 21.0.13.1 Eclipse Adoptium, tzdata 2026f, both named
in the file): 41 dates across the JDK's whole range; **52** parse inputs (my earlier message said 54: a miscount; the file
and the generator's array both hold 52); 209 start-of-day rows (13 zones by 16 days, plus Montreal 1919); 627 instant rows
(three around each start). Each start-of-day row carries the zone's offsets over two days either side of local midnight
(the offset at the window's start and every change in it), so the rule can be fed tzdata 2026f's own offsets.

**What the JDK accepts with a sign** (pinned by the parse goldens for both `IsoDate` and the platform class): `+02026-01-01`
(as 2026-01-01), `+0000000001-01-01`, `+00000-01-01`, `-0001-01-01`, `-02026-01-01`; refused: `+2026-01-01`, `+0001-01-01`,
`10000-01-01`, `-0000-01-01`, `-00000-01-01`, `+00000000001-01-01`, every non-ASCII digit. `IsoDateJdkTest` also compares
every text one edit away from eleven seeds.

**The iPhone's zone data.** iOS carries its own copy of the tz database, updated with iOS releases, so it can be older or
newer than tzdata 2026f, and a backward-compatible id (`America/Montreal`) could in principle be missing. The common test
therefore compares the platform's offset with the goldens' first (every hour of each start-of-day window and either side
of each change; and each instant row's offset): `theZoneDataIsTheGoldensTzdata` fails with "ZONE DATA, not a logic fault"
and names the zones and instants that differ; the two result tests compare only rows whose zone data agrees, and fail if
none do. A logic fault is then a result mismatch where the data agrees; a data difference never reads as one. The rule
itself is tested apart from any platform's data in `IsoDateGoldenCommonTest` (fed the goldens' offsets) and, over every zone
the JDK knows, in `IsoDateJdkTest`.

**What Android can write outside 0000 to 9999:** nothing traced (my previous message to the planner, repeated here):
every journal date in production comes from `LocalDate.now()` or from a derived trip's day; nothing in main code builds a
`SporePrint`. Not traced: whether a phone's clock can be set past 9999.

**`$stable`, E3 expectations.** No class leaves `:app` and none changes there (no `:app` main source changed), so no line
is added to `app/compose-stability-shared.conf`; the new classes (`IsoDate`, `IsoDate.Ymd`, `LocalDate_jvmKt`) are read by no
composable. `LocalDate` and `ZoneId` are typealiases: no class is generated for them on the JVM.

**Local checks (measured, `--no-daemon --max-workers=8`):** `:shared:jvmTest` all green (the 15 new among them);
`:app:testDebugUnitTest --tests 'com.zynergylabs.forager.app.domain.time.*'` 5 of 5 (`everyDay...` 0.60 s,
`startsOfDay...InEveryZone` 0.33 s); `:shared:compileTestKotlinIosSimulatorArm64` and `compileTestKotlinIosArm64` compile.

## 14. Predictions (written before the head's CI run and before the plant runs)

**E1, head.** Baseline: run 50794809064 (`push`, `pre-main` 88cea1aa5): `testDebugUnitTest` 7,865 rows (7,841 pass, 24
skipped), `testDebugUnitTestOlderSdks` 24 (measured from its `unit-test-report` artifact). Head: every base row present with
the same outcome, plus exactly 5 added, all pass (`IsoDateJdkTest`'s five): 7,870 (7,846 pass, 24 skipped); older SDKs
unchanged at 24. Street: its base count plus the same 5. No `e:` line. Every other job green.

**E3, head.** In the debug APK `IsoDate`, `IsoDate$Ymd` and `LocalDate_jvmKt` are in the dex that holds `:shared`'s classes
(beside `GeoDistance`); every class of `:app` is the base's.

**E2, the plant** (one commit on `shared-journal-storage-revert`, never to merge): `IsoDate.text` appends the month with
`append(month)` in place of its two-digit form. Red, and nothing else:
- `testDebugUnitTest` and Street: `IsoDateJdkTest.everyDayFromYearMinus2000To12000IsTheJdks` (its first day, -2000-01-01:
  `text "-2000-1-01", JDK "-2000-01-01"`) and `IsoDateJdkTest.theRangeEndsAreTheJdks` (its first day: `text "-999999999-1-01",
  JDK "-999999999-01-01"`). 2 red in each; none in the older-SDK task; the parse fuzz, the zone test and the typealias test
  stay green (none of them prints a date with `IsoDate.text`).
- Locally `:shared:jvmTest`: `IsoDateGoldenCommonTest.everyGoldenDateHasTheJdksEpochDayAndText` (first row,
  -999999999-01-01) and `everyGoldenInputParsesOrIsRefusedAsTheJdkDoes` (its first row with a one-digit month, "2024-02-29"
  read back as "2024-2-29"); its three zone and range tests stay green; `LocalDateGoldenCommonTest` stays green on the JVM,
  where `LocalDate` is the JDK's.
- **Not observable here:** on iOS, `LocalDateGoldenCommonTest.everyGoldenDateIsBuiltPrintedAndCountedAsTheJdkDoes` and
  `everyGoldenInputParsesOrThrowsAsTheJdkDoes` would go red as well (the iPhone's `toString` is `IsoDate.text`).

## 15. Evidence for piece A, against section 14

**Runs.**
- Baseline: run 50794809064, `push` on `pre-main` at 88cea1aa5, success.
- Head: run 51888631682, `workflow_dispatch` on `shared-journal-storage` at `d92d97159`, **success on attempt 2**. Attempt 1:
  every job green but "The app builds and its tests pass with the Street map deleted" (job 160424590009), which failed
  before any test ran: Gradle could not download `nativeruntime-dist-compat-1.0.18.jar` ("Received status code 429 from server:
  Too Many Requests", for both test tasks). An outside failure, not a test result. Only that job was rerun
  (`gh run rerun --failed`; attempt 2's other jobs keep attempt 1's times): job 160433255464, green.
- Plant: run 51888672868, `shared-journal-storage-revert` at `d8ede6612` (the plant on top of `d92d97159`). Build (job
  160424725479) and Street (160424725506) red as planted; release, lint, Worker, cutter and style checkers green. Neither
  red job's log has a 429 or an `e:` line.

**E1: held.** Head `testDebugUnitTest` 7,870 rows (7,846 pass, 24 skipped): every one of the base's 7,865 rows present with
the same outcome, exactly 5 added, all pass (`IsoDateJdkTest`'s five); `testDebugUnitTestOlderSdks` 24, unchanged (rows read
from both runs' `unit-test-report` artifacts). Street: base 7,859 tests over both tasks (0 failures, 24 skipped), head
attempt 2 7,864 (0 failures, 24 skipped): +5. No `e:` line in the head's build or Street log.

**E2: held, exactly as predicted.** In `testDebugUnitTest` 2 red, the two named, with the predicted messages:
`everyDayFromYearMinus2000To12000IsTheJdks` ("day -1450013: text "-2000-1-01", JDK "-2000-01-01"") and `theRangeEndsAreTheJdks`
("day -365243219162: text "-999999999-1-01", JDK "-999999999-01-01""); every other row as at the head (compared row by row);
none in the older-SDK task. Street: "7840 tests completed, 2 failed, 24 skipped", the same two. Locally (`:shared:jvmTest` and
the `:app` class on the revert worktree, no `e:` line in the build log): the same two `:app` reds and exactly the two
predicted common reds, `IsoDateGoldenCommonTest.everyGoldenDateHasTheJdksEpochDayAndText` ("text of day -365243219162
expected:<-999999999-[0]1-01> but was:<-999999999-[]1-01>") and `everyGoldenInputParsesOrIsRefusedAsTheJdkDoes` ("parse of
"2024-02-29" expected:<2024-[0]2-29> but was:<2024-[]2-29>"); `LocalDateGoldenCommonTest` 8 of 8 and `NewRecordIdCommonTest`
green. The plant lives only on `shared-journal-storage-revert`; the head's worktree was never edited by it. The iOS reds
predicted in section 14 are not observable here.

**E3: held** (`dexdump` on both runs' `app-debug-apk`). 27 dex files in both; 46,845 classes in the base, 46,848 at the
head: added exactly `domain/time/IsoDate`, `IsoDate$Ymd` and `LocalDate_jvmKt`, all in `classes2.dex` beside `GeoDistance`;
none removed; no class in a different dex file. The bytes of `:app`'s classes were not compared (no `:app` main source,
build file or dependency changed, so inferred the same but for the version string).

**Verifiers, metadata, androidTest:** in the head's build job: "Verified: no test-only class or manifest entry in
app-debug.apk.", "Verified: credits/software.json covers all 194 modules on releaseRuntimeClasspath, and reproduces all 2
NOTICE files they carry.", "Verified: app/schemas/ is exactly what the build exported."; the metadata and androidTest steps
green. The same locally. `$stable`: no line added (section 13).

**For Forager-iOS to pin:** commit **`d92d97159b81bb71ae8ecc34a33f63282ef34c75`** (run 51888631682, green), with
`git rev-parse d92d97159:shared` = **`4cc4e928aab9bda917b503b341e22fc825380f04`**. Later commits change only `docs/`. No `://`
in `shared/src` at that commit apart from `GpxEncoder.kt`'s, which were there before. Its new common tests (15) and the
`iosMain` actuals run only where Forager-iOS runs them; none of them needs a database, so none belongs to the Q4 gate.

**Not done here, owed elsewhere:** the iOS results of the common tests (in particular whether iOS's zone data matches tzdata
2026f, which `theZoneDataIsTheGoldensTzdata` reports as zone data if not); nothing in this piece has a caller in `:app` yet
(pieces B to F give it one).
