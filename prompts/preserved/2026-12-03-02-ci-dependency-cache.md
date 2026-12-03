# Dispatch 2026-12-03-02: CI caches dependencies so Maven Central 429s and plugin-download failures stop failing runs

For Hazel Cairnwright, coder. Read `CLAUDE.md` on `pre-main` first. Intent: RECORD -2242; the owner's word: RECORD -2241.

## The owner's word, 2026-12-03, verbatim
"Go ahead and cache dependencies in CI to end those" (after the planner counted seven Maven Central 429 or Kotlin Android
plugin "was not found" failures across Forager and Forager-iOS on 2026-12-02 and -03, every one before any test ran).

## What is there now (check, do not trust)
- `.github/workflows/ci.yml:115-117`: `gradle/actions/setup-gradle` v6.3.0, "Writes the cache only from main by default".
  `main` is the default branch, and work lands on `pre-main`, so the cache is rarely written: PR #519's build job logged
  "Gradle User Home cache not found. Will initialize empty." Other jobs (`:564`, `:644`, `:695`) set it up too.
- `:124`: an `actions/cache` for Robolectric's android-all jars.
- GitHub's cache scope: a run reads caches from its own branch, the default branch, and for a pull request its base
  branch. Name what that means for push runs on `pre-main`, PRs into `pre-main`, and `workflow_dispatch` runs on a branch.

## Branch
`ci-cache` from `origin/pre-main` (name its commit). It merges into `pre-main` on the owner's word.

## Step 1: pre-build report, pushed before any workflow change
`docs/audits/2026-12-03-ci-dependency-cache.md`: what each job downloads (Gradle distribution, plugins, Maven
dependencies, Robolectric jars, Android SDK pieces), from which host, and which of the seven failures each would have
prevented; what is cached today and why it misses; your design, with: which branches write the cache and which only read
(PR runs must not write a cache another branch reads unless you say why that is safe); the cache key and what invalidates
it; the size against GitHub's 10 GB per-repository limit; and whether Gradle's build cache or configuration cache is
turned on (it must not be: test and compile tasks must execute, never FROM-CACHE). Your mechanism prediction for step 3;
the four disclosure sections.

## Step 2: the change
Workflow files only (and a comment line per change citing RECORD -2241). Pinned action SHAs, as every action here is. No
change to Gradle files, versions, tests or the Android SDK script.

## Step 3: evidence
1. A cold run (the first after the change) and a warm run after it, by run and job: the cache restore lines, and
   **a warm run of the build-and-test job's Gradle invocation with `--offline` that succeeds** (on a throwaway branch
   `ci-cache-offline-check` if it needs a workflow edit; never merged), proving every dependency came from the cache.
2. Test counts equal to the baseline's (`pre-main` push run at the branch base), per task; no test or compile task
   FROM-CACHE or UP-TO-DATE in the warm run.
3. The cache's size as GitHub reports it (`gh api repos/slayer8366/Forager/actions/caches`).
4. What still reaches the network on a warm run, and whether a 429 there would still fail the run.

## Rules
Your own clone. No PR, no merge, no force push. Do not touch `RECORD.md`. Commits end with exactly
`Co-Authored-By: Claude <noreply@anthropic.com>`. If a commit or push is refused, stop and report. Outside failures:
rerun failed jobs only. Every claim with a file and line, a run and job, or marked unverified.
