# Dispatch 2026-12-04-02: the track and waypoint repositories into `:shared`, and a fixture database made by Android's own SQLite

For a Forager coder session (Hazel Cairnwright's role, a second session in its own clone). Read `CLAUDE.md` and
`.claude/skills/modular-code/SKILL.md` on `pre-main` first. Intent: RECORD -2266; the owner's word: RECORD -2265.

## The owner's word, 2026-12-04, verbatim
"Move them to :shared (Recommended)": Forager moves `RoomTrackRepository`, `RoomWaypointRepository` and
`WaypointRepository` into `:shared`, plus a fixture database written by Android's own SQLite for iOS to read.

## What is known (Forager-iOS report `docs/audits/2026-12-04-repositories-ios.md` on its `app-repositories`, 751aacf;
check, do not trust)
- The three files plus `RunCatchingCancellable.kt` compiled unchanged for `jvm`, `iosArm64` and `iosSimulatorArm64` against
  `pre-main` 30fb22c9a's `shared/` (a local trial on the iOS side).
- `runCatchingCancellable` would become public across the module boundary; 27 other `:app` files use it by package name.
- The timestamp rule's read path (`RoomTrackRepository.kt:14-20`, `:95-110`) must exist once, in the moved file.
- The Robolectric tests stay in `:app` (the "No tests live here" rule for `shared/`).

## Branch
`shared-repositories` from `origin/pre-main` (30fb22c9a or later).

## Step 1: pre-build report, pushed first
Every file and caller with file and line; JVM-only uses; `internal` names; cross-module smart casts; `$stable`; the
metadata compile; the fixture's design: a test on Android's own SQLite driver (Robolectric's is not Android's: say what
your test runs on and what that means) that writes known tracks, points (including one with milliseconds and one passing
iOS-shaped point) and waypoints, checkpoints the WAL, and commits the file under a path Forager-iOS can fetch at a pin, with
a check that the committed file equals what the test writes; predictions; the four disclosures. Stop if anything needs the
owner.

## Step 2 and 3
The move (packages unchanged) and the fixture; evidence as the earlier pieces (E1 per-case equality, E2 planted reds in
the timestamp read path and in a waypoint read, E3 the dex, verifiers, `$stable`, the metadata step); the pin and the
fixture's path for Forager-iOS.

## Rules
As dispatch 2026-12-03-05. Commit with `git -c user.name=slayer8366 -c user.email=5448109+slayer8366@users.noreply.github.com`.
If a commit or push is refused, stop and report.
