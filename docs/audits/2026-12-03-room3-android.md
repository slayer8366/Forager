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

---

# Step 2: the migration (done)

Commits on `room3`, in order: `30656e6e2` (this report, step 1), `bb176f5ac` (the migration), `328ed2c53` (the harness runs
instead of skipping), `2faecc914` (WorkManager's Room held at 2.8.4). (read: `git log`)

- **Build:** `gradle/libs.versions.toml` `room = "3.0.3"`, the three catalog entries on `androidx.room3` (`room3-runtime`,
  `room3-compiler`, `room3-testing`), `room-ktx` removed, `room3-sqlite-wrapper` added for tests only
  (`app/build.gradle.kts`, `testImplementation`).
- **Imports:** every `androidx.room.` in `app/src` to `androidx.room3.` (70 files; KDoc links included).
- **Migrations:** the 21 `override fun migrate(db: SupportSQLiteDatabase)` became `override suspend fun migrate(db:
  SQLiteConnection)`, and the two files import `androidx.sqlite.SQLiteConnection` and `androidx.sqlite.execSQL`. `git diff
  d4475197b -- Migrations.kt MigrationRouteTrips.kt` shows only those 21 lines and the imports: **the SQL is unchanged
  character for character.** The parameter keeps its name `db` so the bodies do not change; the compiler warns that the
  supertype calls it `connection` (21 `w:` lines, not errors). (read)
- **Driver:** `setDriver(AndroidSQLiteDriver())` in `ForagerDatabase.create`, `ForagerDatabase.openForRestore` and
  `FungiIndexDatabase.create`. `FungiIndexDatabase`'s generated identity hash `e36ca2f5e672c1a5659a8840476ac3f1` equals the
  prepackaged asset's `room_master_table` (read: generated `FungiIndexDatabase_Impl.kt`; `sqlite3` on
  `app/src/main/assets/databases/fungi_index.db`), so `createFromAsset` accepts the asset unchanged.
- **Backup and offline regions:** as section 4.2. `RoomJournalBackup`: `takeSnapshot`, `replace` and `merge` run their
  transaction through one private `writeTransaction` (`useWriterConnection` + `withTransaction(IMMEDIATE)`); the reads
  and writes on the live database go through `execute`, `firstRowOrNull` and `allRows` on `PooledConnection`, binding by
  type; the photo-path read before Replace and the existence checks around Merge use `useReaderConnection`;
  `migrateOnScratchCopy` opens the scratch copy with a writer connection running the same PRAGMA. The file side (copy,
  fold, `leaveOutExcludedTables`, zip, manifest, staging) is unchanged. One addition: `takeSnapshot`'s best-effort
  checkpoint now rethrows `CancellationException` before its `catch (e: Exception)`, since the call is now suspending
  and would otherwise swallow a cancellation. `RoomOfflineRegionIdReplacer`: the same transaction shape. `main` names
  no `openHelper`, `runInTransaction` or `SupportSQLite` API any more (`grep`; one KDoc mention).
- **DAOs:** none changed. The compiler required nothing of them.
- **Tests:** `openHelper.writableDatabase`/`readableDatabase` to `getSupportWrapper()` (30 uses, 16 files);
  `setQueryExecutor(x).setTransactionExecutor(x)` to `setQueryCoroutineContext(x.asCoroutineDispatcher())` (8 files);
  `if (database.isOpen) database.close()` to `database.close()` in 6 tearDowns (Room 3 has no public `isOpen`, and its
  `close()` returns at once on a closed database: `CloseBarrier.close`, `room3-runtime .../concurrent/CloseBarrier.kt`);
  `MigrationTestHelper` through a new `data/local/MigrationTestFile.kt` (section 4.4 and 4.5: one helper per file,
  `AndroidSQLiteDriver`, the earlier file deleted first as 2.8.4's helper did, the result reopened as a
  `SupportSQLiteDatabase` with write-ahead logging as 2.8.4's helper opened it, and **the unknown-table check put back**);
  `SchemaMigrationTest`, `RouteStopLinkMigrationTest`, `PlannedTripRouteMigrationTest` and `OlderBackup` use it. No test
  renamed, no assertion changed or removed.
- **New test file:** `data/backup/BackupCrossBuildTest.kt`, two cases (section 5). First committed skip-guarded; CI run
  47009290727 failed on that alone (below), so `328ed2c53` makes each case a same-build round trip in an ordinary run
  and keeps the cross-build use by environment variable. It adds two passing cases to every run.
- **WorkManager's Room (found in step 3, item 6):** `work-runtime` 2.12.0 asks for `androidx.room:room-runtime` 2.7.0.
  At `d4475197b` the app's 2.8.4 lifted it to 2.8.4; on `bb176f5ac` nothing did and it resolved to 2.7.0
  (`gradle :app:dependencies --configuration releaseRuntimeClasspath`, both trees). `2faecc914` adds a constraint so it
  stays at 2.8.4, as before. `androidx.sqlite` under it still moves from 2.6.2 to 2.7.1, which Room 3 requires; that
  cannot be held back while Room 3 is in the app.
- **Schema:** with `24.json` moved aside, `:app:kspDebugKotlin --rerun` wrote it again: **43,099 bytes, `cmp` equal to the
  committed file**, sha256 `cc77e08156b4fe00e3e79bb4830f6fafee8e536695a2df4ff7d9a3e00dac9ba6` both (step 3, item 2). `git status app/schemas` clean afterwards.

# Step 3: evidence, and where it stopped

**Status: stopped on a repeated failure, not complete.** The main test JVM runs out of memory with Room 3 (item 1). It
failed twice on CI at `2faecc914` (once more on the rerun of failed jobs) and reproduces locally on every Room 3 commit
tried, while the baseline completes. Under the dispatch's rule ("Two failed attempts on one symptom: stop and report what
you saw") and the owner's earlier ruling on test-JVM memory ("Re-run once, diagnose if it repeats (Recommended)", recorded in
`RECORD.md` on `records-after-173` with pre-main push run 40192708715), it was re-run once, it repeated, and it is diagnosed below, not fixed. Every other check
is done.

## CI runs (workflow_dispatch on `room3`, and the control on `room3-revert`)

| run | commit | result |
| --- | --- | --- |
| 46875499016 (pre-main push, the baseline) | `d4475197b` | all 8 jobs success |
| 47009290727 | `bb176f5ac` | 7 jobs green (lint, release compile, Street map deleted, cutter, map style, Worker; no-debug-sources skipped as on any branch). "Build, test, publish APK" (143922659203) red **only** on CI's skip check: the two then skip-guarded `BackupCrossBuildTest` cases had no allowlist entry. Its tests: 7657, 0 failures, 0 errors, 26 skipped. |
| 47012770674 | `328ed2c53` | cancelled by the next dispatch on the same ref (CI's concurrency rule); not evidence. |
| 47012968136 attempt 1 | `2faecc914` | build job 143935388769: outside failure, "Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21', apply: false] was not found"; Street-map job 143935388813: **`java.lang.OutOfMemoryError` in "Test worker"**, the test task stopped after 732 suites, 4924 tests, 0 failures. Other jobs green. |
| 47012968136 attempt 2 (failed jobs re-run) | `2faecc914` | **both** test jobs (143950933327, 143950933687) `OutOfMemoryError`, again after 732 suites, 4924 tests, 0 failures (the build job's skip check also names one `RouteCardBesideBarTest` case, cut off mid-class). |
| 47009598124 (control) | `1233a7a8f` on `room3-revert` | as predicted, below. |

No `e:` line in any CI log above (`grep -c "^.\{29\}e: "` = 0). Lint green on every run that reached it
(143922659199, 143935388391, 143951006819).

## Item 1: counts against the baseline

- **At `bb176f5ac`, CI run 47009290727 (prediction: 7657 tests, 26 skipped; OlderSdks 24/0): met exactly.**
  `testDebugUnitTest` 1155 files, 7657 tests, 0 failures, 0 errors, 26 skipped; `testDebugUnitTestOlderSdks` 24/0/0/0.
  The sorted (task, class, name, outcome) list equals the baseline's 7679 rows with two rows added, both
  `BackupCrossBuildTest`, skipped (`diff`). No test renamed, none changed outcome. **But the prediction did not see CI's
  skip allowlist**, so the two skips failed the job; `328ed2c53` turns them into two passing same-build round trips
  rather than widening the allowlist. Expected count from then on: 7657, 24 skipped.
- **At `2faecc914`: not obtainable on CI** (the OOM). Locally, with the home machine's eight parallel test processes
  (its `init.d` default), `testDebugUnitTest` at `2faecc914` and at `d4475197b` (with the same harness file added, so
  both have 7657 cases) gave **identical** 7681-row lists, both 7657 tests, 24 skipped, and the **same five failures**
  (`NextTurnRightPartSettlesTest`, three `RouteCardOnNavigationCard*Font20*` cases, `RouteCardSundownStepsAsideFont20Test`),
  which pass on CI and fail on this machine at the baseline too: an environment difference here, not this change.

### The out-of-memory failure: what was seen

- CI runs the main test JVM as one process at Gradle's default heap, 512 MB (`gradle/older-sdk-tests.gradle.kts:10-12`
  records it running within about 22 MiB of its limit from class 630 on, before this change). (read)
- **Locally, one test process (`ZYNERGY_TEST_FORKS=0`, as CI), 512 MB, GC logged:**
  - `d4475197b`: completes, 7655 tests (5 local-only failures), 13 min, 34 full GCs; the heap left after young
    collections climbs to about 359 MB by the end.
  - `bb176f5ac` (the commit CI once passed): **OutOfMemoryError**, after 5042 tests.
  - `2faecc914`: **OutOfMemoryError**, after 5043 tests, 1671 full GCs; the retained floor reaches 381 MB within 4 min
    and 510 MB by 16 min.
  - `2faecc914` without `BackupCrossBuildTest`: **OutOfMemoryError**, after 5040 tests, 1332 full GCs, the same curve.
    So the harness is not the cause, and neither is the WorkManager constraint (`bb176f5ac` has neither in effect).
  - A fifth variant (`2faecc914` without the constraint) failed to compile from memory pressure of five builds at once
    and was not re-run; `bb176f5ac` answers the same question.
  - That CI passed at `bb176f5ac` once and failed at `2faecc914` three times is margin, not a difference in kind
    (inferred from the local runs).
- **What is retained** (`jcmd GC.class_histogram` on the test worker about 8 minutes in, both builds started together):
  Room 3 build: **189 `ForagerDatabase_Impl`, 84 `FungiIndexDatabase_Impl`, 84 `android.app.Application`, 114
  `RoomSupportSQLiteSession`**, heap 474 MB; baseline: 8 `ForagerDatabase_Impl`, 8 `FungiIndexDatabase_Impl`, 8
  `Application`, heap 297 MB. Test databases, and through them each test's Robolectric `Application`, are no longer
  collected after their test.
- **One retention path is certain from the source:** `room3-sqlite-wrapper`'s `getSupportWrapper()` caches its wrapper in a
  static `WeakHashMap<RoomDatabase, RoomSupportSQLiteDatabase>` (`RoomSupportSQLite.kt:37, :42-46`), and the value holds the
  key strongly (`RoomSupportSQLiteDatabase.kt:39` holds a `RoomSupportSQLiteSession`, whose `val roomDatabase` is the key,
  `RoomSupportSQLiteSession.kt:43`). A weak key with a strongly reachable value is never cleared, so every database a test
  reads through `getSupportWrapper()` stays for the life of the JVM. The 114 sessions match that. (read)
- **Could not determine:** what holds the other 75 or so `ForagerDatabase_Impl` (189 − 114) and the 84
  `FungiIndexDatabase_Impl`, which no test passes to `getSupportWrapper()`. Candidates not checked: databases tests never
  close, kept alive in Room 3 by something Room 2 did not have (its per-database coroutine scope on `Dispatchers.IO`, the
  invalidation tracker's observers); a heap dump's paths to GC roots would answer it.
- **Not tried, each a choice for the planner or the owner:** (a) stop the tests reading through `getSupportWrapper()`
  (a test-only `SupportSQLiteDatabase` that is not cached, or test reads on `useReaderConnection`), which removes the
  certain path only; (b) close every test database in `@After` where tests do not (a wide test change); (c) a larger test
  heap or a fork limit, which the build records as the owner's ("a heap-limit change, which is the owner's",
  `gradle/older-sdk-tests.gradle.kts:20-21`). Production is not affected by (a): `main` does not use the wrapper.

## Item 2: schema and migrations

- **`24.json` byte-equal: met.** With the file moved aside, `:app:kspDebugKotlin --rerun` (Room 3.0.3's compiler) wrote
  it again, 43,099 bytes, `cmp` equal, sha256 `cc77e08156b4fe00e3e79bb4830f6fafee8e536695a2df4ff7d9a3e00dac9ba6` before and
  after; `git status app/schemas` clean. Generated identity hash `e8c001f1a8a70ffbc9b34c7818d045c5`. (Local run; CI does not
  publish the export.)
- **Migrations 4→24 pass: met** at `bb176f5ac` (CI 47009290727): `SchemaMigrationTest` 21 of 21 (one step at a time and
  the whole chain, validated by Room 3's helper and by the unknown-table check `MigrationTestFile` adds), and every legacy
  3→N test, all passing, as at the baseline.

## Item 3: backup both ways (JVM, Robolectric, this machine; `BackupCrossBuildTest`)

Prediction met. Builds: `d4475197b` with the harness file added uncommitted (a throwaway worktree, never pushed) and
`room3`. Each case's test task ran (`--rerun`; Gradle log "> Task :app:testDebugUnitTest" without UP-TO-DATE, fresh XML
timestamps, no `e:` line).

- With the harness as committed at `328ed2c53`: the baseline wrote folder A2, `room3` wrote folder B2; `room3` read A2
  and the baseline read B2: **2 tests, 0 failures, 0 skipped, each way.** (An earlier round, A and B, with the
  skip-guarded first version of the file, gave the same.) The read restores the other build's archive (Replace) and matches, row for row, what
  the writing build's own restore of it gives (`restored.txt`), and the photo files by sha256 (`files.txt`). Repeated
  at `2faecc914` (folder B3, read by the baseline, and A2 read by `room3`): the same, and B3's database entry byte-equal
  to B2's.
- **The read can fail:** a copy of A with one restored row edited (a stop's name) failed the `room3` read with
  "tables after restoring the other build's archive expected:<...Creek pin[ X]...>". (My first baseline read had passed
  on a stale XML: the baseline's test task was taken as up to date because an environment variable is not a task input.
  Caught by its timing matching the earlier run; every run cited here used `--rerun` and was checked fresh.)
- **The archives themselves:** the same entries in the same order (`manifest.json`, `forager.db`, `photos/p1.jpg` to
  `p4.jpg`); manifests with the same keys and values except `createdAtEpochMillis` (`formatVersion` 1, `schemaVersion`
  24 in both); photo entries byte-equal; **the `forager.db` entries differ in exactly two bytes, offsets 27 and 95**, the
  SQLite header's file change counter and "version-valid-for" number (baseline 4, Room 3 6): Room 3 committed two more
  write transactions to the live file over the same seeding. Every page but the first is byte-equal; `sqlite_master` (56
  entries), `room_master_table` (`e8c001f1a8a70ffbc9b34c7818d045c5`), `user_version` 24 and the SQLite version number
  (3044003, Robolectric's) are equal.
- **What a phone would add:** the platform's own SQLite (the JVM runs Robolectric's), a real backup document written
  through the system picker, and real photos (step 4).

## Item 4: a baseline database opened in place

**Met.** The baseline's closed `live.db` (sha256 `d457253f…`) opened in the `room3` build as `ForagerDatabase.create`
opens the phone's file, with no migration (same version and identity hash) and **every table's rows equal** to the
writing phone's dump (the `read` case's second half, in both directions). The two builds' `live.db` files also differ
only at bytes 27 and 95.

## Item 5: the planted control (`room3-revert`, `1233a7a8f`, cut from `bb176f5ac`, never to merge)

**Met exactly.** `MIGRATION_23_24` adds `linkedTripId` as INTEGER instead of TEXT. The 24 reds predicted by name in the
control's commit message before the run were the 24 reds of CI run 47009598124 (`testDebugUnitTest` 7657 tests, 24
failures, 26 skipped; OlderSdks 24/0), no more and no fewer: `SchemaMigrationTest` "23 to 24" and "4 to 24";
`RouteStopLinkMigrationTest` 2; `PlannedTripRouteMigrationTest` 2; `OlderBackupRestoreTo24Test` 2; `JournalBackupTest` 3
(schema 16, schema 15, the scratch-copy case); one case in each of the ten legacy migration tests named; the migration
case of `CartographyEntryMigrationTest`; `CartographyEntryShownOnMapMigrationTest` 2. Every one fails with
"Migration didn't properly handle: planned_trip_route_stops" (`IllegalStateException`; the backup cases carry it inside
the restore's failure). No compile error (`e:` count 0). The Street-map job agreed: 7651 tests, 24 failures. The build
job also printed the skip-allowlist message for the guarded harness, as `bb176f5ac` did. The plant is only on
`room3-revert`; `room3`'s `MigrationRouteTrips.kt` still reads `TEXT` (`git show room3:...`).

## Item 6: verifications, credits, APK

- **"Verified" both** on every run that built (47009290727 job log lines 750, 753; 47012968136 attempt 2): "no
  test-only class or manifest entry in app-debug.apk" and "credits/software.json covers all **198** modules on
  releaseRuntimeClasspath, and reproduces all 2 NOTICE files they carry." **Prediction partly missed:** the list file
  did not change, as predicted, but the module count rose by **5**, not 1 to 3 (193 → 198; `gradle dependencies` diff:
  `room3-common`, `room3-common-jvm`, `room3-runtime`, `room3-runtime-android`, `sqlite-async`, `sqlite-async-android` in,
  `room-ktx` out). I had assumed the `androidx.room` modules would leave; they stay, because WorkManager uses Room 2.
- **That finding led to `2faecc914`:** without the app's 2.8.4, WorkManager's Room fell to 2.7.0; now held at 2.8.4.
- **Lint:** green (the jobs above).
- **APK** (CI 47009290727's `app-debug-apk`, `bb176f5ac`): **84,603,132 bytes against 84,353,425 (+249,707, +0.30%)**;
  **27 dex files, unchanged**; dex bytes 93,746,368 against 93,123,472 (+622,896); native libraries unchanged (20 `.so`).
  Within the prediction (27 or 28 dex, within about 1%). It is larger mainly because the APK now carries Room 3 and still
  carries Room 2 for WorkManager (inferred).

# Step 4

## Results against the predictions

| check | prediction | result |
| --- | --- | --- |
| 1, counts | 7657/26 skipped, rows equal plus two | met at `bb176f5ac`; the two skips then failed CI's allowlist (not foreseen); **the main test JVM runs out of memory** at `2faecc914` on CI and at every Room 3 commit locally |
| 2, schema | `24.json` byte-equal; 4→24 green | met |
| 3, backup both ways | dumps equal, same entries, manifests equal but the time | met; database entries differ in 2 header bytes only |
| 4, in place | opens, every row equal | met |
| 5, control | the named reds | met, 24 of 24, nothing else |
| 6, verifications | Verified; list unchanged; +1 to +3 modules; APK within 1% | Verified, list unchanged, **+5 modules** (missed), APK +0.30%, dex 27 |

## What a phone check would add (S22, upgrade from the current release with real data): listed, not run

Order: cheapest first; a failure at step 2 stops the run. Needs the current Play build installed with real data, and a
debug or internal build of `room3` installed over it (same signing key), never uninstalling between.

1. **Before the update,** in the current build: Settings, back up the journal to a file. Evidence: the file's name and
   size; the counts the app shows for finds, tracks, waypoints, entries and planned trips. Pass: the backup reports
   success.
2. **Install the `room3` build over it and open the app.** Pass: the app opens; the journal, the tracks list and the
   planned trips show the same counts as step 1; a find with photos opens with its photos. Evidence: the counts. A crash
   or an empty journal stops the run (the in-place upgrade on the platform's own SQLite failed).
3. **Record a short track and save a find with a photo** on the `room3` build. Pass: both appear and survive closing
   and reopening the app.
4. **Back up on the `room3` build** to a second file, and restore the **step 1** file with Merge, then with Replace.
   Pass: each restore reports success; after Replace the counts equal step 1's; the step 3 find is gone after Replace
   (as Replace means). Evidence: the reported row counts.
5. **"Download again" on one offline region** (the code path rewritten in `RoomOfflineRegionIdReplacer`). Pass: the
   region's finds and entries still name it afterwards.
6. **Observation, not a gate:** whether the journal screen refreshes on its own right after a restore, without leaving
   the tab (the invalidation refresh kept by `useWriterConnection`). Either answer is a finding; "it does not refresh"
   would mean the refresh does not reach the screen on a device.
7. **Last, the other direction:** install the current Play build on a second phone (or after a reinstall) and restore the
   step 4 file. Pass: success and the counts of step 4.

Row to keep: device, Android version, build numbers of both builds, the counts at steps 1, 2, 4 and 7, and anything
unexpected, including on steps that passed. A build that changes the database or backup code means running from the
top.

## The four disclosures

### Confirmed versus inferred
Confirmed by a run: the counts at `bb176f5ac`; the byte-equal `24.json`; backup both ways and the in-place opening on
the JVM; the 24-for-24 control; the APK and dex figures; the module list; the OOM on CI (three test JVMs at
`2faecc914`) and locally (three Room 3 commits, not the baseline); the retained object counts. Confirmed by reading: the
wrapper cache's strong value-to-key path. Inferred: that CI passing at `bb176f5ac` was margin; that the backup's platform
SQLite on a phone behaves as Robolectric's; that the APK grew mainly from carrying both Room lines.

### Could not determine
What retains the databases the wrapper cache does not (about 75 `ForagerDatabase_Impl` and 84 `FungiIndexDatabase_Impl`
at 8 minutes). Whether the counts at `2faecc914` would equal the baseline on CI (the run stopped at 4924 tests; locally
they do, with eight processes). Anything on a device.

### Premises that were wrong
From step 1, unchanged. New: my step 1 prediction that the credits' module count would rise by 1 to 3 assumed Room 2
left the app; WorkManager keeps it, and without the app's pin its Room fell from 2.8.4 to 2.7.0, a behaviour change the
dispatch's "no behaviour change" excludes, now held at 2.8.4 (`2faecc914`). The step 1 prediction that the harness would
show as two skips missed CI's skip allowlist.

### Decided beyond scope
`MigrationTestFile` and the unknown-table check (step 1, 4.5). `BackupCrossBuildTest`, first skip-guarded, then
(`328ed2c53`) a same-build round trip in ordinary runs instead of an allowlist entry: two more passing tests in every run.
The WorkManager constraint (`2faecc914`) and its catalog entry. Rethrowing `CancellationException` in `takeSnapshot`'s
best-effort checkpoint. Local Gradle on this machine for the cross-build runs, the schema check and the memory
diagnosis (CPU only; the coder profile says CI only for the app). Rerunning the failed jobs of 47012968136 once after an
OOM, under the owner's earlier ruling for test-JVM memory, rather than only for the outside failure it also carried.
Not done, left for the planner: any fix for the OOM.

# Fixing the test memory leak: mechanism prediction, before the fix

The owner, verbatim (RECORD -2237 on `records-after-173`): **"Fix the leak (Recommended)"**: tests stop reading through
Room 3's caching wrapper, test databases are closed in teardown, the second retention path is found; shown by the heap
staying near the baseline's and the suite completing in one process; no heap change. Written before any change.

**What the two paths are thought to be.**
1. *The wrapper cache* (certain, read): `getSupportWrapper()` keeps every database it is called on for the life of the
   JVM (section "The out-of-memory failure"). 114 sessions at 8 minutes.
2. *The rest* (not yet known): 189 − 114 ≈ 75 `ForagerDatabase_Impl` and all 84 `FungiIndexDatabase_Impl`. No test passes
   a `FungiIndexDatabase` to the wrapper, and only two test files build one themselves (`LocalFungiIndexRepositoryTest`,
   which closes it, and `GenerateFungiIndexDbAsset`, skipped). The app itself builds one of each per `AppContainer`
   (`AppContainer.kt:284, :299`), so 84 `FungiIndexDatabase_Impl` beside 84 `Application` points at **the app's own
   databases, built by every Robolectric test that starts the app, never closed, and now kept alive** after their
   `Application` should have been dropped. Room 2 left the same databases unclosed, but nothing outlived the test.
   Candidates, in the order I will look: a static or thread-local in Room 3 or androidx.sqlite 2.7.1 (a
   `ThreadLocal` on a long-lived `Dispatchers.IO` thread, such as Room 3's `suspendingTransactionContext`), a coroutine
   still suspended on a database's scope (an invalidation-tracker or `Flow` collector), or Robolectric's SQLite shadow
   holding connections Room 3 opened differently. Prediction: one shortest path, shared by most of the 75 and the 84.

**How the second path will be found.** A heap dump (`-XX:+HeapDumpOnOutOfMemoryError`, or `jcmd GC.heap_dump` at the same
point) of the one-process run *after* the wrapper is gone, read with Square's Shark library (the heap analyzer inside
LeakCanary; it reads JVM `.hprof` files) to print the shortest strong path from a GC root to a retained
`FungiIndexDatabase_Impl` and to a retained `ForagerDatabase_Impl`. The fix follows the path, not a guess.

**The fix, in this order, test files only unless the path ends in main code** (said here first if it does):
1. Replace every `getSupportWrapper()` in the tests (28 calls in 14 files and `Phone`'s `sql`) with a small test-only
   reader, `RoomDatabase.testSql()`, which does the same `execSQL`, `query` (as a `Cursor`), `insert` and `version` on Room
   3's own `useWriterConnection`/`useReaderConnection` and keeps no reference after the call. Its writes refresh the
   invalidation tracker, as 2.8.4's `openHelper` writes did not (inferred to matter to no test; the counts will say).
   `room3-sqlite-wrapper` then leaves the test classpath.
2. Close the databases the tests do not close, in teardown, where the path says they are held: if they are the app's
   own, through the test that started the app (its `AppContainer`), not by changing how the app opens them.
3. Whatever the heap dump shows the second path needs.

**Evidence predicted.** At the same point of the one-process local run (8 minutes), the class histogram shows
`ForagerDatabase_Impl`, `FungiIndexDatabase_Impl` and `Application` in single digits, as the baseline's 8/8/8, and the heap
near the baseline's 297 MB (within about 10%). The one-process run completes, 7657 tests, with the same five local-only
failures as the baseline and nothing else. CI green on all jobs, with counts equal to `bb176f5ac`'s except the two harness
rows (passing now, not skipped).

**The skip-allowlist failure at `bb176f5ac`** is already resolved on `room3`: since `328ed2c53` the two harness cases run
and pass in an ordinary build (a same-build round trip), so nothing is skipped and CI's allowlist is not touched. The
other way, adding them to the allowlist, would be a change to `.github/workflows/ci.yml`, a CI change the owner rules on;
it is not made.

# Fixing the test memory leak: done

Commits on `room3`: `d9851f953` (the prediction above), `42caaffdf` (tests off the wrapper), `5434ce837` (teardown
closes). Test files and the test classpath only; **no main code changed**, no heap or fork setting changed, no CI file
changed.

## The second path, found

A heap dump of the pre-fix build (`2faecc914`, one test process, 512 MB, `jcmd GC.heap_dump` 8 minutes in, 715 MB file)
read with Shark 2.14 (shortest strong path from a GC root to every `ForagerDatabase_Impl` and `FungiIndexDatabase_Impl`):

- The dump held 191 + 3 `ForagerDatabase_Impl` and 86 + 3 `FungiIndexDatabase_Impl` (histogram at the dump). Shark
  reports a shortest path for 145 of them. It leaves out an object whose only paths run through another object it is
  already reporting, so the rest are reachable only through a database listed here.
- **105** are on the plain wrapper path: `static RoomSupportSQLite.wrapperCache` → `WeakHashMap$Entry` → `referent` (a
  test's own database).
- **16 are the app's own databases, on the same root one step further:** `static
  RoomSupportSQLite.wrapperCache` → … → `RoomDatabase.configuration` → `DatabaseConfiguration.context` →
  `ForagerApplication.container` → `AppContainer.database` (and `AppContainer.fungiIndexDatabase`). A test database
  cached by the wrapper holds its `Application` through its configuration's context, and the `Application` holds the
  app's two databases (`AppContainer.kt:284, :299`).
- **The other 24** (12 of each class) are the live run's own: one `Application` per Robolectric SDK sandbox, held by that sandbox's statics
  (`RuntimeEnvironment.application`, `ConnectivityManager.sInstance`, `MapLibre.INSTANCE`, `WorkManagerImpl`,
  Espresso), plus two through Android's `PropertyInvalidatedCache`.

So the prediction's candidates (a thread-local, a suspended coroutine, Robolectric's SQLite shadow) were all wrong:
**there was one leak, not two.** The "second path" was the wrapper cache reaching the `Application`. Nothing in Room 3's
runtime or androidx.sqlite holds a database. (read from the dump)

## The fix

1. **`data/local/TestSql.kt` (new):** `RoomDatabase.testSql()` runs one statement on Room's own
   `useWriterConnection`/`useReaderConnection` (`execSQL`, `query` as a `MatrixCursor`, `insert`, `version`) and keeps
   nothing. All 28 `getSupportWrapper()` calls in 14 test files and `Phone`'s `sql` now use it.
   `room3-sqlite-wrapper` is gone from the catalog and the test classpath.
2. **Teardown:** every test that opens a database was checked, file by file. All closed it in `@After` or a `finally`
   except two, which now close in `@After`:
   - `ForagerDatabaseDestructiveFallbackTest`: the release case never closed the database whose first query throws, and
     the debug case closed only on success.
   - `BackupCrossBuildTest`: its phones closed only on success.

   The app's own `AppContainer` databases are not closed by any test, at the baseline or now. With nothing holding their
   `Application`, they are collected with it (the after-fix dump below). Closing them would need a close on
   `AppContainer` (main code), so it was not done.

## Evidence

- **Heap at the same point, one test process, 512 MB, both started together, histogram 8 minutes after Gradle start:**

  | build | heap | `ForagerDatabase_Impl` | `FungiIndexDatabase_Impl` | `Application` |
  | --- | --- | --- | --- | --- |
  | `d4475197b` (baseline) | 330 MB | 12 | 12 | 12 |
  | `5434ce837` (fixed) | 305 MB | 10 | 10 | 10 |
  | `2faecc914` (before, earlier run) | 474 MB | 189 | 84 | 84 |

  Each count is the sum over the two Robolectric class loaders the histogram lists. The baseline's tree was freshly
  checked out, so it spent its first minutes compiling and was at an earlier test at 8 minutes than the fixed build,
  whose tree was already built: the comparison favours the baseline. An earlier pair (`42caaffdf`, wrapper removal
  only) gave 314 MB and 10/10/10.
- **The after-fix dump (`5434ce837`) has no path through `RoomSupportSQLite`.** Every retained database's path ends in a
  live sandbox's statics (`RuntimeEnvironment.application`, `MapLibre.INSTANCE`, `ConnectivityManager.sInstance`,
  `WorkManagerImpl`, Espresso's input injector, Compose's `WindowInsetsHolder.viewMap`), one per sandbox. (read with
  Shark)
- **The suite completes in one process at 512 MB:**
  - `5434ce837`: 7657 tests, 24 skipped, in 11 min 52 s.
  - `d4475197b`, run beside it: 7655 tests, 24 skipped.
  - Both have the same five failures that only happen on this machine (step 3, item 1). Their row lists are identical
    apart from the two `BackupCrossBuildTest` rows, which pass.
  - `42caaffdf` also completed (7657 tests, the same five), against the `OutOfMemoryError` at about 5040 tests that
    `bb176f5ac` and `2faecc914` reached in the same setup.
- **CI run 47029778845 at `5434ce837`: success, every job.**
  - Jobs: Build, test, publish APK 143991490067; Street map deleted 143991490174; lint 143991490264; release compile
    143991490102; cutter, map style and Worker green. No-debug-sources skipped, as on any branch.
  - No `e:` line.
  - `testDebugUnitTest`: 7657 tests, 0 failures, 0 errors, 24 skipped. `testDebugUnitTestOlderSdks`: 24/0/0/0.
    Street-map job: 7651 tests, 0 failures, 24 skipped.
  - The sorted (task, class, name, outcome) list equals `bb176f5ac`'s (CI 47009290727) row for row, and the baseline's
    (CI 46875499016), apart from the two `BackupCrossBuildTest` rows, which pass. No test renamed, none changed outcome.
  - "Verified" twice: the test-only check, and the credits check (198 modules, 2 NOTICE files).
  - Debug APK 84,603,132 bytes, 27 dex files: identical in size to `bb176f5ac`'s (the wrapper never reached the APK).

## The skip allowlist

Resolved without a CI change: since `328ed2c53` the two `BackupCrossBuildTest` cases run and pass in every ordinary build
(each a same-build round trip), so nothing is skipped and the allowlist in `.github/workflows/ci.yml` is not touched.
Adding the two cases to that allowlist instead would be a CI change and is not made. The 24 skips CI now reports are the
baseline's 24 (the same allowlist entries).

## Against the prediction

| prediction | result |
| --- | --- |
| the second path is a thread-local, a suspended coroutine or Robolectric's SQLite shadow | **wrong:** it was the same wrapper cache, reaching the app's databases through the test database's `Application` |
| 8-minute histogram in single digits, heap within about 10% of 297 MB | 10/10/10 and 305 MB (the baseline beside it: 12/12/12, 330 MB); within |
| one-process run completes with the five local-only failures | met |
| CI green, counts equal to `bb176f5ac` apart from the two harness rows | met |

## Disclosures for this part

- **Confirmed versus inferred:**
  - Confirmed: the paths (Shark, both dumps), the counts and the runs above.
  - Inferred: that the app's `AppContainer` databases need no explicit close in tests, because nothing retains them
    after the fix and none was closed at the baseline.
- **Could not determine:** nothing open.
- **Premises that were wrong:** my prediction of a second, independent retention path.
- **Decided beyond scope:**
  - `TestSql`'s writes refresh Room's invalidation tracker, as 2.8.4's `openHelper` writes did not. No test changed
    outcome.
  - `TestSql.insert` throws on a failed insert, where `SupportSQLiteDatabase.insert` returned -1.
  - Shark (Square's heap analyzer, Apache 2.0) was used locally to read the dumps. It is not in the repository.

# The shipped fungi index through Room 3 (review S1; RECORD -2240)

The owner, verbatim (RECORD -2240 on `records-after-173`): **"Fungi test, PR, merge; S22 later (Recommended)"**.

- **The test:** `data/local/fungiindex/FungiIndexShippedAssetTest.kt`, a test file only.
  - It deletes any earlier copy, then opens the database through the production `FungiIndexDatabase.create(context)`:
    Room 3's `createFromAsset` over `AndroidSQLiteDriver`, `FungiIndexDatabase.kt:48-53`.
  - That opening copies the real shipped asset `app/src/main/assets/databases/fungi_index.db` (sha256 `c1c51dd7…d123`)
    and checks its identity hash.
  - It then asserts a known row through the production DAO: `searchByNormalizedName("lions mane mushroom")` returns
    exactly the two `Hericium erinaceus` common names, taxon 49158, 10,028 observations.
  - It asserts both row counts: 11,257 taxa and 44,183 names.
  - The figures were read from the asset with `sqlite3`.
- **Shown to fail (locally, not committed):**
  - I saved a copy of `FungiIndexDatabase.kt`, then changed its `ASSET_PATH` to `databases/fungi_index_missing.db`.
  - The run compiled (no `e:` line), and the case failed with `java.io.FileNotFoundException:
    databases/fungi_index_missing.db`: red for the right reason, through `createFromAsset`.
  - The file was restored from the saved copy, not from git; `git diff` on it is empty afterwards.
  - The case then passed again, beside `LocalFungiIndexRepositoryTest` (11 of 11).
- **My own first slip:** the first run was red because I had the expected order of the two names wrong after
  `sortedBy`: "lion's mane" sorts before "lion's-mane". The database opened and the rows read correctly in that run; I
  fixed the expectation, not the code.
- **Count change:** `testDebugUnitTest` goes from 7657 to 7658, the one new case.
- **CI run 47042369741 at `360b18fa7`: success on every job.**
  - Attempt 1:
    - The Street-map-deleted job (144033651666) failed on the known outside failure: "Plugin [id:
      'org.jetbrains.kotlin.android', version: '2.4.21', apply: false] was not found".
    - Every other job was green: "Build, test, publish APK" 144033651629, lint, release compile, cutter, map style,
      Worker. No-debug-sources was skipped, as on any branch.
  - Attempt 2 (failed jobs re-run): Street-map-deleted job 144042055659 success, 7652 tests, 0 failures, 24 skipped.
  - No `e:` line.
  - `testDebugUnitTest`: 7658 tests, 0 failures, 0 errors, 24 skipped. `testDebugUnitTestOlderSdks`: 24/0/0/0.
  - The row list equals `5434ce837`'s (CI 47029778845) plus the one new row, which passes.
  - "Verified" twice: no test-only class in the APK; credits cover 198 modules and 2 NOTICE files.
