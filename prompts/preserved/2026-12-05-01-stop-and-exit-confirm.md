# Dispatch 2026-12-05-01: Stop confirms from a bottom sheet; the navigation X asks "Exit navigation?"

For a Forager coder. Read `CLAUDE.md`, `.claude/skills/modular-code/SKILL.md`, and the field-instrument-interface and
prior-art-before-interface rules before designing anything. Intent: RECORD -2288, -2292.

## The owner's words
- From the iOS record screen's design (Forager-iOS RECORD -305), Stop: **"Confirm from the bottom"**: a tap on Stop raises
  two choices from the bottom of the screen, "Stop recording" and "Keep recording"; it changes Android too.
- The X while navigating: **"Option 1, but apply to Android also"**: the X on the navigation display (and the lit Return
  button, as the iOS design says) open "Exit navigation?" with "Your track will keep recording.", "Exit" and
  "Keep navigating".
- Asked what runs next (2026-12-05): **"Android: Stop + X confirms"**.

## What exists (check, do not trust)
Today one tap on Stop stops and saves (`TrailheadControls.kt:124`); the X on the navigation display ends navigation at once
while the system Back raises "Exit navigation?" (`ui/availability/NavigationHud.kt`, the opening comment's part "The exit").
The iOS designer's proposal: Forager-iOS `design-j1`, `docs/design/2026-12-04-ios-record-screen.md`, Q2 and Q3.

## Branch
`record-stop-confirm` from `origin/pre-main` (2e4199692 or later).

## Before building: a short report
`docs/audits/2026-12-05-stop-and-exit-confirm.md`: every path that stops a recording or ends navigation today (buttons,
Back, notification action, widgets if any) and which of them the rulings cover; the sheet's form (the app's existing bottom
sheet pattern, reused, not a new component); the exact strings and their resource names; what TalkBack announces; what a
second tap, rotation and process death do while the sheet or prompt is open; the tests that will be red before and green
after. Commit it before code. Ask the planner (stop and report) if a path is not clearly covered by the rulings; do not
pick for the owner.

## Build, test-first
Compose UI tests (Robolectric) red first: a tap on Stop does not stop; "Stop recording" stops and saves; "Keep recording"
and a dismiss keep recording. The X and the lit Return raise "Exit navigation?"; "Exit" ends navigation and the track keeps
recording; "Keep navigating" and a dismiss keep navigating. The system Back's prompt unchanged. A planted control on a
throwaway `record-stop-confirm-revert` branch red for the predicted reasons. Keep files small (modular-code).

## Evidence
CI green on the head, the plant red; screenshots of the sheet and the prompt (emulator or Robolectric/Paparazzi as the repo
does) in light and dark; strings in `values/strings.xml` only. Say what needs a phone.

## Rules
As dispatch 2026-12-03-05. Commit the report before staging any rename; check `git diff --cached --stat` before every
commit. If a commit or push is refused, stop and report. No PR, no merge: the planner does.
