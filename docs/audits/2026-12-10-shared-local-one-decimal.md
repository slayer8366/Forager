# `localOneDecimal`: a distance's one decimal place in the phone's own separator and digits (pre-build report)

The task came as a message from the planner, quoted here, not as a file in `prompts/preserved/`.

The owner's ruling, 2026-12-10, RECORD -2322, verbatim choice: **"Follow the phone, as Android does today"**. The separator
and the digits of a displayed distance follow the phone's language settings, on both phones. The rejected options were
"Phone's separator, but always 0–9" and "Always a dot and 0–9".

The task is to build the seam only: `expect fun localOneDecimal(value: Double): String` in `:shared`, package
`com.zynergylabs.forager.app.domain`.
- The jvm (Android) actual is exactly today's `"%.1f".format(value)`, with the default locale read at each call.
- The iOS actual uses `NSNumberFormatter` with the autoupdating current locale.
- The rounding lives in common code if that is achievable without changing Android's bytes.
- `DistanceUnit.kt`, `TrackRowFigures.kt`, every caller and `ci.yml` are not touched.

Marks: (read), (measured, with how), (inferred), (unverified).

**Outcome: no premise is wrong. The build follows the plan in section 5.** One part of the task's ideal structure cannot be
had without changing Android's bytes, and the task allows for that (section 3). This report is committed before any code.

## 1. Base and branch

- `origin/pre-main` is `003751494` (read, fetched before this commit), the merge of PR #537 (`oneDecimal`, RECORD -2321).
  The branch `shared-local-one-decimal` is cut from it.
- `:shared` has no `expect` declaration and no `jvmMain` or `iosMain` source set yet (read). These are the first.
- An `iosMain` file using `platform.Foundation.NSNumberFormatter`, `NSLocale.autoupdatingCurrentLocale` and `NSNumber`
  compiles on this Linux host. Measured: a scratch file, not committed, built with `:shared:compileKotlinIosSimulatorArm64`
  and `:shared:compileKotlinIosArm64`, "BUILD SUCCESSFUL".
- An iOS test cannot run here: Kotlin/Native's Apple binaries need macOS (inferred from the iOS targets' build notes in
  `shared/build.gradle.kts`).

## 2. What Android's `"%.1f"` does to a number, measured

**Method.** One probe program (Java 8 bytecode, dexed with D8 for `--min-api 26`, run with `dalvikvm`) on two emulator
images and on JDK 21. The images were the API 37 Google Play image (ART module 372899999) and the API 26 AOSP image, the
latter on a temporary AVD deleted after the run. For each of 12 locales the probe:
1. sets the default locale;
2. prints `String.format("%.1f", v)` for a table;
3. compares, for 199,952 finite doubles (half random bit patterns, half uniform from -1,000 to 19,000), the default-locale
   output with a model. The model is `String.format(Locale.US, "%.1f", v)` with each ASCII digit `d` replaced by
   `DecimalFormatSymbols.getZeroDigit() + d` and `.` replaced by `getDecimalSeparator()`.

**Results.**
- **The model held everywhere: 0 differences of 199,952**, in every locale, on all three runtimes. The locales were
  en-US, de-DE, fr-FR, ar-EG, ar-SA, ar, fa-IR, bn-BD, mr-IN, ne-NP, my-MM and `Locale.ROOT`.
- So Android's localised `%.1f` is its US text, with its digits and separator swapped for the locale's. Nothing else
  changes:
  - **No grouping separator**, in any locale: 1234.56 prints `1234,6` and `١٢٣٤٫٦`.
  - **The minus sign stays ASCII `-` (U+002D)**, even for fa-IR, whose `DecimalFormatSymbols.getMinusSign()` is U+2212.
- Separators measured: `,` (de, fr), U+066B ARABIC DECIMAL SEPARATOR (ar-EG, ar-SA, fa-IR, and ar on API 26 and JDK 21),
  `.` elsewhere.
- Zero digits measured: U+0660 (ar-EG, ar-SA), U+06F0 (fa-IR), U+09E6 (bn-BD), U+0966 (mr-IN, ne-NP), U+1040 (my-MM),
  `0` elsewhere.
- Plain "ar" again differed by image: Latin digits and `.` on API 37, Arabic-Indic digits and U+066B on API 26 and JDK 21.
- **Android's US digits are not `oneDecimal`'s for some large values.** 8.539247675228422E16 prints
  `85392476752284224.0` on both images and `85392476752284220.0` on JDK 21 and from `oneDecimal`.
  - The earlier measurement (docs/audits/2026-12-09-shared-one-decimal.md, section 3) found 2,951 of 999,537 random
    doubles different on API 37, all of about 10^16 and up.
  - It found none of 200,000 from 0 to 1,000, on either image.

## 3. Where the rounding can live

The task: "Structure it so the rounding lives in common code (oneDecimal) and only the localisation of separator and
digits is platform code, if that is achievable on both platforms without changing Android's bytes".

- **On Android it is not achievable exactly.**
  - The localisation is achievable: section 2's model is a common mapping, and it held in every locale measured.
  - The rounding is not. For values of about 10^16 and up, Android's own digits (on API 37 and API 26) differ from
    `oneDecimal`'s, so `localise(oneDecimal(v))` would change Android's output there.
  - Those values are not distances (10^16 km is about a thousand light years). But the task's line is Android's bytes.
- **So the Android actual stays the plain call**, `"%.1f".format(value)`, byte for byte what `DistanceUnit.kt:74` and
  `:77` print today, by construction.
- **The iOS actual is where the rounding comes from common code:**
  1. `oneDecimal(value, '.')` gives the digits.
  2. A common function, `localiseDecimalText`, swaps each ASCII digit for the locale's digit and `.` for the locale's
     separator. It leaves `-`, `NaN` and `Infinity` as they are, as Android does.
  3. Only the two symbols come from `NSNumberFormatter`: the separator (`decimalSeparator`) and the ten digit glyphs (each
     of 0 to 9 formatted alone).
- **Why not let `NSNumberFormatter` round?**
  - The task's note says it rounds the binary value, not the shortest digits (unverified here; Apple's documentation was
    not read today). It would then print 0.15 as "0.1" where Android prints "0.2".
  - Taking the digits from `oneDecimal` makes the iPhone's digits equal Android's for every value below about 10^16, by
    construction (inferred from section 2's equalities).
  - The formatter is never asked to round, so its rounding mode does not matter. Grouping cannot appear, because the
    formatter never formats the whole number.
- **The minus sign** stays ASCII `-` on the iPhone too, as Android writes it. A negative distance is not expected, but a
  negative value still prints the way Android prints it.
- **One fallback, named.** If the formatter returns no decimal digit for one of 0 to 9, that digit stays ASCII. Every
  locale measured on Android has digit glyphs; whether any iPhone locale fails here is unverified, and the iPhone-side
  test below asserts it does not happen.

## 4. Other places in the app that format a number with the default locale (list only; nothing proposed)

Read with `git grep` at `003751494`, `app/src/main`, format calls with no `Locale` argument:

**Shown to a person:**
- `app/src/main/java/com/zynergylabs/forager/app/domain/model/DistanceUnit.kt:74`, `:77` (the two lines another party's
  patch moves)
- `app/src/main/java/com/zynergylabs/forager/app/domain/model/ApproximateDistance.kt:28`, `:43` (`"%.1f"`, "≈ … km" and
  "≈ … mi")
- `app/src/main/java/com/zynergylabs/forager/app/ui/availability/OfflineRegionsList.kt:281` (`"%.1f"`, "… MB")
- `app/src/main/java/com/zynergylabs/forager/app/alert/AndroidAlertDelivery.kt:407` (`"%02d"`, minutes in an alert)
- `app/src/main/java/com/zynergylabs/forager/app/ui/availability/AvailabilityTripsWaypointsUi.kt:179`, `:336` (`"%.4f"`,
  coordinates)
- `app/src/main/java/com/zynergylabs/forager/app/ui/availability/ScaffoldMapTabCall.kt:217`, `:218` (`"%.4f"`, coordinates
  written into the manual-location fields)
- `app/src/main/java/com/zynergylabs/forager/app/ui/availability/SearchDropdownSections.kt:117` (`"%.4f"`, coordinates)
- `app/src/main/java/com/zynergylabs/forager/app/ui/log/LogEntryDetailScreen.kt:194` and `LogEntryReportScreen.kt:188`
  (`"%.4f"`, "Found at …")
- `app/src/main/java/com/zynergylabs/forager/app/ui/map/CentrePinLocationPicker.kt:249` (`"%.4f"`, "Pin at: …")

**Shown, with the phone's locale passed explicitly:**
- `app/src/main/java/com/zynergylabs/forager/app/ui/log/PhotoViewerDialog.kt:382` (`LocalConfiguration.current.locales[0]`,
  "Zoom %.1f×")

**Dates and times formatted in the default locale** (digits not measured today):
- `ui/availability/SundownLineText.kt:40`
- `ui/format/DisplayDates.kt:24`, `:29`
- `ui/log/CartographyEntryCard.kt:236`
- `ui/log/EntriesAlbum.kt:383`
- `alert/AndroidAlertDelivery.kt:376`, `:377`

All of these are under `app/src/main/java/com/zynergylabs/forager/app/`.

**Not shown to a person** (log lines and hashes): `ui/map/NavigationView.kt:659`, `ui/map/NudgeElastic.kt:166`,
`ui/map/PlainMapNudge.kt:168`, `ui/map/SightingsMapLayout.kt:92` (`Log.i`); `data/backup/BackupArchive.kt:105`, `:174`
and `data/routedata/RouteAreaClient.kt:104` (`"%02x"`, which the formatter does not localise).

## 5. The build

**Files:**
- `shared/src/commonMain/.../LocalOneDecimal.kt`: `expect fun localOneDecimal(value: Double): String`, and the common
  `localiseDecimalText(text, digits, separator)`.
- `shared/src/jvmMain/.../LocalOneDecimal.jvm.kt`: `actual fun localOneDecimal(value: Double): String = "%.1f".format(value)`.
- `shared/src/iosMain/.../LocalOneDecimal.ios.kt`:
  - a new `NSNumberFormatter` on each call (decimal style, `NSLocale.autoupdatingCurrentLocale`, no grouping, no fraction
    digits), for the separator and the ten digits;
  - then `localiseDecimalText(oneDecimal(value, '.'), digits, separator)`.

**Tests, written first:**
- **`shared/src/jvmTest/.../LocalOneDecimalJvmTest.kt`:**
  - Under `Locale.US`, `GERMANY`, `FRANCE`, ar-EG, fa-IR, bn-BD and `Locale.ROOT`, each set as the default and restored
    in a `finally`: `localOneDecimal(v)` equals `String.format("%.1f", v)` over a table, NaN and the infinities included,
    and 200,000 fixed-seed values each.
  - A locale change between two calls is followed: `Locale.US` then `GERMANY` gives "1.5" then "1,5".
  - The common mapping reproduces the JDK's localised text for values below 10^15. The check is
    `localiseDecimalText(oneDecimal(v, '.'), the locale's digits, its separator)` against `String.format("%.1f", v)`, in
    the same locales. This is the part the iPhone relies on.
- **`shared/src/commonTest/.../LocaliseDecimalTextTest.kt`:**
  - The tie cases through the common part: 0.15 → `٠٫٢` (Arabic-Indic), 1.45 → `۱٫۵` (Persian), -0.04 → `-٠٫٠`,
    1234.56 → `1234,6`.
  - NaN and the infinities unchanged; a digit set outside the Basic Multilingual Plane, to show glyphs are strings;
    `.` → `.` with ASCII digits unchanged.

**What the iPhone-side tests in Forager-iOS must assert later** (this repository cannot run them):
1. With the simulator's region set to de-DE, ar-EG, fa-IR, bn-BD and en-US, `localOneDecimal` returns exactly the strings
   section 2 measured for Android: 1234.56 → `1234,6`, `١٢٣٤٫٦`, `۱۲۳۴٫۶`, `১২৩৪.৬`, `1234.6`.
2. 0.15 → "0.2" and 1.45 → "1.5" (en-US): Android's ties, not the formatter's.
3. No grouping separator at 1234.56.
4. The minus stays U+002D.
5. Every one of the ten digits came from the formatter (no fallback used) in each region tested: `localeDigitGlyphs()` is
   non-null there (added after the review, section 9).
6. A region change made while the app runs is followed at the next call.

Added after the independent review (section 9):
7. A numbering-system override: ar_EG with Latin digits chosen gives Latin digits with the formatter's own separator.
8. Thai digits (th-TH with the Thai numbering system).
9. A script outside the Basic Multilingual Plane (ff-Adlm): each digit glyph is a whole surrogate pair.
10. NaN, the infinities and -0.0: "NaN", "Infinity", "-Infinity", "-0.0" with the locale's digit and separator.
11. 10^15 and above: the iPhone's digits are `oneDecimal`'s (Android's own may differ from about 10^16 up).
12. Concurrent calls from several threads give the same strings as one-at-a-time calls.
13. The separators come from iOS's own locale data. They may legitimately differ from section 2's Android table (plain
    "ar", for one), and the iPhone's expected strings are read from iOS, not copied from Android's.

**Planted controls on `shared-local-one-decimal-revert`,** reds named before the run, in section 6 before it runs:
- **(A)** The jvm actual caches the locale at its first call.
- **(B)** `localiseDecimalText` leaves `.` unswapped.

**CI.** Android's CI compiles the jvm actual (through `:app`) and the common metadata. It runs no `:shared` test and no
iOS compile (docs/audits/2026-12-09-shared-one-decimal.md, section 4). The tests and the iOS compile run locally, with
`--max-workers=8`.

## 6. Disclosures

**Read against inferred.**
- Read: the files and lines in section 4.
- Measured: section 2, and the iOS compile in section 1.
- Inferred: that the iPhone's digits will equal Android's below about 10^16 (they come from the same `oneDecimal`, and
  section 2 shows Android's are the same rule there); what `NSNumberFormatter` returns for each digit and separator.

**Could not determine.** Anything on an iPhone or a real Android phone; `NSNumberFormatter`'s own rounding (not used).

**Premises that were wrong.** None. Section 3 is the task's own named exception.

**Decided beyond scope.**
- The common `localiseDecimalText`.
- ASCII minus on the iPhone, as Android writes it.
- The ASCII-digit fallback, named in section 3.
- A new formatter on each call (it costs per call; distances change about once a second).

## 7. As built so far, and the planted controls' prediction (written before they run)

- `cbd45a4ec`: this report, sections 1 to 6.
- `b7c5f58ab`: test first (2 files, 148 insertions). Locally, `:shared:jvmTest` fails to compile with 7 `e:` lines, all
  "Unresolved reference": `localOneDecimal` 5, `localiseDecimalText` 2.
- `fd1ab1d92`: the seam (3 files, 90 insertions).
  - Locally, `./gradlew --max-workers=8 :shared:jvmTest` passes: `LocaliseDecimalTextTest` 5 of 5,
    `LocalOneDecimalJvmTest` 3 of 3, and the four earlier classes as before.
  - Printed: "LocalOneDecimalJvmTest compared: 1066828" (7 locales × (23 table rows + 200,000 values)) and "mapped and
    compared: 1400161" (the values below 10^15 and NaN and the infinities, in all 7 locales).
  - The same run compiled `compileCommonMainKotlinMetadata`, `compileKotlinIosSimulatorArm64`, `compileKotlinIosArm64` and
    `compileTestKotlinIosSimulatorArm64` with no `e:` line, and no warning in the new files.

**The plants,** on `shared-local-one-decimal-revert` from `fd1ab1d92`, one commit each, read in one local run (their reds
fall in different cases):
- **(A)** The jvm actual reads the default locale once, at its first call (`by lazy`), and formats with it after that.
  - Predicted red: `LocalOneDecimalJvmTest` "in each default locale it prints exactly what String format prints" (at
    least six of the seven locales differ from the cached one), and "a change of the default locale between two calls is
    followed".
  - Predicted green: "the common mapping reproduces …" (it never calls `localOneDecimal`), and all of
    `LocaliseDecimalTextTest`.
- **(B)** `localiseDecimalText` leaves `.` as it is.
  - Predicted red: `LocaliseDecimalTextTest` `tiesFollowAndroidsDigitsInEveryScript`,
    `separatorAndDigitsAreSwappedAndNothingElse`, `theMinusStaysAsciiAsAndroidWritesIt` and
    `aDigitGlyphMayBeMoreThanOneUtf16Unit` (each has a row whose separator is not `.`); and `LocalOneDecimalJvmTest` "the
    common mapping reproduces …" (de-DE, fr-FR, ar-EG and fa-IR use another separator).
  - Predicted green: `nanAndTheInfinitiesAreLeftAlone` (no `.` in them), and (A)'s two cases as far as (B) goes (the jvm
    actual does not call the mapping).
- **Together: 7 red** (`LocalOneDecimalJvmTest` 3 of 3, `LocaliseDecimalTextTest` 4 of 5), and every other class as at
  `fd1ab1d92`.

## 8. Evidence, against section 7

- **The plants: held exactly.**
  - Branch `shared-local-one-decimal-revert`: `3d01aaf27` is plant A, and `4d919bae0` is plant B. Neither is to merge.
  - Local run `./gradlew --max-workers=8 --offline :shared:jvmTest --continue`: no `e:` line; "20 tests completed, 7
    failed"; the 7 are section 7's.
  - (A): "in each default locale …", first rows `de_DE 0.0: format '0,0', ours '0.0'`; (A) cached `Locale.US`, the first
    locale the class set. Also "a change of the default locale …", `expected:<1[,]5> but was:<1[.]5>`.
  - (B): the four common cases, each a separator left as `.` (`٠[٫]٢` against `٠[.]٢`, `1234[,]6`, `-٠[٫]٠`, and the Adlam
    row's `,`). Also the mapping case, `de_DE 0.0: format '0,0', mapped '0.0'`.
  - Green, as predicted: `nanAndTheInfinitiesAreLeftAlone`, and the four earlier classes.
- **Android CI: green**, run 48502314937 at `fd1ab1d92`, every job on attempt 1. The build job compiled `:app` against the
  jvm actual and ran `:shared:compileCommonMainKotlinMetadata`. The verifiers were as before ("covers all 194 modules"); Street "1184 suites: {'tests': 7797, 'failures': 0, ...}".
  CI runs no `:shared` test and no iOS compile, so sections 7's local runs are the proof of those.
- **Not shown here:** anything on an iPhone. The iOS actual compiles for both iOS targets on this Linux host; it has not
  run. Section 5 lists what Forager-iOS's tests must assert.

**For a caller**, in `shared/src/`, package `com.zynergylabs.forager.app.domain`:
- `commonMain/kotlin/com/zynergylabs/forager/app/domain/LocalOneDecimal.kt`: the `expect`, and `localiseDecimalText`.
- `jvmMain/kotlin/com/zynergylabs/forager/app/domain/LocalOneDecimal.jvm.kt`: the Android actual. It needs nothing else.
- `iosMain/kotlin/com/zynergylabs/forager/app/domain/LocalOneDecimal.ios.kt`: the iPhone actual, with Foundation.
- The iPhone actual's common dependencies: `commonMain/.../OneDecimalText.kt`, `JavaNumberText.kt` and `ExactNatural.kt`
  (`internal`).

# After the review

## 9. The review's fixes (S1, S2) and the notes

The independent review: merge, no blocker. Its own JDK 21 run over 18 locales × 300,025 values found no difference from
section 2's digits-and-separator model. Two fixes were asked for before the PR, test first where a common test can show
it.

- **S1, the silent per-digit fallback.** `LocalOneDecimal.ios.kt` wrote ASCII for any single digit the formatter gave no
  glyph for. That could mix scripts, and nothing exposed it.
  - New, in `shared/src/commonMain/.../DigitGlyphs.kt`: `internal fun digitGlyphsOrNull(perDigit: List<String?>):
    List<String>?`, all ten or `null`.
  - `localiseDecimalText`'s `digits` is now `List<String>?`. `null` writes every digit in ASCII and still swaps the
    separator.
  - New on iOS: `internal fun localeDigitGlyphs(formatter = digitFormatter()): List<String>?`, which the iPhone tests
    assert on (section 5, item 5).
  - When it is `null`, `localOneDecimal` writes all ten digits in ASCII and logs once per process (`NSLog`, guarded by an
    atomicfu flag).
- **S2, a surrogate pair taken without checking its second half.** `firstDigitGlyph` is now common
  (`DigitGlyphs.kt`). It takes a pair only when a low surrogate follows the high one, and skips a lone surrogate.
- **Tests** (common, so they run on the JVM here and on the iPhone later): `DigitGlyphsTest`, 4 cases. Test first:
  `5a619f74f` failed to compile locally with 15 `e:` lines (`digitGlyphsOrNull` and `firstDigitGlyph` unresolved, and
  `null` not yet a valid glyph list).
- **The fixes,** `c84d54d06`: `:shared:jvmTest` green (`DigitGlyphsTest` 4 of 4, `LocaliseDecimalTextTest` 5 of 5,
  `LocalOneDecimalJvmTest` 3 of 3, and the four earlier classes). The metadata compile and both iOS targets compile with
  no `e:` line.
- **Revert checks, local.** Each was applied to a copy, the compile log read first, then restored from the copy (`cmp`
  equal).
  - The low-surrogate check removed: `aSurrogatePairIsTakenWholeAndOnlyWhenItIsWhole` failed (`expected:<[]5> but
    was:<[?]5>`, the lone high surrogate taken as a glyph).
  - The all-or-nothing rule replaced by a per-digit ASCII fallback: `allTenGlyphsOrNone` failed ("one missing expected
    null, but was:<[٠, ١, ٢, ٣, ٤, ٥, ٦, 7, ٨, ٩]>", a mixed list).
- **The JVM test** now saves and restores the FORMAT and DISPLAY locale categories as well as the default. Its KDoc says
  it must not run in parallel with other tests that change the default locale. The default locale is one per JVM.
  Gradle runs a class's cases one after another in one JVM; the extra test processes the build may start are separate
  JVMs.

**What "follow the phone" means on each phone.**
- On Android, the format follows the app's default locale, which is the phone's language, or a per-app language if one is
  set.
- On the iPhone, number formats follow the iPhone's Region setting (`NSLocale.autoupdatingCurrentLocale`), not the app's
  language.
- The owner's earlier Journal ruling for the iPhone was **"Follow the iPhone's region (Recommended)"** (Forager-iOS RECORD -348, for the units). That is
  the intended meaning of "Follow the phone, as Android does today" there.
- So the same person can see different separators on the two phones when their language and region differ, and iOS's
  locale data may differ from Android's for the same locale (section 5, item 13).

**For a caller, after these fixes:**
- `commonMain/kotlin/com/zynergylabs/forager/app/domain/LocalOneDecimal.kt`: the `expect`, and
  `localiseDecimalText(text: String, digits: List<String>?, separator: String)`. The parameter is now nullable.
- `commonMain/.../DigitGlyphs.kt`: new.
- `jvmMain/kotlin/com/zynergylabs/forager/app/domain/LocalOneDecimal.jvm.kt`: unchanged.
- `iosMain/kotlin/com/zynergylabs/forager/app/domain/LocalOneDecimal.ios.kt`: now also `localeDigitGlyphs()`, using
  `kotlinx.atomicfu`, which `:shared` already depends on.
- Unchanged: `OneDecimalText.kt`, `JavaNumberText.kt`, `ExactNatural.kt`.
