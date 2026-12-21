# Dispatch 2026-12-21-01: the tile budget is never passed

For a Forager coder. Read `CLAUDE.md` (skip the section its own text names as restricted; never read, quote or name it) and
`.claude/skills/modular-code/SKILL.md` first. Intent: RECORD -2329; Forager-iOS RECORD -403 and the entry after it.

## The owner's words (2026-12-21, verbatim)
- Asked what the iPhone does when the offline regions list can't be read: "Option 1. Apply the same to Android. It should never
  be passed by any means." Option 1 as asked: "Refuse the download (Recommended)": "Log and show Android's message, and refuse
  Download whenever the list can't be read at that moment. Stricter than Android; the budget can never be passed on a failed
  read."
- What the budget counts: "Keep the estimate (Recommended)": the budget stays a count of estimated basemap tiles (RECORD -1703,
  -1678 stand); "never passed" means that count can never exceed the limit by any route.
- The drop-off copy: "There is no more drop off copy. That was removed". The planner found `data/dropoffmap/` still in
  `origin/pre-main` (970abaac5). Your pre-build report says whether any of it still runs at a download, with file and line.
  Change nothing about it; it goes back to the owner through the planner.

## What exists (check, do not trust; the coder's own read-only report of 2026-12-21)
The list is read at startup, at each opening of Offline maps and after a download, Download again or delete ends; a failed
read logs "Couldn't read offline regions.", sets `offlineRegionsErrorMessage` and keeps the prior list
(`AvailabilityOfflineMaps.kt`). `onDownloadOfflineMaps` and `onDownloadAgain` (`AvailabilityViewModelOfflineMaps.kt`) check
`TILE_COUNT_LIMIT - state.offlineRegions.budgetTilesUsed()` against the list last held and read nothing; that check is the
only enforcement. Ways past the limit found: (a) a failed or stale read; (b) a second download while one runs (Download again
has no running check; the window between a download's success and its reload); (c) a committed delete that then fails;
(d) regions the reconciliation keeps on disk but does not list.

## What to build
One gate used by both download entries, tests first:
1. A download is refused while one runs. No new words: the button is already disabled; the ViewModel refuses and logs
   (the planner's call).
2. Otherwise the list is read at that moment. If it can't be read: log "Couldn't read offline regions." with the error, show
   the existing read-failure words, download nothing.
3. On a good read the fresh list is stored and checked with today's words.
4. (d): the regions kept on disk but not listed are counted by the gate. Over-counting errs toward refusing and is accepted
   (the planner's call). Say in the pre-build report what this changes in `:shared` and for the iPhone's pin.
5. The rule as one pure common function in `:shared`, so both phones use it, if the pre-build report shows it can be done
   without changing Android's stored bytes or today's words. The iPhone's planner re-pins after the merge.
Nothing about what the budget counts changes. No retry loop.

## Branch
`tile-budget-never-passed` from `origin/pre-main` (970abaac5 or later).

## Build, as the earlier moves
Pre-build report first (`docs/audits/2026-12-21-tile-budget-never-passed.md`), then stop for the planner: the files, the gate's
shape, each test named, what moves into `:shared`, the drop-off question above, and anything in this dispatch that the code
contradicts. Then test-first reds, the change, E1/E2/E3, verifiers, `$stable`, metadata/androidTest compiles; planted controls
on a `-revert` branch (at least: the gate reads the held list; the running-download check removed; an unreadable read allowed
through; the unlisted regions uncounted); CI green; the new `HEAD:shared`. Local Gradle: JDK at `~/Zynergy/Labs/Android/jdk`;
always `--max-workers=8`; `--no-daemon`. Never write the tile server's address, or any part of it, into anything committed.

## Rules
As dispatch 2026-12-03-01. Commit with `git -c user.name=slayer8366 -c user.email=5448109+slayer8366@users.noreply.github.com`.
If a commit or push is refused by a permission check, stop and report. No PR, no merge.
