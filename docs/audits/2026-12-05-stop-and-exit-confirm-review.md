# Review: Stop sheet and "Exit navigation?" confirms (`record-stop-confirm`, head 15f78cbfd)

Independent review against `pre-main` (merge base 2e4199692). Dispatch `prompts/preserved/2026-12-05-01-stop-and-exit-confirm.md`
and RECORD -2288, -2292, -2293 read on `records-after-173`; report `docs/audits/2026-12-05-stop-and-exit-confirm.md` and the four
screenshots read on the branch. Skills applied: field-instrument-interface, prior-art-before-interface. Code read, not run: I
ran no build; CI evidence is read from run logs. "[unverified]" marks what I could not confirm.

## Verdict

**Blocking: none.** Behaviour matches the five rulings. Three should-fix items (a test that cannot fail for two of the three
conditions in `returnExitAsks`, a report whose head totals disagree with CI and which omits the head run, and two dispatch-listed
cases not tested), and several notes.

## 1. Behaviour against each ruling

| Ruling | Evidence | Result |
|---|---|---|
| Stop while recording raises a sheet, "Stop recording" / "Keep recording" | `RecordingStopConfirm.kt:44` returns `{ asking = true }` while recording; `StopRecordingSheet.kt:79-80` two rows, Stop first; strings `values/strings.xml` `stop_recording_sheet_stop/keep`. Only `onStop` (`RecordingStopConfirm.kt:34-39`) calls `onToggleRecording`; `onKeep`, scrim, drag and Back go to `onKeep` | Matches |
| X and lit Return ask "Exit navigation?" during the return only | `ReturnExitConfirm.kt:21-28`: when `isReturning && !isArrivalHeld && !isNavigatingToWaypoint`, `onNavigationControl` becomes `raiseExitPrompt`; wired at `AvailabilityScreen.kt:557-562` and handed to the frame at `:695`. The frame feeds that one lambda to the card X and the lit Return (`AvailabilityScreenFrameCall.kt:227`) | Matches |
| Waypoint/route X ends at once | `returnExitAsks` is false for a waypoint target, so `waypointNavigationActions`' own `onNavigationControl` (`AvailabilityScreenWaypointNavigation.kt:81-83`) is used; the four existing waypoint/route-card test classes are not in the diff (verified by `git diff --stat`) | Matches |
| X while "Arrived" is held closes at once | `!isArrivalHeld` in `ReturnExitConfirm.kt:29`; real path `MainActivity.kt:715-717` calls `stopReturn()` | Matches (but see S1: the clause is not exercised by a test) |
| Notification Stop stays one tap | `TrackRecordingService.kt` not in the diff (`git diff --stat origin/pre-main...HEAD`: no service, ViewModel or `MainActivity` file) | Matches |

Nothing else changed: Record while not recording returns `onToggleRecording` itself (`RecordingStopConfirm.kt:44`, control test
green); Back's prompt: same `ExitNavigationPrompt`, same flag, same words moved to resources (`AvailabilityNavigationUi.kt:459-467`
diff is string literals to `stringResource` only; text identical); automatic stops (service halt, `MainActivity.kt:475-479`,
ViewModel) untouched. `AvailabilityScreenBackHandlers.kt` and `NavigationHud.kt` changes are comments only.

## 2. Paths that stop recording or end a return

`git grep` of `onToggleRecording`, `stopRecording(`, `stopReturn(`, `onNavigationControl`, `onToggleReturning`, `ACTION_STOP`,
`endWaypointNavigation`:

- Recording: the only UI caller is the Record badge's lambda (`TrailheadControls.kt:165`, both pill shapes via
  `CompactMapIconCluster.kt:111,127`), now the confirmed one (`AvailabilityScreen.kt:554-556`, `:707`). The raw
  `recording.onToggleRecording` is read only inside `recordingStopConfirm`. Notification `ACTION_STOP` (`TrackRecordingService.kt:148,401`)
  and halts (`:195-199`) are the ruled/automatic exceptions. No widget, tile or shortcut exists (report section 2.1, S6; not re-checked by me beyond the grep).
- Return: the raw `onToggleReturning` is read at `AvailabilityScreen.kt:189,459` (into `waypointNavigationActions`) and `:545` (the prompt's Exit,
  intended). The X and lit Return reach the screen only through `onNavigationControl`. No bypass found.
- One path the report's table (section 2.2) does not list: starting a waypoint navigation while returning pauses the return
  (`AvailabilityViewModelWaypointNavigation.kt:39`, `returnLeg.pause()` which calls `stopReturn()`), and ending it resumes the return. It is a
  deliberate Navigate tap, not an exit control, and the return comes back; see N4.

## 3. Tests

**The 30 routing tests.** The diff to the touched classes is only the added `composeRule.answerStopOrExitIfAsked()` call (or, in
`LandscapeLRulingsTest` and `MapBarPressFeedbackTests`, the same call appended to the touch loop). No assertion line is removed or
edited in those classes. The helper (`StopExitConfirmAnswer.kt`) answers only if the sheet or prompt is composed, with the
choice that calls the original callback, so each count means what it meant ("the touch reached that control"). Not vacuous: a
touch elsewhere raises neither, so the count stays 0. A property to know: under the plant (confirm bypassed) these still pass, so
they are routing tests only and do not guard the confirm. The report says this. Verdict: no loosening found.

**The two rewritten `AvailabilityScreenMapIconStackTest` tests.** Both are stronger or equal in what they pin:
`the HUD's close button raises the exit prompt during a return, and only its Exit exits` asserts 0 exits after the X, prompt
displayed, then 1 exit after Exit, prompt gone. `the exit is reachable by real touches across its bounds...` keeps the five
coordinate touches, asserts the prompt count is 1 after each (proof the touch reached the exit), puts it away with Keep, asserts
0 exits, and keeps the "still in fullscreen, no fall-through" check. Both go red under the plant (run 47483644337).

**The 20 new tests** (`StopRecordingConfirmTest` 8, `ExitNavigationConfirmTest` 8, `StopExitConfirmScreenshotTest` 4). The behavioural 16 use real
coordinate touches (`StopExitConfirmRig.touch`), written-out tags and words, and live state, so they were compiled and seen red
before the code existed. Meaningful: Stop does not stop; wording and order by bounds; Stop once; Keep; scrim; not-recording
starts at once; closes on its own; recreation via `StateRestorationTester`; the X, lit Return, Exit, Keep, Back-with-prompt, Back
unchanged, Arrived, Return-start. The four screenshot tests are evidence generators with weak assertions [not read line by line].

## 4. The plant and the pre-code run

- Plant `record-stop-confirm-revert` 558460254: `git diff a76914c5c origin/record-stop-confirm-revert` is exactly two lines:
  `RecordingStopConfirm.kt:44` returns `onToggleRecording`, and `ReturnExitConfirm.kt:29` returns `false`, each commented as planted.
- Run 47483644337: job "Build, test, publish APK": "7723 tests completed, 16 failed, 24 skipped"; Street-map job "7693 tests completed, 16 failed". The 16 are
  exactly: `StopRecordingConfirmTest` 7 (all but not-recording), `ExitNavigationConfirmTest` 5 (X, lit Return, Exit, Keep, Back-with-prompt),
  `StopExitConfirmScreenshotTest` 2 (the two prompt pictures), `AvailabilityScreenMapIconStackTest` 2 (the two rewritten). This is
  the report's revised prediction. Each failure is one this edit can produce; no failure belongs to another edit. The compile
  question (CLAUDE.md revert-runner rule): the build ran to `testDebugUnitTest`, and the totals (1175 suites, 7747 tests incl. 24 skipped) equal the head's, so the
  suites were the plant's own run, not stale [the failure set differs from the head run's 0 failures, which a stale run could not show].
- Pre-code run 47473989165: "16 tests completed, 12 failed", total across 2 suites; failed: 7 Stop + 5 Exit tests, the four controls green. Matches the report.
  Its lint and Street-map jobs failed (the report says configuration, "Plugin ... was not found"; I did not re-read those jobs).

What the plant does not cover: see S1.

## 5. Sheet state, double-tap, accessibility, strings, modularity

- **Recreation.** `rememberSaveable` flag (`RecordingStopConfirm.kt:29`), tested with `StateRestorationTester` while `recording` stays true. The doc comment
  (`:19-20`) also claims survival of process death; on a restore `LaunchedEffect(isRecording)` (`:30-32`) clears the flag if the first composition reads `isRecording == false`, so
  after process death the sheet probably does not return [unverified; the report's section 6 says the same]. Harmless (nothing stops), but the comment overclaims (N6).
- **Double-tap.** A second tap on the badge lands on the scrim and dismisses (`StopRecordingSheet.kt` doc; `a touch on the scrim` test), so a second tap cannot confirm.
  `onStop` clears the flag before calling, so the sheet leaves composition at once; a double-tap on the "Stop recording" row cannot call twice (one row, removed). Not tested as a double tap.
- **Touch target.** Rows are full width, `heightIn(min = 56.dp)`, clickable over the whole row (`StopRecordingSheet.kt:88-96`). Above the 48 dp minimum. Gloved/wet use: phone only.
- **TalkBack.** Rows are `Role.Button` with merged text. The badge still announces "Stop recording track" (`TrailheadControls.kt:164`) though activating it now asks. The sheet has no pane title or
  heading of its own beyond Material's default [unverified, not heard]. See N1.
- **Strings.** Six new resources in `values/strings.xml`, the only `values*` folder (`ls res | grep values`). The two hard-coded strings left in the area are pre-existing
  (`TrailheadControls.kt:164` contentDescription).
- **Modularity.** Three small new files (45, 29, 98 lines), `AvailabilityScreen.kt` 763 to 775 lines (under 800), `AvailabilityNavigationUi.kt` 470. The test monster
  `AvailabilityScreenMapIconStackTest.kt` (3498 lines, pre-existing) grew by 28 for the two rewrites. Acceptable; no new monster.
- **Convention check (prior art).** The report's section 9 records the check, and states plainly that the outdoor-app survey was not re-run this session and the sheet convention was
  "general, not checked". That is honest, but it is the dispatch's required prior-art record resting on the iOS designer's survey. The departure (X asking, where turn-by-turn
  apps usually end at once) is recorded as the owner's choice. Adequate for a ruled change.

## 6. Report against CI

- Head run **47486100114**: head sha 15f78cbfd, `workflow_dispatch`, now success on **attempt 2**; attempt 1 "Build, test, publish APK" failed at configuration
  (`Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21', apply: false] was not found`), the outside failure the repo has seen before. Attempt 2: "BUILD SUCCESSFUL", **1175 suites, 7747 tests, 0 failures, 0 errors, 24 skipped**;
  `StopRecordingConfirmTest` 8, `ExitNavigationConfirmTest` 8, `StopExitConfirmScreenshotTest` 4, all 0 failures.
- The report's results table (section 14) stops at the head before the section (a76914c5c, 47483642156) and the plant; it never names 47486100114, the run on the head that carries the report.
- The table says 47483642156 had "1169 suites ... 7717 tests". That run's log reads **1175 suites, 7747 tests, 24 skipped**, the same as the head and the plant. The 1169/7717 figures are from the earlier run 47478906879
  and are carried onto the wrong row (the CLAUDE.md "derived figure carried across a boundary" pattern). The red/green conclusions are unaffected.

## Findings

### Blocking
None.

### Should-fix
- **S1. Two of the three clauses of `returnExitAsks` are not pinned by any test.** `ReturnExitConfirm.kt:29` is `isReturning && !isArrivalHeld && !isNavigatingToWaypoint`.
  The Arrived test (`ExitNavigationConfirmTest`) sets `returning = false`, so it passes without the `!isArrivalHeld` clause; no test has a return and a waypoint target at once, so `!isNavigatingToWaypoint`
  can be deleted green (the existing waypoint test sets `returning = true`, but its fake leg's `pause()` sets it false, `AvailabilityScreenWaypointNavigateTest.kt:165-171`). The plant flips the whole function, so it cannot show this.
  In production the two cases may be unreachable (navigating to a waypoint pauses the return; whether `isReturning` is ever true with the hold is [unverified]), in which case the clauses are defensive: then either add a test that sets both flags, or
  drop the clauses and say why. As written they claim ruled behaviour no test checks.
- **S2. Fix the report.** Add run 47486100114 (success on attempt 2, attempt 1 the plugin-not-found failure, totals 1175/7747/0/24) to section 14, and correct 47483642156's totals from 1169/7717 to 1175/7747.
- **S3. Two cases the dispatch asked for are not tested.** (a) "a dismiss" of the exit prompt by a tap outside or the dialog's own Back: `ExitNavigationConfirmTest` covers Keep and Back only through the activity's toggle path, which `AvailabilityScreenBackHandlers.kt:111-122` itself says is not the dialog window's dismiss. (b) The pre-build report's test 4, "Back with the sheet up keeps recording", was dropped from the built class; Keep, scrim and recreation remain. Either test them or state in the report that they are phone-only.

### Notes
- **N1.** The badge's label "Stop recording track" now opens a question rather than stopping; TalkBack users hear a stop action and then a sheet with no stated question. The owner ruled no title; a pane title is new words, so it is the owner's call. Not heard on a phone.
- **N2.** The sheet's two rows are identical in style (no destructive emphasis, no divider, 56 dp each, adjacent). Order puts Stop above Keep, which is the safer way round for a thumb coming from below. Screenshots show this; no separation between them. Phone check with a gloved thumb.
- **N3.** `MainActivity.kt:670-672`'s lambda decides stop or start by reading `trackUiState.isRecording` when called. If the recording ends by the shade in the frame before the sheet's closing effect runs, "Stop recording" would take the start branch. Same hazard as a plain tap before this change; window is one frame.
- **N4.** Starting a waypoint navigation during a return ends the return without a prompt (`returnLeg.pause()`), and it resumes afterwards. Not listed in the report's path table; by the ruling's words (the X and the lit Return only) it is outside scope. Worth one line for the owner.
- **N5.** The prompt's Exit calls the raw toggle (`AvailabilityScreen.kt:545`): if the return ended in the instant between the prompt appearing and the tap, a toggle would start a new return. Pre-existing for Back's prompt; the closing effect (`BackHandlers.kt:139-141`) makes the window a frame.
- **N6.** The doc comment on `recordingStopConfirm` says the sheet survives process death; the code's own effect probably closes it (above). Reword to "activity recreation".
- **N7.** Screenshots: the sheet pictures are the sheet's content on a stand-in map with a drag handle, not the sheet window, scrim or the inset band; the report says so. The prompt pictures show the real screen during a return with the prompt centred (Keep navigating left, Exit right), light and dark both legible. Cosmetic: `AvailabilityNavigationUi.kt` imports `stringResource` and `R` out of order.
- **N8.** The head run's test total (7747) is the Summarize step's figure including skips; Gradle's "tests completed" excludes them (plant: 7723 + 24). Quote one convention in reports.

## For the owner to rule on
1. Whether the Stop sheet should carry a spoken title or pane title for TalkBack, and whether "Stop recording" should be visually set apart (colour or a divider) from "Keep recording" (N1, N2). The ruling gave two choices and nothing else; neither was added.
2. Whether starting a waypoint navigation during a return, which pauses the return without a prompt, is acceptable as is (N4).
3. Whether S1's two clauses stay (with a test) or go.

## Needs a phone (as the report says, plus)
Sheet over the real map with insets and scrim; TalkBack announcements; gloved/wet touch on the rows; the exit prompt's outside-tap dismiss; dark-mode switch with the sheet up; process death with the sheet up; the shade's Stop closing an open sheet.
