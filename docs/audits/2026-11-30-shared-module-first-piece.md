# The shared module and its first piece: report (dispatch 2026-11-30-05)

Hazel Cairnwright, app coder. Dispatch: `prompts/preserved/2026-11-30-05-shared-module-first-piece.md` on
`records-after-173` at `e338b555`, read from the file itself; intent RECORD -2216. Branch `shared-soil-moisture`.

The owner's words this work rests on, verbatim from the dispatch: "Keep going on the port and cascade the branches so
we can cleanly merge"; on the first shared piece, "Start it now, stacked"; the module lives "In Forager
(Recommended)"; the first piece is "SoilMoistureScale (Recommended)". The reading of "cascade" (cut from the head of
`kotlin-2-4-21`, merge after it) is the planner's, labelled so in the dispatch.

## 1. Pre-build report (committed before any build file changes)

### Bases

- `git fetch origin pre-main kotlin-2-4-21 records-after-173` at the start of this session: `origin/kotlin-2-4-21` is
  `94f2194105c1bbfe6c0ccfeb48a4a8dcd9968a6d`, `origin/pre-main` is `f29db48a26641a0df79f8cf3bb4f080f617a0cfe`. Both
  are the dispatch's. Neither moved.
- `shared-soil-moisture` did not exist on the remote (`git ls-remote` printed nothing for it). It was cut from
  `origin/kotlin-2-4-21` and pushed at `94f219410` before any edit.
- `CLAUDE.md` read from `origin/pre-main`. It differs from the working tree's copy at the time of reading in one
  bullet only (the "Main changes only by a promotion" bullet, which on pre-main carries the two owner exceptions);
  nothing in this work touches main.

### Premises, each checked

1. **Partly wrong, in a way that does not change the work.** `settings.gradle.kts:17` is `include(":app")`, `:21`
   `include(":brouter")`, `:22` maps it to `third_party/brouter`. Nothing else is included. The app depends on it:
   `app/build.gradle.kts:543` `implementation(project(":brouter"))`. But `:brouter` is **not a Kotlin/JVM module**:
   `third_party/brouter/build.gradle.kts:9-11` applies only `java-library`, and `:14-17` compiles with
   `options.release.set(11)`. It is a plain Java library. So there is no Kotlin module beside `:app` today, and
   `:shared` is the first; `:brouter` is a precedent for a project dependency, not for a Kotlin one.
2. **Partly wrong, in a way that does not change the work.**
   `app/src/main/java/com/zynergylabs/forager/app/domain/SoilMoistureScale.kt` (34 lines) has no `import` and no
   `internal` (read whole). Its code names no other project file. **Its KDoc does:** `:8` is a KDoc link,
   `[com.zynergylabs.forager.app.domain.model.TripWindow.meanShallowSoilMoistureM3M3]`, to a class that stays in
   `:app`. A KDoc link is not compiled, so the file compiles alone (inferred from how Kotlin treats KDoc; the iOS
   trial T1 compiled this same file alone in `commonMain`, the proposal's part 4). After the move the link points
   from `:shared` into `:app`, which `:shared` cannot see; documentation tools would report it unresolved. The file
   moves byte for byte as the dispatch says, so the link stays.
3. **Confirmed, with one more test file that sees the code.** `app/src/test/java/com/zynergylabs/forager/app/domain/SoilMoistureScaleTest.kt`
   holds 3 `@Test` methods (`:13`, `:20`, `:27`), imports only `org.junit` (`:3-4`), and is in the same package, so it
   needs no import of the moved file. `ui/availability/SeasonalChartModelsTest.kt:4` imports `SoilMoistureLevel` by
   its package, which does not change. Neither needs any edit. Beyond the premise: two Robolectric UI tests reach
   `SoilMoistureScale.levelOf` at run time through the real screen, with the value 0.27 asserted as "Moist":
   `ui/availability/AvailabilityScreenLayoutTest.kt:763` (fixture `:218`, assertion `:772`) and
   `ui/availability/AvailabilityScreenConditionsMonthTest.kt:355` (assertion `:361`). They matter for the planted
   change (step 3 item 5).
4. **Confirmed.** `.github/workflows/ci.yml:221` runs `./gradlew --stacktrace testDebugUnitTest testDebugUnitTestOlderSdks`;
   the summary step reads `app/build/test-results/{task}/TEST-*.xml` for those two task names only (`:278-286`). The
   uploaded `unit-test-report` artifact holds `app/build/reports/tests/...` and `app/build/test-results/...` for the
   same two tasks only (`:533-543`). The Street-map job reads the same two folders (`:600`).
5. **Not checkable here before the build; CI is the check.** Kotlin's attribute rule is the proposal's citation
   (`KotlinPlatformType.CompatibilityRule`, `jvm` producer compatible with an `androidJvm` consumer), not re-read
   here. The Phase 1 trial and the iOS session's T1 to T4 are the proposal's evidence; neither ran this tree.
6. **Confirmed, and no catalog line is needed at all.** `gradle/libs.versions.toml:9` is `kotlin = "2.4.21"`; the
   plugins at `:136-141` are AGP, `kotlin-android`, `kotlin-compose`, `kotlin-serialization` and `ksp`. The root
   `build.gradle.kts:17` declares `kotlin-android` `apply false`, which puts the Kotlin Gradle plugin jar (which also
   carries the multiplatform plugin) on the root build's classpath. So `:shared` can apply
   `id("org.jetbrains.kotlin.multiplatform")` with no version, and gets that same jar. See "Decided beyond scope".
7. **Not checkable here before the build; CI is the check.** The iOS session's trials (proposal part 2, C1 to C4)
   ran on Linux with an empty Kotlin/Native data folder and found it still empty afterwards, with no Kotlin/Native
   task run. That was Gradle 9.7.0 with OpenJDK 21 in a container, not CI, and not with AGP in the build.

### Who calls `SoilMoistureScale` and `SoilMoistureLevel`

`grep -rn "SoilMoistureScale\|SoilMoistureLevel"` over every `.kt`, `.kts`, `.pro`, `.txt`, `.json` and `.xml` outside
`docs/`; nothing outside `app/src` names them.

Main (`app/src/main/java/com/zynergylabs/forager/app/`):
- `ui/availability/SeasonalBarChart.kt:34-35` imports both; `:194` `internal fun SoilMoistureScaleValue(m3m3: Double)`
  calls `SoilMoistureScale.levelOf(m3m3)` at `:195` and iterates `SoilMoistureLevel.entries` at `:203`.
- `ui/availability/SeasonalChartModels.kt:4` imports `SoilMoistureLevel`; `:152-155` `soilMoistureWord` maps each
  level to "Dry", "Moist", "Wet".
- `ui/availability/AvailabilityTripWindowsUi.kt:121` and `ui/availability/AvailabilitySeasonalUi.kt:344` call
  `SoilMoistureScaleValue(moisture)` (the composable above; the grep matched its name, not the moved class). They
  reach the moved code through `SeasonalBarChart.kt:195`.
- Nothing calls the constants `DRY_BELOW_M3M3` or `WET_FROM_M3M3` in main other than `levelOf` itself.

Tests (`app/src/test/java/com/zynergylabs/forager/app/`):
- `domain/SoilMoistureScaleTest.kt:15-32`: `levelOf` and both constants.
- `ui/availability/SeasonalChartModelsTest.kt:99`: `SoilMoistureLevel.entries` through `soilMoistureWord`.
- Through the screen, not by name: the two UI tests in premise 3.

`SoilMoistureScaleValue` and `soilMoistureWord` are `internal` to `:app` and stay there. The moved file declares
nothing `internal`, so the proposal's finding F2 does not apply to it.

**One property of the file that shapes the evidence:** both thresholds are `const val` (`:26-27`). A Kotlin `const`
is copied into the code that reads it when that code is compiled. So the test at `SoilMoistureScaleTest.kt:31-32`
reads the value `:app`'s compiler copied from `:shared`'s class metadata, while `levelOf` runs inside `:shared`'s own
compiled class. A planted threshold change that only turned the pin test red would show the test was compiled against
the moved file, not that the moved bytecode ran. The UI tests at 0.27 do run `levelOf`. Hence the planted change
chosen below.

### Other things found while tracing

- **Source scans.** `ui/NoDropDownChevronsTest.kt:26` scans `app/src/main/java` for chevron icons. After the move it
  no longer sees `shared/`. The moved file has no icon, so its result is unchanged; a later move of a UI-adjacent file
  would leave that scan's scope. Reported, not acted on.
- **Untracked build folders.** `.gitignore` ignores `/build` and `/app/build`, not `third_party/brouter/build` or
  `shared/build` (`git check-ignore` matched neither). `resolveBuildIdentity()` (`app/build.gradle.kts:74-111`) appends
  `.dirty` when `git status --porcelain` is non-empty. In CI the APK is built in the first Gradle call, before any
  module build folder exists, so the version check at `ci.yml:149` is unaffected; a later Gradle call in the same job
  configures with `third_party/brouter/build` present. **Inferred, not confirmed:** that is why the baseline's test
  step re-ran `:app:generateDebugBuildConfig` and `:app:kspDebugKotlin` (run 46473294310, build job log lines 903 and
  932 of my download), the "KSP and the Kotlin compile twice" that RECORD -2214 left unexplained. `shared/build` adds
  a second such folder and should change nothing in that behaviour. Not in scope to fix (`.gitignore` is not in the
  scope boundary).
- **Credits.** `verifyCreditsCoverEveryDependency` keeps only `ModuleComponentIdentifier` components
  (`app/build.gradle.kts:828`, `:859`), so a project dependency is skipped, as `:brouter` is today. `:shared` pulls
  `kotlin-stdlib`, already credited under `org.jetbrains.kotlin:*` (`app/src/main/assets/credits/software.json:48`).
- **Local Gradle.** The wrapper's Gradle 9.7.0 downloads here, but the unmodified tree fails to configure:
  "Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21', apply: false] was not found", searched in Google,
  MavenRepo and the Gradle plugin portal (my log, `:brouter:jar` on the base, exit 1 after 20 s). Maven Central is not
  reachable from this container by the name the build uses; the iOS session's trials used a mirror. With no Android
  SDK either, I did not pursue a local build; CI is the only build of this tree.

### Mechanism predictions (written before any build file changes)

**The build.**
- Gradle loads the Kotlin Gradle plugin 2.4.21 once, from the root's `apply false`. `:shared` applies the
  multiplatform plugin from that jar. Configuration prints a warning that the two iOS targets cannot be built on this
  host and are disabled (text not known in advance; I expect a Gradle warning, not a line starting `e:`).
- `:app`'s variants ask for `androidJvm`; `:shared` offers `jvm`; Kotlin's rule makes them compatible, so `:app`
  resolves `:shared`'s `jvmApiElements` and `jvmRuntimeElements`. Tasks `:shared:compileKotlinJvm` and
  `:shared:jvmJar` run, unsuffixed, before `:app:compileDebugKotlin`. No `:shared` task named for an iOS target or for
  Kotlin/Native runs. No Kotlin/Native toolchain is downloaded (no `konan` download line), and the build job's time
  moves by under a minute.
- `:shared` compiles at JVM target 17 with the same compiler, so the two classes carry metadata 2.4.0 as in the
  baseline (`mv=[2,4,0]` in K's dex).

**Each check in step 3.**
1. No line starting `e:` in any job. `:app:compileDebugKotlin`, `:app:compileDebugUnitTestKotlin` and
   `:shared:compileKotlinJvm` print with no suffix; "N actionable tasks: N executed" in the first Gradle call, with N
   larger than the baseline's 43 by the `:shared` tasks that run; no `FROM-CACHE`.
2. The per-case list equals the baseline's: 7679 cases, the same (task, class, name, outcome) rows; diff empty. The
   control (one case's outcome flipped, one deleted) makes the diff non-empty.
3. Not readable directly: CI uploads no build folder. Established instead from three things: the source is gone from
   `app/src` (git); `:shared:compileKotlinJvm` ran (log); and the dex placement in the APK. In the baseline APK the two
   classes sit in `classes11.dex` with 3,326 other `com/zynergylabs/forager` classes (the app's own dex files are
   `classes8.dex` to `classes22.dex`), and `:brouter`'s classes sit in `classes2.dex` to `classes6.dex`, one dex file
   per Java package, holding nothing else (my dex reader on run 46473294310's APK). **Prediction:** after the move the
   two classes sit in a dex file holding only those two classes (plus nothing from `:app`), in the same range as
   `:brouter`'s, and the APK has 27 dex files instead of 26. If `:app` still compiled its own copy, D8 would fail the
   merge with a class defined twice (inferred from D8's behaviour, not tried).
4. Both classes in the dex in both APKs, with the same methods. `KotlinVersion.CURRENT` in the debug dex reads
   2.4.21 in both (this is how I read the debug runtime stdlib; the release classpath's resolution is not printed by
   CI, so for release it stays inferred: a project dependency compiled by the same plugin asks for the same stdlib).
   "Verified: no test-only class or manifest entry in app-debug.apk." and "Verified: credits/software.json covers all
   193 modules on releaseRuntimeClasspath, and reproduces all 2 NOTICE files they carry." both print, with 193 and 2
   unchanged. Lint: the same 15 issues as K (lint does not analyse a JVM-only Kotlin Multiplatform module). Release
   compile and Street jobs green; Street's counts 1154 suites, 7649 tests, as K.
5. Planted change: `WET_FROM_M3M3` from 0.30 to 0.25 on `shared-soil-moisture-revert`. Predicted reds, exactly three:
   `SoilMoistureScaleTest` "the proposed thresholds are the ones the report names" (expected 0.3, actual 0.25: the
   copied constant); `AvailabilityScreenLayoutTest` "a trip window shows its dates as Aug 16, 2025, its rain and soil
   as labelled rows, and soil moisture on the plain scale" and `AvailabilityScreenConditionsMonthTest` "today's soil
   moisture shows on the plain scale in the conditions table" (0.27 now reads "Wet", so no node "Moist, 0.27 m³/m³":
   `levelOf` run from `:shared`'s class). The other two `SoilMoistureScaleTest` tests stay green, because they read the
   constant rather than restate it. No compile error in the log.
6. The debug APK differs from the baseline's in: the two classes' dex file (one more dex file, the app's own dex files
   renumbered by one); the version string and code (a different commit); and the dex and signature checksums those
   carry. Nothing else in the app's classes changes (callers compile to the same instructions; the constants were
   already copied into `levelOf` only).

### Disclosures

**Confirmed against inferred.** Confirmed by reading: every file and line above, the callers, the CI lines, the
baseline APK's dex layout (my reader, `dexmap.py`, run on run 46473294310's `app-debug-apk`). Inferred: that KDoc
links do not compile; the `.dirty` cause of the baseline's second compile; D8's duplicate-class failure; that lint
skips the module; the release classpath's stdlib.

**Could not determine.** Whether AGP 9.3.1 accepts the project dependency on this tree (CI answers it). Whether the
Kotlin Gradle plugin downloads Kotlin/Native on a host with AGP present (CI answers it). The exact warning text for the
disabled iOS targets.

**Premises that were wrong.** Premise 1: `:brouter` is a plain Java library (`java-library`, release 11), not
Kotlin/JVM. Premise 2: the file names one other project file, in KDoc (`SoilMoistureScale.kt:8`), though not in code.
Neither changes the work.

**Decided beyond scope.**
- **No catalog line and no root build change.** `:shared` applies `id("org.jetbrains.kotlin.multiplatform")` without
  a version. The alternative was a catalog alias on `version.ref = "kotlin"`, which the dispatch allows. Applying an
  alias with a version in `:shared` while the same jar is already on the root classpath is refused by Gradle unless
  the root also declares that alias `apply false`, and the root `build.gradle.kts` is not in RECORD -2216's scope
  boundary (inferred from Gradle's rule on plugins already on the classpath, not tried). The versionless form also
  says the truth of this build: one build has one Kotlin plugin, whatever a module asks for (the proposal's C3
  finding). If the planner prefers the alias, it is two lines: one in the catalog, one in the root build file.
- The planted change is on the upper threshold, 0.30 to 0.25, chosen so the planted change reaches run-time code in
  `:shared` (the UI tests at 0.27), not only the copied constant.

## 2. The move, as built (step 2)

Commits on `shared-soil-moisture`, each pushed on its own:
- `f407ab05` adds `shared/build.gradle.kts` and `include(":shared")` in `settings.gradle.kts`.
- `7dae0673` adds `implementation(project(":shared"))` to `app/build.gradle.kts`, beside `:brouter`'s line.
- `fafdc9de` moves the file with `git mv` to
  `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/SoilMoistureScale.kt`. SHA-256 before and after:
  `7e7a7e91...dec9392`, the same; `git diff -M100%` reports a 100% rename.

Against `kotlin-2-4-21` (`94f219410`) the branch changes `settings.gradle.kts`, `app/build.gradle.kts` (two lines),
adds `shared/build.gradle.kts`, renames the one file, and adds this report. No catalog line, no root build change, no
workflow, no test, nothing else under `app/src`. **`:shared` has no tests of its own; the file is tested through
`:app`** (`SoilMoistureScaleTest`, `SeasonalChartModelsTest`, and the two screen tests named in section 1). An iOS-side
test of this file is the iOS repository's next step.

## 3. CI, interim (to be completed)

- Run 46505100149 (`shared-soil-moisture` at `fafdc9de`, started by hand), attempt 1: red on two outside errors.
  - Lint job 142153130160 failed at configuration, `build.gradle.kts:15`: "Plugin [id: 'org.jetbrains.kotlin.android',
    version: '2.4.21', apply: false] was not found", the same error my local run hit on the unmodified base tree
    minutes earlier. The other five Gradle jobs of the same run and commit resolved that plugin and built.
  - Build job 142153131160: `assembleDebug` and `testDebugUnitTest` green; `testDebugUnitTestOlderSdks` failed in four
    classes at `classMethod`, each with "IOException: Server returned HTTP response code: 429 for URL:
    https://repo1.maven.org/maven2/org/robolectric/android-all-instrumented/..." (the uploaded XML). Maven Central
    refused the downloads for too many requests. The job's Robolectric cache step found no cache for this new branch
    ("Cache not found for input keys"), where the baseline's restored one.
  - Build job rerun alone at 2026-11-30T20:44Z, as the dispatch allows for an outside error.
- Planted-change run 46505126037 (`shared-soil-moisture-revert` at `a82598b7`): in progress.
