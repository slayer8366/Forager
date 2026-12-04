# Dispatch 2026-12-04-01: step 1's E, `ReturnWatch` into `:shared`: a pre-build report with the split's options first

For Hazel Cairnwright, coder. Read `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` on `pre-main` first. Intent:
RECORD -2263; the owner's word: RECORD -2262.

## The owner's word
Step 1's next pieces (2026-12-04): **"E + H in parallel (Recommended)"**. This is E; H (the iOS repositories) is
Forager-iOS's.

## What is known (research R-1 section 1.3 F-A and 1.4 layer 6; check, do not trust)
- `domain/ReturnWatch.kt` takes `wayHomeTrail: (trackId: String) -> ShownTrail?` (`:131`) and calls `isHeadingBackAlong`
  (`:377`), both in `domain/WayHomeOnCourse.kt`, which imports ten names from `domain/wayhome/`; that leads to the trail
  way home, `nextturn/`, `routing/` and eight files importing `java.io.File`. The owner ruled the walked track first, trails
  later (Forager-iOS RECORD -244, "Walked track first (Recommended)").
- `ReturnWatch` has 8 `synchronized` blocks and a lock object; `pathPointCount` is `internal` for tests.
- R-1's option: split `WayHomeOnCourse.kt` (`ShownTrail` and `isHeadingBackAlong` need `WayHomeLine` and `WayHomePlace`
  from `wayhome/WayHomeProgress.kt`, which imports nothing JVM-only) so `ReturnWatch` moves without the trail way home.
- Five `ReturnWatch*` test files.

## Branch
`shared-return-watch` from `origin/pre-main` (30fb22c9a or later; name it).

## Step 1: pre-build report only, then stop
`docs/audits/2026-12-04-shared-return-watch.md`: the dependency closure of `ReturnWatch` with file and line; the split's
options (at least: split `WayHomeOnCourse.kt` as R-1 suggests; move the trail way home's pure parts too; an interface
in `:shared` that `:app` implements for the trail parts), each with what moves, what edits, what stays, and its risk;
the lock: what replaces `synchronized` in `commonMain` (atomicfu's `SynchronizedObject` and `synchronized`, a
`kotlinx.coroutines` `Mutex`, or another), whether it is a new dependency for `:shared`, and how the two-caller tests
show the same behaviour; cross-module smart casts, `internal` names, `$stable`; the tests that move with it or stay;
your recommendation. Then stop: the split and the lock are the owner's choice.

## Rules
As dispatch 2026-12-03-05. If a commit or push is refused, stop and report.
