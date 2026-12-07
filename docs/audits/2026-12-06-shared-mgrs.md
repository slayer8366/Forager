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
