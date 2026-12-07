# Dispatch 2026-12-06-02: Records' track rows show distance and time; recorded tracks can be renamed

For a Forager coder. Read `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md`, and load the field-instrument-interface and
prior-art-before-interface rules, before designing anything. Intent: RECORD -2307, -2308; Forager-iOS RECORD -338, -339.

## The owner's words
- From the iOS Journal's design (Forager-iOS -338): **"Distance + time, both"**: a track row's second line shows distance and
  duration instead of "N points", on both apps; **"Rename on both"**: recorded tracks, which today show their start time and have no
  name, can be renamed on both apps.
- The wordings (Forager-iOS -339, "Approved as written"): the action **"Rename"**, the prompt's title **"Rename track"**, the field
  showing the track's start time until typed in, buttons **"Cancel"** and **"Save"**.

## What exists (check, do not trust)
The Records screen's track rows ("N points"), the Share button (`contentDescription` "Share track recorded <date>"), the details
sheet with its "Distance" and "Time" tiles; imported tracks have names, recorded ones do not.

## Branch
`records-track-rows-rename` from `origin/pre-main`.

## Before building: a short report
`docs/audits/2026-12-06-track-rows-and-rename.md`: where the row's text comes from; which distance and duration (the details tiles'
own values and formatting, units as the app's setting); where rename lives (the row's menu? the details sheet? say Android's habit
and the prior art), what a cleared name does (back to the start time), how a renamed track appears in GPX `<name>`, the database
change if any (a name column exists for imported tracks?), migrations, TalkBack labels, tests red first. Stop and ask if a path is
not clearly covered. Commit before code.

## Build, test-first
As the report says; a planted control on `records-track-rows-rename-revert`; CI green on the head; screenshots light and dark.
For every local Gradle run pass `--max-workers=8` (the owner's machine is shared); prefer CI for the full suite.

## Rules
As dispatch 2026-12-03-05. If a commit or push is refused, stop and report. No PR, no merge.
