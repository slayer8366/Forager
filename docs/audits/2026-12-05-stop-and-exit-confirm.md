# Stop confirms from a bottom sheet; the navigation X asks "Exit navigation?": pre-build report

Dispatch: `prompts/preserved/2026-12-05-01-stop-and-exit-confirm.md` (branch `records-after-173`, 28e0c6525). Intent: RECORD
-2288, -2292. Branch `record-stop-confirm` from `origin/pre-main` 2e4199692. Written before any code. **Status: stopped after
this report; answered in section 7a, then built.** Three paths that stop a recording or end navigation are not clearly covered by the owner's rulings (section 7);
the dispatch says to ask rather than pick. Nothing is built.

## 1. The owner's words (quoted from the dispatch and RECORD -2288, -2292)

- Stop: **"Confirm from the bottom"**: a tap on Stop raises two choices from the bottom of the screen, "Stop recording" and
  "Keep recording"; asked with the note that it would change Android too.
- The X while navigating: **"Option 1, but apply to Android also"**. Option 1, from the iOS design (Forager-iOS `design-j1`,
  `docs/design/2026-12-04-ios-record-screen.md`, Q3), verbatim: "the X on the display, and the lit Return button, open 'Exit
  navigation?' with 'Your track will keep recording.', 'Exit' and 'Keep navigating'."
- What runs next: **"Android: Stop + X confirms"**.

The iOS design's Q3 was written about the **return** (navigating back to the start of the running track): its section 1.2 and
its table in 2.3 describe only the return's X. It does not mention navigation to a chosen waypoint or a route (dispatch
2026-09-28-502, RECORD -2187), which Android has and which needs no recording. [read: the design doc's sections 1.2, 2.3, 8]

## 2. Every path that stops a recording or ends navigation today

All [read] at 2e4199692. "Covered" means the rulings name it.

### 2.1 Stopping a recording

| # | Path | Where | What it does today | Covered? |
|---|---|---|---|---|
| S1 | The Record badge while recording ("Stop recording track") in the map cluster's pill | `ui/availability/TrailheadControls.kt:162`-`:173` → `onToggleRecording` → `MainActivity.kt:670`-`:672` → `TrackRecordingViewModel.stopRecording()` (`:644`) | One tap stops; the track is ended and an end waypoint saved | **Yes**, "Confirm from the bottom" |
| S2 | The same badge in the landscape L (horizontal pill) | `TrailheadControls.kt:188`-`:224`, `CompactMapIconCluster.kt:124`-`:131` | Same lambda as S1 | **Yes**, same control |
| S3 | The notification's "Stop recording" action in the shade | `service/TrackRecordingService.kt:398`-`:413` (`PendingIntent.getService`, `ACTION_STOP` → `stopRecording()` at `:148`) | One tap stops, with or without the app open. Its comment (`:365`-`:379`): "The shade is therefore the one control that must work regardless of what the UI believes" | **Not clearly** (Q-C) |
| S4 | The service halts a recording it cannot run (location permission gone, foreground refused) | `TrackRecordingService.kt:195`-`:199`, `halt()` `:288`-`:300`; the screen follows at `TrackRecordingViewModel.kt:389`-`:390` | Automatic, no user tap | Not a user control; unchanged |
| S5 | `MainActivity` stops the ViewModel's start when permission is missing at service start | `MainActivity.kt:475`-`:479` | Automatic roll-back | Not a user control; unchanged |
| S6 | Widgets, Quick Settings tile, app shortcuts | none: the manifest declares two alarm receivers and `TrackRecordingService`, no `appwidget-provider`, no `TileService`; `res/xml` holds only `data_extraction_rules.xml` and `file_paths.xml` | n/a | n/a |

### 2.2 Ending navigation

`isNavigating = isReturning || isArrivalHeld || navigatingToWaypoint != null` (`AvailabilityScreen.kt:245`). Three kinds of
navigation exist: the **return** to the start (needs a recording), the **arrival hold** after a return ends on arrival (RECORD
-845; "Counts as navigating", `AvailabilityScreenNavigation.kt:26`-`:31`), and a **waypoint or route navigation** (dispatch -502,
2026-11-05-05, 2026-11-06-05), which needs no recording.

| # | Path | Where | Return | Arrival hold | Waypoint / route | Covered? |
|---|---|---|---|---|---|---|
| N1 | The navigation card's X ("Stop navigating") | `ui/availability/NavigationInfo.kt:252`-`:258`, `onExit` = `navigation.onToggleReturning` (`CompactMapPortraitNavigationCard.kt:122`, `CompactMapLandscapeNavigationCard.kt:240`), which on the screen is `onNavigationControl` (`AvailabilityScreenFrameCall.kt:227`, `AvailabilityScreenWaypointNavigation.kt:80`-`:83`) | Ends at once (`stopReturn()`) | Closes the hold at once (`MainActivity.kt:715`-`:718`, RECORD -845) | Ends at once, walker left where they are (`endWaypointNavigation(false)`) | Return: **yes**. Hold: **not clearly** (Q-B). Waypoint/route: **not clearly** (Q-A) |
| N2 | The lit Return button (X in a circle, "Stop navigating") | `TrailheadControls.kt:174`-`:187`, the same `onNavigationControl` | Same as N1 | Same as N1 | Same as N1 | As N1 |
| N3 | System Back on the bare map, return navigation | `AvailabilityScreenBackHandlers.kt:126`-`:128` | Raises "Exit navigation?" (a loop Back can never confirm) | Same (the handler's `navigatingToWaypoint == null`) | n/a | "The system Back's prompt unchanged" (dispatch) |
| N4 | System Back, waypoint navigation | `AvailabilityScreenBackHandlers.kt:134`-`:136` | n/a | n/a | Ends with **no prompt** and retraces to where Navigate was tapped (owner's ruling under -502, Amendment 1) | Back: unchanged |
| N5 | Back from the route card's tier in fullscreen | `CompactMapRoutePlotting.kt:443`-`:447` → `endWaypointNavigation(true)` (`AvailabilityScreen.kt:618`) | n/a | n/a | Ends with no prompt (2026-11-06-05, Amendment 3) | Back: unchanged |
| N6 | The target waypoint deleted | `AvailabilityScreenNotices.kt:102`-`:107` | n/a | n/a | Ends and says so | Automatic; unchanged |
| N7 | Arrival; the hold's own end; Stop while returning | `TrackRecordingViewModel.kt:778`-`:784`, the watch copies | Ends | Ends | n/a | Automatic, or via S1's sheet; unchanged |

## 3. What I propose to build once the questions are answered

### 3.1 The Stop sheet

**Form: the app's existing modal bottom sheet, reused.** The one sheet pattern in the app is Material 3 `ModalBottomSheet` as
`ui/log/RecordDetailsSheet.kt:137`-`:165` uses it: `rememberModalBottomSheetState(skipPartiallyExpanded = true)`, the map chrome
container at 80% over a map (`mapChromeContainerColor`, `MapChromeSheetNavigationBar()` from `ui/map/MapChrome.kt:187`), content
colour opaque (CLAUDE.md, "Nothing fully obstructs the map view"). `RouteCard.kt` is a docked card, not a modal sheet, so it is
not the pattern. No new component style: a new small file `ui/availability/StopRecordingSheet.kt` (one job: the sheet and its two
rows, about 80 lines) holding the same `ModalBottomSheet` call with two full-width rows, in the ruling's order: "Stop recording"
then "Keep recording". Each row at least 56 dp tall (above the 48 dp minimum; field-instrument rule 2). No title and no extra
text: the ruling names two choices and nothing else (planner's reading to confirm; the dispatch's "exact strings" are the two).

**Where it is wired.** In the screen, not in `TrailheadControls`: a small holder file `ui/availability/RecordingStopConfirm.kt`
(remembered state plus the wrapped lambda) composed in `AvailabilityScreen.kt` next to `ExitNavigationPrompt` (`:541`), so the
pill keeps calling one lambda and S1 and S2 are covered by one change. A tap on the badge while recording raises the sheet;
"Stop recording" calls the existing `onToggleRecording` (so `MainActivity`'s `stopRecording()` path, and its save of the end
waypoint, is unchanged); "Keep recording", a tap on the scrim, a swipe down and Back all dismiss and keep recording. A tap on the
badge while **not** recording is unchanged (starts, with no sheet). `AvailabilityScreen.kt` is 763 lines; the addition is about
ten lines, kept under 800 (modular-code). `MainActivity.kt` (785) is not touched.

### 3.2 The "Exit navigation?" prompt on the X and the lit Return

**Form: the existing `ExitNavigationPrompt` (`AvailabilityNavigationUi.kt:446`-`:466`), reused unchanged in shape**, the same
`AlertDialog` that Back raises today, so the X, the lit Return and Back show one prompt. N1 and N2 both reach the screen's
`onNavigationControl`; wrapping that one lambda covers both. "Exit" calls today's `onNavigationControl`; "Keep navigating", a tap
outside and the dialog's own Back keep navigating. The same `showExitNavigationPrompt` state the Back handler toggles is used, so a
Back press while the prompt is up still dismisses (`AvailabilityScreenBackHandlers.kt:126`-`:128` unchanged). **Scope depends on
Q-A and Q-B.**

## 4. Strings and resource names

All in `app/src/main/res/values/strings.xml` (the only `values` folder). The prompt's four strings are hard-coded in
`AvailabilityNavigationUi.kt:452`-`:461` today; they move to resources with the same text, so Back's prompt reads identically.

| Resource | Text |
|---|---|
| `stop_recording_sheet_stop` | Stop recording |
| `stop_recording_sheet_keep` | Keep recording |
| `exit_navigation_prompt_title` | Exit navigation? |
| `exit_navigation_prompt_text` | Your track will keep recording. |
| `exit_navigation_prompt_exit` | Exit |
| `exit_navigation_prompt_keep` | Keep navigating |

`track_recording_notification_stop_action` ("Stop recording", `strings.xml:8`) is left as it is: a different control.

## 5. What TalkBack announces

- The badge keeps its label "Stop recording track" (`TrailheadControls.kt:164`); double-tap opens the sheet.
- The sheet: Material's `ModalBottomSheet` gives its pane a title ("Bottom Sheet" in material3's default strings) and a drag
  handle with dismiss/expand actions; then the two rows, read as "Stop recording, button" and "Keep recording, button".
  [inferred from material3 1.5.0-alpha26's defaults, `gradle/libs.versions.toml:21`; not heard on a phone]
- The prompt: as today for Back, an `AlertDialog`: title "Exit navigation?", the text, then "Exit" and "Keep navigating".
  [inferred; not heard]
- A named pane title for the sheet ("Stop recording?") would be new words; not proposed without the owner.

## 6. A second tap, rotation, process death

- **A second tap on Stop while the sheet is up** lands on the sheet's scrim, which dismisses it: the recording keeps going. A
  second tap never confirms. Same for the X: the dialog is its own window, a tap outside dismisses (keep navigating). This keeps
  the Back rule's reasoning ("do not let a second press confirm", `AvailabilityScreenBackHandlers.kt:111`-`:112`).
- **Rotation:** `MainActivity` handles `orientation|screenSize|screenLayout|keyboardHidden` itself
  (`AndroidManifest.xml:176`), so it is not recreated and `remember` state survives; the sheet and prompt stay up. A dark-mode
  switch (`uiMode`, not listed) recreates the activity. I propose `rememberSaveable` for the sheet's flag so it survives that and
  process death; the Back prompt's existing `remember` (`AvailabilityScreenBackHandlers.kt:123`) is not changed.
- **Process death with the sheet up:** the recording runs in the service and is untouched. On return the sheet is shown again
  only while the screen still reads `isRecording`; a `LaunchedEffect(isRecording)` closes it when the recording ends by any other
  route (the shade, a halt), as the prompt already does for navigation (`AvailabilityScreenBackHandlers.kt:139`-`:141`). Whether
  the screen reads `isRecording` true before the take-up runs after a process death is not verified; if it reads false first, the
  sheet closes (nothing is stopped). Needs a phone.

## 7. Questions for the planner (stop here)

**Q-A. The X and the lit Return during a waypoint or route navigation.** The ruling's option text was written for the return
(section 1). During a waypoint navigation with **no recording**, "Your track will keep recording." is false (field-instrument
first rule). And Back during a waypoint navigation ends it with no prompt by the owner's ruling under -502, so a prompt on the X
but not on Back would make the deliberate press ask and the stray one not. Options, none marked:
- The prompt on the X and the lit Return for every navigation, with the ruled text; and, for a waypoint navigation with no
  recording, other words the owner approves.
- The prompt for the return only (as the iOS design described); a waypoint or route navigation's X ends at once, as today.
- The prompt for every navigation while a recording runs; a waypoint navigation with no recording ends at once.

**Q-B. The X while "Arrived" is held** (RECORD -845). The return has already ended; the X closes the display. Prompt or not?

**Q-C. The notification's "Stop recording" in the shade** (S3). A bottom sheet cannot rise from the shade without opening the
app, and the code records why the shade's stop must work whatever the app believes. Does "Confirm from the bottom" reach it, or
does it stay one tap? (Also: `TrackRecordingService.kt` is being edited by another coder now; any change there waits.)

Not asked, read as covered: S1 and S2 (the badge in both pill shapes); N1 and N2 for the return; the Back paths N3 to N5
unchanged; the automatic paths S4, S5, N6, N7 unchanged.

## 7a. The owner's answers (RECORD -2293, 2026-12-05, verbatim choices)

- Q-A: **"Return only (Recommended)"**: the X and the lit Return ask "Exit navigation?" during the return only; waypoint and
  route navigations end at once, as today (rejected: "Whenever recording", "Every navigation"). So the four waypoint and
  route-card X tests in section 8 stay as they are.
- Q-B: **"No prompt (Recommended)"**: the X while "Arrived" is held closes at once (rejected: "Prompt there too").
- Q-C: **"Stays one tap (Recommended)"**: only the on-screen Stop confirms; the shade's Stop is unchanged (rejected: "Open app to
  confirm"). `TrackRecordingService.kt` is not touched.

The planner accepted the design in section 3 (the reused sheet pattern in a small new file, the existing prompt, the strings
in `values/strings.xml`, `rememberSaveable`). The build follows sections 3, 4 and 8 with these answers: the prompt is raised
only when `isReturning` is true and no waypoint is the target; in every other state the X and the lit Return do what they do
today.

## 8. Tests: red before, green after

New Robolectric Compose classes on the real `AvailabilityScreen` (the harness `AvailabilityScreenMapIconStackTest` and
`AvailabilityScreenBackNavigationTest` use), with real coordinate touches (`performTouchInput`), since the claim is what a finger
gets:

`StopRecordingConfirmTest` (new):
1. A touch on the badge while recording does not call `onToggleRecording` and shows the sheet. (Red before: called once.)
2. "Stop recording" calls `onToggleRecording` once and closes the sheet. (Red before: no sheet node.)
3. "Keep recording": not called, sheet gone. (Red before: no sheet node.)
4. Back with the sheet up: not called, sheet gone. (Red before.)
5. A touch on the badge while not recording calls `onToggleRecording` at once, no sheet. (Green before and after: the control.)
6. The sheet closes on its own when `isRecording` goes false. (Red before.)
That "Stop recording" saves is the existing path's (`TrackRecordingViewModelTest` on `stopRecording()`); not re-tested here.

`ExitNavigationConfirmTest` (new), scope per Q-A/Q-B:
1. The X during a return raises "Exit navigation?" and does not end it. (Red before: ends at once.)
2. The lit Return does the same. (Red before.)
3. "Exit" ends navigation; the recording flag is unchanged. (Red before: no prompt.)
4. "Keep navigating" and a tap outside keep navigating. (Red before.)
5. Back's prompt: the existing Back tests stay green unchanged (`AvailabilityScreenBackNavigationTest`, and the Back prompt tests
   in `AvailabilityScreenMapIconStackTest`).

Existing tests whose assertion is the old behaviour the rulings change (they will go red and are updated to the new behaviour,
not loosened; each named in the commit):
- `AvailabilityScreenMapIconStackTest`: "the HUD's close button exits directly without the prompt" (`:977`). The two real-touch
  record tests at `:2023` and `:2041` use `setScreen`'s default, not recording, so a touch still starts at once: unaffected. The
  two `@Ignore`d real-touch tests at `:1924` and `:1955` (recording, harness-only no-op) would assert the old one-tap stop; they
  stay `@Ignore`d and untouched, and this is named here so nobody reads them as coverage.
- Depending on Q-A: `AvailabilityScreenWaypointNavigateTest` "the HUD's X ends it and stays on the map" (`:497`),
  `RouteCardNavigatingButtonsTest` (`:152`, `:169`), `RouteCardNavigatedFromCardEndsTest` (`:133`),
  `RouteCardStopDeletedWhileNavigatingTest` (`:123`).
- Comments that state the old rule and would become false: `NavigationHud.kt` "The exit" part, `AvailabilityScreenBackHandlers.kt`
  `:110`-`:111` ("neither asks"), `AvailabilityNavigationUi.kt:437`-`:444`.

The planted control (`record-stop-confirm-revert`): the wrapped Stop lambda calls `onToggleRecording` directly; predicted red:
`StopRecordingConfirmTest` 1 to 4 and 6; green: 5. A second plant on the X wrapper:
`ExitNavigationConfirmTest` 1 to 4 red.

## 9. Conventions checked (prior-art-before-interface)

- **Ending a recording:** the iOS design's survey found the outdoor apps it could check end a recording in two steps (its
  section 2.2, sources S20, S21; S21 by a search summary only). Not re-checked this session. The ruling follows that camp.
  Apple's guidance against alerts for undoable actions is the other camp (same section); a stop is not undoable here (a new
  Record starts a new track, `TrackRecordingViewModel.kt:459`-`:519` per that design), so it does not apply.
- **The sheet:** a modal bottom sheet holding a short list of actions is Material's standard alternative to a menu or dialog for
  mobile [general, not checked this session]; it is the app's one existing sheet pattern.
- **Ending navigation:** a turn-by-turn app's on-screen X commonly ends navigation at once without asking [general, not checked
  this session], which is what Android does now by an earlier owner ruling (`NavigationHud.kt`, "The exit"). The new ruling
  departs from that on purpose; recorded here as a departure the owner chose, with the reason in the iOS design's Q3.

## 10. Field-instrument check

- *Is it still recording after I touched Stop?* With the sheet up the badge is still filled red behind the 80% scrim; "Keep
  recording" says what happens. Nothing claims a stop until "Stop recording" is touched.
- *Thumb:* the sheet's rows are at the bottom edge, in reach whichever side the cluster sits.
- *Honesty:* "Your track will keep recording." is true only while a recording runs: Q-A.
- *Battery:* no listener or screen-on time added.

## 11. Needs a phone

The sheet and dialog over the real map at 80%; real insets under the sheet (Robolectric reports none); TalkBack's announcements
(section 5); a gloved or wet touch on the rows; process death with the sheet up (section 6).

## 12. Disclosures

- **Confirmed against inferred:** every file and line in sections 2 to 6 was read at 2e4199692, except where marked [inferred] or
  [general]. TalkBack's pane title is inferred from material3's defaults.
- **Could not determine:** whether the screen reads `isRecording` true before the take-up after a process death (section 6).
- **Premises that were wrong or have moved:** the dispatch says the X "ends navigation at once while the system Back raises
  'Exit navigation?'". True for the return; for a waypoint navigation Back also ends at once, with no prompt (N4). The dispatch's
  premise and the iOS design both describe only the return.
- **Decided beyond scope:** none built. Proposed beyond the ruling's words: no title on the sheet, `rememberSaveable` for its
  flag, moving the prompt's existing strings to resources (same text).

## 13. The build (after section 7a)

**Tests first.** 085113815 added `StopExitConfirmRig`, `StopRecordingConfirmTest` (8) and `ExitNavigationConfirmTest` (8) with
no production change. CI run 47473989165 (filtered to the two classes), job "Build, test, publish APK": "16 tests completed, 12
failed". Red, for the predicted reasons: every Stop test but the not-recording control (`StopRecordingConfirmTest.kt:45`, the
touch stopped at once; the rest, no sheet), and the X, the lit Return, Exit, Keep navigating and Back-with-the-X's-prompt
(`ExitNavigationConfirmTest.kt:41`, the return ended at once; the rest, no prompt). Green, the four controls: Record while not
recording starts; Back raises the prompt; the X at Arrived closes at once; Return while not navigating starts. That run's
"Street map deleted" and lint jobs failed at configuration on "Plugin ... was not found" (an outside failure; not rerun, since
only the test job carried this evidence).

**The code** (files and jobs):
- `StopRecordingSheet.kt` (new): the sheet, as section 3.1.
- `RecordingStopConfirm.kt` (new): the open flag (`rememberSaveable`), the sheet while open, the wrapped Record callback, and
  the close when the recording ends by another route.
- `ReturnExitConfirm.kt` (new): `withReturnExitConfirm`, the X and the lit Return raising the existing prompt during a return
  only (7a).
- `AvailabilityScreen.kt`: builds both after the Back handlers and hands them to the frame in place of the raw bundle and
  actions (763 to 775 lines).
- `AvailabilityNavigationUi.kt`: the prompt's four strings from `values/strings.xml`, same text.
- `NavigationHud.kt`, `AvailabilityScreenBackHandlers.kt`: comments that stated the old rule, marked superseded.
- `values/strings.xml`: the six strings of section 4.

**Existing tests changed** (their assertion was the ruled-old behaviour): `AvailabilityScreenMapIconStackTest`, "the HUD's close
button exits directly without the prompt" is now "the HUD's close button raises the exit prompt during a return, and only its
Exit exits"; "the exit is reachable by real touches across its bounds, in fullscreen with the cluster minimised" now counts each
touch by the prompt it raises, put away with "Keep navigating", and still checks no touch fell through to the map. Any other
existing test the full run turns red is listed below with the reason, before it is changed.

**Screenshots:** `StopExitConfirmScreenshotTest`, light and dark, the sheet and the prompt, each the main window with the overlay
window drawn over it (section 11: insets are not the phone's).

**The planted control, predicted before it runs** (`record-stop-confirm-revert`, two one-line plants: `recordingStopConfirm`
returns `onToggleRecording` whatever the state; `returnExitAsks` returns `false`):
- Red: `StopRecordingConfirmTest` 7 of 8 (all but "a touch on Record while not recording starts at once"); `ExitNavigationConfirmTest`
  5 of 8 (the X, the lit Return, Exit, Keep navigating, Back with the X's prompt up); `StopExitConfirmScreenshotTest` 4 of 4 (no
  sheet or prompt to capture); the two changed `AvailabilityScreenMapIconStackTest` tests.
- Green: the three Exit controls and the Stop control above; everything else.

**The first full run at 24cb368b3** (run 47475443750; attempt 1's test jobs failed at configuration on "Plugin
[id: 'org.jetbrains.kotlin.android' ...] was not found", an outside failure, and were rerun): lint green; "Build, test, publish
APK" "7723 tests completed, 30 failed, 24 skipped"; the Street-map job the same 30. All 20 new tests green. The 30 are one
family my section 8 under-counted: routing tests that touch Stop while recording, or the X or the lit Return during a return,
and count the touch by the callback it calls. The touch now raises the sheet or the prompt, so the count is 0:
- `RouteCardBesideBarTest` (3), `RouteCardLandscapeBarTest` (3), `RouteCardLandscapeBar270Test` (3),
  `RouteCardShortLandscapeBarTest` (3), all through `RouteCardBarRig.touchesReachStopAndReturn`;
- `HudLandscapeT11FixesAt780Test` and `HudLandscapeT11FixesAt823Test`, item 3, 3 each;
- `LandscapeLRulingsTest` D3 (2); `LayoutFixesShortLandscapeTest` TR3 guard (2);
- `MapBarPressFeedbackPortraitTest`, `...Landscape90Test`, `...Landscape270Test`, record and return edges (3);
- `MapTopCardPortraitScreenTest`, `...Landscape90ScreenTest`, `...Landscape270ScreenTest`, the X (3);
- `RoundedMapCardTouchTest`, the X (2).

Their claim (a real touch there reaches that control and nothing else) still holds; only how a reached Stop or X shows itself
changed. Each now calls one shared helper after its touch, `StopExitConfirmAnswer.kt`'s `answerStopOrExitIfAsked()`: if the
sheet or the prompt is up, it answers with "Stop recording" or "Exit", which calls the callback the touch used to call, so every
count and assertion is unchanged. Neither can be raised by a touch anywhere else, so a stray touch still counts nothing. No
assertion was removed or loosened; the planted control's run shows whether these still bite (with the plant they call the
callback directly again and should pass: they are routing tests, not confirm tests, and are not among the predicted reds).

**Screenshots, and a revised prediction for them.** Robolectric could not draw the sheet's window (run 47482243086: its node's
capture was the scrim's grey alone, its window root's capture the activity's pixels); the prompt's own node captures cleanly.
So, from c5f874fe8, `StopExitConfirmScreenshotTest` draws the prompt's node centred over the activity's capture, and the sheet as
its own content (`StopRecordingSheetContent`, split out of the sheet with no change) on a surface of the sheet's colours with
Material's drag handle over the stand-in map. The sheet pictures no longer go through the Stop button, so under the planted
control they stay green: **revised prediction, written before the plant runs again on this head: red `StopExitConfirmScreenshotTest`
2 of 4 (the two prompt pictures), not 4**; the rest as above. The rig's fixture moved to 0° 0° so no real place is in a
picture or a committed file.

## 14. Results

| What | Commit | Run | Result |
|---|---|---|---|
| Tests alone, before the code | 085113815 | 47473989165 (filtered to the two classes) | "16 tests completed, 12 failed": the predicted 12 red, the 4 controls green |
| First full run of the code | 24cb368b3 | 47475443750 (failed jobs rerun once: "Plugin ... was not found") | 30 routing tests red, listed in section 13; the 20 new tests green |
| Routing tests answer the confirm | bb63b1ac7 | 47478906879 | all jobs green |
| Screenshot attempts | 7ec5af24e, 0f68f69ea, c5f874fe8 | 47481480491, 47482243086, 47482933695 (filtered) | section 13: the sheet's window cannot be drawn here |
| **Head before this section** | **a76914c5c** | **47483642156** | **every job green on attempt 1; "Build, test, publish APK": 1175 suites, 7747 tests (the summary's count, the 24 skipped included), 0 failures; the Street-map job: 1169 suites, 7717 tests, 0 failures, 24 skipped** (lint green). Corrected by review S2: this row first gave the Street-map job's 1169 / 7717 as if they were the run's.; `StopRecordingConfirmTest` 8/8, `ExitNavigationConfirmTest` 8/8, `StopExitConfirmScreenshotTest` 4/4 |
| **Planted control** | **558460254** on `record-stop-confirm-revert` (a76914c5c plus the two plant lines; the diff against the head is those two lines) | **47483644337** | **"7723 tests completed, 16 failed" in "Build, test, publish APK" and "7693 tests completed, 16 failed" in the Street-map job: exactly the revised prediction**: `StopRecordingConfirmTest` 7 (all but the not-recording control), `ExitNavigationConfirmTest` 5 (the X, the lit Return, Exit, Keep navigating, Back with the X's prompt), `StopExitConfirmScreenshotTest` 2 (the prompt pictures), `AvailabilityScreenMapIconStackTest` 2 (the two changed tests). No compile error (`e:` lines: none). Its lint job failed on a Maven 429 and was rerun alone. |

An earlier plant run at 54427d0ff and b67b32c1a (run 47478934616, before the screenshot change) gave 18 red, the first
prediction exactly (4 screenshot tests then). The real branch holds the unplanted lines (`RecordingStopConfirm.kt:44`,
`ReturnExitConfirm.kt:29`), checked after each plant.

**Screenshots** (from run 47483642156's unit-test report), in `docs/audits/img/2026-12-05-stop-and-exit-confirm/`:
`stop-sheet-light.png`, `stop-sheet-dark.png` (the sheet's content and colours at 80% over a stand-in map, with Material's drag
handle; not the sheet's window, scrim or slide-in), `exit-prompt-light.png`, `exit-prompt-dark.png` (the real screen during a
return with the prompt's own node drawn centred; Robolectric draws no dialog scrim). The fixture is at 0° 0°.

**Conventions checked:** section 9; the sheet follows the app's one modal sheet; the prompt is the existing one.

**Not tested here, needs a phone** (in order, cheapest first):
1. Tap Stop while recording: the sheet slides up from the foot, its band follows the sheet, the map shows through at 80%;
   "Stop recording" ends and saves the track (the track appears in Records with its end marker); "Keep recording", a scrim tap,
   a swipe down and Back each leave the badge red and the line growing.
2. Light and dark, and a dark-mode switch with the sheet up: the sheet comes back up (rememberSaveable).
3. During a return: the card's X and the lit Return each raise "Exit navigation?" centred with the scrim; "Exit" ends the
   return and the recording goes on; "Keep navigating", a tap outside and Back keep it. A waypoint or route navigation's X ends at
   once; the X while "Arrived" is held closes at once.
4. TalkBack: what the sheet's pane is called on open (section 5 inferred "Bottom Sheet"), and the two rows read as buttons.
5. The shade's "Stop recording" still stops at once with the app open and closed, and an open sheet closes when it does.
6. Process death with the sheet up (section 6: not determined whether it returns).
7. Gloved or wet thumb on the 56 dp rows.

## 15. The review and the owner's answers (RECORD -2296), before any further code

The independent review: `docs/audits/2026-12-05-stop-and-exit-confirm-review.md` on `review-stop-confirm`, de0385baf. Blocking
none; should-fix S1 to S3; notes N1 to N8.

**The owner's words, 2026-12-05, verbatim choices:** **"Fix S1–S3, then merge (Recommended)"**; the sheet: **"Set Stop apart +
spoken title"** ("Stop recording" in the error colour, a TalkBack-only pane title such as "Stop recording?", no visible title or
new visible words); a waypoint started during a return: **"Ask 'Exit navigation?' too"** (the same prompt first; Exit pauses the
return and starts the waypoint as today; Keep navigating keeps the return).

### 15.1 Every entry point that starts a waypoint or trip navigation [read at 15f78cbfd]

All of them reach one function, `startWaypointNavigation` (`AvailabilityScreenWaypointNavigation.kt:37`), which calls the
ViewModel's start (`AvailabilityViewModelWaypointNavigation.kt` `startNavigation`, where `returnLeg.pause()` pauses a running
return):

| Entry point | Where | Reaches the start through |
|---|---|---|
| Maps tab, a waypoint's bubble, Navigate | `ui/map/MapBubbleLayer.kt:167`-`:170` | the map's bubble sources, `AvailabilityScreen.kt:646` |
| Maps tab, a waypoint's details sheet, Navigate | `MapBubbleLayer.kt:212`-`:215` | the same |
| Maps tab, a trip's bubble and details card, Navigate | `ui/map/MapBubbleTripActions.kt:17`-`:20`, `:44`-`:47` | `AvailabilityScreen.kt:648` |
| Maps tab, the route card's stops, Navigate | `CompactMapRouteStops.kt:35`-`:53` | the map's bubble sources |
| Journal, Records, a waypoint row's Navigate (Waypoints and All) | `ui/log/RecordsTab.kt:276`, `:382`, `:391` | `ScreenMapBundles.kt:56`, from the frame's start (`AvailabilityScreenFrameCall.kt:124`, `:204`) |
| Journal, Records, the details sheet's Navigate | `RecordsTab.kt:461`-`:464` | the same |
| Journal, an entry's map, a waypoint bubble's Navigate | `ui/log/JournalTab.kt:693`-`:694` | the same |

Not a start by the walker: a navigation picked back up when the app opens again (the store's restore), which resumes one already
chosen. No other caller of `onNavigateToWaypoint` or `onNavigateToTrip` exists outside tests (`git grep`).

**Which the ruling covers.** "A waypoint started during a return": every row above, when a return is running (`isReturning`),
not while "Arrived" is held (the return has ended: RECORD -2293's "No prompt") and not while a waypoint navigation already runs
(the return is then paused, not running, and choosing another target keeps it paused, `startNavigation`'s first branch; the
return's X does not ask then either, "Return only"). This is the same condition the X and the lit Return ask under
(`returnExitAsks`), so one rule covers both. I read these as within the ruling's words, not as open questions; if the planner
reads "during a return" to include a paused one, that is one condition to change.

### 15.2 What will be built, test-first

- **N4:** the start is wrapped like the X: while `returnExitAsks`, a start raises the same prompt and remembers the target;
  "Exit" starts it (the return pauses, as today); "Keep navigating", Back and any other close forget it. Tests through the real
  screen and ViewModel (`AvailabilityScreenWaypointNavigateTest`'s harness, its fake return leg): Navigate on the bubble and on a
  Records row during a return raises the prompt and neither starts nor pauses; Exit starts the waypoint and pauses the return
  once; Keep navigating keeps the return; with no return, Navigate starts at once (the existing tests). The existing test "a
  return under way is overruled by Navigate, ..." asserts the old one-tap start; it gains the prompt and its Exit, every later
  assertion kept.
- **S1:** both clauses are reachable as transient states, so both stay, each pinned: `holdArrival()` sets `isArrivalHeld` while
  `isReturning` is still true until the next update (`TrackRecordingViewModel.kt:430`-`:433`); and a waypoint start pauses the
  return in another ViewModel (`returnLeg.pause()`), so the two flags can briefly both read true. Tests: the X with `returning`
  and `arrivalHeld` both true closes at once with no prompt; the X with `returning` true and a waypoint navigation set ends the
  waypoint at once with no prompt. Each goes red if its clause is removed.
- **S3:** the prompt's own dismiss (a touch outside its window, and Back dispatched to its window) and Back with the sheet up,
  if Robolectric can drive the dialog window; if it cannot, said so here with what was tried, and left for the phone.
- **The sheet:** "Stop recording" in `MaterialTheme.colorScheme.error`; a pane title read by TalkBack only, "Stop recording?",
  from `values/strings.xml` (`stop_recording_sheet_pane_title`), set on the sheet's content as `paneTitle`; no visible title.
  Tests: the row's text colour is the theme's error colour (read from the rendered text's colour in the semantics, or from
  pixels); the sheet exposes the pane title and no node shows the words as text.
- **S2:** sections 13 and 14's totals corrected (the 1169 suites / 7717 tests are the Street-map job's; "Build, test, publish
  APK" reads 1175 / 7747 with skips), with the job named for each figure.
- The plant branch gains a plant for each new behaviour, predicted here before it runs.

## 16. Section 14 corrected (review S2), and the second round's plant, predicted before it runs

**S2.** Each CI run here has two test jobs with different totals: "Build, test, publish APK" (its summary: 1175 suites, 7747
tests, the 24 skipped included; Gradle's own line counts 7723 completed, skips excluded) and "The app builds and its tests pass
with the Street map deleted" (1169 suites, 7717 tests; Gradle 7693). Section 14's head row has been corrected to name both. The
first round's head, 15f78cbfd, ran as **47486100114**: success on attempt 2 (attempt 1's "Build, test, publish APK" failed at
configuration, "Plugin [id: 'org.jetbrains.kotlin.android' ...] was not found"; failed jobs rerun once), 1175 / 7747 / 0 failures
in "Build, test, publish APK". This round's head run is named in the hand-back, not chased here.

**The extended plant** (`record-stop-confirm-revert`, the head merged in): the first round's two plant lines are put back (their
reds stand: run 47483644337) and five narrower plants replace them, one per new behaviour, because the S1 tests watch the X and a
plant that turns all asking off would leave them green:
- P1 `returnExitAsks` is `isReturning` alone (S1's two clauses gone);
- P2 "Stop recording" in the default colour and no pane title;
- P3 a waypoint start is not wrapped (N4);
- P4 the prompt's own dismiss calls Exit (`ExitNavigationPrompt`'s `onDismissRequest = onExit`; S3);
- P5 the sheet's own dismiss calls Stop (`onDismissRequest = onStop`; S3).

Predicted red, 14: `ExitNavigationConfirmTest` "with the return flag and Arrived both set ..." and "with the return flag and a
waypoint navigation both set ..." (P1), "a touch outside the prompt's window ..." and "Back delivered to the prompt's own window
..." (P4); `StopRecordingConfirmTest` the two colour tests and the pane-title test (P2), "a touch on the scrim ..." and "Back
delivered to the sheet's own window ..." (P5); `AvailabilityScreenWaypointNavigateTest` the four "during a return, ..." tests and
"a return under way is overruled by Navigate, ..." (P3). Everything else green, the first round's confirm tests included (their
plants are gone).

**This round's tests before the code:** 637a1771d (run 47494240845) did not compile (`e: ... Unresolved reference 'getOrElse'`, my
import); a50ba74ea, the tests alone, fixed. Run 47494836249, filtered to `StopRecordingConfirmTest`, `ExitNavigationConfirmTest`
and `AvailabilityScreenWaypointNavigateTest`: "51 tests completed, 8 failed", the 8 expected: the five N4 tests, the two colour
tests and the pane-title test. Green before the code, as expected: the two S1 tests (the clauses exist) and the three S3 tests,
which shows Robolectric can drive both windows: Back to the prompt's own `ComponentDialog`, a touch outside it, and Back to the
sheet's own window. S3 is therefore tested here, not left for the phone; the plant (P4, P5) shows these tests can fail.

## 17. This round's results

| What | Commit | Run | Result |
|---|---|---|---|
| Tests alone, before the code | a50ba74ea | 47494836249 (filtered) | "51 tests completed, 8 failed", the 8 expected (section 16) |
| **The code** | **eaa8e1384** | **47495527356** (attempt 2; attempt 1's Street-map job hit a Maven 429 on a Robolectric jar, failed jobs rerun once) | **every job green**: "Build, test, publish APK" 1175 suites, 7759 tests (the summary's, 24 skipped included), 0 failures; the Street-map job 1169 suites, 7729 tests, 0 failures, 24 skipped |
| **The extended plant** | **99445486c** on `record-stop-confirm-revert` (eaa8e1384 merged, plus P1 to P5; the diff against eaa8e1384 is those six lines in three files) | **47495577088** | "Build, test, publish APK": **"7735 tests completed, 14 failed"**, no `e:` line: **exactly the 14 predicted** in section 16 (P1: the two S1 tests; P2: the two colour tests and the pane-title test; P3: the five N4 tests; P4: the prompt's outside touch and its own Back; P5: the sheet's scrim and its own Back). Its Street-map job hit "Plugin ... was not found" and was rerun once. |

**Pane titles in the tree with the sheet up** (printed by the pane-title test, run 47495527356): `[Navigation menu, Bottom Sheet,
Stop recording?]`. Material's own sheet title, "Bottom Sheet", is still on the sheet's surface beside the content's "Stop
recording?" ("Navigation menu" is the drawer's). Which of the two TalkBack speaks when the sheet opens, or whether it speaks both,
is a phone check; replacing Material's title is not possible from outside the sheet in this version [inferred: no parameter for
it; Material's sources were not read].

**Screenshots** updated from run 47495527356: `stop-sheet-light.png`, `stop-sheet-dark.png` now show "Stop recording" in the
theme's error colour; the prompt pictures are unchanged in content.

**Needs a phone, added to section 14's list:** what TalkBack says when the sheet opens (above); "Stop recording" in red legible
in sunlight over the 80% sheet, light and dark; during a return, Navigate from a bubble, the details sheet, a Records row, a
journal entry's map, the route card and a trip asks first, and Keep navigating leaves the walker where they were (the bubble or
sheet the Navigate came from has already closed, as before; Navigate again to reopen it).
