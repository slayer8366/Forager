# The shared module and its first piece: independent review (dispatch 2026-11-30-06)

Sorrel Tally, independent reviewer. A fresh session on a different model from the coder's. Dispatch:
`prompts/preserved/2026-11-30-06-shared-module-review.md` on `records-after-173` at `b14e79a49`, read from the file
itself. Under review: dispatch `prompts/preserved/2026-11-30-05-shared-module-first-piece.md`, intent RECORD -2216,
outcome RECORD -2218, and the coder's report `docs/audits/2026-11-30-shared-module-first-piece.md` on this branch.

The owner's words this work rests on, verbatim from the dispatch: "Keep going on the port and cascade the branches so
we can cleanly merge"; "Start it now, stacked"; the module lives "In Forager (Recommended)"; the first piece is
"SoilMoistureScale (Recommended)". I merge nothing.

Each claim below is marked **read** (I read the file, log line or page named), **computed** (my own code produced it
from downloaded data) or **inferred** (reasoned from things read, not observed).

## 0. Baseline confirmed (read, before anything else)

`git ls-remote origin` at the start of this session:

- `shared-soil-moisture` `bc99ea37366d9f60695af6b67148e6b039fbb1f2`. The dispatch says bc99ea373. Matches.
- `kotlin-2-4-21` `94f2194105c1bbfe6c0ccfeb48a4a8dcd9968a6d`. The dispatch says 94f219410. Matches.
- `pre-main` `f29db48a26641a0df79f8cf3bb4f080f617a0cfe`. The dispatch says f29db48a2. Matches.
- `shared-soil-moisture-revert` `a82598b7c70ce649d22e9dcaafb8465c219e6d0c`. The dispatch says a82598b7c. Matches.
- `git merge-base origin/kotlin-2-4-21 origin/shared-soil-moisture` is `94f219410`, so the branch is stacked on that
  head with nothing between.

Nothing moved. No stop.

## 1. Mechanism prediction (written and pushed before any download)

**What I had seen when I wrote this.** The two dispatches, RECORD -2216 to -2218 (which state the coder's and the
planner's results), the coder's report, the code diff against `kotlin-2-4-21`, the moved file, `settings.gradle.kts`,
the root `build.gradle.kts`, the catalog's Kotlin lines and `.gitignore`. I had downloaded no log, no artifact and no
outside page, and run no comparison. So these are predictions of what my own recomputation will show, made knowing
what the coder claims. A prediction that only repeats the coder is weak; where I expect to differ I say so.

1. **The diff (question 1).** Already read, so not a prediction: five paths, as RECORD -2218 lists them.
2. **The comparison (question 2).** My own extractor will give 7679 cases in the baseline and in the final build
   job's XML, with an empty difference, and my control (one outcome flipped, one case removed, one case renamed) will
   make it non-empty. The planted run will differ in exactly five rows, all in the debug task, and I expect the same
   five in the older-SDK task **not** to appear, because the failing classes run in one task only. If the older-SDK
   task also ran them, the count would be higher than five, so five is itself a check on that.
3. **Attempt 1's lint failure.** I expect the log to show the failure raised at the root build file's `plugins`
   block, before any module's build file is evaluated. If so, `shared/build.gradle.kts` had not been read when it
   failed and cannot be the cause by construction. I expect no HTTP status in the message itself (Gradle prints
   "was not found" with the list of repositories searched), so the outside cause will be **inferred** from the same
   commit resolving in the other jobs, not read. What would count against the coder: the failure raised while
   configuring `:shared`, or a message naming `org.jetbrains.kotlin.multiplatform`.
4. **Attempt 1's test failure.** I expect four failed cases named `classMethod` in the older-SDK task, each with an
   HTTP 429 from Maven Central in its text, and the debug task's rows equal to the baseline's.
5. **The module's build file (question 3).** A plugin applied with no version resolves only if the plugin's classes
   are already on a parent classpath. So `:shared` gets whichever Kotlin plugin the root loaded. That version is the
   catalog's unless something else on the root's classpath asks for a newer one (the Android plugin carries its own
   dependency on the Kotlin plugin). In that case `:app` and `:shared` move together, so I expect no way for the two
   to diverge without an edit inside `shared/build.gradle.kts` itself. On a Mac I expect: the iOS targets become
   enabled; an Android developer who runs `:app:` tasks sees no iOS task; one who runs an unqualified `build`,
   `check` or `assemble` gets iOS compilation and a simulator test task; and a Kotlin/Native download happens when a
   native task is in the task graph, not at configuration. The last is the least certain and I will look for the
   publisher's statement.
6. **`$stable` (question 4).** For this file: nothing changes, because no composable takes `SoilMoistureScale` as a
   parameter and an enum is stable without the field. The general rule I expect to find in the publisher's pages: a
   class from a module the Compose compiler did not compile is treated as unstable; with strong skipping (the
   default in current Kotlin) a composable with such a parameter is still skippable but the parameter is compared by
   instance, not by `equals`, so a freshly built equal data class instance causes recomposition where it did not
   before. Remedies I expect to find stated: a stability configuration file, the stability annotations (from a
   runtime annotations artifact a non-Compose module can depend on), applying the Compose compiler to the module,
   and immutable collections. I do not know whether Forager turns strong skipping off; I will read it.
7. **The census (question 5).** I expect more than the one test the coder found: several source-scanning tests that
   walk `app/src/main`, Android lint (which analyses `:app` only), and some script or CI step that greps `app/src`.
   My guess is between five and twenty places.
8. **What ships (question 6).** 26 dex files in the baseline and 27 here; the two classes with the same instructions;
   `SoilMoistureScale` without its `$stable` field and nothing else changed in it. One thing I will check that the
   coder inferred and did not show: that the APK's version name does not end in `.dirty`, given that `shared/build`
   is untracked and not ignored (`.gitignore` covers `/build` and `/app/build` only, read).
9. **The report (question 7).** I expect small slips in job ids (the report names one list of ids as final and
   reads its evidence from another), not a wrong result.

**What would change the verdict.** A case list that differs; a planted run whose build log has a compile error; a
lint failure raised inside `:shared`; a route by which `:shared` compiles with another compiler silently; a class
missing from the dex.

## 2. Question 1: the diff

**Yes.** `git diff -M --name-status 94f219410 bc99ea373` lists five paths and no more (read):

- `shared/build.gradle.kts`, added, 31 lines.
- `settings.gradle.kts`, four lines added (`:23` to `:26` on the branch: a blank line, a two-line comment and
  `include(":shared")`).
- `app/build.gradle.kts`, two lines added at `:544-545`: a comment and `implementation(project(":shared"))`.
- `SoilMoistureScale.kt`, renamed at 100% similarity from `app/src/main/java/.../domain/` to
  `shared/src/commonMain/kotlin/.../domain/`. Both trees hold the same blob, `c52b5e55` (`git rev-parse` of the old
  path at `94f219410` and `git ls-tree` of the new path at `bc99ea373`), so the content is the same byte for byte.
- `docs/audits/2026-11-30-shared-module-first-piece.md`, added.

`git diff --stat` of the same range limited to `.github`, `gradle`, `app/src/test`, `app/src/androidTest`, the root
`build.gradle.kts` and `gradle.properties` prints nothing (read). So no test, workflow, catalog or other source
change. All seven commits carry the project trailer and no model name or session link (read from `git log`).

One thing a reader of the run should know (read): CI ran at `fafdc9de`, not at the reviewed head `bc99ea37`.
`git diff --stat fafdc9de bc99ea37` is the coder's report alone, so the code CI built is the code under review.

## 3. Question 2: could the comparison have failed, and did the tests run on the moved code?

Scripts. I reused `cases.py` from my own earlier review session (`sorrel2/scripts`, read again before use: it reads
every `TEST-*.xml` under each task folder and writes task, suite, class, case name and outcome, and it checks its
parsed count against a raw count of `<testcase` and against the suites' `tests` attributes). The comparison and its
controls (`cmpcases.py`) and the failure reader (`fails.py`) are new this session. None of the coder's scripts was
used.

### The comparison (computed)

| artifact | run, job | XML files | cases | pass | failure | skipped | first and last suite timestamp |
|---|---|---|---|---|---|---|---|
| 15405497302 | baseline 46473294310, build 142040627339 | 1160 | 7679 | 7655 | 0 | 24 | 17:32:51 to 17:48:08 |
| 15424691078 | 46505100149 attempt 2, build 142167962223 | 1160 | 7679 | 7655 | 0 | 24 | 20:53:18 to 21:14:59 |
| 15422595361 | 46505100149 attempt 1, build 142153131160 | 1160 | 7667 | 7639 | 4 | 24 | 20:27:44 to 20:42:36 |
| 15421647938 | planted 46505126037, build 142153229290 | 1160 | 7679 | 7650 | 5 | 24 | 20:29:22 to 20:47:35 |

In every row the raw `<testcase` count, the sum of the suites' `tests` attributes and the parsed count agree, and
every row of each list is distinct. Each timestamp range sits inside its own job's start and end (jobs API, read),
so no XML is left over from another run.

- **Baseline against the final run: identical.** 7679 rows each, none only on either side, and the two sorted lists
  have the same SHA-256 (`1e061bb5...0b530e`).
- **Controls, on the same lists with the same code: all four are detected.** One outcome flipped: one row on each
  side. One case removed: one row. One case renamed: one row on each side. One case moved to another task name: one
  row on each side. So the comparison can fail on outcome, on presence, on name and on task.
- **It also failed on real data twice.** Attempt 1 differs by 16 baseline rows missing and 4 new failure rows; the
  planted run by 5 rows turned from pass to failure. A comparison that had only ever been seen equal would be weak;
  this one has been seen unequal three ways.

The coder's figures for this item match mine. **Matched.**

### Attempt 1, the lint job 142153130160 (read; the cause inferred)

The failure is at `Build file '.../build.gradle.kts' line: 15`, the root build file's `plugins` block, 17 seconds
after the Gradle daemon started (log lines 540 and 543). The message is "Plugin [id: 'org.jetbrains.kotlin.android',
version: '2.4.21', apply: false] was not found", with "could not resolve plugin artifact
'org.jetbrains.kotlin.android:org.jetbrains.kotlin.android.gradle.plugin:2.4.21'" searched in Google, MavenRepo and
the Gradle plugin portal. No task ran; the stack runs through `DefaultPluginRequestApplicator` under
`TaskPathProjectEvaluator.configureHierarchy`.

Could the change have caused it? I looked hard, as the dispatch asks, and I find no route:

- The request that failed is one this branch did not write. The root `build.gradle.kts` and the catalog are
  untouched (section 2), and `kotlin-android` at 2.4.21 is requested there on `kotlin-2-4-21` too (read).
- It is not the plugin `:shared` asks for. The message names `org.jetbrains.kotlin.android`, not
  `org.jetbrains.kotlin.multiplatform`, and the file named is the root's, not `shared/build.gradle.kts`.
- The root project is configured before its children, and the root failed, so `shared/build.gradle.kts` had not
  been evaluated (inferred from Gradle's order and from the stack; the log has no line that says so directly).
  `settings.gradle.kts` had been, but an `include` adds a project and requests no plugin.
- The same commit resolved the same request in three other Gradle jobs of attempt 1 started in the same minute
  (build 142153131160, Street 142153130278, release 142153130681, each with "Gradle User Home cache not found", so
  each fetched it from the network) and in the lint rerun 142187467222, which then ran `:shared:compileKotlinJvm`
  and finished `BUILD SUCCESSFUL in 8m 28s`. The baseline's lint job also starts from an empty Gradle home, so a
  cold start is not what differs.

So it is an outside error, as the coder says. **What I could not establish is which outside error.** The log has no
HTTP status and no "Caused by": Gradle ran without `--info`. The coder's report does not claim a status for this
one either, and RECORD -2218's "failed once resolving a plugin" is accurate. Calling it a rate limit, as the 429s
in the other job tempt one to, would be a guess; I do not.

### Attempt 1, the build job 142153131160 (read and computed)

`assembleDebug` finished `BUILD SUCCESSFUL in 4m 35s`. The test call ended `BUILD FAILED in 16m 30s`. The XML holds
four failed cases, all named `classMethod`, all in `testDebugUnitTestOlderSdks`: `AlertDeliveryOutcomeTest`,
`AndroidAlertDeliveryTest`, `PhotoViewerSaveRawToFolderTest`, `PhotoViewerSaveToFolderTest`. Each message is "Failed
to fetch maven artifact org.robolectric:android-all-instrumented:..." and the XML carries "HTTP response code: 429
for URL: https://repo1.maven.org/maven2/org/robolectric/android-all-instrumented/..." 16 times, 8 for the Android 13
jar and 8 for the Android 9 jar. The 16 missing rows are exactly those four classes' cases in that task. The 7655
`testDebugUnitTest` rows are present and passing. The job's Robolectric cache step printed "Cache not found for
input keys" (log line 368). None of the four classes touches soil moisture. **An outside error, read from the
failure text itself.** The coder's account matches.

One more thing the attempts show (computed): attempt 1's APK and attempt 2's APK are the same file, SHA-256
`68b1cf21...`. Two separate builds of this commit on two runners produced identical bytes.

### The planted run 46505126037 (read and computed)

- **It compiled.** Build job 142153229290: no line starting `e:`, no `FAILED` on a compile task,
  `> Task :shared:compileKotlinJvm` and `> Task :app:compileDebugKotlin` with no suffix, "46 actionable tasks: 46
  executed", then in the test call `> Task :app:compileDebugUnitTestKotlin` and "7655 tests completed, 5 failed, 24
  skipped".
- **The planted value is in what it built** (computed, a check outside the runner's own output). In the planted
  APK's `classes2.dex`, `SoilMoistureScale.levelOf` holds one wide constant, 0.15; the 0.3 that the real APK and the
  baseline both hold there is gone. So the build that produced the red tests is the build with the edit.
- **The branch is one line from the built commit.** `git diff fafdc9de a82598b7` is `WET_FROM_M3M3 = 0.30` to
  `0.25` and nothing else.
- **Each failure is one this edit can produce.** `SoilMoistureScaleTest` "the proposed thresholds are the ones the
  report names": "expected:<0.3> but was:<0.25>". The other four (`AvailabilityScreenConditionsMonthTest` and the
  three `AvailabilityScreenLayout...` subclasses declared at `AvailabilityScreenLayoutTest.kt:109`, `:117`, `:122`)
  each could not find a node with content description "Moist, 0.27 m³/m³". 0.27 is at or above 0.25, so it now
  reads Wet. No failure belongs to another edit, and none is a `classMethod` or network failure.
- **All five are in `testDebugUnitTest`,** as I predicted.
- **The real branch still holds the unchanged file:** the blob at `origin/shared-soil-moisture` is `c52b5e55`, the
  same as before the move. The planted change lives on its own branch, so nothing was edited and restored.

### Did the tests run on the moved code?

**Yes; shown by the planted run, not only inferred.** The four screen tests assert a word that only `levelOf`'s
compiled body decides. The coder's point about the constants is right and matters: `WET_FROM_M3M3` is a `const
val`, so the pin test in `SoilMoistureScaleTest` proves only that `:app`'s tests were compiled against the moved
file, while the screen tests prove the moved class's own code ran. There is one copy of the source in the tree
(`git ls-tree -r` finds `SoilMoistureScale.kt` under `shared/` only), and one copy of each class in the APK
(computed: 46,341 class definitions across the 27 dex files, 46,341 distinct names, no name twice).

The dispatch for the coder asked that the classes be shown absent from `:app`'s compiled classes and present in
`:shared`'s jar. CI uploads neither folder, so nobody read them. The coder says so (their report, "holds, by
inference from the APK and the planted change"). I agree with that wording and add nothing stronger.

## 4. Question 6: what ships (taken before question 3 because it is computed from the same downloads)

My route. Entry hashes with `zipfile` and SHA-256 (`apk.py`, new). Dex files matched across the two APKs by content
hash, not by number. For the dex files with no byte-identical partner, a class-by-class comparison with every
string, type, field and method reference resolved to its name (`sym.py`, new, on top of `mydex.py`, the small dex
reader I wrote in an earlier review session and read again before reuse). String tables compared as sets
(`strs.py`, new). Class annotations read from the annotation directory (`ann.py`, new). None of the coder's scripts
was used.

APKs: baseline artifact 15406301746 (run 46473294310), this run's artifact 15423539991 (attempt 2), planted
artifact 15422002332.

**Entries (computed).** 661 in the baseline, 662 here. The one extra is a dex file. Of the 635 entries that are not
dex files, 634 are byte for byte the same and one differs: `AndroidManifest.xml` (version code and name).

**Dex files (computed).** 26 in the baseline, 27 here. 23 baseline dex files have a byte-identical partner here,
each moved up by one number from `classes2.dex` on (`classes.dex` stays). That leaves three baseline dex files
(11, 17, 18) and four here (2, 12, 18, 19).

- `classes2.dex` here is 2,908 bytes and holds two classes and nothing else: `SoilMoistureLevel` and
  `SoilMoistureScale`. In the baseline both sit in `classes11.dex`.
- Across the three baseline and four new dex files: 3,902 classes on each side, the same names, 20,414 methods on
  each side. **3,899 classes are identical** in access flags, superclass, interfaces, fields and every instruction
  of every method. Three differ:
  - `SoilMoistureScale`: the baseline has a static field `$stable:I`; here it is gone. Fields otherwise the same
    (`DRY_BELOW_M3M3`, `INSTANCE`, `WET_FROM_M3M3`); its 3 methods hold the same 22 instructions.
  - `AppUserAgent.forThisApp()`: one string, `1.0.5098+g535eb446` to `1.0.5107+gfafdc9de`.
  - `AvailabilitySettingsUiKt.BuildIdentityFooter`: one string, `Build 5098 · 1.0.5098+g535eb446` to `Build 5107 ·
    1.0.5107+gfafdc9de`.
- `SoilMoistureLevel`: identical. 5 fields, 6 methods, 50 instructions on both sides. It had no `$stable` field in
  the baseline either.
- The fourth pair (baseline 18, here 19) has no class that differs by that measure. Its string tables differ in
  the version string and in one long string that maps class names to hashes (a build tool's own checksum table,
  inferred from its shape). The version there is a static field's initial value in `BuildConfig`, which my class
  comparison does not read; the string table shows it.
- String tables otherwise: the only strings that appear or disappear are the version strings, those checksum
  tables, one new string `Forager:shared` (the module's name, inferred), and **the Kotlin metadata string of
  `SoilMoistureScale`, which changed**. See below.

**So yes: both classes are present, with the same instructions, and every other difference is the version
string.** The coder's account matches mine on every count I recomputed: 26 and 27 dex files, the two classes alone
in `classes2.dex`, 3,328 classes in the baseline's `classes11.dex` and 3,326 in its successor, `$stable` gone.

**The version name carries no `.dirty`** (computed and read): `1.0.5107+gfafdc9de` in the dex strings and in the
build job's "APK reports versionCode=5107 versionName=1.0.5107+gfafdc9de". `shared/build` is untracked and not
ignored (`git check-ignore` matches neither it nor `third_party/brouter/build`), and `resolveBuildIdentity()`
(`app/build.gradle.kts:74-111`) appends `.dirty` when `git status --porcelain` is not empty. In CI the APK is built
by the first Gradle call, before that folder exists, which is what the coder inferred and what the version string
now shows. Both Play workflows make one Gradle call and refuse a `.dirty` name
(`play-production.yml:231`, `play-premain-signed.yml:205`), so a release cannot ship one silently.

**The standard library is unchanged** (computed): `kotlin/KotlinVersion` is in the baseline's `classes26.dex`,
which is byte-identical to `classes27.dex` here. The credits verifier prints the same "193 modules on
releaseRuntimeClasspath" in both build logs (read), so the release classpath gained no module. Which version the
release classpath resolves is still not printed anywhere; that stays inferred, as the coder says.

**One thing the coder's report does not say (computed, its meaning inferred).** The Kotlin metadata of
`SoilMoistureScale` is not the same string in the two APKs. The baseline's is longer: its class flags byte has
one more bit set and it ends with an extra record. Read with question 4, this is the Compose compiler's stability
record for the class, which lives in the metadata and not as a dex annotation (both APKs show only
`kotlin/Metadata` on the class in the annotation directory). So the class lost two things, not one: the `$stable`
field and the stability record in its metadata. The coder's line "Kotlin metadata ... unchanged" (their report,
section 3 item 6, last bullet) is true of the metadata version and not of this class's metadata content. I did
not decode the record field by field, so "stability record" is inferred from where it sits and from what the
Compose compiler writes.

**What my comparison did not read.** Debug information, static field initial values and annotation contents
inside the dex files that are not byte-identical (their strings were compared as sets). For the 23 byte-identical
dex files everything is covered. R8 output and a release APK were not read by anyone: CI builds release unsigned
and uploads only its log.

## 5. Question 3: the module's build file

`shared/build.gradle.kts:18-20` applies `id("org.jetbrains.kotlin.multiplatform")` with no version.

### Is the coder's reasoning right?

**Yes, in what it claims about this build; one part is untested.**

- **It resolves, and to the root's plugin** (read, CI). The root `build.gradle.kts:15-21` declares
  `kotlin-android`, `kotlin-compose` and `kotlin-serialization` at the catalog's `kotlin = "2.4.21"`
  (`gradle/libs.versions.toml:9`, `:138-140`) with `apply false`. Gradle's own guide describes exactly this shape:
  "In the root/parent `build.gradle(.kts)`, plugins are declared but not applied (via `apply false`)" and "Then,
  use the `plugins{}` block without the version in subprojects' build scripts"
  (docs.gradle.org, userguide `plugins_intermediate`, read 2026-11-30). In every Gradle job of the run
  `:shared:compileKotlinJvm` ran with no version given anywhere in `shared/`. A plugin id with no version cannot
  be fetched from a repository, so it can only have come from the classes the root had already loaded (inferred;
  the guide's table lists the versionless form as for "plugins already available to the build script").
- **"A version here could only restate that one or be refused"** (the comment at `shared/build.gradle.kts:10-12`)
  is not tested and I did not find the refusal stated in the Gradle page I read. It matches Gradle's behaviour as I
  know it. It is the coder's inference and they mark it so.
- **Which compiler compiled `:shared`** is not printed in any log. It is inferred from one build having one Kotlin
  plugin. This is the same gap RECORD -2217 already lists for KSP (K-S1): CI prints no versions.

### Can `:shared` be compiled by a compiler other than the catalog's with no error?

I looked for routes. Two exist. Neither is open on this branch, and neither is specific to the versionless form.

1. **The whole build moves together.** The plugin version the root loads is whatever Gradle resolves for the root's
   plugin classpath. If something else on that classpath asks for a newer Kotlin Gradle plugin than the catalog
   names (the Android Gradle plugin carries its own dependency on it), Gradle takes the newer one without an error
   (inferred from Gradle's version conflict rule, not tried). Then the catalog's number is not what compiles. But
   `:app` and `:shared` move together in that case: this is a property of `kotlin-2-4-21`, not of this branch, and
   the versionless form is what guarantees `:shared` cannot lag behind `:app`.
2. **A module can ask for a different compiler on purpose.** Kotlin's Gradle plugin has `compilerVersion` on the
   `kotlin` extension: per its API page, by default the compiler "of the same version as the KGP is used", and
   setting it compiles with another version, under an opt-in (kotlinlang.org, Build tools API page and the
   `compilerVersion` API page, read through search on 2026-11-30; I did not open the pages in full, so the exact
   conditions are unverified). That takes an explicit line inside `shared/build.gradle.kts`. The file has none
   (read: 31 lines, a `jvm` block with `jvmTarget`, and the two iOS targets), and `gradle.properties` sets no
   Kotlin property beyond `kotlin.code.style` (read).

I found no route by which this branch as written compiles `:shared` with a different compiler from `:app`'s.
What a reader should keep: **the catalog's `kotlin` line now governs two modules, and nothing in `shared/` says
so except a comment.** If the planner prefers the version to be visible in the module, the coder's two-line
alternative (a catalog alias and an `apply false` line in the root) does it. Neither form changes what compiles.
A note, not a finding.

### On a Mac

Not run by anyone. What follows is read from Kotlin's documentation or inferred, and marked.

- **The two iOS targets become buildable** (inferred from the warning CI prints, read: "Task 'iosSimulatorArm64Test'
  for target 'ios_simulator_arm64' cannot run on the current host (linux-x86_64). Reason: simulator tests require
  macOS"). That warning, one per Gradle call on Linux, should not appear on a Mac.
- **No Kotlin/Native download for the tasks an Android developer runs** (read, then inferred). Kotlin's notes for
  2.0.0 say the Kotlin/Native compiler is now downloaded "in the execution phase and only when a compilation is
  requested for a Kotlin/Native target", and that by default it comes from "the Maven repositories that you
  specified in the `repositories {}` block" (kotlinlang.org, What's new in Kotlin 2.0.0, read 2026-11-30).
  `:app` takes `:shared`'s `jvm` variant, so `assembleDebug`, `testDebugUnitTest`, `lintDebug`, `packageRelease`
  and `packageReleaseBundle` pull in `:shared:compileKotlinJvm` and `:shared:jvmJar` only. Those are the task names
  CI and the Play workflows use (`ci.yml:147`, `:221`, `:654`, `:710-711`), and `:shared` has no task by any of
  those names, so on a Mac they select the same tasks as on Linux (inferred).
- **What does change on a Mac** (inferred): a task name that `:shared` also answers to. An unqualified `build`,
  `assemble`, `check` or `test` would now also compile the module for both iOS targets and run its (empty)
  simulator test task, which downloads Kotlin/Native from Maven Central (allowed by `settings.gradle.kts:9-15`)
  and needs Apple's command line tools: Kotlin's guide says that on a Mac "you also need to install Xcode Command
  Line Tools, launch it, and accept the license terms first" (kotlinlang.org, Get started with Kotlin/Native, read
  2026-11-30). An Android developer with no Xcode who runs a bare `./gradlew build` may therefore see a failure
  that an Android-only tree never produced. An IDE import of the project on a Mac will also see iOS source sets
  and may fetch Kotlin/Native while syncing; I found no publisher statement either way, so that is unverified.
- **Nothing in what ships changes** (inferred): the APK is built from the `jvm` variant on any host.

The owner has no Mac (the iOS repository's `CLAUDE.md`), so this bites nobody today. It belongs in the README the
day a Mac joins. **A note.**
