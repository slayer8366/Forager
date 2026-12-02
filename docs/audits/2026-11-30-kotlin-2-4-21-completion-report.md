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

## 7. KSP 2.3.12 (dispatch 2026-11-30-03)

Hazel Cairnwright, app coder, a fresh session. Dispatch: `prompts/preserved/2026-11-30-03-ksp-2-3-12.md` on
`records-after-173` (at `5e3e68e9` when fetched), read from the file itself, with the dispatch it continues and RECORD
-2209 to -2212. Intent: RECORD -2212.

The owner's words, verbatim, as the dispatch carries them: asked what should happen with KSP before the merge, "Move
KSP to 2.3.12 first (Recommended)"; on the merge, "Ask me again when ready". Earlier: "Move Kotlin to 2.4.20", then
"2.4.21"; "Both on branches, one merge word". The "(Recommended)" label was the planner's (RECORD -2212).

This part of the section was written and pushed before any edit to the catalog, as the dispatch's step 1 asks.

### 7.1 Premise checks (before any edit)

1. **Confirmed.** `git ls-remote origin` at the start of this session: `kotlin-2-4-21` at
   `9cfdb2d7b5fac379bb75fe71e1fa0f284c1e343a` and `pre-main` at `f29db48a26641a0df79f8cf3bb4f080f617a0cfe`. Neither
   moved. The local branch was fast-forwarded to the remote head (`git merge --ff-only`).
2. **Confirmed.** `gradle/libs.versions.toml:9` is `kotlin = "2.4.21"` and `:52` is `ksp = "2.3.10"` (the comment on it
   is at `:48-51`). The plugin entry is `:138`, `ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }`; it is
   declared `apply false` at `build.gradle.kts:20` and applied at `app/build.gradle.kts:18`, and it runs
   `ksp(libs.androidx.room.compiler)` and `kspTest(...)` (`app/build.gradle.kts:568`, `:601`). Nothing else in the build
   scripts or `.github/workflows/ci.yml` names a KSP version.
3. **Confirmed.** Maven Central (`repo1.maven.org`), read 2026-11-30. `maven-metadata.xml` for
   `symbol-processing-gradle-plugin`, for the plugin marker `com.google.devtools.ksp.gradle.plugin` and for
   `symbol-processing-api` each list 2.3.0 to 2.3.14 with no gap and `<release>` 2.3.14 (lastUpdated 20261113183911
   and 20261113183917). At 2.3.12, HTTP 200 for the POM of `symbol-processing-gradle-plugin`, the plugin marker,
   `symbol-processing-api`, `symbol-processing-aa-embeddable` and `symbol-processing-common-deps`, and for the jar of
   each of the four that is not a marker. Several requests first got HTTP 429 and passed on a slow retry; none got a
   404 for an artifact that should exist. The 2.3.12 plugin's Gradle module metadata declares, like 2.3.10's, only
   `symbol-processing-api` and `symbol-processing-common-deps` at its own version, and no Kotlin dependency.
   **Note, not a stop:** Maven Central holds two later patches, 2.3.13 and 2.3.14. The owner's word is 2.3.12, and it
   is what this work carries out. The publisher's page below still calls 2.3.12 "the latest", so its statement covers
   2.3.12 and says nothing about 2.3.13 or 2.3.14.
4. **Confirmed.** KSP overview on kotlinlang.org (`kotlinlang.org/docs/ksp-overview.html`), section "Requirements",
   read 2026-11-30: "The latest KSP version, 2.3.12, supports the following dependency versions:" Kotlin Gradle plugin
   (KGP) "2.3.20–2.4.x"; Android Gradle plugin (AGP) "8.13.0 or later"; Gradle "8.13 or later. For Android projects,
   also check the AGP and Gradle compatibility table"; JDK "17 or later". This build: KGP 2.4.21
   (`gradle/libs.versions.toml:9`), AGP 9.3.1 (`:2`), Gradle 9.7.0 (`gradle/wrapper/gradle-wrapper.properties:3`), JDK 21
   in CI (`.github/workflows/ci.yml:108-112`). All four inside the stated range. The AGP and Gradle rows are open
   ended ("or later"), so they state a floor, not a tested ceiling.
5. **Read.** Sorrel's review, `docs/audits/2026-11-30-kotlin-2-4-21-review.md`: S1 (lines 347-351: KSP stays 2.3.10,
   the publisher states Kotlin 2.4 support for 2.3.12, the choice is the owner's), S2 (352-355: record that the
   compiled app changed: module name suffix, 32 suspend functions with their own state machine, Compose compiler output
   in 200 composable methods), S3 (356: the build job's warning totals are 1662 and 1667 `w:` lines, not 1666 and 1671).
   S1 is what the owner has now ruled on; S2 and S3 are done in this section's corrections.

Also read before predicting, from the publisher's source repository (`github.com/google/ksp`, raw files at the tags
`2.3.10` and `2.3.12`): both tags' `gradle.properties` carry `kotlinBaseVersion=2.3.20`, and the `aa` Kotlin base,
the compiler code KSP2 bundles to read source, is `2.4.20-dev-6138` in both (`gradle.properties` at 2.3.10;
`gradle/libs.versions.toml:9` at 2.3.12). That the tags are the sources of the Maven artifacts of the same number is
inferred from the names.

### 7.2 Mechanism prediction

The edit changes one value, so the KSP Gradle plugin, `symbol-processing-api`, `symbol-processing-aa-embeddable` and
`symbol-processing-common-deps` resolve at 2.3.12 instead of 2.3.10. Kotlin, the Compose and serialization compiler
plugins, Room and everything that ships in the APK stay where M had them. Because the KSP jars are inputs to
`kspDebugKotlin`, `kspDebugUnitTestKotlin` and their release twin, and CI starts with no Gradle home cache, those tasks
run again, and the Kotlin compiles after them run on their output.

Both KSP patches bundle the same analysis compiler (`2.4.20-dev-6138`), so the source KSP shows Room should be read the
same way. I predict Room's generated sources are the same as M's, and so the generated classes in K's debug APK are
instruction-identical to M's, with the same SQL statements and the same two schema identity hashes. Beyond Room, I
predict the app's compiled classes are the same as M's except where the build's own version string is embedded (the
version name carries the commit). I predict the same 1160 suites and the same 7679 cases with the same outcomes (7655
pass, 24 skipped) as M and B; the same 1667 `w:` lines as M in the build job, since KSP does not change what the Kotlin
compiler warns about in app sources; the same 15 lint issues. I expect no KSP line about a version mismatch.

Where it is likeliest to break, in order: (1) Room 2.8.4's processor against the 2.3.12 KSP API, which RECORD -2212
names as unknown (Room's processing library was built against an older KSP API); (2) a new KSP warning or deprecation
line in the log; (3) a 429 on the new downloads, an outside error. (1) or anything that asks another version to move
is a stop. The Robolectric cache key hashes the catalog (`.github/workflows/ci.yml:126`), so it misses once again and
falls back to the prefix.

### 7.3 Files this work touches

- `gradle/libs.versions.toml`: `:52`, the `ksp` value, and its comment at `:48-51`. Nothing else.
- This file: this section only, apart from the corrections the dispatch asks for, which are added here and do not
  rewrite earlier lines.

### 7.4 What landed

| Commit | What |
| --- | --- |
| `5baaace0` | Sections 7.1 to 7.3 of this report, before any edit. |
| `535eb446` | **K**: `gradle/libs.versions.toml` only. `ksp` 2.3.10 to 2.3.12, and its comment rewritten to name the publisher's statement and the owner's word. No other value line moved (`git diff 5baaace0 535eb446` is that one value and the comment). |
| this commit | Sections 7.5 onward. |

No merge, no pull request. A push to this branch does not start CI (`.github/workflows/ci.yml` runs on pushes to main,
pre-main and dev only), so CI was started by hand once, at 2026-11-30T17:26:10Z, with the `workflow_dispatch` call the
dispatch names and no test filter.

### 7.5 The run

**K**: run `46473294310`, `head_sha` `535eb446294d10b91e5453d1e558ade4815e968e`, attempt 1, conclusion **success**. No
job was rerun. Every Gradle job's checkout printed `535eb446...` (log lines 255 and 267 of each), and the build job's
APK reports `versionCode=5098 versionName=1.0.5098+g535eb446` (build job log line 793).

| Job | ID | Result |
| --- | --- | --- |
| Build, test, publish APK | 142040627339 | success |
| Android lint (debug) | 142040626927 | success |
| Release compiles and packages (unsigned) | 142040627023 | success |
| The app builds and its tests pass with the Street map deleted | 142040626492 | success |
| Route-data cutter routes the same as the full square | 142040627117 | success |
| Map style checkers pass, ... | 142040627241 | success |
| Tile Worker serves what its tests say | 142040626954 | success |
| No debug-only sources on pre-main or main | 142040629323 | skipped (by design, as in B and M) |

### 7.6 Comparison, K against M and B

Sources. K's job logs and artifacts (`unit-test-report` 15405497302, `app-debug-apk` 15406301746, `lint-reports`
15404273077) were downloaded for this section. So were M's and B's: M `unit-test-report` 15393012916,
`app-debug-apk` 15392828460, `lint-reports` 15392850180; B `unit-test-report` 15391706543, `app-debug-apk`
15390403995, `lint-reports` 15389886427; and the logs of build, Street map, lint and release jobs of B (141924252487,
141924253082, 141924252986, 141924253196) and M (141939594954, 141957410426, 141939595024, 141939594275). Each was read
with `gh api` REST into a new directory of my own scratchpad. Everything below marked **computed** was produced by my
own scripts from those downloads.

- **Jobs:** the same seven green and the same one skipped as in B and M. K needed no rerun.
- **Test counts, computed** from the JUnit XML in each `unit-test-report`: B, M and K each have 1160 suite files (1154
  `testDebugUnitTest` and 6 `testDebugUnitTestOlderSdks`) and 7679 tests, 0 failures, 0 errors, 24 skipped. In K, 7679
  `testcase` elements parsed, all distinct, equal to a raw count of `<testcase ` in the files and to each suite's own
  `tests` attribute. The workflow's own line in K's build job reads `total across 1160 suites` 7679, 0, 0, 24 (log
  line 4022).
- **Per-case list, computed.** One line per case (`task, class, name, outcome`), sorted: **7679 lines in each of B, M
  and K, and the three files are byte-identical** (each SHA-256 begins `662b942692a0b129`, the same digest the review
  reported for B and M). Outcomes: 7655 pass and 24 skipped on each side; the outcome column is part of each line, so
  the same 24 are skipped. The per-suite table (1160 lines) is identical between K and M too.
- **The comparison can fail (positive control).** I copied K's XML, turned one passing case
  (`AvailabilityScreenPlannedTripsBeforeSearchLandscapeTest`, "sightings still wait for a search, and are handed over
  once one has run") into a failure, and reran the same extraction: it reported 7654 pass, 1 failure, and `diff`
  printed exactly that one line on each side.
- **Street map job:** no XML is uploaded, so counts only. **Read**: K job 142040626492, log line 2559, `1154 suites:
  {'tests': 7649, 'failures': 0, 'errors': 0, 'skipped': 24}`, the same figures as B and M (RECORD -2210, and the
  review at line 154). Its cases were not compared one by one.
- **Compile errors:** none. **Computed**: no line of the form `<timestamp> e: ` in any of K's four Gradle job logs, nor
  in B's or M's.
- **Warnings.** How I counted: lines of the job log matching `^<timestamp> w: `, that is, the Kotlin compiler's own
  warning lines and nothing else. **Computed**: B build 1662, M build 1667, K build 1667; Street map B 1656, M 1661, K
  1661; lint and release jobs B 25, M 30, K 30 each. For M and K I also stripped the timestamp and the runner's
  workspace path from each line, sorted, and diffed: **the K and M warning lists are identical in all four jobs** (0
  differing lines). The five `Expression is unused.` lines and the reworded `Cast is redundant.` line are in K as in M.
  Other log lines mentioning warn, deprecat, incompatib or unsupported (not `w:` lines; timestamps, credential file
  names and durations normalised): 9 distinct lines in each of M and K, identical. No line from KSP about a version
  mismatch or anything else; KSP prints nothing but its task names.
- **Lint, computed:** `lint-results-debug.xml` has 15 issues in M and 15 in K, the same list by ID, severity, file and
  line.
- **K compiled and tested itself, read from K's logs:** every Gradle job printed "Gradle User Home cache not found.
  Will initialize empty." (line 336 or 337 of each), so no build output and no KSP jar came from a cache. Zero
  `FROM-CACHE` in any of K's four Gradle logs (computed). Build job: first Gradle call "43 actionable tasks: 43
  executed" (line 724), with `kspDebugKotlin` (655) and `compileDebugKotlin` (676) carrying no suffix; second call "38
  actionable tasks: 23 executed, 15 up-to-date" (2586), with `kspDebugUnitTestKotlin` (938),
  `compileDebugUnitTestKotlin` (939), `testDebugUnitTest` (2579) and `testDebugUnitTestOlderSdks` (2580) carrying no
  suffix. The 15 up-to-date tasks are tasks the first call of the same job had just run, the same shape as M (M build
  lines 722 and 2584). The set of `> Task` lines in K's build log equals M's (96 each, computed; the order differs only
  where tasks run in parallel). Release job: `kspReleaseKotlin` ran (line 657), "59 actionable tasks: 59 executed"
  (732). K's XML timestamps run 17:32:51Z to 17:48:08Z, inside K's build job window (17:26:15Z to 17:48:23Z) and hours
  after M's (15:05:44Z to 15:22:43Z), on host `runnervm0j63q` (computed). So K's results are not M's read again.
- **Robolectric cache:** K's key (`robolectric-Linux-bd9d37c2...`) missed, as predicted, and was restored from M's key
  (`e39942ed...`) through the prefix (build job lines 374 and 375); the build job saved K's key (line 4113).

**Stated plainly: K's test results are the same as M's and B's**, case for case, and its compiler warnings and lint
are the same as M's.

### 7.7 Room's generated code, K against M

**Sample:** every class in the 26 dex files of each debug APK whose name is under `com/zynergylabs/forager/` (6967 in M,
6967 in K); within those, the Room-generated set is every class whose outer name ends in `_Impl`, with its nested
classes: **154 in each, 11 of them top-level** (the two databases and nine DAOs). The test-only Room database that
`kspTest` generates is not in the APK and is not in this sample.

How: the review's dex reader, reused (see 7.10), which resolves every instruction's string, type, field and method
operand to its name and hashes each method's code, and a comparison script of my own. **Control:** the same script on B
against M reproduces the review's figures exactly (6935 classes in both, 5934 identical and 1001 changed; 33949 methods
identical and 1325 changed; 152 of 154 `_Impl` classes identical), so it can tell two builds apart.

**Computed, M against K:**

- **All 154 Room-generated classes are identical instruction for instruction.** Their 1247 string constants are the
  same, method by method.
- **SQL statements:** 157 constants that begin with an SQL keyword as a whole word (SELECT, INSERT, UPDATE, DELETE,
  CREATE, DROP, ALTER, PRAGMA, WITH), the same 157 in M and K.
- **Schema identity hashes:** the two hashes in the `room_master_table` inserts are the same in M and K
  (`e36ca2f5...` and `e8c001f1...`), as are the two other 32-hex constants in those classes.
- **The whole app:** 6965 of 6967 app classes are identical; 35821 of 35823 methods in both are identical. The two that
  differ are `AppUserAgent.forThisApp()` and `AvailabilitySettingsUiKt.BuildIdentityFooter(...)`, each in one
  instruction, the build's own version string (`1.0.5093+g12c5bd87` in M, `1.0.5098+g535eb446` in K). The APKs have the
  same 661 entries; four differ in content: `AndroidManifest.xml` and three dex files. In each of those three dex files
  the only differing strings are that version string and D8's per-class checksum list, in which exactly one class
  differs per file: `AvailabilitySettingsUiKt`, `AppUserAgent` and `BuildConfig`. Standard library inside K reads
  2.4.21 from `KotlinVersionCurrentValue.get()`, as in M.

**A note on the review's SQL figure.** The review gives 174 SQL statements (line 284). Its rule matched a keyword
without a word boundary, and reproducing it I get 174 on M; the 17 extra are the column-name constants
`createdAtEpochMillis` and `updatedAtEpochMillis` (matching CREATE and UPDATE). By a word-bounded rule the figure is
157. Its conclusion, that the statements are the same in B and M, holds under either rule (computed). This is a note,
not a correction of the review, which is not mine to edit.

### 7.8 Corrections to sections 4 and 6 (added; the old lines are left as written)

- **S3, warning totals.** Section 4 gives "Count of normalised warning lines, build job: B 1666, M 1671" and "Lint and
  release jobs: 30 to 35". Those figures do not reproduce. Counting the Kotlin compiler's `w:` lines in each job log
  (as in 7.6), the build job has **B 1662 and M 1667**, as the review counts (`docs/audits/2026-11-30-kotlin-2-4-21-review.md`,
  lines 292 and 321-325) and RECORD -2210 records; the lint and release jobs have **B 25 and M 30**. The review's other
  rule (`w:`, `WARNING:` and `warning:` lines together) gives the 30 and 35 for lint. The difference of five, and the
  five lines themselves, stand. K: 1667 in the build job, 30 in lint and release.
- **S2, what "same" means.** Where section 4 says "Stated plainly: same", it means the same test results: the same jobs
  green and the same 7679 cases with the same outcomes. It does not mean the same compiled app. The Kotlin move
  changed the compiled app: by the review's computation (review section 3, lines 211-232), 1001 of 6935 app classes
  differ between B and M, because the module name changed (every `internal` name's suffix, 287 methods), the Compose
  compiler moved with the pin and changed its output (200 of 1749 composable methods), and 32 suspend functions now get
  their own coroutine state machine (the 32 extra classes, which section 4 left undetermined). My own run of the same
  reader reproduces the 1001 and 1325 figures (7.7). Those changes are what a phone has not yet run. The KSP move adds
  nothing to them: K's compiled app is M's apart from the version string (7.7).
- Section 6's "Could not determine" items on the 32 classes and on JetBrains' range are now answered by the review
  (sections 3 and 4 there), not by me.

### 7.9 The mechanism prediction, scored

- KSP and the compiles after it ran again, from no cache: **held** (7.6).
- Room's generated code the same as M's, with the same SQL and identity hashes: **held**, all 154 classes identical
  (7.7).
- The rest of the app the same as M's apart from the embedded version string: **held** (7.7). I named the version
  name; the differing places are `BuildConfig`, the user agent and the build footer.
- The same 7679 cases and outcomes, the same 1667 warnings, the same 15 lint issues, no KSP mismatch line: **held**.
- Where it might break: none of the three happened. Room 2.8.4's processor accepted KSP 2.3.12 with no warning.
- The Robolectric cache missing once and restoring through the prefix: **held**.
- One thing the prediction did not foresee: no log line names the KSP version at all, so "2.3.12 ran" is inferred
  (7.10).

### 7.10 Disclosures

**Confirmed against inferred.**

- Read or computed: the premises (7.1); the run, jobs, conclusions and checkouts; the counts and the three-way
  per-case identity; the warning, lint and task-list comparisons; the APK comparison.
- Inferred: **that KSP 2.3.12 is what ran.** No log prints a KSP version (`grep` for `2.3.12`, `2.3.10`,
  `symbol-processing` and `devtools.ksp` over all eight M and K Gradle job logs finds nothing), and KSP ships nothing
  into the APK. What supports it: K's checkout is `535eb446`, whose catalog says 2.3.12; every job started with an
  empty Gradle home, so the plugin was resolved from the catalog in that checkout. The output being identical to M's is
  consistent with that and cannot by itself tell the two KSP patches apart, since both bundle the same analysis
  compiler (7.1). That the KSP tags I read on GitHub are the sources of the Maven artifacts is inferred from their
  names.

**Could not determine.**

- The KSP version as a printed fact (above).
- The Street map job's cases one by one (no XML uploaded).
- The test-only Room database's generated code (not in the APK). Its tests passed in K.
- The release build's bytecode (only the debug APK is uploaded; `kspReleaseKotlin` and `compileReleaseKotlin` ran and
  passed).
- Anything on a phone, a signed release, R8 output or an instrumented test. Nothing here started the app on a phone.
- Whether the publisher's support statement covers 2.3.13 and 2.3.14, which Maven Central also lists; the page names
  2.3.12 as the latest.

**Premises that were wrong.** None. Premise 3 holds with two later patches on Maven Central (2.3.13 and 2.3.14); the
owner's word is 2.3.12 and that is what was done.

**Decided beyond the dispatch (for the planner to accept or reject).**

- Reused the review's dex reader (`scratchpad/sorrel/scripts/dex.py`, read in full before use; my copy has the same
  SHA-256) rather than writing a third. Its independence from the review is therefore none; the control in 7.7 shows
  it discriminates. The JUnit case extractor, the comparison script and the D8-marker script are my own. All M and B
  data cited was downloaded again by me, not taken from the review's scratch.
- Compared the whole app, not only Room's classes, because it cost nothing more and shows the KSP move added no
  compiled change.
- Recorded the review's SQL count rule (174 against 157) as a note in 7.7. It does not change the review's conclusion.
- The wording of the `ksp` comment in `gradle/libs.versions.toml`, including its quotation of the publisher's page.
- `STATUS.md:31` and `:339-340` stay stale once this merges (KSP now 2.3.12 as well); left alone, as the dispatch rules
  out that file.
