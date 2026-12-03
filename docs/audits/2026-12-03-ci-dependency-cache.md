# CI caches dependencies: pre-build report (dispatch 2026-12-03-02)

Hazel Cairnwright, coder. Dispatch `prompts/preserved/2026-12-03-02-ci-dependency-cache.md` (on
`records-after-173`); intent RECORD -2242; the owner's word, RECORD -2241, verbatim: "Go ahead and cache
dependencies in CI to end those". This section was written and pushed before any workflow file changed.

## 1. Base

`ci-cache` is cut from `origin/pre-main` at **e2e7e3f18** (the merge of PR #519), fetched 2026-12-03. The
baseline run is `pre-main`'s push run at that commit, **47027925628**, success on attempt 1, all 8 jobs.

## 2. What each job downloads, and from where

Read from `.github/workflows/ci.yml` at e2e7e3f18, `settings.gradle.kts`, `gradle/wrapper/gradle-wrapper.properties`,
`scripts/setup-android-sdk.sh`, and the baseline run's job logs.

| What | Host | Fetched by | Jobs |
| --- | --- | --- | --- |
| Gradle 9.7.0 distribution | services.gradle.org (`gradle-wrapper.properties:3`) | the wrapper, first `./gradlew` | build, street-removable, lint, release-compile; each logs "Downloading https://services.gradle.org/distributions/gradle-9.7.0-bin.zip" in run 47027925628 |
| Plugins (AGP, Kotlin Android, KSP, ...) and their markers | Google Maven, Maven Central, Gradle Plugin Portal (`settings.gradle.kts:2`-`:6`) | Gradle, at configuration | the four Gradle jobs |
| Library dependencies, test dependencies (Robolectric's own jars such as `nativeruntime-dist-compat`, JUnit, Compose UI Test), lint jars, bundletool | Google Maven, Maven Central (`settings.gradle.kts:9`-`:13`) | Gradle, at configuration or when a task's classpath resolves | the four Gradle jobs; each job only what its tasks resolve |
| Robolectric's android-all (instrumented) jars | Maven Central by default (unverified: Robolectric's runtime fetcher, not Gradle) | Robolectric, at test run time, into `~/.m2/repository/org/robolectric` | build, street-removable |
| Android SDK: command-line tools, platform-tools, platform 37.1, build-tools 37.0.0 | dl.google.com (`setup-android-sdk.sh:8`, `:45`-`:48`) | the repo's script | the four Gradle jobs |
| JDK 21 | none: "Resolved Java 21.0.13+2 from tool-cache" (run 47027925628, build job) | setup-java | the Gradle jobs and route-cutter |
| npm packages | registry.npmjs.org | `npm ci` | map-style, pmtiles-worker |
| BRouter 1.7.10 jar; map-style assets | github.com, codeload.github.com (`fetch-brouter.sh:11`, `fetch-assets.sh:28`-`:37`) | scripts | route-cutter, map-style |

## 3. The failures this is meant to end

The planner counted seven across Forager and Forager-iOS (RECORD -2241). Reading every failed job of every
`CI` run attempt in this repository created 2026-12-01 onwards (19 runs) gives more instances than that, of two
kinds. Every one is an outside download failing inside Gradle; none is a test result. (Other failed jobs in
that window are test failures on `-revert` branches, planted on purpose, and Room 3's test leak; not listed.)

**Kind A, Maven Central 429** on `org.robolectric:nativeruntime-dist-compat:1.0.18`'s jar from
repo.maven.apache.org ("Received status code 429 from server: Too Many Requests"), while resolving
`:app:debugUnitTestRuntimeClasspath`:

| Run, attempt | Job | Branch / event |
| --- | --- | --- |
| 46818594219 a1 | Android lint | `shared-soil-moisture` PR #517 |
| 46821929688 a1 | Android lint | `shared-navigation-words` dispatch |
| 46969349303 a1 | build; street-removable | `shared-civil-twilight-revert` dispatch |
| 46969343719 a2 | street-removable | `shared-civil-twilight` dispatch |
| 47008483574 a1 | build | `shared-civil-twilight` PR #519 |
| 47047940794 a1 | street-removable | `room3` PR #520 |

**Kind B, plugin not found**: "Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21', apply: false] was not
found in any of the following sources" at `build.gradle.kts:15`, in under a minute, no HTTP status and no cause in
the stack trace:

| Run, attempt | Job | Branch / event |
| --- | --- | --- |
| 46818594219 a1 | build | PR #517 |
| 46822291365 a1 | release-compile | `shared-navigation-words-revert` dispatch |
| 46864422610 a1 | release-compile | `pre-main` push |
| 46867910705 a1, a2 | street-removable | PR #518 |
| 46969343719 a1 | lint; build; street-removable | `shared-civil-twilight` dispatch |
| 47012968136 a1 | build | `room3` dispatch |
| 47042369741 a1 | street-removable | `room3` dispatch (the fungi-test run) |

**Which a warm Gradle User Home would have prevented.** Kind A: all of them. The jar is a Gradle-resolved module;
once it is in `~/.gradle/caches/modules-2` with a fixed version, Gradle does not contact the repository for it again.
The existing `~/.m2/repository/org/robolectric` cache (section 4) could not have helped: that directory holds what
Robolectric fetches at run time, not what Gradle resolves. Kind B: inferred, not shown. The cause of the failure is
not known (RECORD -2230: "Cause not determined"). A fixed-version plugin marker that is already in the module cache
is served from it without a network request, so if the cause is any network or repository answer, a warm cache
removes it. If the cause were something else, the cache would not. The warm `--offline` run (step 3) shows
whether plugin resolution needs the network at all once warm.

Forager-iOS's failures are in that repository's own workflows. Nothing here changes them.

## 4. What is cached today, and why it misses

- **`gradle/actions/setup-gradle` v6.3.0** in four jobs (`ci.yml:117`, `:564`, `:644`, `:695`). Its
  `cache-read-only` input defaults to `github.ref_name != default_branch` (the action's `action.yml` at the pinned SHA
  67621b12). The default branch is `main`; work lands on `pre-main`. So every run except a push to `main` reads and
  never writes. Baseline build job: "cache-read-only: true", "Gradle User Home cache not found. Will initialize empty.",
  and at the end "Cache is read-only: will not save state". No Gradle cache entry exists in the repository today
  (`gh api repos/slayer8366/Forager/actions/caches`: 12 entries, all `robolectric-*`). The comment at `ci.yml:115`-`:116`
  ("a PR run reads a warm cache without poisoning it") is true only of a cache nobody writes.
- **`actions/cache` for `~/.m2/repository/org/robolectric`** (`ci.yml:124`, and `:565` in street-removable), key
  `robolectric-<os>-<hash of gradle/libs.versions.toml>`. It hits (baseline: "Cache hit for: robolectric-Linux-bd9d37...",
  ~622 MB). It writes on **every** event on a miss, PRs included, so each branch or PR that changes the version catalog
  stores its own 622 MB copy: 12 entries, **7.83 GB** of the repository's 10 GB (`actions/cache/usage`,
  2026-12-03 ~07:00Z). Any Gradle cache added beside that pushes the total over 10 GB and starts eviction.

## 5. GitHub's cache scope, by event

A run can restore entries from its own ref, from the default branch (`main`), and for a pull request also from the
base branch; it saves only to its own ref.

- **Push to `pre-main`**: reads `pre-main`'s and `main`'s entries; writes `pre-main`'s.
- **PR into `pre-main`**: reads `refs/pull/N/merge`'s, `pre-main`'s and `main`'s. Anything it wrote would be readable
  only by later runs of the same PR.
- **`workflow_dispatch` on branch X** ("Run this branch"): reads X's and `main`'s, **not `pre-main`'s**; writes X's.
  Readable later by X's own runs and by PRs whose base is X.

So a cache written on `pre-main` reaches every PR into `pre-main` (where #517, #518, #519 and #520 failed) and
`pre-main`'s own push runs, but not a dispatch run on a working branch unless that branch writes its own.

## 6. Design (step 2)

1. **Who writes.** `cache-read-only: ${{ github.event_name == 'pull_request' }}` on all four `setup-gradle` steps:
   pushes (`main`, `pre-main`, `dev`) and `workflow_dispatch` runs write, each only to its own ref; pull requests only
   read. No PR run writes anything another ref reads. A dispatch run's entry is read by that branch and by PRs
   based on it; those are a collaborator's own pushed branches, the same trust as the code the PR runs. Dispatch
   runs need to write so that "Run this branch", which cannot see `pre-main`'s entry, can go warm on its second
   run, and so that this change can be shown warm before it is merged.
2. **Robolectric's jars, same rule.** The one `actions/cache` step becomes `actions/cache/restore` (always) plus
   `actions/cache/save` (not on `pull_request`, only on a miss), at the same pinned SHA 55cc8345 (v6.1.0), with
   the same path and key. That stops PRs adding 622 MB copies.
3. **Key and invalidation.** Unchanged in kind. setup-gradle keys each job's entry by job and commit and restores the
   newest entry for the job by prefix; dependencies, wrapper zips and transforms are separate entries keyed by content
   (the action's design; unverified for the 'enhanced' provider until the cold run shows its entries). A version
   change adds new files to the restored home; the action's `cache-cleanup: on-success` (its default) removes
   files the build no longer used before it saves. Robolectric: keyed on `libs.versions.toml`, restore by prefix.
4. **Size.** Robolectric 622 MB per write-ref. Gradle: unknown until the cold run (estimate 1 to 3 GB across the
   four jobs, with shared entries deduplicated). Against 10 GB: the 12 existing Robolectric entries (7.83 GB) age
   out after 7 days unused or are evicted first, least recently used. `pre-main`'s entries are read by every PR into
   it, so they stay the most recently used. Measured figures go in step 3.
5. **Unchanged:** the cache provider (the action's default, 'enhanced', already in use; its terms are linked in every
   run's log), `gradle-home-cache-includes`, the Android SDK script and its uncached clean install (`ci.yml:131`-`:136`
   explains why it runs from clean), the Play workflows (`play-premain-signed.yml:92`, `play-production.yml:114`),
   every Gradle file and version.
6. **Comments:** a line at each changed step citing RECORD -2241.

## 7. Gradle's build cache and configuration cache are off, and stay off

`gradle.properties` sets neither `org.gradle.caching` nor `org.gradle.configuration-cache`; no workflow passes
`--build-cache` or `--configuration-cache` (`git grep` over `.github/workflows`: only `--no-configuration-cache`, in
the two Play workflows). The baseline log says "Consider enabling configuration cache" after each Gradle invocation,
and its task lines contain no `FROM-CACHE`. Baseline outcome split, build job: assembleDebug "46 actionable tasks:
46 executed"; tests "41 actionable tasks: 24 executed, 17 up-to-date" (the 17 are the tasks assembleDebug ran a step
earlier in the same job, e.g. `:shared:compileKotlinJvm UP-TO-DATE`, and they read identically in every run).
setup-gradle restores `caches/build-cache-1` with the rest of `caches`, but Gradle reads it only with the build
cache on. Step 3 compares every `> Task` line of the warm run with the baseline's.

## 8. Mechanism prediction for step 3

- **Cold run** (first dispatch on `ci-cache` after the change): "Gradle User Home cache not found", the wrapper line
  "Downloading https://services.gradle.org/...", then at job end the action **saves** (no "read-only" line) in each of
  the four Gradle jobs. The Robolectric restore misses outright (no entry on `ci-cache` or on `main`; the 12 existing
  entries are on other refs), Robolectric fetches its jars at test time, and `actions/cache/save` writes
  `ci-cache`'s entry. A 429 in this cold run is possible and would be rerun as an outside failure.
- **Warm run** (second dispatch on `ci-cache`): "Restored Gradle User Home from cache" (or the enhanced provider's
  wording), **no** "Downloading https://services.gradle.org" line, tests counted equal to baseline (build job 7679
  tests in 1160 suites, 0 failures, 24 skipped; street-removable 7649 in 1154, 24 skipped), the same task outcome
  multiset as baseline, no `FROM-CACHE`.
- **Offline run**: on a throwaway branch `ci-cache-offline-check`, after its own first run has written its entry
  (it cannot read `ci-cache`'s, section 5), the build job's two Gradle invocations run with `--offline` **inside a
  network namespace with only loopback**, so neither Gradle nor Robolectric's own fetcher nor the wrapper can reach
  anything; a positive control in the same namespace shows an HTTPS request to repo.maven.apache.org failing. I
  predict it succeeds with the same counts. The likeliest way it fails: the wrapper distribution not restored by the
  enhanced provider (wrapper zips are outside `gradle-home-cache-includes`), or a test that itself needs the network.
- **What still reaches the network on a warm run:** the Android SDK install (dl.google.com), action downloads,
  setup-java's tool cache (local), npm and the Node jobs' fetches, and the cache service itself. A 429 or outage on
  dl.google.com still fails the SDK step.

## 9. Disclosures

**Confirmed vs inferred.** Confirmed from logs: the two failure kinds and their runs (section 3), the read-only
behaviour and empty Gradle cache, the Robolectric cache's 12 entries and 7.83 GB, JDK from tool cache, the wrapper
download per job, the baseline counts. Inferred: that kind B is a network answer and a warm cache removes it; that
the enhanced provider stores entries in this repository's Actions cache under the same scope rules (no Gradle entry
exists to show it); Robolectric's run-time fetch host.

**Could not determine.** Kind B's cause. The Gradle cache's size before a cold run. Whether wrapper zips are restored
by the enhanced provider. Forager-iOS's failures, not read beyond the run list.

**Premises that were wrong.** "PR #519's and PR #520's Robolectric jar 429s" (RECORD -2241): the 429'd jar is
`nativeruntime-dist-compat`, a module **Gradle** resolves into `~/.gradle`, not one of the android-all jars the
existing `~/.m2` cache holds, so that cache could never have prevented them. "Seven" failures: this repository alone
shows 6 kind A and 9 kind B failed jobs over 2026-12-02 and -03. The dispatch's "before any test ran" holds, but not
always "before compile": #519's 429 hit at `:app:testDebugUnitTest`, after 24 tasks had run.

**Decided beyond scope.** Dispatch runs write the cache (needed for "Run this branch" and for proving this before
merge); Robolectric's cache writes restricted the same way (the size limit made it necessary); the offline proof also
cuts the network with a namespace, not only `--offline`, because `--offline` does not stop the wrapper or Robolectric's
own fetcher. No index row in `docs/audits/README.md`: recent dispatches add theirs at merge.

# The change and the evidence (written after step 2 and step 3)

## 10. The change, as built

`983697f87` on `ci-cache`, `.github/workflows/ci.yml` only (+42, -5): `cache-read-only: ${{ github.event_name ==
'pull_request' }}` on the four `setup-gradle` steps; the Robolectric `actions/cache` step in the build and
street-removable jobs split into `actions/cache/restore` and `actions/cache/save` (`if: success() &&
github.event_name != 'pull_request' && steps.robolectric.outputs.cache-hit != 'true'`), same pinned SHA, path and
key. Each change carries a comment citing RECORD -2241. No Gradle file, version, test or SDK script changed.

## 11. Runs (all `workflow_dispatch`, started by me)

| Run | Branch, commit | What it is | Result |
| --- | --- | --- | --- |
| 47027925628 | `pre-main` e2e7e3f18 (push) | baseline | green, attempt 1 |
| 47054856638 | `ci-cache` 983697f87 | **cold** | green, attempt 1 |
| 47061162101 | `ci-cache` 983697f87 | **warm** | green, attempt 1 |
| 47054891099 | `ci-cache-offline-check` 983697f87 | that branch's cold run | attempt 1: lint and build failed, plugin not found (kind B, cold home); attempt 2 (failed jobs only): green |
| 47061165920 | offline branch ec2ac0022 | offline check 1 | build failed: plugin not found offline; lint failed: Maven Central 429 |
| 47065362180 | offline branch 94b80b255 | online, ci-cache's workflow | green |
| 47068946649 | offline branch 04cc11ebe | offline check 2 | build failed: "Failed to find target with hash string 'android-37.0'" |
| 47071759489 | offline branch fbcfc4913 | offline check 3 (SDK packages pre-installed) | build failed: kotlin-stdlib, "No cached version available for offline mode" |
| 47075232277 | offline branch 43a9b3860 | online, ci-cache's workflow | green |
| **47079008125** | offline branch **c2b828964** | **offline check 4** | **green, every job** |

`ci-cache-offline-check` is throwaway and never to be merged; its workflow differs from `ci-cache`'s only in the
build job (an added step and the two Gradle commands).

## 12. Cold against warm (build job 144075575149 against 144096731137; the other three Gradle jobs alike)

- Cold: "cache-read-only: false", "Gradle User Home cache not found. Will initialize empty.", "Cache not found for
  input keys: robolectric-Linux-bd9d37...", "Downloading https://services.gradle.org/distributions/gradle-9.7.0-bin.zip"
  in all four jobs; entries saved at job end.
- Warm: "Cache hit for: gradle-home-v2|Linux-X64|build[b8a35c...]-983697f87..." (7 MB) and the entries it references:
  dependencies 745 MB, transforms 408 MB, wrapper zips 143 MB, instrumented jars, Kotlin and Groovy DSL;
  "Cache hit for: robolectric-Linux-bd9d37..." (622 MB). **No** "Downloading https://services.gradle.org" line in any of
  the four jobs, no 429, no plugin failure.
- Time, assembleDebug: baseline 4m 39s, cold 4m 3s, warm 3m 3s; release-compile 4m 42s, 5m 33s, 3m 11s. The test
  invocation's time is dominated by the tests (18m 24s, 16m 43s, 22m 28s) and tells nothing about the cache.

## 13. Counts and task outcomes against the baseline

- Build job: 7679 tests in 1160 suites (testDebugUnitTest 1154 result files, testDebugUnitTestOlderSdks 6), 0 failures,
  0 errors, 24 skipped, in the baseline, the cold, the warm and the offline run. The per-suite table rows of the warm
  run and of offline run 47079008125 each equal the baseline's, 1160 of 1160, 0 differing lines.
- Street-removable: 7649 in 1154 suites, 24 skipped, baseline, cold and warm.
- Every `> Task` line, sorted, warm against baseline: 0 differing lines in build (112 lines), street-removable (112),
  lint (47), release-compile (75). The offline run's build job against the baseline: 0 differing (112). `FROM-CACHE`:
  0 in every log. The split stays "46 executed" then "24 executed, 17 up-to-date"; the 17 are tasks assembleDebug ran
  one step earlier in the same job, identical in the baseline.

## 14. The offline proof (run 47079008125, build job 144157692779)

Restored `gradle-home-...build...-43a9b3860...` (written by green run 47075232277) and the Robolectric entry. The
throwaway step printed "Outside the namespace: HTTP 429" (Maven Central was refusing this runner at 09:45:13Z), then,
inside a network namespace with only loopback, "curl: (6) Could not resolve host: repo.maven.apache.org" and "inside:
user runner, HOME=/home/runner", with the wrapper distribution present. Both Gradle invocations then ran as
`./gradlew --offline` inside such a namespace, each preceded by the same failing control: "BUILD SUCCESSFUL in 2m 7s,
46 actionable tasks: 46 executed", then "BUILD SUCCESSFUL in 18m 51s, 41 actionable tasks: 24 executed, 17 up-to-date",
7679 tests, 0 failures, 24 skipped. So for the build job, the wrapper, every plugin, every dependency and Robolectric's
android-all jars came from the cache; nothing in either invocation could reach a network. Not shown for the other
three Gradle jobs (inferred from their warm logs only).

One difference from the real workflow, made in the throwaway branch only: two SDK packages were installed with the
network before the check (section 15).

## 15. What still reaches the network on a warm run, and would a 429 there still fail it

- **AGP installs two SDK packages itself during the first Gradle invocation of every Gradle job**: "Installing Android
  SDK Platform 37.0" and "Installing Android SDK Build-Tools 36" (warm run, all four jobs: two "Checking the license
  for package" lines each; baseline the same). `compileSdk = 37` (`app/build.gradle.kts:243`) needs `android-37.0`, and
  the script installs `platforms;android-37.1` and `build-tools;37.0.0` (`setup-android-sdk.sh:45`-`:48`). From
  dl.google.com, not cached. **An outage or 429 there still fails the job**, inside the Gradle step. Offline check 2
  failed on exactly this.
- The SDK script itself (dl.google.com: command-line tools and three packages): uncached by design (`ci.yml:131`-`:136`);
  a failure there still fails the job.
- The GitHub cache service, action downloads, `npm ci` (registry.npmjs.org), the BRouter jar and map-style assets
  (github.com, codeload.github.com). Not Gradle's; unchanged.
- Gradle itself: nothing, for the build job (section 14). A Maven Central 429 at the moment of a warm build job did
  not fail it (section 14, the outside control).

## 16. Cache sizes, as GitHub reports them

- One ref's full set, `ci-cache` after its warm run: 14 entries, **4.44 GB** (dependencies 687 MB to 883 MB per job,
  four different sets; transforms 367 MB to 427 MB per job; wrapper 150 MB shared; Robolectric 652 MB; four small
  home entries).
- Repository total after these runs: **10.23 GB in 49 entries, every one of them on `ci-cache-offline-check`
  (10.68 GB listed)**. GitHub evicted everything else, least recently used first: the 12 Robolectric entries that
  existed before (`pre-main`, `room3`, `refs/pull/520/merge` and others) between about 07:25Z and 08:00Z, and
  `ci-cache`'s own entries by about 09:50Z. Each run at a new commit writes a new home entry and new transforms or
  dependencies entries when their content differs, so one busy branch alone fills the 10 GB.

## 17. Two properties of this design found by the evidence, for the planner and the owner

1. **A failed job still saves, and what it saves is worse than what it restored.** Run 47054891099's attempt 1 failed at
   configuration and saved a home that referenced a 903-byte dependencies entry; the rerun could not replace it,
   because the home key ends in the commit SHA ("entry with key already exists"). Offline check 2 failed early and
   saved a dependencies entry of 132 MB, pruned from the 745 MB it restored, under a newer key; the next run restored
   that and lacked kotlin-stdlib. setup-gradle (basic and enhanced alike, `cache-service-basic.ts` and the run logs)
   has no "save only on success" input. On `pre-main` this means: one failed push job leaves every PR into `pre-main`
   restoring a thin entry, so downloading again as today, until the next green push. Not worse than before the change,
   but the protection is gone for that stretch.
2. **Size.** About 4.4 GB per writing ref against a 10 GB repository limit. As built, every "Run this branch" run writes
   (section 6, item 1), so two or three active branches evict `pre-main`'s entries, which is the cache PRs read.
   Options, not chosen: (a) as built; (b) only pushes write (`main`, `pre-main`, `dev`); "Run this branch" then reads
   only its own ref and `main`, so it stays cold, and this change could not have been shown warm before merge;
   (c) (b) plus fewer per-job copies, for example one job writing and the others reading (not tried, size unverified).

## 18. Predictions scored (section 8)

- Cold run: **held** (not found, wrapper download, saves, Robolectric miss then save).
- Warm run: **held** (restores, no wrapper download, counts and task lines equal to baseline, no FROM-CACHE).
- Offline run succeeds: **held only on the fourth attempt.** Wrong about why it could fail: I named the wrapper and a
  test needing the network; the real causes were a failed earlier job's saved entry (twice) and AGP's own SDK installs.
- What still reaches the network: **incomplete**: I missed AGP's SDK installs inside the Gradle step.

## 19. Disclosures for sections 10 to 18

**Confirmed vs inferred.** Confirmed from run logs: everything in sections 12 to 16 with a run and job. Inferred: that
the lint, release-compile and street-removable jobs need no network from Gradle when warm (their warm logs show no
download, no 429; they were not run offline); that kind B (plugin not found) is a network answer: it happened on a cold
home in run 47054891099 and in none of the eight Gradle jobs of warm runs 47061162101 and 47079008125, which fits,
but proves nothing about its cause.

**Could not determine.** How the enhanced provider decides what a failed job's save contains (closed source; the
pruning is observed, not read). Whether GitHub's eviction reached entries in the order I give (inferred from
`last_accessed_at` and the listing before and after, not from an eviction log).

**Premises that were wrong.** Mine, in section 8: the wrapper as the likely offline failure (it was restored every time);
"what still reaches the network" without AGP's SDK installs. The dispatch's expectation that a warm `--offline` run of
the build job's invocation can succeed as the workflow stands: it cannot, because `--offline` stops AGP's SDK
installs; it succeeded only with the two packages installed first, on the throwaway branch.

**Decided beyond scope.** The offline check also cut the network with a namespace; two SDK packages were installed on
the throwaway branch before the check; the throwaway branch took six runs, which filled the repository's cache quota and
caused the evictions in section 16 (its entries remain; deleting them, and the branch, is the owner's or planner's
call). One push of mine was refused: a non-fast-forward on `ci-cache-offline-check` after a mistyped `git revert`
left me amending a local copy of the already-pushed ec2ac0022 (message only, no content change); I reset that branch
to the remote and continued, nothing lost and no force push. No change was made to the design after the evidence: the
two properties in section 17 are reported, not fixed.

# The rework (RECORD -2247): design and prediction, written before the change

The owner, 2026-12-03, chose verbatim "Push-only, save on success (Recommended)" (rejected: "Keep as built"), and
"Delete them (Recommended)" for `ci-cache-offline-check` and its cache entries (done by the planner). `ci-cache` has
`origin/pre-main` 3d763ef31 merged in (b83f70426). New baseline: `pre-main`'s push run at 3d763ef31, **47055022653**,
green on attempt 1: build job 7682 tests in 1162 suites, 24 skipped; street-removable 7652 in 1156, 24 skipped; every
Gradle job logs two "Checking the license for package" lines (AGP installing Platform 37.0 and Build-Tools 36).

## 20. Design

- **setup-gradle stays, with `cache-disabled: true`**, for its wrapper-jar validation ("All Gradle Wrapper jars are
  valid" in every run) and its job summary. It no longer restores or saves anything.
- **Two `actions/cache/restore` steps per Gradle job** (same pinned SHA 55cc8345, v6.1.0): the Gradle distribution
  (`~/.gradle/wrapper/dists`, key on `gradle-wrapper.properties`, shared by the four jobs) and the downloaded plugins and
  dependencies (`~/.gradle/caches/modules-2` without its lock files and `gc.properties`, one key per job on the version
  catalog, every `*.gradle.kts`, `gradle.properties` and the wrapper properties; restore-keys by job prefix). Transforms,
  compiled build scripts and the build cache are not cached: they are rebuilt locally and need no network. Gradle's
  build cache stays off.
- **Save steps at the end of each Gradle job**, after its last check and before its uploads:
  `if: success() && env.CACHE_WRITER == 'true' && <that restore's cache-hit> != 'true'`, where the workflow-level
  `CACHE_WRITER` is true only for a push to `pre-main` or `main`. `success()` there means every earlier step of the job
  succeeded. Robolectric's save takes the same condition.
- Who reads: a push run on `pre-main` its own and `main`'s; a PR into `pre-main` `pre-main`'s (and `main`'s); a branch
  run its own ref's (never written, so none) and `main`'s, which exist only once `main` has had a green push after this
  merges. So branch runs stay cold, as the owner's option says, until `main` holds entries.
- **The SDK script** adds `platforms;android-37.0` and `build-tools;36.0.0`, the two packages AGP installed itself
  (baseline logs: "Install Android SDK Platform 37.0 (revision 2)", "Install Android SDK Build-Tools 36 v.36.0.0").
- **Size per writing ref** (predicted): four dependency sets 0.69 to 0.88 GB, one distribution 0.15 GB, Robolectric
  0.65 GB: about 4 GB, transforms no longer included. Two writing refs, about 8 GB, under 10 GB.

## 21. Evidence plan and prediction

1. **A failing run does not save** (throwaway commit: `CACHE_WRITER` forced true for `ci-cache`, and a planted `exit 1`
   step after the Gradle work and before the saves in each Gradle job). Predicted: every Gradle job fails at the planted
   step, every save step is skipped (the job's step list says so), and the cache listing shows no new entry for `ci-cache`.
2. **A green run saves** (throwaway: the planted failure removed, saving still forced). Predicted: cold restores ("Cache
   not found"), the wrapper download, and one save per restore (wrapper saved once; the other three jobs' wrapper saves
   warn "unable to reserve").
3. **A following run restores** (the forcing reverted, so the workflow is the one to merge). Predicted: exact hits on
   every restore, no wrapper download, no save step runs (cache-hit is true, and `CACHE_WRITER` is false), test counts
   and task lines equal to 47055022653, no `FROM-CACHE`.
4. **No SDK download inside Gradle** in runs 2 and 3: no "Checking the license for package" or "Installing Android SDK"
   line inside any Gradle step; the setup script's step lists the two new packages.
5. Afterwards I delete every cache entry these runs wrote on `ci-cache`.

## 22. The rework as built

`5be82ed76` (`.github/workflows/ci.yml` and `scripts/setup-android-sdk.sh` only), as in section 20. The workflow-level
`CACHE_WRITER` holds the one condition; each Gradle job has the two restore steps after `setup-gradle`
(`cache-disabled: true`) and the save steps after its last check, before its uploads. `5fb4c6d5d` reverts the two
throwaway commits, so the branch's workflow is `5be82ed76`'s (`git diff 5be82ed76 5fb4c6d5d -- .github scripts`:
empty).

## 23. Runs (all `workflow_dispatch` on `ci-cache`)

| Run | Commit | Workflow | Result |
| --- | --- | --- | --- |
| 47110617203 | 4a591bab7 (throwaway) | saving forced on for `ci-cache`; planted `exit 1` before the saves in each Gradle job | build, lint, release-compile failed at the planted step; street-removable failed earlier at configuration, "Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21'] was not found" (cold, outside) |
| 47115927409 | 2ad11b3d6 (throwaway) | saving forced on, no planted failure | attempt 1: release-compile failed at configuration, the same plugin error (outside); rerun of that job only, attempt 2: green |
| **47121182905** | **5fb4c6d5d** | **the workflow to merge** | **green, attempt 1** |

## 24. A failed job saves nothing (run 47110617203)

Job steps (GitHub's step list): build 144268103540, "Build the debug APK" success, "Run the unit tests" success, planted
step failure, "Save the Gradle distribution" skipped, "Save Gradle's downloaded plugins and dependencies" skipped, "Save
Robolectric's android-all jars" skipped. Lint 144268103590 and release-compile 144268103044: their Gradle step success,
planted step failure, both saves skipped. Street-removable 144268103474: Gradle failed, all three saves skipped. After the
run, `actions/caches?ref=refs/heads/ci-cache`: **0 entries**. The saves were allowed (forced) and the Gradle work had
filled `~/.gradle`; the only thing that kept them from running was the job's failure. Run 47115927409's release-compile
attempt 1 (144286798417) is a second, unplanted instance: Gradle failed, both saves skipped.

## 25. A green job saves; a following run restores

- Run 47115927409, cold: every restore "Cache not found"; the wrapper download in each job; then "Cache saved with key:
  gradle-deps-Linux-build-bf864c...", the same for street-removable and lint, then release-compile's on its rerun;
  the distribution saved once (lint), the other jobs' distribution saves "Unable to reserve cache ... another job may be
  creating this cache" (a warning; those jobs green). Robolectric saved once (street-removable).
- Run 47121182905, the workflow to merge: "Cache hit for" and "Cache restored from key" for the distribution and the
  job's dependency entry in all four Gradle jobs and Robolectric in build and street-removable; **no** "Downloading
  https://services.gradle.org"; every save step **skipped** (exact hit, and `CACHE_WRITER` false on a branch run).

## 26. Counts and tasks against baseline 47055022653

Run 47121182905: build 7682 tests in 1162 suites, 0 failures, 24 skipped, per-suite rows 0 differing; street-removable
7652 in 1156, 24 skipped. Every `> Task` line, sorted, against the baseline: 0 differing in build (112), street-removable
(112), lint (47), release-compile (75). `FROM-CACHE`: 0. 429: 0.

## 27. No SDK download from inside Gradle

Baseline: 2 "Checking the license for package" lines in each Gradle job (AGP installing Platform 37.0 and Build-Tools
36). Runs 47115927409 and 47121182905: **0** in every Gradle job, and no "Installing Android SDK" line after "Welcome to
Gradle". The setup script's step now shows two Build-Tools and two Platform 37 installs (run 47110617203, build job).
The build compiles against `compileSdk = 37` without AGP installing anything, so `android-37.0` is the script's.

## 28. Sizes, and the cleanup

One writing ref's full set, as written by run 47115927409: 6 entries, **3.94 GB** (dependencies: build 0.78, street-removable
0.78, lint 0.89, release-compile 0.69 GB; distribution 0.15 GB; Robolectric 0.65 GB). Two writing refs (`pre-main`,
`main`): about 7.9 GB of 10 GB. **All 6 entries deleted** after run 47121182905 (`actions/caches?ref=refs/heads/ci-cache`:
0). Note: until this merges, other branches' runs under the old workflow still write a 0.65 GB Robolectric copy each
(11 entries, 7.2 GB at the time of the cleanup), and those can evict `pre-main`'s entries once they exist.

## 29. Predictions scored (section 21)

1 held (all saves skipped, no entry). 2 held, with an outside failure on one job and its rerun. 3 held. 4 held. 5 done.
Not predicted: the plugin-not-found failure twice more on a cold home (47110617203 street-removable, 47115927409
release-compile), none in the warm run.

## 30. Disclosures for sections 20 to 29

**Confirmed vs inferred.** Confirmed from the runs: everything in sections 24 to 28. Inferred, not run: the push-only
condition on a real push to `pre-main` (a branch cannot produce `github.event_name == 'push'` with `refs/heads/pre-main`;
the save logic was shown with the condition forced, and `CACHE_WRITER` false on a branch run was shown by the skipped
saves in 47121182905); that a PR into `pre-main` reads `pre-main`'s entries (GitHub's scope rule, section 5, not
exercised); that warm jobs need no network from Gradle with this narrower cache (no offline run this time: transforms and
compiled scripts are no longer cached, and they need no download, but this is not proven by a namespace run as in
section 14).

**Could not determine.** Whether setup-gradle's wrapper-jar validation contacts the network (it reported "All Gradle
Wrapper jars are valid"; not traced). How large `modules-2` grows across version changes: the restore-keys carry the old
files forward and nothing prunes them except Gradle's own periodic cleanup of unused files.

**Premises that were wrong.** My section 20 size estimate (about 4 GB) held at 3.94 GB. None of the planner's premises
in the message failed. One correction to my own earlier wording: the SDK script now installs four platform and
build-tools packages; the README and STATUS still name only 37.1 and 37.0.0 (not changed: outside "workflow files and
the SDK script").

**Decided beyond scope.** setup-gradle kept, with its cache disabled, for wrapper validation and the job summary.
The distribution cached in its own shared entry; dependencies per job; transforms not cached; lock files and
`gc.properties` excluded. `dev` pushes do not write (the owner's option names `pre-main` and `main`). The restore steps
also read `main`'s entries on branch runs once `main` has some (GitHub's scope; not blocked).
