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
