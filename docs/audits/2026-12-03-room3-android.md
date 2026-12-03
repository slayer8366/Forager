# Forager Android's database code from Room 2.8.4 to Room 3.0.3: pre-build report (dispatch 2026-12-03-01)

Hazel Cairnwright, app coder. Dispatch: `prompts/preserved/2026-12-03-01-room3-android.md` on `records-after-173`
(`d237810f6`), read from the file itself; intent RECORD -2236 and the owner's choice RECORD -2235 on the same branch.
Branch `room3`. **Step 1 only: no build file, source or test changes in this commit.** Steps 2 to 4 are appended below
once they are done.

The owner's word this rests on, verbatim from RECORD -2235: asked which Room line the shared database uses, **"Room 3.0
now"** (rejected: "2.8.4 now, 3.0 later (Recommended)").

Every claim is marked **(read)** with file and line, **(inferred)**, or **(could not determine)**. Paths are under
`app/src/main/java/com/zynergylabs/forager/app/` (main) or `app/src/test/java/com/zynergylabs/forager/app/` (test)
unless written in full. Room 3 sources were read from the published `-sources.jar` files of `androidx.room3` 3.0.3 and
`androidx.sqlite` 2.7.1 on Google's Maven repository (paths below are inside those jars); Room 2.8.4 from its class
files in the Gradle cache (`javap`). No coordinates appear here.

## 1. Base

- `origin/pre-main` is `d4475197b0e5378d0dcba12d112cf9f28a863bd2` after `git fetch` (read). `shared-civil-twilight`
  is **not** merged into it (`git merge-base --is-ancestor origin/shared-civil-twilight origin/pre-main` fails), so
  `room3` is cut from `d4475197b`, as the dispatch says for that case. (read)
- `room3` did not exist on the remote; created from `origin/pre-main` and pushed at `d4475197b` before any edit. (read)
- CLAUDE.md and `docs/process/coder-profile.md` read from `origin/pre-main` first. (read)
- Baseline CI: run **46875499016** (push to `pre-main`, head `d4475197b`, all 8 jobs success). It is at exactly the
  branch base, so it is used as the baseline rather than spending a second run on the same commit. (read)
  - From its `unit-test-report` artifact (JUnit XML, counted by script): `testDebugUnitTest` 1154 files, **7655 tests,
    0 failures, 0 errors, 24 skipped**; `testDebugUnitTestOlderSdks` 6 files, **24 tests, 0/0/0**. (read)
  - Its `app-debug-apk` artifact: `app-debug.apk` **84,353,425 bytes, 27 `classes*.dex`** (93,123,472 dex bytes in
    all). (read)
  - Job "Build, test, publish APK" (143440469953) log: "Verified: no test-only class or manifest entry in
    app-debug.apk." and "Verified: credits/software.json covers all 193 modules on releaseRuntimeClasspath, and
    reproduces all 2 NOTICE files they carry." (read)

## 2. The dispatch's facts, each checked

1. **Group and artifacts: holds.** `androidx/room3/group-index.xml` lists `room3-runtime`, `room3-compiler`,
   `room3-testing`, `room3-sqlite-wrapper` and others, all with 3.0.3, and **no `room3-ktx`**. (read)
2. **androidx.sqlite 2.7.1: holds.** `room3-runtime-android-3.0.3.module`, variant `androidRuntimeElements-published`,
   requires `androidx.sqlite:sqlite`, `sqlite-async` and `sqlite-framework` 2.7.1. `sqlite-async` is new to the app.
   (read)
3. **KSP 2.3.12 and Kotlin 2.4.21: holds for the probe, unproven for Android until step 2 builds.** The probe's
   `probe-room/build.gradle.kts:10-11` (Forager-iOS `e7e83eb`) uses exactly those; Forager-iOS RECORD -260 records CI
   run 47001722209 green with them. On Android it is inferred until the first build here. (read / inferred)
4. **Minimum SDK 23: holds.** The `room3-runtime-android-3.0.3.aar` manifest says `minSdkVersion="23"`. The app's own
   is 26 (`app/build.gradle.kts:265`), so this changes nothing. (read)
5. **`Migration.migrate` is `suspend migrate(connection: SQLiteConnection)`: holds** (the probe's transform,
   `e7e83eb`, `Migrations.kt`; Room's own `RoomDatabase.android.kt` callback signatures at `:1366-1380` take
   `SQLiteConnection`). (read)
6. **`SupportSQLiteDatabase` only through `room3-sqlite-wrapper`'s `RoomDatabase.getSupportWrapper()`: holds**
   (`room3-sqlite-wrapper-3.0.3/androidx/room3/support/RoomSupportSQLite.kt:42`). (read)
7. **"A `SQLiteDriver` is required": wrong for Android, harmless.** `RoomDatabase.android.kt:1175-1178`: when no
   driver is set, `build()` uses `AndroidSQLiteDriver()`. The release page's sentence (quoted in Forager-iOS RECORD -260)
   is true for the other platforms. I set the driver explicitly anyway (section 4). (read)
8. **`openHelper`: 5 uses in main at `d4475197b`: holds, and the tests have 30 more.** Main: `data/backup/
   RoomJournalBackup.kt:150, :235, :245, :319`, `data/repository/RoomOfflineRegionIdReplacer.kt:19`. The dispatch does
   not count the tests: **30 uses in 16 test files** (section 3). (read)
9. **`runInTransaction`: 4 calls, the same two files: holds.** `RoomJournalBackup.kt:159, :254, :331`,
   `RoomOfflineRegionIdReplacer.kt:20`. (read)
10. **"70 files under `app/src` import `androidx.room`": 69 import it, 70 name it.** `grep -rl "import androidx\.room"`
    gives 69; `data/backup/JournalBackupTestSupport.kt` names `androidx.room.testing.MigrationTestHelper` fully
    qualified without an import, making 70. Main 25 (21 in `data/local`, 4 in `data/local/fungiindex`), test 45. (read)
11. **5 files name `SupportSQLite`: holds.** `RoomJournalBackup.kt`, `data/local/MigrationRouteTrips.kt`,
    `data/local/Migrations.kt`, test `data/local/SchemaMigrationTest.kt`, test `data/local/RouteStopLinkMigrationTest.kt`.
    (read)
12. **Two databases, `FungiIndexDatabase` using `createFromAsset`: holds.** `data/local/fungiindex/
    FungiIndexDatabase.kt:45-51`. Room 3 keeps `createFromAsset` on Android (`RoomDatabase.android.kt:597`). (read)
13. **`MigrationTestHelper`'s functions are suspend: holds.** `room3-testing-android-3.0.3/.../MigrationTestHelper.android.kt:172`
    (`createDatabase(version)`) and `:198` (`runMigrationsAndValidate(version, migrations)`). Two further differences the
    dispatch does not state (section 3, item 5): the helper takes **one database file per helper** in its only
    constructor (`:128-135`), and it **always passes `validateUnknownTables = false`** (`:332`). (read)

None of these changes the work in kind. Item 13's second difference is a loss of coverage that the migration of the
tests must make up (section 4.5); item 8 makes the test half larger than the dispatch implies.

## 3. Every use of a removed or changed API

1. **Imports `androidx.room.*`** in 69 files (and one fully qualified name): become `androidx.room3.*`. Names used,
   by count of files: `Room` 43, `RoomDatabase` 16, `Database` 15, `Entity` 12, `PrimaryKey` 11, `Query` 9,
   `OnConflictStrategy` 9, `Insert` 9, `Index` 9, `Dao` 9, `Transaction` 5, `testing.MigrationTestHelper` 3 (+1 FQN),
   `migration.Migration` 3, `ColumnInfo` 3, `ForeignKey` 1, `Delete` 1. All exist in `androidx.room3` (the
   `room3-common-jvm` sources list each; `Room`/`RoomDatabase` in `room3-runtime-android`). (read)
2. **The 21 migrations.** `data/local/Migrations.kt` 19 `override fun migrate(db: SupportSQLiteDatabase)` (`:20` to
   `:1244`) and `data/local/MigrationRouteTrips.kt` 2 (`:22`, `:78`); 104 + 10 `db.execSQL(` calls, **none with bind
   arguments** (`grep "arrayOf\|bindArgs"` finds nothing in either file), so `androidx.sqlite.execSQL(sql)` on
   `SQLiteConnection` covers every one. (read)
3. **`openHelper` and `runInTransaction` in main** (section 2, items 8 and 9), plus `RoomJournalBackup.kt`'s
   `SupportSQLiteDatabase` parameters at `:432, :454, :464, :478, :485`. (read)
4. **DAOs.** Every `@Query/@Insert/@Delete/@Transaction` function in the 9 DAOs is `suspend` or returns `Flow`
   (`grep` for a DAO `fun` that is neither finds only the four `Flow` observers at `CartographyEntryDao.kt:215, 225,
   235, 245`). So no blocking DAO call needs changing; the compiler decides the rest. (read / inferred)
5. **Tests.**
   - `openHelper` (30 uses, 16 files): `data/backup/JournalBackupTestSupport.kt:45`, `data/backup/
     OlderBackupRestoreTo24Test.kt:62, :118`, `data/backup/JournalBackupTest.kt:657, :794`, `data/backup/
     JournalTablesSchemaTest.kt:44`, `data/repository/RoomPlannedTripRepositoryTest.kt:147`, `data/local/
     OfflineRegionMigrationTest.kt:78, :79, :88`, `data/local/RouteStopLinkMigrationTest.kt:89, :120`, `data/local/
     LogPhotoMigrationTest.kt:80, :81`, `data/local/MushroomLogEntryMigrationTest.kt:74`, `data/local/
     TrackOriginWaypointMigrationTest.kt:70-72`, `data/local/CartographyEntryShownOnMapMigrationTest.kt:83, :87, :110`,
     `data/local/TrackWaypointMigrationTest.kt:77, :78, :87`, `data/local/TrackPointSpeedMigrationTest.kt:63, :64`,
     `data/local/WaypointDesignationMigrationTest.kt:57`, `domain/TrackDeleteEntryRefsTest.kt:252, :257`, `domain/
     GetCartographyEntryMapDataUseCaseTest.kt:380`. (read)
   - `setQueryExecutor`/`setTransactionExecutor` (8 files, 16 lines): **not in Room 3's builder**
     (`RoomDatabase.android.kt` has neither; `setQueryCoroutineContext` at `:1085` replaces them).
     `ui/log/EntryDataScreensTest.kt:135-136`, `data/repository/NetworkFixExclusionPerConsumerTest.kt:97-98`,
     `ui/log/CartographyViewModelTest.kt:102-103`, `ui/availability/DrawerBackOverJournalTest.kt:208-209`,
     `ui/log/CartographyEntryPendingDeleteTest.kt:70-71`, `ui/availability/EntrySaveFailureShownTest.kt:200-201`,
     `ui/availability/JournalEntriesOnMapScreenTest.kt:222-223`, `ui/availability/LeavingTheJournalFixesTest.kt:218-219`.
     (read)
   - `MigrationTestHelper` (4 files): constructed at `data/local/SchemaMigrationTest.kt:62`,
     `data/local/RouteStopLinkMigrationTest.kt:51`, `data/local/PlannedTripRouteMigrationTest.kt:46`,
     `data/backup/JournalBackupTestSupport.kt:225` (used by `OlderBackupRestoreTo24Test.kt:87`); `createDatabase(name,
     version)` / `runMigrationsAndValidate(name, version, true, …)` at `SchemaMigrationTest.kt:247-248, :266-267`,
     `RouteStopLinkMigrationTest.kt:61, :64, :95`, `PlannedTripRouteMigrationTest.kt:56, :74`,
     `JournalBackupTestSupport.kt:231`, `OlderBackupRestoreTo24Test.kt:87`. Each returns a `SupportSQLiteDatabase`
     today and is read through it (`SchemaMigrationTest.kt:263, :284, :303, :330`; `RouteStopLinkMigrationTest.kt:124`).
     (read)
   - `Room.inMemoryDatabaseBuilder(context, X::class.java)`, `Room.databaseBuilder(context, X::class.java, path)`,
     `allowMainThreadQueries()`, `setJournalMode(...)`, `fallbackToDestructiveMigration(true)`: all kept with the same
     signatures (`Room.android.kt:41, :96`; `RoomDatabase.android.kt:815, :831, :913`). (read)

## 4. The choices, with the reason

### 4.1 The driver: `AndroidSQLiteDriver`

Set explicitly with `setDriver(AndroidSQLiteDriver())` in `ForagerDatabase.create`, `openForRestore` and
`FungiIndexDatabase.create`; it is also what Room 3 picks with none set (section 2, item 7).

- It opens connections with the platform's own `SQLiteDatabase.openOrCreateDatabase` (`sqlite-framework-android-2.7.1/
  .../driver/AndroidSQLiteDriver.android.kt:37-40`), the same SQLite that Room 2.8.4 reached through
  `FrameworkSQLiteOpenHelper` and that `RoomJournalBackup` itself uses to fold the snapshot and read the backup
  (`RoomJournalBackup.kt:111, :168, :185, :203, :210`). One SQLite library writes and reads every file, as today.
  (read)
- It reports `hasConnectionPool = true` (`:33-35`), so Room 3 uses a pass-through pool over the platform's own
  (`RoomConnectionManager.android.kt:50-57`), as Room 2 did. (read)
- The bundled driver would add a native library per ABI to the APK, a second SQLite build beside the platform's one
  that the backup code keeps using, a credit, and a host native library for Robolectric. The probes used it because the
  JVM and iOS have no platform SQLite; that does not apply to Android. (inferred)
- What this leaves open: Forager-iOS will use the bundled driver. Its file crossing with Room 2.8.4 and 3.0.3 was shown
  JVM to JVM (RECORD -260, "Not shown: an Android app reading a file through the framework's SQLite"). Step 3 item 4 is
  the Android half of that. (read / inferred)

### 4.2 Backup and offline-region code: rewritten on `SQLiteConnection`, not the wrapper

`room3-sqlite-wrapper` would keep the code nearly verbatim, but it **changes behaviour**: its transactions run through
`db.useConnection(...)` (`RoomSupportSQLiteSession.kt:338`) and nothing in it refreshes the invalidation tracker,
whereas Room 2.8.4's `runInTransaction` ends in `InvalidationTracker.refreshVersionsAsync()` (`javap` of
`androidx.room.RoomDatabase.internalEndTransaction`, offset 25). After a restore or a "Download again", the
journal's `Flow`s would not hear of the change until some other write. Room 3's public `useWriterConnection` does
refresh (`room3-runtime .../RoomDatabase.kt:634-638`). (read)

So, in `RoomJournalBackup` and `RoomOfflineRegionIdReplacer`:

- `database.runInTransaction(Runnable { … })` becomes `database.useWriterConnection { it.withTransaction(IMMEDIATE)
  { … } }`. Room 2.8.4 began that transaction with `beginTransactionNonExclusive()` under WAL (`javap`,
  `internalBeginTransaction` offset 40), which is `BEGIN IMMEDIATE`: the same lock. (read)
- The live database's reads and writes inside it (`execSQL` with arguments, `query` for a count, a minimum, an
  existence, the phone's regions and photo paths) go through `usePrepared(sql) { stmt -> bind…; step() }` in a few
  private helpers in the same file. Arguments are bound by their Kotlin type as `ContentValues` holds them (Long,
  Double, String, ByteArray, null), which is how the wrapper and the platform bind them. (inferred, to be shown by the
  existing backup tests)
- The backup file side does not change: the snapshot copy, the fold with `android.database.sqlite.SQLiteDatabase`,
  `leaveOutExcludedTables`, the zip, the manifest, the staging and verification (`BackupArchive`), the scratch-copy
  reads. `migrateOnScratchCopy` keeps `ForagerDatabase.openForRestore` and replaces `openHelper.writableDatabase.query(
  "PRAGMA wal_checkpoint(TRUNCATE)")` with the same PRAGMA on a writer connection, which is also what opens the copy and
  runs the migrations. `doBackUp`/`doRestore` become `suspend`; both are already called inside `withContext(IO)`
  (`:82-88`).
- `main` does not take `room3-sqlite-wrapper`, so it does not reach the APK.

### 4.3 `room-ktx`

**Nothing to replace.** `room-ktx-2.8.4.aar`'s `classes.jar` holds one file, `META-INF/androidx.room_room-ktx.version`
(read: `unzip -l`); since Room 2.7 the coroutine and `Flow` support lives in `room-runtime`, and in Room 3 in
`room3-runtime`. The catalog entry and `implementation(libs.androidx.room.ktx)` (`app/build.gradle.kts:569`) are
removed. (read)

### 4.4 Tests: the least change that keeps each assertion

- `openHelper.writableDatabase` / `readableDatabase` become `getSupportWrapper()`, from `room3-sqlite-wrapper` as a
  **test** dependency. The test bodies keep their `Cursor` and `ContentValues` code. The wrapper's missing refresh
  (4.2) does not matter to these uses: each is a seed before a read or a read after a write, none relies on a `Flow`
  re-emitting (to be confirmed by reading each in step 2; any that does gets a `refreshAsync`, listed). (inferred)
- `setQueryExecutor(direct).setTransactionExecutor(direct)` becomes `setQueryCoroutineContext(direct
  .asCoroutineDispatcher())`: in 2.8.4 a suspend DAO ran on those executors as a dispatcher, so the code still runs on
  the calling thread. (inferred)
- `MigrationTestHelper`: built per database file with `AndroidSQLiteDriver` and `ForagerDatabase::class`; calls made
  suspend (the tests already run in `runBlocking`, or are wrapped in it). Where a test seeds or reads through a
  `SupportSQLiteDatabase`, it closes the helper's connection and reopens the file with
  `android.database.sqlite.SQLiteDatabase` to run the same `ContentValues` inserts and the same queries; the assertions
  do not change. The schema assets reach the helper as today (`SchemaAssets.install`), at the same
  `<database class>/<version>.json` path (`MigrationTestHelper.android.kt:262-265`). (read / inferred)

### 4.5 The coverage the helper loses, put back

Room 2.8.4's `runMigrationsAndValidate(name, version, validateDroppedTables = true, …)` failed on a table in the
database that the schema does not name. Room 3's helper always passes `validateUnknownTables = false`
(`MigrationTestHelper.android.kt:332`). Dropping it would loosen `SchemaMigrationTest` and `RouteStopLinkMigrationTest`,
so after each `runMigrationsAndValidate` the tests assert it themselves: the tables in `sqlite_master` other than
`sqlite_*`, `android_metadata` and `room_master_table` are exactly the target `N.json`'s `tableName`s. (read / inferred)

## 5. Backup both ways, and how it will be shown

**The owner's word (Forager-iOS RECORD -245, verbatim):** backup across the apps, **"Yes, both ways"**. Here: the
archive a Room 3 build makes is the archive a 2.8.4 build makes, and each restores on the other.

Why the format should not move (mechanism): the archive is `manifest.json` plus the snapshot file plus photos
(`RoomJournalBackup.kt:129-140`, `BackupArchive.write`); the snapshot is a byte copy of the live database file and its
WAL, folded by the platform `SQLiteDatabase` (`:149-174`). None of that is Room code, and none of it changes. What Room
contributes is the live file itself, written by the same platform SQLite (4.1), with the same schema SQL and identity
hash if the probe's result holds on Android. (read / inferred)

How it will be shown, on the JVM (Robolectric, CPU on this machine; the CI cannot build two commits in one job):

- A harness test class beside the backup tests, `BackupCrossBuildTest`, with two cases guarded by a system property
  (the `GenerateFungiIndexDbAsset` pattern, `Assume`), so an ordinary run reports them skipped: **write** seeds a phone
  with `seedFullJournal()`, backs it up to `<dir>/archive.zip`, dumps every table to `<dir>/dump.txt`, closes the
  database and copies its file to `<dir>/live.db`; **read** restores `<dir>/archive.zip` (Replace) on an empty phone
  and asserts its dump equals `<dir>/dump.txt`, then opens a copy of `<dir>/live.db` with `ForagerDatabase.create` and
  asserts the same dump (step 3, item 4). The class uses only `Phone`, `RoomJournalBackup` and `ForagerDatabase`, so the
  **same file** compiles against 2.8.4 and 3.0.3.
- Baseline side: a throwaway worktree at `d4475197b` with that one file added uncommitted (never pushed). Directions:
  baseline writes, `room3` reads; `room3` writes, baseline reads. The archives' entry lists, manifests and sha256 are
  recorded, and the two archives' database entries compared (`sqlite_master` and rows; bytes reported, not predicted).
- What a phone adds is listed in step 4.

## 6. Mechanism predictions for step 3

1. **No `e:` line; all 8 jobs green.** Counts: `testDebugUnitTest` **7657 tests, 26 skipped** (baseline 7655/24, plus
   the two guarded harness cases, skipped); `testDebugUnitTestOlderSdks` **24/0**, unchanged. Every baseline (task,
   class, name) row present with the same outcome: no test is renamed, because only plumbing changes. Mechanism: the
   imports, executors, helper and `openHelper` changes compile to the same assertions.
2. **`24.json` regenerated byte-equal** (43,099 bytes in the probe on the JVM and iOS, RECORD -260): Room 3's compiler
   writes the same entity bundle and identity hash `e8c001f1a8a70ffbc9b34c7818d045c5`. Shown by running KSP and
   `git status`/`sha256sum` on `app/schemas/` (nothing else under it is written: the test databases have
   `exportSchema = false`). The migration tests 4→24 (`SchemaMigrationTest`, 21 cases) and the 3→N legacy tests pass,
   validated by Room 3's helper and by Room 3's open-time check.
3. **Backup both ways:** both directions restore with the dump equal; the two archives have the same entry list
   (`manifest.json`, `forager.db`, the photos in the same order), manifests equal but for `createdAtEpochMillis`, and
   the same `sqlite_master` and rows in the database entry.
4. **In place:** the baseline's closed `live.db` opens in the `room3` build with no migration (same version and
   identity hash), every row read back equal.
5. **Planted control** on `room3-revert` (cut from the step 2 commit): in `MIGRATION_23_24`, `linkedTripId TEXT`
   becomes `linkedTripId INTEGER` (one column's type; its index statement still succeeds, so only Room's schema
   validation can catch it). Red, predicted by class before the run and by name in the control's commit before CI:
   `SchemaMigrationTest` "23 to 24" and the 4→24 chain; `RouteStopLinkMigrationTest`; every legacy migration test that
   opens `ForagerDatabase` on an older file (`MushroomLogMigrationTest`, `TrackWaypointMigrationTest`,
   `OfflineRegionMigrationTest`, `MushroomLogEntryMigrationTest`, `LogPhotoMigrationTest`, `MushroomLogDraftMigrationTest`,
   `DayScopedIndexMigrationTest`, `CartographyEntryMigrationTest` (its migration case), `TrackOriginWaypointMigrationTest`,
   `WaypointDesignationMigrationTest`, `TrackPointSpeedMigrationTest`, `CartographyEntryShownOnMapMigrationTest`);
   `OlderBackupRestoreTo24Test`; the `JournalBackupTest` cases that restore an older-schema archive. Each fails with
   Room's "Migration didn't properly handle: planned_trip_route_stops" (or the backup's wrapping of it), not a compile
   error; the compile log is read first.
6. **`verifyCreditsCoverEveryDependency` and `verifyNothingTestOnlyReachesTheApk` print "Verified".** The credits list
   **does not change**: its AndroidX entry covers `androidx.*:*` (`app/src/main/assets/credits/software.json`, the
   library whose name begins "AndroidX"), which matches `androidx.room3` and `androidx.sqlite`. What changes is the
   module count in the message (the `androidx.room` modules out; `room3-runtime(-android)`, `room3-common(-jvm)`,
   `sqlite-async(-android)` in; net predicted **+1 to +3**, exact figure from the run), and NOTICE files stay 2 unless a
   Room 3 artifact carries one (not predicted). Lint green. **APK:** dex count 27 or 28, size within about 1% of
   84,353,425 bytes (Room 3's runtime is a little larger; no native library added). `room3-sqlite-wrapper` and
   `room3-testing` are test-only and stay out.

## 7. Disclosures

### Confirmed versus inferred
Confirmed by reading: every count and location in sections 2 and 3; Room 3's builder defaults, the wrapper's missing
refresh, the helper's `validateUnknownTables = false`; Room 2.8.4's `BEGIN IMMEDIATE` and refresh; `room-ktx` being
empty; the baseline counts. Inferred: that Room 3's compiler and runtime behave on Android as the probe showed on the
JVM and iOS; that the executor-to-dispatcher change keeps each test's threading; that no test relies on a `Flow`
re-emitting after a wrapper write.

### Could not determine
Whether Room 3's error message texts match 2.8.4's in tests that assert on a message (none found by `grep` for
"Migration didn't" and "was required but not found" outside comments, not exhaustive). Whether the two archives'
database entries will be byte-equal. Whether `FungiIndexDatabase`'s identity hash stays the same under Room 3's compiler
(the prepackaged asset was written by 2.8.4; a different hash would make `createFromAsset` refuse it, which
`LocalFungiIndexRepositoryTest` would show red).

### Premises that were wrong
"A `SQLiteDriver` is required" (not on Android, section 2.7); "70 files import" (69, section 2.10); the `openHelper`
count leaves out 30 test uses (2.8); "how `room-ktx`'s uses are replaced" (it has none, 4.3); "the credits will change"
(the list does not, only the module count it prints, 6.6). None changes the work, so I continue to step 2.

### Decided beyond scope
The explicit unknown-table check in the migration tests (4.5), to keep coverage Room 3's helper drops. The guarded
`BackupCrossBuildTest` harness (two skipped cases in every run). Using the pre-main push run 46875499016 as the
baseline instead of a new dispatch at the same commit. Local Gradle on this machine for the cross-build runs and the
schema check (the coder profile says CI only; the session's instructions allow CPU builds here); the CI runs remain the
evidence for counts, lint and the APK.
