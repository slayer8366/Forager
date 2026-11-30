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
