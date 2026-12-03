# The database's entities and migrations into `:shared` on Room 3: pre-build report (dispatch 2026-12-03-04)

Hazel Cairnwright's role, app coder, a second session in its own clone. Dispatch:
`prompts/preserved/2026-12-03-04-shared-database.md` on `records-after-173`, read from the file itself; intent RECORD -2246,
the owner's word RECORD -2244 on the same branch. **Step 1 only: a report, and a throwaway probe. No build file, source or
test change on this branch.** The build change is the owner's (the dispatch: "a build-file change of this size is the
owner's choice").

The owner's words this rests on, verbatim: RECORD -2244, asked which step 1 pieces start next, **"Leaves + shared database
(Recommended)"**; for the shape, Forager-iOS RECORD -249, **"Shared Room, probe first (Recommended)"**, and -261 (Forager
RECORD -2235), **"Room 3.0 now"**. The aim, as the dispatch states it: the 18 entities, the 21 migrations and
`ForagerDatabase` in `shared/`, Android behaviour and schema unchanged (version 24, identity hash
`e8c001f1a8a70ffbc9b34c7818d045c5`, `app/schemas/` reproduced byte for byte).

Every claim is marked **(read)** with file and line, **(run)** with the command or CI run, **(inferred)**, or **(could not
determine)**. Paths are under `app/src/main/java/com/zynergylabs/forager/app/` unless written in full; `shared/…/data/local/`
is `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/data/local/`. No coordinates appear here.

## 1. Base

- `origin/pre-main` is `3d763ef31a37ca8ceb8c5edf11258512f718f6d5` (the PR #520 merge) after `git fetch`. (read)
- `shared-database` and `shared-database-probe` did not exist on the remote; both were cut from `origin/pre-main` and pushed
  at `3d763ef31` before any edit. (run)
- Another session moves step 1's leaves into `:shared` on `shared-leaves` (RECORD -2245). Not touched, not read for this
  report. Its files and these do not overlap by name; both edit `shared/build.gradle.kts` only if the owner adds a build
  change (section 6, collision note). (inferred)
- Baseline CI: run **47055022653**, the push to `pre-main` at exactly `3d763ef31`, all jobs success. (read)

## 2. The dispatch's facts, each checked

1. **"Room 3.0.3 is on `pre-main` (PR #520, 3d763ef31)": holds.** `gradle/libs.versions.toml:50` `room = "3.0.3"`, the
   catalog entries on `androidx.room3` (`:116`, `:118`, `:121`). (read)
2. **"Probes B and B2 compiled these entities and migrations in a `commonMain` with Room for `jvm` and
   `iosSimulatorArm64`" (Forager-iOS `probe/b-schema-room3` e7e83eb): holds, with one limit.** The probe's
   `probe-room/build.gradle.kts` declares `jvm()` and `iosSimulatorArm64()` only, KSP for those two; its `ForagerDatabase.kt`
   is hand-written with **no DAOs**, no `create`/`openForRestore`, and `CachedSearchEntity.kt` without `cachedSearchKey`
   (`probe-room/tools/copies.py`, docstring). So the probe proved the schema, not the DAOs and not `iosArm64` (a device). (read)
3. **"18 entities": holds.** The `@Database(entities = [...])` list at `data/local/ForagerDatabase.kt:200-219` names 18
   classes, declared in 10 files. (read)
4. **"21 migrations": holds.** `MIGRATION_3_4` to `MIGRATION_21_22` in `data/local/Migrations.kt` (19) and
   `MIGRATION_22_23`, `MIGRATION_23_24` in `data/local/MigrationRouteTrips.kt` (2); `ALL_MIGRATIONS` at
   `ForagerDatabase.kt:284-290` lists all 21. (read)
5. **"`:shared` has a `jvm` target, not an Android one, and `:app` consumes the `jvm` variant": holds.**
   `shared/build.gradle.kts:22-30` (`jvm`, `iosArm64`, `iosSimulatorArm64`); `app/build.gradle.kts:545`
   `implementation(project(":shared"))`; the module's own comment at `shared/build.gradle.kts:5-7`. (read)
6. **"Whether Room's generated `jvm` code can serve the Android app … is not established": now established, section 3.**
7. **What the dispatch does not say:** `ForagerDatabase` cannot move without its **8 DAOs** (section 4.2), and moving the
   entities breaks **5 smart casts** in two `:app` repositories (section 4.4). (run)

## 3. The target question: can Room's `jvm`-target code serve the Android app? **Yes.**

Answered by a throwaway experiment, branch **`shared-database-probe`, commit `fb3ed105e`** (cut from `3d763ef31`, never to
merge). What it does: `git mv` of the 21 files (section 4.1) to `shared/…/data/local/`, package unchanged; Room's runtime in
`:shared`'s `commonMain` and Room's compiler on KSP for the `jvm` target only; `create` and `openForRestore` moved to `:app`;
the five smart casts fixed. Full list in the commit message. Four independent results:

### 3.1 The generated source is the same text

Room 3.0.3's KSP for `:shared`'s `jvm` target (`:shared:kspKotlinJvm`) and for `:app`'s Android debug variant
(`:app:kspDebugKotlin` in a worktree at `3d763ef31`) were run and their output diffed file by file: **all 9 generated files
(`ForagerDatabase_Impl.kt` and the 8 `*Dao_Impl.kt`) are identical** (`diff` empty). The `jvm` run adds one file, the
`actual object ForagerDatabaseConstructor` that `@ConstructedBy` asks for. (run)

### 3.2 The compiled bytecode is the same, apart from Compose's `$stable`

`:shared`'s `jvm` classes (compiled against `room3-runtime`'s `jvm` artifact) against `:app`'s classes at `3d763ef31`
(compiled against its Android artifact): of the **203 class files** in `data/local` present in both, `javap -c -p -s
-constants` with constant-pool indexes and bytecode offsets stripped differs in **nothing but the `$stable` field and its
static initialiser** (and, in `ForagerDatabase_Impl`, its read of the parent's `$stable`). Not compared:
`ForagerDatabase$Companion`, which lost `create` and `openForRestore` by design. So every call the generated code makes into
Room (`RoomDatabase`, `RoomOpenDelegate`, `DBUtil`, `SQLiteStatement`, the `Flow` helpers) has the same owner, name and
descriptor in both artifacts, or the bytecode would differ. (run) One limit: the filter that drops the `$stable` lines also
drops any differing line that is only `return`, `iconst_N`, `bipush N` or `sipush N`; none was looked for beyond that. (read)

### 3.3 The app resolves only the Android artifact

`:app:dependencies --configuration releaseRuntimeClasspath`, probe against base: **the same resolved module set**; the only
lines that differ are tree-shape markers (`(*)`, `->`) and `room3-runtime` appearing once more under `project :shared`.
`room3-runtime` resolves to `room3-runtime-android` for `:app`; **`room3-runtime-jvm` is not on the APK's classpath.** So the
classes `:shared` compiled against the `jvm` artifact run against the Android one, which section 3.2 shows has the same
signatures. (run) `room3-runtime-jvm` is only `:shared`'s own compile classpath.

### 3.4 It runs: tests, the APK, CI

- **Locally (CPU):** `:app:assembleDebug :app:testDebugUnitTest --tests '*data.local.*' --tests '*data.backup.*' --tests
  '*ForagerDatabase*'` at `fb3ed105e`: **148 tests in 26 classes, 0 failures**, fresh XML. These are the Robolectric tests
  that open `ForagerDatabase` through the Android runtime and `AndroidSQLiteDriver`: `SchemaMigrationTest` (4→24 with Room 3's
  `MigrationTestHelper`), the twelve legacy migration tests, `ForagerDatabaseDestructiveFallbackTest`, `JournalBackupTest`,
  `OlderBackupRestoreTo24Test`, `BackupCrossBuildTest`, `FungiIndexShippedAssetTest` (`createFromAsset`, which stays in `:app`).
  The legacy test `@Database` fixtures (`kspTest` in `:app`) compile against entities that now live in `:shared`. (run)
- **The debug APK** (local, `fb3ed105e`): **84,603,132 bytes, 27 `classes*.dex`**; the CI baseline's `app-debug-apk`
  (47055022653) is also 84,603,132 bytes and 27 dex files. `ForagerDatabase`, `ForagerDatabase_Impl`, `MigrationsKt` and
  `TrackEntity` leave `classes19.dex` and join `classes2.dex`, the dex that holds `:shared`'s `CivilTwilight`;
  `ForagerDatabaseBuildersKt` is in `classes19.dex`; `FungiIndexDatabase_Impl` stays in `:app`'s. (run, `dexdump`)
- **`24.json` is reproduced byte for byte by `:shared`'s KSP:** with the committed file moved aside, `:shared:kspKotlinJvm
  --rerun` wrote it again to `app/schemas/…/24.json`: 43,099 bytes, `cmp` equal, sha256
  `cc77e08156b4fe00e3e79bb4830f6fafee8e536695a2df4ff7d9a3e00dac9ba6` both; `git status app/schemas` clean. The 20 other schema
  files were not touched (`sha256sum -c`). (run)
- **CI on the probe: run 47098846961 at `fb3ed105e`, success on every job on attempt 2.** (read)
  - Attempt 1: "Release compiles and packages" (144226960098) failed on the known outside failure, "Plugin [id:
    'org.jetbrains.kotlin.android', version: '2.4.21', apply: false] was not found"; "Build, test, publish APK"
    (144226960547) built the APK and printed both "Verified" lines, then its test tasks failed to start on a Maven Central
    **429** downloading Robolectric's `nativeruntime-dist-compat-1.0.18.jar` (no test ran). Every other job green, including
    "The app builds and its tests pass with the Street map deleted" (144226960670): **1156 suites, 7652 tests, 0 failures,
    0 errors, 24 skipped**, the same as the baseline's job 144076121768. Failed jobs re-run once.
  - Attempt 2: release compile 144243368129 success; "Build, test, publish APK" 144243368635 success; lint, Street map
    (144243445639), cutter, map style and Worker success; no-debug-sources skipped, as on any branch. **No `e:` line.**
  - From its `unit-test-report` artifact against the baseline's (47055022653): `testDebugUnitTest` **7658 tests, 0
    failures, 0 errors, 24 skipped** in 1156 files, `testDebugUnitTestOlderSdks` **24/0/0/0** in 6, both equal to the
    baseline; the sorted (task, class, name, outcome) lists, **7682 rows each, are equal** row for row.
  - "Verified: no test-only class or manifest entry in app-debug.apk." and "Verified: credits/software.json covers all
    **198** modules on releaseRuntimeClasspath, and reproduces all 2 NOTICE files they carry." (both, as at the baseline).
  - CI's `app-debug-apk`: 84,603,132 bytes, as the baseline's.
  - What this does not show: a control. A green list equal to the baseline's says the move broke nothing the tests see;
    it does not show the tests can see the move. The migration tests' power to fail on a schema change was shown on Room 3
    (`room3-revert`, 24 named reds, Room 3 report item 5); not repeated on the probe.

So **an Android target is not needed** for Room's sake. Section 5 prices it anyway, as shape C.

## 4. What moves, and what it depends on

### 4.1 The files (21, 3,189 lines), from `data/local/` to `shared/…/data/local/`, package unchanged

| file | lines | declares | depends on outside Room and Kotlin |
| --- | --- | --- | --- |
| `ForagerDatabase.kt` | 294 | the `@Database`, 8 DAO accessors, companion (`create`, `openForRestore`, `DATABASE_NAME`, `ALL_MIGRATIONS`, `SCHEMA_VERSION`) | `android.content.Context`, `AndroidSQLiteDriver`, `BuildConfig` (`:3`, `:7`, `:8`), all in `create`/`openForRestore` |
| `Migrations.kt` | 1,267 | 19 migrations | `androidx.sqlite.SQLiteConnection`, `execSQL` (common) |
| `MigrationRouteTrips.kt` | 85 | 2 migrations | the same |
| 10 entity files | 777 | the 18 entities | `CachedSearchEntity.kt:5-6` imports `domain.model.Region`, `TaxonFilter`, used only by `cachedSearchKey` (`:79-85`) |
| 8 DAO files | 766 | 8 DAOs; also `PlannedTripRows` (`PlannedTripRouteDao.kt:91`), `EntryReferenceCountRow`, `OfflineRegionReferenceCountRow` | `kotlinx.coroutines.flow.Flow` (`CartographyEntryDao.kt:8`) |

(read: `wc -l`, `grep`). Every other import in these files is `androidx.room3.*`. Domain and UI names appear only in KDoc.

### 4.2 DAOs: all 8 move; the repositories stay

- **The DAOs must move with `ForagerDatabase`.** Its abstract accessors (`ForagerDatabase.kt:224-238`) return the DAO types, and
  the `ForagerDatabase_Impl` Room generates constructs each `*Dao_Impl`, so the KSP run that processes `@Database` must see
  the DAOs' sources (inferred from Room's code generation; the generated `ForagerDatabase_Impl.kt` names every `*Dao_Impl`,
  read). Leaving them in `:app` would mean removing the accessors, which every repository uses through `AppContainer`.
- What it gives the iOS app: the same SQL in every `@Query` (the DAOs are common code; every DAO function is `suspend` or
  returns `Flow`, Room 3 report section 3 item 4).
- **What stays in `:app`:** the 11 `data/repository/Room*Repository` files and `RoomOfflineRegionDayIndex`, `RoomJournalBackup`,
  `RoomOfflineRegionIdReplacer`, `AppContainer`, `CachedSearchPayload.kt` (kotlinx-serialization DTOs, not an entity),
  `cachedSearchKey` (needs `Region` and `TaxonFilter`), the whole `fungiindex/` database (`createFromAsset` and an APK asset;
  not in the dispatch). (read)

### 4.3 What has to change in `ForagerDatabase.kt`

- `create` and `openForRestore` use `Context`, `BuildConfig.DEBUG` and `AndroidSQLiteDriver`, none of which common code
  has. In the probe they became **extensions on the companion in a new `:app` file, `data/local/ForagerDatabaseBuilders.kt`,
  bodies unchanged**, so every call site still reads `ForagerDatabase.create(...)`; the 2 main callers and 1 test file outside
  the package gain one import each (`AppContainer.kt`, `data/backup/RoomJournalBackup.kt`, test
  `data/backup/JournalBackupTestSupport.kt`). (run)
- `@ConstructedBy(ForagerDatabaseConstructor::class)` and an `expect object ForagerDatabaseConstructor`, which Room requires on
  a non-Android target (the probe's comment, Forager-iOS e7e83eb). Kotlin warns that `expect`/`actual` classes are Beta (2
  `w:` lines; `-Xexpect-actual-classes` silences them). (run)
- `internal val ALL_MIGRATIONS` becomes public: `internal` does not cross modules, and 13 test files and the builders in `:app`
  read it. (read, `ForagerDatabase.kt:284`; run)
- The class KDoc links `[create]` and `[BuildConfig.DEBUG]`, which no longer resolve from `:shared`. A KDoc edit, not a code
  one. (read)

### 4.4 What has to change in `:app` besides

- **5 smart casts no longer compile** ("Smart cast … is impossible, because '…' is a public API property declared in different
  module"): `data/repository/RoomMushroomLogRepository.kt:325` (`lat`, `lng`), `:382` (`sporePrintColorKind`),
  `data/repository/RoomSearchCacheRepository.kt:135` (`filterIconicTaxonName`), `:140` (`filterTaxonId`). The probe used a
  `let` chain and `!!` after the null check; a real build would use local `val`s. Behaviour the same: each read is already
  guarded. (run)
- `cachedSearchKey` and its KDoc to a new `:app` file, `data/local/CachedSearchKey.kt`, unchanged. (run)
- No test changes beyond the one import. No test moves (the `:shared` rule, `shared/build.gradle.kts:14-15`). (run)

## 5. The shapes, with their costs

Shared by every shape: the 21 files' `git mv`; the `:app` edits of section 4.4; Room's runtime as a `commonMain` dependency
of `:shared`; CI's test list unchanged (tests stay in `:app`).

**Shape A: entities and migrations only; `ForagerDatabase` and the DAOs stay in `:app`.** `:shared` gets
`room3-runtime` (for the annotations and `Migration`) and no KSP; `:app`'s KSP keeps generating everything and keeps writing
`app/schemas/`.
- Build cost: one dependency line in `shared/build.gradle.kts`. No KSP, no `expect` object, no builders moved.
- Cost to the aim: **the iOS app must declare its own `@Database`** with the same 18-entity list and `version = 24`, and its
  own DAOs. The schema is then defined in two places; a version bump on one side and not the other is the CLAUDE.md
  schema-version collision in a new form. It does not meet "one source … and `ForagerDatabase`".
- Unproven: that `:app`'s KSP, reading the entities from `:shared`'s class files rather than sources, writes `24.json`
  byte-equal (column order comes from class metadata then). Not probed. (could not determine)

**Shape B: everything in section 4.1 in `:shared`'s `commonMain`, KSP on `:shared`, no Android target (the probe).**
- Build cost, `shared/build.gradle.kts` only: the KSP plugin (no version; the root has it, `build.gradle.kts`
  `alias(libs.plugins.ksp) apply false`), `implementation(libs.androidx.room.runtime)` in `commonMain` (and, if wanted,
  `kotlinx-coroutines-core` named rather than taken through Room), `kspJvm` plus **`kspIosArm64` and `kspIosSimulatorArm64`**
  with `room3-compiler`, and `room.schemaLocation` pointed at `app/schemas` so the one existing copy stays the one copy. Plus
  `/shared/build` in `.gitignore`, which it is not today (the probe's first `git add` picked up 200 class files; caught before
  any commit). 12 to 20 lines.
- Source cost: section 4.3 and 4.4: 2 new `:app` files, 3 imports, 5 smart casts, `ALL_MIGRATIONS` public.
- Shown by the probe: section 3. The iOS KSP lines are **not** shown (they cannot run on Linux): iosSimulatorArm64 by
  Forager-iOS B2; iosArm64 nowhere. With Room in `commonMain`, the iOS repository's build of `:shared` will run Room's KSP and,
  with the same `room.schemaLocation`, write `app/schemas/…/24.json` in its checkout; B2 found it byte-equal for
  iosSimulatorArm64. (read / inferred)
- `$stable`: section 7.

**Shape C: as B, with an Android target in `:shared`.** AGP's Kotlin Multiplatform library plugin
(`com.android.kotlin.multiplatform.library`, AGP 9.3.1) in `:shared`; the root build puts it on the classpath; a namespace,
`compileSdk` and `minSdk`; `kspAndroid`; `:app` then takes `:shared`'s Android variant, so the four files already shared are
compiled differently for Android too.
- What it would buy: `create`/`openForRestore` could sit in `androidMain` beside the class, except that `create`'s default
  `isDebug = BuildConfig.DEBUG` is `:app`'s `BuildConfig`, so it still needs a change. The bytecode would be what section 3.2
  shows the `jvm` target already gives.
- Cost: an Android SDK to build `:shared` (its comment at `shared/build.gradle.kts:7` says nothing there needs one); a second
  Android Gradle plugin in the build; how that plugin sits with `android.builtInKotlin=false` (`gradle.properties`) and KSP
  is unknown. Not probed: section 3 answered the question it would have answered. (inferred)

## 6. How `app/schemas/` stays reproduced

- In shape B (and C), `:shared`'s KSP writes the export: `ksp { arg("room.schemaLocation", rootProject.file("app/schemas").path) }`
  keeps the directory and the file name (`com.zynergylabs.forager.app.data.local.ForagerDatabase/24.json`, the class's own name,
  unchanged). Shown byte-equal (section 3.4).
- `:app`'s own `room.schemaLocation` (`app/build.gradle.kts:538`) stays for `FungiIndexDatabase` (`exportSchema = false`,
  `fungiindex/FungiIndexDatabase.kt:37`, so it writes nothing) and the test databases (also `false`).
- The migration tests read the 21 files from `app/schemas/` as today (`SchemaAssets`), so none moves. (run: the 148 tests)
- The alternative, moving `app/schemas/` to `shared/schemas/`, is 21 file renames and a test-asset path change for no gain
  here; not recommended.
- **Collision note:** the next schema version is now claimed in `:shared`'s source, not `:app`'s; the CLAUDE.md check ("checked
  unclaimed on every remote ref") applies across both repositories' branches that build `:shared`. (inferred)

## 7. The `$stable` effect

The Compose compiler plugin runs on `:app`, not on `:shared`. Every class Compose compiled in `data/local` carries a
`public static final int $stable`; after the move, **36 classes lose it**: the 18 entities, `ForagerDatabase`, the 8 DAO
classes and their `_Impl`s that had one, `PlannedTripRows`, `EntryReferenceCountRow`, `OfflineRegionReferenceCountRow` (the
list from `dexdump` of both APKs; the five that keep it are the `CachedSearchPayload` DTOs, which stay). (run)

**Does any composable hold one?** No file under `ui/` imports `data.local`; the only `ui/` mentions are KDoc,
`ui/log/CartographyEntryOpening.kt:99` and `ui/log/CartographyEntryEditScreen.kt:461`. Every `data.local` importer is
`AppContainer.kt`, `data/backup` (1), `data/repository` (11) and two `map/` repositories. Entities reach screens only as domain
models built by the repositories. So the lost fields change no recomposition. (read: `grep`) No stability configuration file
is needed.

## 8. Recommendation

**Shape B, as the probe built it**, with these differences for the real change: KDoc kept on the two builders and the
dangling links rewritten, local `val`s instead of `!!` for the smart casts, the iOS KSP configurations declared, `/shared/build`
ignored, and `-Xexpect-actual-classes` set. Reasons: it is the only shape that meets "one source … and `ForagerDatabase`"; the
target question is answered without an Android target (generated source identical, bytecode identical apart from `$stable`,
only the Android artifact on the APK classpath, the database tests and CI green, `24.json` byte-equal); and it keeps `:shared`
free of the Android SDK. Shape A is cheaper and leaves the schema defined twice. Shape C adds a second Android plugin for no
difference the probe could find.

What the owner decides: the shape; whether `shared/build.gradle.kts` takes Room and KSP (the build change); the schema export
staying in `app/schemas/`.

## 9. Disclosures

### Confirmed versus inferred
Confirmed by a run: the generated-source equality (9 of 9 files), the bytecode equality (203 classes, `$stable` aside), the
resolved module set, the 148 local database tests, the APK's dex layout and size, `24.json` byte-equal, the 5 smart-cast
errors, the 36 lost `$stable` fields; CI run 47098846961 (7682 test rows equal to the baseline's, both "Verified", every job green on attempt 2). Confirmed by reading: the file list and dependencies,
the callers, that no composable holds a database type. Inferred: that the DAOs must move (from how Room generates
`ForagerDatabase_Impl`); shape C's costs; that iOS's KSP writes the same `24.json` for iosArm64.

### Could not determine
Anything on a phone. Whether the probe's tests could fail on a moved-schema mistake (no control was planted on the probe). The iOS half: iosArm64 at all, and whether `:shared` with Room still builds in the iOS repository's
workflow as it stands (its `kspIos*` lines are not in the probe). Shape A's `24.json` (KSP over class files). Whether the
`$stable` filter in section 3.2 hid a difference in a `return`/`iconst`/`bipush`/`sipush`-only line.

### Premises that were wrong
"The 18 entities, the 21 migrations and `ForagerDatabase` (and what Room needs to generate it)": what Room needs includes
all 8 DAOs and three DAO-file row classes. "Android behaviour and schema unchanged" holds, but not "no `:app` source change":
the move itself breaks 5 smart casts and needs 2 new files and 3 imports. The probe B/B2 result covers the schema only, not
the DAOs. None changes the answer to the target question.

### Decided beyond scope
Running the probe's DAOs and builders, not only the schema. The bytecode comparison against a worktree build of
`3d763ef31` (CPU, this machine; the coder profile says CI only for the app, the session's instructions allow CPU builds). Local
Gradle for the schema check, the dex reading and the 148 tests; CI on the probe for the full counts. Rerunning the probe
CI's two failed jobs once, after the known "Plugin … was not found" failure and a Maven Central 429, both outside.

---

# Step 2: building shape B, mechanism prediction (written before any build change)

The owner, verbatim (RECORD -2248 on `records-after-173`, read at `673a35efd`): the database, **"Shape B (Recommended)"**:
"`ForagerDatabase`, the 18 entities, the 8 DAOs and both migration files in `:shared`'s `commonMain`; Room and KSP in
`:shared`; the schema export staying in `app/schemas`; the `:app` edits the report names" (rejected: "Shape A", "Shape C").
The planner's dispatch adds the five differences from the probe named in section 8. Base: `origin/pre-main` is still
`3d763ef31` after `git fetch`, so nothing is merged in first. `shared-leaves` (also changing `shared/build.gradle.kts`) is
not touched; RECORD -2248 says whichever merges second merges `pre-main` in first and reruns its evidence.

## What will change

- `git mv` of the 21 files of section 4.1 to `shared/…/data/local/`, package unchanged; the only edits inside them:
  `CachedSearchEntity.kt` loses its two domain imports and `cachedSearchKey` (to `app/…/data/local/CachedSearchKey.kt`,
  unchanged); `ForagerDatabase.kt` loses `create`, `openForRestore` and three imports, gains `@ConstructedBy` and the
  `expect object`, `ALL_MIGRATIONS` loses `internal`, and the class KDoc's links to `[create]` and `[BuildConfig.DEBUG]`
  become plain code text naming where they now are.
- `app/…/data/local/ForagerDatabaseBuilders.kt`: the two builders as companion extensions, **bodies and KDoc unchanged**.
- Imports of `create`/`openForRestore` in `AppContainer.kt`, `data/backup/RoomJournalBackup.kt`, test
  `data/backup/JournalBackupTestSupport.kt`.
- The five smart casts with local `val`s (no `!!`).
- `shared/build.gradle.kts`: KSP plugin; `implementation(libs.androidx.room.runtime)` in `commonMain`; `kspJvm`,
  `kspIosArm64`, `kspIosSimulatorArm64` on `libs.androidx.room.compiler`; `room.schemaLocation` = `app/schemas`;
  `-Xexpect-actual-classes`. `.gitignore`: `/shared/build`.

## Predictions, one per check

1. **Compile:** no `e:` line locally or on CI. The two "expect/actual classes are Beta" `w:` lines of the probe are gone;
   the 21 "parameter … named 'connection'" `w:` lines remain (they were there before the move). New: `:shared`'s common
   metadata compile (`compileCommonMainKotlinMetadata`), which CI does not run, succeeds locally, because nothing moved
   calls a JVM-only API (the moved files import only `androidx.room3`, `androidx.sqlite` and `kotlinx.coroutines.flow`).
2. **Generated sources:** the 9 files from `:shared:kspKotlinJvm` equal `:app:kspDebugKotlin`'s at `3d763ef31` (`diff`
   empty), plus `ForagerDatabaseConstructor.kt`.
3. **Bytecode:** the 203 class files common to both compare equal apart from `$stable`, as in the probe; the companion
   differs by losing the builders.
4. **Resolved modules:** `:app`'s `releaseRuntimeClasspath` resolves the same module set as at `3d763ef31`; no
   `room3-runtime-jvm`.
5. **`app/schemas/`:** with `24.json` moved aside, `:shared:kspKotlinJvm --rerun` writes it byte-equal (43,099 bytes,
   sha256 `cc77e08156b4fe00e3e79bb4830f6fafee8e536695a2df4ff7d9a3e00dac9ba6`); the other 20 files unchanged
   (`sha256sum -c`); `git status app/schemas` clean.
6. **Tests (CI):** `testDebugUnitTest` 7658 tests, 0 failures, 0 errors, 24 skipped; `testDebugUnitTestOlderSdks` 24/0;
   the 7682 (task, class, name, outcome) rows equal the baseline 47055022653's; Street-map job 7652/0/24. Mechanism: the
   tests are unchanged but for one import, and the classes they reach are the same bytecode.
7. **Dex:** debug APK 27 `classes*.dex`, size 84,603,132 bytes as the baseline's; `ForagerDatabase`,
   `ForagerDatabase_Impl`, `MigrationsKt`, the entities and DAOs in the dex holding `:shared`'s `CivilTwilight`;
   `ForagerDatabaseBuildersKt` and `FungiIndexDatabase_Impl` in `:app`'s.
8. **Verifiers:** "Verified: no test-only class …" and "Verified: credits/software.json covers all 198 modules …, and
   reproduces all 2 NOTICE files" (module set unchanged, item 4). Lint green.
9. **`$stable`:** the same 36 classes lose it as in section 7; the five `CachedSearchPayload` classes keep it; no file
   under `ui/` imports `data.local`.
10. **Planted control** on `shared-database-revert`, cut from the build commit, never merged: in `MIGRATION_23_24`
    (now `shared/…/data/local/MigrationRouteTrips.kt`) `linkedTripId TEXT` becomes `linkedTripId INTEGER`, one column, the
    plant Room 3's control used (`room3-revert` 1233a7a8f), so that its CI run 47009598124 names the expected reds. The
    migration still runs (an `ALTER TABLE` and an index on it succeed); only Room's schema validation, now in
    `:shared`-generated code, can catch it. **Predicted reds, 24, each "Migration didn't properly handle:
    planned_trip_route_stops"** (`IllegalStateException`, or inside the backup's `BackupException: restore failed`), no `e:`:
    - `SchemaMigrationTest`: "23 to 24 - route stops gain two null link columns with indexes, every value carried"; "4 to 24
      - the full chain, validated against 24_json, every seeded value survives".
    - `RouteStopLinkMigrationTest`: "routes and stops saved at 23, on a database that came from 22, every one survives 23
      to 24 with no link"; "a stop saved from now on keeps its link, and deleting the waypoint or trip clears it while the
      stop stays".
    - `PlannedTripRouteMigrationTest`: "after the migration an undated trip with a route saves and reads back as the same
      value"; "three trips in a real version 22 database keep every field, their dates included, after the migration".
    - `OlderBackupRestoreTo24Test`: "a backup made at schema 23, routes included, restores into 24 with every record
      surviving and no link"; "a backup made at schema 22 restores into 24 through openForRestore with every record
      surviving".
    - `JournalBackupTest`: "a backup from schema 16 restores through the registered migration, gaining an empty path
      table"; "a backup from schema 15 restores through the registered migration, on a scratch copy"; "an older backup's
      migration runs on a scratch copy and never on the live database".
    - `CartographyEntryShownOnMapMigrationTest`: "after 15 to 16, setShownOnMap sets that column alone, and a save carries
      it"; "every entry survives 15 to 16 with every field and decision, and reads shownOnMap false".
    - One each: `CartographyEntryMigrationTest` "a pre-existing mushroom log entry survives the 10 to 11 migration intact,
      and every new cartography_entry table round-trips through the real repository"; `DayScopedIndexMigrationTest`
      "pre-existing rows in all four indexed tables survive the 9 to 10 migration, and the new day-scoped queries find
      them"; `LogPhotoMigrationTest` "an existing entry-photo relationship survives as a cross-reference, and a new photo
      can be shared between two entries"; `MushroomLogDraftMigrationTest` "a pre-existing entry survives the 8 to 9
      migration intact and is marked committed, never draft"; `MushroomLogEntryMigrationTest` "a pre-existing entry keeps
      its coordinates, and a new entry saved with no location round-trips as null"; `MushroomLogMigrationTest` "planned
      trips and cached searches survive the 3 to 4 migration intact, and the new tables are usable";
      `OfflineRegionMigrationTest` "planned trips and mushroom log entries survive the 5 to 6 migration intact,
      offlineRegionId is null for the pre-existing entry, and offline_regions is usable";
      `TrackOriginWaypointMigrationTest` "pre-existing tracks and waypoints survive the 12 to 13 migration with null links,
      and the new columns round-trip"; `TrackPointSpeedMigrationTest` "a pre-existing point survives 14 to 15 with no
      speed, and points with and without speed round-trip"; `TrackWaypointMigrationTest` "planned trips and mushroom log
      entries survive the 4 to 5 migration intact, and the new tables are usable"; `WaypointDesignationMigrationTest` "a
      pre-existing linked waypoint survives 13 to 14 with no designation, and designated waypoints round-trip".
    - Counts: `testDebugUnitTest` 7658 tests, 24 failures, 24 skipped; OlderSdks 24/0; Street-map job 24 failures. Also
      predicted on the control: `24.json` written by its KSP differs from the committed file (the plant changes no entity,
      so **not** predicted: it stays byte-equal, because the export comes from the entities, not the migrations).
11. **iOS KSP:** Forager's build runs on Linux. Prediction: `kspIosArm64`/`kspIosSimulatorArm64` exist as configurations
    (the dependency lines are accepted), but the iOS compile and KSP tasks cannot run here: Kotlin/Native's Apple targets
    need a macOS host, and Gradle reports them as disabled or skipped. So Forager cannot show it; what Forager-iOS must
    show is in step 3.

**Correction to item 10, before any run:** its last sentence is garbled. The prediction is that the control's `24.json`
**stays byte-equal** (the export comes from the entities, which the plant does not touch); nothing about it is predicted to
differ.

---

# Step 3: the build, and the evidence

Commits on `shared-database`: `237f5d7e1` (the prediction), `e6ee68c3e` (a correction to its item 10, before any build),
**`7f5e50e50` (the build)**. Control: `shared-database-revert` at **`a71e42e7d`**, cut from `7f5e50e50`, never to merge;
`shared-database`'s `MigrationRouteTrips.kt` still reads `` `linkedTripId` TEXT `` (`grep`). `origin/pre-main` did not move
(`3d763ef31`), so nothing was merged in.

## CI

| run | commit | result |
| --- | --- | --- |
| 47055022653 (pre-main push, baseline) | `3d763ef31` | all jobs success |
| 47111050380 attempt 1 | `7f5e50e50` | every job green except "Build, test, publish APK" (144269633390): APK built, both "Verified", then its test tasks could not start on a Maven Central **429** for Robolectric's `nativeruntime-dist-compat-1.0.18.jar` (outside; no test ran). Street-map job 144269633145: 1156 suites, 7652 tests, 0 failures, 24 skipped. |
| 47111050380 attempt 2 (failed jobs re-run) | `7f5e50e50` | **success, every job**: build 144280873543, Street map 144280876112, lint 144280876833, release compile 144280966102, cutter, map style, Worker; no-debug-sources skipped as on any branch |
| 47111058724 attempt 1 (control) | `a71e42e7d` | build job 144269665420: outside "Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21', apply: false] was not found"; Street-map job 144269665122: the 429 above. No test ran. |
| 47111058724 attempt 2 (control, failed jobs re-run) | `a71e42e7d` | build job 144281168163: the plugin failure again (outside; not re-run a third time); **Street-map job 144281168564 ran the tests: "7628 tests completed, 24 failed, 24 skipped"**; lint, release compile and the rest green |

No `e:` line in any of these logs (`grep -cE '^.{29}e: '` = 0 on each job read).

## Results against the predictions

1. **Compile: met, with one difference.** No `e:` line. The two Beta `w:` lines are gone. The 21 "named 'connection'" `w:` lines
   remain, and appear twice (42) because `:shared:compileCommonMainKotlinMetadata` now compiles the files too. **The common
   metadata compile succeeds locally** (task ran, exit 0): nothing moved calls a JVM-only API.
2. **Generated sources: met.** `:shared:kspKotlinJvm` at `7f5e50e50` against `:app:kspDebugKotlin` in a worktree at `3d763ef31`:
   all 9 files `diff`-equal; plus `ForagerDatabaseConstructor.kt`.
3. **Bytecode: met.** 203 class files common to both; normalised `javap -c -p -s -constants` differs in nothing beyond `$stable`
   (0 classes). Only at base: the 8 `CachedSearchPayload`/`cachedSearchKey` classes that stay in `:app` (`CachedSearchEntityKt`
   is now `CachedSearchKeyKt`); only in `:shared`: `ForagerDatabaseConstructor`. The companion not compared (builders moved).
4. **Resolved modules: met.** `:app:dependencies --configuration releaseRuntimeClasspath`: the same 199 (group, name, version)
   triples as at `3d763ef31`; no `room3-runtime-jvm` (0 matches). (`room3-common-jvm` is on both: Room's annotations, already
   there at the base.)
5. **`app/schemas/`: met.** `24.json` moved aside, `:shared:kspKotlinJvm --rerun` wrote it: `cmp` equal, 43,099 bytes, sha256
   `cc77e08156b4fe00e3e79bb4830f6fafee8e536695a2df4ff7d9a3e00dac9ba6`; the 21 files pass `sha256sum -c` against the list taken
   before; `git status app/schemas` empty. Also met on the control (its KSP ran, `git status app/schemas` empty there too).
6. **Tests: met.** CI 47111050380 attempt 2, `unit-test-report`: `testDebugUnitTest` 1156 files, **7658 tests, 0 failures,
   0 errors, 24 skipped**; `testDebugUnitTestOlderSdks` 6 files, **24/0/0/0**; the sorted (task, class, name, outcome) lists,
   **7682 rows, equal to the baseline's** row for row. Street map 7652/0/24 (both attempts), as the baseline. Locally, the 148
   database, backup and fungi tests: 0 failures, fresh XML.
7. **Dex: met, with a size note.** CI's `app-debug-apk` (47111050380): **84,603,132 bytes, 27 `classes*.dex`**, as the
   baseline's. `ForagerDatabase`, `ForagerDatabase_Impl`, `TrackEntity` in `classes2.dex` with `CivilTwilight`
   (`ForagerDatabaseConstructor`, `MigrationsKt`, `MigrationRouteTripsKt`, `TrackDao_Impl` there too, in the local APK);
   `ForagerDatabaseBuildersKt` and `CachedSearchKeyKt` in `classes19.dex`, `FungiIndexDatabase_Impl` in `classes11.dex`, both
   `:app`'s. (`dexdump`.) The local debug APK was 84,603,128 bytes, 4 less than CI's; not looked into (local and CI builds
   differ in build identity), and CI's is the one predicted.
8. **Verifiers: met.** "Verified: no test-only class or manifest entry in app-debug.apk." and "Verified: credits/software.json
   covers all 198 modules on releaseRuntimeClasspath, and reproduces all 2 NOTICE files they carry." (both attempts). Lint green.
9. **`$stable`: met.** The CI APK's `data/local` classes with `$stable`, against the baseline's: the same 36 lost as listed in
   section 7, the five `CachedSearchPayload` classes keep it. `grep -rl "import com.zynergylabs.forager.app.data.local\."
   app/src/main/java/.../ui` finds 0 files, so no composable holds one.
10. **Control: met, 24 of 24, nothing else.** Locally (a worktree at `a71e42e7d`, compile log read first, 0 `e:` lines, fresh
    build): 148 tests, **24 failed, exactly the 24 named in item 10**, every one with "Migration didn't properly handle:
    planned_trip_route_stops" (19 `IllegalStateException`, 5 `BackupException: restore failed: …`). CI 47111058724 attempt 2,
    Street-map job: "7628 tests completed, 24 failed, 24 skipped"; its 24 "> … FAILED" lines are the same 24 (class and name),
    the exceptions at `RoomConnectionManager.kt:231` (19) and `RoomJournalBackup.kt:606` (5). Not obtained: the control's
    main build job counts (the outside plugin failure on both attempts). `24.json` stayed byte-equal on the control, as
    corrected before the run.
11. **iOS KSP: prediction wrong.** `kspKotlinIosArm64`, `kspKotlinIosSimulatorArm64`, `compileKotlinIosArm64` and
    `compileKotlinIosSimulatorArm64` **all ran on this Linux machine** (Kotlin 2.4.21 compiles Apple-target klibs off a Mac;
    Gradle downloaded the Kotlin/Native distribution); only the simulator **tests** are disabled ("simulator tests require
    macOS"). Each iOS KSP run generated the same 10 files as the `jvm` run, differing only in the JVM-only
    `@javax.annotation.processing.Generated` line the `jvm` output carries; and each wrote `24.json` **byte-equal** (`--rerun`
    with the file moved aside, `cmp`). Nothing of this is in Forager's CI (which compiles the `jvm` target only).
    **What Forager-iOS must show** at the pin: its own build of `:shared` linking a framework for `iosArm64` and
    `iosSimulatorArm64` with Room and its bundled driver; on the simulator, the database opened from the shared
    `ForagerDatabase` with the identity hash `e8c001f1a8a70ffbc9b34c7818d045c5` and the 21 migrations validated (as probe B2
    did with copies); and on a device, an `iosArm64` build opening it. A klib that compiles is not a framework that links or
    runs.

## The pin

**`7f5e50e507303be1b719af4f780e5f2da28183f7`** (the build commit CI 47111050380 ran on); `git rev-parse 7f5e50e50:shared` =
**`c0d9f2cdc15df0e0c5895a0089aacbf5e6d67d87`**. Later report commits on this branch do not change `shared/`.

## Merge order (RECORD -2248)

`shared-leaves` also changes `shared/build.gradle.kts`. Whichever merges second merges `pre-main` in first and reruns its
evidence; this branch has not been merged anywhere.

## The four disclosures

### Confirmed versus inferred
Confirmed by a run: every result above, items 1 to 11. Confirmed by reading: the 36 `$stable` classes' readers (none in
`ui/`). Inferred: that the 4-byte local APK difference is build identity, not code (not checked); that what holds on Robolectric
holds on a phone.

### Could not determine
Anything on a phone (the S22 checks the Room 3 work listed are still owed before `pre-main` reaches `main`, RECORD -2243).
The control's main CI job counts (outside failure twice). iOS linking and running (item 11, Forager-iOS's part).

### Premises that were wrong
My prediction 11: Apple-target KSP and klib compiles do run on Linux. My prediction 10 as first written was garbled; corrected
before the run (`e6ee68c3e`). The dispatch's "Forager has no Mac" is true but does not stop the iOS KSP: it stops only
linking and simulator tests.

### Decided beyond scope
Running the common metadata compile and the iOS KSP and klib compiles locally (CPU). Using Room 3's own control plant
(`room3-revert`) again so the expected reds were already named by a run. Running the control locally beside CI. Re-running each
CI run's failed jobs once after outside failures, and not a third time for the control's build job. The comment block added
to `shared/build.gradle.kts` and the KDoc of `ALL_MIGRATIONS` updated for "public". Committing with the hazel-ct clone's
identity (this clone had none) and the dispatch's trailer.

---

# Step 4: S1 and S2 from the review (prediction for the CI checks, written before those runs)

The owner, verbatim (RECORD -2250 on `records-after-173`, read at `4f4515c46`): **"Fix S1 and S2, then PR and merge
(Recommended)"**: "the schema exported from `kspJvm` only; a CI step failing if `app/schemas` changes; then a PR into
`pre-main`, merged when green" (rejected: "PR and merge now", "Fix S1 only"). Review: `docs/audits/2026-12-03-shared-database-review.md`
(427aac862). `origin/pre-main` still `3d763ef31`.

**Order, stated plainly:** S1's local runs (the race reproduced on `427aac862`, then the fix's 20 runs) were done before this
section was written; their results are in the results section below and are not predictions. What follows predicts the CI
runs only.

- **S1, the change:** `shared/build.gradle.kts`'s single `ksp { arg("room.schemaLocation", …) }` becomes a per-task option:
  `kspKotlinJvm` writes `app/schemas`, every other KSP task of `:shared` writes `shared/build/room-schemas/<task>/`.
  `shared/` changes, so there is a new pin.
- **S2, the change:** a step "Check the Room schema export is what is committed" in the existing `build` job of
  `.github/workflows/ci.yml`, after "Verify the version on the built APK" and before "Run the unit tests": `git status
  --porcelain --untracked-files=all -- app/schemas` must be empty (a modified file or an untracked one fails it).
- **Prediction, the branch's CI:** every job green, the new step printing "Verified: app/schemas/ is exactly what the build
  exported."; counts and the 7682 rows as in step 3 (nothing in `:app` or the tests changes).
- **Prediction, the control** (`shared-database-schema-check-revert`, throwaway, never merged): one schema-relevant change to
  an entity with no version bump: `WaypointEntity`'s `@Entity` gains one more index, `Index("name")`, which compiles with no
  other edit. Room's export rewrites `24.json` (new index entry and a new identity hash), so **the new step fails the build job
  with "The Room schema the build exported differs from app/schemas/ as committed:" and ` M app/schemas/…/24.json`**, and the
  unit-test step does not run in that job. The Street-map job (no such step) will run the tests, and the migration tests that
  validate against `24.json` or open a migrated database will fail there on the changed hash; their names are not predicted,
  since they are not this control's subject.

## Step 4 results

Commits on `shared-database`: `b2f7ba8ac` (the prediction above), **`57e6ae5a8` (S1 and S2)**. Control branch
`shared-database-schema-check-revert` at `2c3069c70`, cut from `57e6ae5a8`, never to merge.

### S1: the race, before and after (local, CPU, `--rerun-tasks`, `24.json` deleted before each build)

- **Control, at `427aac862` (before the fix):** `./gradlew :shared:kspKotlinJvm :shared:kspKotlinIosArm64
  :shared:kspKotlinIosSimulatorArm64 --rerun-tasks`, 16 builds: **2 failed**, each `e: [ksp]
  kotlinx.serialization.json.internal.JsonDecodingException: Expected start of the object '{', but had 'EOF' …`, once in
  `kspKotlinIosSimulatorArm64` (build 3), once in `kspKotlinJvm` (build 11). The race is the reviewer's, reproduced.
  (`24.json` was restored from a saved copy after each, and `git status app/schemas` was clean at the end.)
- **The fix (`57e6ae5a8`):** `tasks.withType<KspAATask>().configureEach { kspConfig.processorOptions.put("room.schemaLocation",
  …) }`, `app/schemas` for `kspKotlinJvm`, `shared/build/room-schemas/<task>` for every other KSP task (it overrides the
  extension's value; the first run below shows the iOS exports landing under `build/`).
- **After:** the same three tasks, 20 builds, `24.json` and `shared/build/room-schemas` deleted before each: **0 failures, no
  `JsonDecodingException` in any log, `24.json` byte-equal to the committed file in 20 of 20** (`cmp`). The two iOS tasks ran in
  every build and wrote their own `24.json` under `shared/build/room-schemas/kspKotlinIos*/`, each byte-equal to the committed
  file. `git status app/schemas` clean afterwards.
- Not shown: that the race cannot happen in some other task mix; the fix removes the shared write target, which is its cause.

### S2: the CI step

- **The branch, CI 47122542771 at `57e6ae5a8`: success on every job** (build 144310102369, Street map 144310102351, lint
  144310102160, release compile 144310101678, cutter, map style, Worker; no-debug-sources skipped as on any branch). No `e:`
  line. The new step printed **"Verified: app/schemas/ is exactly what the build exported."** Both other "Verified" lines as
  before (198 modules, 2 NOTICE files). `unit-test-report`: 7658 tests, 0 failures, 24 skipped; OlderSdks 24/0; **7682 rows
  equal to the baseline's**. Street map 1156 suites, 7652/0/24. Prediction met.
- **The control, CI 47122552389 at `2c3069c70` (`WaypointEntity` gains `Index("name")`, version still 24): refused as
  predicted.** Build job 144310131044: "Build the debug APK" success (`:shared:kspKotlinJvm` ran), then **"Check the Room schema
  export is what is committed": failure**, `##[error]The Room schema the build exported differs from app/schemas/ as
  committed:` and ` M app/schemas/com.zynergylabs.forager.app.data.local.ForagerDatabase/24.json` (`13 +++++++++++--`); "Run the
  unit tests": skipped. (The always-run summary and upload steps then failed for want of test XML, as they would after any
  earlier failure.) Locally the same KSP run rewrote `24.json` with identity hash `49c4539529b900c43e1119236f20e5ab` in place of
  `e8c001f1…` and an `index_waypoints_name` entry. The Street-map job, which has no such step, ran the tests: "7628 tests
  completed, 21 failed, 24 skipped" (not this control's subject; not predicted by name).
- What the step relies on: a fresh build in which KSP runs. CI's build and configuration caches are off (RECORD -2242), so the
  KSP task always runs there; an up-to-date or cache-restored KSP task would write nothing and the step would pass on a stale
  tree (the reviewer's S2 point). Not a gap today; it becomes one if the build cache is turned on.

### The new pin

`shared/` changed. **Pin: `57e6ae5a881fa9bb25c3ea56e388d32fa691887c`** (the commit CI 47122542771 ran on);
`git rev-parse 57e6ae5a8:shared` = **`a562112f17b7217d0236a30d7b08b23ef7b4acbb`**. The only change under `shared/` since
`7f5e50e50` is `shared/build.gradle.kts`'s schema location; the sources are the same. Forager-iOS declares its own
`shared/build.gradle.kts` (review N1), so for iOS this pin changes no file it compiles; its own Room and KSP setup needs the same
care (one target exporting, or each to its own folder).

### Disclosures for step 4

- **Confirmed versus inferred:** confirmed by runs: the race (2 of 16) and its absence (0 of 20); the branch CI and the control's
  refusal. Inferred: that the race is gone for every task mix (shown for the three-task build that raced).
- **Could not determine:** nothing new beyond step 3's list.
- **Premises that were wrong:** none in the dispatch. Mine: S1's local runs were done before I wrote the prediction section; said
  so there, and only the CI checks were predicted.
- **Decided beyond scope:** the control's choice of change (an added index, which compiles with no other edit); the step's
  place (after the APK build, before the tests) so a schema change stops the job before the tests run; using the task type
  `KspAATask` from the KSP plugin by name in the build script.
