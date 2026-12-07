# Dispatch 2026-12-07-01: the GPX writer and delete-track into `:shared`, with one number printer both phones use

For a Forager coder. Read `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` first. Intent: RECORD -2314; Forager-iOS RECORD -348.

## The owner's words
- "Shared writer + own printer (Recommended)" (Forager-iOS -348): Android's GPX writer moves to `:shared` with one number-printing
  function both phones use; an Android-made golden file proves the iPhone's output byte for byte.
- "No heights for now (Recommended)": the iPhone writes no `<ele>` until it can convert to sea level; Android unchanged.
- Delete-track moves to `:shared` too (the planner, -348 Q-J10), so both phones run one rule.

## What exists (check, do not trust)
`GpxCodec.encode`, `GpxDocument`, `gpxHeightsAboveSeaLevel`, the export file-name rule (with `java.time.Instant`), `DeleteTrackUseCase`
and the kept-path repository in `:app`. Kotlin/Native and the JDK print 13 of 250,007 floats differently in the last digit (the iOS
coder's measurement, Forager-iOS `app-journal` 4b40917); ART is unmeasured.

## Branch
`shared-gpx-delete` from `origin/pre-main` (959cb67b3 or later; merge `records-track-rows-rename` first if it has merged).

## Build, as the earlier moves
Pre-build report first (`docs/audits/2026-12-07-shared-gpx-delete.md`): the files, every platform dependency and how it is left behind
behind an interface; the number printer — Android's file must stay byte-equal to today's on Android (shown by a golden file of today's
output over a varied synthetic set: every float and double field, extremes, ties), so the printer must reproduce the JDK's
`Float.toString`/`Double.toString` exactly in common code; say how (port the shortest-repr algorithm, or another proof) and prove it
against the JDK over a large random set; the golden file Forager-iOS will compare (committed under `app/src/test/resources/`). Commit the
report before staging renames; renames apart from edits; E1/E2/E3, verifiers, `$stable`, metadata/androidTest compiles; planted
controls on a `-revert` branch; CI green; the new `HEAD:shared`. Stop and report if Android's output would change at all.
Local Gradle: JDK at `~/Zynergy/Labs/Android/jdk`; always `--max-workers=8`.

## Rules
As dispatch 2026-12-04-04. If a commit or push is refused, stop and report. No PR, no merge.
