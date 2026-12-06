# The sundown and Back-by watches into `:shared`: pre-build report (dispatch 2026-12-05-04)

Dispatch: `prompts/preserved/2026-12-05-04-sundown-backby-shared.md` on `records-after-173` (`9287af31d`), read from the
file itself. Intent RECORD -2301; Forager-iOS RECORD -317. The owner's words, verbatim: **"With step 2, ordinary
(Recommended)"** (the sundown and Back-by watches move to `:shared` with step 2 and post as ordinary notifications on
iPhone) and "Use as many coders as you need and don't worry about session limits". Rules as dispatch 2026-12-04-04 and the
chain it cites (2026-12-04-01, 2026-12-03-05, 2026-12-03-03, 2026-12-02-02), all read. `CLAUDE.md` and
`.claude/skills/modular-code/SKILL.md` read at `origin/pre-main`; the abandoned-track report
(`docs/audits/2026-12-05-shared-abandoned-tracks.md`) read for the shape of the evidence.

Every claim is marked (read), (measured) or (inferred), or says it could not be determined. "Measured" means a local build
in a scratch worktree of this clone, detached at `5afcc07f8`, never committed (section 12).

**Outcome of this report: one decision needs the owner before the move (section 9, D1).** `BackBy.kt` holds the "Pick a
time" rule, `backByAtFor`, written on `java.time` (`ZoneId`, `ZonedDateTime`), which `commonMain` cannot see. Nothing in
the watches calls it; the screen does. Leaving it in `:app` means the iPhone writes its own "Pick a time" rule; sharing it
means a new dependency or a new interface and a changed signature. That is an architectural choice with an iOS consequence,
so it is a stop-and-ask (CLAUDE.md, "Working with ambiguity"). Everything else is measured and ready (sections 2 to 8);
the shape measured is the recommended one, S. Nothing has been staged to move.

## 1. Base and branch

- `origin/pre-main` is `5afcc07f8` (read, fetched at the start), the merge of PR #531, the commit the dispatch names
  ("`pre-main` 5afcc07f8 or later").
- Branch `shared-sundown-backby` cut from it, in its own worktree of this clone. This report is its first commit.
- `:shared` today (read): 47 files directly in `commonMain/.../app/domain/`, among them `CivilTwilight.kt` and
  `SunCrossing.kt` (Forager-iOS RECORD -246 onward), `ReturnWatch.kt` (with atomicfu's lock), `AlertDelivery.kt` (the
  `Alert`, `AlertKind` and `SundownAlertDetail` types), `ReturnWalkingTime.kt`, `PathHome.kt`, `ErrorLog.kt`,
  `CurrentTimeProvider.kt`, `FixProvider.kt`, `LocationTracker.kt` (`LocationFix`).
- No other branch on the remote changes any file this move touches (`git diff --name-only origin/pre-main...<branch>` for
  the 15 most recently updated branches, read): none names a sundown or Back-by file, `WakeUpAlarms.kt`,
  `LastKnownLocationSource.kt`, `TrackRecordingWatchCopies.kt` or `app/compose-stability-shared.conf`. The last of these
  is written by every move; two moves running at once would share it (modular-code skill, "Working in tandem").

## 2. The files, and the closure measured one compile at a time

The dispatch's list, at `5afcc07f8` (read; `wc -l`). One correction: `SundownCountdown.kt` is at `domain/model/`, not
`model/`.

| File (`app/src/main/java/.../app/`) | Lines | Declares |
|---|---|---|
| `domain/SundownWatch.kt` | 482 | `SundownShown`, `SundownWatch`, `nextSundownAlertDue` (`internal`) and the line's helpers |
| `domain/BackByWatch.kt` | 286 | `BackByWatch` |
| `domain/BackBy.kt` | 92 | `BackByChoice`, `BACK_BY_QUICK_HOURS`, `backByAtFor`, `BACK_BY_LATER_MILLIS`, `BACK_BY_LINE_WINDOW_MILLIS`, `backByLineShown`, `BackByShown`, `BackByControl`, `NoBackBy` |
| `domain/SundownLine.kt` | 168 | `SundownLine` and its six cases, `sundownLineFor`, `sundownLeaveByAt`, `startBackAt` |
| `domain/ComputeSundownCountdownUseCase.kt` | 97 | `ComputeSundownCountdownUseCase` |
| `domain/DecideSundownAlertUseCase.kt` | 90 | `SundownAlert`, `SundownAlertDecision`, `DecideSundownAlertUseCase` |
| `domain/SundownPreferencesRepository.kt` | 62 | the interface and its defaults; `DataStoreSundownPreferencesRepository` stays (section 8) |
| `domain/model/SundownCountdown.kt` | 78 | `SundownCountdown` and its four cases |
| `domain/wayhome/WayHomeWatch.kt` | 319 | not in this move (section 10) |

**Trial 0, the eight files `git mv`'d unedited into `shared/src/commonMain/kotlin/...`, packages unchanged (measured):**
`:shared:compileCommonMainKotlinMetadata` failed with 88 `e:` lines. The names it could not resolve, by count:
`synchronized` 22; `java` 4, `ZoneId`, `ZonedDateTime` 2, `Instant`, `LocalTime`, `toInstant` (all in `BackBy.kt:3`-`:37`);
`WakeUpAlarm` 4, `WakeUpAlarms` 2, `NoWakeUpAlarms` 2, `schedule` 2, `cancel` 2; `LastKnownLocationSource`,
`NoLastKnownLocation`, `lastKnown`; and cascades of these (`'return' is prohibited here` after each unresolved
`synchronized`, `componentN` on its destructured result, `lat`, `lng`, `accuracyMeters`, `timestampEpochMillis` on
`lastKnown()`'s unknown type).

**Trial 1, `domain/WakeUpAlarms.kt` (27 lines) and `domain/LastKnownLocationSource.kt` (19 lines) moved too, unedited
(measured):** 73 `e:` lines, and only two causes left: the 22 `synchronized` (10 in `BackByWatch.kt`, 12 in
`SundownWatch.kt`) with their cascades, and `java.time` in `BackBy.kt`. Both added files are interfaces with no import and
no Android type: `WakeUpAlarms` (`schedule`, `cancel`), the enum `WakeUpAlarm` and `NoWakeUpAlarms`; the
`fun interface LastKnownLocationSource` returning a `LocationFix.Update?` (already shared, `LocationTracker.kt:45`) and
`NoLastKnownLocation`. Their Android implementations stay (section 8).

**Trial 2, the shape S of section 9 (measured):** the lock in both watches made atomicfu's, as `ReturnWatch`'s was; and
`backByAtFor` with its four `java.time` imports and its `private const val HOUR_MILLIS` left in `:app`, in a new file
`domain/BackByAt.kt` (23 lines, the same package). Then `:shared:compileCommonMainKotlinMetadata :shared:jvmJar
:app:compileDebugKotlin :app:compileDebugUnitTestKotlin :app:compileDebugAndroidTestKotlin` BUILD SUCCESSFUL, no `e:`
line. So **the closure is ten files** (the dispatch's eight and the two interfaces), **less one function**: every other name
they use is already in `:shared` (`AlertDelivery`, `Alert`, `AlertKind`, `SundownAlertDetail`, `BackByAlertDetail`,
`CurrentTimeProvider`, `ErrorLog`, `FixProvider`, `mayAct`, `LocationFix`, `toTrackPoint`, `ReturnWalkingTime`,
`returnWalkingTime`, `returnWalkingTimeAlong`, `PathHome`, `WalkBack`, `WayBackClimb`, `HopBand`, `GeoDistance`,
`CivilTwilight`'s `civilDuskAfter`, `Track`, `TrackPoint`, `Waypoint`, `LatLng`, `TrackRepository`, `WaypointRepository`)
or in libraries `:shared` already has (`kotlinx.coroutines` `Mutex`, `withLock`, `MutableStateFlow`, `StateFlow`; atomicfu
0.28.0, on `commonMain` since `ReturnWatch`).

Civil twilight is in `:shared` already (`CivilTwilight.kt`, `SunCrossing.kt`), as the dispatch says (read), and
`ComputeSundownCountdownUseCase` and `SundownLine` compile against it unedited.

## 3. JVM-only uses

Read, every line of the ten, and measured (trials 0 to 2):
- **`synchronized(lock)`**, 22 regions (`SundownWatch.kt` 12, `BackByWatch.kt` 10), each on `private val lock = Any()`
  (`SundownWatch.kt:136`, `BackByWatch.kt:79`). Kotlin's `synchronized` is JVM-only. The change is `ReturnWatch`'s, on the
  owner's word for that file (RECORD -2267: "atomicfu lock (Recommended)"; rejected: "expect/actual"): two imports
  (`kotlinx.atomicfu.locks.SynchronizedObject`, `kotlinx.atomicfu.locks.synchronized`) and `Any()` becomes
  `SynchronizedObject()`. No region, label or return changes. **On the JVM the bytecode is the same** (measured, section 6):
  `lock` is still a `java.lang.Object`, and `SundownWatch` keeps 12 `monitorenter` and 29 `monitorexit`, `BackByWatch` 10
  and 26, every instruction equal to `:app`'s today apart from the `$stable` initialiser.
- **`java.time`** in `BackBy.kt:3`-`:6`, used only by `backByAtFor` (`:31`-`:39`): section 9, D1.
- Nothing else: no `java.*` import elsewhere, no `Math.`, no `System.`, no `String.format`, no `@JvmStatic`, no
  `@Volatile`. `Mutex` and the flows are `kotlinx.coroutines`, which is common.

## 4. `internal` names

One: `internal fun nextSundownAlertDue` (`SundownWatch.kt:472`), called only at `SundownWatch.kt:319`, in the same file
(`git grep`, read). No test names it. In `:shared` it is internal to `:shared`, and nothing outside needs it (measured: the
`:app` main, unit-test and instrumented-test compiles of trial 2). No test reaches anything `private` or `internal` of the
ten files.

## 5. Cross-module smart casts

None that a compile needs (measured: no `e:` line in trial 2). **One warning goes away**, in a test:
`SundownWatchLineTest.kt:222:148`, "Unnecessary non-null assertion (!!) on a non-null receiver of type 'Long'". The line
asserts `shown.civilDuskAtEpochMillis!!` twice; in `:app` the first `!!` smart-casts the property, so the compiler calls the
second one unnecessary; across a module boundary a public property is not smart-cast, so the second `!!` is needed and the
warning is not written. Kotlin `w:` lines for `app/src`: **1,665 in the base, 1,664 in trial 2, the difference that one
line** (sorted, paths normalised; read). `:shared` writes 42 `w:` lines in both, none in a moved file.

## 6. `$stable` and the stability file

Measured from the class files of a `--rerun-tasks` compile of `:app` in both worktrees (`javap -c -p`; `$stable` read from
each class's static initialiser, absent meaning `0`) and from the Compose compiler's reports and metrics (a local,
uncommitted reports block in both).

**What leaves `:app`:** 21 classes carry `$stable`: **17 with `0`** (`BackByChoice.AtTime`, `BackByChoice.HoursFromNow`,
`BackByShown`, `ComputeSundownCountdownUseCase`, `DecideSundownAlertUseCase`, `NoBackBy`, `NoWakeUpAlarms`, the six cases of
`SundownLine`, the four cases of `SundownCountdown`) and **4 with `8`** (`SundownWatch`, `BackByWatch`, `SundownShown`,
`SundownAlertDecision`). 47 class files leave `:app` in all; one is added, `BackByAtKt` (the file facade of the split-off
function).

**Trial 2, without stability lines:** three `:app` classes read differently: `MapQuickSettings` and
`AvailabilityScreenRecording` go from `runtime` to `unstable` (each held a `BackByShown?`), and three composable parameters
`settings: MapQuickSettings` become `unstable` (the composables report, read); `knownUnstableArguments` 133 to 135.

**Trial 3, trial 2 with the 17 stable classes added to `app/compose-stability-shared.conf`** (the file's own rule: "A class
moved to :shared later is added here only if it was stable", as the leaves, the way back and the abandoned-track rule did):
- Composables: **no parameter's stability changes**; the composables report is line for line the base's. Metrics equal for
  arguments and composables (skippable 998, known-stable arguments 18,864, unknown 1,072, known-unstable 133); the class
  counts fall by the classes that left (1,115 to 1,094).
- Class reports: `AppContainer` and `TrackRecordingUiState` stay `unstable` (`sundownWatch`, `backByWatch` read `unstable`
  instead of `runtime`; both were `8`); `MapQuickSettings` and `AvailabilityScreenRecording` stay `runtime`, their
  `backBy` fields now `stable`, and `BackByShown` drops out of their runtime lists.
- **`:app` class files** (trial 3 against the base, by hash, then `javap -c -p`): **4 differ.**
  `MapQuickSettings` and `AvailabilityScreenRecording`: their `$stable` initialisers no longer OR in `BackByShown.$stable`
  (which was `0`; the same value, now known at compile time). `TrackRecordingWatchCopies`: its one call to `backByAtFor` now
  names the owner class `BackByAtKt` instead of `BackByKt`, the same signature. `SundownLineTextKt`:
  `rememberScreenSundownLine` (`SundownLineText.kt:112`) no longer passes `compute` to `changedInstance` when deciding
  whether to remember a new `produceState` block; it still keys on `position` and `currentTime`. This one comes from the
  `ComputeSundownCountdownUseCase` stability line (trial 2's class file is byte-equal to the base's). **Inferred, no change
  at run time:** `compute` is `remember { ComputeSundownCountdownUseCase() }` (`:113`), the same object for the life of the
  composition, so `changedInstance(compute)` was false after the first composition. If the owner would rather the file be
  byte-equal, that class can be left off the list; nothing in `:app` holds one as a field (the class reports name none).

So no residue for RECORD -2248's acceptance: nothing reads less stable than before.

## 7. The tests that exercise each file

No test moves (`shared/build.gradle.kts`: "No tests live here"). Files under `app/src/test` and `app/src/testDebug` naming
each file's declarations (`git grep -l -E`, read); none under `app/src/androidTest`.

| File | `:app` main users | Test files | Direct test class: cases |
|---|---|---|---|
| `SundownWatch` | 12 | 9 | `SundownWatchTest` 20, `SundownWatchAlertMomentsTest` 9, `SundownWatchLineTest` 12, `SundownWatchWakeUpTest` 5, `SundownWatchClimbAllowanceTest` 4, `SundownWatchWayHomeTest` 3 |
| `BackByWatch` | 7 | 6 | `BackByWatchTest` 26 |
| `BackBy` | 10 | 12 | `BackByTest` 6 (5 of them on `backByAtFor`, which stays) |
| `SundownLine` | 14 | 15 | `SundownLineTest` 17 |
| `ComputeSundownCountdownUseCase` | 4 | 13 | `ComputeSundownCountdownUseCaseTest` 10 |
| `DecideSundownAlertUseCase` | 3 | 1 | `DecideSundownAlertUseCaseTest` 9 |
| `SundownPreferencesRepository` | 9 | 14 | via `DataStoreSundownPreferencesRepositoryTest` (stays) |
| `SundownCountdown` | 5 | 14 | through the use cases above |
| `LastKnownLocationSource` | 10 | 6 | via `AndroidLastKnownLocationSourceTest` (stays) |
| `WakeUpAlarms` | 5 | 3 | `SundownWatchWakeUpTest`; `TrackRecordingServiceBackByLoopTest` (`testDebug`) |

Through the real entry points (CLAUDE.md, Testing): `TrackRecordingServiceSundownTest` and `TrackRecordingServiceBackByTest`
drive the watches through the recording service; `TrackRecordingSundownTest` and `TrackRecordingBackByTest` through the
recording ViewModel; `AvailabilityScreenQuickSettingsTest` and the sundown-line UI tests through the screen.

**The whole `:app` unit suite on trial 2 against the base (measured): 7,762 rows each (7,738 in `testDebugUnitTest`, 24 in
`testDebugUnitTestOlderSdks`), every row present with the same outcome, none added, none gone.** In both, 24 skipped and the
same 5 failures that fail on this machine at every base and pass in CI (the way-back report, section 7):
`RouteCardOnNavigationCardFont20EveningTest`, `RouteCardOnNavigationCardShortFont20AfterSunsetTest`,
`RouteCardOnNavigationCardShortFont20EveningTest`, `RouteCardSundownStepsAsideFont20Test`, `NextTurnRightPartSettlesTest`.
The per-case comparer shown to fail on a control (row 100 flipped, row 200 deleted: 3 lines of difference reported).

## 8. What stays in `:app`: the Android-only parts, and how each is left behind

Each behind an interface that moves and that the Android side implements, as earlier moves did (read):
- **The wake-up alarms:** `AndroidWakeUpAlarms` (`alert/AndroidWakeUpAlarms.kt:31`, `: WakeUpAlarms`), an inexact
  allow-while-idle `AlarmManager` alarm, and its receiver calling `onAlarm` on each watch (`:88`-`:89`).
- **The last known position:** `AndroidLastKnownLocationSource` (`location/AndroidLastKnownLocationSource.kt:22`,
  `: LastKnownLocationSource`), on `android.location`.
- **The preferences:** `DataStoreSundownPreferencesRepository` (`data/repository/...:39`, `: SundownPreferencesRepository`),
  as the dispatch says.
- **Delivery:** `AlertDelivery` is shared already; its Android implementation (notification, vibration) stays.
- **The wiring,** `AppContainer.kt:573`-`:599`: both watches built with `alertDelivery`, the clock, the repositories'
  `getById`, `returnWatch::arrivalJudgedFor`, `errorLog`, `wakeUpAlarms`; the sundown watch also with `lastKnownLocation`
  and `wayHomeFor`, a lambda over `WayHomeWatch.progressFor` (`:584`), which is how the trail way home reaches it without
  moving (section 10).
- **The driver,** `TrackRecordingService.kt:165`-`:166`, `:190`-`:191`, `:258`, `:323` and `service/RecordingWatches.kt:23`,
  `:33` (`begin`, `onFix`, `tick`, `end`), and the screen's `TrackRecordingWatchCopies.kt` (which calls `backByAtFor` with
  the phone's `ZoneId`, `:56`).
- **"Pick a time",** `backByAtFor`, in shape S (section 9).

What the iOS app must supply to run the watches (inferred from the constructors, read): an `AlertDelivery`, a
`CurrentTimeProvider`, a `SundownPreferencesRepository`, the track and waypoint reads (shared repositories), the returning
test (`ReturnWatch`, shared), an `ErrorLog`, a `WakeUpAlarms` (on iPhone, a scheduled local notification or nothing), a
`LastKnownLocationSource`, and a driver calling `begin`, `onFix`, `tick` and `end`. The owner's "ordinary" (Forager-iOS
RECORD -317) is the iOS half's.

## 9. What moves byte for byte, what changes, and the decision

**Byte for byte (renames only):** `SundownLine.kt`, `ComputeSundownCountdownUseCase.kt`, `DecideSundownAlertUseCase.kt`,
`model/SundownCountdown.kt`, `WakeUpAlarms.kt`. Their KDoc links name declarations `:shared` holds, except
`ComputeSundownCountdownUseCase.kt:10` (below).

**Moved, then edited (shape S):**
- `SundownWatch.kt`, `BackByWatch.kt`: the lock, section 3 (2 imports in, 1 line changed, each).
- `BackBy.kt`: `backByAtFor` (`:26`-`:39` with its KDoc), its imports (`:3`-`:6`) and `HOUR_MILLIS` (`:92`) cut out to
  `:app`'s new `domain/BackByAt.kt`, unchanged; every other line of `BackBy.kt` stays as it is (92 = 70 + 22 lines, read).
- **Comment-only KDoc edits**, as the earlier moves (`ErrorLog.kt`, `c61d70100`): links to names `:shared` cannot see
  become plain text in backticks: `SundownPreferencesRepository.kt:5`, `:8` (`MapPreferencesRepository`,
  `UnitSystemPreferenceRepository`), `:60` (`FruitingPatternAssumptions`); `LastKnownLocationSource.kt:8` (`LocationProvider`),
  `:11` (`ShownPosition`); `ComputeSundownCountdownUseCase.kt:10` (`ComputeTripWindowsUseCase`). No code line.
- `app/compose-stability-shared.conf`: the 17 lines of section 6.
- No build-file change, no version, no test edit, no workflow.

**D1, for the owner: where "Pick a time" lives.** `backByAtFor(choice, nowEpochMillis, zone: ZoneId)` turns "+1 h" into
now plus an hour, and "Pick a time 3:30 PM" into the next 3:30 PM on the phone's calendar ("A picked time earlier than now
means tomorrow", Amendment 1; across a daylight-saving change it stays 3:30 PM on the clock, `BackByTest`'s fifth case). It is
called only by the screen (`TrackRecordingWatchCopies.kt:56`) and tested by 7 call sites in `BackByTest`. The watches never
call it: they take a time already worked out (`BackByWatch.set(trackId, atEpochMillis)`).
- **S, leave it in `:app` (recommended).** Measured above: no code line changes anywhere, no test edit, no dependency. Cost:
  the iPhone's "Pick a time" is its own (Foundation's calendar), so the two phones' rule for "next 3:30 PM" is written twice
  and could differ in a daylight-saving gap.
- **K, `kotlinx-datetime` in `:shared`.** One rule on both phones. Cost: a new dependency (not in the catalog or in this
  clone's Gradle cache, so not measured here; the credits verifier's module count changes); the signature becomes
  `zone: TimeZone`, so `TrackRecordingWatchCopies` changes and `BackByTest`'s 7 calls change, a test edit the rules do not
  allow without the owner.
- **I, an interface for the calendar step**, implemented on `java.time` in `:app` and on Foundation on iOS. One shared
  "+N h or the next occurrence" shape, two calendar implementations. Cost: a new interface, a changed signature, the same
  test edits as K.

Under K or I, section 11's prediction changes (the test rows of `BackByTest` change by edit) and is rewritten before the
move. Under S, it stands as written.

**The commits, as the earlier moves:** this report alone, pushed; then **the renames alone** (ten `git mv`, unedited);
then **the edits** (the lock, the split, the comments, the stability lines). `git diff --cached --stat` read before each.
CI runs on the last.

**Modular-code answers.** No touched file grows past about 400 lines (`SundownWatch.kt` 482 to 484, already over 400 and
under 800; the change is two imports); one new file, `BackByAt.kt` (23 lines, one job: the calendar step for "Pick a
time"); nothing order-dependent moves (no composable, Back handler or effect).

## 10. `WayHomeWatch`: later, not in this move

`domain/wayhome/WayHomeWatch.kt` (319 lines) imports `nextturn.HeldRouteTurns`, `RouteTurns` and `RouteTurnsReader`
(`:14`-`:16`), which are the trail way home's next-turn package (14 files in `:app`'s `domain/nextturn/`, none in
`:shared`), takes `findWayHome: suspend (Track, Waypoint?) -> WayHomeResult` (`:92`), and has 9 `synchronized` regions
(read). The owner kept the trail way home in `:app` ("Walked track first", dispatch 2026-12-04-04). The sundown watch does
not need it moved: it reads the way home through a lambda, `wayHomeFor: (String) -> PathHome?` (`SundownWatch.kt:134`),
which `AppContainer` fills from `WayHomeWatch` (`:584`) and the iPhone can leave `{ null }` (the default) until its way home
exists. So `WayHomeWatch` belongs with the trail way home's own move, not this one.

## 11. Mechanism prediction, for shape S (nothing below has run on a move commit)

Baseline: **CI run 47507053956**, the `push` run on `pre-main` at `5afcc07f8` (success; read). Its code is this branch's
code before the move; this report changes only `docs/`.

1. **Compile.** No ` e: ` line in any job; the metadata step green; `:app` Kotlin `w:` lines for `app/src` one fewer than
   the baseline's in build and Street, the one of section 5 and no other; the instrumented-test compile green.
2. **E1.** Every baseline row present with the same outcome; no row added, none gone (no test changes). Street's counts
   equal. The five machine-only tests pass in CI.
3. **E2, on a throwaway `shared-sundown-backby-revert` from the move's head, one commit, three plants in the moved files:**
   P1 `backByLineShown`'s `<=` becomes `<` (`BackBy.kt`, the owner's "At exactly one hour it shows"); P2 `fired =
   decision.spent` deleted (`SundownWatch.kt`, "once per recording each"); P3 `if (fire) alertedFor = at` deleted
   (`BackByWatch.kt`, one alert at the time). **Exactly these 26 reds**, in `testDebugUnitTest` of the build job and the same
   in Street; none in `testDebugUnitTestOlderSdks`:
   - P1 (2): `BackByTest` "the line shows from one hour before the time, and stays once it has passed" ("at exactly one
     hour", `:62`); `AvailabilityScreenQuickSettingsTest` "the strip shows Back by under the sunset line only in the last
     hour" (no node `strip-back-by-line`, `:210`).
   - P3 (5), `BackByWatchTest`: "nothing before the time, one alert at it, overriding silence, saying the time and the
     recording" (`:82`, 120 alerts for 1); "+30 min moves the time to 30 minutes from now, which is shown, and alerts again
     then" (`:123`); "changing the time after it fired arms it again for the new time" (`:157`); "without Return, being at
     the start does not end it" (`:253`); "a fix asks for an evaluation only once the time has come and not yet alerted"
     (`:345`).
   - P2 (19): `SundownWatchTest` 8 ("heads-up 30 minutes before the leave-by time, then leave-by, then sunset, each once";
     "the leave-by time moves earlier as the track grows, and fires at once when it passes now"; "a recording started past
     the leave-by time fires leave-by at once, with the heads-up spent"; "with no GPS fix the walk back is unknown and the
     leave-by time falls back to sunset minus the margin"; "a network fix on the whole second gives no walk back, and the
     leave-by time falls back"; "a short walk out reads at least, from the default pace"; "at the start without having
     tapped Return, the alerts still fire"; "a recording with no live reading at all still gets a sunset time and its
     alerts, from the last known position"); `SundownWatchAlertMomentsTest` 7 ("alerts turned on mid-walk before the
     heads-up time fire each alert at its own tick"; "alerts turned on between the heads-up and the leave-by time sound the
     heads-up at the turn-on tick"; "alerts turned off over the leave-by time and back on sound the leave-by late, once, at
     the turn-on tick"; "reaching the start with the alerts off does not silence them once they are turned on away from
     it"; "arrived with the alerts on, after the heads-up, nothing more fires, through alerts off and on again"; "a longer
     margin set after the heads-up sounds the leave-by at the next tick, and the sunset stays put"; "a shorter margin set
     before the heads-up moves every leave-by moment later by the difference"); `StartBackNowTest` 3 ("a recording started
     past the leave-by time says start back now, names no time, and fires once"; "a margin change that puts leave-by behind
     now gives start back now on the leave-by alert"; "a leave-by alert decided within its own minute still names its
     time"); `ReturnArrivalAlertsTest` 1 ("the sundown alerts still fire at the start after a return the walker ended
     themselves, as before").
   Each message names a repeated alert (P2, P3) or the one-hour boundary (P1), so none is stale or unrelated. Measured
   locally on the base and on trial 3 (section 12): the same 26 rows, the same messages, per case identical.
4. **E3.** The moved classes leave `:app`'s dex files for the dex holding `:shared`'s classes (`ReturnWatch`, `GeoDistance`
   there); `BackByAtKt` added to `:app`'s; dex file count unchanged. D8's synthetic classes may add to the count, as the
   abandoned-track move's one lambda did.
5. **`$stable`:** as trial 3: 21 classes gone, no remaining `:app` class's value changed; composables unchanged; skippable
   998, known-unstable arguments 133.
6. **`:app` bytecode:** the four classes of section 6 (`MapQuickSettings`, `AvailabilityScreenRecording`,
   `TrackRecordingWatchCopies`, `SundownLineTextKt`), plus the version-string classes in CI's APK (`BuildConfig`,
   `AppUserAgent`, `AvailabilitySettingsUiKt`); nothing else. The watches' own bytecode in `:shared`'s jar equal to `:app`'s
   today apart from `$stable`.
7. **Verifiers.** Both "Verified" lines in build and Street with the baseline's module count (no dependency added); the
   schema-export check unchanged; lint's issues equal; release, route cutter, map style, tile worker green.
8. **The metadata step:** green; it would have shown trial 1's 73 errors had the lock or `java.time` been left as they are.
9. **The pin:** the head commit and `git rev-parse <head>:shared`, after its CI run is green.

## 12. What was run locally, and where

Scratch worktrees of this clone under the session's scratchpad, detached at `5afcc07f8`, never committed or pushed: `base`
and `trial`. Gradle 9.9.3, JDK 21 from the dev environment, `--offline`, `-Pkotlin.compiler.execution.strategy=in-process`,
`--no-build-cache`; a local Compose reports block in both for section 6.
- Trials 0 and 1: the metadata compile (88 and 73 errors).
- Trial 2: metadata, `:shared:jvmJar`, `:app` main, unit-test and instrumented-test compiles, and the base the same;
  warnings compared; the whole unit suite on both, per case.
- Trial 3: trial 2 plus the 17 stability lines; `--rerun-tasks` compiles of both for `$stable`, reports, metrics and class
  hashes.
- Plants P1 to P3: on the base, then on trial 3, by `sed` on copies saved first, the whole suite (no `e:` line in either
  build log; 7,738 tests, 31 failed: the 26 and the 5 machine-only), restored from the copies, `sha256sum -c` OK.
- Not yet done: section 9's comment edits (comments only; no compile can see them).

## 13. Disclosures

**Confirmed against inferred.** Confirmed by reading: the ten files whole; their users by `git grep`; the Android
implementations and the wiring; `WayHomeWatch`'s imports; the baseline run. Confirmed by measuring (scratch): the closure
(trials 0 to 2); the compiles; the warnings; `$stable`; the reports and metrics; the class-file differences; the lock's
bytecode; the full suite; the plants' reds on the base and on the moved tree. Inferred: that `SundownLineTextKt`'s dropped
`changedInstance(compute)` changes nothing at run time (section 6); what the iOS app must supply (section 8).

**Could not determine.** The iOS compile of the ten (no macOS host here; the iOS repository's half). Shown: the
common-metadata compile. Option K's build (the library is not in this clone's offline cache).

**Premises that were wrong.**
- "`model/SundownCountdown.kt`": it is `domain/model/SundownCountdown.kt`.
- The dispatch's list is not the closure: `WakeUpAlarms.kt` and `LastKnownLocationSource.kt` move too (trial 0), and
  `BackBy.kt` cannot move whole (`java.time`).

**Decided beyond scope (pending the owner's D1).**
- Moving `WakeUpAlarms.kt` and `LastKnownLocationSource.kt`, unedited: both are interfaces with no Android type, and the
  alternative (new interfaces in `:shared`) would edit the watches' constructors.
- atomicfu's lock in both watches, on the owner's word for `ReturnWatch` (RECORD -2267), not a new choice: the same two
  imports and one line, the same JVM bytecode. If the owner wants that word for these two files as well, it is asked with D1.
- The comment-only KDoc edits and the 17 stability lines, as every earlier move.
- The plants' places and forms, each on an owner's rule ("At exactly one hour it shows"; "Once per recording each"; one
  alert at the time).
- The baseline is pre-main's own push run, not a hand-started run on this branch: same code.

# The owner's answer, and the move

## 14. D1 answered

RECORD -2302, the owner's verbatim choice: **"Leave it in Android (Recommended)"** (rejected: "kotlinx-datetime in
:shared", "A small interface"). Shape S: `backByAtFor`, its four `java.time` imports and `HOUR_MILLIS` move unchanged into
`:app`'s `domain/BackByAt.kt`; the iPhone writes its own "Pick a time" rule. The planner, relaying it, kept the rest of
section 13 as decided: the two interface files moved unedited; atomicfu's lock by RECORD -2267's precedent; the comment-only
KDoc edits; all 17 stability lines, `ComputeSundownCountdownUseCase`'s included, with the `SundownLineTextKt` remember-key
difference recorded as section 6 describes; pre-main's push run as the baseline. `origin/pre-main` is still `5afcc07f8`
(read, fetched before this commit), so no merge. Section 11's prediction stands as written.

## 15. As built

- **`cfd277445`**, this report to section 13, alone (`git diff --cached --stat`: the one file, 350 lines), pushed before
  anything was staged to move. **`5f393aa47`**, section 14 (the owner's answer), alone, pushed.
- **`254e2295b`**, the ten renames alone (`git diff --cached --stat -M`: ten files, 0 insertions, 0 deletions). Unlike the
  abandoned-track move's, this tree does not compile for common code on its own (trial 1's 73 errors); renames and edits
  are kept apart as the rules ask, and CI runs on the next commit.
- **`9ac40edde9d138b2e51739582419efc2277ab39e`**, the edits alone (`git diff --cached --stat`: 8 files, 56 insertions, 30
  deletions): the lock in both watches, each with a two-line comment naming why (not in section 9's list; comment only,
  the same words `ReturnWatch.kt` carries); `BackBy.kt` less 22 lines; `BackByAt.kt` added (23 lines, copied from the
  trial); the six KDoc lines of section 9 in backticks; the 17 stability lines. `BackBy.kt`, `BackByWatch.kt`,
  `SundownWatch.kt`, `BackByAt.kt` and the stability file were copied from trial 3, whose plant run had been restored and
  checked with `sha256sum -c`. Compiled locally before the commit (metadata, `:app` main, unit-test and instrumented-test
  compiles; no `e:` line).
- **For Forager-iOS to pin:** commit **`9ac40edde9d138b2e51739582419efc2277ab39e`** (CI run 47600566539, green on attempt
  3), `git rev-parse 9ac40edde:shared` = **`e0cb10862d02c7c4a400659ebe3360df8557671e`**. The report commit after it
  changes nothing outside `docs/`.
- **Correction to section 6:** 46 class files leave `:app`, not 47 (counted again by hash list, read).

## 16. Evidence, against section 11

### Runs

- **Baseline, run 47507053956**, the `push` run on `pre-main` at `5afcc07f8`. Success. Read: build 145633649887, Street
  145633649821, release 145633649869, lint 145633649826.
- **Move, run 47600566539** (`workflow_dispatch`), `shared-sundown-backby` at `9ac40edde`. **Success on attempt 3.**
  Attempt 1: build 145927578822 green (read; its artifacts are the ones compared below), Street 145927578628 failed at
  configuration, "Plugin [id: 'org.jetbrains.kotlin.android', version: '2.4.21', apply: false] was not found". Attempt 2
  (failed jobs only): Street 145935587964 compiled and passed `testDebugUnitTest`, then `testDebugUnitTestOlderSdks`
  failed 4 classes at `classMethod`, each "java.lang.AssertionError at MavenArtifactFetcher.java:129 ... Caused by:
  java.io.IOException at HttpURLConnection.java", Robolectric unable to fetch an older SDK's jar. Attempt 3 (failed jobs
  only): Street 145942796299 green. Every other job green on attempt 1.
- **Planted, run 47600572460** (`workflow_dispatch`), `shared-sundown-backby-revert` at `b3c2f3c1e` (one commit on the
  move, P1 to P3; `git diff --stat`: three files, 1 insertion, 3 deletions; never to merge). Failure, as planted. Build
  attempt 1 (145927598504) failed before any test, "Could not GET '.../nativeruntime-dist-compat-1.0.18.jar'. Received
  status code 429"; rerun alone, build attempt 2 (145935591563) ran the tests and is read. Street attempt 1 (145927598532)
  ran the tests and is read. Street attempt 2 (rerun with the build) gave the same 26 and, in
  `testDebugUnitTestOlderSdks`, 2 classes failed at `classMethod` with the same `IOException` fetch failure; not rerun again,
  since attempt 1 already holds Street's planted result.

Scripts (scratch, not committed): a per-case extractor, a normalised dex comparer, warnings filters. The per-case and dex
figures below are mine, from the runs' downloaded artifacts; anyone can re-derive them from the named runs.

### 1. Compile: **held**
No ` e: ` line in any job read. Kotlin `w:` lines for `app/src`, sorted: build 1,665 to 1,664, Street 1,659 to 1,658, the
one line of section 5 in each and no other difference; release 28 and 28, lint 28 and 28, equal.

### 2. E1, per-case list: **held**
Baseline 7,762 rows (7,738 `testDebugUnitTest`, 24 `testDebugUnitTestOlderSdks`); move 7,762: every row the same outcome,
none added, none gone (24 skipped, nothing failed). Street "1170 suites: {'tests': 7732, 'failures': 0, 'errors': 0,
'skipped': 24}" in both. The five machine-only tests passed in both.

### 3. E2, the planted control: **held exactly**
Build attempt 2: no ` e: ` line; "7738 tests completed, 26 failed, 24 skipped"; the 26 failing names equal section 11 item
3's list, line for line. Per case against the move run's artifacts: exactly 26 rows `pass` to `failure`, nothing else;
`testDebugUnitTestOlderSdks` unchanged. Street attempt 1: no ` e: `, "7708 tests completed, 26 failed, 24 skipped", the same
26 names. The real branch holds the unedited lines (`<=` in `BackBy.kt`, `fired = decision.spent` in `SundownWatch.kt`,
`if (fire) alertedFor = at` in `BackByWatch.kt`, read at `9ac40edde`).

### 4. E3, where the classes are: **held**
Both debug APKs: 27 dex files. 46,823 class names in the base, 46,824 in the move: **48 moved** (43 from `classes12.dex`, 5
from `classes21.dex`) to `classes2.dex`, which holds `:shared`'s classes (`ReturnWatch`, `GeoDistance` there in both): the
46 class files that left and D8's `LastKnownLocationSourceKt$$ExternalSyntheticLambda0` (`NoLastKnownLocation`) and
`SundownWatch$$ExternalSyntheticLambda0`. One added, `BackByAtKt`, in `classes12.dex`. None gone.

### 5. `$stable`: **held** (local, trial 3, section 6)

### 6. `:app` bytecode: **held**
Normalised `dexdump -d` (addresses, pool indices and dex headers removed), class by class: among classes that stayed in
`:app`, exactly **7 differ**: the four of section 6 (`MapQuickSettings`, `AvailabilityScreenRecording`,
`TrackRecordingWatchCopies`, `SundownLineTextKt`) and the version classes `BuildConfig`, `AppUserAgent`,
`AvailabilitySettingsUiKt`. 28 of the 48 moved classes also differ in the dex; read for the two watches: their line
numbers (4 lines added above the code), the lost `$stable`, and register numbers and local-variable ranges in debug code
(for example `move/from16 v18, v2` against `v17`). **Not predicted at this level:** section 11 item 6 said the watches'
own bytecode equals `:app`'s apart from `$stable`; that holds for the JVM class files (`javap -c`, section 6) but D8's
debug-build register allocation differs. Inferred, no change in behaviour: every JVM instruction is equal, and the debug
local-variable tables are what differ (atomicfu's inline `synchronized` against the standard library's, and `:shared`'s
compiler not marking inline scopes, as the way-back move found).

### 7. Verifiers, jobs: **held**
"Verified: credits/software.json covers all 198 modules on releaseRuntimeClasspath…" and "Verified: no test-only class or
manifest entry in app-debug.apk." in build and Street of both runs; "Verified: app/schemas/ is exactly what the build
exported." in both builds. Lint: 15 issues each, identical by id, severity, message, file and line. Release, route
cutter, map style, tile worker green.

### 8. The metadata and instrumented-test steps: **held**
`:shared:compileCommonMainKotlinMetadata` ran in the move's build job ("BUILD SUCCESSFUL in 8s") and in the planted run's;
`:app:assembleDebugAndroidTest` ran and BUILD SUCCESSFUL in the move's build job.

### Predictions scored
Items 1 to 5, 7 and 8 held as written. Item 4's open count settled at 48 (two D8 synthetics). Item 6 held for `:app`'s
classes; for the moved watches it held on the JVM and not in the debug dex's register numbering (above). Not predicted:
the plugin-not-found and Robolectric fetch failures, rerun job by job, and the lock comments.

## 17. Disclosures for sections 15 and 16

**Confirmed against inferred.** Read: every run, job, log and artifact named; both APKs' dex layout; both lint reports.
Measured locally: `$stable`, the reports, the class files and the plants on trial 3, whose tree is the move's apart from
the six KDoc lines and the two lock comments. Inferred: that the debug dex's register differences in the moved watches and
`SundownLineTextKt`'s dropped key change nothing at run time.

**Could not determine.** The iOS compile of the ten files (the iOS repository's half); anything on a phone.

**Premises that were wrong.** Section 13's; mine, the 47 class files of section 6 (46), and item 6's reach into the dex.

**Decided beyond scope.** As section 13; and the two lock comments; and not rerunning the planted run's Street a second
time, since its attempt 1 already holds the planted result.

## 18. After the review (`docs/audits/2026-12-05-shared-sundown-backby-review.md`; the owner, RECORD -2303: "Fix S1, S2, merge (Recommended)")

**S1, what the lock change is.** Only each watch's lock declaration changed: `private val lock = Any()` became
`private val lock = SynchronizedObject()` (`SundownWatch.kt`, `BackByWatch.kt`), with two imports added,
`kotlinx.atomicfu.locks.SynchronizedObject` and `kotlinx.atomicfu.locks.synchronized`. The second import is what makes every
existing `synchronized(lock) { ... }` call resolve to atomicfu's `synchronized` instead of the standard library's. **Every
locked block is untouched**: no block was rewritten, none uses `withLock`, and no label, return or body changed (`git diff
-M 5afcc07f8 9ac40edde` on the two files: the two imports, the declaration and the two-line comment, nothing else). Where
sections 3, 9 and 15 speak of "the lock in both watches", this is what they mean. The safety argument is the same call sites
with a different implementation behind the same name, equal on the JVM (section 6). A file in `:shared` that used
`synchronized` without the atomicfu import would still compile on the JVM, with the standard library's, and fail only in
the common-metadata or iOS compile; CI's metadata step is what catches that today.

**S2, which commit to pin.** Forager-iOS should pin **`9ac40edde9d138b2e51739582419efc2277ab39e`**, the commit CI ran on
(run 47600566539, green on attempt 3), with `git rev-parse 9ac40edde:shared` =
`e0cb10862d02c7c4a400659ebe3360df8557671e`. The branch head is later and **docs-only**: `fd0956be1` and this commit change
only this report (`git diff --stat 9ac40edde <head>`: this file alone), so the head's `shared` tree is the same
`e0cb10862…`. No CI run exists on the docs-only commits (`gh run list --branch shared-sundown-backby`: only 47600566539,
on `9ac40edde`); none was started, since they change nothing a run builds.
