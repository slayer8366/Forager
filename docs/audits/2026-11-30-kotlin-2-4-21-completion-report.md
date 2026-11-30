# Kotlin 2.4.21: completion report (dispatch 2026-11-30-01)

Hazel Cairnwright, app coder. Dispatch: `prompts/preserved/2026-11-30-01-kotlin-2-4-21.md` on `records-after-173` at
`ec418de83`, read from the file itself. Branch `kotlin-2-4-21`, cut from `origin/pre-main`.

The dispatch asks for a first report by message before any edit. This session cannot wait for a reply, so (as the
session's caller directed) the first report is this file's first section, committed as the first commit on the branch,
and work carries on unless a premise is wrong in a way that changes the work. The later sections are added as the work
goes.

## 1. First report (before any edit)

### Base

`origin/pre-main` read with `git ls-remote` at 2026-11-30T14:34Z: `f29db48a26641a0df79f8cf3bb4f080f617a0cfe`, the
dispatch's `f29db48a2`. The base has not moved. `kotlin-2-4-21` did not exist on the remote before this session pushed
it.

### Premises

1. **Confirmed.** `gradle/libs.versions.toml:7` is `kotlin = "2.3.10"`; lines 3 to 6 are the comment on leaving 2.2.20
   (the classic `kotlin-android` plugin at 2.2.20 failing to apply against AGP 9.3.1).
2. **Confirmed.** `gradle/libs.versions.toml:48` is `ksp = "2.3.10"`; lines 46 and 47 say KSP2's versioning "tracks
   Kotlin directly ... so this stays equal to the `kotlin` version above."
3. **Confirmed, with a newer patch.** Maven Central's `com/google/devtools/ksp/symbol-processing-api/maven-metadata.xml`,
   read 2026-11-30 (lastUpdated 20261113183917), lists 2.3.0 to 2.3.14 and nothing in a 2.4 line; `<release>` is
   2.3.14 (the planner's 2026-11-18 reading named no number). Kotlin's Gradle plugin metadata on Maven Central lists
   2.4.21 as a release (lastUpdated 20261125080001). So the comment's "stays equal" cannot hold after the move.
   Read, not inferred: the KSP 2.3.10 Gradle plugin's own Gradle module metadata declares no Kotlin dependency in its
   runtime variant (only `symbol-processing-api` and `symbol-processing-common-deps` 2.3.10), which fits KSP's 2.3
   numbering being its own rather than Kotlin's. That the comment was already inaccurate before this move (KSP 2.3.x
   being numbered independently of Kotlin 2.3.x) is **inferred**, not read from a KSP release note.
4. **Confirmed.** `.github/workflows/ci.yml:12-13` push on `main, pre-main, dev`; `:18` `pull_request` with no branch
   filter; `:24-32` `workflow_dispatch` with an optional `tests` input defaulting to empty. `grep -i 'kotlin\|ksp'` over
   the file finds no Kotlin version, only the task name `compileReleaseKotlin` (`:718`) and comments.
5. **Confirmed.** `settings.gradle.kts:17` `include(":app")`, `:21` `include(":brouter")`, `:22` maps it to
   `third_party/brouter`. `third_party/brouter/build.gradle.kts` applies only `java-library` and sets
   `options.release.set(11)`; no Kotlin plugin.
6. **Partly checked; the rest stays unverified.**
   - Compose and serialization plugins follow the pin: **confirmed**, `gradle/libs.versions.toml:131-133`
     (`kotlin-android`, `kotlin-compose`, `kotlin-serialization` all `version.ref = "kotlin"`).
   - Room 2.8.4 and `kotlin-metadata-jvm`: **confirmed** that `androidx.room:room-compiler-processing:2.8.4`'s POM
     depends on `org.jetbrains.kotlin:kotlin-metadata-jvm:2.2.0` (and `kotlin-stdlib` 2.2.0, KSP API
     `2.0.10-1.0.24`). Whether that reaches anything on the KSP path in this build is not determined before CI.
   - AGP 9.3.1 and Gradle 9.7.0 inside the published range for Kotlin 2.4.21: **not verified** (JetBrains' table not
     read here). `gradle/libs.versions.toml:2` is `agp = "9.3.1"` and `gradle/wrapper/gradle-wrapper.properties` names
     `gradle-9.7.0-bin.zip`, so the versions themselves are confirmed.
   - The Room-through-KSP probe on plain Kotlin/JVM: not re-run; carried as the iOS side's claim.

### Every place the Kotlin version reaches in the build

- `gradle/libs.versions.toml:7` `kotlin`, used by `version.ref` at `:131` (`org.jetbrains.kotlin.android`), `:132`
  (`org.jetbrains.kotlin.plugin.compose`, which is the Compose compiler: there is no separate Compose compiler pin and
  no `composeOptions`/`kotlinCompilerExtensionVersion` anywhere in `app/build.gradle.kts`), `:133`
  (`org.jetbrains.kotlin.plugin.serialization`).
- Those plugins are declared `apply false` in `build.gradle.kts:17-19` and applied in `app/build.gradle.kts:15-17`.
- `kotlin-stdlib` has no pin of its own in the catalog; the Kotlin Gradle plugin adds it at its own version unless a
  dependency asks for a higher one (inferred from how the plugin behaves, not read in this repository).
- `gradle/libs.versions.toml:48` `ksp`, used at `:134`, declared `build.gradle.kts:20`, applied
  `app/build.gradle.kts:18`; it runs `ksp(libs.androidx.room.compiler)` and `kspTest(...)`.
- Language level and target: `app/build.gradle.kts:527-531` sets only `jvmTarget = JVM_17`. No `languageVersion`,
  `apiVersion`, `freeCompilerArgs`, `progressiveMode` or `allWarningsAsErrors` anywhere in the build scripts, so the
  language level is the compiler's default and moves with it.
- `gradle.properties:9` `android.builtInKotlin=false` and `:13` `android.newDsl=false` (why the standalone plugin is
  used); `:3` `kotlin.code.style=official`. None names a version.
- `credits/software.json:41-49` credits `org.jetbrains.kotlin:*` by pattern, with no `versions` entry and no NOTICE, so
  `verifyCreditsCoverEveryDependency` (`app/build.gradle.kts:807`) does not compare a Kotlin version. Read:
  `kotlin-stdlib-2.3.10.jar` and `kotlin-stdlib-2.4.21.jar` from Maven Central both carry no NOTICE or licence file, so
  the verifier's NOTICE check should not change either.
- CI's Robolectric cache key is `hashFiles('gradle/libs.versions.toml')` (`.github/workflows/ci.yml:126`), so any
  catalog edit, comments included, changes it.
- Outside the build: `STATUS.md:31` and `:339-340` describe Kotlin 2.3.10 and KSP "kept equal". A status document, not
  read by the build; it will be stale after the move and is left alone (named again under decided beyond scope).

### Mechanism prediction

Changing `kotlin` to 2.4.21 moves the Kotlin Android, Compose compiler and serialization plugins together to 2.4.21;
the app's `compileDebugKotlin`, `compileReleaseKotlin` and test compiles run the 2.4.21 compiler with the Compose and
serialization compiler plugins of the same version, and `kotlin-stdlib` on the runtime classpath rises to 2.4.21 (unless
something already pulls a higher one). KSP stays 2.3.10: KSP2 analyses sources with its own bundled analysis API, and
the Kotlin compiler's one-version-ahead metadata rule should let it read 2.4-compiled class files, so Room's processor
is predicted to run unchanged and generate the same code. The `:brouter` module is untouched. Unit tests run the same
classes against bytecode from the new compiler; the prediction is the same jobs green and the same counts.

Where it is likeliest to break, in order: (1) KSP 2.3.10 refusing, or warning about, the Kotlin 2.4.21 Gradle plugin;
(2) Room's KSP path reading 2.4 metadata through `kotlin-metadata-jvm` 2.2.0; (3) the lint job, whose Kotlin analysis
comes from AGP 9.3.1's lint rather than the catalog's Kotlin; (4) new deprecation warnings or a deprecation promoted to
an error in `app/src`. Any of these stops the work under the dispatch's stops.

The Robolectric cache is expected to hit exactly on B (unchanged catalog) and miss once on M, falling back to the
`robolectric-Linux-` restore key.

### Files this work touches

- `gradle/libs.versions.toml`: line 7's value, the comment at lines 3 to 6, and the comment at lines 46 and 47. `ksp`
  stays 2.3.10 if the build accepts it.
- `docs/audits/2026-11-30-kotlin-2-4-21-completion-report.md`: this file.

Nothing else. Not `docs/audits/README.md`, `docs/process/known-bugs.md`, `RECORD.md` or `STATUS.md`.

### Ordering note

B is the base commit itself: the branch was pushed at `f29db48a2` unchanged, and CI was started on it (run
`46440593321`, `head_sha` `f29db48a2`, created 2026-11-30T14:35:10Z) before this file was committed. This commit is
documentation only and sits between B and M, so M's tree differs from B's by this file and the catalog.

## 2. What landed

| Commit | What |
| --- | --- |
| `f29db48a2` | **B**, the base itself, pushed unchanged as `kotlin-2-4-21`. |
| `dc9e6240` | Section 1 of this report (documentation only). |
| `12c5bd87` | **M**: `gradle/libs.versions.toml` only. `kotlin` 2.3.10 to 2.4.21; the Kotlin comment rewritten to stay true; the KSP comment no longer claims the two stay equal. `ksp` stays 2.3.10. Nothing else moved. |
| this commit | Sections 2 onward of this report. |

No merge, no pull request. CI was started by hand (`workflow_dispatch`, empty test filter) on each.

## 3. The runs

**B**: run `46440593321`, `head_sha` `f29db48a2`, conclusion **success**. The build job's checkout printed `f29db48a2` and
the APK reports `versionName=1.0.5091+gf29db48a`.

| Job | ID | Result |
| --- | --- | --- |
| Build, test, publish APK | 141924252487 | success |
| Android lint (debug) | 141924252986 | success |
| Release compiles and packages (unsigned) | 141924253196 | success |
| The app builds and its tests pass with the Street map deleted | 141924253082 | success |
| Route-data cutter routes the same as the full square | 141924253088 | success |
| Map style checkers pass, ... | 141924252871 | success |
| Tile Worker serves what its tests say | 141924253036 | success |
| No debug-only sources on pre-main or main | 141924255366 | skipped (by design: the job runs only for main and pre-main refs, `ci.yml:74-78`) |

**M**: run `46444901065`, `head_sha` `12c5bd87`, APK `versionName=1.0.5093+g12c5bd87`.

- Attempt 1: every job as in B **except** the Street-map job (`141939595088`), which **failed on an outside error**:
  both test tasks stopped at dependency resolution, `Could not GET 'https://repo.maven.apache.org/maven2/org/robolectric/
  nativeruntime-dist-compat/1.0.18/nativeruntime-dist-compat-1.0.18.jar'. Received status code 429 from server: Too Many
  Requests`. Its build step had passed; no test ran ("No JUnit XML"). Per the dispatch, that job alone was rerun
  (`POST .../jobs/141939595088/rerun`), no commit pushed.
- Attempt 2: run conclusion **success**. Only the Street-map job ran again (`141957410426`, 15:24 to 15:47Z, checkout
  printed `12c5bd87`); the other jobs carry attempt 1's results (their start and end times are attempt 1's).

| Job | Attempt 1 ID | Result |
| --- | --- | --- |
| Build, test, publish APK | 141939594954 | success |
| Android lint (debug) | 141939595024 | success |
| Release compiles and packages (unsigned) | 141939594275 | success |
| Street map deleted | 141939595088 / rerun 141957410426 | failure (HTTP 429) / **success** |
| Route-data cutter | 141939595283 | success |
| Map style checkers | 141939594779 | success |
| Tile Worker | 141939595055 | success |
| No debug-only sources | 141939597156 | skipped |

## 4. Comparison, M against B

- **Jobs:** the same seven green and the same one skipped, after the one rerun above.
- **Test counts (build job, read from the JUnit XML in the `unit-test-report` artifact and from the workflow's own
  summary line):** B 1160 suites (1154 + 6 older-SDK), 7679 tests, 0 failures, 0 errors, 24 skipped. M identical:
  1160 suites (1154 + 6), 7679, 0, 0, 24.
- **Test cases:** one line per test case (`task, class, name, outcome`) extracted from each artifact's XML and sorted:
  **7679 lines for B, 7679 lines for M, `diff` empty**. Outcomes inside: 7655 pass and 24 skipped on each side, and the
  same 24 (the diff includes the outcome column).
- **Street-map job (workflow count line):** B `1154 suites: tests 7649, failures 0, errors 0, skipped 24`; M (rerun)
  identical. This job uploads no XML, so its case list was not diffed; the counts are.
- **Compile errors:** none in either run. No `e:` line in any of the four Gradle jobs' logs, B or M.
- **Lint:** `lint-results-debug.xml` has 15 issues in both, and the same issue IDs and severities.
- **New or changed compiler warnings** (warnings normalised per job, paths stripped, then diffed; the same changes
  appear in every job that compiles main sources):
  - five new `Expression is unused.` warnings in main sources, each on a bare trailing `Unit` line:
    `DataStoreBackupSchedulePreferences.kt:51, :74, :90, :99` and `FilePhotoStore.kt:180`;
  - one reworded test warning: `StyleExpressionEval.kt:96:28` `No cast needed.` became `Cast is redundant.`.
  - Count of normalised warning lines, build job: B 1666, M 1671 (the five above). Lint and release jobs: 30 to 35.
  - Nothing else changed, and no `app/src` file was edited.
- **That the new compiler ran:** **not shown by the log.** Neither run's log prints a Kotlin Gradle plugin or compiler
  version: `grep` for `2.3.10`, `2.4.20` or `2.4.21` over all four Gradle jobs' logs finds nothing in B or in M, and
  the Kotlin-related lines (`kspDebugKotlin`, `compileDebugKotlin`, the deprecated `kotlin.android` plugin notice) are
  the same set in both. Making the log print it would need a workflow change, which the dispatch rules out. Evidence
  from M's own artifact instead: the `kotlin.Metadata` `mv` on every class in each debug APK's dex, read with a dex
  reader (androguard 4.1.3, in the scratchpad):
  - B: the app's own classes (`com/zynergylabs/forager/`) `mv = 2.3.0` (3898 classes); `kotlin/` stdlib `2.3.0` (944).
  - M: the app's own classes `mv = 2.4.0` (3930 classes); `kotlin/` stdlib `2.4.0` (951).
  - Every other library's metadata versions and counts identical between the two. The APKs' file lists are identical.
  - So M's app code was compiled by a 2.4 compiler and M ships a 2.4 stdlib. That the patch is exactly 2.4.21 is
    **inferred** from the catalog, not read from a build output (metadata carries 2.4.0 for any 2.4 patch). Why M has
    32 more app classes carrying `kotlin.Metadata` was **not determined** (likely the new compiler's code generation;
    the APK file list does not change, since dex classes are not files).
- **Robolectric cache:** B **missed** both its exact key (`robolectric-Linux-a12c667c...`) and the `robolectric-Linux-`
  prefix (my prediction of an exact hit on B was wrong: there was no cache at all), downloaded, and the Street-map job
  saved that key. M's key (`robolectric-Linux-e39942ed...`) **missed once as expected** and was restored from B's key
  through the prefix; the build job then saved M's key, and the rerun Street-map job restored it exactly.

**Stated plainly: same.** Same jobs green, same counts, the same 7679 test cases with the same outcomes, no compile
error; five new warnings and one reworded warning, listed above. The one difference in a job result was the HTTP 429 on
attempt 1, an outside error that the rerun cleared.

## 5. What this does not show

Nothing here started the app on a phone. The last dex fault in this project showed only on the S22. A green CI run says
the app builds and its unit tests pass on the new compiler, and no more. Also not tested: a signed release build or a
Play build (the release job stops short of signing), R8 output on a device, and any instrumented test.

## 6. Disclosures

### Confirmed against inferred

- Confirmed (read): every premise check in section 1 with its file and line; both runs' job results, IDs and `head_sha`;
  the test counts and the case diff from the XML; the warnings diff from the logs; the metadata versions from the APKs;
  the cache lines from the logs.
- Inferred: that the compiler was exactly 2.4.21 (the catalog says so; the output says only "a 2.4"); that KSP 2.3's
  numbering is independent of Kotlin's (fits the Maven listing and the plugin's metadata; no KSP release note read);
  that the 429 was rate limiting on Maven Central and not the change (it is a download of an unchanged Robolectric
  artifact, and it passed on the rerun).

### Could not determine

- The Kotlin Gradle plugin or compiler version as the log prints it: the log does not print one, in either run.
- Why M's APK has 32 more app classes with `kotlin.Metadata`.
- Whether AGP 9.3.1 and Gradle 9.7.0 are inside JetBrains' published range for 2.4.21 (premise 6, not read); the build
  accepted them without a compatibility warning that differs from B.

### Premises that were wrong

- None of the dispatch's premises was wrong. Premise 3 holds with a newer KSP patch on Maven Central (2.3.14) than the
  planner may have seen, which does not change the work.
- My own prediction was wrong in one place: I expected B to hit the Robolectric cache exactly; it missed entirely.

### Decided beyond scope (for the planner to accept or reject)

- The first report is this file's first section, committed before any edit, instead of a message (the session's
  caller directed this; nothing could wait for a reply). B is the base commit itself, so the report commit sits
  between B and M; M's tree differs from B's by this file and the catalog.
- The comment wording in `libs.versions.toml` (both comments), including the owner's words quoted in the Kotlin one.
- Reran only the failed job, through the job rerun endpoint, rather than the whole run.
- Used a dex reader in the scratchpad to read `kotlin.Metadata` from the APK artifacts, as stand-in evidence for the
  compiler version the log does not print.
- Left `STATUS.md:31` and `:339-340` (Kotlin 2.3.10, KSP "kept equal") as they are: stale once this merges, but not in
  the files this dispatch lets me touch.
- The five new `Expression is unused.` warnings are left alone: each would be fixed by deleting a trailing `Unit` line
  in `app/src`, which is a source change the dispatch rules out, and they are warnings, not errors.
