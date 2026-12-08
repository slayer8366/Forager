# Track rows with distance and time; renaming a track: pre-build report (dispatch 2026-12-06-02)

For the planner. Dispatch `prompts/preserved/2026-12-06-02-track-rows-and-rename.md` on `records-after-173`; intent RECORD
-2307, -2308; Forager-iOS RECORD -338 (Q2 "Distance + time, both", Q7 "Rename on both") and -339 ("Approved as written":
"Rename", "Rename track", the start time as the field's placeholder, "Cancel", "Save"). Branch `records-track-rows-rename`
from `origin/pre-main` at `5ab4ed49f`. No code is changed by this commit.

Each claim is **read** (file and line at `5ab4ed49f`), **searched** (a web search, source named), or **inferred**.

**Outcome: stopped after this report.** Four paths are not clearly covered by the owner's rulings (section 9). Nothing is
built until they are answered. Everything else below is ready to build as written.

**Answered (RECORD -2309, the owner's words, 2026-12-06, verbatim choices):** Q1 **"Button in details sheet (Recommended)"**
("Rename" beside Share and Delete, also while recording); Q2 **"All tracks (Recommended)"** (a blank name shows the start
time); Q3 **"Approved as written"** for **"Couldn't rename track."** (both apps); Q4 **"Just 'recording' (Recommended)"**
(figures after the track ends). The planner accepted the smaller choices in section 4 and the helper beside the ViewModel
(section 5). Building per section 8.

## 1. Where the row's text comes from today (read)

- The Tracks chip's list is `TrackExportList` (`app/.../ui/track/TrackExportPanel.kt:71`), called once, from
  `RecordsTab.kt:416`. Each row is `TrackExportRow` (`TrackExportPanel.kt:149`); the All logbook draws the same row
  (`ui/log/RecordsLogbookList.kt:184`), so both lists change together.
- Title: `trackTitle(track, is24Hour)` (`TrackExportPanel.kt:191`, `:243`): `track.name ?: displayDateTime(startedAt)`.
- Second line: `trackSubtitle(track, is24Hour)` (`:192`, `:213` to `:226`): "N points" (or "1 point"); with the network-fix
  note "N points · <note>", or the note alone when no point is left (`networkFixExclusionNote`); "· recording" appended
  while `endedAtEpochMillis == null`; an imported track reads "Imported · <date> · <body>" (`:224`).
- Tests pinning today's wording: `app/src/test/.../ui/track/TrackExportSubtitleTest.kt:22` to `:35` (six asserts) and
  `data/repository/NetworkFixExclusionPerConsumerTest.kt:141` ("3 points · recording"). They will be rewritten to the
  owner's new form, not loosened; each rewritten assert keeps the case it covered (singular, recording, note, note only).

## 2. Which distance and duration (read)

The details sheet's own values and formatting, so the row and the sheet cannot disagree:

- Values: `ComputeTrackStatisticsUseCase()(track.points)` (`ui/log/RecordDetailsContent.kt:95`), `stats.distanceMeters`
  and `stats.durationMillis` (first to last point).
- Formatting: `trackSheetTiles` (`ui/log/RecordDetailsFormat.kt:58` to `:71`): Distance is
  `formatDistanceMeters(distance, distanceUnit)` ("92 m", "6.2 km", "302 ft", "0.5 mi"; `domain/model/DistanceUnit.kt:72`);
  Time is `formatTimeSpan(duration)` ("Under 1 min", "48 min", "2 h", "2 h 10 min"; `domain/model/TimeSpanFormat.kt:13`),
  or "No times in file" for an import without times (`:63`).
- Proposed row: "6.2 km · 2 h 10 min", then the note and "· recording" where they are today; an import:
  "Imported · <date> · 6.2 km · No times in file" when it has no times. A track the note empties keeps the note alone.
- The unit: `distanceUnit` is already a parameter of `RecordsTab` (passed on at `RecordsTab.kt:397`); `TrackExportList`
  and the logbook's `TrackExportRow` call do not take it yet and will. The figures are computed once per row in a new
  `trackRowFigures` function (domain-free UI format file), reused by the sheet's tiles so the two share one source.
- Not changed, recorded: the Journal entry card prints a track's total as "2h 10m" (`CartographyEntryCard.kt:274`, its own
  `trackSubtitle`, tested by `ui/log/TrackSubtitleTest.kt`). That card is outside this dispatch; the two formats already
  differ today (the sheet's tiles versus the card).

## 3. Where Rename lives: Android's habit and the prior art

**Android's habit (read).** Nothing in the app renames anything after creation. `WaypointRepository` has no update
(`AvailabilityTripsWaypointsUi.kt:256`: "nothing in the app edits a waypoint after it is dropped"); offline regions none
(`OfflineRegionsList.kt:139`). The one list row with an edit path is a journal entry's: its two-stage swipe reveals **Edit**
beside Delete (`TwoStageSwipe.kt:143` to `:170`, the owner's "Lists swipe, grids long-press"; `CartographyEntryListScreen.kt:181`,
`:203`), and the button's text is "Edit", not a parameter. The details sheet's actions are outlined buttons in one row,
Share then Delete, no Delete while recording (`RecordDetailsContent.kt:135` to `:156`). A track row has no swipe while it
records (`TrackExportPanel.kt:132`).

**Prior art (searched).**
- OsmAnd (Android): My Places → Tracks, tap a track, its context menu has "Rename track". [osmand.net/docs/user/personal/tracks/manage-tracks; osmand.net/docs/user/map/track-context-menu]
- Google's Recorder (Pixel): rename by tapping the recording's title on its page, or the recording's menu → Rename, by version. [support.google.com/pixelphone, "Record audio"; support.google.com/googlepixeltablet/answer/13587843]
- The iOS designer's survey (Forager-iOS `design-s4`, `docs/design/2026-12-06-ios-step4-records.md` section 2): every
  track app checked renames; rename sits on the item's page or its menu, not on a list swipe.

Convention: rename is an action **of the item** (its page or its menu), opening a small prompt with the name in a field.
None found puts rename on a list swipe. Android's own sheet is the item's page. The proposal is in Q1 (section 9).

## 4. The prompt (the owner's words, -339)

A Material `AlertDialog`: title "Rename track"; one single-line `OutlinedTextField` holding the track's current name, with
the start time (as `trackTitle` shows it, the phone's 12- or 24-hour setting) as its placeholder, so an empty field shows
what the track will be called; buttons "Cancel" and "Save". The keyboard's Done saves. The dialog's shape follows
`WaypointNameDialog` (`AvailabilityMapOverlaysUi.kt:208`), the app's one text-field dialog, where it fits.

- **A cleared name**: the name is trimmed; empty or only spaces saves `null`, and the track reads its start time again
  everywhere (`trackTitle`). No new words: the placeholder already shows the result.
- Rotation: the field's text survives (`rememberSaveable`), per the persistence rule.

## 5. Database, migration, repository (read)

- `tracks.name` exists (`shared/.../data/local/TrackEntity.kt:34`, nullable); imported tracks fill it, recorded ones leave it
  `null`. **No schema change, no migration, no exported-schema change.**
- New, in `:shared`: `TrackDao.updateName(id, name: String?)` (`UPDATE tracks SET name = :name WHERE id = :id`);
  `TrackRepository.rename(id, name: String?): Result<Unit>` with a default body answering "unsupported", as
  `createWithPoints` and `endIfOpen` do (`TrackRepository.kt:207`, `:225`), so the 16 test files that implement it and any iOS
  implementation compile unchanged; `RoomTrackRepository` implements it. This changes `:shared`, so Forager-iOS gets it at
  its next pin (inferred: nothing on iOS calls it until iOS builds rename).
- A new `RenameTrackUseCase` (`app/.../domain/`): trims, blank to `null`, calls the repository.
- The ViewModel: `TrackRecordingViewModel.kt` is 860 lines. The logic goes in a new collaborator
  `ui/track/TrackRecordingRenames.kt` (the write, then `loadTracks()` on success, the failure state), in the pattern of
  `TrackRecordingPendingDeletes.kt`; the ViewModel gains one delegating line, `fun renameTrack(id, name) = renames.rename(id, name)`,
  as its deletes have (`:831` to `:837`). The modular-code skill asks for a split before a new capability goes into a file
  over 800 lines; I read a one-line delegate to a new collaborator as within it, the way every collaborator here is wired.
  **Flagged for the planner**: if that reading is wrong, the split comes first as its own piece.
- Wiring: `onDeleteTrack` threads through ten files today (MainActivity, JournalTab, RecordsTab, RecordDetailsSheet,
  RecordDetailsContent, RecordsLogbookList, TrackExportPanel, three Availability files). Rename needs only the sheet's path
  under Q1's recommendation: MainActivity → JournalTab → RecordsTab → RecordDetailsSheet → TrackDetails, and the same
  through the Availability (wide-layout) path that carries the sheet. Exact list in the build commit.

## 6. GPX and backup (read)

- GPX: `GpxCodec.kt:76` writes `<name>` only when `track.name` is set. A renamed track exports its name; a cleared one exports
  none, as a recorded walk does today. No codec change. A test pins both.
- Backup: `tracks` is a RECORD table backed up whole (`data/backup/JournalTables.kt:44`), so the name travels in the file.
  A **Merge** keeps the phone's copy of an id it already has (`JournalTables.kt:10` to `:12`), so a rename made on another
  phone does not reach a phone that already holds the track; a Replace restore carries it. Existing behaviour for every
  column; recorded, not changed.

## 7. TalkBack (read)

- The row's tap label is "Details for <title>" (`TrackExportPanel.kt:168`; `ui/log/RecordDetailsTarget.kt:101`, `:106`): it
  follows the new name with no change.
- The Share button's "Share track recorded <date>" (`:203`) stays the date, so it stays true after a rename.
- The new Rename button carries its visible text "Rename"; the dialog's field is labelled by its placeholder and title.
- The second line is read as written; "6.2 km · 2 h 10 min" reads as "6.2 kilometres, 2 hours 10 minutes" on TalkBack
  (inferred; a phone check).

## 8. Tests, red first

Written and run red before the code, each red named:

1. `TrackRowFiguresTest` (unit): km and miles, under 1 km, under 1 min, hours, the note kept, note alone, "· recording",
   imported with and without times. Red: the function does not exist (compile) then, with a stub, the old "N points".
2. `TrackExportSubtitleTest` and `NetworkFixExclusionPerConsumerTest:141` rewritten to the new form. Red on the old code.
3. `RenameTrackUseCaseTest` (unit, fake repository): trims; blank saves `null`; a failure is returned, not swallowed.
4. `RoomTrackRepositoryRenameTest` (Robolectric, real Room): sets, clears, unknown id is a no-op; other columns unchanged.
5. `TrackRenameDialogTest` (Compose): field prefilled with the name; placeholder is the start time when empty; Cancel
   writes nothing; Save writes the trimmed text; cleared Save writes `null`; the title then reads the start time.
6. `GpxCodec` name test: renamed → `<name>`, cleared → none.
7. Planted control on `records-track-rows-rename-revert`: the row back to "N points", and `rename` writing the untrimmed
   text; reds named in advance (1, 2, 3, 5).

## 9. Not clearly covered: the owner's call (stopped here)

**Q1. Where Rename lives on Android.**
- (a) The details sheet: an outlined "Rename" button in its action row, before Share and Delete; available while a track
  records too. Matches the prior art (the item's page) and the sheet's own action habit. **(Recommended)**
- (b) (a) plus the row's swipe: the revealed slot reads "Rename" (needs a label parameter on `TwoStageSwipeRow`, a shared
  `ui/log` file; the slot says "Edit" for entries). No app checked renames from a swipe.
- (c) A long-press menu on the row, as iOS's Q3 "Both" (Share, Rename, Delete). Departs from the owner's Android ruling
  "Lists swipe, grids long-press".

**Q2. Imported tracks.** The owner's choice, verbatim: **"Rename on both"** (Forager-iOS -338 Q7). The planner's gloss in
-2307, not the owner's words: "recorded tracks, which today show their start time and have no name, can be renamed". An
imported track has a name from its file, so whether it renames is not settled by either.
- (a) Every track renames; clearing an imported track's name shows its start time (for an import without times, the
  import moment, which the row already shows as its date). One rule, no exception to explain. **(Recommended)**
- (b) Recorded tracks only; no Rename on an imported track.

**Q3. A failed rename's words** (none approved). Proposed: the dialog closes, the name stays as it was, and
**"Couldn't rename track."** shows above the list, as "Couldn't delete track." does (`TrackRecordingPendingDeletes.kt:167`).
New words, so the owner's.

**Q4. A recording track's row figures would be stale (an honesty question the new line exposes).** The Records list is read
at start, after an end, after an import or delete (`TrackRecordingLists.kt:89`; `TrackRecordingViewModel.kt:352`, `:415`;
`MainActivity.kt:446`), never during a recording. A track that records while the list is open shows the figures of the
last read as current: "0 m · Under 1 min · recording" on a walk 2 km in. Today's "N points · recording" is equally stale,
but nobody reads a point count as a distance walked. The sheet's tiles have the same staleness today (pre-existing,
`RecordDetailsContent.kt:95` over the same list).
- (a) While a track records, its row's second line reads "recording" alone, no figures; the figures appear once it ends.
  No new words beyond today's "recording". Honest and costs nothing. **(Recommended)**
- (b) Refresh the recording track's row from the breadcrumb poll while Records is open, so its figures are live. Truthful
  but a new read on each poll while the list shows (battery rule 7; cost unmeasured), and more wiring.
- (c) Show the last-read figures. Fails the honesty rule; not offered as a real choice, listed so it is known to be
  rejected.
- The sheet's tiles during a recording stay as today under (a) and (c); they are outside this dispatch.

## 10. Size and ownership (modular-code)

| File | Lines now | Change |
|---|---|---|
| `ui/track/TrackExportPanel.kt` | 319 | second line from the figures; unit parameter |
| `ui/log/RecordDetailsFormat.kt` | 136 | tiles read the shared figures |
| `ui/log/RecordDetailsContent.kt` | 212 | the Rename button (Q1a); line 59's MGRS call untouched (the `shared-mgrs` coder's) |
| `ui/log/RecordsTab.kt` | 481 | unit to the rows; rename callback |
| `ui/log/RecordsLogbookList.kt` | 350 | unit to the row |
| `ui/log/RecordDetailsSheet.kt` | 222 | rename callback |
| `ui/track/TrackRecordingViewModel.kt` | 860 | one delegating line (see 5) |
| `MainActivity.kt` | 785 | one wiring line |
| `shared/.../TrackDao.kt`, `TrackRepository.kt`, `RoomTrackRepository.kt` | 100, 81, 143 | the update |

New files: `ui/track/TrackRowFigures.kt` (the figures and the second line), `ui/track/TrackRenameDialog.kt` (the prompt),
`ui/track/TrackRecordingRenames.kt` (the collaborator), `domain/RenameTrackUseCase.kt`. None over 150 lines (estimate). No
order-sensitive code moves. No MGRS file is touched.

## Disclosures

- Prior art for Android is two searches and the iOS designer's survey, not a hands-on check of the apps.
- Section 7's TalkBack reading and every visual result need a phone; screenshots light and dark come with the build.
- The wiring list in section 5 is from `grep -l onDeleteTrack`, not a trace of each path.

## 11. The build (after RECORD -2309)

**Commits on `records-track-rows-rename`:** `68d247b57` (the answers recorded; the tests with stubs only), `e08036861` (the
build), `8a6710dd3` (three more asserts that pinned "N points", rewritten). Planted control: `c2fe805e0` on
`records-track-rows-rename-revert`, `8a6710dd3` plus two lines (the diff against the head is those two lines).

**What was built, as the report said, with these differences:**
- The recording row reads "recording" alone (Q4); the row's figures and the tiles' come from one function,
  `trackDistanceAndTime` (`ui/track/TrackRowFigures.kt`), with `trackSubtitle` moved there from `TrackExportPanel.kt`.
- Rename is an outlined button first in the sheet's action row, with the Edit icon; the row is now a `FlowRow`
  (`RecordDetailsParts.kt`, used only by the track sheet) so three buttons wrap on a 360 dp phone instead of squeezing the last.
- The prompt is a plain `Dialog` shaped as `WaypointNameDialog` (`ui/track/TrackRenameDialog.kt`); its field takes focus with
  the name selected. The map bubble's details sheet (`MapBubbleLayer.kt:196`) passes no rename, as it passes no Delete.
- `TrackRecordingViewModel.kt` grew by 13 lines (860 to 873): the helper's construction and one delegating function.
- **Not in section 8 and found by CI:** my pre-build search missed three asserts pinning "N points"
  (`AvailabilityScreenSettingsPanelTest.kt:519`, `:592`; `GpxImportRecordsTest.kt:230`, `:231`). Run 47745231263's Street-map
  job failed them; `8a6710dd3` rewrites each to the new form, each case kept.
- The two tests first written on `createComposeRule` failed the red run on "Unable to resolve activity", not on the change;
  they now use `TrackDeleteTest`'s host-activity rule.

**Runs.**

| What | Commit | Run | Result |
|---|---|---|---|
| Red run, filtered to the six classes | `68d247b57` | 47744245399 | 35 tests, 26 failed: the predictions exactly (8 of 9 `TrackExportSubtitleTest`, the emptied-track case green; the Records case of `NetworkFixExclusionPerConsumerTest`; `RenameTrackUseCaseTest` trimmed and blank; all 4 `RoomTrackRepositoryRenameTest`; all 10 `TrackRenameTest`), plus `TrackRenameDialogTest` red for the wrong reason (above). The run reads "cancelled": my next dispatch on the same branch cancelled its other jobs after its test job had finished. |
| Head, full suite | `e08036861` | 47745231263 | Street-map job: 7740 tests, 3 failed (the three asserts above). "Build, test, publish APK" never reached tests: Gradle could not resolve the `org.jetbrains.kotlin.android` 2.4.21 plugin. |
| **Head, full suite** | **`8a6710dd3`** | **47748203612** | **Street-map job (every unit test with the Street map deleted): 1175 suites, 7764 tests, 0 failures, 24 skipped. Lint, tile Worker, route cutter, map styles: green.** "Build, test, publish APK" and "Release compiles and packages" failed at the same plugin lookup on attempt 1 and again on attempt 2 (rerun of failed jobs only). |
| **Planted control** | **`c2fe805e0`** | **47748250527** | **Street-map job: "7740 tests completed, 8 failed": exactly the 8 named before the run** (`RenameTrackUseCaseTest` trimmed and blank; `TrackRenameTest` Save-trims, cleared-name, imported-cleared; `TrackExportSubtitleTest` recording-alone; `NetworkFixExclusionPerConsumerTest` Records; `AvailabilityScreenSettingsPanelTest` recording row). No `e:` lines. Its "Build, test" job hit the same plugin lookup. |

**Stopped on CI (the rule: two failed attempts on one symptom).** The "Build, test, publish APK" job failed at Gradle's plugin
resolution four times from 03:52Z (runs 47745231263, 47748203612 twice, 47748250527), with "could not resolve plugin artifact
'org.jetbrains.kotlin.android:org.jetbrains.kotlin.android.gradle.plugin:2.4.21'" and a cold Gradle cache ("Cache not
found"). The same artifact answered 200 from the plugin portal and Maven Central when I checked, and the red run's same job at
03:42Z resolved it. Nothing on this branch touches a Gradle file. So the head's main job, and with it the uploaded test report
and the screenshots, are **not yet seen green**. The Street-map job ran the same unit suite on the same head and passed.

**Screenshots: not produced yet.** `TrackRowsRenameScreenshotTest` (six: the rows, the sheet with Rename, the prompt, each
light and dark) writes to `build/test-results/testDebugUnitTest/track-rows-rename/`, which only the main job uploads. It
passed in the Street-map job (it asserts only that each file was written); the pictures need one green main-job run.

**Needs a phone:** the sheet's three buttons on a real 360 dp phone at the default and largest font (the wrap); the prompt's
keyboard and focus; TalkBack on "6.2 km · 2 h 10 min" and on the Rename button; a failed rename's line sits above the list,
under the open sheet (as a failed delete's does), so on a phone the walker sees the unchanged title first and the line only
when the sheet closes. Robolectric draws no keyboard, no insets and no sheet window.

## 12. CI green on the build, and the screenshots

**The rerun cleared the plugin lookup.** Run 47748203612 on `8a6710dd3`, after its failed jobs were rerun: every job green
(`gh run view`: "Build, test, publish APK", "Release compiles and packages", the Street-map job, lint, tile Worker, route
cutter, map styles; the debug-only check skipped as on every branch). Its unit-test report, read from the JUnit XML: **1181
suites, 7794 tests, 0 failed, 24 skipped** (both test JVMs). The Street-map job: 1175 suites, 7764 tests, 0 failures, 24
skipped. Section 11's stop is superseded by this.

**Screenshots,** `TrackRowsRenameScreenshotTest`, Robolectric native graphics, 360 dp, in `docs/audits/img/2026-12-06-track-rows-and-rename/`:

| Picture | Light | Dark |
|---|---|---|
| Tracks rows: a recording row ("recording" alone), a renamed walk, an unnamed walk, an import, each with distance and time | `rows-light.png` | `rows-dark.png` |
| The details sheet's content with Rename, Share and Delete (Delete wraps to a second line at 360 dp) | `sheet-light.png` | `sheet-dark.png` |
| "Rename track", an unnamed track's: the empty field showing the start time, "Cancel", "Save" | `prompt-light.png` | `prompt-dark.png` |
| "Couldn't rename track." above the Tracks list | `rename-failed-light.png` | `rename-failed-dark.png` |

Made locally (`--max-workers=8`), 8 of 8 green; the times read in this machine's zone. Added after the green run: the two
failure pictures, and a taller window (860 dp) for the sheet's two, because run 47748203612's 640 dp capture cut the sheet
off above the wrapped Delete. The sheet test now asserts Delete is displayed before it captures. Robolectric draws no sheet
window, no scrim, no keyboard and no insets: the sheet picture is its content on the sheet's colours, as
`StopExitConfirmScreenshotTest` does, and the prompt is its own node.

**No long-press menu on Android.** The owner ruled where Rename lives on Android: **"Button in details sheet
(Recommended)"**, with "Long-press menu on row" rejected (RECORD -2309). The long-press menu with Share, Rename and Delete is
iOS's (Forager-iOS RECORD -338 Q3, -339). None was built here, so there is no picture of one.

**CI on the screenshot commit `326ef39ae`:** run 48040883325, every job green on its first attempt (the debug-only check
skipped). Unit-test report: **1181 suites, 7796 tests, 0 failed, 24 skipped**: two more than run 47748203612, the two
failure pictures. The eight pictures were also written there, under `track-rows-rename/` in the run's `unit-test-report`
artifact. `shared/` tree at `326ef39ae`: `40942d27a737dabf2df05743aacd5fb1e2cd7717`, the same as at `8a6710dd3`. Any commit
after `326ef39ae` touches this report only.

## 13. Independent review: S1, S3, S5 fixed; S2 by the owner's ruling; S4 answered

**S1, the rename rule in common code.** `RenameTrackUseCase` moved by `git mv` into `shared/src/commonMain` (package
unchanged; one doc line added). Its cases are in `shared/src/commonTest/.../domain/RenameTrackUseCaseCommonTest.kt` (5:
trimmed, blank and `null` to no name, long kept whole, a failure returned, the interface default "unsupported"). This needed a
build change, the first common test source set: `shared/build.gradle.kts` gains `commonTest` with `kotlin("test")` (the Kotlin
plugin's own version) and `libs.kotlinx.coroutines.test` (already in the catalog). Red first: `:shared:jvmTest` failed to
compile on "Unresolved reference 'RenameTrackUseCase'" before the move; after it, 5 of 5 green; `:shared:compileCommonMainKotlinMetadata`
green. :app's `RenameTrackUseCaseTest` stays (no test removed), now testing the moved class.
- **CI does not run `:shared:jvmTest`.** `ci.yml` runs :app's unit tests and `:shared:compileCommonMainKotlinMetadata`
  (`ci.yml:183`), not the shared tests; adding the task is a `ci.yml` change, a serialization point, so it is the planner's.
  Until then the common cases run in CI only through :app's copy.
- **Not moved: the row's figure text.** `trackDistanceAndTime` and `trackSubtitle` (with the "recording" rule) depend on
  `formatDistanceMeters` and `DistanceUnit` (`app/.../domain/model/DistanceUnit.kt:72`, which formats with `"%.1f".format`,
  JVM-only), `formatTimeSpan` (`app/.../domain/model/TimeSpanFormat.kt:13`), `NO_TIMES_IN_FILE` and `IMPORTED_LABEL`
  (`ui/track/TrackExportPanel.kt`) and `displayDateTime` (`ui/format/DisplayDates.kt:32`, `java.time`), all in :app.
  `ComputeTrackStatisticsUseCase`, `TrackStatistics` and `networkFixExclusionNote` are already in :shared.

**S3, the statistics on every recomposition.** `TrackExportRow` now keeps the line in `remember(track, distanceUnit,
is24Hour)` (`ui/track/TrackExportPanel.kt`), so it is worked out once per track, unit and clock setting. Not test-first: no
test here counts recompositions; the row tests read the same text.

**S5, a figure wrapping mid-number.** Inside each figure the spaces are now no-break spaces (`ui/track/TrackRowFigures.kt`), so
the row wraps only at " · "; "No times in file" keeps its ordinary spaces, and the tiles keep theirs (they do not wrap).
Red first: 11 asserts written with ` ` failed on the old code (8 `TrackExportSubtitleTest`, including a new one that
splits the imported line at " · " and reads each figure; `NetworkFixExclusionPerConsumerTest`; `GpxImportRecordsTest`;
`AvailabilityScreenSettingsPanelTest`). `rows-light.png` and `rows-dark.png` retaken: the import's line now breaks before "6.2 km".

**S2, a failed rename: the owner, 2026-12-08, verbatim choice "Keep the prompt open, error inside (Recommended)".** On a
failed write the "Rename track" prompt stays open with the typed name, and "Couldn't rename track." shows under the field
(the field's supporting text, error colour, the field marked in error, the line a polite live region for TalkBack). Save can
be tried again; Cancel closes. The line above the list is no longer set by a rename.
- How: `TrackRecordingUiState.trackRename` holds where the rename stands (`TrackRenameState`: SAVING, FAILED, SAVED; new
  file `ui/track/TrackRenaming.kt`). `TrackRecordingRenames` sets SAVING, then SAVED after the list is re-read, or FAILED
  after logging. The sheet closes the prompt on SAVED; the prompt shows the line on FAILED and holds both buttons, Back and a
  tap outside while SAVING, so it cannot close mid-write and miss a failure. A Rename tap or closing the prompt forgets the
  state (`TrackRecordingViewModel.clearTrackRename`), so each prompt opens clean.
- The rename callback through the chain is now one bundle, `TrackRenaming` (state, `onRename`, `onDone`), in the same files
  as before (MainActivity, `AvailabilityScreenRecords`, `AvailabilityCompactScaffold`, `JournalTab`, `RecordsTab`,
  `RecordDetailsSheet`, `RecordDetailsContent`).
- Red first, 5 new `TrackRenameTest` cases, each failing on the old behaviour: the prompt kept open with the text and the line;
  the live region; no line above the list (`tracksErrorMessage` null, one node with the words); Save retried after a failure,
  and the success then closing the prompt with the new title; Cancel after a failure closing, writing nothing more, and the
  next prompt opening clean. They replace the two cases written for the line above the list.
- `rename-failed-light.png` and `rename-failed-dark.png` retaken: the prompt with "Creek walk" kept and the line under it.

The local red run of S2 and S5 together: 64 tests, 16 failed, exactly the 11 and the 5 named above. Green after: 95 of 95 in
the ten affected classes (with `TrackDeleteTest`, `TrackRenameDialogTest`, `TrackSheet*`); the screenshot test 8 of 8.

**S4 (report only): can a track that is not recording read "recording"? Yes, in three windows; the sweep narrows them.** The
row reads "recording" for any non-imported track with no end time (`TrackRowFigures.kt`). The abandoned-track sweep
(`shared/.../EndAbandonedTracksUseCase.kt:94` to `:100`) ends an open row whose start is **earlier than this process's start**
and which is **not the watch's track**, at its last stored point (or its start, with none), through `endIfOpen`. It runs once
per process, from the first recording ViewModel's `init` (`TrackRecordingViewModel.kt:362`, `:364`; `AbandonedTrackSweepOnce`).
So:
1. **Before the sweep lands.** `init` reads the list and launches the sweep side by side; the list is read again only if the
   sweep ended something (`TrackRecordingLists.kt:48`). Until then a row left open by an earlier process reads "recording".
2. **A failed sweep.** A failure to list is logged and the next ViewModel created in the process tries again; a track that
   could not be read or written is counted in `failed` and logged, and stays open for this process.
3. **A row left open in this process.** The cut-off excludes every track started in this process, so a recording that died
   without its end written while the process lived (the earlier second-track fault is the recorded case) reads "recording" until
   the next process starts.
Before this change the same rows read "N points · recording" and the sheet "Still recording": the claim is the same, only the
words changed. No fix proposed here; recorded for the planner.

**CI on `c818815c4`:** run 48048153550, every job green on its first attempt (the debug-only check skipped). Unit-test report:
**1181 suites, 7800 tests, 0 failed, 24 skipped**, four more than run 48040883325 (5 new S2 cases and 1 new S5 case, less
the 2 cases for the line above the list). `shared/` tree at `c818815c4`: `67e3ac7cbc4dba9d39600660a75c77c8316d2126`. Any
commit after `c818815c4` touches this report only.
