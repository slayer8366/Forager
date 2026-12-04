# Step 1's H: the track and waypoint repositories into `:shared`, and an Android-made fixture database: pre-build report (dispatch 2026-12-04-02)

Dispatch: `prompts/preserved/2026-12-04-02-shared-repositories.md` on `records-after-173` (`ea9fcae8a`), read from the file
itself. Intent RECORD -2266; the owner's word RECORD -2265, verbatim: **"Move them to :shared (Recommended)"** (Forager moves
`RoomTrackRepository`, `RoomWaypointRepository` and `WaypointRepository` into `:shared`, "plus a fixture database written by
Android's own SQLite for iOS to read"). Rules: as dispatch 2026-12-03-05, which points to 2026-12-03-03 and 2026-12-02-02,
each read. `CLAUDE.md` and `.claude/skills/modular-code/SKILL.md` read from `origin/pre-main`; the leaves, database and fix
rule reports read. Forager-iOS's report `docs/audits/2026-12-04-repositories-ios.md` read on its `app-repositories`
(`751aacf`).

**Outcome of this report: it stops here, on one question for the owner (section 9, Q1).** The owner's words are "a fixture
database written by Android's own SQLite for iOS to read". The only writer that CI can run on every build is a Robolectric
test, and Robolectric's SQLite is not Android's (measured, section 6.2: Android's framework Java and driver over a SQLite
3.44.3 that Robolectric builds for Linux). Whether that file is what the owner asked for is the owner's to say, not mine or
the planner's (`CLAUDE.md`, "The owner's word"). Everything else is measured and needs no one: no schema, backup,
build-file or stability-file change; one keyword removed; the move itself does not depend on Q1.

Every claim is marked (read), (measured) or (inferred), or says it could not be determined. "Measured" means a local build
in a scratch worktree of this clone, detached at `30fb22c9a`, never committed; section 10 lists them.

## 1. Base and branch

- `origin/pre-main` is `30fb22c9a` (read), the merge of PR #524 (the fix rule); RECORD -2261 names it.
- Branch `shared-repositories` cut from it and pushed at its base before this commit (read), in a separate worktree of this
  clone (`hazel-db-repos`), because the main checkout is on `shared-database` and another worktree on `shared-fix-rule`.
- `pre-main`'s own push run at `30fb22c9a`, 47260390895, failed in "Build, test, publish APK" (144798113394) while
  installing the Android SDK ("Error on ZipFile unknown archive" for Build-Tools 36), before Gradle ran; its other seven
  jobs passed (read). An outside failure, not this branch's; not rerun (not my run). The baseline here is its own run
  (section 8).
- Another session works on `shared-return-watch` (a report only at `b5d9f814c`, read): its plan edits
  `app/compose-stability-shared.conf`; this piece does not touch that file or any file that branch names.

## 2. Every file, its imports, its callers and its JVM-only uses

The four files, all under `app/src/main/java/com/zynergylabs/forager/app/` (read, each whole):

| File | Lines | Imports | Reaches outside the moved and shared set | JVM-only uses |
|---|---|---|---|---|
| `data/repository/RoomTrackRepository.kt` | 143 | `data.local.TrackDao`, `TrackEntity`, `TrackPointEntity`; `domain.TIMESTAMP_MILLIS_NON_ZERO_RULE`, `TrackRepository`, `excludeNetworkProviderFixes`, `isNetworkProviderFix`; `model.Track`, `TrackPoint`, `TrackPointRecord` | nothing: all already in `:shared` | none |
| `data/repository/RoomWaypointRepository.kt` | 63 | `data.local.WaypointDao`, `WaypointEntity`; `domain.WaypointRepository`; `model.Waypoint`, `WaypointDesignation` | nothing (`WaypointRepository` moves with it) | none (`Enum.valueOf` through `WaypointDesignation::valueOf`, `:50`, is common) |
| `domain/WaypointRepository.kt` | 43 | `model.Waypoint` | nothing | none |
| `data/repository/RunCatchingCancellable.kt` | 24 | `kotlinx.coroutines.CancellationException` | nothing | none (`kotlinx.coroutines.CancellationException` is common; on the JVM it is `java.util.concurrent.CancellationException`, the class `:app` catches today) |

KDoc names `:app` declarations (`MushroomLogRepository`, `GetTrackOriginWaypointUseCase`, `DeleteTrackUseCase`,
`LocalDayRange` in `WaypointRepository.kt`; `SearchTaxaUseCase` in `RunCatchingCancellable.kt`); the compiler does not
resolve KDoc, as in the earlier pieces (read). Not edited.

**What the compiler refuses, measured (trial 0: the four `git mv`'d unedited).** `:shared:compileCommonMainKotlinMetadata`
and `:shared:compileKotlinJvm`: **both BUILD SUCCESSFUL, no `e:` line**. So nothing in the four files is JVM-only, and the
iOS report's local trial (three targets) agrees. `:app:compileDebugKotlin` then failed with 100 `e:` lines in 25 files,
every one "Cannot access 'fun <T> runCatchingCancellable(block: () -> T): Result<T>': it is internal in file." (measured;
the 25 are the `:app` users of section 3.1).

**Main-code callers** (read, `git grep`):
- `RoomTrackRepository`: constructed once, `AppContainer.kt:434` (`RoomTrackRepository(database.trackDao())`), import `:84`.
- `RoomWaypointRepository`: constructed once, `AppContainer.kt:490`, import `:85`.
- `WaypointRepository`: 12 main files outside its own: `AppContainer.kt` and `RoomWaypointRepository.kt`; as a constructor
  parameter in `CreateWaypointUseCase.kt:13`, `DeleteTrackUseCase.kt:44`, `DeleteWaypointUseCase.kt:5`,
  `GetDerivedTripUseCase.kt:34`, `GetTrackOriginWaypointUseCase.kt:19`, `GetWaypointsUseCase.kt:7`, `ImportGpxUseCase.kt:39`;
  in KDoc only in `BackByWatch.kt:68`, `SundownWatch.kt:111`, `ui/availability/AvailabilityTripsWaypointsUi.kt:257`; and
  `AvailabilityWaypointLine.kt` (KDoc). In `:shared`, `model/Waypoint.kt` names it in KDoc.
- `runCatchingCancellable`: the 25 `:app` files of section 3.1.

**Test callers** (read): `RoomTrackRepository(` in 24 test files, `RoomWaypointRepository(` in 15 of them; `WaypointRepository`
in 9 test files (fakes in `GetTrackOriginWaypointUseCaseTest`, `JournalPendingDeleteTest`, `TrackDeleteTest`, five
`ui/track/TrackRecording*Test`s and `WayHomeTestRecording`); `runCatchingCancellable` in none. Every one names the classes
by the same fully qualified name after the move, so no test changes (measured: `:app:compileDebugUnitTestKotlin` green on
the trial with no test edited).

## 3. Every edit, and why it does not change behaviour

### 3.1 `internal` names: one

`runCatchingCancellable` (`RunCatchingCancellable.kt:18`, `internal inline fun`) is the only `internal` declaration in the
four files (read, `grep -n internal`). Its `:app` users after the move (read, `git grep -l`): 25 files, all in `:app`'s
`data/repository/` (16: the eleven `DataStore*` repositories, `INaturalistMushroomRepository`, `LocalFungiIndexRepository`,
both `OpenMeteo*WeatherProvider`s, the six other `Room*` files) and `map/MapLibreOfflineMapRepository.kt`,
`photo/FilePhotoStore.kt`, `photo/PhotoExporter.kt`. **Edit: the word `internal` removed** (and the space after it). The
only alternative that keeps it `internal`, a second copy in `:shared`, is two copies of one rule; the iOS report also
rejected it.

**Why it changes nothing:** it is `inline`, so every caller's bytecode holds the body, not a call. **Measured:** every `:app`
class file of the trial compared with the base's by SHA-256: of 3,717 classes in both, **none differs** (the inlined body,
its line mapping to `RunCatchingCancellable.kt` and the exception class are the same bytes). The function's file class,
`RunCatchingCancellableKt`, leaves `:app` and joins `:shared` (section 5).

### 3.2 Nothing else

No other edit: packages unchanged, no `AppContainer` line, no test, no build file, no stability-file line (section 4). The
timestamp rule's read path (`RoomTrackRepository.kt:95`-`:110`, the `excludeNetworkProviderFixes` call at `:98`) moves with
its file and exists once, in `:shared` (read, `git grep -n 'excludeNetworkProviderFixes(' -- app/src/main` names no other
caller after the move in the trial).

## 4. Compose `$stable`, and cross-module smart casts

**Method** as the leaves and the fix rule: Compose reports switched on by a local, uncommitted block in both worktrees;
every `:app` class's static `$stable` read by `ReadStable.java` over `:app`'s debug runtime classpath and `android.jar`.

- **Base 1,133 classes with a `$stable`, trial 1,131, no load error** (measured). The two gone are the moved classes,
  `RoomTrackRepository` (`8`) and `RoomWaypointRepository` (`8`); **every other `:app` class's value equals the base's.**
  `WaypointRepository` is an interface and `RunCatchingCancellableKt` a file class: neither has a `$stable`.
- Compose reports: classes `RoomTrackRepository` "unstable" and `RoomWaypointRepository` "runtime" in the base, gone in the
  trial; no other class's inferred stability changes; 475 composables in both, **no parameter changes** (measured,
  `stab.py`). The seven use cases that hold a `WaypointRepository` keep their values (an interface reads the same from
  another module, as `TrackRepository` did for the leaves; measured, not explained further).
- **So nothing is added to `app/compose-stability-shared.conf`.** Both moved classes were unstable (`8`) in `:app`, and its
  rule lists only classes that were stable (read, its header).
- **Cross-module smart casts: none** (measured). The trial's `:app` main and unit-test sources compile with no `e:` line;
  Kotlin `w:` lines with `--rerun`, sorted, base against trial: main 29 and 29, unit tests 1,635 and 1,635, equal line for
  line. Nothing in `:app` reads a property of a moved class (they have none but a private `dao`).

## 5. Where the classes go (E3's prediction)

24 class files leave `:app`'s `kotlin-classes/debug` (measured, by name): `RoomTrackRepository` and its 11 suspend-function
continuation classes (`$appendPoints$1` … `$setOriginWaypoint$1`) and `RoomTrackRepositoryKt`; `RoomWaypointRepository`, its
7 continuations and `RoomWaypointRepositoryKt`; `RunCatchingCancellableKt`; `domain.WaypointRepository`. The trial's
`shared-jvm.jar` gains exactly those 24 (measured: the jar's added class names equal the removed list). In the APK they are
predicted to sit in the dex that holds `:shared`'s classes (`classes2.dex` in the fix rule's APK), with no `:app` class; dex
file count unchanged (inferred from the earlier pieces).

## 6. The fixture: design, what writes it, and what that means

### 6.1 What the test does

Two new files in `:app`'s test tree, `data/repository/` (no test moves; "No tests live here" for `:shared`):
- **`AndroidMadeDatabase.kt`** (about 100 lines): the known values, one object. Tracks: a walk (`android-made-walk`, named,
  ended, origin waypoint set) and an open recording (`android-made-open`, no name, no end, no points). The walk's 8 points
  in two `appendPoints` batches of 4, as the recorder appends: 6 GPS points on whole seconds with every column set; **one
  with milliseconds** (`T0 + 5,183` ms, the network-provider shape, no altitude or speed); **one passing iOS-shaped point**,
  its time made by the shared rule, `coreLocationFixTreatment(5.0f, T0 + 6,183).timestampEpochMillis` (= `T0 + 6,000`).
  Waypoints: `ORIGIN` and `END` on the walk, and one loose (no track, no designation, no altitude, a name and note with
  `é`, `—` and a 4-byte emoji, so the file carries UTF-8 beyond ASCII). Coordinates are made up, within metres of 0, 0, so
  the file names no real place; every `Float` is exact in binary; doubles are literals or `n / 10_000.0` (correctly rounded,
  so equal to the literal).
- **`AndroidMadeDatabaseTest.kt`** (about 130 lines), Robolectric, `@Config(sdk = [36])` as the repository tests:
  1. **"the committed fixture is exactly what Android's driver writes":** a new file through the app's own builder,
     `ForagerDatabase.create(context, isDebug = false, name = …)` (`ForagerDatabaseBuilders.kt:21`, `AndroidSQLiteDriver`,
     the 21 migrations registered), written **through the moved repositories** (`create`, `appendPoints` ×2, `save`,
     `setOriginWaypoint`, `end`, `create`, `save`); `PRAGMA wal_checkpoint(TRUNCATE)` on Room's writer connection, asserting
     busy `0` and every WAL frame copied; the database closed; the `-wal` absent or empty; then the bytes compared with the
     committed file, length and first differing byte named in the failure. The written bytes are always left at
     `app/build/android-made-database/forager.db`, so a deliberate change (a schema version, a new value) is one copy.
  2. **"the committed fixture reads back through the shared repositories":** the committed file copied to a scratch path
     and opened with the same builder; `getById` of both tracks equals the expected `Track`s (the walk with 7 points and
     `excludedPointCount = 1`, the point with milliseconds left out, the iOS point kept); `getFullRecord` gives all 8 with the
     one excluded by `timestampMillisNonZero`; `getForTrack` gives `ORIGIN` then `END`; `getById` of the loose waypoint
     returns its text unchanged; `getAll` 3; `endIfOpen` true on the open track and false on the walk. This is the reading
     Forager-iOS will repeat on its side.
- **The committed file:** `app/src/test/resources/fixtures/android-made-database/forager.db`, 249,856 bytes (61 pages of
  4,096), SHA-256 `ec1fd87e1ca57b7540613c4a78aaba214bec01a6db698219c03ca0a4580341c3` in the trial (measured). It is a test
  resource: not in the APK (`verifyNothingTestOnlyReachesTheApk` covers it). Forager-iOS fetches it at the pin as it fetches
  `app/schemas/` (`git show <pin>:app/src/test/resources/fixtures/android-made-database/forager.db`).

**What the file holds (measured, read with the host's Python `sqlite3`, immutable, read-only):** "SQLite format 3"; page
size 4,096; UTF-8; `user_version` 24; header bytes 18-19 `2 2` (**WAL mode**, as the app's own database); bytes 96-99
`3044003` (the last writer, SQLite 3.44.3); `room_master_table` `42, e8c001f1a8a70ffbc9b34c7818d045c5` (schema 24's identity
hash); `android_metadata` `en_US` (the framework's table); every table of schema 24, empty but `tracks` (2 rows),
`track_points` (8, ids 1-8), `waypoints` (3) and `sqlite_sequence`.

**Determinism (measured):** three runs of the test, each in a fresh Gradle test JVM with `--rerun`, wrote the same bytes
(the same SHA-256 three times); the second and third passed both tests against the file the first wrote. Whether CI's
machine writes the same bytes is the first thing the baseline-free move run shows (section 8, item 2).

### 6.2 What the test runs on, and what that means

**Measured** (a scratch probe through the same builder, never committed): Robolectric 4.16.1, `SQLiteMode` **NATIVE**,
Android SDK 36 (`Build.VERSION.SDK_INT` 36), on Linux amd64; `sqlite_version()` **3.44.3**, source id `2024-03-24 21:15:01
d68fb8b5…`; `journal_mode` `wal`; `PRAGMA compile_options` returns no rows. So the chain is:

- **Android's code:** `AndroidSQLiteDriver` (androidx.sqlite) over `android.database.sqlite.SQLiteDatabase` and
  `SQLiteConnection` from Robolectric's Android 36 framework jar: the same Java the phone runs (inferred from Robolectric's
  design: framework classes are the real `android-all` ones).
- **Not Android's:** the native layer. Robolectric's native runtime (`nativeruntime-dist-compat` 1.0.18,
  `librobolectric-nativeruntime.so`) supplies its own port of the framework's SQLite JNI and a SQLite 3.44.3 compiled for
  this machine. A phone's SQLite is `libsqlite.so` from its Android build, with Android's compile options. Android's own
  table (web, developer.android.com, `android.database.sqlite` package summary, read through a fetch tool): API 35 "3.44",
  API 36.1 and 37 "3.50", and "If an Android release is not in the table, it uses the version of SQLite from the next-lower
  Android release that is listed" (so API 36: 3.44); patch levels not listed. So the engine is the SQLite line Android 15
  and 16 ship, not the library of any phone.

**What that means for the fixture:** it is a file in SQLite's one format, laid out by Android's framework code path (WAL,
`android_metadata`, Room's open and migration path, the repositories' writes), with the B-tree written by a SQLite of the
same minor version as Android 15/16's. It shows what Forager's Android code writes; it does not show what a given phone's
library writes byte for byte. A phone on API 37 (3.50) would at least write a different version number at bytes 96-99
(inferred from the format), and could lay pages out differently (not determined). It is not evidence about any phone, and
the byte check holds Forager's code to this test's output, not to a phone's.

**Not used yet:** an instrumented test on an emulator. An API 37 system image (`Labs_API37`) and KVM access exist on this
machine (read: the AVD folder, `/dev/kvm`'s ACL); not booted, not tried. Its SQLite would be the system image's own
library (3.50 by Android's table), Android's own in the owner's sense as far as I can read it. CI runs no instrumented
tests (`.github/workflows/ci.yml` read; one `androidTest` file in the repository), so such a file could be committed but not
regenerated or byte-checked by CI. Q1 (section 9).

## 7. Tests that exercise each moved file (for the iOS copies later)

No test moves. Direct classes (read; names Kotlin/Native refuses: `, ( ) % & ? # * @ $ | ~ {`):

| File | Direct tests: cases, refused names; other users |
|---|---|
| `RoomTrackRepository` | `RoomTrackRepositoryTest` 13, 8; `RoomTrackRepositoryEndIfOpenTest` 4, 3; `NetworkFixExclusionPerConsumerTest` 6, 4; constructed in 24 test files (migration tests, use-case and screen tests) |
| `RoomWaypointRepository` | `RoomWaypointRepositoryTest` 6, 2; constructed in 15 test files |
| `WaypointRepository` | fakes in 9 test files (section 2) |
| `runCatchingCancellable` | none by name; through every repository test |
| new fixture | `AndroidMadeDatabaseTest` 2 |

All Robolectric (`@RunWith(RobolectricTestRunner::class)`, `ApplicationProvider`, `Room.inMemoryDatabaseBuilder`), JUnit 4.
None can run on iOS as written (the iOS report's finding, confirmed by reading their imports).

## 8. Mechanism prediction for step 3

Written before anything runs on the branch; the trial informs it and is named where it does. E2's reds are pre-registered
in a commit before their run.

1. **Compile.** No ` e: ` line in any job. `:shared:compileCommonMainKotlinMetadata` green in the `build` job (trial 0).
   Sorted Kotlin `w:` lines equal the baseline's in build, Street, release and lint (trial). Actionable-task counts equal
   the baseline's job for job (no task added).
2. **E1, against a baseline run on a throwaway `shared-repositories-baseline` at this report commit** (whose code is
   `pre-main`'s): every baseline row present with the same outcome; the only new rows are `AndroidMadeDatabaseTest`'s 2,
   both `pass`, in `testDebugUnitTest` only; a control (one outcome flipped, one row deleted) detected. Street: two more
   tests, no failure. **A failure of the byte test in CI** would mean CI's runner writes different bytes from this machine;
   that is a stop, reported with the first differing byte, not a regenerated file.
3. **E3.** The 24 classes of section 5 leave `:app`'s dex files and sit in the dex holding `:shared`'s classes, which holds no
   `:app` class; dex file count 27, unchanged.
4. **`$stable`:** every `:app` class equal to the base (1,131 of them); no composable parameter changes (section 4).
5. **`:app` bytecode:** no class differs but the version string's (`AppUserAgent`, `AvailabilitySettingsUiKt`, `BuildConfig`,
   as every earlier piece: the build version names the commit).
6. **Verifiers:** "Verified: credits/software.json covers all 198 modules…", "Verified: no test-only class or manifest
   entry in app-debug.apk." and "Verified: app/schemas/ is exactly what the build exported." in build and Street; lint's
   issues equal; release, route cutter, map style, tile worker green.
7. **E2, on a throwaway `shared-repositories-revert` from the move commit, one commit, three plants** (names
   pre-registered from a local run before the CI run):
   - **P1, the timestamp read path** (`RoomTrackRepository.kt`'s `TrackEntity.toDomain`): `excludeNetworkProviderFixes(stored)`
     becomes `stored`. Reds expected in `RoomTrackRepositoryTest`, `NetworkFixExclusionPerConsumerTest`, the fixture's read
     test, and wherever a test reads a track with a millisecond point through the repository.
   - **P2, a waypoint read** (`RoomWaypointRepository.kt`'s `WaypointEntity.toDomain`): the designation read becomes `null`.
     Reds expected in `RoomWaypointRepositoryTest`'s designation case, the designation migration test and the fixture's read
     test.
   - **P3, a control for the byte check, in the write path** (`TrackPoint.toEntity`): `pressureHpa` written as `null`.
     Red expected: the fixture's byte test; the fixture's read test stays green (it reads the committed file, which the
     plant cannot change), as must every test that never writes a pressure.
   - The byte test stays green under P1 and P2 (they change reads, not writes).
   - **A local run of all three plants** (the trial, full `testDebugUnitTest` and `testDebugUnitTestOlderSdks`, compile log
     clean): "7675 tests completed, 25 failed". Five are the machine-only sundown-line tests the fix rule's report names
     (`RouteCardOnNavigationCard*` ×3, `RouteCardSundownStepsAsideFont20Test`, `NextTurnRightPartSettlesTest`), red here
     whatever the code and green in CI. The other 20, attributed to a plant by their messages (inferred; one run, three
     plants): **P1, 12:** `RoomTrackRepositoryTest` "reads exclude sub-second points…" and "getFullRecord returns every
     stored point…"; `NetworkFixExclusionPerConsumerTest` ×5; `GetCartographyEntryMapDataUseCaseTest` "a kept track whose
     every stored point is excluded…"; `ImportGpxUseCaseTest` "importing the app's own export…" ("expected:<3> but
     was:<4>"); `TrackDeleteEntryRefsTest` "the saved path is the read-seam-filtered path…"; `CartographyViewModelTest`
     "opening an entry recomputes a kept track's snapshot…"; `AndroidMadeDatabaseTest` "reads back…" (also hit by P2).
     **P2, 6:** `RoomWaypointRepositoryTest` "an origin waypoint's designation persists…"; `WaypointDesignationMigrationTest`
     "a pre-existing linked waypoint survives 13 to 14…"; `CartographyViewModelTest` "starting a new entry leaves out a
     short recording's own Start and End markers…"; `EntryDataScreensTest` ×3 ("In this entry: …" counts). **P3, 2:**
     `AndroidMadeDatabaseTest` "the committed fixture is exactly what Android's driver writes" ("the first byte where the
     committed fixture differs") and `RoomTrackRepositoryTest` "a point's pressure round-trips…" ("expected:<[1001.5,
     null]> but was:<[null, null]>"). These are the provisional reds; the final list is pre-registered before the CI run,
     after Q1.
8. **The metadata step's control** is the leaves' (`shared-leaves-metadata-control`, run 47141906514); not repeated.
9. **The pin:** the move commit and `git rev-parse <commit>:shared`, after its CI run is green, and the fixture's path at
   that commit.

## 9. Questions

**For the owner:**
- **Q1, which SQLite writes the fixture.** The owner's words: "a fixture database written by Android's own SQLite for iOS to
  read". The options, the first being what was said:
  (a) **A file written by Android's own SQLite library:** the same values written through the app's builder and the shared
  repositories by an instrumented test on an Android emulator (API 37 image, its own SQLite 3.50), committed; in every CI
  run a Robolectric test reads that committed file back through the repositories (section 6.1's second test, unchanged).
  CI cannot rewrite it, so a schema change means rerunning the emulator test by hand. Not tried: whether the emulator boots
  here and the test runs (cost unknown, likely an hour or two).
  (b) **(a) plus the Robolectric writer of section 6.1** as a CI check on Forager's write path, byte for byte, on every
  build, its own file kept beside the emulator's (two files, two purposes).
  (c) **The Robolectric-made file only** (section 6, as trialled): checked byte for byte in every CI run, but its SQLite is
  Robolectric's build of 3.44.3 for Linux, under Android's framework code and driver, not Android's library. This departs
  from "Android's own SQLite" as I read it, so it is not marked Recommended.
  A phone would be a fourth writer; nothing here can drive one.

**For the planner (technical; taken as proposed unless told otherwise):**
- **Q2, the file's journal mode.** Proposed: left in WAL mode, as the app's live database (header bytes 18-19 = 2). A
  reader that opens it needs a writable folder for `-wal` and `-shm` (inferred from SQLite's WAL design), so Forager-iOS
  copies it before opening, as the read test here does. The backup's snapshot switches to `DELETE`
  (`RoomJournalBackup.kt:178`); a backup file is a different thing and is not this fixture.
- **Q3, the path** `app/src/test/resources/fixtures/android-made-database/forager.db`; the name carries no schema version,
  because the file's own `user_version` does and a version bump regenerates it.

**Modular-code answers.** The four files are 143, 63, 43 and 24 lines; none grows. Two new test files of about 100 and 130
lines, one job each (the values; the two checks). No file over 800 touched (`AppContainer.kt`, 638 lines, untouched).
Nothing order-dependent moves (no composable, Back handler or effect).

## 10. What was run locally, and where

Scratch worktrees of this clone under the session's scratchpad, detached at `30fb22c9a`, never committed or pushed; Gradle
with JDK 21 from `Android/env.sh`, CPU only.
- Base: `:app:compileDebugUnitTestKotlin` with a local Compose reports block; then `:app:compileDebugKotlin --rerun` and
  `:app:compileDebugUnitTestKotlin --rerun` for the warnings.
- Trial 0: the four `git mv`'d, unedited: the metadata and JVM compiles (green) and `:app:compileDebugKotlin` (the 100
  `internal` errors). Trial 1: `internal` removed; metadata, `:app` main and unit-test compiles green, no `e:` line; the
  same `--rerun` compiles.
- The fixture: the two test files, run three times with `--rerun` (section 6.1); a scratch probe test for the SQLite version
  and mode, deleted afterwards.
- `$stable` by `ReadStable.java`, reports by `stab.py`, class hashes by `sha256sum`, the fixture read by Python's `sqlite3`
  with `-I` and `immutable=1`. One web page read (section 6.2) through a fetch tool.

## 11. Disclosures

**Confirmed against inferred.** Confirmed by reading: the base; the four files whole; every caller by `git grep`; CI's
workflow (no instrumented tests). Confirmed by measuring (scratch): the unedited move compiles for common metadata and JVM;
the one `internal` refusal; the edited set compiles with `:app` main and tests; `$stable` of every `:app` class; the reports;
the warnings; no `:app` class file differs; the 24 classes' move into the jar; the fixture's bytes, contents, header and
determinism on this machine; Robolectric's SQLite version and mode. Inferred: the dex layout; that Robolectric's framework
classes are Android's own Java; what a phone's library would write differently.

**Could not determine.** Whether CI's runner writes the same bytes (shown by the move run). What any phone's SQLite writes
for the same values. Anything on iOS: the iOS compile and reading of this file are Forager-iOS's half.

**Premises that were wrong.**
- The dispatch's fixture "on Android's own SQLite driver" with a committed-file check: the driver is Android's under
  Robolectric, the library is not, and a check on every build can only run under Robolectric (CI has no emulator). The two
  halves of the owner's sentence cannot both be had from one writer; hence Q1.
- The iOS report's "`runCatchingCancellable` … named in 27 other files in `:app`": 25 after the move; the 27 counts the two
  repositories that move with it (read).
- Its "About 250 lines moved": 273 (read, `wc -l`). Neither changes anything.
- The dispatch's list of things to check (smart casts, `$stable`) found nothing: no smart cast, no `$stable` change.

**Decided beyond scope.**
- Stopping on Q1, where the dispatch reads as if a disclosure would do; the owner's-word rule decides it.
- The fixture's second test (reading the committed file back) and its third plant (the byte check's control, P3): the
  dispatch asks for a byte check; a check never seen red is not evidence (CLAUDE.md, Testing).
- The fixture's values beyond the dispatch's list: a second, open track, an `END` waypoint and a loose one with non-ASCII
  text.
- The fixture's location, name and WAL mode (Q2, Q3).
- Nothing moved on the branch before this report.

# The move: the owner's answer, the emulator's fixture, then the mechanism prediction, written before the move

The owner's words, RECORD -2268 on `records-after-173` (read from the file), verbatim choice: **"Emulator file + Robolectric
check (Recommended)"**: "a fixture written on the Android emulator (Android's own SQLite), committed and read back by every
CI run; plus the Robolectric writer kept as a byte-for-byte CI check on Forager's write path, its file beside the
emulator's" (rejected: "Emulator-written file", "Robolectric file only"). The planner's technical calls in the same entry:
the fixture in WAL mode (Q2), the directory `app/src/test/resources/fixtures/android-made-database/` (Q3), the read-back
test and the third plant kept. The planner also reran `pre-main`'s failed push job (section 1).

## 12. The emulator's file (measured, before any commit)

- **The writer:** `app/src/androidTest/.../data/repository/AndroidMadeDatabaseOnEmulatorTest.kt` (new, 58 lines): the app's
  own builder (`ForagerDatabase.create(context, isDebug = false, name = "forager-emulator.db")`), then
  `AndroidMadeDatabase.write`, then `sqlite_version()`, close, the `-wal` checked absent or empty, and the device, SQLite
  version, length and SHA-256 logged. `AndroidMadeDatabase.kt` exists twice, byte for byte, in `app/src/test/` and
  `app/src/androidTest/` (the two source sets cannot see each other without a build change); a unit test fails if they
  differ (section 13). Run by `adb shell am instrument` after `:app:installDebug :app:installDebugAndroidTest`, not by
  `connectedDebugAndroidTest`, which uninstalls the app and its database at the end; the file pulled with `adb exec-out
  run-as com.zynergylabs.forager.app cat databases/forager-emulator.db`.
- **The image:** AVD `Labs_API37`, `system-images/android-37.2/google_apis_playstore_ps16k/x86_64` (Google APIs PlayStore,
  16 KB page size), booted headless with `-wipe-data -no-snapshot`, KVM, `swiftshader_indirect`. Fingerprint
  `google/sdk_gphone16k_x86_64/emu64xa16k:17/CP41.260831.015/16516427:user/dev-keys`, `SDK_INT` 37.
- **Its SQLite:** `sqlite_version()` **3.50.6**; header bytes 96-99 **3050006**. Android's own library in that image.
- **The file:** 249,856 bytes, SHA-256 **`f835ed4ce3e2015b3e1b50170f7b437cbbfc35607771301634bf901ce940c463`**, WAL mode
  (bytes 18-19 `2 2`), change counter 4.
- **Two runs, identical bytes:** each run deletes the file and writes it again; the on-device SHA-256 logged and the pulled
  file's were the same in both runs, and `cmp` of the two pulled files is silent. (The first attempt never ran the test:
  `runBlocking` returned `Log.i`'s `Int`, so JUnit refused a non-`void` test method; fixed with `: Unit` before either
  counted run.)
- **Against Robolectric's file** (written by the branch's unit test, SHA-256 `ec1fd87e…41c3`, the same bytes as the trial's,
  three runs): **the two files differ in 2 bytes, 98 and 99**, the low half of the SQLite version number (3044003 against
  3050006). Every table's rows and the whole `sqlite_master` are equal (read with Python's `sqlite3`, immutable). So on
  these values Android's own SQLite 3.50.6 and Robolectric's 3.44.3 lay the file out identically; only the version stamp
  differs.
- **How the committed file is fixed in place:** CI cannot write it, so it is committed once
  (`app/src/test/resources/fixtures/android-made-database/forager-emulator.db`) and the unit test "the committed emulator
  fixture is the file the emulator wrote" holds it to the SHA-256 above; another test reads it back through the shared
  repositories on every run. Changing it means running the emulator test again and updating the hash in the same commit.

## 13. What the move commit will hold, and the prediction

The move commit, exactly:
- `git mv` of the four files to `shared/src/commonMain/kotlin/...`, packages unchanged; `internal` removed from
  `runCatchingCancellable` (`RunCatchingCancellable.kt:18`). Nothing else under `app/src/main` or `shared/`.
- New, `app/src/test/.../data/repository/`: `AndroidMadeDatabase.kt` (126 lines: the values and `write`) and
  `AndroidMadeDatabaseTest.kt` (5 tests): "the committed Robolectric fixture is exactly what Android's driver writes here";
  "the committed emulator fixture is the file the emulator wrote"; "the emulator fixture reads back through the shared
  repositories"; "the Robolectric fixture reads back through the shared repositories"; "the emulator writer's values are
  these, byte for byte".
- New, `app/src/androidTest/.../data/repository/`: `AndroidMadeDatabase.kt` (the same bytes) and
  `AndroidMadeDatabaseOnEmulatorTest.kt`.
- New: `app/src/test/resources/fixtures/android-made-database/forager-emulator.db` and `forager-robolectric.db`. (Q3's
  directory; the two names are mine, so neither file can be mistaken for the other.)

**Local controls, never committed** (the class run alone, compile log clean, both files restored from copies saved
before and their hashes re-read): `WALK_ENDED_AT` changed in the `androidTest` copy only, and byte 99 of the emulator file
flipped: "the emulator writer's values are these, byte for byte" and "the committed emulator fixture is the file the
emulator wrote" failed, each with its own message; the other three passed (byte 99 is the version stamp, which SQLite does
not read back).

**Prediction** (section 8 stands, with these changes):
1. **Compile:** as section 8 item 1. The `androidTest` sources are not compiled by any CI job (inferred: no job runs an
   `AndroidTest` task, `.github/workflows/ci.yml` read); lint's issues predicted equal (inferred, not run locally; lint may
   read `androidTest` sources).
2. **E1:** every baseline row equal; the only new rows are `AndroidMadeDatabaseTest`'s **5**, all `pass`, in
   `testDebugUnitTest` only. **The byte test passing in CI** is the first evidence that CI's runner writes the bytes this
   machine wrote; if it fails, that is a stop. Street: five more tests, no failure.
3. **E2, `shared-repositories-revert` from the move commit, P1 + P2 + P3 of section 8 in one commit. Pre-registered reds,
   21, all `testDebugUnitTest`, none in `testDebugUnitTestOlderSdks`** (from the trial's local run, section 8 item 7, with
   its two fixture rows replaced by this class's three):
   - P1 (12 − 1 + 2): `RoomTrackRepositoryTest` "reads exclude sub-second points, count them, and leave the stored rows
     untouched", "getFullRecord returns every stored point with its verdict, unlike getById's filtered read";
     `NetworkFixExclusionPerConsumerTest` "GPX export writes the survivors…", "Records - GetTracksUseCase and the row
     subtitle see the survivors…", "the derived trip, the entry map, and trip-report coverage all see the survivors", "the
     live breadcrumb poll sees the survivors", "the repository returns the survivors with the excluded count…";
     `GetCartographyEntryMapDataUseCaseTest` "a kept track whose every stored point is excluded at the read seam…";
     `ImportGpxUseCaseTest` "importing the app's own export gives back the same points…"; `TrackDeleteEntryRefsTest` "the
     saved path is the read-seam-filtered path in timestamp order, not the stored rows"; `CartographyViewModelTest` "opening
     an entry recomputes a kept track's snapshot from the filtered track and writes it back"; and `AndroidMadeDatabaseTest`
     "the emulator fixture reads back…" and "the Robolectric fixture reads back…" (P2 reaches these two as well).
   - P2: `RoomWaypointRepositoryTest` "an origin waypoint's designation persists and survives renaming it";
     `WaypointDesignationMigrationTest` "a pre-existing linked waypoint survives 13 to 14 with no designation, and
     designated waypoints round-trip"; `CartographyViewModelTest` "starting a new entry leaves out a short recording's own
     Start and End markers, and keeps a waypoint saved during it"; `EntryDataScreensTest` "an item new since the last save
     is flagged at the top, and Include settles it", "the panel opens on its summary, with its groups closed and the
     owner's words", "touches across an item's switch change that item only".
   - P3: `AndroidMadeDatabaseTest` "the committed Robolectric fixture is exactly what Android's driver writes here" (first
     differing byte named) and `RoomTrackRepositoryTest` "a point's pressure round-trips, and a point without one reads
     back null".
   - Green: the emulator hash test and the identical-source test (no plant touches either), every other row. Street: the
     same 21. A red outside these 21, or one of them green, is a miss and will be reported as one.
4. **E3:** the 24 classes leave `:app`'s dex files for the one holding `:shared`'s; 27 dex files. Test sources add nothing
   to the APK.
5. **`$stable`, `:app` bytecode, verifiers, metadata step, pin:** as section 8 items 4 to 9; the pin carries both fixture
   paths.

## 14. The move, as built

- **`add60ad06`** (sections 12 and 13, pushed before the move) **also holds the four renames, unedited.** They were staged
  by `git mv` in this worktree and the report commit swept them in; I saw it after the push. At `add60ad06` `:app` does not
  compile (`runCatchingCancellable` still `internal`, section 2's trial 0). It is not rewritten (the rules forbid amend,
  reset and force push); no CI run was started on it, and it is not the pin.
- **`28db252c5737593b6132edfb2d5a84121bfe21f3`**, the move commit CI ran on: the `internal` keyword removed; the two test
  files in `app/src/test`, the two in `app/src/androidTest`, the two fixture files. `git diff -M --stat 30fb22c9a 28db252c5`:
  11 files (the report, the four renames, six new). `RoomTrackRepository.kt`, `RoomWaypointRepository.kt` and
  `WaypointRepository.kt` are byte-identical to their `30fb22c9a` blobs (`cmp`); `RunCatchingCancellable.kt` differs by the
  one keyword.
- **For Forager-iOS to pin:** commit **`28db252c5737593b6132edfb2d5a84121bfe21f3`** (CI run 47279336976, green), `git
  rev-parse 28db252c5:shared` = **`eaed8b350fccfa6c84358019fc42b87947c9199e`**. The fixtures at that commit:
  - **`app/src/test/resources/fixtures/android-made-database/forager-emulator.db`**, the one for iOS (Android's own SQLite
    3.50.6), blob `59a461c0ef36baa46aaea797493b562014d8e5ad`, SHA-256 `f835ed4ce3e2015b3e1b50170f7b437cbbfc35607771301634bf901ce940c463`;
  - `app/src/test/resources/fixtures/android-made-database/forager-robolectric.db` (Robolectric, SQLite 3.44.3), blob
    `f288885653e89c2a7d7f218e9be0824aab101b5c`, SHA-256 `ec1fd87e1ca57b7540613c4a78aaba214bec01a6db698219c03ca0a4580341c3`.
  - The expected values: `app/src/test/.../data/repository/AndroidMadeDatabase.kt`; the reading to repeat:
    `AndroidMadeDatabaseTest.assertReadsBack`. Both files are in WAL mode: copy before opening.
  Later report commits change nothing under `shared/` or the fixtures.

## 15. Evidence, against the predictions of sections 8 and 13

### Runs, all `workflow_dispatch` started by hand

- **Baseline, run 47278636817**, `shared-repositories-baseline` (a throwaway pointer at `816905ba3`, whose code is
  `pre-main`'s). Attempt 1: lint (144858482145) failed at configuration in 19 s, "Plugin [id: 'org.jetbrains.kotlin.android',
  version: '2.4.21', apply: false] was not found", before any lint ran (an outside failure, as the earlier pieces saw);
  failed jobs rerun; **attempt 2 success**. Read: build 144858482051, Street 144858482126 (attempt 1), lint 144869923184,
  release 144858482424.
- **Move, run 47279336976**, `shared-repositories` at `28db252c5`. Attempt 1: release (144860795525) failed the same way,
  "…'org.jetbrains.kotlin.android', version: '2.4.21'… was not found", BUILD FAILED in 19 s; failed jobs rerun; **attempt 2
  success**, every job. Read: build 144860795800 and Street 144860796033 (attempt 1), release 144869997646, lint 144870048106.
- **Planted, run 47279362157**, `shared-repositories-revert` at `6abada680` (one commit on the move: P1, P2, P3; never
  merged). Failure, as planted; build 144860878316 and Street 144860878668 failed on tests, every other job green.

Scripts (scratch, not committed): the earlier pieces' `cases.py`; `dexdump` from build-tools; `ReadStable.java`; job logs
through the REST API; downloads each in its own folder, Python with `-I`.

### 1. Compile: **held**

No ` e: ` line in any job of the three runs. `:shared:compileCommonMainKotlinMetadata` "BUILD SUCCESSFUL in 4s" in the
move's build job ("5s" in the baseline's). Actionable tasks equal: build "47 actionable tasks: 47 executed", the metadata
step "4 executed", tests "42: 24 executed, 18 up-to-date"; Street 47 and "42: 15 executed, 27 up-to-date". Sorted Kotlin
`w:` lines identical as sets: build 1,704 and 1,704, Street 1,677 and 1,677, release 50 and 50.

### 2. E1, per-case list: **held**

Baseline 7,697 rows (7,673 `testDebugUnitTest`, 24 `testDebugUnitTestOlderSdks`); move 7,702: every baseline row present
with the same outcome, and the only new rows are `AndroidMadeDatabaseTest`'s 5, all `pass`, in `testDebugUnitTest`.
Control (row 100 flipped, row 200 deleted): both detected. Street "1158 suites: {'tests': 7667, 'failures': 0, …}" to
"1159 suites: {'tests': 7672, 'failures': 0, …}". **So CI's runner wrote the same Robolectric bytes as this machine** (the
byte test passed in build and Street), and the committed emulator file matched its hash and read back.

### 3. E2, the planted run: **held, exactly as pre-registered**

Build job log read first: no ` e: ` line; "7678 tests completed, 21 failed, 24 skipped". Its per-case list (artifact
`unit-test-report`, 7,702 rows, the same keys as the move's) has exactly 21 failures, all `testDebugUnitTest`, and they are
the 21 named in section 13 item 3, no more and no fewer. P3's byte test names "the first byte where the committed fixture
differs … expected:<null> but was:<81926>". The emulator hash test and the identical-source test stayed green. Street:
"7648 tests completed, 21 failed" and "1159 suites: {'tests': 7672, 'failures': 21, …}". `origin/shared-repositories` holds
the unplanted lines; the two branches differ in those three lines only (`git diff`, 3 insertions, 3 deletions).

### 4. E3, where the classes are: **held**

Both debug APKs: 27 dex files, 84,603,132 bytes, 46,793 classes. The 24 classes of section 5 moved: 23 from
`classes13.dex` and 1 from `classes12.dex` to `classes2.dex`, which went from 324 to 348 classes, every one of them in the
branch's `shared-jvm.jar` (340) or one of the 8 D8 lambdas of `ForagerDatabase_Impl` (as in the fix rule's APK); no `:app`
class. No other class changed dex. (read, `dexdump`)

### 5. `$stable` and `:app` bytecode: **held**

The branch's local build (main sources equal to the trial's, `diff -r` of `app/src/main` and `shared/src`): 3,717 `:app`
class files; against the base, only `AppUserAgent` and `AvailabilitySettingsUiKt` differ, each in the version string
("1.0.5183+g30fb22c9.dirty" to "1.0.5184+g816905ba.dirty"). `ReadStable`: 1,131 classes, no load error, equal to the trial's
and so to the base's for every class that stayed.

### 6. Verifiers and jobs: **held**

"Verified: credits/software.json covers all 198 modules…", "Verified: no test-only class or manifest entry in
app-debug.apk." in build and Street of both runs, and "Verified: app/schemas/ is exactly what the build exported." in both
build jobs. Lint: 15 issues each, identical by id, severity, message and locations (so the `androidTest` files added none).
Release, Street, route cutter, map style, tile worker green.

### 7. The metadata step's control

Not repeated: the leaves' `shared-leaves-metadata-control` (run 47141906514) showed the step refuses a JVM-only call; this
piece's trial 0 showed the unedited files need none.

### Predictions scored

Every item of sections 8 and 13 held as written; E2 to the name, 21 reds and no other. Not predicted: none. Outside
failures: two, the same plugin-resolution one, each rerun alone.

## 16. What this does not show

- **A phone.** The emulator is Android's own SQLite in an API 37 Google image on x86_64, not a phone's build, CPU or
  storage. That a phone writes these bytes is not shown; that it writes the same rows is inferred from the same code.
- **iOS** reading either file: Forager-iOS's half.
- **That the emulator file stays true to the code.** CI holds it to its hash and its values, not to what the emulator
  would write today. A change to the write path that keeps the values would leave it stale while green; the Robolectric
  byte check is what sees such a change, and differed from the emulator's file only in the version stamp at the time of
  writing (section 12).
- **The `androidTest` sources in CI:** no job compiles them. They compiled locally (`:app:assembleDebugAndroidTest`) and
  ran on the emulator.

## 17. Disclosures for sections 12 to 16

**Confirmed against inferred.** Confirmed by reading or running: every run, job, artifact and count above; the emulator's
fingerprint, SQLite version and two identical files; the two fixtures' two-byte difference and equal contents; the local
controls; dex placement; lint equality. Inferred: that a phone would write the same rows.

**Could not determine.** As section 16.

**Premises that were wrong.** Mine: none of the predictions. The process slip of section 14 (`add60ad06` holding the
renames) is mine and is recorded there.

**Decided beyond scope.**
- `AndroidMadeDatabase.kt` in two source sets with a test holding them equal, rather than a build change sharing one file.
- The emulator file's names (`forager-emulator.db`, `forager-robolectric.db`) inside the directory the planner accepted, and
  the emulator file pinned by its SHA-256 in `AndroidMadeDatabaseTest`.
- `write` moved into `AndroidMadeDatabase` so both writers run the same text.
- The throwaway branches `shared-repositories-baseline` and `shared-repositories-revert` stay on the remote, never merged.
  The scratch worktrees (base, trial, revert) are removed at the end; the emulator was stopped.

## 18. The review's S1 and S2 (RECORD -2270)

The review: `docs/audits/2026-12-04-shared-repositories-review.md`, `b40046720`. The owner, RECORD -2270 on
`records-after-173` (read from the file), verbatim choice: **"Fix S1 and S2, keep S3, merge (Recommended)"**. `add60ad06` is
kept as it is (S3).

**`5f3d8a895c3cfaedffd0038ad1bb277204b4dbdc`** on `shared-repositories`. `git rev-parse 5f3d8a895:shared` =
`eaed8b350fccfa6c84358019fc42b87947c9199e`, unchanged, and both fixture files are unchanged, so **the pin's shared tree and
fixtures stand**; `5f3d8a895` is the newer commit to pin if Forager-iOS wants the README and the corrected writer with them.

- **S1, provenance:** `app/src/test/resources/fixtures/android-made-database/README.md`: the AVD, image, fingerprint, SQLite
  version and header bytes of both files, both SHA-256s, the commands to regenerate the emulator file, and that the
  Robolectric byte check includes the version stamp at bytes 96-99 (so a Robolectric SQLite upgrade turns it red; the review's
  N1). It is a test resource: on the unit-test classpath, not in the APK.
- **S1, CI:** a step "Compile the instrumented tests" (`./gradlew --stacktrace :app:assembleDebugAndroidTest`, compile only)
  in the build job of `.github/workflows/ci.yml`, after the metadata step. A failure there stops the job before the unit tests
  (the steps after it are skipped), as a failed metadata step already does.
- **S2:** `AndroidMadeDatabase.write` takes the database's `File` and, after `PRAGMA wal_checkpoint(TRUNCATE)`, checks
  `busy == 0` and that the `-wal` file is absent or empty **with the database still open** (a successful TRUNCATE leaves it at
  0 bytes). The `walFrames == copied` check, 0 == 0 after any TRUNCATE, is gone; the KDoc says why. Both copies of the file
  changed together (the identical-source test). The two tests' own after-close `-wal` checks are kept.

**S2 shown red, locally** (the class run alone, compile log clean, the file restored from a copy saved before, and
`wal_checkpoint(TRUNCATE)` confirmed back): `TRUNCATE` planted as `PASSIVE` in the `src/test` copy (frames copied, WAL not
reset). "the committed Robolectric fixture is exactly what Android's driver writes here" failed with "the WAL still holds
366712 bytes after the checkpoint, database open"; "the emulator writer's values are these, byte for byte" failed too, as it
must when one copy is edited; the other three passed. Under the same plant the old check would have compared two equal
counts, since PASSIVE with no reader copies every frame (inferred from SQLite's documentation of the pragma; not run).

**The writers re-run with the new check:** Robolectric's wrote the committed bytes (the class green, locally and in CI). The
emulator (`Labs_API37`, the same image and fingerprint, wiped and rebooted) wrote `forager-emulator.db` twice, both `cmp`-equal
to the committed file (SHA-256 `f835ed4c…c463`, SQLite 3.50.6). On the first boot of this session the instrumentation reported
"Process crashed" and wrote nothing (I started it with no pause after `sys.boot_completed`; cause not determined); the next
boot, with a 30 s pause, ran cleanly both times. Recorded in the README.

**CI.**
- **Run 47285144695** at `5f3d8a895`: attempt 1, every job green except Street (144879909836), whose
  `testDebugUnitTestOlderSdks` failed 2 class set-ups (`AlertDeliveryOutcomeTest`, `AndroidAlertDeliveryTest`) at
  Robolectric's `MavenArtifactFetcher.java:129` on an `IOException` fetching an android-all jar: an outside failure, no
  test ran in them. Failed jobs rerun; Street 144889567008 green, **run success on attempt 2**. Build 144879909424: no
  ` e: ` line; the new step "BUILD SUCCESSFUL in 15s", "62 actionable tasks: 44 executed, 18 up-to-date"; Kotlin `w:` lines
  equal as a set to the move run's (1,704); the three "Verified" lines; the unit-test step now "42 actionable tasks: 14
  executed, 28 up-to-date" (24 and 18 before: the androidTest compile builds tasks the tests reuse). Per-case list: 7,702
  rows, equal to the move run's row for row, all `pass` or `skipped`. Street: "1159 suites: {'tests': 7672, 'failures': 0, …}".
- **Control, run 47285152459**, throwaway `shared-repositories-androidtest-control` at `081dd1398` (one commit on
  `5f3d8a895`: `val name: Int = "forager-emulator.db"` in `AndroidMadeDatabaseOnEmulatorTest.kt`, never to merge): build job
  144879934749 failed at step 11, "Compile the instrumented tests", with "e: …AndroidMadeDatabaseOnEmulatorTest.kt:43:23
  Initializer type mismatch: expected 'Int', actual 'String'" and two follow-on `e:` lines at `:44` and `:46`, "BUILD FAILED
  in 15s"; the steps before it (APK, metadata) succeeded; unit tests skipped. Every other job green. So the step sees the
  `androidTest` source and fails on it.

**Disclosures.** Confirmed: everything above from runs, logs, artifacts and local runs. Inferred: what the old check would
have done under the plant. Could not determine: the one emulator crash. Premises that were wrong: none. Decided beyond scope:
the README's place inside the fixtures folder (so it travels with the files); the step's place in the build job; the `File`
parameter added to `write`; the control branch stays on the remote, never merged.
