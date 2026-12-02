# NavigationWords into `:shared`: report (dispatch 2026-12-01-02)

Hazel Cairnwright, app coder. Dispatch: `prompts/preserved/2026-12-01-02-shared-navigation-words.md` on
`records-after-173`, read from the file itself; intent RECORD -2226 on the same branch. Branch `shared-navigation-words`.

The owner's words this work rests on, verbatim from the dispatch: asked which file is the second shared piece,
**"NavigationWords (Recommended)"**; "Keep going on the port and cascade the branches so we can cleanly merge"; on
PR #517, **"Wait for B and C (Recommended)"**. Nothing here merges anything, and no pull request is opened.

## 1. Pre-build report (committed before the move)

### Bases

- After a fresh clone: `origin/shared-soil-moisture` is `efbe5bf524e70938b73fd5291804cff3968a04e7`, `origin/pre-main`
  is `d521afd2a30e1039a556850b423b203ad9c33c3c`. Both are the dispatch's. Neither moved. (read)
- `shared-navigation-words` did not exist on the remote (`git ls-remote` printed nothing for it). Cut from
  `origin/shared-soil-moisture` and pushed at `efbe5bf52` before any edit. (read)
- `CLAUDE.md` and `docs/process/coder-profile.md` read from `origin/pre-main`; `.claude/skills/modular-code/SKILL.md`
  read too. Modular-code questions: the change touches one file of 106 lines and creates none; nothing goes over 400 or
  800 lines; nothing order-bound is involved. (read)

### Premises, each checked

1. **Holds.** `app/src/main/java/com/zynergylabs/forager/app/domain/NavigationWords.kt` is 106 lines (`wc -l`). `:1`
   `package com.zynergylabs.forager.app.domain`; `:3` `import kotlin.math.roundToInt`, the only import; no `internal`
   anywhere in it. The two names of other project declarations are in KDoc only: `[relativeBearingDegrees]` at `:41`
   and `[RouteHome]` at `:101`. Its other KDoc links (`[TURN_SLIGHT_FROM_DEGREES]`, `[turnDegrees]`, `[turnWords]`,
   `[TurnBand.AHEAD]` and so on) name its own declarations. (read)
2. **Partly wrong, in a way that does not change the work.**
   - Declarations: `TurnBand` `:12`, `TurnSide` `:15`, `Turn` `:21`, `turnFor` `:44`, `turnWords` `:67`,
     `turnDegrees` `:88`, `turnText` `:94`, `DistanceKind` `:100`. **The four constants are not private:**
     `const val TURN_SLIGHT_FROM_DEGREES` `:35`, `TURN_PLAIN_FROM_DEGREES` `:36`, `TURN_SHARP_FROM_DEGREES` `:37`,
     `TURN_BEHIND_FROM_DEGREES` `:38` are public top-level constants. No file outside this one names them (`git grep`
     over `app/` and `shared/`: no hit). (read)
   - **The "17 files" is a word match, not 17 users.** A word search for the declarations' names over `app/src/main`
     does give 17 files besides this one. But 11 of them do not use this file:
     - The six files in `domain/nextturn/` (`NextTurn.kt`, `NextTurnAhead.kt`, `NextTurnArrow.kt`, `NextTurnWords.kt`,
       `RouteTurnsLogLine.kt`, `TurnRule.kt`) use their own `TurnSide` and `TurnBand`, declared at `NextTurn.kt:40`
       (`enum class TurnSide { LEFT, RIGHT }`) and `NextTurn.kt:46` (`enum class TurnBand { SLIGHT, PLAIN, SHARP }`)
       in package `domain.nextturn`, and their own `NextTurn.Turn` (`NextTurn.kt:27`) and a private `turnWords`
       (`NextTurnWords.kt:37`). None imports anything from `domain` by these names.
     - `NavigationCardParts.kt:158`, `NavigationHudFit.kt:47-60`, `NextTurnSpaceShown.kt:42`, `RoundedMapCardFit.kt:33`
       and `:104` match on a parameter or property called `turnText` or on `NextTurn.Turn`.
       `ui/log/EntryContentsPanel.kt:282` matches on the word "Turn" in a string.
     - `NavigationHudFit.kt:41` and `RoundedMapCardFit.kt:82` name `com.zynergylabs.forager.app.domain.turnText`, in
       KDoc only.

     The files that do use the declarations, traced by import (no file in package `domain` other than this one uses
     them, and there is no star import of `domain`), are six, all in `ui/availability/`:
     - `ApproximatePositionHud.kt:14-15` imports `DistanceKind` and `turnText`, used at `:92` and `:96`;
     - `NavigationCardStatusPlace.kt:3` `DistanceKind`, used at `:33`;
     - `NavigationCardTopLineFit.kt:3` `DistanceKind`, used at `:50`, `:51`, `:63`, `:64`, `:72`;
     - `NavigationHud.kt:24-25` `DistanceKind` and `turnText`, named only in KDoc at `:89-90`;
     - `NavigationInfo.kt:38` `DistanceKind`, used at `:399`;
     - `NavigationReadout.kt:20-21` `DistanceKind` and `turnText`, used at `:137`, `:138`, `:168`, `:196`.

     Nothing outside this file calls `turnFor`, `turnWords`, `turnDegrees`, `Turn`, `TurnBand` or `TurnSide` from this
     file in `app/src/main`. None of these files changes: the package is kept, so every import resolves to the same
     name. (read)
3. **Partly wrong, in a way that does not change the work.** `app/src/test/java/com/zynergylabs/forager/app/domain/NavigationWordsTest.kt`
   holds 8 `@Test` methods (`:21`, `:37`, `:44`, `:53`, `:73`, `:81`, `:91`, `:98`), JUnit 4 (`:3-4`), no runner. It
   stays in `:app` unchanged. The same word search over `app/src/test`, `app/src/androidTest` and `app/src/testDebug`
   gives 25 other files, 11 of them with `@RunWith`, not 23 and 10 (I do not know how the planner counted). Traced by
   import, **one** other test file uses the declarations: `ui/availability/NavigationCardTopLineFitTest.kt:3` imports
   `DistanceKind`, used at `:48`, `:61`, `:78-81`, `:229`. The other 24 matches are `domain/nextturn/` tests (their own
   types) or names such as `turnText` and `NextTurn.Turn`. The screen tests reach `turnText` and `DistanceKind`
   through the six main files above. No test changes. (read)
4. **Holds as far as this tree shows; the standard library part is inferred.** `shared/build.gradle.kts:24` `jvm {`
   (JVM target 17), `:29` `iosArm64()`, `:30` `iosSimulatorArm64()`; no `dependencies` block, so the only dependency
   is the Kotlin standard library the plugin adds. `kotlin.math.roundToInt` (on `Float`, as used at `:47`) being in
   the common standard library, so on all three targets: inferred from the standard library's documentation, not read
   from a klib here. A local `:shared:compileCommonMainKotlinMetadata` after the move would compile the file against
   the common standard library; I will try it and report the result, as an optional local run. (read / inferred)
5. **Holds as far as this tree shows.** No Dokka plugin in any build file, catalog or workflow (`git grep -i dokka`:
   no hit). `SoilMoistureScale.kt:7-8` in `:shared` already links to an `:app` declaration
   (`[com.zynergylabs.forager.app.domain.model.TripWindow.meanShallowSoilMoistureM3M3]`), and that file compiled in
   `:shared` (run 46505100149, as `docs/audits/2026-11-30-shared-module-first-piece.md` section 3 reports; read from
   that report, not re-read from the run). Whether anything resolves KDoc: I will read the logs for any line naming
   `RouteHome` or `relativeBearingDegrees`. (read / inferred)

### Other things found while tracing

- **Same simple names in two packages.** `TurnBand` and `TurnSide` exist in `domain` (this file) and in
  `domain.nextturn`, with different entries. The move keeps the package, so nothing about which one each file sees
  changes. Worth knowing for the iOS side: the two will both be visible to Swift only if `domain.nextturn` is ever
  shared too, and then they would need distinct Objective-C names (inferred, not tried).
- **Source scans.** `ui/NoDropDownChevronsTest.kt:26` scans `app/src/main/java`; after the move it no longer sees this
  file, which has no icon in it, so its result is unchanged. No other test or CI step reads this file by path
  (`git grep NavigationWords` over tests, scripts, workflows and build files: only KDoc mentions of a screen test).
  `ThemeCompletenessTest.kt:91-93` scans `ui/` only. (read)
- **Compose's `$stable` field.** The first piece showed that a class compiled in `:app` carries a static `$stable`
  field from the Compose compiler plugin and loses it in `:shared`
  (`docs/audits/2026-11-30-shared-module-first-piece.md`, section 3 item 6). Here `Turn` is a data class and so is
  the one class expected to lose it. No composable takes `Turn`, `TurnBand`, `TurnSide` or `DistanceKind` as a
  parameter, and no property anywhere in `app/src/main` is typed with them (a search for parameters and `val`/`var`
  of these types: only `NavigationWords.kt:21`, `:67`, `:88` and `NavigationCardTopLineFit.kt:63`, an `internal fun`
  that is not composable). So nothing at run time is expected to change (inferred). (read / inferred)

### Mechanism predictions (written before the move)

**The build.** `:shared` now compiles two source files. `:shared:compileKotlinJvm` and `:shared:jvmJar` run as in the
baseline. `:app:compileDebugKotlin` compiles without `NavigationWords.kt` and resolves `DistanceKind` and `turnText`
from `:shared`'s jar through the same package name. `:app:compileDebugUnitTestKotlin` compiles `NavigationWordsTest`
and `NavigationCardTopLineFitTest` against the jar; the test's literals are its own, so it tests the code in
`:shared`'s classes. D8 dexes `:shared`'s jar as a dependency, so the moved classes join the dex file that today holds
only `SoilMoistureScale` and `SoilMoistureLevel`.

**Each check in step 3.**
1. No line starting `e:` in any job. `:shared:compileKotlinJvm`, `:shared:jvmJar`, `:app:compileDebugKotlin` and
   (test call) `:app:compileDebugUnitTestKotlin` print with no suffix; the actionable-task counts equal the baseline's,
   since no task is added or removed. No `FROM-CACHE`. The iOS-disabled warning lines unchanged in number.
2. The per-case (task, class, name, outcome) list equals the baseline's, row for row, with the same total; the control
   (one outcome flipped, one row deleted) makes the comparison fail.
3. CI uploads no build folder, so `:shared`'s and `:app`'s class output cannot be read from CI. Established instead
   from: the source gone from `app/src` (git); a local build of `:shared:jvmJar` and `:app:compileDebugKotlin` on the
   move commit, if the local toolchain builds this tree, listing the jar and `:app`'s class folder; and the dex layout
   of each APK. In the baseline APK `NavigationWordsKt`, `Turn`, `TurnBand`, `TurnSide` and `DistanceKind` (and
   `NavigationWordsKt$WhenMappings`, which I expect the `when` over the enums at `:55` and `:68`/`:73` to generate)
   sit in one of the app's own dex files among thousands of app classes; after the move they sit in the dex file with
   `SoilMoistureScale` and `SoilMoistureLevel` and nothing from `:app`. The dex file count stays the same.
4. Both "Verified: no test-only class or manifest entry in app-debug.apk." and "Verified: credits/software.json covers
   all N modules on releaseRuntimeClasspath, ..." print in both runs, with the same N. Lint: the same issues by (id,
   severity, message, location). Release compile, Street and the other jobs green, Street's counts equal. The resolved
   `kotlin-stdlib`: `KotlinVersion.CURRENT` in the debug dex reads 2.4.21 in both; and, if the local toolchain allows,
   `:app:dependencies` for `releaseRuntimeClasspath` read on both commits, with the same stdlib line.
5. Planted change on `shared-navigation-words-revert`, cut from the move commit: `TURN_SLIGHT_FROM_DEGREES` from 10 to
   11 in the moved file. No compile error. Predicted reds, exactly five, all in `NavigationWordsTest`, in
   `testDebugUnitTest` (and the same five in the Street job), each because 10° now reads "ahead":
   - "G2, the card's turn line reads the degrees alone, no turn words": `:34`, expected "slight left 10°", was
     "ahead 10°";
   - "the owner's two examples read as the owner wrote them": `:40`, the same;
   - "each band starts at its own constant and ends one degree before the next": `:56`, expected `SLIGHT`, was `AHEAD`;
   - "the band is chosen on the rounded degrees, so the words and the number shown agree": `:76`, expected "slight
     right 10°", was "ahead 10°";
   - "out-of-range input wraps rather than reading past 180": `:93`, expected "slight left 10°", was "ahead 10°".

   The other three stay green: 90°, 135°, 169°, 0°, 4° and 175° do not cross the edge, and `turnText` shows degrees
   only, so no screen test can see the change (nothing else calls `turnFor` or `turnWords`). The failures come from
   `turnFor`'s compiled body in `:shared` (the constant is inlined into it there); the test holds only literals.
6. The debug APK differs from the baseline's in: the moved classes' dex file (they leave an app dex file and join
   `:shared`'s); the string tables of those two dex files; `Turn` without its `$stable` field; the version string and
   code (a different commit) in the manifest, `BuildConfig`, `AppUserAgent` and the settings footer string; and the
   checksums and signature these carry. No caller's instructions change (same names, same signatures).

### Disclosures

**Confirmed against inferred.** Confirmed by reading: the bases, every file and line named above, the callers and
tests by import. Inferred: `roundToInt` in the common standard library; that nothing resolves KDoc; the
`$WhenMappings` class; that losing `$stable` changes nothing at run time.

**Could not determine (yet).** The baseline's counts (its run is in progress at the time of writing); whether the
local toolchain builds this tree.

**Premises that were wrong.** Premise 2: the constants are public, not private, and 6 files in `app/src/main` use the
declarations, not 17. Premise 3: 1 other test file uses them, not 23; a word search gives 25 (11 with `@RunWith`).
Neither changes the work: the move keeps the package and every file that names these declarations stays as it is.

**Decided beyond scope.**
- **The baseline is a new run, not PR #517's.** The only CI run on `efbe5bf52` is run 46818594219, a `pull_request`
  run for PR #517. A `pull_request` run builds GitHub's merge of the head into `pre-main`, and `pre-main` (`d521afd2a`)
  is not an ancestor of `efbe5bf52` (`git merge-base --is-ancestor`: false), so that run's tree is not `efbe5bf52`'s.
  I started run 46821929688 (`workflow_dispatch`) on `shared-navigation-words` at `efbe5bf52`, as the dispatch's
  "else" allows, and use it as the baseline.
- The planted edge is the lower one, 10 to 11, because the owner's own example (10° is "Slight") pins it in literals.

## 2. The move, as built (step 2)

Commits on `shared-navigation-words`, each pushed on its own:
- `214c43d5` this report's section 1, before the move.
- **`24fca83175158fe453e3d165af3bca0fa172c7fe`** moves the file with `git mv` to
  `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/NavigationWords.kt`. SHA-256 before and after:
  `c5592d40...6a1a`, the same; `git diff -M100%` reports a 100% rename with 0 insertions and 0 deletions. (read)

Against `efbe5bf52` the branch renames the one file and adds this report. No build file, test, other source, version or
workflow changes (`git diff --stat -M efbe5bf52 origin/shared-navigation-words`: two entries). (read)

**For Forager-iOS to pin:** commit `24fca83175158fe453e3d165af3bca0fa172c7fe` (the move commit, on which CI ran) and
`shared/`'s tree there, `git rev-parse 24fca8317:shared` = **`3b2cb9ef45347984c765dcdd264b0678ef8ea2c1`**. The commit that
adds sections 2 to 5 of this report changes nothing under `shared/`, so the tree is the same at the branch head. (read)

## 3. Evidence (step 3), and results against the predictions

### Runs (all `workflow_dispatch`, started by hand)

- **Baseline, run 46821929688**, `shared-navigation-words` at `efbe5bf52`. **Success on attempt 2.** Attempt 1: the lint
  job (143257521566) failed at `:app:generateDebugUnitTestLintModel`: "Could not download
  nativeruntime-dist-compat-1.0.18.jar ... Received status code 429 from server: Too Many Requests" (Maven Central), an
  outside error; the other six jobs were green. Lint rerun alone: job 143268035031, success. Evidence read from build
  143257521490, Street 143257521719, release 143257521326, lint 143268035031. (read)
- **After the move, run 46826243937**, at `24fca8317`. **Success on attempt 1**, all seven jobs green, the usual job
  skipped. Build 143271924952, Street 143271925276, release 143271925367, lint 143271925249. (read)
- **Planted, run 46822291365**, `shared-navigation-words-revert` at `ba4794cb`. Conclusion failure (expected). Attempt 1:
  the release job (143258731759) failed at configuration, `build.gradle.kts:15`, "Plugin [id: 'org.jetbrains.kotlin.android',
  version: '2.4.21', apply: false] was not found", an outside error the first piece also met; rerun alone, job
  143268794352, success. Build 143258731804 and Street 143258731827 red as planted; lint and the rest green. (read)

Scripts (scratch, not committed): `cases.py` (per-case list and control), `lintcmp.py`, `dexmap.sh` (the SDK's
`dexdump`, build-tools 37.0.0), `dexcls.py` (per-class disassembly with offsets and pool indices removed). Each
download sat in its own directory; Python ran with `-I`.

### 1. Compile lines: **holds**

No line containing ` e: ` in the build, Street, release or lint logs of the baseline, the move run, or the planted run.
Move run, build job, first Gradle call: `:shared:compileKotlinJvm`, `:shared:jvmJar`, `:app:compileDebugKotlin`
unsuffixed, "46 actionable tasks: 46 executed", as the baseline; test call `:app:compileDebugUnitTestKotlin` unsuffixed,
"41 actionable tasks: 24 executed, 17 up-to-date", as the baseline. Street 46 / "41: 15 executed, 26 up-to-date", release
`:shared:compileKotlinJvm` and `:app:compileReleaseKotlin` unsuffixed with 62 executed, lint 35 executed: each equal to
the baseline. No `FROM-CACHE` anywhere. The sorted `w:` lines are identical job for job (build 1669, Street 1663, release
31, lint 31), so the iOS-disabled warnings are unchanged and no new warning appears. No line mentions `konan`. (read)

### 2. Per-case list: **holds**

Build job's uploaded XML (artifact `unit-test-report` 15579910171 against the baseline's 15577197754): 1160 suites, 7679
cases, 7679 distinct, 7655 pass and 24 skipped, on both sides (7655 in `testDebugUnitTest`, 24 in
`testDebugUnitTestOlderSdks`). Sorted (task, class, name, outcome) lists: no row only on either side. Control, same
script, same lists: one outcome flipped and one row deleted are detected (2 and 1 rows). The planted run's XML is the
same comparison failing on real data: exactly 5 rows differ, pass to failure (item 5). Street: "1154 suites: {'tests':
7649, 'failures': 0, 'errors': 0, 'skipped': 24}" in both. (read)

### 3. Where the classes are: **holds**

- **`:shared`'s output**, local build on `24fca8317` (`:shared:compileCommonMainKotlinMetadata :shared:jvmJar
  :app:compileDebugKotlin`, BUILD SUCCESSFUL): `shared/build/libs/shared-jvm.jar` holds `DistanceKind`,
  `NavigationWordsKt`, `NavigationWordsKt$WhenMappings`, `Turn`, `TurnBand`, `TurnSide`, `SoilMoistureLevel`,
  `SoilMoistureScale`. (read, local)
- **Not in `:app`'s own classes**, same local build: `app/build/tmp/kotlin-classes/debug/com/zynergylabs/forager/app/domain/`
  holds none of them; the only `TurnBand.class`/`TurnSide.class` under it are `domain/nextturn/`'s own. (read, local)
  CI uploads no build folder, so `:app`'s class output on CI is not read; the APK below and the source gone from `app/src`
  stand for it there.
- **In the debug APK's dex, both runs:** 27 dex files in each. Baseline: all six classes in `classes12.dex` among 3,326
  app classes; `SoilMoistureScale`/`SoilMoistureLevel` alone in `classes2.dex`. After the move: all six in `classes2.dex`,
  which holds exactly those six and the two soil classes (8 classes), and `classes12.dex` holds 3,320. The set of class
  names in the APK is identical. (read)
- **The tests ran on `:shared`'s code:** the planted constant is inlined into `turnFor`'s body in `:shared`'s class; the
  test holds only literals (`NavigationWordsTest.kt`), and it went red (item 5). (read / inferred for "inlined")

### 4. Verifiers, jobs and the standard library: **holds**

- Build and Street jobs, both runs: "Verified: no test-only class or manifest entry in app-debug.apk." and "Verified:
  credits/software.json covers all 193 modules on releaseRuntimeClasspath, and reproduces all 2 NOTICE files they carry."
  (read)
- Lint: 15 issues, identical by (id, severity, message, locations), baseline artifact 15577777874 (from the green rerun)
  against 15577444988. Release, Street, route cutter, map style and tile worker green in both. (read)
- **`kotlin-stdlib`:** local `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` on `efbe5bf52` and on
  `24fca8317`: the two outputs (1,133 lines) are identical, `org.jetbrains.kotlin:kotlin-stdlib:2.4.21`. In the APKs,
  `kotlin/KotlinVersion` is in `classes27.dex`, which is byte-identical (same CRC) in both. (read, local for the
  classpath)

### 5. The planted change: **holds, exactly as predicted**

`shared-navigation-words-revert` at `ba4794cb52b5a2b703aab0a104d76127cb6c8e04`, one commit on `24fca8317`:
`TURN_SLIGHT_FROM_DEGREES` from 10 to 11. Build job 143258731804: no ` e: ` line; `:shared:compileKotlinJvm` and
`:app:compileDebugKotlin` unsuffixed, "46 actionable tasks: 46 executed"; "7655 tests completed, 5 failed, 24 skipped".
The XML differs from the baseline's in exactly five rows, all `NavigationWordsTest` in `testDebugUnitTest`, pass to
failure, each at the predicted line:
- "G2, the card's turn line reads the degrees alone, no turn words", `NavigationWordsTest.kt:34`: `expected:<[slight left] 10°> but was:<[ahead] 10°>`;
- "the owner's two examples read as the owner wrote them", `:40`: the same message;
- "each band starts at its own constant and ends one degree before the next", `:56`: `expected:<SLIGHT> but was:<AHEAD>`;
- "the band is chosen on the rounded degrees, so the words and the number shown agree", `:76`: `expected:<[slight right] 10°> but was:<[ahead] 10°>`;
- "out-of-range input wraps rather than reading past 180", `:93`: `expected:<[slight left] 10°> but was:<[ahead] 10°>`.

The other three stayed green. Street job 143258731827 shows the same five ("7625 tests completed, 5 failed"). Every
failure is one this edit produces (10° reads "ahead"). (read)

The branch stays on the remote, never merged. The real branch still holds the unchanged file: `origin/shared-navigation-words`'s
copy hashes to `c5592d40...6a1a`, the same as the original in `app/` at `efbe5bf52`; the revert branch's is
`e3e916a8...8f42`, and the two branches differ in that one line under `shared/`. Nothing on the real branch was edited
or restored. (read)

### 6. How the debug APK differs from the baseline's, in plain words

Entry by entry (CRC), 4 of 662 entries differ besides the manifest; each changed dex file compared class by class with
offsets and pool indices removed:
- **`classes12.dex`** loses the six classes. Its only other change is the build string in the settings footer
  (`AvailabilitySettingsUiKt`: "Build 5114 · 1.0.5114+gefbe5bf5" becomes "Build 5116 · 1.0.5116+g24fca831").
- **`classes2.dex`** gains the six classes beside the two soil classes, which are unchanged.
- **The moved classes are the same code**: `NavigationWordsKt`, its `$WhenMappings`, `TurnBand`, `TurnSide` and
  `DistanceKind` disassemble identically. **`Turn` loses its `$stable` field and its `<clinit>`** (which in the baseline was
  only `return-void`, D8 having folded the field's constant away); nothing else in it changes. As in the first piece,
  `:shared` is not compiled with the Compose compiler plugin. No composable takes `Turn` or holds it (section 1), so this
  is inferred to change nothing at run time.
- **`classes18.dex`** (`AppUserAgent`) and **`classes19.dex`** (`BuildConfig`) differ only by the version string and code.
- **`AndroidManifest.xml`** differs (version code 5114 to 5116 and name). Every other class in every dex file is
  unchanged, and the dex file count stays 27 (no renumbering this time, unlike the first piece).

### Predictions scored

- Build mechanism: held.
- Items 1, 2, 3, 4, 5: held as written, including the exact five reds, their lines and messages, and the dex placement.
- Item 6: held; the one detail not written in advance is that `Turn`'s empty `<clinit>` goes with `$stable`.
- Premise 4's standard-library part, inferred in section 1, is now read for common code: the local
  `:shared:compileCommonMainKotlinMetadata` compiled the moved file against the common standard library.
- Not predicted: two outside errors, Maven Central's 429 (baseline lint) and the Kotlin plugin not resolved (planted
  release), each cleared by a single-job rerun.

## 4. What this does not show, and what I could not verify

- **Anything on a phone.** JVM tests under Robolectric and a debug APK read as files; no device, no R8 output, no signed
  release.
- **iOS compilation.** `iosArm64` and `iosSimulatorArm64` were not built: CI disables them on Linux, and so did my local
  run. That is the iOS repository's half. What is shown is the common-metadata compile (local) and the JVM compile (CI).
- **KDoc resolution:** nothing in any CI log names `RouteHome` or `relativeBearingDegrees` except test-class names in the
  test summary table; no Dokka runs. Whether some other tool would resolve the links: could not determine; nothing here
  does.
- **`:app`'s class output on CI:** not uploaded, not read; read locally instead (section 3 item 3).
- **That losing `$stable` on `Turn` changes nothing at run time:** inferred from the absence of composables taking it.

## 5. Calls made beyond the dispatch

- **The baseline is a new run (46821929688), not PR #517's run 46818594219**, because that `pull_request` run builds the
  merge with `pre-main`, which is not an ancestor of `efbe5bf52` (section 1).
- **Two single-job reruns**, one per run, each after an outside error (baseline lint, planted release).
- **The planted run was started before the move run**, from the move commit, to save a wait; the move run had to wait
  for the baseline to finish, because both runs share the branch's concurrency group and a new run would cancel the old.
- **Local Gradle runs** on this machine, in my own clone: `:shared:compileCommonMainKotlinMetadata :shared:jvmJar
  :app:compileDebugKotlin` on `24fca8317`, and `:app:dependencies --configuration releaseRuntimeClasspath` on both
  `efbe5bf52` (detached checkout, then back) and `24fca8317`. No tests run locally.
- The planted edge is the lower one (10 to 11), as section 1 says.
