# `oneDecimal` in `:shared`: pre-build report

The task came as a message from the planner, not as a file in `prompts/preserved/`. Its words are quoted here as given.
It asks for a common function `fun oneDecimal(value: Double, separator: Char = '.'): String` in
`shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/OneDecimalText.kt`.
- **The contract:** "for every finite double, oneDecimal(v, '.') equals String.format(Locale.US, "%.1f", v) on the JDK the
  tests run on (JDK 17 toolchain)".
- **The digits:** they must come from `JavaNumberText.ofDouble`. The owner's words: **"One printer everywhere
  (Recommended)"** (RECORD -2315).
- **Prior art:** Forager-iOS `app/src/commonMain/kotlin/com/zynergylabs/forager/app/journal/TrackTexts.kt:160-190` at
  `app` a2498d5, to read and verify, not to copy.
- **Not touched:** `DistanceUnit.kt` and its callers. Whether Android's distances follow the phone's locale is an open
  question for the owner.

Marks: (read) opened at the commit named; (measured) run by me today, how and where given; (inferred); (unverified).

**Outcome: stopped after this report.** The task said to stop if a premise is wrong, and one is: the tests do not run on
JDK 17 (section 1). The build plan (section 6) holds either way on the JDK the tests actually use. Only the planner can
say whether "JDK 17" was meant.

## 1. Base, branch, and the JDK the tests run on

- `origin/pre-main` is `c38f2f5e2` (read, fetched before this commit). That is the merge of PR #535, and the task named
  that commit. The branch `shared-one-decimal` is cut from it, and this report is its first commit.
- `:shared` has `commonTest` with `kotlin("test")` (`shared/build.gradle.kts:61`-`:66`) and one common test,
  `RenameTrackUseCaseCommonTest` (read). There is no `jvmTest` folder yet. Nothing named `oneDecimal` or `OneDecimal`
  exists in this repository (read, `grep`).
- **Premise that is wrong: "JDK 17 toolchain".**
  - No Gradle file sets a toolchain (read: `git grep toolchain`). `jvmTarget` 17 in `shared/build.gradle.kts` and
    `JavaVersion.VERSION_17` in `app/build.gradle.kts` set the class-file level only.
  - Tests run on the JDK that runs Gradle. In CI that is `java-version: "21"` (`ci.yml:116` and every other
    `setup-java`). Locally it is Temurin 21.0.13.1 (`~/Zynergy/Labs/Android/jdk`).
  - It matters. JDK 21's `Formatter` takes its digits from `DoubleToDecimal`, the shortest-decimal printer that
    `JavaNumberText` matches (section 2). JDK 17's `Formatter` used the older `FormattedFloatingDecimal` over
    `FloatingDecimal`, whose digits differ for some large values. That is inferred from the JDK 21 source and the Android
    8 measurement in section 3; JDK 17 itself was not run here (unverified).
  - So on JDK 21 the contract can hold for every finite double. On JDK 17 it would not hold for some values of about
    2^53 and up (inferred).

## 2. What `%.1f` does on JDK 21: the iOS note, verified

The iOS note says: "Java's formatter rounds half up on the shortest decimal digits of the double (the digits
`Double.toString` prints), not on its exact binary value, so 0.15 prints "0.2" there."

**From the JDK 21 source (read, `src.zip` of the local JDK):**
- `Formatter`'s `%f` path is `FormattedFPDecimal.valueOf(value, prec, PLAIN)` (`java/util/Formatter.java:3567`).
- That calls `DoubleToDecimal.split(v, fd)` (`jdk/internal/math/FormattedFPDecimal.java:59`-`:61`). `split` runs the same
  `toDecimal` that `Double.toString` runs, stopping before the characters (`DoubleToDecimal.java:151`-`:153`, `:382`-`:385`).
- `plain(prec)` then rounds to `n + e + prec` significant digits with `r(x) = floor(x + 1/2)`, "ties rounded toward
  positive infinity" (`FormattedFPDecimal.java:197`-`:207`). It rounds the magnitude: the sign is handled by `Formatter`,
  which formats `Math.abs(value)` and writes `-` when `Double.compare(value, 0.0) == -1`.
- So `-0.0` prints "-0.0", and a small negative that rounds to zero keeps its sign ("-0.04" prints "-0.0").
- `addZeros` pads the fraction to one digit. A large value prints its shortest digits followed by zeros, not its exact
  binary expansion.

**Measured on JDK 21** (a scratch Java program, not committed). The model compared was:
`new BigDecimal(Double.toString(|v|)).setScale(1, HALF_UP)`, with the sign as `Formatter` writes it. The exact-binary
model, `new BigDecimal(|v|).setScale(1, HALF_UP)`, was run beside it for contrast.

- **7,996,054 finite doubles from random bit patterns:** `String.format(Locale.US, "%.1f", v)` equals the shortest-digits
  model in **every case**. 7,866,555 of them are values `Double.toString` writes in E-notation, among them every huge and
  every tiny one. The exact-binary model differs from `String.format` in 3,784,600 of them.
- **Ties:**
  - 0.15 gives "0.2", where exact-binary rounding gives "0.1".
  - 0.35 gives "0.4" (exact: "0.3"); 4.35 gives "4.4" (exact: "4.3"); 9.95 gives "10.0" (exact: "9.9").
  - 0.25 gives "0.3", 8.25 gives "8.3", 99.95 gives "100.0".
  - -0.05 gives "-0.1"; -0.04 gives "-0.0"; -0.0 gives "-0.0".
- **Huge values:**
  - 1.0E20 prints as 21 digits ending ".0".
  - 1.0E300 prints as "1" and 300 zeros. The exact value would be "1000000000000000052504760255204420248704...".
  - `Double.MAX_VALUE` prints "17976931348623157" followed by zeros, where the exact value is "1797693134862315708145...".
  - `Double.MIN_VALUE` prints "0.0".
- **Special values:** NaN prints "NaN"; the infinities print "Infinity" and "-Infinity". These are JDK 21's `%.1f`
  output, and `oneDecimal` will return the same three strings, with no separator in them.

**The note holds on JDK 21, including E-notation and huge values.** Its reason ("on the shortest decimal digits") matches
the source. On iOS, the note takes those digits from Kotlin's `Double.toString`. The iOS coder measured 300,014 doubles
equal to the JDK's, but Kotlin/Native's printing is not the JDK's algorithm (Forager-iOS 4b40917, section 3). The owner's
"One printer everywhere" is why this function takes `JavaNumberText`'s digits instead.

## 3. `"%.1f".format(x)` with no locale, as Android does it today

**The call.** `DistanceUnit.kt:74` (kilometres) and `:77` (miles) use `"%.1f".format(x)`. Kotlin compiles that to
`java.lang.String.format(String, Object[])`, with no `Locale` (read: `javap -c` of `DistanceUnitKt`, `invokestatic
java/lang/String.format:(Ljava/lang/String;[Ljava/lang/Object;)`). That uses the phone's default format locale.
`DistanceUnit.kt:88` and `:91` (`shownDistanceMeters`) pass `Locale.US` (read, the same bytecode,
`getstatic java/util/Locale.US`). `formatDistanceMeters` has 21 call sites in `app/src/main` (read, `git grep`).

**Measured on two emulator images and the JVM** (`String.format("%.1f", 1234.56)` and `0.15` with `Locale.setDefault(...)`;
then `String.format(Locale.US, ...)`):

| Locale | API 37 (Play image, ART module 372899999) | API 26 (AOSP image) | JDK 21 |
|---|---|---|---|
| en-US, hi-IN, ur-PK | `1234.6` `0.2` | same | same |
| de-DE, fr-FR, ru-RU, ar-MA | `1234,6` `0,2` | same | same |
| ar (no region) | **`1234.6` `0.2`** | `١٢٣٤٫٦` `٠٫٢` | `١٢٣٤٫٦` `٠٫٢` |
| ar-EG, ar-SA | `١٢٣٤٫٦` `٠٫٢` (Arabic-Indic digits, Arabic decimal sign U+066B) | same | same |
| fa-IR | `۱۲۳۴٫۶` `۰٫۲` (Extended Arabic-Indic digits) | same | same |
| mr-IN, ne-NP | `१२३४.६` `०.२` (Devanagari digits, `.`) | same | same |
| bn-BD | `১২৩৪.৬` `০.২` (Bengali digits) | same | same |
| my-MM | `၁၂၃၄.၆` `၀.၂` (Myanmar digits) | same | same |
| any, with `Locale.US` | `1234.6` | same | same |

**So, at `:74` and `:77` today:**
- On a phone set to German, French, Russian or Moroccan Arabic, the HUD and arm read "1,2 km" with a comma.
- In Egyptian or Saudi Arabic, Persian, Marathi, Nepali, Bengali or Burmese, the digits themselves are not 0 to 9.
- Plain "ar" changed between the two images: Arabic-Indic digits on Android 8, Latin digits on the API 37 image. I infer
  this is a CLDR or ICU data change; I did not find the change itself (unverified).

**At `:88` and `:91`,** `Locale.US` keeps `.` and 0 to 9, so `toDouble()` can parse the text back. The rounding is the same
call at all four lines, so the number agrees; only the characters differ.

What a real phone in each locale shows was not measured (unverified). The emulator shows the same function's output, and
the phone's chosen locale and numbering system are settings (inferred).

**One more measurement, outside this piece's contract.** API 37's `String.format(Locale.US, "%.1f", v)` differs from JDK
21's in 2,951 of 999,537 random-bit doubles. One example is 8.539247675228422E16: API 37 prints "85392476752284224.0",
the exact binary value, where JDK 21 prints "...220.0". API 26 matched its own `Double.toString` digits in all 999,537.
None differed on any image for 200,000 values from 0 to 1,000, which is the range distances use.

## 4. The CI gap

- `ci.yml` runs `:shared:compileCommonMainKotlinMetadata` in the build job (`ci.yml:179`-`:183`, added by `767dd6ee8`).
  No step runs `:shared:jvmTest`, `:shared:allTests` or any `:shared` test task (read, `grep`).
- So `RenameTrackUseCaseCommonTest`, and this piece's tests, run in no CI job today.
- **Proposed, not added** (`ci.yml` is one session at a time), right after that step:
  `run: ./gradlew --stacktrace :shared:jvmTest`.
- The per-case summaries and the "suites" count read `app/` only. Making them count `:shared` too is a second, separate
  change.
- **A correction to my own earlier report.** `docs/audits/2026-12-07-shared-gpx-delete.md` section 13 (S1) says "CI
  compiles `:shared` only for the JVM; no metadata task". That is wrong for the metadata compile: run 47810743811's build
  job ran `> Task :shared:compileCommonMainKotlinMetadata` (log line 996). The review's grep looked at the Street job,
  which has no such step. The iOS klib compile is indeed not in CI. The earlier report is left as it stands; this
  paragraph is where the correction is recorded.

## 5. The prior art, read

`TrackTexts.kt:160`-`:190` (read at `app` a2498d5):
- **What it does:**
  - NaN and the infinities return `value.toString()`.
  - The sign comes from `value < 0.0` or negative zero.
  - The digits are parsed from `Double.toString` (mantissa and `E` exponent).
  - The tenths digit is rounded half up on the next digit (`next >= '5'`); later digits are not looked at.
  - The sign is kept on a negative that rounds to zero.
- **That matches section 2's rule**, because rounding to one decimal place only depends on the first dropped digit:
  `floor(x + 1/2)` at that place is "next digit at least 5". Inferred from the arithmetic; the oracle will check it.
- **What this piece changes:** the digits come from `JavaNumberText.ofDouble` (the owner's word), not Kotlin's
  `Double.toString`. The function also takes a `separator`.

## 6. The build, if the planner confirms the contract on JDK 21

The file and its one job:
- `OneDecimalText.kt` (new, about 80 lines): `fun oneDecimal(value: Double, separator: Char = '.'): String`.
- NaN gives "NaN", and the infinities give "Infinity" and "-Infinity", as `String.format(Locale.US, "%.1f", ...)` on JDK
  21. The separator does not appear in them.
- Otherwise:
  1. The sign is read from the raw bits.
  2. `JavaNumberText.ofDouble(|v|)` is parsed into digits and a decimal exponent (plain or `d.dddE±n`).
  3. The digits are rounded half up at the tenths.
  4. The result is written plain, with zeros where the exponent asks (up to 309 integer digits), and exactly one fraction
     digit after `separator`.
- `JavaNumberText` is not edited.

The tests:
- **Test first, in `shared/src/jvmTest/.../OneDecimalTextJdkTest.kt`** (a new source set; `kotlin("test")` resolves to JUnit
  on JVM). It compares against `String.format(Locale.US, "%.1f", v)` over:
  - (i) a boundary table:
    - every x.x5 from 0.05 to 99.95, and their `nextUp` and `nextDown`;
    - 0.0 and -0.0, and tiny negatives that print "-0.0";
    - 9.95, 9.96, 99.95, 999.95;
    - powers of ten from 10^-5 to 10^20, with their neighbours, and values past 10^15;
    - subnormals, `Double.MIN_VALUE` and `Double.MAX_VALUE`;
    - each case also at its negative.
  - (ii) random bit patterns from a fixed seed. The count is printed and asserted. The target is 20 million, sized by a
    local timing; `JavaNumberText` costs about 0.7 µs a double and `String.format` about 1 µs.
  - A second case checks that with ',' as the separator only that character differs.
- **`shared/src/commonTest/.../OneDecimalTextTest.kt`:** a table of about 30 expected strings, for iOS later.
- **The planted control on `shared-one-decimal-revert`:** a rule that rounds ties on the exact binary value. A tenths
  digit followed by exactly '5' rounds up only if the double is above the decimal midpoint, compared exactly with
  `ExactNatural`. The failing rows will be named before the run, from a JVM list of the table rows where exact-binary and
  shortest-digit rounding differ (0.15, 0.35, 4.35, 9.95 and others).
- **CI:** no CI job runs `:shared:jvmTest` (section 4), so the proof is a local run, with its counts in the report.
  Pushing still runs the Android CI, which compiles `:shared`.

## 7. Disclosures

**Read against inferred.**
- Read: `Formatter.java`, `FormattedFPDecimal.java` and `DoubleToDecimal.java` from the local JDK's `src.zip`;
  `DistanceUnit.kt:60`-`:100` and its bytecode; `ci.yml`; the iOS prior art.
- Measured: the JDK 21 probe (8 million random doubles and the named values); the locale table on API 37, API 26 and the
  JVM; the API 37 and API 26 rule check (999,537 random doubles and 200,000 small ones each).
- Inferred: JDK 17's behaviour (not run); the cause of plain "ar" changing.

**Could not determine.** What real phones show in each locale; JDK 17 itself; which ART version phones run.

**Premises that were wrong.**
- "JDK 17 toolchain": the tests run on JDK 21 (section 1).
- My own earlier S1 correction (section 4).

**Decided beyond scope.**
- Locale probes on a temporary AVD from the kept API 26 image. It was deleted afterwards; the image stays.
- Nothing else.

# The planner's answer, and the build

## 8. The ruling, the plan and the predictions

The planner, relayed: "the contract is against the JDK the tests actually run on — JDK 21 (ci.yml:116 and local Temurin
21) — i.e. for every finite double, oneDecimal(v, '.') equals String.format(Locale.US, "%.1f", v) on JDK 21". Further: the
JDK version in the KDoc and the test's name; a guard so the comparison fails loudly on a JDK whose Formatter differs (the
running JDK's feature version 21 or later, and large-value rows with their expected strings written out); the KDoc states
what is not promised (Android's own `"%.1f"` above about 10^16; NaN and the infinities as measured). Section 3's locale
findings stay as measured; nothing is proposed there. The CI step is the planner's to schedule.

### Commits, in order

1. This section, alone.
2. **Test first:** `shared/src/jvmTest/.../OneDecimalTextJdk21Test.kt` (three cases) and
   `shared/src/commonTest/.../OneDecimalTextTest.kt` (three cases), naming `oneDecimal`, which does not exist yet.
3. **The function:** `shared/src/commonMain/.../OneDecimalText.kt`, nothing else.

### What each test holds

- `OneDecimalTextJdk21Test` (JVM only; each case first asserts `Runtime.version().feature() >= 21`):
  - "the JDK running these tests is 21 or later, and its Formatter still prints the large-value rows as JDK 21 did":
    2^53, 2^53 + 2, 8.539247675228422E16 and 1.0E23 with their JDK 21 strings written out, checked against the oracle and
    against `oneDecimal`.
  - "JDK 21 boundary table, every value and its neighbours, both signs": 265 values (every `w.t5` from 0.05 to 20.95,
    powers of ten from 10^-5 to 10^25, powers of two near 2^53 and above, subnormals, `MIN_VALUE`, `MAX_VALUE`, 9.95,
    9.96, 99.95, 999.95, 10^15 + 0.5), each with `nextUp` and `nextDown`, each at both signs: 1,590 rows.
  - "JDK 21 over 20 million fixed-seed bit patterns, and the separator changes that character only": 8 threads of
    2,500,000 `SplittableRandom` bit patterns (seeds `0x2026120900` to `...07`), the finite ones compared, every 16th also
    with ',' as the separator; the count printed and required above 19,900,000.
- `OneDecimalTextTest` (common, so the iPhone's build can run it): 31 values with the strings JDK 21 printed for them;
  the separator; NaN and the infinities.

### Predictions, written before each run

- **Commit 2, locally:** `:shared:jvmTest` fails at compile. Measured with the function's file set aside (restored from a
  copy, `cmp` equal): 15 `e:` lines, 13 "Unresolved reference 'oneDecimal'" and 2 "Argument type mismatch" at
  `OneDecimalTextJdk21Test.kt:39` (the `assertEquals` around the unresolved call). Android's CI does not compile
  `:shared`'s tests, so it cannot show this red.
- **Commit 3, locally:** all 6 cases pass; 1,590 boundary rows and 19,990,302 random finite doubles compared, no
  difference. (Measured already, on this tree, before it was committed: 9.5 s for the JVM class.)
- **Commit 3 in Android CI:** green as `pre-main`'s last run; `:shared` changes only by one new file.
- **The planted control,** on `shared-one-decimal-revert` from commit 3: a tie in the shortest digits at the tenths
  (exactly one more digit, a 5) decided on the exact binary value, compared exactly with `ExactNatural`. A model of it in
  Java (`BigDecimal(|v|).setScale(1, HALF_UP)` on ties only), run before the plant exists, predicts:
  - `OneDecimalTextTest` "everyRowPrintsAsJdk21Printed": red, with exactly 7 rows wrong: 0.15 → "0.1", 0.35 → "0.3",
    0.85 → "0.8", 0.95 → "0.9", 1.15 → "1.1", 4.35 → "4.3", 9.95 → "9.9". The separator and NaN cases: green.
  - `OneDecimalTextJdk21Test` boundary table: red, 170 of 1,590 rows (the first: 9.95, -9.95, 0.15, -0.15, 0.35, ...).
  - The 20 million: red, 934 of 19,990,302 differ (the test names the first 20).
  - The large-value case: green (no tie there).

## 9. Evidence, against section 8

### Commits on `shared-one-decimal`

- `b3bd45cfe`: section 8, alone.
- `e968e60c7`: test first (2 files, 133 insertions).
- `08a4c8de3`: `OneDecimalText.kt` (1 file, 71 insertions). `git rev-parse 08a4c8de3:shared` = `adb03aaa9744c4746b0884460fc38129e69f8174`.
- `shared-one-decimal-revert` at `e8848d979`: the plant, one commit on `08a4c8de3` (16 insertions, 1 deletion). Never to
  merge.

### Against the predictions

1. **Test first: held** (measured before commit 3, the function's file set aside and restored from a copy, `cmp`
   equal): 15 `e:` lines, 13 "Unresolved reference 'oneDecimal'", 2 "Argument type mismatch" at
   `OneDecimalTextJdk21Test.kt:39`.
2. **The function, locally: held.** `./gradlew --max-workers=8 --rerun-tasks :shared:jvmTest` at `08a4c8de3`:
   `OneDecimalTextJdk21Test` 3 of 3, `OneDecimalTextTest` 3 of 3, `RenameTrackUseCaseCommonTest` 5 of 5. Printed: "boundary
   rows compared: 1590" and "random finite doubles compared: 19990302, with ',' as well: 1249356". The same run compiled
   `compileCommonMainKotlinMetadata`, `compileKotlinIosSimulatorArm64` and `compileTestKotlinIosSimulatorArm64` (the common
   table for the simulator): no `e:` line.
3. **Android CI: green**, run 48483268631 at `08a4c8de3`, every job green after reruns of outside failures: attempt 1's
   release and lint jobs hit the Kotlin plugin lookup ("was not found in any of the following sources") and its Street job
   761 Robolectric downloads (`MavenArtifactFetcher`); attempt 2's release job the plugin lookup again; attempt 3 green.
   The build job (green on attempt 1) ran `:shared:compileCommonMainKotlinMetadata` and the three verifiers ("covers all
   194 modules"). CI runs no `:shared` test (section 4), so the proof of the contract is item 2, a local run.
4. **The plant: held exactly**, run locally at `e8848d979` (`:shared:jvmTest`, no `e:` line; 11 cases, 3 failed):
   - `OneDecimalTextTest` "everyRowPrintsAsJdk21Printed": the 7 predicted rows, and only those (0.15 → 0.1, 0.35 → 0.3,
     0.85 → 0.8, 0.95 → 0.9, 1.15 → 1.1, 4.35 → 4.3, 9.95 → 9.9). Its separator and NaN cases passed.
   - `OneDecimalTextJdk21Test` boundary table: red, first rows 9.95, -9.95, 0.15, -0.15, 0.35 ... as predicted. The test's
     message names the first 20; the count, read with a separate program against the same compiled classes: **170 of
     1,590**, as predicted. The same program against `08a4c8de3`'s classes: 0 of 1,590.
   - The 20 million: red; the separate count **934 of 19,990,302**, as predicted (0 at `08a4c8de3`). The test's first
     example, `c2c2edd4e52a9593`, JDK "-41625376675115.2", plant "-41625376675115.1".
   - The large-value case: passed, as predicted.

### For a caller

`oneDecimal` compiles from three files in `shared/src/commonMain/kotlin/com/zynergylabs/forager/app/domain/`:
`OneDecimalText.kt`, `JavaNumberText.kt` (its digits) and `ExactNatural.kt` (`JavaNumberText`'s arithmetic; `internal`, so
the three stay in one module). None imports anything else: Kotlin's standard library only (`kotlin.math.floor` in
`JavaNumberText`). `DistanceUnit.kt` and every caller are untouched.

### Disclosures

**Measured against inferred.** Measured: the items above. Inferred: that the common table passes on iOS (it compiled for
the simulator here; it has not run there).
**Could not determine.** Anything on a phone or the iPhone.
**Decided beyond scope.** The separate counting program for the plant's numbers (the test messages stop at 20 names); the
assertion of the random count above 19,900,000 in the test.
