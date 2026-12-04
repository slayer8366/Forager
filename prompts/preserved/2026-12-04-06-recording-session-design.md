# Dispatch 2026-12-04-06: step 1's I, the recording session as a shared class: a design report only

For Hazel Cairnwright, coder. Read `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` on `pre-main` first. Intent:
RECORD -2286; the owner's word: RECORD -2285.

## The owner's word
Asked what runs next (2026-12-04): **"I: recording session design"**.

## What R-1 says (section 1.4; check, do not trust)
"The recording loop inside `TrackRecordingService` (`:192-292`: collect, hand each fix to the watches, sample, buffer, flush
every 20 points or 30 s, `:554-555`) is plain coroutines around five Android calls; it would be a new shared class the
Android service and an iOS holder both drive, which is a design the planner would have to dispatch, not a move."

Everything the loop needs is now in `:shared` (`pre-main` 2664a2dcb): `LocationTracker` and its fix types, the fix rule,
`LocationSampler`, `TrackRepository` and `RoomTrackRepository`, `ReturnWatch`, the way back, `CurrentTimeProvider`.

## Branch
`shared-recording-session` from `origin/pre-main`.

## The report, then stop
`docs/audits/2026-12-04-shared-recording-session.md`: the loop as it is, line by line, with every Android call and every
side effect (notifications, wake locks, foreground service, the abandoned-track recovery, the watches it feeds, what
survives process death); the shapes for a shared `RecordingSession` (what it owns, its inputs as interfaces, its lifecycle,
threading and cancellation, how the Android service keeps its behaviour exactly, what an iOS holder must supply); how
each shape would be shown not to change Android (the existing service tests, a replay of recorded fixes through old and
new, the flush timing); the risks (lost points on kill, double flushes, ordering); your recommendation. Commit the report
before staging any rename; check `git diff --cached --stat` before every commit. Then stop: the shape is the owner's.

## Rules
As dispatch 2026-12-04-01. If a commit or push is refused by a permission check, stop and report.
