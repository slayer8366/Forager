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
