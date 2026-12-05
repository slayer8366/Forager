# Dispatch 2026-12-05-02: a late stopSelf() from an ended recording must not end the next one

For Hazel Cairnwright, coder. Read `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` first. Intent: RECORD -2290, -2292.

## The owner's words
- On I's review: **"Fix S2, note S1, merge (Recommended)"** (RECORD -2290): S1's guard a later piece.
- Asked what runs next (2026-12-05): **"Guard the late stopSelf()"**.

## What exists (check, do not trust)
`TrackRecordingService.kt:345` on `pre-main` 2e4199692: the stop coroutine flushes, ends the track, reports, then calls
`stopSelf()` unconditionally. If a new recording B starts before A's coroutine ends, A's `stopSelf()` can end the service
under B. The review: `docs/audits/2026-12-04-shared-recording-session-review.md` on `review-recording-session`, S1; the
report: `docs/audits/2026-12-04-shared-recording-session.md` section 14.1. Robolectric records `stopSelf` without running
`onDestroy`.

## Branch
`recording-late-stop-guard` from `origin/pre-main`.

## Before building
A short section in a new report `docs/audits/2026-12-05-late-stopself-guard.md`: the paths that call `stopSelf` and
`stopForeground`; the candidate guards (`stopSelfResult(startId)` with the start id of the ending recording; a session
generation check; others), what each does on API levels the app supports, and your pick with the reason; the test that is
red today. Commit before code.

## Build, test-first
A service test red on today's code (A stops with its end write held, B starts, A's write released: the service must not be
asked to stop while B records, asserted through whatever Robolectric exposes, e.g. `shadowOf(service).isStoppedBySelf` or
the start-id result), green after; the ordinary stop still stops the service. A planted control on a throwaway
`recording-late-stop-guard-revert` branch, red for the predicted reason. No change to `:shared` unless needed (if so,
give `git rev-parse HEAD:shared`).

## Evidence
CI green on the head; the plant red; the race-base run (the new test on today's code) red. Say what only a phone can show.

## Rules
As dispatch 2026-12-03-05. Check `git diff --cached --stat` before every commit. If a commit or push is refused, stop and
report. No PR, no merge.
