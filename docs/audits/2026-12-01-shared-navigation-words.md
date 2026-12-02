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
