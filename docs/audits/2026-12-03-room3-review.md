# Independent review: `room3` (Room 2.8.4 to Room 3.0.3), pre-main d4475197b to 52831861b

Reviewer: not the builder. Method: `git diff d4475197b origin/room3`, the code at `52831861b`, and CI logs read with
`gh api` (job logs), not the builder's report. Nothing was built locally; what I did not reproduce is listed under
"Not independently shown".

## Verdict

**No blocking finding.** Two should-fix items (a production open path no test exercises, and the merged result has no
CI run) and several notes. The branch can merge into pre-main on the owner's word, after a CI run on the merge.

## Checks asked for

| check | result | evidence |
| --- | --- | --- |
| 21 migrations' SQL unchanged | **Yes.** I rewrote the old `Migrations.kt` and `MigrationRouteTrips.kt` with sed (the two import lines, the `migrate` signature, `androidx.room.` to `androidx.room3.` in KDoc) and `diff`ed against the new files: no difference. 19 + 2 `val MIGRATION_` = 21. No `db.query/insert/update/delete/beginTransaction` in either file, so `execSQL` is the only API used and the `androidx.sqlite.execSQL` extension covers it. | `app/src/main/java/.../data/local/Migrations.kt`, `MigrationRouteTrips.kt` |
| `app/schemas/` unchanged | **Yes**: `git diff d4475197b HEAD -- app/schemas` is empty (21 files). That KSP on Room 3.0.3 *reproduces* `24.json` byte for byte is the builder's local run (report Item 2); CI does not check it, and I did not rerun KSP (not independently shown). Indirect support: every migration test validates against `24.json`/the identity hash and is green in run 47029778845. | `git diff --quiet` |
| Backup and offline-region transactions | **Same semantics.** `writeTransaction` = `useWriterConnection { withTransaction(IMMEDIATE) }` (`RoomJournalBackup.kt:500-504`), `RoomOfflineRegionIdReplacer` the same; a throw rolls back; `useWriterConnection` refreshes the invalidation tracker, which `runInTransaction` did. The live-database reads and writes inside the transaction use the transaction's own connection (`matchingRegions(backupDb, this)`, `existsIn`, `firstRowOrNull`), so no second connection and no self-deadlock. The `DELETE ... WHERE 0` lock-taking, hooks, WAL copy, fold and `leaveOutExcludedTables` are textually unchanged. The only added catch is `CancellationException` rethrown before `catch (e: Exception)` (`:156-158`), correct now that the block suspends. Argument binding by Kotlin type (`bindAll`) matches `ContentValues` types. | `RoomJournalBackup.kt:154-176, 500-504, 520-570`; diff of `RoomOfflineRegionIdReplacer.kt` |
| Same archive format both ways | **Shown by the builder, plausible from the code, not re-run by me.** Archive code (`BackupArchive`, manifest, snapshot fold) is untouched. The builder's local cross-build run (report Item 3) found identical entries and manifest and a `forager.db` that differs in two header bytes (offsets 27, 95: change counter). `BackupCrossBuildTest` in CI is only a same-build round trip (N1). | report `:421-445`; `BackupCrossBuildTest.kt` class doc |
| Driver and user-visible behaviour | `AndroidSQLiteDriver` on both databases (`ForagerDatabase.kt:254, 272`; `FungiIndexDatabase.kt:51`): the platform SQLite as before, no second SQLite in the APK (+0.30%, 27 dex both). DAO files differ only in imports, so every DAO function was already suspend/Flow; Room 3's compiler would reject a blocking one, and the build is green. Room 3 runs queries on `Dispatchers.IO` (Room 2: its arch executors): not a user-visible change. The `-1` to exception change exists only in the test helper `TestSql.insert`, stricter than before. In production `execute` calls `step()` once and surfaces `SQLiteException` as the old `execSQL` did; `attempt` still wraps everything into `BackupException`. | see lines cited; CI 47029778845 |
| WorkManager Room 2 at 2.8.4, sqlite 2.7.1 | `constraints { implementation(room-runtime 2.8.4) }` (`app/build.gradle.kts:569-572`) keeps WorkManager's Room where the old pin put it. Room 2.8.4 on `androidx.sqlite` 2.7.1 (a minor above what 2.8.4 was built against) is an additive-API bump; two unit-test files drive WorkManager's real in-memory `WorkDatabase` and are green. Risk low; residual risk is only visible on a phone with an existing WorkManager job database (N4). Credits: 198 modules, "Verified" (job 143991490067 log line 766; baseline 193 at 143440469953 line 737). | run 47029778845 |
| No test weakened, removed or skipped | **Met.** `@Test` count 6969 to 6971; `@Ignore/Assume` count 58 to 58; removed `fun` lines are only helper functions (`helper()`, `build(...)`), no test method. CI per-suite table (job 143440469953 vs 143991490067): 1160 vs 1161 rows, 7679 vs 7681 tests, failures 0/0, skipped 24/24; the only `diff` line is the added `BackupCrossBuildTest` (2, 0 skipped). Removed assertion lines are all `openHelper...` reads replaced by `testSql()` reads of the same SQL; `assertEquals` additions are the two new tests and `assertNoTableBeyondSchema`. The one real loss, Room 3's helper always validating with `validateUnknownTables=false`, is put back by `assertNoTableBeyondSchema` (`MigrationTestFile.kt:64-75`), which compares tables on disk with `<version>.json`. | CI logs above |
| `TestSql` does not change what tests check | Yes, with two benign differences the builder disclosed: writes refresh the invalidation tracker (2.8.4's `openHelper` writes did not), and a failed `insert` throws instead of returning -1 (every use is `check(... != -1L)` with `CONFLICT_ABORT`, so a fail is now louder). `CONFLICT_IGNORE` would return a stale `last_insert_rowid()` instead of -1, but no test uses it (`git grep` of `testSql().insert`/`.insert(`). Teardown closes added to `ForagerDatabaseDestructiveFallbackTest` and `BackupCrossBuildTest`; `isOpen` guards replaced by an unconditional `close()` (Room 3 close is idempotent per the builder; the suite is green). | `TestSql.kt:38-60` |
| Planted control bites | **Yes.** `room3-revert` differs from `bb176f5ac` by one line: `linkedTripId TEXT` to `INTEGER` in `MIGRATION_23_24` (`git diff bb176f5ac origin/room3-revert`). Job 143923702516: "7657 tests completed, 24 failed, 26 skipped" (line 2734); per-suite failures sum to 24 across 17 migration/backup classes (`SchemaMigrationTest` 2, `JournalBackupTest` 3, `OlderBackupRestoreTo24Test` 2, `RouteStopLinkMigrationTest` 2, `PlannedTripRouteMigrationTest` 2, `CartographyEntryShownOnMapMigrationTest` 2, `CartographyEntryMigrationTest` 1, ten legacy ones 1 each); failures are `IllegalStateException` at `RoomConnectionManager.kt:231` (log lines 2635-2645). Street-map job 143923701957 failed too. See N2 for what it does not prove. | run 47009598124 |
| Merge into pre-main e2e7e3f18 | **No conflict.** `git merge-tree --write-tree origin/pre-main origin/room3` returns a tree (b4667a7d0...) with no conflict list. pre-main's five new commits touch `CivilTwilight.kt`, `SunCrossing.kt` (rename into `:shared`) and one other file; none of `libs.versions.toml`, `app/build.gradle.kts`, `data/local`, `data/backup`, schemas. The merged result has not been built or tested (S2). | `git diff --name-only d4475197b origin/pre-main` |

## CI facts re-read

- Baseline 46875499016 (pre-main push, d4475197b): 8 jobs success.
- 47009290727 (bb176f5ac): build job 143922659203 failed on the skip allowlist only (two skip-guarded harness cases); other jobs green. Fixed in 328ed2c53 by making them run, not by widening the allowlist.
- 47012968136 (2faecc914): attempt 2 both test jobs failed (143950933327, 143950933687), the out-of-memory the leak fix addresses.
- 47029778845 (5434ce837): all jobs success, attempt 1; no-debug-sources skipped as on any branch (same on the other branch runs). No `^.{29}e: ` lines. "Verified" twice (lines 763, 766). `c2e2387c7` and `52831861b` change only `docs/audits/2026-12-03-room3-android.md` (`git diff --stat 5434ce837 HEAD`), so that run covers the head's code.
- Every builder commit (10) ends `Co-Authored-By: Claude <noreply@anthropic.com>`.

## Findings

### Blocking

None.

### Should-fix

**S1. `FungiIndexDatabase.create` (Room 3 `createFromAsset` + `AndroidSQLiteDriver` on the shipped `fungi_index.db`) is run by no test.**
`FungiIndexDatabase.kt:48-53` is the production open path of the bundled name-search database (`AppContainer.kt:284`). `git grep FungiIndexDatabase.create` finds only that call; tests build the database in memory or via `Room.databaseBuilder` without the asset (`LocalFungiIndexRepositoryTest`, `GenerateFungiIndexDbAsset`). The asset is unchanged (not in the diff) and the schema is unchanged, so the identity-hash check should pass, but Room 3's prepackaged-database copy and validation is new code under a different driver. Ask for one Robolectric test that opens the real asset through `FungiIndexDatabase.create` and reads a row (or add it to the phone check). It could silently break name search at first launch, so I rate it should-fix, not note.

**S2. The merged result has no CI run.** `room3` is based on d4475197b; pre-main is e2e7e3f18. The merge is conflict-free, but the 8 jobs (including credits "Verified", unit counts) have not run on it. Dispatch CI on a throwaway merge (or on the merge commit before pushing) before pre-main moves. The expected counts are 7681 plus whatever #519 added.

### Notes

**N1. The "backup both ways" proof is local and manual, not in CI.** In CI `BackupCrossBuildTest` is a same-build write-then-read (class doc). The two-build run (baseline plus harness file added uncommitted, then `room3`) is in the report, Item 3, with a falsification run; I did not repeat it. The code review agrees: archive writing is untouched. A phone would add the platform's SQLite and the system picker (the builder's own list).

**N2. The planted control only proves the schema-validation path.** The mutation changes a column type Room validates; 24 reds came from "Migration didn't properly handle". A mutation that Room's validation cannot see (for example a wrong `INSERT ... SELECT` column mapping in a table rebuild, a changed default on a copied row) is caught only by the per-migration row assertions, which this control does not exercise. The migration SQL is character-identical (verified above), so this is a coverage statement about the control, not a defect in the change.

**N3. Journal mode is never set or asserted in production code.** The backup copies `-wal` when it exists, so either mode works, but `MigrationTestFile.kt:81-84` and the comment at `ForagerDatabase.kt:241-243` rest on Room 3's default being WAL under `AndroidSQLiteDriver`, which I did not verify from Room 3's source. If the default differed, restore and backup would still pass the JVM tests while behaving differently on a phone (lock contention between readers and the backup copy). One line, `setJournalMode(WRITE_AHEAD_LOGGING)`, would make it explicit, or a test could read `PRAGMA journal_mode`.

**N4. Phone-only matters, all listed by the builder and unrun:** an upgrade in place on an S22 from the current release with real data (migrations now run through Room 3's connection and transaction handling, shown only under Robolectric with seeded rows); WorkManager's existing job database under Room 2.8.4 on sqlite 2.7.1; first launch with the fungi asset (S1).

**N5. `useWriterConnection` is not reentrant.** Any future DAO call inside `writeTransaction`'s block (production or test hooks such as `afterRowsWritten`) would wait on the writer it already holds. Nothing does today (suite green); a comment at `RoomJournalBackup.kt:500` would protect the next editor.

**N6. TestSql refreshes the invalidation tracker on writes (see above).** Tests that seed through `testSql()` and then collect a Flow can now see rows that under 2.8.4's `openHelper` seeding they might not have. All outcomes are unchanged and green, so no test relied on the old behaviour, but a future test that wants "write bypassing observers" has no helper.

**N7. Module count rose 193 to 198 and the APK carries Room 2 (WorkManager) and Room 3 together** (+249,707 bytes per the builder's APK figures; not re-measured by me). Accepted by the dispatch's "no behaviour change"; it ends when WorkManager moves to Room 3.

## Not independently shown

- `24.json` regenerated byte-equal by Room 3's KSP (builder's local run only).
- The two-build backup run and the in-place database open (builder's local runs only).
- APK size and dex count (builder's CI artifact read; I read test, credits and control logs only).
- Anything on a device.
