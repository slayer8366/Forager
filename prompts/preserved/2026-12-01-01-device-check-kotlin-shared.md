# Dispatch 2026-12-01-01: device check of the Kotlin move and the shared module, S26 first, S22 when connected (Hazel, Opus)

Written by Rowan Waymark, 2026-12-01. RECORD -2224. Builds on -2215 ("Phone build first"), -2220 to -2223 (three emulator rounds by the planner).

## Authorisation
The owner, 2026-12-01, verbatim: "Go ahead with the phone build first, begin device check on the S22 that's plugged in"; then "It's on the wall charger, and S26 is plugged in now, go ahead"; then "I' not the one who performs device checks, that's up to Hazel".

## Writing rule
Describe products generically. Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>` and no model name.

## Change
None to the code. A device check of two CI builds, and a verdict per item: passed, failed (say how), or could not tell.

## Scope boundary
- May: read the phones over adb (always `adb -s <serial>`, never bare `adb`); install the two CI APKs below with `install -r`; drive the app with taps and keys over adb; take screenshots and UI dumps; copy the app's own files with `run-as` (debug builds).
- Must not: touch any branch, RECORD.md, the audit index or known-bugs.md (the planner's); run Gradle; uninstall Forager or clear its data on any phone; change a system setting without reading it before, restoring it after and reading it back; touch the phone's second profile (user 150); install or remove any other app; push the owner's screenshots, logs, databases or any coordinates to GitHub.
- Evidence goes in `/home/brandon/Zynergy/Labs/device-evidence/2026-12-01-01/`, never in git.
- Environment: `source /home/brandon/Zynergy/Labs/Android/env.sh` gives adb and build-tools.
- Never read, name or quote the Restricted Object.

## Baseline (premises to re-check, read by the planner at about 2026-12-02T01:25Z)
- `kotlin-2-4-21` 94f219410; `shared-soil-moisture` efbe5bf52; pre-main d521afd2a.
- Builds, CI's own artifacts, downloaded by the planner to `/tmp/claude-1000/-home-brandon-Zynergy-Labs-Forager/ad241f82-bfce-5600-bb7f-52d228cb6730/scratchpad/ci/{kotlin,shared}/app-debug.apk`. If missing, download them again with `gh` (artifact 15406301746 of run 46473294310; artifact 15423539991 of run 46505100149) and check the hashes:
  - Kotlin: 1.0.5098+g535eb446, SHA-256 7043d99d721ed34156ed67791e94e679afccf6d50b3f4bf13a40dc5fceed605c.
  - Shared: 1.0.5107+gfafdc9de, SHA-256 68b1cf21100e6c9e78feefbfb3b623f8d5d4b4007d3b322a445b1d532ad9f177.
  - Both signed by the debug certificate cb2f6da502c3fe7bea8db747414bed47cbc8350944cf8291e9b09806c94f1626. Both carry CI's routing key (do not read it out).
- **S26** (serial R5GYC4CYJ3X, SM-S948U, Android 17): the planner installed the Kotlin build fresh for user 0 at about 00:55Z. Location granted; camera and notifications not granted; no find, track, waypoint or offline area. Battery 79% and charging at the last read.
- **S22** (serial R5CT321008R, SM-S908U, Android 16): not connected at writing. When last read it held 1.0.5078+g14acea16 (a commit not on any branch the planner can fetch), installed over USB, same debug certificate, database schema 24, not recording; battery 2% and falling on USB. The owner has since put it on a wall charger.
- Known bugs to recognise rather than re-find: 33 (a killed recording), 49 (Back under the search panel), 50 (keyboard over the camera; close the keyboard before Camera).

## Verify first
Before any action on a phone: re-read model, build, running services, battery and airplane mode. A recording running, a phone below 20% or not charging, or a different phone from above: stop and report.

## Items (cheapest first; one line to the planner after each)
- **A. S26, Kotlin build (5098).**
  - A1. Settings footer reads `Build 5098 · 1.0.5098+g535eb446`.
  - A2. Map: the location dot shows and the strip's heading, altitude and grid update.
  - A3. Offline area: download a 1 mi area at the current position (test data). Pass: its row ends without "Map only…" and route files exist under `files/offline_routes/`.
  - A4. Routed navigation: drop a test waypoint a few hundred metres away along a path, then Navigate. Pass: a route along paths, not "straight line" or "Unable to calculate route". Screenshot.
  - A5. Find with a photo: grant camera when asked, keyboard closed before Camera. Pass: the find holds the photo (row in `log_photos`, file present).
  - A6. Recording: start, stay put about three minutes with the screen off for part of it, stop. Pass: a foreground notification while it ran, a track with points, ended. Real fixes only; no mock locations.
  - A7. Offline: airplane mode on (read before, restore after, read back), cold start. Pass: the area draws.
  - A8. Logs: no fatal exception or ANR from the app across A1 to A7.
- **B. S26, upgrade to the shared build (5107).** Snapshot every non-empty table's rows (hash per table) and the photo's SHA-256; `install -r`; cold start. Pass: identical after. Then Seasonal after a search: the Soil moisture row shows a word and a figure (the moved code). Repeat A4 and A8.
- **C. S22, only if connected and charging above 20%.** Pull an in-app backup off the phone first (Settings, Back up now) and check the zip opens. Snapshot table hashes. `install -r` the Kotlin build over 5078, cold start, hashes identical; then the shared build the same way. A1, A2, A8 only. Anything else on the S22: ask first.
- **Clean-up:** delete each test find, waypoint, track and offline area you made, by name, through the app. Leave the shared build installed on each phone. Read the phones' end state.

## Predictions
- **Outcome (planner):** every item passes; A3 and A4 work here where the planner's local builds could not (no key); B and C keep every row. Not known: anything about 5078's code on the S22.
- **Mechanism (coder):** your first message, before installing anything.

## Evidence required
Screenshots and UI dumps per item, counts and hashes read from the copied databases, the relevant log lines. Each claim marked read, inferred or could not determine.

## Stops
An owner-level choice; a wrong premise; a recording running; a different phone; a phone low or not charging; any install refused (never uninstall to make it fit); a migration running; a test record you did not make; two failed attempts at one item.

## Finish line
Every item has a verdict, the phones are left as above, evidence saved off git.

## Final message
The phones' start and end state; each item's verdict with evidence paths; anything seen but not asked; every call beyond this dispatch; what wasn't run.
