# Independent review: the sundown and Back-by watches into `:shared` (branch `shared-sundown-backby`)

Reviewed: head `fd0956be1` (renames `254e2295b`, edits `9ac40edde`) against `pre-main` `5afcc07f8`. Every line is marked
(read) or (unverified). Nothing was built or run here; CI logs were read through the API with grep.

**Verdict: no Blocking finding. Two Should-fix (S1, S2), five Notes.** The move does what the report says.

## 1. Renames and edits (read)

- `git diff -M 5afcc07f8 254e2295b`: ten renames, each "similarity index 100%", 0 insertions, 0 deletions (the 362-line
  report is the only addition). Byte-identical.
- `git diff 254e2295b 9ac40edde` touches exactly eight files: the two watches, `BackBy.kt`, new `app/.../domain/BackByAt.kt`,
  three KDoc-only files (`ComputeSundownCountdownUseCase`, `LastKnownLocationSource`, `SundownPreferencesRepository`), and
  `app/compose-stability-shared.conf` (+17). `DecideSundownAlertUseCase`, `SundownLine`, `WakeUpAlarms`, `SundownCountdown` are untouched.
- `git rev-parse 9ac40edde:shared` and `fd0956be1:shared` both equal `e0cb10862d02c7c4a400659ebe3360df8557671e`. The head commit
  changes only the report (+108 lines in `docs/`). The pin is true of the head as well as the CI-run commit.
- 17 stability lines counted: `BackByChoice` 2, `BackByShown`, `ComputeSundownCountdownUseCase`, `DecideSundownAlertUseCase`,
  `NoBackBy`, `NoWakeUpAlarms` (7), `SundownLine` 6, `SundownCountdown` 4.

## 2. The lock conversion (read), and a correction to the brief

**The conversion is not `lock.withLock`. No `synchronized` block was edited.** The brief's description does not match the diff.
Per watch, two lines of imports (`kotlinx.atomicfu.locks.SynchronizedObject`, `kotlinx.atomicfu.locks.synchronized`), the
declaration `private val lock = Any()` becomes `private val lock = SynchronizedObject()`, and a two-line comment
(`SundownWatch.kt:138-140`, `BackByWatch.kt:81-83`). Every `synchronized(lock) { ... }` call site is untouched; the added import
makes the name resolve to atomicfu's `synchronized` instead of the standard library's. `withLock` appears only on the unchanged
`tickMutex` (a coroutine `Mutex`, `SundownWatch.kt:244`, `BackByWatch.kt:208`). Block counts per file are the same before and after:
`SundownWatch` 12 and 12, `BackByWatch` 10 and 10 (`BackBy.kt` has none).

- **Lock scope.** One lock per instance, a private field `lock`, as before. The old `Any()` was also a field, not `this`. One
  lock still guards what one monitor did; nothing now guards what two did, or the reverse. `tickMutex` is separate and unchanged.
- **Suspend calls inside a lock.** None. Every `synchronized` body in both files is plain field reads and writes plus
  `forget()`, `publish()`, `endReminder()`, `clock.nowEpochMillis()` and `_shown.value =`. Calls to `alarms.*`, `alertDelivery`,
  `readTrack`, `readWaypoint`, `preferences`, `lastKnownLocation` all sit outside (e.g. `SundownWatch.kt:262-300`, `:364-380`;
  `BackByWatch.kt:229-231`). Because `synchronized` is inline, the compiler would not have rejected a suspend call, so this was
  checked by reading each body.
- **Re-entrancy.** No nested locking path. `SundownWatch.publish` (`:420`) takes the lock, and I found no call to it from inside
  a `synchronized` body (its callers are in `tick`, outside any lock). `begin` calls `forget()` and `onMarginChanged` calls
  `sundownLineFor`/`startBackAt`, neither locks. In `BackByWatch`, `publish` (`:270`) and `endReminder` (`:263`) take no lock and are
  called only under it. The one block inside a larger body, `SundownWatch.kt:302`, is inside `tick`'s `tickMutex`, not a lock. So
  the difference between a JVM monitor and atomicfu's lock on re-entry is not exercised.
- **On the JVM** atomicfu's `SynchronizedObject` is `Any` and its `synchronized` calls the standard one (from the library's
  design; the report's `javap -c` comparison that every JVM instruction is equal, section 6, agrees; I did not re-run it).
- **Non-local returns** from inside the blocks (`return` at `SundownWatch.kt:202`, `:371`, `:387`, `:409`; `BackByWatch.kt:114-115`,
  `:186`, `:197`) rely on the lambda being inline and not `crossinline`. CI compiled it (metadata step "BUILD SUCCESSFUL in 8s").
  Whether the iOS actual releases the lock on those returns was not run here (unverified); it is a `try/finally` by the library's design.
- `atomicfu` 0.28.0 and `implementation(libs.atomicfu)` in `shared/build.gradle.kts:55-56` are from the `ReturnWatch` move; the
  precedent matches (`ReturnWatch.kt:7-8,140`). I could not find RECORD -2267, -2301 or -2302 text in the repo, so the owner's
  quoted words are taken from the report (sections 9, 13, 14) (unverified at source).

## 3. `backByAtFor` (read)

Body, KDoc, the four `java.time` imports and `HOUR_MILLIS` moved verbatim from `BackBy.kt` into
`app/.../domain/BackByAt.kt`, same package. The `BackBy.kt` diff is pure deletion. No caller was edited: the one production caller
(`ui/track/TrackRecordingWatchCopies.kt:8`) imports `com.zynergylabs.forager.app.domain.backByAtFor` as before, and
`BackByTest` calls it unqualified in the same package. Matches the owner's "Leave it in Android".

## 4. Nothing JVM-only in commonMain (read)

grep over the ten files for `java.`, `javax.`, `android.`, `System.`, `Thread`, `synchronized`, `@Synchronized`, `kotlin.jvm`,
`String.format`, `.format(`: only the two atomicfu imports, the `synchronized(lock)` calls, and one KDoc mention of
`android.location` in `LastKnownLocationSource.kt:8` (prose). `kotlin.math.abs` (`SundownWatch.kt:372`) is common. The two
`java.time` hits elsewhere in `shared/commonMain` (`PlannedTripEntity.kt`, `CurrentTimeProvider.kt`) are not from this move
and I did not open them.

## 5. `overridesSilence = true` (read)

Set at `SundownWatch.kt:347` and `BackByWatch.kt:231`, unchanged text. Android consumes it in `AndroidAlertDelivery.kt:80,90,160`
(`app/`), which this branch does not touch (no file under `app/src/main` other than `BackByAt.kt` changed). Android behaviour
from this field is unchanged. Forager-iOS's mapping to an ordinary notification (their RECORD -321) is theirs; not read here.

## 6. Evidence

- **Head run 47600566539**: `workflow_dispatch` on `shared-sundown-backby`, SHA `9ac40edde` (not `fd0956be1`, the head, which
  is docs-only on the same `:shared` tree), `run_attempt` 3, conclusion success. Attempt 3's jobs read: Street, build, release,
  route cutter, map style, tile worker, lint all success; "No debug-only sources" skipped. Build log: the two "Verified" lines,
  schema line, `BUILD SUCCESSFUL`. The attempt 1-2 failures (plugin not found; Robolectric SDK jar fetch `IOException`) are
  environmental by their quoted messages; I did not read attempts 1-2's logs (unverified).
- **Plant `b3c2f3c1e`** (run 47600572460, attempt 2, failure): one commit on `9ac40edde`, 1 insertion and 3 deletions. P1
  `<=` to `<` in `backByLineShown`; P2 deletes `fired = decision.spent`; P3 deletes `if (fire) alertedFor = at`. That is exactly
  the three plants the report names, and the plant lives in the moved files.
- **26 reds**: build job 145935591563 "7738 tests completed, 26 failed, 24 skipped"; failing classes counted from the log:
  `BackByTest` 1, `AvailabilityScreenQuickSettingsTest` 1 (P1, 2); `BackByWatchTest` 5 (P3); `SundownWatchTest` 8,
  `SundownWatchAlertMomentsTest` 7, `StartBackNowTest` 3, `ReturnArrivalAlertsTest` 1 (P2, 19). 2+5+19 = 26, equal to the
  prediction (section 11 item 3) by class and count. I did not diff all 26 method names line by line. Street job 145935591342:
  "7708 tests completed, 26 failed, 24 skipped". No test file changed on the branch, so the same tests ran before and after.
- **E1/E3**: from the report's artifact comparison (7,762 rows same, 48 classes moved dex files, one added); I did not
  re-download the artifacts (unverified by me, plausible against the diff).
- **Section 16 debug-dex register difference**: reasonable and not a concern. It is a D8 debug-build effect (line numbers shift
  by 4, locals tables differ, atomicfu inline body versus the standard library's), with every `javap` JVM instruction equal. The
  release build (R8) is green and the unit tests pass. Item 6 of the prediction was over-strong and the report scores it so.

## Findings

**Blocking**: none.

**S1 (Should-fix, report accuracy).** The report (section 15, "the lock in both watches") and the brief call this a conversion of
each `synchronized` block; the real change is the declaration and imports, with call sites relying on import resolution. Say that
in the report, because a later reader looking for `withLock` or for edited blocks will not find them, and the safety argument is
"same call sites, different implementation behind the same name". It also means a future file that forgets the import compiles on
the JVM with the standard `synchronized` and fails only in the metadata or iOS compile; the metadata step covers it today.

**S2 (Should-fix, scope of the pin).** The pin names the CI-run commit `9ac40edde`, the branch head is `fd0956be1`. The `:shared`
tree is identical (`e0cb1086...`), so the pin is safe, but say in the report which commit iOS should name, and that the head's run
is the docs-only commit's (I did not look for a run on `fd0956be1`).

**N1.** The `:shared` code for these watches has no common or iOS test; their tests (`SundownWatchTest`, `BackByWatchTest`,
`BackByTest` and others) stay in `:app` and run on the JVM only. The lock's iOS behaviour is untested until Forager-iOS runs it.

**N2.** `SundownLineTextKt` no longer keys `remember` on `compute` (`ComputeSundownCountdownUseCase` now stable). The report
argues this is inert because `compute` is a single `remember`ed instance (`SundownLineText.kt:113`, not re-read by me).
Acceptable; the report offers dropping that one line if the owner wants `:app` byte-equal.

**N3.** The KDoc plain-text edits (six lines) are comment-only; the diff shows nothing else in those three files.

**N4.** Section 16's attempt-1/2 CI failures (plugin not found, Robolectric `IOException`, a 429 on the plant's build) are
network flakes by their messages; the head is green only on attempt 3. Worth knowing that this branch's green is a rerun.

**N5.** `overridesSilence` on iOS posts as ordinary (RECORD -321); Android is unchanged by this move.

## For the owner

1. Nothing needs a decision to merge on this evidence. Your two answers (-2301/-2302: shared with step 2; "Leave it in Android" for
   `backByAtFor`) are carried out as given; the iPhone will need its own "Pick a time" rule.
2. A real check only a person can do: the Back-by and sundown alerts on a phone, once, after the merge. CI proves the logic and the
   dex layout, not the notification and vibration on a device.
