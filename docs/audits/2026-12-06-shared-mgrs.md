# The MGRS converter into `:shared`: pre-build report (dispatch 2026-12-06-01)

Dispatch: `prompts/preserved/2026-12-06-01-mgrs-shared.md` on `records-after-173` (`1d043de51`), read from the file
itself. Intent RECORD -2305; Forager-iOS RECORD -331, -335. The owner's words, verbatim, as the dispatch quotes them:
**"MGRS + landscape L before release"** and "It's reset and ready to go. Full speed ahead!". Rules as dispatch
2026-12-04-04 and the chain it cites (2026-12-04-01, 2026-12-03-05, 2026-12-03-03, 2026-12-02-02), all read. `CLAUDE.md`
and `.claude/skills/modular-code/SKILL.md` read at `origin/pre-main`; the sundown and Back-by report
(`docs/audits/2026-12-05-shared-sundown-backby.md`) read for the shape of the evidence.

Every claim is marked (read), (measured) or (inferred), or says it could not be determined. "Measured" means a local build
or program in a scratch worktree of this clone, detached at `5ab4ed49f`, never committed (section 9).

**Outcome of this report: the move cannot be made without an owner's decision, so nothing has been staged to move.** Two
questions, sections 5 and 6:
- **D1.** `MgrsConverter` does not hold MGRS maths of its own. It calls NGA's Java library `mil.nga:mgrs` 2.1.3
  (`MgrsConverter.kt:5`-`:6`, `:56`), which `commonMain` cannot use. Sharing the converter means porting that library's
  conversion path to Kotlin, putting it behind an interface, or leaving it in `:app`. Each is an architectural choice with a
  dependency, credits or iOS consequence (CLAUDE.md, "Working with ambiguity").
- **D2.** The easting and northing are written with `"%05d".format(...)` (`MgrsConverter.kt:58`-`:59`), which takes the
  phone's default locale. On a phone set to Arabic, Persian, Marathi, Bengali, Nepali or Burmese, the digits come out in
  that script today (measured on the JVM, section 4). Common Kotlin has no `String.format`. Keeping those digits needs a
  platform hook. Writing ASCII digits changes the string on those phones, and the dispatch's rule is that "Any output change,
  even one digit or one space, is a stop-and-report".

## 1. Base and branch

- `origin/pre-main` is `5ab4ed49f` (read, fetched at the start), the merge of PR #532 (the sundown and Back-by move).
- Branch `shared-mgrs` cut from it, in its own worktree of this clone. This report is its first commit.
- No recently updated branch on the remote changes an MGRS file, `app/compose-stability-shared.conf`,
  `gradle/libs.versions.toml` or `shared/build.gradle.kts`. I read `git diff --name-only origin/pre-main...<branch>` for the 16
  most recently updated branches. The only hit was `records-after-173`, which carries the dispatch.

## 2. The files

| File (`app/src/main/java/.../app/`) | Lines | Declares | Imports |
|---|---|---|---|
| `domain/MgrsConverter.kt` | 62 | `object MgrsConverter`, `MIN_SUPPORTED_LATITUDE`, `MAX_SUPPORTED_LATITUDE`, `convert` | `model.LatLng`, `model.MgrsCoordinate`, `mil.nga.grid.features.Point`, `mil.nga.mgrs.MGRS` |
| `domain/model/MgrsCoordinate.kt` | 24 | `sealed interface MgrsCoordinate`, `Grid(value)`, `Unsupported(reason)` | none |

(read; `wc -l`). `LatLng` is already in `:shared` (`shared/src/commonMain/.../domain/model/LatLng.kt`, read).

**Trial 0: the two files `git mv`'d unedited into `shared/src/commonMain/kotlin/...`, packages unchanged (measured).**
`:shared:compileCommonMainKotlinMetadata` failed with 6 `e:` lines and no others:
- `MgrsConverter.kt:5:8` and `:6:8`: unresolved reference `mil` (the two NGA imports);
- `:56:20` `MGRS` and `:56:30` `Point`: the library call;
- `:58:30` and `:59:31`: unresolved reference `format` on receiver of type `String`.

`MgrsCoordinate.kt` compiles in common code unedited. It has no import and no JVM-only use (read).

## 3. Every dependency of the conversion, and what common code has for it

What `MgrsConverter.convert` reaches (read: the source, and `javap -c -p` of the library jars from the local Gradle cache):

1. **`mil.nga:mgrs` 2.1.3** (`gradle/libs.versions.toml:68`, `:138`; `app/build.gradle.kts:582`
   `implementation(libs.nga.mgrs)`). It brings `mil.nga:grid` 1.1.2, `mil.nga:sf` 2.2.2 and `mil.nga:color` 1.0.0, all four
   listed in `app/src/main/assets/credits/software.json` (`:289`, `:299`, `:309`, `:319`). It is plain Java. Nothing else in
   `app/src` imports `mil.nga` (`git grep`, read). `MGRS.from(Point)` (read, bytecode) does these steps:
   - `Point.copy().toDegrees()`;
   - clamps the latitude to [-80, 84];
   - `GeometryUtils.normalizeWGS84` (from `sf`: normalises the longitude with a 180° bound);
   - `UTM.from(point)`: the zone number from `GridZones.getZoneNumber` (the Norway and Svalbard exceptions), then the
     transverse Mercator series in `UTM.from(Point, int, Hemisphere)`, 461 lines of bytecode;
   - `GridZones.getBandLetter`, `getColumnLetter`, `getRowLetter`;
   - easting and northing as `(long) (utm % 100000.0)`, a truncation (`drem`, `d2l`).
   **The Java maths is inside the library.** Across the seven classes on or near that path there are 89 `Math.pow`, 75
   `Math.cos`, 43 `Math.sin`, 23 `Math.sqrt`, 6 each of `Math.atan`, `Math.exp`, `Math.floor`, 5 `Math.ceil`, 5
   `Math.round`, 4 `Math.log` and 3 `Math.tan`. That count includes the inverse (`toPoint`) and the parser, which `convert`
   does not call (measured, by count over `javap` output). The library's own `String.format`, `DecimalFormat` and
   `Locale.getDefault` calls are in `MGRS.coordinate(GridType)` and `UTM.format()`, which `convert` does not call (read).
   `getColumnRowId()` is two `char`s concatenated (read).
2. **`String.format`**, Kotlin's `"%05d".format(long)` at `MgrsConverter.kt:58`-`:59`. That is
   `java.lang.String.format(fmt, args)` with the default locale: section 4.
3. **String templates.** `"${mgrs.zone}${mgrs.band}"` is an `Int` and a `Char` (`StringBuilder.append`, no locale). The
   `Unsupported` reason has `$MIN_SUPPORTED_LATITUDE` and `$MAX_SUPPORTED_LATITUDE`. These are `const`, so the compiler folds
   them to text. It also has `${location.lat}`, a runtime `Double.toString`. On the JVM that call is the same in `:app` and
   in `:shared`'s jar (inferred: the same Kotlin template on the same target). On Kotlin/Native, `Double.toString` is
   Kotlin's own and may print some doubles differently. That would affect only the iPhone's reason text. No Android caller
   shows the reason: the strip prints "MGRS unavailable" (`AvailabilityPureFunctions.kt:116`), and the rows, the record
   details and the bubbles print nothing. Only `MgrsConverterTest.kt:106`, `:114` read it, with `contains(...)` (read).
4. **No other JVM-only use** in either file: no `java.*` import, no `Math.`, no `System.`, no `@JvmStatic`, no lock.

## 4. The locale finding (D2's evidence)

`"%05d".format(x)` in Kotlin is `java.lang.String.format(Locale.getDefault(FORMAT), "%05d", x)`. Java's `Formatter`
localises `%d` digits through the locale's zero digit. Measured on this machine's JDK 21 (CLDR), `String.format(locale,
"%05d", 123L)`:
- `en-US`, `de-DE`, `hi-IN`: `00123`;
- `ar`, `ar-EG`, `ar-SA`: Arabic-Indic digits;
- `fa`, `fa-IR`: Extended Arabic-Indic;
- `mr-IN`, `ne-NP`: Devanagari;
- `bn-BD`: Bengali;
- `my-MM`: Myanmar;
- `th-TH-u-nu-thai`: Thai.

So today, on a JVM with such a default locale, the converter writes the zone and the letters in ASCII and the ten digits in
the locale's script. **On Android this is inferred, not measured:** Android's `java.util.Formatter` also takes the zero digit
from the locale's `DecimalFormatSymbols` (ICU), which is the behaviour Android lint's `DefaultLocale` check warns about. No
phone or emulator was run in such a locale for this report. The app ships English strings only (no `res/values-*` language
folders, read), but the phone's locale still sets `Locale.getDefault()`.

Precedent in the same strip: the decimal-degrees text pins `Locale.US` on purpose (`AvailabilityPureFunctions.kt:108`-`:111`,
dispatch 2026-09-28-677, RECORD -680), "so a comma-decimal phone cannot print" a pair that no longer reads as two numbers.
The MGRS path has no such pin (read).

Common code's choices, none of them byte-equal on every locale:
- `toString().padStart(5, '0')` (ASCII always);
- a platform formatting hook (`expect`/`actual`, or part of an interface), keeping today's digits on Android.

No unit test runs under a non-ASCII default locale (inferred: no test sets `Locale.setDefault`, and the CI runners' locale is
the default). So **every existing test would pass under either choice**, and none of them can show the difference (CLAUDE.md,
"A check that passes because it never saw the data that could fail it").

## 5. D1, for the owner: how the conversion reaches common code

The iPhone needs the same MGRS string. Three shapes, priced below; none is built.

- **P, port NGA's conversion path to Kotlin in `:shared`.**
  - **What moves or is written:** `MgrsCoordinate.kt` unedited; `MgrsConverter.kt` with its two NGA lines replaced by a
    call to a new common file, the port of `MGRS.from` and what it reaches. That is `normalizeWGS84`'s longitude step, the
    zone number with its exceptions, the band letter, the transverse Mercator series and the column and row letters.
    Inferred size: 150 to 250 lines of Kotlin, from the bytecode, so one new file of one job, under the 400-line aim.
  - **Licence:** MIT, so the port needs NGA's notice in the credits.
  - **Evidence on Android:** the library stays in `:app`, at least as `testImplementation`, as the oracle. A new test over a
    synthetic grid of points, at 0.1° or finer across [-80, 84] by [-180, 180] plus the zone and band edges, asserts the
    port's string equals the library's, byte for byte. On the JVM `kotlin.math` calls `java.lang.Math` (inferred: the
    standard library maps them one to one), so equality there is expected and checkable.
  - **Costs:**
    - A build change: the dependency moves from `implementation` to `testImplementation`, or stays.
    - If it leaves the APK, the credits verifier's module count changes (198 today, per the last report) and four credits
      entries go.
    - A new test file.
    - On iOS, Kotlin/Native's `sin`, `cos` and `pow` come from the platform's maths library and may differ from Java's in
      the last bit. A truncated metre then differs only when a value lies within that last bit of a whole metre (inferred,
      rare). Only the iOS repository can measure it.
  - **Gain:** one conversion written once, on both phones.
- **I, an interface in `:shared`, the conversion supplied by each platform.**
  - **What it is:** `MgrsCoordinate`, the range check and the string assembly move to common code. The step from latitude
    and longitude to zone, band, letters, easting and northing sits behind a `fun interface` that `:app` implements on
    `mil.nga:mgrs`, as today, and the iPhone implements on its own library.
  - **iOS side, not checked from here:** NGA publishes an iOS MGRS library (`mgrs-ios`). I made no network check, so its
    Kotlin/Native interop and its agreement with the Java library are unknown.
  - **Costs:** `MgrsConverter` stops being an `object` with a static `convert`, or holds a settable implementation. Its 6
    `:app` call sites in 5 main files (section 7) and the 6 test files that call it change, or a default wiring is added. The two phones
    run two codebases.
  - **Gain:** no maths port.
- **L, leave it in `:app`.** Nothing changes on Android. The iPhone writes its own MGRS, and the two phones' strings could
  differ unseen. Only `MgrsCoordinate.kt` could move, alone and unedited.

**My recommendation, labelled as mine:** P. It is the only shape where one piece of code produces the string on both phones,
which is what the owner's "MGRS + landscape L before release" (the iPhone's strip shows MGRS "as Android's does") asks for.
On Android, byte equality with today's library can be shown over a dense synthetic grid before anything ships. Its cost is a
build change and a test file, both the owner's to allow (the rules: "no build file, no test" without the owner's word).

## 6. D2, for the owner: the digits

- **A, keep today's digits:** locale-dependent, ASCII on most phones and the locale's script on some. Byte-equal on Android
  in every locale. In common code this needs a platform formatting hook (an `expect fun` in `:shared` with `jvm` and iOS
  `actual`s, which `:shared` does not yet have for any function; or one more member of I's interface).
- **B, ASCII digits always,** as the decimal-degrees text already pins `Locale.US` (RECORD -680). It is plain common
  Kotlin. **It changes the string on phones in the locales of section 4,** where the easting and northing would read in ASCII
  instead. Byte-equal everywhere else.

The dispatch makes any output change a stop, so B cannot be chosen here. I note, as an observation and not a
recommendation, that MGRS is defined over ASCII digits, and today's mixed string (ASCII zone and letters, then native digits)
is a form other MGRS tools may not read. That argues for B as a fix, but a fix is the owner's call.

## 7. Callers and tests (read, `git grep`)

`:app` main callers of `MgrsConverter.convert`, 6 call sites in 5 files:
- `ui/availability/AvailabilityPureFunctions.kt:114` (`coordinatesStripText`, the strip);
- `ui/availability/AvailabilityTripsWaypointsUi.kt:172`, `:311` (the trip and waypoint rows);
- `ui/log/RecordDetailsContent.kt:59`;
- `ui/log/RecordDetailsTripContent.kt:28`;
- `ui/map/MapBubbles.kt:403` (`mgrsOf`);
- `ui/availability/CompassElevationStrip.kt` imports it (`:11`) for a KDoc link only (`:24`).

Tests:
- `MgrsConverterTest` has 14 cases, pinned strings at real places cross-checked against GeoTrans.
- `MadeUpPlaceTest` pins the test place's grid reference.
- These call `convert` to build expected values: `TripScreenTestFixtures.kt:49`, `WaypointBubbleElevationTest.kt:116`,
  `RecordDetailsSheetTest.kt:818`, `MapBubblesTest.kt:188`, `:199`, `:290`.
- `AvailabilityScreenMapIconStackTest` and `NavigationHudReadoutTest` pin a literal grid string.

No test moves (`shared/build.gradle.kts`: "No tests live here"). Under P and I, the byte-equality test over the synthetic
grid would be new, in `:app`'s unit tests.

`$stable`, measured later: `Grid` and `Unsupported` are data classes of one `String` each, and `MgrsConverter` is an
`object`. If they move, they would lose `$stable` as every earlier moved class did, and go into
`app/compose-stability-shared.conf` if stable. I have not measured whether any composable holds one as a parameter
(inferred from the call sites above: they are consumed inside composables, and none is passed as a parameter). This is
measured after the owner's answer, as section 6 of the sundown report did.

## 8. Modular-code answers

1. **Files touched, and their size:** `MgrsConverter.kt` (62), `MgrsCoordinate.kt` (24); under P one new file in `:shared`
   (about 150 to 250 lines, inferred) and one new test file; `app/compose-stability-shared.conf` (67); under P, possibly
   `app/build.gradle.kts` (the dependency's scope) and the credits file.
2. **Size:** nothing goes over about 800 lines.
3. **New files:** under P, the port (one job: latitude and longitude to MGRS parts) and the grid test.
4. **Order:** nothing order-dependent moves. No composable, Back handler or effect.

## 9. What was run locally, and where

A scratch worktree of this clone under the session's scratchpad, detached at `5ab4ed49f`, never committed or pushed. Gradle
`--offline`, `-Pkotlin.compiler.execution.strategy=in-process`, `--no-build-cache`, the dev environment's JDK 21.
- Trial 0: the two `git mv`s and `:shared:compileCommonMainKotlinMetadata`. Exit 1, the 6 errors of section 2.
- `javap -c -p` of `mil.nga:mgrs`, `grid` and `sf` from the local Gradle cache: the call path and the `Math` counts of
  section 3.
- A one-file Java program, the `%05d` digits per locale of section 4.

Not run: the whole suite, the `$stable` measurement, any plant, and any port. All of them depend on D1 and D2.

## 10. Mechanism prediction

Not written. It depends on D1 and D2: P adds a test and may change the APK's library set; I changes call sites; A adds an
`expect`/`actual`. Each gives a different E1 row count, E3 class list and verifier count. Predicting for a shape the owner
has not chosen would be a prediction for code that may never exist. It will be written, and pushed, before the move, once
the answers are in.

## 11. Disclosures

**Confirmed against inferred.**
- Confirmed by reading: both files whole, their callers and tests by `git grep`, the build and catalog lines, the credits
  entries, the library's call path in bytecode, and the strip's `Locale.US` precedent.
- Confirmed by measuring: trial 0's 6 errors, the `Math` counts, and the JDK's localised `%05d` digits.
- Inferred:
  - Android's `Formatter` localising digits as the JDK does;
  - the port's size;
  - `kotlin.math` equalling `java.lang.Math` on the JVM;
  - the rarity of an iOS last-bit difference reaching a printed metre;
  - that no composable takes an `MgrsCoordinate` as a parameter.

**Could not determine.**
- Android's actual digits in those locales (no device or emulator run).
- Whether NGA's iOS library exists in a usable form, or agrees with the Java one (no network check).
- Anything on iOS (no macOS host).

**Premises that were wrong.** The dispatch lists "Java maths" among `MgrsConverter`'s dependencies. Its own source has none:
the maths is in the NGA library it calls, so moving the file cannot be "handled in common code without changing a single
output" by edits to the file. It needs D1. The dispatch's "locale" was right, and it is a live output difference (D2), not
a formality.

**Decided beyond scope.** Measuring the library's bytecode and the JDK's locale digits, to price D1 and D2. Stopping before
the renames, since every shape changes what the renames would be. Under L only one file moves, and under P a new file is
added.

# The owner's answers, and the move

## 12. D1 and D2 answered

Relayed by the planner, RECORD -2306, the owner's choices verbatim:
- **D1: "Port to shared Kotlin (Recommended)".** Port NGA's conversion path into `:shared` as plain Kotlin, under MIT, with
  its licence notice kept where the credits require it. `mil.nga:mgrs` stays in `:app`'s tests as an oracle. A test over a
  dense synthetic grid proves the ported strings byte-equal to NGA's on the JVM. The grid covers all zones, both
  hemispheres, the poles' limits, the band edges, the Norway and Svalbard exceptions, and 1, 10 and 100 m precisions.
- **D2: "Always 0–9, both phones (Recommended)".** MGRS digits are always ASCII. A test pins that under `ar`, `fa`, `mr`,
  `ne`, `bn` and `my` default locales. This changes Android's output in those locales by the owner's word, so it is not a
  stop.

The planner's order: these rulings first, then the prediction; then the port test-first, with the oracle tests red before
the port; then the move, the planted control on `shared-mgrs-revert`, CI green and the new `HEAD:shared`. The planner also
asked, during the work, for `--max-workers=8` on every further local Gradle run, because the first full-suite run loaded
the owner's machine. Every local run after that point used it.

**D3, raised here and not decided: the library in the APK.** The owner kept `mil.nga:mgrs` "in `:app`'s tests". I have
left it where it is, as `implementation` (`app/build.gradle.kts:582`). I changed no build file, so **the APK's libraries
and the credits verifier's count do not change**: 198 modules, and the four NGA artifacts still ship. Release
minification is off (`isMinifyEnabled = false`, `app/build.gradle.kts:307`), so the NGA classes stay in both APKs, unused
by the app's own code after this move. Taking them out means:
- moving the dependency to `testImplementation`, which removes four modules from `releaseRuntimeClasspath` (194, inferred);
- rewriting the credits: `mil.nga:mgrs`, `grid` and `sf` would stay credited as ported source, without `modules`, as BRouter
  is credited; `color` contributes nothing to the port, and the verifier fails an entry that "matches no module";
- editing a test line: `SoftwareCreditsCatalogTest.kt:39` asserts "NGA Color" is credited.

Removing a test assertion is the owner's call (the rules: "Never ignore, remove or loosen a test"), so this is left for the
owner. Nothing in D1 or D2 depends on it.

## 13. Measured locally, and the prediction

All local, in this branch's worktree before any commit: Gradle `--offline`, `--no-build-cache`, in-process Kotlin. The
first full run was before the planner's `--max-workers=8`; every run after used it.

**The NGA source.** NGA's own sources jars for `mgrs` 2.1.3, `grid` 1.1.2 and `sf` 2.2.2, from Maven Central, were read for
the port, and the binaries were checked against them by the oracle test. The port, `shared/.../domain/MgrsGrid.kt` (about
230 lines, one job: latitude and longitude to MGRS parts), copies NGA's expressions term for term:
- `UTM.from`'s two formulas, unsimplified;
- the zone number with the Norway and Svalbard exceptions;
- the band letter;
- the column and row letters;
- the clamp;
- the longitude normalisation.

`Math.round` becomes `roundToLong()`, which uses the same "ties towards positive infinity" rule; `Math.pow(x, 2)` becomes
`x.pow(2.0)`; `(long)` and `(int)` casts become `toLong()` and `toInt()`. Its `MgrsReference` writes the digits in ASCII:
`padStart`, with `"%05d"`'s sign handling for negative values, though easting and northing within a square are never
negative.

**The tests (new, in `:app`).**
- `MgrsGridOracleTest`, 7 cases. 2,452,932 synthetic points in all; the case names are in item 3 below. Per point, the port
  at 5, 4 and 3 digits is compared with NGA's `coordinate(METER, TEN_METER, HUNDRED_METER)` under `Locale.US`. Also per
  point, `MgrsConverter`'s string is compared with the one it wrote on NGA before the port (`"%05d"`, `Locale.US`), except
  for the 25,207 points past the limits, which the converter refuses. Each case asserts its own point count. The whole
  class ran in about 6 s.
- `MgrsConverterAsciiDigitsTest`, 6 cases, one per locale. Each first shows the locale really writes other digits through
  `String.format`, then that the converter's string is the `en-US` string and only `A`–`Z`, `0`–`9` and spaces.

**Test-first, measured.**
- *Tests with a placeholder port* (`MgrsGrid.from` returning a fixed reference): 13 red. The 7 oracle cases fail with
  "mismatches", the port's placeholder strings against NGA's, and their point-count assertions pass first. The 6 locale cases
  fail with the converter's old output in each script, for example Devanagari digits under `ne` and `mr`, Arabic-Indic under
  `ar`, Extended Arabic-Indic under `fa`. `MgrsConverterTest`'s 14 stay green. No `e:` line.
- *With the port:* the 7 oracle cases are green on the first build; no expression needed a second attempt. The 6 locale
  cases are still red, since the converter still used `"%05d"`.
- *With the move and the edits:* the whole suite. 7,775 rows: 7,751 in `testDebugUnitTest` and 24 in
  `testDebugUnitTestOlderSdks`. Against the baseline's 7,762 rows (run 47610477046's artifact, per case), there are exactly
  13 rows added, the new tests, all passing, and every other row is the same. The exception is the same 5 tests that fail
  on this machine at every base and pass in CI (`RouteCardOnNavigationCardFont20EveningTest`,
  `RouteCardOnNavigationCardShortFont20AfterSunsetTest`, `RouteCardOnNavigationCardShortFont20EveningTest`,
  `RouteCardSundownStepsAsideFont20Test`, `NextTurnRightPartSettlesTest`). No `e:` line. The metadata and
  instrumented-test compiles ran green.
- *`:app` class files,* base against the moved tree, by hash: 4 leave (`MgrsConverter`, `MgrsCoordinate`, its `Grid` and
  `Unsupported`). Only `AppUserAgent` and `AvailabilitySettingsUiKt` differ, by their version string
  (`1.0.5258+g5ab4ed49` against a dirty local one). No other class changes.
- *`$stable` in the base* (`javap`): `MgrsConverter`, `MgrsCoordinate.Grid` and `MgrsCoordinate.Unsupported` each have a
  `$stable` that is never assigned, so it reads `0`, stable. These three go into `app/compose-stability-shared.conf`, by the
  file's rule. The sealed parent has none, as with `SundownLine`.

**The commits, in order.**
1. This section, alone.
2. Test-first: the two test files and `MgrsGrid.kt` with the placeholder.
3. The port: `MgrsGrid.kt`'s body.
4. The renames alone: `MgrsConverter.kt` and `model/MgrsCoordinate.kt`, unedited, into `shared/src/commonMain/...`.
   This tree does not compile for common code (section 2's trial 0).
5. The edits:
   - `MgrsConverter.kt`: its two NGA imports out; four code lines that call `MgrsGrid` and write ASCII digits; its one
     KDoc link to `PlannedTripRow` put in backticks; one new KDoc paragraph on the port and the owner's two rulings.
   - The three stability lines.
   - No build file, no other test, no workflow.

`git diff --cached --stat` is read before each commit. CI is started by hand on commit 2 to show the red in CI, and on
commit 5, the head, as the evidence.

**Prediction for CI. Nothing below has run in CI yet.**
1. **Commit 2's run:** build and Street fail with exactly the 13 new cases red, by name, and nothing else; no `e:` line.
2. **Compile at the head:** no ` e: ` line; the metadata step green; `:app:assembleDebugAndroidTest` green. Kotlin `w:`
   lines for `app/src` equal to the baseline's, apart from any line naming the two new test files (none expected; inferred).
3. **E1:** 7,775 rows. The baseline's 7,762 rows are each present with the same outcome, and 13 are added, all pass:
   - `MgrsGridOracleTest`:
     - "every zone and both hemispheres, a quarter-degree lattice from 80 S to 84 N, all longitudes";
     - "an offset lattice that lands on no round value";
     - "either side of every zone edge and every band edge";
     - "the Norway exception, band V in zones 31 and 32, at a fiftieth of a degree";
     - "the Svalbard exception, band X in zones 31 to 37, at a twentieth of a degree";
     - "the limits at 80 S and 84 N, and clamped past them as NGA clamps";
     - "two hundred thousand pseudo-random points, a fixed seed";
   - `MgrsConverterAsciiDigitsTest`: the Arabic, Persian, Marathi, Nepali, Bengali and Burmese cases.

   Street's test count is the baseline's plus 13.
4. **E2, on a throwaway `shared-mgrs-revert` from the head, one commit with two plants in `MgrsGrid.kt`:**
   - P1: the southern offset `northing + 10000000` becomes `+ 10000001`, one metre, one digit;
   - P2: `bands--` under `if (bands >= NUM_BANDS)` is deleted, so 80° to 84° N reads band Y.

   **Exactly these 11 reds** in `testDebugUnitTest`, and the same in Street; none in `testDebugUnitTestOlderSdks`.
   - `MgrsConverterTest`, 5:
     - P1: "the southern coverage boundary, exactly 80 degrees south, is still supported", and the three southern-hemisphere
       cases, each with a northing one higher in its last digit;
     - P2: "the northern coverage boundary, exactly 84 degrees north, is still supported", `31X` against `31Y`.
   - `MgrsGridOracleTest`, 6: every case but the Norway one, which lies wholly in band V of the north. Each message is a
     last-digit northing difference (P1) or `X` against `Y` (P2).

   Measured locally: the same 11 names, these messages, no `e:` line. The port was restored from a saved copy, and its
   `sha256sum` was checked equal to the copy taken before the plants.
5. **E3:** in the debug APK, `MgrsConverter`, `MgrsCoordinate`, `MgrsCoordinate$Grid` and `MgrsCoordinate$Unsupported`
   leave `:app`'s dex files for the dex holding `:shared`'s classes (`GeoDistance`, `ReturnWatch` there); `MgrsGrid`,
   `MgrsReference` and `MgrsGridKt` are added there. The NGA classes stay. Dex file count unchanged; D8 synthetic classes
   may add one or two.
6. **`:app` bytecode:** only the version-string classes (`BuildConfig`, `AppUserAgent`, `AvailabilitySettingsUiKt`) differ
   among classes that stay.
7. **Verifiers:** "Verified: credits/software.json covers all 198 modules ..." (unchanged; D3), "no test-only class ...",
   the schema check; lint equal; release, route cutter, map style and tile worker green.
8. **The pin:** commit 5 and `git rev-parse <commit 5>:shared`, after its run is green.

## 14. As built

- **`9992c78b8`**: sections 12 and 13, alone (one file, 136 lines), pushed before any code commit.
- **`17a2d75ce`**: test-first. The two test files and `MgrsGrid.kt` with the placeholder (3 files, 254 insertions).
- **`68ace2592`**: the port, `MgrsGrid.kt`'s body (1 file, 152 insertions, 2 deletions). The file's `sha256sum` equals the
  local trial's.
- **`18ca0452a`**: the two renames alone (`git diff --cached --stat -M`: 2 files, 0 insertions, 0 deletions).
- **`7410a4f8e50fcc126bf54e04d498e7d825a40e3e`**: the edits alone (2 files, 18 insertions, 7 deletions): `MgrsConverter.kt`
  and the three stability lines. Before this commit I compiled locally: metadata, androidTest, and the MGRS and
  `MadeUpPlace` tests green, with no `e:` line.
- **`shared-mgrs-revert`** at **`2e472422d`**: one commit on `7410a4f8e`, P1 and P2 (1 file, 1 insertion, 2 deletions).
  Never to merge.
- **For Forager-iOS to pin:** commit **`7410a4f8e50fcc126bf54e04d498e7d825a40e3e`** (CI run 47736270721, green on attempt 3),
  with `git rev-parse 7410a4f8e:shared` = **`4356531e9013f121efbae48da1e03bfd3a1950f7`**. The report commit after it
  changes only `docs/`.
- **Correction to section 13 item 4:** it described three `MgrsConverterTest` cases by their rounded latitudes. Those are
  real places, so the phrase now reads "the three southern-hemisphere cases" (applied in `2059efd8a`); the cases' own names are in the test
  file. No other text changed.

## 15. Evidence, against section 13

### Runs

- **Baseline, run 47610477046**, the `push` run on `pre-main` at `5ab4ed49f`. Success. Read: build 145958760265, Street
  145958760565, lint 145958760589.
- **Test-first, run 47736150662**, `shared-mgrs` at `17a2d75ce`. **Cancelled, so prediction item 1 is not shown in CI.**
  My own dispatch of the head run on the same branch cancelled it: `ci.yml:43`-`:45`, `concurrency: ci-${{ github.ref }}`
  with `cancel-in-progress`. Before the cancel, its Street job (146356564930) had failed at configuration with the Kotlin
  plugin "was not found", before any test. I did not rerun the whole run: rerunning cancelled jobs is not "rerun failed jobs
  only", and the permission check refused it. **The test-first red is shown locally only** (section 13).
- **Head, run 47736270721**, `shared-mgrs` at `7410a4f8e`. **Success on attempt 3.** Every job other than the build was
  green on attempt 1. The build job's outside failures were each rerun alone:
  - Attempt 1 (146357038654): `testDebugUnitTest` passed; `testDebugUnitTestOlderSdks` failed 2 classes at `classMethod`
    with "MavenArtifactFetcher.java:129 ... IOException", Robolectric unable to fetch an SDK jar.
  - Attempt 2 (146367547078): the same fetch failure in 754 classes, every failure a `classMethod` one with that cause.
  - Attempt 3 (146375266642): green. Its artifacts are the ones compared below.
- **Planted, run 47736308500**, `shared-mgrs-revert` at `2e472422d`. **Failure, as planted.**
  - Attempt 1: build 146357058842 and Street 146357058596 failed at configuration ("Plugin ... kotlin.android ... was not
    found"); lint 146357058915 failed resolving `nativeruntime-dist-compat-1.0.18.jar`. Outside failures.
  - Attempt 2 (failed jobs only): build 146367555234 and Street 146367554988 ran the tests and are read; lint 146367555272
    green.

### 1. Test-first in CI: **not shown** (above). Locally, as section 13.

### 2. Compile: **held**

No ` e: ` line in any job read. Kotlin `w:` lines for `app/src` and `shared/src`, sorted with the timestamps removed:
- build: 1,664 and 42 in both;
- Street: 1,658 and 21 in both;
- line for line equal.

`:shared:compileCommonMainKotlinMetadata` "BUILD SUCCESSFUL in 4s"; `:app:assembleDebugAndroidTest` "BUILD SUCCESSFUL in
16s".

### 3. E1, per case: **held**

- Baseline: 7,762 rows.
- Head: 7,775 rows: 7,727 pass and 24 skipped in `testDebugUnitTest`, 24 pass in `testDebugUnitTestOlderSdks`.
- Every baseline row is present with the same outcome. Exactly 13 rows are added, the 13 of item 3, all passing. None is
  gone.
- `MgrsGridOracleTest` took 8.2 s in CI.
- Street: "1170 suites: {'tests': 7732 ...}" in the baseline, "1172 suites: {'tests': 7745, 'failures': 0, ...}" in the
  head, +13.
- The comparer was shown to fail on a control: row 100 flipped and row 200 deleted, 3 lines of difference.

### 4. E2, the planted control: **held exactly**

- Build attempt 2: no ` e: `; "7751 tests completed, 11 failed, 24 skipped".
- Street attempt 2: no ` e: `; "7721 tests completed, 11 failed", "{'tests': 7745, 'failures': 11, ...}".
- The 11 names in each equal section 13 item 4's: `MgrsConverterTest`'s four southern cases and its 84° N case, and
  `MgrsGridOracleTest`'s six cases other than Norway. The same 11 were measured locally, with messages that each name a
  last-digit northing difference (P1) or `X` against `Y` (P2).
- The real branch holds the unedited lines: `northing + 10000000` at `MgrsGrid.kt:190` and `bands--` at `:170`, read at
  `7410a4f8e`.

### 5. E3, where the classes are: **held**

- Both debug APKs have 27 dex files: 46,824 classes in the base, 46,827 in the head.
- `MgrsConverter` moves from `classes12.dex`, and `MgrsCoordinate`, `$Grid` and `$Unsupported` from `classes21.dex`, to
  `classes2.dex`, which holds `GeoDistance` and `ReturnWatch`.
- Added there: `MgrsGrid`, `MgrsGridKt` and `MgrsReference`.
- No D8 synthetic class added; none gone. The 102 `mil/nga` classes are in both (D3).

### 6. `:app` bytecode: **held**

I compared normalised `dexdump -d` class by class, with addresses, pool indices and `_idx` lines removed. Among the classes
that stayed, exactly 3 differ: `BuildConfig`, `AppUserAgent` and `AvailabilitySettingsUiKt`, the version string. Of the
moved classes, `MgrsConverter` differs (its new body), and `$Grid` and `$Unsupported` differ (each lost its `$stable`).
`MgrsCoordinate` is equal.

### 7. Verifiers and jobs: **held**

These lines appear in both the base and head build jobs, and the first two in the head's Street job:
- "Verified: credits/software.json covers all 198 modules on releaseRuntimeClasspath, and reproduces all 2 NOTICE files
  they carry.";
- "Verified: no test-only class or manifest entry in app-debug.apk.";
- "Verified: app/schemas/ is exactly what the build exported.", twice.

Lint: 15 issues each, identical by id, severity, message, file and line. Release, route cutter, map style and tile worker
are green.

### Predictions scored

- Items 2 to 8 held as written; the pin is section 14.
- Item 1 is not shown in CI. That is my error: two dispatches on one branch share a concurrency group.
- Not predicted: the outside failures (the plugin not found, Robolectric and Maven fetches), rerun job by job.

## 16. Disclosures for sections 12 to 15

**Confirmed against inferred.**
- Read: every run, job, log and artifact named; both APKs' dex layout and normalised bytecode; both lint reports.
- Measured locally: the test-first reds, the port's first green, the whole suite on the moved tree, `$stable` in the base,
  the class files, and the plants.
- Inferred:
  - that `kotlin.math` on the JVM calls `java.lang.Math`. The 2,452,932-point oracle agrees, but the oracle shows equal
    output, not the mechanism;
  - that `roundToLong` equals `Math.round` for every value, as documented; the oracle covers the values it met.

**Could not determine.**
- Anything on iOS. Kotlin/Native's `sin`, `cos`, `pow`, `ln` and `atan` come from the platform's maths library, and a
  last-bit difference reaches a printed metre only near a whole metre (section 5, inferred). The iOS repository has to run
  the same oracle idea against its own build. The grid's fixed sets (the lattices and the seed) can be regenerated there
  from the test's own arithmetic.
- Android digits on a real phone in the six locales. The JVM test shows the converter's output; a phone shows the same
  function's output (inferred).
- The test-first red in CI (section 15).

**Premises that were wrong.** Mine: that two hand-started runs on one branch could run side by side (`ci.yml:43`-`:45`).

**Decided beyond scope.**
- **D3, raised, not decided:** the library stays as `implementation`, with no build or credits change (section 12).
- `MgrsReference` with `eastingText`, `northingText` and `coordinate(digits)`, so the 10 m and 100 m precisions the owner
  asked to test have a ported function to test. Nothing in the app uses those precisions.
- The two plants' places and forms: one metre in the southern offset, the "one digit" the dispatch names; and the band-X
  decrement. An earlier local candidate, removing the Norway zone step, crashed with an index error instead of a mismatch,
  so it was not used.
- Reading NGA's sources from Maven Central's sources jars (MIT) for the port. The binaries in the build were the oracle.
- The new KDoc paragraph in `MgrsConverter.kt` quoting the two rulings.

# After the review: the owner's three answers

## 17. The rulings, the plan and the prediction

The review is `docs/audits/2026-12-06-shared-mgrs-review.md` on `review-mgrs` (`4c4ffe012`), and I read it whole. It has no
blocking finding. It has two should-fix items: S1, no NGA notice in `MgrsGrid.kt`; S2, bit-equality on Kotlin/Native
unproven. Its notes include N4, the stale comments in `gradle/libs.versions.toml:66` and `:137`.

Relayed by the planner, the owner's choices verbatim (RECORD -2310, -2311):
- **"Test-only, update credits (Recommended)"**, for D3. `mil.nga:mgrs` moves to `testImplementation`. The credits
  catalogue changes with it, so the verifier counts fewer modules. The "NGA Color" assertion at
  `SoftwareCreditsCatalogTest.kt:39` is updated to what the credits now hold; the owner authorised this test edit. NGA's
  notices stay as ported-source credits.
- **"Keep NGA's code, test on iPhone (Recommended)"**, for S2. The arithmetic stays term for term: no `x * x` for
  `pow(x, 2.0)` and no `sqrt` for `pow(x, 0.5)`. A golden-vector file goes under `app/src/test/resources/` for Forager-iOS
  to check on the simulator. It holds synthetic points with Android's exact strings: a few thousand, covering every family
  and 1, 10 and 100 m.
- **"Yes, then merge (Recommended)"**, for S1. An NGA copyright and MIT notice header goes in `MgrsGrid.kt`, with the exact
  text from NGA's sources.

The planner's further instructions:
- this section first;
- test-first where possible;
- a plant for the credits change;
- CI green;
- `--max-workers=8` locally;
- never letting a second dispatch cancel an evidence run, since the branch's runs share one cancel group.

`origin/pre-main` is still `5ab4ed49f` (read, fetched before this commit), so there is no merge.

### What was read and measured, locally, before this commit

All local runs used `--max-workers=8`, offline.
- **NGA's notices.** Each project's `LICENSE.txt` was fetched at its tag: `mgrs-java` 2.1.3, `grid-java` 1.1.2,
  `simple-features-java` 2.2.2. NGA's two are byte-identical: "MIT License", "Copyright (c) 2022 National Geospatial-
  Intelligence Agency". `simple-features-java`'s reads "The MIT License (MIT)", "Copyright (c) 2015 Bit Systems". The
  permission and warranty text is identical in all three, and equal to `app/src/main/assets/credits/licenses/mit.txt`
  after its first line. The sources jars carry no licence file.
- **The credits change.** In `software.json`:
  - the `modules` lines of `NGA MGRS`, `NGA Grid` and `NGA Simple Features` go, each replaced by a `note` saying what the
    port copies from it and that the library no longer ships, as `BRouter` is credited;
  - `NGA Color` goes: no part of it was ported, it came only with `mil.nga:mgrs`, and the verifier fails an entry that
    "matches no module".

  The test edits:
  - `SoftwareCreditsCatalogTest.kt:39` now asserts no "NGA Color" entry;
  - a new case asserts the three ported entries are MIT, carry their own copyright line exactly, name no module, and say
    "ported".

  **Measured:** against today's credits both cases fail. One fails "NGA Color is still credited". The other fails "NGA MGRS
  names no module expected:<[]> but was:<[mil.nga:mgrs]>". With the change, the 8 cases pass and
  `verifyCreditsCoverEveryDependency` prints "covers all **194** modules" (198 before; `mgrs`, `grid`, `sf` and `color`
  gone).
- **The dependency.** `app/build.gradle.kts:582`: `implementation(libs.nga.mgrs)` becomes `testImplementation`, with a
  two-line comment. No `app/src/main` or `androidTest` code names `mil.nga`. Metadata, `:app` debug and release, and
  `androidTest` compile: no `e:` line.
- **The golden vectors.** `MgrsGoldenVectorsTest` makes 5,737 synthetic points in 11 families:
  - lattice 1,050;
  - offset lattice 600;
  - zone edges 1,220;
  - band edges 880;
  - Norway 713, and its 3° and 9° boundaries 54;
  - Svalbard 434, and its 9°, 21° and 33° boundaries 117;
  - limits 78;
  - past the limits 91;
  - pseudo-random 500.

  Each row of `app/src/test/resources/fixtures/mgrs-golden/mgrs-golden-vectors.tsv` (695,198 bytes) holds:
  - the latitude and longitude as IEEE-754 bit patterns in hex, so no platform's decimal parsing matters, and in decimal;
  - `MgrsConverter`'s string, or `UNSUPPORTED` past the limits;
  - the port's 1, 10 and 100 m strings.

  The test has two cases:
  - the file must equal the text the code makes now, byte for byte;
  - every committed row must equal NGA's library, with its family counts and 5,737 rows.

  **Measured:**
  - Before the file existed, both cases failed: "the golden-vector file is not committed".
  - With it, both pass.
  - With one digit changed in one row (a local plant, restored from a copy, `sha256sum -c` OK), both fail: "line 6
    differs" and "rows that differ from NGA".
- **The credits plant, local:** the `NGA Color` entry put back. `verifyCreditsCoverEveryDependency` fails with `Library
  "NGA Color (color-java)" (mil.nga:color) matches no module on releaseRuntimeClasspath: it no longer ships`, and the
  catalogue case "the libraries the dispatch names ..." fails. Restored from the copy, `sha256sum -c` OK.

### The commits, in order

1. This section, alone.
2. Test first: `SoftwareCreditsCatalogTest` (line 39 and the new case) and `MgrsGoldenVectorsTest`, without the file and
   without the credits change. **Expected red: 4 cases.** CI is started on it, and nothing else is dispatched on
   `shared-mgrs` until that run has finished.
3. S1: the notice header in `MgrsGrid.kt`, a block comment above `package`, no code line.
4. D3: `app/build.gradle.kts`, `software.json`, and the two `gradle/libs.versions.toml` comments.
5. The golden-vector file.

CI runs on the head after commit 2's run has finished. The credits plant goes on a new throwaway branch,
**`shared-mgrs-revert-credits`**, cut from the head, because `shared-mgrs-revert` already holds the first plant and is never
force-pushed. Its plant: the `NGA Color` entry put back, one hunk.

### Prediction for CI. Nothing below has run in CI yet.

1. **Commit 2's run:** build and Street fail in the unit-test step with exactly 4 red cases:
   - `SoftwareCreditsCatalogTest`: "the libraries the dispatch names are credited under their own licences" and "NGA's three
     ported sources stay credited, as ported source naming no module";
   - `MgrsGoldenVectorsTest`: "the committed golden vectors are exactly what Android computes" and "every committed row
     matches NGA's library, and every family is there".

   No `e:` line; every other row as at `7410a4f8e`.
2. **The head:**
   - green; no ` e: `; metadata and instrumented-test compiles green.
   - 7,778 rows against the 7,775 of run 47736270721. 3 are added, all pass: the new credits case and the two golden cases.
     Every other row has the same outcome.
   - Street: 7,748.
   - "Verified: credits/software.json covers all **194** modules ...". The other verifiers as before. Lint equal.
3. **The APK:** the 102 `mil/nga` classes leave the debug APK. Nothing else in `:app` changes, apart from the version-string
   classes and the credits asset. `MgrsGrid`'s class files are unchanged: the header is a comment. Dex file count may fall
   if a dex empties; not predicted.
4. **The credits plant run:** build and Street fail at `assembleDebug`, in `verifyCreditsCoverEveryDependency`, with the
   message quoted above. The test steps that follow do not run, since they have no `if: always()`. Release, lint and the
   other jobs are green.
5. **The pin:** the head commit and `git rev-parse <head>:shared`. That changes from `4356531e9`, because `MgrsGrid.kt`
   gains its header.

## 18. As built after the review, and the evidence against section 17

### Commits

`git diff --cached --stat` was read before each.
- **`75bd1496d`**: section 17, alone.
- **`a73df0bab`**: test first (2 files, 174 insertions, 1 deletion): `SoftwareCreditsCatalogTest` and
  `MgrsGoldenVectorsTest`.
- **`c261b0a32`**: S1, the notice header in `MgrsGrid.kt` (33 insertions, all comment).
- **`8bc2479cb`**: D3 (3 files, 11 insertions, 24 deletions): `app/build.gradle.kts`, `software.json` and the two
  `libs.versions.toml` comments.
- **`2dc12083320622e70ccb789331fbab39c5794917`**: the golden-vector file (5,742 lines: 4 comment lines, the column header
  and 5,737 rows).
- **`shared-mgrs-revert-credits`** at **`273a7f6c3`**: one commit on the head, the `NGA Color` entry put back (10
  insertions). Never to merge.
- **For Forager-iOS to pin:** commit **`2dc12083320622e70ccb789331fbab39c5794917`** (CI run 47749086870, green on attempt 1),
  with `git rev-parse 2dc120833:shared` = **`236cfc2abf3ac36dfac0ec1ccff9cbea5da8f4ee`**. It replaces section 14's pin; only
  `MgrsGrid.kt`'s header changed in `shared/`. The golden vectors are at
  `app/src/test/resources/fixtures/mgrs-golden/mgrs-golden-vectors.tsv`, and the column notes are in its first four lines.
  Forager-iOS's credits need the same three entries: NGA MGRS, NGA Grid, NGA Simple Features, MIT.

### Runs

On `shared-mgrs`, one run at a time: the head was dispatched only after the test-first run had completed.
- **Test-first, run 47746256123**, at `a73df0bab`: failure, as predicted. Read: build 146388635815, Street 146388636014.
- **Head, run 47749086870**, at `2dc120833`: success, every job on attempt 1. Read: build 146397544635, Street
  146397544688.
- **Credits plant, run 47746321770**, on `shared-mgrs-revert-credits` at `273a7f6c3`: failure, as planted. Read: build
  146388837123, Street 146388837447.

### Against section 17's prediction

1. **The test-first run: held exactly.** No ` e: `.
   - Build: "7754 tests completed, 4 failed, 24 skipped".
   - Street: "7724 tests completed, 4 failed" and "1173 suites: {'tests': 7748, 'failures': 4, ...}".
   - The 4 names in each are section 17 item 1's.
2. **The head: held.** No ` e: `.
   - 7,778 rows: 7,730 pass and 24 skipped in `testDebugUnitTest`, 24 pass in `testDebugUnitTestOlderSdks`.
   - Against run 47736270721's 7,775 rows, exactly 3 are added, all pass: the new credits case and the two golden cases.
     Every other row has the same outcome, the edited catalogue case among them.
   - Street: "1173 suites: {'tests': 7748, 'failures': 0, ...}".
   - "Verified: credits/software.json covers all **194** modules on releaseRuntimeClasspath, and reproduces all 2 NOTICE
     files they carry." in build and Street. The test-only and schema verifiers are as before.
   - Lint: 15 issues, identical by id, severity, message, file and line.
   - Kotlin `w:` lines for `app/src` and `shared/src`: equal line for line, in build and in Street, to run 47736270721's.
3. **The APK: held, with one miss in detail.**
   - Debug APK, against run 47736270721's: 27 dex files in both, 46,827 classes before and 46,725 after. The 102 `mil/nga`
     classes are gone, and nothing else is gone or added. `assets/credits/software.json` differs; every other asset is
     equal.
   - Among the remaining classes, the version-string classes differ (`BuildConfig`, `AppUserAgent`,
     `AvailabilitySettingsUiKt`).
   - **Not as predicted:** `MgrsGrid`, `MgrsGridKt` and `MgrsReference` also differ. Their normalised disassembly differs
     only in `line=` entries of the debug line tables, which moved 33 lines with the header. No instruction, field or
     method differs (read: every differing line is a `line=` line). I had predicted these classes unchanged.
4. **The credits plant: held exactly.**
   - Build and Street each failed at `./gradlew --stacktrace assembleDebug`: "> Task
     :app:verifyCreditsCoverEveryDependency FAILED", `Library "NGA Color (color-java)" (mil.nga:color) matches no module on
     releaseRuntimeClasspath: it no longer ships`. No ` e: `.
   - No test step ran.
   - Release, lint, route cutter, map style and tile worker were green.
   - The real branch has no `NGA Color` entry (read at `2dc120833`).
5. **The pin:** above.

### Disclosures

**Confirmed against inferred.**
- Read: every run, job, log and artifact named; NGA's three `LICENSE.txt` files at their tags; both APKs.
- Measured locally, before the commits:
  - the 4 test-first reds;
  - the 194-module verifier;
  - the two local plants (credits, and one golden digit), each restored from a saved copy with `sha256sum -c` OK.
- Inferred:
  - that the golden file's hex bit patterns read back to the same doubles on iOS (`Double.fromBits` is common Kotlin;
    parsing hex is the reader's own code);
  - that Forager-iOS's credits are not already carrying the three entries (not checked here).

**Could not determine.** Whether the iOS build of `MgrsGrid` reproduces the file: that is the golden vectors' purpose, run
on the simulator by Forager-iOS. No macOS host here.

**Premises that were wrong.** Mine: section 17 item 3's "`MgrsGrid`'s class files are unchanged". The header moved the debug
line numbers.

**Decided beyond scope.**
- The new throwaway branch's name, `shared-mgrs-revert-credits`, since `shared-mgrs-revert` holds the first plant.
- The golden file's families and sizes (5,737 points), and its hex columns.
- The credits `note` wording, which the app's open-source page shows: "Ported into Forager's own code: the MGRS conversion
  (MgrsGrid.kt) copies its arithmetic (...). The library itself no longer ships."
- The two-line comment at the `testImplementation` line.
- The licence header's layout: the two copyright lines, then the MIT text once, after I checked that the text is the same
  in all three.
