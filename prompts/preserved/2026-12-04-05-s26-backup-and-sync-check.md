# Dispatch 2026-12-04-05: on the S26 Ultra, backup and restore across Room 2 and Room 3, "Download again", a scheduled backup, and the sync mode

For a Forager device-check session. Read `CLAUDE.md` on `pre-main` and `docs/process/qa-philosophy.md` section 3, and the
device-check skill if available. Intent: RECORD -2281; the owner's word: RECORD -2280.

## The owner's word, 2026-12-04, verbatim
"Settle the sync mode (Recommended)" and "Backup/restore on the S26 (Recommended)", from Elder Ford's promotion audit
(`prompts/preserved/2026-12-04-03-elder-promotion-audit-report.md`, items 1 and 2). Earlier: "Run a fresh install from a
debug and then do the upgrade"; "You can do the full run itself"; the S26's data is test data, the owner's word "It's not
useful data" was said of the S22 and the S26 holds only data the planner made (RECORD -2274).

## The phone
S26 Ultra, SM-S948U, Android 17, adb serial R5GYC4CYJ3X. Installed now: `pre-main` 163efcecd as debug 1.0.5191, holding the
test data of -2274. Debug builds of `main` (137b1427c, 1.0.5032) and `pre-main` (163efcecd) exist at
`/home/brandon/Zynergy/Labs/Forager/work/s26-main` and `/home/brandon/Zynergy/Labs/Forager/work/s22-build`; build `pre-main`'s
current head d3149e27e if you need it (Kotlin daemon short of memory: in-process for pre-main; not for main, whose older
Kotlin clashes with it). Drive the app with `adb shell input` and `uiautomator dump`. Read databases by `run-as` copies into
the session scratchpad, deleted at the end. No position (coordinates) in anything you write down: the screen shows them.
The S22 is not part of this check.

## Part B first: backup and restore (Elder's item 2)
1. Uninstall Forager on the S26 (test data), install `main`'s debug build fresh, make data (a recorded track, waypoints, a
   planned trip, a find with a photo if the camera can be driven, an offline region if a small one can be downloaded),
   and make a backup through the app to the phone's storage. Count every table.
2. Install `pre-main`'s build over it (an upgrade). Restore the `main`-made backup through the app. Counts equal.
3. Make a backup on `pre-main`; clear the data (or uninstall and reinstall `pre-main`); restore it. Counts equal.
4. The other direction: uninstall, install `main`'s build, restore the `pre-main`-made backup. Counts equal, or say what
   `main` refuses and why (the owner's rule is "backup both ways").
5. "Download again" on an offline region on `pre-main` (`RoomOfflineRegionIdReplacer`), if a region exists: the region's
   row id changes and its references follow, no orphan rows.
6. A scheduled backup through WorkManager on `pre-main`: turn scheduled backups on in the app, force the job to run
   (`adb shell cmd jobscheduler run -f com.zynergylabs.forager.app <id>` or WorkManager's diagnostics), and show the file
   was written.
Record each step's screen, counts and logcat errors.

## Part A last: the sync mode (Elder's item 1)
Read `PRAGMA synchronous` (and `PRAGMA journal_mode`) through the app's own Room connection on `main`'s build and on
`pre-main`'s, on this phone. A scratch instrumented test (never committed) that opens the database through the production
builder and reads both is the expected route; running instrumented tests may uninstall the app, which is acceptable now.
Report the two values per build; if `pre-main` is lower than `main`, say so plainly: the choice is the owner's.

## Rules
Change nothing in any repository; no commit, no push. Hand back one report: each step with what you did, what you saw and
the counts; the sync values; what you could not do and why; the four disclosures. Delete the scratch database copies
before handing back.
