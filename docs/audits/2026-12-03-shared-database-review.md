# Independent review: `shared-database` (3d763ef31 to 2f266ae1b)

Reviewer, not the builder. Inputs: git (`origin/shared-database`, `-revert`, `-leaves`), the code, CI logs and artifacts through
`gh api`, local CPU runs. The builder's report was read last. Marks: **(run)**, **(read)**, **(not checked)**.

## Verdict

No blocking finding. The branch does what RECORD -2248 asked ("Shape B (Recommended)"), and the claims in -2249 that I
re-derived hold. Two should-fix items (the schema export's race on a new version; nothing in CI enforces the "byte for byte"
claim) and several notes, the largest for Forager-iOS: its `:shared` does not use this branch's `shared/build.gradle.kts`.

## Checks, with what I did

1. **Moved files byte-identical: yes, 19 of 21 exactly; the 2 edited are only the named edits.** `git diff -M`: 19 renames at
   100%, and blob ids equal between `3d763ef31:app/.../data/local/X` and `7f5e50e50:shared/.../X` for every one, **including
   `Migrations.kt` and `MigrationRouteTrips.kt`** (so the migration SQL is unchanged character for character, a stronger test than
   a diff read). (run) The two others: `CachedSearchEntity.kt` loses two imports and `cachedSearchKey` (moved verbatim to
   `app/.../CachedSearchKey.kt`, body and KDoc identical, plus one comment line); `ForagerDatabase.kt` loses `create` /
   `openForRestore` and 3 imports, gains `@ConstructedBy` (`ForagerDatabase.kt:221`) and the `expect object` (`:267`), KDoc links
   to `[create]` / `[BuildConfig.DEBUG]` rewritten as code text, and `ALL_MIGRATIONS` loses `internal` (`:249`). No other edit.
   No dangling `[create]` / `[openForRestore]` / `[BuildConfig` link remains under `shared/src` (grep). (run)
2. **`app/schemas` reproduced: yes.** `git ls-tree -r app/schemas` is the same hash at base and head (no file touched). I moved
   `24.json` aside and ran `:shared:kspKotlinJvm --rerun-tasks`: rewritten, `cmp` equal to the committed file. Same for
   `kspKotlinIosArm64` and `kspKotlinIosSimulatorArm64` (they run on Linux here, offline, Kotlin/Native 2.4.21 prebuilt present):
   `cmp` equal. `rootProject.file("app/schemas")` (`shared/build.gradle.kts:68`) is the same directory as `:app`'s
   `$projectDir/schemas` (`app/build.gradle.kts:538`), so the path is sound. (run) See S1 for a flaw in how three targets share it.
3. **The `:app` edits change no behaviour.** (read, plus the green suites)
   - Builders: bodies identical to the removed ones; only `DATABASE_NAME` and `ALL_MIGRATIONS` are now qualified
     (`ForagerDatabase.DATABASE_NAME`, `ForagerDatabase.ALL_MIGRATIONS`). Defaults (`isDebug = BuildConfig.DEBUG`), the
     debug-only destructive fallback, `AndroidSQLiteDriver`, the no-fallback `openForRestore` are as before.
   - Five smart casts: `RoomMushroomLogRepository.kt:325` (`lat`, `lng` via `run { val lat = lat ... }`) and `:383`
     (`when (val kind = sporePrintColorKind)`); `RoomSearchCacheRepository.kt:133-148` (`iconicTaxonName`, `taxonId` locals).
     Same branch order, same arguments, same error text. The entity properties are `val`, so reading each once or twice cannot
     differ. The one difference: `taxonId` is now read before the first branch is tested; no side effect.
   - `CachedSearchKey`: verbatim; stays `internal` and is used only inside `:app`.
4. **KSP configuration: complete for the targets declared.** `shared/build.gradle.kts:60-62` adds the compiler to `kspJvm`,
   `kspIosArm64`, `kspIosSimulatorArm64`, and `:shared` declares exactly `jvm`, `iosArm64`, `iosSimulatorArm64` (`:22-38`), so no
   target lacks it. No `kspCommonMainMetadata` (correct: Room generates per target). `-Xexpect-actual-classes` is set. **Android's
   own KSP generates nothing for these classes:** `:app` has `ksp(room.compiler)` (`app/build.gradle.kts:573`) but no moved
   `@Database` remains in its sources; `FungiIndexDatabase` and the 14 test fixtures are the only `@Database` left. In the CI
   `app-debug.apk` (artifact 15729610211) each of the 9 `*_Impl` classes (`ForagerDatabase_Impl` and the 8 DAOs) occurs once. No
   duplicate class. (run: `apkanalyzer dex packages` on both APKs)
5. **APK dependency set unchanged: yes.** `:app:dependencies --configuration releaseRuntimeClasspath` at base and head, run
   locally: the same 223 resolved coordinates; `room3-runtime` resolves to `room3-runtime-android` only, no `-jvm`. CI's "Verified
   ... covers all 198 modules" is in the head log (job 144280873543). APK comparison, baseline artifact 15696875040 against head
   15729610211: both 84,603,132 bytes; the non-dex entries are identical; the class sets differ by exactly
   `CachedSearchEntityKt` -> `CachedSearchKeyKt`, plus new `ForagerDatabaseBuildersKt` and `ForagerDatabaseConstructor`. (run)
6. **Tests not weakened: confirmed.** The only test-tree change is one added import (`JournalBackupTestSupport.kt`). From the two
   `unit-test-report` artifacts (baseline 15695219451, head 15729300436) I rebuilt the (class, name, outcome) multiset myself:
   **7682 rows each, equal; 7658 pass, 24 skipped in both.** (run) No workflow file changed.
7. **The control bites: yes, for what it plants.** `a71e42e7d` changes one line, `linkedTripId TEXT` to `INTEGER` in
   `MigrationRouteTrips.kt` (the moved file). In job 144281168564: "7628 tests completed, 24 failed, 24 skipped"; I counted the 24
   `FAILED` lines, all migration/backup classes, exceptions at `RoomConnectionManager.kt:231`. Control job 144281168163 (main
   build) died on the known outside "Plugin ... was not found" (`build.gradle.kts` line 15) before any test, so its counts are
   missing, as the builder says. The control shows the moved migrations are the ones tested and Room's schema validation runs on
   `:shared`-generated code. It does not exercise the KSP/export path (S2).
8. **Merge with `pre-main`:** none needed, `origin/pre-main` is still `3d763ef31`, the branch's base. (run)
9. **Merge with `shared-leaves` (767dd6ee8):** `git merge-tree`: one conflict, `shared/build.gradle.kts`, both sides adding a
   `sourceSets` block. Resolved in a scratch worktree by putting `implementation(libs.kotlinx.coroutines.core)` beside the Room
   line: `:shared:compileCommonMainKotlinMetadata` (leaves' new CI step) and `:shared:kspKotlinJvm` both pass on the merged tree.
   `app/build.gradle.kts`, `ci.yml` and `libs.versions.toml` (leaves' side only) merge clean. The common-metadata compile passes
   with the database in `commonMain`. (run)

## Findings

### Blocking
None.

### Should-fix

**S1. The three KSP targets write one schema file; a new version can fail the build intermittently.**
`shared/build.gradle.kts:60-62,67-69`: `kspJvm`, `kspIosArm64`, `kspIosSimulatorArm64` all get the same
`room.schemaLocation`. With the file present Room does not rewrite it (mtime unchanged across 3 parallel `--rerun-tasks` runs),
so today's tree is safe. With the file **absent**, which is exactly the first build after a version bump (`25.json`), the tasks
race: I moved `24.json` aside and ran the three tasks, 2 failures in 4 tries, `e: [ksp] JsonDecodingException: Expected end of the
object '}', but had 'EOF'` / `Expected colon ':', but had 'EOF' ... $.database.entities[0]`, run on `kspKotlinIosArm64` and
`kspKotlinIosSimulatorArm64`. In Forager's CI only `kspJvm` runs, so CI will not see it; Forager-iOS's build (jvm plus two iOS) will,
and a developer who builds all targets will. Fix options: export from `kspJvm` only (a per-target arg, or the iOS targets write to
`build/`), or document "build `:shared:kspKotlinJvm` alone first when bumping the version" next to the CLAUDE.md schema rule.

**S2. Nothing enforces "app/schemas reproduced byte for byte".** `ci.yml` never mentions `schemas`, and `:shared:kspKotlinJvm`
declares no output for `app/schemas` (it is a plain `arg`), so an up-to-date or build-cache-restored KSP task rewrites nothing, and a
rewritten `24.json` after an entity edit with no version bump is not detected by a diff. The builder's evidence for the export is
manual runs (mine agree). Suggest a CI step `git diff --exit-code app/schemas` after the build job's compile. This is true of the base
too (`:app` did the same), so it is not a regression, but the move is the moment the path crossed a module.

### Note

**N1. Forager-iOS does not use this branch's `shared/build.gradle.kts`.** Read at `slayer8366/Forager-iOS` branch `app`:
`shared/build.gradle.kts:3-6` says it declares its own module over the fetched sources "because Forager's own
shared/build.gradle.kts depends on Forager's root build"; it compiles only `build/fetched/shared/src/commonMain/kotlin`
(`:73-76`), targets jvm, iosArm64, iosSimulatorArm64, and `gradle/libs.versions.toml` has no `room` and no `ksp` entry. So bumping
the pin to 7f5e50e50 (`shared` tree c0d9f2cdc15d..., which I confirmed equals `2f266ae1b:shared`) will break iOS's
`:shared:compileKotlinJvm / IosArm64 / IosSimulatorArm64` (the `LINUX_COMPILE_TASKS` of `shared.yml`) until iOS adds, in its own
files: the KSP plugin and Room 3.0.3 in its catalog, `implementation` Room in commonMain, `kspJvm` too (otherwise the common
`expect object ForagerDatabaseConstructor` has no actual on jvm and `compileKotlinJvm` fails), the two `kspIos*` lines,
`-Xexpect-actual-classes`, and a schema location (Room fails an `exportSchema = true` database with none; `app/schemas` is not in
the pinned `shared/` tree, and iOS's `app/` is the Compose module). The comments here ("the iOS repository's build runs the other
two", `shared/build.gradle.kts:56-58`) and the report's section 5 ("with the same room.schemaLocation, write app/schemas/...24.json
in its checkout") describe iOS as inheriting this configuration; it does not. Gates, as read (not run): the own-sources gate
(`checkOwnSources`) looks only under `shared/src`, and KSP writes under `build/`, so it is unaffected; `tools/shared-reach.py`
refuses a build file outside `shared/` that names `:shared` (apart from the settings include), so adding Room to
`shared/build.gradle.kts` and the catalog does not trip it, but putting a KSP wiring in the root or `app` build files that names
`:shared` would; the fetch's tree check passes by construction. The S5 test-name gate and `shared-compare` are unaffected (tests
did not move). I did not run any iOS workflow; macOS-only linking and simulator tests remain Forager-iOS's.

**N2. The iOS KSP lines (`shared/build.gradle.kts:61-62`) are exercised by nothing in Forager's CI.** The builder ran them
locally (so did I, with success, offline). A typo would first show in iOS. Cheap cover: `:shared:compileKotlinIosSimulatorArm64`
(runs on Linux) in the same step shared-leaves adds. Not in scope of -2248.

**N3. Control scope.** It proves the migrations are tested (24 of 24). The control's main job did not run (outside plugin failure,
twice), and no control plants an entity/schema-export fault. The report is honest about the first; the second is S2's gap.

**N4. `ForagerDatabaseConstructor` ships in the APK** (`classes2.dex`; a class Android never calls, since the builder uses
reflection on `ForagerDatabase_Impl`). Harmless now (`isMinifyEnabled = false`, `app/build.gradle.kts:307`); if minification is
turned on, the keep rules should be checked for `_Impl` and the constructor.

**N5. `ALL_MIGRATIONS` is now public API of `:shared`** (`:249`), and `implementation` (not `api`) keeps Room off `:app`'s compile
classpath through `:shared`; `:app` has its own Room dependency, so it compiles. Any later module using `ForagerDatabase` must
declare Room itself.

**N6. Cosmetic:** `CachedSearchEntity.kt` now ends with a blank line after `)` (`)\n\n`). The Beta `expect`/`actual` warnings are
gone; 21 "named 'connection'" `w:` lines are pre-existing.

**N7. Evidence I could not reproduce:** the 203-class bytecode comparison (`javap`) and the 36 lost `$stable` fields (the APK class
set differences above are consistent with it, not a proof). I did not rerun the 148 local tests; CI's 7682 rows stand in for them.
Anything on a phone is still owed (RECORD -2243).

## Commands, for rerun
`git diff -M --summary 3d763ef31 7f5e50e50`; `git rev-parse A:path B:path` for every moved file;
`./gradlew --offline :shared:kspKotlinJvm --rerun-tasks` with `24.json` moved aside, then `cmp`; same for `kspKotlinIosArm64` and
`kspKotlinIosSimulatorArm64`; S1: move `24.json` aside and run the three tasks together, repeat; `:app:dependencies --configuration
releaseRuntimeClasspath` at both commits; `git merge-tree --write-tree 2f266ae1b origin/shared-leaves`.
