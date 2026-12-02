# NavigationWords into `:shared`: independent review (dispatch 2026-12-01-02)

Sorrel Tally's role, a fresh session on a different model from the coder's. Under review: dispatch
`prompts/preserved/2026-12-01-02-shared-navigation-words.md` and RECORD -2226 on `records-after-173`, and the coder's report
`docs/audits/2026-12-01-shared-navigation-words.md` on this branch at `d62d9c54a`. I merge nothing and open no pull request.
CLAUDE.md on `pre-main` governs, including its rule on the Restricted Object; nothing here touches it.

Each claim is marked **read** (file, line, log line), **computed** (my own code on downloaded data) or **inferred**.

## 0. Baseline confirmed (read)

`git ls-remote` at the start: `shared-navigation-words` `d62d9c54a`, `shared-navigation-words-revert` `ba4794cb5`,
`shared-soil-moisture` `efbe5bf52`, `pre-main` `d521afd2a`. All match the dispatch and the report; nothing moved. No stop.

## 1. Mechanism prediction (written after reading the dispatch and report, before any download or computation)

A pure rename into a module on the same package changes no bytes of source, so I expect: an empty per-case difference
(7679 rows, one outcome set), the six classes moving from an app dex file to the dex file that holds only the two soil
classes, the class-name set of the APK unchanged, four dex files plus the manifest differing (the moved-from dex, the
moved-to dex, the version-bearing `AppUserAgent` and `BuildConfig`), and the planted 10 to 11 edit turning red exactly the
cases that put 10 degrees on a band edge. I also expected `Turn` to be the one class that changes, since it is the only
data class, and to lose the Compose compiler's stability field. Scored in section 6.

## 2. Answers

### Q1. The move commit: exactly a byte-identical rename (holds)

- `git diff -M100% --summary efbe5bf52 24fca8317`: one line, `rename {app/src/main/java => shared/src/commonMain/kotlin}/com/zynergylabs/forager/app/domain/NavigationWords.kt (100%)`, 0 insertions and 0 deletions. (read)
- SHA-256 of the file at `efbe5bf52` (in `app/`) and at `24fca8317` (in `shared/`): both
  `c5592d40f09369acd1df2578dca32e9d43191d3dbe918c14bb95481742cc6a1a`. (computed)
- `git diff --stat -M efbe5bf52 origin/shared-navigation-words`: two entries, the rename and
  `docs/audits/2026-12-01-shared-navigation-words.md` (318 insertions). The three commits are `214c43d55` (report only),
  `24fca8317` (the rename), `d62d9c54a` (report only: 154 insertions after the move commit, none under `shared/`). No build
  file, test, version or workflow changed. (read)
- `git rev-parse 24fca8317:shared` = `3b2cb9ef45347984c765dcdd264b0678ef8ea2c1`, as the report says; the head's `shared/` tree is
  the same, since the head commit touches only the report. (computed)
- Every commit on the branch since the base carries the single trailer `Co-Authored-By: Claude <noreply@anthropic.com>`, no model
  name. (read)

### Q2. The per-case comparison and the baseline (holds; the baseline choice is sound)

Downloaded `unit-test-report` from run 46821929688 (artifact 15577197754) and run 46826243937 (artifact 15579910171), my own
extractor (`-I`, task from the directory, class and name from each `testcase`, outcome from `failure`/`error`/`skipped`):

- Baseline 7679 cases, move 7679 cases; 7679 distinct on each side; 1160 XML files on each side. Outcomes identical:
  7655 pass in `testDebugUnitTest`, 24 skipped in `testDebugUnitTestOlderSdks`. Rows only in either side: 0 and 0; the sorted
  multisets are equal. "7679 cases identical" is right. (computed)
- Control, same script: flipping one outcome and deleting one row of the baseline gives a difference of 2 and 1 rows, so the
  comparison can fail. Positive control on real data: baseline against the planted run's XML differs in exactly 5 rows (Q3).
  (computed)
- **Baseline choice.** Run 46818594219 is a `pull_request` run, which builds GitHub's merge of the head into `pre-main`.
  `git merge-base --is-ancestor origin/pre-main efbe5bf52` returns 1 (not an ancestor), so that tree is not `efbe5bf52`'s. Run
  46821929688 is a `workflow_dispatch` run of this branch at exactly `efbe5bf52` (API: head_sha `efbe5bf52`), the same trigger
  and workflow as the move run, so the two differ only in the move. The dispatch allowed this ("else start one on the branch
  at its base"). A fresh run is the sounder baseline here, not a weaker one. (read, computed)
- Side note, not the coder's doing: run 46818594219 is now at attempt 2 and `in_progress` (started 10:16 UTC on 2026-12-02), so
  someone is re-running PR #517's check; its result was not available to me and I did not rely on it.
- The baseline's own attempt 1 lint failure (job 143257521566, line 690 to 693): "Could not GET
  'https://repo.maven.apache.org/.../nativeruntime-dist-compat-1.0.18.jar'. Received status code 429 from server: Too Many
  Requests" at `:app:generateDebugUnitTestLintModel`. That is an outside error read from the log, not inferred. The lint rerun
  (job 143268035031) is green. (read)

### Q3. The planted run (holds)

- `git diff 24fca8317 origin/shared-navigation-words-revert`: one line, `TURN_SLIGHT_FROM_DEGREES = 10` becomes `= 11`, in the
  moved file under `shared/`; nothing else. Head `ba4794cb5`. (read)
- No compile error: zero lines matching ` e: ` in job 143258731804's log; `:shared:compileKotlinJvm` (line 651),
  `:shared:jvmJar`, `:app:compileDebugKotlin` (687) and `:app:compileDebugUnitTestKotlin` (965) print unsuffixed, "46 actionable
  tasks: 46 executed" (735), a fresh runner with no stale XML to leak (the CLAUDE.md stale-revert failure mode needs a local,
  reused build directory; CI checks out clean). The run "7655 tests completed, 5 failed, 24 skipped" (2622). (read)
- The five failures, from the log (lines 2607 to 2619) and from the XML (computed): `NavigationWordsTest` "G2, the card's turn
  line reads the degrees alone, no turn words" (`:34`), "the band is chosen on the rounded degrees ..." (`:76`), "each band
  starts at its own constant ..." (`:56`), "out-of-range input wraps ..." (`:93`), "the owner's two examples read as the owner
  wrote them" (`:40`). The baseline-versus-planted diff is exactly these 5 rows, pass to fail, and nothing else. Each is a case
  that tests 10 degrees ("slight left 10" now "ahead 10", or `SLIGHT` now `AHEAD`); none belongs to a different edit. Messages are
  specific to this edit ("expected:<[slight left] 10°> but was:<[ahead] 10°>" in the coder's report; I read the line numbers
  from the log and the diff of rows from the XML, and did not re-open each message string). (read, computed)
- The two reruns. (a) Baseline lint attempt 1: outside, see Q2, 429 from Maven Central named in the log. (b) Planted release job
  143258731759: fails at configuration, "Build file .../build.gradle.kts line: 15 ... Plugin [id: 'org.jetbrains.kotlin.android',
  version: '2.4.21', apply: false] was not found ... could not resolve plugin artifact" (log lines 583 to 586), before any module
  is configured, so neither `shared/` nor the planted edit is involved; the single-job rerun (143268794352) is "BUILD
  SUCCESSFUL" on the same commit. The log does not name an HTTP status, so "outside" is inferred from the same commit
  passing on a rerun, as the first piece's review also concluded for the same signature. Both judgements stand. (read, inferred)
- The real branch holds the unchanged file (Q1 hash); the revert branch exists only on the remote and was not merged. (read)

### Q4. Class location and dex from the uploaded APK (holds)

Downloaded `app-debug-apk` from both runs (different files: SHA-256 `1e950a7c...` and `5b1d8acc...`). `dexdump -h` from
build-tools 37.0.0 over every `classes*.dex`:

- Both APKs have 27 dex files and 46341 classes, and the sorted list of (class name) is identical. (computed)
- Baseline: `domain/DistanceKind`, `NavigationWordsKt`, `NavigationWordsKt$WhenMappings`, `Turn`, `TurnBand`, `TurnSide` are in
  `classes12.dex` (3326 classes); `SoilMoistureLevel` and `SoilMoistureScale` alone in `classes2.dex`. Move: the same six are in
  `classes2.dex`, which then holds exactly 8 classes (those six and the two soil classes); `classes12.dex` holds 3320. (computed)
- Per-entry CRCs (`unzip -v`): only `classes12.dex`, `classes18.dex`, `classes19.dex`, `classes2.dex` and `AndroidManifest.xml`
  differ out of the APK's entries; `classes27.dex` (where `kotlin/KotlinVersion` lives, per the report) is byte-identical
  (`cmp`). So the standard library's dex is unchanged; the resolved-version line from `:app:dependencies` I did not re-run. (computed)
- Not in `:app`'s own classes: CI uploads no build folder, so this cannot be read from CI. The APK shows the classes in the
  `:shared` dex position and the source is gone from `app/src`; the coder's local jar listing I did not reproduce. That the
  classes come from `:shared` is therefore shown for the APK (where a class lives in dex 2 beside only `:shared` classes) and
  not independently for the intermediate class folders. (inferred from read)

### Q5. `Turn` lost `$stable` and its `<clinit>` (confirmed; no behaviour change that I can find)

- `dexdump -d` of `Turn`: baseline (`classes12.dex`) has a field `$stable` (`PUBLIC STATIC FINAL`, 0x0019) and a `<clinit>` whose
  body is a single `return-void` (1 code unit); after the move (`classes2.dex`) neither exists, and the instance fields
  `band`, `degrees`, `side` and the methods are unchanged in kind. Confirmed. (computed)
- Cause: `:shared` is built without the Compose compiler plugin (`shared/build.gradle.kts` has no Compose reference, by
  `git grep`), so it emits no stability field and no `@StabilityInferred` marker. (read)
- Who reads `Turn` in Compose code: nobody. `turnFor`, `turnWords`, `turnDegrees` and `turnText` are not called from any
  `@Composable` or from any file outside `NavigationWords.kt` and its own test, except `turnText`, which takes a `Float` and
  returns a `String` (importers: `ApproximatePositionHud.kt:15`, `NavigationHud.kt:25`, `NavigationReadout.kt:21`).
  `git grep -w "turnFor|turnWords|turnDegrees"` outside the file, the `nextturn` package and `NavigationWordsTest.kt`: no hit.
  `Turn` is a local value inside `turnText`; no composable parameter or state holds it. (read)
- What stability means here: the Compose compiler uses it to decide whether a composable can be skipped when its arguments are
  equal. A class from a module compiled without the plugin has no stability information and is treated as unstable. That could
  cost skipping only for a composable that takes a `Turn` as a parameter, and there is none. `TurnBand`, `TurnSide` and
  `DistanceKind` are enums, which the compiler treats as stable regardless. `DistanceKind` is the only moved type that
  composables name (imports in six `ui/availability/` files, parameter use in `NavigationCardTopLineFit.kt:63`), and is an enum.
  (read, inferred from the plugin's documented rule, which I did not re-read)
- Judgement: not a behaviour change today. It is a standing trap for the future: a composable that later takes a `Turn` (or any
  other class moved into `:shared`) would silently recompose more. The coder said this for the first piece; it is worth one line
  in the iOS-facing notes. Could not determine: nothing beyond the above.

### Q6. The premises the coder called wrong (all confirmed)

- **Constants public, not private** (confirmed): `NavigationWords.kt:35` to `:38`, `const val TURN_SLIGHT_FROM_DEGREES = 10`,
  `TURN_PLAIN_FROM_DEGREES = 45`, `TURN_SHARP_FROM_DEGREES = 135`, `TURN_BEHIND_FROM_DEGREES = 170`, no modifier, so public. No file
  outside this one names them (`git grep` over `app/src/main`, `app/src/test`, `app/src/androidTest`: only the test's literals,
  none by name). (read)
- **17 files, six real users** (confirmed): a word search over `app/src/main` at `efbe5bf52` returns 18 files, 17 besides this
  one, as the dispatch says. Six in `domain/nextturn/` declare their own `TurnSide` (`NextTurn.kt:40`) and `TurnBand`
  (`NextTurn.kt:46`) in package `domain.nextturn`, plus `NextTurn.Turn` (`:27`). Five `ui/` files match `turnText` as a property
  or `NextTurn.Turn`; `EntryContentsPanel.kt:282` matches the English word. The importers of `domain.DistanceKind`/`turnText` are
  exactly six, all in `ui/availability/`: `ApproximatePositionHud.kt:14-15`, `NavigationCardStatusPlace.kt:3`,
  `NavigationCardTopLineFit.kt:3`, `NavigationHud.kt:24-25` (KDoc use only), `NavigationInfo.kt:38`, `NavigationReadout.kt:20-21`.
  No file in package `domain` uses the names without an import (`grep -l` over `domain/*.kt`: none). (read)
- **Test files** (confirmed): `NavigationWordsTest.kt` has 8 `@Test` (`git grep -c`). A word search over `app/src/test` and
  `app/src/androidTest` gives 25 other files, 11 with `@RunWith`, not 23 and 10. By import, only
  `ui/availability/NavigationCardTopLineFitTest.kt:3` uses `DistanceKind`. (read)

### Q7. Anything blocking a merge after `shared-soil-moisture`

See the verdict.

## 3. Other checks I ran

- **Gradle jobs.** Zero ` e: ` lines in every log I downloaded (twelve jobs across the baseline, move and planted runs) and no
  `konan` line. The move run's build job (143271924952) prints `:shared:compileKotlinJvm` (658), `:shared:jvmJar` (662),
  `:app:compileDebugKotlin` (694), "46 actionable tasks: 46 executed" (742), as the baseline (143257521490: lines 650, 654, 686,
  734). The test call is "41 actionable tasks: 24 executed, 17 up-to-date" in both. (read)
- **Verifiers.** Both "Verified: no test-only class or manifest entry in app-debug.apk." and "Verified: credits/software.json covers
  all 193 modules on releaseRuntimeClasspath, and reproduces all 2 NOTICE files they carry." print in the baseline build job
  (lines 725 and 728), the move build job (733 and 736), the move Street job (780 and 783) and the planted build job (726 and 729). (read)
- **Not re-derived by me:** the lint comparison (15 issues identical), the Street counts, and the `:app:dependencies` stdlib line.
  I read only that lint, release, Street and the other jobs are green in the move run (all seven jobs success, the usual job
  skipped, by the API). (read)
- **Trial merge** (`git merge-tree`, no ref written): `origin/pre-main` with `origin/shared-navigation-words` merges with no
  conflicts. (computed)

## 4. Verdict

**Blocking: none.** The move is a byte-identical rename, the CI evidence reproduces from the artifacts, the planted run bites with
exactly the cases the edit can produce, and nothing differs in behaviour I can find.

**Should-fix**
1. **Stale path in a source comment.** `app/src/main/java/com/zynergylabs/forager/app/ui/availability/NavigationHud.kt:89`
   says "bands in `domain/NavigationWords.kt`", a path that no longer exists under `app/`. The dispatch forbade changing any
   other source, so the coder was right to leave it; it is for the owner or a later move to correct (the file now lives at
   `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/NavigationWords.kt`). The same old path appears in
   `docs/ui/2026-10-07-data-b-track-nav-report.md:55,120,178` and two audit reports; those are dated records and should stay as
   written (a later record supersedes them rather than editing them).
2. **The coder's local-only evidence.** Where the report says the classes are not in `:app`'s own class folder, and that the
   resolved `kotlin-stdlib` is unchanged, it rests on the coder's local runs (report section 3, items 3 and 4). I confirmed the same
   outcome from the CI APKs (Q4), not the intermediate class folders. Nothing is wrong; the claim is just not reproducible from CI
   artifacts, and the report says so.

**Notes**
- The `TurnBand` and `TurnSide` simple names exist in both `domain` (moved) and `domain.nextturn` (not moved). Harmless for Kotlin
  (different packages); the coder's note for the iOS side is right to raise it, since both would collide in Swift's exported
  names if `nextturn` is ever shared.
- `Turn` losing `$stable` is a standing trap (Q5).
- PR #517's own check is being re-run (attempt 2, in progress at review time); this branch is independent of its outcome except
  that it must merge after it. Held by the owner for a device check per the task; this branch adds nothing that needs a device.
- What this does not show, which the coder stated and I agree with: anything on a phone; iOS compilation (iosArm64 and
  iosSimulatorArm64 are disabled on the Linux CI, so the iOS half is the other repository's).

**One-line answers.** Does the evidence support merging this branch after #517? Yes, with no blocking finding. Merging is the
owner's separate yes.

## 5. Could not determine

- Whether the Compose compiler's treatment of out-of-module classes could matter for a future composable (documented rule, not
  re-read from the publisher in this session).
- The planted release job's outside cause beyond "same commit passes on rerun" (no HTTP status in its log).
- Whether any non-CI tool resolves the KDoc links to `:app` declarations from `:shared` (no Dokka in any build file, as the coder
  found; I did not re-grep for it).
- The lint, Street and stdlib figures beyond the green results (section 3).

## 6. Prediction scored

Held: empty per-case difference; the class move from `classes12.dex` to `classes2.dex`; the class-name set unchanged; four dex
files and the manifest differing; the planted run red in exactly five rows. `Turn` was the one class that changed, losing its
stability field, as predicted. Not predicted: the PR run's attempt-2 re-run in progress, and the stale comment path in `NavigationHud.kt:89`.
