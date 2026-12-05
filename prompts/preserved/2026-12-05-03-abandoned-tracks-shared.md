# Dispatch 2026-12-05-03: the abandoned-track rule into `:shared`

For a Forager coder. Read `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` first. Intent: RECORD -2295; Forager-iOS RECORD -313.

## The owner's word
From the iOS record screen's open paths (W5, "Recording stopped when Forager was closed. Your track up to then is in Journal."):
**"Move it to :shared (Recommended)"** (rejected: "Copy it into iOS").

## What exists (check, do not trust)
`EndAbandonedTracksUseCase` and `AbandonedTrackSweepOnce` in `:app`; everything they use (the track repository, the clock) is
already in `:shared` at `pre-main` 2e4199692 or later.

## Branch
`shared-abandoned-tracks` from `origin/pre-main`.

## Build, as the earlier moves
Pre-build report first (`docs/audits/2026-12-05-shared-abandoned-tracks.md`: the files, what moves byte for byte and what must
change, the Android-only parts left behind, the mechanism prediction with named reds); commit it before staging any rename,
check `git diff --cached --stat` before every commit. The move (renames committed apart from edits where the earlier moves
did), the tests kept in `:app` and green, the verifiers, the `$stable` measurement, the metadata and androidTest compile
steps, E1/E2/E3 as before; a planted control on a throwaway `-revert` branch red as predicted; CI green on the head; the new
`git rev-parse HEAD:shared`.

## Rules
As dispatch 2026-12-04-04. If a commit or push is refused, stop and report. No PR, no merge.
