# Independent review of `shared-repositories` (pre-main 30fb22c9a to 22c90b6eb)

Reviewer: an independent session, from git, the code, CI logs (`gh api`) and one local mutation run. Dispatch read from
`prompts/preserved/2026-12-04-02-shared-repositories.md` on `records-after-173`. Nothing below is taken from the builder's report
except where it says so.

## Verdict

No blocking finding. The move is what it says: three files are byte-identical, one keyword changed, no existing test touched,
CI green on the move, red on the plant, and the fixture tests do fail on a single changed byte (run locally, below). Three
should-fix items and several notes.

## What I checked, with evidence

**Byte-identical moves (read).** `git diff -M --name-status 30fb22c9a 22c90b6eb`: `RoomTrackRepository.kt`, `RoomWaypointRepository.kt`
and `domain/WaypointRepository.kt` are `R100`; `RunCatchingCancellable.kt` is `R093`, and its only change is
`internal inline fun` to `inline fun` (`git diff` of the two blobs, one line at old line 18). The timestamp rule's read path
(`RoomTrackRepository.kt` `toDomain`, `val kept = excludeNetworkProviderFixes(stored)`, `getFullRecord`'s `isNetworkProviderFix()`)
is therefore unchanged and exists once. No file under `app/src/test` or `app/src/main` other than the four renames changed
(`--name-status` lists only additions, the four renames and the report). The 28db252c5 and 22c90b6eb trees under `shared/` are
the same (`eaed8b350`), so the pin the report gives holds for the head.

**`runCatchingCancellable` public (read, measured).** The body is unchanged: `try { Result.success(block()) } catch
(CancellationException) { throw e } catch (Throwable) { Result.failure(e) }`; the catch order and the exception class
(`kotlinx.coroutines.CancellationException`, `java.util.concurrent.CancellationException` on the JVM) are what `:app` caught before.
It is `inline`, so a caller gets the body copied in; visibility changes nothing at runtime. Callers: 25 `:app` files plus the
two moved repositories; all were already compiling against the same body, and the dispatch's "27 other files" matches. The one
real change is surface: the function is now public API of `:shared` in package `...app.data.repository` (note N3). Not exported
to Objective-C in any useful form (a generic inline function).

**Fixture tests really fail (measured by me).** On a clean checkout of 22c90b6eb I flipped one byte in each committed fixture
(the "A" of `Android-made walk` in `forager-emulator.db` at offset 69584; the "C" of `Chanterelles` in `forager-robolectric.db`
at offset 98093) and ran `:app:testDebugUnitTest --tests '*AndroidMadeDatabaseTest'`: "5 tests completed, 4 failed". The failing
ones: the emulator SHA test (got 8c9abc24..., expected f835ed4c...), "the emulator fixture reads back" (a `Track` equality),
"the Robolectric fixture reads back" (a `Waypoint` equality) and the byte-for-byte Robolectric test; only the source-equality
test stayed green, as it should. Files restored (`git status` clean). In CI the plant (run 47279362157, head 6abada680, a
dropped `excludeNetworkProviderFixes`, a nulled pressure on write and a nulled designation on read, all in `shared/`) gave
"total across 1165 suites, 7702 tests, 21 failures", of them `AndroidMadeDatabaseTest` 5 tests 3 failures
(job 144860878316 log; the SHA and equality tests, unaffected by a code plant, stay green). The move run (47279336976, job
144870040060): 7702 tests, 0 failures, `AndroidMadeDatabaseTest` 5/0, `RoomTrackRepositoryTest` 13/0,
`RoomWaypointRepositoryTest` 6/0. The baseline (47278636817, job 144869984970, head 816905ba3, which is report-only on top of
pre-main) has 7697 tests, 0 failures, 1164 suites: 7697 + 5 = 7702, so nothing was dropped. Skipped 24 in both.

**Read through the moved repositories (read).** `assertReadsBack` copies the resource to a writable database path, opens it
with `ForagerDatabase.create`, and reads through `RoomTrackRepository(database.trackDao())` / `RoomWaypointRepository(...)`,
which now live in `:shared`; `:app` unit tests compile against `:shared` as a dependency, so a test that reads this way cannot
bypass the moved classes. The expected `Track`s are whole-object equals including `excludedPointCount` and the timestamp
rule's verdicts (`getFullRecord`), so the rule is exercised on the file Android wrote.

**Fixture content (measured).** Both files: SHA-256 `f835ed4c...` (emulator) and `ec1fd87e...` (Robolectric) match the report;
`PRAGMA integrity_check` ok; `journal_mode` wal; `user_version` 24; 2 tracks, 8 track points, 3 waypoints in each; header bytes 18-19 `02 02`; bytes 96-99 `002e8a16` (3050006, SQLite 3.50.6) and `002e72a3` (3044003, 3.44.3);
`cmp -l` shows the two files differ only at 1-based bytes 99 and 100, the version stamp. (Python `sqlite3` copy opened from a
temp dir: only `x.db` is created afterwards, no `-wal` residue after close.)

**WAL (read, measured).** The files are in WAL mode but carry no `-wal` or `-shm`, and none is needed: they are
not committed and a database whose last connection closed cleanly has them deleted. The writers assert the `-wal` absent or
empty after close. A reader needs a writable folder to open a WAL-mode file (it creates `-shm`/`-wal`); the report and
the read-back test both say copy first, and the test does exactly that. See S2 on the checkpoint assert.

**Conflicts (measured).** `git merge-tree --write-tree origin/pre-main 22c90b6eb` and the same with
`origin/shared-return-watch` (1f25c4c9c): both clean, no conflict markers. `shared-return-watch` touches
`WayHomeOnCourse.kt`, `ReturnTrail.kt`, `ReturnWatch.kt`, `shared/build.gradle.kts`, `gradle/libs.versions.toml` and its own test
and report; this branch touches none of them. `origin/pre-main` is still at 30fb22c9a (nothing to merge). The report's claim that
it adds nothing to `compose-stability-shared.conf` is consistent with the diff (that file is not in it).

**The non-compiling intermediate commit (read).** `add60ad06` holds the four renames with `runCatchingCancellable` still
`internal`; `:app` fails to compile there (report section 2, trial 0, 100 `e:` lines, which I did not rerun). `ci.yml` runs on
push only for `main`, `pre-main` and `dev`, and on `pull_request` for any branch (`.github/workflows/ci.yml:12-18`), so no CI ran
on it (`gh run list --branch shared-repositories` shows one run, 47279336976, on 28db252c5). Consequence: the branch is
merged by PR merge commits in this repo (pre-main's own history, `3ee68aaa5`, `30fb22c9a`), so add60ad06 stays in first-parent
side history. Effect: `git bisect` landing on 816905ba3..add60ad06 will see a build failure unrelated to the bug. Mitigation
is `git bisect skip` for that one commit; a squash merge would remove it. See S3.

**Tests not weakened (read).** No existing test file or assertion changed; the only new tests are the two fixture files'.
Moving the repositories did not move any test (consistent with "No tests live here" for `shared/`).

## Findings

### Blocking
None.

### Should-fix

**S1. The emulator fixture's provenance is a one-time claim that nothing in the repository can re-check.** The writer is
`app/src/androidTest/.../AndroidMadeDatabaseOnEmulatorTest.kt:1-61` with its recipe in the KDoc (`adb shell am instrument ...`,
`adb exec-out run-as ... cat`), which is reproducible by a person with an API 37 image. But (a) the device fingerprint
(`google/sdk_gphone16k_x86_64/emu64xa16k:17/CP41.260831.015/...`), the two identical runs and `sqlite 3.50.6` exist only in
the report (`docs/audits/2026-12-04-shared-repositories.md` section 12, and header bytes 96-99 of the file, which I confirmed
read 3050006); there is no logcat capture or checked-in provenance note next to the fixture. (b) The unit test pins the file's
SHA-256 but cannot tell whether the file is what an emulator wrote or what Robolectric plus a header patch wrote; only the
2 differing bytes and the report say so. (c) `app/src/androidTest` is compiled by no CI job (report section 16): the writer can
rot unseen, so "re-run the recipe" may fail months later. Suggested: a one-line `PROVENANCE.txt` beside the fixture (image,
fingerprint, SQLite, sha, date, recipe), and a CI step `:app:assembleDebugAndroidTest` (compile only; needs no emulator).

**S2. The checkpoint check is weaker than described.** `AndroidMadeDatabase.kt` (both copies, `write`) asserts `busy == 0` and
`walFrames == copied` after `PRAGMA wal_checkpoint(TRUNCATE)`. After a TRUNCATE checkpoint SQLite reports 0 frames in the log,
so `0 == 0` holds whether or not frames were copied; only `busy` carries information. The real guard is the
post-close "-wal absent or empty" assertion in the two tests (`AndroidMadeDatabaseTest` first test; the emulator test), which is
adequate. Cosmetic but misleading: either assert on `wal_checkpoint(FULL)` first, or drop the claim in the KDoc and report.

**S3. A broken commit in the middle of a merge-commit history.** See "The non-compiling intermediate commit". Not blocking since
no force-push was allowed by the dispatch rules, but say in the PR that `add60ad06` does not build, or squash on merge.

### Notes

**N1. Robolectric byte test is tied to Robolectric's bundled SQLite.** `AndroidMadeDatabaseTest` compares all bytes including
header bytes 96-99 (SQLite version). A Robolectric or android-all upgrade that changes the native SQLite (3.44.3 now) will turn
this test red with no behavioural change; the failure message names the first differing byte and where the written file is left,
so recovery is a copy plus commit. Acceptable, but it will surprise a future dependency bump.

**N2. The emulator fixture can go stale while green.** The report says so (section 16): CI holds it to its hash and values, not to
what the emulator would write today. The Robolectric byte check sees schema/write-path changes, but a Room schema bump
(`user_version` 24 now) changes the Robolectric file, not the emulator file, until someone reruns the recipe. Whether iOS then
reads a pre-migration file is up to Room's migration on its side. Worth a sentence in the iOS handoff.

**N3. Public surface.** `runCatchingCancellable` is now importable by any module depending on `:shared`; in the same package as
the repositories, so consumers import it with the same names. Fine; just no longer file-private to `:app`.

**N4. Duplicated writer text.** `AndroidMadeDatabase.kt` exists in `src/test` and `src/androidTest` (`cmp` equal; the equality test
reads both by `user.dir`-relative path, so it depends on Gradle's working directory being `app/`, which holds in CI and locally).
Equal copies is a design choice, not a defect.

**N5. iOS compile is not in CI.** The "Compile :shared's common code against the common standard library" step is metadata only;
the report's iosArm64/iosSimulatorArm64 evidence is the iOS session's local trial, not this CI. Nothing in the four files is
JVM-only (no `java.*` imports in the moved files, read), so I expect it to hold, but I did not run a Kotlin/Native compile.

**N6. Fixtures are test resources, not shipped.** `app/src/test/resources` is not packaged into the APK; the 2 x 250 KB files
add repo size only.

## Not done
No Kotlin/Native compile; no emulator run (no device here), so the emulator file's provenance is as stated in the report,
corroborated only by the header (SQLite 3.50.6, version stamp) and the byte comparison with Robolectric's. I did not rerun the
full unit suite; the CI counts above are from the logs.
