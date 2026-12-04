Elder Ford's report, as handed back to the planner on 2026-12-04 (UTC), filed whole by the planner. The owner: "UX audit for promotion" (RECORD -2276).

# UX audit for the promotion of pre-main into main (Elder Ford, 2026-12-04)

Dispatch 2026-12-04-03 (RECORD -2277), on the owner's word "UX audit for promotion" (-2276). I advise; the owner decides. I changed nothing, pushed nothing, wrote no file in any repository and ran no Gradle. Scratch only, under the planner session's scratchpad (outside any repository).

## Verdict: PASS WITH ITEMS

I found no crash, no lost records in normal use, no wrong position, direction or time, nothing that reads as identification, no broken ruling and nothing unfinished. Three items matter most:

1. **Room 3 may have lowered how firmly a saved record is written to disk (item 1).** Not verified. If true, a hard power loss could cost the last points of a recording. It is cheap to settle before approval, and I would settle it first.
2. **Backup and restore were rewritten for Room 3 and have never run on a phone (item 2).**
3. **This promotion also carries the search-failure change I audited on 2026-11-14 (item 4).** Main has not moved since then, so that change and its open items ship with this one. The dispatch's summary does not mention it.

## 1. Mechanism prediction (written before reading the diff)

Saved at `prediction.md` in the scratch folder, stamped 2026-12-04 UTC, before any diff was read. For a range claimed to change nothing a user sees, I predicted failure at:

| # | Predicted | Outcome |
|---|---|---|
| P1 | Room 3's open path: driver, journal mode, the new lock file, backup copying files | Item 1 (sync mode) and item 2. Driver and WAL held up |
| P2 | The fungi asset copy | Held: a test on the real asset, and the S26 |
| P3 | Migration and destructive-fallback configuration | Held: same calls, schemas unchanged |
| P4 | Threading under a coroutine-first Room | Held: every DAO function is suspend or Flow; Room 3 confines transactions to a thread |
| P5 | A release-only failure (R8, keep rules) | Moot: minify is off (`app/build.gradle.kts:307`), and the release-compile job is green |
| P6 | Persisted names or ordinals shifting | Held: the two iOS values are appended and never stored |
| P7 | JVM calls rewritten for common code giving different numbers | Mostly moot: most files moved byte for byte. Two ports, see section 5 |
| P8 | The fix rule treating a new provider as trusted | Held: Android cannot produce them |
| P9 | Classes losing `$stable` | Item 6, accepted by the owner |
| P10 | Tests lost or weakened in the move | Held |
| P11 | Manifest, permissions, size | Held |
| P12 | Documents behind the fact; November's items simply carried | Items 4, 7 and 8 |

## 2. Baseline (confirmed by me with git and gh)

- **Heads:** `origin/main` = 137b1427c, `origin/pre-main` = d3149e27e, both equal to `git ls-remote`. Pre-main is 167 ahead, 0 behind. The dispatch's figures are right.
- **Main has not moved since my last audit.** It is the same 137b1427c. My November head f29db48a2 is an ancestor of pre-main, 108 commits back. So the range is November's 59 commits plus 108 new ones.
- **Diff, main to pre-main:** 223 files, +17,324 −568.
- **The 108 new commits:** 173 files. No file under `ui/`, no `MainActivity.kt`, no resource, manifest or asset changed (`git diff --stat f29db48a2 origin/pre-main` on those paths is empty). No resource, manifest or asset changed since main either.
- **Schemas:** `app/schemas/` is unchanged main to pre-main. Version stays 24.
- **CI at the exact head:** run 47388826941, push on pre-main at d3149e27e, success, attempt 1, all eight jobs green. I waited for it to finish. Its log reads `versionCode=5199 versionName=1.0.5199+gd3149e27`, "Verified: app/schemas/ is exactly what the build exported", and credits covering 198 modules. I did not read its test totals.
- **Tests:** `@Test` lines 6,838 on main, 6,928 at f29db48a2, 6,954 at the head. `@Ignore` and assume lines 56 at all three. No `@Test` removed. The three removed assertion lines are `openHelper` reads replaced by the same SQL through the new test helper. CI's skip allowlist is not in the workflow diff.
- **Versions:** Kotlin 2.4.21, KSP 2.3.12, Room 3.0.3 (`gradle/libs.versions.toml`). WorkManager's Room 2 is held at 2.8.4 by a constraint.
- **The planner's summary** is accurate for the 108 new commits. It leaves out the search-failure change (item 4).
- **A fetch note:** my first `git fetch` reported "cannot lock ref" on two branches, which looks like another process fetching the same clone at that moment. The second fetch was clean.

## 3. Items for the owner

**Item 1. Room 3 may write records to disk less firmly than Room 2 did. Not verified; not seen on a phone.**
- **Where:** every write to `forager.db`: track points, finds, waypoints, trips.
- **Evidence, read by me from the library's class files (strings only, no disassembler):**
  - Room 3.0.3's connection manager holds `PRAGMA journal_mode = WAL` paired with `PRAGMA synchronous = NORMAL`, and `TRUNCATE` paired with `FULL` (`room3-runtime-android-3.0.3`, `BaseRoomConnectionManager`).
  - Room 2.8.4 holds the same strings, plus a second path through the platform's open helper (`setWriteAheadLoggingEnabled`).
  - Main's `ForagerDatabase.create` set no driver, so on Room 2 the app took the open-helper path and the platform chose the sync mode. Pre-main sets `AndroidSQLiteDriver` (`ForagerDatabaseBuilders.kt`, in `create` and `openForRestore`), so Room sets it.
- **Inferred, not verified:** that Room 3 runs the NORMAL statement on this driver; that the platform's own default under WAL is FULL; what either phone actually has. Neither the Room 3 report nor its review mentions sync mode.
- **What the user would meet, if true:** nothing in normal use, and nothing after an app crash or kill. After a hard power loss or a system freeze (a phone cutting out in the cold, for example), the last writes before it could be missing. The database stays consistent.
- **Why:** principle 1, "doesn't lose records".
- **What closes it:** read `PRAGMA synchronous` through the app's own connection on a main build and a pre-main build (it is per connection, so a copied file cannot show it), or read Room 3.0.3's source and the platform default. If the answer is NORMAL where it was FULL, whether to accept it is the owner's call.

**Item 2. Backup, restore and "Download again" run on rewritten code that no phone has run.**
- **Where:** Settings, back up and restore (`RoomJournalBackup.kt`, +168 −… lines: every live-database read and write now goes through Room 3's connection); re-downloading an offline region (`RoomOfflineRegionIdReplacer.kt`).
- **Evidence for it:** the transaction shape is the same (one IMMEDIATE transaction, a throw rolls back), the archive code is untouched, and the suite is green under Robolectric. The review's two-build backup run was local and manual; in CI `BackupCrossBuildTest` is a same-build round trip.
- **Evidence missing:** RECORD -2274, "Not checked on a phone: a backup made and restored across builds (the owner declined a backup); a real scheduled backup through WorkManager". The coder's own seven-step phone list (`docs/audits/2026-12-03-room3-android.md`, "What a phone check would add") ran only as far as its step 2.
- **What the user would meet if it failed:** a restore that reports failure and changes nothing (the designed outcome), or a scheduled backup that does not happen.
- **Why:** A2, and "Every failure has a fallback": Backup is the fallback for everything else.

**Item 3. The upgrade check is real, but it is not the one the QA philosophy describes.**
- **What ran (-2274, the planner's claims; I saw no device evidence):** debug builds of 163efcecd. On the S22 over a December pre-main build with the owner's data; on the S26 Ultra over a fresh debug build of main. Every table's row count identical, `integrity_check` ok, no crash.
- **Three differences from section 3 of the philosophy:**
  - It names the owner's signed Play build over the current Play version. Neither phone started from the Play build.
  - The head is one merge past the checked commit. `git diff 163efcecd origin/pre-main` is 8 files, the `ReturnWatch` move, and touches no storage code.
  - No migration ran: both sides are schema 24.
- **My reading:** the risk is low. Debug and release differ only in the destructive fallback and signing, and minify is off. The Play path can only be seen through Play.

**Item 4. This promotion carries the November search-failure change, with its items open.**
- **Where:** the Maps tab when a sightings search fails (PR #516). The code under `ui/` is byte-identical to what I audited at f29db48a2.
- **Open from `prompts/preserved/2026-11-14-elder-promotion-audit.md`, carried by reference:**
  - Item 2: a failure is probably not announced to a screen reader. Still no live-region anywhere in `app/src/main`.
  - Item 3: "Try again" in the bar is under 48 dp tall, as Clear is, by ruling SB1.
  - Item 6: three behaviours seen on the S22 and unruled.
  - Item 7: two unruled fullscreen states.
  - Item 8: automatic-try state lost on recreation.
  - Item 9: "Trying…" is the planner's reading, for the owner to confirm.
- **November's item 1** (CI not at the exact commit) does not apply this time.

**Item 5. Recording, alert and position code moved modules, and no walk has been made on it. Not seen on a phone.**
- **Where:** the fix rule and off-track judge, `ReturnWatch` (its lock is now atomicfu's), the way-home search's queue (`TrackSelfJoin.kt`, a hand port of the JDK's priority queue), `GeoDistance` (radians by a constant).
- **Evidence for "unchanged":** most files moved with no line changed. For the rest: bytecode comparisons, a planted change that turned tests red, a tie-order test and a many-caller test. I checked the queue port against the JDK's algorithm line by line and found no difference. The review found the same 8 `monitorenter` in `ReturnWatch`.
- **Not shown:** `ReturnWatch` in its shared form has never run on any phone; the phone check predates PR #526. No field walk is recorded since Room 3 or the fix rule. Under -1133 a walk is the planner's proposal and the owner's decision, not a gate.
- **Why:** these are the paths that decide position, direction and alerts.

**Item 6. Ten classes now read as unstable to Compose, so a few cards redraw more often. Accepted by the owner; cost unmeasured.**
- **Where:** `ConditionsCard`, `RecentSearchRow`, `RecentSearchesSection` and what takes the ten classes (`docs/audits/2026-12-03-shared-leaves.md`, section 5). The owner: "Accept all four (Recommended)" (-2248).
- **What the user would meet:** nothing on screen. More work when those cards' inputs are rebuilt equal. The report says this is inferred, not checked composable by composable.
- **Why listed:** A8. Smoothness and battery were not seen on a phone. Battery alone never fails a promotion.

**Item 7. Known bugs this promotion ships with (A6).**
- **Fixed by it:** bug 30.
- **Added to the list in this range:** 49 (Back cancels the pin before closing the search panel) and 50 (keyboard left over the camera's shutter). Both are marked already live and not serious. Both were seen on an emulator only; for 50 "main not run", so "live" is inferred.
- **Already live and serious, all from source and none reproduced:** 31, 32, 33, 37, 38, 39, 41 (lost records); 34, 46 (wrong position); 35 (wrong time); 36 (wrong direction); 40, 42 (crash). This promotion moves some of their files and changes none of their behaviour. My reading is November's: not new, so not a fail; the stricter reading is the owner's.
- **Seen on phones and not in the list:** short drags of the map spring back while following location (S26 and S22; this may be the designed spring-back, not traced); long-press and double-tap do nothing on the Maps map; the map zooms in far when navigation starts (RECORD, dispatch 2026-12-01-01 parts 1 and 2). And November's 6(c), a font-size change leaving fullscreen.
- **Still stale:** the "Where" column reads "New (pre-main)" on rows 14 to 19 and others (November's item 5). Row 30 needs updating after the promotion.

**Item 8. Documents.**
- `docs/audits/README.md` lists none of the 20 audit reports added since 2026-11-30.
- `CLAUDE.md` does not mention `:shared` at all. The rules for it (tests stay in `:app`, the stability file grows with each move) live only in build-file comments.
- `docs/process/qa-philosophy.md` Appendices A, C and D cite `app/src/main/.../ForagerDatabase.kt` with line numbers. The class is now under `shared/`, and `create` is in `ForagerDatabaseBuilders.kt`.
- I did not run the private-value scan on the new audit documents. The planner should confirm it before main carries them.

**Item 9. Process, for the record.**
- The runbook's signed build from pre-main has still never run: `gh run list` for "Signed build from pre-main (final gate)" is empty.
- The APK now carries Room 2 (for WorkManager) beside Room 3, about 250 KB by the builder's figure. I did not re-measure.

## 4. The storage change and its upgrade evidence

- **Driver:** `AndroidSQLiteDriver`, the platform's own SQLite, on both databases. I confirmed from the class files that it reports a connection pool, maps BEGIN and END onto the platform's transaction calls, and that Room 3 wraps transactions in a thread-confined context. So the backup's transactions cannot wander between threads.
- **Journal mode:** WAL. The committed emulator fixture, written through the production builder, has header bytes 18 and 19 at 2 (read by me). **Emulator, not a phone.** The review's note N3 stands: production code never sets or asserts the mode.
- **`forager.db.lck`:** Room 3's lock file beside the database. Backup copies only the database and its `-wal`; restore writes rows, never files. Scratch copies are removed with their folder. Nothing in `app/src/main` lists the database folder.
- **Fungi index:** `FungiIndexShippedAssetTest` opens the real asset through the production path. On the S26 Room 3 created it from the asset: 11,257 taxa, 44,183 names (-2274). **Not shown:** the S22's existing copy, made by Room 2, being opened by Room 3 and searched.
- **WorkManager:** its job database stays on Room 2.8.4 over a newer `androidx.sqlite` (2.7.1). Unit tests drive it. On the S22 it was present with no scheduled work, so no real job has run on a phone.
- **Migrations:** the review diffed all 21 against the old text and found only the signature changed. I did not repeat that diff; in my rename-aware diff every hunk in `Migrations.kt` is the `migrate` signature.

## 5. Behaviour a user could notice

- **New screens or words:** none in the 108 new commits.
- **`CORE_LOCATION` and `CORE_LOCATION_COARSE`:** `AndroidLocationTracker.kt:145-147` returns GPS, NETWORK or UNKNOWN only. Every consumer reads `mayAct`. The provider is never stored. Android's behaviour is unchanged.
- **Timing:** Room 3 runs queries on `Dispatchers.IO` where Room 2 used its own executors. No visible effect expected; not measured.
- **`GeoDistance`:** the "same to the bit" claim is against JDK 21. Older Android versions may compute radians with a division, which could differ in the last bit there. I state this from memory of the platform, not verified; no user effect is plausible.
- **Recomposition:** item 6.

## 6. Accessibility (Appendix B)

No screen is touched by the 108 new commits. For the search-failure state the table is November's, unchanged: contrast not measured; 48 dp not met in the bar by ruling; status not announced, from the code; largest font handled by the ruled ladder; portrait tablet not seen.

## 7. Public text (A7)

Nothing in this range changes what leaves the phone, and no permission is added. The privacy policy and store text are not in this repository. Bug 48 (unrounded search coordinates in the phone's own log) remains live and listed. The two fixture databases committed under `app/src/test/resources/` hold only synthetic rows near 0°, 0° (read by me from scratch copies).

## 8. What I did not or could not check

- No phone, no emulator, no screenshots, no screen reader. Every phone result is the planner's or Hazel's claim.
- **Not seen on a phone by anyone:** the sync mode; backup and restore on Room 3; a scheduled backup; "Download again"; the S22's existing fungi index after the upgrade; `ReturnWatch` from `:shared`; any field walk on this code; smoothness and battery; the Play build's upgrade.
- Room 3 and `androidx.sqlite` were read as class-file strings only. I could not follow which statement runs on which path.
- I read the app and shared code diff in full with rename detection. Test files I checked by counts and patterns. Of the 20 new audit documents I read the Room 3 review and the return-watch review in full, the stability sections of four reports, and parts of the Room 3 report.
- CI's JUnit totals for the head run were not read.
- The iOS targets are not built in this repository; that is outside what an Android user meets.

