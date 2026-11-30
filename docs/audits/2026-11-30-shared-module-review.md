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
